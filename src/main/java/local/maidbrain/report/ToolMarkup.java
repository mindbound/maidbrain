package local.maidbrain.report;

import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tool call written out as text instead of made (0.12.1). DeepSeek writes its calls in its own markup (DSML:
 * {@code <｜DSML｜tool_calls>} in V4, {@code function_calls} in V3.2, with U+FF5C bars); when the call doesn't come
 * through as a real one (a request that offers no tools, as a report's wording, or a provider that doesn't parse it),
 * the markup arrives as her words. Such a reply is never shown or kept: in TLM's chat path her master is told that
 * nothing was done, in a report's wording the report keeps its own text, and replies like that already in her
 * history are taken out when she loads.
 */
public final class ToolMarkup {
    /** DSML in any spelling seen (one or two bars, ASCII or full width), DeepSeek V3's tokens, the common XML forms. */
    static final Pattern MARKUP = Pattern.compile(
            "[｜|]{1,2}\\s*DSML\\s*[｜|]{1,2}"
                    + "|<[｜|]\\s*tool[▁_ ]calls?[▁_ ]begin\\s*[｜|]>"
                    + "|<\\s*/?\\s*(?:tool_calls?|function_calls?)\\s*>"
                    + "|<\\s*invoke\\s+name\\s*=",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern NAME = Pattern.compile("invoke\\s+name\\s*=\\s*\"([^\"]{1,64})\"|\"name\"\\s*:\\s*\"([^\"]{1,64})\"");
    /** Report kind of the notice to her master. */
    public static final String KIND = "tool_text";

    private ToolMarkup() {}

    public static boolean found(@Nullable String text) {
        return text != null && MARKUP.matcher(text).find();
    }

    /** The tools it names ("go_to_place"), at most three, for the notice and the log. */
    public static List<String> tools(@Nullable String text) {
        Set<String> out = new LinkedHashSet<>();
        if (text != null) {
            Matcher m = NAME.matcher(text);
            while (m.find() && out.size() < 3) out.add(m.group(1) != null ? m.group(1) : m.group(2));
        }
        return new ArrayList<>(out);
    }

    /**
     * TLM's chat path, instead of her reply (any thread): logged; on the server thread her thinking bubble goes and her
     * master gets a notice that nothing was done.
     */
    public static void rejected(@Nullable com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback cb, EntityMaid maid, long bubbleId, String text) {
        List<String> tools = tools(text);
        MaidBrain.LOG.warn("Maid Brain: {}'s reply was a tool call written out as text ({}), not made; not shown or kept",
                maid.getName().getString(), tools.isEmpty() ? "no tool named" : String.join(", ", tools));
        local.maidbrain.mind.MindTrace.guard(cb, maid, "in a chat reply: not shown, not kept; you were told", tools, text);
        if (!(maid.level() instanceof ServerLevel level)) return;
        level.getServer().execute(() -> {
            maid.getChatBubbleManager().removeChatBubble(bubbleId);
            ReportTriggers.report(maid, KIND, ReportText.tr(tools.isEmpty() ? "maidbrain.report.tool_text" : "maidbrain.report.tool_text.named",
                    String.join(", ", tools)));
        });
    }

    /** Takes replies that were tool-call markup out of her TLM history (server thread); how many. */
    public static int scrub(EntityMaid maid) {
        var deque = maid.getAiChatManager().getHistory().getDeque();
        int before = deque.size();
        deque.removeIf(m -> m.role() == Role.ASSISTANT && found(m.message()));
        int removed = before - deque.size();
        if (removed > 0) {
            MaidBrain.LOG.info("Maid Brain: took {} tool call(s) written out as text out of {}'s chat history", removed, maid.getName().getString());
        }
        return removed;
    }

    /** For tests: a history entry as TLM stores her reply. */
    static LLMMessage reply(EntityMaid maid, String text) {
        return LLMMessage.assistantChat(maid, text);
    }
}
