package local.maidbrain.sim;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * M1's stand-in numbers: round figures, set from outside, the same every time. The simulator runs on them before it
 * has learned anything, and the record falls back on them where no line says anything.
 */
public final class StandIn implements Numbers {
    public double ticksABlock = 3.0;
    public int ticksABox = 20, lookAround = 60, between = 1, workFirst = 20, workNext = 10;
    public final Map<String, Double> gain = new LinkedHashMap<>();

    @Override
    public int walk(Random r, String from, String to, double blocks) {
        return (int) Math.round(blocks * ticksABlock);
    }

    @Override
    public String walkFails(Random r, String from, String to) {
        return null;
    }

    @Override
    public int boxes(Random r, String op, String place, int opened) {
        return Math.max(1, opened) * ticksABox;
    }

    @Override
    public int lookAround(Random r) {
        return lookAround;
    }

    @Override
    public int between(Random r, String after) {
        return between;
    }

    @Override
    public int workFirst(Random r, String task, String place) {
        return workFirst;
    }

    @Override
    public double workNext(Random r, String task, String place, double spread) {
        return workNext;
    }

    @Override
    public Map<String, Integer> workGain(Random r, String task, String place, String term) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, Double> g : gain.entrySet()) {
            int whole = (int) Math.floor(g.getValue());
            out.put(g.getKey(), whole + (r.nextDouble() < g.getValue() - whole ? 1 : 0));
        }
        return out;
    }

    @Override
    public double chanceContainers(String place) {
        return 0.5;
    }

    @Override
    public double chanceFinds(String place, String item) {
        return 0.5;
    }

    @Override
    public double ripeningAtWork(Random r, String place, String term) {
        return -1;
    }

    @Override
    public String likelyId(String place, String item, java.util.List<String> ids) {
        return ids.get(0);
    }

    @Override
    public double[] growth(Random r, String place, String term) {
        return new double[] {0, 0};
    }

    @Override
    public double changeRate(Random r, String place) {
        return -1;
    }
}
