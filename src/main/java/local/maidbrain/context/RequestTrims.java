package local.maidbrain.context;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ITool;
import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ToolRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.Client;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.FunctionTool;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.ObjectParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.Parameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.request.ChatCompletion;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.ToolCall;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import org.jetbrains.annotations.Nullable;

/**
 * 0.26.8, the user's ask (2026-12-07, the token doc https://claude.ai/artifact/WDP7CucBHff4DMPKYcqT11): each request to
 * her LLM site kept lean, in the request only (TLM's history and Self-Talk's archive stay whole).
 * <ul>
 *   <li>Self-Talk's lines only from as far back as her TLM history reaches ({@code requests.selfTalkWithinHistory}):
 *   Self-Talk 1.4.2 merges all its valid lines, up to 512, into every chat and self-talk request, and the ones older
 *   than TLM's last 512 messages went in as a block before them (116 of 203, 22,777 characters, in the user's save).
 *   Through {@code mixin.selftalk.SelfTalkHistoryAssemblerMixin}.</li>
 *   <li>A tool's result further back than {@code requests.toolResultsWhole} messages goes as a stub naming the tool and
 *   its length (from the request hook, {@code LLMOpenAIClientMindMixin}).</li>
 *   <li>For the Mind trace: the request's characters by part, and the tool list's size.</li>
 * </ul>
 */
public final class RequestTrims {
    /** How a stubbed result starts. */
    public static final String STUB_START = "(earlier result of ";
    /** Results this long or shorter stay whole (a stub is about 70 characters). */
    public static final int STUB_OVER = 200;
    static final String SELF_OPEN = "<maid-self-chat>", SELF_CLOSE = "</maid-self-chat>";

    /** Self-Talk's lines as last merged for a maid: what went in (game time and text) and what stayed out. */
    public record Merge(Set<String> kept, int keptCount, int dropped, int droppedChars) {}

    private static final Map<UUID, Merge> MERGES = new ConcurrentHashMap<>();

    private RequestTrims() {}

    // --- Self-Talk's lines ----------------------------------------------------------------------------------------------

    /**
     * After Self-Talk's merge ({@code SelfTalkHistoryAssembler.mergeValidSelfTalk(maid, history, index)}): the merged
     * list without the lines older than the history's oldest message, or null to keep Self-Talk's. The lines are the
     * merged messages that aren't the history's own (Self-Talk makes them new); the history's messages carry their game
     * time ({@code LLMMessage.gameTime}, TLM's {@code level.getGameTime()}), as Self-Talk's records do. Records the merge
     * for the Mind trace either way.
     */
    @Nullable
    public static List<LLMMessage> selfTalkWithinWindow(@Nullable EntityMaid maid, @Nullable List<LLMMessage> history, @Nullable List<LLMMessage> merged) {
        if (merged == null || history == null || merged == history) return null;
        boolean on;
        try {
            on = MaidBrainConfig.SELF_TALK_WINDOW.get();
        } catch (RuntimeException notLoaded) {
            on = false;
        }
        Set<LLMMessage> base = Collections.newSetFromMap(new IdentityHashMap<>());
        base.addAll(history);
        long oldest = Long.MAX_VALUE;
        for (LLMMessage m : history) if (m != null && m.role() != Role.SYSTEM && m.gameTime() > 0) oldest = Math.min(oldest, m.gameTime());
        boolean trim = on && oldest != Long.MAX_VALUE;
        List<LLMMessage> out = new ArrayList<>(merged.size());
        Set<String> kept = new HashSet<>();
        int keptCount = 0, dropped = 0, droppedChars = 0;
        for (LLMMessage m : merged) {
            if (m == null || base.contains(m)) {
                out.add(m);
                continue;
            }
            if (trim && m.gameTime() < oldest) {
                dropped++;
                droppedChars += m.message() == null ? 0 : m.message().length();
                continue;
            }
            out.add(m);
            kept.add(key(m.gameTime(), m.message()));
            keptCount++;
        }
        if (maid != null) MERGES.put(maid.getUUID(), new Merge(kept, keptCount, dropped, droppedChars));
        return dropped == 0 ? null : List.copyOf(out);
    }

    /** The last merge recorded for a maid, or null. */
    @Nullable
    public static Merge lastMerge(UUID maid) {
        return MERGES.get(maid);
    }

    static String key(long gameTime, @Nullable String text) {
        return gameTime + "|" + (text == null ? "" : text);
    }

    /** A message's text without Self-Talk's self-talk markers (its {@code wrapSegments} adds them in the request). */
    static String unwrapped(@Nullable String text) {
        if (text == null) return "";
        String t = text;
        if (t.startsWith(SELF_OPEN)) t = t.substring(SELF_OPEN.length());
        if (t.endsWith(SELF_CLOSE)) t = t.substring(0, t.length() - SELF_CLOSE.length());
        return t;
    }

    // --- old tool results -------------------------------------------------------------------------------------------------

    /** The request hook: old tool results stubbed in the callback's messages (in place, else through {@code replace}). */
    public static void oldToolResults(LLMCallback cb, Consumer<List<LLMMessage>> replace) {
        try {
            int keep = MaidBrainConfig.OLD_TOOL_RESULTS.get();
            if (keep <= 0) return;
            if (cb.getClass().getName().contains("HistorySummary")) return; // TLM's history summary sees what was said
            List<LLMMessage> msgs = cb.getMessages();
            if (msgs == null) return;
            List<LLMMessage> out = stubbed(msgs, keep);
            if (out == null) return;
            try {
                msgs.clear();
                msgs.addAll(out);
            } catch (UnsupportedOperationException e) {
                replace.accept(out);
            }
        } catch (RuntimeException e) {
            MaidBrain.LOG.debug("Maid Brain: couldn't shorten old tool results in a request", e);
        }
    }

    /** {@code msgs} with the tool results further back than its last {@code keep} messages stubbed, or null if none. */
    @Nullable
    public static List<LLMMessage> stubbed(List<LLMMessage> msgs, int keep) {
        int cut = msgs.size() - keep;
        if (keep <= 0 || cut <= 0) return null;
        Map<String, String> names = new HashMap<>();
        for (LLMMessage m : msgs) {
            if (m == null || m.toolCalls() == null) continue;
            for (ToolCall c : m.toolCalls()) {
                if (c != null && c.getId() != null && c.getFunction() != null) names.put(c.getId(), c.getFunction().getName());
            }
        }
        List<LLMMessage> out = null;
        for (int i = 0; i < cut; i++) {
            LLMMessage m = msgs.get(i);
            if (m == null || m.role() != Role.TOOL) continue;
            String t = m.message();
            if (t == null || t.length() <= STUB_OVER || t.startsWith(STUB_START)) continue;
            if (out == null) out = new ArrayList<>(msgs);
            out.set(i, new LLMMessage(Role.TOOL, stub(m.toolCallId() == null ? null : names.get(m.toolCallId()), t.length()),
                    m.gameTime(), m.toolCalls(), m.toolCallId()));
        }
        return out;
    }

    public static String stub(@Nullable String tool, int length) {
        return STUB_START + (tool == null || tool.isBlank() ? "a tool" : tool) + ", " + length + " characters: left out to keep this short)";
    }

    // --- the parts of a request, for the Mind trace ---------------------------------------------------------------------

    /** A message's characters as the Mind trace counts them. */
    public static int block(LLMMessage m) {
        int n = 5 + m.role().name().length() + (m.toolCallId() == null ? 0 : 1 + m.toolCallId().length()) + (m.message() == null ? 0 : m.message().length());
        if (m.toolCalls() != null) {
            for (ToolCall c : m.toolCalls()) {
                if (c == null || c.getFunction() == null) continue;
                String name = c.getFunction().getName(), args = c.getFunction().getArguments();
                n += 4 + (name == null ? 4 : name.length()) + (args == null ? 4 : args.length());
            }
        }
        return n;
    }

    /**
     * "system 9,512, history 82,700, Self-Talk lines 24,314 (116 older left out), newest 10,020": a request's
     * characters by part. Self-Talk's lines are told by the last merge for her (game time and text, markers off).
     */
    public static String parts(@Nullable EntityMaid maid, List<LLMMessage> messages) {
        Merge merge = maid == null ? null : MERGES.get(maid.getUUID());
        int system = 0, history = 0, self = 0, selfCount = 0, newest = 0;
        for (int i = 0; i < messages.size(); i++) {
            LLMMessage m = messages.get(i);
            if (m == null) continue;
            int n = block(m);
            if (i == messages.size() - 1) newest += n;
            else if (m.role() == Role.SYSTEM) system += n;
            else if (merge != null && m.role() == Role.ASSISTANT && m.toolCalls() == null && merge.kept().contains(key(m.gameTime(), unwrapped(m.message())))) {
                self += n;
                selfCount++;
            } else history += n;
        }
        StringBuilder b = new StringBuilder();
        b.append("system ").append(String.format("%,d", system)).append(", history ").append(String.format("%,d", history));
        if (selfCount > 0) {
            b.append(", Self-Talk lines ").append(String.format("%,d", self)).append(" (").append(selfCount);
            if (merge != null && merge.dropped() > 0) b.append("; ").append(merge.dropped()).append(" older left out");
            b.append(")");
        }
        b.append(", newest ").append(String.format("%,d", newest));
        return b.toString();
    }

    /** The tools TLM offers her now, as it builds them: {count, characters of their JSON}. */
    public static int[] toolList(EntityMaid maid) {
        int n = 0, chars = 0;
        ChatCompletion probe = ChatCompletion.create();
        for (Map.Entry<String, ITool<?>> e : ToolRegister.getAllTools().entrySet()) {
            ITool<?> tool = e.getValue();
            try {
                if (tool == null || !tool.trigger(maid, probe)) continue;
                Parameter p = tool.parameters(ObjectParameter.create(), maid);
                String json = Client.GSON.toJson(FunctionTool.create().setName(e.getKey()).setDescription(tool.summary(maid)).setParameters(p).build());
                n++;
                chars += json.length();
            } catch (RuntimeException | LinkageError ex) {
                // a tool that fails here fails in TLM's own loop too
            }
        }
        return new int[]{n, chars};
    }
}
