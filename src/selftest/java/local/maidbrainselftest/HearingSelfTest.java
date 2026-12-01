package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.report.ReportStore;
import local.maidbrain.report.ReportTriggers;
import local.maidbrain.senses.BlockSight;
import local.maidbrain.senses.Events;
import local.maidbrain.senses.Hearing;
import local.maidbrain.senses.Sight;
import local.maidbrain.senses.SightShow;
import local.maidbrain.senses.Tracks;
import local.maidbrain.senses.Weather;
import local.maidbrain.world.Safety;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static local.maidbrainselftest.SelfTest.check;

/**
 * 0.22.0: her hearing. A scene in the air (y 200, nothing between but what the test builds), 70 blocks south-east of
 * spawn: Hibiki on a small platform looking east. Note blocks 8 blocks east in the open, behind stone, behind wool; the
 * same in rain and asleep; directions in her words; a Husk heard behind her, then seen; a heard threat's report and its
 * cooldown; getting to safety outmatched by Husks heard behind a wall; an explosion and shots in her recent events; a
 * door she keeps hearing; her own door; a block broken; the data map; a death heard; the visualiser; the switch; the cost
 * with 50 cows around her in the rain.
 */
final class HearingSelfTest {
    private HearingSelfTest() {}

    static final List<Entity> SPAWNED = new ArrayList<>();
    static final List<BlockPos> BUILT = new ArrayList<>();

    static <T extends Mob> T mob(ServerLevel ow, EntityType<T> type, BlockPos at) {
        T m = type.create(ow);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        m.setNoAi(true);
        m.setSilent(true); // the test plays their sounds itself
        ow.addFreshEntity(m);
        SPAWNED.add(m);
        return m;
    }

    static void set(ServerLevel ow, BlockPos p, BlockState s) {
        ow.setBlock(p, s, Block.UPDATE_CLIENTS);
        BUILT.add(p.immutable());
    }

    /** A wall across x = {@code x} (relative), 5 high, z from -2 to 2. */
    static void wall(ServerLevel ow, BlockPos o, int x, BlockState s) {
        for (int dy = -1; dy <= 3; dy++) for (int dz = -2; dz <= 2; dz++) set(ow, o.offset(x, dy, dz), s);
    }

    static void play(ServerLevel ow, Vec3 at, SoundEvent sound, float volume) {
        play(ow, at, net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), volume);
    }

    static Hearing.Heard hear(MinecraftServer server, EntityMaid maid, Vec3 at, SoundEvent sound, float volume) {
        return hear(server, maid, at, net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), volume);
    }

    static void play(ServerLevel ow, Vec3 at, Holder<SoundEvent> sound, float volume) {
        ow.playSeededSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, 1f, 0L);
    }

    /** A sound, heard (or not) at once: what she made of it, or null if nothing reached her. */
    static Hearing.Heard hear(MinecraftServer server, EntityMaid maid, Vec3 at, Holder<SoundEvent> sound, float volume) {
        Hearing.clearRays();
        List<Hearing.Heard> r0 = Hearing.recent(maid);
        Hearing.Heard last = r0.isEmpty() ? null : r0.getLast();
        play(server.overworld(), at, sound, volume);
        Hearing.flush(server);
        List<Hearing.Heard> r = Hearing.recent(maid);
        return !r.isEmpty() && r.getLast() != last ? r.getLast() : null;
    }

    static String d(Hearing.Heard h) {
        return h == null ? "unheard" : h.what() + " " + h.where() + String.format(Locale.ROOT, " loud %.3f (base %.3f, through %.2f)", h.loud(), h.base(), h.factor())
                + (h.clear() ? " clear" : "") + (h.blocked() ? " blocked" : "") + (h.used() ? " used" : "");
    }

    static double median(List<Double> xs) {
        List<Double> s = new ArrayList<>(xs);
        s.sort(Double::compare);
        return s.isEmpty() ? 0 : s.size() % 2 == 1 ? s.get(s.size() / 2) : (s.get(s.size() / 2 - 1) + s.get(s.size() / 2)) / 2;
    }

    static List<String> events(EntityMaid m) {
        return Events.snapshot(m).stream().filter(e -> e.how == Events.How.HEARD).map(e -> e.text).toList();
    }

    static void run(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        boolean paused = BlockSight.glancesPaused;
        BlockSight.glancesPaused = true;
        Boolean wasOn = Hearing.testEnabled;
        var guns = Hearing.guns;
        var mods0 = MaidBrainConfig.THREAT_MODS.get();
        long dayTime = ow.getDayTime();
        try {
            ow.setDayTime(6000);
            Hearing.testEnabled = true;
            Hearing.errorScale = 0;
            Hearing.testMask = 1.0;
            BlockPos sp = ow.getSharedSpawnPos();
            int x = ((sp.getX() + 70) >> 4 << 4) + 8, z = ((sp.getZ() + 70) >> 4 << 4) + 8; // 0.22.1: the middle of a 16-block cube (y 200 is too)
            for (int cx = (x - 40) >> 4; cx <= (x + 40) >> 4; cx++) for (int cz = (z - 40) >> 4; cz <= (z + 40) >> 4; cz++) ow.getChunk(cx, cz);
            BlockPos o = new BlockPos(x, 200, z);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) set(ow, o.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
            UUID master = SelfTest.p.getUUID();
            EntityMaid hibiki = SelfTest.maid(ow, o, "Hibiki", master);
            SPAWNED.add(hibiki);
            hibiki.setYRot(-90);
            hibiki.setYHeadRot(-90);
            hibiki.setYBodyRot(-90);
            Tracks.TEST_FROM_SIGHT.put(hibiki.getUUID(), true); // threats from her senses (the run's default is the old scan)
            Hearing.refresh(ow);
            Hearing.clear(hibiki);
            Tracks.clear(hibiki);
            Events.clear(hibiki);
            Vec3 east = Vec3.atCenterOf(o.offset(8, 1, 0));

            // --- note blocks: in the open, behind stone, behind wool ----------------------------------------------------
            Hearing.Heard open = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 3f);
            wall(ow, o, 4, Blocks.STONE.defaultBlockState());
            Hearing.Heard stone = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 3f);
            wall(ow, o, 4, Blocks.WHITE_WOOL.defaultBlockState());
            Hearing.Heard wool = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 3f);
            check("hearing (0.22.0): a note block 8 blocks east: in the open heard clearly (\"a note block ... to the east\"), behind stone fainter, "
                            + "behind wool barely (\"a faint note\")",
                    open != null && stone != null && wool != null && open.clear() && "a note block".equals(open.what()) && open.where().endsWith("to the east")
                            && stone.heard() && stone.blocked() && stone.loud() < open.loud() && wool.heard() && !wool.clear() && wool.loud() < stone.loud()
                            && "a faint note".equals(wool.what()),
                    d(open) + " | " + d(stone) + " | " + d(wool));

            // --- in rain, asleep -------------------------------------------------------------------------------------
            Hearing.Heard dry = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 1f);
            Hearing.testMask = 2.0;
            Hearing.Heard wet = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 1f);
            Hearing.testMask = 1.0;
            float rain0 = ow.getRainLevel(1);
            ow.setWeatherParameters(0, 6000, true, false);
            ow.setRainLevel(1);
            Weather.Here rainy = Weather.perceiveWith("vanilla", ow, BlockPos.containing(hibiki.getEyePosition()));
            ow.setWeatherParameters(6000, 0, false, false);
            ow.setRainLevel(rain0);
            Weather.forget();
            check("hearing: rain raises her threshold (2×): a quiet note behind wool, heard when dry, isn't in rain",
                    dry != null && dry.heard() && (wet == null || !wet.heard()) && Hearing.mask(rainy) == 2.0,
                    d(dry) + " | " + d(wet) + " | the game's rain: " + Weather.describe(rainy) + " → " + Hearing.mask(rainy));
            for (BlockPos p : List.copyOf(BUILT)) if (p.getY() >= 199 && p.getX() == o.getX() + 4) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            Vec3 east12 = Vec3.atCenterOf(o.offset(12, 1, 0));
            Hearing.Heard awake = hear(server, hibiki, east12, SoundEvents.NOTE_BLOCK_HARP, 1f);
            hibiki.startSleeping(o);
            Hearing.clear(hibiki);
            Hearing.Heard asleepQuiet = hear(server, hibiki, east12, SoundEvents.NOTE_BLOCK_HARP, 1f);
            Hearing.Heard asleepLoud = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 3f);
            boolean still = hibiki.isSleeping();
            hibiki.stopSleeping();
            hibiki.moveTo(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
            Hearing.clear(hibiki);
            check("hearing: asleep she hears only loud sounds (a quiet note 12 blocks off no, a loud one 8 off yes) and stays asleep; "
                            + "(0.23.1) what reaches her she hears clearly",
                    awake != null && awake.heard() && asleepQuiet == null && asleepLoud != null && asleepLoud.heard() && asleepLoud.clear() && still,
                    d(awake) + " | " + d(asleepQuiet) + " | " + d(asleepLoud) + " | still asleep " + still);

            // --- where, in her words -----------------------------------------------------------------------------------
            Hearing.Heard north = hear(server, hibiki, Vec3.atCenterOf(o.offset(0, 1, -10)), SoundEvents.NOTE_BLOCK_HARP, 3f);
            Hearing.Heard sw = hear(server, hibiki, Vec3.atCenterOf(o.offset(-21, 1, 21)), SoundEvents.NOTE_BLOCK_HARP, 3f);
            Hearing.Heard above = hear(server, hibiki, Vec3.atCenterOf(o.offset(0, 11, 3)), SoundEvents.NOTE_BLOCK_HARP, 3f);
            wall(ow, o, 4, Blocks.STONE.defaultBlockState());
            wall(ow, o, 6, Blocks.STONE.defaultBlockState());
            Hearing.Heard muffled = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 3f);
            check("hearing: where in her words: \"nearby to the north\", \"far to the south-west\", \"nearby to the south, above\"; through two walls "
                            + "\"from somewhere to the east\"",
                    north != null && "nearby to the north".equals(north.where()) && sw != null && "far to the south-west".equals(sw.where())
                            && above != null && "nearby to the south, above".equals(above.where()) && muffled != null && "from somewhere to the east".equals(muffled.where()),
                    d(north) + " | " + d(sw) + " | " + d(above) + " | " + d(muffled));
            for (BlockPos p : List.copyOf(BUILT)) if (p.getY() >= 199 && (p.getX() == o.getX() + 4 || p.getX() == o.getX() + 6)) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            Hearing.errorScale = 1;
            List<String> guesses = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                Hearing.Heard g = hear(server, hibiki, Vec3.atCenterOf(o.offset(0, 1, -10)), SoundEvents.NOTE_BLOCK_HARP, 3f);
                guesses.add(g == null ? "unheard" : g.where());
            }
            Hearing.errorScale = 0;
            check("hearing: with the error she makes in play, a clear sound 10 blocks north is still \"nearby to the north\" every time (20 tries)",
                    guesses.stream().allMatch("nearby to the north"::equals), guesses);

            // --- a Husk heard behind her, then seen -------------------------------------------------------------------
            Hearing.clear(hibiki);
            Husk husk = mob(ow, EntityType.HUSK, o.offset(-6, 0, 0));
            hear(server, hibiki, husk.position(), SoundEvents.HUSK_AMBIENT, 1f);
            long now = ow.getGameTime();
            Tracks.Track heardT = Tracks.of(hibiki).get(husk.getUUID());
            boolean byEar = heardT != null && heardT.byEar() && heardT.hostile && "a Husk".equals(heardT.what) && heardT.sightings == 0;
            String heardWords = heardT == null ? "none" : Tracks.words(hibiki, heardT, now, false) + " / " + heardT.heardWords;
            Sight.glance(hibiki, 90, 0, true, null); // she turns west
            Tracks.Track seenT = Tracks.of(hibiki).get(husk.getUUID());
            check("hearing: a Husk behind her heard (\"a Husk groaning\", a known hostile, by ear), then seen: one track, settled by sight",
                    byEar && seenT == heardT && seenT.sightings > 0 && seenT.heard > 0 && !seenT.byEar() && heardT.heardWords.equals("a Husk groaning"),
                    heardWords + " | then " + (seenT == null ? "none" : Tracks.words(hibiki, seenT, now, false)));
            hibiki.setYRot(-90);
            hibiki.setYHeadRot(-90);
            husk.discard();

            // --- a heard threat's report and its cooldown --------------------------------------------------------------
            Tracks.clear(hibiki);
            Hearing.clear(hibiki);
            wall(ow, o, -3, Blocks.STONE.defaultBlockState());
            Husk behind = mob(ow, EntityType.HUSK, o.offset(-6, 0, 0));
            hear(server, hibiki, behind.position(), SoundEvents.HUSK_AMBIENT, 1f);
            MaidBrainConfig.THREAT_MODS.set(List.of("minecraft"));
            ReportTriggers.resetCooldowns();
            var store = ReportStore.get(server);
            int r0 = store.of(master, hibiki.getUUID()).size();
            ReportTriggers.scanThreats(server);
            var rs = store.of(master, hibiki.getUUID());
            int r1 = rs.size();
            String first = r1 > r0 ? rs.getLast().text().getString() : "";
            String key = r1 > r0 && rs.getLast().text().getContents() instanceof TranslatableContents t ? t.getKey() : "";
            hear(server, hibiki, behind.position(), SoundEvents.HUSK_AMBIENT, 1f);
            ReportTriggers.scanThreats(server);
            int r2 = store.of(master, hibiki.getUUID()).size();
            String ctx = local.maidbrain.context.MaidContext.threatsSeen(hibiki, List.of("minecraft"));
            check("hearing: a Husk heard behind a wall is reported (\"Heard a Husk (about 6 blocks west, behind a wall).\"), once per threat cooldown; "
                            + "her context has it by ear",
                    r1 == r0 + 1 && key.equals("maidbrain.report.threat_heard_one") && first.contains("a Husk") && first.contains("west") && first.contains("behind a wall")
                            && r2 == r1 && ctx.startsWith("a Husk, heard") && ctx.contains("behind a wall"),
                    first + " | " + key + " | " + r0 + "→" + r1 + "→" + r2 + " | " + ctx);
            MaidBrainConfig.THREAT_MODS.set(mods0);
            behind.discard();

            // --- getting to safety, outmatched by Husks heard behind a wall -----------------------------------------------
            Tracks.clear(hibiki);
            Hearing.clear(hibiki);
            List<Husk> pack = new ArrayList<>();
            for (int i = 0; i < 4; i++) pack.add(mob(ow, EntityType.HUSK, o.offset(-6, 0, i - 1)));
            hibiki.setHealth(hibiki.getMaxHealth() * 0.5f);
            Safety.Danger before = Safety.danger(hibiki);
            for (Husk h : pack) {
                Hearing.clearRays();
                play(ow, h.position(), SoundEvents.HUSK_AMBIENT, 1f);
            }
            Hearing.flush(server);
            Safety.Danger after = Safety.danger(hibiki);
            check("hearing: getting to safety: four Husks behind a wall she hasn't seen or heard: no danger; heard: outmatched",
                    before == null && after != null && after.outmatched() && after.threats().size() == 4,
                    before + " | " + (after == null ? "none" : after.outmatched() + " " + after.threats().size()));
            hibiki.setHealth(hibiki.getMaxHealth());
            for (Husk h : pack) h.discard();
            for (BlockPos p : List.copyOf(BUILT)) if (p.getY() >= 199 && p.getX() == o.getX() - 3) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);

            // --- 0.22.1: escalation breaks through what she's used to ---------------------------------------------------------
            Tracks.clear(hibiki);
            Hearing.clear(hibiki);
            Events.clear(hibiki);
            MaidBrainConfig.THREAT_MODS.set(List.of("minecraft"));
            wall(ow, o, -3, Blocks.STONE.defaultBlockState());
            Husk outside = mob(ow, EntityType.HUSK, o.offset(-6, 0, 0));
            List<Boolean> groans = new ArrayList<>();
            for (int i = 0; i < 21; i++) {
                Hearing.Heard h = hear(server, hibiki, outside.position(), SoundEvents.HUSK_AMBIENT, 1f);
                groans.add(h != null && h.used());
            }
            ReportTriggers.resetCooldowns();
            int e0 = store.of(master, hibiki.getUUID()).size();
            ReportTriggers.scanThreats(server);
            int e1 = store.of(master, hibiki.getUUID()).size();
            check("hearing (0.22.1): a Husk groaning behind a wall, 21 times: she's used to it from the 21st (a threat: 20), and isn't reported then",
                    groans.indexOf(true) == 20 && e1 == e0, groans.indexOf(true) + " | reports " + e0 + "→" + e1);
            Hearing.clearRays();
            ow.levelEvent(1019, o.offset(-5, 0, 0), 0); // the Husk at the door: banging on it
            Hearing.flush(server);
            Hearing.Heard bang = Hearing.recent(hibiki).getLast();
            Hearing.Heard groanAfter = hear(server, hibiki, outside.position(), SoundEvents.HUSK_AMBIENT, 1f);
            check("hearing (0.22.1): the Husk banging on the door breaks through (\"heard a Husk banging on a door close by to the west\", "
                            + "in her journal), and starts the count over: its next groan is news again",
                    "a Husk banging on a door".equals(bang.what()) && !bang.used() && groanAfter != null && !groanAfter.used()
                            && events(hibiki).contains("heard a Husk banging on a door close by to the west")
                            && local.maidbrain.journal.Journal.entries(server, hibiki.getUUID()).stream().anyMatch(e -> e.text().startsWith("Heard a Husk banging on a door")),
                    d(bang) + " | " + d(groanAfter) + " | " + events(hibiki));
            SelfTest.advance(ow, 20); // a new second: her 40 new muffling lines a second again
            for (int i = 0; i < 21; i++) hear(server, hibiki, outside.position(), SoundEvents.HUSK_AMBIENT, 1f); // used to it again
            SelfTest.advance(ow, 20);
            Husk inside = mob(ow, EntityType.HUSK, o.offset(-1, 0, 2));
            Hearing.Heard near = hear(server, hibiki, inside.position(), SoundEvents.HUSK_AMBIENT, 1f);
            ReportTriggers.resetCooldowns();
            int before0 = store.of(master, hibiki.getUUID()).size();
            ReportTriggers.scanThreats(server);
            var nrs = store.of(master, hibiki.getUUID());
            String inReport = nrs.size() > before0 ? nrs.getLast().text().getString() : "";
            check("hearing (0.22.1): used to Husks groaning outside, one groaning inside (2 blocks off, nothing between) is new: reported",
                    near != null && !near.used() && inReport.startsWith("Heard a Husk") && !inReport.contains("behind a wall"),
                    d(near) + " | " + inReport);
            inside.discard();
            outside.discard();
            SelfTest.advance(ow, 20);
            Skeleton shooter = mob(ow, EntityType.SKELETON, o.offset(-40, 0, 0));
            Hearing.guns = e -> e == shooter ? "Rifle" : null;
            List<Boolean> shots = new ArrayList<>();
            for (int i = 0; i < 21; i++) {
                Hearing.clearRays();
                ow.gameEvent(shooter, GameEvent.PROJECTILE_SHOOT, shooter.position());
                Hearing.flush(server);
                shots.add(Hearing.recent(hibiki).getLast().used());
            }
            for (BlockPos p : List.copyOf(BUILT)) if (p.getY() >= 199 && p.getX() == o.getX() - 3) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            Hearing.clearRays();
            ow.gameEvent(shooter, GameEvent.PROJECTILE_SHOOT, shooter.position());
            Hearing.flush(server);
            Hearing.Heard opened = Hearing.recent(hibiki).getLast();
            check("hearing (0.22.1): gunfire far off through a wall, used to from the 21st shot; the wall gone (twice as loud), the next shot is new",
                    shots.indexOf(true) == 20 && !opened.used(), shots.indexOf(true) + " | " + d(opened));
            Hearing.guns = guns;
            shooter.discard();
            MaidBrainConfig.THREAT_MODS.set(mods0);
            Events.clear(hibiki);

            // --- an explosion and shots in her recent events --------------------------------------------------------------
            Events.clear(hibiki);
            Hearing.clear(hibiki);
            Hearing.clearRays();
            ow.gameEvent(null, GameEvent.EXPLODE, Vec3.atCenterOf(o.offset(30, 1, 0)));
            Hearing.flush(server);
            Skeleton gunner = mob(ow, EntityType.SKELETON, o.offset(0, 0, -12));
            Skeleton archer = mob(ow, EntityType.SKELETON, o.offset(0, 0, 12));
            Hearing.guns = e -> e == gunner ? "Revolver" : null;
            for (int i = 0; i < 3; i++) {
                Hearing.clearRays();
                ow.gameEvent(gunner, GameEvent.PROJECTILE_SHOOT, gunner.position());
                Hearing.flush(server);
            }
            ow.gameEvent(archer, GameEvent.PROJECTILE_SHOOT, archer.position()); // a bow: its own sound says it
            Hearing.flush(server);
            List<String> ev = events(hibiki);
            boolean journaled = local.maidbrain.journal.Journal.entries(server, hibiki.getUUID()).stream().anyMatch(e -> e.text().startsWith("Heard an explosion far to the east"));
            check("hearing: in her recent events: \"heard an explosion far to the east\" (in her journal too), three shots as one "
                            + "\"heard 3 gunshots nearby to the north (a Revolver, by the sound)\"; nothing for an arrow",
                    ev.equals(List.of("heard an explosion far to the east", "heard 3 gunshots nearby to the north (a Revolver, by the sound)")) && journaled,
                    ev + " journal " + journaled);
            Hearing.guns = guns;
            gunner.discard();
            archer.discard();

            // --- a door she keeps hearing ------------------------------------------------------------------------------
            Events.clear(hibiki);
            Hearing.clear(hibiki);
            Vec3 door = Vec3.atCenterOf(o.offset(5, 1, 5));
            List<Boolean> used = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                Hearing.Heard h = hear(server, hibiki, door, SoundEvents.WOODEN_DOOR_OPEN, 1f);
                used.add(h != null && h.used());
            }
            Hearing.Heard elsewhere = hear(server, hibiki, Vec3.atCenterOf(o.offset(-5, 1, -14)), SoundEvents.WOODEN_DOOR_OPEN, 1f);
            List<String> doors = events(hibiki);
            check("hearing: a door opening at the same spot: six times an event (\"heard a door opening close by to the south-east (6 times)\"), "
                            + "then she's used to it; a door elsewhere is still news",
                    used.equals(List.of(false, false, false, false, false, false, true, true)) && elsewhere != null && !elsewhere.used()
                            && doors.size() == 2 && doors.getFirst().equals("heard a door opening close by to the south-east (6 times)"),
                    used + " | " + d(elsewhere) + " | " + doors);

            // --- her own door, someone else's -----------------------------------------------------------------------------
            EntityMaid akatsuki = SelfTest.maid(ow, o.offset(1, 0, 1), "Akatsuki", master);
            SPAWNED.add(akatsuki);
            Hearing.refresh(ow);
            Hearing.clear(hibiki);
            Hearing.clear(akatsuki);
            Hearing.clearRays();
            BlockPos doorAt = o.offset(3, 1, -3);
            ow.gameEvent(hibiki, GameEvent.BLOCK_OPEN, doorAt);
            ow.playSound(null, doorAt, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1f, 1f);
            Hearing.flush(server);
            check("hearing: a door she opened herself isn't heard as news by her; Akatsuki beside her hears it",
                    Hearing.recent(hibiki).isEmpty() && Hearing.recent(akatsuki).size() == 1,
                    Hearing.recent(hibiki).stream().map(HearingSelfTest::d).toList() + " | " + Hearing.recent(akatsuki).stream().map(HearingSelfTest::d).toList());
            // 0.24.3: a chest she opened herself (as her container steps do: the sound with no player, the game event hers) was
            // news to her ("the chests near you were just opening", the user's test); now it's her own doing, like a door
            Hearing.clear(hibiki);
            Hearing.clear(akatsuki);
            Hearing.clearRays();
            BlockPos chestAt = o.offset(-3, 1, -3);
            ow.playSound(null, chestAt, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5f, 1f);
            ow.gameEvent(hibiki, GameEvent.CONTAINER_OPEN, chestAt);
            Hearing.flush(server);
            check("hearing (0.24.3): a chest she opened herself isn't news to her; Akatsuki beside her hears it",
                    Hearing.recent(hibiki).isEmpty() && Hearing.recent(akatsuki).size() == 1,
                    Hearing.recent(hibiki).stream().map(HearingSelfTest::d).toList() + " | " + Hearing.recent(akatsuki).stream().map(HearingSelfTest::d).toList());
            // 0.24.4: a door she opened as her master or with a keycard sends no game event of hers (a keycard door opens
            // itself half a second after the swipe): Skadi heard the bunker's as "a door opening right by her (2 times)"
            Hearing.clear(hibiki);
            Hearing.clear(akatsuki);
            Hearing.clearRays();
            BlockPos cardDoor = o.offset(3, 1, 3);
            local.maidbrain.doors.Doors.touched(hibiki, cardDoor, ow.getGameTime());
            ow.playSound(null, cardDoor, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1f, 1f);
            Hearing.flush(server);
            check("hearing (0.24.4): a door she swiped her card at, opening by itself, isn't news to her; Akatsuki beside her hears it",
                    Hearing.recent(hibiki).isEmpty() && Hearing.recent(akatsuki).size() == 1,
                    Hearing.recent(hibiki).stream().map(HearingSelfTest::d).toList() + " | " + Hearing.recent(akatsuki).stream().map(HearingSelfTest::d).toList());
            // 0.24.6: her own harvest. TLM's Farm cuts a ripe crop by playing its breaking with no one named, setting it back to
            // age 0, then BLOCK_CHANGE with her as the cause: in play she heard "wheat crops breaking right by her (7 times)"
            // (Planner, the user's recording), and still remembered a crop she'd cut as ripe (the half-hour Harvest)
            Hearing.clear(hibiki);
            Hearing.clear(akatsuki);
            Hearing.clearRays();
            BlockPos cropAt = o.offset(-4, 1, 4);
            BlockState groundWas = ow.getBlockState(cropAt.below());
            ow.setBlock(cropAt.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS);
            BlockState ripe = ((net.minecraft.world.level.block.CropBlock) Blocks.WHEAT).getStateForAge(7);
            ow.setBlock(cropAt, ripe, Block.UPDATE_CLIENTS);
            String dimKey = local.maidbrain.senses.BlockMemory.dim(ow);
            local.maidbrain.senses.BlockMemory.seen(hibiki, dimKey, cropAt, ripe, local.maidbrain.senses.BlockKinds.of(Blocks.WHEAT), ow.getGameTime());
            int[] ripeBefore = local.maidbrain.senses.BlockMemory.get(hibiki, dimKey, cropAt).ripeness();
            new com.github.tartaricacid.touhoulittlemaid.entity.task.TaskNormalFarm().harvest(hibiki, cropAt, ripe);
            Hearing.flush(server);
            var mem = local.maidbrain.senses.BlockMemory.get(hibiki, dimKey, cropAt);
            int[] ripeAfter = mem == null ? null : mem.ripeness();
            check("hearing (0.24.6): a crop she cut herself (TLM's Farm: the breaking, then BLOCK_CHANGE naming her) isn't news to her; Akatsuki beside her hears it",
                    ow.getBlockState(cropAt).is(Blocks.WHEAT) && Hearing.recent(hibiki).isEmpty() && Hearing.recent(akatsuki).size() == 1
                            && "wheat crops breaking".equals(Hearing.recent(akatsuki).getFirst().what()),
                    ow.getBlockState(cropAt) + " | " + Hearing.recent(hibiki).stream().map(HearingSelfTest::d).toList() + " | "
                            + Hearing.recent(akatsuki).stream().map(HearingSelfTest::d).toList());
            check("hearing (0.24.6): ... and she remembers it as she left it, cut (ripe 1 of 1 before, 0 of 1 after)",
                    ripeBefore[0] == 1 && ripeBefore[1] == 1 && ripeAfter != null && ripeAfter[0] == 0 && ripeAfter[1] == 1,
                    java.util.Arrays.toString(ripeBefore) + " -> " + (ripeAfter == null ? "forgotten" : java.util.Arrays.toString(ripeAfter)));
            ow.setBlock(cropAt, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            ow.setBlock(cropAt.below(), groundWas, Block.UPDATE_CLIENTS);
            local.maidbrain.senses.BlockMemory.gone(hibiki, dimKey, cropAt);
            akatsuki.discard();
            Hearing.refresh(ow);

            // --- a block broken: the level event and the game event count once ------------------------------------------------
            Events.clear(hibiki);
            Hearing.clear(hibiki);
            Hearing.clearRays();
            BlockPos rock = o.offset(0, 1, -6);
            ow.setBlock(rock, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            ow.destroyBlock(rock, false);
            Hearing.flush(server);
            check("hearing: a block broken 6 blocks north: once, \"stone breaking close by to the north\", into her recent events",
                    Hearing.recent(hibiki).size() == 1 && "stone breaking".equals(Hearing.recent(hibiki).getFirst().what())
                            && events(hibiki).equals(List.of("heard stone breaking close by to the north")),
                    Hearing.recent(hibiki).stream().map(HearingSelfTest::d).toList() + " | " + events(hibiki));

            // --- the data map: a creeper's fuse ----------------------------------------------------------------------------------
            Events.clear(hibiki);
            Hearing.Heard fuse = hear(server, hibiki, Vec3.atCenterOf(o.offset(-4, 1, 4)), SoundEvents.CREEPER_PRIMED, 1f);
            check("hearing: the data map names a creeper's fuse (\"a Creeper hissing\", alarming): an event",
                    fuse != null && "a Creeper hissing".equals(fuse.what()) && events(hibiki).equals(List.of("heard a Creeper hissing close by to the south-west")),
                    d(fuse) + " | " + events(hibiki));

            // --- a death heard, not seen --------------------------------------------------------------------------------------
            Events.clear(hibiki);
            Hearing.clear(hibiki);
            Hearing.clearRays();
            wall(ow, o, -3, Blocks.STONE.defaultBlockState());
            WanderingTrader trader = mob(ow, EntityType.WANDERING_TRADER, o.offset(-6, 0, 1));
            trader.setSilent(false);
            trader.hurt(ow.damageSources().generic(), 1000);
            Hearing.flush(server);
            List<String> deaths = Events.snapshot(hibiki).stream().map(e -> e.text).toList();
            Hearing.clearRays();
            Hearing.Heard again = Hearing.perceive(hibiki, trader.position(), 1f, 16);
            check("hearing: a Wandering Trader killed behind a wall: \"heard a Wandering Trader die close by to the west\"",
                    deaths.contains("heard a Wandering Trader die close by to the west"), deaths + " | " + d(again) + " from " + trader.position()
                            + " to " + hibiki.getEyePosition());
            for (BlockPos p : List.copyOf(BUILT)) if (p.getY() >= 199 && p.getX() == o.getX() - 3) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);

            // --- the visualiser ----------------------------------------------------------------------------------------------------
            UUID watcher = UUID.randomUUID();
            SightShow.watch(hibiki, watcher, true);
            SightShow.lastHeard = null;
            Hearing.clearRays();
            play(ow, east, SoundEvents.NOTE_BLOCK_HARP, 3f);
            play(ow, Vec3.atCenterOf(o.offset(0, 1, 14)), SoundEvents.NOTE_BLOCK_HARP, 0.2f);
            Hearing.flush(server);
            var view = SightShow.lastHeard;
            SightShow.watch(hibiki, watcher, false);
            check("hearing: /maidbrain sight show draws what she heard: the note block heard clearly, a quiet one under her threshold",
                    view != null && view.flags().length == 2 && (view.flags()[0] & Hearing.HEARD) != 0 && (view.flags()[0] & Hearing.CLEAR_F) != 0
                            && (view.flags()[1] & Hearing.HEARD) == 0,
                    view == null ? "none" : view.flags().length + " sounds, flags " + java.util.Arrays.toString(view.flags()));

            // --- the game log's request line (0.22.0, the user's ask): what it asked and what her senses told her --------------------
            var msgs = List.of(com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage.systemChat(hibiki, "a long system prompt"),
                    com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage.userChat(hibiki, "Say something about the weather."));
            String selfTalk = local.maidbrain.mind.MindTrace.diagnostics(hibiki, "self-talk", msgs);
            String chat = local.maidbrain.mind.MindTrace.diagnostics(hibiki, "chat", msgs);
            check("mind (0.22.0): a request's log line says what it asked (not for her master's own message, which has its line) and what her "
                            + "senses told her: where she is, threats, hazards, what she noticed lately, her latest report",
                    selfTalk.startsWith("asked (user): Say something about the weather. | knew: ") && !chat.contains("asked") && chat.startsWith("knew: ")
                            && chat.contains("Threats near her: ") && chat.contains("What she noticed lately: just now she heard ") && chat.contains("Her latest report: ")
                            && !chat.contains("a long system prompt"),
                    selfTalk);

            // --- the switch --------------------------------------------------------------------------------------------------------
            Hearing.testEnabled = false;
            Hearing.Heard off = hear(server, hibiki, east, SoundEvents.NOTE_BLOCK_HARP, 3f);
            Hearing.testEnabled = true;
            check("hearing: senses.hearing off: nothing heard", off == null, d(off));

            // --- 0.22.2: the dead leave her creature memory --------------------------------------------------------------------------
            Tracks.clear(hibiki);
            Hearing.clear(hibiki);
            Hearing.clearRays();
            wall(ow, o, -3, Blocks.STONE.defaultBlockState());
            Husk crier = mob(ow, EntityType.HUSK, o.offset(-7, 0, -1));
            hear(server, hibiki, crier.position(), SoundEvents.HUSK_AMBIENT, 1f);
            boolean knewIt = Tracks.of(hibiki).get(crier.getUUID()) != null && Tracks.of(hibiki).get(crier.getUUID()).byEar();
            crier.setSilent(false);
            Hearing.clearRays();
            crier.hurt(ow.damageSources().generic(), 1000);
            Hearing.flush(server);
            Tracks.forgetDied();
            boolean forgotCried = Tracks.of(hibiki).get(crier.getUUID()) == null;
            // 0.23.1: a body still making sounds after it died (its steps as it falls; MCA's villagers scream as they die)
            Husk body = mob(ow, EntityType.HUSK, o.offset(-8, 0, 0));
            Hearing.clearRays();
            hear(server, hibiki, body.position(), SoundEvents.HUSK_AMBIENT, 1f);
            boolean knewBody = Tracks.of(hibiki).get(body.getUUID()) != null;
            body.hurt(ow.damageSources().generic(), 1000); // silent: no cry; unseen: she doesn't know yet
            Tracks.forgetDied();
            boolean stillThought = Tracks.of(hibiki).get(body.getUUID()) != null;
            Hearing.clearRays();
            hear(server, hibiki, body.position(), SoundEvents.HUSK_STEP, 1f);
            Tracks.forgetDied();
            boolean bodyForgotten = Tracks.of(hibiki).get(body.getUUID()) == null;
            check("hearing (0.23.1): a body still making sounds after it died (a falling body's steps; MCA's villagers scream as they die) "
                            + "leaves her memory instead of coming back as a creature heard there",
                    knewBody && stillThought && bodyForgotten, knewBody + " " + stillThought + " " + bodyForgotten);
            for (BlockPos p : List.copyOf(BUILT)) if (p.getY() >= 199 && p.getX() == o.getX() - 3) ow.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            Husk seenOne = mob(ow, EntityType.HUSK, o.offset(5, 0, 0));
            Sight.glance(hibiki, -90, 0, true, null);
            boolean sawIt = Tracks.of(hibiki).get(seenOne.getUUID()) != null;
            seenOne.hurt(ow.damageSources().generic(), 1000); // silent: no cry; she sees it die
            boolean keptTillTickEnd = Tracks.of(hibiki).get(seenOne.getUUID()) != null; // her recent events ask in the death's handling
            Tracks.forgetDied();
            boolean forgotSeen = keptTillTickEnd && Tracks.of(hibiki).get(seenOne.getUUID()) == null;
            String ctxDead = local.maidbrain.context.MaidContext.threatsSeen(hibiki, List.of("minecraft"));
            check("hearing (0.22.2): a Husk heard behind a wall, then its death cry: she forgets it (not a threat heard still there); "
                            + "one she sees die: forgotten too",
                    knewIt && forgotCried && sawIt && forgotSeen && !ctxDead.contains("Husk"),
                    knewIt + " " + forgotCried + " | " + sawIt + " " + forgotSeen + " | " + ctxDead + " | dead " + crier.isDeadOrDying()
                            + ", heard " + Hearing.recentWords(hibiki, 3));

            // --- 0.22.2: a spot already marked, under another name ---------------------------------------------------------
            String spotAt = (o.getX() + 3) + ", " + (o.getY()) + ", " + (o.getZ() - 4);
            String markFirst = local.maidbrain.world.WorldTools.mark(hibiki, "hearing test patch", spotAt, "", true, "days", 3);
            String markAgain = local.maidbrain.world.WorldTools.mark(hibiki, "hearing test patch again", spotAt, local.maidbrain.world.WorldTools.FROM_DIARY, true, "days", 3);
            String markLike = local.maidbrain.world.WorldTools.mark(hibiki, "the hearing test patch near the wall", spotAt, "", true, "days", 3);
            String markOther = local.maidbrain.world.WorldTools.mark(hibiki, "hearing test creeper hole", spotAt, "", true, "days", 3);
            for (String gone : List.of("hearing test patch", "hearing test patch again", "the hearing test patch near the wall", "hearing test creeper hole"))
                local.maidbrain.world.WorldTools.forget(hibiki, gone);
            check("places (0.22.2): her diary's place at a spot a place already marks: only said to be marked; her own by a name like it "
                            + "too; a different name there stays her choice",
                    markFirst.startsWith("Marked") && markAgain.startsWith("Already marked: \"hearing test patch\"")
                            && markLike.startsWith("Already marked: \"hearing test patch\"") && markOther.startsWith("Marked"),
                    markFirst + " | " + markAgain + " | " + markLike + " | " + markOther);

            // --- 0.22.2: gunfire in her journal at most once per direction in 10 minutes ------------------------------------------
            Events.clear(hibiki);
            Hearing.clear(hibiki);
            Skeleton plinker = mob(ow, EntityType.SKELETON, o.offset(0, 0, -20));
            Hearing.guns = e -> e == plinker ? "Revolver" : null;
            java.util.function.IntSupplier shotsJournaled = () -> (int) local.maidbrain.journal.Journal.entries(server, hibiki.getUUID()).stream()
                    .filter(e -> e.text().startsWith("Heard a gunshot nearby to the north")).count();
            int j0 = shotsJournaled.getAsInt();
            List<Integer> js = new ArrayList<>();
            for (int step : new int[]{0, 400, 400, 12000}) {
                SelfTest.advance(ow, step);
                Hearing.clearRays();
                ow.gameEvent(plinker, GameEvent.PROJECTILE_SHOOT, plinker.position());
                Hearing.flush(server);
                js.add(shotsJournaled.getAsInt() - j0);
            }
            Hearing.guns = guns;
            plinker.discard();
            check("hearing (0.22.2, the user's choice): single shots minutes apart: in her journal once per direction in 10 minutes (each an event still)",
                    js.equals(List.of(1, 1, 1, 2)) && events(hibiki).size() >= 1, js + " | " + events(hibiki));

            // --- 0.23.2: a gun's own fire sound (a mob's or a maid's Scorched Guns shot sends no shot event) -------------------------
            Events.clear(hibiki);
            Hearing.clear(hibiki);
            Skeleton fireGunner = mob(ow, EntityType.SKELETON, o.offset(0, 0, 10)); // south, behind her (she faces east): unseen; within a silenced shot's 16
            Hearing.guns = e -> e == fireGunner ? "Minksy" : null;
            Holder<SoundEvent> fireSnd = Holder.direct(SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.parse("scguns:item.minksy.fire")));
            Holder<SoundEvent> quietSnd = Holder.direct(SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.parse("scguns:item.pistol.silenced_fire")));
            Hearing.clearRays();
            ow.playSeededSound(null, fireGunner.getX(), fireGunner.getY(), fireGunner.getZ(), fireSnd, SoundSource.HOSTILE, 4f, 1f, 0L);
            Hearing.flush(server);
            List<Hearing.Heard> fireR1 = List.copyOf(Hearing.recent(hibiki));
            List<String> fireEv = events(hibiki);
            Hearing.clear(hibiki);
            Hearing.clearRays();
            ow.playSeededSound(null, fireGunner.getX(), fireGunner.getY(), fireGunner.getZ(), quietSnd, SoundSource.HOSTILE, 1f, 1f, 0L);
            Hearing.flush(server);
            List<Hearing.Heard> fireR2 = List.copyOf(Hearing.recent(hibiki));
            Hearing.clear(hibiki);
            Hearing.clearRays();
            ow.gameEvent(fireGunner, GameEvent.PROJECTILE_SHOOT, fireGunner.position()); // a player's gun sends both: one shot
            ow.playSeededSound(null, fireGunner.getX(), fireGunner.getY(), fireGunner.getZ(), fireSnd, SoundSource.HOSTILE, 4f, 1f, 0L);
            Hearing.flush(server);
            List<Hearing.Heard> fireR3 = List.copyOf(Hearing.recent(hibiki));
            Hearing.guns = guns;
            fireGunner.discard();
            boolean fireKinds = local.maidbrain.senses.Audible.classify(net.minecraft.resources.ResourceLocation.parse("scguns:item.heavy_rifle_2.fire"), null) == local.maidbrain.senses.Audible.Kind.GUNSHOT
                    && local.maidbrain.senses.Audible.classify(net.minecraft.resources.ResourceLocation.parse("scguns:item.laser.fire_2"), null) == local.maidbrain.senses.Audible.Kind.GUNSHOT
                    && local.maidbrain.senses.Audible.classify(net.minecraft.resources.ResourceLocation.parse("scguns:item.pistol.enchanted_fire"), null) == local.maidbrain.senses.Audible.Kind.GUNSHOT
                    && local.maidbrain.senses.Audible.classify(net.minecraft.resources.ResourceLocation.parse("scguns:item.gauss.pre_fire"), null) != local.maidbrain.senses.Audible.Kind.GUNSHOT
                    && local.maidbrain.senses.Audible.classify(net.minecraft.resources.ResourceLocation.parse("scguns:item.jetpack.fire"), null) != local.maidbrain.senses.Audible.Kind.GUNSHOT
                    && local.maidbrain.senses.Audible.classify(net.minecraft.resources.ResourceLocation.parse("minecraft:block.fire.ambient"), null) != local.maidbrain.senses.Audible.Kind.GUNSHOT;
            check("hearing (0.23.2): a mob's Scorched Guns shot (its fire sound only, no shot event) is a gunshot with the gun named and an event, "
                            + "not the shooter making a noise; silenced: a muffled shot; a shot event and its sound together: one shot; charge-ups and "
                            + "jetpacks aren't shots",
                    fireR1.size() == 1 && fireR1.getFirst().kind() == local.maidbrain.senses.Audible.Kind.GUNSHOT && fireR1.getFirst().what().equals("a gunshot")
                            && fireEv.size() == 1 && fireEv.getFirst().contains("gunshot") && fireEv.getFirst().contains("Minksy")
                            && fireR2.size() == 1 && fireR2.getFirst().what().equals("a muffled shot")
                            && fireR3.size() == 1 && fireR3.getFirst().kind() == local.maidbrain.senses.Audible.Kind.GUNSHOT && fireKinds,
                    fireR1 + " | " + fireEv + " | " + fireR2 + " | " + fireR3 + " | fireKinds " + fireKinds);

            // --- 0.23.5: a horn is a horn (it was "a bell ringing", the alarm kind's only words) ------------------------------------
            Events.clear(hibiki);
            Hearing.clear(hibiki);
            Hearing.clearRays();
            ow.playSeededSound(null, o.getX() + 0.5, o.getY() + 1, o.getZ() + 8.5, SoundEvents.GOAT_HORN_SOUND_VARIANTS.getFirst(), SoundSource.RECORDS, 16f, 1f, 0L);
            Hearing.flush(server);
            List<Hearing.Heard> hornR = List.copyOf(Hearing.recent(hibiki));
            Hearing.clear(hibiki);
            Hearing.clearRays();
            ow.playSeededSound(null, o.getX() + 0.5, o.getY() + 1, o.getZ() + 8.5, net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BELL_BLOCK), SoundSource.BLOCKS, 2f, 1f, 0L);
            Hearing.flush(server);
            List<Hearing.Heard> bellR = List.copyOf(Hearing.recent(hibiki));
            Hearing.clear(hibiki);
            Events.clear(hibiki);
            check("hearing (0.23.5): a goat horn heard clearly is \"a horn sounding\" (it was \"a bell ringing\"); a bell is still \"a bell ringing\"",
                    hornR.size() == 1 && hornR.getFirst().kind() == local.maidbrain.senses.Audible.Kind.ALARM && hornR.getFirst().what().equals("a horn sounding")
                            && bellR.size() == 1 && bellR.getFirst().what().equals("a bell ringing"),
                    hornR + " | " + bellR);

            // --- 0.22.2: the log's "asked": its start and its end ----------------------------------------------------------------
            String longAsk = "<context>" + "x".repeat(900) + "</context> Say one short line about what you heard.";
            String diag = local.maidbrain.mind.MindTrace.diagnostics(hibiki, "self-talk",
                    List.of(com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage.userChat(hibiki, longAsk)));
            check("mind (0.22.2): a long ask in the log keeps its start and its end (Self-Talk's instruction comes after its context)",
                    diag.startsWith("asked (user): <context>xx") && diag.contains(" … ") && diag.contains("Say one short line about what you heard. | knew: "),
                    diag.length() > 300 ? diag.substring(0, 120) + " … " + diag.substring(diag.length() - 180) : diag);

            // --- the cost: 50 cows around her in the rain ---------------------------------------------------------------------
            Hearing.testMask = 2.0;
            Hearing.errorScale = 1;
            Hearing.clear(hibiki);
            Tracks.clear(hibiki);
            Hearing.refresh(ow);
            List<Cow> cows = new ArrayList<>();
            var rnd = new java.util.Random(7);
            for (int i = 0; i < 50; i++) {
                double a = rnd.nextDouble() * Math.PI * 2, r = 3 + rnd.nextDouble() * 12;
                cows.add(mob(ow, EntityType.COW, o.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r))));
            }
            for (int second = 0; second < 20; second++) { // warming up (the game's code runs warm in play)
                for (Cow c : cows) play(ow, c.position(), SoundEvents.COW_AMBIENT, 0.4f);
                Hearing.flush(server);
                SelfTest.advance(ow, 20);
            }
            // as in play: a cow moos about every 6 seconds (the game's 80 ticks, then a growing chance each tick)
            Hearing.resetStats();
            List<Double> real = new ArrayList<>();
            for (int second = 0; second < 30; second++) {
                long n0 = Hearing.nanos();
                for (Cow c : cows) if (rnd.nextInt(6) == 0) play(ow, c.position(), SoundEvents.COW_AMBIENT, 0.4f);
                Hearing.flush(server);
                Hearing.countMaidTicks(20);
                SelfTest.advance(ow, 20);
                real.add((Hearing.nanos() - n0) / 1e6);
            }
            String realStats = Hearing.stats();
            long[] realPhases = Hearing.PHASE.clone();
            // and hard: every cow every second
            Hearing.resetStats();
            List<Double> hard = new ArrayList<>();
            for (int second = 0; second < 20; second++) {
                long n0 = Hearing.nanos();
                for (Cow c : cows) play(ow, c.position(), SoundEvents.COW_AMBIENT, 0.4f);
                Hearing.flush(server);
                SelfTest.advance(ow, 20);
                hard.add((Hearing.nanos() - n0) / 1e6);
            }
            long tracked = Tracks.of(hibiki).all().stream().filter(t -> t.heard > 0).count();
            double realMedian = median(real), realMean = real.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double hardMedian = median(hard), hardMean = hard.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            check(String.format(Locale.ROOT, "hearing: the cost with 50 cows around her in the rain, mooing as in play (about 8 sounds a second): "
                            + "%.3f ms per second (median; mean %.3f; target well under 0.24); every cow every second (50 a second): %.3f (mean %.3f)",
                            realMedian, realMean, hardMedian, hardMean),
                    realMedian < 0.24 && tracked >= 25 && realStats.contains("where it went, ms: her ears"), realStats + "; phases µs " + java.util.Arrays.stream(realPhases).map(v -> v / 1000).boxed().toList()
                            + " | hard: " + Hearing.stats() + "; cows heard and tracked " + tracked);
            for (Cow c : cows) c.discard();
        } catch (Throwable t) {
            check("hearing: no exception", false, t);
            SelfTest.LOG.error("[SELFTEST] hearing", t);
        } finally {
            Hearing.testEnabled = wasOn;
            Hearing.errorScale = 1;
            Hearing.testMask = null;
            Hearing.guns = guns;
            MaidBrainConfig.THREAT_MODS.set(mods0);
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
