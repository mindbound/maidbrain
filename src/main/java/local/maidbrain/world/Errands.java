package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidUpdateActivityFromSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.report.ReportText;
import local.maidbrain.report.ReportTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * The errand engine. A maid works through an {@link Errand}'s steps in an activity of Maid Brain's own in her brain
 * ({@link #ERRAND}), so TLM's work, idle and rest behaviours don't send her elsewhere meanwhile; the core ones go on
 * (swimming, doors, healing, picking things up on the way), and panic still wins (the errand resumes after it).
 *
 * <p>While she's on an errand, TLM's ways of bringing her back are held off (mixins in {@code mixin/errand}): following
 * her master (which walks or teleports her to them), every teleport to her master (also TLM's when her chunk unloads),
 * and her home area (TLM's pathfinding refuses every block outside it, and every two seconds she's walked or teleported
 * back into it). Her home area itself isn't changed: TLM's {@code clearRestriction()} would wipe her home positions.
 *
 * <p>From the start of an errand to its end, a 3×3 area of chunks moves with her ({@link ErrandTickets}, when
 * {@code errands.loadArea} is on), except while she waits somewhere: then nothing is kept loaded. How an errand ended goes out as a report (and so into her journal).
 */
public final class Errands {
    public static final DeferredRegister<Activity> ACTIVITIES = DeferredRegister.create(Registries.ACTIVITY, MaidBrain.MODID);
    public static final DeferredRegister<MemoryModuleType<?>> MEMORIES = DeferredRegister.create(Registries.MEMORY_MODULE_TYPE, MaidBrain.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MaidBrain.MODID);

    public static final DeferredHolder<Activity, Activity> ERRAND = ACTIVITIES.register("errand", () -> new Activity("maidbrain_errand"));
    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Unit>> ON_ERRAND =
            MEMORIES.register("on_errand", () -> new MemoryModuleType<>(Optional.empty()));
    /** The errand, saved with her ({@link Errand#save()}). */
    public static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("errand",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC, t -> !t.isEmpty()).build());

    public enum Outcome { DONE, FAILED, CANCELLED }

    static final float SPEED = 0.6F;
    static final int WALK_REFRESH = 40;
    /** Progress check every this many ticks; this many checks without progress in a row and she gives up. (Lowered in the self-test.) */
    public static int PROGRESS_EVERY = 100, STUCK_LIMIT = 8;
    /** Her master, if about. (Replaced in the self-test, whose master is a fake player TLM can't find.) */
    public static java.util.function.Function<EntityMaid, LivingEntity> masterOf = EntityMaid::getOwner;
    static final double ARRIVE = 2.5, NEAR_MASTER = 3.0, ACCOMPANY_NEAR = 4.0;
    /** Moved this far from where she waits (a bell, a trumpet, a command): the errand ends. */
    static final double WAIT_LEFT = 48;
    /** Moved this far in one tick: teleported (a Servant Bell or Trumpet, a command), so the errand ends. */
    static final double JUMP = 12;

    /** Errands that may wait after the one she's on. */
    public static final int MAX_QUEUE = 5;

    /** Her errand and the ones waiting after it, in order. */
    static final class Plan {
        Errand current;
        final List<Errand> queue = new ArrayList<>();
    }

    /**
     * Each loaded maid's errands (server side), read from her data once. Synchronized: the home-area mixin reads it
     * from pathfinding, which some mods move off the server thread.
     */
    private static final Map<EntityMaid, Plan> LIVE = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    private Errands() {}

    public static void register(IEventBus modBus) {
        ACTIVITIES.register(modBus);
        MEMORIES.register(modBus);
        ContainerMemory.init();
        local.maidbrain.senses.BlockMemory.init(); // 0.18.0
        local.maidbrain.routines.Runner.init(); // 0.17.0: her routine task's attachment
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterTicketControllersEvent e) -> e.register(ErrandTickets.CONTROLLER));
        NeoForge.EVENT_BUS.addListener(Errands::onDeath);
        NeoForge.EVENT_BUS.addListener(Errands::onLeave);
        NeoForge.EVENT_BUS.addListener(Errands::onServerTick);
        NeoForge.EVENT_BUS.addListener(MaidItems::onMaidPickup);
    }

    /** Whether errands are on (config) and TLM still has everything the engine relies on. */
    public static boolean available() {
        return MaidBrainConfig.ERRANDS.get() && ErrandSupport.whyNot() == null;
    }

    /** Cheap check for the mixins: on an errand now (server side only). */
    public static boolean busy(EntityMaid maid) {
        return get(maid) != null;
    }

    /** The errand she's on, or null. */
    @Nullable
    public static Errand get(EntityMaid maid) {
        Plan p = plan(maid);
        return p == null ? null : p.current;
    }

    /** The errands waiting after it (a copy). */
    public static List<Errand> queue(EntityMaid maid) {
        Plan p = plan(maid);
        return p == null ? List.of() : List.copyOf(p.queue);
    }

    @Nullable
    static Plan plan(EntityMaid maid) {
        if (maid.level().isClientSide) return null;
        Plan p = LIVE.get(maid);
        if (p != null) return p;
        if (!maid.hasData(DATA.get())) return null;
        if (!available()) { // switched off (or TLM changed) since: she just goes back to her usual ways
            maid.removeData(DATA.get());
            return null;
        }
        CompoundTag t = maid.getData(DATA.get());
        if (t.isEmpty()) return null;
        p = load(t);
        if (p == null) {
            MaidBrain.LOG.warn("Maid Brain: {}'s saved errand couldn't be read; dropped", maid.getName().getString());
            maid.removeData(DATA.get());
            return null;
        }
        LIVE.put(maid, p);
        return p;
    }

    /** Her errands from her data: {@code current} and {@code queue}, or (0.9.0) the errand itself. */
    @Nullable
    static Plan load(CompoundTag t) {
        Plan p = new Plan();
        if (t.contains("steps")) {
            p.current = Errand.load(t);
        } else {
            p.current = Errand.load(t.getCompound("current"));
            for (net.minecraft.nbt.Tag q : t.getList("queue", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                Errand e = Errand.load((CompoundTag) q);
                if (e != null) p.queue.add(e);
            }
        }
        return p.current == null ? null : p;
    }

    static CompoundTag save(Plan p) {
        CompoundTag t = new CompoundTag();
        t.put("current", p.current.save());
        if (!p.queue.isEmpty()) {
            net.minecraft.nbt.ListTag q = new net.minecraft.nbt.ListTag();
            for (Errand e : p.queue) q.add(e.save());
            t.put("queue", q);
        }
        return t;
    }

    static void save(EntityMaid maid) {
        Plan p = LIVE.get(maid);
        if (p == null || p.current == null) maid.removeData(DATA.get());
        else maid.setData(DATA.get(), save(p));
    }

    /** How a new errand was taken: started now, joined the hand-over she's on, waiting its turn, or refused (and why). */
    public enum How { STARTED, JOINED, QUEUED, REFUSED }

    public record Taken(How how, int position, String detail) {
        static Taken refused(String why) {
            return new Taken(How.REFUSED, 0, why);
        }
    }

    /**
     * Takes a new errand: started at once when she has none; a hand-over joins the hand-over trip she's on if she
     * hasn't handed everything over yet (one walk for all of it); anything else waits its turn (at most
     * {@link #MAX_QUEUE}). Nothing is ever replaced.
     */
    public static Taken submit(EntityMaid maid, Errand e) {
        String call = WorldTools.CALL.get(); // 0.13.0: from a tool call of her AI: which, and the request it answers
        if (call != null && e.callId.isEmpty()) {
            e.callId = call;
            e.asked = local.maidbrain.mind.MindTrace.lastAsked(maid);
            e.askedAt = maid.level().getDayTime();
        }
        // 0.14.0: counted when her AI starts one while wording a report (getting to safety never counts, nor is it refused)
        boolean fromReport = call != null && !WorldTools.SAFETY.equals(e.kind) && !WorldTools.SIT_BACK.equals(e.kind) && local.maidbrain.report.ReportWording.fromReport();
        String limit = fromReport ? local.maidbrain.report.ReportWording.selfStartRefusal(maid) : null;
        Taken taken = limit != null ? Taken.refused(limit) : submitChecked(maid, e);
        if (fromReport && taken.how() != How.REFUSED) local.maidbrain.report.ReportWording.selfStarted(maid); // 0.14.0: one more on her own
        local.maidbrain.mind.MindTrace.errand(maid, e, taken);
        return taken;
    }

    /** What makes two errands the same, for "already lined up": kind, what it's about, and its steps (type, place, items). */
    static String signature(Errand e) {
        StringBuilder sb = new StringBuilder(e.kind).append('|').append(e.what);
        for (Errand.Step s : e.steps) {
            sb.append('|').append(s.type()).append(':').append(s.label()).append(':').append(s.pos()).append(':').append(s.item()).append(':')
                    .append(s.type() == Errand.Type.WAIT || s.type() == Errand.Type.ACCOMPANY ? s.count() : 0); // "stay 2 hours" isn't "stay 1 hour"
            for (Errand.Item i : s.items()) sb.append(':').append(i.query()).append('x').append(i.count());
        }
        return sb.toString();
    }

    /** 0.14.0: the same errand already lined up (the one she's on, or waiting): "the one you're on", "number 2 waiting"; else null. */
    @Nullable
    static String alreadyLinedUp(Plan p, Errand e) {
        String sig = signature(e);
        if (signature(p.current).equals(sig)) return "the one you're on";
        for (int i = 0; i < p.queue.size(); i++) if (signature(p.queue.get(i)).equals(sig)) return "number " + (i + 1) + " waiting";
        return null;
    }

    private static Taken submitChecked(EntityMaid maid, Errand e) {
        if (!available()) return Taken.refused("errands are switched off");
        if (!(maid.level() instanceof ServerLevel level)) return Taken.refused("not on a server");
        if (maid.isNoAi()) return Taken.refused("you can't move at all (your AI is switched off)");
        if (maid.isMaidInSittingPose()) return Taken.refused("you're sitting; your master has to let you stand up first");
        if (maid.isPassenger() && !onSeat(maid)) {
            return Taken.refused("you're riding " + maid.getVehicle().getName().getString()
                    + "; if your master wants you to go, get off first (get_off), then ask again");
        }
        if (maid.isLeashed()) return Taken.refused("you're on a lead");
        Plan p = plan(maid);
        if (p != null && local.maidbrain.routines.Runner.isTask(p.current)) { // 0.17.0: her routine task pauses for anything else
            local.maidbrain.routines.Runner.suspend(maid, p.current, "an errand came in: " + summary(e));
            p = plan(maid);
        }
        if (p != null) {
            if (e.kind.equals(WorldTools.GIVE) && p.current.kind.equals(WorldTools.GIVE) && p.current.canTakeMore()) {
                p.current.addGives(e.steps.stream().filter(x -> x.type() == Errand.Type.GIVE).toList(), e.what);
                save(maid);
                return new Taken(How.JOINED, 0, p.current.what);
            }
            String same = alreadyLinedUp(p, e); // 0.14.0: a planned step can't start twice (a report's tool call, a repeated request)
            if (same != null) return Taken.refused("that errand is already lined up (" + same + "); it isn't added twice");
            if (p.queue.size() >= MAX_QUEUE) return Taken.refused("you already have " + MAX_QUEUE + " errands waiting");
            p.queue.add(e);
            save(maid);
            return new Taken(How.QUEUED, p.queue.size(), doingNow(maid));
        }
        getUp(maid);
        p = new Plan();
        p.current = e;
        e.activate(level.getGameTime(), maid.isHomeModeEnable());
        LIVE.put(maid, p);
        save(maid);
        // Her area at once: a maid in a chunk that's loaded but not ticking (beyond the simulation distance) wouldn't
        // take a step otherwise.
        if (MaidBrainConfig.ERRAND_LOAD_AREA.get()) ErrandTickets.get(level.getServer()).hold(maid);
        keep(level, maid);
        return new Taken(How.STARTED, 0, "");
    }

    /** Ticks per quarter turn of a look-around: four of them, a glance at the end of each. */
    public static final int LOOK_TICKS = 15;

    /** The look-around step: she turns a quarter at a time, glancing each way; then the report's words (0.11.0). */
    static void lookAround(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, long now) {
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        if (e.sight == null) {
            e.sight = new java.util.LinkedHashMap<>();
            e.blockSight = new java.util.LinkedHashMap<>();
            e.lookFrom = now;
            e.lookPhase = -1;
            e.lookStart = maid.getYHeadRot();
        }
        long t = now - e.lookFrom;
        int k = (int) (t / LOOK_TICKS);
        if (k >= 4) {
            if (WorldTools.CHECK.equals(e.kind) && e.check != null) { // 0.19.1: what she went to check on, told at once
                String sight = e.sight.isEmpty() ? "" : local.maidbrain.senses.Sight.report(maid, local.maidbrain.senses.Sight.sorted(e.sight.values()));
                e.seen = local.maidbrain.senses.Recall.checked(maid, e.check, e.lookFrom) + (sight.isEmpty() ? "" : "; also in sight: " + sight);
                advance(maid, e, now);
                if (MaidBrainConfig.REPORT_ERRANDS.get()) {
                    // 0.21.4: to her master in his words, and a short line in her journal (what she went to check on only)
                    String told = local.maidbrain.senses.Recall.checked(maid, e.check, e.lookFrom, local.maidbrain.senses.Recall.Voice.MASTER)
                            + (sight.isEmpty() ? "" : "; also in sight: " + local.maidbrain.senses.Sight.forMaster(sight));
                    String mine = local.maidbrain.senses.Recall.checked(maid, e.check, e.lookFrom, local.maidbrain.senses.Recall.Voice.JOURNAL);
                    ReportTriggers.report(maid, "errand_done", ReportText.tr("maidbrain.report.errand_done.check", e.what, told),
                            ReportText.tr("maidbrain.journal.errand_done.check", e.what, mine));
                    e.reported = true; // the done report on her way back would only say it again
                }
                return;
            }
            e.seen = local.maidbrain.senses.Sight.report(maid, local.maidbrain.senses.Sight.sorted(e.sight.values()));
            if (local.maidbrain.senses.BlockSight.enabled()) { // 0.19.0: what the place looks like, and the blocks that matter there
                String place = local.maidbrain.senses.PlaceLook.of(maid).words();
                String blocks = e.blockSight == null ? "" : local.maidbrain.senses.BlockWords.describe(maid, new java.util.ArrayList<>(e.blockSight.values()), 6);
                e.seen += "; the place: " + place + (blocks.isEmpty() ? "" : "; around: " + blocks);
            }
            advance(maid, e, now);
            Errand.Step n = e.step();
            if (n != null && n.type() == Errand.Type.WAIT && MaidBrainConfig.REPORT_ERRANDS.get()) {
                ReportTriggers.report(maid, "errand_arrived", ReportText.tr("maidbrain.report.errand_arrived.look", s.label(),
                        Journal.clock(level.getDayTime() + (n.until() - now)), local.maidbrain.senses.Sight.forMaster(e.seen)));
            }
            return;
        }
        float yaw = e.lookStart + 90 * k;
        if (k != e.lookPhase) {
            e.lookPhase = k;
            faceTo(maid, yaw);
        }
        if (t % LOOK_TICKS == LOOK_TICKS - 1) {
            local.maidbrain.senses.Sight.merge(e.sight, local.maidbrain.senses.Sight.glance(maid, yaw, 0));
            // 0.18.0: the blocks there go into her memory (a fresh look); 0.19.0: and into her report
            for (local.maidbrain.senses.BlockSight.Look l : local.maidbrain.senses.BlockSight.glance(maid, yaw, 0, true, true, null)) {
                if (e.blockSight != null && l.status() == local.maidbrain.senses.BlockSight.Status.SEEN) e.blockSight.put(l.pos().asLong(), l);
            }
        }
    }

    /** She turns to face {@code yaw} (body, head, and where she looks), as a quarter of a look around. */
    public static void faceTo(EntityMaid maid, float yaw) {
        maid.setYRot(yaw);
        maid.setYBodyRot(yaw);
        maid.setYHeadRot(yaw);
        net.minecraft.world.phys.Vec3 to = maid.getEyePosition().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, yaw).scale(8));
        maid.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new net.minecraft.world.entity.ai.behavior.PositionTracker() {
            @Override public net.minecraft.world.phys.Vec3 currentPosition() { return to; }
            @Override public BlockPos currentBlockPosition() { return BlockPos.containing(to); }
            @Override public boolean isVisibleBy(LivingEntity entity) { return true; }
        });
    }

    /** Whether she sits on one of TLM's own seats (a chair, a bookshelf's reading seat, a picnic mat, a game table). */
    static boolean onSeat(EntityMaid maid) {
        return maid.getVehicle() instanceof com.github.tartaricacid.touhoulittlemaid.entity.item.EntitySit;
    }

    /** Up for an errand: awake, and off TLM's own seat, as her work schedule gets her up (0.10.1). */
    static void getUp(EntityMaid maid) {
        if (maid.isSleeping()) maid.stopSleeping();
        if (onSeat(maid)) maid.stopRiding();
    }

    /** Why an errand ended early, told her master ("her master made her sit") and in her journal ("Bob made me sit"). */
    public record Why(String key, Object... args) {
        public Component told() {
            return ReportText.tr("maidbrain.errand.why." + key, args);
        }

        Component mine(String master) {
            Object[] a = new Object[args.length + 1];
            a[0] = master;
            System.arraycopy(args, 0, a, 1, args.length);
            return ReportText.tr("maidbrain.errand.why." + key + ".mine", a);
        }
    }

    /** Done: reported; the next waiting errand starts. */
    static void done(EntityMaid maid) {
        end(maid, Outcome.DONE, null, true, false);
    }

    /** Failed: reported with why; the next waiting errand starts (it may still work out). */
    static void fail(EntityMaid maid, Why why) {
        local.maidbrain.outcomes.Outcomes.failing(maid, why); // 0.24.0: for the step's line
        Errand e = get(maid);
        if (local.maidbrain.routines.Runner.isRoutine(e) && !e.routineEnding && local.maidbrain.routines.Runner.stepFailed(maid, e, why)) return; // 0.17.0
        end(maid, Outcome.FAILED, why, true, false);
    }

    /** 0.17.0, for routines: one of her errand's steps failed (Work as). */
    public static void stepFailed(EntityMaid maid, Why why) {
        fail(maid, why);
    }

    /** 0.17.0: a routine run once ended: done, or failed with why (its one report). */
    public static void routineEnded(EntityMaid maid, boolean worked, @Nullable Why why) {
        Errand e = get(maid);
        if (e != null) e.routineEnding = true;
        if (worked) end(maid, Outcome.DONE, null, true, false);
        else end(maid, Outcome.FAILED, why, true, false);
    }

    /** 0.17.0: ends her errand without a report (her routine task pausing or ending); the Mind tab's trace says why. */
    public static void endQuietly(EntityMaid maid, String trace) {
        Errand e = get(maid);
        if (e != null) e.routineEnding = true;
        end(maid, Outcome.CANCELLED, null, false, false, trace);
    }

    /** 0.17.0: starts an errand of Maid Brain's own at once (her routine task), when she has none. */
    public static boolean startOwn(EntityMaid maid, Errand e) {
        if (!available() || !(maid.level() instanceof ServerLevel level) || plan(maid) != null) return false;
        getUp(maid);
        Plan p = new Plan();
        p.current = e;
        e.activate(level.getGameTime(), maid.isHomeModeEnable());
        LIVE.put(maid, p);
        save(maid);
        if (MaidBrainConfig.ERRAND_LOAD_AREA.get()) ErrandTickets.get(level.getServer()).hold(maid);
        keep(level, maid);
        return true;
    }

    /**
     * 0.21.1: how many of the things she took and hasn't put away since ({@link Errand#carried}) are still in her bag
     * (her bag and backpacks, as a Store sees them; not her hands).
     */
    public static int stillCarried(EntityMaid maid, List<Errand.Item> carried) {
        int n = 0;
        for (Errand.Item it : carried) n += Math.min(it.count(), ContainerSteps.inBag(maid, it.id()));
        return n;
    }

    /** 0.21.2: how many of an item (by id) are in her bag and backpacks, as a Store sees them (not her hands). */
    /** 0.26.2: the kinds of an item class in her bag and backpacks (not her hands: a Store moves from her bag), by id. */
    public static Map<String, Integer> inBagClass(EntityMaid maid, String cls) {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        net.neoforged.neoforge.items.IItemHandler bag = maid.getAvailableBackpackInv();
        for (int i = 0; i < bag.getSlots(); i++) {
            net.minecraft.world.item.ItemStack st = bag.getStackInSlot(i);
            if (!st.isEmpty() && ItemClass.holds(cls, st)) out.merge(MaidItems.id(st), st.getCount(), Integer::sum);
        }
        return out;
    }

    public static int inBag(EntityMaid maid, String id) {
        return ContainerSteps.inBag(maid, id);
    }

    /** 0.17.0: saves her errands now (a routine's run changed). */
    public static void saveNow(EntityMaid maid) {
        save(maid);
    }

    /** 0.17.0: on to the errand's next step (a Work as step ended). */
    public static void advanceStep(EntityMaid maid, Errand e, long now) {
        advance(maid, e, now);
    }

    /** Stopped by her master (sat down, sent home, called away): reported with why; the waiting ones are dropped too. */
    static void stop(EntityMaid maid, Why why) {
        Errand e = get(maid);
        if (local.maidbrain.routines.Runner.isRoutine(e) && !e.routineEnding && local.maidbrain.routines.Runner.stopped(maid, e, why)) return; // 0.17.0
        end(maid, Outcome.CANCELLED, why, true, true);
    }

    /**
     * Stops her errand without a report (her AI stopped it, so she's telling her master herself; or she died, which is
     * its own report). {@code all}: the waiting ones too; else the next one starts.
     */
    public static void cancel(EntityMaid maid, boolean all) {
        end(maid, Outcome.CANCELLED, null, false, all);
    }

    /** Ends her errand: the next one starts, or her loaded area is released and her usual activity comes back. */
    static void end(EntityMaid maid, Outcome outcome, @Nullable Why why, boolean report, boolean dropQueue) {
        end(maid, outcome, why, report, dropQueue, null);
    }

    /**
     * 0.14.0: she drops everything to get to safety: her errand and the waiting ones end without reports (the retreat's
     * report names them). Their summaries, the one she was on first.
     */
    static List<String> dropAll(EntityMaid maid) {
        Plan p = plan(maid);
        if (p != null && local.maidbrain.routines.Runner.isTask(p.current)) { // 0.17.0: her routine task pauses instead
            local.maidbrain.routines.Runner.suspendForSafety(maid, p.current);
            p = plan(maid);
        }
        if (p == null || p.current == null) return List.of();
        List<String> out = new ArrayList<>();
        if (!WorldTools.SIT_BACK.equals(p.current.kind)) out.add(summary(p.current)); // 0.14.1: her way back to sit down isn't dropped, the retreat keeps it
        for (Errand q : p.queue) if (!WorldTools.SIT_BACK.equals(q.kind)) out.add(summary(q));
        end(maid, Outcome.CANCELLED, null, false, true, "dropped to get to safety");
        return out;
    }

    static void end(EntityMaid maid, Outcome outcome, @Nullable Why why, boolean report, boolean dropQueue, @Nullable String trace) {
        Plan p = plan(maid);
        if (p == null || p.current == null || !(maid.level() instanceof ServerLevel level)) return;
        Errand e = p.current;
        if (e.step() != null && e.step().type() == Errand.Type.WORK) local.maidbrain.routines.WorkAs.restore(maid, e); // 0.17.0
        local.maidbrain.outcomes.Outcomes.errandEnded(maid, e, outcome, why, report, trace, level.getGameTime()); // 0.24.0
        int dropped = dropQueue ? p.queue.size() : 0;
        if (dropQueue) p.queue.clear();
        Errand next = p.queue.isEmpty() ? null : p.queue.removeFirst();
        Brain<EntityMaid> brain = maid.getBrain();
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        brain.eraseMemory(MemoryModuleType.PATH);
        if (next != null) {
            p.current = next;
            getUp(maid);
            next.activate(level.getGameTime(), maid.isHomeModeEnable());
            save(maid);
            area(level, maid, next.step());
        } else {
            ErrandTickets.get(level.getServer()).release(level.getServer(), maid.getUUID());
            LIVE.remove(maid);
            maid.removeData(DATA.get());
            brain.eraseMemory(ON_ERRAND.get());
            if (maid.isHomeModeEnable()) maid.getSchedulePos().restrictTo(maid);
            usual(brain, maid);
        }
        if (WorldTools.SAFETY.equals(e.kind)) Safety.ended(maid, e, outcome, next != null);
        if (report && outcome == Outcome.DONE && WorldTools.SIT_BACK.equals(e.kind) && e.satElsewhere == null) { // 0.14.1: back on her spot: nothing to tell
            report = false;
            if (trace == null) trace = "sat down again where she sat";
        }
        if (report) report(maid, e, outcome, why, dropped);
        if (!report || !MaidBrainConfig.REPORT_ERRANDS.get()) { // 0.13.0: what a report would have said, for the Mind tab's trace
            local.maidbrain.mind.MindTrace.errandEnded(maid, e, trace != null ? trace : switch (outcome) {
                case DONE -> "done";
                case FAILED -> "failed" + (why == null ? "" : " (" + why.told().getString() + ")");
                default -> report ? "stopped" : "cancelled by her";
            } + (dropped > 0 ? ", " + dropped + " waiting dropped" : ""));
        }
    }

    /**
     * 0.25.1: her master's Stop in the Mind tab: her errand and the waiting ones end, reported with why; a routine as
     * the errand ends too (no pause: {@code Runner.stopByMaster} has her task Idle).
     */
    public static void stopByMaster(EntityMaid maid, Why why) {
        end(maid, Outcome.CANCELLED, why, true, true);
    }

    /** What she calls her master, for her journal: TLM's Owner Name if set, else "Master". */
    public static String masterName(EntityMaid maid) {
        String n = local.maidbrain.context.MasterInfo.nickname(maid);
        return n == null ? "Master" : n;
    }

    /** The report to her master and the line in her journal (the same but in her own voice). */
    static void report(EntityMaid maid, Errand e, Outcome outcome, @Nullable Why why, int dropped) {
        if (!MaidBrainConfig.REPORT_ERRANDS.get()) return;
        if (outcome == Outcome.DONE && e.reported) return; // told when she reached her master (to_master)
        String master = masterName(maid);
        Component told, mine;
        String kind;
        switch (outcome) {
            case DONE -> {
                kind = "errand_done";
                boolean stayed = e.steps.stream().anyMatch(s -> s.type() == Errand.Type.WAIT);
                switch (e.kind) {
                    case WorldTools.GIVE -> {
                        String given = joinItems(e.given), gone = joinItems(e.gone);
                        if (gone.isEmpty()) {
                            told = ReportText.tr("maidbrain.report.errand_done.give", given);
                            mine = ReportText.tr("maidbrain.journal.errand_done.give", master, given);
                        } else {
                            told = ReportText.tr("maidbrain.report.errand_done.give_partial", given, gone);
                            mine = ReportText.tr("maidbrain.journal.errand_done.give_partial", master, given, gone);
                        }
                    }
                    case WorldTools.GO -> {
                        String seen = local.maidbrain.senses.Sight.forMaster(e.seen); // 0.21.4: in her master's words
                        if (e.toMaster && e.goingOn == null) {
                            told = mine = !e.seen.isEmpty() ? ReportText.tr("maidbrain.report.errand_done.went_look_to_master", e.what, seen)
                                    : ReportText.tr("maidbrain.report.errand_done.went_to_master", e.what);
                        } else if (e.goingOn != null) {
                            told = mine = stayed ? ReportText.tr("maidbrain.report.errand_done.stayed_on", e.what, e.goingOn)
                                    : !e.seen.isEmpty() ? ReportText.tr("maidbrain.report.errand_done.went_look_on", e.what, e.goingOn, seen)
                                    : ReportText.tr("maidbrain.report.errand_done.went_on", e.what, e.goingOn);
                        } else {
                            told = mine = !stayed && !e.seen.isEmpty() ? ReportText.tr("maidbrain.report.errand_done.went_look", e.what, seen)
                                    : ReportText.tr(stayed ? "maidbrain.report.errand_done.stayed" : "maidbrain.report.errand_done.went", e.what);
                        }
                    }
                    case WorldTools.FETCH -> {
                        Errand.Step take = e.steps.stream().filter(x -> x.type() == Errand.Type.TAKE).findFirst().orElse(null);
                        String from = take == null ? "" : take.label(), to = take == null ? "master" : take.item();
                        List<String> notes = new ArrayList<>(e.notes);
                        if (!e.gone.isEmpty()) notes.add(joinItems(e.gone) + " was gone by the time you got to your master");
                        String n = notesSuffix(notes);
                        if (to.equals("master")) {
                            told = ReportText.tr("maidbrain.report.errand_done.fetch", joinItems(e.given), from, n);
                            mine = ReportText.tr("maidbrain.journal.errand_done.fetch", master, joinItems(e.given), from, n);
                        } else if (to.startsWith("place:") && !e.stored.isEmpty()) {
                            Errand.Step store = e.steps.stream().filter(x -> x.type() == Errand.Type.STORE).findFirst().orElse(null);
                            told = mine = ReportText.tr("maidbrain.report.errand_done.fetch_place", joinItems(e.stored), from, store == null ? "" : store.label(), n);
                        } else {
                            told = mine = ReportText.tr("maidbrain.report.errand_done.fetch_keep", takenList(e.taken), from, n);
                        }
                    }
                    case WorldTools.PUT -> {
                        Errand.Step store = e.steps.stream().filter(x -> x.type() == Errand.Type.STORE).findFirst().orElse(null);
                        told = mine = ReportText.tr("maidbrain.report.errand_done.put", joinItems(e.stored), store == null ? "" : store.label(), notesSuffix(e.notes));
                    }
                    case WorldTools.LOOK -> told = mine = e.looked.isEmpty() ? ReportText.tr("maidbrain.report.errand_done.look_none", e.what)
                            : ReportText.tr("maidbrain.report.errand_done.look", e.what, e.looked);
                    case WorldTools.CHECK -> told = mine = e.seen.isEmpty() ? ReportText.tr("maidbrain.report.errand_done.went", e.what)
                            : ReportText.tr("maidbrain.report.errand_done.check", e.what, local.maidbrain.senses.Sight.forMaster(e.seen));
                    case WorldTools.COME -> {
                        boolean follow = e.steps.stream().anyMatch(x -> x.type() == Errand.Type.FOLLOW);
                        boolean stay = e.steps.stream().anyMatch(x -> x.type() == Errand.Type.ACCOMPANY);
                        String key = follow ? "errand_done.come_follow" : stay ? "errand_done.come_stay" : "errand_done.come";
                        told = ReportText.tr("maidbrain.report." + key);
                        mine = ReportText.tr("maidbrain.journal." + key, master);
                    }
                    case WorldTools.SAFETY -> told = mine = Safety.doneText(maid, e);
                    case local.maidbrain.routines.Runner.ONCE -> told = mine = routineDone(maid, e);
                    case WorldTools.SIT_BACK -> told = mine = ReportText.tr("maidbrain.report.errand_done.sit_elsewhere", e.satElsewhere == null ? "" : e.satElsewhere);
                    default -> told = mine = ReportText.tr("maidbrain.report.errand_done", e.what);
                }
            }
            case FAILED -> {
                kind = "errand_failed";
                told = ReportText.tr("maidbrain.report.errand_failed", e.what, why.told());
                mine = ReportText.tr("maidbrain.report.errand_failed", e.what, why.mine(master));
            }
            default -> {
                kind = "errand_cancelled";
                String key = dropped > 0 ? "maidbrain.report.errand_cancelled.queue" : "maidbrain.report.errand_cancelled";
                told = ReportText.tr(key, e.what, why.told(), dropped);
                mine = ReportText.tr(key, e.what, why.mine(master), dropped);
            }
        }
        if (e.quietEnd) ReportTriggers.recordOnly(maid, kind, told, mine); // 0.17.2: the routine's own report said it
        else ReportTriggers.report(maid, kind, told, mine);
    }

    /**
     * The end of a routine run once (0.17.6): what it moved and how many of those she has now ("Ran the routine "X": took
     * 8 Wheat Seeds, stored 8 Wheat Seeds; in my bag now: 21 Wheat Seeds."), so her worded report has the numbers as they
     * stand, not as an earlier report of the run gave them.
     */
    static Component routineDone(EntityMaid maid, Errand e) {
        List<String> took = e.taken.stream().filter(i -> i.count() > 0 && !i.name().isEmpty()).map(i -> i.count() + " " + i.name()).toList();
        List<String> parts = new ArrayList<>();
        if (!took.isEmpty()) parts.add("took " + joinItems(took));
        if (!e.stored.isEmpty()) parts.add("stored " + joinItems(e.stored));
        if (!e.given.isEmpty()) parts.add("gave you " + joinItems(e.given));
        if (parts.isEmpty()) return ReportText.tr("maidbrain.report.errand_done.routine", e.what);
        java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
        for (String x : took) names.add(x.substring(x.indexOf(' ') + 1));
        for (String x : e.stored) names.add(x.substring(x.indexOf(' ') + 1));
        for (String x : e.given) names.add(x.substring(x.indexOf(' ') + 1));
        List<String> now = new ArrayList<>();
        for (String name : names) now.add(MaidItems.countByName(maid, name) + " " + name);
        return ReportText.tr("maidbrain.report.errand_done.routine_moved", e.what, String.join(", ", parts), and(now));
    }

    /** The walk target her errand set last, per maid (0.17.6: her trace tells her errand's walks from TLM's). Main thread. */
    private static final Map<EntityMaid, net.minecraft.world.entity.ai.memory.WalkTarget> WALKS = new java.util.WeakHashMap<>();

    /** Her errand has just set her walk target. */
    static void noteWalk(EntityMaid maid) {
        maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET).ifPresent(w -> WALKS.put(maid, w));
    }

    /** Whether this walk target is the one her errand set (not TLM's, nor someone else's). */
    public static boolean isErrandWalk(EntityMaid maid, net.minecraft.world.entity.ai.memory.WalkTarget w) {
        return w != null && WALKS.get(maid) == w;
    }

    /** "2 Bread", "1 Apple", "1 Apple" → "2 Bread and 2 Apple". */
    static String joinItems(List<String> items) {
        Map<String, Integer> sum = new java.util.LinkedHashMap<>();
        for (String x : items) {
            int sp = x.indexOf(' ');
            int n;
            try {
                n = Integer.parseInt(x.substring(0, sp));
            } catch (RuntimeException ex) {
                sum.merge(x, 0, Integer::sum);
                continue;
            }
            sum.merge(x.substring(sp + 1), n, Integer::sum);
        }
        List<String> parts = new ArrayList<>();
        sum.forEach((name, n) -> parts.add(n == 0 ? name : n + " " + name));
        return and(parts);
    }

    /** " Not as asked: a; b." or nothing. */
    static String notesSuffix(List<String> notes) {
        return notes.isEmpty() ? "" : " Not as asked: " + String.join("; ", notes) + ".";
    }

    /** "10 Iron Ingot and 3 Bread". */
    static String takenList(List<Errand.Item> items) {
        return and(items.stream().map(i -> i.count() + " " + i.name()).toList());
    }

    /** "a", "a or b", "a, b or c". */
    public static String or(List<String> parts) {
        if (parts.size() <= 1) return parts.isEmpty() ? "" : parts.getFirst();
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " or " + parts.getLast();
    }

    /** "a", "a and b", "a, b and c". */
    public static String and(List<String> parts) {
        if (parts.size() <= 1) return parts.isEmpty() ? "" : parts.getFirst();
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.getLast();
    }

    // --- every tick (a core behaviour) -------------------------------------------------------------------------------

    /** Keeps her errand going: its activity on; stops it when she was made to sit or her home mode was changed. */
    static void keep(ServerLevel level, EntityMaid maid) {
        long now = level.getGameTime();
        Seats.keep(maid); // 0.17.5: off a Create seat she didn't choose, before her sitting pose ends her errand
        if ((now + maid.getId()) % 10 == 0) Safety.check(level, maid, now); // 0.14.0: badly hurt or outmatched: she falls back
        Errand e = get(maid);
        Brain<EntityMaid> brain = maid.getBrain();
        if (e == null) {
            if (brain.hasMemoryValue(ON_ERRAND.get())) brain.eraseMemory(ON_ERRAND.get());
            if (brain.isActive(ERRAND.get())) usual(brain, maid);
            local.maidbrain.routines.Runner.keep(level, maid, now); // 0.17.0: her routine task, in her work shift
            return;
        }
        if (maid.isMaidInSittingPose()) {
            stop(maid, new Why("sit"));
            return;
        }
        boolean homeMode = local.maidbrain.routines.WorkAs.realHomeMode(maid); // 0.17.0: not a Work as step's answer
        if (homeMode != e.homeMode) {
            stop(maid, new Why(homeMode ? "stay_home" : "follow"));
            return;
        }
        if (!brain.hasMemoryValue(ON_ERRAND.get())) brain.setMemory(ON_ERRAND.get(), Unit.INSTANCE);
        Errand.Step ws = e.step();
        if (ws != null && ws.type() == Errand.Type.WORK) { // 0.17.0: Work as runs from here, in her work activity
            local.maidbrain.outcomes.Outcomes.tick(maid, e, now); // 0.24.0
            if (local.maidbrain.routines.Runner.isRoutine(e) && !local.maidbrain.routines.Runner.tick(level, maid, e, now)) return;
            if (get(maid) == e && e.step() == ws) local.maidbrain.routines.WorkAs.tick(level, maid, e, ws, now);
            return;
        }
        boolean retreat = WorldTools.SAFETY.equals(e.kind); // 0.14.0: a retreat goes on whatever TLM's panic wants
        if (!brain.isActive(ERRAND.get()) && (retreat || !brain.isActive(Activity.PANIC)) && maid.canBrainMoving()) brain.setActiveActivityIfPossible(ERRAND.get());
    }

    // --- the errand's own activity -----------------------------------------------------------------------------------

    /** One step forward. */
    static void tick(ServerLevel level, EntityMaid maid, long now) {
        Errand e = get(maid);
        if (e == null) return;
        if (local.maidbrain.routines.Runner.isRoutine(e)) { // 0.17.0: a routine works on to its next action first
            if (!local.maidbrain.routines.Runner.tick(level, maid, e, now) || get(maid) != e) return;
        }
        Errand.Step s = e.step();
        if (s == null) {
            if (!local.maidbrain.routines.Runner.isRoutine(e)) done(maid);
            return;
        }
        if (s.type() == Errand.Type.WORK) return; // 0.17.0: from the keeper
        local.maidbrain.outcomes.Outcomes.tick(maid, e, now); // 0.24.0: the outcome log follows her steps
        net.minecraft.world.phys.Vec3 here = maid.position();
        if (e.lastSeen != null && e.lastSeenTime == now - 1 && e.lastSeen.distanceToSqr(here) > JUMP * JUMP) {
            stop(maid, new Why("called_away")); // a Servant Bell, a Trumpet, a command: someone wants her elsewhere
            return;
        }
        e.lastSeen = here;
        e.lastSeenTime = now;
        boolean retreat = WorldTools.SAFETY.equals(e.kind);
        if (retreat) Safety.hold(maid);
        boolean moving = s.type() == Errand.Type.GO_TO || s.type() == Errand.Type.GO_TO_MASTER || s.type() == Errand.Type.RETURN || s.type() == Errand.Type.FLEE
                || s.type() == Errand.Type.LEAD;
        area(level, maid, s);
        int minutes = MaidBrainConfig.ERRAND_TRAVEL_MINUTES.get();
        if (moving && now - e.stepStarted > minutes * 1200L) {
            fail(maid, new Why("too_long", minutes));
            return;
        }
        switch (s.type()) {
            case GO_TO -> {
                if (!level.dimension().location().toString().equals(s.dim())) {
                    fail(maid, new Why("other_dim", s.label()));
                    return;
                }
                Walk w = walkTo(maid, e, s.pos(), null, s.count() > 0 ? s.count() : ARRIVE, now); // 0.19.1: a check stops near enough to see
                if (w == Walk.ARRIVED) {
                    advance(maid, e, now);
                    Errand.Step n = e.step();
                    if (n != null && n.type() == Errand.Type.WAIT && MaidBrainConfig.REPORT_ERRANDS.get()) {
                        ReportTriggers.report(maid, "errand_arrived", ReportText.tr("maidbrain.report.errand_arrived", s.label(),
                                Journal.clock(level.getDayTime() + (n.until() - now))));
                    }
                } else if (w == Walk.STUCK) {
                    if (retreat) Safety.blocked(maid, e, now); // 0.14.0: no way to safety: away from the danger instead
                    else fail(maid, new Why("no_way", s.label(), Math.round(e.bestDistance)));
                }
            }
            case LEAD -> lead(level, maid, e, s, now);
            case GO_TO_MASTER -> {
                if (e.toMaster && WorldTools.GO.equals(e.kind)) {
                    Plan waiting = plan(maid);
                    if (waiting != null && !waiting.queue.isEmpty()) { // 0.13.1: another errand waits: on to it; the last one comes to her master
                        e.goingOn = waiting.queue.getFirst().what;
                        local.maidbrain.outcomes.Outcomes.skipped(maid, e); // 0.24.0: no line for a walk she leaves out
                        e.index = e.steps.size() - 1;
                        advance(maid, e, now);
                        return;
                    }
                }
                LivingEntity owner = masterOf.apply(maid);
                if (!(owner instanceof Player) || owner.level() != level) {
                    if (retreat) Safety.blocked(maid, e, now);
                    else fail(maid, new Why(owner == null ? "master_gone" : "master_other_dim"));
                    return;
                }
                Walk w = walkTo(maid, e, null, owner, NEAR_MASTER, now);
                if (w == Walk.ARRIVED) {
                    advance(maid, e, now);
                    Errand.Step n = e.step();
                    if (n != null && e.toMaster && WorldTools.GO.equals(e.kind)) {
                        report(maid, e, Outcome.DONE, null, 0); // 0.13.1: with her master now: she tells them; staying near a while and going home need no report
                        e.reported = true;
                        save(maid);
                    } else if (n != null && n.type() == Errand.Type.ACCOMPANY && MaidBrainConfig.REPORT_ERRANDS.get()) {
                        String until = Journal.clock(level.getDayTime() + (n.until() - now));
                        ReportTriggers.report(maid, "errand_arrived", ReportText.tr("maidbrain.report.errand_arrived.come", until),
                                ReportText.tr("maidbrain.journal.errand_arrived.come", masterName(maid), until));
                    }
                } else if (w == Walk.STUCK) {
                    if (retreat) Safety.blocked(maid, e, now);
                    else fail(maid, new Why("no_way_master"));
                }
            }
            case TAKE, STORE, LOOK -> ContainerSteps.tick(level, maid, e, s, now);
            case LOOK_AROUND -> lookAround(level, maid, e, s, now);
            case RECOVER -> Safety.recover(level, maid, e, s, now);
            case FLEE -> Safety.flee(level, maid, e, s, now);
            case SIT -> Safety.sit(level, maid, e, s, now);
            case ACCOMPANY -> {
                LivingEntity owner = masterOf.apply(maid);
                if (!(owner instanceof Player) || owner.level() != level || now >= s.until()) {
                    advance(maid, e, now); // time's up, or her master has gone: back home
                    return;
                }
                if (maid.distanceTo(owner) > ACCOMPANY_NEAR + 2) walkTo(maid, e, null, owner, ACCOMPANY_NEAR, now);
                else if (maid.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            }
            case FOLLOW -> {
                local.maidbrain.server.MaidCommands.apply(maid, local.maidbrain.net.Payloads.Action.FOLLOW, "");
                e.homeMode = false; // as it is now, so the keeper doesn't take it for her master's change
                advance(maid, e, now);
            }
            case GIVE -> {
                LivingEntity owner = masterOf.apply(maid);
                if (!(owner instanceof Player player) || owner.level() != level || maid.distanceTo(owner) > NEAR_MASTER + 2) {
                    fail(maid, new Why("master_not_near"));
                    return;
                }
                MaidItems.Given given = MaidItems.giveTo(maid, player, s.item(), s.label(), s.count());
                Errand.Item cls = s.items().isEmpty() || !ItemClass.is(s.items().getFirst().query()) ? null : s.items().getFirst(); // 0.26.2: of a class
                if (cls != null) local.maidbrain.outcomes.Outcomes.gave(maid, cls.query(), cls.count(), s.item(), given.count());
                else local.maidbrain.outcomes.Outcomes.gave(maid, s.item(), s.count(), given.count()); // 0.24.0
                if (given.count() > 0) {
                    e.given.add(given.describe());
                    Errand.takeOff(e.carried, s.item(), given.count()); // 0.21.1: handed over: no longer "taken" for a later Store
                }
                if (given.count() < s.count()) e.gone.add((s.count() - given.count()) + " " + s.label());
                boolean lastGive = e.index + 1 >= e.steps.size() || e.steps.get(e.index + 1).type() != Errand.Type.GIVE;
                if (lastGive && e.given.size() <= e.givenMark) { // 0.21.1: nothing handed over by this action (it was: on the whole errand)
                    fail(maid, new Why("nothing_left", joinItems(e.gone.subList(Math.min(e.goneMark, e.gone.size()), e.gone.size()))));
                    return;
                }
                advance(maid, e, now);
            }
            case WAIT -> {
                BlockPos at = s.pos();
                if (at != null && maid.blockPosition().distSqr(at) > WAIT_LEFT * WAIT_LEFT) {
                    stop(maid, new Why("taken_away", s.label()));
                    return;
                }
                if (now >= s.until()) {
                    advance(maid, e, now);
                    return;
                }
                if (at != null && maid.blockPosition().distSqr(at) > 16) walkTo(maid, e, at, null, ARRIVE, now);
                else if (maid.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            }
            case RETURN -> {
                Plan waiting = plan(maid);
                if (waiting != null && !waiting.queue.isEmpty()) { // 0.12.1: another errand waits: on to it from here, not back first
                    e.goingOn = waiting.queue.getFirst().what;
                    local.maidbrain.outcomes.Outcomes.skipped(maid, e); // 0.24.0: no line for a walk she leaves out
                    advance(maid, e, now);
                    return;
                }
                if (e.homeMode) {
                    BlockPos home = homeCenter(maid);
                    if (home == null) {
                        local.maidbrain.outcomes.Outcomes.skipped(maid, e);
                        advance(maid, e, now);
                        return;
                    }
                    double arrive = Math.max(2, maid.getRestrictRadius() - 2);
                    Walk w = walkTo(maid, e, home, null, arrive, now);
                    if (w == Walk.ARRIVED) advance(maid, e, now);
                    else if (w == Walk.STUCK) fail(maid, new Why("no_way_home"));
                } else {
                    LivingEntity owner = masterOf.apply(maid);
                    if (owner == null || owner.level() != level) {
                        local.maidbrain.outcomes.Outcomes.skipped(maid, e);
                        advance(maid, e, now); // following takes over once her master is about again
                        return;
                    }
                    Walk w = walkTo(maid, e, null, owner, NEAR_MASTER, now);
                    if (w != Walk.WALKING) advance(maid, e, now); // stuck: TLM's following takes over (and teleports her)
                }
            }
        }
    }

    /**
     * Her usual activity back: the default (idle) at once, then TLM's schedule (which waits 20 ticks between updates;
     * until then its own behaviour in the idle activity does it).
     */
    private static void usual(Brain<EntityMaid> brain, EntityMaid maid) {
        brain.useDefaultActivity();
        MaidUpdateActivityFromSchedule.updateActivityFromSchedule(maid);
    }

    /** The centre of her home area for the time of day now (home mode), or null. */
    @Nullable
    static BlockPos homeCenter(EntityMaid maid) {
        if (!maid.isHomeModeEnable()) return null;
        maid.getSchedulePos().restrictTo(maid);
        return maid.getRestrictCenter();
    }

    static void advance(EntityMaid maid, Errand e, long now) {
        local.maidbrain.outcomes.Outcomes.advancing(maid, e, now); // 0.24.0: before the step changes
        e.next(now);
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        maid.getBrain().eraseMemory(MemoryModuleType.PATH);
        if (e.step() == null) {
            if (local.maidbrain.routines.Runner.isRoutine(e)) local.maidbrain.routines.Runner.stepsDone(maid, e, now); // 0.17.0
            else done(maid);
            return;
        }
        save(maid);
        if (maid.level() instanceof ServerLevel level) area(level, maid, e.step());
    }

    /**
     * Her loaded area for this step: kept for every step but waiting (also between two walks, or she'd stop ticking
     * there before the next one starts), released while she waits.
     */
    private static void area(ServerLevel level, EntityMaid maid, @Nullable Errand.Step s) {
        ErrandTickets tickets = ErrandTickets.get(level.getServer());
        if (s == null) return; // 0.17.0: a routine between actions keeps what it had
        if (s.type() != Errand.Type.WAIT && MaidBrainConfig.ERRAND_LOAD_AREA.get()) tickets.hold(maid);
        else tickets.release(level.getServer(), maid.getUUID());
    }

    /** 0.21.5, leading: she waits when her master is farther than this behind her, and goes on once they're this near. */
    public static final double LEAD_WAIT = 10, LEAD_GO_ON = 5;
    /** ... gives up after waiting this long for them (game ticks), and is there when they're this near. */
    public static long LEAD_GIVE_UP = 1200;
    static final double LEAD_THERE = 8;

    /** 0.21.5: one tick of leading her master (see {@link Errand.Type#LEAD}). */
    static void lead(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, long now) {
        if (!level.dimension().location().toString().equals(s.dim())) {
            fail(maid, new Why("other_dim", s.label()));
            return;
        }
        LivingEntity owner = masterOf.apply(maid);
        if (!(owner instanceof Player) || owner.level() != level) {
            stop(maid, new Why(owner == null ? "master_gone" : "master_other_dim"));
            return;
        }
        double md = maid.distanceTo(owner);
        double near = s.count() > 0 ? s.count() : ARRIVE;
        boolean behind = e.leadPaused ? md > LEAD_GO_ON : md > LEAD_WAIT;
        if (behind) {
            if (!e.leadPaused) {
                e.leadPaused = true;
                e.leadWaitSince = now;
            }
            if (maid.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            maid.getNavigation().stop();
            maid.getLookControl().setLookAt(owner, 30, 30);
            e.stepStarted++; // waiting for them doesn't count towards the time an errand may take
            if (now - e.leadWaitSince > LEAD_GIVE_UP) stop(maid, new Why("not_following", s.label()));
            return;
        }
        if (e.leadPaused) {
            e.leadPaused = false;
            e.lastProgressCheck = now; // the wait wasn't her being stuck
            e.lastWalkSet = 0;
        }
        Walk w = walkTo(maid, e, s.pos(), null, near, now);
        if (w == Walk.STUCK) {
            fail(maid, new Why("no_way", s.label(), Math.round(e.bestDistance)));
            return;
        }
        if (w != Walk.ARRIVED) return;
        if (md > LEAD_THERE) { // there, but they aren't yet: wait for them here
            e.leadPaused = true;
            e.leadWaitSince = now;
            return;
        }
        if (maid.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        double dx = s.pos().getX() + 0.5 - maid.getX(), dz = s.pos().getZ() + 0.5 - maid.getZ();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
        maid.setYRot(yaw);
        maid.setYHeadRot(yaw);
        maid.setYBodyRot(yaw);
        if (MaidBrainConfig.REPORT_ERRANDS.get()) { // 0.21.7: before advancing: a "return" already home, or nothing after, ends the errand there
            ReportTriggers.report(maid, "errand_done", ReportText.tr("maidbrain.report.errand_done.lead", s.label()),
                    ReportText.tr("maidbrain.journal.errand_done.lead", masterName(maid), s.label()));
            e.reported = true; // what follows (staying, going back) needs no report of its own
        }
        advance(maid, e, now);
    }

    enum Walk { WALKING, ARRIVED, STUCK }

    /**
     * 0.24.0, for the outcome log: where a walking step goes, as it begins (a place's spot; where her master stands; her
     * home area's centre or her master for going back), or null.
     */
    @Nullable
    public static BlockPos walkTarget(EntityMaid maid, Errand.Step s) {
        return switch (s.type()) {
            case GO_TO, LEAD -> s.pos(); // 0.26.6: leading her master, to the place (Planner's want)
            case GO_TO_MASTER -> {
                LivingEntity owner = masterOf.apply(maid);
                yield owner == null || owner.level() != maid.level() ? null : owner.blockPosition();
            }
            case RETURN -> {
                if (maid.isHomeModeEnable()) yield maid.getRestrictCenter();
                LivingEntity owner = masterOf.apply(maid);
                yield owner == null || owner.level() != maid.level() ? null : owner.blockPosition();
            }
            default -> null;
        };
    }

    /**
     * Walks towards a spot or an entity: the walk target set again every two seconds (TLM's and vanilla's walking do
     * the rest, heading towards targets beyond the path range); every five seconds a progress check: not a block nearer
     * than her best so far counts as stuck once (the path is dropped, so another is tried); {@link #STUCK_LIMIT} in a
     * row and she gives up.
     */
    static Walk walkTo(EntityMaid maid, Errand e, @Nullable BlockPos pos, @Nullable Entity entity, double arrive, long now) {
        return walkTo(maid, e, pos, entity, arrive, now, STUCK_LIMIT);
    }

    /** The same, giving up after {@code stuckLimit} checks without progress. */
    static Walk walkTo(EntityMaid maid, Errand e, @Nullable BlockPos pos, @Nullable Entity entity, double arrive, long now, int stuckLimit) {
        double dx, dy, dz;
        if (entity != null) {
            dx = entity.getX() - maid.getX();
            dy = entity.getY() - maid.getY();
            dz = entity.getZ() - maid.getZ();
        } else {
            dx = pos.getX() + 0.5 - maid.getX();
            dy = pos.getY() - maid.getY();
            dz = pos.getZ() + 0.5 - maid.getZ();
        }
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat <= arrive && Math.abs(dy) <= 3) return Walk.ARRIVED;
        if (entity == null && !WorldTools.SAFETY.equals(e.kind)) SetBack.watch(maid, e, pos, now); // 0.26.8
        Brain<EntityMaid> brain = maid.getBrain();
        // 0.26.0 (Planner's find in the test world: 9 of 27 walks from the Field to the bunker started 19 to 41 ticks
        // slow): a walk target that isn't her errand's (TLM's walk back into her home area at 0.3, set as her brain is
        // rebuilt when Work as gives her task back) is replaced at once, not at the next refresh up to 40 ticks later
        boolean foreign = brain.getMemory(MemoryModuleType.WALK_TARGET).map(w -> !isErrandWalk(maid, w)).orElse(false);
        if (!brain.hasMemoryValue(MemoryModuleType.WALK_TARGET) || now - e.lastWalkSet >= WALK_REFRESH || foreign) {
            float speed = WorldTools.SAFETY.equals(e.kind) ? Safety.SPEED : SPEED;
            if (entity != null) BehaviorUtils.setWalkAndLookTargetMemories(maid, entity, speed, 1);
            else BehaviorUtils.setWalkAndLookTargetMemories(maid, pos, speed, 1);
            noteWalk(maid);
            e.lastWalkSet = now;
        }
        double dist = Math.sqrt(flat * flat + dy * dy);
        if (e.lastProgressCheck == 0) {
            e.lastProgressCheck = now;
            e.bestDistance = dist;
        } else if (now - e.lastProgressCheck >= PROGRESS_EVERY) {
            e.lastProgressCheck = now;
            if (dist < e.bestDistance - 1) {
                e.bestDistance = dist;
                e.stuckChecks = 0;
            } else if (++e.stuckChecks >= stuckLimit) {
                return Walk.STUCK;
            } else {
                brain.eraseMemory(MemoryModuleType.PATH);
            }
        }
        return Walk.WALKING;
    }

    // --- events ---------------------------------------------------------------------------------------------------------

    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof EntityMaid maid && !maid.level().isClientSide && get(maid) != null) {
            end(maid, Outcome.FAILED, null, false, true); // her death is its own report
        }
    }

    /** Taken out of the world (TLM's film, a command, another dimension): her loaded area goes; the errand stays with her. */
    static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof EntityMaid maid) || !(event.getLevel() instanceof ServerLevel level)) return;
        Entity.RemovalReason why = maid.getRemovalReason();
        if (why == Entity.RemovalReason.UNLOADED_TO_CHUNK || why == Entity.RemovalReason.UNLOADED_WITH_PLAYER) return;
        if (ErrandTickets.get(level.getServer()).of(maid.getUUID()) != null) ErrandTickets.get(level.getServer()).release(level.getServer(), maid.getUUID());
        LIVE.remove(maid);
    }

    static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % ErrandTickets.SWEEP_TICKS == 0) ErrandTickets.get(event.getServer()).sweep(event.getServer());
    }

    /**
     * What she's doing, for her context: "on her way to X (40 blocks to go) (asked: X); waiting after it: bring 2
     * Bread, go to the gate"; null when she has no errand.
     */
    @Nullable
    public static String describe(EntityMaid maid) {
        String d = doingNow(maid);
        if (d == null) return null;
        List<Errand> q = queue(maid);
        return d + " (asked: " + get(maid).what + ")" + (q.isEmpty() ? "" : "; waiting after it: " + String.join(", ", q.stream().map(Errands::summary).toList()));
    }

    /** What her errand has her doing now, for the screen: "on her way to X (40 blocks to go), 2 more waiting"; null when none. */
    @Nullable
    public static String doing(EntityMaid maid) {
        String d = doingNow(maid);
        int q = queue(maid).size();
        return d == null ? null : q == 0 ? d : d + ", " + q + " more waiting";
    }

    /** For the Mind tab (0.13.0): how far her look-around has got (0 to 3). */
    public static int lookPhase(Errand e) {
        return e.lookPhase;
    }

    /** For the Mind tab's Details: her walking state on this step. */
    public static String walkState(Errand e) {
        return "nearest so far " + (e.bestDistance == Double.MAX_VALUE ? "-" : String.format(java.util.Locale.ROOT, "%.1f", e.bestDistance))
                + " · stuck checks " + e.stuckChecks;
    }

    /** "go to the gate", "bring 2 Bread". */
    public static String summary(Errand e) {
        return switch (e.kind) {
            case WorldTools.GO -> "go to " + e.what;
            case WorldTools.GIVE -> "bring " + e.what;
            case WorldTools.FETCH -> "fetch " + e.what;
            case WorldTools.PUT -> "put away " + e.what;
            case WorldTools.LOOK -> "look in the containers at " + e.what;
            case WorldTools.CHECK -> "check on " + e.what;
            case WorldTools.COME -> "come to her master";
            case WorldTools.SAFETY -> "get to safety (" + e.what + ")";
            case WorldTools.SIT_BACK -> "go back to where she sat";
            case local.maidbrain.routines.Runner.ONCE -> "run " + e.what;
            case local.maidbrain.routines.Runner.TASK -> "her routine task (" + e.what + ")";
            default -> e.what;
        };
    }

    /** What her errand has her doing now ("on her way to X (40 blocks to go)"), or null. */
    @Nullable
    public static String doingNow(EntityMaid maid) {
        Errand e = get(maid);
        Errand.Step s = e == null ? null : e.step();
        if (s == null) return local.maidbrain.routines.Runner.isRoutine(e) ? "running " + e.what + " (between steps)" : null;
        return switch (s.type()) {
            case GO_TO -> (WorldTools.SAFETY.equals(e.kind) ? "falling back to " : "on her way to ") + s.label() + (s.pos() != null && s.dim() != null && s.dim().equals(maid.level().dimension().location().toString())
                    ? " (" + Math.round(Math.sqrt(maid.blockPosition().distSqr(s.pos()))) + " blocks to go)" : "");
            case GO_TO_MASTER -> "coming to her master";
            case LEAD -> (e.leadPaused ? "waiting for her master to catch up, leading them to " : "leading her master to ") + s.label()
                    + (s.pos() != null && s.dim() != null && s.dim().equals(maid.level().dimension().location().toString())
                    ? " (" + Math.round(Math.sqrt(maid.blockPosition().distSqr(s.pos()))) + " blocks to go)" : "");
            case GIVE -> "handing over " + s.label();
            case WAIT -> "staying at " + s.label() + " until " + Journal.clock(maid.level().getDayTime() + (s.until() - maid.level().getGameTime()));
            case RETURN -> e.homeMode ? "on her way back home" : "on her way back to her master";
            case TAKE, STORE, LOOK -> ContainerSteps.doing(e, s);
            case ACCOMPANY -> "staying near her master until " + Journal.clock(maid.level().getDayTime() + (s.until() - maid.level().getGameTime()));
            case FOLLOW -> "about to follow her master";
            case LOOK_AROUND -> "looking around at " + s.label();
            case RECOVER, FLEE, SIT -> Safety.doing(maid, e, s);
            case WORK -> "working as " + s.label() + " here until " + Journal.clock(maid.level().getDayTime() + (s.until() - maid.level().getGameTime()));
        };
    }

    // --- the brain parts ---------------------------------------------------------------------------------------------

    /** Adds the errand activity to a freshly made maid brain (from {@code MaidBrainMixin}). */
    public static void addActivity(Brain<EntityMaid> brain) {
        if (!available()) return;
        brain.addActivityWithConditions(ERRAND.get(), ImmutableList.of(Pair.of(0, new Walker())),
                ImmutableSet.of(Pair.of(ON_ERRAND.get(), MemoryStatus.VALUE_PRESENT)));
    }

    /** Maid Brain's part in every maid's brain: the errand memory and the keeper (new for each brain). */
    public static final class Extra implements com.github.tartaricacid.touhoulittlemaid.api.entity.ai.IExtraMaidBrain {
        @Override
        public java.util.List<MemoryModuleType<?>> getExtraMemoryTypes() {
            return java.util.List.of(ON_ERRAND.get());
        }

        @Override
        public java.util.List<Pair<Integer, net.minecraft.world.entity.ai.behavior.BehaviorControl<? super EntityMaid>>> getCoreBehaviors() {
            return java.util.List.of(Pair.of(0, new Keeper()));
        }
    }

    /** In her core activity: {@link #keep} every tick. */
    public static final class Keeper extends Behavior<EntityMaid> {
        public Keeper() {
            super(Map.of(), 20);
        }

        @Override
        protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
            return available();
        }

        @Override
        protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
            return true;
        }

        @Override
        protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
            keep(level, maid);
        }

        @Override
        protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
            keep(level, maid);
        }
    }

    /** The errand activity's one behaviour: {@link #tick} every tick while she's on an errand. */
    public static final class Walker extends Behavior<EntityMaid> {
        public Walker() {
            super(Map.of(), 1200);
        }

        @Override
        protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
            return get(maid) != null;
        }

        @Override
        protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
            return get(maid) != null;
        }

        @Override
        protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
            Errands.tick(level, maid, gameTime);
        }

        @Override
        protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
            Errands.tick(level, maid, gameTime);
        }
    }
}
