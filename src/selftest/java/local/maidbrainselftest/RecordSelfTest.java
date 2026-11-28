package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.senses.BlockSight;
import local.maidbrain.senses.Events;
import local.maidbrain.senses.Hearing;
import local.maidbrain.senses.Sight;
import local.maidbrain.senses.Tracks;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import static local.maidbrainselftest.SelfTest.check;

/**
 * 0.23.0: the senses recording (Planner's replay data, fields settled on the team channel 2026-11-28). A scene in the air
 * (y 200), 70 blocks south-west of spawn: Aya on a platform looking east at a Zombie with an iron sword 6 blocks off, an
 * empty-handed Husk beside it, a Zombie 20 blocks off (made out, its hand too far) and a Cow at her side; the Zombie moves;
 * a wall goes up (hidden); she turns north (turned); a Skeleton she sees dies (died); sounds (a Husk behind the wall, a
 * mob at a door, a gunshot behind her) with the game's truth kept apart; her events; herself with a place; the stop line;
 * the size cap; recordOnLoad and a maid gone.
 */
final class RecordSelfTest {
    private RecordSelfTest() {}

    static final List<Entity> SPAWNED = new ArrayList<>();
    static final List<BlockPos> BUILT = new ArrayList<>();

    static <T extends Mob> T mob(ServerLevel ow, EntityType<T> type, BlockPos at) {
        T m = type.create(ow);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        m.setNoAi(true);
        m.setSilent(true);
        ow.addFreshEntity(m);
        SPAWNED.add(m);
        return m;
    }

    static void set(ServerLevel ow, BlockPos p, net.minecraft.world.level.block.state.BlockState s) {
        ow.setBlock(p, s, Block.UPDATE_CLIENTS);
        BUILT.add(p.immutable());
    }

    static void face(EntityMaid m, float yaw) {
        m.setYRot(yaw);
        m.setYHeadRot(yaw);
        m.setYBodyRot(yaw);
    }

    static List<JsonObject> read(Path file) throws Exception {
        List<JsonObject> out = new ArrayList<>();
        for (String l : Files.readAllLines(file)) if (!l.isBlank()) out.add(JsonParser.parseString(l).getAsJsonObject());
        return out;
    }

    static String s(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null;
    }

    static JsonObject first(List<JsonObject> lines, Predicate<JsonObject> p) {
        for (JsonObject o : lines) if (p.test(o)) return o;
        return null;
    }

    static List<JsonObject> all(List<JsonObject> lines, Predicate<JsonObject> p) {
        return lines.stream().filter(p).toList();
    }

    static Predicate<JsonObject> kind(String k) {
        return o -> k.equals(s(o, "kind"));
    }

    static Predicate<JsonObject> about(String kind, Entity e) {
        String id = e.getUUID().toString();
        return o -> kind.equals(s(o, "kind")) && id.equals(s(o, "id"));
    }

    static String brief(JsonObject o) {
        if (o == null) return "none";
        String t = o.toString();
        return t.length() > 260 ? t.substring(0, 260) + "…" : t;
    }

    static void run(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        boolean paused = BlockSight.glancesPaused;
        BlockSight.glancesPaused = true;
        Boolean wasOn = Hearing.testEnabled;
        var guns = Hearing.guns;
        long dayTime = ow.getDayTime();
        boolean onLoad0 = MaidBrainConfig.RECORD_ON_LOAD.get();
        try {
            ow.setDayTime(6000);
            Hearing.testEnabled = true;
            Hearing.errorScale = 0;
            Hearing.testMask = 1.0;
            BlockPos sp = ow.getSharedSpawnPos();
            int x = ((sp.getX() - 70) >> 4 << 4) + 8, z = ((sp.getZ() + 70) >> 4 << 4) + 8;
            for (int cx = (x - 40) >> 4; cx <= (x + 40) >> 4; cx++) for (int cz = (z - 40) >> 4; cz <= (z + 40) >> 4; cz++) ow.getChunk(cx, cz);
            BlockPos o = new BlockPos(x, 200, z);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) set(ow, o.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
            UUID master = SelfTest.p.getUUID();
            EntityMaid aya = SelfTest.maid(ow, o, "Aya", master);
            SPAWNED.add(aya);
            String porch = WorldTools.mark(aya, "record test porch", o.getX() + " " + o.getY() + " " + o.getZ(), "", false, "", 0);
            face(aya, -90);
            Tracks.TEST_FROM_SIGHT.put(aya.getUUID(), true);
            Hearing.refresh(ow);
            Hearing.clear(aya);
            Tracks.clear(aya);
            Events.clear(aya);

            Mob sword = mob(ow, EntityType.ZOMBIE, o.offset(6, 0, 0));
            sword.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            Mob bare = mob(ow, EntityType.HUSK, o.offset(6, 0, 2));
            Mob farOne = mob(ow, EntityType.ZOMBIE, o.offset(20, 0, -1));
            farOne.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            Mob cow = mob(ow, EntityType.COW, o.offset(0, 0, 5));

            String said = local.maidbrain.senses.Recorder.start(aya, "command");
            Path file = local.maidbrain.senses.Recorder.file(aya.getUUID());
            String again = local.maidbrain.senses.Recorder.start(aya, "command");
            check("record (0.23.0): /maidbrain record start: a file in logs/maidbrain-senses/ named for her; a second start says it's already on",
                    file != null && file.getParent().getFileName().toString().equals("maidbrain-senses") && file.getFileName().toString().endsWith("-Aya.jsonl")
                            && again.contains("already"), said + " | " + again);

            // --- what she sees -----------------------------------------------------------------------------------------
            long t0 = ow.getGameTime();
            Sight.glance(aya, -90, 0, true, null);
            SelfTest.advance(ow, 10);
            sword.moveTo(sword.getX(), sword.getY(), sword.getZ() + 3); // 3 blocks: a new line
            Sight.glance(aya, -90, 0, true, null);
            long lastSword = ow.getGameTime();
            for (int dy = -1; dy <= 3; dy++) for (int dz = -3; dz <= 4; dz++) set(ow, o.offset(3, dy, dz), Blocks.STONE.defaultBlockState());
            long wallAt = ow.getGameTime();
            for (int i = 0; i < 12; i++) { // the ones that stay put: re-checked with a line every 3 s (Sight.reline), then hidden
                SelfTest.advance(ow, 10);
                Sight.glance(aya, -90, 0, true, null);
            }
            long lastCow = ow.getGameTime();
            face(aya, 180); // north: the cow (south) is behind her
            SelfTest.advance(ow, 10);
            Sight.glance(aya, 180, 0, true, null);
            SelfTest.advance(ow, 10);
            Sight.glance(aya, 180, 0, true, null); // the cow left: turned
            Mob dying = mob(ow, EntityType.SKELETON, o.offset(0, 0, -6));
            SelfTest.advance(ow, 10);
            Sight.glance(aya, 180, 0, true, null);
            dying.hurt(ow.damageSources().generic(), 1000);
            Tracks.forgetDied();

            // --- what she hears --------------------------------------------------------------------------------------
            Hearing.clearRays();
            ow.playSeededSound(null, bare.getX(), bare.getY(), bare.getZ(), BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.HUSK_AMBIENT),
                    SoundSource.HOSTILE, 1f, 1f, 0L);
            Hearing.flush(server);
            Mob atDoor = mob(ow, EntityType.ZOMBIE, o.offset(-6, 0, 1));
            Hearing.clearRays();
            Hearing.onLevelEvent(ow, 1019, o.offset(-6, 0, 0), 0, null);
            Hearing.flush(server);
            Mob plinker = mob(ow, EntityType.SKELETON, o.offset(0, 0, 14)); // behind her, unseen
            Hearing.guns = e -> e == plinker ? "Revolver" : null;
            Hearing.clearRays();
            ow.gameEvent(plinker, GameEvent.PROJECTILE_SHOOT, plinker.position());
            Hearing.flush(server);
            Hearing.guns = guns;
            // 0.23.4: a note block behind glass west of her (glass muffles, doesn't block: through says glass)
            for (int dy = 0; dy <= 2; dy++) for (int dz = -2; dz <= 1; dz++) set(ow, o.offset(-3, dy, dz), Blocks.GLASS.defaultBlockState());
            Hearing.clearRays();
            ow.playSeededSound(null, o.getX() - 4.5, o.getY() + 1.0, o.getZ() - 0.5, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.NOTE_BLOCK_BELL.value()),
                    SoundSource.RECORDS, 1f, 1f, 0L);
            Hearing.flush(server);
            local.maidbrain.senses.Recorder.tick(server, false); // her events
            SelfTest.advance(ow, 20);
            local.maidbrain.senses.Recorder.tick(server, true); // herself
            long stopAt = ow.getGameTime();
            String stopped = local.maidbrain.senses.Recorder.stop(aya.getUUID(), "command", stopAt);
            local.maidbrain.senses.Recorder.sync();
            List<JsonObject> lines = read(file);

            JsonObject start = lines.isEmpty() ? null : lines.getFirst();
            JsonObject settings = start != null && start.has("settings") ? start.getAsJsonObject("settings") : null;
            JsonObject self0 = lines.size() > 1 ? lines.get(1) : null;
            check("record: the first line says what the file is (start, v 1, the mod's version, her name and UUID, the settings in force, the "
                            + "switches), then herself",
                    start != null && "start".equals(s(start, "kind")) && start.get("v").getAsInt() == 1 && s(start, "mod") != null && s(start, "mod").matches("\\d+\\.\\d+\\.\\d+")
                            && "Aya".equals(s(start, "maid")) && aya.getUUID().toString().equals(s(start, "uuid")) && settings != null
                            && settings.get("hand").getAsDouble() == 12 && start.getAsJsonObject("switches").get("hearing").getAsBoolean()
                            && start.get("t").getAsLong() == t0 && self0 != null && "self".equals(s(self0, "kind")) && self0.has("dim"),
                    brief(start) + " | " + brief(self0));

            List<JsonObject> swordSeen = all(lines, about("seen", sword));
            JsonObject bareSeen = first(lines, about("seen", bare)), farSeen = first(lines, about("seen", farOne)), cowSeen = first(lines, about("seen", cow));
            check("record: seen: the Zombie 6 blocks off made out in the centre with its iron sword in hand (type and flags given); the Husk's "
                            + "empty hand (\"\"); the Zombie 20 blocks off made out, its hand too far to tell (no hand)",
                    !swordSeen.isEmpty() && swordSeen.getFirst().get("madeOut").getAsBoolean() && "centre".equals(s(swordSeen.getFirst(), "view"))
                            && "minecraft:iron_sword".equals(s(swordSeen.getFirst(), "hand")) && "minecraft:zombie".equals(s(swordSeen.getFirst(), "type"))
                            && swordSeen.getFirst().get("hostile").getAsBoolean() && !swordSeen.getFirst().has("truth")
                            && bareSeen != null && "".equals(s(bareSeen, "hand"))
                            && farSeen != null && farSeen.get("madeOut").getAsBoolean() && !farSeen.has("hand"),
                    brief(swordSeen.isEmpty() ? null : swordSeen.getFirst()) + " | " + brief(bareSeen) + " | " + brief(farSeen));
            check("record: seen: the Cow at her side, not made out: only what she could tell (\"an animal or creature\", no type, no flags), "
                            + "its type in truth",
                    cowSeen != null && !cowSeen.get("madeOut").getAsBoolean() && "side".equals(s(cowSeen, "view"))
                            && "an animal or creature".equals(s(cowSeen, "what")) && !cowSeen.has("type") && !cowSeen.has("hostile")
                            && cowSeen.has("truth") && "minecraft:cow".equals(s(cowSeen.getAsJsonObject("truth"), "type")),
                    brief(cowSeen));
            check("record: seen: a new line when it moved 2+ blocks (the Zombie, 3 blocks), none for the ones that stayed",
                    swordSeen.size() == 2 && all(lines, about("seen", bare)).size() == 1, swordSeen.size() + " " + all(lines, about("seen", bare)).size());

            JsonObject swordLeft = first(lines, about("left", sword)), cowLeft = first(lines, about("left", cow)), diedLeft = first(lines, about("left", dying));
            check("record: left: behind the wall (hidden; one that stayed put once her next full look came, within 3 s), at the first glance "
                            + "that missed it, with the tick of her last sighting (last) and where it was; the Cow behind her when she turned north "
                            + "(turned); the Skeleton she saw killed (died)",
                    swordLeft != null && "hidden".equals(s(swordLeft, "how")) && swordLeft.get("t").getAsLong() - swordLeft.get("last").getAsLong() == 10
                            && swordLeft.get("t").getAsLong() <= wallAt + Sight.reline + 20 && swordLeft.get("last").getAsLong() >= lastSword && swordLeft.has("at")
                            && cowLeft != null && "turned".equals(s(cowLeft, "how")) && cowLeft.get("last").getAsLong() == lastCow
                            && diedLeft != null && "died".equals(s(diedLeft, "how")),
                    "wall at " + wallAt + " | " + brief(swordLeft) + " | " + brief(cowLeft) + " | " + brief(diedLeft));

            String bareId = bare.getUUID().toString();
            JsonObject groan = first(lines, o2 -> "heard".equals(s(o2, "kind")) && o2.has("truth")
                    && bareId.equals(s(o2.getAsJsonObject("truth"), "src")));
            boolean idOnlyInTruth = false;
            if (groan != null) {
                JsonObject copy = groan.deepCopy();
                copy.remove("truth");
                copy.remove("track"); // her memory's link: the track id (Planner's addition)
                idOnlyInTruth = !copy.toString().contains(bareId);
            }
            check("record: heard: the Husk groaning behind the wall: where she thinks it was, how muffled, her memory's link (track); the game's "
                            + "source only in truth (src, how spot, the sound's id)",
                    groan != null && "creature".equals(s(groan, "sound")) && groan.has("est") && groan.get("factor").getAsDouble() < 1
                            && groan.get("blocked").getAsBoolean() && bareId.equals(s(groan, "track"))
                            && "spot".equals(s(groan.getAsJsonObject("truth"), "how"))
                            && "minecraft:entity.husk.ambient".equals(s(groan.getAsJsonObject("truth"), "sound")) && idOnlyInTruth,
                    brief(groan));
            JsonObject glassNote = first(lines, o2 -> "heard".equals(s(o2, "kind")) && o2.has("truth")
                    && "minecraft:block.note_block.bell".equals(s(o2.getAsJsonObject("truth"), "sound")));
            check("record (0.23.4): heard: what a sound came through (through): the Husk behind the stone wall, solid; a note block behind "
                            + "glass, glass alone, muffled (factor under 1) but not blocked",
                    groan != null && groan.has("through") && groan.getAsJsonArray("through").toString().contains("\"solid\"")
                            && glassNote != null && glassNote.has("through") && "[\"glass\"]".equals(glassNote.getAsJsonArray("through").toString())
                            && !glassNote.get("blocked").getAsBoolean() && glassNote.get("factor").getAsDouble() < 1,
                    brief(groan) + " | " + brief(glassNote));
            JsonObject cover = swordLeft != null && swordLeft.has("cover") ? swordLeft.getAsJsonObject("cover") : null;
            check("record (0.23.4): left: what hid it (cover): the Zombie behind the stone wall 3 blocks east: stone, 2.5 blocks off, about 8 "
                            + "blocks wide across her line (the wall's 8), its edges' yaws either side of east",
                    cover != null && "minecraft:stone".equals(s(cover, "block")) && Math.abs(cover.get("dist").getAsDouble() - 2.5) < 0.6
                            && cover.get("width").getAsDouble() >= 7 && cover.get("width").getAsDouble() <= 9 && !cover.has("capped")
                            && cover.getAsJsonArray("yaw").size() == 2 && cover.getAsJsonArray("yaw").get(0).getAsDouble() < -90
                            && cover.getAsJsonArray("yaw").get(1).getAsDouble() > -90
                            && first(lines, o2 -> "left".equals(s(o2, "kind")) && !"hidden".equals(s(o2, "how")) && o2.has("cover")) == null,
                    brief(swordLeft));
            JsonObject door = first(lines, o2 -> "heard".equals(s(o2, "kind")) && o2.has("truth")
                    && "level_event:1019".equals(s(o2.getAsJsonObject("truth"), "sound")));
            JsonObject shot = first(lines, o2 -> "heard".equals(s(o2, "kind")) && "gunshot".equals(s(o2, "sound")));
            check("record: heard: a mob at a door: no source in truth (her ears' guess isn't the game's word); a shot behind her: the gun named "
                            + "by the sound, the shooter in truth (named)",
                    door != null && !door.getAsJsonObject("truth").has("src") && "banging on a door".equals(s(door, "verb"))
                            && shot != null && "Revolver".equals(s(shot, "gun")) && plinker.getUUID().toString().equals(s(shot.getAsJsonObject("truth"), "src"))
                            && "named".equals(s(shot.getAsJsonObject("truth"), "how"))
                            && "minecraft:projectile_shoot".equals(s(shot.getAsJsonObject("truth"), "sound")),
                    brief(door) + " | " + brief(shot));

            JsonObject ev = first(lines, o2 -> "event".equals(s(o2, "kind")) && "HEARD".equals(s(o2, "how")) && s(o2, "key").startsWith("heard:shot"));
            List<JsonObject> selves = all(lines, kind("self"));
            JsonObject lastSelf = selves.isEmpty() ? null : selves.getLast();
            check("record: event: her recent event for the shot (id, key, how HEARD, count, text); self once a second (yaw, place)",
                    ev != null && ev.has("id") && ev.get("count").getAsInt() == 1 && s(ev, "text").startsWith("heard a gunshot")
                            && selves.size() >= 2 && lastSelf != null && lastSelf.get("yaw").getAsDouble() == 180
                            && "record test porch".equals(s(lastSelf, "place")),
                    brief(ev) + " | " + selves.size() + " " + brief(lastSelf) + " | " + porch);

            JsonObject stop = lines.getLast();
            Map<String, Integer> counted = new LinkedHashMap<>();
            for (JsonObject l : lines) if (l != stop) counted.merge(s(l, "kind"), 1, Integer::sum);
            boolean countsMatch = stop.has("counts");
            if (countsMatch) for (Map.Entry<String, Integer> en : counted.entrySet())
                countsMatch &= stop.getAsJsonObject("counts").has(en.getKey()) && stop.getAsJsonObject("counts").get(en.getKey()).getAsInt() == en.getValue();
            check("record: the last line: stop, why (command), the counts per kind (a whole file, not a cut one); she's no longer recorded",
                    "stop".equals(s(stop, "kind")) && "command".equals(s(stop, "why")) && countsMatch
                            && !local.maidbrain.senses.Recorder.recording(aya.getUUID()),
                    stopped + " | " + brief(stop) + " | " + counted);

            // --- the size cap ----------------------------------------------------------------------------------------
            local.maidbrain.senses.Recorder.testCapBytes = 1500;
            local.maidbrain.senses.Recorder.start(aya, "command");
            Path capped = local.maidbrain.senses.Recorder.file(aya.getUUID());
            for (int i = 0; i < 20; i++) {
                SelfTest.advance(ow, 20);
                local.maidbrain.senses.Recorder.tick(server, true);
            }
            local.maidbrain.senses.Recorder.sync();
            local.maidbrain.senses.Recorder.tick(server, false); // the closed one is let go
            List<JsonObject> capLines = read(capped);
            JsonObject capStop = capLines.getLast();
            check("record: at its size cap the file stops with a stop line (why: size cap) and she's no longer recorded",
                    "stop".equals(s(capStop, "kind")) && "size cap".equals(s(capStop, "why")) && Files.size(capped) < 3000
                            && !local.maidbrain.senses.Recorder.recording(aya.getUUID()),
                    capLines.size() + " lines, " + Files.size(capped) + " bytes | " + brief(capStop));
            local.maidbrain.senses.Recorder.testCapBytes = 0;

            // --- recordOnLoad, and a maid gone ------------------------------------------------------------------------
            MaidBrainConfig.RECORD_ON_LOAD.set(true);
            EntityMaid nue = SelfTest.maid(ow, o.offset(0, 0, -20), "Nue", master);
            SPAWNED.add(nue);
            boolean auto = local.maidbrain.senses.Recorder.recording(nue.getUUID());
            Path nueFile = local.maidbrain.senses.Recorder.file(nue.getUUID());
            MaidBrainConfig.RECORD_ON_LOAD.set(false);
            nue.discard();
            SelfTest.advance(ow, 20);
            local.maidbrain.senses.Recorder.tick(server, true);
            local.maidbrain.senses.Recorder.sync();
            List<JsonObject> nueLines = nueFile == null ? List.of() : read(nueFile);
            check("record: senses.recordOnLoad starts a recording when a maid of someone's loads (how: on load); she's gone: its last line says "
                            + "so (maid gone)",
                    auto && !nueLines.isEmpty() && "on load".equals(s(nueLines.getFirst(), "how")) && "stop".equals(s(nueLines.getLast(), "kind"))
                            && "maid gone".equals(s(nueLines.getLast(), "why")) && !local.maidbrain.senses.Recorder.recording(nue.getUUID()),
                    auto + " " + nueLines.size() + " | " + brief(nueLines.isEmpty() ? null : nueLines.getLast()));

            // --- 0.23.0: what re-checking still creatures every 3 s costs: 50 still cows, 60 glances half a second apart ----------
            List<Mob> cows = new ArrayList<>();
            for (int dx = -5; dx <= 4; dx++) for (int dz = -12; dz <= -8; dz++) cows.add(mob(ow, EntityType.COW, o.offset(dx, 0, dz)));
            Tracks.clear(aya);
            double[] ms = new double[2];
            String[] stats = new String[2];
            long reline0 = Sight.reline;
            for (int run = 0; run < 2; run++) {
                Sight.reline = run == 0 ? Long.MAX_VALUE / 4 : reline0; // before 0.23.0 (never again), then now
                for (int i = 0; i < 10; i++) { // warm up, each run from the same start
                    SelfTest.advance(ow, 10);
                    Sight.glance(aya, 180, 0, true, null);
                }
                Sight.resetStats();
                for (int i = 0; i < 60; i++) {
                    SelfTest.advance(ow, 10);
                    Sight.glance(aya, 180, 0, true, null);
                }
                ms[run] = Sight.msEach();
                stats[run] = Sight.stats();
            }
            Sight.reline = reline0;
            for (Mob c : cows) c.discard();
            check("sight (0.23.0): still creatures get a full look again every 3 s; with 50 still cows in view, glances half a second apart, "
                            + "that costs little next to never looking again (0.23.2: measured against it, as the workspace's speed varies)",
                    ms[1] < ms[0] * 1.6 + 0.05 && ms[1] < 1.0, String.format(java.util.Locale.ROOT, "before (never again): %.3f ms (%s); now: %.3f ms (%s)", ms[0], stats[0], ms[1], stats[1]));

            // --- 0.23.3: a creature seen a moment ago isn't given a line again only while it stays where she last looked at it ----
            // (before, "within a block of where her memory had it", and that memory was moved to where it really was: one
            // creeping a third of a block a glance went on being "seen" behind a wall, its track following it there; found
            // in Planner's scripted scenes, 2026-11-28). A wall south of her, a Zombie 6 blocks off creeping west into its
            // shadow.
            for (int dx = -3; dx <= 0; dx++) for (int dy = 0; dy <= 2; dy++) set(ow, o.offset(dx, dy, 4), Blocks.STONE.defaultBlockState());
            face(aya, 0);
            Tracks.clear(aya);
            Mob creep = mob(ow, EntityType.ZOMBIE, o.offset(2, 0, 6));
            SelfTest.advance(ow, 10);
            Sight.glance(aya, 0, 0, true, null);
            boolean seenFirst = Tracks.of(aya).get(creep.getUUID()) != null;
            List<Sight.Seen> lastGlance = List.of();
            for (int i = 0; i < 8; i++) {
                if (i < 6) creep.setPos(creep.getX() - 0.35, creep.getY(), creep.getZ());
                SelfTest.advance(ow, 10);
                lastGlance = Sight.glance(aya, 0, 0, true, null);
            }
            Tracks.Track crept = Tracks.of(aya).get(creep.getUUID());
            double keptX = crept == null || crept.at == null ? Double.NaN : crept.at.x - o.getX();
            boolean stillSeen = lastGlance.stream().anyMatch(sn -> sn.id().equals(creep.getUUID()));
            creep.discard();
            check("sight (0.23.3): one creeping out of sight a third of a block a glance is looked at again once it's half a block from where "
                            + "she last looked, and her memory keeps where she saw it, not where it went behind the wall",
                    seenFirst && crept != null && keptX >= 1.0 && !stillSeen,
                    String.format(java.util.Locale.ROOT, "kept at x+%.2f (it went to x+%.2f; hidden west of about x+1.4), still seen at the end: %s", keptX,
                            creep.getX() - o.getX(), stillSeen));

            Hearing.errorScale = 1;
            double r1 = local.maidbrain.senses.Recorder.errorRadiusForTest(0.5, 10, 16);
            Hearing.errorScale = 0;
            check("record: heard's r grows with the estimate's spread (muffled 0.5, 10 blocks: a few blocks), and is 0 with no error",
                    r1 > 1 && r1 < 6 && local.maidbrain.senses.Recorder.errorRadiusForTest(0.5, 10, 16) == 0, r1);
            WorldTools.forget(aya, "record test porch");
        } catch (Exception e) {
            check("record: ran without an exception", false, e.toString());
            SelfTest.LOG.error("[SELFTEST] record", e);
        } finally {
            local.maidbrain.senses.Recorder.testCapBytes = 0;
            local.maidbrain.senses.Recorder.stopAll(server, "test over");
            local.maidbrain.senses.Recorder.sync();
            MaidBrainConfig.RECORD_ON_LOAD.set(onLoad0);
            Hearing.testEnabled = wasOn;
            Hearing.errorScale = 1;
            Hearing.testMask = null;
            Hearing.guns = guns;
            BlockSight.glancesPaused = paused;
            for (Entity e : SPAWNED) Tracks.TEST_FROM_SIGHT.remove(e.getUUID());
            ow.setDayTime(dayTime);
            for (Entity e : SPAWNED) e.discard();
            SPAWNED.clear();
            for (BlockPos p : BUILT) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            BUILT.clear();
        }
    }
}
