package local.maidbrain.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * How often something happens for each tick it could (a crop moving on a stage, a container changed by someone
 * else), learned as counts over the ticks watched and kept by level as {@link Mix} keeps values. A level starts
 * from half an event at the rate of the level above it; its weight is how likely it made the narrowest level's
 * own counts, each from what was known before it.
 */
public final class Rate {
    record Obs(long seq, double events, double ticks) {}

    public final String name;
    /** The rate the widest level starts from, worth half an event: a stand-in that the first counts outweigh. */
    final double start;
    static final double HALF = 0.5;
    private final Map<String, List<Obs>> by = new HashMap<>();

    public Rate(String name, double start) {
        this.name = name;
        this.start = start;
    }

    public void add(long seq, double events, double ticks, String... keys) {
        if (ticks <= 0) return;
        Obs o = new Obs(seq, events, ticks);
        for (String k : keys) if (k != null) by.computeIfAbsent(k, x -> new ArrayList<>()).add(o);
    }

    public Iterable<String> keys() {
        return new java.util.TreeSet<>(by.keySet());
    }

    /** Each level's events and ticks from before {@code seq}, as the two numbers of its gamma: [level][shape, rate]. */
    private double[][] levels(List<List<Obs>> chain, long seq) {
        double[][] g = new double[chain.size()][2];
        double above = start;
        for (int i = chain.size() - 1; i >= 0; i--) {
            double events = 0, ticks = 0;
            for (Obs o : chain.get(i)) {
                if (o.seq >= seq) continue;
                events += o.events;
                ticks += o.ticks;
            }
            g[i][0] = HALF + events;
            g[i][1] = HALF / above + ticks;
            above = g[i][0] / g[i][1];
        }
        return g;
    }

    public Pred of(String... keys) {
        List<String> names = new ArrayList<>();
        List<List<Obs>> chain = new ArrayList<>();
        for (String k : keys) {
            if (k == null) continue;
            names.add(k);
            chain.add(by.getOrDefault(k, List.of()));
        }
        int n = chain.size(), a = 0;
        while (a < n && chain.get(a).isEmpty()) a++;
        double[] weight = new double[n];
        double[][] now = levels(chain, Long.MAX_VALUE);
        double events = 0, ticks = 0;
        if (a == n) return new Pred(new double[][] {{HALF, HALF / start}}, new double[] {1}, new String[] {"(nothing on record)"}, 0, 0, true);
        double[] log = new double[n];
        for (Obs o : chain.get(a)) {
            double[][] g = levels(chain, o.seq);
            for (int i = a; i < n; i++) {
                double sh = g[i][0], rt = g[i][1];
                log[i] += Gamma.log(sh + o.events) - Gamma.log(sh) - Gamma.log(o.events + 1)
                        + sh * Math.log(rt / (rt + o.ticks)) + o.events * Math.log(o.ticks / (rt + o.ticks));
            }
            events += o.events;
            ticks += o.ticks;
        }
        double top = Double.NEGATIVE_INFINITY, sum = 0;
        for (int i = a; i < n; i++) top = Math.max(top, log[i]);
        for (int i = a; i < n; i++) sum += weight[i] = Math.exp(log[i] - top);
        for (int i = a; i < n; i++) weight[i] /= sum;
        return new Pred(now, weight, names.toArray(String[]::new), events, ticks, a > 0 || weight[0] < 0.5);
    }

    /** An answer: each level's gamma and weight; the narrowest level's own events and ticks; thin as in {@link Mix}. */
    public record Pred(double[][] gamma, double[] weights, String[] keys, double events, double ticks, boolean thin) {
        public double mean() {
            double m = 0;
            for (int i = 0; i < weights.length; i++) m += weights[i] * gamma[i][0] / gamma[i][1];
            return m;
        }

        public double draw(Random r) {
            double u = r.nextDouble(), run = 0;
            int pick = weights.length - 1;
            for (int i = 0; i < weights.length; i++) {
                run += weights[i];
                if (run >= u) {
                    pick = i;
                    break;
                }
            }
            return Gamma.draw(r, gamma[pick][0]) / gamma[pick][1];
        }

        /** The rate below which it lies with this chance, from draws. */
        public double quantile(double p) {
            Random r = new Random(11);
            double[] d = new double[2001];
            for (int i = 0; i < d.length; i++) d[i] = draw(r);
            java.util.Arrays.sort(d);
            return d[(int) Math.round(p * (d.length - 1))];
        }
    }

    /** The gamma function's logarithm and a gamma draw: the two things a rate needs that Java does not have. */
    static final class Gamma {
        private static final double[] C = {76.18009172947146, -86.50532032941677, 24.01409824083091, -1.231739572450155,
                0.1208650973866179e-2, -0.5395239384953e-5};

        static double log(double x) {
            double y = x, t = x + 5.5, s = 1.000000000190015;
            t -= (x + 0.5) * Math.log(t);
            for (double c : C) s += c / ++y;
            return -t + Math.log(2.5066282746310005 * s / x);
        }

        /** Marsaglia and Tsang's way, at rate 1. */
        static double draw(Random r, double shape) {
            if (shape < 1) return draw(r, shape + 1) * Math.pow(r.nextDouble(), 1 / shape);
            double d = shape - 1.0 / 3, c = 1 / Math.sqrt(9 * d);
            while (true) {
                double x = r.nextGaussian(), v = 1 + c * x;
                if (v <= 0) continue;
                v = v * v * v;
                double u = r.nextDouble();
                if (Math.log(u) < 0.5 * x * x + d - d * v + d * Math.log(v)) return d * v;
            }
        }
    }
}
