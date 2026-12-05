package local.maidbrain.sim;

import local.maidbrain.routine.Interp;
import local.maidbrain.routine.Spec;

/**
 * The routine language's sensors, answered from what she believes at the simulated tick. Each restates the game's
 * own answer (`routines/GameWorld`'s Env); weather, season, her master and hostiles are held as the run began.
 */
public final class SimEnv implements Interp.Env {
    private final SimRun run;

    SimEnv(SimRun run) {
        this.run = run;
    }

    private Beliefs b() {
        return run.b;
    }

    @Override
    public double inBag(String item) {
        return b().inBag(item);
    }

    @Override
    public double inContainers(String item, String place) {
        Beliefs.Place p = b().place(place);
        if (p == null) return 0;
        int n = 0;
        for (String id : b().ids(item)) n += p.in.getOrDefault(id, 0);
        return n;
    }

    @Override
    public double hostilesInSight() {
        return b().hostiles;
    }

    @Override
    public double health() {
        return b().hp;
    }

    @Override
    public double food() {
        return b().food;
    }

    @Override
    public double time() {
        return Math.floorMod(b().dayTime + run.t + 6000, 24000) / 1000.0;
    }

    @Override
    public boolean raining() {
        return b().raining;
    }

    @Override
    public String season() {
        return b().season;
    }

    @Override
    public boolean masterNear() {
        return b().masterNear;
    }

    @Override
    public boolean placeExists(String place) {
        return b().place(place) != null;
    }

    @Override
    public double favorability() {
        return b().favorability;
    }

    @Override
    public boolean containersKnown(String place) {
        Beliefs.Place p = b().place(place);
        return p != null && p.known > 0;
    }

    @Override
    public double lookedInAgo(String place) {
        Beliefs.Place p = b().place(place);
        if (p == null || p.known <= 0 || p.lookedAt < 0) return Spec.NEVER;
        return Math.max(0, b().tick + run.t - p.lookedAt) / 1000.0;
    }

    @Override
    public double roomAt(String item, String place) {
        Beliefs.Place p = b().place(place);
        if (p == null) return 0;
        double n = 0;
        for (String id : b().ids(item)) n = Math.max(n, p.room.getOrDefault(id, 0));
        return n;
    }

    @Override
    public double ripeAt(String place) {
        Beliefs.Place p = b().place(place);
        return p == null ? 0 : p.ripe();
    }

    @Override
    public double cropsAt(String place) {
        Beliefs.Place p = b().place(place);
        return p == null ? 0 : p.total();
    }

    @Override
    public double cropsSeenAgo(String place) {
        Beliefs.Place p = b().place(place);
        if (p == null || p.crops == null || p.cropsAt < 0) return Spec.NEVER;
        return Math.max(0, b().tick + run.t - p.cropsAt) / 1000.0;
    }
}
