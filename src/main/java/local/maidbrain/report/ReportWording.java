package local.maidbrain.report;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.MaidAIChatManager;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.UserPromptContexts;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.response.ResponseChat;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.DefaultLLMSite;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMClient;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMSite;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.LLMOpenAISite;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.Message;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.AIConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitDataAttachment;
import java.lang.reflect.Method;
import java.net.http.HttpRequest;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

/**
 * Reports worded by the LLM in the maid's own voice. The request is built the way TLM builds a chat request (her
 * character setting, the summary, her history, then the event with TLM's game context) and goes to her LLM site, but
 * through Maid Brain's own callback: nothing is written to TLM's history by the request itself, no tools are offered,
 * no thinking bubble. Her answer comes back to {@link ReportTriggers#onWords}, which stores it with the report and, if
 * set, adds the event and her answer to her history so she remembers it. Any failure leaves the report in fixed text.
 *
 * <p>0.14.0, reports she can act on: when an errand is done or she has arrived ({@link #offersTools}), the request offers
 * her tools, so she can take a step of her master's plan that depends on what she found. The event goes into her history
 * before her first tool call (TLM writes calls and results there at once), so it reads event, call, result, words; the
 * report waits longer for her words while she uses tools; and she starts at most {@link MaidBrainConfig#WORDING_TOOLS_LIMIT}
 * errands from reports before her master speaks to her again.
 */
public final class ReportWording {
    /** Starts history entries for reports in her TLM history; Maid Brain hides these pairs in its conversation view. */
    public static final String MARKER = "[Maid Brain event, not said by your master] ";
    /** Kinds never worded: a dead maid can't speak. */
    /** 0.26.8: also the two notes about her follow mode (advice to her master, best in exact words, and no LLM call). */
    private static final Set<String> NEVER = Set.of("death", "tombstone", "routine_waits", "walk_set_back");

    public record Request(EntityMaid maid, ServerPlayer owner, ReportStore.Entry entry, boolean tools) {
        public Request(EntityMaid maid, ServerPlayer owner, ReportStore.Entry entry) {
            this(maid, owner, entry, false);
        }
    }

    /** Kinds whose wording may offer tools: an errand done, or arrived to stay (never failed or stopped by her master). */
    private static final Set<String> TOOL_KINDS = Set.of("errand_done", "errand_arrived");
    /** Per maid: errands she started from reports since her master last spoke to her (not saved). */
    private static final java.util.Map<UUID, Integer> SELF_STARTED = new java.util.HashMap<>();
    /** How a request is told apart as a report's (replaced in the self-test). */
    public static Predicate<LLMCallback> isReportFlow = cb -> cb instanceof Callback;

    /** Whether this report's wording offers her tools now. */
    public static boolean offersTools(EntityMaid maid, String kind) {
        return TOOL_KINDS.contains(kind) && MaidBrainConfig.WORDING_TOOLS.get() && MaidBrainConfig.WORDING_REMEMBER.get()
                && SELF_STARTED.getOrDefault(maid.getUUID(), 0) < MaidBrainConfig.WORDING_TOOLS_LIMIT.get();
    }

    /** Whether the tool call being carried out comes from a report's wording (server thread, inside a tool). */
    public static boolean fromReport() {
        LLMCallback cb = local.maidbrain.mind.MindTrace.CURRENT.get();
        return cb != null && isReportFlow.test(cb);
    }

    /** Null when she may start one more errand from a report; else why not (for the tool's answer). */
    @Nullable
    public static String selfStartRefusal(EntityMaid maid) {
        int n = SELF_STARTED.getOrDefault(maid.getUUID(), 0), limit = MaidBrainConfig.WORDING_TOOLS_LIMIT.get();
        if (n < limit) return null;
        return "you've started " + n + (n == 1 ? " errand" : " errands") + " on your own from reports since your master last spoke to you; "
                + "tell your master what you'd do next instead, and wait for them";
    }

    /** She started one from a report. */
    public static void selfStarted(EntityMaid maid) {
        SELF_STARTED.merge(maid.getUUID(), 1, Integer::sum);
    }

    /** Her master spoke to her: the count starts over. */
    public static void masterSpoke(EntityMaid maid) {
        SELF_STARTED.remove(maid.getUUID());
    }

    public static int selfStartedCount(EntityMaid maid) {
        return SELF_STARTED.getOrDefault(maid.getUUID(), 0);
    }

    /** Starts the LLM request; false when the report can't be worded. (Replaced in the self-test.) */
    public static Predicate<Request> start = ReportWording::startLlm;

    private static Method getMessages;
    private static boolean getMessagesMissing;

    private ReportWording() {}

    /** Config name of a report kind: both hurt reports are "hurt". */
    public static String configKind(String kind) {
        return kind.startsWith("hurt_") ? "hurt" : kind;
    }

    public static boolean wanted(String kind) {
        if (!MaidBrainConfig.WORDING.get() || NEVER.contains(kind)) return false;
        if (kind.equals(local.maidbrain.server.Welcome.KIND)) return true; // 0.26.9: her greeting, always worded (its own switch is welcome.enabled; with the wording off she doesn't greet)
        if (kind.startsWith("errand_") || kind.startsWith("routine_")) return MaidBrainConfig.WORDING_ERRANDS.get(); // 0.17.0: routines' too // its own switch: an existing kinds list wouldn't get them
        List<? extends String> kinds = MaidBrainConfig.WORDING_KINDS.get();
        // 0.19.0: hazards she sees are worded with threats, unless the list names them itself (lists from before 0.19.0 don't)
        if (kind.equals("hazard") && !kinds.contains("hazard")) return kinds.contains("threat");
        return kinds.contains(configKind(kind));
    }

    /** What the LLM gets for a report: the event (as stored in her history, if remembered) and the instruction. */
    public static String eventLine(ReportStore.Entry entry) {
        return MARKER + entry.text().getString();
    }

    public static String prompt(ReportStore.Entry entry) { // public for the self-test (0.26.9)
        return prompt(entry, false);
    }

    static String prompt(ReportStore.Entry entry, boolean tools) {
        if (local.maidbrain.server.Welcome.KIND.equals(entry.kind())) { // 0.26.9: her greeting
            return eventLine(entry) + "\nYour master has just joined you again. Greet him in one or two short sentences, in character, as you "
                    + "would when he comes back. You may say how long he was away and what you're doing, as the event above says, "
                    + "but nothing it doesn't: no plans, places or numbers of your own.";
        }
        String p = eventLine(entry) + "\nTell your master about it in one or two short sentences, in character, as you usually reply. "
                + "The event above is exactly what happened: say nothing it doesn't, even where you expected more or said otherwise before. "
                + "Give numbers only as the event gives them (earlier ones may be out of date), and don't add places or plans it doesn't name.";
        if (!tools) return p;
        return p + " If this was a step of a plan your master gave you and the next step depends on what you found (\"if the beach is quiet, "
                + "check the docks\"), you may start that step now with your tools, then say what you're doing. Errands already waiting "
                + "after it start by themselves: don't start those again. Don't start anything your master didn't ask for.";
    }

    /**
     * Her LLM site, when a request of Maid Brain's own may go to it now: TLM's LLM on, her owner within their token
     * budget, the site enabled (and with a key, for TLM's default DeepSeek entry). Null otherwise.
     */
    @Nullable
    public static LLMSite usableSite(EntityMaid maid, ServerPlayer owner) {
        if (!AIConfig.LLM_ENABLED.get()) return null;
        if (owner.getData(InitDataAttachment.CHAT_TOKENS).get() >= AIConfig.MAX_TOKENS_PER_PLAYER.get()) return null;
        LLMSite site = maid.getAiChatManager().getLLMSite();
        if (site == null || !site.enabled()) return null;
        if (site.id().equals(DefaultLLMSite.DEEPSEEK.id()) && site instanceof LLMOpenAISite openAi && StringUtils.isBlank(openAi.secretKey())) {
            return null; // TLM's own chat stops here too (it shows the player where to get a key)
        }
        return site;
    }

    /** The language she chats in: her own setting, else her owner's game language. */
    public static String language(EntityMaid maid, ServerPlayer owner) {
        String l = maid.getAiChatManager().getChatLanguage();
        return StringUtils.isNotBlank(l) ? l : owner.clientInformation().language();
    }

    static boolean startLlm(Request r) {
        EntityMaid maid = r.maid();
        MaidAIChatManager chat = maid.getAiChatManager();
        LLMSite site = usableSite(maid, r.owner());
        if (site == null) return false;
        String language = language(maid, r.owner());
        List<LLMMessage> messages = messages(chat, language);
        if (messages == null || messages.isEmpty()) return false; // no character setting: never auto-generate one for a report
        checked(messages);
        messages.add(LLMMessage.userChat(maid, UserPromptContexts.addContext(maid, prompt(r.entry(), r.tools()))));
        try {
            site.client().chat(new Callback(chat, messages, r.owner().getUUID(), r.entry().id(), r.tools(), eventLine(r.entry())));
            return true;
        } catch (RuntimeException | LinkageError e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't start the LLM request for a report", e);
            return false;
        }
    }

    /**
     * 0.17.5: TLM's own repair of the history before a request, as its chat does it ({@code tryToChat}): a tool result
     * first in line (its call dropped out of the 512-message history) goes, and a call without all its results becomes
     * plain words. Without it her AI's server refused the report (HTTP 400, "Messages with role 'tool' must be a response
     * to a preceding message with 'tool_calls'"; seen in play 2026-11-24). Changes the list in place.
     */
    public static void checked(List<LLMMessage> messages) {
        try {
            com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.HistoryMessagesCheck.checkMessages(messages);
        } catch (RuntimeException | LinkageError e) {
            if (!checkMissing) MaidBrain.LOG.warn("Maid Brain: TLM's history check failed or is gone; a report's request goes as it is", e);
            checkMissing = true;
        }
    }

    private static boolean checkMissing;

    /** TLM 1.5.3's private {@code MaidAIChatManager.getMessages(manager, language)}: [setting, summary, ...history]. */
    @Nullable
    @SuppressWarnings("unchecked")
    public static List<LLMMessage> messages(MaidAIChatManager chat, String language) {
        if (getMessagesMissing) return null;
        try {
            if (getMessages == null) {
                getMessages = MaidAIChatManager.class.getDeclaredMethod("getMessages", MaidAIChatManager.class, String.class);
                getMessages.setAccessible(true);
            }
            return (List<LLMMessage>) getMessages.invoke(chat, chat, language);
        } catch (ReflectiveOperationException | RuntimeException e) {
            getMessagesMissing = true;
            MaidBrain.LOG.warn("Maid Brain: this TLM version has no getMessages(manager, language); reports stay in fixed text", e);
            return null;
        }
    }

    /**
     * Takes her answer, nothing else: no history, no bubble, no TTS, no message to the owner on failure. With tools
     * (0.14.0), TLM runs her calls as in a chat (and writes them into her history); the event goes in first.
     */
    static final class Callback extends LLMCallback {
        private final UUID owner;
        private final long reportId;
        private final boolean tools;
        /** The event as it goes into her history. */
        private final String event;
        /** The event is in her history already (written before her first tool call). */
        private volatile boolean eventWritten;
        /** How long to wait for her words after a tool round, in ticks. */
        static final int TOOL_WAIT_TICKS = 60 * 20;

        Callback(MaidAIChatManager chat, List<LLMMessage> messages, UUID owner, long reportId, boolean tools, String event) {
            super(chat, messages, true); // as a sub-agent: no thinking bubble
            this.needAddTools = tools;
            this.owner = owner;
            this.reportId = reportId;
            this.tools = tools;
            this.event = event;
        }

        @Override
        public boolean shouldCacheTokenUsage() {
            return false; // her chats' context compression goes by her real chats' size
        }

        @Override
        public void onSuccess(ResponseChat response) {
            String chatText = response.getChatText();
            if (StringUtils.isBlank(chatText)) {
                onFailure(null, new Throwable("empty answer"), 0);
                return;
            }
            if (ToolMarkup.found(chatText) || ToolMarkup.found(response.getTtsText())) { // 0.12.1: no tools here, so a call came out as text
                List<String> tools = ToolMarkup.tools(chatText);
                local.maidbrain.mind.MindTrace.guard(this, maid, "in a report's wording: not shown, not kept; the report keeps its own text", tools, chatText);
                onFailure(null, new Throwable("answered with a tool call written out as text (" + (tools.isEmpty() ? "no tool named" : String.join(", ", tools))
                        + "), not words"), 0);
                return;
            }
            String tts = StringUtils.isBlank(response.getTtsText()) ? chatText : response.getTtsText();
            local.maidbrain.mind.MindTrace.words(this, maid, chatText.trim());
            boolean written = eventWritten;
            server(s -> {
                clearBubble();
                ReportTriggers.onWords(s, owner, maid.getUUID(), reportId, chatText.trim(), tts.trim(), written);
            });
        }

        @Override
        public void onFunctionCall(Message choice, LLMClient client) {
            if (!tools) {
                onFailure(null, new Throwable("answered with a tool call"), 0);
                return;
            }
            if (!eventWritten) { // before TLM writes the call: event, call, result, words
                eventWritten = true;
                chatManager.addUserHistory(event);
            }
            server(s -> ReportTriggers.extendWait(reportId, s.getTickCount() + TOOL_WAIT_TICKS));
            super.onFunctionCall(choice, client);
        }

        /** The "thinking: calling a tool" bubble TLM shows while her tools run. */
        private void clearBubble() {
            if (waitingChatBubbleId != 0) {
                maid.getChatBubbleManager().removeChatBubble(waitingChatBubbleId);
                waitingChatBubbleId = 0;
            }
        }

        @Override
        public void onFailure(@Nullable HttpRequest request, Throwable throwable, int errorCode) {
            MaidBrain.LOG.warn("Maid Brain: the LLM couldn't word a report for {} ({}); it stays in fixed text",
                    maid.getName().getString(), throwable.getMessage());
            local.maidbrain.mind.MindTrace.wordsFailed(this, maid, String.valueOf(throwable.getMessage()));
            server(s -> {
                clearBubble();
                ReportTriggers.onWordsFailed(s, reportId);
            });
        }

        private void server(java.util.function.Consumer<MinecraftServer> task) {
            if (maid.level() instanceof ServerLevel level) {
                MinecraftServer s = level.getServer();
                s.execute(() -> task.accept(s));
            }
        }
    }
}
