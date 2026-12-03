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
        register.register(WorldTools.simple("routine_read", "maidbrain.routine.tool.read", "Read one of your household's routines: its JSON.",
                (root, maid) -> root.addProperties("name", StringParameter.create().setDescription("The routine's name")),
                NameArgs.CODEC, (a, maid) -> read(maid, a.name())));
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
            lines.add("- " + e.name() + " (by " + by + ", " + (p == null ? "?" : p.pieces()) + " pieces, " + fit
                    + (RoutineStore.key(e.name()).equals(RoutineStore.key(task)) ? ", your task" : "") + ")");
        }
        return "Your grid is " + grid + " × " + grid + ". The household's routines:\n" + String.join("\n", lines);
    }

    public static String read(EntityMaid maid, String name) {
        RoutineStore s = store(maid);
        if (s == null || maid.getOwnerUUID() == null) return "You have no master, so no household routines.";
        RoutineStore.Entry e = s.find(maid.getOwnerUUID(), name);
        if (e == null) return "No routine is called \"" + name + "\"." + names(s, maid.getOwnerUUID());
        Program p = ProgramJson.read(e.now().json()).program();
        if (p == null) return "The routine \"" + e.name() + "\" can't be read.";
        int grid = grid(maid);
        boolean fit = fits(p, grid);
        p.clearLayout(); // her AI doesn't need the cells
        return ProgramJson.write(p) + "\n(" + p.pieces() + " pieces; " + (fit ? "fits" : "too big for") + " your " + grid + " × " + grid + " grid.)";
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
        List<String> warns = problems.stream().filter(x -> !x.error()).map(Problem::line).toList();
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
            return "Your task is now Routine: you run \"" + e.name() + "\" over and over in your work shift.";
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
