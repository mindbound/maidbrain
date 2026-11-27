package local.maidbrain.journal;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ITool;
import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ToolRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.IntegerParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.ObjectParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.Parameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.StringParameter;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Her AI's journal tools: {@code journal_write} (keep something), {@code journal_search} (find older entries by
 * words, optionally only the last few days) and {@code journal_read} (one day's entries). The logic is in the static
 * methods, the tools only wrap them.
 */
public final class JournalTools {
    /** At most this many entries her AI writes in one day. */
    static final int MAX_WRITES_PER_DAY = 40;
    static final int SEARCH_LIMIT = 12, READ_LIMIT = 60;

    private JournalTools() {}

    public static void register(ToolRegister register) {
        if (!MaidBrainConfig.JOURNAL.get()) return;
        register.register(new Write());
        register.register(new Search());
        register.register(new Read());
    }

    // --- the logic ------------------------------------------------------------------------------------------------

    public static String write(EntityMaid maid, String text, String kind, int importance) {
        MinecraftServer server = maid.getServer();
        if (server == null) return "Your journal isn't at hand.";
        String clean = Journal.clean(text, Journal.MAX_TEXT);
        if (clean.isBlank()) return "Nothing written: the text was empty.";
        String k = kind == null ? "thought" : kind.toLowerCase(Locale.ROOT).trim();
        if (!Journal.ENTRY_KINDS.contains(k)) k = "thought";
        List<Journal.Entry> all = Journal.entries(server, maid.getUUID());
        long today = Journal.today(server);
        String norm = norm(clean);
        int writtenToday = 0;
        for (int i = all.size() - 1; i >= 0 && i >= all.size() - 200; i--) {
            Journal.Entry e = all.get(i);
            if (norm(e.text()).equals(norm)) return "Already in your journal (day " + e.day() + "): " + e.text();
            if (e.day() == today && e.source().equals(Journal.SELF)) writtenToday++;
        }
        if (writtenToday >= MAX_WRITES_PER_DAY) return "Not written: you've already written " + writtenToday + " entries today. Keep the important things.";
        Journal.Entry e = Journal.add(maid, k, Journal.SELF, clean, importance, true);
        return "Written in your journal: day " + e.day() + " " + e.clock() + ", " + e.kind() + ", importance " + e.importance() + ".";
    }

    public static String search(EntityMaid maid, String query, int days) {
        MinecraftServer server = maid.getServer();
        if (server == null) return "Your journal isn't at hand.";
        long today = Journal.today(server);
        List<Journal.Entry> all = Journal.entries(server, maid.getUUID());
        if (days > 0) all = all.stream().filter(e -> e.day() > today - days).toList();
        if (all.isEmpty()) return days > 0 ? "Nothing in your journal from the last " + days + " days (today is day " + today + ")."
                : "Your journal is empty so far.";
        List<JournalText.Hit> hits = JournalText.search(all, query, SEARCH_LIMIT);
        if (hits.isEmpty()) {
            return "Nothing in your journal matches \"" + Journal.clean(query, 100) + "\" (today is day " + today + "; " + all.size()
                    + " entries" + (days > 0 ? " in those days" : "") + "). Try other words, or journal_read for a day.";
        }
        List<Journal.Entry> found = new ArrayList<>(hits.stream().map(JournalText.Hit::entry).toList());
        found.sort(Comparator.comparingInt(Journal.Entry::n));
        StringBuilder sb = new StringBuilder("Today is day ").append(today).append(". ").append(found.size())
                .append(found.size() == 1 ? " entry matches" : " entries match").append(", oldest first:");
        for (Journal.Entry e : found) sb.append("\n- ").append(JournalText.line(e, true));
        return sb.toString();
    }

    public static String read(EntityMaid maid, long day) {
        MinecraftServer server = maid.getServer();
        if (server == null) return "Your journal isn't at hand.";
        long today = Journal.today(server);
        long d = day <= 0 ? today : day;
        List<Journal.Entry> all = Journal.entries(server, maid.getUUID());
        List<Journal.Entry> of = all.stream().filter(e -> e.day() == d).toList();
        if (of.isEmpty()) {
            TreeSet<Long> days = new TreeSet<>();
            for (Journal.Entry e : all) days.add(e.day());
            String recent = days.isEmpty() ? "none yet" : String.join(", ", days.descendingSet().stream().limit(10).map(String::valueOf).toList());
            return "Nothing written on day " + d + " (today is day " + today + "). Days with entries, newest first: " + recent + ".";
        }
        List<Journal.Entry> shown = of.size() > READ_LIMIT ? of.subList(of.size() - READ_LIMIT, of.size()) : of;
        StringBuilder sb = new StringBuilder("Day ").append(d).append(d == today ? " (today)" : "").append(": ").append(of.size())
                .append(of.size() == 1 ? " entry" : " entries").append(shown.size() < of.size() ? ", the last " + shown.size() + " shown" : "").append(':');
        for (Journal.Entry e : shown) sb.append("\n- ").append(JournalText.line(e, true));
        return sb.toString();
    }

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    // --- the tools ------------------------------------------------------------------------------------------------

    public record WriteArgs(String text, String kind, int importance) {}

    public record SearchArgs(String query, int days) {}

    public record ReadArgs(int day) {}

    public static final class Write implements ITool<WriteArgs> {
        public static final String ID = "journal_write";
        private static final Codec<WriteArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("text").forGetter(WriteArgs::text),
                Codec.STRING.optionalFieldOf("kind", "thought").forGetter(WriteArgs::kind),
                Codec.INT.optionalFieldOf("importance", 3).forGetter(WriteArgs::importance)
        ).apply(i, WriteArgs::new));

        @Override public String id() { return ID; }

        @Override
        public String summary(EntityMaid maid) {
            return """
                    Write an entry in your personal journal, to remember it in later days. Use it for what's worth keeping: \
                    what your master tells you to remember or that will matter later (places, where things are, plans, \
                    wishes, names, promises), what you saw or found, what happened to you, how you felt, what you concluded. \
                    Not for small talk, and not for what your journal already holds. One or two sentences in your own words, \
                    first person; say where it is when a place matters. Your master can read your journal.""";
        }

        @Override
        public Parameter parameters(ObjectParameter root, EntityMaid maid) {
            StringParameter kind = StringParameter.create().setDescription("told: heard from someone; saw: noticed around you; happened: to you; felt: your feelings; thought: your own conclusion");
            for (String k : List.of("told", "saw", "happened", "felt", "thought")) kind.addEnumValues(k);
            root.addProperties("text", StringParameter.create().setDescription("The entry, one or two sentences in your own words, first person"));
            root.addProperties("kind", kind, false);
            root.addProperties("importance", IntegerParameter.create().setDescription("1 (trivia) to 5 (vital: danger, a promise, something you must never forget); 3 if unsure"), false);
            return root;
        }

        @Override public Codec<WriteArgs> codec() { return CODEC; }

        @Override
        public LLMCallback onCall(String toolId, WriteArgs a, LLMCallback callback) {
            return callback.addToolResult(write(callback.getMaid(), a.text(), a.kind(), a.importance()), toolId);
        }

        @Override
        public Component invocationSummaryComponent(WriteArgs a) {
            return Component.translatable("maidbrain.journal.tool.write");
        }
    }

    public static final class Search implements ITool<SearchArgs> {
        public static final String ID = "journal_search";
        private static final Codec<SearchArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("query").forGetter(SearchArgs::query),
                Codec.INT.optionalFieldOf("days", 0).forGetter(SearchArgs::days)
        ).apply(i, SearchArgs::new));

        @Override public String id() { return ID; }

        @Override
        public String summary(EntityMaid maid) {
            return "Search your journal for older entries by words (things, places, people, events), when what you need isn't among "
                    + "the entries in your context: where something is, what someone told you, what happened before. Returns the "
                    + "matching entries with their day, time and place.";
        }

        @Override
        public Parameter parameters(ObjectParameter root, EntityMaid maid) {
            root.addProperties("query", StringParameter.create().setDescription("A few words to look for, e.g. \"iron chest\" or \"spore attack river\""));
            root.addProperties("days", IntegerParameter.create().setDescription("Only the last this many days; 0 or leave out for all"), false);
            return root;
        }

        @Override public Codec<SearchArgs> codec() { return CODEC; }

        @Override
        public LLMCallback onCall(String toolId, SearchArgs a, LLMCallback callback) {
            return callback.addToolResult(search(callback.getMaid(), a.query(), a.days()), toolId);
        }

        @Override
        public Component invocationSummaryComponent(SearchArgs a) {
            return Component.translatable("maidbrain.journal.tool.search");
        }
    }

    public static final class Read implements ITool<ReadArgs> {
        public static final String ID = "journal_read";
        private static final Codec<ReadArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("day", 0).forGetter(ReadArgs::day)
        ).apply(i, ReadArgs::new));

        @Override public String id() { return ID; }

        @Override
        public String summary(EntityMaid maid) {
            MinecraftServer server = maid.getServer();
            String today = server == null ? "" : " Today is day " + Journal.today(server) + ".";
            return "Read everything in your journal from one day, including your diary of that day." + today;
        }

        @Override
        public Parameter parameters(ObjectParameter root, EntityMaid maid) {
            root.addProperties("day", IntegerParameter.create().setDescription("The day number; 0 or leave out for today"), false);
            return root;
        }

        @Override public Codec<ReadArgs> codec() { return CODEC; }

        @Override
        public LLMCallback onCall(String toolId, ReadArgs a, LLMCallback callback) {
            return callback.addToolResult(read(callback.getMaid(), a.day()), toolId);
        }

        @Override
        public Component invocationSummaryComponent(ReadArgs a) {
            return Component.translatable("maidbrain.journal.tool.read");
        }
    }
}
