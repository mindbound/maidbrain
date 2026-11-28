import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Experiment A: NAL as a calculus with a fixed control.
 *
 * Truth values and truth functions follow P. Wang, Non-Axiomatic Logic, 2nd edition (2026), Appendix C.
 * What is fixed here, and is not NARS, is the control: two hand-written patterns decide which premises meet.
 *   1. "Who could have caused this?"  comparison (place, then what the cause needs), revision, analogy.
 *   2. "What follows what?"           temporal induction with anticipation, then deduction.
 * Usage: java NalA.java scenario.txt [more.txt ...]     (prints one line per conclusion)
 */
public class NalA {

    /** Evidential horizon, the book's k. */
    static final double K = 1.0;
    /** Confidence of something she perceived directly (Narsese's default for input judgments). */
    static final double SEEN = 0.9;
    /** How fast a sighting of a creature's place goes stale: the unit of Fprj, in ticks (10 seconds). */
    static final double TAU_PLACE = 200;
    /** How fast "it was holding that" goes stale, in ticks (a minute). */
    static final double TAU_HOLDING = 1200;
    /** A second event counts as following the first within this many ticks. */
    static final double FOLLOWS_WITHIN = 100;
    /** She says a conclusion from this expectation up; from PROBABLY up she drops the "could". */
    static final double SAY = 0.6, PROBABLY = 0.75;

    record Truth(double f, double c) {
        double w() { return K * c / (1 - c); }
        double wPlus() { return w() * f; }
        /** Fexp. */
        double e() { return c * (f - 0.5) + 0.5; }
        static Truth ofEvidence(double wPlus, double w) {
            return w <= 0 ? null : new Truth(wPlus / w, w / (w + K));
        }
        /** Frev: evidence from separate sources adds up. */
        static Truth revision(Truth a, Truth b) {
            if (a == null) return b;
            if (b == null) return a;
            return ofEvidence(a.wPlus() + b.wPlus(), a.w() + b.w());
        }
        /** Fded. */
        static Truth deduction(Truth a, Truth b) {
            return new Truth(a.f * b.f, a.f * b.f * a.c * b.c);
        }
        /** Fana: a is the inheritance, b the similarity. */
        static Truth analogy(Truth a, Truth b) {
            return new Truth(a.f * b.f, b.f * a.c * b.c);
        }
        /** Fcom. */
        static Truth comparison(Truth a, Truth b) {
            double or = 1 - (1 - a.f) * (1 - b.f);
            return ofEvidence(a.f * b.f * a.c * b.c, or * a.c * b.c);
        }
        /** Find, as one observed succession: a is the earlier event, b the later one. */
        static Truth induction(Truth a, Truth b) {
            return ofEvidence(a.f * b.f * a.c * b.c, a.f * a.c * b.c);
        }
        /** Fprj with the question asked about now: d = 1 / (1 + v), v in units of tau. */
        Truth projected(double ticks, double tau) {
            return new Truth(f, c / (1 + Math.abs(ticks) / tau));
        }
        @Override public String toString() {
            return String.format(Locale.ROOT, "f=%.2f c=%.2f e=%.2f", f, c, e());
        }
    }

    record Seen(double t, String who, String place, String holding) {}
    record Heard(double t, String sound, String place) {}
    record Event(double t, String name) {}

    /** What a sound needs of whoever made it. The whole of her "knowledge" in this experiment. */
    static final Map<String, String> NEEDS = Map.of("gunshot", "armed");

    static boolean isGun(String item) {
        return item != null && (item.contains("revolver") || item.contains("gun") || item.contains("rifle"));
    }

    final Map<String, String> kinds = new LinkedHashMap<>();
    final List<Seen> seen = new ArrayList<>();
    final List<Heard> heard = new ArrayList<>();
    final List<Event> events = new ArrayList<>();
    final List<String> out = new ArrayList<>();
    final Map<String, Boolean> expect = new LinkedHashMap<>();
    final Map<String, Double> said = new LinkedHashMap<>();

    /** Pattern 1. For a sound heard at a place: every creature she has in mind, as a possible source. */
    void whoCaused(double now, String sound) {
        Heard h = null;
        for (Heard x : heard) if (x.sound.equals(sound) && x.t <= now) h = x;
        if (h == null) { out.add("  nothing heard"); return; }
        Truth sourceThere = new Truth(1, SEEN);
        Truth sourceDid = new Truth(1, SEEN);
        String need = NEEDS.get(sound);
        record Cand(String who, Truth same, Truth did, String why) {}
        List<Cand> cands = new ArrayList<>();
        for (String who : kinds.keySet()) {
            Seen last = null, lastHolding = null;
            for (Seen s : seen) {
                if (!s.who.equals(who) || s.t > h.t) continue;
                last = s;
                if (s.holding != null) lastHolding = s;
            }
            if (last == null) continue;
            // Was it where the sound came from? Her last sighting, projected to the time of the sound.
            Truth there = new Truth(last.place.equals(h.place) ? 1 : 0, SEEN).projected(h.t - last.t, TAU_PLACE);
            Truth same = Truth.comparison(there, sourceThere);
            String why = (last.place.equals(h.place) ? "seen there " : "seen at " + last.place + " ")
                    + (int) (h.t - last.t) + " ticks before";
            // Does it have what the cause needs? Evidence of its own, so it is revised in.
            if (need != null) {
                Truth has = null;
                if ("animal".equals(kinds.get(who))) { has = new Truth(0, SEEN); why += "; an animal"; }
                else if (lastHolding != null) {
                    has = new Truth(isGun(lastHolding.holding) ? 1 : 0, SEEN).projected(h.t - lastHolding.t, TAU_HOLDING);
                    why += "; held " + lastHolding.holding;
                }
                if (has != null) same = Truth.revision(same, Truth.comparison(has, new Truth(1, SEEN)));
            }
            cands.add(new Cand(who, same, Truth.analogy(sourceDid, same), why));
        }
        cands.sort(Comparator.comparingDouble((Cand c) -> -c.did.e()));
        // Not NAL: one sound has one source, so with two or more candidates nobody is "probably" it.
        long rivals = cands.stream().filter(c -> c.did.e() >= SAY).count();
        boolean any = false;
        for (Cand c : cands) {
            String words = c.did.e() >= PROBABLY && rivals < 2 ? "probably " + c.who : c.did.e() >= SAY ? c.who + " could be" : "(not said)";
            out.add(String.format(Locale.ROOT, "  %-10s did it: %s   same as the source: %s   %s   [%s]", c.who, c.did, c.same, words, c.why));
            said.put(c.who, c.did.e());
            any |= c.did.e() >= SAY;
        }
        if (!any) out.add("  says: someone she didn't see");
    }

    /** Pattern 2. What has followed this event before, and how reliably. */
    void whatFollows(double now, String name) {
        Map<String, double[]> evidence = new LinkedHashMap<>();   // later event -> {w+, w}
        Truth occurred = new Truth(1, SEEN);
        Truth one = Truth.induction(occurred, occurred);
        for (int i = 0; i < events.size(); i++) {
            Event a = events.get(i);
            if (!a.name.equals(name) || a.t >= now) continue;
            Map<String, Boolean> followed = new LinkedHashMap<>();
            for (Event b : events) if (b.t > a.t && b.t <= a.t + FOLLOWS_WITHIN && !b.name.equals(name)) followed.put(b.name, true);
            for (String b : followed.keySet()) {
                double[] ev = evidence.computeIfAbsent(b, k -> new double[2]);
                ev[0] += one.wPlus(); ev[1] += one.w();
            }
            // Anticipation: what had followed before and didn't this time counts against it.
            for (Map.Entry<String, double[]> en : evidence.entrySet())
                if (!followed.containsKey(en.getKey())) en.getValue()[1] += one.w();
        }
        if (evidence.isEmpty()) { out.add("  nothing has followed " + name + " before"); return; }
        for (Map.Entry<String, double[]> en : evidence.entrySet()) {
            Truth rule = Truth.ofEvidence(en.getValue()[0], en.getValue()[1]);
            Truth next = Truth.deduction(occurred, rule);
            String words = next.e() >= PROBABLY ? "expects " + en.getKey() : next.e() >= SAY ? en.getKey() + " may follow" : "(not said)";
            out.add(String.format(Locale.ROOT, "  %s =/> %s: %s   %s now: %s   %s", name, en.getKey(), rule, en.getKey(), next, words));
            said.put(en.getKey(), next.e());
        }
    }

    void run(Path file) throws IOException {
        out.add(file.getFileName().toString());
        for (String raw : Files.readAllLines(file)) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] p = line.split("\\s+");
            switch (p[0]) {
                case "kind" -> kinds.put(p[1], p[2]);
                case "seen" -> seen.add(new Seen(Double.parseDouble(p[1]), p[2], p[4], p.length > 6 ? p[6] : null));
                case "heard" -> heard.add(new Heard(Double.parseDouble(p[1]), p[2], p[4]));
                case "event" -> events.add(new Event(Double.parseDouble(p[1]), p[2]));
                case "ask" -> {
                    if (p[2].equals("who")) whoCaused(Double.parseDouble(p[1]), p[3]);
                    else whatFollows(Double.parseDouble(p[1]), p[3]);
                }
                case "expect" -> expect.put(p[1], p[2].equals("said"));
                default -> throw new IOException("unknown line: " + line);
            }
        }
        int ok = 0;
        for (Map.Entry<String, Boolean> en : expect.entrySet()) {
            boolean was = said.getOrDefault(en.getKey(), 0.5) >= SAY;
            if (was == en.getValue()) ok++;
            else out.add("  MISSED: " + en.getKey() + " expected " + (en.getValue() ? "said" : "unsaid"));
        }
        out.add("  expectations met: " + ok + " of " + expect.size());
    }

    public static void main(String[] args) throws IOException {
        long t0 = System.nanoTime();
        for (String a : args) {
            NalA n = new NalA();
            n.run(Path.of(a));
            n.out.forEach(System.out::println);
        }
        System.out.printf(Locale.ROOT, "(%.1f ms for %d scenarios, JVM start not counted)%n", (System.nanoTime() - t0) / 1e6, args.length);
    }
}
