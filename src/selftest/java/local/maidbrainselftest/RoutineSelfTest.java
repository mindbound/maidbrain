package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.routine.Layout;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routines.RoutineStore;
import local.maidbrain.routines.RoutineTask;
import local.maidbrain.routines.RoutineTools;
import local.maidbrain.routines.Runner;
import local.maidbrain.routines.WorkAs;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import local.maidbrain.world.MaidItems;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * Script U (0.17.0): routines in the game. The program model, checks, layout and the interpreter are tested outside the
 * game too ({@code /root/rt}); here: the household store and her AI's tools, a run once (walking, a look-around, taking
 * from a chest, an If with a report, a note, a Stay, storing what she took), a failure that stops a run and one a
 * last_step_worked check carries on from, a routine as her task (starting again, paused by an errand with the Stay going
 * on with its time left, a failure back to Idle with a report), and Work as (her task switched and put back, the work
 * area, crops inside it harvested and one outside left).
 */
final class RoutineSelfTest {
    private RoutineSelfTest() {}

    static EntityMaid aya;
    static String rainSeen = "";
    static long rainStarted, rainForced, lagBefore, lagDuring;
    static int lagPhase;
    static net.minecraft.world.phys.Vec3 lagFrom;
    static final List<net.minecraft.world.entity.Entity> lagMobs = new java.util.ArrayList<>();

    /** Runs one of Create: Atmospherics' commands at Aya's spot, as an operator would. */
    static void atmospherics(String command) {
        var src = server.createCommandSourceStack().withLevel(level).withPosition(aya.position()).withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(src, command);
        local.maidbrain.senses.Weather.forget();
    }

    /** Aya's trace lines (this test's and earlier) starting with these words. */
    static List<String> trace(String start) {
        return local.maidbrain.mind.MindTrace.since(aya.getUUID(), 0).stream().map(local.maidbrain.net.Payloads.MindEvent::text).filter(t -> t.startsWith(start)).toList();
    }
    static BlockPos at, pa, pb, shed, cropIn, cropOut;
    /** 0.17.2: where her task's Stay began, before an errand took her away. */
    static BlockPos stayAt;
    static final List<BlockPos> patch = new java.util.ArrayList<>(), control = new java.util.ArrayList<>();
    /** A control for Work as: a maid with TLM's Farm task as her own, at home by a patch of her own. */
    static EntityMaid bea;
    static int x0, z0;
    static long mark;
    /** 0.25.3: TLM's tasks' farm walks left to TLM's pathfinder, before "rt work". */
    static long farmFallbacks;
    static final String FARM_FALLBACK = "TLM's tasks, TLM's found a way hers didn't (no way to the goal)";
    static boolean walkedBack;
    static java.util.function.BiFunction<net.minecraft.server.MinecraftServer, java.util.UUID, net.minecraft.server.level.ServerPlayer> quietOwners;
    static java.util.function.Predicate<local.maidbrain.report.ReportWording.Request> quietStarter;
    static final List<local.maidbrain.report.ReportWording.Request> quietStarted = new java.util.ArrayList<>();
    static int journalBefore;

    /**
     * Its own ground: east of the river script's (x up to bx + 80, z bz + 30 to + 130) and south of the plan and route
     * scripts' lanes and pillars (z up to bz - 2): in the full run, the first spot (bz) put the crops inside the plan's
     * lanes, and neither Aya nor the control maid got to them.
     */
    static void forceChunks(int bx, int bz) {
        x0 = (((bx + 112) >> 4) << 4) + 2;
        z0 = bz + 56;
        for (int dx = -1; dx <= 2; dx++) for (int dz = -2; dz <= 1; dz++) level.setChunkForced((x0 >> 4) + dx, (z0 >> 4) + dz, true);
    }

    static int ground(int x, int z) {
        return ErrandSelfTest.y(x, z);
    }

    static BlockPos spot(int dx, int dz) {
        return new BlockPos(x0 + dx, ground(x0 + dx, z0 + dz), z0 + dz);
    }

    static void setUp() {
        at = spot(0, 0);
        pa = spot(6, 0);
        pb = spot(12, 0);
        shed = spot(9, 5);
        Places places = Places.get(server);
        places.mark(owner, new Places.Place("rt a", "minecraft:overworld", pa, "", "test", 1));
        places.mark(owner, new Places.Place("rt b", "minecraft:overworld", pb, "", "test", 1));
        places.mark(owner, new Places.Place("rt shed", "minecraft:overworld", shed, "", "test", 1));
        places.mark(owner, new Places.Place("rt nether", "minecraft:the_nether", new BlockPos(0, 64, 0), "", "test", 1));
        BlockPos chest = shed.offset(1, 0, 1);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
        ((net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.STICK, 5));
        // crops for Work as: a 3 x 3 patch inside her work area (about 7 blocks off), one outside it (22 off). TLM's
        // farmer harvests from the next cell, when she happens to stand within a block of the farmland's middle, so a
        // lone crop is a matter of luck; of nine she gets some. (No water: farmland with a crop on it stays.)
        cropIn = spot(-4, -6);
        cropOut = spot(-4, -22);
        patch.clear();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) patch.add(spot(-4 + dx, -6 + dz));
        control.clear();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) control.add(spot(26 + dx, -6 + dz));
        List<BlockPos> crops = new java.util.ArrayList<>(patch);
        crops.addAll(control);
        crops.add(cropOut);
        for (BlockPos c : crops) {
            level.setBlock(c.below(), Blocks.FARMLAND.defaultBlockState(), 3);
            level.setBlock(c, ((CropBlock) Blocks.WHEAT).getStateForAge(7), 3);
        }
        aya = ErrandSelfTest.aiMaid(at, "Aya");
        aya.getMaidInv().setStackInSlot(0, new ItemStack(Items.WHEAT_SEEDS, 8));
        aya.setFavorability(384); // level 3: her 9 × 9 grid
        MaidBrainConfig.ROUTINE_RESTART_SECONDS.set(1);
        MaidBrainConfig.ROUTINE_FOLLOW_WAITS.set(false); // 0.26.8: Aya follows her master here; FollowSelfTest has it on
    }

    static long now() {
        return level.getGameTime();
    }

    static List<String> since(String kind) {
        return ErrandSelfTest.reports(aya, kind).stream().filter(e -> e.gameTime() >= mark).map(e -> e.text().getString()).toList();
    }

    static List<String> journal(String words) {
        List<Journal.Entry> all = Journal.entries(server, aya.getUUID());
        return all.subList(Math.min(journalBefore, all.size()), all.size()).stream().map(Journal.Entry::text).filter(t -> t.contains(words)).toList();
    }

    static void begin() {
        mark = now();
        journalBefore = Journal.entries(server, aya.getUUID()).size();
    }

    static String save(String name, String json) {
        RoutineTools.Saved s = RoutineTools.save(aya, name, json, RoutineStore.YOU);
        check("routines: \"" + name + "\" saved", s.saved(), s.text());
        return name;
    }

    /**
     * 0.17.8: item pieces (the user's design): how many is a number piece of its own on the item's count side (any number
     * value), none is all of it; a list of kinds is read as one step per kind; an older routine's counts get pieces next
     * to their items, its layout kept; the checks. No world needed.
     */
    static void itemPieces() {
        String one = """
                {"routine": "rt items", "steps": [{"do": "take", "items": {"item": "Bread", "count": 16}, "place": "rt shed"}]}""";
        Program p = ProgramJson.read(one).program();
        var iv = p != null && p.steps.getFirst().params.get("items") instanceof Program.ItemValue x ? x : null;
        String back = p == null ? "" : ProgramJson.write(p).replaceAll("\\s", "");
        check("items (0.17.8): a count is a value of its own on the item, written back as before", iv != null && iv.item.equals("Bread")
                && iv.count instanceof Program.Const c && Double.valueOf(16).equals(c.value) && back.contains("{\"item\":\"Bread\",\"count\":16}"), back);
        p = ProgramJson.read("""
                {"routine": "rt items", "steps": [{"do": "take", "items": {"item": "Bread", "count": "all"}, "place": "rt shed"},
                  {"do": "hand_over", "items": "Wheat"}]}""").program();
        back = p == null ? "" : ProgramJson.write(p).replaceAll("\\s", "");
        check("items: \"all\" or no count: no count piece (all of it), written as \"count\": \"all\"", p != null
                && p.steps.get(0).params.get("items") instanceof Program.ItemValue a && a.count == null
                && p.steps.get(1).params.get("items") instanceof Program.ItemValue b && b.count == null && b.item.equals("Wheat")
                && back.contains("{\"item\":\"Bread\",\"count\":\"all\"}") && back.contains("{\"item\":\"Wheat\",\"count\":\"all\"}"), back);
        p = ProgramJson.read("""
                {"routine": "rt items", "steps": [{"do": "take", "items": {"item": "Bread", "count": {"-": [16, {"in_bag": "Bread"}]}}, "place": "rt shed"}]}""").program();
        back = p == null ? "" : ProgramJson.write(p).replaceAll("\\s", "");
        check("items: a count can be any number value (16 minus what she has), read, shown and written back",
                p != null && local.maidbrain.routine.Render.step(p.steps.getFirst()).equals("take (16 - in_bag(\"Bread\")) Bread from rt shed")
                        && local.maidbrain.routine.Checker.check(p, null).isEmpty() && back.contains("\"count\":{\"-\":[16,{\"in_bag\":\"Bread\"}]}"),
                p == null ? "-" : local.maidbrain.routine.Render.step(p.steps.getFirst()) + " | " + local.maidbrain.routine.Checker.check(p, null) + " | " + back);
        p = ProgramJson.read("""
                {"routine": "rt items", "steps": [{"do": "take", "items": [{"item": "Bread", "count": 16}, {"item": "Wheat"}], "place": "rt shed"}, {"do": "look_around"}]}""").program();
        check("items: a list of kinds is read as one step per kind, in order, each with the rest of the step",
                p != null && local.maidbrain.routine.Render.lines(p).equals(List.of("take 16 Bread from rt shed", "take all Wheat from rt shed", "look around")),
                p == null ? "-" : local.maidbrain.routine.Render.lines(p));
        String old = """
                {"routine": "rt old", "start_at": [0, 1], "steps": [{"do": "take", "items": {"item": "Wheat Seeds", "count": 8, "at": [1, 0]},
                  "place": {"value": "rt shed", "at": [1, 2], "sides": {"up": "out"}}, "at": [1, 1]}]}""";
        p = ProgramJson.read(old).program();
        var oiv = p != null && p.steps.getFirst().params.get("items") instanceof Program.ItemValue x ? x : null;
        var again = p == null ? null : local.maidbrain.routine.Grid.of(p).read("rt old");
        check("items: an older routine (0.17.7's JSON): its layout kept, the count a number piece in a free cell beside its item, read back from the grid",
                p != null && p.laidOut() && oiv != null && oiv.count != null && java.util.Arrays.equals(oiv.count.at, new int[]{0, 0})
                        && again != null && again.problems().stream().noneMatch(Problem::error)
                        && local.maidbrain.routine.Render.lines(again.program()).equals(List.of("take 8 Wheat Seeds from rt shed"))
                        && local.maidbrain.routine.Checker.check(p, null).isEmpty(),
                p == null ? "-" : ProgramJson.write(p) + " | " + (again == null ? "-" : again.problems() + " " + local.maidbrain.routine.Render.lines(again.program())));
        p = ProgramJson.read("""
                {"routine": "rt old", "start_at": [0, 1], "steps": [{"do": "take", "items": {"value": [{"item": "Bread", "count": 2}, {"item": "Wheat", "count": 3}], "at": [1, 0]},
                  "place": {"value": "rt shed", "at": [1, 2]}, "at": [1, 1]}]}""").program();
        check("items: an older laid-out list: two steps, laid out afresh", p != null && p.steps.size() == 2 && !p.laidOut(), p == null ? "-" : ProgramJson.write(p));
        // the checks
        String bad = """
                {"routine": "rt bad", "steps": [
                  {"do": "take", "items": {"item": "Bread", "count": 0}, "place": "rt shed"},
                  {"do": "take", "items": {"item": "Bread", "count": 1.5}, "place": "rt shed"},
                  {"do": "take", "items": "all", "place": "rt shed"},
                  {"do": "store", "items": {"item": "all", "count": 3}, "place": "rt shed"},
                  {"do": "if", "when": {">=": [{"in_bag": {"item": "Bread", "count": 2}}, 1]}, "then": [{"do": "look_around"}]},
                  {"do": "take", "items": {"item": "Bread", "count": {"value": "many"}}, "place": "rt shed"}]}""";
        p = ProgramJson.read(bad).program();
        List<String> lines = p == null ? List.of() : local.maidbrain.routine.Checker.check(p, null).stream().map(Problem::line).toList();
        check("items: the checks: a count from 1, whole; \"all\" for Store only and without a count; no count in a sensor; a count is a number",
                lines.contains("steps 1 › items › count: a count is a whole number from 1 to 100,000 (without a count piece it's all of it)")
                        && lines.contains("steps 2 › items › count: a count is a whole number from 1 to 100,000 (without a count piece it's all of it)")
                        && lines.contains("steps 3 › items: \"all\" works with store only; say which item")
                        && lines.contains("steps 4 › items › count: \"all\" takes no count")
                        && lines.stream().anyMatch(l -> l.startsWith("steps 5 › when › >= 1 › in_bag › count: a count does nothing here"))
                        && lines.stream().anyMatch(l -> l.startsWith("steps 6 › items › count: needs a number")), lines);
        // the grid: an item piece's count side
        local.maidbrain.routine.Grid g = new local.maidbrain.routine.Grid();
        var start = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.START, local.maidbrain.routine.Grid.START);
        start.sides = local.maidbrain.routine.Spec.usualStartSides();
        g.put(0, 2, start);
        var take = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.STEP, "take");
        take.sides = local.maidbrain.routine.Spec.usualSides("take");
        g.put(1, 2, take);
        var item = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.VALUE, local.maidbrain.routine.Grid.ITEM);
        item.value = "Bread";
        item.sides = local.maidbrain.routine.Spec.usualItemSides(true);
        g.put(1, 1, item);
        var place = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.VALUE, "const");
        place.value = "rt shed";
        place.sides = new String[]{"out", null, null, null};
        g.put(1, 3, place);
        var r1 = g.read("rt grid");
        var number = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.VALUE, "const");
        number.value = 4.0;
        number.sides = local.maidbrain.routine.Spec.usualValueSides(0);
        g.put(1, 0, number);
        var r2 = g.read("rt grid");
        var step = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.STEP, "look_around");
        step.sides = local.maidbrain.routine.Spec.usualSides("look_around");
        g.put(1, 0, step);
        var r3 = g.read("rt grid");
        check("items: on the grid, nothing on the count side is all of it; a number there is how many; a piece that gives nothing there is no count (not an error)",
                local.maidbrain.routine.Render.lines(r1.program()).equals(List.of("take all Bread from rt shed")) && r1.problems().isEmpty()
                        && local.maidbrain.routine.Render.lines(r2.program()).equals(List.of("take 4 Bread from rt shed")) && r2.problems().isEmpty()
                        && local.maidbrain.routine.Render.lines(r3.program()).equals(List.of("take all Bread from rt shed")) && r3.problems().stream().noneMatch(Problem::error),
                local.maidbrain.routine.Render.lines(r1.program()) + " " + r1.problems() + " | " + local.maidbrain.routine.Render.lines(r2.program()) + " " + r2.problems()
                        + " | " + local.maidbrain.routine.Render.lines(r3.program()) + " " + r3.problems());
        String laid = ProgramJson.write(r2.program()).replaceAll("\\s", "");
        Program round = ProgramJson.read(laid).program();
        check("items: ... and laid out, the count piece keeps its cell through the JSON", round != null && round.laidOut()
                && round.steps.getFirst().params.get("items") instanceof Program.ItemValue ri && ri.count != null && java.util.Arrays.equals(ri.count.at, new int[]{1, 0}), laid);
    }

    /** 0.17.3: the store's versions, the History screen's rows and comparison, the JSON view's colours. No world needed. */
    static void versions() {
        RoutineStore st = RoutineStore.get(server);
        String a = """
                {"routine": "rt hist", "steps": [{"do": "go_to", "place": "rt a"}, {"do": "look_around"}]}""";
        String b = """
                {"routine": "rt hist", "steps": [{"do": "go_to", "place": "rt b"}, {"do": "look_around"}]}""";
        st.put(owner, "rt hist", a, RoutineStore.YOU, 1);
        st.put(owner, "rt hist", b, "Aya", 2);
        st.put(owner, "rt hist", b, "Aya", 2);
        RoutineStore.Entry e = st.find(owner, "rt hist");
        check("versions: two kept, numbered; the same JSON again adds none", e.versions().size() == 2 && e.now().n() == 2 && e.before().n() == 1, e.versions());
        var h = local.maidbrain.routines.RoutineView.history(aya.getUUID(), e, 1);
        check("versions: the History rows, newest first, with what changed and which is in use",
                h.rows().size() == 2 && h.rows().get(0).n() == 2 && h.rows().get(0).same() && !h.rows().get(1).same()
                        && h.rows().get(0).summary().equals("go to rt a → go to rt b") && h.rows().get(1).summary().equals("first version")
                        && h.json().equals(a) && h.now().equals(b), h.rows());
        check("versions: Apply puts version 1 back as version 3 (from 1)", st.apply(owner, "rt hist", 1, RoutineStore.YOU, 3) == RoutineStore.Applied.DONE
                && st.find(owner, "rt hist").now().n() == 3 && st.find(owner, "rt hist").now().from() == 1 && st.find(owner, "rt hist").now().json().equals(a),
                st.find(owner, "rt hist").versions());
        check("versions: ... not again (it's in use), nor one that isn't kept", st.apply(owner, "rt hist", 1, RoutineStore.YOU, 3) == RoutineStore.Applied.SAME
                && st.apply(owner, "rt hist", 99, RoutineStore.YOU, 3) == RoutineStore.Applied.NO_VERSION, "");
        for (int i = 0; i < 40; i++) st.put(owner, "rt hist", a.replace("look_around\"}", "note\", \"text\": \"" + i + "\"}"), RoutineStore.YOU, 4);
        e = st.find(owner, "rt hist");
        check("versions: the first and the last " + RoutineStore.KEEP + " kept", e.versions().size() == RoutineStore.KEEP + 1 && e.versions().getFirst().n() == 1
                && e.now().n() == 43 && e.versions().get(1).n() == 43 - RoutineStore.KEEP + 1, e.versions().stream().map(RoutineStore.Version::n).toList());
        var h2 = local.maidbrain.routines.RoutineView.history(aya.getUUID(), e, 0);
        check("versions: ... and the oldest kept after the first says what it's compared with", h2.rows().get(RoutineStore.KEEP - 1).summary().endsWith("(since version 1)"),
                h2.rows().get(RoutineStore.KEEP - 1).summary());
        check("versions: a rename keeps the history", st.rename(owner, "rt hist", "rt hist 2") && st.find(owner, "rt hist 2").versions().size() == RoutineStore.KEEP + 1, "");
        RoutineStore back = RoutineStore.load(st.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess()), server.registryAccess());
        check("versions: ... and saving and loading", back.find(owner, "rt hist 2") != null && back.find(owner, "rt hist 2").versions().equals(st.find(owner, "rt hist 2").versions()), "");
        // a 0.17.2 save: now and before only
        net.minecraft.nbt.CompoundTag old = new net.minecraft.nbt.CompoundTag(), o = new net.minecraft.nbt.CompoundTag(), r = new net.minecraft.nbt.CompoundTag();
        net.minecraft.nbt.CompoundTag vNow = new net.minecraft.nbt.CompoundTag(), vBefore = new net.minecraft.nbt.CompoundTag();
        vNow.putString("json", b); vNow.putString("author", "Aya"); vNow.putLong("day", 2);
        vBefore.putString("json", a); vBefore.putString("author", "you"); vBefore.putLong("day", 1);
        r.putString("name", "old one"); r.put("now", vNow); r.put("before", vBefore);
        net.minecraft.nbt.ListTag rl = new net.minecraft.nbt.ListTag(); rl.add(r);
        o.putUUID("owner", owner); o.put("routines", rl);
        net.minecraft.nbt.ListTag ol = new net.minecraft.nbt.ListTag(); ol.add(o);
        old.put("owners", ol);
        RoutineStore.Entry oe = RoutineStore.load(old, server.registryAccess()).find(owner, "old one");
        check("versions: a 0.17.2 save reads as versions 1 and 2", oe != null && oe.versions().size() == 2 && oe.before().n() == 1 && oe.before().json().equals(a)
                && oe.now().n() == 2 && oe.now().author().equals("Aya"), oe);
        // 0.17.5: 0.17.2 kept "before" even when a save changed nothing: such a repeat isn't a version of its own
        vBefore.putString("json", b);
        RoutineStore.Entry same = RoutineStore.load(old, server.registryAccess()).find(owner, "old one");
        check("versions (0.17.5): a 0.17.2 save whose two are the same reads as one version", same != null && same.versions().size() == 1
                && same.now().json().equals(b), same);
        net.minecraft.nbt.ListTag vl = new net.minecraft.nbt.ListTag();
        for (String[] v : new String[][]{{"1", a}, {"2", a}, {"3", b}}) {
            net.minecraft.nbt.CompoundTag vt = new net.minecraft.nbt.CompoundTag();
            vt.putInt("n", Integer.parseInt(v[0])); vt.putString("json", v[1]); vt.putString("author", "you"); vt.putLong("day", 1);
            vl.add(vt);
        }
        r.remove("now"); r.remove("before"); r.put("versions", vl);
        RoutineStore.Entry rep = RoutineStore.load(old, server.registryAccess()).find(owner, "old one");
        check("versions: ... nor in a 0.17.3 save (as in play: versions 1 and 2 the same): versions 1 and 3",
                rep != null && rep.versions().stream().map(RoutineStore.Version::n).toList().equals(List.of(1, 3)), rep);
        st.delete(owner, "rt hist 2");
        // the comparison: as steps; layout alone is one line
        Program laid = ProgramJson.read(a).program();
        Layout.fit(laid, 9);
        String aLaid = ProgramJson.write(laid);
        String c = """
                {"routine": "rt hist", "steps": [{"do": "go_to", "place": "rt a"}, {"do": "look_around"}, {"do": "note", "text": "x"}]}""";
        check("versions: summaries: layout only, a step added, a name", local.maidbrain.routine.Diff.summary(a, aLaid).equals("only the layout")
                && local.maidbrain.routine.Diff.summary(a, c).equals("1 step added") && local.maidbrain.routine.Diff.summary(a, a.replace("rt hist", "rt other")).equals("only its name"),
                local.maidbrain.routine.Diff.summary(a, aLaid) + " | " + local.maidbrain.routine.Diff.summary(a, c) + " | " + local.maidbrain.routine.Diff.summary(a, a.replace("rt hist", "rt other")));
        var lines = local.maidbrain.routine.Diff.lines(local.maidbrain.routine.Diff.steps(b), local.maidbrain.routine.Diff.steps(c));
        check("versions: the comparison, line by line", lines.toString().equals("[Line[kind=OUT, text=go to rt b], Line[kind=IN, text=go to rt a], Line[kind=SAME, text=look around], Line[kind=IN, text=note \"x\"]]"), lines);
        // the JSON view's colours, and where broken JSON goes wrong
        String js = "{\"do\": \"go_to\", \"hours\": 2.5, \"x\": true}";
        byte[] k = local.maidbrain.routine.JsonTokens.kinds(js);
        check("versions: JSON colours: a key, a string, a number, true, punctuation", k[1] == local.maidbrain.routine.JsonTokens.KEY && k[8] == local.maidbrain.routine.JsonTokens.STRING
                && k[js.indexOf("2.5")] == local.maidbrain.routine.JsonTokens.NUMBER && k[js.indexOf("true")] == local.maidbrain.routine.JsonTokens.LITERAL
                && k[0] == local.maidbrain.routine.JsonTokens.PUNCT && k[js.indexOf(':')] == local.maidbrain.routine.JsonTokens.PUNCT, java.util.Arrays.toString(k));
        String broken = "{\"steps\": [\n  {\"do\": \"go_to\"\n   \"place\": \"x\"}]}";
        int[] at = local.maidbrain.routine.JsonTokens.error(broken);
        check("versions: broken JSON: where it goes wrong (the missing comma's line)", at != null && broken.substring(at[0], at[1]).contains("\"")
                && broken.lastIndexOf('\n', at[0]) == broken.indexOf("\n   \"place"), at == null ? null : at[0] + ".." + at[1] + " " + broken.substring(at[0], at[1]));
        check("versions: ... and none for JSON that reads", local.maidbrain.routine.JsonTokens.error(a) == null, "");
        String why = local.maidbrain.routine.ProgramJson.read("{\"routine\": \"x\", \"steps\": [\n  {\"do\": \"note\", \"text\": \"a\"}\n  {\"do\": \"note\", \"text\": \"b\"}]}")
                .problems().getFirst().message();
        String why2 = local.maidbrain.routine.ProgramJson.read("{\"routine\": \"x\", \"steps\": [],}").problems().getFirst().message();
        check("versions: Gson's message put plainly (a comma missing; one too many)", why.startsWith("not valid JSON at line 3, column ")
                && why.contains("a comma or ] missing just before?") && why.contains("Unterminated array") && why2.contains("a comma too many"), why + " | " + why2);
        jsonChecks();
    }

    /** 0.17.4: keys the reader doesn't know or finds twice, with "did you mean", and where each is in the text. */
    static void jsonChecks() {
        var JT = new Object() {
            String at(String text, int[] m) {
                return m == null ? "-" : text.substring(m[0], m[1]);
            }
        };
        String twice = """
                {"routine": "rt twice", "steps": [
                  {"do": "stay", "hours": 1, "hours": 2}]}""";
        var r = local.maidbrain.routine.ProgramJson.read(twice);
        check("json (0.17.4): a key twice is an error where it is (Gson kept the last without a word)", r.problems().size() == 1 && r.problems().getFirst().error()
                && r.problems().getFirst().path().equals("steps 1 › hours") && r.problems().getFirst().message().contains("is here twice"), r.problems());
        List<int[]> m = local.maidbrain.routine.JsonTokens.marks(twice, r.problems());
        check("json: ... marked at the second one", m.size() == 1 && m.getFirst()[0] == twice.lastIndexOf("\"hours\"") && JT.at(twice, m.getFirst()).equals("\"hours\""),
                m.isEmpty() ? "-" : m.getFirst()[0] + " " + JT.at(twice, m.getFirst()));
        RoutineTools.Saved bad = RoutineTools.save(aya, "rt twice", twice, RoutineStore.YOU);
        check("json: ... and her draft with it is refused", !bad.saved() && bad.text().contains("is here twice"), bad.text());
        String typos = """
                {"rotuine": "rt typos", "steps": [
                  {"do": "go_to", "palce": "rt a"},
                  {"do": "if", "when": {"in_bgg": "Wheat"}, "then": [{"do": "look_around"}]},
                  {"do": "go_too", "place": "rt b"},
                  {"do": "take", "items": {"item": "Wheat", "cuont": 2}, "place": "rt shed"}]}""";
        r = local.maidbrain.routine.ProgramJson.read(typos);
        List<String> lines = r.problems().stream().map(local.maidbrain.routine.Problem::line).toList();
        check("json: unknown parts say what they're close to (a routine's, a step's, an item's)", lines.contains("rotuine: unknown part \"rotuine\": did you mean routine? (a routine has routine, steps, notes, takes, and from the editor start_at and connectors)")
                && lines.stream().anyMatch(l -> l.startsWith("steps 1 › palce: unknown part \"palce\" for go_to: did you mean place? (it takes place"))
                && lines.stream().anyMatch(l -> l.startsWith("steps 4 › items › cuont: unknown part \"cuont\" of an item: did you mean count?")), lines);
        m = local.maidbrain.routine.JsonTokens.marks(typos, r.problems());
        List<String> marked = m.stream().map(x -> JT.at(typos, x)).toList();
        check("json: each marked in the text: the key, the unknown sensor's name, the unknown step's name", marked.size() == r.problems().size()
                && marked.containsAll(List.of("\"rotuine\"", "\"palce\"", "\"in_bgg\"", "\"go_too\"", "\"cuont\"")), lines + " -> " + marked);
        var spots = local.maidbrain.routine.JsonTokens.locate(typos);
        var go = spots.get("steps 3 › place");
        check("json: a value found by its path", go != null && typos.substring(go.valueFrom(), go.valueTo()).equals("\"rt b\"")
                && typos.substring(go.keyFrom(), go.keyTo()).equals("\"place\""), go);
        List<int[]> missing = local.maidbrain.routine.JsonTokens.marks(typos, List.of(local.maidbrain.routine.Problem.error("steps 1 › place", "go_to needs its place", null)));
        check("json: a part that's missing marks its step (the first line)", missing.size() == 1 && JT.at(typos, missing.getFirst()).equals("{\"do\": \"go_to\", \"palce\": \"rt a\"}"),
                missing.isEmpty() ? "-" : JT.at(typos, missing.getFirst()));
    }

    static ErrandSelfTest.Script scriptU() {
        ErrandSelfTest.Script u = new ErrandSelfTest.Script();
        u.then("routines: the store and her tools", 5, () -> {
            setUp();
            RoutineTools.Saved bad = RoutineTools.save(aya, "rt harvest", """
                    {"steps": [{"do": "go_to", "place": "rt a"}, {"do": "look_in", "place": "rt shedd"}]}""", RoutineStore.YOU);
            check("routines: an unknown place is an error, with where and what's there", !bad.saved()
                    && bad.problems().stream().anyMatch(p -> p.error() && p.path().equals("steps 2 › place") && p.message().contains("rt shed")), bad.text());
            check("routines: nothing saved with errors", RoutineStore.get(server).find(owner, "rt harvest") == null, "");
            save("rt harvest", """
                    {"steps": [{"do": "go_to", "place": "rt a"}, {"do": "look_in", "place": "rt shed"}]}""");
            String list = RoutineTools.list(aya);
            check("routines: routine_list names it, with its pieces and her grid", list.contains("rt harvest") && list.contains("pieces") && list.contains("9 × 9"), list);
            String read = RoutineTools.read(aya, "rt harvest");
            check("routines: routine_read gives its JSON", read.contains("\"do\": \"look_in\"") && !read.contains("\"at\""), read);
            mark = now();
            String drafted = RoutineTools.draft(aya, "rt harvest", """
                    {"steps": [{"do": "go_to", "place": "rt b"}, {"do": "look_in", "place": "rt shed"}]}""");
            RoutineStore.Entry e = RoutineStore.get(server).find(owner, "rt harvest");
            check("routines: she may change her master's routine; the old version is kept", drafted.startsWith("Saved") && e != null && e.before() != null
                    && e.before().json().contains("rt a") && e.now().author().equals("Aya"), drafted);
            check("routines: and her master is told", !since("routine_changed").isEmpty(), since("routine_changed"));
            // 0.17.2: her change of values only keeps her master's layout; a change of steps is laid out afresh
            RoutineStore st = RoutineStore.get(server);
            Program lp = ProgramJson.read(st.find(owner, "rt harvest").now().json()).program();
            boolean fitted = lp != null && Layout.fit(lp, 9);
            st.put(owner, "rt harvest", ProgramJson.write(lp), RoutineStore.YOU, 0);
            RoutineTools.draft(aya, "rt harvest", """
                    {"steps": [{"do": "go_to", "place": "rt a"}, {"do": "look_in", "place": "rt shed"}]}""");
            Program np = ProgramJson.read(st.find(owner, "rt harvest").now().json()).program();
            check("routines: her change of a value keeps the layout", fitted && np != null && np.laidOut()
                    && java.util.Arrays.equals(np.steps.get(0).at, lp.steps.get(0).at) && java.util.Arrays.equals(np.steps.get(1).at, lp.steps.get(1).at)
                    && np.steps.get(0).params.get("place") instanceof Program.Const c && "rt a".equals(c.value), st.find(owner, "rt harvest").now().json());
            RoutineTools.draft(aya, "rt harvest", """
                    {"steps": [{"do": "go_to", "place": "rt a"}, {"do": "look_around"}, {"do": "look_in", "place": "rt shed"}]}""");
            Program np2 = ProgramJson.read(st.find(owner, "rt harvest").now().json()).program();
            check("routines: ... and a change of steps is laid out afresh", np2 != null && !np2.laidOut(), st.find(owner, "rt harvest").now().json());
            String tooBig = RoutineTools.run(aya, "rt nothing", "once");
            check("routines: routine_run with a name that isn't there", tooBig.startsWith("No routine"), tooBig);
        }, () -> true, () -> {});

        u.then("routines (0.17.3): versions, the History screen's comparison, the JSON view's colours", 5, RoutineSelfTest::versions, () -> true, () -> {});
        u.then("routines (0.17.8): item pieces: counts as values, lists, older routines, the checks", 5, RoutineSelfTest::itemPieces, () -> true, () -> {});

        u.then("routines: a run once", 3000, () -> {
            begin();
            save("rt once", """
                    {"steps": [
                      {"do": "go_to", "place": "rt a"},
                      {"do": "look_around"},
                      {"do": "take", "items": {"item": "Stick", "count": 3}, "place": "rt shed"},
                      {"do": "if", "when": {">=": [{"in_bag": "Stick"}, 3]},
                       "then": [{"do": "report", "text": "got sticks", "value": {"in_bag": "Stick"}}],
                       "else": [{"do": "note", "text": "no sticks"}]},
                      {"do": "note", "text": "rt noted"},
                      {"do": "stay", "hours": 0.02},
                      {"do": "store", "items": "taken", "place": "rt shed"},
                      {"do": "go_to", "place": "rt b"}]}""");
            String r = RoutineTools.run(aya, "rt once", "once");
            check("routines: routine_run once starts it", r.startsWith("You've started"), r);
        }, () -> Errands.get(aya) == null && !since("errand_done").isEmpty(), () -> {
            check("routines: the run ends with one report", since("errand_done").size() == 1 && since("errand_done").getFirst().contains("rt once"), since("errand_done"));
            check("routines (0.17.6): ... which says what the run moved and what she has now", since("errand_done").size() == 1
                    && since("errand_done").getFirst().endsWith("\"rt once\": took 3 Stick, stored 3 Stick; in my bag now: 0 Stick."), since("errand_done"));
            check("routines: the If took the then branch and the Report piece reported its value", since("routine_report").stream().anyMatch(t -> t.contains("got sticks") && t.contains("3")),
                    since("routine_report"));
            check("routines: the Note piece wrote in her journal", !journal("rt noted").isEmpty() && journal("no sticks").isEmpty(), journal("rt"));
            check("routines: she ended at the last place", aya.blockPosition().distSqr(pb) < 16, aya.blockPosition());
            int bread = ((net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(shed.offset(1, 0, 1))).getItem(0).getCount();
            check("routines: Store \"taken\" put back what she took", bread == 5 && ErrandSelfTest.count(aya, "minecraft:stick") == 0, bread);
        });

        // 0.17.8: a count from a value (the user's design: how many is a number piece on the item's count side)
        u.then("routines (0.17.8): a count worked out when the step runs; below 1 the step is skipped", 3000, () -> {
            begin();
            save("rt counts", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": {"-": [{"in_bag": "Stick"}, {"in_bag": "Stick"}]}}, "place": "rt shed"},
                      {"do": "take", "items": {"item": "Stick", "count": {"+": [1, 1]}}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt shed"}]}""");
            String r = RoutineTools.run(aya, "rt counts", "once");
            check("routines (0.17.8): ... it starts", r.startsWith("You've started"), r);
        }, () -> Errands.get(aya) == null && !since("errand_done").isEmpty(), () -> {
            var skipped = trace("take (in_bag(\"Stick\") - in_bag(\"Stick\")) Stick from rt shed");
            check("routines (0.17.8): ... a count of 0: nothing to take, her trace says so, and the run goes on",
                    skipped.stream().anyMatch(t -> t.endsWith(": its count works out to 0: nothing to take")), skipped);
            check("routines (0.17.8): ... 1 + 1: she took 2 and put them back", since("errand_done").size() == 1
                    && since("errand_done").getFirst().contains("took 2 Stick, stored 2 Stick"), since("errand_done"));
            int sticks = ((net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(shed.offset(1, 0, 1))).getItem(0).getCount();
            check("routines (0.17.8): ... the chest as it was", sticks == 5 && ErrandSelfTest.count(aya, "minecraft:stick") == 0, sticks);
        });

        // 0.17.6, from the in-game test: Wait until raining, with the weather set by Create: Atmospherics' own command
        u.then("routines (0.17.6): (where she is before the rain and lag checks, to put her back after)", 5, () -> lagFrom = aya.position(), () -> true, () -> {});
        if (net.neoforged.fml.ModList.get().isLoaded(local.maidbrain.senses.Weather.ATMOSPHERICS)) {
            u.then("routines (0.17.6): Wait until raining, then Atmospherics' command makes it rain", 400, () -> {
                begin();
                atmospherics("atmospherics weather clear");
                save("rt rain", """
                        {"steps": [{"do": "wait_until", "when": {"raining": []}, "hours": 0.3}]}""");
                Runner.runOnce(aya, "rt rain", RoutineStore.get(server).find(owner, "rt rain").now().json());
                rainStarted = now();
                rainForced = 0;
            }, () -> {
                if (rainForced == 0 && now() - rainStarted >= 60) {
                    atmospherics("atmospherics weather light_rain");
                    rainForced = now();
                    var here = local.maidbrain.senses.Weather.here(aya);
                    var sample = com.enzonic.aeronauticswinds.WindsSim.forLevel(level).sample(level, aya.getX(), aya.getEyeY(), aya.getZ());
                    rainSeen = "Atmospherics' sample " + sample.weather() + " | hers: " + local.maidbrain.senses.Weather.describe(here) + " (" + here.fall()
                            + ", sky " + here.sky() + ", wet " + here.wet() + ") | raining() " + local.maidbrain.routines.GameWorld.env(aya).raining();
                    SelfTest.LOG.info("[SELFTEST] (rain: {})", rainSeen);
                }
                return Errands.get(aya) == null && !since("errand_done").isEmpty();
            }, () -> {
                long after = rainForced == 0 ? -1 : now() - rainForced;
                var lines = trace("wait until raining");
                check("routines (0.17.6): ... she sees the rain, and the wait ends at its next check (within a second of it), not when its time is up",
                        rainForced > 0 && after >= 0 && after <= 25 && lines.stream().anyMatch(t -> t.endsWith(": done")), after + " ticks after; " + rainSeen + "; " + lines);
            });
            u.then("routines (0.17.6): Wait until raining while it rains already: no wait, and her trace says so", 200, () -> {
                begin();
                rainStarted = now();
                Runner.runOnce(aya, "rt rain", RoutineStore.get(server).find(owner, "rt rain").now().json());
            }, () -> Errands.get(aya) == null && !since("errand_done").isEmpty(), () -> {
                var lines = trace("wait until raining");
                check("routines (0.17.6): ... the run ends at once, the trace saying \"already true: no wait\"", now() - rainStarted < 40
                        && lines.stream().anyMatch(t -> t.endsWith(": already true: no wait")), (now() - rainStarted) + " ticks; " + lines);
                atmospherics("atmospherics weather clear");
                com.enzonic.aeronauticswinds.WindsSim.forLevel(level).weather.clearAllOverrides();
                local.maidbrain.senses.Weather.forget();
            });
        }

        // 0.17.6: the No lag routine's cost on the server's tick, with 20 hostile mobs about (measured; the check is loose)
        u.then("routines (0.17.6): the No lag routine, measured", 700, () -> {
            begin();
            lagMobs.clear();
            for (int k = 0; k < 20; k++) {
                var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                double a = k * Math.PI / 10;
                z.moveTo(aya.getX() + 12 * Math.cos(a), aya.getY(), aya.getZ() + 12 * Math.sin(a), 0, 0);
                z.setNoAi(true);
                z.setInvulnerable(true);
                level.addFreshEntity(z);
                lagMobs.add(z);
            }
            lagPhase = 0;
            rainStarted = now();
        }, () -> {
            long t = now() - rainStarted;
            if (lagPhase == 0 && t >= 150) { // 100 ticks of the server's own record without the routine (after 50 to settle)
                lagBefore = server.getAverageTickTimeNanos();
                save("rt no lag", """
                        {"steps": [{"do": "while",
                          "when": {"and": [{"<": [{"time": []}, 24]}, {"<": [{"hostiles_in_sight": []}, 50]}, {">=": [{"in_bag": "Wheat Seeds"}, 0]}]}, "max": 60,
                          "steps": [{"do": "look_around"}, {"do": "wait_until", "when": {"raining": []}, "hours": 0.05}]}]}""");
                Runner.runOnce(aya, "rt no lag", RoutineStore.get(server).find(owner, "rt no lag").now().json());
                lagPhase = 1;
                rainStarted = now();
            } else if (lagPhase == 1 && t >= 400) { // 400 ticks into it: the last 100
                lagDuring = server.getAverageTickTimeNanos();
                lagPhase = 2;
                return true;
            }
            return false;
        }, () -> {
            String r = String.format("%.3f ms a tick without it, %.3f ms with it (20 mobs about; the server's own average of the last 100 ticks)", lagBefore / 1e6, lagDuring / 1e6);
            SelfTest.LOG.info("[SELFTEST] CALIBRATE no lag: {}", r);
            check("routines (0.17.6): ... it adds under 1 ms to the server's tick (dev server)", lagPhase == 2 && lagDuring - lagBefore < 1_000_000L, r + "; " + trace("look around").size() + " look-arounds");
            Errands.cancel(aya, true);
            for (var z : lagMobs) z.discard();
            lagMobs.clear();
            aya.getNavigation().stop();
            aya.moveTo(lagFrom.x, lagFrom.y, lagFrom.z, aya.getYRot(), 0); // the tests after these count on where she was
        });

        u.then("routines: a run that ends on its own report isn't told twice", 600, () -> {
            begin();
            quietOwners = local.maidbrain.report.ReportTriggers.owners;
            quietStarter = local.maidbrain.report.ReportWording.start;
            quietStarted.clear();
            local.maidbrain.report.ReportTriggers.owners = (sv, id) -> id.equals(owner) ? SelfTest.p : null;
            local.maidbrain.report.ReportWording.start = r -> quietStarted.add(r);
            local.maidbrain.report.ReportTriggers.resetCooldowns();
            save("rt quiet", """
                    {"steps": [{"do": "look_around"}, {"do": "report", "text": "quiet one"}]}""");
            Runner.runOnce(aya, "rt quiet", RoutineStore.get(server).find(owner, "rt quiet").now().json());
        }, () -> Errands.get(aya) == null && !since("errand_done").isEmpty(), () -> {
            try {
                List<String> asked = quietStarted.stream().map(r -> r.entry().kind()).toList();
                check("routines: ... her own report is worded, the end isn't (" + asked + ")", asked.contains("routine_report") && !asked.contains("errand_done"), asked);
                check("routines: ... the end is still in the report list and her journal", !since("errand_done").isEmpty() && !journal("Ran the routine \"rt quiet\"").isEmpty(), journal("rt quiet"));
            } finally {
                local.maidbrain.report.ReportTriggers.owners = quietOwners;
                local.maidbrain.report.ReportWording.start = quietStarter;
                local.maidbrain.report.ReportTriggers.expirePending(server, Integer.MAX_VALUE);
            }
        });

        u.then("routines: a failed step stops the run", 600, () -> {
            begin();
            save("rt fails", """
                    {"steps": [{"do": "go_to", "place": "rt nether"}, {"do": "look_around"}]}""");
            Runner.runOnce(aya, "rt fails", RoutineStore.get(server).find(owner, "rt fails").now().json());
        }, () -> Errands.get(aya) == null && !since("errand_failed").isEmpty(), () -> {
            String f = since("errand_failed").getFirst();
            check("routines: ... with the step and its reason in the report", f.contains("go to rt nether") && f.contains("another dimension"), f);
        });

        u.then("routines: a last_step_worked check carries on", 600, () -> {
            begin();
            save("rt carries on", """
                    {"steps": [{"do": "go_to", "place": "rt nether"},
                      {"do": "if", "when": {"not": {"last_step_worked": []}}, "then": [{"do": "report", "text": "fallback"}]},
                      {"do": "look_around"}]}""");
            Runner.runOnce(aya, "rt carries on", RoutineStore.get(server).find(owner, "rt carries on").now().json());
        }, () -> Errands.get(aya) == null && !since("errand_done").isEmpty(), () -> {
            check("routines: ... to its If and to the end", since("routine_report").stream().anyMatch(t -> t.contains("fallback")) && since("errand_failed").isEmpty(),
                    since("routine_report"));
        });

        u.then("routines: as her task it starts again after the pause", 1500, () -> {
            begin();
            save("rt loop", """
                    {"steps": [{"do": "note", "text": "loop note"}, {"do": "stay", "hours": 0.05}]}""");
            String r = RoutineTools.run(aya, "rt loop", "as my task");
            check("routines: routine_run as my task makes Routine her task", Runner.onTask(aya) && Runner.taskRoutine(aya).equals("rt loop"), r);
        }, () -> journal("loop note").size() >= 2, () -> {
            check("routines: two runs, quietly (no report)", since("errand_done").isEmpty() && since("routine_report").isEmpty(), since("errand_done"));
        });

        u.then("routines: an errand pauses her task", 800, () -> {
            begin();
            save("rt long", """
                    {"steps": [{"do": "stay", "hours": 0.4}, {"do": "note", "text": "after the long stay"}]}""");
            Runner.setTaskRoutine(aya, "rt long");
        }, () -> {
            Errand e = Errands.get(aya);
            return Runner.isTask(e) && e.step() != null && e.step().type() == Errand.Type.WAIT && now() - e.stepStarted > 60;
        }, () -> {
            stayAt = Errands.get(aya).step().pos();
            // The errand ends within 2.5 blocks of where it goes (Errands.ARRIVE) and she walks back only from more than 3
            // (Runner.WALK_BACK): send her to whichever of the test's spots (rt a, rt b, the start) is farthest, at least
            // 6.5 blocks off (2026-11-24: the Stay began 6 from rt a, she arrived 3 from where it began and rightly
            // didn't walk back). A GO_TO needs no marked place.
            BlockPos far = at;
            String farName = "the start";
            if (stayAt != null && stayAt.distSqr(pa) > stayAt.distSqr(far)) { far = pa; farName = "rt a"; }
            if (stayAt != null && stayAt.distSqr(pb) > stayAt.distSqr(far)) { far = pb; farName = "rt b"; }
            check("routines: (the Stay began more than 6.5 blocks from " + farName + ": " + stayAt + ")", stayAt != null && stayAt.distSqr(far) > 42.25, stayAt);
            Errand go = new Errand(WorldTools.GO, farName, List.of(new Errand.Step(Errand.Type.GO_TO, "minecraft:overworld", far, farName, "", 0, 0)), now(), false);
            Errands.Taken t = Errands.submit(aya, go);
            check("routines: the errand starts at once (her task gives way)", t.how() == Errands.How.STARTED, t);
            String d = Runner.describe(aya);
            mark = now();
            check("routines: her run waits to pick up the Stay (0.17.3: plainly not done)", d != null && d.contains("paused at line 1 of 2 (stay")
                    && d.contains("not done yet"), d);
        });

        u.then("routines: ... and she picks up the Stay with the time it had left", 800, () -> {}, () -> {
            Errand e = Errands.get(aya);
            if (Runner.isTask(e) && e.step() != null && e.step().type() == Errand.Type.GO_TO && Runner.BACK.equals(e.step().label())) walkedBack = true;
            return !journal("after the long stay").isEmpty();
        }, () -> {
            long took = now() - mark;
            check("routines: the Stay went on, not from the start (" + took + " ticks after the errand began; 400 in all)", took < 420 + 300, took);
            // 0.17.2, option B: she walked back to where the Stay began and finished it there
            check("routines: ... after walking back to where it began", walkedBack, walkedBack);
            check("routines: ... and stayed there (" + aya.blockPosition() + ", began at " + stayAt + ")", aya.blockPosition().distSqr(stayAt) <= 9, aya.blockPosition());
        });

        u.then("routines (0.17.3): her own cancel_errand pauses her task", 800, () -> {
            begin();
            save("rt cancel", """
                    {"steps": [{"do": "stay", "hours": 0.4}, {"do": "note", "text": "after the cancelled stay"}]}""");
            RoutineTools.run(aya, "rt cancel", "as my task");
        }, () -> {
            Errand e = Errands.get(aya);
            return Runner.isTask(e) && e.step() != null && e.step().type() == Errand.Type.WAIT && now() - e.stepStarted > 60;
        }, () -> {
            String said = WorldTools.cancel(aya, "all");
            mark = now();
            check("routines: ... she's told it's paused, not stopped, and how to stop it for good", said.contains("paused, not stopped")
                    && said.contains("which = \"routine\""), said);
            check("routines: ... her task is still Routine, the run waiting", Errands.get(aya) == null && Runner.onTask(aya), Errands.get(aya));
            String d = Runner.describe(aya), note = Runner.pausedNote(aya);
            check("routines: ... her context: paused at the Stay, not done yet, with the time left", d != null && d.contains("paused at line 1 of 2 (stay")
                    && d.contains("not done yet") && d.contains("min left"), d);
            check("routines: ... and the note for a shift's end says the same", note != null && note.startsWith("rt cancel, at line 1 of 2 (stay") && note.contains("left"), note);
        });

        u.then("routines: ... it waits a moment for the errand she calls next", 400, () -> {}, () -> now() - mark > 200, () -> {
            check("routines: ... nothing restarted it within " + (now() - mark) + " ticks", Errands.get(aya) == null && journal("after the cancelled stay").isEmpty(), Errands.get(aya));
            // 0.17.4: her shift ends while it's paused: the report says where it paused, not "done with Routine for now"
            // (her day shift for this one tick: 11000 is work, 12500 isn't; the time put back before the tick ends)
            var schedule = aya.getSchedule();
            long dayTime = level.getDayTime();
            aya.setSchedule(com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule.DAY);
            level.setDayTime(11000);
            local.maidbrain.report.ReportTriggers.scanShifts(server);
            level.setDayTime(12500);
            local.maidbrain.report.ReportTriggers.scanShifts(server);
            level.setDayTime(dayTime);
            aya.setSchedule(schedule);
            local.maidbrain.report.ReportTriggers.scanShifts(server);
            List<String> over = since("shift_over");
            check("routines: ... her shift ends meanwhile: the report says where her routine paused, not done yet", over.size() == 1
                    && over.getFirst().contains("her routine paused partway, not done yet: rt cancel, at line 1 of 2 (stay")
                    && !over.getFirst().contains("done with"), over);
        });

        u.then("routines: ... then picks up the Stay where it was, not past it", 1400, () -> {}, () -> !journal("after the cancelled stay").isEmpty(), () -> {
            long took = now() - mark;
            // the hold (600) and the Stay's time left (about 340 of 400): with 0.17.2 the Stay was skipped (a few ticks)
            check("routines: ... the Stay went on after the hold (" + took + " ticks after she paused it)", took > Runner.HOLD + 200 && took < Runner.HOLD + 400 + 300, took);
        });

        u.then("routines: a renamed routine is still her task", 900, () -> {
            begin();
            save("rt ren a", """
                    {"steps": [{"do": "note", "text": "renamed ran"}, {"do": "stay", "hours": 0.05}]}""");
            RoutineStore st = RoutineStore.get(server);
            String r = RoutineTools.run(aya, "rt ren a", "as my task");
            // renamed twice before her next start, as the editor does it
            boolean ok = st.rename(owner, "rt ren a", "rt ren b") && st.rename(owner, "rt ren b", "rt ren c");
            check("routines: renamed twice (" + r + ")", ok && st.find(owner, "rt ren a") == null, r);
            RoutineStore.Entry cur = st.current(owner, "rt ren a");
            check("routines: the store knows what the old name is called now", cur != null && cur.name().equals("rt ren c"), cur);
            RoutineStore back = RoutineStore.load(st.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess()), server.registryAccess());
            RoutineStore.Entry cur2 = back.current(owner, "rt ren b");
            check("routines: ... also after saving and loading", cur2 != null && cur2.name().equals("rt ren c"), cur2);
            String list = RoutineTools.list(aya);
            check("routines: routine_list marks the renamed one as her task", list.contains("rt ren c") && list.contains("your task"), list);
        }, () -> !journal("renamed ran").isEmpty(), () -> {
            check("routines: she ran it under its new name", Runner.taskRoutine(aya).equals("rt ren c"), Runner.taskRoutine(aya));
            RoutineStore st = RoutineStore.get(server);
            save("rt ren a", """
                    {"steps": [{"do": "note", "text": "a new one"}]}""");
            RoutineStore.Entry cur = st.current(owner, "rt ren a");
            check("routines: a new routine under the old name takes the name back", cur != null && cur.now().json().contains("a new one"), cur);
        });

        u.then("routines: a failure as her task: back to Idle, with a report", 600, () -> {
            begin();
            save("rt bad", """
                    {"steps": [{"do": "go_to", "place": "rt nether"}]}""");
            Runner.setTaskRoutine(aya, "rt bad");
        }, () -> !since("routine_stopped").isEmpty(), () -> {
            check("routines: ... her task is Idle again", aya.getTask() == TaskManager.getIdleTask(), aya.getTask().getUid());
            check("routines: ... and the report names the routine and the step", since("routine_stopped").getFirst().contains("rt bad")
                    && since("routine_stopped").getFirst().contains("go to rt nether"), since("routine_stopped"));
        });

        u.then("routines: Work as switches her task", 400, () -> {
            begin();
            farmFallbacks = local.maidbrain.path.PathTrace.fallbacks(FARM_FALLBACK);
            Runner.setTaskRoutine(aya, "");
            aya.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            // 0.24.2: a household place where she works, for the outcome log's Work as line (removed after)
            local.maidbrain.world.Places.get(server).mark(owner, new local.maidbrain.world.Places.Place("rt field", "minecraft:overworld", at, "", "test", 1));
            save("rt work", """
                    {"steps": [{"do": "work_as", "task": "farm", "hours": 0.6}]}""");
            Runner.runOnce(aya, "rt work", RoutineStore.get(server).find(owner, "rt work").now().json());
            BlockPos home = spot(30, 0);
            bea = ErrandSelfTest.aiMaid(home, "Bea");
            bea.getSchedulePos().load(SelfTest.schedulePos(home, "minecraft:overworld", true), bea);
            bea.setHomeModeEnable(true);
            bea.getSchedulePos().restrictTo(bea);
            bea.setTask(TaskManager.findTask(ResourceLocation.parse("touhou_little_maid:farm")).orElseThrow());
        }, () -> aya.getTask().getUid().equals(ResourceLocation.parse("touhou_little_maid:farm")), () -> {
            WorkAs.TICKING.set(aya);
            try {
                WorkAs.Area area = WorkAs.area(aya);
                check("routines: ... with a work area round where she stood, seen by TLM's home-area methods while her brain ticks",
                        area != null && aya.isWithinRestriction(cropIn) && !aya.isWithinRestriction(cropOut) && aya.isHomeModeEnable(), area);
            } finally {
                WorkAs.TICKING.remove();
            }
            check("routines: ... and not outside her brain's tick (her home mode as it is)", !aya.isHomeModeEnable() && WorkAs.realHomeMode(aya) == aya.isHomeModeEnable(), aya.isHomeModeEnable());
            // 0.25.3: a walk of TLM's Farm task to the Farmland under a crop is her pathfinder's, to where she stands on it
            BlockPos land = patch.getFirst().below();
            var nav = aya.getNavigation();
            var p = nav.createPath(land, 0);
            check("path (0.25.3): in Work as, a walk of TLM's task to a Farmland block is planned by her pathfinder (TLM's tasks' scope), to the block itself (where she stands on it), reached",
                    nav instanceof local.maidbrain.path.MaidBrainNavigation mb && mb.scope() == local.maidbrain.path.MaidBrainNavigation.Scope.TASKS
                            && p instanceof local.maidbrain.path.BrainPath && p.canReach() && p.getTarget().equals(land),
                    (p == null ? "no path" : p.getClass().getSimpleName() + " to " + p.getTarget() + ", reach " + p.canReach()) + "; " + local.maidbrain.path.PathTrace.stats());
        });

        u.then("routines: ... and back after it", 900, () -> {}, () -> Errands.get(aya) == null, () -> {
            check("routines: her task is put back after Work as", aya.getTask() == TaskManager.getIdleTask(), aya.getTask().getUid());
            long harvested = patch.stream().filter(c -> !level.getBlockState(c).is(Blocks.WHEAT) || ((CropBlock) Blocks.WHEAT).getAge(level.getBlockState(c)) < 7).count();
            long control = RoutineSelfTest.control.stream().filter(c -> !level.getBlockState(c).is(Blocks.WHEAT) || ((CropBlock) Blocks.WHEAT).getAge(level.getBlockState(c)) < 7).count();
            check("routines: ripe crops inside her work area were harvested (" + harvested + " of 9)", harvested > 0, harvested);
            // 0.17.0: her walks in a Work as step are TLM's task walks (the pathfinder's "tasks" scope); as her errand's they
            // stopped a block short of the farmland and she harvested none (0 of 9 in three runs, while Bea had all nine)
            check("routines: ... as many as TLM's farmer with Farm as her own task (control: " + control + " of 9)", harvested >= Math.min(control, 6),
                    harvested + " / " + control);
            check("routines: ... the one outside left", level.getBlockState(cropOut).is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(level.getBlockState(cropOut)) == 7,
                    level.getBlockState(cropOut));
            check("path (0.25.3): ... and none of the Farm task's walks (hers or Bea's) went to TLM's pathfinder for want of a way (0.25.2: some did)",
                    local.maidbrain.path.PathTrace.fallbacks(FARM_FALLBACK) == farmFallbacks, local.maidbrain.path.PathTrace.stats());
            local.maidbrain.outcomes.OutcomeFiles.flush();
            com.google.gson.JsonObject work = null;
            for (var o : local.maidbrain.outcomes.OutcomeFiles.read(server, aya.getUUID()))
                if (o.has("op") && o.get("op").getAsString().equals("work_as")) work = o;
            check("outcome log (0.24.2): the Work as line names the household place she worked at", work != null && work.has("place")
                    && work.get("place").getAsString().equals("rt field"), work);
            // 0.25.2 (Planner's want): the crops by growth stage at the start and the end, per crop; wheat from age 0 to 7
            var cs = work == null || !work.has("crops") ? null : work.getAsJsonObject("crops");
            var ce = work == null || !work.has("crops_end") ? null : work.getAsJsonObject("crops_end");
            check("outcome log (0.25.2): the Work as line counts her field's wheat by its age, 0 to 7, at the start and the end, as many as in total; the ripe ones at age 7",
                    stagesFit(cs) && stagesFit(ce) && cs.getAsJsonObject("stages").getAsJsonArray("minecraft:wheat").get(7).getAsInt() == cs.get("ripe").getAsInt()
                            && ce.getAsJsonObject("stages").getAsJsonArray("minecraft:wheat").get(7).getAsInt() == ce.get("ripe").getAsInt(), cs + " | " + ce);
            local.maidbrain.world.Places.get(server).remove(owner, "rt field");
            check("routines: the Routine task is in TLM's list", TaskManager.findTask(RoutineTask.UID).isPresent(), "");
        });

        u.then("routines (0.17.3): cancel_errand \"routine\" stops her task for good, also in a Work as step", 600, () -> {
            begin();
            save("rt stopwork", """
                    {"steps": [{"do": "work_as", "task": "farm", "hours": 0.6}]}""");
            RoutineTools.run(aya, "rt stopwork", "as my task");
        }, () -> aya.getTask().getUid().equals(ResourceLocation.parse("touhou_little_maid:farm")), () -> {
            String said = WorldTools.cancel(aya, "routine");
            mark = now();
            check("routines: ... she's told it's stopped for good", said.contains("for good") && said.contains("rt stopwork"), said);
        });

        u.then("routines: ... and her task stays Idle (a Work as step's task isn't put back as Routine)", 100, () -> {}, () -> now() - mark > 40, () -> {
            check("routines: ... Idle, no errand, no routine task", aya.getTask() == TaskManager.getIdleTask() && Errands.get(aya) == null && !Runner.onTask(aya),
                    aya.getTask().getUid());
            String again = WorldTools.cancel(aya, "routine");
            check("routines: ... a second time: there's none to stop", again.startsWith("You aren't running a routine"), again);
        });

        takeSteps(u);
        storeSteps(u);
        exactNames(u);
        placeSteps(u);
        RoutinePhase3SelfTest.steps(u); // 0.26.0: routines phase 3, its first part
        RoutineCallsSelfTest.steps(u); // 0.26.3: calls, takes, arg, Return
        RoutineEditorSelfTest.steps(u); // 0.26.4: the editor's parts, sharing between worlds
        BeginSelfTest.steps(u); // 0.26.6: the begin line, until looks around, cuts, the lead walk
        CoverageSelfTest.steps(u); // 0.26.7: looking around in the background, the farm-search nudge, double chests, crop bounds, master
        FollowSelfTest.steps(u); // 0.26.8: her routine task waits while she follows, set back on her way, the shift line
        return u;
    }

    // ---- 0.21.3: an item's exact name is that item only ("Wheat" is not her Wheat Seeds) --------------------------------

    static void wheatStart(int seedsInShed, int herSeeds, int herWheat) {
        BlockPos sc = shed.offset(1, 0, 1);
        fill(sc, Items.STICK, 0);
        if (seedsInShed > 0) chest(sc).setItem(0, new ItemStack(Items.WHEAT_SEEDS, seedsInShed));
        fill(farA, Items.STICK, 0);
        fill(farB, Items.STICK, 0);
        noTestItems(aya);
        var inv = aya.getMaidInv();
        for (int i = 0; i < inv.getSlots(); i++) if (inv.getStackInSlot(i).is(Items.WHEAT) || inv.getStackInSlot(i).is(Items.WHEAT_SEEDS)) inv.setStackInSlot(i, ItemStack.EMPTY);
        if (herSeeds > 0) inv.setStackInSlot(1, new ItemStack(Items.WHEAT_SEEDS, herSeeds));
        if (herWheat > 0) inv.setStackInSlot(2, new ItemStack(Items.WHEAT, herWheat));
    }

    static int countIn(BlockPos p, net.minecraft.world.item.Item item) {
        var c = chest(p);
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }

    static void exactNames(ErrandSelfTest.Script u) {
        u.then("routines (0.21.3): an item's exact name is that item only", 5, () -> {
            wheatStart(8, 10, 0);
            var h = net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK;
            var handler = level.getCapability(h, shed.offset(1, 0, 1), null);
            if (handler != null) local.maidbrain.world.ContainerMemory.record(aya, level.dimension().location().toString(), shed.offset(1, 0, 1), handler);
            var env = local.maidbrain.routines.GameWorld.env(aya);
            check("items (0.21.3): \"Wheat\" with only Wheat Seeds in her bag is none of it, and says the seeds are another item; in_bag(\"Wheat\") 0",
                    MaidItems.find(aya, "Wheat") instanceof MaidItems.NotFound nf && nf.brief().equals("you carry no wheat") && nf.why().contains("Wheat Seeds is another item")
                            && env.inBag("Wheat") == 0 && env.inBag("Wheat Seeds") == 10,
                    MaidItems.find(aya, "Wheat") + ", in_bag " + env.inBag("Wheat") + "/" + env.inBag("Wheat Seeds"));
            check("items (0.21.3): ... loose names that name no item still fit (\"seeds\", \"wheat seed\"); in_containers(\"Wheat\") 0 with only seeds there",
                    MaidItems.find(aya, "seeds") instanceof MaidItems.Found f1 && f1.kind().item() == Items.WHEAT_SEEDS
                            && MaidItems.find(aya, "wheat seed") instanceof MaidItems.Found f2 && f2.kind().item() == Items.WHEAT_SEEDS
                            && env.inContainers("Wheat", "rt shed") == 0 && env.inContainers("Wheat Seeds", "rt shed") == 8 && env.inContainers("seeds", "rt shed") == 8,
                    MaidItems.find(aya, "seeds") + ", in_containers " + env.inContainers("Wheat", "rt shed") + "/" + env.inContainers("Wheat Seeds", "rt shed"));
            String plan = local.maidbrain.world.WorldTools.fetch(aya, "rt shed", List.of(new local.maidbrain.world.WorldTools.Want("Wheat", 4)), "");
            Errand fe = Errands.get(aya);
            String what = fe == null ? "" : fe.what;
            local.maidbrain.world.WorldTools.cancel(aya, "all");
            check("items (0.21.3): ... her fetch tool: \"Wheat\" at a place where she saw only Wheat Seeds is Wheat (she saw none last time), not the seeds",
                    what.startsWith("4 Wheat from rt shed") && !what.contains("Seeds") && plan.contains("you saw no Wheat there last time"), what + " | " + plan);
        }, () -> true, () -> {});

        u.then("routines (0.21.3): Harvest's case: Store all Wheat with only seeds, then a Take of Wheat from a chest of seeds", 3000, () -> {
            wheatStart(8, 10, 0);
            begin();
            save("rt wheat names", """
                    {"steps": [
                      {"do": "report", "text": "wheat in bag", "value": {"in_bag": "Wheat"}},
                      {"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "rt far"},
                      {"do": "report", "text": "seeds still with her", "value": {"in_bag": "Wheat Seeds"}},
                      {"do": "take", "items": {"item": "Wheat", "count": 4}, "place": "rt shed"}]}""");
            RoutineTools.run(aya, "rt wheat names", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.3): ... in_bag(\"Wheat\") is 0 (her 10 seeds were counted as Wheat)",
                    since("routine_report").stream().anyMatch(t -> t.contains("wheat in bag") && t.contains("(0)")), since("routine_report"));
            check("routines (0.21.3): ... Store all Wheat with none is nothing to do: no seeds put away, the run goes on, the trace saying so",
                    countIn(farA, Items.WHEAT_SEEDS) + countIn(farB, Items.WHEAT_SEEDS) == 0
                            && since("routine_report").stream().anyMatch(t -> t.contains("seeds still with her") && t.contains("(10)"))
                            && trace("").stream().anyMatch(t -> t.endsWith("she carries no Wheat: nothing to put away")),
                    "far seeds " + (countIn(farA, Items.WHEAT_SEEDS) + countIn(farB, Items.WHEAT_SEEDS)) + ", " + since("routine_report"));
            check("routines (0.21.3): ... the Take of Wheat from a chest of seeds takes none and fails (a routine's Take looks for the item by id: so it did before)",
                    countIn(shed.offset(1, 0, 1), Items.WHEAT_SEEDS) == 8 && ErrandSelfTest.count(aya, "minecraft:wheat_seeds") == 10
                            && since("errand_failed").stream().anyMatch(t -> t.contains("no Wheat there")),
                    "shed " + countIn(shed.offset(1, 0, 1), Items.WHEAT_SEEDS) + ", hers " + ErrandSelfTest.count(aya, "minecraft:wheat_seeds") + ", " + since("errand_failed"));
        });

        u.then("routines (0.21.3): Store all Wheat with Wheat and seeds in her bag puts away the Wheat alone", 3000, () -> {
            wheatStart(0, 10, 5);
            begin();
            save("rt wheat only", """
                    {"steps": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "rt far"}]}""");
            RoutineTools.run(aya, "rt wheat only", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.3): ... 5 Wheat put away, her 10 seeds still with her",
                    countIn(farA, Items.WHEAT) + countIn(farB, Items.WHEAT) == 5 && countIn(farA, Items.WHEAT_SEEDS) + countIn(farB, Items.WHEAT_SEEDS) == 0
                            && ErrandSelfTest.count(aya, "minecraft:wheat_seeds") == 10,
                    "far " + (countIn(farA, Items.WHEAT) + countIn(farB, Items.WHEAT)) + " wheat, hers " + ErrandSelfTest.count(aya, "minecraft:wheat_seeds") + " seeds");
            wheatStart(0, 0, 0);
            sticksStart(5, 0);
        });
    }

    /**
     * 0.21.5: Mark place and Forget place in a routine (places for the run, for days; never over or away with a place
     * for good); the checker knows a marked name; places she makes by herself (infection, her diary).
     */
    static void placeSteps(ErrandSelfTest.Script u) {
        u.then("routines (0.21.5): Mark place and Forget place", 3000, () -> {
            begin();
            RoutineTools.Saved bad = RoutineTools.save(aya, "rt bad days", """
                    {"steps": [{"do": "mark_place", "name": "rt x", "days": 40}]}""", RoutineStore.YOU);
            check("routines (0.21.5): Mark place's days go from 1 to 30", !bad.saved() && bad.text().contains("days goes from 1 to 30"), bad.text());
            save("rt places", """
                    {"steps": [
                      {"do": "mark_place", "name": "rt drop", "where": "rt far"},
                      {"do": "mark_place", "name": "rt later", "days": 2},
                      {"do": "go_to", "place": "rt drop"},
                      {"do": "forget_place", "place": "rt far"},
                      {"do": "forget_place", "place": "rt later"},
                      {"do": "mark_place", "name": "rt keep", "days": 2}]}""");
            RoutineTools.run(aya, "rt places", "once");
        }, RoutineSelfTest::runEnded, () -> {
            Places places = Places.get(server);
            Places.Place keep = places.markedExact(owner, "rt keep");
            check("routines (0.21.5): a place marked for the run is gone at its end; one for days stays; the household's for good isn't forgotten",
                    places.markedExact(owner, "rt drop") == null && places.markedExact(owner, "rt later") == null && places.markedExact(owner, "rt far") != null
                            && keep != null && keep.terms().untilTime() > 0 && keep.terms().run().isEmpty(),
                    places.all(owner).stream().map(Places.Place::name).toList());
            check("routines (0.21.5): ... she went to the place the routine marked; her trace says what each step did",
                    aya.blockPosition().distSqr(farSpot) < 36 && trace("").stream().anyMatch(t -> t.contains("not forgotten: \"rt far\" is a household place for good"))
                            && trace("").stream().anyMatch(t -> t.contains("forgot \"rt later\""))
                            && trace("").stream().anyMatch(t -> t.contains("Marked \"rt drop\" at rt far")),
                    aya.blockPosition() + " | " + trace(""));
            places.remove(owner, "rt keep");
        });
        u.then("routines (0.21.6): Place exists, and Mark place until it's gone", 3000, () -> {
            begin();
            BlockPos inf = shed.offset(-3, 0, 2);
            local.maidbrain.senses.BlockMemory.put(aya, "minecraft:overworld", inf, net.minecraft.world.level.block.Blocks.MYCELIUM,
                    local.maidbrain.senses.Noticeable.Kind.INFECTION, 1, level.getGameTime());
            RoutineTools.Saved noWhere = RoutineTools.save(aya, "rt bad keep", """
                    {"steps": [{"do": "mark_place", "name": "rt x", "keep": "until_gone"}, {"do": "mark_place", "name": "rt y", "keep": "forever"}]}""", RoutineStore.YOU);
            check("routines (0.21.6): until_gone needs a where; keep is run, days or until_gone", !noWhere.saved()
                    && noWhere.text().contains("until_gone needs where") && noWhere.text().contains("keep is run, days or until_gone"), noWhere.text());
            save("rt exists", """
                    {"steps": [
                      {"do": "if", "when": {"place_exists": ["rt nowhere"]}, "then": [{"do": "note", "text": "rt has nowhere"}], "else": [{"do": "note", "text": "rt no nowhere"}]},
                      {"do": "mark_place", "name": "rt nowhere"},
                      {"do": "if", "when": {"place_exists": ["rt nowhere"]}, "then": [{"do": "note", "text": "rt now there"}]},
                      {"do": "mark_place", "name": "rt watch", "where": "infested", "keep": "until_gone"}]}""");
            RoutineTools.run(aya, "rt exists", "once");
        }, RoutineSelfTest::runEnded, () -> {
            Places places = Places.get(server);
            Places.Place watch = places.markedExact(owner, "rt watch");
            check("routines (0.21.6): Place exists takes a name no place has yet, and is true once a Mark place made it",
                    trace("").stream().anyMatch(t -> t.contains("rt no nowhere")) && trace("").stream().anyMatch(t -> t.contains("rt now there"))
                            && trace("").stream().noneMatch(t -> t.contains("rt has nowhere")) && places.markedExact(owner, "rt nowhere") == null, trace(""));
            check("routines (0.21.6): a place marked until it's gone stays after the run, at what it marks",
                    watch != null && watch.terms().untilGone().equals("infested") && watch.terms().run().isEmpty() && watch.pos().equals(shed.offset(-3, 0, 2)), watch);
            local.maidbrain.senses.BlockMemory.gone(aya, "minecraft:overworld", shed.offset(-3, 0, 2));
            local.maidbrain.world.PlaceSweep.sweep(server);
            check("routines (0.21.6): ... and goes once she saw it gone", places.markedExact(owner, "rt watch") == null, places.markedExact(owner, "rt watch"));
            Program gp = ProgramJson.read("""
                    {"routine": "rt grid keep", "start_at": [0, 1], "steps": [{"do": "mark_place", "name": {"value": "rt x", "at": [1, 0]},
                      "where": {"value": "infested", "at": [1, 2], "sides": {"up": "out"}}, "keep": "until_gone", "at": [1, 1]}]}""").program();
            var gb = gp == null ? null : local.maidbrain.routine.Grid.of(gp).read("rt grid keep");
            String line = gb == null ? "" : String.join(" | ", local.maidbrain.routine.Render.lines(gb.program()));
            check("routines (0.21.6): Mark place's keep goes through the editor's grid and back", gb != null && gb.problems().stream().noneMatch(Problem::error)
                    && line.startsWith("mark place") && line.endsWith("until it's gone") && gb.program().steps.getFirst().params.get("keep") instanceof Program.Const kc
                    && "until_gone".equals(kc.value), line + " | " + (gb == null ? "-" : gb.problems()));
        });
        String[] logToken = new String[3];
        u.then("places (0.21.8): until gone at an infection place, and her own place marked again", 5, () -> {
            Places places = Places.get(server);
            String dim = "minecraft:overworld";
            BlockPos inf = shed.offset(4, 0, -3), inf2 = shed.offset(-9, 0, 7);
            Runnable reset = () -> {
                places.remove(owner, "infested patch near rt shed");
                places.remove(owner, "rt patch");
                for (BlockPos b : List.of(inf, inf2)) local.maidbrain.senses.BlockMemory.put(aya, dim, b, net.minecraft.world.level.block.Blocks.MYCELIUM,
                        local.maidbrain.senses.Noticeable.Kind.INFECTION, 1, level.getGameTime());
                local.maidbrain.world.AutoPlaces.infection(aya, "rt shed", inf);
            };
            reset.run();
            String r1 = WorldTools.mark(aya, "rt patch", "infested patch near rt shed", "", true, "until_gone", 0);
            Places.Place p1 = places.markedExact(owner, "rt patch");
            check("places (0.21.8): until_gone at an infection place waits on what it waits on", p1 != null && p1.pos().equals(inf)
                    && p1.terms().untilGone().equals("infested"), r1 + " | " + p1);
            reset.run();
            String r2 = WorldTools.mark(aya, "rt patch", "the infested patch", "", true, "until_gone", 0);
            Places.Place p2 = places.markedExact(owner, "rt patch");
            check("places (0.21.8): ... and at = \"the infested patch\" (the tool's own example, which names that place) too", p2 != null
                    && p2.pos().equals(inf) && !p2.terms().untilGone().isEmpty(), r2 + " | " + p2);
            reset.run();
            String r3 = WorldTools.mark(aya, "infested patch near rt shed", "infested patch near rt shed", "", true, "", 0);
            Places.Place p3 = places.markedExact(owner, "infested patch near rt shed");
            check("places (0.21.9): her own place marked again with nothing new: already marked, nothing changed", p3 != null
                    && p3.terms().untilGone().equals("infested") && p3.terms().untilTime() == 0 && p3.pos().equals(inf)
                    && r3.startsWith("Already marked: \"infested patch near rt shed\" at ") && r3.contains("your own (marked by Aya")
                    && r3.contains("until it's gone (infested). Nothing changed."), r3 + " | " + p3);
            String auto = String.valueOf(places.markedExact(owner, "infested patch near rt shed"));
            List<String> asked = new ArrayList<>();
            for (String at : List.of("", "infested patch near rt shed", "the infested patch", "mycelium"))
                asked.add(WorldTools.mark(aya, "infested patch near rt shed", at, "", false, "", 0));
            asked.add(WorldTools.mark(bea, "infested patch near rt shed", "", "", true, "", 0));
            check("places (0.21.9): her master asks to mark it (no at, the place, \"the infested patch\", what she saw there), or Bea does: "
                    + "already marked, until when, nothing changed", asked.stream().allMatch(x -> x.startsWith("Already marked") && x.contains("until it's gone"))
                    && asked.get(4).contains("Aya's own") && String.valueOf(places.markedExact(owner, "infested patch near rt shed")).equals(auto), asked + " | " + auto);
            String keepIt = WorldTools.mark(aya, "infested patch near rt shed", "", "", false, "permanent", 0);
            Places.Place kept = places.markedExact(owner, "infested patch near rt shed");
            check("places (0.21.9): ... keep given: the household's, for good, where it was, its note kept", kept != null && !kept.terms().own()
                    && kept.terms().permanent() && kept.pos().equals(inf) && kept.note().startsWith("Spore's infection")
                    && keepIt.contains("where it is") && keepIt.contains("Before, it was Aya's own, until it's gone (infested)."), keepIt + " | " + kept);
            reset.run();
            String moveIt = WorldTools.mark(aya, "infested patch near rt shed", "here", "", false, "", 0);
            check("places (0.21.9): ... a spot given on purpose (here) moves it, as before", moveIt.contains("replaces the old spot")
                    && places.markedExact(owner, "infested patch near rt shed").pos().equals(aya.blockPosition()), moveIt);
            reset.run();
            WorldTools.mark(aya, "rt patch", "here", "", true, "days", 5);
            long until = places.markedExact(owner, "rt patch").terms().untilTime();
            String r4 = WorldTools.mark(aya, "rt patch", "here", "", true, "", 0);
            check("places (0.21.8): ... and one for days keeps its days", places.markedExact(owner, "rt patch").terms().untilTime() == until, r4);
            String r5 = WorldTools.mark(aya, "rt patch2", "rt shed", "", true, "until_gone", 0);
            check("places (0.21.8): until_gone at a place where she remembers nothing like it says so, and what to give",
                    places.markedExact(owner, "rt patch2") == null && r5.contains("you don't remember seeing \"rt shed\" at rt shed") && r5.contains("keep = days"), r5);
            places.remove(owner, "infested patch near rt shed");
            places.remove(owner, "rt patch");
            for (BlockPos b : List.of(inf, inf2)) local.maidbrain.senses.BlockMemory.gone(aya, dim, b);
            logToken[0] = "rt-log-" + java.util.UUID.randomUUID();
            logToken[1] = "rt-log-" + java.util.UUID.randomUUID();
            logToken[2] = "rt-log-" + java.util.UUID.randomUUID();
            MaidBrainConfig.LOG_TRACE.set(MaidBrainConfig.LogTrace.AI);
            local.maidbrain.mind.MindTrace.report(aya, "selftest", logToken[0] + "\nsecond line");
            local.maidbrain.mind.MindTrace.path(aya, logToken[1], "");
            MaidBrainConfig.LOG_TRACE.set(MaidBrainConfig.LogTrace.OFF);
            local.maidbrain.mind.MindTrace.report(aya, "selftest", logToken[2]);
        }, () -> {
            try {
                return java.nio.file.Files.readString(java.nio.file.Path.of("logs", "latest.log")).contains(logToken[0]);
            } catch (java.io.IOException e) {
                return false;
            }
        }, () -> {
            String log;
            try {
                log = java.nio.file.Files.readString(java.nio.file.Path.of("logs", "latest.log"));
            } catch (java.io.IOException e) {
                log = "";
            }
            String line = log.lines().filter(l -> l.contains(logToken[0])).findFirst().orElse("");
            check("mind (0.21.8): logTrace AI writes her trace to the log, one line an event", line.contains("[Mind] Aya, day ")
                    && line.contains(", report: " + logToken[0] + "\\nsecond line (selftest)"), line);
            check("mind (0.21.8): ... not her pathfinder at AI, and nothing at OFF", !log.contains(logToken[1]) && !log.contains(logToken[2]), "");
        });
        u.then("places (0.21.5): an infection at a household place, and places from her diary", 5, () -> {
            Places places = Places.get(server);
            String dim = "minecraft:overworld";
            BlockPos inf = shed.offset(3, 0, 3);
            local.maidbrain.world.AutoPlaces.infection(aya, "rt shed", inf);
            Places.Place ip = places.markedExact(owner, "infested patch near rt shed");
            check("places (0.21.5): an infection at a household place becomes a place of hers, until it's gone", ip != null && ip.pos().equals(inf)
                    && ip.terms().own() && ip.terms().untilGone().equals("infested") && ip.terms().maker().equals(aya.getUUID().toString()), ip);
            local.maidbrain.world.AutoPlaces.infection(aya, "rt shed", inf.offset(1, 0, 0));
            check("places: ... seen again nearer elsewhere, it moves there", places.markedExact(owner, "infested patch near rt shed").pos().equals(inf.offset(1, 0, 0)),
                    places.markedExact(owner, "infested patch near rt shed"));
            local.maidbrain.senses.BlockMemory.put(aya, dim, inf.offset(1, 0, 0), net.minecraft.world.level.block.Blocks.MYCELIUM,
                    local.maidbrain.senses.Noticeable.Kind.INFECTION, 1, level.getGameTime());
            local.maidbrain.world.PlaceSweep.sweep(server);
            boolean stays = places.markedExact(owner, "infested patch near rt shed") != null;
            local.maidbrain.senses.BlockMemory.gone(aya, dim, inf.offset(1, 0, 0));
            local.maidbrain.world.PlaceSweep.sweep(server);
            check("places: ... it stays while she remembers the infection there, and goes when she saw it gone",
                    stays && places.markedExact(owner, "infested patch near rt shed") == null, stays);
            local.maidbrain.journal.Diary.Parsed p = local.maidbrain.journal.Diary.parse("""
                    {"entries":[],"places":[{"name":"rt camp","at":"%d %d %d","days":2},{"name":"rt cave","at":"1 2 3"},{"name":"rt third","at":"4 5 6"}],"diary":"A day."}"""
                    .formatted(shed.getX(), shed.getY(), shed.getZ() + 6), 6);
            check("diary (0.21.5): up to two places of her own from her day (3 days unless she says)", p.places().size() == 2 && p.places().get(0).days() == 2
                    && p.places().get(1).days() == 3, p.places());
            local.maidbrain.journal.Diary.onAnswer(server, aya.getUUID(), """
                    {"entries":[],"places":[{"name":"rt camp","at":"%d %d %d","days":2}],"diary":"A day of places."}"""
                    .formatted(shed.getX(), shed.getY(), shed.getZ() + 6));
            Places.Place camp = places.markedExact(owner, "rt camp");
            check("diary (0.21.5): ... marked as hers, there, for the days she said", camp != null && camp.terms().own() && camp.pos().equals(shed.offset(0, 0, 6))
                    && camp.terms().untilTime() > 0 && camp.note().equals("from my diary"), camp);
            places.remove(owner, "rt camp");
        }, () -> true, () -> {});
    }

    // ---- 0.21.1: a Take, a Store and a hand-over are judged by what that action moved, not by the whole run ---------------

    static BlockPos farSpot, farA, farB;
    /** "rt used up": where the test is in it, and where she stood after the skipped Store. */
    static int usedUp;
    static BlockPos usedUpAt;

    static net.minecraft.world.level.block.entity.ChestBlockEntity chest(BlockPos p) {
        return (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(p);
    }

    static int sticksIn(BlockPos p) {
        var c = chest(p);
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(Items.STICK)) n += c.getItem(i).getCount();
        return n;
    }

    /** Every slot of the chest: this many of the item (0: empty). */
    static void fill(BlockPos p, net.minecraft.world.item.Item item, int each) {
        var c = chest(p);
        for (int i = 0; i < c.getContainerSize(); i++) c.setItem(i, each <= 0 ? ItemStack.EMPTY : new ItemStack(item, each));
    }

    static void noTestItems(EntityMaid m) {
        var inv = m.getMaidInv();
        for (int i = 0; i < inv.getSlots(); i++) if (inv.getStackInSlot(i).is(Items.STICK) || inv.getStackInSlot(i).is(Items.FLINT)) inv.setStackInSlot(i, ItemStack.EMPTY);
    }

    /** The test's fixed start: this many sticks in the shed chest, none at the far place, and these of her own in her bag. */
    static void sticksStart(int inShed, int hers) {
        fill(shed.offset(1, 0, 1), Items.STICK, 0);
        if (inShed > 0) chest(shed.offset(1, 0, 1)).setItem(0, new ItemStack(Items.STICK, inShed));
        fill(farA, Items.STICK, 0);
        fill(farB, Items.STICK, 0);
        noTestItems(aya);
        if (hers > 0) aya.getMaidInv().setStackInSlot(1, new ItemStack(Items.STICK, hers));
    }

    static int shedSticks() {
        return sticksIn(shed.offset(1, 0, 1));
    }

    static int farSticks() {
        return sticksIn(farA) + sticksIn(farB);
    }

    static int herSticks() {
        return ErrandSelfTest.count(aya, "minecraft:stick");
    }

    /** A run once is over, done or failed (a failed run is then a failed check, not a step that times out). */
    static boolean runEnded() {
        return Errands.get(aya) == null && !(since("errand_done").isEmpty() && since("errand_failed").isEmpty());
    }

    static Errand.Item sticks(int n) {
        return new Errand.Item("Stick", "minecraft:stick", "Stick", n);
    }

    /** No world needed: the new counts are saved with her errand and her run, and an older version's save reads as it should. */
    static void takeBookkeeping() {
        Errand e = new Errand(Runner.ONCE, "t", List.of(), 0, false);
        e.taken.add(sticks(6));
        e.actionTaken.add(sticks(2));
        e.carried.add(sticks(4));
        e.stored.add("2 Stick");
        e.stored.add("3 Stick");
        e.given.add("1 Stick");
        e.given.add("2 Stick");
        e.notes.add("a note");
        e.notes.add("another");
        e.gone.add("1 Stick");
        e.storedMark = 1;
        e.givenMark = 1;
        e.notesMark = 1;
        e.actionStored.add(sticks(3));
        Errand back = Errand.load(e.save());
        check("routines (0.21.2): what a Store has put away so far is saved with her errand",
                back != null && back.actionStored.equals(e.actionStored) && Errand.count(back.actionStored, "minecraft:stick") == 3, e.save());
        check("routines (0.21.1): an action's own counts are saved with her errand", back != null && back.actionTaken.equals(e.actionTaken)
                && back.carried.equals(e.carried) && back.storedMark == 1 && back.givenMark == 1 && back.notesMark == 1 && back.goneMark == 0
                && back.taken.equals(e.taken), e.save());
        net.minecraft.nbt.CompoundTag older = e.save();
        for (String k : List.of("actionTaken", "carried", "storedMark", "givenMark", "notesMark", "goneMark")) older.remove(k);
        Errand o = Errand.load(older);
        check("routines (0.21.1): ... a routine's errand saved by an older version: its action in flight has moved nothing yet; what she carries is all she took",
                o != null && o.actionTaken.isEmpty() && o.carried.equals(e.taken) && o.storedMark == 2 && o.givenMark == 2 && o.notesMark == 2 && o.goneMark == 1, older);
        Errand plain = new Errand(WorldTools.GO, "t", List.of(), 0, false);
        plain.taken.add(sticks(6));
        plain.stored.add("2 Stick");
        net.minecraft.nbt.CompoundTag olderPlain = plain.save();
        for (String k : List.of("actionTaken", "carried")) olderPlain.remove(k);
        Errand op = Errand.load(olderPlain);
        check("routines (0.21.1): ... a plain errand saved by an older version is judged as a whole, as it was", op != null && op.actionTaken.equals(plain.taken)
                && op.carried.equals(plain.taken) && op.storedMark == 0 && op.givenMark == 0, olderPlain);
        Errand none = new Errand(Runner.ONCE, "t", List.of(), 0, false);
        none.taken.add(sticks(6));
        Errand n2 = Errand.load(none.save());
        check("routines (0.21.1): ... and an action that has taken nothing yet stays so through a save (not: all the run took)",
                n2 != null && n2.actionTaken.isEmpty() && n2.carried.isEmpty(), none.save());
        if (back != null) back.setSteps(List.of(), 5);
        check("routines (0.21.1): a routine's next action starts with nothing taken, from where the lists are now; what she carries stays",
                back != null && back.actionTaken.isEmpty() && back.actionStored.isEmpty() && back.storedMark == 2 && back.givenMark == 2
                        && back.notesMark == 2 && back.goneMark == 1 && back.carried.equals(e.carried), back == null ? "-" : back.save());
        Runner.Run r = new Runner.Run("t", "{\"steps\": []}", true);
        r.taken.add(sticks(6));
        r.carried.add(sticks(4));
        r.actionTaken.add(sticks(2));
        r.actionStored.add(sticks(3));
        Runner.Run rb = Runner.Run.load(r.save());
        check("routines (0.21.1): ... and with her task's run", rb != null && rb.carried.equals(r.carried) && rb.actionTaken.equals(r.actionTaken)
                && rb.taken.equals(r.taken) && rb.actionStored.equals(r.actionStored), r.save());
        net.minecraft.nbt.CompoundTag olderRun = r.save();
        olderRun.remove("carried");
        olderRun.remove("actionTaken");
        Runner.Run ro = Runner.Run.load(olderRun);
        check("routines (0.21.1): ... an older version's run: what she carries is all she took", ro != null && ro.carried.equals(r.taken) && ro.actionTaken.isEmpty(), olderRun);
    }

    /**
     * 0.21.1, the take bug (found by reading the source, 2026-11-26; each of these fails on 0.21.0): a routine's run is
     * one errand, and the container steps judged a Take by everything taken on the errand. A second counted Take of the
     * same item in a run took only what the first had left short (usually nothing) and still "worked"; a Take that found
     * nothing failed only as the run's first; the same for a Store with no room and a hand-over with nothing left; Store
     * "taken" put away all she had ever taken in the run, her own things of that kind included; a counted Take paused
     * as her task was counted twice and ended short.
     */
    static void takeSteps(ErrandSelfTest.Script u) {
        u.then("routines (0.21.1): an action's own counts: saving, an older save, a new action", 5, RoutineSelfTest::takeBookkeeping, () -> true, () -> {});

        u.then("routines (0.21.1): two counted Takes of one item in a run", 3000, () -> {
            farSpot = spot(12, -16);
            farA = farSpot.offset(1, 0, 1);
            farB = farSpot.offset(-1, 0, 1);
            Places.get(server).mark(owner, new Places.Place("rt far", "minecraft:overworld", farSpot, "", "test", 1));
            level.setBlock(farA, Blocks.CHEST.defaultBlockState(), 3);
            level.setBlock(farB, Blocks.CHEST.defaultBlockState(), 3);
            sticksStart(5, 0);
            begin();
            save("rt take twice", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "report", "text": "after two takes", "value": {"in_bag": "Stick"}},
                      {"do": "store", "items": "taken", "place": "rt shed"}]}""");
            RoutineTools.run(aya, "rt take twice", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.1): ... the second Take took its 2 as well (it took none: the first Take's 2 counted against it)",
                    since("routine_report").stream().anyMatch(t -> t.contains("after two takes") && t.contains("4")), since("routine_report"));
            check("routines (0.21.1): ... the end report counts both, and Store \"taken\" put all 4 back", since("errand_done").stream().anyMatch(t -> t.contains("took 4 Stick, stored 4 Stick"))
                    && shedSticks() == 5 && herSticks() == 0, since("errand_done") + since("errand_failed").toString() + ", " + shedSticks());
        });

        u.then("routines (0.21.1): a loop of Take and Store \"taken\", with sticks of her own in her bag", 3000, () -> {
            sticksStart(5, 3);
            begin();
            save("rt haul", """
                    {"steps": [
                      {"do": "repeat", "times": 2, "steps": [
                        {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                        {"do": "store", "items": "taken", "place": "rt far"}]},
                      {"do": "report", "text": "her own left", "value": {"in_bag": "Stick"}}]}""");
            RoutineTools.run(aya, "rt haul", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.1): ... each round moved 2 from the shed (the second round took none, and stored 2 of her own instead)",
                    shedSticks() == 1 && farSticks() == 4, "shed " + shedSticks() + ", far " + farSticks() + since("errand_failed"));
            check("routines (0.21.1): ... and her own 3 stayed with her: Store \"taken\" puts away what she took and still carries",
                    herSticks() == 3 && since("routine_report").stream().anyMatch(t -> t.contains("her own left") && t.contains("3")), herSticks() + ", " + since("routine_report"));
        });

        u.then("routines (0.21.1): a later Take that finds nothing fails, as a run's first does", 3000, () -> {
            sticksStart(1, 3);
            begin();
            save("rt runs out", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 1}, "place": "rt shed"},
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "if", "when": {"not": {"last_step_worked": []}}, "then": [{"do": "report", "text": "the shed ran out"}]},
                      {"do": "store", "items": "taken", "place": "rt far"}]}""");
            RoutineTools.run(aya, "rt runs out", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.1): ... the routine's last_step_worked check sees it (it \"worked\" whenever the run had taken anything before)",
                    since("routine_report").stream().anyMatch(t -> t.contains("the shed ran out")) && since("errand_failed").isEmpty(), since("routine_report") + since("errand_failed").toString());
            check("routines (0.21.1): ... and the run went on: the 1 she took is put away", shedSticks() == 0 && farSticks() == 1 && herSticks() == 3,
                    shedSticks() + ", " + farSticks() + ", " + herSticks());
        });

        u.then("routines (0.21.1): a later Store with no room fails, as a run's first does", 3000, () -> {
            sticksStart(2, 3);
            fill(farA, Items.COBBLESTONE, 64);
            fill(farB, Items.COBBLESTONE, 64);
            begin();
            save("rt no room", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 1}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt shed"},
                      {"do": "take", "items": {"item": "Stick", "count": 1}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt far"},
                      {"do": "if", "when": {"not": {"last_step_worked": []}}, "then": [{"do": "report", "text": "far is full"}]},
                      {"do": "store", "items": "taken", "place": "rt shed"}]}""");
            RoutineTools.run(aya, "rt no room", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.1): ... the full place is a failure the routine can see (it \"worked\" once the run had stored anything)",
                    since("routine_report").stream().anyMatch(t -> t.contains("far is full")) && since("errand_failed").isEmpty(), since("routine_report") + since("errand_failed").toString());
            check("routines (0.21.1): ... and the last Store put back the 1 she still carried, not 2 (her own stay)", shedSticks() == 2 && herSticks() == 3,
                    shedSticks() + ", " + herSticks());
        });

        // What she took was used up (the Harvest shape: seeds taken, all of them planted, the wheat stored, then Store "taken")
        u.then("routines (0.21.1): Store \"taken\" when nothing she took is left", 3000, () -> {
            sticksStart(5, 0);
            aya.getMaidInv().setStackInSlot(2, new ItemStack(Items.FLINT, 1));
            usedUp = 0;
            usedUpAt = null;
            begin();
            save("rt used up", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "stay", "hours": 0.05},
                      {"do": "store", "items": {"item": "Flint", "count": "all"}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt far"},
                      {"do": "note", "text": "after the used-up sticks"},
                      {"do": "stay", "hours": 0.05},
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt far"}]}""");
            RoutineTools.run(aya, "rt used up", "once");
        }, () -> {
            Errand e = Errands.get(aya);
            boolean waiting = e != null && e.step() != null && e.step().type() == Errand.Type.WAIT;
            if (waiting && usedUp == 0) { // during the first Stay the sticks she took go (as seeds would at work)
                noSticks(aya);
                usedUp = 1;
            } else if (waiting && usedUp == 1 && !journal("after the used-up sticks").isEmpty()) { // the second Stay: 3 sticks of her own
                usedUpAt = aya.blockPosition();
                aya.getMaidInv().setStackInSlot(1, new ItemStack(Items.STICK, 3));
                usedUp = 2;
            }
            return runEnded();
        }, () -> {
            check("routines (0.21.1): ... is nothing to do, not \"no room\": the run goes on and ends done (0.21.0: so too; the first fix failed it)",
                    !since("errand_done").isEmpty() && since("errand_failed").isEmpty() && usedUp == 2, since("errand_failed") + " phase " + usedUp);
            check("routines (0.21.1): ... and it's skipped without the walk there, the trace saying so",
                    trace("").stream().anyMatch(t -> t.contains("what she took") && t.endsWith("nothing she took is left to put away: skipped"))
                            && usedUpAt != null && usedUpAt.distSqr(shed) < usedUpAt.distSqr(farSpot), usedUpAt);
            check("routines (0.21.1): ... what was used up is forgotten: a later Take and Store \"taken\" put away 2, and the 3 of her own stay",
                    shedSticks() == 1 && farSticks() == 2 && herSticks() == 3, "shed " + shedSticks() + ", far " + farSticks() + ", hers " + herSticks());
        });

        u.then("routines (0.21.1): Store \"taken\" when what she took goes on the way there", 3000, () -> {
            sticksStart(5, 0);
            begin();
            save("rt goes missing", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt far"},
                      {"do": "note", "text": "after the walk for nothing"}]}""");
            RoutineTools.run(aya, "rt goes missing", "once");
        }, () -> {
            Errand e = Errands.get(aya); // on her way to the far place the sticks go
            if (e != null && e.step() != null && e.step().type() == Errand.Type.GO_TO && "rt far".equals(e.step().label())) noSticks(aya);
            return runEnded();
        }, () -> {
            check("routines (0.21.1): ... the step is done with a note, not failed as \"no room\", and the run goes on",
                    !since("errand_done").isEmpty() && since("errand_failed").isEmpty() && !journal("after the walk for nothing").isEmpty() && farSticks() == 0,
                    since("errand_failed") + since("errand_done").toString());
        });

        u.then("routines (0.21.1): a failure's reason names that step's notes only", 3000, () -> {
            sticksStart(5, 0);
            begin();
            save("rt reasons", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 9}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt shed"},
                      {"do": "take", "items": {"item": "Flint", "count": 1}, "place": "rt far"}]}""");
            RoutineTools.run(aya, "rt reasons", "once");
        }, RoutineSelfTest::runEnded, () -> {
            String f = since("errand_failed").isEmpty() ? "" : since("errand_failed").getFirst();
            check("routines (0.21.1): ... the Take that found no Flint says so, without the earlier Take's \"only 5 of 9 Stick\"",
                    f.contains("Flint") && f.contains("found none") && !f.contains("only 5 of 9"), f + since("errand_done"));
        });

        u.then("routines (0.21.1): emptying a place: take, then while it worked: store and take again; a last Store", 3000, () -> {
            sticksStart(5, 3);
            begin();
            save("rt drain", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "while", "when": {"last_step_worked": []}, "max": 6, "steps": [
                        {"do": "store", "items": "taken", "place": "rt far"},
                        {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"}]},
                      {"do": "store", "items": "taken", "place": "rt far"},
                      {"do": "note", "text": "the shed is empty"}]}""");
            RoutineTools.run(aya, "rt drain", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.1): ... 2, 2 and the last 1 moved, the Take that found none ends the loop, and the run ends done",
                    shedSticks() == 0 && farSticks() == 5 && herSticks() == 3 && since("errand_failed").isEmpty() && !journal("the shed is empty").isEmpty(),
                    "shed " + shedSticks() + ", far " + farSticks() + ", hers " + herSticks() + since("errand_failed"));
        });

        u.then("routines (0.21.1): ... the same routine with nothing there to begin with", 3000, () -> {
            sticksStart(0, 3);
            begin();
            RoutineTools.run(aya, "rt drain", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.1): ... the first Take's failure ends the loop before it starts, the last Store \"taken\" has nothing to do, and the run ends done"
                            + " (it failed: \"she took nothing earlier in this run to store\")",
                    since("errand_failed").isEmpty() && !journal("the shed is empty").isEmpty() && farSticks() == 0 && herSticks() == 3,
                    since("errand_failed") + ", far " + farSticks() + ", hers " + herSticks());
        });

        u.then("routines (0.21.1): Store \"taken\" after a hand-over", 3000, () -> {
            sticksStart(5, 3);
            SelfTest.p.getInventory().clearContent();
            SelfTest.p.moveTo(shed.getX() - 3.5, shed.getY(), shed.getZ() + 0.5, 0, 0);
            begin();
            save("rt hands over", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 2}, "place": "rt shed"},
                      {"do": "hand_over", "items": {"item": "Stick", "count": 2}},
                      {"do": "store", "items": "taken", "place": "rt shed"},
                      {"do": "note", "text": "after the hand-over"}]}""");
            RoutineTools.run(aya, "rt hands over", "once");
        }, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.1): ... what she handed over is off what she still carries: her own 3 stay (they were put away as \"taken\")",
                    ErrandSelfTest.count(SelfTest.p, Items.STICK) == 2 && shedSticks() == 3 && herSticks() == 3 && since("errand_failed").isEmpty(),
                    "master " + ErrandSelfTest.count(SelfTest.p, Items.STICK) + ", shed " + shedSticks() + ", hers " + herSticks() + since("errand_failed"));
        });

        u.then("routines (0.21.1): a later hand-over with nothing left fails, as a run's first does", 3000, () -> {
            sticksStart(5, 3);
            aya.getMaidInv().setStackInSlot(2, new ItemStack(Items.FLINT, 1));
            SelfTest.p.getInventory().clearContent();
            SelfTest.p.moveTo(pb.getX() + 0.5, pb.getY(), pb.getZ() + 0.5, 0, 0);
            begin();
            save("rt gives", """
                    {"steps": [
                      {"do": "hand_over", "items": {"item": "Stick", "count": 1}},
                      {"do": "go_to", "place": "rt shed"},
                      {"do": "hand_over", "items": {"item": "Flint", "count": 1}},
                      {"do": "if", "when": {"not": {"last_step_worked": []}}, "then": [{"do": "report", "text": "none left to give"}]}]}""");
            RoutineTools.run(aya, "rt gives", "once");
        }, () -> {
            Errand e = Errands.get(aya); // on her way back with the Flint: it's gone before she gets there
            if (e != null && !e.given.isEmpty() && e.step() != null && e.step().type() == Errand.Type.GO_TO_MASTER) aya.getMaidInv().setStackInSlot(2, ItemStack.EMPTY);
            return runEnded();
        }, () -> {
            check("routines (0.21.1): ... the routine sees it (it \"worked\" once the run had handed anything over)",
                    since("routine_report").stream().anyMatch(t -> t.contains("none left to give")) && since("errand_failed").isEmpty()
                            && ErrandSelfTest.count(SelfTest.p, Items.STICK) == 1, since("routine_report") + since("errand_failed").toString());
            SelfTest.p.getInventory().clearContent();
            SelfTest.p.moveTo(ErrandSelfTest.base.getX() - 3 + 0.5, ErrandSelfTest.base.getY(), ErrandSelfTest.base.getZ() - 3 + 0.5, 0, 0);
        });

        u.then("routines (0.21.1): a counted Take as her task, paused halfway", 3000, () -> {
            sticksStart(1, 3);
            chest(farA).setItem(0, new ItemStack(Items.STICK, 2));
            chest(farB).setItem(0, new ItemStack(Items.STICK, 2));
            begin();
            save("rt paused take", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 4}, "place": "rt far"},
                      {"do": "store", "items": "taken", "place": "rt shed"},
                      {"do": "note", "text": "after the paused take"},
                      {"do": "stay", "hours": 0.5}]}""");
            RoutineTools.run(aya, "rt paused take", "as my task");
        }, () -> {
            Errand e = Errands.get(aya);
            return Runner.isTask(e) && e.step() != null && e.step().type() == Errand.Type.TAKE && e.actionTaken.stream().mapToInt(Errand.Item::count).sum() == 2;
        }, () -> {
            // saved as she is now (a save and quit in the middle of the Take): her errand on disk knows the 2 she has taken
            net.minecraft.nbt.CompoundTag tag = aya.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            EntityMaid copy = EntityMaid.TYPE.create(level);
            copy.load(tag);
            Errand saved = Errands.get(copy);
            check("routines (0.21.1): ... saved in the middle of the Take, her errand knows it has 2 of its 4 (it was saved only as a step began or ended)",
                    saved != null && saved.actionTaken.stream().mapToInt(Errand.Item::count).sum() == 2 && saved.carried.equals(saved.actionTaken), saved == null ? "-" : saved.save());
            Runner.suspend(aya, Errands.get(aya), "the self-test");
            check("routines (0.21.1): ... paused with 2 of 4 taken (one chest of two)", Errands.get(aya) == null && Runner.onTask(aya) && herSticks() == 5, herSticks());
            // more there than the Take still needs: taking its whole count again would show
            for (BlockPos p : List.of(farA, farB)) if (sticksIn(p) > 0) chest(p).setItem(1, new ItemStack(Items.STICK, 3));
            // and the run as it is in her saved data, as after a restart (not the live one)
            net.minecraft.nbt.CompoundTag data = aya.getData(Runner.DATA.get()).copy();
            Runner.setTaskRoutine(aya, "rt paused take");
            aya.setData(Runner.DATA.get(), data);
        });

        u.then("routines (0.21.1): ... picked up from her saved run, it takes the 2 still missing", 3000, () -> {}, () -> !journal("after the paused take").isEmpty(), () -> {
            check("routines (0.21.1): ... 4 taken in all, 3 left there (it ended at 2: what she had taken was counted twice against the 4)", farSticks() == 3,
                    "left there " + farSticks() + ", she has " + herSticks());
            check("routines (0.21.1): ... and Store \"taken\" after the pause put all 4 away: what she carries goes with the run",
                    shedSticks() == 1 + 4 && herSticks() == 3, "shed " + shedSticks() + ", she has " + herSticks());
            Runner.stopForGood(aya);
            sticksStart(5, 0);
        });
    }

    // ---- 0.21.2: a Store keeps its own progress, as a Take does since 0.21.1 --------------------------------------------------

    static int storedSoFar(Errand e) {
        return e.actionStored.stream().mapToInt(Errand.Item::count).sum();
    }

    static boolean storing(Errand e) {
        return Runner.isTask(e) && e.step() != null && e.step().type() == Errand.Type.STORE;
    }

    /** As after a restart: her task's run read from her saved data, not the live object. */
    static void runFromSavedData(String routine) {
        net.minecraft.nbt.CompoundTag data = aya.getData(Runner.DATA.get()).copy();
        Runner.setTaskRoutine(aya, routine);
        aya.setData(Runner.DATA.get(), data);
    }

    /**
     * 0.21.2, the Store twin of the paused Take (left as it was in 0.21.1, and found by its review): a Store cut off as
     * her routine task kept nothing of what it had done. Picked up, a counted Store put its whole count away again
     * ("store 5" paused after 2 put away 7); one that had put all of it away failed ("she carries no ..."), which stops
     * her task; and one that could put away no more after the pause failed as "no room", though it had put some away.
     */
    static void storeSteps(ErrandSelfTest.Script u) {
        u.then("routines (0.21.2): a counted Store as her task, paused partway", 3000, () -> {
            sticksStart(5, 8);
            fill(farA, Items.COBBLESTONE, 64);
            chest(farA).setItem(0, new ItemStack(Items.STICK, 62)); // holds the kind, with room for 2 more; the other chest is empty
            begin();
            save("rt paused store", """
                    {"steps": [
                      {"do": "store", "items": {"item": "Stick", "count": 5}, "place": "rt far"},
                      {"do": "note", "text": "after the paused store"},
                      {"do": "stay", "hours": 0.5}]}""");
            RoutineTools.run(aya, "rt paused store", "as my task");
        }, () -> storing(Errands.get(aya)) && storedSoFar(Errands.get(aya)) == 2, () -> {
            net.minecraft.nbt.CompoundTag tag = aya.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            EntityMaid copy = EntityMaid.TYPE.create(level);
            copy.load(tag);
            Errand saved = Errands.get(copy);
            check("routines (0.21.2): ... saved in the middle of the Store, her errand knows it has put away 2 of its 5",
                    saved != null && storedSoFar(saved) == 2, saved == null ? "-" : saved.save());
            Runner.suspend(aya, Errands.get(aya), "the self-test");
            check("routines (0.21.2): ... paused with 2 of 5 put away (the chest that holds sticks is full)", Errands.get(aya) == null && Runner.onTask(aya)
                    && herSticks() == 6 && farSticks() == 64, herSticks() + ", " + farSticks());
            runFromSavedData("rt paused store");
        });

        u.then("routines (0.21.2): ... picked up from her saved run, it puts away the 3 still missing", 3000, () -> {},
                () -> !journal("after the paused store").isEmpty() || !since("routine_stopped").isEmpty(), () -> {
            check("routines (0.21.2): ... 5 put away in all (it was 7: the whole count again after the pause)", farSticks() == 62 + 5 && herSticks() == 3
                    && since("routine_stopped").isEmpty(), "there " + farSticks() + ", she has " + herSticks() + since("routine_stopped"));
            Runner.stopForGood(aya);
        });

        u.then("routines (0.21.2): a Store as her task, paused when all of it was put away", 3000, () -> {
            sticksStart(5, 2);
            chest(farA).setItem(0, new ItemStack(Items.STICK, 10)); // holds the kind, with room
            begin();
            save("rt stored all", """
                    {"steps": [
                      {"do": "store", "items": {"item": "Stick", "count": 2}, "place": "rt far"},
                      {"do": "note", "text": "after the finished store"},
                      {"do": "stay", "hours": 0.5}]}""");
            RoutineTools.run(aya, "rt stored all", "as my task");
        }, () -> storing(Errands.get(aya)) && storedSoFar(Errands.get(aya)) == 2, () -> {
            Runner.suspend(aya, Errands.get(aya), "the self-test");
            check("routines (0.21.2): ... paused with both put away and none left with her", Errands.get(aya) == null && Runner.onTask(aya) && herSticks() == 0, herSticks());
            aya.moveTo(shed.getX() + 0.5, shed.getY(), shed.getZ() - 1.5, 0, 0); // by the shed: a walk to the far place on pick-up would show
        });

        u.then("routines (0.21.2): ... picked up, the step is done", 3000, () -> {},
                () -> !journal("after the finished store").isEmpty() || !since("routine_stopped").isEmpty(), () -> {
            check("routines (0.21.2): ... her routine goes on (it stopped her task: \"she carries no Stick\")", !journal("after the finished store").isEmpty()
                    && since("routine_stopped").isEmpty() && Runner.onTask(aya) && farSticks() == 12, since("routine_stopped") + ", there " + farSticks());
            check("routines (0.21.2): ... without a walk there for it, the trace saying so",
                    trace("store 2 Stick").stream().anyMatch(t -> t.endsWith("nothing left of it to put away after the pause: done"))
                            && aya.blockPosition().distSqr(shed) < aya.blockPosition().distSqr(farSpot), aya.blockPosition());
            Runner.stopForGood(aya);
        });

        // the step's count on pick-up is built from what it had put away plus what she carries (not from what she carries alone)
        u.then("routines (0.21.2): a counted Store of all she carries, paused partway", 3000, () -> {
            sticksStart(5, 5);
            fill(farA, Items.COBBLESTONE, 64);
            chest(farA).setItem(0, new ItemStack(Items.STICK, 62)); // room for 2 of her 5
            begin();
            RoutineTools.run(aya, "rt paused store", "as my task");
        }, () -> storing(Errands.get(aya)) && storedSoFar(Errands.get(aya)) == 2, () -> {
            Runner.suspend(aya, Errands.get(aya), "the self-test");
            check("routines (0.21.2): ... paused with 2 of 5 put away, the other 3 with her", Errands.get(aya) == null && herSticks() == 3, herSticks());
            runFromSavedData("rt paused store");
        });

        u.then("routines (0.21.2): ... picked up, it puts away the 3 she still carries", 3000, () -> {},
                () -> !journal("after the paused store").isEmpty() || !since("routine_stopped").isEmpty(), () -> {
            check("routines (0.21.2): ... all 5 put away (counted from what she carries alone it would end at 3)", farSticks() == 62 + 5 && herSticks() == 0
                    && since("routine_stopped").isEmpty(), "there " + farSticks() + ", she has " + herSticks() + since("routine_stopped"));
            Runner.stopForGood(aya);
        });

        // its count met while she still carries more of the kind; then a listed Store of the same kind, then Store "taken"
        u.then("routines (0.21.2): a Store of part of what she took, paused when its count was met", 3000, () -> {
            sticksStart(5, 0);
            chest(farA).setItem(0, new ItemStack(Items.STICK, 10));
            begin();
            save("rt stored part", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 5}, "place": "rt shed"},
                      {"do": "store", "items": {"item": "Stick", "count": 3}, "place": "rt far"},
                      {"do": "store", "items": {"item": "Stick", "count": 1}, "place": "rt far"},
                      {"do": "store", "items": "taken", "place": "rt shed"},
                      {"do": "note", "text": "after the part store"},
                      {"do": "stay", "hours": 0.5}]}""");
            RoutineTools.run(aya, "rt stored part", "as my task");
        }, () -> storing(Errands.get(aya)) && storedSoFar(Errands.get(aya)) == 3, () -> {
            Runner.suspend(aya, Errands.get(aya), "the self-test");
            check("routines (0.21.2): ... paused with its 3 put away, 2 of what she took still with her", herSticks() == 2 && farSticks() == 13, herSticks() + ", " + farSticks());
            runFromSavedData("rt stored part");
        });

        u.then("routines (0.21.2): ... picked up: that Store is done; the next Store counts from none; Store \"taken\" puts back the last one", 3000, () -> {},
                () -> !journal("after the part store").isEmpty() || !since("routine_stopped").isEmpty(), () -> {
            check("routines (0.21.2): ... skipped with the trace saying so, though she still carried sticks",
                    trace("store 3 Stick").stream().anyMatch(t -> t.endsWith("nothing left of it to put away after the pause: done")), trace("store 3 Stick"));
            check("routines (0.21.2): ... 3 + 1 there, the last 1 back in the shed, none with her", farSticks() == 14 && shedSticks() == 1 && herSticks() == 0
                    && since("routine_stopped").isEmpty(), "far " + farSticks() + ", shed " + shedSticks() + ", hers " + herSticks() + since("routine_stopped"));
            Runner.stopForGood(aya);
        });

        // a reload in the middle of a Store step: her errand read back from her saved data, the step starting over
        u.then("routines (0.21.2): a counted Store run once, the game reloaded partway", 3000, () -> {
            sticksStart(5, 8);
            fill(farA, Items.COBBLESTONE, 64);
            chest(farA).setItem(0, new ItemStack(Items.STICK, 62));
            begin();
            RoutineTools.run(aya, "rt paused store", "once");
        }, () -> {
            Errand e = Errands.get(aya);
            return e != null && e.step() != null && e.step().type() == Errand.Type.STORE && storedSoFar(e) == 2;
        }, () -> {
            net.minecraft.nbt.CompoundTag data = aya.getData(Errands.DATA.get()).copy();
            local.maidbrain.outcomes.Outcomes.quietly(() -> Errands.cancel(aya, true)); // 0.24.0: a reload, not an end, for the outcome log
            aya.setData(Errands.DATA.get(), data);
            mark = now(); // the cancel is not this check's business
            check("routines (0.21.2): ... her errand is back from her saved data with 2 of 5 put away", Errands.get(aya) != null && storedSoFar(Errands.get(aya)) == 2,
                    Errands.get(aya) == null ? "-" : Errands.get(aya).save());
        });

        u.then("routines (0.21.2): ... the step starts over and puts away the 3 still missing", 3000, () -> {}, RoutineSelfTest::runEnded, () -> {
            check("routines (0.21.2): ... 5 put away in all (it was 7)", farSticks() == 62 + 5 && herSticks() == 3 && since("errand_failed").isEmpty(),
                    "there " + farSticks() + ", she has " + herSticks() + since("errand_failed"));
        });

        u.then("routines (0.21.2): a Store of \"taken\" as her task, paused partway, with no room for the rest", 3000, () -> {
            sticksStart(5, 0);
            fill(farA, Items.COBBLESTONE, 64);
            chest(farA).setItem(0, new ItemStack(Items.STICK, 62)); // room for 2 of the 4
            fill(farB, Items.COBBLESTONE, 64);
            begin();
            save("rt paused taken", """
                    {"steps": [
                      {"do": "take", "items": {"item": "Stick", "count": 4}, "place": "rt shed"},
                      {"do": "store", "items": "taken", "place": "rt far"},
                      {"do": "note", "text": "after the short store"},
                      {"do": "stay", "hours": 0.5}]}""");
            RoutineTools.run(aya, "rt paused taken", "as my task");
        }, () -> storing(Errands.get(aya)) && storedSoFar(Errands.get(aya)) == 2, () -> {
            Runner.suspend(aya, Errands.get(aya), "the self-test");
            check("routines (0.21.2): ... paused with 2 of 4 put away", Errands.get(aya) == null && Runner.onTask(aya) && herSticks() == 2, herSticks());
            runFromSavedData("rt paused taken");
        });

        u.then("routines (0.21.2): ... picked up: no room for the other 2, but the Store had put some away", 3000, () -> {},
                () -> !journal("after the short store").isEmpty() || !since("routine_stopped").isEmpty(), () -> {
            check("routines (0.21.2): ... so it worked and her routine goes on (it failed as \"no room\" and stopped her task)",
                    !journal("after the short store").isEmpty() && since("routine_stopped").isEmpty() && Runner.onTask(aya) && herSticks() == 2 && farSticks() == 64,
                    since("routine_stopped") + ", she has " + herSticks() + ", there " + farSticks());
            Runner.stopForGood(aya);
            sticksStart(5, 0);
        });

        // 0.25.0: what she makes of her outcome log: a routine as her task for a few runs, her track record, and the daily
        // line at a forced end of her shift (the shift itself ends in SelfTest's shift checks, with no routine run there)
        u.then("track record (0.25.0): a routine as her task, three runs", 4000, () -> {
            begin();
            aya.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            save("rt track", """
                    {"steps": [{"do": "go_to", "place": "rt a"}, {"do": "go_to", "place": "rt b"}]}""");
            RoutineTools.run(aya, "rt track", "as my task");
        }, () -> now() % 20 == 0 && Errands.get(aya) == null && trackRuns() >= 3, () -> {
            Runner.stopForGood(aya);
            int runs = trackRuns();
            String told = local.maidbrain.outcomes.TrackRecord.shiftEnded(aya);
            check("track record (0.25.0): at the end of her shift, the daily line for her shift report: the routine as her task, its runs, the usual time",
                    told != null && told.matches("(?s).*The routine \"rt track\" as her task: " + runs + " runs done \\(usually [\\d.]+ (s|min)\\)[.,;].*"), told);
            List<Journal.Entry> all = Journal.entries(server, aya.getUUID());
            List<Journal.Entry> j = all.subList(Math.min(journalBefore, all.size()), all.size()).stream()
                    .filter(e -> e.text().matches("(Day shift|Night shift|Her day): the routine \"rt track\" as her task: .*")).toList();
            check("track record (0.25.0): ... in her journal (\"Day shift: the routine ...\", happened, importance 2, a sensor entry)", j.size() == 1
                    && j.getFirst().kind().equals("happened") && j.getFirst().importance() == 2 && j.getFirst().source().equals(Journal.SENSOR), j);
            String again = local.maidbrain.outcomes.TrackRecord.shiftEnded(aya);
            check("track record (0.25.0): ... once: the next shift end has nothing new of it", again == null || !again.contains("rt track"), again);
            String b = local.maidbrain.outcomes.TrackRecord.forMessage(aya, "How is the track routine going?");
            check("track record (0.25.0): her track record in her context, the routine the message names first: as her task, all done, its time, its version",
                    b.split("\n {2}- ")[1].matches("routine \"rt track\": " + runs + " runs \\(as her task\\), all done; a run takes [^;]+; unchanged since day \\d+"), b);
            check("track record (0.25.0): ... within its room (contextChars)", b.length() <= MaidBrainConfig.OUTCOME_CONTEXT_CHARS.get(), b.length());
            // 0.25.1: a routine step's end in her trace carries its step line
            var steps = local.maidbrain.mind.MindTrace.since(aya.getUUID(), 0).stream().filter(x -> x.kind().equals("routine") && x.text().equals("go to rt b: done")).toList();
            String sid = steps.isEmpty() ? "" : steps.getLast().outcome();
            check("mind (0.25.1): a routine step's end in her trace carries its step line (for her master's mark)", sid.startsWith("s-")
                    && local.maidbrain.outcomes.OutcomeFiles.read(server, aya.getUUID()).stream().anyMatch(o -> (o.has("id") ? o.get("id").getAsString() : "").equals(sid)
                    && o.get("kind").getAsString().equals("step") && o.get("op").getAsString().equals("go_to")), sid);
            // 0.25.2: her journal's words for a mark on a routine step: no quotes around the outcome, the routine named
            String marked = steps.isEmpty() ? "" : local.maidbrain.mind.MindFeedback.mark(aya, steps.getLast().seq(), "good", "Well walked.");
            Journal.Entry je = Journal.entries(server, aya.getUUID()).getLast();
            String master = local.maidbrain.world.Errands.masterName(aya);
            check("mind (0.25.2): a mark on a routine step in her journal: \"<master> marked it good: in the routine \\\"rt track\\\", go to rt b: done. <master> said: \\\"...\\\"\"",
                    marked.equals("marked") && je.kind().equals("told")
                            && je.text().equals(master + " marked it good: in the routine \"rt track\", go to rt b: done. " + master + " said: \"Well walked.\""), marked + " | " + je);
        });
        // 0.25.1: her master's Stop in the Mind tab, on her routine task: it ends for good, reported; then her usual ways
        u.then("mind (0.25.1): her master's Stop on her routine task", 2000, () -> {
            begin();
            aya.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            RoutineTools.run(aya, "rt track", "as my task");
        }, () -> now() - mark > 30 && Errands.get(aya) != null && Runner.isTask(Errands.get(aya)), () -> {
            String id = local.maidbrain.outcomes.Outcomes.idOf(aya, Errands.get(aya));
            String r = local.maidbrain.mind.MindFeedback.stop(aya, "usual");
            List<com.google.gson.JsonObject> lines = local.maidbrain.outcomes.OutcomeFiles.read(server, aya.getUUID());
            com.google.gson.JsonObject run = lines.stream().filter(o -> (o.has("id") ? o.get("id").getAsString() : "").equals(id) && o.get("kind").getAsString().equals("run")).findFirst().orElse(null);
            check("mind (0.25.1): Stop: her errand gone, her task Idle (for good), the run's line stopped by her master (mind_stop)",
                    r.equals("stopped") && Errands.get(aya) == null && !Runner.onTask(aya) && run != null && run.get("outcome").getAsString().equals("stopped")
                            && run.get("by").getAsString().equals("master") && run.get("how").getAsString().equals("mind_stop"), r + " " + run);
            com.google.gson.JsonObject fb = lines.getLast();
            check("mind (0.25.1): ... every stop is feedback too: a line with verdict stop on that run, what she was doing, and what then",
                    fb.get("kind").getAsString().equals("feedback") && fb.get("on").getAsString().equals(id) && fb.get("verdict").getAsString().equals("stop")
                            && fb.get("note").getAsString().equals("then back to her usual ways") && fb.get("what").getAsString().contains("rt track"), fb);
            check("mind (0.25.1): ... reported (\"her master stopped her\")", since("errand_cancelled").stream().anyMatch(t -> t.startsWith("Errand stopped (the routine \"rt track\"): her master stopped her.")),
                    since("errand_cancelled"));
            var mk = local.maidbrain.mind.MindTrace.since(aya.getUUID(), 0).stream().filter(x -> x.kind().equals("mark")).toList();
            check("mind (0.25.1): ... in her trace", !mk.isEmpty() && mk.getLast().raw().equals("stop") && mk.getLast().outcome().equals(id), mk.isEmpty() ? "" : mk.getLast());
            check("mind (0.25.1): ... and a Stop with nothing going on says so", local.maidbrain.mind.MindFeedback.stop(aya, "usual").equals("nothing to stop")
                    && local.maidbrain.mind.MindFeedback.stop(aya, "dance").equals("no such fallback"), "");
        });
        u.then("mind (0.25.1): ... she stays stopped", 200, () -> mark = now(), () -> now() - mark > 160, () ->
                check("mind (0.25.1): ... her routine doesn't come back by itself", Errands.get(aya) == null && !Runner.onTask(aya), Errands.get(aya)));
    }

    /** 0.25.0: runs of "rt track" ended since the step began, from her outcome log. */
    static int trackRuns() {
        int n = 0;
        for (com.google.gson.JsonObject o : local.maidbrain.outcomes.OutcomeFiles.read(server, aya.getUUID())) {
            if (o.has("kind") && o.get("kind").getAsString().equals("run") && o.has("routine") && o.get("routine").getAsString().equals("rt track")
                    && o.get("t").getAsLong() >= mark) n++;
        }
        return n;
    }

    /** Sticks only (her Flint stays). */
    /** 0.25.2: a crops object's stages: wheat only, 8 ages, adding up to its total. */
    static boolean stagesFit(@javax.annotation.Nullable com.google.gson.JsonObject c) {
        if (c == null || !c.has("stages")) return false;
        var st = c.getAsJsonObject("stages");
        if (st.size() != 1 || !st.has("minecraft:wheat")) return false;
        var a = st.getAsJsonArray("minecraft:wheat");
        int sum = 0;
        for (var n : a) sum += n.getAsInt();
        return a.size() == 8 && sum == c.get("total").getAsInt();
    }

    static void noSticks(EntityMaid m) {
        var inv = m.getMaidInv();
        for (int i = 0; i < inv.getSlots(); i++) if (inv.getStackInSlot(i).is(Items.STICK)) inv.setStackInSlot(i, ItemStack.EMPTY);
    }
}
