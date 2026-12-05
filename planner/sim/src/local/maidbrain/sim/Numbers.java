package local.maidbrain.sim;

import java.util.Map;

/**
 * The numbers a step model needs. None of them is written into a model: M1 hands in stand-ins ({@link StandIn}), and
 * from M2 on they are the record's, learned from her outcome log.
 */
public interface Numbers {
    /** Ticks of a walk: the places it runs between ("" where she is at none) and the distance in blocks. */
    int walk(String from, String to, double blocks);

    /** Ticks at a place's containers when she opens this many. */
    int boxes(String place, int opened);

    int lookAround();

    /** Ticks our runner spends between one action's end and the next one's start. */
    int between();

    /** Work as: ticks until the first thing is done, and from one to the next. */
    int workFirst(String task, String place);

    int workNext(String task, String place);

    /** Work as: what one thing done (a crop cut) gains, by item id, on average. */
    Map<String, Double> workGain(String task, String place);
}
