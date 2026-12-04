package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Nullable;
import local.maidbrain.outcomes.OutcomeFiles;
import local.maidbrain.routines.RoutineStore;
import local.maidbrain.routines.Runner;
import local.maidbrain.senses.Recorder;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The test world's second scene, "harvest" (stage 2; Planner's want, the user's go, 2026-12-03): her on the user's
 * ground, running the user's own routine "Harvest Time" (0.26.0: its version 8, the user's of 2026-12-03, which Planner
 * wrote for him: take 16 Wheat Seeds at the storage room, go to the Field, Work as Farm for half an hour, report the
 * Wheat, store it all at the bunker, store all Wheat Seeds at the storage room; version 7 put back only what she took, so
 * her bag filled with seeds) {@code -Ptwharvests} times (3), {@code -Ptwgap} ticks apart from start to start
 * (5000, about as in play), with {@code -Ptwbutterflies} (2) of Naturalist's butterflies about from the start (topped up
 * at flowers to that many by the field at each run's start, since they wander off; {@code -Ptwtopup=off}: not; 0.26.1:
 * {@code -Ptwtopup=N}: N ticks after each run's start instead), in
 * {@code -Ptwterms} (END_OF_HEAT, play's term) with the sprinkler {@code -Ptwsprinkler} (on). The household's places
 * are where they are in play: the storage room and the bunker (her master's marks), the Field (a waypoint on his map,
 * marked here). She is "Skadi", favorability level 3 as in play, schedule All, home mode {@code -Ptwhome} (on: her home
 * area round the map's "Home"), with a card for the bunker's keycard door (code 4242 here: the door's code isn't in the
 * region files). The storage room's chest has 64 Wheat Seeds; the bunker's barrels start empty.
 *
 * <p>Truth (beside field-growth's: the field sampled every {@code -Ptwsample} ticks and every change of a crop): a change
 * she made is {@code cause: "her"} with {@code what} cut, planted or cut_and_planted (a crop cut or planted within 3.5
 * blocks of her: TLM's Farm task breaks and plants by itself, through no event a scene can tell apart); every sample has
 * {@code her} (where she is, her task, her errand as the console words it, Wheat and Wheat Seeds in her bag); each run
 * has a {@code run_start} and a {@code run_end} line with the containers at the storage room and the bunker (what's in
 * them: Wheat, Wheat Seeds). Beside the truth in the run folder: her outcome log ({@code outcomes-Skadi.jsonl}) and a
 * recording of her senses over the whole scene ({@code senses-Skadi.jsonl}), started 20 ticks after she's spawned.
 */
final class TestWorldHarvest extends TestWorldField {
    static final String MAID = "Skadi", ROUTINE = "Harvest Time";
    /** The household's places as in play (the storage room and the bunker marked by her master; the Field his map's). */
    static final BlockPos STORAGE = new BlockPos(45, 66, 18), BUNKER = new BlockPos(18, 66, -15), FIELD = new BlockPos(53, 66, 9);
    /** The map's "Home": where she's spawned, and her home area's middle. */
    static final BlockPos HOME = new BlockPos(38, 66, -4);
    /** The storage room's chest (the left half of the double chest at the west wall), and the bunker's keycard door. */
    static final BlockPos SEED_CHEST = new BlockPos(44, 66, 17), DOOR = new BlockPos(20, 66, -14);
    static final int CARD_CODE = 4242, CARD_COLOUR = 0x00AAFF;
    /** A run that hasn't ended this many ticks after it started is logged as timed out, and the scene goes on. */
    static final int RUN_MAX = 12000;
    static final UUID MASTER = UUID.nameUUIDFromBytes("MaidBrainTestWorldMaster".getBytes(StandardCharsets.UTF_8));

    final int harvests = Integer.getInteger("maidbrain.testworld.harvests", 3);
    final int gap = Integer.getInteger("maidbrain.testworld.gap", 5000);
    final int after = Integer.getInteger("maidbrain.testworld.after", 2000);
    final int settle = 100;
    final String term = System.getProperty("maidbrain.testworld.terms", "END_OF_HEAT").split(",")[0].trim();
    final boolean sprinklerOn = !System.getProperty("maidbrain.testworld.sprinkler", "on").split(",")[0].trim().equals("off");
    final int flyCount = Integer.parseInt(System.getProperty("maidbrain.testworld.butterflies", "2").split(",")[0].trim());
    final boolean homeMode = !System.getProperty("maidbrain.testworld.home", "on").trim().equals("off");
    /** At each run's start, butterflies are added at flowers until {@code flyCount} are by the field again (they wander off). */
    final boolean topUp = !System.getProperty("maidbrain.testworld.topup", "on").trim().equals("off");
    /**
     * 0.26.1 (Planner's ask): {@code -Ptwtopup=N} tops up N ticks after each run's start instead (2500: halfway through the
     * default gap), the first run's too, so that butterflies come while she's away as in play; -1: at the run's start.
     */
    final int topUpAt = topUpTicks(System.getProperty("maidbrain.testworld.topup", "on").trim());
    int toppedUpRun;

    static int topUpTicks(String v) {
        try {
            return Math.max(0, Integer.parseInt(v));
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
    /** 0.26.0: a tick-by-tick trace in the server log of the first {@code -Ptwtrace} ticks of each walk to the bunker (0: none). */
    final int traceTicks = Integer.getInteger("maidbrain.testworld.trace", 0);
    /** 0.26.0: another routine to run in its place (a JSON file's path; its "routine" names it): for trying a variant, an until say. */
    final String routineFile = System.getProperty("maidbrain.testworld.routine", "").trim();
    /**
     * 0.26.4 (Planner's ask): a folder whose every {@code *.json} is saved too, under its own "routine" name (its file's
     * name without one), right after the scene's routine: the routines that one calls.
     */
    final String alsoFolder = System.getProperty("maidbrain.testworld.also", "").trim();
    /** The names the {@link #alsoFolder}'s routines were saved under. */
    final java.util.List<String> alsoSaved = new java.util.ArrayList<>();
    long walkSeenAt = -1;

    String json = "";
    @Nullable
    EntityMaid her;
    FakePlayer master;
    boolean keycards;
    long sceneTick;
    int runs;
    long runStartedAt = -1, afterFrom = -1;
    boolean runSeen;
    @Nullable
    Path sensesFile;

    enum Step { SETTLE, RUNNING, WAIT, AFTER }

    Step step = Step.SETTLE;

    @Override
    public String name() {
        return "harvest";
    }

    @Override
    public JsonObject settings() {
        JsonObject o = new JsonObject();
        o.addProperty("harvests", harvests);
        o.addProperty("gap", gap);
        o.addProperty("after_last", after);
        o.addProperty("sample_every", sample);
        o.addProperty("seed", seed);
        o.addProperty("term", term);
        o.addProperty("sprinkler", sprinklerOn);
        o.addProperty("butterflies", flyCount);
        o.addProperty("butterflies_topped_up", !topUp ? "no" : topUpAt >= 0 ? topUpAt + " ticks after each run's start, to " + flyCount + " by the field"
                : "at each run's start, to " + flyCount + " by the field");
        o.addProperty("maid", MAID);
        o.addProperty("home_mode", homeMode ? "on, round " + pos(HOME) : "off");
        o.addProperty("favorability", 384);
        o.addProperty("routine", routineFile.isEmpty() ? ROUTINE + " (the user's version 8, src/selftest/resources/maidbrainselftest/testworld/harvest-time.json)"
                : ROUTINE + " from " + routineFile);
        if (!routineFile.isEmpty()) o.addProperty("routine_json", json);
        if (!alsoFolder.isEmpty()) { // 0.26.4
            o.addProperty("also", alsoFolder);
            com.google.gson.JsonArray a = new com.google.gson.JsonArray();
            alsoSaved.forEach(a::add);
            o.add("also_saved", a);
        }
        JsonObject places = new JsonObject();
        places.addProperty("storage room", pos(STORAGE));
        places.addProperty("bunker", pos(BUNKER));
        places.addProperty("Field", pos(FIELD));
        o.add("places", places);
        o.addProperty("keycard_door", keycards ? pos(DOOR) + ", code " + CARD_CODE + ", her card in her bag" : "Create: Lights & Controls not loaded");
        o.addProperty("seeds", "64 Wheat Seeds in the chest at " + pos(SEED_CHEST));
        JsonArray cs = new JsonArray();
        for (BlockPos p : crops) cs.add(pos(p));
        o.add("crops", cs);
        JsonArray a = new JsonArray();
        if (startAges != null) for (int x : startAges) a.add(x);
        o.add("start_ages", a);
        o.addProperty("butterfly_type", butterfly == null ? "none (Naturalist not loaded)" : "naturalist:butterfly");
        return o;
    }

    static String pos(BlockPos p) {
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    @Override
    public void start(ServerLevel level) {
        findField(level);
        try (InputStream in = routineFile.isEmpty() ? TestWorldHarvest.class.getResourceAsStream("/maidbrainselftest/testworld/harvest-time.json")
                : Files.newInputStream(Path.of(routineFile))) {
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException | NullPointerException ex) {
            throw new IllegalStateException((routineFile.isEmpty() ? "harvest-time.json" : routineFile) + " doesn't load", ex);
        }
        TestWorld.command("time set 1000");
        if (!setTerm(term)) SelfTest.LOG.warn("[TESTWORLD] harvest: no solar term \"{}\"", term);
        resetField(level, sprinklerOn && sprinklerMod);
        spawnButterflies(level, flyCount, new Random(seed * 1000 + 7));
        // the household: her master (not in the world), his places and his routine
        master = FakePlayerFactory.get(level, new GameProfile(MASTER, "TestWorldMaster"));
        Places places = Places.get(level.getServer());
        places.mark(MASTER, new Places.Place("storage room", "minecraft:overworld", STORAGE, "Where Master keeps our supplies", "test world", 1));
        places.mark(MASTER, new Places.Place("bunker", "minecraft:overworld", BUNKER, "", "test world", 1));
        places.mark(MASTER, new Places.Place("Field", "minecraft:overworld", FIELD, "", "test world", 1));
        RoutineStore.get(level.getServer()).put(MASTER, ROUTINE, json, RoutineStore.YOU, 1);
        saveAlso(level);
        // the seeds, and the bunker's barrels empty
        if (level.getBlockEntity(SEED_CHEST) instanceof Container c) {
            c.clearContent();
            c.setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        }
        // the keycard door with a code she has a card for
        keycards = BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse("create_lac:glass_keycard_door"));
        if (keycards && level.getBlockEntity(DOOR) instanceof com.mouba.create_lac.block.KeycardDoorBlockEntity be) be.configure(CARD_CODE, CARD_COLOUR, master);
        // no maids from an earlier run
        for (Entity e : level.getEntities(EntityMaid.TYPE, new AABB(TestWorld.ground.x0, 0, TestWorld.ground.z0, TestWorld.ground.x0 + TestWorld.ground.w,
                200, TestWorld.ground.z0 + TestWorld.ground.d), e -> true)) e.discard();
        her = EntityMaid.TYPE.create(level);
        her.moveTo(HOME.getX() + 0.5, HOME.getY(), HOME.getZ() + 0.5, 0, 0);
        her.setCustomName(Component.literal(MAID));
        her.setTame(true, false);
        her.setOwnerUUID(MASTER);
        her.setSchedule(MaidSchedule.ALL);
        her.setFavorability(384);
        level.addFreshEntity(her);
        if (homeMode) {
            her.getSchedulePos().load(SelfTest.schedulePos(HOME, "minecraft:overworld", true), her);
            her.setHomeModeEnable(true);
            her.getSchedulePos().restrictTo(her);
        }
        if (keycards) {
            ItemStack blank = new ItemStack(com.mouba.create_lac.register.ModItems.CARD.get());
            ItemHandlerHelper.insertItem(her.getMaidInv(), com.mouba.create_lac.item.CardHelper.encode(blank, CARD_CODE, CARD_COLOUR), false);
        }
        SelfTest.LOG.info("[TESTWORLD] harvest: {} crops (ages {}), the sprinkler {}, {} butterflies, {} at Home; {} runs of {} {} ticks apart (term now {})",
                crops.size(), java.util.Arrays.toString(startAges), sprinklerOn && sprinklerMod ? "in" : "out", flyCount, MAID, harvests, ROUTINE, gap, term(level));
        TestWorld.manifest(); // again, with what was found
        TestWorld.truth(sample(level, "start"));
    }

    @Override
    public boolean tick(ServerLevel level) {
        sceneTick++;
        changes(level, her);
        if (traceTicks > 0 && her != null) walkTrace();
        if (sceneTick % sample == 0) TestWorld.truth(sample(level, "sample"));
        if (topUp && topUpAt >= 0 && runs > 0 && toppedUpRun < runs && runStartedAt >= 0 && sceneTick - runStartedAt >= topUpAt
                && (step == Step.RUNNING || step == Step.WAIT)) topUp(level); // 0.26.1
        if (her == null || !her.isAlive()) {
            SelfTest.LOG.error("[TESTWORLD] harvest: {} is gone ({}); the scene ends", MAID, her == null ? "never spawned" : her.getRemovalReason());
            return finishUp(level);
        }
        switch (step) {
            case SETTLE -> {
                if (sceneTick == 20) {
                    String r = Recorder.start(her, "the test world");
                    sensesFile = Recorder.file(her.getUUID());
                    SelfTest.LOG.info("[TESTWORLD] harvest: {}", r);
                }
                if (sceneTick >= settle) startRun(level);
            }
            case RUNNING -> {
                Errand e = Errands.get(her);
                boolean ours = e != null && Runner.isRoutine(e);
                if (ours) runSeen = true;
                boolean timedOut = sceneTick - runStartedAt > RUN_MAX;
                if (runSeen && !ours || timedOut) {
                    endRun(level, timedOut);
                    if (runs >= harvests) {
                        step = Step.AFTER;
                        afterFrom = sceneTick;
                    } else step = Step.WAIT;
                }
            }
            case WAIT -> {
                if (sceneTick - runStartedAt >= gap) startRun(level);
            }
            case AFTER -> {
                if (sceneTick - afterFrom >= after) return finishUp(level);
            }
        }
        return false;
    }

    /** 0.26.0: the slow starts to the bunker (Planner's find 2): where she is and what moves her, a line a tick. */
    void walkTrace() {
        Errand e = Errands.get(her);
        local.maidbrain.world.Errand.Step st = e == null ? null : e.step();
        boolean toBunker = st != null && st.type() == local.maidbrain.world.Errand.Type.GO_TO && "bunker".equals(st.label());
        if (!toBunker) {
            walkSeenAt = -1;
            return;
        }
        if (walkSeenAt < 0) walkSeenAt = sceneTick;
        long k = sceneTick - walkSeenAt;
        if (k > traceTicks) return;
        var brain = her.getBrain();
        var wt = brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        var nav = her.getNavigation();
        var path = nav.getPath();
        SelfTest.LOG.info("[TESTWORLD] walk {} +{}: at {} {} {} v {} {} | task {} | acts {} | walk target {} | nav {} done {} next {} end {} | speed {}", runs, k,
                Math.round(her.getX() * 100) / 100.0, Math.round(her.getY() * 100) / 100.0, Math.round(her.getZ() * 100) / 100.0,
                Math.round(her.getDeltaMovement().horizontalDistance() * 1000) / 1000.0, her.onGround() ? "ground" : "air",
                her.getTask().getUid().getPath(), brain.getActiveActivities().stream().map(a -> a.getName()).toList(),
                wt.map(w -> w.getTarget().currentBlockPosition().toShortString() + " @" + w.getSpeedModifier()).orElse("-"),
                nav.getClass().getSimpleName(), nav.isDone(), path == null || path.isDone() ? "-" : path.getNextNodePos().toShortString(),
                path == null ? "-" : path.getTarget().toShortString(), Math.round(nav.getPath() == null ? 0 : her.getSpeed() * 1000) / 1000.0);
    }

    void startRun(ServerLevel level) {
        runs++;
        runStartedAt = sceneTick;
        runSeen = false;
        int added = 0;
        if (topUp && topUpAt < 0 && runs > 1 && butterfly != null) {
            int near = level.getEntities(butterfly, NEAR, e -> true).size();
            added = addButterflies(level, Math.max(0, flyCount - near), new Random(seed * 1000 + 7 + runs));
        }
        Errands.Taken taken = Runner.runOnce(her, ROUTINE, json);
        JsonObject o = sample(level, "run_start");
        o.addProperty("run", runs);
        o.addProperty("taken", taken.how().name().toLowerCase(java.util.Locale.ROOT) + (taken.detail().isEmpty() ? "" : ": " + taken.detail()));
        o.add("containers", containers(level));
        if (butterfly != null) o.addProperty("butterflies_added", added);
        TestWorld.truth(o);
        SelfTest.LOG.info("[TESTWORLD] harvest: run {} of {} ({}), the field's stages {}, {} butterflies added", runs, ROUTINE, taken.how(), o.get("stages"), added);
        step = taken.how() == Errands.How.REFUSED ? Step.WAIT : Step.RUNNING;
    }

    /** 0.26.1: the butterflies topped up {@code -Ptwtopup} ticks after a run's start, with a truth line of their own. */
    void topUp(ServerLevel level) {
        toppedUpRun = runs;
        if (butterfly == null) return;
        int near = level.getEntities(butterfly, NEAR, e -> true).size();
        int added = addButterflies(level, Math.max(0, flyCount - near), new Random(seed * 1000 + 7 + runs));
        JsonObject o = sample(level, "topup");
        o.addProperty("run", runs);
        o.addProperty("butterflies_before", near); // by the field before the top-up (the sample's butterflies_near is after)
        o.addProperty("butterflies_added", added);
        TestWorld.truth(o);
        SelfTest.LOG.info("[TESTWORLD] harvest: {} ticks into run {}, {} butterflies by the field, {} added", sceneTick - runStartedAt, runs, near, added);
    }

    void endRun(ServerLevel level, boolean timedOut) {
        JsonObject o = sample(level, "run_end");
        o.addProperty("run", runs);
        o.addProperty("ticks", sceneTick - runStartedAt);
        if (timedOut) o.addProperty("timed_out", true);
        o.add("containers", containers(level));
        TestWorld.truth(o);
        SelfTest.LOG.info("[TESTWORLD] harvest: run {} ended after {} ticks{}, the field's stages {}, in her bag {}", runs, sceneTick - runStartedAt,
                timedOut ? " (timed out)" : "", o.get("stages"), o.getAsJsonObject("her").get("bag"));
    }

    /** Stops her recording, waits for her files and copies them beside the truth; true (the scene is done). */
    boolean finishUp(ServerLevel level) {
        TestWorld.truth(sample(level, "end"));
        if (her != null) {
            Recorder.stop(her.getUUID(), "the test world's scene ended", level.getGameTime());
            Recorder.sync();
            OutcomeFiles.flush();
            copy(sensesFile, "senses-" + MAID + ".jsonl");
            copy(OutcomeFiles.file(level.getServer(), her.getUUID()), "outcomes-" + MAID + ".jsonl");
        }
        return true;
    }

    static void copy(@Nullable Path from, String as) {
        if (from == null || !Files.isRegularFile(from)) {
            SelfTest.LOG.warn("[TESTWORLD] harvest: nothing to copy as {} ({})", as, from);
            return;
        }
        try {
            Files.copy(from, TestWorld.out.resolve(as), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            SelfTest.LOG.error("[TESTWORLD] harvest: can't copy {}", from, ex);
        }
    }

    @Override
    JsonObject line(String kind) {
        JsonObject o = new JsonObject();
        o.addProperty("kind", kind);
        o.addProperty("run", runs);
        o.addProperty("tick", sceneTick);
        o.addProperty("t", TestWorld.level.getGameTime());
        return o;
    }

    @Override
    JsonObject sample(ServerLevel level, String kind) {
        JsonObject o = super.sample(level, kind);
        if (her != null) {
            JsonObject h = new JsonObject();
            h.addProperty("x", Math.round(her.getX() * 100) / 100.0);
            h.addProperty("y", Math.round(her.getY() * 100) / 100.0);
            h.addProperty("z", Math.round(her.getZ() * 100) / 100.0);
            h.addProperty("task", her.getTask().getUid().toString());
            Errand e = Errands.get(her);
            if (e != null) h.addProperty("errand", e.kind);
            String doing = Runner.describe(her);
            if (doing != null && !doing.isEmpty()) h.addProperty("doing", doing);
            JsonObject bag = new JsonObject();
            bag.addProperty("wheat", count(her, Items.WHEAT.getDefaultInstance()));
            bag.addProperty("wheat_seeds", count(her, Items.WHEAT_SEEDS.getDefaultInstance()));
            h.add("bag", bag);
            o.add("her", h);
        }
        return o;
    }

    /** What's in the containers within 4 blocks (2 up or down) of the storage room and the bunker. */
    static JsonObject containers(ServerLevel level) {
        JsonObject o = new JsonObject();
        Map<String, BlockPos> at = new LinkedHashMap<>();
        at.put("storage room", STORAGE);
        at.put("bunker", BUNKER);
        for (var en : at.entrySet()) {
            int n = 0, wheat = 0, seeds = 0, other = 0;
            for (BlockPos p : BlockPos.betweenClosed(en.getValue().offset(-4, -2, -4), en.getValue().offset(4, 2, 4))) {
                if (!(level.getBlockEntity(p) instanceof Container c)) continue;
                n++;
                for (int i = 0; i < c.getContainerSize(); i++) {
                    ItemStack s = c.getItem(i);
                    if (s.is(Items.WHEAT)) wheat += s.getCount();
                    else if (s.is(Items.WHEAT_SEEDS)) seeds += s.getCount();
                    else if (!s.isEmpty()) other += s.getCount();
                }
            }
            JsonObject c = new JsonObject();
            c.addProperty("containers", n);
            c.addProperty("wheat", wheat);
            c.addProperty("wheat_seeds", seeds);
            c.addProperty("other", other);
            o.add(en.getKey(), c);
        }
        return o;
    }

    /** How many of an item she has: her bag and her hands. */
    static int count(EntityMaid m, ItemStack kind) {
        int n = 0;
        IItemHandler inv = m.getMaidInv();
        for (int i = 0; i < inv.getSlots(); i++) if (ItemStack.isSameItem(inv.getStackInSlot(i), kind)) n += inv.getStackInSlot(i).getCount();
        if (ItemStack.isSameItem(m.getMainHandItem(), kind)) n += m.getMainHandItem().getCount();
        if (ItemStack.isSameItem(m.getOffhandItem(), kind)) n += m.getOffhandItem().getCount();
        return n;
    }

    /** 0.26.4 (Planner's ask, {@code -Ptwalso}): every {@code *.json} in the folder saved under its own "routine" name. */
    void saveAlso(ServerLevel level) {
        if (alsoFolder.isEmpty()) return;
        try (java.util.stream.Stream<Path> files = Files.list(Path.of(alsoFolder))) {
            for (Path f : files.filter(x -> x.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".json")).sorted().toList()) {
                String text = Files.readString(f, StandardCharsets.UTF_8);
                local.maidbrain.routine.Program p = local.maidbrain.routine.ProgramJson.read(text).program();
                String stem = f.getFileName().toString().replaceAll("(?i)\\.json$", "");
                String name = p != null && p.name != null && !p.name.isBlank() ? p.name.trim() : stem;
                RoutineStore.get(level.getServer()).put(MASTER, name, text, RoutineStore.YOU, 1);
                alsoSaved.add(name);
            }
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("-Ptwalso: " + alsoFolder + " doesn't load", ex);
        }
        SelfTest.LOG.info("[TESTWORLD] also saved: {}", alsoSaved);
    }
}
