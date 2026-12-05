package local.maidbrain.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * One quantity learned from her lines (the design's section 8): every value is kept under a key at each level,
 * narrowest first, and a question is answered by the levels mixed by their record.
 *
 * <p>A level says what its own past values said, each with a little room around it, and gives the share of one
 * more value to the level above it (at the top: to a wide guess). A level's weight is how likely it made the
 * narrowest level's own values, each from what was known before it. For yes and no this is the
 * Krichevsky-Trofimov estimate at each level, mixed as context-tree weighting mixes them.
 *
 * <p>A value can come with up to two scales. A level whose key begins with "=" says its values as they were seen,
 * whatever is asked about (a route's ticks as last time); one whose key begins with "~" says them by the second
 * scale (a walk's ticks for each tick the pathfinder said), and is left out when the question has no second scale;
 * any other level says them by the first (her pace over this distance).
 *
 * <p>Nothing here knows what a quantity means. The room around a value ({@code abs}, {@code rel}) is how alike two
 * values have to be to count as the same; it is a setting of the learning, not a fact about the world.
 */
public final class Mix {
    public enum Base { LOG_UNIFORM, GEOMETRIC, COIN }

    /** A value as it was seen, with the scales it was seen at (the second 0 when it had none). */
    record Obs(long seq, double x, double s, double s2) {}

    /** A level's values with how it says them: as seen (0), by the first scale (1) or by the second (2). */
    private record Level(List<Obs> obs, int by) {
        double at(Obs o, double s, double s2) {
            return by == 0 ? o.x : by == 1 ? o.x / o.s * s : o.x / o.s2 * s2;
        }
    }

    public record Atom(double x, double w) {}

    public final String name;
    final double abs, rel;
    final Base base;
    static final double ALPHA = 1.0, LO = 0.5, HI = 100_000;
    private final Map<String, List<Obs>> by = new HashMap<>();

    public Mix(String name, double abs, double rel, Base base) {
        this.name = name;
        this.abs = abs;
        this.rel = rel;
        this.base = base;
    }

    /** One value seen: {@code v} at scale {@code s} (what is said for another scale is v times that scale). A null key: no such level here. */
    public void add(long seq, double v, double s, String... keys) {
        add(seq, v * s, s, 0, keys);
    }

    /** One value seen as it was, with both its scales; a level by the second scale gets it only when it has one. */
    public void add(long seq, double x, double s, double s2, String... keys) {
        Obs o = new Obs(seq, x, s, s2);
        for (String k : keys) if (k != null && (s2 > 0 || !k.startsWith("~"))) by.computeIfAbsent(k, y -> new ArrayList<>()).add(o);
    }

    public int count(String key) {
        List<Obs> l = by.get(key);
        return l == null ? 0 : l.size();
    }

    public Iterable<String> keys() {
        return new java.util.TreeSet<>(by.keySet());
    }

    /** The middle scale of a key's values (for a walk: the distance it was usually walked over). */
    public double scale(String key) {
        List<Obs> l = by.get(key);
        if (l == null || l.isEmpty()) return 1;
        double[] s = l.stream().mapToDouble(Obs::s).sorted().toArray();
        return s[s.length / 2];
    }

    private boolean exact() {
        return abs <= 0 && rel <= 0;
    }

    private double width(double centre) {
        return Math.max(abs, rel * Math.abs(centre));
    }

    private double kernel(double x, double centre) {
        if (exact()) return Math.abs(x - centre) < 1e-9 ? 1 : 0;
        double w = width(centre), z = (x - centre) / w;
        return Math.exp(-0.5 * z * z) / (w * 2.5066282746310002);
    }

    private double wide(double x) {
        return switch (base) {
            case COIN -> 0.5;
            case GEOMETRIC -> Math.pow(0.5, Math.max(0, Math.round(x)) + 1);
            case LOG_UNIFORM -> 1 / (Math.max(LO, x) * Math.log(HI / LO));
        };
    }

    /** What the levels from {@code from} up said of x at scale s, from the values before {@code seq}; one figure a level. */
    private double[] said(List<Level> chain, int from, double x, double s, double s2, long seq) {
        double[] d = new double[chain.size()];
        double above = wide(x);
        for (int i = chain.size() - 1; i >= from; i--) {
            double sum = 0;
            int m = 0;
            for (Obs o : chain.get(i).obs) {
                if (o.seq >= seq) continue;
                if (chain.get(i).by == 2 && s2 <= 0) continue;
                sum += kernel(x, chain.get(i).at(o, s, s2));
                m++;
            }
            above = d[i] = (sum + ALPHA * above) / (m + ALPHA);
        }
        return d;
    }

    /** What is said for these keys, narrowest first, at this scale. */
    public Pred of(double s, String... keys) {
        return of(s, 0, keys);
    }

    public Pred of(double s, double s2, String... keys) {
        List<String> names = new ArrayList<>();
        List<Level> chain = new ArrayList<>();
        for (String k : keys) {
            if (k == null || (k.startsWith("~") && s2 <= 0)) continue;
            names.add(k);
            chain.add(new Level(by.getOrDefault(k, List.of()), k.startsWith("=") ? 0 : k.startsWith("~") ? 2 : 1));
        }
        int n = chain.size(), a = 0;
        while (a < n && chain.get(a).obs.isEmpty()) a++;
        double[] weight = new double[n];
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) counts[i] = chain.get(i).obs.size();
        List<Atom> atoms = new ArrayList<>();
        if (a == n) return new Pred(this, atoms, 1, names.toArray(String[]::new), weight, counts, a, new double[n]);
        double[] log = new double[n];
        for (Obs o : chain.get(a).obs) {
            double[] d = said(chain, a, o.x, o.s, o.s2, o.seq);
            for (int i = a; i < n; i++) log[i] += Math.log(Math.max(d[i], 1e-300));
        }
        double top = Double.NEGATIVE_INFINITY, sum = 0;
        for (int i = a; i < n; i++) top = Math.max(top, log[i]);
        for (int i = a; i < n; i++) sum += weight[i] = Math.exp(log[i] - top);
        for (int i = a; i < n; i++) weight[i] /= sum;
        double pass = 0;
        double[] own = new double[n];
        for (int i = a; i < n; i++) {
            double mass = weight[i] + pass;
            int m = chain.get(i).obs.size();
            if (m == 0) {
                pass = mass;
                continue;
            }
            double each = mass / (m + ALPHA);
            for (Obs o : chain.get(i).obs) atoms.add(new Atom(chain.get(i).at(o, s, s2), each));
            own[i] = each * m;
            pass = mass * ALPHA / (m + ALPHA);
        }
        atoms.sort(Comparator.comparingDouble(Atom::x));
        return new Pred(this, atoms, pass, names.toArray(String[]::new), weight, counts, a, own);
    }

    /**
     * An answer: the values it could be with their shares, the share nothing on record speaks for ({@code wide}),
     * each level's weight and count, the narrowest level that had values, and the share that rests on each level's
     * own values.
     */
    public record Pred(Mix of, List<Atom> atoms, double wide, String[] keys, double[] weights, int[] counts, int first, double[] own) {
        public boolean none() {
            return atoms.isEmpty();
        }

        /** Thin: most of it rests on levels wider than the question's own, which are the first {@code levels} of its keys. */
        public boolean thin(int levels) {
            double share = 0;
            for (int i = 0; i < Math.min(levels, own.length); i++) share += own[i];
            return share < 0.5;
        }

        public boolean thin() {
            return thin(1);
        }

        /** The level that carries the most weight, as an index into {@code keys}; -1 with nothing on record. */
        public int level() {
            int best = -1;
            for (int i = 0; i < weights.length; i++) if (weights[i] > 0 && (best < 0 || weights[i] > weights[best])) best = i;
            return best;
        }

        /** The value it lies below with this chance: each value on record counted with the room around it. */
        public double quantile(double p) {
            if (atoms.isEmpty()) return Double.NaN;
            double total = 0, run = 0;
            for (Atom x : atoms) total += x.w;
            if (of.exact()) {
                for (Atom x : atoms) {
                    run += x.w;
                    if (run >= p * total - 1e-12) return x.x;
                }
                return atoms.get(atoms.size() - 1).x;
            }
            double lo = atoms.get(0).x - 4 * of.width(atoms.get(0).x), hi = atoms.get(atoms.size() - 1).x + 4 * of.width(atoms.get(atoms.size() - 1).x);
            for (int k = 0; k < 50; k++) {
                double mid = (lo + hi) / 2, below = 0;
                for (Atom x : atoms) below += x.w * phi((mid - x.x) / of.width(x.x));
                if (below < p * total) lo = mid;
                else hi = mid;
            }
            return Math.max(0, (lo + hi) / 2);
        }

        /** The normal curve's share below z (Abramowitz and Stegun 26.2.17). */
        private static double phi(double z) {
            double t = 1 / (1 + 0.2316419 * Math.abs(z));
            double tail = Math.exp(-0.5 * z * z) / 2.5066282746310002 * t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
            return z >= 0 ? 1 - tail : tail;
        }

        public double middle() {
            return quantile(0.5);
        }

        public double mean() {
            double total = 0, sum = 0;
            for (Atom x : atoms) {
                total += x.w;
                sum += x.w * x.x;
            }
            return total > 0 ? sum / total : Double.NaN;
        }

        /** The share of the value 1 (for yes and no), the wide share counted as half. */
        public double chance() {
            double yes = 0, total = wide;
            for (Atom x : atoms) {
                total += x.w;
                if (x.x > 0.5) yes += x.w;
            }
            return total > 0 ? (yes + wide * 0.5) / total : 0.5;
        }

        /** One value drawn. What nothing on record speaks for is drawn far around a value that is on record. */
        public double draw(Random r) {
            if (atoms.isEmpty()) return Double.NaN;
            double total = wide, u, run = 0;
            for (Atom x : atoms) total += x.w;
            u = r.nextDouble() * total;
            boolean far = u < wide;
            if (far) u = wide + r.nextDouble() * (total - wide);
            run = wide;
            Atom pick = atoms.get(atoms.size() - 1);
            for (Atom x : atoms) {
                run += x.w;
                if (run >= u) {
                    pick = x;
                    break;
                }
            }
            double x = pick.x;
            if (of.base == Base.COIN) return far ? (r.nextBoolean() ? 1 : 0) : x;
            if (of.exact()) return x;
            if (far) x = x > 0 ? x * Math.exp(0.5 * r.nextGaussian()) : Math.abs(r.nextGaussian());
            else x += of.width(pick.x) * r.nextGaussian();
            return Math.max(0, x);
        }
    }
}
