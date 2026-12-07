package local.maidbrain.routines;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.report.ReportText;
import local.maidbrain.report.ReportTriggers;
import local.maidbrain.routine.Interp;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Render;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import local.maidbrain.world.MaidItems;
import local.maidbrain.world.Places;
import local.maidbrain.world.Safety;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.schedule.Activity;
import net.neoforged.neoforge.attachment.AttachmentType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Runs routines (0.17.0, section 2 of the build tab): the run lives beside the errand keeper (it survives TLM rebuilding
 * her brain), works through the control pieces itself ({@link Interp}) and hands each action to the errand engine as
 * errand steps, so walking, getting unstuck, keeping her area loaded, doors, the Mind tab and getting to safety work as
 * for errands.
 *
 * <p>Run once: an errand of its own kind ({@link #ONCE}), queued like any errand; it ends with one report. As her task:
 * her TLM task is Routine ({@link RoutineTask}); in her work shift the run goes as an errand of kind {@link #TASK}, which
 * anything else (an errand from her master, getting to safety, being sat down, a change of home mode, the end of her
 * shift) pauses: she picks up at the piece she was on, timed pieces with the time left, counted ones with what's left,
 * moving ones again. When a run ends she starts again after the pause; when one fails she stops the task and reports.
 */
public final class Runner {
    private Runner() {}

    /** Errand kinds: a routine run once, and the errand of her routine task. */
    public static final String ONCE = "run_routine", TASK = "routine_task";
    /** Ticks between checks of a Wait until's condition. */
    static final int WAIT_CHECK = 20;
    /** Most reports and notes worked through in one tick. */
    static final int SAYS_PER_TICK = 16;

    /** Her routine task: which routine (by name), and the run going on ({@link Run#save()}). */
    public static final Supplier<AttachmentType<CompoundTag>> DATA = Errands.ATTACHMENTS.register("routine",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC, t -> !t.isEmpty()).build());

    /** 0.17.2: the walk back to where a timed piece began, when she's farther than this (blocks), and its label. */
    static final int WALK_BACK = 3;
    public static final String BACK = "where she left off";

    /** Loads this class (and so registers {@link #DATA}) before the attachment register is handed to the bus. */
    public static void init() {}

    // ---- a run ----------------------------------------------------------------------------------------------------

    /** A routine being run: its program and where she is in it. Saved in the errand (once) or on her (as her task). */
    public static final class Run {
        public final String name;
        public final String json;
        public final boolean task;
        @Nullable
        private transient Program program;
        public Interp.State st = Interp.State.start();
        /** The action that was cut off is to start again (as her task). */
        public boolean resume;
        /** Ticks of a timed piece left when it was cut off (0: none). */
        public long remaining;
        /** 0.17.2: where the timed piece she's on began (Stay, Wait until, Work as), to walk back to when it's picked up. */
        @Nullable
        public BlockPos timedAt;
        public String timedDim = "";
        /**
         * For a hand-over cut off: how many of each kind so far. (0.21.1: a Take cut off keeps {@link #actionTaken}
         * instead; a run paused by an older version may still carry a Take's counts here, and they're taken off its count.)
         */
        public int[] doneCounts = new int[0];
        /** 0.17.8: the count her counted piece started with (worked out then; 0 all of it), -1 for none. */
        public int itemCount = -1;
        /** What she took in this run, all of it (for the end report). */
        public final List<Errand.Item> taken = new ArrayList<>();
        /**
         * 0.21.1: what she took in this run and hasn't put away or handed over since (for Store "taken"); and, for a Take
         * cut off as her task, what that Take had taken by then: the errand that picks it up starts with it
         * ({@link Errand#actionTaken}), so it takes what's still missing, once.
         */
        public final List<Errand.Item> carried = new ArrayList<>(), actionTaken = new ArrayList<>();
        /** 0.21.2: for a Store cut off as her task, what that Store had put away by then ({@link Errand#actionStored}). */
        public final List<Errand.Item> actionStored = new ArrayList<>();
        /** As her task: the run ended; the next starts at {@link #restartAt}. */
        public boolean between;
        public long restartAt;
        /** As her task: paused to get to safety, at this time (0: not). */
        public long safetySince;
        /** Not saved: when a Wait until's condition was last checked. */
        public transient long waitChecked;
        /** 0.26.6, not saved: its begin line is written (it begins once; a run picked up after a reload has began set). */
        public transient boolean beginWritten;
        /** 0.17.3, not saved: she paused it herself (cancel_errand); it picks up no sooner than this. */
        public transient long holdUntil;
        /** 0.17.2: the last thing the run did was a Report piece (its end isn't told again). */
        public boolean lastReported;
        /** The step that failed last (for the report when the run stops there). */
        @Nullable
        public String failedAt;

        /** 0.21.5: this run's own id: the places it marks for itself go when it ends. */
        public String id = Long.toHexString(java.util.concurrent.ThreadLocalRandom.current().nextLong());
        /**
         * 0.24.0, the outcome log: when the run began (game time; 0: not yet), when it was paused (0: it isn't), and the
         * ticks it spent paused so far; and (not saved) whether its line is written.
         */
        public long began, pausedAt, pausedTicks;
        public transient boolean logged;

        /**
         * 0.26.3: the routine as this run runs it, with its calls filled in as it began (null: it has none, the run is its
         * JSON). Saved with the run: a routine saved meanwhile is used from the next run on.
         */
        @Nullable
        public String expanded;
        /** 0.26.3, not saved: whether the run's calls were looked at (filled in, or it has none). */
        transient boolean callsChecked;

        public Run(String name, String json, boolean task) {
            this.name = name;
            this.json = json;
            this.task = task;
        }

        @Nullable
        public Program program() {
            if (program == null) {
                ProgramJson.Read r = ProgramJson.read(expanded != null ? expanded : json);
                program = r.program();
            }
            return program;
        }

        /** The step she's on (an action going on, or cut off), or null. */
        @Nullable
        public Program.Step action() {
            Program p = program();
            if (p == null || st.actionBlock == null || st.actionIndex < 0) return null;
            try {
                return Interp.block(p, st.actionBlock).get(st.actionIndex);
            } catch (RuntimeException e) {
                return null;
            }
        }

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("name", name);
            t.putString("json", json);
            if (expanded != null) t.putString("expanded", expanded); // 0.26.3
            t.putBoolean("task", task);
            t.putString("id", id);
            ListTag frames = new ListTag();
            for (Interp.Frame f : st.frames) {
                CompoundTag ft = new CompoundTag();
                ft.putString("b", f.block);
                ft.putString("k", f.kind);
                ft.putInt("i", f.index);
                ft.putInt("r", f.round);
                ft.putInt("t", f.times);
                if (f.values != null) { // 0.26.3: a call's values (numbers, true-or-false, text)
                    CompoundTag vt = new CompoundTag();
                    for (java.util.Map.Entry<String, Object> en : f.values.entrySet()) {
                        if (en.getValue() instanceof Double d) vt.putDouble(en.getKey(), d);
                        else if (en.getValue() instanceof Boolean b) vt.putBoolean(en.getKey(), b);
                        else vt.putString(en.getKey(), String.valueOf(en.getValue()));
                    }
                    ft.put("vals", vt);
                }
                frames.add(ft);
            }
            t.put("frames", frames);
            t.putBoolean("worked", st.lastWorked);
            if (!st.lastWhy.isEmpty()) t.putString("why", st.lastWhy); // 0.26.0
            t.putInt("actions", st.actions);
            if (st.failure != null) t.putString("failure", st.failure);
            if (st.actionBlock != null) {
                t.putString("actionBlock", st.actionBlock);
                t.putInt("actionIndex", st.actionIndex);
            }
            if (resume) t.putBoolean("resume", true);
            if (lastReported) t.putBoolean("lastReported", true);
            if (remaining > 0) t.putLong("remaining", remaining);
            if (timedAt != null) {
                t.putLong("timedAt", timedAt.asLong());
                t.putString("timedDim", timedDim);
            }
            if (doneCounts.length > 0) t.putIntArray("doneCounts", doneCounts);
            if (itemCount >= 0) t.putInt("itemCount", itemCount);
            if (!taken.isEmpty()) t.put("taken", items(taken));
            t.put("carried", items(carried)); // 0.21.1: always, also empty: a run saved without it is an older version's
            if (!actionTaken.isEmpty()) t.put("actionTaken", items(actionTaken));
            if (!actionStored.isEmpty()) t.put("actionStored", items(actionStored));
            if (between) t.putBoolean("between", true);
            if (restartAt != 0) t.putLong("restartAt", restartAt);
            if (safetySince != 0) t.putLong("safetySince", safetySince);
            if (failedAt != null) t.putString("failedAt", failedAt);
            if (began != 0) t.putLong("began", began);
            if (pausedAt != 0) t.putLong("pausedAt", pausedAt);
            if (pausedTicks != 0) t.putLong("pausedTicks", pausedTicks);
            return t;
        }

        private static ListTag items(List<Errand.Item> list) {
            ListTag l = new ListTag();
            for (Errand.Item i : list) {
                CompoundTag it = new CompoundTag();
                it.putString("q", i.query());
                it.putString("id", i.id());
                it.putString("name", i.name());
                it.putInt("n", i.count());
                l.add(it);
            }
            return l;
        }

        private static void items(CompoundTag t, String key, List<Errand.Item> into) {
            for (Tag x : t.getList(key, Tag.TAG_COMPOUND)) {
                CompoundTag it = (CompoundTag) x;
                into.add(new Errand.Item(it.getString("q"), it.getString("id"), it.getString("name"), it.getInt("n")));
            }
        }

        @Nullable
        public static Run load(CompoundTag t) {
            if (t == null || !t.contains("json")) return null;
            Run r = new Run(t.getString("name"), t.getString("json"), t.getBoolean("task"));
            if (t.contains("expanded")) { // 0.26.3: it goes on in what it began with
                r.expanded = t.getString("expanded");
                r.callsChecked = true;
            }
            if (!t.getString("id").isEmpty()) r.id = t.getString("id");
            r.st = new Interp.State();
            for (Tag x : t.getList("frames", Tag.TAG_COMPOUND)) {
                CompoundTag ft = (CompoundTag) x;
                Interp.Frame f = new Interp.Frame(ft.getString("b"), ft.getString("k"));
                f.index = ft.getInt("i");
                f.round = ft.getInt("r");
                f.times = ft.getInt("t");
                if (ft.contains("vals")) { // 0.26.3: a call's values
                    f.values = new java.util.LinkedHashMap<>();
                    CompoundTag vt = ft.getCompound("vals");
                    for (String k : vt.getAllKeys()) {
                        Tag v = vt.get(k);
                        if (v instanceof net.minecraft.nbt.StringTag st) f.values.put(k, st.getAsString());
                        else if (v instanceof net.minecraft.nbt.ByteTag bt) f.values.put(k, bt.getAsByte() != 0);
                        else if (v instanceof net.minecraft.nbt.NumericTag nt) f.values.put(k, nt.getAsDouble());
                    }
                }
                r.st.frames.add(f);
            }
            r.st.lastWorked = t.getBoolean("worked");
            r.st.lastWhy = t.contains("why") ? t.getString("why") : r.st.lastWorked ? "" : "step";
            r.st.actions = t.getInt("actions");
            r.st.failure = t.contains("failure") ? t.getString("failure") : null;
            if (t.contains("actionBlock")) {
                r.st.actionBlock = t.getString("actionBlock");
                r.st.actionIndex = t.getInt("actionIndex");
            }
            r.resume = t.getBoolean("resume");
            r.lastReported = t.getBoolean("lastReported");
            r.remaining = t.getLong("remaining");
            if (t.contains("timedAt")) {
                r.timedAt = BlockPos.of(t.getLong("timedAt"));
                r.timedDim = t.getString("timedDim");
            }
            r.doneCounts = t.getIntArray("doneCounts");
            r.itemCount = t.contains("itemCount") ? t.getInt("itemCount") : -1;
            items(t, "taken", r.taken);
            if (t.contains("carried", Tag.TAG_LIST)) items(t, "carried", r.carried);
            else r.carried.addAll(r.taken); // an older version's run: "taken" was all she took
            items(t, "actionTaken", r.actionTaken);
            items(t, "actionStored", r.actionStored);
            r.between = t.getBoolean("between");
            r.restartAt = t.getLong("restartAt");
            r.safetySince = t.getLong("safetySince");
            r.failedAt = t.contains("failedAt") ? t.getString("failedAt") : null;
            r.began = t.getLong("began");
            r.pausedAt = t.getLong("pausedAt");
            r.pausedTicks = t.getLong("pausedTicks");
            return r;
        }
    }

    public static boolean isRoutine(@Nullable Errand e) {
        return e != null && (ONCE.equals(e.kind) || TASK.equals(e.kind));
    }

    public static boolean isTask(@Nullable Errand e) {
        return e != null && TASK.equals(e.kind);
    }

    /** "the routine "Morning harvest"". */
    public static String what(String name) {
        return "the routine \"" + name + "\"";
    }

    /** The run of a routine errand: the errand's own (once) or her task's. */
    @Nullable
    public static Run run(EntityMaid maid, Errand e) {
        if (e.run instanceof Run r) return r;
        Run r = TASK.equals(e.kind) ? taskRun(maid) : Run.load(e.routine);
        e.run = r;
        return r;
    }

    // ---- her routine task: which routine, and its run ---------------------------------------------------------------

    /** The name of the routine she runs as her task, or "". */
    public static String taskRoutine(EntityMaid maid) {
        return maid.hasData(DATA.get()) ? maid.getData(DATA.get()).getString("name") : "";
    }

    /**
     * 0.17.2: the name of her task's routine as it's called now: a rename since (in the editor, by her, by another
     * maid) is followed and what she keeps is updated; "" for none. Server side.
     */
    public static String taskRoutineNow(EntityMaid maid) {
        String name = taskRoutine(maid);
        if (name.isEmpty() || maid.getOwnerUUID() == null || !(maid.level() instanceof ServerLevel level)) return name;
        RoutineStore.Entry e = RoutineStore.get(level.getServer()).current(maid.getOwnerUUID(), name);
        if (e == null || e.name().equals(name)) return name;
        CompoundTag t = maid.getData(DATA.get()).copy();
        t.putString("name", e.name());
        maid.setData(DATA.get(), t);
        local.maidbrain.mind.MindTrace.routineStep(maid, e.name(), "her task", "renamed from \"" + name + "\"");
        return e.name();
    }

    /** Sets the routine she runs as her task (a new run starts from Start); "" for none. */
    public static void setTaskRoutine(EntityMaid maid, String name) {
        CompoundTag t = new CompoundTag();
        if (!name.isBlank()) t.putString("name", name);
        TASK_RUNS.remove(maid.getUUID());
        if (t.isEmpty()) maid.removeData(DATA.get());
        else maid.setData(DATA.get(), t);
        Errand e = Errands.get(maid);
        if (isTask(e)) {
            local.maidbrain.outcomes.Outcomes.endBy(maid, "master", "routine_changed"); // 0.24.0
            Errands.endQuietly(maid, "her routine was changed");
        }
    }

    private static final java.util.Map<java.util.UUID, Run> TASK_RUNS = new java.util.concurrent.ConcurrentHashMap<>();

    @Nullable
    static Run taskRun(EntityMaid maid) {
        Run r = TASK_RUNS.get(maid.getUUID());
        if (r != null) return r;
        if (!maid.hasData(DATA.get())) return null;
        CompoundTag t = maid.getData(DATA.get());
        if (!t.contains("run", Tag.TAG_COMPOUND)) return null;
        r = Run.load(t.getCompound("run"));
        if (r != null) TASK_RUNS.put(maid.getUUID(), r);
        return r;
    }

    static void saveTaskRun(EntityMaid maid, @Nullable Run r) {
        CompoundTag t = maid.hasData(DATA.get()) ? maid.getData(DATA.get()).copy() : new CompoundTag();
        if (r == null) {
            t.remove("run");
            TASK_RUNS.remove(maid.getUUID());
        } else {
            t.put("run", r.save());
            TASK_RUNS.put(maid.getUUID(), r);
        }
        if (t.isEmpty()) maid.removeData(DATA.get());
        else maid.setData(DATA.get(), t);
    }

    static void save(EntityMaid maid, Errand e, Run r) {
        if (r.task) saveTaskRun(maid, r);
        else e.routine = r.save();
        Errands.saveNow(maid);
    }

    public static boolean onTask(EntityMaid maid) {
        return maid.getTask().getUid().equals(RoutineTask.UID);
    }

    static boolean onShift(EntityMaid maid) {
        return maid.getScheduleDetail() == Activity.WORK;
    }

    // ---- starting ---------------------------------------------------------------------------------------------------

    /** Runs a routine once: an errand, queued like any other (counting towards the ones that may wait). */
    public static Errands.Taken runOnce(EntityMaid maid, String name, String json) {
        Run r = new Run(name, json, false);
        Errand e = new Errand(ONCE, what(name), List.of(), maid.level().getGameTime(), maid.isHomeModeEnable());
        e.routine = r.save();
        return Errands.submit(maid, e);
    }

    /**
     * Every tick from the errand keeper, with no errand going on: her routine task starts or picks up in her work shift,
     * when she's free to.
     */
    public static void keep(ServerLevel level, EntityMaid maid, long now) {
        if (!onTask(maid) || !MaidBrainConfig.ROUTINES.get()) return;
        if (!onShift(maid) || maid.isMaidInSittingPose() || maid.isSleeping() || maid.isNoAi() || maid.isLeashed() || Safety.retreating(maid)) return;
        if (maid.isPassenger()) return;
        if ((now + maid.getId()) % 10 != 0) return;
        String name = taskRoutineNow(maid); // 0.17.2: follows renames
        if (name.isEmpty()) return;
        if (waitsWhileFollowing(maid)) { // 0.26.8 (the user's decision): her routine task is her work around the home
            followWait(maid, name);
            return;
        }
        WAITING.remove(maid.getUUID());
        Run r = taskRun(maid);
        if (r != null && r.between && now < r.restartAt) return;
        if (r != null && now < r.holdUntil) return; // 0.17.3: she paused it herself; the errand she calls next comes first
        if (r == null || r.between) {
            RoutineStore.Entry entry = maid.getOwnerUUID() == null ? null : RoutineStore.get(level.getServer()).find(maid.getOwnerUUID(), name);
            if (entry == null) {
                stopTask(maid, r == null ? new Run(name, "{}", true) : r, "the routine \"" + name + "\" isn't there any more (renamed or deleted)", null);
                return;
            }
            r = new Run(entry.name(), entry.now().json(), true);
            if (r.program() == null) {
                stopTask(maid, r, "the routine \"" + name + "\" can't be read", null);
                return;
            }
            saveTaskRun(maid, r);
        }
        if (r.safetySince != 0) {
            BlockPos to = destination(maid, r);
            if (to != null && Safety.dangerAt(maid, to)) {
                if (now - r.safetySince > MaidBrainConfig.ERRAND_TRAVEL_MINUTES.get() * 1200L) {
                    stopTask(maid, r, "the danger where she was going hadn't cleared", r.action());
                }
                return;
            }
            r.safetySince = 0;
        }
        Errand e = new Errand(TASK, what(r.name), List.of(), now, maid.isHomeModeEnable());
        e.taken.addAll(r.taken);
        e.carried.addAll(r.carried);
        e.run = r;
        Errands.startOwn(maid, e);
    }

    /** 0.26.8: maids whose routine task waits because she follows her master, and who have been told so (not saved). */
    private static final java.util.Set<java.util.UUID> WAITING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** 0.26.8: whether her routine task waits now: she follows her master (home mode off) and the setting says it waits. */
    public static boolean waitsWhileFollowing(EntityMaid maid) {
        return MaidBrainConfig.ROUTINE_FOLLOW_WAITS.get() && !WorkAs.realHomeMode(maid);
    }

    /**
     * 0.26.8: her routine task waits while she follows her master: in follow mode Touhou Little Maid's following takes her
     * back to him between runs (beyond its return distance; teleported further off), and Touhou Little Maid Personality's
     * follow movement jumps her over gaps toward him on her way (the user's Day 68: her walks took 4 to 5 times as long).
     * Told once each time it starts waiting; a run paused by the switch picks up where it was once she stays home.
     */
    static void followWait(EntityMaid maid, String name) {
        if (!WAITING.add(maid.getUUID())) return;
        local.maidbrain.mind.MindTrace.routineStep(maid, name, "her task", "waits: she's following you (Stay home and she starts)");
        ReportTriggers.report(maid, "routine_waits", ReportText.tr("maidbrain.report.routine_waits", name));
    }

    /** 0.26.8: she's been told her routine waits (the editor said so as it was made her routine): no report for it. */
    public static void toldWaiting(EntityMaid maid) {
        WAITING.add(maid.getUUID());
    }

    /** Where the action she's to pick up goes (a place), or null. */
    @Nullable
    static BlockPos destination(EntityMaid maid, Run r) {
        Program.Step s = r.action();
        if (s == null || !(s.params.get("place") instanceof Program.Const c) || !(c.value instanceof String name)) return null;
        if (!(maid.level() instanceof ServerLevel level) || maid.getOwnerUUID() == null) return null;
        Places.Place p = Places.get(level.getServer()).find(maid.getOwnerUUID(), name);
        return p == null ? null : p.pos();
    }

    // ---- every tick of a routine errand -----------------------------------------------------------------------------

    /**
     * From the errand engine, before it works on the step she's on. With no action going on, works on to the next one
     * (and does reports and notes on the way). Returns whether the engine should go on with the step this tick.
     */
    public static boolean tick(ServerLevel level, EntityMaid maid, Errand e, long now) {
        Interp.MAX_ROUNDS = MaidBrainConfig.ROUTINE_ROUNDS.get();
        Interp.MAX_ACTIONS = MaidBrainConfig.ROUTINE_ACTIONS.get();
        Interp.VALUES_PER_TICK = MaidBrainConfig.ROUTINE_VALUES.get();
        Run r = run(maid, e);
        if (r == null || r.program() == null) {
            e.routineEnding = true;
            Errands.routineEnded(maid, false, new Errands.Why("routine_unreadable"));
            return false;
        }
        local.maidbrain.outcomes.Outcomes.runTick(maid, r, now); // 0.24.0
        if (!r.callsChecked && !fillCalls(maid, e, r, now)) return false; // 0.26.3
        if (r.began == now && !r.beginWritten) { // 0.26.6: what she believes as it begins, its calls filled in
            r.beginWritten = true;
            local.maidbrain.outcomes.Outcomes.runBegan(maid, r, now);
        }
        boolean inWork = e.step() != null && e.step().type() == Errand.Type.WORK;
        if (r.task && !inWork && !onTask(maid) && !WorkAs.switching(maid)) {
            local.maidbrain.outcomes.Outcomes.runEnded(maid, r, "cancelled", null, null, "master", "task_changed", now);
            Errands.endQuietly(maid, "her task was changed");
            saveTaskRun(maid, null);
            return false;
        }
        if (r.task && !onShift(maid)) {
            suspend(maid, e, "her work shift ended");
            return false;
        }
        Errand.Step s = e.step();
        if (s != null) {
            Program.Step act = r.action();
            boolean workUntil = act != null && act.kind.equals("work_as") && act.params.get("until") != null && inWork;
            if (workUntil && !e.workBefore.isEmpty() && now - r.waitChecked >= WAIT_CHECK) {
                // 0.26.0 (Planner's spec, section 5): until, every 20 ticks of her work; when it holds the step ends, done
                r.waitChecked = now;
                r.st.values = 0;
                try {
                    Program.Value until = act.params.get("until");
                    boolean holds = Interp.truth(Interp.eval(until, r.st, GameWorld.env(maid)));
                    if (holds && local.maidbrain.routine.Spec.readsEyes(until)) {
                        // 0.26.7 (the user's decision): her eyes feed it, so the ways she hasn't looked within coverTask get a
                        // glance now, in this tick, and it's read again (0.26.6 had her look round for 60 ticks instead)
                        int cover = local.maidbrain.senses.SightTuning.coverTask();
                        int n = local.maidbrain.senses.Coverage.fillIn(maid, now, cover > 0 ? cover : 60);
                        local.maidbrain.outcomes.Outcomes.untilLook(maid, n);
                        if (n > 0) {
                            r.st.values = 0;
                            holds = Interp.truth(Interp.eval(until, r.st, GameWorld.env(maid)));
                            if (!holds) local.maidbrain.mind.MindTrace.routineStep(maid, r.name, Render.step(act), "until held, but a glance round showed more to do");
                        }
                    }
                    if (holds) {
                        local.maidbrain.outcomes.Outcomes.untilMet(maid);
                        local.maidbrain.mind.MindTrace.routineStep(maid, r.name, Render.step(act), "until held: the work ends");
                        WorkAs.restore(maid, e);
                        Errands.advanceStep(maid, e, now);
                        return false;
                    }
                } catch (RuntimeException ex) {
                    // over budget or a bad value: checked again next time, as Wait until's condition is
                }
            }
            if (act != null && act.kind.equals("wait_until") && now - r.waitChecked >= WAIT_CHECK) {
                r.waitChecked = now;
                r.st.values = 0;
                try {
                    if (Interp.truth(Interp.eval(act.params.get("when"), r.st, GameWorld.env(maid)))) {
                        actionEnded(maid, e, r, true, null, now);
                        return false;
                    }
                } catch (RuntimeException ex) {
                    // over budget or a bad value: checked again next time
                }
            }
            return true;
        }
        Interp.Env env = GameWorld.env(maid);
        r.st.values = 0;
        for (int i = 0; i < SAYS_PER_TICK; i++) {
            if (r.resume) {
                r.resume = false;
                Program.Step act = r.action();
                if (act != null) {
                    Interp.Action a = new Interp.Action(act, r.st.actionBlock, r.st.actionIndex,
                            act.params.get("place") instanceof Program.Const c && c.value instanceof String t ? t : null,
                            itemsOf(act, r),
                            0, act.params.get("task") instanceof Program.Const c3 && c3.value instanceof String t3 ? t3 : null);
                    if (start(level, maid, e, r, a, now)) return true;
                    continue;
                }
            }
            Interp.Next n = Interp.next(r.program(), r.st, env);
            // 0.26.1: the why of the failed step that ends the run, for the run's line, before its own line is written
            com.google.gson.JsonObject stepWhy = n instanceof Interp.Failed ? local.maidbrain.outcomes.Outcomes.pendingWhy(maid) : null;
            // 0.26.0 (Planner's spec, section 8): a failed step's line waits for the piece after it; taken, it says by what
            if (n instanceof Interp.Failed) local.maidbrain.outcomes.Outcomes.settle(maid, null);
            else if (r.st.failure == null) local.maidbrain.outcomes.Outcomes.settle(maid, r.st.caught);
            r.st.caught = null;
            if (n instanceof Interp.PlaceStep ps) { // 0.21.5: Mark place, Forget place: at once
                placeStep(maid, r, ps);
                continue;
            }
            if (n instanceof Interp.Say say) {
                say(maid, r, say);
                continue;
            }
            if (n instanceof Interp.Passed p) { // 0.17.6: shown, so a condition that held at once doesn't look like one never checked
                local.maidbrain.mind.MindTrace.routineStep(maid, r.name, Render.step(p.step()), p.why());
                if (p.step().kind.equals("work_as")) local.maidbrain.outcomes.Outcomes.actionPassed(maid, r, p.step(), now); // 0.26.0: until held already
                continue;
            }
            if (n instanceof Interp.Later) break;
            if (n instanceof Interp.Done) {
                finished(maid, e, r, null, now);
                return false;
            }
            if (n instanceof Interp.Failed f) {
                finished(maid, e, r, f.why(), f.key(), stepWhy, now);
                return false;
            }
            if (n instanceof Interp.Action a) {
                r.remaining = 0;
                r.timedAt = null;
                r.doneCounts = new int[0];
                r.actionTaken.clear();
                r.actionStored.clear();
                r.itemCount = a.items() != null && !a.items().isSpecial() && !a.items().stacks().isEmpty() ? a.items().stacks().getFirst().count() : -1;
                if (start(level, maid, e, r, a, now)) return true;
            }
        }
        save(maid, e, r);
        return false;
    }

    /**
     * 0.26.3 (Planner's calls-and-classes spec, section 2): as a run begins, its calls are filled in and the run holds that.
     * False when it can't begin: a routine that takes values (it can only be called), a called routine gone or a call that
     * no longer fits what it takes, or too large with its calls filled in; the run fails with routine_gone, bad_call or
     * limit.
     */
    static boolean fillCalls(EntityMaid maid, Errand e, Run r, long now) {
        r.callsChecked = true;
        Program p = r.program();
        if (p == null) return true;
        if (r.expanded != null || p.takes.isEmpty() && !local.maidbrain.routine.Calls.hasCalls(p)) return true;
        local.maidbrain.routine.Calls.Filled f = local.maidbrain.routine.Calls.fill(p, routines(maid));
        if (!f.ok()) {
            finished(maid, e, r, f.why(), f.key(), null, now);
            return false;
        }
        r.expanded = ProgramJson.write(f.program());
        r.program = f.program();
        save(maid, e, r);
        return true;
    }

    /** 0.26.3: her master's routines, by name (renames followed), for filling calls in. */
    public static local.maidbrain.routine.Calls.Routines routines(EntityMaid maid) {
        return name -> {
            if (maid.getOwnerUUID() == null || maid.getServer() == null) return null;
            RoutineStore.Entry en = RoutineStore.get(maid.getServer()).current(maid.getOwnerUUID(), name);
            return en == null ? null : new local.maidbrain.routine.Calls.Found(en.name(), en.now().json());
        };
    }

    /**
     * 0.26.3 (Planner's ask, section 5): for a step inside a call, where it comes from: the innermost called routine, the
     * hash of its steps, and the step's line in it; null for a step of the routine that was run.
     */
    @Nullable
    public static com.google.gson.JsonObject callOf(Run r, @Nullable Program.Step step) {
        Program p = r.program();
        if (p == null || step == null || r.expanded == null) return null;
        Program.Step[] call = new Program.Step[1];
        if (!within(p.steps, step, null, call) || call[0] == null) return null;
        List<Program.Step> body = new ArrayList<>();
        flat(call[0].blocks.getOrDefault("steps", List.of()), body);
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("routine", call[0].called());
        if (call[0].calledRoutineHash != null) o.addProperty("hash", call[0].calledRoutineHash); // 0.26.4 (Planner's ask): as saved
        if (call[0].calledHash != null) o.addProperty("steps_hash", call[0].calledHash);
        o.addProperty("line", body.indexOf(step) + 1);
        return o;
    }

    /** Whether the step is among these (by identity), and the innermost Call around it. */
    private static boolean within(List<Program.Step> steps, Program.Step step, @Nullable Program.Step around, Program.Step[] call) {
        for (Program.Step s : steps) {
            if (s == step) {
                call[0] = around;
                return true;
            }
            for (List<Program.Step> b : s.blocks.values()) if (within(b, step, s.kind.equals("call") ? s : around, call)) return true;
        }
        return false;
    }

    /** Starts an action as errand steps; false when it can't start (it counts as failed, and the run goes on or stops). */
    static boolean start(ServerLevel level, EntityMaid maid, Errand e, Run r, Interp.Action a, long now) {
        r.lastReported = false;
        Built b = build(level, maid, r, a, now);
        String line = Render.step(a.step());
        if (b.why() != null) {
            local.maidbrain.outcomes.Outcomes.actionCouldNotStart(maid, r, a.step(), b.key(), b.why(), now); // 0.24.0 (0.26.0: its key)
            local.maidbrain.mind.MindTrace.routineStep(maid, r.name, line, "failed: " + b.why());
            Interp.actionEnded(r.st, false, b.why(), b.key());
            r.failedAt = line;
            r.actionTaken.clear(); // 0.21.2: the action is over: nothing of it for the next one
            r.actionStored.clear();
            return false;
        }
        if (b.steps().isEmpty()) { // 0.21.1: nothing to do (a Store of "taken" with nothing left to put away): done, without the walk
            local.maidbrain.outcomes.Outcomes.actionSkipped(maid, r, now); // 0.24.0: one picked up after a pause is done now
            local.maidbrain.mind.MindTrace.routineStep(maid, r.name, line, b.skipped() == null ? "nothing to do" : b.skipped());
            Interp.actionEnded(r.st, true, null);
            r.failedAt = null;
            // A Store of "taken": none of what she took is in her bag any more, so it's no longer hers to put away later
            // either (as when such a Store starts with some of it gone, ContainerSteps.start). 0.21.2: not for a listed
            // Store that had nothing more to put away after a pause: what she took and still carries stays hers to put away.
            if (a.items() != null && a.items().isSpecial() && a.items().special().equals("taken")) {
                e.carried.clear();
                r.carried.clear();
            }
            r.actionTaken.clear();
            r.actionStored.clear();
            return false;
        }
        r.waitChecked = now;
        e.setSteps(b.steps(), now); // a new action for the errand's own counts (0.21.1: Errand.actionTaken and the four marks)
        local.maidbrain.outcomes.Outcomes.actionStarted(maid, e, r, a.step(), now); // 0.24.0
        e.actionTaken.addAll(r.actionTaken); // a Take picked up after a pause: what it had taken by then counts, once
        e.actionStored.addAll(r.actionStored); // 0.21.2: and what a Store had put away
        local.maidbrain.mind.MindTrace.routineStep(maid, r.name, line, "started");
        save(maid, e, r);
        return true;
    }

    /** The action's errand steps, or why it can't start, or (0.21.1: no steps and no why) why there's nothing to do. */
    record Built(List<Errand.Step> steps, @Nullable String why, @Nullable String skipped, @Nullable String key) {
        Built(List<Errand.Step> steps, @Nullable String why) {
            this(steps, why, null, null);
        }

        /** It can't start: why, with its key (0.26.0: the outcome log's and last_step_why's, Planner's spec, section 2). */
        static Built no(String key, String why) {
            return new Built(List.of(), why, null, key);
        }

        static Built skip(String note) {
            return new Built(List.of(), null, note, null);
        }
    }

    static Built build(ServerLevel level, EntityMaid maid, Run r, Interp.Action a, long now) {
        String dim = level.dimension().location().toString();
        BlockPos here = maid.blockPosition();
        List<Errand.Step> steps = new ArrayList<>();
        Places.Place place = null;
        if (a.place() != null) {
            place = maid.getOwnerUUID() == null ? null : Places.get(level.getServer()).find(maid.getOwnerUUID(), a.place());
            if (place == null) return Built.no("place_gone", "\"" + a.place() + "\" isn't one of the household's places any more");
        }
        long ticks = r.remaining > 0 ? r.remaining : Math.max(20, Math.round(a.hours() * 1000));
        // 0.17.2 (the user's option B): a timed piece picked up later (after an errand, the end of her shift, getting to
        // safety) goes on where it began: she walks back first, and its time left counts from when she's there.
        String kind = a.step().kind;
        boolean timed = kind.equals("stay") || kind.equals("wait_until") || kind.equals("work_as");
        if (timed) {
            if (r.remaining > 0 && r.timedAt != null && r.timedDim.equals(dim)) {
                if (r.timedAt.distSqr(here) > WALK_BACK * WALK_BACK) steps.add(new Errand.Step(Errand.Type.GO_TO, dim, r.timedAt, BACK, "", 0, 0));
                here = r.timedAt;
            } else {
                r.timedAt = here;
                r.timedDim = dim;
            }
        }
        switch (a.step().kind) {
            case "go_to" -> steps.add(new Errand.Step(Errand.Type.GO_TO, place.dim(), place.pos(), place.name(), "", 0, 0));
            case "come_to_master" -> steps.add(new Errand.Step(Errand.Type.GO_TO_MASTER, null, null, "your master", "", 0, 0));
            case "stay" -> steps.add(new Errand.Step(Errand.Type.WAIT, dim, here, "where she is", "", 0, -ticks));
            case "wait_until" -> steps.add(new Errand.Step(Errand.Type.WAIT, dim, here, "where she is", "", 0, -ticks));
            case "look_around" -> steps.add(new Errand.Step(Errand.Type.LOOK_AROUND, dim, here, "where she is", "", 0, 0));
            case "look_in" -> {
                steps.add(new Errand.Step(Errand.Type.GO_TO, place.dim(), place.pos(), place.name(), "", 0, 0));
                steps.add(new Errand.Step(Errand.Type.LOOK, place.dim(), place.pos(), place.name(), "", 0, 0));
            }
            case "take" -> {
                List<Errand.Item> items = new ArrayList<>();
                List<Program.Stack> stacks = a.items().stacks();
                for (int i = 0; i < stacks.size(); i++) {
                    Program.Stack st = stacks.get(i);
                    // 0.21.1: the whole count: what a Take cut off had taken is with the errand (Errand.actionTaken) and
                    // counted there. (It was taken off here and there: "take 8" paused after 3 ended at 5.) doneCounts
                    // only for a run an older version paused.
                    int done = i < r.doneCounts.length ? r.doneCounts[i] : 0;
                    int count = st.count() > 0 ? st.count() - done : 0;
                    if (st.count() > 0 && count <= 0) continue;
                    if (local.maidbrain.world.ItemClass.is(st.item())) { // 0.26.2: a class: its kinds are chosen in the containers
                        items.add(new Errand.Item(st.item().trim(), "", "", count));
                        continue;
                    }
                    net.minecraft.world.item.Item it = MaidItems.resolveAny(st.item());
                    items.add(it == null ? new Errand.Item(st.item(), "", "", count)
                            : new Errand.Item(st.item(), net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it).toString(), it.getDescription().getString(), count));
                }
                // 0.26.0: a Take picked up after a pause with all its counts met is done, not failed (Planner asked; Core's answer)
                if (items.isEmpty()) return Built.skip("nothing left to take: done");
                steps.add(new Errand.Step(Errand.Type.GO_TO, place.dim(), place.pos(), place.name(), "", 0, 0));
                steps.add(new Errand.Step(Errand.Type.TAKE, place.dim(), place.pos(), place.name(), "keep", 0, 0, items));
            }
            case "store" -> {
                Program.Items its = a.items();
                List<Errand.Item> items = new ArrayList<>();
                String mode = "listed";
                if (its.isSpecial()) {
                    mode = its.special().equals("taken") ? "taken" : "all";
                    // 0.21.1: nothing she took is with her (all of it put away, handed over or used up since, or she took
                    // nothing in this run: that was a failure, "she took nothing earlier in this run to store"): nothing to
                    // do, and no walk there for it. So a Store of "taken" can close a loop that may have moved nothing.
                    if (mode.equals("taken") && Errands.stillCarried(maid, r.carried) == 0) return Built.skip("nothing she took is left to put away: skipped");
                } else {
                    List<String> missing = new ArrayList<>();
                    boolean noneOfAll = true;
                    // 0.21.2: a Store picked up after a pause goes on with the kind it was putting away (the run keeps what
                    // it had put away, by id), and what it had put away is part of its count: the errand starts with it
                    // (Errand.actionStored) and puts away what's still missing. Before, the name was looked up afresh and
                    // the whole count put away again ("store 8" paused after 5 put away 13), or, with none of it left,
                    // the step failed ("she carries no ...", which stopped her task) or went on with another kind the
                    // name happened to fit (Wheat: her Wheat Seeds).
                    Errand.Item was = its.stacks().size() == 1 && !r.actionStored.isEmpty() ? r.actionStored.getFirst() : null;
                    for (Program.Stack st : its.stacks()) {
                        if (local.maidbrain.world.ItemClass.is(st.item())) { // 0.26.2: a class: its kinds are chosen from her bag as the step starts
                            String cls = st.item().trim();
                            int done = 0;
                            for (Errand.Item x : r.actionStored) if (local.maidbrain.world.ItemClass.holds(cls, x.id())) done += x.count();
                            int have = 0;
                            for (int n : Errands.inBagClass(maid, cls).values()) have += n;
                            if (st.count() > 0 && done >= st.count()) continue; // picked up after a pause with its count met
                            if (have <= 0) {
                                missing.add(cls);
                                if (st.count() > 0) noneOfAll = false;
                                continue;
                            }
                            items.add(new Errand.Item(cls, "", "", st.count() <= 0 ? 0 : st.count()));
                            continue;
                        }
                        if (was != null) {
                            int done = Errand.count(r.actionStored, was.id()), have = Errands.inBag(maid, was.id());
                            if ((st.count() > 0 && done >= st.count()) || have <= 0) continue; // its count is met, or none of it is left with her
                            items.add(new Errand.Item(st.item(), was.id(), was.name(), st.count() <= 0 ? 0 : Math.min(st.count(), done + have)));
                        } else if (MaidItems.find(maid, st.item()) instanceof MaidItems.Found f) {
                            MaidItems.Kind k = f.kind();
                            items.add(new Errand.Item(st.item(), k.id(), k.name(), st.count() <= 0 ? 0 : Math.min(st.count(), k.count())));
                        } else {
                            missing.add(st.item());
                            // 0.21.3: "all" of an item she carries none of is nothing to do (not "which one?", which stays a failure)
                            if (st.count() > 0 || !(MaidItems.find(maid, st.item()) instanceof MaidItems.NotFound nf && nf.brief().startsWith("you carry no "))) noneOfAll = false;
                        }
                    }
                    if (items.isEmpty() && noneOfAll && !missing.isEmpty()) return Built.skip("she carries no " + Errands.or(missing) + ": nothing to put away");
                    // picked up with nothing more to put away: done, without the walk
                    if (items.isEmpty() && was != null) return Built.skip("nothing left of it to put away after the pause: done");
                    if (items.isEmpty()) return Built.no("carries_none", "she carries no " + Errands.or(missing));
                }
                steps.add(new Errand.Step(Errand.Type.GO_TO, place.dim(), place.pos(), place.name(), "", 0, 0));
                steps.add(new Errand.Step(Errand.Type.STORE, place.dim(), place.pos(), place.name(), mode, 0, 0, items));
            }
            case "hand_over" -> {
                List<Errand.Step> gives = new ArrayList<>();
                List<Program.Stack> stacks = a.items().stacks();
                List<String> missing = new ArrayList<>();
                for (int i = 0; i < stacks.size(); i++) {
                    Program.Stack st = stacks.get(i);
                    int done = i < r.doneCounts.length ? r.doneCounts[i] : 0;
                    if (local.maidbrain.world.ItemClass.is(st.item())) { // 0.26.2: a class: the kinds she carries, the most first
                        String cls = st.item().trim();
                        Map<String, String> names = new HashMap<>();
                        Map<String, Integer> have = MaidItems.classKinds(maid, cls, names);
                        Map<String, Integer> pick = local.maidbrain.world.ItemClass.pick(have, st.count() > 0 ? st.count() - done : 0);
                        if (pick.isEmpty()) missing.add(cls);
                        for (Map.Entry<String, Integer> en : pick.entrySet()) {
                            gives.add(new Errand.Step(Errand.Type.GIVE, null, null, names.get(en.getKey()), en.getKey(), en.getValue(), 0,
                                    List.of(new Errand.Item(cls, en.getKey(), names.get(en.getKey()), st.count() > 0 ? st.count() : 0))));
                        }
                        continue;
                    }
                    if (!(MaidItems.find(maid, st.item()) instanceof MaidItems.Found f)) {
                        missing.add(st.item());
                        continue;
                    }
                    MaidItems.Kind k = f.kind();
                    int count = st.count() > 0 ? Math.min(st.count() - done, k.count()) : k.count();
                    if (count > 0) gives.add(new Errand.Step(Errand.Type.GIVE, null, null, k.name(), k.id(), count, 0));
                }
                if (gives.isEmpty()) return Built.no("nothing_left", missing.isEmpty() ? "nothing left to hand over" : "she carries no " + Errands.or(missing));
                steps.add(new Errand.Step(Errand.Type.GO_TO_MASTER, null, null, "your master", "", 0, 0));
                steps.addAll(gives);
            }
            case "work_as" -> {
                IMaidTask task = a.task() == null ? null : GameWorld.task(maid, a.task());
                if (task == null || task.getUid().equals(RoutineTask.UID)) return Built.no("work_task_gone", "\"" + a.task() + "\" isn't one of her tasks");
                String why = GameWorld.taskProblem(maid, task);
                if (why != null) return Built.no("work_cant", "she can't do " + GameWorld.taskName(task) + " now: " + why);
                steps.add(new Errand.Step(Errand.Type.WORK, dim, here, GameWorld.taskName(task), task.getUid().toString(), 0, -ticks));
            }
            default -> {
                return Built.no("bad_step", "\"" + a.step().kind + "\" isn't an action");
            }
        }
        return new Built(steps, null);
    }

    /** A report or a note, at once. */
    static void say(EntityMaid maid, Run r, Interp.Say say) {
        String text = Journal.clean(say.text(), local.maidbrain.routine.Spec.MAX_TEXT);
        local.maidbrain.mind.MindTrace.routineStep(maid, r.name, Render.step(say.step()), say.report() ? "reported" : "noted");
        r.lastReported = say.report();
        if (say.report()) {
            if (say.value() != null) {
                ReportTriggers.report(maid, "routine_report", ReportText.tr("maidbrain.report.routine_report.value", r.name, text, say.value()));
            } else {
                ReportTriggers.report(maid, "routine_report", ReportText.tr("maidbrain.report.routine_report", r.name, text));
            }
        } else {
            try {
                Journal.add(maid, "thought", Journal.SELF, text, 2, true);
            } catch (RuntimeException ex) {
                MaidBrain.LOG.warn("Maid Brain: couldn't write a routine's note into {}'s journal", maid.getName().getString(), ex);
            }
        }
    }

    // ---- from the errand engine ---------------------------------------------------------------------------------------

    /** Her errand's steps ran out: the action worked (a Wait until ran out of time: it didn't, but the run goes on). */
    public static void stepsDone(EntityMaid maid, Errand e, long now) {
        Run r = run(maid, e);
        if (r == null) return;
        Program.Step act = r.action();
        if (act != null && act.kind.equals("wait_until")) {
            local.maidbrain.outcomes.Outcomes.actionTimedOut(maid, r, now); // 0.24.0 (0.25.1: before the trace, which takes its line)
            local.maidbrain.mind.MindTrace.routineStep(maid, r.name, Render.step(act), "the time was up");
            r.st.lastWorked = false;
            r.st.lastWhy = "timeout"; // 0.26.0: the outcome log's key for it
            r.st.failure = null;
            r.st.actionBlock = null;
            r.st.actionIndex = -1;
            e.setSteps(List.of(), now);
            keepItems(r, e);
            save(maid, e, r);
            return;
        }
        actionEnded(maid, e, r, true, null, now);
    }

    /** The run's copy of what she took and what she still carries of it (her task's run outlives its errands). */
    private static void keepItems(Run r, Errand e) {
        r.taken.clear();
        r.taken.addAll(e.taken);
        r.carried.clear();
        r.carried.addAll(e.carried);
    }

    static void actionEnded(EntityMaid maid, Errand e, Run r, boolean worked, @Nullable String why, long now) {
        actionEnded(maid, e, r, worked, why, null, now);
    }

    /** 0.26.0: with the failure's key (the outcome log's), for last_step_why. */
    static void actionEnded(EntityMaid maid, Errand e, Run r, boolean worked, @Nullable String why, @Nullable String key, long now) {
        local.maidbrain.outcomes.Outcomes.actionEnded(maid, r, worked, why, now); // 0.24.0
        Program.Step act = r.action();
        if (act != null) local.maidbrain.mind.MindTrace.routineStep(maid, r.name, Render.step(act), worked ? "done" : "failed: " + why);
        Interp.actionEnded(r.st, worked, why, key);
        r.failedAt = worked || act == null ? null : Render.step(act);
        r.remaining = 0;
        r.timedAt = null;
        r.doneCounts = new int[0];
        r.actionTaken.clear();
        r.actionStored.clear();
        keepItems(r, e);
        e.setSteps(List.of(), now);
        save(maid, e, r);
    }

    /** One of its steps failed: true (handled) when the run goes on deciding; false lets the errand fail as usual. */
    public static boolean stepFailed(EntityMaid maid, Errand e, Errands.Why why) {
        Run r = run(maid, e);
        if (r == null) return false;
        Errand.Step s = e.step();
        if (s != null && s.type() == Errand.Type.GO_TO && BACK.equals(s.label()) && e.index + 1 < e.steps.size()) {
            // 0.17.2: no way back to where the piece began: it goes on where she is rather than failing
            Errand.Step next = e.steps.get(e.index + 1);
            Errand.Step here = new Errand.Step(next.type(), next.dim(), maid.blockPosition(), next.label(), next.item(), next.count(), next.until(), next.items());
            r.timedAt = maid.blockPosition();
            Program.Step act = r.action();
            local.maidbrain.mind.MindTrace.routineStep(maid, r.name, act == null ? "between steps" : Render.step(act), "no way back (" + why.told().getString() + "), going on here");
            local.maidbrain.outcomes.Outcomes.clearFailure(maid); // 0.24.0: not the action's end
            e.setSteps(List.of(here), maid.level().getGameTime());
            save(maid, e, r);
            return true;
        }
        actionEnded(maid, e, r, false, why.told().getString(), why.key(), maid.level().getGameTime());
        return true;
    }

    /**
     * Stopped from outside (sat down, home mode changed, called away, taken from where she waited): her routine task
     * pauses (true: handled); a run once stops like any errand (false).
     */
    public static boolean stopped(EntityMaid maid, Errand e, Errands.Why why) {
        if (!isTask(e)) return false;
        suspend(maid, e, why.told().getString());
        return true;
    }

    /**
     * Her routine task's errand is cut off: she'll pick up at the piece she was on (timed pieces with the time left,
     * counted ones with what's left, moving ones again). Ends the errand quietly.
     */
    public static void suspend(EntityMaid maid, Errand e, String why) {
        Run r = run(maid, e);
        long now = maid.level().getGameTime();
        if (r != null) {
            Errand.Step s = e.step();
            Program.Step act = r.action();
            if (s != null && act != null) {
                r.resume = true;
                if ((s.type() == Errand.Type.WAIT || s.type() == Errand.Type.WORK) && s.until() > now) r.remaining = s.until() - now;
                if (act.kind.equals("hand_over")) r.doneCounts = counted(e, r, act);
                if (act.kind.equals("take")) { // 0.21.1: what this Take took so far goes with the run, for the errand that picks it up
                    r.actionTaken.clear();
                    r.actionTaken.addAll(e.actionTaken);
                }
                if (act.kind.equals("store")) { // 0.21.2: and what this Store put away so far
                    r.actionStored.clear();
                    r.actionStored.addAll(e.actionStored);
                }
                keepItems(r, e);
            }
            local.maidbrain.mind.MindTrace.routineStep(maid, r.name, act == null ? "between steps" : Render.step(act), "paused: " + why);
            local.maidbrain.outcomes.Outcomes.paused(maid, r, now); // 0.24.0
            saveTaskRun(maid, r);
        }
        Errands.endQuietly(maid, "paused (" + why + ")");
    }

    /** 0.17.3: how long her routine task waits after she paused it herself (her next call, an errand, usually comes sooner). */
    public static final long HOLD = 600;

    /**
     * 0.17.3: she stopped her routine task herself (cancel_errand): it pauses, as when an errand comes in (the time left
     * kept, the walk back to where a timed piece began when it's picked up), instead of skipping the step it was on; and
     * waits {@link #HOLD} ticks, so the errand she calls next starts first.
     */
    public static void pausedByHer(EntityMaid maid, Errand e) {
        Run r = run(maid, e);
        suspend(maid, e, "she paused it herself");
        if (r != null) r.holdUntil = maid.level().getGameTime() + HOLD;
    }

    /**
     * 0.17.3: stops her routine for good: her task becomes Idle (also when a Work as step had switched it, which would
     * otherwise put Routine back), and a routine she's running ends. Its name, or null when she ran none.
     */
    @Nullable
    public static String stopForGood(EntityMaid maid) {
        Errand cur = Errands.get(maid);
        boolean running = isRoutine(cur);
        boolean task = onTask(maid) || isTask(cur);
        if (!running && !task) return null;
        Run r = running ? run(maid, cur) : null;
        String name = r != null ? r.name : running ? cur.what : taskRoutineNow(maid);
        if (isTask(cur) && RoutineTask.UID.toString().equals(cur.workBefore)) cur.workBefore = TaskManager.getIdleTask().getUid().toString();
        if (task) maid.setTask(TaskManager.getIdleTask());
        if (running) Errands.cancel(maid, false);
        return name;
    }

    /**
     * 0.25.1: her master's Stop in the Mind tab: as {@link #stopForGood}, her routine task becomes Idle (also when a Work as
     * step had switched it), but her errand ends through {@code end} (reported, its run "stopped" by her master) before
     * her task changes, so the run isn't ended first as "task changed". Her routine's name, or null when she ran none.
     */
    @Nullable
    public static String stopByMaster(EntityMaid maid, Runnable end) {
        Errand cur = Errands.get(maid);
        boolean running = isRoutine(cur);
        boolean task = onTask(maid) || isTask(cur);
        Run r = running ? run(maid, cur) : null;
        String name = r != null ? r.name : running ? cur.what : task ? taskRoutineNow(maid) : null;
        if (isTask(cur) && RoutineTask.UID.toString().equals(cur.workBefore)) cur.workBefore = TaskManager.getIdleTask().getUid().toString();
        if (cur != null) end.run();
        if (task && onTask(maid)) maid.setTask(TaskManager.getIdleTask());
        if (task) saveTaskRun(maid, null);
        return name;
    }

    /** Getting to safety drops her errands: her routine task pauses instead, to pick up once the danger has cleared. */
    public static void suspendForSafety(EntityMaid maid, Errand e) {
        Run r = run(maid, e);
        if (r != null) r.safetySince = maid.level().getGameTime();
        suspend(maid, e, "getting to safety");
    }

    /**
     * 0.17.8: the items of an action picked up again: its count as it was worked out when it started (an older run's,
     * from its constant).
     */
    @Nullable
    static Program.Items itemsOf(Program.Step act, Run r) {
        if (!(act.params.get("items") instanceof Program.ItemValue iv)) return null;
        if (iv.isSpecial()) return Program.Items.special(iv.item.toLowerCase(java.util.Locale.ROOT));
        int n = r.itemCount >= 0 ? r.itemCount : iv.count instanceof Program.Const c && c.value instanceof Double d ? (int) Math.max(0, Math.floor(d)) : 0;
        return Program.Items.of(new Program.Stack(iv.item, n));
    }

    /**
     * How many of each of a hand-over's kinds she has handed over so far (from where this action began in the errand's
     * list, {@link Errand#givenMark}). 0.21.1: a Take's count so far is {@link Errand#actionTaken} now: it was read from
     * the errand's list of takes from a mark, which missed an item taken earlier in the run (its entry is added to).
     */
    static int[] counted(Errand e, Run r, Program.Step act) {
        Program.Items its = itemsOf(act, r);
        if (its == null) return new int[0];
        int[] out = new int[its.stacks().size()];
        for (int i = 0; i < out.length; i++) {
            Program.Stack st = its.stacks().get(i);
            int before = i < r.doneCounts.length ? r.doneCounts[i] : 0;
            int n = 0;
            for (int k = Math.min(e.givenMark, e.given.size()); k < e.given.size(); k++) {
                String g = e.given.get(k);
                int sp = g.indexOf(' ');
                if (sp < 0) continue;
                if (MaidItems.norm(g.substring(sp + 1)).contains(MaidItems.norm(st.item()))) {
                    try {
                        n += Integer.parseInt(g.substring(0, sp));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            out[i] = before + n;
        }
        return out;
    }

    /** The run got to its end, or failed. */
    /**
     * 0.21.5: Mark place (where she stands unless it says where; for this run, or for some days; never over a place
     * that's the household's for good) and Forget place (only a place that isn't for good). Said in her trace.
     */
    static void placeStep(EntityMaid maid, Run r, Interp.PlaceStep ps) {
        String said;
        if (!ps.forget()) {
            int days = (int) Math.round(ps.days());
            said = local.maidbrain.world.WorldTools.mark(maid, ps.name(), ps.at().isBlank() ? "here" : ps.at(), "", false, ps.keep(), days, r.id);
        } else if (maid.getOwnerUUID() == null || maid.getServer() == null) {
            said = "no household";
        } else {
            Places places = Places.get(maid.getServer());
            Places.Place p = places.find(maid.getOwnerUUID(), ps.name());
            if (p == null) said = "no place called \"" + ps.name() + "\" (nothing to forget)";
            else if (p.terms().permanent()) said = "not forgotten: \"" + p.name() + "\" is a household place for good (a routine forgets only places that don't last)";
            else {
                places.remove(maid.getOwnerUUID(), p.name());
                said = "forgot \"" + p.name() + "\"";
            }
        }
        local.maidbrain.mind.MindTrace.routineStep(maid, r.name, Render.step(ps.step()), said);
    }

    /** 0.21.5: the ids of her runs now (the errand's and her task's), for the places a run marked. */
    public static java.util.Set<String> runIds(EntityMaid maid) {
        java.util.Set<String> out = new java.util.HashSet<>();
        Errand e = Errands.get(maid);
        if (isRoutine(e)) {
            Run r = run(maid, e);
            if (r != null) out.add(r.id);
        }
        Run t = taskRun(maid);
        if (t != null) out.add(t.id);
        return out;
    }

    static void finished(EntityMaid maid, Errand e, Run r, @Nullable String failure, long now) {
        finished(maid, e, r, failure, null, null, now);
    }

    /**
     * The run ended: done (no failure), or failed with why. 0.26.1: for its outcome line, the key of what failed and the
     * why of the failed step that ended it, if a step's failure did.
     */
    static void finished(EntityMaid maid, Errand e, Run r, @Nullable String failure, @Nullable String key,
                         @Nullable com.google.gson.JsonObject stepWhy, long now) {
        local.maidbrain.outcomes.Outcomes.runEnded(maid, r, failure == null ? "done" : "failed", null, failure, key, stepWhy, null, null, now); // 0.24.0
        if (maid.getOwnerUUID() != null && maid.getServer() != null) Places.get(maid.getServer()).forgetRun(maid.getOwnerUUID(), r.id); // 0.21.5
        Program.Step at = r.action();
        String where = r.failedAt != null ? r.failedAt : at == null ? null : Render.step(at);
        local.maidbrain.mind.MindTrace.routineStep(maid, r.name, "end", failure == null ? "done" : "failed: " + failure);
        if (!r.task) {
            e.routineEnding = true;
            e.quietEnd = failure == null && r.lastReported; // 0.17.2: it ended on its own report: not told twice
            if (failure == null) Errands.routineEnded(maid, true, null);
            else Errands.routineEnded(maid, false, where == null ? new Errands.Why("routine", failure) : new Errands.Why("routine_at", where, failure));
            return;
        }
        if (failure == null) {
            Run next = new Run(r.name, r.json, true);
            next.between = true;
            next.restartAt = now + MaidBrainConfig.ROUTINE_RESTART_SECONDS.get() * 20L;
            saveTaskRun(maid, next);
            Errands.endQuietly(maid, "the run ended; next in " + MaidBrainConfig.ROUTINE_RESTART_SECONDS.get() + " s");
            return;
        }
        stopTask(maid, r, failure, where);
    }

    /** Her routine task stops: back to Idle, with a report of which routine stopped, where, and why. */
    static void stopTask(EntityMaid maid, Run r, String why, @Nullable Object where) {
        local.maidbrain.outcomes.Outcomes.runEnded(maid, r, "stopped", null, why, "game", null, maid.level().getGameTime()); // 0.24.0 (after a failure: written already)
        String at = where instanceof Program.Step s ? Render.step(s) : where instanceof String w ? w : null;
        saveTaskRun(maid, null);
        Errand e = Errands.get(maid);
        if (isTask(e)) Errands.endQuietly(maid, "her routine stopped");
        if (onTask(maid)) maid.setTask(TaskManager.getIdleTask());
        ReportTriggers.report(maid, "routine_stopped", at == null ? ReportText.tr("maidbrain.report.routine_stopped", r.name, why)
                : ReportText.tr("maidbrain.report.routine_stopped.at", r.name, at, why));
    }

    // ---- for her context, the console and the Mind tab -----------------------------------------------------------------

    /** "Routine: Morning harvest, as her task, line 4 of 9 (store all Wheat at shed)"; null when there's none. */
    @Nullable
    public static String describe(EntityMaid maid) {
        Errand e = Errands.get(maid);
        Run r = isRoutine(e) ? run(maid, e) : onTask(maid) ? taskRun(maid) : null;
        if (r == null) {
            String name = onTask(maid) ? taskRoutineNow(maid) : "";
            return name.isEmpty() ? null : "Routine: " + name + ", as her task" + (onShift(maid) ? ", about to start" : ", outside her work shift");
        }
        Program p = r.program();
        Program.Step act = r.action();
        String where = "";
        if (p != null && act != null) {
            List<Program.Step> all = new ArrayList<>();
            flat(p.steps, all);
            int line = all.indexOf(act) + 1;
            where = ", line " + line + " of " + all.size() + " (" + Render.step(act) + ")";
        }
        String how = r.task ? ", as her task" : ", once";
        if (r.between) return "Routine: " + r.name + how + ", starting again shortly";
        if (r.resume && p != null && act != null) { // 0.17.3: plainly not done
            List<Program.Step> all = new ArrayList<>();
            flat(p.steps, all);
            return "Routine: " + r.name + how + ", paused at line " + (all.indexOf(act) + 1) + " of " + all.size() + " (" + Render.step(act)
                    + (r.remaining > 0 ? ", " + minutes(r.remaining) + " left" : "") + "): not done yet; it picks up there by itself"
                    + (r.task ? ", and pauses by itself for any errand" : "");
        }
        return "Routine: " + r.name + how + where + (r.task ? " (it pauses by itself for any errand, and picks up afterwards)" : "");
    }

    /** "1 h 46 min", "55 min" for ticks (1000 a game hour). */
    static String minutes(long ticks) {
        long m = Math.round(ticks * 60.0 / 1000.0);
        return m >= 60 ? (m / 60) + " h" + (m % 60 == 0 ? "" : " " + (m % 60) + " min") : m + " min";
    }

    /**
     * 0.17.3: for the report when her work shift ends: her routine task paused partway ("Harvest, at line 3 of 7 (work
     * as Farm for 2 h), 55 min left"), or null when it's between runs (or isn't her task).
     */
    @Nullable
    public static String pausedNote(EntityMaid maid) {
        Errand e = Errands.get(maid);
        Run r = isTask(e) ? run(maid, e) : onTask(maid) ? taskRun(maid) : null;
        if (r == null || r.between) return null;
        Program p = r.program();
        Program.Step act = r.action();
        if (p == null || act == null) return null;
        List<Program.Step> all = new ArrayList<>();
        flat(p.steps, all);
        long left = r.remaining;
        Errand.Step s = isTask(e) ? e.step() : null;
        if (left <= 0 && s != null && (s.type() == Errand.Type.WAIT || s.type() == Errand.Type.WORK) && s.until() > maid.level().getGameTime()) {
            left = s.until() - maid.level().getGameTime();
        }
        return r.name + ", at line " + (all.indexOf(act) + 1) + " of " + all.size() + " (" + Render.step(act) + ")" + (left > 0 ? ", " + minutes(left) + " left" : "");
    }

    /** 0.24.0: a step's line in its routine as rendered (the "line N of M" of her context), 0 if it isn't there. */
    public static int lineOf(Run r, @Nullable Program.Step act) {
        Program p = r.program();
        if (p == null || act == null) return 0;
        List<Program.Step> all = new ArrayList<>();
        flat(p.steps, all);
        return all.indexOf(act) + 1;
    }

    static void flat(List<Program.Step> steps, List<Program.Step> out) {
        for (Program.Step s : steps) {
            out.add(s);
            for (List<Program.Step> b : s.blocks.values()) flat(b, out);
        }
    }

    /** For the editor's live view: the step she's on (its block and index), or null. */
    @Nullable
    public static String livePath(EntityMaid maid, String name) {
        Errand e = Errands.get(maid);
        Run r = isRoutine(e) ? run(maid, e) : null;
        if (r == null || !r.name.toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT)) || r.st.actionBlock == null) return null;
        return r.st.actionBlock + "#" + r.st.actionIndex;
    }
}
