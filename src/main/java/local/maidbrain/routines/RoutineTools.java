package local.maidbrain.routines;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ToolRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.StringParameter;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.report.ReportText;
import local.maidbrain.report.ReportTriggers;
import local.maidbrain.routine.Checker;
import local.maidbrain.routine.Layout;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Spec;
import local.maidbrain.world.Errands;
import local.maidbrain.world.WorldTools;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Her AI's routine tools (0.17.0, section 5 of the build tab): routine_list, routine_read, routine_draft, routine_run.
 * The descriptions stay short; the format, the pieces and the limits are in the skill {@code routines}, which she loads
 * when routines come up. The logic is in static methods (the editor's server side uses them too).
 */
public final class RoutineTools {
    private RoutineTools() {}

    public record NoArgs(String unused) {
        static final Codec<NoArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("unused", "").forGetter(NoArgs::unused)).apply(i, NoArgs::new));
    }

    public record NameArgs(String name) {
        static final Codec<NameArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(NameArgs::name)).apply(i, NameArgs::new));
    }

    /** 0.26.3: routine_read, and whether to fill its calls in (what a run of it would run). */
    public record ReadArgs(String name, boolean filled) {
        static final Codec<ReadArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(ReadArgs::name),
                Codec.BOOL.optionalFieldOf("filled_in", false).forGetter(ReadArgs::filled)).apply(i, ReadArgs::new));
    }

    public record DraftArgs(String name, String routine) {
        static final Codec<DraftArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(DraftArgs::name),
                Codec.STRING.fieldOf("routine").forGetter(DraftArgs::routine)).apply(i, DraftArgs::new));
    }

    public record RunArgs(String name, String how) {
        static final Codec<RunArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(RunArgs::name),
                Codec.STRING.optionalFieldOf("how", "once").forGetter(RunArgs::how)).apply(i, RunArgs::new));
    }

    public static void register(ToolRegister register) {
        if (!MaidBrainConfig.ROUTINES.get() || !MaidBrainConfig.ERRANDS.get()) return;
        register.register(WorldTools.simple("routine_list", "maidbrain.routine.tool.list", """
                        List your household's routines (programs of steps you can run): name, who wrote it, how many \
                        pieces, whether it fits your grid, and which one is your task. Load the routines skill first if \
                        you haven't.""",
                (root, maid) -> {}, NoArgs.CODEC, (a, maid) -> list(maid)));
        register.register(WorldTools.simple("routine_read", "maidbrain.routine.tool.read", """
                        Read one of your household's routines: its JSON. With filled_in true, as a run of it runs it: every \
                        call filled in with the called routine's steps.""",
                (root, maid) -> {
                    root.addProperties("name", StringParameter.create().setDescription("The routine's name"));
                    root.addProperties("filled_in", com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.BoolParameter.create()
                            .setDescription("true: with its calls filled in (default false)"), false);
                },
                ReadArgs.CODEC, (a, maid) -> a.filled() ? readFilled(maid, a.name()) : read(maid, a.name())));
        register.register(WorldTools.simple("routine_draft", "maidbrain.routine.tool.draft", """
                        Write or change a routine (its JSON, as the routines skill describes). It's checked: with errors \
                        nothing is saved and you're told what's wrong and where; warnings come with a saved one. Changing \
                        one your master wrote is fine; they're told, and the old version is kept.""",
                (root, maid) -> {
                    root.addProperties("name", StringParameter.create().setDescription("The routine's name (a new one, or one to change)"));
                    root.addProperties("routine", StringParameter.create().setDescription("The routine's JSON, as text: {\"steps\": [...]}"));
                },
                DraftArgs.CODEC, (a, maid) -> draft(maid, a.name(), a.routine())));
        register.register(WorldTools.simple("routine_run", "maidbrain.routine.tool.run", """
                        Run one of your household's routines: how = "once" (an errand: it waits its turn behind the one \
                        you're on, and your master hears how it went) or "as my task" (your task becomes Routine: you run \
                        it over and over in your work shift).""",
                (root, maid) -> {
                    root.addProperties("name", StringParameter.create().setDescription("The routine's name"));
                    StringParameter how = StringParameter.create().setDescription("once (default), or as my task");
                    how.addEnumValues("once", "as my task");
                    root.addProperties("how", how, false);
                },
                RunArgs.CODEC, (a, maid) -> run(maid, a.name(), a.how())));
    }

    @Nullable
    static RoutineStore store(EntityMaid maid) {
        return maid.level() instanceof ServerLevel level ? RoutineStore.get(level.getServer()) : null;
    }

    /** Her grid's size. */
    public static int grid(EntityMaid maid) {
        return Spec.grid(maid.getFavorabilityManager().getLevel());
    }

    /** Whether a routine fits her grid: as laid out, or (without cells) as the automatic layout places it. */
    public static boolean fits(Program p, int grid) {
        if (p.laidOut()) return Layout.fits(p, grid);
        Program copy = ProgramJson.read(ProgramJson.write(p)).program();
        return copy != null && Layout.fit(copy, grid);
    }

    public static String list(EntityMaid maid) {
        RoutineStore s = store(maid);
        UUID owner = maid.getOwnerUUID();
        if (s == null || owner == null) return "You have no master, so no household routines.";
        List<RoutineStore.Entry> all = s.all(owner);
        if (all.isEmpty()) return "Your household has no routines yet.";
        int grid = grid(maid);
        String task = Runner.onTask(maid) ? Runner.taskRoutineNow(maid) : "";
        List<String> lines = new ArrayList<>();
        for (RoutineStore.Entry e : all) {
            Program p = ProgramJson.read(e.now().json()).program();
            String fit = p == null ? "can't be read" : fits(p, grid) ? "fits your grid" : "too big for your grid";
            String by = e.now().author().equals(RoutineStore.YOU) ? "your master" : e.now().author();
            String takes = p == null || p.takes.isEmpty() ? "" : ", takes " + String.join(" and ", p.takes.stream() // 0.26.3: only called
                    .map(t -> t.name() + " (" + Spec.takeWord(t.type()) + ")").toList()) + ": only called";
            lines.add("- " + e.name() + " (by " + by + ", " + (p == null ? "?" : p.pieces()) + " pieces, " + fit + takes
                    + (RoutineStore.key(e.name()).equals(RoutineStore.key(task)) ? ", your task" : "") + ")");
        }
        return "Your grid is " + grid + " × " + grid + ". The household's routines:\n" + String.join("\n", lines);
    }

    public static String read(EntityMaid maid, String name) {
        RoutineStore s = store(maid);
        if (s == null || maid.getOwnerUUID() == null) return "You have no master, so no household routines.";
        RoutineStore.Entry e = s.find(maid.getOwnerUUID(), name);
        if (e == null) return "No routine is called \"" + name + "\"." + names(s, maid.getOwnerUUID());
        Program p = ProgramJson.read(namesNow(maid, e.now().json())).program(); // 0.26.3: calls by the names they have now
        if (p == null) return "The routine \"" + e.name() + "\" can't be read.";
        int grid = grid(maid);
        boolean fit = fits(p, grid);
        p.clearLayout(); // her AI doesn't need the cells
        return ProgramJson.write(p) + "\n(" + p.pieces() + " pieces; " + (fit ? "fits" : "too big for") + " your " + grid + " × " + grid + " grid.)";
    }

    /**
     * 0.26.3 (Planner's spec, section 2): a routine's JSON with each call naming the routine by the name it has now (a
     * renamed one is still found by its old name); the JSON as it was when nothing changed.
     */
    public static String namesNow(EntityMaid maid, String json) {
        Program p = ProgramJson.read(json).program();
        if (p == null || !local.maidbrain.routine.Calls.hasCalls(p)) return json;
        boolean changed = false;
        local.maidbrain.routine.Calls.Routines rs = Runner.routines(maid);
        for (Program.Step st : p.allSteps()) {
            if (!st.kind.equals("call") || st.called().isEmpty()) continue;
            local.maidbrain.routine.Calls.Found f = rs.find(st.called());
            if (f != null && !f.name().equals(st.called())) {
                st.params.put("routine", new Program.Const(f.name()));
                changed = true;
            }
        }
        return changed ? ProgramJson.write(p) : json;
    }

    /** 0.26.3: a routine with every call filled in, as a run of it would run it (the planner's program), or why not. */
    public static String readFilled(EntityMaid maid, String name) {
        RoutineStore s = store(maid);
        if (s == null || maid.getOwnerUUID() == null) return "You have no master, so no household routines.";
        RoutineStore.Entry e = s.find(maid.getOwnerUUID(), name);
        if (e == null) return "No routine is called \"" + name + "\"." + names(s, maid.getOwnerUUID());
        Program p = ProgramJson.read(e.now().json()).program();
        if (p == null) return "The routine \"" + e.name() + "\" can't be read.";
        local.maidbrain.routine.Calls.Filled f = local.maidbrain.routine.Calls.fill(p, Runner.routines(maid));
        if (!f.ok()) return "It can't be filled in: " + f.why() + " (" + f.key() + ").";
        f.program().clearLayout();
        return ProgramJson.write(f.program()) + "\n(" + f.program().pieces() + " pieces with its calls filled in.)";
    }

    /**
     * 0.26.3 (the user's choice, 2026-12-04: warn and allow): the routines that call this one and whose calls wouldn't fit
     * it as it is now (or that would have nothing to call, {@code gone}); a warning line naming them, or null.
     */
    @Nullable
    public static String callersWarning(EntityMaid maid, String name, @Nullable Program now) {
        RoutineStore s = store(maid);
        UUID owner = maid.getOwnerUUID();
        if (s == null || owner == null) return null;
        java.util.Map<String, String> all = new java.util.LinkedHashMap<>();
        for (RoutineStore.Entry en : s.all(owner)) all.put(en.name(), en.now().json());
        List<String> callers = local.maidbrain.routine.Calls.callers(name, all, Runner.routines(maid));
        List<String> broken = new ArrayList<>();
        for (String c : callers) {
            Program cp = ProgramJson.read(all.get(c)).program();
            if (cp == null) continue;
            boolean ok = now != null;
            if (ok) {
                for (Program.Step st : cp.allSteps()) {
                    if (!st.kind.equals("call")) continue;
                    local.maidbrain.routine.Calls.Found f = Runner.routines(maid).find(st.called());
                    if (f != null && RoutineStore.key(f.name()).equals(RoutineStore.key(name)) && !local.maidbrain.routine.Calls.fits(st, now)) ok = false;
                }
            }
            if (!ok) broken.add(c);
        }
        if (broken.isEmpty()) return null;
        String who = String.join(", ", broken.stream().map(c -> "\"" + c + "\"").toList());
        return now == null ? who + (broken.size() == 1 ? " calls" : " call") + " it: " + (broken.size() == 1 ? "it won't start" : "they won't start") + " until the call is changed"
                : who + (broken.size() == 1 ? " calls" : " call") + " it with what it took before: " + (broken.size() == 1 ? "it won't start" : "they won't start") + " until the call is changed";
    }

    static String names(RoutineStore s, UUID owner) {
        List<String> n = s.all(owner).stream().map(RoutineStore.Entry::name).toList();
        return n.isEmpty() ? " There are none yet." : " There are: " + String.join(", ", n) + ".";
    }

    /** The result of saving a routine: saved or not, and what to say. */
    public record Saved(boolean saved, String text, List<Problem> problems) {}

    /** Checks and saves a routine for her household; {@code author}: "you" (the master) or a maid's name. */
    public static Saved save(EntityMaid maid, String name, String json, String author) {
        RoutineStore s = store(maid);
        UUID owner = maid.getOwnerUUID();
        if (s == null || owner == null) return new Saved(false, "You have no master, so no household routines.", List.of());
        String nm = name == null ? "" : name.trim();
        ProgramJson.Read r = ProgramJson.read(json);
        List<Problem> problems = new ArrayList<>(r.problems());
        Program p = r.program();
        if (p != null) {
            if (!nm.isEmpty()) p.name = nm;
            problems.addAll(Checker.check(p, GameWorld.lookup(maid)));
        }
        if (p == null || Problem.anyError(problems)) {
            List<String> errs = problems.stream().filter(Problem::error).map(Problem::line).toList();
            return new Saved(false, "Not saved; errors:\n- " + String.join("\n- ", errs), problems);
        }
        RoutineStore.Entry before = s.find(owner, p.name);
        if (!p.laidOut() && before != null) { // 0.17.2: only values changed: the layout it had stays
            Program old = ProgramJson.read(before.now().json()).program();
            if (old != null && old.laidOut() && Program.sameShape(old, p)) Program.copyLayout(old, p);
        }
        if (p.notes == null && before != null && !RoutineStore.YOU.equals(author)) { // 0.26.0: her draft without notes keeps the ones it had
            Program old = ProgramJson.read(before.now().json()).program();
            if (old != null) p.notes = old.notes;
        }
        // 0.26.0 (Planner's spec, section 3): notes.from follows the steps' writer: a version whose steps differ from the one
        // before is her master's (the editor) or hers (routine_draft); a change of layout or notes alone leaves it as it was
        if (p.notes != null) {
            Program old = before == null ? null : ProgramJson.read(before.now().json()).program();
            boolean given = p.notes.fromBy != null || p.notes.fromGoal != null || p.notes.fromModel != null;
            if (old == null && given) {
                // a new routine keeps the from it comes with (one the planner wrote, imported)
            } else if (old == null || !ProgramJson.stepsOnly(old).equals(ProgramJson.stepsOnly(p))) {
                p.notes.fromBy = RoutineStore.YOU.equals(author) ? "master" : "maid";
                p.notes.fromGoal = null;
                p.notes.fromModel = null;
            } else if (old.notes != null && p.notes.fromBy == null && p.notes.fromGoal == null && p.notes.fromModel == null) {
                p.notes.fromBy = old.notes.fromBy; // the same steps: who wrote them stays
                p.notes.fromGoal = old.notes.fromGoal;
                p.notes.fromModel = old.notes.fromModel;
            }
        }
        long day = maid.level() instanceof ServerLevel level ? Journal.today(level.getServer()) : 0;
        try {
            s.put(owner, p.name, ProgramJson.write(p), author, day);
        } catch (IllegalStateException e) {
            return new Saved(false, "Not saved: " + e.getMessage() + ".", problems);
        }
        int grid = grid(maid);
        String fit = fits(p, grid) ? "fits your " + grid + " × " + grid + " grid" : "too big for your " + grid + " × " + grid + " grid (it can't run until it fits)";
        List<String> warns = new ArrayList<>(problems.stream().filter(x -> !x.error()).map(Problem::line).toList());
        String callers = callersWarning(maid, p.name, p); // 0.26.3: warn and allow
        if (callers != null) {
            warns.add(callers);
            problems.add(Problem.warning("routine", callers, null));
        }
        String w = warns.isEmpty() ? "" : "\nWarnings:\n- " + String.join("\n- ", warns);
        return new Saved(true, "Saved \"" + p.name + "\": " + p.pieces() + " pieces, " + fit + "." + w, problems);
    }

    public static String draft(EntityMaid maid, String name, String json) {
        RoutineStore s = store(maid);
        RoutineStore.Entry before = s == null || maid.getOwnerUUID() == null || name == null ? null : s.find(maid.getOwnerUUID(), name);
        Saved r = save(maid, name, json, maid.getName().getString());
        if (r.saved() && before != null && before.now().author().equals(RoutineStore.YOU)) {
            // decided 2026-11-22: she may change her master's routines, and tells them (the old version is kept)
            ReportTriggers.report(maid, "routine_changed", ReportText.tr("maidbrain.report.routine_changed", before.name()));
        }
        return r.text();
    }

    public static String run(EntityMaid maid, String name, String how) {
        RoutineStore s = store(maid);
        UUID owner = maid.getOwnerUUID();
        if (s == null || owner == null) return "You have no master, so no household routines.";
        RoutineStore.Entry e = s.find(owner, name);
        if (e == null) return "No routine is called \"" + name + "\"." + names(s, owner);
        String why = whyNotRun(maid, e);
        if (why != null) return "Not started: " + why + ".";
        if (how != null && how.toLowerCase(java.util.Locale.ROOT).contains("task")) {
            Runner.setTaskRoutine(maid, e.name());
            if (!Runner.onTask(maid)) maid.setTask(taskInstance());
            return "Your task is now Routine: you run \"" + e.name() + "\" over and over in your work shift."
                    + (Runner.waitsWhileFollowing(maid) ? " It waits while you follow your master: you start on it once he has you stay home." : "");
        }
        Errands.Taken t = Runner.runOnce(maid, e.name(), e.now().json());
        return switch (t.how()) {
            case STARTED -> "You've started \"" + e.name() + "\". Your master will hear how it went.";
            case QUEUED -> "\"" + e.name() + "\" waits its turn (" + t.position() + " in line) behind what you're doing.";
            case JOINED -> "Joined.";
            case REFUSED -> "Not started: " + t.detail() + ".";
        };
    }

    /** Why she can't run it (too big for her grid, unreadable, problems, sitting), or null. */
    @Nullable
    public static String whyNotRun(EntityMaid maid, RoutineStore.Entry e) {
        if (!MaidBrainConfig.ROUTINES.get()) return "routines are switched off";
        Program p = ProgramJson.read(e.now().json()).program();
        if (p == null) return "it can't be read";
        if (!p.takes.isEmpty()) return "it takes values (" + String.join(", ", p.takes.stream().map(Program.Take::name).toList()) + "): call it from another routine"; // 0.26.3
        if (Problem.anyError(Checker.check(p, GameWorld.lookup(maid)))) return "it has errors (fix it first)";
        int grid = grid(maid);
        if (!fits(p, grid)) return "it's too big for your " + grid + " × " + grid + " grid";
        if (maid.isMaidInSittingPose()) return "you're sitting; your master has to let you stand up first";
        return null;
    }

    static com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask taskInstance() {
        return com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(RoutineTask.UID)
                .orElse(com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.getIdleTask());
    }
}
