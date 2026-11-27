package local.maidbrain.journal;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.context.MaidContext;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Her journal in TLM's {@code <context>} block, in every message: the whole journal while it fits in
 * {@code journal.contextChars}; past that, the entries that best match the message she's answering, her newest ones,
 * her latest diary and her most important ones, in that order until the room is used, then shown oldest first. The
 * message comes from TLM's {@code UserPromptContexts.addContext}, which builds the block around it (see
 * {@code UserPromptContextsMixin}).
 */
public final class JournalContext {
    public static final String CATEGORY = "maidbrain_journal";
    /** The message the context is being built for, while TLM builds it (same thread). */
    public static final ThreadLocal<String> MESSAGE = new ThreadLocal<>();

    private JournalContext() {}

    public static void register(GameContextRegister register) {
        if (!MaidBrainConfig.JOURNAL.get() || MaidBrainConfig.JOURNAL_CONTEXT_CHARS.get() <= 0) return;
        register.registerCategory(CATEGORY, "Her journal: her own notes of what she was told, saw, felt and thought", true);
        register.registerContext(CATEGORY, MaidContext.item("maidbrain_journal", "From her journal", JournalContext::value));
    }

    static String value(EntityMaid maid) {
        MinecraftServer server = maid.getServer();
        if (server == null) return "unknown";
        return block(Journal.entries(server, maid.getUUID()), Journal.today(server), MESSAGE.get(), MaidBrainConfig.JOURNAL_CONTEXT_CHARS.get(),
                MaidBrainConfig.JOURNAL_CONTEXT_NEWEST.get(), MaidBrainConfig.JOURNAL_CONTEXT_MATCHES.get(), MaidBrainConfig.JOURNAL_CONTEXT_IMPORTANT.get());
    }

    /** The block for these entries; public for the self-test. */
    public static String block(List<Journal.Entry> all, long today, @Nullable String message, int budget, int newest, int matches, int important) {
        if (all.isEmpty()) return "empty so far (today is day " + today + "; write what's worth keeping with journal_write)";
        List<String> lines = new ArrayList<>(all.size());
        int total = 0;
        for (Journal.Entry e : all) {
            String l = JournalText.line(e, e.source().equals(Journal.SENSOR));
            lines.add(l);
            total += l.length() + 3;
        }
        StringBuilder sb = new StringBuilder();
        if (total <= budget) {
            sb.append("all ").append(all.size()).append(" entries, oldest first; today is day ").append(today);
            for (String l : lines) sb.append("\n  - ").append(l);
            return sb.toString();
        }

        // Too long: pick by priority until the room is used.
        LinkedHashSet<Integer> picked = new LinkedHashSet<>();
        int[] used = {0};
        java.util.function.IntPredicate take = i -> {
            if (picked.contains(i)) return true;
            int len = lines.get(i).length() + 3;
            if (used[0] + len > budget) return false;
            picked.add(i);
            used[0] += len;
            return true;
        };
        if (message != null && matches > 0) {
            for (JournalText.Hit h : JournalText.search(all, message, matches)) take.test(all.indexOf(h.entry()));
        }
        for (int i = all.size() - 1, k = 0; i >= 0 && k < newest; i--, k++) take.test(i);
        for (int i = all.size() - 1; i >= 0; i--) {
            if (all.get(i).isDiary()) {
                take.test(i);
                break;
            }
        }
        List<Integer> byImportance = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) if (all.get(i).importance() >= 4) byImportance.add(i);
        byImportance.sort(Comparator.<Integer>comparingInt(i -> all.get(i).importance()).reversed().thenComparing(Comparator.reverseOrder()));
        for (int k = 0; k < byImportance.size() && k < important; k++) take.test(byImportance.get(k));

        List<Integer> shown = new ArrayList<>(picked);
        shown.sort(Comparator.naturalOrder());
        sb.append(shown.size()).append(" of ").append(all.size())
                .append(" entries (those matching this message, the newest, the most important), oldest first; find others with journal_search; today is day ")
                .append(today);
        for (int i : shown) sb.append("\n  - ").append(lines.get(i));
        return sb.toString();
    }

    /** For the self-test: what TLM's context would hold for her with this message. */
    public static String forMessage(EntityMaid maid, String message) {
        MESSAGE.set(message);
        try {
            return value(maid);
        } finally {
            MESSAGE.remove();
        }
    }
}
