package local.maidbrain.path;

/**
 * A {@link Judge} for tests and tools (the self-test, later the path display): its checks, and a readable description of
 * a block as she sees it.
 */
public final class JudgeProbe {
    private final Judge j;

    public JudgeProbe(Terrain t, Traits tr) {
        this.j = new Judge(t, tr);
    }

    public long cell(int x, int y, int z) {
        return j.cell(x, y, z);
    }

    public double floor(int x, int y, int z) {
        return j.floor(x, y, z);
    }

    public boolean water(int x, int y, int z) {
        return j.water(x, y, z);
    }

    public boolean under(int x, int y, int z) {
        return j.under(x, y, z);
    }

    public boolean ladder(int x, int y, int z) {
        return j.ladder(x, y, z);
    }

    /** Direction: 0 north (z-), 1 south (z+), 2 west (x-), 3 east (x+). */
    public boolean crossClear(int ax, int az, int dir, double lo, double hi) {
        return j.crossClear(ax, az, dir, lo, hi);
    }

    public double slow(int x, int y, int z) {
        return Judge.speedFactor(j.cell(x, y, z));
    }

    public boolean unknown(int x, int y, int z) {
        return Judge.has(j.cell(x, y, z), Judge.UNKNOWN);
    }

    public String describe(int x, int y, int z) {
        long c = j.cell(x, y, z);
        StringBuilder b = new StringBuilder(Judge.type(c).name().toLowerCase());
        if (Judge.has(c, Judge.UNKNOWN)) b.append(" unknown");
        if (Judge.has(c, Judge.WATER)) b.append(Judge.has(c, Judge.SOURCE) ? " water(source)" : " water");
        if (Judge.has(c, Judge.FLOW)) b.append(String.format(" current %.2f,%.2f", Judge.flowX(c), Judge.flowZ(c)));
        if (Judge.has(c, Judge.LAVA)) b.append(" lava");
        if (Judge.has(c, Judge.HARMFUL)) b.append(" harmful");
        if (Judge.has(c, Judge.LADDER)) b.append(" ladder");
        if (Judge.has(c, Judge.DOOR)) b.append(Judge.has(c, Judge.OPENS) ? " door(she opens)" : " door");
        if (Judge.has(c, Judge.NO_FLOOR)) b.append(" no-floor");
        if (Judge.has(c, Judge.SLOW)) b.append(String.format(" slow %.2f", Judge.speedFactor(c)));
        if (Judge.has(c, Judge.OUTSIDE)) b.append(" outside-area");
        Shape s = j.shape(x, y, z, c);
        if (!s.centerEmpty()) b.append(String.format(" centre %.2f-%.2f", s.cMin, s.cMax));
        return b.toString();
    }
}
