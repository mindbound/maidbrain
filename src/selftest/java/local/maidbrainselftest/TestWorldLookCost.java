package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import local.maidbrain.senses.BlockSight;
import local.maidbrain.senses.Sight;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Measuring only (2026-12-05, the user's question): what her looking around costs in compute, on the base's ground. At
 * each spot she sits; then fresh look-arounds (each quarter: a fresh block glance and a creature glance, as a routine's
 * Look around or Work as's until look does them, one quarter a tick) and passive block glances, timed one by one.
 */
final class TestWorldLookCost extends TestWorldHarvest {
    static final BlockPos[] SPOTS = {HOME, STORAGE, FIELD, BUNKER, new BlockPos(30, 66, 2), HOME, STORAGE, FIELD, BUNKER, new BlockPos(30, 66, 2)};
    static final String[] NAMES = {"Home", "storage room", "Field", "bunker", "the yard", "Home (2)", "storage room (2)", "Field (2)", "bunker (2)", "the yard (2)"};
    static final int LOOKS = 30, PASSIVE = 150;
    int spot = -1, t;
    final List<Long> qBlock = new ArrayList<>(), qCreature = new ArrayList<>(), look = new ArrayList<>(), passive = new ArrayList<>();
    final List<Long> qLines = new ArrayList<>(), pLines = new ArrayList<>(), qCands = new ArrayList<>(), pCands = new ArrayList<>();
    long cold;

    @Override
    public String name() {
        return "lookcost";
    }

    static long stat(String name) {
        try {
            Field f = BlockSight.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.getLong(null);
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }

    long[] quarter(EntityMaid m, float yaw) {
        long l0 = stat("linesTotal"), c0 = stat("candTotal");
        long a = System.nanoTime();
        BlockSight.glance(m, yaw, 0, true, true, null);
        long b = System.nanoTime();
        Sight.glance(m, yaw, 0);
        long c = System.nanoTime();
        return new long[] {b - a, c - b, stat("linesTotal") - l0, stat("candTotal") - c0};
    }

    static String ms(List<Long> ns) {
        if (ns.isEmpty()) return "-";
        List<Long> s = new ArrayList<>(ns);
        Collections.sort(s);
        return String.format(Locale.ROOT, "median %.3f, p90 %.3f, max %.3f ms", s.get(s.size() / 2) / 1e6, s.get((int) (s.size() * 0.9)) / 1e6, s.getLast() / 1e6);
    }

    static String n(List<Long> v) {
        if (v.isEmpty()) return "-";
        List<Long> s = new ArrayList<>(v);
        Collections.sort(s);
        return s.get(s.size() / 2) + " (max " + s.getLast() + ")";
    }

    @Override
    public boolean tick(ServerLevel level) {
        EntityMaid m = her;
        if (m == null) return true;
        if (spot < 0 || t > 60 + LOOKS * 6 + 10) {
            if (spot >= 0) {
                SelfTest.LOG.info("[LOOKCOST] {}: cold look {} ms; quarter blocks {}, lines {}, in view {}; quarter creatures {}; whole look (4 quarters) {}; passive block glance {}, lines {}, in view {}",
                        NAMES[spot], String.format(Locale.ROOT, "%.3f", cold / 1e6), ms(qBlock), n(qLines), n(qCands), ms(qCreature), ms(look), ms(passive), n(pLines), n(pCands));
            }
            spot++;
            if (spot >= SPOTS.length) {
                SelfTest.LOG.info("[LOOKCOST] done");
                return true;
            }
            t = 0;
            qBlock.clear();
            qCreature.clear();
            look.clear();
            passive.clear();
            qLines.clear();
            pLines.clear();
            qCands.clear();
            pCands.clear();
            BlockPos p = SPOTS[spot];
            m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            m.getNavigation().stop();
            m.setInSittingPose(true);
            return false;
        }
        t++;
        if (t < 60) return false;
        float y0 = m.getYHeadRot();
        if (t == 60) {
            long s = 0;
            for (int k = 0; k < 4; k++) {
                long[] r = quarter(m, y0 + 90 * k);
                s += r[0] + r[1];
            }
            cold = s;
            return false;
        }
        int i = t - 61;
        if (i % 6 == 0 && look.size() < LOOKS) {
            long s = 0;
            for (int k = 0; k < 4; k++) {
                long[] r = quarter(m, y0 + 90 * k);
                qBlock.add(r[0]);
                qCreature.add(r[1]);
                qLines.add(r[2]);
                qCands.add(r[3]);
                s += r[0] + r[1];
            }
            look.add(s);
        } else if (passive.size() < PASSIVE) {
            long l0 = stat("linesTotal"), c0 = stat("candTotal");
            long a = System.nanoTime();
            BlockSight.glance(m, y0 + 37 * i, 0, true, false, null);
            passive.add(System.nanoTime() - a);
            pLines.add(stat("linesTotal") - l0);
            pCands.add(stat("candTotal") - c0);
        }
        return false;
    }
}
