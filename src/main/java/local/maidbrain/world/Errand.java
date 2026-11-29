package local.maidbrain.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One errand: a short list of steps a maid works through, with what's needed to report on it. Saved with her (an
 * attachment), so it survives a reload; what's only needed while she walks (progress checks) isn't saved.
 */
public final class Errand {
    /** What a step does. */
    public enum Type {
        /** Walk to {@code pos} in {@code dim}. */
        GO_TO,
        /** Walk to her master. */
        GO_TO_MASTER,
        /**
         * 0.21.5: lead her master to {@code pos} (near enough: {@code count} blocks): she walks ahead, waits when they
         * fall behind, stops if they don't come on; arrived when she's there and they're with her.
         */
        LEAD,
        /** Hand {@code count} of {@code item} to her master (she must be next to them). */
        GIVE,
        /** Stay near {@code pos} until {@code until} (game time). */
        WAIT,
        /** Come back on foot: to her master when she follows, into her home area in home mode. */
        RETURN,
        /**
         * Take {@code items} from the containers at the place ({@code pos}, {@code label}); {@code item} says where it
         * goes after: "master", "keep" or "place:" + a place's name (0.10.0).
         */
        TAKE,
        /**
         * Put things into the containers at the place: {@code items}, or {@code item} "all" (all but food and her hands) or
         * "taken" (what she took on this errand and still has to put away: {@link Errand#carried}).
         */
        STORE,
        /** Look in every container at the place (and remember what's in them). */
        LOOK,
        /** Keep near her master for {@code count} game hours (the end is set when the step begins). */
        ACCOMPANY,
        /** Follow her master from now on (home mode off, as the console's Follow does). */
        FOLLOW,
        /** Look all round where she is (four quarter turns), and keep what she saw for the report (0.11.0). */
        LOOK_AROUND,
        /**
         * 0.14.0, getting to safety: stay near {@code pos} (her master when it's null and {@code label} is "your master",
         * else where she is) until her health is back, at most {@code count} minutes (the end is set when the step begins).
         */
        RECOVER,
        /** 0.14.0: run away from the danger, to a spot found when the step begins ({@code pos} then); {@code count}: hops so far. */
        FLEE,
        /**
         * 0.14.1: back to where she sat ({@code pos}; {@code count}: the way she faced, in degrees) and sit down there
         * again; while there's danger at the spot she waits where she is; when she can't get there she sits down where she is.
         */
        SIT,
        /**
         * 0.17.0, a routine's Work as: do the TLM task {@code item} (its id; {@code label} its name) in a circle of TLM's
         * work radius around {@code pos} until {@code until}, as if it were her task and that spot her home.
         */
        WORK
    }

    /**
     * One kind of item in a step: what was asked ({@code query}), the item's id once known (empty: to be matched to what
     * she finds), its shown name, and how many (0: all there is).
     */
    public record Item(String query, String id, String name, int count) {
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("q", query);
            if (!id.isEmpty()) t.putString("id", id);
            if (!name.isEmpty()) t.putString("name", name);
            if (count != 0) t.putInt("n", count);
            return t;
        }

        static Item load(CompoundTag t) {
            return new Item(t.getString("q"), t.getString("id"), t.getString("name"), t.getInt("n"));
        }

        /** "10 Iron Ingot", "all the Bread", "10 \"iron\"". */
        public String describe() {
            String what = !name.isEmpty() ? name : "\"" + query + "\"";
            return count > 0 ? count + " " + what : "all the " + what;
        }
    }

    public record Step(Type type, @Nullable String dim, @Nullable BlockPos pos, String label, String item, int count, long until, List<Item> items) {
        public Step(Type type, @Nullable String dim, @Nullable BlockPos pos, String label, String item, int count, long until) {
            this(type, dim, pos, label, item, count, until, List.of());
        }

        static Step go(String dim, BlockPos pos, String label) {
            return new Step(Type.GO_TO, dim, pos, label, "", 0, 0);
        }

        /** 0.19.1: to within {@code within} blocks of a spot (a block she remembers: near enough to see it). */
        static Step lead(String dim, BlockPos pos, String label, int within) {
            return new Step(Type.LEAD, dim, pos, label, "", within, 0);
        }

        static Step goNear(String dim, BlockPos pos, String label, int within) {
            return new Step(Type.GO_TO, dim, pos, label, "", within, 0);
        }

        static Step master() {
            return new Step(Type.GO_TO_MASTER, null, null, "your master", "", 0, 0);
        }

        static Step give(String item, int count, String label) {
            return new Step(Type.GIVE, null, null, label, item, count, 0);
        }

        /** Stay {@code hours} game hours from arrival (the end is set when the step begins). */
        static Step waitAt(String dim, BlockPos pos, String label, int hours) {
            return new Step(Type.WAIT, dim, pos, label, "", hours, 0);
        }

        static Step back() {
            return new Step(Type.RETURN, null, null, "back", "", 0, 0);
        }

        static Step take(String dim, BlockPos pos, String label, List<Item> items, String deliver) {
            return new Step(Type.TAKE, dim, pos, label, deliver, 0, 0, List.copyOf(items));
        }

        static Step store(String dim, BlockPos pos, String label, List<Item> items, String mode) {
            return new Step(Type.STORE, dim, pos, label, mode, 0, 0, List.copyOf(items));
        }

        static Step look(String dim, BlockPos pos, String label) {
            return new Step(Type.LOOK, dim, pos, label, "", 0, 0);
        }

        static Step accompany(int hours) {
            return new Step(Type.ACCOMPANY, null, null, "your master", "", hours, 0);
        }

        static Step lookAround(String dim, BlockPos pos, String label) {
            return new Step(Type.LOOK_AROUND, dim, pos, label, "", 0, 0);
        }

        static Step follow() {
            return new Step(Type.FOLLOW, null, null, "your master", "", 0, 0);
        }

        static Step recover(@Nullable String dim, @Nullable BlockPos pos, String label, int minutes) {
            return new Step(Type.RECOVER, dim, pos, label, "", minutes, 0);
        }

        static Step flee() {
            return new Step(Type.FLEE, null, null, "away from the danger", "", 0, 0);
        }

        static Step sit(String dim, BlockPos pos, float yaw) {
            return new Step(Type.SIT, dim, pos, Safety.SEAT, "", Math.round(yaw), 0);
        }

        Step at(String dim, BlockPos pos) {
            return new Step(type, dim, pos, label, item, count, until, items);
        }

        Step hops(int n) {
            return new Step(type, dim, pos, label, item, n, until, items);
        }

        /** 0.17.2: a negative {@code when} counts ticks from when the step starts. */
        public Step until(long when) {
            return new Step(type, dim, pos, label, item, count, when, items);
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("type", type.name());
            if (dim != null) t.putString("dim", dim);
            if (pos != null) t.putIntArray("pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            t.putString("label", label);
            if (!item.isEmpty()) t.putString("item", item);
            if (count != 0) t.putInt("count", count);
            if (until != 0) t.putLong("until", until);
            if (!items.isEmpty()) t.put("items", Errand.items(items));
            return t;
        }

        static Step load(CompoundTag t) {
            int[] p = t.getIntArray("pos");
            return new Step(Type.valueOf(t.getString("type")), t.contains("dim") ? t.getString("dim") : null,
                    p.length == 3 ? new BlockPos(p[0], p[1], p[2]) : null, t.getString("label"), t.getString("item"), t.getInt("count"),
                    t.getLong("until"), loadItems(t.getList("items", Tag.TAG_COMPOUND)));
        }
    }

    /** "go_to_place", "give_item": what started it. */
    public final String kind;
    /** What it's about, for reports: "the storeroom", "5 Bread". (A hand-over joined later adds to it.) */
    public String what;
    public final List<Step> steps;
    /** The step she's on. */
    public int index;
    /** Game time the errand and the current step began (when it left the queue, for a queued one). */
    public long started;
    public long stepStarted;
    /** Her home mode when it began: if her master changes it, the errand ends. */
    public boolean homeMode;
    /** What she handed over so far, and what was gone by the time she was to hand it over ("2 Bread"). */
    public final List<String> given = new ArrayList<>(), gone = new ArrayList<>();
    /** What she took from containers on this errand (by id), what she put into them ("12 Wheat"), and notes on what didn't go as asked. */
    public final List<Item> taken = new ArrayList<>();
    public final List<String> stored = new ArrayList<>(), notes = new ArrayList<>();
    /**
     * 0.21.1: the action she's on, by itself. A routine sets new steps for each of its actions ({@link #setSteps}), so the
     * lists above span a whole run, and a Take, a Store or a hand-over is judged by what that action moved, not by the
     * run: what it took so far ({@code actionTaken}, by what was asked and the item's id; the errand is saved after each
     * container, so a step picked up after a reload takes what's still missing), and where it began in {@code stored},
     * {@code given}, {@code notes} and {@code gone} (the marks; a failure's reason names this action's notes only). A
     * plain errand never sets new steps: it is one action, and these are its {@code taken} and 0, as before.
     * {@code carried}: what she took on this errand and hasn't put away or handed over since (by id): what a Store of
     * "taken" puts away; what is no longer in her bag when such a Store starts (used up, eaten, taken from her) comes
     * off it then.
     */
    public final List<Item> actionTaken = new ArrayList<>(), carried = new ArrayList<>();
    public int storedMark, givenMark, notesMark, goneMark;
    /**
     * 0.21.2: what the action she's on has put away so far (by id), as {@code actionTaken} is for a Take: a counted Store
     * picked up after a reload, or after a pause of her routine task, puts away what's still missing of its count (it
     * started its whole count again), and is judged by all it put away, before the pause too.
     */
    public final List<Item> actionStored = new ArrayList<>();
    /** What she found when she looked in the containers at a place (for the report). */
    public String looked = "";
    /** What she saw when she looked around (for the report; 0.11.0). */
    public String seen = "";
    /**
     * 0.19.1, check_seen: what she was to check on and how she remembered it when asked ({@code Recall.snapshot}), to
     * compare with what her look-around shows.
     */
    @Nullable
    public CompoundTag check;
    /** 0.13.0, for the Mind tab: the request it came from (her master's last message, or "at a report: ..."), when (day time), and the tool call's id. */
    public String asked = "";
    public long askedAt;
    public String callId = "";
    /** 0.13.1: go_to_place's then = "to_master": after the place she comes to her master; and whether she has told them. */
    public boolean toMaster, reported;
    /**
     * 0.14.0, getting to safety: why she fell back ("badly hurt (5/20), by Zombie"; empty when her master sent her), and
     * the errands she dropped for it (their summaries, the one she was on first).
     */
    public String safetyWhy = "";
    public final List<String> dropped = new ArrayList<>();
    /**
     * 0.14.1: what she got up from to fall back: "sat" (her master had her sit), "asleep", "seat" (one of TLM's seats),
     * "off:" + what she rode; empty: she was on her feet. And where she sat, to sit down there again afterwards.
     */
    public String up = "";
    @Nullable
    public Step sitBack;
    /**
     * 0.17.0, a routine (run once): the run (the program and where she is in it), saved with the errand; {@code run} is
     * its live form (a {@code local.maidbrain.routines.Runner.Run}). {@code routineEnding}: the routine itself is ending
     * (not one of its steps). {@code workBefore}: her task before a Work as step (its id), to put back.
     */
    @Nullable
    public CompoundTag routine;
    public transient Object run;
    public transient boolean routineEnding;
    /** 0.17.2: its end is recorded (journal, report list, Mind tab) but not told again: the routine's last action reported. */
    public transient boolean quietEnd;
    public String workBefore = "";
    /** 0.24.0, the outcome log: this errand's id in it (saved, so its steps' lines point to it after a reload). */
    public String logId = "";
    /** 0.24.0, not saved: counts the steps begun (a new step, a routine's next action, the errand begun), for the outcome log. */
    public transient int seq;

    /** 0.24.0: how near she got to where she was walking (blocks; {@link Double#MAX_VALUE} before any check). */
    public double bestDistance() {
        return bestDistance;
    }

    /** 0.17.0, a routine's next action: these steps, from now. */
    public void setSteps(List<Step> next, long now) {
        steps.clear();
        steps.addAll(next);
        index = 0;
        stepStarted = now;
        seq++;
        Step s = step();
        if (s != null && (s.type() == Type.WAIT || s.type() == Type.ACCOMPANY) && s.until() == 0) steps.set(0, s.until(now + s.count() * 1000L));
        if (s != null && s.until() < 0) steps.set(0, s.until(now - s.until())); // 0.17.2: ticks from when the step starts
        actionTaken.clear(); // 0.21.1: a new action: nothing taken, stored or handed over by it yet
        actionStored.clear();
        storedMark = stored.size();
        givenMark = given.size();
        notesMark = notes.size();
        goneMark = gone.size();
        visit = null;
        sight = null;
        blockSight = null;
        bestDistance = Double.MAX_VALUE;
        lastProgressCheck = 0;
        stuckChecks = 0;
        lastWalkSet = 0;
    }

    /**
     * 0.21.1: {@code n} more of an item in a list of items: onto its entry (the one with this id; with
     * {@code byQuery}, with this id and asked for in these words), or as a new one.
     */
    static void add(List<Item> list, String query, String id, String name, int n, boolean byQuery) {
        if (n <= 0) return;
        for (int i = 0; i < list.size(); i++) {
            Item it = list.get(i);
            if (it.id().equals(id) && (!byQuery || it.query().equals(query))) {
                list.set(i, new Item(it.query(), id, it.name(), it.count() + n));
                return;
            }
        }
        list.add(new Item(query, id, name, n));
    }

    /** 0.21.2: how many of an item (by id) a list of items holds. */
    public static int count(List<Item> list, String id) {
        int n = 0;
        for (Item it : list) if (it.id().equals(id)) n += it.count();
        return n;
    }

    /** 0.21.1: {@code n} of an item (by id) off a list of items, as far as it has them; an entry down to none goes. */
    static void takeOff(List<Item> list, String id, int n) {
        for (int i = 0; i < list.size() && n > 0; i++) {
            Item it = list.get(i);
            if (!it.id().equals(id)) continue;
            int off = Math.min(n, it.count());
            n -= off;
            if (off >= it.count()) list.remove(i--);
            else list.set(i, new Item(it.query(), id, it.name(), it.count() - off));
        }
    }

    /** 0.14.1, not saved: the retreat is over and she's going back to sit down; why she sat down elsewhere instead. */
    /** 0.21.5, leading: waiting for her master to catch up, since when (game time). */
    public transient boolean leadPaused;
    transient long leadWaitSince;
    transient boolean sittingBack;
    @Nullable
    transient String satElsewhere;
    /** 0.14.1, not saved: danger at the spot she's going back to sit at, so she waits. */
    transient boolean sitWaiting;

    /** For the Mind tab. */
    public boolean sitWaiting() {
        return sitWaiting;
    }
    /** Where the danger was when she fled (not saved). */
    transient net.minecraft.world.phys.Vec3 dangerAt;
    /** Her look-around while it's going on (not saved: after a reload she looks again). */
    transient java.util.Map<java.util.UUID, local.maidbrain.senses.Sight.Seen> sight;
    /** 0.19.0: the blocks she saw in a look-around (by position, the last look at each). */
    transient java.util.Map<Long, local.maidbrain.senses.BlockSight.Look> blockSight;
    transient long lookFrom;
    transient int lookPhase;
    transient float lookStart;

    /** Going through the containers at a place (not saved: after a reload the step starts over with what's still to do). */
    transient ContainerSteps.Visit visit;
    /** 0.12.1: the next waiting errand she went straight on to instead of coming back first (for the report), or null. */
    transient String goingOn;

    // While walking (not saved).
    transient double bestDistance = Double.MAX_VALUE;
    transient long lastProgressCheck;
    transient int stuckChecks;
    transient long lastWalkSet;
    /** Where she was on the last tick of the errand, and when (to notice a teleport). */
    transient net.minecraft.world.phys.Vec3 lastSeen;
    transient long lastSeenTime;

    public Errand(String kind, String what, List<Step> steps, long started, boolean homeMode) {
        this.kind = kind;
        this.what = what;
        this.steps = new ArrayList<>(steps);
        this.started = started;
        this.stepStarted = started;
        this.homeMode = homeMode;
    }

    /** Begins it now (a queued errand when its turn comes). */
    void activate(long gameTime, boolean homeMode) {
        seq++;
        this.started = gameTime;
        this.stepStarted = gameTime;
        this.homeMode = homeMode;
        this.index = 0;
        bestDistance = Double.MAX_VALUE;
        lastProgressCheck = 0;
        stuckChecks = 0;
        lastWalkSet = 0;
        lastSeen = null;
        visit = null;
    }

    /** Whether a hand-over can still join this one: it's a hand-over and she hasn't handed everything over yet. */
    boolean canTakeMore() {
        Step s = step();
        return s != null && (s.type() == Type.GO_TO_MASTER || s.type() == Type.GIVE);
    }

    /** Puts steps in after the current one (before the rest: going back, usually). */
    void insertNext(List<Step> more) {
        steps.addAll(index + 1, more);
    }

    /** Adds more hand-over steps to this trip, before she goes back. */
    void addGives(List<Step> gives, String more) {
        int at = steps.size();
        while (at > index && steps.get(at - 1).type() == Type.RETURN) at--;
        steps.addAll(at, gives);
        what = what + ", " + more;
    }

    @Nullable
    public Step step() {
        return index < steps.size() ? steps.get(index) : null;
    }

    void next(long gameTime) {
        index++;
        seq++;
        stepStarted = gameTime;
        Step s = step();
        if (s != null && (s.type() == Type.WAIT || s.type() == Type.ACCOMPANY) && s.until() == 0) {
            steps.set(index, s.until(gameTime + s.count() * 1000L));
        }
        if (s != null && s.type() == Type.RECOVER && s.until() == 0) steps.set(index, s.until(gameTime + s.count() * 1200L)); // minutes, not game hours
        if (s != null && s.until() < 0) steps.set(index, s.until(gameTime - s.until())); // 0.17.2: ticks from when the step starts
        visit = null;
        sight = null;
        blockSight = null;
        bestDistance = Double.MAX_VALUE;
        lastProgressCheck = gameTime;
        stuckChecks = 0;
        lastWalkSet = 0;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("kind", kind);
        t.putString("what", what);
        ListTag list = new ListTag();
        for (Step s : steps) list.add(s.save());
        t.put("steps", list);
        t.putInt("index", index);
        t.putLong("started", started);
        t.putLong("stepStarted", stepStarted);
        t.putBoolean("homeMode", homeMode);
        if (!given.isEmpty()) t.put("given", strings(given));
        if (!gone.isEmpty()) t.put("gone", strings(gone));
        if (!taken.isEmpty()) t.put("taken", items(taken));
        t.put("actionTaken", items(actionTaken)); // 0.21.1: these two always, also empty: a save without them is an older version's
        t.put("carried", items(carried));
        if (storedMark != 0) t.putInt("storedMark", storedMark);
        if (givenMark != 0) t.putInt("givenMark", givenMark);
        if (notesMark != 0) t.putInt("notesMark", notesMark);
        if (goneMark != 0) t.putInt("goneMark", goneMark);
        if (!actionStored.isEmpty()) t.put("actionStored", items(actionStored));
        if (!stored.isEmpty()) t.put("stored", strings(stored));
        if (!notes.isEmpty()) t.put("notes", strings(notes));
        if (!looked.isEmpty()) t.putString("looked", looked);
        if (!seen.isEmpty()) t.putString("seen", seen);
        if (check != null) t.put("check", check);
        if (!asked.isEmpty()) t.putString("asked", asked);
        if (askedAt != 0) t.putLong("askedAt", askedAt);
        if (!callId.isEmpty()) t.putString("callId", callId);
        if (toMaster) t.putBoolean("toMaster", true);
        if (reported) t.putBoolean("reported", true);
        if (!safetyWhy.isEmpty()) t.putString("safetyWhy", safetyWhy);
        if (!dropped.isEmpty()) t.put("dropped", strings(dropped));
        if (!up.isEmpty()) t.putString("up", up);
        if (sitBack != null) t.put("sitBack", sitBack.save());
        if (routine != null) t.put("routine", routine);
        if (!workBefore.isEmpty()) t.putString("workBefore", workBefore);
        if (!logId.isEmpty()) t.putString("logId", logId);
        return t;
    }

    static ListTag items(List<Item> list) {
        ListTag out = new ListTag();
        for (Item x : list) out.add(x.save());
        return out;
    }

    static List<Item> loadItems(ListTag list) {
        List<Item> out = new ArrayList<>();
        for (Tag x : list) out.add(Item.load((CompoundTag) x));
        return out;
    }

    private static ListTag strings(List<String> list) {
        ListTag out = new ListTag();
        for (String x : list) out.add(net.minecraft.nbt.StringTag.valueOf(x));
        return out;
    }

    @Nullable
    public static Errand load(CompoundTag t) {
        if (t == null || !t.contains("steps")) return null;
        try {
            List<Step> steps = new ArrayList<>();
            for (Tag s : t.getList("steps", Tag.TAG_COMPOUND)) steps.add(Step.load((CompoundTag) s));
            Errand e = new Errand(t.getString("kind"), t.getString("what"), steps, t.getLong("started"), t.getBoolean("homeMode"));
            e.index = t.getInt("index");
            e.stepStarted = t.getLong("stepStarted");
            e.asked = t.getString("asked");
            e.askedAt = t.getLong("askedAt");
            e.callId = t.getString("callId");
            e.toMaster = t.getBoolean("toMaster");
            e.reported = t.getBoolean("reported");
            e.safetyWhy = t.getString("safetyWhy");
            for (Tag x : t.getList("dropped", Tag.TAG_STRING)) e.dropped.add(x.getAsString());
            e.up = t.getString("up");
            if (t.contains("sitBack", Tag.TAG_COMPOUND)) e.sitBack = Step.load(t.getCompound("sitBack"));
            if (t.contains("given", Tag.TAG_STRING)) { // 0.9.0
                if (!t.getString("given").isEmpty()) e.given.add(t.getString("given"));
            } else {
                for (Tag x : t.getList("given", Tag.TAG_STRING)) e.given.add(x.getAsString());
            }
            for (Tag x : t.getList("gone", Tag.TAG_STRING)) e.gone.add(x.getAsString());
            e.taken.addAll(loadItems(t.getList("taken", Tag.TAG_COMPOUND)));
            for (Tag x : t.getList("stored", Tag.TAG_STRING)) e.stored.add(x.getAsString());
            for (Tag x : t.getList("notes", Tag.TAG_STRING)) e.notes.add(x.getAsString());
            if (t.contains("routine", Tag.TAG_COMPOUND)) e.routine = t.getCompound("routine");
            e.workBefore = t.getString("workBefore");
            e.logId = t.getString("logId");
            e.looked = t.getString("looked");
            e.seen = t.getString("seen");
            if (t.contains("check", Tag.TAG_COMPOUND)) e.check = t.getCompound("check");
            // 0.21.1, after every list is read (the marks are places in them):
            if (t.contains("actionTaken", Tag.TAG_LIST)) {
                e.actionTaken.addAll(loadItems(t.getList("actionTaken", Tag.TAG_COMPOUND)));
                e.carried.addAll(loadItems(t.getList("carried", Tag.TAG_COMPOUND)));
                e.storedMark = t.getInt("storedMark");
                e.givenMark = t.getInt("givenMark");
                e.notesMark = t.getInt("notesMark");
                e.goneMark = t.getInt("goneMark");
                e.actionStored.addAll(loadItems(t.getList("actionStored", Tag.TAG_COMPOUND))); // 0.21.2; none in a 0.21.1 save
            } else {
                // An older version's save (before 0.21.1): "taken" was all she took. A plain errand is one action, judged
                // as a whole, as it was. A routine's errand was saved when its action began: what the lists hold is from
                // earlier actions, so the action in flight has taken, stored and handed over nothing yet.
                e.carried.addAll(e.taken);
                if (local.maidbrain.routines.Runner.isRoutine(e)) {
                    e.storedMark = e.stored.size();
                    e.givenMark = e.given.size();
                    e.notesMark = e.notes.size();
                    e.goneMark = e.gone.size();
                } else {
                    e.actionTaken.addAll(e.taken);
                }
            }
            return e;
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
