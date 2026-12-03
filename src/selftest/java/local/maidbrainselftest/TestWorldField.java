package local.maidbrainselftest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * The test world's first scene, "field-growth" (Planner's want: how the user's Field grows between her harvests, which
 * play can't take apart): the Field (24 wheat on farmland, x 48..52, z 6..10, the Farm &amp; Charm water sprinkler set into
 * its middle at 50 65 8) reset to the ages it had when the region files were copied ([10,3,2,2,6,0,1,0] by stage), then
 * left alone for a round of {@code -Ptwticks} game ticks (24000, a day), {@code -Ptwrounds} rounds (2) of each variant:
 * Ecliptic Seasons' solar term ({@code -Ptwterms}: SUMMER_SOLSTICE and END_OF_HEAT, the user's now), the sprinkler in or
 * taken out ({@code -Ptwsprinkler}: on, off; out, its block is coarse dirt and the farmland starts at moisture 7, as it
 * was), and Naturalist's butterflies ({@code -Ptwbutterflies}: 0 or 4, spawned at flowers by the field, none else:
 * mob spawning is off). Truth lines: a sample every {@code -Ptwsample} ticks (200) with every crop's age and the moisture
 * of its farmland, the butterflies near and how many carry nectar; every change of a crop as it happens, with its cause
 * where the game says it (a random tick's growth fires NeoForge's CropGrowEvent.Post; a butterfly's or bone meal's
 * doesn't), and the nearest butterfly's distance; a summary at each round's end.
 */
class TestWorldField implements TestWorld.Scene {
    static final int FX0 = 48, FX1 = 52, FZ0 = 6, FZ1 = 10, FY = 66;
    static final BlockPos SPRINKLER = new BlockPos(50, 65, 8);
    /** Where butterflies are counted: the field and 8 blocks around it. */
    static final AABB NEAR = new AABB(FX0 - 8, FY - 3, FZ0 - 8, FX1 + 9, FY + 8, FZ1 + 9);

    record Variant(String term, boolean sprinkler, int butterflies) {
        String name() {
            return term + (sprinkler ? ", sprinkler" : ", no sprinkler") + ", " + butterflies + " butterflies";
        }
    }

    record Round(int index, Variant v, int rep) {}

    final int roundTicks = Integer.getInteger("maidbrain.testworld.ticks", 24000);
    final int rounds = Integer.getInteger("maidbrain.testworld.rounds", 2);
    final int sample = Integer.getInteger("maidbrain.testworld.sample", 200);
    final long seed = Long.getLong("maidbrain.testworld.seed", 1L);
    final List<String> terms = list("maidbrain.testworld.terms", "SUMMER_SOLSTICE,END_OF_HEAT");
    final List<String> sprinklers = list("maidbrain.testworld.sprinkler", "on,off");
    final List<String> flies = list("maidbrain.testworld.butterflies", "0,4");

    final List<Round> plan = new ArrayList<>();
    final List<BlockPos> crops = new ArrayList<>();
    final List<BlockPos> flowers = new ArrayList<>();
    int[] startAges, ages;
    BlockState sprinklerState;
    boolean sprinklerMod;
    @Nullable
    EntityType<?> butterfly;
    int index = -1;
    long roundTick;
    Round cur;
    int randomGrowths, otherGrowths;

    /** Crops a random tick grew this tick (NeoForge's CropGrowEvent.Post). */
    static final Set<BlockPos> GREW = new HashSet<>();

    static void onCropGrow(CropGrowEvent.Post e) {
        GREW.add(e.getPos().immutable());
    }

    /** Random ticks that reached a crop of the field this round, and how the season's mod (or the game) answered them. */
    static int asked, refused, forced;

    /** Last of all listeners: what was decided for a random tick at a crop (Ecliptic Seasons answers on this event). */
    static void onCropAsk(CropGrowEvent.Pre e) {
        BlockPos p = e.getPos();
        if (p.getY() != FY || p.getX() < FX0 || p.getX() > FX1 || p.getZ() < FZ0 || p.getZ() > FZ1) return;
        asked++;
        if (e.getResult() == CropGrowEvent.Pre.Result.DO_NOT_GROW) refused++;
        else if (e.getResult() == CropGrowEvent.Pre.Result.GROW) forced++;
    }

    static List<String> list(String prop, String def) {
        List<String> out = new ArrayList<>();
        for (String s : System.getProperty(prop, def).split(",")) if (!s.isBlank()) out.add(s.trim());
        return out;
    }

    @Override
    public String name() {
        return "field-growth";
    }

    @Override
    public JsonObject settings() {
        JsonObject o = new JsonObject();
        o.addProperty("round_ticks", roundTicks);
        o.addProperty("rounds_per_variant", rounds);
        o.addProperty("sample_every", sample);
        o.addProperty("seed", seed);
        JsonArray vs = new JsonArray();
        for (Round r : plan) if (r.rep() == 0) vs.add(r.v().name());
        o.add("variants", vs);
        JsonArray cs = new JsonArray();
        for (BlockPos p : crops) cs.add(p.getX() + " " + p.getY() + " " + p.getZ());
        o.add("crops", cs);
        JsonArray a = new JsonArray();
        if (startAges != null) for (int x : startAges) a.add(x);
        o.add("start_ages", a);
        o.addProperty("sprinkler", SPRINKLER.getX() + " " + SPRINKLER.getY() + " " + SPRINKLER.getZ() + (sprinklerMod ? "" : " (Farm & Charm not loaded: no sprinkler)"));
        o.addProperty("butterfly_type", butterfly == null ? "none (Naturalist not loaded)" : "naturalist:butterfly");
        o.addProperty("flowers_for_butterflies", flowers.size());
        return o;
    }

    @Override
    public void start(ServerLevel level) {
        findField(level);
        int i = 0;
        for (String t : terms) {
            for (String s : sprinklers) {
                if (s.equals("on") && !sprinklerMod) continue;
                for (String f : flies) {
                    int n = Integer.parseInt(f);
                    if (n > 0 && butterfly == null) continue;
                    for (int rep = 0; rep < rounds; rep++) plan.add(new Round(i++, new Variant(t, s.equals("on"), n), rep));
                }
            }
        }
        SelfTest.LOG.info("[TESTWORLD] field-growth: {} crops (ages {}), the sprinkler {}, {} flowers, {} rounds of {} ticks", crops.size(),
                java.util.Arrays.toString(startAges), sprinklerMod ? "in" : "missing", flowers.size(), plan.size(), roundTicks);
        TestWorld.manifest(); // again, now with the plan
    }

    /** The Field's crops and the ages they had when copied, the sprinkler, Naturalist's butterfly and the flowers near. */
    void findField(ServerLevel level) {
        for (int x = FX0; x <= FX1; x++) {
            for (int z = FZ0; z <= FZ1; z++) {
                BlockPos p = new BlockPos(x, FY, z);
                if (level.getBlockState(p).getBlock() instanceof CropBlock) crops.add(p);
            }
        }
        startAges = new int[crops.size()];
        ages = new int[crops.size()];
        for (int i = 0; i < crops.size(); i++) startAges[i] = age(level, crops.get(i));
        sprinklerState = level.getBlockState(SPRINKLER);
        sprinklerMod = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(sprinklerState.getBlock()).getNamespace().equals("farm_and_charm");
        butterfly = EntityType.byString("naturalist:butterfly").orElse(null);
        for (BlockPos p : BlockPos.betweenClosed(FX0 - 7, FY, FZ0 - 7, FX1 + 7, FY, FZ1 + 7)) {
            if (level.getBlockState(p).is(BlockTags.FLOWERS) || level.getBlockState(p).is(BlockTags.SMALL_FLOWERS)) flowers.add(p.immutable());
        }
    }

    @Override
    public boolean tick(ServerLevel level) {
        if (cur == null) {
            index++;
            if (index >= plan.size()) return true;
            cur = plan.get(index);
            roundTick = 0; // before setUp, whose round_start line carries it (Planner: it read 24000 from the second round on)
            setUp(level);
            GREW.clear();
            return false;
        }
        roundTick++;
        changes(level, null);
        if (roundTick % sample == 0) TestWorld.truth(sample(level, "sample"));
        if (roundTick >= roundTicks) {
            JsonObject o = sample(level, "round_end");
            int gain = 0;
            for (int i = 0; i < crops.size(); i++) gain += ages[i] - startAges[i];
            o.addProperty("stages_gained", gain);
            o.addProperty("per_crop", Math.round(1000.0 * gain / Math.max(1, crops.size())) / 1000.0);
            o.addProperty("random_tick_growths", randomGrowths);
            o.addProperty("other_growths", otherGrowths);
            o.addProperty("random_ticks_at_crops", asked);
            o.addProperty("refused_by_season", refused);
            o.addProperty("made_to_grow", forced);
            TestWorld.truth(o);
            SelfTest.LOG.info("[TESTWORLD] field-growth round {} ({} #{}): {} stages over {} crops in {} ticks ({} by random ticks, {} other; {} random ticks at crops, {} refused by the season, {} made to grow)",
                    cur.index(), cur.v().name(), cur.rep() + 1, gain, crops.size(), roundTicks, randomGrowths, otherGrowths, asked, refused, forced);
            cur = null;
        }
        return false;
    }

    /**
     * The crops' changes since the last tick, a truth line each, with the cause where it's known: a random tick (NeoForge's
     * CropGrowEvent.Post), {@code her} (a scene with her in it: a crop cut or planted within reach of her, 3.5 blocks), a
     * reset or a break, or other (a butterfly's or bone meal's growth fires no event).
     */
    void changes(ServerLevel level, @Nullable net.minecraft.world.entity.LivingEntity her) {
        for (int i = 0; i < crops.size(); i++) {
            int a = age(level, crops.get(i));
            if (a != ages[i]) {
                BlockPos p = crops.get(i);
                boolean random = GREW.contains(p);
                boolean byHer = !random && her != null && (a < ages[i] || ages[i] < 0)
                        && her.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= REACH * REACH;
                if (random) randomGrowths++;
                else if (!byHer && a > ages[i]) otherGrowths++;
                double fly = nearestButterfly(level, p);
                JsonObject o = line("change");
                o.addProperty("crop", i);
                o.addProperty("from", ages[i]);
                o.addProperty("to", a);
                o.addProperty("cause", random ? "random_tick" : byHer ? "her" : a < ages[i] ? "reset_or_broken" : "other");
                if (byHer) o.addProperty("what", ages[i] < 0 ? "planted" : a < 0 ? "cut" : "cut_and_planted");
                if (fly >= 0) o.addProperty("butterfly_dist", Math.round(fly * 10) / 10.0);
                TestWorld.truth(o);
                ages[i] = a;
            }
        }
        GREW.clear();
    }

    /** How near her a crop that's cut or planted counts as her doing (blocks, from the crop's middle). */
    static final double REACH = 3.5;

    /** The sprinkler in or out, the field at the ages it was copied with, its farmland at moisture 7. */
    void resetField(ServerLevel level, boolean sprinkler) {
        level.setBlock(SPRINKLER, sprinkler ? sprinklerState : Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_ALL);
        for (int i = 0; i < crops.size(); i++) {
            BlockPos p = crops.get(i);
            BlockState land = level.getBlockState(p.below());
            if (land.getBlock() instanceof FarmBlock) level.setBlock(p.below(), land.setValue(FarmBlock.MOISTURE, 7), Block.UPDATE_ALL);
            BlockState c = level.getBlockState(p);
            if (c.getBlock() instanceof CropBlock cb) level.setBlock(p, cb.getStateForAge(startAges[i]), Block.UPDATE_ALL);
            else if (c.isAir() && land.getBlock() instanceof FarmBlock) level.setBlock(p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, startAges[i]), Block.UPDATE_ALL);
            ages[i] = startAges[i];
        }
    }

    /** Butterflies: none on the ground but {@code n} spawned at flowers by the field. */
    void spawnButterflies(ServerLevel level, int n, Random r) {
        if (butterfly == null) return;
        for (Entity e : level.getEntities(butterfly, new AABB(TestWorld.ground.x0, 0, TestWorld.ground.z0, TestWorld.ground.x0 + TestWorld.ground.w,
                200, TestWorld.ground.z0 + TestWorld.ground.d), e -> true)) e.discard();
        addButterflies(level, n, r);
    }

    /** {@code n} more butterflies at flowers by the field; how many were spawned. */
    int addButterflies(ServerLevel level, int n, Random r) {
        if (butterfly == null) return 0;
        int done = 0;
        for (int k = 0; k < n && !flowers.isEmpty(); k++) {
            BlockPos at = flowers.get(r.nextInt(flowers.size()));
            if (butterfly.spawn(level, at, MobSpawnType.COMMAND) != null) done++;
        }
        return done;
    }

    /** Sets Ecliptic Seasons' solar term (a day into it); false for a name that isn't a term. */
    static boolean setTerm(String term) {
        int termIndex = termIndex(term);
        if (termIndex >= 0) TestWorld.command("eclipticseasons solar set " + (termIndex * 7 + 1));
        return termIndex >= 0;
    }

    void setUp(ServerLevel level) {
        Variant v = cur.v();
        setTerm(v.term());
        resetField(level, v.sprinkler());
        spawnButterflies(level, v.butterflies(), new Random(seed * 1000 + cur.index()));
        randomGrowths = 0;
        otherGrowths = 0;
        asked = refused = forced = 0;
        JsonObject o = sample(level, "round_start");
        TestWorld.truth(o);
        SelfTest.LOG.info("[TESTWORLD] field-growth round {}: {} #{} (term now {})", cur.index(), v.name(), cur.rep() + 1, term(level));
    }

    JsonObject line(String kind) {
        JsonObject o = new JsonObject();
        o.addProperty("kind", kind);
        o.addProperty("round", cur.index());
        o.addProperty("variant", cur.v().name());
        o.addProperty("rep", cur.rep() + 1);
        o.addProperty("tick", roundTick);
        o.addProperty("t", TestWorld.level.getGameTime());
        return o;
    }

    JsonObject sample(ServerLevel level, String kind) {
        JsonObject o = line(kind);
        o.addProperty("day_time", level.getDayTime() % 24000);
        o.addProperty("term", term(level));
        JsonArray a = new JsonArray(), m = new JsonArray();
        int max = 7;
        int[] stages = new int[max + 1];
        for (int i = 0; i < crops.size(); i++) {
            a.add(ages[i]);
            if (ages[i] >= 0 && ages[i] <= max) stages[ages[i]]++;
            BlockState land = level.getBlockState(crops.get(i).below());
            m.add(land.hasProperty(FarmBlock.MOISTURE) ? land.getValue(FarmBlock.MOISTURE) : -1);
        }
        o.add("ages", a);
        JsonArray st = new JsonArray();
        for (int s : stages) st.add(s);
        o.add("stages", st);
        o.add("moisture", m);
        if (butterfly != null) {
            List<? extends Entity> near = level.getEntities(butterfly, NEAR, e -> true);
            int nectar = 0;
            for (Entity e : near) if (hasNectar(e)) nectar++;
            o.addProperty("butterflies_near", near.size());
            o.addProperty("with_nectar", nectar);
        }
        return o;
    }

    static int age(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getBlock() instanceof CropBlock cb ? cb.getAge(s) : -1;
    }

    double nearestButterfly(ServerLevel level, BlockPos p) {
        if (butterfly == null) return -1;
        double best = -1;
        for (Entity e : level.getEntities(butterfly, new AABB(p).inflate(6), x -> true)) {
            double d = Math.sqrt(e.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
            if (best < 0 || d < best) best = d;
        }
        return best;
    }

    static boolean hasNectar(Entity e) {
        try {
            return (boolean) e.getClass().getMethod("hasNectar").invoke(e);
        } catch (ReflectiveOperationException ex) {
            return false;
        }
    }

    static final String[] TERMS = {"BEGINNING_OF_SPRING", "RAIN_WATER", "INSECTS_AWAKENING", "SPRING_EQUINOX", "FRESH_GREEN", "GRAIN_RAIN",
            "BEGINNING_OF_SUMMER", "LESSER_FULLNESS", "GRAIN_IN_EAR", "SUMMER_SOLSTICE", "LESSER_HEAT", "GREATER_HEAT", "BEGINNING_OF_AUTUMN", "END_OF_HEAT",
            "WHITE_DEW", "AUTUMNAL_EQUINOX", "COLD_DEW", "FIRST_FROST", "BEGINNING_OF_WINTER", "LIGHT_SNOW", "HEAVY_SNOW", "WINTER_SOLSTICE", "LESSER_COLD",
            "GREATER_COLD"};

    static int termIndex(String t) {
        for (int i = 0; i < TERMS.length; i++) if (TERMS[i].equalsIgnoreCase(t)) return i;
        return -1;
    }

    /** Ecliptic Seasons' solar term now, by its API (reflection: it's not on the compile class path). */
    static String term(ServerLevel level) {
        try {
            Class<?> api = Class.forName("com.teamtea.eclipticseasons.api.EclipticSeasonsApi");
            Object inst = api.getMethod("getInstance").invoke(null);
            return String.valueOf(api.getMethod("getSolarTerm", net.minecraft.world.level.Level.class).invoke(inst, level));
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return "unknown";
        }
    }
}
