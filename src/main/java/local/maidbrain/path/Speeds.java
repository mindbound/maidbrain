package local.maidbrain.path;

/**
 * How long her moves take, in ticks (pathfinder design, section 4): the costs of the search. Measured on the dev server
 * with TLM's own movement (calibration, 2026-11-22): walking 0.379 blocks a tick at an errand's speed modifier (0.6)
 * and 0.610 at getting to safety's (0.8), with her movement speed at 0.7 (the game's default; TLM sets none), so
 * {@code 0.379 * (speed / 0.42)^1.655} blocks a tick for {@code speed} = attribute &times; modifier (faster than the
 * game's movement formula, which says 0.282 and 0.501); a jump onto a block and a step off it about 10 ticks more than
 * walking; a ladder 3.8 ticks a block up and 6.6 down. 0.24.7 (hills, the user's recording of the Lookout route: a
 * hillside of one-block steps took her 69 to 80 ticks more than planned): a jump up a block costs 9.5 ticks over walking
 * (5 before; measured +4.3 to +4.7 a step on dev-server hills with steps every 1, 2 and 4 blocks, and the Lookout
 * hillside pasted from the user's world, 379 ticks against 310 planned, 391 in play), a step down half a block
 * {@link #STEP_DOWN} (+1.6 to +1.7 a step measured; a step up half a block costs nothing more, as measured). Swimming is still an estimate, until her own water movement is
 * measured.
 */
public record Speeds(double walk, double swim, double climbUp, double climbDown, double jump, double enterWater,
                     double exitWater, double door, double damage, int maxAir, int maxFall, double currentFactor) {
    /** Her movement speed attribute when nothing changes it (the game's default; TLM adds none). */
    public static final double BASE_SPEED = 0.7;
    /** Her swimming speed in blocks a second at an errand's pace: an estimate, to calibrate. */
    public static final double SWIM_BPS = 1.8;
    /**
     * How fast a current carries her, as a share of the current's own speed, under her own swimming: 1.05, from
     * Create: Atmospherics' push for a living entity (drag 0.2, grip 0.06) against her water drag (0.8), checked on the
     * dev server with Atmospherics' own river data.
     */
    public static final double CURRENT_FACTOR = 1.05;
    /** 0.24.7: ticks over walking for a step down of a quarter to 0.6 of a block (a slab's edge; measured on dev-server hills). */
    public static final double STEP_DOWN = 1.6;
    /** 0.24.7: ticks over walking for a jump up onto a block (measured; see above). */
    public static final double JUMP = 9.5;

    /** Ticks per block of walking at this movement speed attribute and speed modifier (measured; see above). */
    public static double walkTicks(double attribute, double modifier) {
        double s = attribute * modifier;
        double perTick = 0.379 * Math.pow(s / 0.42, 1.655);
        return 1.0 / Math.max(0.02, perTick);
    }

    /**
     * Her speeds at a caller's speed modifier. {@code health}: her health now, for how far she may drop (one point of
     * damage a block past the safe 3, keeping at least 8 points).
     */
    public static Speeds of(double attribute, double modifier, float health, int maxAirSupply) {
        double walk = walkTicks(attribute, modifier);
        int spare = Math.max(0, (int) Math.floor(health - 8));
        return new Speeds(walk, SWIM_BPS * Math.min(1.6, modifier / 0.6), 3.8, 6.6, JUMP, 4.0, 10.0, 10.0, 40.0,
                maxAirSupply * 2 / 3, Math.min(10, 3 + spare), CURRENT_FACTOR);
    }

    /** The same, swimming at another speed (blocks a second). */
    public Speeds withSwim(double bps) {
        return new Speeds(walk, bps, climbUp, climbDown, jump, enterWater, exitWater, door, damage, maxAir, maxFall, currentFactor);
    }

    /** For tests: an errand's pace, full health, the game's air supply. */
    public static Speeds errand() {
        return of(BASE_SPEED, 0.6, 20, 300);
    }

    /** The fastest she moves, in ticks per block: what the search's estimate uses (it must never overestimate). */
    double fastest(double maxCurrent) {
        double swimFast = 20.0 / (swim + maxCurrent);
        return Math.min(walk, swimFast);
    }

    private static final double[] FALL = new double[64];

    static {
        // ticks to fall n blocks from rest: the game's gravity (0.08 a tick) and drag (0.98)
        double v = 0, y = 0;
        int n = 1, ticks = 0;
        while (n < FALL.length) {
            v = (v - 0.08) * 0.98;
            y += v;
            ticks++;
            while (n < FALL.length && -y >= n) FALL[n++] = ticks;
        }
    }

    /** Ticks to fall {@code blocks} (may be fractional). */
    static double fallTicks(double blocks) {
        if (blocks <= 0) return 0;
        int lo = (int) Math.floor(blocks);
        if (lo >= FALL.length - 1) return FALL[FALL.length - 1];
        double a = FALL[lo], b = FALL[lo + 1];
        return a + (b - a) * (blocks - lo);
    }
}
