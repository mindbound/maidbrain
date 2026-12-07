package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.ToolCall;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.AIConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.Gson;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.link.DirectLink;
import local.maidbrain.link.MaidLinks;
import local.maidbrain.net.Payloads;
import local.maidbrain.net.Payloads.Line;
import local.maidbrain.server.ChatSessions;
import local.maidbrain.server.HistoryLines;
import local.maidbrain.server.MaidFood;
import local.maidbrain.server.SelfTalkLines;
import local.maidbrain.report.ReportStore;
import local.maidbrain.report.ReportTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

/**
 * Dev-only checks of Maid Brain's server side (./gradlew runSelftest, Touhou Little Maid in run-selftest/mods): which
 * maids the link reaches, the maid list, the history lines, the session's history pushes, sending (with TLM's real
 * chat entry point; no LLM site is set up, so nothing leaves the machine) and the payload codecs. Logs [SELFTEST]
 * PASS/FAIL lines, then stops the server. With -Dmaidbrain.clienttest=true on a client it runs {@link ClientTest}.
 */
@Mod("maidbrainselftest")
public final class SelfTest {
    static final Logger LOG = LogUtils.getLogger();
    private static int pass, fail;

    public SelfTest(net.neoforged.bus.api.IEventBus modBus) {
        if (FMLEnvironment.dist.isClient()) {
            if (Boolean.getBoolean("maidbrain.clienttest")) ClientTest.init();
            if (Boolean.getBoolean("maidbrain.scenes")) ScenesClient.register(); // the scenes' player side (./gradlew runClientscenes)
            return;
        }
        if (Boolean.getBoolean("maidbrain.scenes")) { // 0.23.3: Planner's scripted scenes (./gradlew runScenes), not the self-test
            Scenes.register();
            return;
        }
        if (!System.getProperty("maidbrain.testworld", "").isBlank()) { // the test world's scenes (./gradlew runTestworld), not the self-test
            TestWorld.register(modBus);
            return;
        }
        NeoForge.EVENT_BUS.addListener(SelfTest::onStarted);
        NeoForge.EVENT_BUS.addListener(SelfTest::onTick);
        NeoForge.EVENT_BUS.addListener(SelfTest::onTaskEnable);
    }

    /** While set, refuses the snow task through TLM's own event, as another mod might. */
    private static volatile boolean refuseSnow;

    private static void onTaskEnable(com.github.tartaricacid.touhoulittlemaid.api.event.MaidTaskEnableEvent e) {
        if (refuseSnow && e.getTargetTask().getUid().getPath().equals("snow")) e.setCanceled(true);
    }

    static net.minecraft.nbt.CompoundTag schedulePos(BlockPos at, String dimension, boolean configured) {
        net.minecraft.nbt.CompoundTag data = new net.minecraft.nbt.CompoundTag();
        data.put("Work", net.minecraft.nbt.NbtUtils.writeBlockPos(at));
        data.put("Idle", net.minecraft.nbt.NbtUtils.writeBlockPos(at));
        data.put("Sleep", net.minecraft.nbt.NbtUtils.writeBlockPos(at));
        data.putString("Dimension", dimension);
        data.putBoolean("Configured", configured);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.put("MaidSchedulePos", data);
        return tag;
    }

    static Payloads.CommandResult command(Recorder rec, FakePlayer p, Payloads.Action a, String value, EntityMaid... maids) {
        rec.clear();
        local.maidbrain.server.MaidCommands.onCommand(p, new Payloads.Command(java.util.Arrays.stream(maids).map(EntityMaid::getUUID).toList(), a, value));
        return rec.of(Payloads.CommandResult.class).getFirst();
    }

    private static int ticks = -1;
    static FakePlayer p;
    private static EntityMaid reimu, marisa, sakuya, youmu, sanae, aya;
    static final List<EntityMaid> spawned = new ArrayList<>();

    /** Force the far chunks at start, spawn the maids a second later, check two seconds after that. */
    private static void onStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        // 0.20.0: the older threat, safety and errand checks were written for the scan through walls; her senses' checks
        // (BlockSightSelfTest) switch it per maid
        local.maidbrain.senses.Tracks.testDefault = false;
        BlockPos spawn = server.overworld().getSharedSpawnPos();
        // Force the far chunks now; maids are spawned once they've loaded (an entity added to a chunk still loading
        // is lost).
        server.overworld().setChunkForced((spawn.getX() + 200) >> 4, spawn.getZ() >> 4, true);
        server.getLevel(Level.NETHER).setChunkForced((spawn.getX() + 5) >> 4, spawn.getZ() >> 4, true);
        ticks = 0;
    }

    private static void spawnMaids(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        BlockPos spawn = ow.getSharedSpawnPos();
        p = FakePlayerFactory.get(ow, new GameProfile(UUID.nameUUIDFromBytes("MaidBrainTester".getBytes(java.nio.charset.StandardCharsets.UTF_8)), "MaidBrainTester"));
        p.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0, 0);
        UUID stranger = UUID.randomUUID();
        reimu = maid(ow, spawn.offset(5, 0, 0), "Reimu", p.getUUID());
        marisa = maid(ow, spawn.offset(0, 0, 40), "Marisa", p.getUUID());
        sakuya = maid(ow, spawn.offset(200, 0, 0), "Sakuya", p.getUUID());
        youmu = maid(ow, spawn.offset(-10, 0, 0), "Youmu", stranger);
        sanae = maid(ow, spawn.offset(0, 0, -8), "Sanae", p.getUUID());
        aya = maid(server.getLevel(Level.NETHER), new BlockPos(spawn.getX() + 5, 64, spawn.getZ()), "Aya", p.getUUID());
        spawned.addAll(List.of(reimu, marisa, sakuya, youmu, sanae, aya));
    }

    private static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (ticks < 0) return;
        ticks++;
        // 0.17.8: the far maids once their forced chunks are loaded (at a fixed tick 20 they were lost on a 2-core machine)
        if (ticks >= 20 && spawnedAt == 0 && (farLoaded(event.getServer()) || ticks >= 400)) {
            spawnMaids(event.getServer());
            spawnedAt = ticks;
        }
        int base = spawnedAt == 0 ? Integer.MAX_VALUE : spawnedAt + 40;
        if (ticks == base) runChecks(event.getServer());
        if (ticks > base && !finished) {
            if (crankDone == 0) {
                if (CrankSelfTest.tick(event.getServer(), ticks - base)) crankDone = ticks;
            } else if (sightDone == 0) {
                if (BlockSightSelfTest.tick(event.getServer(), ticks - crankDone)) sightDone = ticks; // 0.18.0
            } else if (ErrandSelfTest.tick(event.getServer(), ticks - sightDone)) {
                finish(event.getServer());
            }
        }
    }

    /** The tick the test maids were spawned on (0: not yet). */
    private static int spawnedAt;

    private static boolean farLoaded(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        BlockPos spawn = ow.getSharedSpawnPos();
        return ow.isPositionEntityTicking(spawn.offset(200, 0, 0))
                && server.getLevel(Level.NETHER).isPositionEntityTicking(new BlockPos(spawn.getX() + 5, 64, spawn.getZ()));
    }

    private static boolean finished;
    /** The tick the crank checks finished on (the errand checks follow), or 0. */
    private static int crankDone;
    /** 0.18.0: the tick the sight checks finished on (the errand checks follow), or 0. */
    private static int sightDone;

    private static void finish(net.minecraft.server.MinecraftServer server) {
        finished = true;
        LOG.info("[SELFTEST] DONE: {} passed, {} failed", pass, fail);
        server.halt(false);
    }

    static void check(String name, boolean ok, Object detail) {
        if (ok) pass++; else fail++;
        LOG.info("[SELFTEST] {} {} ({})", ok ? "PASS" : "FAIL", name, detail);
    }

    /** Records what the server would send to players. */
    static final class Recorder implements ChatSessions.Out {
        final List<CustomPacketPayload> sent = new ArrayList<>();
        @Override public void send(net.minecraft.server.level.ServerPlayer p, CustomPacketPayload payload) { sent.add(payload); }
        <T> List<T> of(Class<T> c) { return sent.stream().filter(c::isInstance).map(c::cast).toList(); }
        void clear() { sent.clear(); }
    }

    static EntityMaid maid(ServerLevel level, BlockPos at, String name, UUID owner) {
        level.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
        EntityMaid m = EntityMaid.TYPE.create(level);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        m.setCustomName(Component.literal(name));
        if (owner != null) {
            m.setTame(true, false);
            m.setOwnerUUID(owner);
        }
        m.setNoAi(true);
        level.addFreshEntity(m);
        return m;
    }

    static String key(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : c.getString();
    }

    @SuppressWarnings("unchecked")
    static <B extends io.netty.buffer.ByteBuf, T> T roundTrip(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T value, MinecraftServer server) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        codec.encode(buf, value);
        T back = codec.decode(buf);
        if (buf.readableBytes() != 0) throw new IllegalStateException(buf.readableBytes() + " bytes left over");
        return back;
    }

    static void hurt(EntityMaid m, float amount) {
        m.invulnerableTime = 0;
        m.hurt(m.level().damageSources().generic(), amount);
    }

    static List<String> kinds(EntityMaid m) {
        return ReportStore.get(m.getServer()).of(p.getUUID(), m.getUUID()).stream().map(ReportStore.Entry::kind).toList();
    }

    static String json(Component c, MinecraftServer server) {
        return Component.Serializer.toJson(c, server.registryAccess());
    }

    static String lines(List<Line> ls, MinecraftServer server) {
        return ls.stream().map(l -> l.role() + "|" + l.tag() + "|" + l.gameTime() + "|" + json(l.text(), server)).toList().toString();
    }

    static void advance(ServerLevel level, long ticks) {
        ((net.minecraft.world.level.storage.ServerLevelData) level.getLevelData()).setGameTime(level.getGameTime() + ticks);
    }

    /** 0.3.0: reports, food, Self-Talk lines. */
    private static void reports(MinecraftServer server, Recorder rec) {
        ServerLevel ow = server.overworld();
        BlockPos sp = ow.getSharedSpawnPos();
        var owners = ReportTriggers.owners;
        ReportTriggers.owners = (s, id) -> id.equals(p.getUUID()) ? p : null;
        List<net.minecraft.world.entity.Entity> extra = new ArrayList<>();
        try {
            ReportTriggers.resetCooldowns();
            EntityMaid chen = maid(ow, sp.offset(3, 0, 3), "Chen", p.getUUID());
            spawned.add(chen);
            float max = chen.getMaxHealth();
            chen.setHealth(max);

            // --- hurt and food --------------------------------------------------------------------------------
            chen.getAiChatManager().addUserHistory("Morning, Chen.");
            advance(ow, 100);
            rec.clear();
            hurt(chen, max * 0.4f);
            check("report: hurt but above half: only 'nothing to eat' (she carries no food)", kinds(chen).equals(List.of("no_food")),
                    kinds(chen) + " health " + chen.getHealth());
            hurt(chen, max * 0.15f);
            check("report: health below half (no second 'nothing to eat' within its cooldown)",
                    kinds(chen).equals(List.of("no_food", "hurt_half")), kinds(chen) + " health " + chen.getHealth());
            hurt(chen, max * 0.25f);
            check("report: health below a quarter", kinds(chen).equals(List.of("no_food", "hurt_half", "hurt_quarter")),
                    kinds(chen) + " health " + chen.getHealth());
            hurt(chen, max * 0.05f);
            check("report: more damage below a quarter adds nothing", kinds(chen).size() == 3, kinds(chen) + " health " + chen.getHealth());
            ReportStore.Entry half = ReportStore.get(server).of(p.getUUID(), chen.getUUID()).get(1);
            check("report: hurt text names her health and the cause", key(half.text()).equals("maidbrain.report.hurt_half")
                    && half.text().getContents() instanceof TranslatableContents t && t.getArgs().length == 2
                    && t.getArgs()[0].equals("%d/%d".formatted((int) Math.ceil(max * 0.45f), (int) Math.ceil(max)))
                    && t.getArgs()[1] instanceof Component c && key(c).equals("maidbrain.report.cause.other"), json(half.text(), server));
            List<Payloads.Report> sent = rec.of(Payloads.Report.class);
            check("report: each sent to the online owner at once", sent.size() == 3 && sent.stream().allMatch(r -> r.maid().equals(chen.getUUID())
                    && r.maidName().getString().equals("Chen")) && sent.get(2).kind().equals("hurt_quarter"), sent.size());
            advance(ow, 100);
            chen.getAiChatManager().addAssistantHistory("I'm fine, just scratched.");
            List<Line> hl = HistoryLines.of(chen);
            check("history: reports placed by game time between her messages",
                    hl.stream().map(Line::role).toList().equals(List.of(Line.Role.USER, Line.Role.REPORT, Line.Role.REPORT, Line.Role.REPORT, Line.Role.MAID))
                    && hl.get(2).tag().equals("hurt_half"), lines(hl, server));
            long sig = HistoryLines.signature(chen);
            ReportTriggers.report(chen, "test", Component.literal("test"));
            check("history: signature changes with a new report", HistoryLines.signature(chen) != sig, sig);

            check("food: none", MaidFood.count(chen) == 0, MaidFood.count(chen));
            chen.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 2));
            chen.getMaidInv().setStackInSlot(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE, 5));
            chen.getMaidInv().setStackInSlot(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 7));
            check("food: bread in her hand and apples in her backpack count, cobblestone doesn't", MaidFood.count(chen) == 7, MaidFood.count(chen));
            check("status: the food count", local.maidbrain.server.MaidCommands.status(chen).food() == 7, local.maidbrain.server.MaidCommands.status(chen));
            ReportTriggers.resetCooldowns();
            int n = kinds(chen).size();
            hurt(chen, 0.5f);
            check("report: no 'nothing to eat' while she has food", kinds(chen).size() == n, kinds(chen));

            // --- favorability ---------------------------------------------------------------------------------
            n = kinds(chen).size();
            chen.getFavorabilityManager().add(chen.getFavorabilityManager().getPointByLevel(1));
            List<ReportStore.Entry> all = ReportStore.get(server).of(p.getUUID(), chen.getUUID());
            check("report: favorability level up", all.size() == n + 1 && all.getLast().kind().equals("favorability")
                    && all.getLast().text().getContents() instanceof TranslatableContents t2 && t2.getArgs()[0].equals(1), json(all.getLast().text(), server));
            chen.getFavorabilityManager().reduce(1000);
            check("report: nothing when favorability falls", kinds(chen).size() == n + 1, kinds(chen));

            // --- threats --------------------------------------------------------------------------------------
            List<String> mc = List.of("minecraft");
            check("threat: none near her", ReportTriggers.checkThreats(chen, mc, 16) == 0, "0");
            var near = net.minecraft.world.entity.EntityType.ZOMBIE.create(ow);
            near.moveTo(chen.getX() + 6, chen.getY(), chen.getZ(), 0, 0);
            near.setNoAi(true);
            var far = net.minecraft.world.entity.EntityType.ZOMBIE.create(ow);
            far.moveTo(chen.getX() + 30, chen.getY(), chen.getZ(), 0, 0);
            far.setNoAi(true);
            ow.addFreshEntity(near);
            ow.addFreshEntity(far);
            var cow = net.minecraft.world.entity.EntityType.COW.create(ow);
            cow.moveTo(chen.getX() - 4, chen.getY(), chen.getZ(), 0, 0);
            cow.setNoAi(true);
            ow.addFreshEntity(cow);
            extra.addAll(List.of(near, far, cow));
            n = kinds(chen).size();
            int found = ReportTriggers.checkThreats(chen, mc, 16);
            all = ReportStore.get(server).of(p.getUUID(), chen.getUUID());
            check("threat: one hostile mob of a listed mod in range (not the one 30 blocks away, not the cow 4 blocks away)", found == 1 && all.getLast().kind().equals("threat")
                    && key(all.getLast().text()).equals("maidbrain.report.threat_one")
                    && all.getLast().text().getContents() instanceof TranslatableContents t3 && t3.getArgs()[1].equals(6), json(all.getLast().text(), server));
            check("threat: none from mods not listed", ReportTriggers.checkThreats(chen, List.of("spore", "wariumce"), 16) == 0, "spore, wariumce");
            var second = net.minecraft.world.entity.EntityType.HUSK.create(ow);
            second.moveTo(chen.getX(), chen.getY(), chen.getZ() + 9, 0, 0);
            second.setNoAi(true);
            ow.addFreshEntity(second);
            extra.add(second);
            ReportTriggers.checkThreats(chen, mc, 16);
            all = ReportStore.get(server).of(p.getUUID(), chen.getUUID());
            check("threat: several, with the nearest named", key(all.getLast().text()).equals("maidbrain.report.threat_many")
                    && all.getLast().text().getContents() instanceof TranslatableContents t4 && t4.getArgs()[0].equals(2), json(all.getLast().text(), server));
            var mods0 = MaidBrainConfig.THREAT_MODS.get();
            MaidBrainConfig.THREAT_MODS.set(mc);
            ReportTriggers.resetCooldowns();
            n = kinds(chen).size();
            ReportTriggers.scanThreats(server);
            int afterFirst = kinds(chen).size();
            ReportTriggers.scanThreats(server);
            check("threat scan: reports once, then waits out the cooldown", afterFirst == n + 1 && kinds(chen).size() == afterFirst, n + " -> " + afterFirst + " -> " + kinds(chen).size());
            MaidBrainConfig.REPORT_THREAT.set(false);
            ReportTriggers.resetCooldowns();
            ReportTriggers.scanThreats(server);
            check("threat scan: nothing when switched off", kinds(chen).size() == afterFirst, kinds(chen).size());
            MaidBrainConfig.REPORT_THREAT.set(true);
            MaidBrainConfig.THREAT_MODS.set(mods0);
            check("threat: the default threat mods", mods0.equals(List.of("spore", "wariumce", "netherman")), mods0);

            // --- death and tombstone --------------------------------------------------------------------------
            EntityMaid ran = maid(ow, sp.offset(-3, 0, 3), "Ran", p.getUUID());
            spawned.add(ran);
            ran.invulnerableTime = 0;
            ran.hurt(ow.damageSources().genericKill(), Float.MAX_VALUE);
            List<ReportStore.Entry> ranReports = ReportStore.get(server).of(p.getUUID(), ran.getUUID());
            check("report: death, then where the tombstone is", ranReports.stream().map(ReportStore.Entry::kind).toList().equals(List.of("death", "tombstone"))
                    && ranReports.get(0).text().getContents() instanceof TranslatableContents t5 && t5.getArgs().length == 5
                    && t5.getArgs()[4].equals("minecraft:overworld"), ranReports.stream().map(e -> json(e.text(), server)).toList());
            check("report: not 'hurt' as she dies", ranReports.stream().noneMatch(e -> e.kind().startsWith("hurt")), ranReports.size());
            var stones = ow.getEntitiesOfClass(com.github.tartaricacid.touhoulittlemaid.entity.item.EntityTombstone.class, ran.getBoundingBox().inflate(4));
            extra.addAll(stones);
            check("report: the tombstone position is TLM's tombstone's", stones.size() == 1 && ranReports.size() == 2
                    && ranReports.get(1).text().getContents() instanceof TranslatableContents t6
                    && t6.getArgs()[0].equals(stones.getFirst().blockPosition().getX()) && t6.getArgs()[2].equals(stones.getFirst().blockPosition().getZ()),
                    stones.isEmpty() ? "no tombstone" : stones.getFirst().blockPosition());

            // TLM's film revives a maid as a new entity with her saved data but a new UUID: her reports follow her.
            EntityMaid back = EntityMaid.TYPE.create(ow);
            net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
            saved.putUUID("UUID", ran.getUUID());
            NeoForge.EVENT_BUS.post(new com.github.tartaricacid.touhoulittlemaid.api.event.MaidAndItemTransformEvent.ToMaid(back, net.minecraft.world.item.ItemStack.EMPTY, saved));
            ReportTriggers.settleFromItems(server);
            check("revive from film: her reports move to her new UUID", ReportStore.get(server).of(p.getUUID(), back.getUUID()).size() == 2
                    && ReportStore.get(server).of(p.getUUID(), ran.getUUID()).isEmpty(), back.getUUID());
            EntityMaid same = EntityMaid.TYPE.create(ow);
            saved.putUUID("UUID", back.getUUID());
            NeoForge.EVENT_BUS.post(new com.github.tartaricacid.touhoulittlemaid.api.event.MaidAndItemTransformEvent.ToMaid(same, net.minecraft.world.item.ItemStack.EMPTY, saved));
            same.setUUID(back.getUUID()); // as TLM's photo does (load() after the event)
            ReportTriggers.settleFromItems(server);
            check("from a photo (same UUID): reports stay", ReportStore.get(server).of(p.getUUID(), back.getUUID()).size() == 2, "stay");

            MaidBrainConfig.REPORT_HURT.set(false);
            ReportTriggers.resetCooldowns();
            n = kinds(chen).size();
            chen.setHealth(max);
            chen.getMaidInv().setStackInSlot(0, net.minecraft.world.item.ItemStack.EMPTY);
            chen.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            MaidBrainConfig.REPORT_NO_FOOD.set(false);
            hurt(chen, max * 0.8f);
            check("report: hurt and no-food reports switch off", kinds(chen).size() == n, kinds(chen));
            MaidBrainConfig.REPORT_HURT.set(true);
            MaidBrainConfig.REPORT_NO_FOOD.set(true);

            // --- store --------------------------------------------------------------------------------------
            ReportStore store = ReportStore.get(server);
            ReportStore loaded = ReportStore.load(store.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess()), server.registryAccess());
            java.util.function.Function<List<ReportStore.Entry>, String> show = es -> es.stream()
                    .map(e -> e.kind() + "|" + e.gameTime() + "|" + e.id() + "|" + json(e.text(), server)).toList().toString();
            check("store: saved and loaded unchanged", show.apply(loaded.of(p.getUUID(), chen.getUUID())).equals(show.apply(store.of(p.getUUID(), chen.getUUID())))
                    && !store.of(p.getUUID(), chen.getUUID()).isEmpty(), store.of(p.getUUID(), chen.getUUID()).size());
            for (int i = 0; i < 60; i++) ReportTriggers.report(chen, "test", Component.literal("r" + i));
            List<ReportStore.Entry> capped = store.of(p.getUUID(), chen.getUUID());
            check("store: the last 50 per maid kept", capped.size() == ReportStore.PER_MAID && capped.getLast().text().getString().equals("r59"), capped.size());
            check("store: kept for her owner only", store.of(UUID.randomUUID(), chen.getUUID()).isEmpty(), "stranger");

            Payloads.Report rp = new Payloads.Report(chen.getUUID(), chen.getName(), "hurt_half", half.text(), "Ouch, that stung!");
            Payloads.Report rpBack = roundTrip(Payloads.Report.CODEC, rp, server);
            check("codec: report", rpBack.maid().equals(rp.maid()) && rpBack.kind().equals("hurt_half")
                    && json(rpBack.text(), server).equals(json(rp.text(), server)) && rpBack.maidName().getString().equals("Chen")
                    && rpBack.words().equals("Ouch, that stung!"), json(rpBack.text(), server));
            Payloads.History hh = new Payloads.History(chen.getUUID(), HistoryLines.of(chen));
            check("codec: history with report lines", lines(roundTrip(Payloads.History.CODEC, hh, server).lines(), server).equals(lines(hh.lines(), server)), hh.lines().size());

            // --- Self-Talk ----------------------------------------------------------------------------------
            if (SelfTalkLines.installed()) {
                EntityMaid rin = maid(ow, sp.offset(-3, 0, -3), "Rin", p.getUUID());
                spawned.add(rin);
                var archive = com.maidmod.selftalk.AutonomousChatHistoryHost.of(rin);
                long t0 = ow.getGameTime();
                rin.getAiChatManager().addUserHistory("Hello, Rin.");
                long sig0 = HistoryLines.signature(rin);
                archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.SELF_TALK, rin.getUUID(), "Rin", t0,
                        "What a quiet afternoon.---What a quiet afternoon.", "What a quiet afternoon.");
                archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.INTER_CHAT, chen.getUUID(), "Chen", t0, "Rin! Want to play?", null);
                long sig1 = HistoryLines.signature(rin);
                rin.getAiChatManager().addAssistantHistory("Hello, master!---Hello, master!");
                archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.WELCOME, rin.getUUID(), "Rin", t0, "Welcome back!", "Welcome back!");
                List<Line> rl = HistoryLines.of(rin);
                check("self-talk: merged in Self-Talk's running order", rl.stream().map(Line::role).toList()
                        .equals(List.of(Line.Role.USER, Line.Role.SELF, Line.Role.SELF, Line.Role.MAID, Line.Role.SELF)), lines(rl, server));
                check("self-talk: source and speaker in the tag, the chat text as the line", rl.size() == 5
                        && rl.get(1).tag().equals("self_talk|Rin") && rl.get(1).plain().equals("What a quiet afternoon.")
                        && rl.get(2).tag().equals("inter_chat|Chen") && rl.get(2).plain().equals("Rin! Want to play?")
                        && rl.get(4).tag().equals("welcome|Rin"), lines(rl, server));
                check("self-talk: signature changes with a new line", sig1 != sig0, sig0 + " " + sig1);
                Payloads.History sh = new Payloads.History(rin.getUUID(), rl);
                check("codec: history with self-talk lines", lines(roundTrip(Payloads.History.CODEC, sh, server).lines(), server).equals(lines(rl, server)), rl.size());
            } else {
                LOG.info("[SELFTEST] NOTE Maid Self-Talk isn't installed in run-selftest/mods; its lines went untested");
                fail++;
            }
        } finally {
            ReportTriggers.owners = owners;
            extra.forEach(net.minecraft.world.entity.Entity::discard);
        }
    }

    /** 0.4.0: the shift-over report; reports worded by the LLM (with a stand-in for the request). */
    private static void shiftsAndWording(MinecraftServer server, Recorder rec) {
        ServerLevel ow = server.overworld();
        BlockPos sp = ow.getSharedSpawnPos();
        var owners = ReportTriggers.owners;
        var starter = local.maidbrain.report.ReportWording.start;
        long dayTime = ow.getDayTime();
        ReportTriggers.owners = (s, id) -> id.equals(p.getUUID()) ? p : null;
        try {
            ReportTriggers.resetCooldowns();
            EntityMaid yukari = maid(ow, sp.offset(6, 0, -3), "Yukari", p.getUUID());
            spawned.add(yukari);
            yukari.setSchedule(com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule.DAY);
            yukari.setTask(com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(
                    net.minecraft.resources.ResourceLocation.parse("touhou_little_maid:grass")).orElseThrow());

            // --- shift over -----------------------------------------------------------------------------------
            ow.setDayTime(11000);
            ReportTriggers.scanShifts(server);
            check("shift: nothing while she works (day shift, 11000)", kinds(yukari).isEmpty(), kinds(yukari));
            ow.setDayTime(12500);
            rec.clear();
            ReportTriggers.scanShifts(server);
            List<ReportStore.Entry> ys = ReportStore.get(server).of(p.getUUID(), yukari.getUUID());
            check("shift: reported when the day shift ends (12000), with the shift and her task", ys.size() == 1
                    && ys.getFirst().kind().equals("shift_over") && ys.getFirst().text().getContents() instanceof TranslatableContents t
                    && t.getArgs()[0] instanceof Component a0 && key(a0).equals("gui.touhou_little_maid.schedule.day")
                    && t.getArgs()[1] instanceof Component a1 && key(a1).equals("task.touhou_little_maid.grass"), ys.isEmpty() ? "-" : json(ys.getFirst().text(), server));
            check("shift: sent to the owner (no LLM here: in fixed text, at once)", rec.of(Payloads.Report.class).size() == 1
                    && rec.of(Payloads.Report.class).getFirst().words().isEmpty(), rec.sent.size());
            ReportTriggers.scanShifts(server);
            check("shift: once", kinds(yukari).size() == 1, kinds(yukari));
            ow.setDayTime(6000);
            ReportTriggers.scanShifts(server);
            yukari.setSchedule(com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule.NIGHT);
            ReportTriggers.scanShifts(server);
            check("shift: switching her to the night shift at noon isn't a shift ending", kinds(yukari).size() == 1, kinds(yukari));
            yukari.setSchedule(com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule.DAY);
            check("shift: no report for a maid with the idle task (Reimu went off shift in the same scan)", kinds(reimu).stream().noneMatch(k -> k.equals("shift_over")), kinds(reimu));
            ow.setDayTime(dayTime);

            // --- wording: who gets worded -------------------------------------------------------------------
            check("wording: hurt, no food, threat, favorability, shift over by default; never death or tombstone",
                    local.maidbrain.report.ReportWording.wanted("hurt_half") && local.maidbrain.report.ReportWording.wanted("hurt_quarter")
                    && local.maidbrain.report.ReportWording.wanted("shift_over") && local.maidbrain.report.ReportWording.wanted("threat")
                    && !local.maidbrain.report.ReportWording.wanted("death") && !local.maidbrain.report.ReportWording.wanted("tombstone"), "kinds");
            check("wording: TLM's private getMessages is reachable (returns her setting + history; empty without a setting)",
                    local.maidbrain.report.ReportWording.messages(yukari.getAiChatManager(), "en_us") != null, "reflection");
            // 0.17.5: a tool result first in her history (its call dropped out of TLM's 512) made her AI's server refuse
            var LM = new Object() {
                com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage m(com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role r, String t) {
                    return new com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage(r, t, 0L);
                }
            };
            List<com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage> req = new java.util.ArrayList<>(List.of(
                    LM.m(com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role.SYSTEM, "her setting"),
                    com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage.toolChat(yukari, "call_00_gone", "the result of a call no longer in her history"),
                    LM.m(com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role.USER, "Good morning."),
                    LM.m(com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role.ASSISTANT, "Morning.")));
            local.maidbrain.report.ReportWording.checked(req);
            check("wording (0.17.5): TLM's own history check runs on a report's request: the tool result first in line goes",
                    req.size() == 3 && req.get(0).role() == com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role.SYSTEM
                            && req.get(1).role() == com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role.USER,
                    req.stream().map(x -> x.role() + ":" + x.message()).toList());
            check("wording: no request without an LLM site key (the test server's DeepSeek entry has none)",
                    !starter.test(new local.maidbrain.report.ReportWording.Request(yukari, p, ReportStore.get(server).of(p.getUUID(), yukari.getUUID()).getFirst())),
                    "start = false");

            // --- wording: the flow, with a stand-in for the LLM request ----------------------------------------
            List<local.maidbrain.report.ReportWording.Request> started = new ArrayList<>();
            local.maidbrain.report.ReportWording.start = r -> started.add(r);
            ReportTriggers.resetCooldowns();
            yukari.setHealth(yukari.getMaxHealth());
            rec.clear();
            hurt(yukari, yukari.getMaxHealth() * 0.6f);
            check("wording: hurt and no-food reports wait for her words (nothing sent yet)", started.size() == 2
                    && rec.of(Payloads.Report.class).isEmpty() && ReportTriggers.pendingCount() == 2, started.size() + " started, " + rec.sent.size() + " sent");
            ReportStore.Entry hurtEntry = started.stream().map(local.maidbrain.report.ReportWording.Request::entry)
                    .filter(e -> e.kind().equals("hurt_half")).findFirst().orElseThrow();
            int histBefore = yukari.getAiChatManager().getHistory().getDeque().size();
            ReportTriggers.onWords(server, p.getUUID(), yukari.getUUID(), hurtEntry.id(), "Ouch, that stung, Master!", "Ouch!");
            List<Payloads.Report> sent = rec.of(Payloads.Report.class);
            check("wording: her words arrive: the report goes out with them", sent.size() == 1 && sent.getFirst().kind().equals("hurt_half")
                    && sent.getFirst().words().equals("Ouch, that stung, Master!"), sent);
            ReportStore.Entry stored = ReportStore.get(server).of(p.getUUID(), yukari.getUUID()).stream().filter(e -> e.id() == hurtEntry.id()).findFirst().orElseThrow();
            check("wording: her words stored with the report", stored.words().equals("Ouch, that stung, Master!"), stored.words());
            var deque = yukari.getAiChatManager().getHistory().getDeque();
            check("wording: she remembers it: the event and her words added to her TLM history", deque.size() == histBefore + 2
                    && deque.peekFirst().message().equals("Ouch, that stung, Master!---Ouch!")
                    && new ArrayList<>(deque).get(1).message().equals(local.maidbrain.report.ReportWording.MARKER + hurtEntry.text().getString()),
                    deque.size() + " " + (deque.isEmpty() ? "" : deque.peekFirst().message()));
            List<Line> yl = HistoryLines.of(yukari);
            String shown = lines(yl, server);
            check("wording: the conversation shows the report, then her words (tagged), not the remembered pair again",
                    yl.stream().filter(l -> l.role() == Line.Role.MAID).count() == 1 && yl.stream().noneMatch(l -> l.role() == Line.Role.USER)
                    && yl.stream().anyMatch(l -> l.role() == Line.Role.MAID && l.tag().equals("report") && l.plain().equals("Ouch, that stung, Master!"))
                    && yl.indexOf(yl.stream().filter(l -> l.tag().equals("report")).findFirst().orElseThrow())
                       == yl.indexOf(yl.stream().filter(l -> l.tag().equals("hurt_half")).findFirst().orElseThrow()) + 1, shown);
            rec.clear();
            ReportTriggers.expirePending(server, Integer.MAX_VALUE);
            sent = rec.of(Payloads.Report.class);
            check("wording: no words in time: the report goes out in fixed text", sent.size() == 1 && sent.getFirst().kind().equals("no_food")
                    && sent.getFirst().words().isEmpty() && ReportTriggers.pendingCount() == 0, sent);
            rec.clear();
            ReportTriggers.onWords(server, p.getUUID(), yukari.getUUID(), started.get(started.size() - 1).entry().id(), "Late words.", "Late.");
            check("wording: words arriving late are stored, but no second toast", rec.of(Payloads.Report.class).isEmpty()
                    && ReportStore.get(server).of(p.getUUID(), yukari.getUUID()).stream().anyMatch(e -> e.words().equals("Late words.")), rec.sent.size());
            MaidBrainConfig.WORDING_REMEMBER.set(false);
            started.clear();
            yukari.getFavorabilityManager().add(yukari.getFavorabilityManager().getPointByLevel(1));
            int before = yukari.getAiChatManager().getHistory().getDeque().size();
            ReportTriggers.onWords(server, p.getUUID(), yukari.getUUID(), started.getFirst().entry().id(), "Thank you, Master!", "Thank you!");
            check("wording: with 'remember' off, nothing is added to her history", yukari.getAiChatManager().getHistory().getDeque().size() == before, before);
            MaidBrainConfig.WORDING_REMEMBER.set(true);
            rec.clear();
            started.clear();
            ReportTriggers.report(yukari, "fail_test", Component.literal("x"));
            var kinds0 = MaidBrainConfig.WORDING_KINDS.get();
            MaidBrainConfig.WORDING_KINDS.set(List.of("fail_test"));
            ReportTriggers.report(yukari, "fail_test", Component.literal("y"));
            ReportTriggers.onWordsFailed(server, started.getFirst().entry().id());
            MaidBrainConfig.WORDING_KINDS.set(kinds0);
            sent = rec.of(Payloads.Report.class);
            check("wording: kinds not listed go out at once; a failed request goes out in fixed text", started.size() == 1 && sent.size() == 2
                    && sent.stream().allMatch(r -> r.words().isEmpty()), started.size() + " started, " + sent.size() + " sent");
            ReportStore store = ReportStore.get(server);
            ReportStore loaded = ReportStore.load(store.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess()), server.registryAccess());
            check("store: her words saved and loaded", loaded.of(p.getUUID(), yukari.getUUID()).stream().map(ReportStore.Entry::words).toList()
                    .equals(store.of(p.getUUID(), yukari.getUUID()).stream().map(ReportStore.Entry::words).toList()), "words");
        } finally {
            ReportTriggers.owners = owners;
            local.maidbrain.report.ReportWording.start = starter;
            MaidBrainConfig.WORDING_REMEMBER.set(true);
            ow.setDayTime(dayTime);
        }
    }

    /**
     * TLM 1.5.3 facts the persona guide relies on (the Claude doc "Writing maid personas for Touhou Little Maid"):
     * what TLM does with a setting file's text and a per-maid custom setting before it reaches the LLM.
     */
    private static void personaFacts() {
        var setting = "meta:\n  author: test\n  model_id:\n    - touhou_little_maid:hakurei_reimu\nsetting: |\n"
                + "  # Basic Attributes\n  You are a cat girl.\n\n\n  Call me ${owner_name}. Time: ${game_time}.\n    Indented line.\n";
        try {
            var cs = new com.github.tartaricacid.touhoulittlemaid.ai.manager.setting.CharacterSetting(
                    new java.io.ByteArrayInputStream(setting.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            String out = cs.getSetting(reimu, "en_us");
            int at = out.indexOf("## Character Setting");
            String body = out.substring(at, out.indexOf("### Core Logic"));
            LOG.info("[SELFTEST] NOTE persona as sent: {}", body.replace("\n", "\\n"));
            check("persona file: '#' lines and blank lines dropped, lines trimmed", !body.contains("# Basic")
                    && body.contains("You are a cat girl.\nCall me") && body.contains("\nIndented line."), body);
            check("persona file: ${...} inside the setting is NOT filled in (1.5.3)", body.contains("${owner_name}") && body.contains("${game_time}"), body);
            check("persona: TLM's own template fills the owner name (default 'Master (Chinese is ...)')",
                    out.contains("Refer to the user as \"Master (Chinese is"), "default");
            reimu.getAiChatManager().ownerName = "Kestrel";
            check("persona: the maid's Owner Name field replaces it", cs.getSetting(reimu, "en_us").contains("Refer to the user as \"Kestrel\""), "Kestrel");
            reimu.getAiChatManager().ownerName = "";
            check("persona: model ids from model_id (YAML key model_id)", cs.getModelId().equals(List.of("touhou_little_maid:hakurei_reimu")), cs.getModelId());
            String custom = com.github.tartaricacid.touhoulittlemaid.ai.manager.setting.papi.PapiReplacer.replaceSetting("# kept?\nYou are Reimu.\n\nCall me ${owner_name}.", reimu, "en_us");
            check("persona typed in game (custom setting): '#' lines and blank lines kept, ${...} not filled", custom.contains("# kept?\nYou are Reimu.\n\nCall me ${owner_name}."), custom.substring(0, 80));
            LOG.info("[SELFTEST] NOTE a fresh maid's model id: {}", reimu.getModelId());
        } catch (Exception e) {
            check("persona facts", false, e);
        }
    }

    /** 0.26.9: Self-Talk's welcome setting as read from its config; the notices' own checks run as if it were off (the user switches it off). */
    static java.util.function.Supplier<Boolean> selfTalkWelcomeReal;

    private static void runChecks(MinecraftServer server) {
        selfTalkWelcomeReal = local.maidbrain.server.Alerts.selfTalkWelcome;
        local.maidbrain.server.Alerts.selfTalkWelcome = () -> false;
        Recorder rec = new Recorder();
        ChatSessions.Out original = ChatSessions.out;
        ChatSessions.out = rec;
        try {
            check("setup: every test maid is in the world", spawned.stream().allMatch(m -> ((ServerLevel) m.level()).getEntity(m.getUUID()) == m),
                    spawned.stream().map(m -> m.getName().getString() + "=" + (((ServerLevel) m.level()).getEntity(m.getUUID()) == m)).toList());
            sanae.setHealth(0); // not alive

            // --- reach ------------------------------------------------------------------------------------------
            List<EntityMaid> reach = DirectLink.INSTANCE.reachable(p);
            check("direct link: own living maids in range, nearest first", reach.equals(List.of(reimu, marisa)),
                    reach.stream().map(m -> m.getName().getString()).toList());
            check("direct link: finds a reachable maid by UUID", DirectLink.INSTANCE.find(p, reimu.getUUID()) == reimu, "Reimu");
            check("direct link: not beyond the range (200 > 128)", DirectLink.INSTANCE.find(p, sakuya.getUUID()) == null, "Sakuya");
            check("direct link: not someone else's maid", DirectLink.INSTANCE.find(p, youmu.getUUID()) == null, "Youmu");
            check("direct link: not a dead maid", DirectLink.INSTANCE.find(p, sanae.getUUID()) == null, "Sanae");
            check("direct link: not in another dimension", DirectLink.INSTANCE.find(p, aya.getUUID()) == null, "Aya");
            MaidBrainConfig.RANGE.set(250);
            List<EntityMaid> wide = DirectLink.INSTANCE.reachable(p);
            check("range from the config: 250 reaches Sakuya", wide.equals(List.of(reimu, marisa, sakuya)),
                    wide.stream().map(m -> m.getName().getString()).toList());
            MaidBrainConfig.RANGE.set(128);
            check("MaidLinks.find goes through the direct link", MaidLinks.find(p, marisa.getUUID()) != null
                    && MaidLinks.find(p, marisa.getUUID()).link() == DirectLink.INSTANCE, "Marisa");

            // --- maid list --------------------------------------------------------------------------------------
            Payloads.MaidList list = ChatSessions.buildList(p);
            check("maid list: two maids", list.maids().size() == 2, list.maids().size());
            check("maid list: names, nearest first", list.maids().size() == 2
                    && list.maids().get(0).name().getString().equals("Reimu")
                    && list.maids().get(1).name().getString().equals("Marisa"), list.maids());
            check("maid list: distances", list.maids().size() == 2
                    && Math.abs(list.maids().get(0).distance() - 5) < 0.01 && Math.abs(list.maids().get(1).distance() - 40) < 0.01,
                    list.maids().stream().map(Payloads.MaidEntry::distance).toList());
            check("maid list: model id and link", list.maids().getFirst().modelId().equals(reimu.getModelId())
                    && list.maids().getFirst().link().toString().equals("maidbrain:direct"), list.maids().getFirst());
            check("maid list: TLM's AI state (LLM on, budget, range)", list.llmEnabled() && list.tokens() == 0
                    && list.maxTokens() == AIConfig.MAX_TOKENS_PER_PLAYER.get() && list.range() == 128, list);

            // --- history lines ----------------------------------------------------------------------------------
            ToolCall call = new Gson().fromJson("{\"id\":\"c1\",\"type\":\"function\",\"function\":{\"name\":\"find_item\",\"arguments\":\"{}\"}}", ToolCall.class);
            long sig0 = HistoryLines.signature(reimu);
            check("history: signature stable without changes", sig0 == HistoryLines.signature(reimu), sig0);
            var chat = reimu.getAiChatManager();
            chat.addUserHistory("Good morning!");
            chat.addAssistantHistory("Good morning, master!---Good morning, master!");
            chat.addAssistantHistory("", List.of(call));
            chat.addToolHistory("{\"found\":3}", "c1");
            chat.addAssistantHistory("I found three.");
            List<Line> lines = HistoryLines.of(reimu);
            List<Line.Role> roles = lines.stream().map(Line::role).toList();
            check("history: user, reply, tool call, reply (tool result hidden)",
                    roles.equals(List.of(Line.Role.USER, Line.Role.MAID, Line.Role.TOOL, Line.Role.MAID)), lines);
            check("history: reply is the chat text without the TTS part", lines.size() == 4
                    && lines.get(1).plain().equals("Good morning, master!"), lines.size() > 1 ? lines.get(1).plain() : "-");
            check("history: tool call shows the tool's name", lines.size() == 4 && lines.get(2).plain().equals("find_item"),
                    lines.size() > 2 ? lines.get(2).plain() : "-");
            check("history: reply without a TTS part kept whole", lines.size() == 4 && lines.get(3).plain().equals("I found three."),
                    lines.size() > 3 ? lines.get(3).plain() : "-");
            check("history: signature changes when a message is added", HistoryLines.signature(reimu) != sig0, "after 5 adds");
            for (int i = 0; i < 260; i++) chat.addUserHistory("line " + i);
            check("history: at most 200 lines sent", HistoryLines.of(reimu).size() == Payloads.MAX_LINES
                    && HistoryLines.of(reimu).getLast().plain().equals("line 259"), HistoryLines.of(reimu).size());
            chat.clearAllChatMemory();
            chat.addUserHistory("Good morning!");
            chat.addAssistantHistory("Good morning, master!---Good morning, master!");

            // --- sessions ---------------------------------------------------------------------------------------
            rec.clear();
            ChatSessions.onOpen(p);
            check("open: session started, list sent", ChatSessions.hasSession(p) && rec.of(Payloads.MaidList.class).size() == 1, rec.sent);
            rec.clear();
            ChatSessions.onWatch(p, List.of(reimu.getUUID(), marisa.getUUID(), sakuya.getUUID()));
            List<Payloads.History> hs = rec.of(Payloads.History.class);
            check("watch: histories of the reachable maids sent at once (not Sakuya's)", hs.size() == 2
                    && hs.get(0).maid().equals(reimu.getUUID()) && hs.get(0).lines().size() == 2
                    && hs.get(1).maid().equals(marisa.getUUID()) && hs.get(1).lines().isEmpty(), hs);
            rec.clear();
            ChatSessions.pushNow(p);
            check("push: nothing when nothing changed", rec.sent.isEmpty(), rec.sent);
            chat.addAssistantHistory("Shall I make tea?");
            ChatSessions.pushNow(p);
            hs = rec.of(Payloads.History.class);
            check("push: the changed history only", hs.size() == 1 && hs.getFirst().maid().equals(reimu.getUUID())
                    && hs.getFirst().lines().getLast().plain().equals("Shall I make tea?"), hs);

            // --- sending ----------------------------------------------------------------------------------------
            rec.clear();
            ChatSessions.onSend(p, new Payloads.Send("   ", "en_us", List.of(new Payloads.Target(reimu.getUUID(), "Reimu", List.of()))));
            Payloads.SendResult r = rec.of(Payloads.SendResult.class).getFirst();
            check("send: blank message refused", r.started().isEmpty() && r.failures().size() == 1
                    && key(r.failures().getFirst().reason()).equals("maidbrain.error.empty"), r);

            rec.clear();
            int before = HistoryLines.of(reimu).size();
            ChatSessions.onSend(p, new Payloads.Send("Hello!", "en_us", List.of(
                    new Payloads.Target(reimu.getUUID(), "Reimu", List.of("A shrine maiden.")),
                    new Payloads.Target(reimu.getUUID(), "Reimu", List.of()),
                    new Payloads.Target(youmu.getUUID(), "Youmu", List.of()),
                    new Payloads.Target(sakuya.getUUID(), "Sakuya", List.of()))));
            r = rec.of(Payloads.SendResult.class).getFirst();
            check("send: TLM's chat started for the reachable maid, once (duplicates dropped)",
                    r.started().equals(List.of(reimu.getUUID())), r.started());
            check("send: someone else's maid and one out of range refused as out of reach", r.failures().size() == 2
                    && r.failures().stream().allMatch(f -> key(f.reason()).equals("maidbrain.error.unreachable")), r.failures());
            // No LLM site with a key is set up here: TLM stops before calling out (it tells the player), and the
            // message isn't added to her history. With a working site it would be.
            check("send: without an LLM site TLM stops before the history (no request made)",
                    HistoryLines.of(reimu).size() == before, HistoryLines.of(reimu).size());
            check("send: the maid written to stays watched", ChatSessions.watched(p).contains(reimu.getUUID()), ChatSessions.watched(p));

            AIConfig.LLM_ENABLED.set(false);
            rec.clear();
            ChatSessions.onSend(p, new Payloads.Send("Hello!", "en_us", List.of(new Payloads.Target(marisa.getUUID(), "Marisa", List.of()))));
            r = rec.of(Payloads.SendResult.class).getFirst();
            check("send: with TLM's LLM feature off, refused in TLM's words", r.started().isEmpty()
                    && key(r.failures().getFirst().reason()).equals("ai.touhou_little_maid.chat.disable"), r);
            AIConfig.LLM_ENABLED.set(true);

            check("client info: the client's language code is used", ChatSessions.language("ja_jp", p).equals("ja_jp"), "ja_jp");
            check("client info: a malformed language falls back to the player's",
                    ChatSessions.language("../evil", p).equals(p.clientInformation().language()), p.clientInformation().language());
            check("client info: the maid's name, not the player's (Tell Maids sent the player's)",
                    ChatSessions.name("", reimu).equals("Reimu") && ChatSessions.name("Reimu-chan", reimu).equals("Reimu-chan"),
                    ChatSessions.name("", reimu));

            ChatSessions.onClose(p);
            check("close: session ended", !ChatSessions.hasSession(p), "closed");

            // --- console ----------------------------------------------------------------------------------------
            var idle = com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.getIdleTask();
            Payloads.Status st = local.maidbrain.server.MaidCommands.status(reimu);
            check("status: her task, health, follow/sit/pickup/schedule as TLM has them", st.task().equals(reimu.getTask().getUid())
                    && st.health() == reimu.getHealth() && st.maxHealth() == reimu.getMaxHealth() && st.home() == reimu.isHomeModeEnable()
                    && st.sitting() == reimu.isMaidInSittingPose() && st.pickup() == reimu.isPickup()
                    && st.schedule() == reimu.getSchedule().ordinal() && st.level() == reimu.getExperience() / 120
                    && st.favorability() == reimu.getFavorabilityManager().getLevel() && st.food() == 0, st);
            check("maid list carries each maid's status", ChatSessions.buildList(p).maids().getFirst().status().equals(st), st);

            Payloads.CommandResult cr = command(rec, p, Payloads.Action.STAY, "", reimu, marisa, youmu, sakuya);
            check("command: applied to the ticked maids in reach, refused for the others", cr.applied().equals(List.of(reimu.getUUID(), marisa.getUUID()))
                    && cr.failures().size() == 2 && cr.failures().stream().allMatch(f -> key(f.reason()).equals("maidbrain.error.unreachable")), cr);
            check("stay home: TLM's home mode on for both", reimu.isHomeModeEnable() && marisa.isHomeModeEnable(), reimu.isHomeModeEnable());
            List<Payloads.MaidList> fresh = rec.of(Payloads.MaidList.class);
            check("a fresh maid list follows the command at once", fresh.size() == 1 && fresh.getFirst().maids().getFirst().status().home(), fresh.size());
            command(rec, p, Payloads.Action.FOLLOW, "", reimu, marisa);
            check("follow: home mode off", !reimu.isHomeModeEnable() && !marisa.isHomeModeEnable(), reimu.isHomeModeEnable());

            command(rec, p, Payloads.Action.SIT, "", reimu);
            boolean sat = reimu.isMaidInSittingPose();
            command(rec, p, Payloads.Action.STAND, "", reimu);
            check("sit, then stand", sat && !reimu.isMaidInSittingPose(), sat);
            command(rec, p, Payloads.Action.PICKUP_OFF, "", reimu);
            boolean off = !reimu.isPickup();
            command(rec, p, Payloads.Action.PICKUP_ON, "", reimu);
            check("item pickup off, then on", off && reimu.isPickup(), off);

            command(rec, p, Payloads.Action.SCHEDULE, "NIGHT", reimu);
            boolean night = reimu.getSchedule().name().equals("NIGHT");
            cr = command(rec, p, Payloads.Action.SCHEDULE, "teatime", reimu);
            check("schedule: set to night; an unknown one refused", night && reimu.getSchedule().name().equals("NIGHT")
                    && key(cr.failures().getFirst().reason()).equals("maidbrain.error.unknown_schedule"), reimu.getSchedule());
            command(rec, p, Payloads.Action.SCHEDULE, "DAY", reimu);

            command(rec, p, Payloads.Action.TASK, "touhou_little_maid:grass", reimu);
            check("task: grass (clear grass and flowers)", reimu.getTask().getUid().toString().equals("touhou_little_maid:grass"), reimu.getTask().getUid());
            cr = command(rec, p, Payloads.Action.TASK, "touhou_little_maid:juggling", reimu);
            check("task: an unknown one refused, task unchanged", key(cr.failures().getFirst().reason()).equals("maidbrain.error.unknown_task")
                    && reimu.getTask().getUid().toString().equals("touhou_little_maid:grass"), cr);
            refuseSnow = true;
            cr = command(rec, p, Payloads.Action.TASK, "touhou_little_maid:snow", reimu);
            refuseSnow = false;
            check("task: refused when another mod cancels TLM's task-enable event", !cr.failures().isEmpty()
                    && key(cr.failures().getFirst().reason()).equals("maidbrain.error.task_refused")
                    && reimu.getTask().getUid().toString().equals("touhou_little_maid:grass"), cr);
            var disabled = com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.getTaskIndex().stream()
                    .filter(t -> t != idle && !t.isHidden(reimu) && !t.isEnable(reimu)).findFirst().orElse(null);
            if (disabled != null) {
                cr = command(rec, p, Payloads.Action.TASK, disabled.getUid().toString(), reimu);
                check("task: one she can't take now refused (" + disabled.getUid() + ")", !cr.failures().isEmpty()
                        && key(cr.failures().getFirst().reason()).equals("maidbrain.error.task_unavailable"), cr);
            } else {
                LOG.info("[SELFTEST] NOTE no task is disabled for a fresh maid; the 'can't take now' case went untested");
            }
            command(rec, p, Payloads.Action.TASK, idle.getUid().toString(), reimu);

            BlockPos here = reimu.blockPosition();
            reimu.getSchedulePos().load(schedulePos(here.offset(100, 0, 0), "minecraft:overworld", true), reimu);
            cr = command(rec, p, Payloads.Action.STAY, "", reimu);
            check("stay home refused when her saved home is over 32 blocks away (TLM's message)", !reimu.isHomeModeEnable()
                    && !cr.failures().isEmpty() && key(cr.failures().getFirst().reason()).equals("message.touhou_little_maid.check_schedule_pos.too_far"), cr);
            reimu.getSchedulePos().load(schedulePos(here, "minecraft:the_nether", true), reimu);
            cr = command(rec, p, Payloads.Action.STAY, "", reimu);
            check("stay home refused when her saved home is in another dimension", !reimu.isHomeModeEnable()
                    && !cr.failures().isEmpty() && key(cr.failures().getFirst().reason()).equals("message.touhou_little_maid.check_schedule_pos.dimension"), cr);
            reimu.getSchedulePos().load(schedulePos(here, "minecraft:overworld", false), reimu);

            List<Payloads.TaskOption> opts = local.maidbrain.server.MaidCommands.taskOptions(reimu);
            check("task picker: TLM's list for her, with grass available", opts.stream().anyMatch(o -> o.id().toString().equals("touhou_little_maid:grass") && o.enabled())
                    && opts.stream().anyMatch(o -> o.id().equals(idle.getUid())), opts.size());
            if (disabled != null) {
                Payloads.TaskOption d = opts.stream().filter(o -> o.id().equals(disabled.getUid())).findFirst().orElse(null);
                check("task picker: a task she can't take is marked so, with TLM's conditions in its tooltip", d != null && !d.enabled()
                        && d.tooltip().stream().anyMatch(c -> key(c).equals("task.touhou_little_maid.desc.enable_condition")), d);
            }
            rec.clear();
            local.maidbrain.server.MaidCommands.onTaskOptions(p, reimu.getUUID());
            check("task picker: options sent on request", rec.of(Payloads.TaskOptions.class).size() == 1, rec.sent.size());

            reports(server, rec);
            shiftsAndWording(server, rec);
            personaFacts();
            ContextSelfTest.run(server);
            WeatherSelfTest.run(server);
            LanguageSelfTest.run(server);
            RequestsSelfTest.run(server); // 0.26.8
            SeatSelfTest.run(server); // 0.17.5
            ItemIndexSelfTest.run(); // 0.17.7
            BlockKindsSelfTest.run(server); // 0.17.9
            JournalSelfTest.run(server, rec);
            WelcomeSelfTest.run(server); // 0.26.9

            // --- codecs -----------------------------------------------------------------------------------------
            Payloads.Command cmd = new Payloads.Command(List.of(reimu.getUUID()), Payloads.Action.TASK, "touhou_little_maid:grass");
            check("codec: command", roundTrip(Payloads.Command.CODEC, cmd, server).equals(cmd), cmd);
            Payloads.CommandResult crr = new Payloads.CommandResult(List.of(reimu.getUUID()),
                    List.of(new Payloads.Failure(marisa.getUUID(), Component.translatable("maidbrain.error.unreachable"))));
            check("codec: command result", roundTrip(Payloads.CommandResult.CODEC, crr, server).equals(crr), crr);
            Payloads.TaskOptions to = new Payloads.TaskOptions(reimu.getUUID(), opts);
            check("codec: task options", roundTrip(Payloads.TaskOptions.CODEC, to, server).equals(to), opts.size());
            Payloads.MaidList l2 = roundTrip(Payloads.MaidList.CODEC, list, server);
            check("codec: maid list", l2.equals(list), l2);
            Payloads.History h = new Payloads.History(reimu.getUUID(), HistoryLines.of(reimu));
            check("codec: history", roundTrip(Payloads.History.CODEC, h, server).equals(h), h.lines().size());
            Payloads.Send s = new Payloads.Send("Hi", "en_us", List.of(new Payloads.Target(reimu.getUUID(), "Reimu", List.of("one", "two"))));
            check("codec: send", roundTrip(Payloads.Send.CODEC, s, server).equals(s), s);
            Payloads.Send longOne = new Payloads.Send("x".repeat(300), "en_us", List.of());
            check("codec: an over-long message is cut to 256", roundTrip(Payloads.Send.CODEC, longOne, server).message().length() == 256, 256);
            Payloads.SendResult sr = new Payloads.SendResult(List.of(reimu.getUUID()),
                    List.of(new Payloads.Failure(marisa.getUUID(), Component.translatable("maidbrain.error.unreachable"))));
            check("codec: send result", roundTrip(Payloads.SendResult.CODEC, sr, server).equals(sr), sr);
            Payloads.Watch w = new Payloads.Watch(List.of(reimu.getUUID(), marisa.getUUID()));
            check("codec: watch", roundTrip(Payloads.Watch.CODEC, w, server).equals(w), w);
            HearingSelfTest.run(server); // 0.22.0
            RecordSelfTest.run(server); // 0.23.0: the senses recording
            EventsSelfTest.run(server); // 0.21.0: last, as it moves the game clock on by ten minutes
        } catch (Throwable t) {
            fail++;
            LOG.error("[SELFTEST] FAIL exception", t);
        } finally {
            ChatSessions.out = original;
            for (EntityMaid m : spawned) m.discard();
        }
        // The crank checks run over the next few hundred ticks (CrankSelfTest), then finish().
    }
}
