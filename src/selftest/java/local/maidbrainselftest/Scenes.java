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
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Scripted scenes for Planner's NAL experiments (the user's go-ahead on the team channel, 2026-11-28; Planner's spec in
 * {@code messages/m1795862302000-planner-scenes} and {@code m1795864720000-planner-plan}): {@code ./gradlew runScenes}
 * (a dev server in {@code run-scenes/} with Touhou Little Maid, Scorched Guns 1.1.6.1 and its needs) runs every round of
 * eight scenes and stops; {@code -Pscenes=1,3} only those, {@code -ProundsPerScene=2} only their first rounds. Planner's
 * scoring plan ({@code planner/nal-scoring-plan.md}) set the layout's distances and the variants. Each round: a new maid (no AI, awake, at a fixed spot facing east), walls, actors; her senses
 * recorded to {@code logs/maidbrain-senses/<stamp>-S<n>-R<m>.jsonl}; one manifest line per round in
 * {@code logs/maidbrain-scenes-<stamp>.jsonl} (scene, round, parameters, the file, every actor's id with what it held,
 * who fired when). Rounds are numbered from 1 (Planner tunes on odd rounds and reports even ones). Game time runs in
 * the game's sprint mode, so long waits take little real time; {@code t} stays game time.
 *
 * <p>Actors: Pillagers and Husks (no daylight burning) with their goals cleared (they don't wander or attack), walking
 * set paths with their own navigation, so their steps sound as in play; Villagers and Cows standing still (no AI) as
 * bystanders. A shot is a real Scorched Guns shot through the maid layer's {@code SC2GunCompat.performGunAttack} (any
 * mob can fire through it), at an invulnerable, invisible armour stand on the far side, so it plays the gun's sound
 * where the shooter stands, as a mob's shot does in play.</p>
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

    enum Kind { SEEN_GUN_HIDES, PLUS_BYSTANDER, TWO_GUNS, NEVER_SEEN_SHOOTER, OTHER_ITEM_HIDES, TOWARD_AND_AWAY, IN_SIGHT, FOLLOWS }

    /** One round: its scene, number, what varies (the delay in seconds, a variant), and the small changes of place and timing. */
    record Round(int scene, int round, Kind kind, int delay, String variant, int shift, int watch) {}

    static final List<Round> PLAN = new ArrayList<>();
    static final int[] SHIFTS = {0, 1, -1};
    static final int[] WAITS = {40, 30, 50};

    /**
     * Rounds come in pairs with the same condition (Planner tunes on odd rounds and reports even ones, so both halves hold
     * every condition); within a pair the place and the time she watches them first differ, and over the scene both
     * halves get every shift.
     */
    static void scene(int scene, Kind kind, List<String> variants, int[] delays, int reps) {
        int r = 0, pair = 0;
        for (int rep = 0; rep < reps / 2; rep++)
            for (String v : variants)
                for (int d : delays) {
                    PLAN.add(new Round(scene, ++r, kind, d, v, SHIFTS[pair % 3], WAITS[pair % 3]));
                    PLAN.add(new Round(scene, ++r, kind, d, v, SHIFTS[(pair + 1) % 3], WAITS[(pair + 2) % 3]));
                    pair++;
                }
    }

    static void plan() {
        scene(1, Kind.SEEN_GUN_HIDES, List.of("hand seen", "hand out of reach"), new int[]{2, 10, 60, 300}, 4);
        scene(2, Kind.PLUS_BYSTANDER, List.of("villager in sight", "cow in sight", "villager out of sight"), new int[]{2, 10}, 2);
        scene(3, Kind.TWO_GUNS, List.of("two walls, A fires", "two walls, B fires", "same wall, A fires", "same wall, B fires"), new int[]{2, 10}, 2);
        scene(4, Kind.NEVER_SEEN_SHOOTER, List.of("villager in sight"), new int[]{10, 60}, 6);
        scene(5, Kind.OTHER_ITEM_HIDES, List.of("crossbow", "sword"), new int[]{2, 10}, 4);
        scene(6, Kind.TOWARD_AND_AWAY, List.of(""), new int[]{2, 10, 60}, 4);
        scene(7, Kind.IN_SIGHT, List.of(""), new int[]{2}, 10);
        // scene 8: B follows A in exactly 15 of 20 odd rounds and 15 of 20 even ones, then 5 of 20 and 5 of 20 (each
        // half shuffled with a fixed seed): 40 rounds a rate
        int r = 0;
        Random rng = new Random(20261128L);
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
                PLAN.add(new Round(8, ++r, Kind.FOLLOWS, 2, rate + (odd.get(i) ? ", B follows" : ", A alone"), 0, 40));
                PLAN.add(new Round(8, ++r, Kind.FOLLOWS, 2, rate + (even.get(i) ? ", B follows" : ", A alone"), 0, 40));
            }
        }
    }

    // ---- the place -----------------------------------------------------------------------------------------------
    // In blocks from hers (she stands at 0,0 facing east, +x; z is shifted by the round's shift for all but her).
    // The first wall 14 blocks east, 7 wide (z -3..3), 3 high; the spot behind it 16 east. The second wall (scene 3) as
    // far east, 16 blocks to the north (-z), its spot 16 blocks from the first. Standing 13 blocks from her (beyond
    // the 12 at which she makes out a hand in daylight) and 3 from the spot, in front of the wall: the bystander.

    static final int WALL_X = 14;
    static final int[] SPOT = {16, 0}, SPOT_SAME_B = {16, -2}, SPOT2 = {16, -16}, NEAR_SPOT = {13, 1}, BEHIND_SPOT = {17, -1};
    static final int[] START_A = {8, 7}, START_FAR = {13, 9}, START_B = {7, -8}, START_AWAY = {7, -6}, AWAY = {-5, -5}, IN_VIEW = {9, 4};
    static final int[] SOUND_A = {10, 8}, SOUND_B = {10, -8};
    /** Corners they walk round: past the first wall's south end (+z), its north end, the second wall's south end. */
    static final int[] CORNER = {16, 4}, CORNER_N = {16, -5}, CORNER2 = {16, -11};
    /**
     * Their walk, in blocks a tick: 2 blocks a second, along straight legs between set points (no pathfinding: the
     * same path and pace every round), moved by the game's own entity movement, so their steps sound as in play.
     */
    static final double WALK = 0.1;
    static final String GUN = "scguns:defender_pistol";

    // ---- the run -------------------------------------------------------------------------------------------------

    static final String STAMP = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
    static Path manifest;
    static int index = -1, roundTick, okRounds, badRounds;
    static int ticks = -1;
    static UUID owner;
    static BlockPos origin;
    static Current cur;
    static Method attack;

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
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(GUN))) {
            SelfTest.LOG.error("[SCENES] no {} in this Scorched Guns", GUN);
            server.halt(false);
            return;
        }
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
        for (Round r : PLAN) total += 300 + r.watch() + r.delay() * 20L;
        server.tickRateManager().requestGameToSprint((int) Math.min(Integer.MAX_VALUE, total * 2 + 4000));
        SelfTest.LOG.info("[SCENES] {} rounds planned, about {} ticks; manifest {}", PLAN.size(), total, manifest);
        ticks = 0;
    }

    static void onTick(ServerTickEvent.Post e) {
        if (ticks < 0) return;
        ticks++;
        if (ticks < 60) return; // chunks forced and loaded
        MinecraftServer server = e.getServer();
        ServerLevel ow = server.overworld();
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
        server.halt(false);
    }

    // ---- one round ----------------------------------------------------------------------------------------------

    /** What her record should show of an actor. */
    enum Expect { HAND_SEEN, HAND_UNSEEN, SEEN, NEVER_SEEN }

    /** An actor: who, what it held, its part, where it starts and goes (null: stays), whether it fires. */
    static final class Actor {
        final Mob mob;
        final String role, holding;
        final int[] from, to;
        final int[][] via;
        final boolean fires;
        final Expect expect;
        final boolean hides;
        int leg;

        Actor(Mob mob, String role, String holding, int[] from, int[][] via, boolean fires, Expect expect, boolean hides) {
            this.mob = mob;
            this.role = role;
            this.holding = holding;
            this.from = from;
            this.via = via;
            this.to = via == null ? null : via[via.length - 1];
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
        ArmorStand dummy;
        Path file;
        boolean done, arrived;
        long t0, tWent = -1, tBehind = -1, tFired = -1;
        int behindAt = -1, endAt = -1;
        Mob shooter;

        Current(Round r) {
            this.r = r;
        }

        BlockPos at(int[] xz) {
            return origin.offset(xz[0], 0, xz[1] + (xz == AWAY ? 0 : r.shift()));
        }

        Vec3 pos(int[] xz) {
            return Vec3.atBottomCenterOf(at(xz));
        }

        void spot(String name, int[] xz) {
            spots.add(name, vec(pos(xz)));
        }

        void setUp(ServerLevel ow) {
            clearArena(ow);
            t0 = ow.getGameTime();
            maid = SelfTest.maid(ow, origin, String.format("S%02d-R%02d", r.scene(), r.round()), owner);
            face(maid);
            String v = r.variant();
            if (r.kind() != Kind.FOLLOWS) {
                wall(ow, WALL_X, -3 + r.shift(), 3 + r.shift());
                spot("spot", SPOT);
            }
            switch (r.kind()) {
                case SEEN_GUN_HIDES -> {
                    boolean far = v.equals("hand out of reach");
                    int[] from = far ? START_FAR : START_A;
                    add(gunner(ow, from), "walks behind the wall, fires", GUN, from, via(CORNER, SPOT), true, far ? Expect.HAND_UNSEEN : Expect.HAND_SEEN, true);
                }
                case PLUS_BYSTANDER -> {
                    add(gunner(ow, START_A), "walks behind the wall, fires", GUN, START_A, via(CORNER, SPOT), true, Expect.HAND_SEEN, true);
                    boolean cow = v.startsWith("cow"), seen = v.endsWith("in sight");
                    int[] at = seen ? NEAR_SPOT : BEHIND_SPOT;
                    add(standing(ow, cow ? EntityType.COW : EntityType.VILLAGER, at), seen ? "stands in front of the wall, in sight, 3 blocks from the spot"
                            : "stands behind the wall, never seen", "", at, null, false, seen ? Expect.SEEN : Expect.NEVER_SEEN, false);
                }
                case TWO_GUNS -> {
                    boolean same = v.startsWith("same wall"), aFires = v.endsWith("A fires");
                    int[][] toB = same ? via(CORNER_N, SPOT_SAME_B) : via(CORNER2, SPOT2);
                    if (!same) {
                        wall(ow, WALL_X, -19 + r.shift(), -13 + r.shift());
                        spot("spot2", SPOT2);
                    } else spot("spotB", SPOT_SAME_B);
                    add(gunner(ow, START_A), "A: walks behind the first wall", GUN, START_A, via(CORNER, SPOT), aFires, Expect.HAND_SEEN, true);
                    add(gunner(ow, START_B), same ? "B: walks behind the first wall" : "B: walks behind the second wall", GUN, START_B, toB, !aFires, Expect.HAND_SEEN, true);
                }
                case NEVER_SEEN_SHOOTER -> {
                    add(gunner(ow, SPOT), "stands behind the wall, never seen, fires", GUN, SPOT, null, true, Expect.NEVER_SEEN, false);
                    add(standing(ow, EntityType.VILLAGER, NEAR_SPOT), "stands in front of the wall, in sight, 3 blocks from the spot, unarmed", "", NEAR_SPOT, null, false, Expect.SEEN, false);
                }
                case OTHER_ITEM_HIDES -> {
                    boolean bow = v.equals("crossbow");
                    Mob m = bow ? walker(ow, EntityType.PILLAGER, START_A, new ItemStack(Items.CROSSBOW)) : walker(ow, EntityType.HUSK, START_A, new ItemStack(Items.IRON_SWORD));
                    add(m, "walks behind the wall, doesn't fire", bow ? "minecraft:crossbow" : "minecraft:iron_sword", START_A, via(CORNER, SPOT), false, Expect.HAND_SEEN, true);
                    add(gunner(ow, BEHIND_SPOT), "stands behind the wall, never seen, fires", GUN, BEHIND_SPOT, null, true, Expect.NEVER_SEEN, false);
                }
                case TOWARD_AND_AWAY -> {
                    add(gunner(ow, START_A), "walks toward the wall and behind it, fires", GUN, START_A, via(CORNER, SPOT), true, Expect.HAND_SEEN, true);
                    add(gunner(ow, START_AWAY), "walks away from the wall, out of her view behind her", GUN, START_AWAY, via(AWAY), false, Expect.HAND_SEEN, true);
                    spot("away", AWAY);
                }
                case IN_SIGHT -> add(gunner(ow, IN_VIEW), "stands in her sight, fires", GUN, IN_VIEW, null, true, Expect.HAND_SEEN, false);
                case FOLLOWS -> {
                    spot("A", SOUND_A);
                    spot("B", SOUND_B);
                }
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

        void add(Mob m, String role, String holding, int[] from, int[][] via, boolean fires, Expect expect, boolean hides) {
            actors.add(new Actor(m, role, holding, from, via, fires, expect, hides));
        }

        static int[][] via(int[]... points) {
            return points;
        }

        /** One tick of the round; true when it's over. */
        boolean step(ServerLevel ow, int t) {
            face(maid);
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
                }
            }
            if (behindAt >= 0 && tFired < 0 && t >= behindAt + r.delay() * 20) {
                for (Actor a : actors) if (a.fires) shooter = a.mob;
                fire(ow, shooter);
                tFired = ow.getGameTime();
                endAt = t + 60;
            }
            return endAt >= 0 && t >= endAt;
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
            float yaw = (float) (Math.toDegrees(Math.atan2(-moved.x, moved.z)));
            a.mob.setYRot(yaw);
            a.mob.setYHeadRot(yaw);
            a.mob.setYBodyRot(yaw);
            a.mob.move(net.minecraft.world.entity.MoverType.SELF, moved);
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

        void fire(ServerLevel ow, Mob m) {
            ItemStack gun = m.getMainHandItem();
            CustomData.update(DataComponents.CUSTOM_DATA, gun, tag -> tag.putInt("AmmoCount", 15));
            m.lookAt(dummy, 360, 360);
            try {
                attack.invoke(null, m, dummy, gun);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException(ex);
            }
            JsonObject o = new JsonObject();
            o.addProperty("t", ow.getGameTime());
            o.addProperty("id", m.getUUID().toString());
            o.addProperty("gun", BuiltInRegistries.ITEM.getKey(gun.getItem()).toString());
            o.add("at", vec(m.position()));
            fired.add(o);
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
            p.addProperty("shift_z", r.shift());
            p.addProperty("watched_s", r.watch() / 20.0);
            if (r.kind() != Kind.FOLLOWS) p.addProperty("walk_blocks_per_s", WALK * 20);
            if (r.kind() == Kind.FOLLOWS) p.addProperty("rate", r.variant().startsWith("3 of 4") ? 0.75 : 0.25);
            line.add("params", p);
            line.addProperty("file", file.getFileName().toString());
            JsonObject m = new JsonObject();
            m.addProperty("id", maid.getUUID().toString());
            m.addProperty("name", maid.getName().getString());
            m.add("at", vec(maid.position()));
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
                o.add("from", vec(pos(a.from)));
                if (a.via != null) {
                    JsonArray path = new JsonArray();
                    for (int[] q : a.via) path.add(vec(pos(q)));
                    o.add("path", path);
                }
                o.add("end", vec(a.mob.position()));
                o.addProperty("fires", a.fires);
                as.add(o);
            }
            line.add("actors", as);
            line.addProperty("shooter", shooter == null ? null : shooter.getUUID().toString());
            line.add("fired", fired);
            if (!sounds.isEmpty()) line.add("sounds", sounds);
            JsonObject t = new JsonObject();
            t.addProperty("start", t0);
            if (tWent >= 0) t.addProperty("went", tWent);
            if (tBehind >= 0) t.addProperty("behind", tBehind);
            if (tFired >= 0) t.addProperty("fired", tFired);
            t.addProperty("stop", now);
            line.add("t", t);
            if (tBehind >= 0 && actors.stream().anyMatch(a -> a.to != null)) line.addProperty("arrived", arrived);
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
         * not as set up (a hand made out or not), the walkers leaving her sight and not seen again behind the wall; scene 8's
         * sounds heard, each as what it was.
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
            if (!arrived && tBehind >= 0 && actors.stream().anyMatch(a -> a.to != null)) problems.add("not all got there");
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
                Set<String> srcs = new HashSet<>();
                int shots = 0;
                for (JsonObject o : lines) {
                    if (!"heard".equals(o.get("kind").getAsString()) || !"gunshot".equals(o.get("sound").getAsString())) continue;
                    shots++;
                    if (o.getAsJsonObject("truth").has("src")) srcs.add(o.getAsJsonObject("truth").get("src").getAsString());
                }
                String shot = shooter == null ? null : shooter.getUUID().toString();
                if (shots != 1) problems.add(shots + " gunshots heard (1 fired)");
                if (shots > 0 && (shot == null || !srcs.equals(Set.of(shot)))) problems.add("truth.src " + srcs + " is not the shooter " + shot);
                for (Actor a : actors) {
                    String id = a.mob.getUUID().toString();
                    boolean seen = false, hand = false, handRight = false, left = false, seenBehind = false;
                    for (JsonObject o : lines) {
                        String k = o.get("kind").getAsString();
                        if (!o.has("id") || !id.equals(o.get("id").getAsString())) continue;
                        if (k.equals("seen")) {
                            seen = true;
                            if (o.has("hand")) {
                                hand = true;
                                if (a.holding.equals(o.get("hand").getAsString())) handRight = true;
                            }
                            if (tBehind >= 0 && o.get("t").getAsLong() > tBehind + 20) seenBehind = true;
                        }
                        if (k.equals("left")) left = true;
                    }
                    String who = a.role.split(",")[0];
                    switch (a.expect) {
                        case HAND_SEEN -> {
                            if (!handRight) problems.add(who + ": its " + a.holding + " not made out");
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
                    }
                }
            }
            return problems.isEmpty() ? "ok (" + lines.size() + " lines)" : "check: " + String.join("; ", problems) + " (" + lines.size() + " lines)";
        }

        void tearDown(ServerLevel ow) {
            done = true;
            if (maid != null && local.maidbrain.senses.Recorder.recording(maid.getUUID()))
                local.maidbrain.senses.Recorder.stop(maid.getUUID(), "round failed", ow.getGameTime());
            if (maid != null) maid.discard();
            for (Actor a : actors) a.mob.discard();
            for (Entity e : extra) e.discard();
            for (int i = 0; i < walls.size(); i++) {
                JsonObject w = walls.get(i).getAsJsonObject();
                JsonArray f = w.getAsJsonArray("from"), to = w.getAsJsonArray("to");
                for (int x = f.get(0).getAsInt(); x < to.get(0).getAsInt(); x++)
                    for (int y = f.get(1).getAsInt(); y < to.get(1).getAsInt(); y++)
                        for (int z = f.get(2).getAsInt(); z < to.get(2).getAsInt(); z++)
                            ow.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            clearArena(ow);
        }

        void wall(ServerLevel ow, int dx, int z0, int z1) {
            for (int z = z0; z <= z1; z++) for (int dy = 0; dy < 3; dy++)
                ow.setBlock(origin.offset(dx, dy, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            JsonObject w = new JsonObject();
            w.add("from", vec(Vec3.atLowerCornerOf(origin.offset(dx, 0, z0))));
            w.add("to", vec(Vec3.atLowerCornerOf(origin.offset(dx + 1, 3, z1 + 1))));
            walls.add(w);
        }

        Mob gunner(ServerLevel ow, int[] at) {
            return walker(ow, EntityType.PILLAGER, at, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(GUN))));
        }

        /** A mob that keeps still unless walked: no goals, no target, its idle voice silenced (its steps are heard). */
        Mob walker(ServerLevel ow, EntityType<? extends Mob> type, int[] xz, ItemStack hand) {
            Mob m = type.create(ow);
            BlockPos at = at(xz);
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            m.setItemSlot(EquipmentSlot.MAINHAND, hand);
            m.setPersistenceRequired();
            m.setInvulnerable(true);
            m.ambientSoundTime = Integer.MIN_VALUE / 2;
            ow.addFreshEntity(m);
            m.goalSelector.removeAllGoals(g -> true);
            m.targetSelector.removeAllGoals(g -> true);
            m.setTarget(null);
            return m;
        }

        Mob standing(ServerLevel ow, EntityType<? extends Mob> type, int[] xz) {
            Mob m = type.create(ow);
            BlockPos at = at(xz);
            m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
            m.setNoAi(true);
            m.setSilent(true);
            m.setInvulnerable(true);
            m.setPersistenceRequired();
            ow.addFreshEntity(m);
            return m;
        }

    }

    static void face(EntityMaid m) {
        m.setYRot(-90);
        m.setYHeadRot(-90);
        m.setYBodyRot(-90);
        m.setXRot(0);
    }

    /** Nothing left over from the last round: blocks above the ground, and entities. */
    static void clearArena(ServerLevel ow) {
        AABB box = new AABB(origin.getX() - 40, origin.getY() - 1, origin.getZ() - 40, origin.getX() + 50, origin.getY() + 10, origin.getZ() + 40);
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
