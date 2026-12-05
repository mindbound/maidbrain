package local.maidbrain.sim;

import java.util.LinkedHashMap;
import java.util.Map;

/** M1's stand-in numbers: round figures, set from outside, so that the simulator runs before it has learned anything. */
public final class StandIn implements Numbers {
    public double ticksABlock = 3.0;
    public int ticksABox = 20, lookAround = 60, between = 1, workFirst = 20, workNext = 10;
    public final Map<String, Double> gain = new LinkedHashMap<>();

    @Override
    public int walk(String from, String to, double blocks) {
        return (int) Math.round(blocks * ticksABlock);
    }

    @Override
    public int boxes(String place, int opened) {
        return Math.max(1, opened) * ticksABox;
    }

    @Override
    public int lookAround() {
        return lookAround;
    }

    @Override
    public int between() {
        return between;
    }

    @Override
    public int workFirst(String task, String place) {
        return workFirst;
    }

    @Override
    public int workNext(String task, String place) {
        return workNext;
    }

    @Override
    public Map<String, Double> workGain(String task, String place) {
        return gain;
    }
}
