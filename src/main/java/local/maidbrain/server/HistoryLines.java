package local.maidbrain.server;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.response.ResponseChat;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.ToolCall;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import local.maidbrain.net.Payloads;
import local.maidbrain.net.Payloads.Line;
import local.maidbrain.report.ReportStore;
import local.maidbrain.report.ReportWording;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

/**
 * A maid's conversation as the screen shows it, oldest first:
 * <ul>
 *   <li>TLM's history as TLM's own history screen shows it ({@code HistoryAIChatScreen.transformMessage} in 1.5.3): the
 *       player's messages, her replies (the chat text, without the TTS part) and, for a tool call, the tools' names.
 *       TLM keeps up to 512 messages per maid, saved with her;</li>
 *   <li>with Maid Self-Talk installed, the lines of its archive (self-talk, welcome greetings, maid-to-maid chat), merged
 *       in by the running order Self-Talk shares with TLM's messages, as Self-Talk's own history screen does;</li>
 *   <li>Maid Brain's reports about her (kept for her owner), placed by game time, each followed by her own words for it
 *       when the LLM worded it (a MAID line tagged {@code report}). The event and her words that Maid Brain adds to her
 *       TLM history so she remembers them ({@link ReportWording#MARKER}) are not shown again.</li>
 * </ul>
 */
public final class HistoryLines {
    /** Total characters sent for one maid, so a history packet stays well under the 1 MiB payload limit. */
    static final int MAX_CHARS = 150_000;

    private HistoryLines() {}

    public static Collection<LLMMessage> raw(EntityMaid maid) {
        return maid.getAiChatManager().getHistory().getDeque();
    }

    /** A line with its place in Self-Talk's running order (null when unknown). */
    private record Seq(Line line, @Nullable Long seq) {}

    /** Oldest first, at most {@link Payloads#MAX_LINES} lines and {@link #MAX_CHARS} characters (the newest kept). */
    public static List<Line> of(EntityMaid maid) {
        SelfTalkLines.View selfTalk = SelfTalkLines.of(maid);
        List<Seq> tlm = new ArrayList<>();
        // TLM adds new messages at the front of the deque: iterate from the back for oldest first.
        Iterator<LLMMessage> it = maid.getAiChatManager().getHistory().getDeque().descendingIterator();
        boolean hideReply = false;
        while (it.hasNext()) {
            LLMMessage m = it.next();
            if (m.role() == Role.USER && m.message() != null && m.message().startsWith(ReportWording.MARKER)) {
                hideReply = true; // a report she remembers: shown as the report line with her words
                continue;
            }
            if (hideReply && m.role() == Role.ASSISTANT && (m.toolCalls() == null || m.toolCalls().isEmpty())) {
                hideReply = false;
                continue;
            }
            Line line = toLine(m);
            if (line != null) tlm.add(new Seq(line, selfTalk == null ? null : selfTalk.seqOf(m)));
        }

        List<Line> merged = new ArrayList<>(tlm.size());
        if (selfTalk == null) {
            for (Seq s : tlm) merged.add(s.line());
        } else {
            // As Self-Talk's AutonomousChatHistoryView.mergeInto: before each TLM line, the archive lines numbered at or
            // before it; a TLM line without a number counts as newest.
            List<SelfTalkLines.Record> records = selfTalk.records();
            int cursor = 0;
            for (Seq s : tlm) {
                long boundary = s.seq() == null ? Long.MAX_VALUE : s.seq();
                while (cursor < records.size() && records.get(cursor).seq() <= boundary) merged.add(selfLine(records.get(cursor++)));
                merged.add(s.line());
            }
            while (cursor < records.size()) merged.add(selfLine(records.get(cursor++)));
        }

        List<ReportStore.Entry> reports = reports(maid);
        if (!reports.isEmpty()) {
            List<Line> withReports = new ArrayList<>(merged.size() + reports.size());
            int r = 0;
            for (Line l : merged) {
                while (r < reports.size() && reports.get(r).gameTime() < l.gameTime()) addReport(withReports, reports.get(r++));
                withReports.add(l);
            }
            while (r < reports.size()) addReport(withReports, reports.get(r++));
            merged = withReports;
        }

        int from = Math.max(0, merged.size() - Payloads.MAX_LINES);
        int chars = 0;
        for (int i = merged.size() - 1; i >= from; i--) {
            chars += merged.get(i).text().getString().length();
            if (chars > MAX_CHARS) {
                from = i + 1;
                break;
            }
        }
        return List.copyOf(merged.subList(from, merged.size()));
    }

    static List<ReportStore.Entry> reports(EntityMaid maid) {
        UUID owner = maid.getOwnerUUID();
        if (owner == null || !(maid.level() instanceof ServerLevel level)) return List.of();
        return ReportStore.get(level.getServer()).of(owner, maid.getUUID());
    }

    static Line selfLine(SelfTalkLines.Record r) {
        return new Line(Line.Role.SELF, Component.literal(r.text()), r.gameTime(), r.source() + "|" + r.speaker());
    }

    static void addReport(List<Line> out, ReportStore.Entry e) {
        out.add(new Line(Line.Role.REPORT, e.text(), e.gameTime(), e.kind()));
        if (!e.words().isEmpty()) out.add(new Line(Line.Role.MAID, Component.literal(e.words()), e.gameTime(), "report"));
    }

    static Line toLine(LLMMessage m) {
        if (m.role() == Role.USER) {
            return StringUtils.isNotBlank(m.message()) ? new Line(Line.Role.USER, m.message(), m.gameTime()) : null;
        }
        if (m.role() == Role.ASSISTANT) {
            List<ToolCall> calls = m.toolCalls();
            if (calls != null && !calls.isEmpty()) {
                String names = calls.stream()
                        .map(c -> c.getFunction() == null ? null : c.getFunction().getName())
                        .filter(StringUtils::isNotBlank)
                        .distinct()
                        .collect(Collectors.joining(", "));
                return names.isEmpty() ? null : new Line(Line.Role.TOOL, names, m.gameTime());
            }
            if (StringUtils.isNotBlank(m.message())) {
                String chat = new ResponseChat(m.message()).getChatText();
                return StringUtils.isNotBlank(chat) ? new Line(Line.Role.MAID, chat, m.gameTime()) : null;
            }
        }
        // System and tool results aren't shown, as in TLM's history screen.
        return null;
    }

    /**
     * Changes whenever a message is added, removed or replaced (TLM's summary compression, Self-Talk's reordering,
     * clearing), a Self-Talk line is added or hidden, or a report is added: the identities of TLM's messages in order
     * and their count, Self-Talk's archive, the newest report.
     */
    public static long signature(EntityMaid maid) {
        long h = 1;
        int n = 0;
        for (LLMMessage m : maid.getAiChatManager().getHistory().getDeque()) {
            h = h * 31 + System.identityHashCode(Objects.requireNonNull(m));
            n++;
        }
        SelfTalkLines.View selfTalk = SelfTalkLines.of(maid);
        if (selfTalk != null) h = h * 31 + selfTalk.signature();
        List<ReportStore.Entry> reports = reports(maid);
        for (ReportStore.Entry e : reports) h = h * 31 + e.id() * 7 + e.words().length();
        return h * 1_000_003L + n;
    }
}
