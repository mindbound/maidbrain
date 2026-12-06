package local.maidbrain.sim;

import java.util.Map;
import java.util.Random;

/**
 * The numbers a step model needs. None of them is written into a model: M1 handed in stand-ins ({@link StandIn}),
 * and from M2 on they are the record's ({@link Record}), learned from her outcome log and drawn afresh for each try.
 */
public interface Numbers {
    /** Ticks of a walk: the places it runs between ("" where she is at none) and the distance in blocks. */
    int walk(Random r, String from, String to, double blocks);

    /** Whether a walk there fails this time: the why key, or null when she arrives. */
    String walkFails(Random r, String from, String to);

    /** Ticks at a place's containers for a take, a store or a look in; {@code opened} below 1 when it cannot be said how many she opens. */
    int boxes(Random r, String op, String place, int opened);

    int lookAround(Random r);

    /** Ticks our runner spends between one action's end and the next one's start, after this kind of step. */
    int between(Random r, String after);

    /** Work as: ticks until the first thing is done. */
    int workFirst(Random r, String task, String place);

    /** Work as: ticks from one thing done to the next, for one stretch of work. */
    double workNext(Random r, String task, String place, double spread);

    /** Work as: what one thing done (a crop cut) gains, by item id. */
    Map<String, Integer> workGain(Random r, String task, String place, String term);

    /** The chance that a place where she remembers no container has one. */
    double chanceContainers(String place);

    /** The chance that a Take finds an item at a place where she does not believe there is any. */
    double chanceFinds(String place, String item);

    /** Of the ids a name stands for, the one she has most often got there under that name; the first when she never has. */
    String likelyId(String place, String item, java.util.List<String> ids);

    /**
     * How a field there grows in this term of the year, for one try: a crop's chance each tick of moving on a stage,
     * and its chance each tick of turning ripe outright. One of the two is 0; both when nothing says.
     */
    double[] growth(Random r, String place, String term);

    /** A crop's chance, each tick, of turning ripe outright while she works in the field; below 0 when nothing says. */
    double ripeningAtWork(Random r, String place, String term);

    /** A container's chance, each tick, of being changed by someone else; below 0 when nothing says. */
    double changeRate(Random r, String place);
}
