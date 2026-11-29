package local.maidbrain.journal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** How journal entries read to her AI, and the keyword search over them. */
public final class JournalText {
    /** Words too common to search by. */
    private static final Set<String> STOP = Set.of(
            "the", "and", "for", "are", "was", "were", "you", "your", "she", "her", "his", "him", "they", "them", "their",
            "this", "that", "these", "those", "with", "from", "into", "about", "what", "when", "where", "which", "who",
            "why", "how", "have", "has", "had", "did", "does", "can", "could", "would", "should", "will", "shall", "not",
            "but", "all", "any", "some", "there", "here", "then", "than", "just", "also", "very", "too", "out", "our",
            "ours", "its", "it's", "i'm", "you're", "don't", "didn't", "remember", "know", "tell", "told", "today",
            "yesterday", "journal", "please", "maid", "master");

    private JournalText() {}

    /** "day 5 18:30, saw: text (at 12 64 -30, the_nether)" — the place only for sensor entries and when asked. */
    public static String line(Journal.Entry e, boolean place) {
        StringBuilder sb = new StringBuilder();
        sb.append("day ").append(e.day()).append(' ').append(e.clock()).append(", ").append(e.kind()).append(": ").append(e.text().replace('\n', ' '));
        if (place && e.pos() != null) {
            sb.append(" (at ").append(e.pos().getX()).append(' ').append(e.pos().getY()).append(' ').append(e.pos().getZ());
            if (e.dim() != null && !e.dim().equals("minecraft:overworld")) sb.append(", ").append(e.dim().replace("minecraft:", ""));
            sb.append(')');
        }
        return sb.toString();
    }

    /** Lower-case words of letters and digits, at least three long, without the common ones; each folded to its stem. */
    public static Set<String> terms(String s) {
        Set<String> out = new LinkedHashSet<>();
        if (s == null) return out;
        for (String w : s.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}']+")) {
            String t = w.replaceAll("^'+|'+$", "");
            if (t.length() < 3 || STOP.contains(t)) continue;
            out.add(stem(t));
        }
        return out;
    }

    /** A rough English stem: enough that "chests" finds "chest" and "mining" finds "mine". */
    static String stem(String w) {
        String t = w.endsWith("'s") ? w.substring(0, w.length() - 2) : w;
        for (String suffix : new String[]{"ing", "ies", "ied", "es", "ed", "ly", "s"}) {
            if (t.length() > suffix.length() + 2 && t.endsWith(suffix)) {
                t = t.substring(0, t.length() - suffix.length());
                if (suffix.equals("ies") || suffix.equals("ied")) t += "y";
                break;
            }
        }
        if (t.length() > 3 && t.endsWith("e")) t = t.substring(0, t.length() - 1);
        return t;
    }

    /** How many of the query's terms the entry has (a term also matches a longer word it starts, or the other way round). */
    public static int matches(Set<String> query, Set<String> entry) {
        int n = 0;
        for (String q : query) {
            if (entry.contains(q)) {
                n++;
                continue;
            }
            for (String e : entry) {
                if (e.startsWith(q) || q.startsWith(e)) {
                    n++;
                    break;
                }
            }
        }
        return n;
    }

    public record Hit(Journal.Entry entry, double score) {}

    /** 0.24.3: an entry is kept only if its words weigh at least this share of the best entry's. */
    static final double KEEP = 0.5;

    /**
     * Entries matching the query, best first, at most {@code limit}. 0.24.3: each of the query's words weighs by how rare it
     * is in her journal (a word in every other entry, "north", says little; "pillager" or "rocks" say a lot), the words
     * together and in order count extra, and an entry is kept only if its words weigh at least half of the best entry's:
     * asked about "pillager rocks north-east", she had twelve entries back, most of them only "north-east" (a golem, a
     * fire, a gunshot), and her AI took "six paces north-west" from one of them (the user's test, 2026-11-29). Then
     * importance and how recent, as before.
     */
    public static List<Hit> search(List<Journal.Entry> entries, String query, int limit) {
        Set<String> q = terms(query);
        List<Hit> hits = new ArrayList<>();
        if (q.isEmpty()) return hits;
        int n = entries.size();
        List<Set<String>> ets = new ArrayList<>(n);
        java.util.Map<String, Integer> df = new java.util.HashMap<>();
        for (Journal.Entry e : entries) {
            Set<String> et = new HashSet<>(terms(e.text()));
            et.add(stem(e.kind()));
            ets.add(et);
            for (String t : q) if (has(t, et)) df.merge(t, 1, Integer::sum);
        }
        java.util.Map<String, Double> w = new java.util.HashMap<>();
        double all = 0;
        for (String t : q) {
            double wt = Math.log(1.0 + (double) n / Math.max(1, df.getOrDefault(t, 0)));
            w.put(t, wt);
            all += wt;
        }
        String phrase = q.size() >= 2 ? words(query) : null;
        double[] match = new double[n];
        double best = 0;
        for (int i = 0; i < n; i++) {
            double m = 0;
            for (String t : q) if (has(t, ets.get(i))) m += w.get(t);
            match[i] = m;
            best = Math.max(best, m);
        }
        if (best <= 0) return hits;
        for (int i = 0; i < n; i++) {
            if (match[i] <= 0 || match[i] < KEEP * best) continue;
            Journal.Entry e = entries.get(i);
            double together = phrase != null && words(e.text()).contains(phrase) ? 0.5 * all : 0;
            double recency = n <= 1 ? 1 : (double) i / (n - 1);
            hits.add(new Hit(e, match[i] + together + e.importance() * 0.1 + recency * 0.2));
        }
        hits.sort(Comparator.comparingDouble(Hit::score).reversed());
        return hits.size() > limit ? new ArrayList<>(hits.subList(0, limit)) : hits;
    }

    /** Whether the entry has the term (or a longer word it starts, or the other way round). */
    static boolean has(String t, Set<String> entry) {
        if (entry.contains(t)) return true;
        for (String e : entry) if (e.startsWith(t) || t.startsWith(e)) return true;
        return false;
    }

    /** Lower-case words of letters and digits, one space between: for the words in order. */
    static String words(String s) {
        return " " + (s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim()) + " ";
    }
}
