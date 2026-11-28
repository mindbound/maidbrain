package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Scripted scenes for Planner's NAL experiments (the lead's go-ahead on the team channel, 2026-11-28; Planner's specs in
 * {@code messages/m1795862302000-planner-scenes}, {@code m1795864720000-planner-plan} and, for scenes 9 to 13,
 * {@code m1795870275000-planner-v3}): {@code ./gradlew runScenes} (a dev server in {@code run-scenes/} with Touhou Little
 * Maid, Scorched Guns 1.1.6.1 and its needs) runs every round of thirteen scenes and stops; {@code -Pscenes=1,3} only
 * those, {@code -ProundsPerScene=2} only their first rounds, {@code -PscenesSeed=n} (0.23.4) draws the small changes of
 * place and timing from a seed instead of the first run's fixed cycle. Planner's scoring plan
 * ({@code planner/nal-scoring-plan.md}) set the layout's distances and the variants. Each round: a new maid (no AI,
 * awake, at a fixed spot facing east), covers, actors; her senses recorded to
 * {@code logs/maidbrain-senses/<stamp>-S<n>-R<m>.jsonl}; one manifest line per round in
 * {@code logs/maidbrain-scenes-<stamp>.jsonl} (scene, round, parameters, the file, every actor's id with what it held,
 * who fired when). Rounds are numbered from 1 (Planner tunes on odd rounds and reports even ones). Game time runs in
 * the game's sprint mode, so long waits take little real time; {@code t} stays game time.
 *
 * <p>Actors: Pillagers and Husks (no daylight burning) with their goals cleared (they don't wander or attack), a
 * Villager with its AI off; they walk set legs at 2 blocks a second by the game's own movement, so their steps sound as
 * in play, their idle voices off. Villagers, Cows and Pillagers standing still (no AI) as bystanders. A shot is a real
 * Scorched Guns shot through the maid layer's {@code SC2GunCompat.performGunAttack} (any mob can fire through it), at an
 * invulnerable, invisible armour stand on the far side, so it plays the gun's sound where the shooter stands, as a mob's
 * shot does in play.</p>
 */
final class Scenes {
    private Scenes() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(Scenes::onStarted);
        NeoForge.EVENT_BUS.addListener(Scenes::onTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent e) -> {
            if (cur != null && e.getEntity() == cur.maid && !cur.done)
                SelfTest.LOG.warn("[SCENES] S{} R{}: the maid left the world ({}, health {}) at {}", cur.r.scene(), cur.r.round(),
                        cur.maid.getRemovalReason(), cur.maid.getHealth(), cur.maid.position(), new Throwable("who removed her"));
        });
    }

    // ---- the plan ------------------------------------------------------------------------------------------------

    enum Kind {
        SEEN_GUN_HIDES, PLUS_BYSTANDER, TWO_GUNS, NEVER_SEEN_SHOOTER, OTHER_ITEM_HIDES, TOWARD_AND_AWAY, IN_SIGHT, FOLLOWS,
        // 0.23.4, Planner's second set
        TWO_AT_SPOT, BEHIND_GLASS, NOT_WATCHING, OTHER_COVERS, OTHER_KINDS,
        // Planner's labelled cases (m1795872046000-planner-cases)
        CASES,
        // a second kind of sound with a known maker (the user's go-ahead, 2026-11-28): a bell rung beside it, a horn blown
        BELL, HORN,
        // the player side, on the dev client (./gradlew runClientscenes)
        PLAYER_HIDES, PLAYER_IN_SIGHT, PLAYER_NEVER_SEEN
    }

    /**
     * The player side ({@code maidbrain.scenes.player}, {@code ./gradlew runClientscenes}): the scenes run on the dev
     * client's own server with its player as an actor (a stranger to her, in creative so it fires with no ammunition and
     * can't be hurt); only scenes 17 to 19. At the end {@link ScenesClient} closes the client.
     */
    static final boolean PLAYER_MODE = Boolean.getBoolean("maidbrain.scenes.player");
    static volatile boolean finished;

    /**
     * One round: its scene, number, what varies (the delay in seconds, a variant), and the small changes of place and
     * timing: the shift of the covers and everything placed by them in z, how long she watches them first (ticks), and,
     * with a seed, the starts moved by up to half a block.
     */
    record Round(int scene, int round, Kind kind, int delay, String variant, int shift, int watch, double jx, double jz, @Nullable double[] cs) {
        Round(int scene, int round, Kind kind, int delay, String variant, int shift, int watch, double jx, double jz) {
            this(scene, round, kind, delay, variant, shift, watch, jx, jz, null);
        }
    }

    static final List<Round> PLAN = new ArrayList<>();
    static final int[] SHIFTS = {0, 1, -1};
    static final int[] WAITS = {40, 30, 50};
    /** 0.23.4: the seed of the draws ({@code -PscenesSeed}), null for the first run's fixed cycle. */
    @Nullable
    static Long seed;
    static Random draws;

    /**
     * Rounds come in pairs with the same condition (Planner tunes on odd rounds and reports even ones, so both halves hold
     * every condition); within a pair the place and the time she watches them first differ (a fixed cycle over which both
     * halves get every shift; with a seed, drawn: shift -2 to 2, 1.5 to 2.5 s, the starts moved by up to half a block).
     */
    static void scene(int scene, Kind kind, List<String> variants, int[] delays, int reps) {
        pairs(scene, 0, kind, variants, delays, reps);
    }

    /** As {@link #scene}, numbering on from {@code r}; the last round's number. */
    static int pairs(int scene, int r, Kind kind, List<String> variants, int[] delays, int reps) {
        int pair = 0;
        for (int rep = 0; rep < reps / 2; rep++)
            for (String v : variants)
                for (int d : delays) {
                    if (seed == null) {
                        PLAN.add(new Round(scene, ++r, kind, d, v, SHIFTS[pair % 3], WAITS[pair % 3], 0, 0));
                        PLAN.add(new Round(scene, ++r, kind, d, v, SHIFTS[(pair + 1) % 3], WAITS[(pair + 2) % 3], 0, 0));
                    } else for (int i = 0; i < 2; i++)
                        PLAN.add(new Round(scene, ++r, kind, d, v, draws.nextInt(5) - 2, 30 + draws.nextInt(21),
                                Math.round((draws.nextDouble() - 0.5) * 100) / 100.0, Math.round((draws.nextDouble() - 0.5) * 100) / 100.0));
                    pair++;
                }
        return r;
    }

    static void plan() {
        draws = new Random(seed == null ? 0 : seed);
        if (PLAYER_MODE) {
            players();
            return;
        }
        scene(1, Kind.SEEN_GUN_HIDES, List.of("hand seen", "hand out of reach"), new int[]{2, 10, 60, 300}, 4);
        scene(2, Kind.PLUS_BYSTANDER, List.of("villager in sight", "cow in sight", "villager out of sight"), new int[]{2, 10}, 2);
        scene(3, Kind.TWO_GUNS, List.of("two walls, A fires", "two walls, B fires", "same wall, A fires", "same wall, B fires"), new int[]{2, 10}, 2);
        scene(4, Kind.NEVER_SEEN_SHOOTER, List.of("villager in sight"), new int[]{10, 60}, 6);
        scene(5, Kind.OTHER_ITEM_HIDES, List.of("crossbow", "sword"), new int[]{2, 10}, 4);
        scene(6, Kind.TOWARD_AND_AWAY, List.of(""), new int[]{2, 10, 60}, 4);
        scene(7, Kind.IN_SIGHT, List.of(""), new int[]{2}, 10);
        // scene 8: B follows A in exactly 15 of 20 odd rounds and 15 of 20 even ones, then 5 of 20 and 5 of 20 (each
        // half shuffled, with the run's seed or the first run's 20261128): 40 rounds a rate
        int r = 0;
        Random rng = new Random(seed == null ? 20261128L : seed);
        for (int follows : new int[]{15, 5}) {
            List<Boolean> odd = new ArrayList<>(), even = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                odd.add(i < follows);
                even.add(i < follows);
            }
            Collections.shuffle(odd, rng);
            Collections.shuffle(even, rng);
            String rate = follows == 15 ? "3 of 4" : "1 of 4";
            for (int i = 0; i < 20; i++) {
                PLAN.add(new Round(8, ++r, Kind.FOLLOWS, 2, rate + (odd.get(i) ? ", B follows" : ", A alone"), 0, 40, 0, 0));
                PLAN.add(new Round(8, ++r, Kind.FOLLOWS, 2, rate + (even.get(i) ? ", B follows" : ", A alone"), 0, 40, 0, 0));
            }
        }
        // 0.23.4: Planner's second set (m1795870275000-planner-v3)
        scene(9, Kind.TWO_AT_SPOT, List.of("both armed, A fires", "both armed, B fires", "B empty-handed, A fires"), new int[]{2}, 4);
        scene(10, Kind.BEHIND_GLASS, List.of("stands behind the glass", "walks behind the glass"), new int[]{2, 10}, 4);
        scene(11, Kind.NOT_WATCHING, List.of("she turns, it stays and fires", "she turns, it leaves, one unseen fires",
                "she walks off, it stays and fires", "she walks off, it leaves, one unseen fires"), new int[]{2, 10}, 2);
        List<String> covers = new ArrayList<>();
        for (Cover c : OTHER) covers.add(c.name());
        scene(12, Kind.OTHER_COVERS, covers, new int[]{2, 10}, 2);
        scene(13, Kind.OTHER_KINDS, List.of("a Pillager with a crossbow stands by", "a Pillager with empty hands stands by", "no one stands by"),
                new int[]{2, 10}, 2);
        cases();
        sounds();
    }

    static final List<String> SOUND_MAKERS = List.of("Pillager", "Villager", "Husk");
    static final List<String> BELL_BY = List.of("nobody", "a Pillager with a gun", "a Villager, empty-handed", "a Cow");
    static final List<String> HORN_BY = List.of("nobody", "a Pillager with a goat horn", "a Villager, empty-handed", "a Cow");

    /**
     * Scenes 15 and 16, a second kind of sound with a known maker (Planner's question, m1795872046000-planner-cases; the
     * user's go-ahead): 15, a bell rung by the one standing beside it (the sound is the bell's: no creature at its spot,
     * so it reaches her anonymously, like a shot); 16, a goat horn blown by the one holding it (the sound is the
     * creature's own: her ears give it to the creature and link it to its track). Each: in her sight as in scene 14 (a
     * Pillager, a Villager or a Husk; standing by, 1.5 to 6 blocks off, nobody or one of three; 24 rounds), and hidden
     * as in scene 1 (a Pillager walks behind the wall, then rings or blows after 2, 10 or 60 s; 12 rounds).
     */
    static void sounds() {
        for (int sc : new int[]{15, 16}) {
            boolean bell = sc == 15;
            Random rng = new Random(seed == null ? 1500L + sc : seed * 1000003L + 1500L + sc);
            Kind kind = bell ? Kind.BELL : Kind.HORN;
            String verb = bell ? "rings the bell" : "blows the horn";
            int r = 0;
            for (String mk : SOUND_MAKERS)
                for (String by : bell ? BELL_BY : HORN_BY)
                    for (int i = 0; i < 2; i++) PLAN.add(new Round(sc, ++r, kind, 2, mk + " " + verb + ", " + by + " stands by", 0, 30 + rng.nextInt(21), 0, 0,
                            casePlace(rng, false, !by.equals("nobody"))));
            r = pairs(sc, r, kind, List.of("a Pillager walks behind the wall, " + verb), new int[]{2, 10, 60}, 4);
            // Planner's wishes (m1795889860000-planner-cases-run): two at the sound at different distances from it, one
            // makes it; and the maker within 4 blocks of her (in scene 14 nobody that near ever fired)
            for (String v : bell ? List.of("two Villagers at the bell, the nearer to it rings", "two Villagers at the bell, the farther from it rings")
                    : List.of("two Pillagers together, the nearer to her blows the horn", "two Pillagers together, the farther from her blows the horn"))
                for (int i = 0; i < 4; i++) PLAN.add(new Round(sc, ++r, kind, 2, v, 0, 30 + rng.nextInt(21), 0, 0, twoPlace(rng, bell)));
            for (String mk : SOUND_MAKERS)
                for (int i = 0; i < 2; i++)
                    PLAN.add(new Round(sc, ++r, kind, 2, mk + " " + verb + " close to her, nobody stands by", 0, 30 + rng.nextInt(21), 0, 0, closePlace(rng)));
        }
    }

    /** Scenes 15 and 16: the maker 2.5 to 4 blocks from her, up to 35 degrees to a side, nobody by it (as {@link #casePlace}). */
    static double[] closePlace(Random rng) {
        double dist = 2.5 + rng.nextDouble() * 1.5, bearing = (rng.nextDouble() * 2 - 1) * 35;
        return new double[]{Math.round(dist * 100) / 100.0, Math.round(bearing * 10) / 10.0, 0, 0};
    }

    /**
     * Scenes 15 and 16, two at the sound: where it is (8 to 10 blocks off, up to 30 degrees to a side) and the two by it.
     * The bell: one 1 to 1.5 blocks from it, the other 2.5 to 3.5, on her side of it. The horn: the first where the
     * sound would be, the other 1.5 to 3 blocks from it. {distance, bearing, first's x, z, other's x, z} from the spot.
     */
    static double[] twoPlace(Random rng, boolean bell) {
        double dist = 8 + rng.nextDouble() * 2, bearing = (rng.nextDouble() * 2 - 1) * 30;
        double a1 = Math.toRadians(bearing + 180 + (rng.nextDouble() * 2 - 1) * 70), a2 = Math.toRadians(bearing + 180 + (rng.nextDouble() * 2 - 1) * 70);
        double d1 = bell ? 1 + rng.nextDouble() * 0.5 : 0, d2 = bell ? 2.5 + rng.nextDouble() : 1.5 + rng.nextDouble() * 1.5;
        if (!bell) a2 = rng.nextDouble() * 2 * Math.PI;
        double[] c = {dist, bearing, d1 * Math.cos(a1), d1 * Math.sin(a1), d2 * Math.cos(a2), d2 * Math.sin(a2)};
        for (int i = 0; i < c.length; i++) c[i] = Math.round(c[i] * 100) / 100.0;
        return c;
    }

    static final List<String> PLAYER_IN_VIEW = List.of("the player fires, nobody stands by", "the player fires, a Pillager with a gun stands by",
            "a Pillager fires, the player with a gun stands by", "a Pillager fires, the player empty-handed stands by");

    /**
     * The player side (Planner's first request: a person's hand counts for less than a mob's, and both sides need testing):
     * 17, the player walks behind the wall as in scene 1 (seen with a gun, and fires; seen with a sword, takes the gun
     * out of her sight and fires; seen with a gun, and one she never saw fires), after 2, 10 or 60 s; 18, in her sight
     * as in scene 14 (the player fires, alone or with a Pillager with a gun by it; a Pillager fires with the player by
     * it, with a gun or empty-handed); 19, the player behind the wall she never saw fires, a Villager in sight near the
     * spot, as in scene 4.
     */
    static void players() {
        scene(17, Kind.PLAYER_HIDES, List.of("seen with a gun, fires", "seen with a sword, takes the gun out of her sight, fires",
                "seen with a gun, one she never saw fires"), new int[]{2, 10, 60}, 2);
        Random rng = new Random(seed == null ? 1800L : seed * 1000003L + 1800L);
        int r = 0;
        for (int rep = 0; rep < 2; rep++)
            for (String v : PLAYER_IN_VIEW)
                for (int i = 0; i < 2; i++)
                    PLAN.add(new Round(18, ++r, Kind.PLAYER_IN_SIGHT, 2, v, 0, 30 + rng.nextInt(21), 0, 0, casePlace(rng, false, !v.endsWith("nobody stands by"))));
        scene(19, Kind.PLAYER_NEVER_SEEN, List.of("villager in sight"), new int[]{10, 60}, 4);
    }

    /** Scene 14's shooters and bystanders (who stands by: none, or one of these). */
    static final List<String> CASE_SHOOTERS = List.of("Pillager", "Villager", "Husk");
    static final List<String> CASE_BY = List.of("nobody", "a Pillager with a gun", "a Pillager with a crossbow", "a Husk with a sword", "a Villager, empty-handed", "a Cow");

    /**
     * Scene 14, labelled cases (Planner's request m1795872046000-planner-cases, the lead's go-ahead): one fires in her
     * sight, nothing between, and one may stand by, 1.5 to 6 blocks from it. Near: both within her reach for hands (the
     * one who fires 7 to 10 blocks off, up to 35 degrees to a side; the one standing by within 11.3 and 50 degrees);
     * 3 shooters x 6 bystanders, 4 rounds each. Far: the one who fires 14 to 16 blocks off, the one standing by at 13 or
     * more (no hand made out); 3 shooters x (nobody, a Pillager with a gun), 2 rounds each. Places drawn per round with
     * the run's seed (or a fixed one: the same rounds every unseeded run); pairs share their condition.
     */
    static void cases() {
        Random rng = new Random(seed == null ? 1414L : seed * 1000003L + 1414L);
        int r = 0;
        for (int rep = 0; rep < 2; rep++)
            for (String sh : CASE_SHOOTERS)
                for (String by : CASE_BY)
                    for (int i = 0; i < 2; i++) PLAN.add(new Round(14, ++r, Kind.CASES, 2, sh + " fires, " + by + " stands by", 0, 30 + rng.nextInt(21), 0, 0,
                            casePlace(rng, false, !by.equals("nobody"))));
        for (String sh : CASE_SHOOTERS)
            for (String by : List.of("nobody", "a Pillager with a gun"))
                for (int i = 0; i < 2; i++) PLAN.add(new Round(14, ++r, Kind.CASES, 2, sh + " fires, " + by + " stands by, far", 0, 30 + rng.nextInt(21), 0, 0,
                        casePlace(rng, true, !by.equals("nobody"))));
    }

    /** Where they stand, from her eyes' spot: {the one who fires' distance, its bearing (degrees from east), the bystander's offset x, z from it}. */
    static double[] casePlace(Random rng, boolean far, boolean by) {
        double dist = far ? 14 + rng.nextDouble() * 2 : 7 + rng.nextDouble() * 3, bearing = (rng.nextDouble() * 2 - 1) * 35;
        double sx = dist * Math.cos(Math.toRadians(bearing)), sz = dist * Math.sin(Math.toRadians(bearing));
        double ox = 0, oz = 0;
        if (by) for (int tries = 0; ; tries++) {
            double d = 1.5 + rng.nextDouble() * 4.5, a = rng.nextDouble() * 2 * Math.PI;
            ox = d * Math.cos(a);
            oz = d * Math.sin(a);
            double bx = sx + ox, bz = sz + oz, bd = Math.hypot(bx, bz), bb = Math.toDegrees(Math.abs(Math.atan2(bz, bx)));
            if (bb <= 50 && (far ? bd >= 13 : bd <= HAND_START) || tries > 500) break;
        }
        return new double[]{Math.round(dist * 100) / 100.0, Math.round(bearing * 10) / 10.0, Math.round(ox * 100) / 100.0, Math.round(oz * 100) / 100.0};
    }

    // ---- the place -----------------------------------------------------------------------------------------------
    // In blocks from hers (she stands at 0,0 facing east, +x; z is shifted by the round's shift for all but her and the
    // far ends of walks away; a point's position is its block's centre). The first wall 14 blocks east, 7 wide (z -3..3),
    // 3 high; the spot behind it 16 east. The second wall (scene 3) as far east, 16 blocks to the north (-z), its spot 16
    // blocks from the first. Standing 13 blocks from her (beyond the 12 at which she makes out a hand in daylight) and 3
    // from the spot, in front of the wall: the bystander.

    static final int WALL_X = 14;
    static final double[] SPOT = {16, 0}, SPOT_SAME_B = {16, -2}, SPOT2 = {16, -16}, NEAR_SPOT = {13, 1}, BEHIND_SPOT = {17, -1};
    static final double[] START_A = {8, 7}, START_FAR = {13, 9}, START_B = {7, -8}, START_AWAY = {7, -6}, AWAY = {-5, -5}, IN_VIEW = {9, 4};
    static final double[] SOUND_A = {10, 8}, SOUND_B = {10, -8};
    /** Corners they walk round: past the first wall's south end (+z), its north end, the second wall's south end. */
    static final double[] CORNER = {16, 4}, CORNER_N = {16, -5}, CORNER2 = {16, -11};
    /** 0.23.4: scene 9's two in her sight 1.5 blocks apart; scene 11's unseen one, its walker's way out past the north end and far off; scene 13's bystander (its hand within her reach). */
    static final double[] AT_A = {9, 1}, AT_B = {9, -0.5}, UNSEEN = {17, 1}, OUT_N = {16, -5}, FAR_OFF = {48, -30}, STANDS_BY = {10, 1};
    /** Scene 15's hidden bell, beside the spot behind the wall; where the player waits between rounds (out of her sight). */
    static final double[] BELL_SPOT = {17, 0}, PARKED = {-60, 0};

    /**
     * 0.23.4: a cover: where (x, z from z0 to z1, 3 high), of what, the spot behind it, the corner its walker goes round
     * (past its south end) and where the walker starts.
     */
    record Cover(String name, int x, int z0, int z1, Block block, double[] spot, double[] corner, double[] start) {}

    static final Cover WALL = new Cover("wall 7 wide at 14", WALL_X, -3, 3, Blocks.STONE, SPOT, CORNER, START_A);
    static final Cover GLASS = new Cover("glass 7 wide at 9", 9, -3, 3, Blocks.GLASS, new double[]{11, 0}, new double[]{11, 4}, new double[]{6, 6});
    /** Scene 12. The pillars' spots sit in the middle of their shadows from her eyes. */
    static final List<Cover> OTHER = List.of(
            new Cover("pillar 2 wide at 14", 14, -1, 0, Blocks.STONE, new double[]{16, -0.6}, new double[]{16, 1.4}, START_A),
            new Cover("pillar 3 wide at 14", 14, -1, 1, Blocks.STONE, new double[]{16, 0}, new double[]{16, 2.9}, START_A),
            new Cover("wall 15 wide at 14", 14, -7, 7, Blocks.STONE, new double[]{16, 0}, new double[]{16, 9}, new double[]{7, 9}),
            new Cover("wall 7 wide at 8", 8, -3, 3, Blocks.STONE, new double[]{10, 0}, new double[]{10, 4}, new double[]{6, 5}),
            new Cover("wall 7 wide at 24", 24, -3, 3, Blocks.STONE, new double[]{26, 0}, new double[]{26, 4}, START_A));

    /**
     * Their walk, in blocks a tick: 2 blocks a second, along straight legs between set points (no pathfinding: the
     * same path and pace every round), moved by the game's own entity movement, so their steps sound as in play.
     */
    static final double WALK = 0.1;
    static final String GUN = "scguns:defender_pistol";
    /** 0.23.4: a start where she should make out the hand is kept within this of her eyes (her reach is 12). */
    static final double HAND_START = 11.3;
    /** 0.23.4, scene 11: how long she looks away (ticks), and her walk off (blocks west and back). */
    static final int AWAY_TICKS = 600, WALK_OFF = 6;

    // ---- the run -------------------------------------------------------------------------------------------------

    static final String STAMP = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
    static Path manifest;
    static int index = -1, roundTick, okRounds, badRounds;
    static int ticks = -1;
    static UUID owner;
    static BlockPos origin;
    static Current cur;
    static int sprint;
    static boolean sprinting;
    static Method attack, playerShoot;
    static java.lang.reflect.Constructor<?> shootMessage;

    static void onStarted(ServerStartedEvent e) {
        MinecraftServer server = e.getServer();
        ServerLevel ow = server.overworld();
        ow.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        ow.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        ow.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        ow.setDayTime(6000);
        ow.setWeatherParameters(6000000, 0, false, false);
        BlockPos sp = ow.getSharedSpawnPos();
        origin = new BlockPos(((sp.getX() + 64) >> 4 << 4) + 8, sp.getY(), ((sp.getZ()) >> 4 << 4) + 8);
        for (int cx = (origin.getX() - 48) >> 4; cx <= (origin.getX() + 64) >> 4; cx++)
            for (int cz = (origin.getZ() - 48) >> 4; cz <= (origin.getZ() + 48) >> 4; cz++) ow.setChunkForced(cx, cz, true);
        owner = FakePlayerFactory.get(ow, new GameProfile(UUID.nameUUIDFromBytes("MaidBrainScenes".getBytes(StandardCharsets.UTF_8)), "MaidBrainScenes")).getUUID();
        try {
            attack = Class.forName("com.scg2tlm.elmomod.compat.SC2GunCompat").getMethod("performGunAttack", LivingEntity.class, LivingEntity.class, ItemStack.class);
        } catch (ReflectiveOperationException ex) {
            SelfTest.LOG.error("[SCENES] Scorched Guns' maid layer not found: put scguns-1.1.6.1.jar and its needs in run-scenes/mods ({})", ex.toString());
            server.halt(false);
            return;
        }
        try { // a player's shot, as its client sends it (C2SMessageShoot to ServerPlayHandler.handleShoot)
            Class<?> msg = Class.forName("top.ribs.scguns.network.message.C2SMessageShoot");
            shootMessage = msg.getConstructor(float.class, float.class);
            playerShoot = Class.forName("top.ribs.scguns.common.network.ServerPlayHandler").getMethod("handleShoot", msg, ServerPlayer.class);
        } catch (ReflectiveOperationException ex) {
            SelfTest.LOG.error("[SCENES] Scorched Guns' player shot not found ({})", ex.toString());
            server.halt(false);
            return;
        }
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(GUN))) {
            SelfTest.LOG.error("[SCENES] no {} in this Scorched Guns", GUN);
            server.halt(false);
            return;
        }
        String s = System.getProperty("maidbrain.scenes.seed", "").trim();
        seed = s.isEmpty() ? null : Long.parseLong(s);
        plan();
        String only = System.getProperty("maidbrain.scenes.only", "").trim();
        if (!only.isEmpty()) {
            Set<Integer> keep = new HashSet<>();
            for (String x : only.split(",")) keep.add(Integer.parseInt(x.trim()));
            PLAN.removeIf(r -> !keep.contains(r.scene()));
        }
        int limit = Integer.getInteger("maidbrain.scenes.rounds", 0);
        if (limit > 0) {
            List<Round> kept = new ArrayList<>();
            java.util.Map<Integer, Integer> n = new java.util.HashMap<>();
            for (Round r : PLAN) if (n.merge(r.scene(), 1, Integer::sum) <= limit) kept.add(r);
            PLAN.clear();
            PLAN.addAll(kept);
        }
        manifest = FMLPaths.GAMEDIR.get().resolve("logs").resolve("maidbrain-scenes-" + STAMP + ".jsonl");
        long total = 0;
        for (Round r : PLAN) total += 300 + r.watch() + r.delay() * 20L + (r.kind() == Kind.NOT_WATCHING ? AWAY_TICKS + 20 : 0);
        sprint = (int) Math.min(Integer.MAX_VALUE, total * 2 + 4000);
        if (PLAYER_MODE) SelfTest.LOG.info("[SCENES] the player side: waiting for the player");
        else server.tickRateManager().requestGameToSprint(sprint);
        SelfTest.LOG.info("[SCENES] {} rounds planned (seed {}), about {} ticks; manifest {}", PLAN.size(), seed == null ? "none: the fixed cycle" : seed,
                total, manifest);
        ticks = 0;
    }

    static void onTick(ServerTickEvent.Post e) {
        if (ticks < 0) return;
        ticks++;
        if (ticks < 60) return; // chunks forced and loaded
        MinecraftServer server = e.getServer();
        ServerLevel ow = server.overworld();
        if (PLAYER_MODE && server.getPlayerList().getPlayers().isEmpty()) {
            ticks = 1; // the player hasn't joined yet
            return;
        }
        if (PLAYER_MODE && !sprinting) { // the sprint from when the player is in (waiting for it would use it up)
            sprinting = true;
            server.tickRateManager().requestGameToSprint(sprint);
            SelfTest.LOG.info("[SCENES] the player is in: {}", server.getPlayerList().getPlayers().getFirst().getName().getString());
        }
        if (cur == null) {
            index++;
            if (index >= PLAN.size()) {
                finish(server);
                return;
            }
            cur = new Current(PLAN.get(index));
            roundTick = 0;
            try {
                cur.setUp(ow);
            } catch (RuntimeException ex) {
                SelfTest.LOG.error("[SCENES] S{} R{}: set-up failed", cur.r.scene(), cur.r.round(), ex);
                cur.tearDown(ow);
                cur = null;
                badRounds++;
            }
            return;
        }
        roundTick++;
        try {
            if (cur.step(ow, roundTick)) {
                cur.finishRound(ow);
                cur = null;
            }
        } catch (RuntimeException ex) {
            SelfTest.LOG.error("[SCENES] S{} R{}: failed at tick {}", cur.r.scene(), cur.r.round(), roundTick, ex);
            cur.tearDown(ow);
            cur = null;
            badRounds++;
        }
    }

    static void finish(MinecraftServer server) {
        ticks = -1;
        local.maidbrain.senses.Recorder.sync();
        server.tickRateManager().stopSprinting();
        SelfTest.LOG.info("[SCENES] DONE: {} rounds written and checked, {} with a problem; manifest {}", okRounds, badRounds, manifest);
        if (PLAYER_MODE) finished = true; // the client closes itself (ScenesClient)
        else server.halt(false);
    }

    // ---- one round ----------------------------------------------------------------------------------------------

    /** What her record should show of an actor. */
    enum Expect { HAND_SEEN, HAND_UNSEEN, SEEN, NEVER_SEEN }

    /** An actor: who, what it held, its part, where it starts and goes (null: stays), whether it fires. */
    static final class Actor {
        final LivingEntity mob;
        final String role, holding;
        final double[] from;
        double[][] via;
        final boolean fires;
        final Expect expect;
        /** It should leave her sight behind cover, and not be seen again there. */
        final boolean hides;
        /** It should stay in her sight (no left line). */
        boolean stays;
        int leg;
        final List<Vec3> path = new ArrayList<>();

        /** What it held when it acted, where that differs from what she saw (scene 17's change out of her sight). */
        @Nullable
        String changedTo;

        Actor(LivingEntity mob, String role, String holding, double[] from, double[][] via, boolean fires, Expect expect, boolean hides) {
            this.mob = mob;
            this.role = role;
            this.holding = holding;
            this.from = from;
            this.via = via;
            this.fires = fires;
            this.expect = expect;
            this.hides = hides;
        }
    }

    static final class Current {
        final Round r;
        EntityMaid maid;
        final List<Actor> actors = new ArrayList<>();
        final List<Entity> extra = new ArrayList<>();
        final JsonArray walls = new JsonArray(), fired = new JsonArray(), sounds = new JsonArray();
        final JsonObject spots = new JsonObject();
        final List<BlockPos> built = new ArrayList<>();
        ArmorStand dummy;
        Path file;
        boolean done, arrived;
        long t0, tWent = -1, tBehind = -1, tFired = -1, tTurned = -1, tBack = -1;
        int behindAt = -1, fireAt = -1, endAt = -1;
        LivingEntity shooter;
        @Nullable
        Vec3 firedAt;
        @Nullable
        BlockPos bell;
        Cover cover = WALL;
        float yaw = -90;
        Vec3 home;
        @Nullable
        Actor walker;
        boolean leaves, walksOff;

        Current(Round r) {
            this.r = r;
        }

        /** A placed point: its block's centre, shifted with the covers (the far ends of walks away are not). */
        Vec3 pos(double[] xz) {
            boolean fixed = xz == AWAY || xz == FAR_OFF;
            return new Vec3(origin.getX() + xz[0] + 0.5, origin.getY(), origin.getZ() + xz[1] + 0.5 + (fixed ? 0 : r.shift()));
        }

        /**
         * Where an actor starts: placed as a point, and with a seed moved by the round's draw; one whose hand she should
         * make out is kept within {@link #HAND_START} of her eyes.
         */
        Vec3 start(double[] xz, boolean hand) {
            Vec3 p = pos(xz);
            if (seed != null) p = p.add(r.jx(), 0, r.jz());
            Vec3 eye = maid.getEyePosition();
            double dx = p.x - eye.x, dz = p.z - eye.z, d = Math.hypot(dx, dz);
            // (with the tolerance, the first run's starts, at most 11.31 off, stay as they were)
            if (hand && d > HAND_START + 0.05 && r.kind() != Kind.CASES) p = new Vec3(eye.x + dx * HAND_START / d, p.y, eye.z + dz * HAND_START / d);
            return p;
        }

        void spot(String name, double[] xz) {
            spots.add(name, vec(pos(xz)));
        }

        void setUp(ServerLevel ow) {
            clearArena(ow);
            t0 = ow.getGameTime();
            maid = SelfTest.maid(ow, origin, String.format("S%02d-R%02d", r.scene(), r.round()), owner);
            home = maid.position();
            face(maid, yaw);
            String v = r.variant();
            if (r.kind() == Kind.OTHER_COVERS) for (Cover c : OTHER) if (c.name().equals(v)) cover = c;
            if (r.kind() == Kind.BEHIND_GLASS) cover = GLASS;
            park(ow);
            if (r.kind() != Kind.FOLLOWS && r.kind() != Kind.TWO_AT_SPOT && r.cs() == null) {
                wall(ow, cover);
                spot("spot", cover.spot());
            }
            switch (r.kind()) {
                case SEEN_GUN_HIDES -> {
                    boolean far = v.equals("hand out of reach");
                    double[] from = far ? START_FAR : START_A;
                    add(gunner(ow, from, !far), "walks behind the wall, fires", GUN, from, via(CORNER, SPOT), true, far ? Expect.HAND_UNSEEN : Expect.HAND_SEEN, true);
                }
                case PLUS_BYSTANDER -> {
                    add(gunner(ow, START_A, true), "walks behind the wall, fires", GUN, START_A, via(CORNER, SPOT), true, Expect.HAND_SEEN, true);
                    boolean cow = v.startsWith("cow"), seen = v.endsWith("in sight");
                    double[] at = seen ? NEAR_SPOT : BEHIND_SPOT;
                    add(standing(ow, cow ? EntityType.COW : EntityType.VILLAGER, at, ItemStack.EMPTY), seen ? "stands in front of the wall, in sight, 3 blocks from the spot"
                            : "stands behind the wall, never seen", "", at, null, false, seen ? Expect.SEEN : Expect.NEVER_SEEN, false);
                }
                case TWO_GUNS -> {
                    boolean same = v.startsWith("same wall"), aFires = v.endsWith("A fires");
                    double[][] toB = same ? via(CORNER_N, SPOT_SAME_B) : via(CORNER2, SPOT2);
                    if (!same) {
                        wall(ow, new Cover("second wall", WALL_X, -19, -13, Blocks.STONE, SPOT2, CORNER2, START_B));
                        spot("spot2", SPOT2);
                    } else spot("spotB", SPOT_SAME_B);
                    add(gunner(ow, START_A, true), "A: walks behind the first wall", GUN, START_A, via(CORNER, SPOT), aFires, Expect.HAND_SEEN, true);
                    add(gunner(ow, START_B, true), same ? "B: walks behind the first wall" : "B: walks behind the second wall", GUN, START_B, toB, !aFires, Expect.HAND_SEEN, true);
                }
                case NEVER_SEEN_SHOOTER -> {
                    add(gunner(ow, SPOT, false), "stands behind the wall, never seen, fires", GUN, SPOT, null, true, Expect.NEVER_SEEN, false);
                    add(standing(ow, EntityType.VILLAGER, NEAR_SPOT, ItemStack.EMPTY), "stands in front of the wall, in sight, 3 blocks from the spot, unarmed", "",
                            NEAR_SPOT, null, false, Expect.SEEN, false);
                }
                case OTHER_ITEM_HIDES -> {
                    boolean bow = v.equals("crossbow");
                    Mob m = bow ? walker(ow, EntityType.PILLAGER, START_A, new ItemStack(Items.CROSSBOW), true)
                            : walker(ow, EntityType.HUSK, START_A, new ItemStack(Items.IRON_SWORD), true);
                    add(m, "walks behind the wall, doesn't fire", bow ? "minecraft:crossbow" : "minecraft:iron_sword", START_A, via(CORNER, SPOT), false, Expect.HAND_SEEN, true);
                    add(gunner(ow, BEHIND_SPOT, false), "stands behind the wall, never seen, fires", GUN, BEHIND_SPOT, null, true, Expect.NEVER_SEEN, false);
                }
                case TOWARD_AND_AWAY -> {
                    add(gunner(ow, START_A, true), "walks toward the wall and behind it, fires", GUN, START_A, via(CORNER, SPOT), true, Expect.HAND_SEEN, true);
                    add(gunner(ow, START_AWAY, true), "walks away from the wall, out of her view behind her", GUN, START_AWAY, via(AWAY), false, Expect.HAND_SEEN, true);
                    spot("away", AWAY);
                }
                case IN_SIGHT -> add(gunner(ow, IN_VIEW, true), "stands in her sight, fires", GUN, IN_VIEW, null, true, Expect.HAND_SEEN, false);
                case FOLLOWS -> {
                    spot("A", SOUND_A);
                    spot("B", SOUND_B);
                }
                case TWO_AT_SPOT -> { // 0.23.4: two side by side in her sight, nothing between
                    boolean aFires = !v.contains("B fires"), bEmpty = v.startsWith("B empty");
                    add(gunner(ow, AT_A, true), "A: stands in her sight beside B" + (aFires ? ", fires" : ""), GUN, AT_A, null, aFires, Expect.HAND_SEEN, false)
                            .stays = true;
                    Mob b = bEmpty ? standing(ow, EntityType.PILLAGER, AT_B, ItemStack.EMPTY) : gunner(ow, AT_B, true);
                    add(b, "B: stands in her sight beside A, 1.5 blocks off" + (bEmpty ? ", empty-handed" : "") + (aFires ? "" : ", fires"), bEmpty ? "" : GUN, AT_B,
                            null, !aFires, Expect.HAND_SEEN, false).stays = true;
                    spot("A", AT_A);
                    spot("B", AT_B);
                }
                case BEHIND_GLASS -> { // 0.23.4: the shooter in her sight through glass
                    boolean walks = v.startsWith("walks");
                    double[] from = walks ? GLASS.start() : GLASS.spot();
                    add(gunner(ow, from, true), walks ? "walks round the glass and behind it, in her sight, fires" : "stands behind the glass, in her sight, fires",
                            GUN, from, walks ? via(GLASS.corner(), GLASS.spot()) : null, true, Expect.HAND_SEEN, false).stays = true;
                }
                case NOT_WATCHING -> { // 0.23.4: she looks away (or walks off) while the walker is hidden
                    leaves = v.contains("it leaves");
                    walksOff = v.startsWith("she walks off");
                    walker = add(gunner(ow, START_A, true), leaves ? "walks behind the wall; while she's away, out past its north end and far off"
                            : "walks behind the wall, stays there, fires", GUN, START_A, via(CORNER, SPOT), !leaves, Expect.HAND_SEEN, true);
                    add(gunner(ow, UNSEEN, false), leaves ? "stands behind the wall, never seen, fires" : "stands behind the wall, never seen", GUN, UNSEEN, null, leaves,
                            Expect.NEVER_SEEN, false);
                    spot("unseen", UNSEEN);
                    if (leaves) spot("far off", FAR_OFF);
                }
                case OTHER_COVERS -> add(gunner(ow, cover.start(), true), "walks behind the " + cover.name().replaceFirst(" at \\d+$", "") + ", fires", GUN,
                        cover.start(), via(cover.corner(), cover.spot()), true, Expect.HAND_SEEN, true);
                case CASES -> { // labelled cases: one fires in her sight, one may stand by
                    double[][] at = casePoints(r.cs());
                    boolean far = v.endsWith(", far");
                    String sh = v.substring(0, v.indexOf(" fires"));
                    add(walker(ow, kindOf(sh), at[0], gun(), false), "a " + sh + ": stands in her sight, fires", GUN, at[0], null, true,
                            far ? Expect.HAND_UNSEEN : Expect.HAND_SEEN, false).stays = true;
                    bystander(ow, v.substring(v.indexOf("fires, ") + 7, v.indexOf(" stands by")), at[1], far);
                }
                case BELL, HORN -> { // a bell rung beside its maker, a horn blown by its holder
                    boolean isBell = r.kind() == Kind.BELL;
                    ItemStack tool = isBell ? ItemStack.EMPTY : new ItemStack(Items.GOAT_HORN);
                    String toolId = isBell ? "" : "minecraft:goat_horn", verb = isBell ? "rings the bell" : "blows the horn";
                    if (r.cs() == null) {
                        add(walker(ow, EntityType.PILLAGER, START_A, tool, true), "walks behind the wall, " + verb + " there", toolId, START_A, via(CORNER, SPOT), true,
                                Expect.HAND_SEEN, true);
                        if (isBell) placeBell(ow, at(BELL_SPOT));
                    } else if (v.startsWith("two ")) { // two at the sound, at different distances from it
                        double[] c = r.cs();
                        double[] spot = casePoints(c)[0];
                        Vec3 eye = maid.getEyePosition();
                        boolean firstMakes;
                        if (isBell) { // the two placed from the bell block's own centre, so "nearer" holds
                            placeBell(ow, BlockPos.containing(pos(spot)));
                            spot = new double[]{bell.getX() - origin.getX(), bell.getZ() - origin.getZ()};
                            firstMakes = v.contains("the nearer to it");
                        } else {
                            double[] q1 = {spot[0] + c[2], spot[1] + c[3]}, q2 = {spot[0] + c[4], spot[1] + c[5]};
                            double e1 = pos(q1).distanceTo(eye), e2 = pos(q2).distanceTo(eye);
                            firstMakes = v.contains("the nearer to her") == (e1 < e2);
                        }
                        double[] p1 = {spot[0] + c[2], spot[1] + c[3]}, p2 = {spot[0] + c[4], spot[1] + c[5]};
                        EntityType<? extends Mob> kind = isBell ? EntityType.VILLAGER : EntityType.PILLAGER;
                        String name = isBell ? "a Villager" : "a Pillager";
                        for (int i = 0; i < 2; i++) {
                            boolean makes = (i == 0) == firstMakes;
                            double[] q = i == 0 ? p1 : p2;
                            add(walker(ow, kind, q, tool.copy(), false), name + ": stands " + (isBell ? (i == 0 ? "beside the bell" : "a little off the bell") : "in her sight")
                                    + (makes ? ", " + verb : ""), toolId, q, null, makes, Expect.HAND_SEEN, false).stays = true;
                        }
                    } else {
                        double[][] at = casePoints(r.cs());
                        String mk = v.substring(0, v.indexOf(" " + verb));
                        Actor a = add(walker(ow, kindOf(mk), at[0], tool, false), "a " + mk + ": stands in her sight, " + verb, toolId, at[0], null, true,
                                Expect.HAND_SEEN, false);
                        a.stays = true;
                        if (isBell) { // the bell beside it, a little further from her
                            Vec3 m = a.mob.position(), eye = maid.getEyePosition();
                            Vec3 out = new Vec3(m.x - eye.x, 0, m.z - eye.z).normalize().scale(1.3);
                            placeBell(ow, BlockPos.containing(m.add(out)));
                            if (BlockPos.containing(pos(at[1])).equals(bell)) at[1] = new double[]{at[1][0], at[1][1] + 1.5};
                        }
                        bystander(ow, v.substring(v.indexOf(", ") + 2, v.indexOf(" stands by")), at[1], false);
                    }
                }
                case PLAYER_HIDES -> { // the player walks behind the wall
                    boolean sword = v.startsWith("seen with a sword"), other = v.endsWith("never saw fires");
                    add(player(ow, START_A, sword ? new ItemStack(Items.IRON_SWORD) : gun(), true), "the player: walks behind the wall" + (other ? "" : ", fires"),
                            sword ? "minecraft:iron_sword" : GUN, START_A, via(CORNER, SPOT), !other, Expect.HAND_SEEN, true);
                    if (other) add(gunner(ow, UNSEEN, false), "stands behind the wall, never seen, fires", GUN, UNSEEN, null, true, Expect.NEVER_SEEN, false);
                }
                case PLAYER_IN_SIGHT -> { // the player in her sight, firing or standing by
                    double[][] at = casePoints(r.cs());
                    if (v.startsWith("the player fires")) {
                        add(player(ow, at[0], gun(), false), "the player: stands in her sight, fires", GUN, at[0], null, true, Expect.HAND_SEEN, false).stays = true;
                        if (!v.endsWith("nobody stands by")) bystander(ow, "a Pillager with a gun", at[1], false);
                    } else {
                        add(gunner(ow, at[0], false), "a Pillager: stands in her sight, fires", GUN, at[0], null, true, Expect.HAND_SEEN, false).stays = true;
                        boolean empty = v.contains("empty-handed");
                        add(player(ow, at[1], empty ? ItemStack.EMPTY : gun(), false), "the player: stands by in her sight" + (empty ? ", empty-handed" : ", a gun"),
                                empty ? "" : GUN, at[1], null, false, Expect.HAND_SEEN, false).stays = true;
                    }
                }
                case PLAYER_NEVER_SEEN -> { // as scene 4, the one she never saw the player
                    add(player(ow, SPOT, gun(), false), "the player: stands behind the wall, never seen, fires", GUN, SPOT, null, true, Expect.NEVER_SEEN, false);
                    add(standing(ow, EntityType.VILLAGER, NEAR_SPOT, ItemStack.EMPTY), "stands in front of the wall, in sight, 3 blocks from the spot, unarmed", "",
                            NEAR_SPOT, null, false, Expect.SEEN, false);
                }
                case OTHER_KINDS -> { // 0.23.4: a Villager with the gun; a Pillager standing by
                    add(walker(ow, EntityType.VILLAGER, START_A, gun(), true), "a Villager: walks behind the wall, fires", GUN, START_A, via(CORNER, SPOT), true,
                            Expect.HAND_SEEN, true);
                    if (!v.startsWith("no one")) {
                        boolean bow = v.contains("crossbow");
                        add(standing(ow, EntityType.PILLAGER, STANDS_BY, bow ? new ItemStack(Items.CROSSBOW) : ItemStack.EMPTY), "stands by in front of the wall, in her sight"
                                + (bow ? ", a crossbow" : ", empty-handed"), bow ? "minecraft:crossbow" : "", STANDS_BY, null, false, Expect.HAND_SEEN, false).stays = true;
                        spot("stands by", STANDS_BY);
                    }
                }
            }
            for (Actor a : actors) {
                a.path.add(a.mob.position());
                if (a.via != null) for (double[] q : a.via) a.path.add(pos(q));
            }
            dummy = EntityType.ARMOR_STAND.create(ow);
            dummy.moveTo(origin.getX() + 30.5, origin.getY(), origin.getZ() + 0.5 + r.shift());
            dummy.setInvulnerable(true);
            dummy.setInvisible(true);
            dummy.setNoGravity(true);
            ow.addFreshEntity(dummy);
            extra.add(dummy);
            String said = local.maidbrain.senses.Recorder.start(maid, "scene");
            file = local.maidbrain.senses.Recorder.file(maid.getUUID());
            if (file == null) throw new IllegalStateException("no recording: " + said);
        }

        Actor add(LivingEntity m, String role, String holding, double[] from, double[][] via, boolean fires, Expect expect, boolean hides) {
            Actor a = new Actor(m, role, holding, from, via, fires, expect, hides);
            actors.add(a);
            return a;
        }

        static double[][] via(double[]... points) {
            return points;
        }

        /** Scene 14's draw as two points: where the one acting stands, and the spot by it for one standing by. */
        double[][] casePoints(double[] c) {
            Vec3 eye = maid.getEyePosition();
            double sx = c[0] * Math.cos(Math.toRadians(c[1])), sz = c[0] * Math.sin(Math.toRadians(c[1]));
            double[] at = {eye.x - origin.getX() - 0.5 + sx, eye.z - origin.getZ() - 0.5 + sz};
            return new double[][]{at, {at[0] + c[2], at[1] + c[3]}};
        }

        static EntityType<? extends Mob> kindOf(String name) {
            return name.equals("Villager") ? EntityType.VILLAGER : name.equals("Husk") ? EntityType.HUSK : EntityType.PILLAGER;
        }

        /** One standing by in her sight, by name ("nobody" for none): what it is and holds. */
        void bystander(ServerLevel ow, String by, double[] at, boolean far) {
            if (by.equals("nobody")) return;
            EntityType<? extends Mob> bt = by.contains("Pillager") ? EntityType.PILLAGER : by.contains("Husk") ? EntityType.HUSK
                    : by.contains("Villager") ? EntityType.VILLAGER : EntityType.COW;
            ItemStack hand = by.contains("gun") ? gun() : by.contains("crossbow") ? new ItemStack(Items.CROSSBOW) : by.contains("sword") ? new ItemStack(Items.IRON_SWORD)
                    : by.contains("goat horn") ? new ItemStack(Items.GOAT_HORN) : ItemStack.EMPTY;
            String held = hand.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(hand.getItem()).toString();
            add(standing(ow, bt, at, hand), by + ": stands by in her sight", held, at, null, false,
                    far ? Expect.HAND_UNSEEN : bt == EntityType.COW ? Expect.SEEN : Expect.HAND_SEEN, false).stays = true;
        }

        BlockPos at(double[] xz) {
            return BlockPos.containing(pos(xz));
        }

        void placeBell(ServerLevel ow, BlockPos p) {
            ow.setBlock(p, Blocks.BELL.defaultBlockState(), Block.UPDATE_ALL);
            built.add(p);
            bell = p;
            spots.add("bell", vec(Vec3.atBottomCenterOf(p)));
        }

        /** The player as an actor: where it starts, what it holds; in creative (fires with no ammunition, can't be hurt). */
        ServerPlayer player(ServerLevel ow, double[] xz, ItemStack hand, boolean handSeen) {
            ServerPlayer p = ow.getServer().getPlayerList().getPlayers().getFirst();
            Vec3 at = start(xz, handSeen);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.setItemInHand(InteractionHand.MAIN_HAND, hand);
            p.teleportTo(ow, at.x, at.y, at.z, 180, 0);
            return p;
        }

        /** The player (on the dev client) out of her sight and hearing between rounds, empty-handed. */
        void park(ServerLevel ow) {
            for (ServerPlayer p : ow.getServer().getPlayerList().getPlayers()) {
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                Vec3 q = pos(PARKED);
                p.teleportTo(ow, q.x, q.y, q.z, -90, 0);
            }
        }

        /** One tick of the round; true when it's over. */
        boolean step(ServerLevel ow, int t) {
            face(maid, yaw);
            if (r.kind() == Kind.FOLLOWS) return follows(ow, t);
            int w = r.watch();
            if (t == w) tWent = ow.getGameTime(); // seen standing for 1.5 to 2.5 s; then they go
            if (t > w) for (Actor a : actors) if (a.via != null) walk(a);
            if (behindAt < 0 && t >= w) {
                boolean all = true;
                for (Actor a : actors) if (a.via != null && !there(a)) all = false;
                if (all || t >= w + 600) {
                    behindAt = t;
                    arrived = all;
                    tBehind = ow.getGameTime();
                    fireAt = t + (r.kind() == Kind.NOT_WATCHING ? 20 + AWAY_TICKS : 0) + r.delay() * 20;
                }
            }
            if (r.kind() == Kind.NOT_WATCHING && behindAt >= 0) away(ow, t - behindAt - 20);
            if (r.kind() == Kind.PLAYER_HIDES && r.variant().startsWith("seen with a sword") && behindAt >= 0 && t == behindAt + 20)
                for (Actor a : actors)
                    if (a.mob instanceof ServerPlayer p) { // out of her sight, it takes the gun
                        p.setItemInHand(InteractionHand.MAIN_HAND, gun());
                        a.changedTo = GUN;
                    }
            if (fireAt >= 0 && tFired < 0 && t >= fireAt) {
                for (Actor a : actors) if (a.fires) shooter = a.mob;
                if (r.kind() == Kind.BELL) ring(ow, shooter);
                else if (r.kind() == Kind.HORN) blow(ow, shooter);
                else fire(ow, shooter);
                firedAt = shooter.position();
                tFired = ow.getGameTime();
                endAt = t + 60;
            }
            return endAt >= 0 && t >= endAt;
        }

        /**
         * Scene 11, tick k of her time away (from a second after the walker got there): she turns west, or walks 6 blocks
         * west, waits and walks back; 2 s in, a leaving walker goes out past the wall's north end and far off (beyond her
         * sight's 48 blocks); after 30 s she's back where she was, facing east.
         */
        void away(ServerLevel ow, int k) {
            if (k < 0 || k > AWAY_TICKS) return;
            if (k == 0) tTurned = ow.getGameTime();
            int walk = (int) Math.round(WALK_OFF / WALK);
            if (!walksOff) yaw = k < AWAY_TICKS ? 90 : -90;
            else if (k < walk) {
                yaw = 90;
                maid.move(MoverType.SELF, new Vec3(-WALK, -0.05, 0));
            } else if (k < AWAY_TICKS - walk) yaw = 90;
            else if (k < AWAY_TICKS) {
                yaw = -90;
                maid.move(MoverType.SELF, new Vec3(WALK, -0.05, 0));
            } else {
                yaw = -90;
                maid.moveTo(home.x, home.y, home.z, -90, 0);
            }
            if (k == 40 && leaves && walker != null) {
                walker.via = via(OUT_N, FAR_OFF);
                walker.leg = 0;
                walker.path.add(pos(OUT_N));
                walker.path.add(pos(FAR_OFF));
            }
            if (k == AWAY_TICKS) tBack = ow.getGameTime();
            face(maid, yaw);
        }

        boolean there(Actor a) {
            return a.leg >= a.via.length;
        }

        /** One tick of its walk: WALK blocks along its legs, facing where it goes. */
        void walk(Actor a) {
            double left = WALK;
            Vec3 moved = Vec3.ZERO;
            while (left > 1e-6 && a.leg < a.via.length) {
                Vec3 here = a.mob.position().add(moved), to = pos(a.via[a.leg]);
                Vec3 d = new Vec3(to.x - here.x, 0, to.z - here.z);
                double len = d.length();
                if (len <= left) {
                    moved = moved.add(d);
                    left -= len;
                    a.leg++;
                } else {
                    moved = moved.add(d.scale(left / len));
                    left = 0;
                }
            }
            if (moved.lengthSqr() < 1e-8) return;
            float y = (float) (Math.toDegrees(Math.atan2(-moved.x, moved.z)));
            a.mob.setYRot(y);
            a.mob.setYHeadRot(y);
            a.mob.setYBodyRot(y);
            a.mob.move(MoverType.SELF, new Vec3(moved.x, -0.05, moved.z)); // a little down: on the ground (one with no AI has no gravity), so its steps sound
            if (a.mob instanceof ServerPlayer p) p.connection.teleport(p.getX(), p.getY(), p.getZ(), y, 0); // its client follows
        }

        boolean follows(ServerLevel ow, int t) {
            if (t == r.watch()) sound(ow, pos(SOUND_A).add(0, 0.5, 0), SoundEvents.WOODEN_DOOR_OPEN, "A");
            if (t == r.watch() + r.delay() * 20 && r.variant().endsWith("B follows")) sound(ow, pos(SOUND_B).add(0, 0.5, 0), SoundEvents.NOTE_BLOCK_BIT.value(), "B");
            return t >= r.watch() + r.delay() * 20 + 60;
        }

        void sound(ServerLevel ow, Vec3 at, SoundEvent s, String name) {
            ow.playSeededSound(null, at.x, at.y, at.z, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s), SoundSource.BLOCKS, 1f, 1f, 0L);
            JsonObject o = new JsonObject();
            o.addProperty("t", ow.getGameTime());
            o.addProperty("sound", name);
            o.addProperty("id", BuiltInRegistries.SOUND_EVENT.getKey(s).toString());
            o.add("at", vec(at));
            sounds.add(o);
        }

        void fire(ServerLevel ow, LivingEntity m) {
            ItemStack gun = m.getMainHandItem();
            CustomData.update(DataComponents.CUSTOM_DATA, gun, tag -> tag.putInt("AmmoCount", 15));
            try {
                if (m instanceof ServerPlayer p) { // as its client would: facing the stand, the shot message to the server's handler
                    float yaw = (float) Math.toDegrees(Math.atan2(-(dummy.getX() - p.getX()), dummy.getZ() - p.getZ()));
                    p.setYRot(yaw);
                    p.setYHeadRot(yaw);
                    p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, 0);
                    playerShoot.invoke(null, shootMessage.newInstance(yaw, 0f), p);
                } else {
                    if (m instanceof Mob mob) mob.lookAt(dummy, 360, 360);
                    attack.invoke(null, m, dummy, gun);
                }
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException(ex);
            }
            acted(ow, m, "shot", BuiltInRegistries.ITEM.getKey(gun.getItem()).toString(), m.position());
        }

        void acted(ServerLevel ow, LivingEntity m, String what, String with, Vec3 at) {
            JsonObject o = new JsonObject();
            o.addProperty("t", ow.getGameTime());
            o.addProperty("id", m.getUUID().toString());
            o.addProperty("what", what);
            o.addProperty(what.equals("shot") ? "gun" : "sound", with);
            o.add("at", vec(at));
            fired.add(o);
        }

        /** Scene 15: it rings the bell beside it, as a player's or a villager's hit does (the bell's sound, at the bell). */
        void ring(ServerLevel ow, LivingEntity m) {
            ((BellBlock) Blocks.BELL).attemptToRing(m, ow, bell, Direction.WEST);
            acted(ow, m, "bell", BuiltInRegistries.SOUND_EVENT.getKey(SoundEvents.BELL_BLOCK).toString(), Vec3.atCenterOf(bell));
        }

        /** Scene 16: it blows the goat horn it holds, as the horn's use does (its sound from the one blowing, 256 blocks). */
        void blow(ServerLevel ow, LivingEntity m) {
            SoundEvent horn = SoundEvents.GOAT_HORN_SOUND_VARIANTS.getFirst().value();
            ow.playSound(null, m, horn, SoundSource.RECORDS, 16f, 1f);
            ow.gameEvent(GameEvent.INSTRUMENT_PLAY, m.position(), GameEvent.Context.of(m));
            acted(ow, m, "horn", horn.getLocation().toString(), m.position());
        }

        void finishRound(ServerLevel ow) {
            long now = ow.getGameTime();
            local.maidbrain.senses.Recorder.stop(maid.getUUID(), "round over", now);
            local.maidbrain.senses.Recorder.sync();
            String check = verify();
            JsonObject line = new JsonObject();
            line.addProperty("scene", r.scene());
            line.addProperty("round", r.round());
            line.addProperty("kind", r.kind().name().toLowerCase(java.util.Locale.ROOT));
            line.addProperty("run", STAMP);
            line.addProperty("mod", net.neoforged.fml.ModList.get().getModFileById("maidbrain").versionString());
            JsonObject p = new JsonObject();
            p.addProperty("delay_s", r.delay());
            p.addProperty("variant", r.variant());
            p.addProperty("seed", seed);
            p.addProperty("shift_z", r.shift());
            if (seed != null) {
                JsonArray j = new JsonArray();
                j.add(r.jx());
                j.add(r.jz());
                p.add("start_moved", j);
            }
            p.addProperty("watched_s", r.watch() / 20.0);
            if (r.kind() != Kind.FOLLOWS) p.addProperty("walk_blocks_per_s", WALK * 20);
            if (r.kind() == Kind.FOLLOWS) p.addProperty("rate", r.variant().startsWith("3 of 4") ? 0.75 : 0.25);
            if (r.cs() != null) {
                JsonObject c = new JsonObject();
                c.addProperty("shooter_dist", r.cs()[0]);
                c.addProperty("shooter_bearing_deg", r.cs()[1]);
                c.addProperty("by_dist_from_shooter", Math.round(Math.hypot(r.cs()[2], r.cs()[3]) * 100) / 100.0);
                p.add("case", c);
            }
            if (r.kind() == Kind.NOT_WATCHING) {
                p.addProperty("away_s", AWAY_TICKS / 20.0);
                p.addProperty("away", walksOff ? "walks " + WALK_OFF + " blocks west, waits, walks back" : "turns west");
            }
            line.add("params", p);
            line.addProperty("file", file.getFileName().toString());
            JsonObject m = new JsonObject();
            m.addProperty("id", maid.getUUID().toString());
            m.addProperty("name", maid.getName().getString());
            m.add("at", vec(home));
            m.addProperty("yaw", -90);
            line.add("maid", m);
            if (!walls.isEmpty()) line.add("walls", walls);
            line.add("spots", spots);
            JsonArray as = new JsonArray();
            for (Actor a : actors) {
                JsonObject o = new JsonObject();
                o.addProperty("id", a.mob.getUUID().toString());
                o.addProperty("type", BuiltInRegistries.ENTITY_TYPE.getKey(a.mob.getType()).toString());
                o.addProperty("holding", a.holding);
                o.addProperty("role", a.role);
                o.add("from", vec(a.path.getFirst()));
                if (a.path.size() > 1) {
                    JsonArray path = new JsonArray();
                    for (Vec3 q : a.path.subList(1, a.path.size())) path.add(vec(q));
                    o.add("path", path);
                }
                o.add("end", vec(a.mob.position()));
                o.addProperty("dist", Math.round(Math.hypot(a.mob.getX() - home.x, a.mob.getZ() - home.z) * 100) / 100.0);
                if (bell != null) o.addProperty("to_bell", Math.round(Math.hypot(a.mob.getX() - (bell.getX() + 0.5), a.mob.getZ() - (bell.getZ() + 0.5)) * 100) / 100.0);
                if (shooter != null && a.mob != shooter && firedAt != null)
                    o.addProperty("to_shooter", Math.round(Math.hypot(a.mob.getX() - firedAt.x, a.mob.getZ() - firedAt.z) * 100) / 100.0);
                if (a.changedTo != null) o.addProperty("changed_to", a.changedTo);
                o.addProperty("fires", a.fires);
                as.add(o);
            }
            line.add("actors", as);
            line.addProperty("shooter", shooter == null ? null : shooter.getUUID().toString());
            if (r.kind() == Kind.BELL || r.kind() == Kind.HORN) line.addProperty("maker", shooter == null ? null : shooter.getUUID().toString());
            line.add("fired", fired);
            if (!sounds.isEmpty()) line.add("sounds", sounds);
            JsonObject t = new JsonObject();
            t.addProperty("start", t0);
            if (tWent >= 0) t.addProperty("went", tWent);
            if (tBehind >= 0) t.addProperty("behind", tBehind);
            if (tTurned >= 0) t.addProperty("away", tTurned);
            if (tBack >= 0) t.addProperty("back", tBack);
            if (tFired >= 0) t.addProperty("fired", tFired);
            t.addProperty("stop", now);
            line.add("t", t);
            if (tBehind >= 0 && actors.stream().anyMatch(a -> a.via != null)) line.addProperty("arrived", arrived);
            line.addProperty("check", check);
            try {
                Files.createDirectories(manifest.getParent());
                Files.writeString(manifest, line + "\n", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } catch (java.io.IOException ex) {
                SelfTest.LOG.error("[SCENES] manifest not written", ex);
            }
            if (check.startsWith("ok")) okRounds++;
            else badRounds++;
            SelfTest.LOG.info("[SCENES] S{} R{} ({}{}): {}", r.scene(), r.round(), r.kind(), r.variant().isEmpty() ? "" : ", " + r.variant(), check);
            tearDown(ow);
        }

        /**
         * Does the recording say what the round did? One gunshot heard, the shooter's id in its truth.src; each actor seen or
         * not as set up (a hand made out or not), the walkers leaving her sight and not seen again behind the cover (and
         * what hid them in their left line), the ones that stay in sight never leaving it; behind glass, the shot heard
         * through glass and not blocked; scene 8's sounds heard, each as what it was.
         */
        String verify() {
            List<JsonObject> lines = new ArrayList<>();
            try {
                for (String l : Files.readAllLines(file)) if (!l.isBlank()) lines.add(JsonParser.parseString(l).getAsJsonObject());
            } catch (Exception ex) {
                return "unreadable: " + ex;
            }
            if (lines.isEmpty() || !"stop".equals(lines.getLast().get("kind").getAsString())) return "no stop line";
            List<String> problems = new ArrayList<>();
            if (!arrived && tBehind >= 0 && actors.stream().anyMatch(a -> a.via != null)) problems.add("not all got there");
            if (r.kind() == Kind.FOLLOWS) {
                int a = 0, b = 0;
                for (JsonObject o : lines) {
                    if (!"heard".equals(o.get("kind").getAsString())) continue;
                    String id = o.getAsJsonObject("truth").get("sound").getAsString();
                    if (id.equals("minecraft:block.wooden_door.open")) a++;
                    if (id.equals("minecraft:block.note_block.bit")) b++;
                }
                if (a != 1) problems.add("A heard " + a + " times");
                if (b != (r.variant().endsWith("B follows") ? 1 : 0)) problems.add("B heard " + b + " times");
            } else {
                String shot = shooter == null ? null : shooter.getUUID().toString();
                List<JsonObject> shots = new ArrayList<>();
                if (r.kind() == Kind.BELL || r.kind() == Kind.HORN) { // one heard, as an alarm; the horn's linked to its maker, the bell's not
                    boolean isBell = r.kind() == Kind.BELL;
                    String id = fired.isEmpty() ? "?" : fired.get(0).getAsJsonObject().get("sound").getAsString();
                    List<JsonObject> heard = new ArrayList<>();
                    for (JsonObject o : lines)
                        if ("heard".equals(o.get("kind").getAsString()) && id.equals(o.getAsJsonObject("truth").get("sound").getAsString())) heard.add(o);
                    if (heard.size() != 1) problems.add(heard.size() + " heard of the " + (isBell ? "bell" : "horn") + " (1 made)");
                    for (JsonObject o : heard) {
                        if (!"alarm".equals(o.get("sound").getAsString())) problems.add("heard as " + o.get("sound").getAsString());
                        String src = o.getAsJsonObject("truth").has("src") ? o.getAsJsonObject("truth").get("src").getAsString() : null;
                        String track = o.has("track") ? o.get("track").getAsString() : null;
                        if (isBell && (src != null || track != null)) problems.add("the bell given to " + src + " / " + track);
                        if (!isBell && (!shot.equals(src) || !shot.equals(track))) problems.add("the horn not given to its maker: src " + src + ", track " + track);
                    }
                } else {
                Set<String> srcs = new HashSet<>();
                for (JsonObject o : lines) {
                    if (!"heard".equals(o.get("kind").getAsString()) || !"gunshot".equals(o.get("sound").getAsString())) continue;
                    shots.add(o);
                    if (o.getAsJsonObject("truth").has("src")) srcs.add(o.getAsJsonObject("truth").get("src").getAsString());
                }
                if (shots.size() != 1) problems.add(shots.size() + " gunshots heard (1 fired)");
                if (!shots.isEmpty() && (shot == null || !srcs.equals(Set.of(shot)))) problems.add("truth.src " + srcs + " is not the shooter " + shot);
                }
                if (r.kind() == Kind.BEHIND_GLASS && shots.size() == 1 && (shots.getFirst().get("blocked").getAsBoolean() || !shots.getFirst().has("through")
                        || !shots.getFirst().getAsJsonArray("through").toString().contains("\"glass\"")))
                    problems.add("the shot not heard through glass: " + shots.getFirst());
                String coverBlock = BuiltInRegistries.BLOCK.getKey(cover.block()).toString();
                for (Actor a : actors) {
                    String id = a.mob.getUUID().toString();
                    boolean seen = false, hand = false, handRight = false, left = false, seenBehind = false, covered = false;
                    for (JsonObject o : lines) {
                        String k = o.get("kind").getAsString();
                        if (!o.has("id") || !id.equals(o.get("id").getAsString())) continue;
                        if (k.equals("seen")) {
                            seen = true;
                            if (o.has("hand")) {
                                hand = true;
                                if (a.holding.equals(o.get("hand").getAsString())) handRight = true;
                            }
                            if (tBehind >= 0 && o.get("t").getAsLong() > tBehind + 20 && a.hides) seenBehind = true;
                        }
                        if (k.equals("left")) {
                            left = true;
                            if ("hidden".equals(o.get("how").getAsString()) && o.has("cover")) covered = true;
                        }
                    }
                    String who = a.role.split(",")[0];
                    switch (a.expect) {
                        case HAND_SEEN -> {
                            if (!handRight) problems.add(who + ": its " + (a.holding.isEmpty() ? "empty hand" : a.holding) + " not made out");
                        }
                        case HAND_UNSEEN -> {
                            if (!seen) problems.add(who + ": never seen");
                            if (hand) problems.add(who + ": its hand made out");
                        }
                        case SEEN -> {
                            if (!seen) problems.add(who + ": never seen");
                        }
                        case NEVER_SEEN -> {
                            if (seen) problems.add(who + ": seen");
                        }
                    }
                    if (a.hides) {
                        if (!left) problems.add(who + ": no left line");
                        if (seenBehind) problems.add(who + ": seen again after getting there");
                        boolean hidAtCover = a.via != null && a.via.length > 0 && a.via[a.via.length - 1] != AWAY;
                        if (hidAtCover && left && !covered) problems.add(who + ": left hidden with no cover");
                        if (hidAtCover && covered) {
                            JsonObject lf = null;
                            for (JsonObject o : lines) if ("left".equals(o.get("kind").getAsString()) && id.equals(o.get("id").getAsString())) lf = o;
                            if (lf != null && lf.has("cover") && !coverBlock.equals(lf.getAsJsonObject("cover").get("block").getAsString())
                                    && r.kind() != Kind.TWO_GUNS)
                                problems.add(who + ": hidden by " + lf.getAsJsonObject("cover").get("block").getAsString());
                        }
                    }
                    if (a.stays && left) problems.add(who + ": left her sight");
                }
            }
            return problems.isEmpty() ? "ok (" + lines.size() + " lines)" : "check: " + String.join("; ", problems) + " (" + lines.size() + " lines)";
        }

        void tearDown(ServerLevel ow) {
            done = true;
            if (maid != null && local.maidbrain.senses.Recorder.recording(maid.getUUID()))
                local.maidbrain.senses.Recorder.stop(maid.getUUID(), "round failed", ow.getGameTime());
            if (maid != null) maid.discard();
            for (Actor a : actors) if (!(a.mob instanceof ServerPlayer)) a.mob.discard();
            park(ow);
            for (Entity e : extra) e.discard();
            for (BlockPos p : built) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            clearArena(ow);
        }

        void wall(ServerLevel ow, Cover c) {
            int z0 = c.z0() + r.shift(), z1 = c.z1() + r.shift();
            for (int z = z0; z <= z1; z++) for (int dy = 0; dy < 3; dy++) {
                BlockPos p = origin.offset(c.x(), dy, z);
                ow.setBlock(p, c.block().defaultBlockState(), Block.UPDATE_CLIENTS);
                built.add(p);
            }
            JsonObject w = new JsonObject();
            w.addProperty("name", c.name());
            w.addProperty("block", BuiltInRegistries.BLOCK.getKey(c.block()).toString());
            w.add("from", vec(Vec3.atLowerCornerOf(origin.offset(c.x(), 0, z0))));
            w.add("to", vec(Vec3.atLowerCornerOf(origin.offset(c.x() + 1, 3, z1 + 1))));
            walls.add(w);
        }

        static ItemStack gun() {
            return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(GUN)));
        }

        Mob gunner(ServerLevel ow, double[] at, boolean hand) {
            return walker(ow, EntityType.PILLAGER, at, gun(), hand);
        }

        /**
         * A mob that keeps still unless walked: no goals, no target (a Villager, which has a brain instead, with no AI),
         * its idle voice silenced (its steps are heard).
         */
        Mob walker(ServerLevel ow, EntityType<? extends Mob> type, double[] xz, ItemStack hand, boolean handSeen) {
            Mob m = type.create(ow);
            Vec3 at = start(xz, handSeen);
            m.moveTo(at.x, at.y, at.z, 180, 0);
            m.setItemSlot(EquipmentSlot.MAINHAND, hand);
            m.setPersistenceRequired();
            m.setInvulnerable(true);
            m.ambientSoundTime = Integer.MIN_VALUE / 2;
            if (type == EntityType.VILLAGER) m.setNoAi(true);
            ow.addFreshEntity(m);
            m.goalSelector.removeAllGoals(g -> true);
            m.targetSelector.removeAllGoals(g -> true);
            m.setTarget(null);
            return m;
        }

        Mob standing(ServerLevel ow, EntityType<? extends Mob> type, double[] xz, ItemStack hand) {
            Mob m = type.create(ow);
            Vec3 at = start(xz, !hand.isEmpty() || type == EntityType.PILLAGER);
            m.moveTo(at.x, at.y, at.z, 90, 0);
            if (!hand.isEmpty()) m.setItemSlot(EquipmentSlot.MAINHAND, hand);
            m.setNoAi(true);
            m.setSilent(true);
            m.setInvulnerable(true);
            m.setPersistenceRequired();
            ow.addFreshEntity(m);
            return m;
        }
    }

    static void face(EntityMaid m, float yaw) {
        m.setYRot(yaw);
        m.setYHeadRot(yaw);
        m.setYBodyRot(yaw);
        m.setXRot(0);
    }

    /** Nothing left over from the last round: blocks above the ground, and entities. */
    static void clearArena(ServerLevel ow) {
        AABB box = new AABB(origin.getX() - 40, origin.getY() - 1, origin.getZ() - 40, origin.getX() + 60, origin.getY() + 10, origin.getZ() + 40);
        for (Entity e : ow.getEntities((Entity) null, box, e -> !(e instanceof net.minecraft.server.level.ServerPlayer))) e.discard();
    }

    static JsonArray vec(Vec3 v) {
        JsonArray a = new JsonArray();
        a.add(Math.round(v.x * 100) / 100.0);
        a.add(Math.round(v.y * 100) / 100.0);
        a.add(Math.round(v.z * 100) / 100.0);
        return a;
    }
}
