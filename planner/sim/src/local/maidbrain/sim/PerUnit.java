package local.maidbrain.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * How much of something a unit of work brings (an item gained for each crop cut), learned from totals: a line says
 * what a whole step gained and over how many units. Kept by level and mixed by record as {@link Mix} is. A level
 * starts from one unit at the level above's figure; the widest from one a unit.
 */
public final class PerUnit {
    record Obs(long seq, double gain, double units) {}

    public final String name;
    private final Map<String, List<Obs>> by = new HashMap<>();

    public PerUnit(String name) {
        this.name = name;
    }

    public void add(long seq, double gain, double units, String... keys) {
        if (units <= 0) return;
        Obs o = new Obs(seq, gain, units);
        for (String k : keys) if (k != null) by.computeIfAbsent(k, x -> new ArrayList<>()).add(o);
    }

    public Iterable<String> keys() {
        return new java.util.TreeSet<>(by.keySet());
    }

    /** Each level from before {@code seq}: [level][a unit's mean, a unit's variance, units seen]. */
    private double[][] levels(List<List<Obs>> chain, long seq) {
        double[][] g = new double[chain.size()][3];
        double mean = 1, var = 1;
        for (int i = chain.size() - 1; i >= 0; i--) {
            double gain = 0, units = 0;
            int n = 0;
            for (Obs o : chain.get(i)) {
                if (o.seq >= seq) continue;
                gain += o.gain;
                units += o.units;
                n++;
            }
            double m = (gain + mean) / (units + 1), sq = var;
            for (Obs o : chain.get(i)) if (o.seq < seq) sq += (o.gain - m * o.units) * (o.gain - m * o.units) / o.units;
            mean = g[i][0] = m;
            var = g[i][1] = sq / (n + 1);
            g[i][2] = units;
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
        if (a == n) return new Pred(new double[][] {{1, 1, 0}}, new double[] {1}, new String[] {"(nothing on record)"}, true);
        double[] weight = new double[n], log = new double[n];
        for (Obs o : chain.get(a)) {
            double[][] g = levels(chain, o.seq);
            for (int i = a; i < n; i++) {
                // a whole step's gain: units times the mean, as wide as the units' own spread, what is not yet known of
                // the mean, and the rounding to whole things
                double v = g[i][1] * o.units + o.units * o.units * g[i][1] / (g[i][2] + 1) + 1.0 / 12, z = o.gain - g[i][0] * o.units;
                log[i] += -0.5 * z * z / v - 0.5 * Math.log(2 * Math.PI * v);
            }
        }
        double top = Double.NEGATIVE_INFINITY, sum = 0;
        for (int i = a; i < n; i++) top = Math.max(top, log[i]);
        for (int i = a; i < n; i++) sum += weight[i] = Math.exp(log[i] - top);
        for (int i = a; i < n; i++) weight[i] /= sum;
        return new Pred(levels(chain, Long.MAX_VALUE), weight, names.toArray(String[]::new), a > 0 || weight[0] < 0.5);
    }

    public record Pred(double[][] levels, double[] weights, String[] keys, boolean thin) {
        public double mean() {
            double m = 0;
            for (int i = 0; i < weights.length; i++) m += weights[i] * levels[i][0];
            return m;
        }

        public double spread() {
            double v = 0;
            for (int i = 0; i < weights.length; i++) v += weights[i] * levels[i][1];
            return Math.sqrt(v);
        }

        /** What one unit brings, as a whole number. */
        public int draw(Random r) {
            double u = r.nextDouble(), run = 0;
            int pick = weights.length - 1;
            for (int i = 0; i < weights.length; i++) {
                run += weights[i];
                if (run >= u) {
                    pick = i;
                    break;
                }
            }
            // a whole number with this mean, and this spread where it is more than rounding gives by itself: the unit's
            // own figure is drawn first (a gamma, so that it is never below nothing), then rounded up or down by its fraction
            double mean = levels[pick][0], part = mean - Math.floor(mean), extra = levels[pick][1] - part * (1 - part);
            double y = mean <= 0 ? 0 : extra <= 1e-9 ? mean : Rate.Gamma.draw(r, mean * mean / extra) * extra / mean;
            return (int) Math.floor(y) + (r.nextDouble() < y - Math.floor(y) ? 1 : 0);
        }
    }
}
