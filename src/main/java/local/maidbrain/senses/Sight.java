package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a maid actually sees (roadmap step 8, layer 1; first used by the look-around, 0.11.0): living things and things
 * on the ground, only
 * <ul>
 * <li>within her field of view (from her eyes along where she looks: a centre where she can tell what it is, a side
 * where she only notices something), </li>
 * <li>with a clear line from her eyes to some part of it (rays to its head, middle and feet through the game's
 * <em>visual</em> block shapes: glass, panes and iron bars are see-through, solid blocks and leaves aren't),</li>
 * <li>near enough for its size, the light where it is, the weather, and how well it hides (sneaking, invisibility; the
 * game's own visibility factor).</li>
 * </ul>
 * Starting values, to tune by play: see the {@code senses} settings.
 */
public final class Sight {
    // 0.18.0: the smallest angular size she notices (0.015 rad, about 0.9°: a 0.7-block chicken at 47 blocks, an item
    // at 17) and the light at which the dark stops shortening her sight (8) are SightTuning's, as are range and angles.
    /** Light below which a place is "dim" in words. */
    static final int FULL_LIGHT = 8;
    /** Through water she sees this far at most. */
    static final double WATER = 10;

    private Sight() {}

    public enum Where { CENTRE, SIDE }

    /**
     * One thing she saw: what it is to her ({@code what}: "a Husk", "Bob, your master", "someone", "3 Bread on the
     * ground"), how far, where (relative to her), whether she could tell what it was, and what she noticed it doing.
     */
    public record Seen(Entity entity, UUID id, String what, String kind, double distance, Vec3 at, Where where, boolean recognised,
                       boolean moving, boolean hostile, @Nullable String doing, @Nullable String hand) {
        public Seen(Entity entity, UUID id, String what, String kind, double distance, Vec3 at, Where where, boolean recognised,
                    boolean moving, boolean hostile, @Nullable String doing) {
            this(entity, id, what, kind, distance, at, where, recognised, moving, hostile, doing, null);
        }
    }

    /**
     * 0.23.0: what it holds in its main hand, as she saw it: the item's id, "" for an empty hand she made out, or null
     * when she couldn't make the hand out (not made out itself, or beyond {@link #handReach}).
     */
    @Nullable
    static String hand(EntityMaid maid, Entity e, double dist, boolean recognised) {
        if (!recognised || !(e instanceof LivingEntity le) || e instanceof ArmorStand) return null;
        if (dist > handReach(maid, e)) return null;
        net.minecraft.world.item.ItemStack s = le.getMainHandItem();
        return s.isEmpty() ? "" : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    /** 0.23.0: how far she makes out what it holds: {@code sight tune hand} in good light, shortened as her sight is. */
    public static double handReach(EntityMaid maid, Entity e) {
        double r = SightTuning.get(SightTuning.Key.HAND) * lightFactor(maid, e);
        if (maid.level().canSeeSky(e.blockPosition())) r *= Weather.visibility(maid);
        if (e instanceof LivingEntity le) r *= le.getVisibilityPercent(maid);
        if (maid.isUnderWater() || e.isUnderWater()) r = Math.min(r, WATER);
        if (maid.hasEffect(MobEffects.BLINDNESS) || maid.hasEffect(MobEffects.DARKNESS)) r = Math.min(r, 3);
        return r;
    }

    /** 0.23.0: beyond her reach because of the dark (it would be within it in full light), or just too far. */
    static String farOrDark(EntityMaid maid, Entity e, double dist, double reach) {
        double lf = lightFactor(maid, e);
        return lf < 1 && reach > 0 && dist <= reach / lf ? "dark" : "far";
    }

    /** One glance: what she sees now, looking along {@code yaw}/{@code pitch} (degrees, the game's own); remembered (0.20.0). */
    public static List<Seen> glance(EntityMaid maid, float yaw, float pitch) {
        return glance(maid, yaw, pitch, false, null);
    }

    /** 0.20.0: one creature in a glance, for the ray visualiser: its box and what came of it. */
    public record Look(AABB box, Status status) {}

    /** MADE_OUT: seen in the centre near enough to tell; NOTICED: seen but not made out; FAR, DARK: beyond her reach for its size or the light; HIDDEN: no clear line; RECENT: seen a moment ago where it still is (no lines); BUDGET: left for her next glance. */
    public enum Status { MADE_OUT, NOTICED, FAR, HIDDEN, RECENT, BUDGET }

    /** A passive glance gives lines to at most this many creatures' points (each up to 3). */
    static final int PASSIVE_LINES = 48;
    /**
     * A creature seen this recently, still within {@link #STILL} of where she last looked at it, isn't given lines again
     * (passive glances).
     */
    static final long RECHECK = 20;
    /**
     * 0.23.3: half a block from where she last gave it lines (before 0.23.3, a block from where her memory had it, and the
     * shortcut moved her memory to where it really was: one walking 2 blocks a second, a block a glance, was now and then
     * "seen" behind a wall; Planner's scripted scenes).
     */
    static final double STILL = 0.5;
    /**
     * 0.23.0: but only while her last full look at it (with a clear line) is this recent (ticks): before, a creature that
     * stayed put was never looked at again and stayed in sight behind a door closed after (found building the recording).
     * Public for the self-test's cost comparison.
     */
    public static long reline = 60;

    static long glances, glanceNanos, lines, seenCount, inView, skipped;

    /**
     * One glance; {@code passive} (her half-second glance, 0.20.0): a creature seen a moment ago where it still is
     * counts as seen without lines, and lines are capped, nearest first. What she sees goes into her creature memory.
     */
    public static List<Seen> glance(EntityMaid maid, float yaw, float pitch, boolean passive, @Nullable List<Look> trace) {
        Level level = maid.level();
        if (maid.isSleeping()) return List.of();
        long t0 = System.nanoTime();
        long now = level.getGameTime();
        Vec3 eye = maid.getEyePosition();
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        double range = SightTuning.range();
        double centre = SightTuning.centre(), side = SightTuning.side();
        List<Entity> found = level.getEntities(maid, new AABB(eye, eye).inflate(range), Sight::candidate);
        if (found.size() > 1) found.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(eye)));
        List<Seen> out = new ArrayList<>();
        Tracks.Store mem = Tracks.of(maid);
        int[] used = {0};
        // 0.23.0: for a recording, why each one she didn't see this time wasn't seen, and the ones seen without lines
        boolean rec = level instanceof net.minecraft.server.level.ServerLevel && Recorder.on(maid);
        Map<UUID, String> why = rec ? new java.util.HashMap<>() : null;
        java.util.Set<UUID> fresh = rec ? new java.util.HashSet<>() : null;
        for (Entity e : found) {
            Vec3 c = e.getBoundingBox().getCenter();
            double dist = eye.distanceTo(c);
            if (dist > range) {
                if (rec) why.put(e.getUUID(), "far");
                continue;
            }
            double angle = Math.acos(Math.max(-1, Math.min(1, look.dot(c.subtract(eye).normalize()))));
            if (angle > side) {
                if (rec) why.put(e.getUUID(), "turned");
                continue;
            }
            double reach = reach(maid, e);
            if (reach <= 0 || dist > reach) {
                if (trace != null && reach > 0) trace.add(new Look(e.getBoundingBox(), Status.FAR));
                if (rec) why.put(e.getUUID(), farOrDark(maid, e, dist, reach));
                continue;
            }
            Where where;
            if (angle <= centre) where = Where.CENTRE;
            else if (dist <= reach * 0.5) where = Where.SIDE;
            else {
                if (rec) why.put(e.getUUID(), farOrDark(maid, e, dist, reach * 0.5)); // at the side, too far for it
                continue;
            }
            if (passive) inView++;
            boolean recognised = where == Where.CENTRE && dist <= reach * 0.75;
            Tracks.Track tr = passive ? mem.get(e.getUUID()) : null;
            if (tr != null && tr.sightings > 0 && now - tr.last <= RECHECK && tr.linedAt != null && tr.linedAt.distanceToSqr(e.position()) < STILL * STILL
                    && (tr.madeOut || !recognised) && now - tr.lined <= reline && now >= tr.lined) {
                skipped++;
                if (rec) fresh.add(e.getUUID());
                if (trace != null) trace.add(new Look(e.getBoundingBox(), Status.RECENT));
                Tracks.refresh(tr, e, now); // no words needed: nobody reads a passive glance's list
                continue;
            }
            if (passive && used[0] >= PASSIVE_LINES) {
                if (trace != null) trace.add(new Look(e.getBoundingBox(), Status.BUDGET));
                if (rec) why.put(e.getUUID(), "budget"); // not looked at this time: no miss
                continue;
            }
            if (!clear(level, maid, eye, e, used)) {
                if (trace != null) trace.add(new Look(e.getBoundingBox(), Status.HIDDEN));
                if (rec) {
                    why.put(e.getUUID(), "hidden");
                    if (Recorder.wantsCover(maid, e.getUUID())) Recorder.cover(maid, e.getUUID(), Recorder.cover(level, maid, eye, e)); // 0.23.4
                }
                continue;
            }
            if (trace != null) trace.add(new Look(e.getBoundingBox(), recognised ? Status.MADE_OUT : Status.NOTICED));
            out.add(seen(maid, e, dist, where, recognised));
        }
        if (level instanceof net.minecraft.server.level.ServerLevel) for (Seen s : out) Tracks.saw(maid, s, now);
        if (rec) Recorder.glanced(maid, out, fresh, why, now);
        if (passive) {
            glances++;
            lines += used[0];
            seenCount += out.size();
            glanceNanos += System.nanoTime() - t0;
            if (Math.floorMod(now + maid.getId(), 600) == 0) Tracks.prune(maid, now);
        }
        return out;
    }

    /** "131 glances, 0.020 ms each, 3.1 lines, 4.2 in view, 2.0 not looked at again" (the memory command). */
    public static String stats() {
        if (glances == 0) return "no creature glances yet";
        java.util.Locale r = java.util.Locale.ROOT;
        return glances + " creature glances, " + String.format(r, "%.3f", glanceNanos / 1e6 / glances) + " ms each, "
                + String.format(r, "%.1f", lines / (double) glances) + " lines, " + String.format(r, "%.1f", inView / (double) glances) + " in view, "
                + String.format(r, "%.1f", skipped / (double) glances) + " not looked at again";
    }

    public static void resetStats() {
        glances = glanceNanos = lines = seenCount = inView = skipped = 0;
    }

    /** Average ms per passive creature glance so far (tests). */
    public static double msEach() {
        return glances == 0 ? 0 : glanceNanos / 1e6 / glances;
    }

    /**
     * A look all round: four glances a quarter turn apart, starting where she faces; for each thing, the best look she
     * got (seen in the centre beats the side). The errand step turns her head for each; the tool does it at once.
     */
    public static List<Seen> lookAround(EntityMaid maid) {
        Map<UUID, Seen> best = new LinkedHashMap<>();
        float start = maid.getYHeadRot();
        for (int k = 0; k < 4; k++) merge(best, glance(maid, start + 90 * k, 0));
        return sorted(best.values());
    }

    /** Adds what one glance saw, keeping the better look at each thing. */
    public static void merge(Map<UUID, Seen> best, List<Seen> glance) {
        for (Seen s : glance) {
            Seen old = best.get(s.id());
            if (old == null || (s.recognised() && !old.recognised()) || (s.recognised() == old.recognised() && s.distance() < old.distance())) best.put(s.id(), s);
        }
    }

    public static List<Seen> sorted(java.util.Collection<Seen> all) {
        List<Seen> out = new ArrayList<>(all);
        out.sort(Comparator.comparing((Seen s) -> !s.hostile()).thenComparingDouble(Seen::distance));
        return out;
    }

    static boolean candidate(Entity e) {
        if (e.isRemoved() || e.isSpectator()) return false;
        if (e instanceof ItemEntity) return true;
        return e instanceof LivingEntity le && le.isAlive() && !(e instanceof ArmorStand);
    }

    /** How far she could see this thing at best, before her field of view and what's in between. */
    public static double reach(EntityMaid maid, Entity e) {
        Level level = maid.level();
        double r = SightTuning.range();
        r *= lightFactor(maid, e);
        if (level.canSeeSky(e.blockPosition())) r *= Weather.visibility(maid); // 0.17.1: her weather; 0.20.0: the cached visibility, as blocks read it
        double size = Math.max(e.getBbHeight(), e.getBbWidth());
        r = Math.min(r, size / SightTuning.angle());
        if (e instanceof LivingEntity le) r *= le.getVisibilityPercent(maid);
        if (maid.isUnderWater() || e.isUnderWater()) r = Math.min(r, WATER);
        if (maid.hasEffect(MobEffects.BLINDNESS) || maid.hasEffect(MobEffects.DARKNESS)) r = Math.min(r, 3);
        return r;
    }

    /** 1 in good light; less in the dark (light at the thing; burning or glowing things light themselves). */
    static double lightFactor(EntityMaid maid, Entity e) {
        if (maid.hasEffect(MobEffects.NIGHT_VISION) || e.isOnFire() || e.isCurrentlyGlowing()) return 1;
        int light = light(maid.level(), BlockPos.containing(e.getBoundingBox().getCenter()));
        return lightFactor(light);
    }

    /** 1 at or above the full light; below, the light over it, not under a tenth. */
    public static double lightFactor(int light) {
        int full = SightTuning.fullLight();
        return light >= full ? 1 : Math.max(0.1, light / (double) full);
    }

    /** The light at a spot, as the game reckons it now (block light, or sky light darkened by night and weather). */
    public static int light(Level level, BlockPos pos) {
        return level.getMaxLocalRawBrightness(pos);
    }

    /** A clear line from her eyes to its head, middle or feet ({@code used}: lines counted). */
    static boolean clear(Level level, EntityMaid maid, Vec3 eye, Entity e, int[] used) {
        AABB bb = e.getBoundingBox();
        Vec3 mid = bb.getCenter();
        Vec3[] points = e instanceof ItemEntity ? new Vec3[]{mid}
                : new Vec3[]{e.getEyePosition(), mid, new Vec3(mid.x, bb.minY + Math.min(0.2, bb.getYsize() / 4), mid.z)};
        for (Vec3 p : points) {
            used[0]++;
            if (level.clip(new ClipContext(eye, p, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, maid)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private static Seen seen(EntityMaid maid, Entity e, double dist, Where where, boolean recognised) {
        LivingEntity master = maid.getOwner();
        boolean moving = e.getDeltaMovement().horizontalDistanceSqr() > 0.0004 || e.position().distanceToSqr(e.xo, e.yo, e.zo) > 0.0004;
        boolean hostile = e instanceof Enemy;
        String kind = kind(e);
        String what;
        if (!recognised) {
            what = kind;
        } else if (e instanceof ItemEntity item) {
            var st = item.getItem();
            what = (dist <= 8 ? st.getCount() + " " : "") + st.getHoverName().getString() + " on the ground";
        } else if (master != null && e == master) {
            what = "your master (" + e.getName().getString() + ")";
        } else if (e instanceof Player p) {
            what = p.getName().getString();
        } else if (e instanceof EntityMaid other) {
            what = other.getName().getString() + ", a maid";
        } else {
            String type = e.getType().getDescription().getString();
            what = e.hasCustomName() && dist <= 16 ? e.getCustomName().getString() + " (a " + type + ")" : "a " + type;
        }
        String doing = null;
        if (recognised && e instanceof LivingEntity le && le.isSleeping()) doing = "asleep";
        else if (recognised && e instanceof Mob mob && mob.getTarget() != null) {
            if (mob.getTarget() == maid) doing = "coming at you";
            else if (master != null && mob.getTarget() == master) doing = "after your master";
            else if (mob.getTarget() instanceof EntityMaid) doing = "after a maid";
            else doing = "after " + mob.getTarget().getName().getString();
        } else if (moving && !(e instanceof ItemEntity)) doing = "moving";
        return new Seen(e, e.getUUID(), what, kind, dist, e.position(), where, recognised, moving, hostile && recognised, doing,
                hand(maid, e, dist, recognised));
    }

    /** What she can tell of it without making it out: someone, an animal or creature, something on the ground. */
    static String kind(Entity e) {
        if (e instanceof ItemEntity) return "something on the ground";
        if (e.getBbHeight() >= 1.4 && e.getBbWidth() <= 0.8) return "someone";
        return "an animal or creature";
    }

    /** "north-east" from her to there (the game's north is -z). */
    public static String direction(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        if (dx * dx + dz * dz < 1) return "right here";
        String[] dirs = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        double deg = Math.toDegrees(Math.atan2(-dx, dz)); // 0 = south, 90 = west, like the game's yaw
        int i = (int) Math.floorMod(Math.round(deg / 45.0), 8);
        return dirs[i];
    }

    /**
     * 0.21.4: what she saw, as told to her master in a report: "your master (Bob) 2 blocks north-west" → "you 2 blocks
     * north-west", "after your master" → "after you", "coming at you" → "coming at her", "right by you" → "right by
     * her"; "(good light)" and "(fair light)" left out (dim light and dark stay: they say why she may have missed
     * something). Also for {@link BlockWords} ("above you") and {@link PlaceLook}.
     */
    public static String forMaster(String herWords) {
        String s = herWords.replaceAll("\\b(at|by|above|below|hit) you\\b", "$1 her");
        s = s.replaceAll("\\byour master \\([^)]*\\)", "you").replaceAll("\\byour master\\b", "you");
        s = s.replaceAll(" \\((?:good|fair) light\\)", "").replaceAll("\\((?:good|fair) light, ", "(");
        return s;
    }

    /** "dark", "dim light", "fair light", "good light": the light where she stands, in words. */
    public static String lightWords(int light) {
        return light < 4 ? "dark" : light < FULL_LIGHT ? "dim light" : light < 12 ? "fair light" : "good light";
    }

    /**
     * In words, grouped (the same thing in about the same place once, with how many): "a Husk 10 blocks east, coming
     * at you; 2 Cows 18 blocks north-west; something on the ground 15 blocks south".
     */
    public static String describe(EntityMaid maid, List<Seen> seen, int max) {
        Vec3 from = maid.position();
        record Group(String what, String dir, long dist, String doing, int n, boolean recognised) {}
        Map<String, Group> groups = new LinkedHashMap<>();
        for (Seen s : seen) {
            String dir = direction(from, s.at());
            long d = s.distance() < 8 ? Math.max(1, Math.round(s.distance())) : Math.round(s.distance() / 5.0) * 5; // near: exact; farther: to 5
            String height = s.at().y - from.y > 4 ? " above you" : from.y - s.at().y > 4 ? " below you" : "";
            String key = s.what() + "|" + dir + "|" + d + "|" + s.doing() + "|" + height;
            Group g = groups.get(key);
            groups.put(key, new Group(s.what(), dir + height, d, s.doing(), g == null ? 1 : g.n() + 1, s.recognised()));
        }
        List<String> parts = new ArrayList<>();
        for (Group g : groups.values()) {
            if (parts.size() >= max) {
                parts.add("and more");
                break;
            }
            String what = g.n() == 1 ? g.what() : several(g.what(), g.n());
            String where = g.dir().equals("right here") ? "right by you" : (g.dist() < 8 ? g.dist() + (g.dist() == 1 ? " block " : " blocks ") : "about " + g.dist() + " blocks ") + g.dir();
            parts.add(what + " " + where + (g.doing() == null ? "" : ", " + g.doing()) + (g.recognised() ? "" : " (too far or dark to make out)"));
        }
        return String.join("; ", parts);
    }

    /** "2 Cow" (her way with counts, as "12 Iron Ingot"), "3 figures", "some Bread on the ground". */
    static String several(String what, int n) {
        return switch (what) {
            case "someone" -> n + " figures";
            case "an animal or creature" -> n + " animals or creatures";
            case "something on the ground" -> n + " things on the ground";
            default -> what.endsWith(" on the ground") ? "some " + what.replaceFirst("^\\d+ ", "") : n + " " + what.replaceFirst("^an? ", "");
        };
    }

    /** The whole answer: where she is, how light it is, and what she saw (or that she saw nothing). */
    public static String report(EntityMaid maid, List<Seen> seen) {
        int light = light(maid.level(), BlockPos.containing(maid.getEyePosition()));
        Weather.Here w = Weather.here(maid);
        String l = lightWords(light) + (w.sky() && (w.fall() != Weather.Fall.NONE || w.fog()) ? ", " + w.kind() : "");
        if (seen.isEmpty()) return "nothing living and nothing on the ground in sight (" + l + ")";
        return describe(maid, seen, 12) + " (" + l + ")";
    }
}
