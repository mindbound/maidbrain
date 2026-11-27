package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.report.ReportText;
import local.maidbrain.report.ReportTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Getting to safety (0.14.0, roadmap step 4 item 4): a maid who is badly hurt, or outmatched, falls back on her own,
 * whatever her task: to the nearest of her household's safe places, else her home (home area), else her master
 * (following), else away from the danger. It's an errand ({@link WorldTools#SAFETY}): the errand's activity takes over
 * from her work activity, where a task's fighting lives (TLM's attack tasks, the gun tasks of Scorched Guns' maid compat),
 * so her combat task doesn't keep her in the fight; she drops her attack target, and TLM's panic, which would run her
 * from the nearest hostile instead, waits ({@code MaidPanicTaskMixin}). There she recovers (TLM's healing and her own
 * eating run in her core activity, errand or not), then reports and goes back to her usual ways, task unchanged. What
 * she was doing is dropped, not resumed, so she doesn't walk straight back into the fight; the report says what.
 *
 * <p>0.14.1: whatever she's doing, she gets up for it: sitting (her master's order), asleep, on one of TLM's seats or
 * riding something (off it when she safely can: Riding's rules; riding with her master she stays aboard, he's her way
 * out). One her master had sit goes back to where she sat once it's over and sits down again (an errand of its own,
 * {@link WorldTools#SIT_BACK}). Only a lead (TLM's brain doesn't move her then) or no AI keeps her where she is.
 */
public final class Safety {
    /** Her walking speed while falling back (errands: 0.6; TLM's panic: 0.7). */
    static final float SPEED = 0.8F;
    /** How far a flight goes, sideways and up or down, and how many hops at most. */
    static final int FLEE_DISTANCE = 16, FLEE_VERTICAL = 7, FLEE_HOPS = 3;
    /** A spot with danger within this many blocks isn't safe right now. */
    static final double NOT_NEAR = 10;
    /** Whoever hurt her counts for this many ticks. */
    static final int ATTACKER_TICKS = 100;
    /** At most this many flights from a safe place the danger followed her to. */
    static final int MAX_FLIGHTS = 3;
    /** The label of a recovery near her master, and of one where she ran to. */
    static final String MASTER = "your master", AWAY = "where she ran to";
    /** The label of the walk back to where she sat (0.14.1). */
    static final String SEAT = "where she sat";

    /** Per maid: game time before which she doesn't fall back on her own again (after a retreat ended). */
    private static final Map<UUID, Long> NOT_BEFORE = new HashMap<>();

    private Safety() {}

    public static boolean on() {
        return MaidBrainConfig.SAFETY.get() && Errands.available();
    }

    /** On a retreat now. */
    public static boolean retreating(EntityMaid maid) {
        Errand e = Errands.get(maid);
        return e != null && WorldTools.SAFETY.equals(e.kind);
    }

    // --- danger -----------------------------------------------------------------------------------------------------

    /** Why she should fall back: outmatched or badly hurt, the threats near, and whoever hurt her lately. */
    public record Danger(boolean outmatched, List<LivingEntity> threats, @Nullable LivingEntity attacker) {}

    /** A threat: a living hostile (vanilla's {@link Enemy}) or anything after her; never a player, a maid or a household pet. */
    static boolean isThreat(EntityMaid maid, LivingEntity e) {
        if (!e.isAlive() || e == maid || e instanceof Player || e instanceof EntityMaid) return false;
        UUID owner = maid.getOwnerUUID();
        if (e instanceof OwnableEntity o && owner != null && owner.equals(o.getOwnerUUID())) return false;
        if (e instanceof Enemy) return true;
        return e instanceof Mob m && m.getTarget() == maid;
    }

    /** Whoever hurt her in the last five seconds, if it's still alive and not a player. */
    @Nullable
    static LivingEntity recentAttacker(EntityMaid maid) {
        LivingEntity a = maid.getLastHurtByMob();
        if (a == null || !a.isAlive() || a instanceof Player || a instanceof EntityMaid) return null;
        return maid.tickCount - maid.getLastHurtByMobTimestamp() <= ATTACKER_TICKS ? a : null;
    }

    /** 0.20.0: a threat she saw within this many ticks counts as known (she keeps an eye on what she has just seen). */
    static final long KNOWN = 200;

    /**
     * The threats within {@code range} blocks, nearest first, and whoever hurt her lately within twice that. 0.20.0
     * ({@code senses.threatsFromSight}): only those she has seen in the last 10 seconds or felt hit her.
     */
    public static List<LivingEntity> threats(EntityMaid maid, int range) {
        boolean sight = local.maidbrain.senses.Tracks.fromSight(maid);
        long now = maid.level().getGameTime();
        List<LivingEntity> out = new ArrayList<>(maid.level().getEntitiesOfClass(LivingEntity.class, maid.getBoundingBox().inflate(range),
                e -> isThreat(maid, e) && (!sight || local.maidbrain.senses.Tracks.knowsThreat(maid, e.getUUID(), now, KNOWN))
                        && believed(maid, e, sight).distanceToSqr(maid.position()) <= (double) range * range));
        LivingEntity a = recentAttacker(maid);
        if (a != null && !out.contains(a) && a.level() == maid.level() && a.distanceToSqr(maid) <= 4.0 * range * range) out.add(a);
        out.sort(Comparator.comparingDouble(e -> believed(maid, e, sight).distanceToSqr(maid.position())));
        return out;
    }

    /** 0.22.0: where she believes a threat is (heard behind a wall: where she heard it), or where it is (the old scan). */
    static net.minecraft.world.phys.Vec3 believed(EntityMaid maid, LivingEntity e, boolean sight) {
        return sight ? local.maidbrain.senses.Tracks.believed(maid, e) : e.position();
    }

    /** Why she should fall back now, or null: badly hurt with danger near, or outmatched. */
    @Nullable
    public static Danger danger(EntityMaid maid) {
        float max = maid.getMaxHealth(), hp = maid.getHealth();
        if (hp <= 0 || max <= 0) return null;
        if (hp > max * Math.max(MaidBrainConfig.SAFETY_HURT.get(), MaidBrainConfig.SAFETY_OUTMATCHED_HEALTH.get())) return null; // healthy: no search at all
        List<LivingEntity> threats = threats(maid, MaidBrainConfig.SAFETY_RANGE.get());
        if (threats.isEmpty()) return null;
        LivingEntity attacker = recentAttacker(maid);
        if (hp <= max * MaidBrainConfig.SAFETY_HURT.get()) return new Danger(false, threats, attacker);
        boolean sight = local.maidbrain.senses.Tracks.fromSight(maid);
        int close = (int) threats.stream().filter(e -> believed(maid, e, sight).distanceToSqr(maid.position()) <= Math.pow(MaidBrainConfig.SAFETY_RANGE.get(), 2)).count();
        if (hp <= max * MaidBrainConfig.SAFETY_OUTMATCHED_HEALTH.get() && close >= MaidBrainConfig.SAFETY_OUTMATCHED_COUNT.get()) {
            return new Danger(true, threats, attacker);
        }
        return null;
    }

    /** "5/20". */
    static String health(EntityMaid maid) {
        return "%d/%d".formatted((int) Math.ceil(maid.getHealth()), (int) Math.ceil(maid.getMaxHealth()));
    }

    /** "badly hurt (5/20), by Zombie" or "outmatched: 5 hostiles near (3 Zombie, 2 Skeleton), 11/20". */
    static Component why(EntityMaid maid, Danger d) {
        if (d.outmatched()) return ReportText.tr("maidbrain.report.safety.why_outmatched", d.threats().size(), counts(d.threats()), health(maid));
        LivingEntity by = d.attacker() != null ? d.attacker() : d.threats().getFirst();
        return ReportText.tr("maidbrain.report.safety.why_hurt", health(maid), by.getName());
    }

    /** "3 Zombie, 2 Skeleton". */
    static String counts(List<LivingEntity> list) {
        Map<String, Integer> n = new java.util.LinkedHashMap<>();
        for (LivingEntity e : list) n.merge(e.getName().getString(), 1, Integer::sum);
        List<String> parts = new ArrayList<>();
        n.forEach((name, c) -> parts.add(c + " " + name));
        return String.join(", ", parts);
    }

    @Nullable
    static Vec3 centre(List<LivingEntity> list) {
        if (list.isEmpty()) return null;
        double x = 0, y = 0, z = 0;
        for (LivingEntity e : list) {
            x += e.getX();
            y += e.getY();
            z += e.getZ();
        }
        return new Vec3(x / list.size(), y / list.size(), z / list.size());
    }

    // --- every half second (from the errand keeper) -------------------------------------------------------------------

    /**
     * Falls back if she must and may: sitting, asleep or riding too (0.14.1: she gets up for it); not on a lead, riding
     * with her master, or just after a retreat.
     */
    static void check(ServerLevel level, EntityMaid maid, long now) {
        if (!on() || maid.getOwnerUUID() == null || !maid.isAlive() || retreating(maid)) return;
        if (maid.isLeashed() || maid.isNoAi() || ridesWithMaster(maid)) return;
        Long notBefore = NOT_BEFORE.get(maid.getUUID());
        if (notBefore != null && now < notBefore) return;
        Danger d = danger(maid);
        if (d != null) start(maid, d, null); // riding something she can't get off safely just now: she stays on, and tries again
    }

    /** She rides with her master (the same vehicle, his, or him): he's her way out, so she stays aboard. */
    static boolean ridesWithMaster(EntityMaid maid) {
        if (!maid.isPassenger()) return false;
        LivingEntity master = Errands.masterOf.apply(maid);
        return master != null && master.getRootVehicle() == maid.getRootVehicle();
    }

    /**
     * A retreat ended (any way): she doesn't fall back on her own again for a while. Over (done, or given up) with nothing
     * else lined up, and her master had had her sit: back she goes, to sit down there again (0.14.1). Not when it was
     * stopped or she died, nor when her master gave her something else to do meanwhile.
     */
    static void ended(EntityMaid maid, Errand e, Errands.Outcome outcome, boolean more) {
        NOT_BEFORE.put(maid.getUUID(), maid.level().getGameTime() + MaidBrainConfig.SAFETY_COOLDOWN.get() * 20L);
        if (e.sitBack == null || outcome == Errands.Outcome.CANCELLED || more || !maid.isAlive() || maid.isRemoved()) return;
        if (!(maid.level() instanceof ServerLevel level)) return;
        Errand back = new Errand(WorldTools.SIT_BACK, SEAT, new ArrayList<>(List.of(e.sitBack)), level.getGameTime(), maid.isHomeModeEnable());
        Errands.Taken t = Errands.submit(maid, back);
        e.sittingBack = t.how() == Errands.How.STARTED;
        if (!e.sittingBack) local.maidbrain.MaidBrain.LOG.info("Maid Brain: {} doesn't go back to where she sat: {}", maid.getName().getString(), t.detail());
    }

    /** For the self-test. */
    public static void resetCooldowns() {
        NOT_BEFORE.clear();
    }

    /** For the self-test: the half-second check, now. */
    public static void tryNow(EntityMaid maid) {
        if (maid.level() instanceof ServerLevel level) check(level, maid, level.getGameTime());
    }

    /** Where she'd fall back to now: "place bunker", "home", "master" or "away" (the self-test; the Mind tab later). */
    public static String destination(EntityMaid maid) {
        Where w = where(maid, threats(maid, MaidBrainConfig.SAFETY_RANGE.get()));
        return switch (w.to()) {
            case PLACE -> "place " + w.label();
            case HOME -> "home";
            case MASTER -> "master";
            case AWAY -> "away";
        };
    }

    // --- where to -----------------------------------------------------------------------------------------------------

    enum To { PLACE, HOME, MASTER, AWAY }

    record Where(To to, String label, @Nullable String dim, @Nullable BlockPos pos) {}

    /** 0.17.0: whether there's danger at a spot (the check she makes before sitting back down), for a routine picking up again. */
    public static boolean dangerAt(EntityMaid maid, BlockPos pos) {
        return nearAny(maid, pos, threats(maid, 32));
    }

    /**
     * Danger at a spot: a threat around her within {@link #NOT_NEAR} blocks of it, or any hostile there (however far from
     * her; 0.20.0: one she has seen there in the last two minutes).
     */
    static boolean nearAny(EntityMaid maid, BlockPos pos, List<LivingEntity> threats) {
        boolean sight = local.maidbrain.senses.Tracks.fromSight(maid);
        for (LivingEntity e : threats) if (believed(maid, e, sight).distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) <= NOT_NEAR * NOT_NEAR) return true;
        if (local.maidbrain.senses.Tracks.fromSight(maid)) { // 0.20.0: only what she has seen there in the last two minutes
            return local.maidbrain.senses.Tracks.hostileSeenNear(maid, net.minecraft.world.phys.Vec3.atCenterOf(pos), NOT_NEAR, maid.level().getGameTime(), 2400);
        }
        return !maid.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(NOT_NEAR),
                e -> e instanceof Enemy && isThreat(maid, e) && e.blockPosition().distSqr(pos) <= NOT_NEAR * NOT_NEAR).isEmpty();
    }

    /**
     * Where she falls back to: the nearest safe place in her dimension within reach with no danger near it, else her home
     * (home area) with none near it, else her master (following, in her dimension, within reach: 0.14.1), else away from
     * the danger.
     */
    static Where where(EntityMaid maid, List<LivingEntity> threats) {
        String dim = maid.level().dimension().location().toString();
        UUID owner = maid.getOwnerUUID();
        if (owner != null && maid.getServer() != null) {
            int max = MaidBrainConfig.SAFETY_MAX_DISTANCE.get();
            BlockPos at = maid.blockPosition();
            Places.Place best = null;
            for (Places.Place p : Places.get(maid.getServer()).safePlaces(owner)) {
                if (!p.dim().equals(dim) || nearAny(maid, p.pos(), threats)) continue;
                double dx = p.pos().getX() - at.getX(), dz = p.pos().getZ() - at.getZ();
                if (dx * dx + dz * dz > (double) max * max) continue;
                if (best == null || p.pos().distSqr(at) < best.pos().distSqr(at)) best = p;
            }
            if (best != null) return new Where(To.PLACE, best.name(), best.dim(), best.pos());
        }
        if (maid.isHomeModeEnable()) {
            BlockPos home = Errands.homeCenter(maid);
            if (home != null && !nearAny(maid, home, threats)) return new Where(To.HOME, "home", dim, home);
        } else {
            LivingEntity master = Errands.masterOf.apply(maid);
            int max = MaidBrainConfig.SAFETY_MAX_DISTANCE.get();
            if (master instanceof Player && master.isAlive() && master.level() == maid.level()
                    && Math.pow(master.getX() - maid.getX(), 2) + Math.pow(master.getZ() - maid.getZ(), 2) <= (double) max * max) {
                return new Where(To.MASTER, MASTER, null, null);
            }
        }
        return new Where(To.AWAY, "away from the danger", null, null);
    }

    // --- starting ---------------------------------------------------------------------------------------------------------

    /**
     * Falls back now: what she was doing is dropped, the retreat starts, her master gets word (a fixed line) when it's
     * danger that made her. {@code place}: her master's or her AI's choice of place (null: the nearest safe one, or as
     * above). Returns what happened, for a tool's answer.
     */
    public static String start(EntityMaid maid, @Nullable Danger d, @Nullable Places.Place place) {
        if (!(maid.level() instanceof ServerLevel level)) return "Not on a server.";
        List<LivingEntity> threats = d != null ? d.threats() : threats(maid, MaidBrainConfig.SAFETY_RANGE.get());
        Where w = place != null ? new Where(To.PLACE, place.name(), place.dim(), place.pos()) : where(maid, threats);
        if (w.to() == To.PLACE && !level.dimension().location().toString().equals(w.dim())) {
            return "\"" + w.label() + "\" is in another dimension; you can't get there on foot from here.";
        }
        if (maid.isNoAi()) return "You can't move at all (your AI is switched off).";
        if (maid.isLeashed()) return "You're on a lead; you can't fall back.";
        // 0.14.1: up first. Off what she rides, when she safely can (else she stays on, for now); awake (Errands.getUp,
        // when the retreat starts); on her feet, to sit down again where she was once it's over.
        String up = "";
        if (maid.isPassenger()) {
            boolean seat = Errands.onSeat(maid);
            String rode = maid.getVehicle().getName().getString();
            String r = Riding.getOff(maid);
            if (maid.isPassenger()) return r;
            up = seat ? "seat" : "off:" + rode;
        }
        Errand.Step sitBack = sitBackWaiting(maid); // she was on her way back to sit down (or it was waiting): it stands
        if (maid.isSleeping()) up = "asleep";
        if (maid.isMaidInSittingPose()) {
            sitBack = Errand.Step.sit(level.dimension().location().toString(), maid.blockPosition(), maid.getYRot());
            maid.setInSittingPose(false);
            up = "sat";
        }
        List<String> dropped = Errands.dropAll(maid);
        int minutes = MaidBrainConfig.SAFETY_RECOVER_MINUTES.get();
        List<Errand.Step> steps = new ArrayList<>();
        switch (w.to()) {
            case PLACE, HOME -> {
                steps.add(Errand.Step.go(w.dim(), w.pos(), w.label()));
                if (d == null) steps.add(Errand.Step.waitAt(w.dim(), w.pos(), w.label(), 1)); // sent there: she stays a while, hurt or not
                steps.add(Errand.Step.recover(w.dim(), w.pos(), w.label(), minutes));
            }
            case MASTER -> {
                steps.add(Errand.Step.master());
                steps.add(Errand.Step.recover(null, null, MASTER, minutes));
            }
            case AWAY -> {
                steps.add(Errand.Step.flee());
                steps.add(Errand.Step.recover(null, null, AWAY, minutes));
            }
        }
        Errand e = new Errand(WorldTools.SAFETY, w.to() == To.PLACE ? w.label() : w.to() == To.HOME ? "home" : w.to() == To.MASTER ? "her master" : "away from the danger",
                steps, level.getGameTime(), maid.isHomeModeEnable());
        if (d != null) e.safetyWhy = why(maid, d).getString();
        e.dropped.addAll(dropped);
        e.up = up;
        e.sitBack = sitBack;
        e.dangerAt = centre(threats);
        stopFighting(maid);
        Errands.Taken t = Errands.submit(maid, e);
        if (t.how() == Errands.How.REFUSED) return "You couldn't get going: " + t.detail() + ".";
        String toPlace = w.to() == To.PLACE ? "to " + w.label() + " (" + Places.whereFrom(new Places.Place(w.label(), w.dim(), w.pos(), "", "", 0),
                level.dimension().location().toString(), maid.blockPosition()) + ")" : "";
        String where = switch (w.to()) { // for her: "You're falling back to bunker (…)", "home", "to your master", "away from the danger"
            case PLACE -> toPlace;
            case HOME -> "home";
            case MASTER -> "to your master";
            case AWAY -> "away from the danger";
        };
        String told = w.to() == To.MASTER ? "to you" : where; // for her master
        String droppedText = dropped.isEmpty() ? "" : " Dropped for it: " + String.join(", ", dropped) + ".";
        local.maidbrain.MaidBrain.LOG.info("Maid Brain: {} falls back {} ({}){}{}", maid.getName().getString(), where.replace("your master", "her master"),
                d == null ? "sent" : why(maid, d).getString(), upText(up, sitBack != null).getString(), droppedText);
        if (d != null && MaidBrainConfig.SAFETY_NOTIFY.get()) {
            ReportTriggers.report(maid, "safety", ReportText.tr("maidbrain.report.safety.start", told, why(maid, d), upText(up, sitBack != null),
                    dropped.isEmpty() ? "" : ReportText.tr("maidbrain.report.safety.dropped", String.join(", ", dropped))));
        }
        return "You're falling back " + where + " now, and you'll stay there until you've recovered (at most " + minutes + " minutes)"
                + (d == null && w.to() == To.PLACE ? ", an hour at least" : "") + "; then you tell your master." + upYou(up, sitBack != null) + droppedText;
    }

    /** " Got up for it; …", " Woke up for it.", " Got off the Boat for it." (empty: she was on her feet), for her master. */
    static Component upText(String up, boolean sitBack) {
        if (up.isEmpty()) return Component.empty();
        if (up.startsWith("off:")) return ReportText.tr("maidbrain.report.safety.up.off", up.substring(4));
        if (up.equals("sat")) return ReportText.tr(sitBack ? "maidbrain.report.safety.up.sat" : "maidbrain.report.safety.up.sat_only");
        return ReportText.tr("maidbrain.report.safety.up." + up);
    }

    /** The same for her, in the tool's answer. */
    static String upYou(String up, boolean sitBack) {
        if (up.isEmpty()) return "";
        if (up.startsWith("off:")) return " You got off the " + up.substring(4) + " for it.";
        return switch (up) {
            case "sat" -> " You got up for it" + (sitBack ? "; once it's over you go back to where you sat and sit down again." : ".");
            case "asleep" -> " You woke up for it.";
            case "seat" -> " You got up from your seat for it.";
            default -> "";
        };
    }

    /** Her walk back to where she sat, if she's on it or has it waiting (a new retreat keeps it: her master's order stands). */
    @Nullable
    static Errand.Step sitBackWaiting(EntityMaid maid) {
        Errands.Plan p = Errands.plan(maid);
        if (p == null) return null;
        List<Errand> all = new ArrayList<>();
        if (p.current != null) all.add(p.current);
        all.addAll(p.queue);
        for (Errand x : all) {
            if (!WorldTools.SIT_BACK.equals(x.kind)) continue;
            for (Errand.Step s : x.steps) if (s.type() == Errand.Type.SIT) return s;
        }
        return null;
    }

    /** No more fighting for now: no attack target, no bow drawn, no walk the fight set. */
    static void stopFighting(EntityMaid maid) {
        var brain = maid.getBrain();
        brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        brain.eraseMemory(MemoryModuleType.PATH);
        if (maid.isUsingItem()) maid.stopUsingItem();
        maid.setTarget(null);
    }

    // --- the steps ------------------------------------------------------------------------------------------------------

    /** Every tick of a retreat: whatever her task wants, no target. */
    static void hold(EntityMaid maid) {
        if (maid.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) maid.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        if (maid.isUsingItem()) maid.stopUsingItem();
    }

    /** The way to the safe place (or her master) is blocked: she runs from the danger instead, and recovers where she gets to. */
    static void blocked(EntityMaid maid, Errand e, long now) {
        Errand.Step was = e.step();
        local.maidbrain.MaidBrain.LOG.info("Maid Brain: {}'s way to safety is blocked ({} {}, at {}, best {} blocks off); she runs from the danger instead",
                maid.getName().getString(), was == null ? "-" : was.type(), was == null ? "" : was.label(), maid.blockPosition().toShortString(),
                Math.round(e.bestDistance));
        e.steps.set(e.index, Errand.Step.flee());
        for (int i = e.index + 1; i < e.steps.size(); i++) {
            Errand.Step s = e.steps.get(i);
            if (s.type() == Errand.Type.WAIT || s.type() == Errand.Type.RECOVER) {
                e.steps.set(i, new Errand.Step(s.type(), null, null, AWAY, s.item(), s.count(), s.until(), s.items()));
            }
        }
        if (e.dangerAt == null) e.dangerAt = centre(threats(maid, MaidBrainConfig.SAFETY_RANGE.get() * 2));
        restartWalk(e, now);
        Errands.save(maid);
    }

    static void restartWalk(Errand e, long now) {
        e.bestDistance = Double.MAX_VALUE;
        e.lastProgressCheck = 0;
        e.stuckChecks = 0;
        e.lastWalkSet = 0;
        e.stepStarted = now;
    }

    /** Running from the danger: a spot away from it, then (danger still near) another, at most {@link #FLEE_HOPS}. */
    static void flee(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, long now) {
        if (s.pos() == null) {
            Vec3 from = e.dangerAt != null ? e.dangerAt : centre(threats(maid, MaidBrainConfig.SAFETY_RANGE.get() * 2));
            if (from == null) {
                Errands.advance(maid, e, now); // nothing to run from
                return;
            }
            Vec3 to = DefaultRandomPos.getPosAway(maid, FLEE_DISTANCE, FLEE_VERTICAL, from);
            if (to == null) to = LandRandomPos.getPosAway(maid, FLEE_DISTANCE, FLEE_VERTICAL, from);
            if (to == null) to = straightAway(level, maid, from); // vanilla's random search found nothing: straight away, on the ground
            if (to == null) {
                local.maidbrain.MaidBrain.LOG.info("Maid Brain: {} found no spot to run to from {} (at {})", maid.getName().getString(),
                        BlockPos.containing(from).toShortString(), maid.blockPosition().toShortString());
                Errands.advance(maid, e, now); // nowhere to go: she recovers where she is
                return;
            }
            local.maidbrain.MaidBrain.LOG.info("Maid Brain: {} runs from the danger at {} to {} (hop {})", maid.getName().getString(),
                    BlockPos.containing(from).toShortString(), BlockPos.containing(to).toShortString(), s.count() + 1);
            e.steps.set(e.index, s.at(level.dimension().location().toString(), BlockPos.containing(to)).hops(s.count() + 1));
            restartWalk(e, now);
            return;
        }
        Errands.Walk w = Errands.walkTo(maid, e, s.pos(), null, 2.0, now, 3);
        if (w == Errands.Walk.WALKING) return;
        List<LivingEntity> near = threats(maid, MaidBrainConfig.SAFETY_RANGE.get());
        if (!near.isEmpty() && s.count() < FLEE_HOPS) { // still close: on, away from where they are now
            e.dangerAt = centre(near);
            e.steps.set(e.index, new Errand.Step(Errand.Type.FLEE, null, null, s.label(), "", s.count(), 0));
            restartWalk(e, now);
            return;
        }
        Errands.advance(maid, e, now);
    }

    /** A spot {@link #FLEE_DISTANCE} blocks straight away from {@code from}, on the ground there; null if that's out of the world. */
    @Nullable
    static Vec3 straightAway(ServerLevel level, EntityMaid maid, Vec3 from) {
        double dx = maid.getX() - from.x, dz = maid.getZ() - from.z, len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.1) {
            dx = 1;
            dz = 0;
            len = 1;
        }
        int x = (int) Math.floor(maid.getX() + dx / len * FLEE_DISTANCE), z = (int) Math.floor(maid.getZ() + dz / len * FLEE_DISTANCE);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight() || Math.abs(y - maid.getY()) > FLEE_VERTICAL * 2) return null;
        return Vec3.atBottomCenterOf(new BlockPos(x, y, z));
    }

    /**
     * Recovering: she stays at the spot (or near her master) until her health is back and no danger is near, or the
     * time's up. If the danger reaches her there and hurts her, she runs (at most {@link #MAX_FLIGHTS} times).
     */
    static void recover(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, long now) {
        boolean healthy = maid.getHealth() >= maid.getMaxHealth() * MaidBrainConfig.SAFETY_RECOVER.get();
        List<LivingEntity> near = threats(maid, MaidBrainConfig.SAFETY_RANGE.get());
        if (healthy && near.isEmpty() || now >= s.until()) {
            Errands.advance(maid, e, now);
            return;
        }
        LivingEntity attacker = recentAttacker(maid);
        boolean hurtJustNow = attacker != null && maid.tickCount - maid.getLastHurtByMobTimestamp() <= 20 && attacker.distanceToSqr(maid) <= 36;
        long flights = e.steps.stream().filter(x -> x.type() == Errand.Type.FLEE).count();
        if (hurtJustNow && flights < MAX_FLIGHTS) {
            local.maidbrain.MaidBrain.LOG.info("Maid Brain: the danger reached {} at {} ({} hurt her); she runs", maid.getName().getString(), s.label(),
                    attacker.getName().getString());
            e.dangerAt = centre(near.isEmpty() ? List.of(attacker) : near);
            long left = Math.max(1, (s.until() - now) / 1200);
            e.insertNext(List.of(Errand.Step.flee(), Errand.Step.recover(null, null, AWAY, (int) left)));
            Errands.advance(maid, e, now);
            return;
        }
        var brain = maid.getBrain();
        if (s.pos() != null) {
            if (maid.blockPosition().distSqr(s.pos()) > 9) Errands.walkTo(maid, e, s.pos(), null, 2.0, now);
            else if (brain.hasMemoryValue(MemoryModuleType.WALK_TARGET)) brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        } else if (MASTER.equals(s.label())) {
            LivingEntity master = Errands.masterOf.apply(maid);
            if (master instanceof Player && master.level() == level && maid.distanceTo(master) > Errands.ACCOMPANY_NEAR + 2) {
                Errands.walkTo(maid, e, null, master, Errands.ACCOMPANY_NEAR, now);
            } else if (brain.hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
                brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            }
        } else if (brain.hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        }
    }

    /**
     * Back to where she sat (0.14.1): she walks there and sits down, facing the way she did. While there's danger at the
     * spot she waits where she is; when it's in another dimension, there's no way there, or it takes longer than an
     * errand's walk may, she sits down where she is (and says why).
     */
    static void sit(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, long now) {
        String elsewhere = null;
        boolean waiting = false;
        if (s.pos() == null || !level.dimension().location().toString().equals(s.dim())) {
            elsewhere = "it's in another dimension";
        } else if (now - e.stepStarted > MaidBrainConfig.ERRAND_TRAVEL_MINUTES.get() * 1200L) {
            elsewhere = e.sitWaiting ? "there was still danger there" : "it took too long";
        } else {
            if (e.sitWaiting ? (now - e.stepStarted) % 20 == 0 : (now - e.stepStarted) % 10 == 0) {
                e.sitWaiting = nearAny(maid, s.pos(), threats(maid, MaidBrainConfig.SAFETY_RANGE.get()));
            }
            waiting = e.sitWaiting;
        }
        if (elsewhere == null && waiting) {
            var brain = maid.getBrain();
            if (brain.hasMemoryValue(MemoryModuleType.WALK_TARGET)) brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            e.lastProgressCheck = 0; // waiting isn't being stuck
            return;
        }
        if (elsewhere == null) {
            Errands.Walk w = Errands.walkTo(maid, e, s.pos(), null, 1.0, now);
            if (w == Errands.Walk.WALKING) return;
            if (w == Errands.Walk.STUCK) elsewhere = "she couldn't find a way there";
        }
        sitDown(level, maid, elsewhere == null ? s : null, s.count());
        e.satElsewhere = elsewhere;
        if (elsewhere != null) local.maidbrain.MaidBrain.LOG.info("Maid Brain: {} sits down at {} instead of where she sat ({})", maid.getName().getString(),
                maid.blockPosition().toShortString(), elsewhere);
        Errands.advance(maid, e, now);
    }

    /** She sits down: on her spot (the last bit straight there, when it's free), facing the way she did; else where she is. */
    static void sitDown(ServerLevel level, EntityMaid maid, @Nullable Errand.Step spot, float yaw) {
        var brain = maid.getBrain();
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        brain.eraseMemory(MemoryModuleType.PATH);
        maid.getNavigation().stop();
        if (spot != null && spot.pos() != null) {
            Vec3 to = new Vec3(spot.pos().getX() + 0.5, maid.getY(), spot.pos().getZ() + 0.5);
            if (Math.abs(maid.getY() - spot.pos().getY()) < 1 && maid.position().distanceToSqr(to) < 2.25
                    && level.noCollision(maid, maid.getBoundingBox().move(to.subtract(maid.position())))) {
                maid.moveTo(to.x, to.y, to.z, yaw, maid.getXRot());
            }
            maid.setYRot(yaw);
            maid.setYBodyRot(yaw);
            maid.setYHeadRot(yaw);
        }
        maid.setInSittingPose(true);
    }

    // --- words --------------------------------------------------------------------------------------------------------

    /** What she was doing in the Plan's terms: "on her way to the bunker", "recovering at the bunker (12/20)". */
    static String doing(EntityMaid maid, Errand e, Errand.Step s) {
        return switch (s.type()) {
            case FLEE -> "running away from the danger";
            case SIT -> e.sitWaiting ? "waiting for the danger to clear where she sat" : "on her way back to where she sat, to sit down again"
                    + (s.pos() != null ? " (" + Math.round(Math.sqrt(maid.blockPosition().distSqr(s.pos()))) + " blocks to go)" : "");
            case RECOVER -> "recovering " + (s.pos() != null ? "at " + s.label() : MASTER.equals(s.label()) ? "near her master" : "where she ran to")
                    + " (" + health(maid) + ")";
            default -> null;
        };
    }

    /** The report when the retreat is over. */
    static Component doneText(EntityMaid maid, Errand e) {
        Errand.Step last = null; // where she recovered last: the place, near her master, or where she ran to
        for (Errand.Step s : e.steps) if (s.type() == Errand.Type.RECOVER) last = s;
        String where = last == null || last.pos() != null ? e.what : MASTER.equals(last.label()) ? "with you" : "away from the danger";
        boolean healthy = maid.getHealth() >= maid.getMaxHealth() * MaidBrainConfig.SAFETY_RECOVER.get();
        Component why = e.safetyWhy.isEmpty() ? ReportText.tr("maidbrain.report.safety.why_sent") : Component.literal(e.safetyWhy);
        Component dropped = e.dropped.isEmpty() ? Component.empty() : ReportText.tr("maidbrain.report.safety.dropped", String.join(", ", e.dropped));
        Component back = e.sittingBack ? ReportText.tr("maidbrain.report.safety.sit_back") : Component.empty();
        return healthy ? ReportText.tr("maidbrain.report.safety.done", where, why, health(maid), dropped, back)
                : ReportText.tr("maidbrain.report.safety.done_hurt", where, why, health(maid), dropped, back);
    }
}
