package local.maidbrainselftest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The test world, stage 1 (the user's go, 2026-12-03, on Planner's proposal {@code m1796286540000-planner-test-world}):
 * {@code ./gradlew runTestworld -Pscene=field-growth} runs a scene on a dev server in {@code run-testworld/} whose mods are
 * copied from the pack ({@code tools/testworld/mods.txt}, never committed), on the user's base pasted at its own
 * coordinates ({@code testworld/base-new-world.txt.gz}: x -48..60, z -25..32, from y 58, made by
 * {@code tools/world_export/export_base.py}; a block of a mod that isn't loaded falls back to its vanilla stand-in) with
 * its biome ({@code biomesoplenty:shrubland}, the base's). The ground's chunks are forced as ticking (NeoForge's ticket),
 * so random ticks run there with no player near, at the game's own rate (never {@code randomTickSpeed}); game time runs in
 * the game's sprint mode. Each run leaves {@code run-testworld/runs/<scene>-<stamp>/}: {@code manifest.json} (the scene,
 * its settings, the mods and their versions) and {@code truth.jsonl} (what the world held: the scene's probes), then the
 * server stops. Scenes: {@link TestWorldField} ("field-growth"), {@link TestWorldHarvest} ("harvest", stage 2: her on the
 * ground, running the user's "Harvest Time"). The world itself is made anew for each run (build.gradle).
 */
final class TestWorld {
    private TestWorld() {}

    static final String SCENE = System.getProperty("maidbrain.testworld", "").trim();
    static final TicketController TICKETS = new TicketController(ResourceLocation.fromNamespaceAndPath("maidbrainselftest", "testworld"));
    static final UUID TICKET_OWNER = UUID.nameUUIDFromBytes("MaidBrainTestWorld".getBytes(StandardCharsets.UTF_8));
    static final String BIOME = "biomesoplenty:shrubland";
    static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    /** A scene: set up once the ground is in, then a tick at a time until it says it's done. */
    interface Scene {
        String name();

        /** Its settings, for the manifest. */
        JsonObject settings();

        void start(ServerLevel level);

        /** True when done. */
        boolean tick(ServerLevel level);
    }

    static MinecraftServer server;
    static ServerLevel level;
    static Path out;
    @Nullable
    static BufferedWriter truth;
    static Scene scene;
    static long ticks = -1;
    static int phase; // 0 pasting, 1 the scene, 2 done
    static Ground ground;

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterTicketControllersEvent e) -> e.register(TICKETS));
        NeoForge.EVENT_BUS.addListener(TestWorld::onStarted);
        NeoForge.EVENT_BUS.addListener(TestWorld::onTick);
        NeoForge.EVENT_BUS.addListener(TestWorldField::onCropGrow);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, TestWorldField::onCropAsk);
    }

    static void onStarted(ServerStartedEvent e) {
        server = e.getServer();
        level = server.overworld();
        scene = switch (SCENE) {
            case "field-growth" -> new TestWorldField();
            case "lookcost" -> new TestWorldLookCost(); // measuring only (2026-12-05)
            case "harvest" -> new TestWorldHarvest();
            default -> null;
        };
        if (scene == null) {
            SelfTest.LOG.error("[TESTWORLD] no scene \"{}\" (scenes: field-growth, harvest)", SCENE);
            server.halt(false);
            return;
        }
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(true, server);
        rules.getRule(GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT).set(2_000_000, server);
        level.setWeatherParameters(6_000_000, 0, false, false);
        try {
            ground = Ground.load("/maidbrainselftest/testworld/base-new-world.txt.gz");
        } catch (IOException ex) {
            SelfTest.LOG.error("[TESTWORLD] the base's ground doesn't load", ex);
            server.halt(false);
            return;
        }
        for (int cx = ground.x0 >> 4; cx <= (ground.x0 + ground.w - 1) >> 4; cx++) {
            for (int cz = ground.z0 >> 4; cz <= (ground.z0 + ground.d - 1) >> 4; cz++) TICKETS.forceChunk(level, TICKET_OWNER, cx, cz, true, true);
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        out = FMLPaths.GAMEDIR.get().resolve("runs").resolve(scene.name() + "-" + stamp);
        try {
            Files.createDirectories(out);
            truth = Files.newBufferedWriter(out.resolve("truth.jsonl"), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            SelfTest.LOG.error("[TESTWORLD] can't write {}", out, ex);
            server.halt(false);
            return;
        }
        server.tickRateManager().requestGameToSprint(Integer.MAX_VALUE / 2);
        ticks = 0;
        SelfTest.LOG.info("[TESTWORLD] scene {}: pasting the base ({} columns); results in {}", scene.name(), ground.columns.size(), out);
    }

    static void onTick(ServerTickEvent.Post e) {
        if (ticks < 0 || phase == 2) return;
        ticks++;
        if (ticks < 40) return; // the forced chunks load
        try {
            if (phase == 0) {
                if (!ground.paste(level, 1500)) return;
                int done = command("fillbiome " + ground.x0 + " " + (ground.y0 - 16) + " " + ground.z0 + " " + (ground.x0 + ground.w - 1) + " "
                        + (ground.y0 + 72) + " " + (ground.z0 + ground.d - 1) + " " + BIOME);
                SelfTest.LOG.info("[TESTWORLD] the base's biome set to {} ({} blocks), at the Field now {}", BIOME, done,
                        level.getBiome(new BlockPos(50, 66, 8)).unwrapKey().map(k -> k.location().toString()).orElse("?"));
                command("eclipticseasons debug reset surface_biome_cache");
                SelfTest.LOG.info("[TESTWORLD] the base is in ({} blocks of mods not loaded set as their stand-ins: {}); the scene starts", ground.fellBack,
                        ground.missing);
                manifest();
                scene.start(level);
                phase = 1;
                return;
            }
            if (scene.tick(level)) finish();
        } catch (RuntimeException ex) {
            SelfTest.LOG.error("[TESTWORLD] the scene failed", ex);
            finish();
        }
    }

    /** Runs a command as the server, quietly; its result (0 is failure for most). */
    static int command(String cmd) {
        try {
            var src = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);
            return server.getCommands().getDispatcher().execute(cmd, src);
        } catch (Exception ex) {
            SelfTest.LOG.warn("[TESTWORLD] /{} failed: {}", cmd, ex.getMessage());
            return -1;
        }
    }

    /** A line of truth (one JSON object). */
    static void truth(JsonObject o) {
        if (truth == null) return;
        try {
            truth.write(GSON.toJson(o));
            truth.newLine();
        } catch (IOException ex) {
            SelfTest.LOG.error("[TESTWORLD] can't write truth", ex);
        }
    }

    static void manifest() {
        JsonObject m = new JsonObject();
        m.addProperty("scene", scene.name());
        m.addProperty("started", LocalDateTime.now().toString());
        m.addProperty("ground", "base-new-world (the user's \"New World\", region files of 2026-12-03 09:52), x " + ground.x0 + ".." + (ground.x0 + ground.w - 1)
                + ", z " + ground.z0 + ".." + (ground.z0 + ground.d - 1) + ", at its own coordinates");
        m.addProperty("biome", BIOME);
        m.addProperty("stand_ins", ground.fellBack);
        JsonObject mods = new JsonObject();
        ModList.get().getMods().forEach(i -> mods.addProperty(i.getModId(), i.getVersion().toString()));
        m.add("mods", mods);
        m.add("settings", scene.settings());
        try {
            Files.writeString(out.resolve("manifest.json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(m), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            SelfTest.LOG.error("[TESTWORLD] can't write the manifest", ex);
        }
    }

    static void finish() {
        phase = 2;
        try {
            if (truth != null) truth.close();
        } catch (IOException ignored) {
        }
        truth = null;
        server.tickRateManager().stopSprinting();
        SelfTest.LOG.info("[TESTWORLD] DONE: scene {}, {} ticks; results in {}", scene.name(), ticks, out);
        server.halt(false);
    }

    /**
     * The user's ground, in route-new-world's format: a header {@code MBROUTE 1 x0 z0 y0 w d}, the palette (a line a block
     * state; "real|stand-in" for a block of a mod the test world may lack), then a column a line, x-major, as runs
     * {@code index*count} from y0 up. Pasted at its own coordinates.
     */
    static final class Ground {
        int x0, z0, y0, w, d, pasted, fellBack;
        final List<BlockState> palette = new ArrayList<>();
        final List<String> columns = new ArrayList<>();
        final java.util.Set<String> missing = new java.util.TreeSet<>();

        static Ground load(String resource) throws IOException {
            Ground g = new Ground();
            try (var in = TestWorld.class.getResourceAsStream(resource);
                 BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8))) {
                String[] head = r.readLine().split(" ");
                g.x0 = Integer.parseInt(head[2]);
                g.z0 = Integer.parseInt(head[3]);
                g.y0 = Integer.parseInt(head[4]);
                g.w = Integer.parseInt(head[5]);
                g.d = Integer.parseInt(head[6]);
                int n = Integer.parseInt(r.readLine().trim());
                for (int i = 0; i < n; i++) {
                    String s = r.readLine().trim();
                    String[] two = s.split("\\|");
                    BlockState st = parse(two[0]);
                    if (st == null && two.length > 1) {
                        g.fellBack++;
                        g.missing.add(two[0].replaceAll("\\[.*", ""));
                        st = parse(two[1]);
                    }
                    g.palette.add(st == null ? Blocks.AIR.defaultBlockState() : st);
                }
                String line;
                while ((line = r.readLine()) != null && !line.startsWith("FLOWS")) g.columns.add(line);
            }
            return g;
        }

        @Nullable
        static BlockState parse(String s) {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState();
            } catch (Exception e) {
                return null;
            }
        }

        /** Pastes the next columns; true when all are in. */
        boolean paste(ServerLevel level, int perTick) {
            int end = Math.min(columns.size(), pasted + perTick);
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int c = pasted; c < end; c++) {
                int x = x0 + c / d, z = z0 + c % d;
                int y = y0;
                String col = columns.get(c);
                if (!col.isEmpty()) {
                    for (String run : col.split(",")) {
                        int star = run.indexOf('*');
                        int idx = Integer.parseInt(star < 0 ? run : run.substring(0, star));
                        int count = star < 0 ? 1 : Integer.parseInt(run.substring(star + 1));
                        BlockState s = palette.get(idx);
                        for (int k = 0; k < count; k++, y++) {
                            p.set(x, y, z);
                            if (level.getBlockState(p) != s) level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                }
                for (; y <= 110; y++) {
                    p.set(x, y, z);
                    if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            pasted = end;
            return pasted >= columns.size();
        }
    }
}
