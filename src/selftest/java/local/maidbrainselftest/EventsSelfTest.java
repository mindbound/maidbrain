package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.journal.Journal;
import local.maidbrain.senses.Events;
import local.maidbrain.senses.Sight;
import local.maidbrain.senses.Tracks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static local.maidbrainselftest.SelfTest.check;

/**
 * 0.21.0: her recent events. A scene north-west of spawn: Koishi looks east; in front of her a Wandering Trader (MCA replaces vanilla villagers) and a Husk,
 * her master's Wolf and a Pig; behind a stone wall another Trader and Husk. Kills, deaths seen and not, her hurts,
 * fire, air, her master hurt in view, her context line and her journal; Kokoro dies and is brought back.
 */
final class EventsSelfTest {
    private EventsSelfTest() {}

    static final List<LivingEntity> SPAWNED = new ArrayList<>();

    static <T extends Mob> T mob(ServerLevel ow, EntityType<T> type, BlockPos at) {
        T m = type.create(ow);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
        m.setNoAi(true);
        m.setSilent(true);
        ow.addFreshEntity(m);
        SPAWNED.add(m);
        return m;
    }

    static void run(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        long dayTime = ow.getDayTime();
        boolean paused = local.maidbrain.senses.BlockSight.glancesPaused;
        local.maidbrain.senses.BlockSight.glancesPaused = true;
        try {
            ow.setDayTime(6000);
            BlockPos sp = ow.getSharedSpawnPos();
            int x = sp.getX() - 24, z = sp.getZ() - 24;
            ow.getChunk(x >> 4, z >> 4);
            ow.getChunk((x + 8) >> 4, (z + 4) >> 4);
            BlockPos o = new BlockPos(x, ow.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
            for (int dx = -1; dx <= 8; dx++) for (int dz = -4; dz <= 5; dz++) for (int dy = 0; dy <= 3; dy++)
                ow.setBlock(o.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int dz = 2; dz <= 4; dz++) for (int dy = 0; dy <= 2; dy++) // the wall
                ow.setBlock(o.offset(4, dy, dz), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);

            UUID master = SelfTest.p.getUUID();
            EntityMaid koishi = SelfTest.maid(ow, o, "Koishi", master);
            SPAWNED.add(koishi);
            koishi.setYRot(-90);
            koishi.setYHeadRot(-90);
            koishi.setYBodyRot(-90);
            koishi.setHealth(koishi.getMaxHealth());
            Tracks.clear(koishi);
            Events.clear(koishi);
            WanderingTrader villager = mob(ow, EntityType.WANDERING_TRADER, o.offset(4, 0, 0)); // MCA replaces vanilla villagers as they join
            Husk husk = mob(ow, EntityType.HUSK, o.offset(5, 0, -1));
            Wolf wolf = mob(ow, EntityType.WOLF, o.offset(4, 0, 1));
            wolf.setTame(true, false);
            wolf.setOwnerUUID(master);
            Pig pig = mob(ow, EntityType.PIG, o.offset(4, 0, -2));
            WanderingTrader hidden = mob(ow, EntityType.WANDERING_TRADER, o.offset(6, 0, 3));
            Husk hiddenHusk = mob(ow, EntityType.HUSK, o.offset(7, 0, 3));

            var seenNow = Sight.glance(koishi, -90, 0, true, null);
            long now = ow.getGameTime();
            var mem = Tracks.snapshot(koishi);
            check("events (0.21.0): the scene: she sees the Trader, Husk, Wolf and Pig in front of her, not the pair behind the wall",
                    mem.containsKey(villager.getUUID()) && mem.containsKey(husk.getUUID()) && mem.containsKey(wolf.getUUID()) && mem.containsKey(pig.getUUID())
                            && !mem.containsKey(hidden.getUUID()) && !mem.containsKey(hiddenHusk.getUUID()),
                    seenNow.stream().filter(s -> s.distance() < 12).map(s -> s.what() + "@" + String.format("%.1f", s.distance()) + "/" + s.where()
                            + (s.id().equals(villager.getUUID()) ? "=V" : s.id().equals(hidden.getUUID()) ? "=HV" : s.id().equals(hiddenHusk.getUUID()) ? "=HH" : "")).toList()
                            + " villager at " + villager.position() + " alive " + villager.isAlive() + " added " + villager.isAddedToLevel() + " her eyes " + koishi.getEyePosition());

            villager.hurt(ow.damageSources().mobAttack(husk), 1000);
            wolf.hurt(ow.damageSources().mobAttack(husk), 1000);
            hidden.hurt(ow.damageSources().mobAttack(hiddenHusk), 1000);
            pig.hurt(ow.damageSources().playerAttack(SelfTest.p), 1000);
            List<String> texts = Events.snapshot(koishi).stream().map(e -> e.text).toList();
            check("events: deaths she saw: \"saw a Husk kill a Wandering Trader\", \"saw a Husk kill her master's Wolf\", \"saw her master kill a Pig\"; "
                            + "nothing for the Trader killed behind the wall",
                    texts.equals(List.of("saw a Husk kill a Wandering Trader", "saw a Husk kill her master's Wolf", "saw her master kill a Pig")), texts);

            for (int i = 0; i < 3; i++) {
                Husk h = mob(ow, EntityType.HUSK, o.offset(2 + i % 2, 0, -3));
                h.hurt(ow.damageSources().mobAttack(koishi), 1000);
            }
            Events.Event kill = Events.snapshot(koishi).getLast();
            check("events: her three kills in one fight are one event, \"killed 3 Husks\", still open", kill.text.equals("killed 3 Husks") && kill.open
                    && kill.how == Events.How.DID, kill.text + " " + kill.open);

            int hp0 = (int) koishi.getHealth();
            for (int i = 0; i < 2; i++) { // her health topped up first: 2 missing would make her "nothing to eat" report
                koishi.setHealth(koishi.getMaxHealth());
                koishi.invulnerableTime = 0;
                koishi.hurt(ow.damageSources().mobAttack(husk), 1);
            }
            koishi.setHealth(koishi.getMaxHealth());
            koishi.invulnerableTime = 0;
            koishi.hurt(ow.damageSources().fall(), 1);
            List<String> last = Events.snapshot(koishi).stream().map(e -> e.text).toList();
            check("events: her hurts with their cause, the same blow within 5 seconds counted (\"was hit by a Husk (2 times)\", \"fell\")",
                    last.contains("was hit by a Husk (2 times)") && last.getLast().equals("fell"), hp0 + " " + last);

            koishi.setRemainingFireTicks(100);
            Events.check(koishi);
            String burning = Events.snapshot(koishi).getLast().text;
            koishi.setRemainingFireTicks(0);
            SelfTest.advance(ow, 60);
            Events.check(koishi);
            String burnt = Events.snapshot(koishi).getLast().text;
            koishi.setAirSupply(0);
            Events.check(koishi);
            String under = Events.snapshot(koishi).getLast().text;
            koishi.setAirSupply(koishi.getMaxAirSupply());
            SelfTest.advance(ow, 40);
            Events.check(koishi);
            String air = Events.snapshot(koishi).getLast().text;
            check("events: catching fire and running out of air, while they last and once they're over",
                    burning.equals("caught fire (still burning)") && burnt.equals("caught fire (on fire for 3 seconds)")
                            && under.equals("ran out of air under water (still under)") && air.equals("ran out of air under water (for 2 seconds)"),
                    burning + " | " + burnt + " | " + under + " | " + air);

            now = ow.getGameTime();
            Tracks.saw(koishi, new Sight.Seen(SelfTest.p, master, "MaidBrainTester", "someone", 3, koishi.position().add(3, 0, 0),
                    Sight.Where.CENTRE, true, false, false, null), now);
            int before = Events.snapshot(koishi).size();
            Events.masterHurt(SelfTest.p, ow.damageSources().mobAttack(husk), now);
            Events.masterHurt(SelfTest.p, ow.damageSources().mobAttack(husk), now + 20);
            List<Events.Event> after = Events.snapshot(koishi);
            check("events: her master hurt where she sees it, the same cause again within a minute counted",
                    after.size() == before + 1 && after.getLast().text.equals("saw her master hit by a Husk (2 times)"),
                    after.getLast().text);

            String lately = Events.lately(koishi);
            check("events: her context's \"What she noticed lately\", newest first, at most 6",
                    lately.startsWith("just now she saw her master hit by a Husk (2 times); ") && lately.contains("she killed 3 Husks")
                            && lately.split("; ").length == 6, lately);

            SelfTest.advance(ow, 700);
            Events.closeFights(server);
            List<String> journal = Journal.entries(server, koishi.getUUID()).stream().map(e -> e.text() + " [" + e.kind() + " " + e.importance() + "]").toList();
            check("events: the notable ones in her journal (deaths she saw that matter, fire, air, her fight once it's over), not her hurts, "
                            + "her master's hurts or his kill of a Pig",
                    journal.equals(List.of("Saw a Husk kill a Wandering Trader. [saw 4]", "Saw a Husk kill her master's Wolf. [saw 3]", "Caught fire. [happened 3]",
                            "Ran out of air under water. [happened 3]", "Killed 3 Husks. [happened 2]")), journal);

            SelfTest.advance(ow, Events.LATELY);
            check("events: \"nothing lately\" after 10 minutes", Events.lately(koishi).equals("nothing lately"), Events.lately(koishi));

            // her death, then brought back from a film: a new entity, her record follows her
            EntityMaid kokoro = SelfTest.maid(ow, o.offset(1, 0, -3), "Kokoro", master);
            kokoro.hurt(ow.damageSources().mobAttack(husk), 1000);
            EntityMaid back = SelfTest.maid(ow, o.offset(1, 0, -3), "Kokoro", master);
            SPAWNED.add(back);
            Events.onRevived(back, kokoro.getUUID());
            List<String> rec = Events.snapshot(back).stream().map(e -> e.text).toList();
            List<String> bj = Journal.entries(server, back.getUUID()).stream().map(Journal.Entry::text).toList();
            check("events: her own death kept; brought back at the shrine, her record follows her to her new self, and the journal says so",
                    rec.equals(List.of("was killed by something", "was brought back at the shrine")) && bj.contains("Was brought back at the shrine."), rec + " | " + bj);
        } finally {
            for (LivingEntity e : SPAWNED) if (e.isAlive()) e.discard();
            SPAWNED.clear();
            local.maidbrain.senses.BlockSight.glancesPaused = paused;
            ow.setDayTime(dayTime);
        }
    }
}
