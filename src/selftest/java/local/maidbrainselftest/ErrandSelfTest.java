package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ToolRegister;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.report.ReportStore;
import local.maidbrain.world.Errand;
import local.maidbrain.world.ErrandSupport;
import local.maidbrain.world.ErrandTickets;
import local.maidbrain.world.Errands;
import local.maidbrain.world.MaidItems;
import local.maidbrain.world.PlaceSweep;
import local.maidbrain.world.Places;
import local.maidbrain.world.Where;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Step 4, phase 1 (0.9.0): places, her things, and errands walked by real maids over a few thousand ticks. Two maids
 * at once: Remilia follows her master (the fake player), Flandre keeps a home area. The route between the two forced
 * chunks at either end is loaded only by the errand's own moving area, so arriving at all shows it works.
 */
final class ErrandSelfTest {
    private ErrandSelfTest() {}

    /** One step of a script: started once, then polled until done (or timed out). */
    record Step(String name, int timeout, BooleanSupplier ready, Runnable start, BooleanSupplier done, Runnable after) {}

    static final class Script {
        final List<Step> steps = new ArrayList<>();
        int i = 0, started = -1;
        boolean finished;

        Script then(String name, int timeout, Runnable start, BooleanSupplier done, Runnable after) {
            steps.add(new Step(name, timeout, () -> true, start, done, after));
            return this;
        }

        Script after(BooleanSupplier ready, String name, int timeout, Runnable start, BooleanSupplier done, Runnable after) {
            steps.add(new Step(name, timeout, ready, start, done, after));
            return this;
        }

        void tick(int t) {
            if (finished) return;
            if (i >= steps.size()) {
                finished = true;
                return;
            }
            Step s = steps.get(i);
            if (started < 0) {
                if (!s.ready().getAsBoolean()) return;
                started = t;
                s.start().run();
                return;
            }
            if (s.done().getAsBoolean()) {
                s.after().run();
                i++;
                started = -1;
            } else if (t - started > s.timeout()) {
                check("errands: " + s.name() + " (timed out after " + s.timeout() + " ticks)", false, where());
                finished = true; // the rest of this script depends on it
            }
        }
    }

    static MinecraftServer server;
    static ServerLevel level;
    static EntityMaid remilia, flandre, sakuya, meiling;
    static BlockPos base, store, home, gate, cage, forge, home2, single, dbl, barrel, forgeChest;
    static UUID owner;
    static Script a, b, c, d, e, f, g, pf, pq, pm, pt, pr, pu;
    /**
     * {@code run-selftest/only.txt}: "river" runs only script G, "path" only the pathfinder's, "route" only the walk in the
     * user's world (the crank checks still run first).
     */
    static final String ONLY = only();

    static String only() {
        try {
            return java.nio.file.Files.readString(java.nio.file.Path.of("only.txt")).trim();
        } catch (java.io.IOException e) {
            return "";
        }
    }
    static boolean setUp;
    static String last;
    static double farthestFromHome;
    static boolean areaChecked;
    static double straightOnFrom = -1;
    static int stuckEvery, stuckLimit;
    static java.util.function.Function<EntityMaid, net.minecraft.world.entity.LivingEntity> realMaster;

    static String where() {
        return "Remilia at " + (remilia == null ? "-" : remilia.blockPosition().toShortString()) + " " + (remilia == null ? "" : Errands.describe(remilia))
                + "; Flandre at " + (flandre == null ? "-" : flandre.blockPosition().toShortString()) + " " + (flandre == null ? "" : Errands.describe(flandre))
                + "; Sakuya at " + (sakuya == null ? "-" : sakuya.blockPosition().toShortString()) + " " + (sakuya == null ? "" : Errands.describe(sakuya));
    }

    /** One server tick ({@code t} counts from 1); true when done. */
    static boolean tick(MinecraftServer s, int t) {
        try {
            if (t == 1) {
                server = s;
                level = s.overworld();
                forceChunks();
                return false;
            }
            if (t < 40) return false; // the forced chunks load first (an entity added to a chunk still loading is lost)
            if (!setUp) {
                setUp = true;
                OutcomesSelfTest.since = level.getGameTime(); // 0.24.0: this run's lines from here
                setUpWorld();
                staticChecks();
                a = scriptA();
                b = scriptB();
                c = scriptC();
                d = scriptD();
                e = scriptE();
                f = DoorSelfTest.scriptF(bx, bz); // 0.15.0: doors
                g = RiverSelfTest.scriptG(bx, bz); // step 11 part 2: rivers
                pf = PathSelfTest.scriptP(bx, bz); // step 11 part 2: her own pathfinder
                pq = PlanSelfTest.scriptQ(bx, bz); // ... its search
                pm = MoveSelfTest.scriptM(); // ... her movement
                pt = TakeoverSelfTest.scriptT(); // ... the takeover
                pr = RouteSelfTest.scriptR(); // ... and a walk in the user's own world (0.16.1)
                pu = RoutineSelfTest.scriptU(); // 0.17.0: routines
                if (ONLY.equals("river")) {
                    SelfTest.LOG.info("[SELFTEST] (only.txt says river: scripts A to F skipped)");
                    a.finished = b.finished = c.finished = d.finished = e.finished = f.finished = true;
                    pf.finished = pq.finished = pm.finished = pt.finished = true;
                } else if (ONLY.equals("path")) {
                    SelfTest.LOG.info("[SELFTEST] (only.txt says path: scripts A to G skipped)");
                    a.finished = b.finished = c.finished = d.finished = e.finished = f.finished = g.finished = true;
                } else if (ONLY.equals("routines")) {
                    SelfTest.LOG.info("[SELFTEST] (only.txt says routines: only script U)");
                    a.finished = b.finished = c.finished = d.finished = e.finished = f.finished = g.finished = true;
                    pf.finished = pq.finished = pm.finished = pt.finished = pr.finished = true;
                } else if (ONLY.equals("storage")) { // 2026-11-24 diagnosis: the user's storage room
                    StorageSelfTest.run(bx, bz);
                    a.finished = b.finished = c.finished = d.finished = e.finished = f.finished = g.finished = true;
                    pf.finished = pq.finished = pm.finished = pt.finished = pr.finished = pu.finished = true;
                } else if (ONLY.equals("route")) {
                    SelfTest.LOG.info("[SELFTEST] (only.txt says route: only the walk in the user's world)");
                    a.finished = b.finished = c.finished = d.finished = e.finished = f.finished = g.finished = true;
                    pf.finished = pq.finished = pm.finished = pt.finished = true;
                }
            }
            a.tick(t);
            b.tick(t);
            if (a.finished && b.finished) c.tick(t);
            if (c.finished) d.tick(t);
            if (d.finished) e.tick(t);
            if (e.finished) f.tick(t);
            RiverSelfTest.current();
            if (f.finished) g.tick(t);
            if (g.finished) pf.tick(t);
            if (pf.finished) pq.tick(t);
            MoveSelfTest.tick();
            if (pq.finished) pm.tick(t);
            if (pm.finished) pt.tick(t);
            if (pt.finished) pr.tick(t);
            if (pr.finished) pu.tick(t);
            if (t % 100 == 0) SelfTest.LOG.info("[SELFTEST] (errands t={}: {})", t, where());
            if (flandre != null && flandre.isAlive() && Errands.get(flandre) != null) {
                farthestFromHome = Math.max(farthestFromHome, Math.sqrt(flandre.blockPosition().distSqr(home)));
            }
            if (a.finished && b.finished && c.finished && d.finished && e.finished && f.finished && g.finished && pf.finished && pq.finished && pm.finished && pt.finished && pr.finished && pu.finished) {
                OutcomesSelfTest.run(s); // 0.24.0: the outcome log the scripts left
                cleanUp();
                return true;
            }
            return false;
        } catch (Throwable e) {
            check("errands: no exception", false, e);
            SelfTest.LOG.error("[SELFTEST] errands", e);
            cleanUp();
            return true;
        }
    }

    static void cleanUp() {
        if (realMaster != null) Errands.masterOf = realMaster;
        Errands.PROGRESS_EVERY = stuckEvery == 0 ? 100 : stuckEvery;
        Errands.STUCK_LIMIT = stuckLimit == 0 ? 8 : stuckLimit;
        if (remilia != null) remilia.discard();
        if (flandre != null) flandre.discard();
        if (sakuya != null) sakuya.discard();
        if (meiling != null) meiling.discard();
        if (RoutineSelfTest.aya != null) RoutineSelfTest.aya.discard();
        if (RoutineSelfTest.bea != null) RoutineSelfTest.bea.discard();
        if (momiji != null) momiji.discard();
        if (DoorSelfTest.nitori != null) DoorSelfTest.nitori.discard();
        if (RiverSelfTest.murasa != null) RiverSelfTest.murasa.discard();
        if (PathSelfTest.sanae2 != null) PathSelfTest.sanae2.discard();
        if (MoveSelfTest.seiga != null) MoveSelfTest.seiga.discard();
        if (RouteSelfTest.skadi != null) RouteSelfTest.skadi.discard();
        if (TakeoverSelfTest.hina != null) TakeoverSelfTest.hina.discard();
        if (TakeoverSelfTest.kogasa != null) TakeoverSelfTest.kogasa.discard();
        if (husks != null) husks.forEach(Entity::discard);
    }

    static int y(int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    static int bx, bz;

    /**
     * Forced: the chunk the maids start in, the one west of it (the cage) and the storeroom's; the two chunks between
     * are loaded only by an errand's own area.
     */
    static void forceChunks() {
        BlockPos spawn = level.getSharedSpawnPos();
        bx = (((spawn.getX() - 160) >> 4) << 4) + 8;
        bz = (((spawn.getZ() + 160) >> 4) << 4) + 8;
        level.setChunkForced((bx >> 4) - 1, bz >> 4, true);
        level.setChunkForced(bx >> 4, bz >> 4, true);
        level.setChunkForced((bx + 48) >> 4, bz >> 4, true);
        level.setChunkForced((bx >> 4) - 1, (bz >> 4) - 1, true); // the sight tests' ground (0.11.0)
        level.setChunkForced(bx >> 4, (bz >> 4) - 1, true);
        DoorSelfTest.forceChunk(bx, bz); // 0.15.0: the door room
        RiverSelfTest.forceChunks(bx, bz); // step 11 part 2: the river
        PathSelfTest.forceChunks(bx, bz); // step 11 part 2: her own pathfinder's test stations
        PlanSelfTest.forceChunks(bx, bz); // ... and its search's lanes, river and field
        RoutineSelfTest.forceChunks(bx, bz); // 0.17.0: routines
        RouteSelfTest.forceChunks(bx, bz); // ... and the stretch of the user's world (0.16.1)
        LookoutSelfTest.forceChunks(bx, bz); // 0.24.7: ... and the Lookout routine's hillside
        BunkerSelfTest.forceChunks(bx, bz); // 0.25.3: ... and the way out of the bunker
    }

    static void setUpWorld() {
        base = new BlockPos(bx, y(bx, bz), bz);
        if (base.getY() != y(bx + 3, bz + 3)) { // once (2026-11-21) the spot read 5 blocks higher than the ground around it: logged, then the ground's height used
            StringBuilder col = new StringBuilder();
            for (int yy = base.getY() + 1; yy >= base.getY() - 8; yy--) {
                col.append(yy).append('=').append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(bx, yy, bz)).getBlock()).getPath()).append(' ');
            }
            SelfTest.LOG.warn("[SELFTEST] (errands: the base spot isn't level with the ground around it: {})", col);
            base = new BlockPos(bx, y(bx + 3, bz + 3), bz);
        }
        store = new BlockPos(bx + 48, y(bx + 48, bz), bz);
        home = base.offset(0, 0, 5);
        gate = store.offset(0, 0, 5);
        cage = base.offset(-12, 0, -2);
        owner = SelfTest.p.getUUID();
        SelfTest.p.moveTo(base.getX() - 3 + 0.5, base.getY(), base.getZ() - 3 + 0.5, 0, 0);
        realMaster = Errands.masterOf;
        Errands.masterOf = m -> owner.equals(m.getOwnerUUID()) ? SelfTest.p : realMaster.apply(m);
        stuckEvery = Errands.PROGRESS_EVERY;
        stuckLimit = Errands.STUCK_LIMIT;

        remilia = aiMaid(base, "Remilia");
        remilia.getMaidInv().setStackInSlot(0, new ItemStack(Items.BREAD, 10));
        remilia.getMaidInv().setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 5));
        remilia.getMaidInv().setStackInSlot(2, new ItemStack(Items.GOLD_INGOT, 3));
        flandre = aiMaid(home, "Flandre");
        flandre.getMaidInv().setStackInSlot(0, new ItemStack(Items.BREAD, 6));
        flandre.getMaidInv().setStackInSlot(1, new ItemStack(Items.APPLE, 2));
        flandre.getAiChatManager().ownerName = "Mistress"; // what she calls her master (her journal uses it)
        flandre.getSchedulePos().load(SelfTest.schedulePos(home, "minecraft:overworld", true), flandre);
        flandre.setHomeModeEnable(true);
        flandre.getSchedulePos().restrictTo(flandre);
    }

    static EntityMaid aiMaid(BlockPos at, String name) {
        EntityMaid m = EntityMaid.TYPE.create(level);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        m.setCustomName(Component.literal(name));
        m.setTame(true, false);
        m.setOwnerUUID(owner);
        m.setSchedule(MaidSchedule.ALL);
        level.addFreshEntity(m);
        return m;
    }

    /** 0.21.5: her own places, their lifetimes and authors, one "where", the sweep; lead_to's refusals. */
    static void ownPlaces(Places places) {
        String dim = "minecraft:overworld";
        String me = remilia.getUUID().toString();
        String own = WorldTools.mark(remilia, "test camp", "here", "", true, "", 0);
        Places.Place camp = places.markedExact(owner, "test camp");
        check("place_mark (0.21.5): a place of her own, for 3 days unless she says otherwise", own.contains("as a place of your own") && own.contains("for 3 more days")
                && camp != null && camp.terms().own() && camp.terms().maker().equals(me) && camp.terms().untilTime() > 0, own);
        String clash = WorldTools.mark(remilia, "porch", "here", "", true, "", 0);
        check("... her own can't take a household place's name", clash.startsWith("Not marked: \"porch\" is one of your household's places")
                && places.markedExact(owner, "porch").terms().permanent(), clash);
        String noGone = WorldTools.mark(remilia, "test spot", "here", "", true, "until_gone", 0);
        check("... until_gone needs something she remembers seeing", noGone.startsWith("Not marked: until_gone needs") && places.markedExact(owner, "test spot") == null, noGone);
        BlockPos door = base.offset(6, 0, 0);
        local.maidbrain.senses.BlockMemory.seen(remilia, dim, door, Blocks.CHERRY_DOOR.defaultBlockState(), local.maidbrain.senses.BlockKinds.of(Blocks.CHERRY_DOOR),
                level.getGameTime());
        Where.Result wr = Where.resolve(remilia, "cherry door");
        check("where (0.21.5): something she remembers seeing", wr.spot() != null && wr.spot().kind() == Where.Kind.REMEMBERED && wr.spot().place().pos().equals(door)
                && wr.spot().place().name().startsWith("the Cherry Door"), wr);
        Where.Result c3 = Where.resolve(remilia, (base.getX() + 3) + " " + base.getY() + " " + (base.getZ() + 4)),
                c2 = Where.resolve(remilia, "(" + (base.getX() + 3) + ", " + (base.getZ() + 4) + ")"), none = Where.resolve(remilia, "unicorn stable"),
                here = Where.resolve(remilia, "here"), named = Where.resolve(remilia, "storeroom");
        check("where: coordinates (three, or two on the ground), \"here\" (her master), a place by name, and nothing",
                c3.spot() != null && c3.spot().kind() == Where.Kind.COORDS && c3.spot().place().pos().equals(base.offset(3, 0, 4))
                        && c2.spot() != null && c2.spot().place().pos().getX() == base.getX() + 3 && c2.spot().place().pos().getY() == y(base.getX() + 3, base.getZ() + 4)
                        && here.spot() != null && here.spot().kind() == Where.Kind.MASTER && named.spot() != null && named.spot().kind() == Where.Kind.PLACE
                        && none.spot() == null && none.why().contains("No place called \"unicorn stable\"") && none.why().contains("Nor do you remember"),
                c3 + " | " + c2 + " | " + here + " | " + named + " | " + none.why());
        String gone = WorldTools.mark(remilia, "door watch", "cherry door", "", true, "until_gone", 0);
        Places.Place dw = places.markedExact(owner, "door watch");
        check("... a place of hers at it, until it's gone", gone.contains("until it's gone (cherry door)") && dw != null && dw.pos().equals(door), gone);
        PlaceSweep.sweep(server);
        boolean stayed = places.markedExact(owner, "door watch") != null;
        local.maidbrain.senses.BlockMemory.gone(remilia, dim, door);
        List<Places.Place> swept = PlaceSweep.sweep(server);
        check("sweep: an until-gone place stays while she remembers what it marks, and goes once she doesn't", stayed && places.markedExact(owner, "door watch") == null
                && swept.stream().anyMatch(p -> p.name().equals("door watch")), swept);
        long now = server.overworld().getDayTime();
        places.mark(owner, new Places.Place("old camp", dim, base, "", "Remilia", 1, new Places.Terms(true, me, now - 1, "", "")));
        places.mark(owner, new Places.Place("run drop", dim, base, "", "Remilia", 1, new Places.Terms(false, me, 0, "", "run-1")));
        PlaceSweep.sweep(server);
        check("sweep: a temporary place whose time is up goes, and a place of a run that isn't going; her own for days and the household's stay",
                places.markedExact(owner, "old camp") == null && places.markedExact(owner, "run drop") == null && places.markedExact(owner, "test camp") != null
                        && places.markedExact(owner, "porch") != null, places.all(owner).stream().map(Places.Place::name).toList());
        places.mark(owner, new Places.Place("run drop", dim, base, "", "Remilia", 1, new Places.Terms(false, me, 0, "", "run-1")));
        List<Places.Place> ran = places.forgetRun(owner, "run-1");
        check("places: a run's places go at its end", ran.size() == 1 && places.markedExact(owner, "run drop") == null, ran);
        String coord = WorldTools.mark(remilia, "lookout tree", (base.getX() + 3) + " " + base.getY() + " " + (base.getZ() + 4), "", true, "days", 5);
        check("place_mark: at coordinates, for 5 days", coord.startsWith("Marked \"lookout tree\" at the spot (") && coord.contains("for 5 more days")
                && places.markedExact(owner, "lookout tree").pos().equals(base.offset(3, 0, 4)), coord);
        String list = WorldTools.list(remilia);
        check("place_list (0.21.5): her own places say so, and how long they stay", list.contains("lookout tree: ") && list.contains("your own (marked on day ")
                && list.contains("for 5 more days") && list.contains("porch: right here") && list.contains("; marked by Remilia on day"), list);
        Places back = Places.load(places.save(new CompoundTag(), server.registryAccess()), server.registryAccess());
        check("places: lifetimes and authors are saved", places.markedExact(owner, "lookout tree").equals(back.markedExact(owner, "lookout tree"))
                && places.markedExact(owner, "porch").equals(back.markedExact(owner, "porch")), back.markedExact(owner, "lookout tree"));
        String asked = WorldTools.mark(remilia, "test camp", "here", "", false, "", 0);
        Places.Place tc = places.markedExact(owner, "test camp");
        check("... when her master asks, a name of hers becomes the household's, for good", !asked.contains("of your own")
                && (asked.contains("replaces the old spot") || asked.contains("Before, it was Remilia's own, for ")) // 0.21.9: same spot
                && tc.terms().permanent() && !tc.terms().own(), asked);
        local.maidbrain.senses.BlockMemory.seen(remilia, dim, door, Blocks.CHERRY_DOOR.defaultBlockState(), local.maidbrain.senses.BlockKinds.of(Blocks.CHERRY_DOOR),
                level.getGameTime());
        String go = WorldTools.goTo(remilia, "cherry door", "return", 0);
        Errand e = Errands.get(remilia);
        check("go_to_place (0.21.5): to something she remembers seeing, stopping near it", go.startsWith("You're on your way to the Cherry Door at ")
                && e != null && e.step() != null && e.step().count() == 4, go);
        WorldTools.cancel(remilia, "all");
        String leadHere = WorldTools.leadTo(remilia, "here", "", 0);
        SelfTest.p.moveTo(base.getX() + 40.5, base.getY(), base.getZ() + 0.5, 0, 0);
        String leadFar = WorldTools.leadTo(remilia, "porch", "", 0);
        SelfTest.p.moveTo(base.getX() - 3 + 0.5, base.getY(), base.getZ() - 3 + 0.5, 0, 0);
        check("lead_to (0.21.5): not to where her master is already, nor with her master far off", leadHere.startsWith("That's where your master already is")
                && leadFar.contains("they need to be with you") && Errands.get(remilia) == null, leadHere + " | " + leadFar);
        local.maidbrain.senses.BlockMemory.gone(remilia, dim, door);
        List<local.maidbrain.net.Payloads.MapPlace> sent = local.maidbrain.world.PlaceSync.places(server, owner);
        check("map (0.21.6): her master's map gets the household's marked places, hers marked as hers; Maid Brain's own waypoint set isn't read back",
                sent.stream().anyMatch(m -> m.name().equals("lookout tree") && m.own() && m.x() == base.getX() + 3)
                        && sent.stream().anyMatch(m -> m.name().equals("porch") && !m.own())
                        && local.maidbrain.world.MapWaypoints.parse("waypoint:camp:C:1:64:3:13:false:0:Maid Brain:false:0:0:false", dim) == null
                        && local.maidbrain.world.MapWaypoints.parse("waypoint:camp:C:1:64:3:13:false:0:gui.xaero_default:false:0:0:false", dim) != null,
                sent.stream().map(m -> m.name() + (m.own() ? "*" : "")).toList());
        for (String n : List.of("test camp", "lookout tree")) places.remove(owner, n);
    }

    static List<ReportStore.Entry> reports(EntityMaid m, String kind) {
        return ReportStore.get(server).of(owner, m.getUUID()).stream().filter(e -> e.kind().equals(kind)).toList();
    }

    static String lastText(EntityMaid m, String kind) {
        List<ReportStore.Entry> r = reports(m, kind);
        return r.isEmpty() ? "" : r.getLast().text().getString();
    }

    static int count(net.minecraft.world.entity.player.Player p, net.minecraft.world.item.Item item) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(item)) n += s.getCount();
        return n;
    }

    static int count(EntityMaid m, String id) {
        return MaidItems.count(m, id, null);
    }

    static Errand.Step step(EntityMaid m) {
        Errand e = Errands.get(m);
        return e == null ? null : e.step();
    }

    // --- checks that need no walking ---------------------------------------------------------------------------------

    static void staticChecks() {
        censusCheck();
        check("errands: on (config), and all five hooks into TLM are in place", Errands.available() && ErrandSupport.whyNot() == null, ErrandSupport.whyNot());
        var realWhy = local.maidbrain.server.Alerts.errandsWhyNot;
        local.maidbrain.server.Alerts.errandsWhyNot = () -> "MaidFollowOwnerTask.checkExtraStartConditions is missing (TLM changed)";
        var alerts = local.maidbrain.server.Alerts.collect();
        local.maidbrain.server.Alerts.errandsWhyNot = realWhy;
        check("errands: a notice when they're off because TLM changed; none now", alerts.stream().anyMatch(al -> al.id().equals(local.maidbrain.server.Alerts.ERRANDS)
                && al.text().getString().contains("errands are off: MaidFollowOwnerTask")) && local.maidbrain.server.Alerts.collect().stream().noneMatch(al -> al.id().equals(local.maidbrain.server.Alerts.ERRANDS)),
                alerts);
        List<String> ids = List.of("place_mark", "place_list", "place_forget", "go_to_place", "cancel_errand", "inventory_list", "give_item",
                "fetch_items", "put_away", "look_in", "place_contents", "come_here", "get_off", "look_around", "lead_to");
        check("errands: TLM has the fifteen world tools (0.21.5: lead_to)", ids.stream().allMatch(id -> ToolRegister.getTool(id) != null), ToolRegister.getAllTools().keySet());

        // Places: marking where her master stands, where she stands; loose names; the household list.
        SelfTest.p.moveTo(store.getX() + 0.5, store.getY(), store.getZ() + 0.5, 0, 0);
        String r1 = WorldTools.mark(remilia, "The Storeroom", "master", "flour and bread");
        SelfTest.p.moveTo(base.getX() - 3 + 0.5, base.getY(), base.getZ() - 3 + 0.5, 0, 0);
        Places places = Places.get(server);
        Places.Place st = places.find(owner, "storeroom");
        check("place_mark: at her master's spot by default; the name matched loosely (\"the\", case)", r1.startsWith("Marked \"The Storeroom\" where your master stands")
                && st != null && st.pos().equals(store) && st.note().equals("flour and bread") && st.markedBy().equals("Remilia"), r1 + " | " + st);
        String r2 = WorldTools.mark(remilia, "porch", "here", "");
        check("place_mark: at her own spot with at = here", r2.contains("where you stand") && places.find(owner, "Porch").pos().equals(remilia.blockPosition()), r2);
        check("places: a unique beginning finds the place (\"store\")", places.find(owner, "store") == st, places.find(owner, "store"));
        String moved = WorldTools.mark(remilia, "porch", (remilia.getBlockX() + 2) + " " + remilia.getBlockY() + " " + remilia.getBlockZ(), "");
        check("place_mark: the same name again at another spot moves it (and says what it replaced)", moved.contains("replaces the old spot")
                && places.find(owner, "porch").pos().equals(remilia.blockPosition().east(2)), moved);
        WorldTools.mark(remilia, "porch", "here", ""); // back where she stands, for the checks below
        places.mark(owner, new Places.Place("wheat farm", "minecraft:overworld", base.offset(5, 0, 30), "", "test", 1));
        places.mark(owner, new Places.Place("wheat silo", "minecraft:overworld", base.offset(9, 0, 30), "", "test", 1));
        String which = WorldTools.goTo(remilia, "wheat", "stay", 0);
        check("go_to_place: an unclear name asks which (and starts nothing)", which.startsWith("Which place?") && which.contains("wheat farm") && which.contains("wheat silo")
                && Errands.get(remilia) == null, which);
        check("place_forget: forgets (any case); an unknown one lists the household's places", WorldTools.forget(remilia, "Wheat Farm").startsWith("Forgot \"wheat farm\"")
                && WorldTools.forget(remilia, "wheat silo").startsWith("Forgot") && WorldTools.forget(remilia, "attic").startsWith("No place called \"attic\"")
                && places.find(owner, "wheat farm") == null, places.all(owner));
        String list = WorldTools.list(remilia);
        check("place_list: nearest first, with distance, way and who marked it", list.indexOf("porch: right here") < list.indexOf("The Storeroom: 48 blocks east")
                && list.contains("flour and bread; marked by Remilia on day"), list);
        places.mark(owner, new Places.Place("cage", "minecraft:overworld", cage, "", "test", 1));
        places.mark(owner, new Places.Place("gate", "minecraft:overworld", gate, "", "test", 1));
        places.mark(owner, new Places.Place("nether hut", "minecraft:the_nether", new BlockPos(0, 70, 0), "", "test", 1));
        String nether = WorldTools.goTo(remilia, "nether hut", "stay", 0);
        check("go_to_place: a place in another dimension is refused", nether.contains("can't walk there") && Errands.get(remilia) == null, nether);
        CompoundTag saved = places.save(new CompoundTag(), server.registryAccess());
        Places back = Places.load(saved, server.registryAccess());
        check("places: saved and read back the same", back.all(owner).equals(places.all(owner)), back.all(owner));
        String line = WorldTools.placesLine(remilia, 3);
        check("context: her nearest places, how far and which way, and how many more", line.startsWith("porch (right here), cage (12 blocks west)")
                && line.endsWith("; 2 more (place_list)"), line);
        List<String> ctx = GameContextRegister.getContext(local.maidbrain.world.WorldContext.CATEGORY, remilia);
        boolean routines = local.maidbrain.MaidBrainConfig.ROUTINES.get();
        check("context: the world category's three lines (0.13.1: where her master is; 0.17.0: and her routine), no errand yet", ctx.size() == (routines ? 4 : 3)
                && ctx.get(0).startsWith("- Places she knows: porch (right here)") && ctx.get(1).startsWith("- Where her master is: ")
                && ctx.get(2).equals("- Her errand: none") && (!routines || ctx.get(3).equals("- Her routine: none")), ctx);
        ownPlaces(places);

        // Her things.
        String inv = MaidItems.list(remilia);
        check("inventory_list: kinds, counts, ids and where", inv.contains("- 10 Bread [minecraft:bread], bag") && inv.contains("- 5 Iron Ingot [minecraft:iron_ingot], bag")
                && inv.contains("Free slots in your bag:"), inv);
        check("items: plural and singular names, ids; unclear and missing ones explained",
                MaidItems.find(remilia, "breads") instanceof MaidItems.Found f1 && f1.kind().item() == Items.BREAD
                        && MaidItems.find(remilia, "iron ingots") instanceof MaidItems.Found f2 && f2.kind().item() == Items.IRON_INGOT
                        && MaidItems.find(remilia, "minecraft:gold_ingot") instanceof MaidItems.Found f3 && f3.kind().item() == Items.GOLD_INGOT
                        && MaidItems.find(remilia, "ingot") instanceof MaidItems.NotFound n1 && n1.why().startsWith("Which one?")
                        && MaidItems.find(remilia, "a diamond") instanceof MaidItems.NotFound n2 && n2.why().startsWith("You carry no diamond."),
                MaidItems.find(remilia, "ingot"));
        SelfTest.p.getInventory().clearContent();
        SelfTest.p.moveTo(remilia.getX() + 1.5, remilia.getY(), remilia.getZ(), 0, 0);
        String g1 = WorldTools.give(remilia, "bread", 3);
        check("give_item: next to her master, straight into the inventory", g1.equals("You handed your master 3 Bread.") && count(SelfTest.p, Items.BREAD) == 3
                && count(remilia, "minecraft:bread") == 7 && Errands.get(remilia) == null, g1);
        String gm = WorldTools.give(remilia, List.of(new WorldTools.Want("bread", 2), new WorldTools.Want("iron ingots", 1), new WorldTools.Want("diamond", 0),
                new WorldTools.Want("ingot", 1)));
        check("give_item: several kinds in one call; what she hasn't (or can't tell apart) she's told about, the rest she hands over",
                gm.equals("You handed your master 2 Bread and 1 Iron Ingot. Not as asked: you carry no diamond; \"ingot\" could be Iron Ingot [minecraft:iron_ingot] "
                        + "and Gold Ingot [minecraft:gold_ingot] (ask which).") && count(SelfTest.p, Items.BREAD) == 5 && count(SelfTest.p, Items.IRON_INGOT) == 1
                        && count(remilia, "minecraft:bread") == 5, gm);
        String none = WorldTools.give(remilia, List.of(new WorldTools.Want("diamond", 1), new WorldTools.Want("emerald", 2)));
        check("give_item: none of it: says so, hands over nothing", none.equals("You can't hand over any of that: you carry no diamond; you carry no emerald."), none);
        String twice = WorldTools.give(remilia, List.of(new WorldTools.Want("iron ingot", 3), new WorldTools.Want("iron", 3)));
        check("give_item: the same item twice: no more than she has", twice.equals("You handed your master 4 Iron Ingot. Not as asked: only 1 Iron Ingot more (asked for 3).")
                && count(remilia, "minecraft:iron_ingot") == 0, twice);
        var giveTool = ToolRegister.getTool("give_item");
        String schema = new com.google.gson.Gson().toJson(giveTool.parameters(com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.ObjectParameter.create(), remilia));
        var parsed = giveTool.codec().parse(com.mojang.serialization.JsonOps.INSTANCE,
                com.google.gson.JsonParser.parseString("{\"items\":[{\"item\":\"bread\",\"count\":2},{\"item\":\"apple\"}]}")).result();
        check("give_item: its schema has the items list (objects with item and count), and a call with it reads back",
                schema.contains("\"items\":{\"type\":\"array\",\"items\":{\"type\":\"object\"") && parsed.isPresent()
                        && parsed.get().toString().contains("Want[item=bread, count=2], Want[item=apple, count=0]"), schema + " | " + parsed);
        for (int i = 0; i < SelfTest.p.getInventory().items.size(); i++) SelfTest.p.getInventory().items.set(i, new ItemStack(Items.STONE, 64));
        String g2 = WorldTools.give(remilia, "gold", 0);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, SelfTest.p.getBoundingBox().inflate(2), e -> e.getItem().is(Items.GOLD_INGOT));
        check("give_item: a full inventory: dropped at her master's feet, and maids leave it lying", g2.contains("3 of it dropped at your master's feet")
                && drops.size() == 1 && drops.getFirst().getItem().getCount() == 3 && !remilia.pickupItem(drops.getFirst(), true), g2 + " | " + drops);
        drops.forEach(Entity::discard);
        SelfTest.p.getInventory().clearContent();
        String g3 = WorldTools.give(remilia, "bread", 50);
        check("give_item: more than she has: all of it, and says so", g3.equals("You handed your master 5 Bread. Not as asked: only 5 Bread (asked for 50).")
                && count(SelfTest.p, Items.BREAD) == 5, g3);
        SelfTest.p.getInventory().clearContent();
        remilia.getMaidInv().setStackInSlot(0, new ItemStack(Items.BREAD, 10));

        // The errand itself, saved and read back.
        List<Errand.Step> steps = List.of(new Errand.Step(Errand.Type.GO_TO, "minecraft:overworld", store, "The Storeroom", "", 0, 0),
                new Errand.Step(Errand.Type.WAIT, "minecraft:overworld", store, "The Storeroom", "", 2, 0),
                new Errand.Step(Errand.Type.RETURN, null, null, "back", "", 0, 0));
        Errand e = new Errand(WorldTools.GO, "The Storeroom", steps, 100, true);
        e.index = 1;
        Errand e2 = Errand.load(e.save());
        check("errand: saved and read back (steps, step, home mode)", e2 != null && e2.steps.equals(e.steps) && e2.index == 1 && e2.homeMode
                && e2.kind.equals(WorldTools.GO) && e2.what.equals("The Storeroom"), e2 == null ? null : e2.save());
        check("errand: an unreadable one is dropped, not a crash", Errand.load(new CompoundTag()) == null, "ok");
        Errand f = new Errand(WorldTools.FETCH, "5 Bread from The Storeroom", List.of(
                new Errand.Step(Errand.Type.TAKE, "minecraft:overworld", store, "The Storeroom", "place:forge", 0, 0,
                        List.of(new Errand.Item("bread", "minecraft:bread", "Bread", 5), new Errand.Item("iron", "", "", 0)))), 100, false);
        f.taken.add(new Errand.Item("bread", "minecraft:bread", "Bread", 5));
        f.notes.add("no Gold Ingot there");
        Errand f2 = Errand.load(f.save());
        check("errand (0.10.0): a container step's items, what she took and the notes are saved too", f2 != null && f2.steps.equals(f.steps)
                && f2.taken.equals(f.taken) && f2.notes.equals(f.notes), f2 == null ? null : f2.save());

        // Her home area before an errand: the gate is outside it.
        check("home area: the gate is outside Flandre's home area (before an errand)", !flandre.isWithinRestriction(gate) && flandre.isWithinRestriction(home), flandre.getRestrictRadius());
        mapWaypointsCheck();
        toolMarkupCheck();
        mindCheck();
        hereCheck();
    }

    /** 0.13.1: "here" is the spot where her master stands; her context says where her master is. */
    static void hereCheck() {
        var spot = WorldTools.findPlace(remilia, "Over here");
        check("here (0.13.1): \"here\" (\"Over here\" too) is the spot where her master stands; a place's name isn't", spot != null && spot.pos().equals(SelfTest.p.blockPosition())
                && !WorldTools.isHere("gate"), spot);
        String line = WorldTools.masterLine(remilia);
        check("here: her context says where her master is, from her, with the nearest place", (line.contains(" of you") || line.startsWith("right by you"))
                && line.contains(", near ") && line.endsWith("(\"here\" in what they say means there)"), line);
        last = WorldTools.goTo(remilia, "here", "stay", 1, false);
        Errand e = Errands.get(remilia);
        check("here: go_to_place to \"here\" goes to that spot", e != null && e.steps.getFirst().pos().equals(SelfTest.p.blockPosition()), last);
        WorldTools.cancel(remilia);
    }

    /** 0.13.0: an errand asked through TLM's own tool call knows the call and the request; the trace has the result. */
    @SuppressWarnings("unchecked")
    static void mindCheck() {
        var rows = local.maidbrain.mind.MindPlan.rows(remilia);
        check("Mind (0.13.0): no errand: the plan says so, with what she does instead", rows.size() == 1 && rows.getFirst().kind().equals("info")
                && rows.getFirst().text().equals("No errand now"), rows);
        remilia.getAiChatManager().addUserHistory("Please go to the porch and come straight back.");
        var cb = new com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback(remilia.getAiChatManager(), new ArrayList<>(), true);
        var tool = (com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ITool<Object>) ToolRegister.getTool(WorldTools.GO);
        Object args = tool.codec().parse(com.mojang.serialization.JsonOps.INSTANCE,
                com.google.gson.JsonParser.parseString("{\"name\": \"porch\", \"then\": \"return\", \"look_around\": true}")).getOrThrow();
        tool.onCall("call_test_mind_1", args, cb);
        Errand e = Errands.get(remilia);
        check("Mind: an errand from a tool call knows the call and the request it answers", e != null && e.callId.equals("call_test_mind_1")
                && e.asked.equals("Please go to the porch and come straight back.") && local.maidbrain.mind.MindPlan.asked(remilia).startsWith("Asked at ")
                && local.maidbrain.mind.MindPlan.asked(remilia).endsWith(": “Please go to the porch and come straight back.”"),
                e == null ? null : e.callId + " | " + e.asked + " | " + local.maidbrain.mind.MindPlan.asked(remilia));
        var ev = local.maidbrain.mind.MindTrace.since(remilia.getUUID(), 0);
        var result = ev.stream().filter(x -> x.kind().equals("result")).reduce((a, b) -> b).orElse(null);
        check("Mind: the trace has the tool's result (TLM's addToolResult, hooked), with the call's id", result != null && result.text().startsWith("You're on your way to porch")
                && result.raw().startsWith("call_test_mind_1"), result);
        check("Mind: a tool call's arguments in words", local.maidbrain.mind.MindTrace.class != null
                && readable("{\"look_around\": true, \"name\": \"Beach\", \"then\": \"return\", \"hours\": 3}").equals(" · Beach · return · hours 3 · look around"),
                readable("{\"look_around\": true, \"name\": \"Beach\", \"then\": \"return\", \"hours\": 3}"));
        WorldTools.cancel(remilia);
    }

    static String readable(String json) {
        try {
            var m = local.maidbrain.mind.MindTrace.class.getDeclaredMethod("readable", String.class);
            m.setAccessible(true);
            return (String) m.invoke(null, json);
        } catch (ReflectiveOperationException ex) {
            return ex.toString();
        }
    }

    /** Step 8's research tool: the sound census, through its command. */
    static void toolMarkupCheck() {
        String leaked = "<\uff5c\uff5cDSML\uff5c\uff5c calls>\n<\uff5c\uff5cDSML\uff5c\uff5c invoke name=\"go_to_place\">\n<\uff5c\uff5cDSML\uff5c\uff5c parameter "
                + "name=\"name\" string=\"true\">Beach</\uff5c\uff5cDSML\uff5c\uff5c parameter>\n</\uff5c\uff5cDSML\uff5c\uff5c invoke>\n</\uff5c\uff5cDSML\uff5c\uff5c calls>";
        List<String> forms = List.of(leaked, "<\uff5cDSML\uff5ctool_calls>", "<|DSML|tool_calls>", "<\uff5ctool\u2581calls\u2581begin\uff5c>",
                "<tool_call>{\"name\": \"go_to_place\"}</tool_call>", "<function_calls><invoke name=\"x\"></invoke></function_calls>");
        List<String> plain = List.of("Mm. Good. Home, then\u2014I'll follow at your side.", "On my way to the beach. It's a long walk\u2014I'll report once I've looked around.",
                "A | B | C", "I keep my tools in the chest by the door.", "Use the <b> tag, she said.", "");
        check("tool call as text (0.12.1): the leaked DSML (as in play), DSML in other spellings, DeepSeek V3's tokens, XML forms are found; her ordinary lines aren't",
                forms.stream().allMatch(local.maidbrain.report.ToolMarkup::found) && plain.stream().noneMatch(local.maidbrain.report.ToolMarkup::found)
                        && local.maidbrain.report.ToolMarkup.tools(leaked).equals(List.of("go_to_place")),
                forms.stream().map(local.maidbrain.report.ToolMarkup::found).toList() + " " + plain.stream().map(local.maidbrain.report.ToolMarkup::found).toList());
        var chat = remilia.getAiChatManager();
        chat.addUserHistory("go to the beach");
        chat.addAssistantHistory(leaked + "---" + leaked);
        chat.addAssistantHistory("Right away.---Right away.");
        CompoundTag tag = remilia.saveWithoutId(new CompoundTag());
        EntityMaid copy = EntityMaid.TYPE.create(level);
        copy.load(tag);
        copy.setUUID(UUID.randomUUID());
        copy.setNoAi(true);
        boolean before = copy.getAiChatManager().getHistory().getDeque().stream().anyMatch(m -> m.message().contains("DSML"));
        level.addFreshEntity(copy);
        List<String> after = copy.getAiChatManager().getHistory().getDeque().stream().map(m -> m.message()).toList();
        check("tool call as text: replies like that in her history are taken out when she loads; the rest stays", before && after.stream().noneMatch(m -> m.contains("DSML"))
                && after.contains("go to the beach") && after.contains("Right away.---Right away."), after);
        copy.discard();
        int removed = local.maidbrain.report.ToolMarkup.scrub(remilia);
        check("tool call as text: and on request (her own history)", removed == 1, removed);
    }

    static void mapWaypointsCheck() {
        try {
            java.nio.file.Path root = server.getServerDirectory().resolve("maidbrain-test-xaero").resolve("minimap").resolve("test");
            java.nio.file.Path over = root.resolve("dim%0"), nether = root.resolve("dim%-1");
            java.nio.file.Files.createDirectories(over);
            java.nio.file.Files.createDirectories(nether);
            BlockPos gate2 = base.offset(5, 0, 5), ridge = base.offset(-10, 0, 3);
            String head = "#\n#waypoint:name:initials:x:y:z:color:disabled:type:set:rotate_on_tp:tp_yaw:visibility_type:destination\n#\nsets:gui.xaero_default:Mines\n";
            java.nio.file.Files.writeString(over.resolve("waypoints.txt"), head
                    + "waypoint:Map Gate:M:" + gate2.getX() + ":" + gate2.getY() + ":" + gate2.getZ() + ":6:false:0:gui.xaero_default:false:0:0:false\n"
                    + "waypoint:Ridge§§North:R:" + ridge.getX() + ":~:" + ridge.getZ() + ":6:false:0:gui.xaero_default:false:0:0:false\n"
                    + "waypoint:Hidden Spot:H:1:70:1:6:true:0:gui.xaero_default:false:0:0:false\n"
                    + "waypoint:Death:D:2:70:2:0:false:1:gui.xaero_default:false:0:0:false\n"
                    + "waypoint:The Storeroom:S:0:70:0:6:false:0:gui.xaero_default:false:0:0:false\n"
                    + "waypoint:Mining Trip:T:" + (base.getX() - 3) + ":" + base.getY() + ":" + (base.getZ() - 3) + ":6:false:0:Mines:false:0:0:false\n");
            java.nio.file.Files.writeString(nether.resolve("waypoints.txt"), head + "waypoint:Nether Hub:N:10:70:10:6:false:0:gui.xaero_default:false:0:0:false\n");
            local.maidbrain.world.MapWaypoints.testRoot = root;
            local.maidbrain.world.MapWaypoints.testOwner = owner;
            local.maidbrain.world.MapWaypoints.reset();
            Places places = Places.get(server);
            List<String> names = places.all(owner).stream().map(Places.Place::name).toList();
            check("map waypoints (0.12.0): the map's normal, shown ones count as places (not hidden ones, not deaths), across dimensions",
                    names.containsAll(List.of("Map Gate", "Ridge:North", "Mining Trip", "Nether Hub")) && !names.contains("Hidden Spot") && !names.contains("Death"), names);
            Places.Place store = places.find(owner, "storeroom");
            check("map waypoints: a place marked by the household wins over a waypoint of the same name", store != null && !local.maidbrain.world.MapWaypoints.fromMap(store)
                    && store.pos().equals(ErrandSelfTest.store), store);
            Places.Place gate = places.find(owner, "map gate"), r = places.find(owner, "ridge:north"), hub = places.find(owner, "nether hub");
            check("map waypoints: found by name; one without a height gets the ground's; the nether's is in the nether",
                    gate != null && gate.pos().equals(gate2) && r != null && r.pos().getY() == y(ridge.getX(), ridge.getZ())
                            && hub != null && hub.dim().equals("minecraft:the_nether"), gate + " / " + r + " / " + hub);
            String list = WorldTools.list(remilia);
            check("map waypoints: in place_list, said to be from the map (with their set)", list.contains("Map Gate") && list.contains("from your master's map")
                    && list.contains("(set Mines)"), list);
            check("map waypoints: in her context's places, marked as on the map", WorldTools.placesLine(remilia, 40).contains("Map Gate (on the map, "),
                    WorldTools.placesLine(remilia, 40));
            String forget = WorldTools.forget(remilia, "map gate");
            check("map waypoints: place_forget leaves them (they're the map's)", forget.startsWith("\"Map Gate\" is a waypoint on your master's map")
                    && places.find(owner, "map gate") != null, forget);
            java.nio.file.Files.writeString(over.resolve("waypoints.txt"), head
                    + "waypoint:New Mark:N:" + gate2.getX() + ":" + gate2.getY() + ":" + gate2.getZ() + ":6:false:0:gui.xaero_default:false:0:0:false\n");
            local.maidbrain.world.MapWaypoints.reset();
            List<String> now = places.all(owner).stream().map(Places.Place::name).toList();
            check("map waypoints: what's on the map now (a new one there, a removed one gone)", now.contains("New Mark") && !now.contains("Map Gate"), now);
            check("map waypoints: Xaero's dimension folder names", "aether:the_aether".equals(local.maidbrain.world.MapWaypoints.dimension("dim%aether$the_aether"))
                    && "mod:a/b.".equals(local.maidbrain.world.MapWaypoints.dimension("dim%mod$a%b,")), local.maidbrain.world.MapWaypoints.dimension("dim%mod$a%b,"));
            local.maidbrain.world.MapWaypoints.testOwner = UUID.randomUUID();
            local.maidbrain.world.MapWaypoints.reset();
            check("map waypoints: only for the player whose map it is", places.find(owner, "new mark") == null, places.all(owner).size());
        } catch (java.io.IOException e) {
            check("map waypoints: test files written", false, e);
        } finally {
            local.maidbrain.world.MapWaypoints.testRoot = null;
            local.maidbrain.world.MapWaypoints.testOwner = null;
            local.maidbrain.world.MapWaypoints.reset();
        }
    }

    static void censusCheck() {
        var cmds = server.getCommands();
        var src = server.createCommandSourceStack();
        cmds.performPrefixedCommand(src, "maidbrain census start");
        level.playSound(null, base, net.minecraft.sounds.SoundEvents.BELL_BLOCK, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
        level.gameEvent(null, net.minecraft.world.level.gameevent.GameEvent.BLOCK_PLACE, base);
        level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, base,
                net.minecraft.world.level.block.Block.getId(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
        String peek = local.maidbrain.research.SoundCensus.peek();
        cmds.performPrefixedCommand(src, "maidbrain census stop");
        java.nio.file.Path logs = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("logs");
        String file = "";
        try (var files = java.nio.file.Files.list(logs)) {
            var newest = files.filter(f -> f.getFileName().toString().startsWith("maidbrain-census-")).max(java.util.Comparator.comparing(f -> f.getFileName().toString()));
            if (newest.isPresent()) file = java.nio.file.Files.readString(newest.get());
        } catch (java.io.IOException e) {
            file = e.toString();
        }
        check("sound census: counts the server's sounds, level events (a block broken, which) and game events, and writes its summary on stop",
                peek.contains("\tblock\tminecraft:block.bell.use") && peek.contains("\tminecraft:block_place")
                        && peek.contains("\t2001 particles_destroy_block\t-\tminecraft:stone") && file.contains("minecraft:block.bell.use")
                        && !local.maidbrain.research.SoundCensus.running(), peek);
    }

    // --- Remilia: follows her master -----------------------------------------------------------------------------

    static Script scriptA() {
        Script s = new Script();
        s.then("to the storeroom and back", 1600, () -> {
            last = WorldTools.goTo(remilia, "storeroom", "return", 0);
            check("go_to_place: on her way, with distance and way; she'll come back", last.startsWith("You're on your way to The Storeroom (48 blocks east). You'll come back to your master"),
                    last);
            BlockPos before = remilia.blockPosition();
            check("errand: no teleporting to her master meanwhile", !remilia.teleportToOwner(SelfTest.p) && remilia.blockPosition().equals(before), remilia.blockPosition());
        }, () -> {
            if (!areaChecked && remilia.getX() > base.getX() + 20 && remilia.getX() < base.getX() + 36) {
                areaChecked = true;
                ErrandTickets.Area area = ErrandTickets.get(server).of(remilia.getUUID());
                ChunkPos c = remilia.chunkPosition();
                check("errand: her loaded area moves with her (3x3 around her chunk, between the forced ends)",
                        area != null && area.chunk() == c.toLong() && level.isPositionEntityTicking(new BlockPos(c.getMinBlockX(), base.getY(), c.getMaxBlockZ() + 2)),
                        area + " at " + c);
                var st = local.maidbrain.server.MaidCommands.status(remilia);
                var entry = new local.maidbrain.net.Payloads.MaidEntry(remilia.getUUID(), remilia.getId(), remilia.getName(), 3f, "", false,
                        net.minecraft.resources.ResourceLocation.parse("maidbrain:direct"), st);
                var list = new local.maidbrain.net.Payloads.MaidList(List.of(entry), 0, 1, true, 128, List.of());
                check("errand: the screen's status carries what she's doing (and survives the network)", st.errand().startsWith("on her way to The Storeroom (")
                        && SelfTest.roundTrip(local.maidbrain.net.Payloads.MaidList.CODEC, list, server).equals(list), st.errand());
                check("errand: her own activity, and her context says so", remilia.getBrain().isActive(Errands.ERRAND.get())
                        && GameContextRegister.getContext(local.maidbrain.world.WorldContext.CATEGORY, remilia).get(2).startsWith("- Her errand: on her way to The Storeroom ("),
                        GameContextRegister.getContext(local.maidbrain.world.WorldContext.CATEGORY, remilia));
            }
            return Errands.get(remilia) == null;
        }, () -> {
            check("errand done: there and back, reported (and in her journal); loaded area released; her usual activity back",
                    lastText(remilia, "errand_done").equals("Went to The Storeroom and came back.") && remilia.distanceTo(SelfTest.p) < 5
                            && ErrandTickets.get(server).of(remilia.getUUID()) == null && !remilia.getBrain().isActive(Errands.ERRAND.get())
                            && Journal.entries(server, remilia.getUUID()).getLast().text().equals("Went to The Storeroom and came back."),
                    lastText(remilia, "errand_done") + " | " + remilia.distanceTo(SelfTest.p) + " | " + remilia.getBrain().getActiveNonCoreActivity());
            check("errand: the loaded area moved with her on the way", areaChecked, "checked");
            try {
                var prompt = local.maidbrain.report.ReportWording.class.getDeclaredMethod("prompt", ReportStore.Entry.class);
                prompt.setAccessible(true);
                String text = (String) prompt.invoke(null, reports(remilia, "errand_done").getLast());
                check("report wording: her words must stick to what the event says", text.contains("Went to The Storeroom and came back.")
                        && text.contains("The event above is exactly what happened: say nothing it doesn't, even where you expected more or said otherwise before.")
                        && text.endsWith("Give numbers only as the event gives them (earlier ones may be out of date), and don't add places or plans it doesn't name."), text);
            } catch (ReflectiveOperationException ex) {
                check("report wording: her words must stick to what the event says", false, ex);
            }
        });
        s.then("a stay at the storeroom", 900, () -> {
            last = WorldTools.goTo(remilia, "The storeroom", "stay", 1);
            check("go_to_place: to stay 1 hour", last.contains("You'll stay there 1 hour, then come back to your master."), last);
        }, () -> step(remilia) != null && step(remilia).type() == Errand.Type.WAIT, () -> {
            check("errand: arrival reported, with the time she stays until", lastText(remilia, "errand_arrived").matches("Arrived at The Storeroom; staying until \\d\\d:\\d\\d\\."),
                    lastText(remilia, "errand_arrived"));
        });
        s.then("waiting there", 200, () -> {}, () -> {
            Errand.Step w = step(remilia);
            return w != null && level.getGameTime() - Errands.get(remilia).stepStarted >= 60;
        }, () -> {
            check("errand: while she waits she stays put, and nothing is kept loaded", Math.sqrt(remilia.blockPosition().distSqr(store)) < 5
                    && ErrandTickets.get(server).of(remilia.getUUID()) == null && Errands.describe(remilia).startsWith("staying at The Storeroom until "),
                    remilia.blockPosition() + " | " + Errands.describe(remilia));
            SelfTest.advance(level, 1000);
        });
        s.then("back from the stay", 1600, () -> {}, () -> Errands.get(remilia) == null, () -> check("errand done: back after the stay, reported",
                lastText(remilia, "errand_done").equals("Back from The Storeroom after staying there.") && remilia.distanceTo(SelfTest.p) < 5, lastText(remilia, "errand_done")));
        s.then("cancel", 20, () -> {
            WorldTools.goTo(remilia, "storeroom", "return", 0);
        }, () -> remilia.getBrain().isActive(Errands.ERRAND.get()), () -> {
            int before = ReportStore.get(server).of(owner, remilia.getUUID()).size();
            String queued = WorldTools.goTo(remilia, "porch", "return", 0);
            check("go_to_place: while she's on an errand, the new one waits its turn (nothing replaced)",
                    queued.startsWith("You're busy with an errand now (on your way to The Storeroom (") && queued.contains("going to porch (") && queued.contains("waits its turn (1st in line)")
                            && Errands.get(remilia).what.equals("The Storeroom") && Errands.queue(remilia).size() == 1
                            && Errands.describe(remilia).endsWith("; waiting after it: go to porch") && Errands.doing(remilia).endsWith(", 1 more waiting"), queued);
            String next = WorldTools.cancel(remilia, "current");
            check("cancel_errand (current): stops this one; the waiting one starts", next.startsWith("You stopped: on your way to The Storeroom")
                    && next.endsWith("Next, as it was waiting: go to porch.") && Errands.get(remilia) != null && Errands.get(remilia).what.equals("porch")
                    && Errands.queue(remilia).isEmpty() && ReportStore.get(server).of(owner, remilia.getUUID()).size() == before, next);
            for (int i = 0; i < Errands.MAX_QUEUE; i++) WorldTools.goTo(remilia, "storeroom", "stay", i + 1); // 0.14.0: different stays (the same one twice is refused)
            String full = WorldTools.goTo(remilia, "storeroom", "stay", 6);
            check("go_to_place: at most 5 waiting", full.equals("You can't go: you already have 5 errands waiting.") && Errands.queue(remilia).size() == Errands.MAX_QUEUE, full);
            String c = WorldTools.cancel(remilia);
            check("cancel_errand (all): the waiting ones go too", c.contains("Also dropped what was waiting: go to The Storeroom, go to The Storeroom")
                    && Errands.queue(remilia).isEmpty(), c);
            check("cancel_errand: stops at once, quietly (her AI asked); back to her usual ways", c.startsWith("You stopped: on your way to porch")
                    && c.endsWith("(following your master).") && Errands.get(remilia) == null && ErrandTickets.get(server).of(remilia.getUUID()) == null
                    && ReportStore.get(server).of(owner, remilia.getUUID()).size() == before && !remilia.getBrain().isActive(Errands.ERRAND.get())
                    && WorldTools.cancel(remilia).equals("You have no errand to stop."), c);
        });
        s.then("made to sit", 40, () -> {
            WorldTools.goTo(remilia, "storeroom", "return", 0);
            remilia.setInSittingPose(true);
        }, () -> Errands.get(remilia) == null, () -> {
            check("errand: made to sit, she stops, and reports why; her journal has it in her own voice (\"Master\": no Owner Name set)",
                    lastText(remilia, "errand_cancelled").equals("Errand stopped (The Storeroom): her master made her sit.")
                            && Journal.entries(server, remilia.getUUID()).getLast().text().equals("Errand stopped (The Storeroom): Master made me sit."),
                    lastText(remilia, "errand_cancelled") + " | " + Journal.entries(server, remilia.getUUID()).getLast().text());
            String sitting = WorldTools.goTo(remilia, "storeroom", "return", 0);
            check("go_to_place: refused while she sits", sitting.startsWith("You can't go: you're sitting") && Errands.get(remilia) == null, sitting);
            remilia.setInSittingPose(false);
        });
        s.then("called away (teleported)", 40, () -> WorldTools.goTo(remilia, "cage", "return", 0), () -> {
            if (remilia.getBrain().isActive(Errands.ERRAND.get()) && remilia.distanceToSqr(store.getX(), store.getY(), store.getZ()) > 100) {
                remilia.teleportTo(store.getX() + 0.5, store.getY(), store.getZ() + 0.5); // as a Servant Bell would, elsewhere
            }
            return Errands.get(remilia) == null;
        }, () -> {
            check("errand: teleported away (a bell, a trumpet), she stops, and says why", lastText(remilia, "errand_cancelled").equals("Errand stopped (cage): she was called away."),
                    lastText(remilia, "errand_cancelled"));
            remilia.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        });
        s.then("stuck at a walled-in spot", 900, () -> {
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                for (int dy = 0; dy < 4; dy++) level.setBlock(cage.offset(dx, dy, dz), Blocks.GLASS.defaultBlockState(), 3);
            }
            Errands.PROGRESS_EVERY = 20;
            Errands.STUCK_LIMIT = 4;
            WorldTools.goTo(remilia, "cage", "return", 0);
        }, () -> Errands.get(remilia) == null, () -> {
            check("errand: no way there: she gives up and reports it", lastText(remilia, "errand_failed").startsWith("Errand failed (cage): she found no way to cage (stuck ")
                    && ErrandTickets.get(server).of(remilia.getUUID()) == null, lastText(remilia, "errand_failed"));
        });
        // 0.25.0: as Personality's Calm did on day 32 of the user's world: something keeps taking her path away, she plans
        // again and again and gets nowhere. Her report says how that step went.
        s.then("stuck at a walled-in spot, her path taken away again and again", 1200, () -> {
            Errands.PROGRESS_EVERY = 20;
            Errands.STUCK_LIMIT = 12;
            WorldTools.goTo(remilia, "cage", "return", 0);
        }, () -> {
            if (Errands.get(remilia) != null && level.getGameTime() % 15 == 0) {
                remilia.getNavigation().stop();
                remilia.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.PATH);
                remilia.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
            }
            return Errands.get(remilia) == null;
        }, () -> {
            String r = lastText(remilia, "errand_failed");
            check("errand (0.25.0): ... her report says how the step went: the time on it, the new plans, none longer than so many blocks",
                    r.startsWith("Errand failed (cage): she found no way to cage (stuck ") && r.matches("(?s).*\\. \\(\\d+ s on this step, \\d+ new plans(, none longer than \\d+ blocks?)?(, circling seen .*)?\\)$"), r);
            String j = Journal.entries(server, remilia.getUUID()).getLast().text();
            check("errand (0.25.0): ... her journal line has it too", j.contains(" s on this step, ") && j.contains(" new plans"), j);
            String b = local.maidbrain.outcomes.TrackRecord.forMessage(remilia, "Why couldn't you get to the cage?");
            check("errand (0.25.0): her track record: the cage, which the message names, first: reached none of her walks there, the last miss with how short",
                    b.startsWith("counted by Maid Brain, last 7 days; today is day ") && b.split("\n {2}- ")[1].matches("reaching: cage 0 of [2-9] \\(missed [2-9] times, last day \\d+, stuck \\d+ short\\).*"), b);
            check("errand (0.25.0): ... and her go_to_place errands, with the last failure's why", b.contains("\n  - errand go_to_place: ") && b.contains(": she found no way to cage"), b);
            // 0.25.1: her master's word on it, from the Mind tab
            var ev = local.maidbrain.mind.MindTrace.since(remilia.getUUID(), 0).stream()
                    .filter(x -> x.kind().equals("report") && x.note().equals("errand_failed") && x.text().startsWith("Errand failed (cage)")).toList();
            var report = ev.isEmpty() ? null : ev.getLast();
            List<com.google.gson.JsonObject> lines = local.maidbrain.outcomes.OutcomeFiles.read(server, remilia.getUUID());
            String id = report == null ? "" : report.outcome();
            boolean known = lines.stream().anyMatch(o -> (o.has("id") ? o.get("id").getAsString() : "").equals(id) && o.get("kind").getAsString().equals("errand")
                    && o.get("outcome").getAsString().equals("failed"));
            check("mind (0.25.1): her failed errand's report in her trace carries its line in the outcome log (for her master's mark)", id.startsWith("e-") && known, id);
            String r1 = local.maidbrain.mind.MindFeedback.mark(remilia, report == null ? -1 : report.seq(), "bad", "  the cage was walled in, ask me first\n");
            List<com.google.gson.JsonObject> after = local.maidbrain.outcomes.OutcomeFiles.read(server, remilia.getUUID());
            com.google.gson.JsonObject fb = after.getLast();
            check("mind (0.25.1): marked bad with a note: a feedback line on that errand (verdict, the note trimmed, by her master)", r1.equals("marked")
                    && fb.get("kind").getAsString().equals("feedback") && fb.get("on").getAsString().equals(id) && fb.get("verdict").getAsString().equals("bad")
                    && fb.get("note").getAsString().equals("the cage was walled in, ask me first") && fb.get("by").getAsString().equals("master")
                    && fb.get("what").getAsString().startsWith("Errand failed (cage)"), r1 + " " + fb);
            Journal.Entry je = Journal.entries(server, remilia.getUUID()).getLast();
            check("mind (0.25.1): ... in her journal, as told (importance 3 for bad); 0.25.2: the outcome not in quotes, the note as said",
                    je.kind().equals("told") && je.importance() == 3 && je.source().equals(Journal.SENSOR)
                    && je.text().matches("(\\S.*) marked it bad: Errand failed \\(cage\\).*[^.]\\. \\1 said: \"the cage was walled in, ask me first\"$"), je);
            var marked = local.maidbrain.mind.MindTrace.since(remilia.getUUID(), report == null ? 0 : report.seq()).stream().filter(x -> x.kind().equals("mark")).toList();
            check("mind (0.25.1): ... in her trace, in the report's flow, carrying the errand's line", !marked.isEmpty() && marked.getLast().outcome().equals(id)
                    && marked.getLast().raw().equals("bad") && report != null && marked.getLast().flow() == report.flow(), marked);
            check("mind (0.25.1): ... nothing for an event no longer kept, one with no outcome, or a verdict other than good or bad",
                    local.maidbrain.mind.MindFeedback.mark(remilia, -5, "good", "").equals("gone")
                            && local.maidbrain.mind.MindFeedback.mark(remilia, marked.isEmpty() ? -5 : marked.getLast().seq(), "good", "").equals("nothing to mark")
                            && local.maidbrain.mind.MindFeedback.mark(remilia, report == null ? -5 : report.seq(), "meh", "").equals("no such verdict")
                            && local.maidbrain.outcomes.OutcomeFiles.read(server, remilia.getUUID()).size() == after.size(), "");
            Errands.PROGRESS_EVERY = stuckEvery;
            Errands.STUCK_LIMIT = stuckLimit;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 0; dy < 4; dy++) {
                if (level.getBlockState(cage.offset(dx, dy, dz)).is(Blocks.GLASS)) level.removeBlock(cage.offset(dx, dy, dz), false);
            }
        });
        s.then("too long on the way", 20, () -> {
            WorldTools.goTo(remilia, "storeroom", "return", 0);
        }, () -> remilia.getBrain().isActive(Errands.ERRAND.get()), () -> SelfTest.advance(level, 10 * 1200 + 100));
        s.then("too long on the way (result)", 10, () -> {}, () -> Errands.get(remilia) == null, () -> check("errand: a walk over the time limit fails, and says so"
                        + " (0.25.0: with the time on the step)",
                lastText(remilia, "errand_failed").startsWith("Errand failed (The Storeroom): the way took too long (more than 10 minutes). (")
                        && lastText(remilia, "errand_failed").contains(" s on this step"), lastText(remilia, "errand_failed")));
        s.then("saved with her", 10, () -> {
            WorldTools.goTo(remilia, "storeroom", "stay", 3);
            WorldTools.goTo(remilia, "porch", "return", 0);
        }, () -> true, () -> {
            CompoundTag tag = remilia.saveWithoutId(new CompoundTag());
            EntityMaid copy = EntityMaid.TYPE.create(level);
            copy.load(tag);
            Errand e = Errands.get(copy);
            check("errand: saved with her (and what's waiting) and read back when she's loaded again", tag.getCompound("neoforge:attachments").contains("maidbrain:errand")
                    && e != null && e.kind.equals(WorldTools.GO) && e.steps.size() == 3 && e.what.equals("The Storeroom") && Errands.queue(copy).size() == 1
                    && Errands.queue(copy).getFirst().what.equals("porch"), tag.getCompound("neoforge:attachments").getAllKeys());
            EntityMaid old = EntityMaid.TYPE.create(level);
            old.setData(Errands.DATA.get(), Errands.get(remilia).save()); // as 0.9.0 saved it: the errand itself
            check("errand: one saved by 0.9.0 still reads", Errands.get(old) != null && Errands.get(old).what.equals("The Storeroom") && Errands.queue(old).isEmpty(), "ok");
        });
        s.then("a loaded area without its maid", 1300, () -> {
            WorldTools.cancel(remilia);
            ErrandTickets.get(server).hold(remilia); // as if her errand had ended without releasing it
        }, () -> {
            if (level.getGameTime() % 600 == 0) ErrandTickets.get(server).sweep(server);
            return ErrandTickets.get(server).of(remilia.getUUID()) == null;
        }, () -> check("errand: a loaded area whose maid has no errand is released by the sweep", true, "released"));
        s.then("two errands in one go", 2400, () -> {
            WorldTools.goTo(remilia, "storeroom", "return", 0);
            last = WorldTools.goTo(remilia, "gate", "return", 0);
            check("errands line up: the second waits its turn", last.contains("going to gate (") && last.contains("waits its turn (1st in line)"), last);
            var plan = local.maidbrain.mind.MindPlan.rows(remilia);
            check("Mind (0.13.0): her plan as a tree: the errand she's on (its first step now) and the one waiting; coming back skipped, as she goes straight on",
                    plan.size() == 2 && plan.get(0).state().equals("now") && plan.get(0).text().equals("Go to The Storeroom")
                            && plan.get(0).children().getFirst().state().equals("now") && plan.get(0).children().getFirst().text().equals("walk to The Storeroom")
                            && plan.get(0).children().getFirst().note().endsWith("east to go")
                            && plan.get(0).children().getLast().state().equals("skipped") && plan.get(0).children().getLast().note().equals("skipped: going straight on")
                            && plan.get(1).state().equals("waiting") && plan.get(1).note().equals("1st in line") && plan.get(1).children().getLast().state().equals("todo"),
                    plan);
            var ev = local.maidbrain.mind.MindTrace.since(remilia.getUUID(), 0);
            check("Mind: the trace has both errands, started and waiting", ev.size() >= 2 && ev.get(ev.size() - 2).text().equals("errand started: go to The Storeroom")
                    && ev.getLast().text().equals("errand waits its turn (1 in line): go to gate"), ev.stream().map(local.maidbrain.net.Payloads.MindEvent::text).toList());
            var state = local.maidbrain.mind.MindView.state(remilia, 0);
            check("Mind: her plan and trace survive the network", SelfTest.roundTrip(local.maidbrain.net.Payloads.MindState.CODEC, state, server).equals(state), state.plan().size());
        }, () -> {
            if (straightOnFrom < 0 && Errands.get(remilia) != null && Errands.get(remilia).what.equals("gate")) straightOnFrom = remilia.distanceTo(SelfTest.p);
            return Errands.get(remilia) == null;
        }, () -> {
            var done = reports(remilia, "errand_done");
            String first = done.size() < 2 ? "" : done.get(done.size() - 2).text().getString(), second = done.isEmpty() ? "" : done.getLast().text().getString();
            check("errands line up (0.12.1): from the first she goes straight on to the second, not back to her master first; the report says so",
                    straightOnFrom > 30 && first.equals("Went to The Storeroom; going straight on from there to the next errand (gate).")
                            && second.equals("Went to gate and came back.") && remilia.distanceTo(SelfTest.p) < 5,
                    straightOnFrom + " | " + first + " | " + second);
        });
        s.then("two errands to her master in one go (0.13.1)", 2400, () -> {
            WorldTools.goTo(remilia, "storeroom", "to_master", 0, false);
            last = WorldTools.goTo(remilia, "gate", "to_master", 0, false);
            check("to_master: she says she'll come to her master afterwards", last.contains("Then you'll come to your master, wherever they are by then, and tell them."), last);
            var plan = local.maidbrain.mind.MindPlan.rows(remilia);
            check("to_master in the plan: coming to her master is skipped while another errand waits", plan.size() == 2 && plan.get(0).children().stream()
                    .anyMatch(c -> c.text().equals("walk to you") && c.state().equals("skipped")), plan);
        }, () -> Errands.get(remilia) == null, () -> {
            var done = reports(remilia, "errand_done");
            String first = done.size() < 2 ? "" : done.get(done.size() - 2).text().getString(), second = done.isEmpty() ? "" : done.getLast().text().getString();
            check("to_master (0.13.1): from the first she goes straight on; after the last she comes to her master and tells them",
                    first.equals("Went to The Storeroom; going straight on from there to the next errand (gate).") && second.equals("Went to gate and came to you.")
                            && remilia.distanceTo(SelfTest.p) < 6, first + " | " + second + " | " + remilia.distanceTo(SelfTest.p));
        });
        // 0.24.1 (Planner): a walk back left out partway, as a second errand comes while she's on her way back, is flagged
        s.then("the walk back left out partway (0.24.1)", 2400, () -> WorldTools.goTo(remilia, "gate", "return", 0), () -> {
            Errand e = Errands.get(remilia);
            return e != null && e.step() != null && e.step().type() == Errand.Type.RETURN && remilia.blockPosition().distSqr(gate) > 64;
        }, () -> last = WorldTools.goTo(remilia, "storeroom", "return", 0));
        s.then("... she goes on to the storeroom; the walk back's line says it was left", 2400, () -> {}, () -> Errands.get(remilia) == null, () -> {
            local.maidbrain.outcomes.OutcomeFiles.flush();
            var lines = local.maidbrain.outcomes.OutcomeFiles.read(server, remilia.getUUID());
            com.google.gson.JsonObject back = null;
            for (var o : lines) // the walk back to the gate's errand (the storeroom's own walk back comes after it, whole)
                if (o.has("op") && o.get("op").getAsString().equals("return") && o.has("walk") && o.getAsJsonObject("walk").has("left")) back = o;
            var w = back == null ? null : back.getAsJsonObject("walk");
            check("outcome log (0.24.1): the walk back she left partway is done, with left and how far short", w != null && back.get("outcome").getAsString().equals("done")
                    && w.has("left") && w.get("left").getAsBoolean() && w.has("short") && w.get("short").getAsInt() > 0, back);
        });
        s.then("killed on the way", 20, () -> WorldTools.goTo(remilia, "storeroom", "return", 0), () -> remilia.getBrain().isActive(Errands.ERRAND.get()), () -> {
            int failedBefore = reports(remilia, "errand_failed").size();
            for (int i = 0; i < remilia.getMaidInv().getSlots(); i++) remilia.getMaidInv().setStackInSlot(i, ItemStack.EMPTY); // nothing for Flandre to pick up
            remilia.kill();
            check("errand: if she dies on the way, the errand ends quietly (her death is its own report) and the area is released",
                    reports(remilia, "errand_failed").size() == failedBefore && ErrandTickets.get(server).of(remilia.getUUID()) == null && Errands.get(remilia) == null,
                    reports(remilia, "errand_failed").size() + " vs " + failedBefore);
        });
        return s;
    }

    // --- Flandre: keeps a home area --------------------------------------------------------------------------------

    static Script scriptB() {
        Script s = new Script();
        s.then("to the gate and back home", 1800, () -> {
            last = WorldTools.goTo(flandre, "gate", "return", 0);
            check("go_to_place: from her home area; she'll come back home", last.contains("You'll come back home once you're there."), last);
            check("home area: on an errand, the gate counts as inside it (TLM's pathfinding lets her out)", flandre.isWithinRestriction(gate), "within");
        }, () -> Errands.get(flandre) == null, () -> {
            var sp = flandre.getSchedulePos();
            check("errand done: she left her home area, went to the gate and came back home; her home is kept as it was",
                    farthestFromHome > MaidRange.work() + 20 && Math.sqrt(flandre.blockPosition().distSqr(home)) < MaidRange.work()
                            && lastText(flandre, "errand_done").equals("Went to gate and came back.") && flandre.isHomeModeEnable()
                            && sp.getWorkPos().equals(home) && sp.isConfigured() && !flandre.isWithinRestriction(gate),
                    "farthest " + Math.round(farthestFromHome) + ", now " + flandre.blockPosition() + ", " + lastText(flandre, "errand_done") + ", work pos " + sp.getWorkPos());
        });
        s.after(() -> a.finished, "bread and apples brought to her master", 1800, () -> {
            SelfTest.p.getInventory().clearContent();
            SelfTest.p.moveTo(home.getX() + 0.5, home.getY(), home.getZ() - 26 + 0.5, 0, 0);
            // Refilled here: on the way to the gate she may have eaten some (a maid eats from her own inventory).
            flandre.getMaidInv().setStackInSlot(0, new ItemStack(Items.BREAD, 6));
            flandre.getMaidInv().setStackInSlot(1, new ItemStack(Items.APPLE, 2));
            last = WorldTools.give(flandre, List.of(new WorldTools.Want("bread", 2), new WorldTools.Want("apple", 1)));
            check("give_item: her master is too far: she brings it all in one trip, then goes back home",
                    last.matches("Your master is \\d+ blocks away; you're bringing your master 2 Bread and 1 Apple, then you'll go back home\\. Your master will hear when it's done\\."), last);
            String joined = WorldTools.give(flandre, "apple", 1);
            check("give_item: asked for more on the way, it goes along on the same trip", joined.equals("You're already on your way to your master with a hand-over; 1 Apple goes along "
                    + "(all of it now: 2 Bread, 1 Apple, 1 Apple).") && Errands.queue(flandre).isEmpty(), joined);
            String waits = WorldTools.goTo(flandre, "gate", "return", 0);
            check("go_to_place: after the hand-over, waiting its turn", waits.contains("going to gate (") && waits.contains("waits its turn (1st in line). You'll come back home"), waits);
            for (int i = 0; i < flandre.getMaidInv().getSlots(); i++) { // one apple gone before she gets there
                if (flandre.getMaidInv().getStackInSlot(i).is(Items.APPLE)) flandre.getMaidInv().getStackInSlot(i).shrink(1);
            }
        }, () -> !lastText(flandre, "errand_done").isEmpty() && lastText(flandre, "errand_done").startsWith("Brought"), () -> {
            check("errand done: brought what she still had (into the inventory) and said what was gone; her journal in her own voice, with her name for her master",
                    count(SelfTest.p, Items.BREAD) == 2 && count(SelfTest.p, Items.APPLE) == 1 && lastText(flandre, "errand_done").equals("Brought you 2 Bread and 1 Apple; 1 Apple was gone by then.")
                            && Journal.entries(server, flandre.getUUID()).getLast().text().equals("Brought Mistress 2 Bread and 1 Apple; 1 Apple was gone by then."),
                    count(SelfTest.p, Items.BREAD) + " bread, " + count(SelfTest.p, Items.APPLE) + " apples | " + lastText(flandre, "errand_done") + " | "
                            + Journal.entries(server, flandre.getUUID()).getLast().text());
            check("errand: the waiting one starts when the hand-over is done", Errands.get(flandre) != null && Errands.get(flandre).what.equals("gate"), Errands.describe(flandre));
        });
        s.then("then to the gate, as it waited", 1800, () -> {}, () -> Errands.get(flandre) == null, () -> check(
                "errand done: the waiting one too, and she's back home", lastText(flandre, "errand_done").equals("Went to gate and came back.")
                        && Math.sqrt(flandre.blockPosition().distSqr(home)) < MaidRange.work(), lastText(flandre, "errand_done") + " | " + flandre.blockPosition()));
        s.then("to her master from the gate, keeping a home area (0.13.1)", 2400, () -> {
            last = WorldTools.goTo(flandre, "gate", "to_master", 0, false);
            check("to_master, home area: she'll come to her master, stay near them a little, then go home",
                    last.contains("Then you'll come to your master, wherever they are by then, and tell them; you stay near them a little, then go home."), last);
        }, () -> Errands.get(flandre) != null && Errands.get(flandre).step() != null && Errands.get(flandre).step().type() == Errand.Type.ACCOMPANY, () -> {
            check("to_master, home area: she tells her master on reaching them, then stays near them (no second report when she goes home)",
                    lastText(flandre, "errand_done").equals("Went to gate and came to you.") && Errands.get(flandre).reported && flandre.distanceTo(SelfTest.p) < 6,
                    lastText(flandre, "errand_done") + " | " + flandre.distanceTo(SelfTest.p));
            WorldTools.cancel(flandre);
        });
        s.then("home mode switched off on the way", 40, () -> {
            WorldTools.goTo(flandre, "gate", "return", 0);
            WorldTools.goTo(flandre, "gate", "stay", 2);
        }, () -> {
            if (flandre.getBrain().isActive(Errands.ERRAND.get()) && flandre.isHomeModeEnable()) flandre.setHomeModeEnable(false);
            return Errands.get(flandre) == null;
        }, () -> check("errand: told to follow again, she stops, says why, and drops what was waiting", lastText(flandre, "errand_cancelled")
                .equals("Errand stopped (gate): her master told her to follow again; 1 more waiting after it dropped too.") && Errands.queue(flandre).isEmpty()
                && Journal.entries(server, flandre.getUUID()).getLast().text().equals("Errand stopped (gate): Mistress told me to follow again; 1 more waiting after it dropped too."),
                lastText(flandre, "errand_cancelled") + " | " + Journal.entries(server, flandre.getUUID()).getLast().text()));
        return s;
    }

    // --- Sakuya: containers at places, and coming when called (0.10.0) ---------------------------------------------

    static net.minecraft.world.level.block.entity.ChestBlockEntity chestAt(BlockPos p) {
        return (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(p);
    }

    static int countIn(net.neoforged.neoforge.items.IItemHandler h, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < h.getSlots(); i++) if (h.getStackInSlot(i).is(item)) n += h.getStackInSlot(i).getCount();
        return n;
    }

    static int countAt(BlockPos p, net.minecraft.world.item.Item item) {
        var h = local.maidbrain.world.Containers.handler(level, p);
        return h == null ? -1 : countIn(h, item);
    }

    static void setUpContainers() {
        var chestN = Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.NORTH);
        single = store.offset(3, 0, 3);
        dbl = store.offset(-3, 0, 2);
        barrel = store.offset(2, 0, -3);
        forge = base.offset(6, 0, -6);
        forgeChest = forge.offset(1, 0, 0);
        for (BlockPos p : List.of(single, dbl, dbl.east(), barrel, forgeChest)) { // from an earlier run in the same world: emptied first, so nothing drops
            if (level.getBlockEntity(p) instanceof net.minecraft.world.Container old) old.clearContent();
            level.removeBlock(p, false);
        }
        level.setBlock(single, chestN, 3);
        level.setBlock(dbl, chestN.setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT), 3);
        level.setBlock(dbl.east(), chestN.setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT), 3);
        level.setBlock(barrel, Blocks.BARREL.defaultBlockState(), 3);
        chestAt(single).setItem(0, new ItemStack(Items.BREAD, 12));
        chestAt(single).setItem(1, new ItemStack(Items.IRON_INGOT, 20));
        chestAt(single).setItem(2, new ItemStack(Items.IRON_NUGGET, 5));
        chestAt(dbl).setItem(0, new ItemStack(Items.WHEAT, 30));
        chestAt(dbl.east()).setItem(0, new ItemStack(Items.COBBLESTONE, 64));
        ((net.minecraft.world.level.block.entity.BarrelBlockEntity) level.getBlockEntity(barrel)).setItem(0, new ItemStack(Items.APPLE, 8));
        level.setBlock(forgeChest, chestN, 3);
        chestAt(forgeChest).setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        Places.get(server).mark(owner, new Places.Place("forge", "minecraft:overworld", forge, "", "test", 1));
        home2 = base.offset(-6, 0, 12);
        sakuya = aiMaid(base.offset(2, 0, 2), "Sakuya");
        sakuya.getMaidInv().setStackInSlot(0, new ItemStack(Items.BREAD, 4));
    }

    static Script scriptC() {
        Script s = new Script();
        s.then("containers: fetched for her master (an exact name, a loose one, a missing one)", 2600, () -> {
            setUpContainers();
            SelfTest.p.getInventory().clearContent();
            SelfTest.p.moveTo(base.getX() - 3 + 0.5, base.getY(), base.getZ() - 3 + 0.5, 0, 0);
            BlockPos probe = sakuya.blockPosition().south(3), wall = sakuya.blockPosition().south(2);
            level.setBlock(probe, Blocks.CHEST.defaultBlockState(), 3);
            level.setBlock(wall, Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(wall.above(), Blocks.STONE.defaultBlockState(), 3);
            boolean walled = local.maidbrain.world.Containers.canReach(level, sakuya, probe);
            level.removeBlock(wall, false);
            level.removeBlock(wall.above(), false);
            boolean open = local.maidbrain.world.Containers.canReach(level, sakuya, probe);
            level.removeBlock(probe, false);
            check("containers: she reaches into one only with nothing in between (not through a wall)", !walled && open, walled + " / " + open);
            List<BlockPos> found = local.maidbrain.world.Containers.at(level, store);
            check("containers: the ones at a place, a double chest once (3: chest, double chest, barrel)", found.size() == 3 && found.contains(single) && found.contains(barrel)
                    && (found.contains(dbl) || found.contains(dbl.east())), found);
            check("containers: an exact name resolves without looking (\"iron ingots\", \"bread\"), a loose one doesn't (\"iron\")",
                    MaidItems.resolveAny("iron ingots") == Items.IRON_INGOT && MaidItems.resolveAny("bread") == Items.BREAD && MaidItems.resolveAny("iron") == null,
                    MaidItems.resolveAny("iron"));
            var boat = new net.minecraft.world.entity.vehicle.Boat(level, sakuya.getX(), sakuya.getY(), sakuya.getZ());
            level.addFreshEntity(boat);
            sakuya.startRiding(boat, true);
            String inBoat = WorldTools.lookIn(sakuya, "storeroom");
            sakuya.stopRiding();
            boat.discard();
            check("errands (0.10.1): in a boat (any vehicle not TLM's own seat): refused, saying what she rides and to get off first",
                    inBoat.equals("You can't: you're riding Oak Boat; if your master wants you to go, get off first (get_off), then ask again.")
                            && Errands.get(sakuya) == null, inBoat);
            var boat2 = new net.minecraft.world.entity.vehicle.Boat(level, sakuya.getX(), sakuya.getY(), sakuya.getZ());
            level.addFreshEntity(boat2);
            sakuya.startRiding(boat2, true);
            boat2.setDeltaMovement(0.3, 0, 0);
            String moving = local.maidbrain.world.Riding.getOff(sakuya);
            boat2.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            boat2.xo = boat2.getX();
            boat2.yo = boat2.getY();
            boat2.zo = boat2.getZ();
            String still = local.maidbrain.world.Riding.getOff(sakuya);
            check("get_off (0.10.2): not while it moves; off it when it stands", moving.equals("The Oak Boat is moving; you stay on until it stops.")
                    && still.equals("You got off the Oak Boat.") && !sakuya.isPassenger(), moving + " / " + still);
            boat2.discard();
            BlockPos at = sakuya.blockPosition();
            var boat3 = new net.minecraft.world.entity.vehicle.Boat(level, sakuya.getX(), sakuya.getY() + 8, sakuya.getZ());
            boat3.setNoGravity(true);
            level.addFreshEntity(boat3);
            sakuya.startRiding(boat3, true);
            String high = local.maidbrain.world.Riding.getOff(sakuya);
            check("get_off: not where she'd drop far", high.equals("You'd drop more than 3 blocks getting off the Oak Boat here; you stay on until it's lower.")
                    && sakuya.isPassenger(), high);
            sakuya.stopRiding();
            boat3.discard();
            sakuya.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            check("get_off: nothing to get off", local.maidbrain.world.Riding.getOff(sakuya).equals("You're not riding anything."), local.maidbrain.world.Riding.getOff(sakuya));
            var seat = new com.github.tartaricacid.touhoulittlemaid.entity.item.EntitySit(level, sakuya.position(), "test", sakuya.blockPosition());
            level.addFreshEntity(seat);
            sakuya.startRiding(seat, true);
            boolean seated = sakuya.isPassenger();
            last = WorldTools.fetch(sakuya, "storeroom", List.of(new WorldTools.Want("bread", 5), new WorldTools.Want("iron", 3), new WorldTools.Want("gold ingot", 2)), "");
            check("errands (0.10.1): on TLM's own seat (a reading chair): she gets up herself and goes", seated && !sakuya.isPassenger()
                    && Errands.get(sakuya) != null, seated + " / " + sakuya.isPassenger());
            check("fetch_items: on her way; she hasn't looked in there before", last.startsWith("You're on your way to The Storeroom (")
                    && last.contains("You'll look through the containers there for 5 Bread, 3 \"iron\" and 2 Gold Ingot, bring it to your master. ")
                    && last.contains("You haven't looked into the containers there before."), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            String r = lastText(sakuya, "errand_done");
            check("fetch_items done: the bread brought; \"iron\" fits two kinds, so none (and she says which); no gold there",
                    r.equals("Brought you 5 Bread from The Storeroom. Not as asked: \"iron\" could be Iron Ingot (20) or Iron Nugget (5), so none of it (say which); no Gold Ingot there.")
                            && count(SelfTest.p, Items.BREAD) == 5 && countAt(single, Items.BREAD) == 7 && countAt(single, Items.IRON_INGOT) == 20
                            && Journal.entries(server, sakuya.getUUID()).getLast().text().startsWith("Brought Master 5 Bread from The Storeroom."), r + " | " + where());
            List<local.maidbrain.world.ContainerMemory.Seen> seen = local.maidbrain.world.ContainerMemory.at(sakuya, Places.get(server).find(owner, "storeroom"));
            String contents = WorldTools.contents(sakuya, "storeroom");
            check("place_contents: what she saw in the containers she opened (all three), with when", seen.size() == 3
                    && contents.startsWith("When you last looked (day ") && contents.contains("the 3 containers at The Storeroom held: ")
                    && contents.contains("64 Cobblestone") && contents.contains("30 Wheat") && contents.contains("7 Bread") && contents.contains("8 Apple"), contents);
            check("place_list: says when she looked into a place's containers", WorldTools.list(sakuya).contains("you looked into 3 containers there on day "), WorldTools.list(sakuya));
        });
        s.then("containers: from one place to another, by what she remembers", 2600, () -> {
            String ask = WorldTools.fetch(sakuya, "storeroom", List.of(new WorldTools.Want("iron", 3)), "");
            check("fetch_items: a loose name she's seen two kinds for there: she asks first, nothing starts",
                    ask.equals("Nothing to fetch: \"iron\" could be Iron Ingot [minecraft:iron_ingot] or Iron Nugget [minecraft:iron_nugget] (as you saw there); left out: ask your master which.")
                            && Errands.get(sakuya) == null, ask);
            last = WorldTools.fetch(sakuya, "storeroom", List.of(new WorldTools.Want("iron ingots", 3)), "forge");
            check("fetch_items: to another place; what she saw there last time is in the answer", last.contains("put it into the containers at forge")
                    && last.contains("When you last looked (day ") && last.contains("20 Iron Ingot"), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            String r = lastText(sakuya, "errand_done");
            check("fetch_items done: taken from the storeroom, put into the forge's chest (with the iron already there)",
                    r.equals("Took 3 Iron Ingot from The Storeroom to forge.") && countAt(single, Items.IRON_INGOT) == 17 && countAt(forgeChest, Items.IRON_INGOT) == 4
                            && ChestCount.of(sakuya, Items.IRON_INGOT) == 0, r + " | " + where());
        });
        s.then("containers: putting things away (like with like, the rest where there's room, food kept)", 2600, () -> {
            sakuya.getMaidInv().setStackInSlot(1, new ItemStack(Items.WHEAT, 10));
            sakuya.getMaidInv().setStackInSlot(2, new ItemStack(Items.COBBLESTONE, 3));
            sakuya.getMaidInv().setStackInSlot(3, new ItemStack(Items.OAK_PLANKS, 5));
            last = WorldTools.putAway(sakuya, "storeroom", List.of(), true);
            check("put_away: everything but food", last.startsWith("You're on your way to The Storeroom (") && last.contains("to put away everything but food"), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            String r = lastText(sakuya, "errand_done");
            var dh = local.maidbrain.world.Containers.handler(level, dbl);
            int planks = countAt(single, Items.OAK_PLANKS) + countIn(dh, Items.OAK_PLANKS) + countAt(barrel, Items.OAK_PLANKS);
            check("put_away done: wheat and cobblestone where they were, the planks where there was room, the bread kept",
                    r.startsWith("Put away ") && r.contains("10 Wheat") && r.contains("3 Cobblestone") && r.contains("5 Oak Planks") && r.endsWith(" at The Storeroom.")
                            && countIn(dh, Items.WHEAT) == 40 && countIn(dh, Items.COBBLESTONE) == 67 && planks == 5
                            && ChestCount.of(sakuya, Items.BREAD) > 0 && countAt(single, Items.BREAD) == 7 && ChestCount.of(sakuya, Items.WHEAT) == 0, r + " | planks " + planks + ", wheat " + countIn(dh, Items.WHEAT)
                            + ", cobble " + countIn(dh, Items.COBBLESTONE) + ", her bread " + ChestCount.of(sakuya, Items.BREAD) + ", her wheat " + ChestCount.of(sakuya, Items.WHEAT));
        });
        s.then("containers: looking in", 2000, () -> {
            last = WorldTools.lookIn(sakuya, "storeroom");
            check("look_in: on her way to look", last.contains("to look into its containers"), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            String r = lastText(sakuya, "errand_done");
            check("look_in done: what's there, reported", r.startsWith("Looked in the containers at The Storeroom: 3 containers: ") && r.contains("40 Wheat"), r);
        });
        s.then("containers: none at the place", 1600, () -> WorldTools.fetch(sakuya, "cage", List.of(new WorldTools.Want("bread", 1)), "keep"),
                () -> Errands.get(sakuya) == null, () -> check("fetch_items: no containers there: fails, and says so",
                        lastText(sakuya, "errand_failed").startsWith("Errand failed (1 Bread from cage): there are no containers at cage."), lastText(sakuya, "errand_failed")));
        s.then("come here: stay a while (home area)", 2400, () -> {
            sakuya.teleportTo(home2.getX() + 0.5, home2.getY(), home2.getZ() + 0.5);
            sakuya.getSchedulePos().load(SelfTest.schedulePos(home2, "minecraft:overworld", true), sakuya);
            sakuya.setHomeModeEnable(true);
            sakuya.getSchedulePos().restrictTo(sakuya);
            SelfTest.p.moveTo(home2.getX() + 0.5, home2.getY(), home2.getZ() - 34 + 0.5, 0, 0);
            last = WorldTools.comeHere(sakuya, "stay", 1);
            check("come_here: from her home area, to stay an hour", last.matches("You're coming to your master \\(\\d+ blocks away\\); you'll stay near them 1 hour, then go back home\\."), last);
        }, () -> step(sakuya) != null && step(sakuya).type() == Errand.Type.ACCOMPANY, () -> {
            check("come_here: arrived, reported with the time she stays until", lastText(sakuya, "errand_arrived").matches("Here with you; staying near you until \\d\\d:\\d\\d\\.")
                    && sakuya.distanceTo(SelfTest.p) < 5, lastText(sakuya, "errand_arrived") + " | " + sakuya.distanceTo(SelfTest.p));
            SelfTest.p.moveTo(SelfTest.p.getX() + 8, SelfTest.p.getY(), SelfTest.p.getZ(), 0, 0);
        });
        s.then("come here: walking along", 400, () -> {}, () -> sakuya.distanceTo(SelfTest.p) < 7 && level.getGameTime() - Errands.get(sakuya).stepStarted > 60, () -> {
            check("come_here: she keeps near her master while she stays", Errands.describe(sakuya).startsWith("staying near her master until "), Errands.describe(sakuya));
            SelfTest.advance(level, 1000);
        });
        s.then("come here: back home after", 2000, () -> {}, () -> Errands.get(sakuya) == null, () -> check("come_here done: back home, reported",
                lastText(sakuya, "errand_done").equals("Back home after staying near you.") && Math.sqrt(sakuya.blockPosition().distSqr(home2)) < MaidRange.work()
                        && sakuya.isHomeModeEnable(), lastText(sakuya, "errand_done") + " | " + sakuya.blockPosition()));
        // 0.24.3: in play, a put-away's walk back home (home mode) had none of her pathfinder's plans in the outcome log
        s.then("outcome log (0.24.3): a put-away from her home area; the walk home", 2600, () -> {
            sakuya.getMaidInv().setStackInSlot(2, new ItemStack(Items.COBBLESTONE, 2));
            last = WorldTools.putAway(sakuya, "storeroom", List.of(), true);
            masterShown = 0;
            masterWas = SelfTest.p.position();
        }, () -> {
            // 0.24.3 (Planner's stage 1): on her way home she sees her master 3 blocks off for a second (the test's master
            // is no entity her glances find, so the sighting is given to her as her sight would)
            Errand e = Errands.get(sakuya);
            if (e != null && e.step() != null && e.step().type() == Errand.Type.RETURN && masterShown < 20) {
                masterShown++;
                SelfTest.p.moveTo(sakuya.getX() + 3, sakuya.getY(), sakuya.getZ(), 0, 0); // where her track puts him: where he is
                local.maidbrain.senses.Tracks.saw(sakuya, new local.maidbrain.senses.Sight.Seen(SelfTest.p, sakuya.getOwnerUUID(), "MaidBrainTester", "someone", 3,
                        sakuya.position().add(3, 0, 0), local.maidbrain.senses.Sight.Where.CENTRE, true, false, false, null), level.getGameTime());
            }
            return e == null;
        }, () -> {
            SelfTest.p.moveTo(masterWas.x, masterWas.y, masterWas.z, 0, 0);
            local.maidbrain.outcomes.OutcomeFiles.flush();
            com.google.gson.JsonObject back = null, store = null;
            for (var o : local.maidbrain.outcomes.OutcomeFiles.read(server, sakuya.getUUID())) {
                if (o.has("op") && o.get("op").getAsString().equals("return")) back = o;
                if (o.has("op") && o.get("op").getAsString().equals("store")) store = o;
            }
            var w = back == null || !back.has("walk") ? null : back.getAsJsonObject("walk");
            check("outcome log (0.24.3): the walk home after a put-away has her pathfinder's plans and expected ticks",
                    w != null && w.has("expected") && back.getAsJsonObject("path").get("plans").getAsInt() > 0 && sakuya.isHomeModeEnable(), back);
            var m = back == null || !back.has("master") ? null : back.getAsJsonObject("master");
            check("outcome log (0.24.3): the walk home says she saw her master, for how long and how near; the put-away before it doesn't",
                    m != null && m.get("seen").getAsInt() >= 20 && m.get("nearest").getAsInt() == 3 && store != null && !store.has("master"), back + " | " + store);
        });
        s.then("come here: to follow", 2000, () -> {
            last = WorldTools.comeHere(sakuya, "follow", 0);
            check("come_here: to follow from now on", last.endsWith("then you'll follow them from now on (your home area is kept for later)."), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            check("come_here done: following now (home mode off, as the console's Follow), reported",
                    lastText(sakuya, "errand_done").equals("Came to you; following you from now on.") && !sakuya.isHomeModeEnable() && sakuya.distanceTo(SelfTest.p) < 6,
                    lastText(sakuya, "errand_done") + " | " + sakuya.isHomeModeEnable());
            check("come_here: already following and near: nothing to do", WorldTools.comeHere(sakuya, "stay", 0).startsWith("You're already following your master ("),
                    WorldTools.comeHere(sakuya, "stay", 0));
        });
        return s;
    }

    // --- Meiling and Sakuya: what she sees (0.11.0, roadmap step 8 layer 1) -----------------------------------------

    static BlockPos obs;
    static long dayBefore;
    static int masterShown;
    static net.minecraft.world.phys.Vec3 masterWas;

    static net.minecraft.world.entity.monster.Husk husk(BlockPos at) {
        var h = net.minecraft.world.entity.EntityType.HUSK.create(level);
        h.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        h.setNoAi(true);
        h.setSilent(true);
        h.setPersistenceRequired();
        level.addFreshEntity(h);
        return h;
    }

    static java.util.Optional<local.maidbrain.senses.Sight.Seen> seenOf(List<local.maidbrain.senses.Sight.Seen> seen, net.minecraft.world.entity.Entity e) {
        return seen.stream().filter(x -> x.entity() == e).findFirst();
    }

    static void fill(BlockPos from, BlockPos to, net.minecraft.world.level.block.state.BlockState st) {
        for (BlockPos p : BlockPos.betweenClosed(from, to)) level.setBlock(p, st, 3);
    }

    static Script scriptD() {
        Script s = new Script();
        float west = 90;
        s.then("sight: in front, behind, through a wall, glass and leaves, at the side, invisible, things on the ground", 20, () -> {
            obs = new BlockPos(bx + 2, y(bx + 2, bz - 16), bz - 16);
            fill(obs.offset(-22, 0, -7), obs.offset(5, 5, 7), Blocks.AIR.defaultBlockState()); // leftovers of an earlier run
            meiling = aiMaid(obs, "Meiling");
            meiling.setNoAi(true);
            var front = husk(obs.offset(-10, 0, 0));
            var behind = husk(obs.offset(4, 0, 0));
            var one = local.maidbrain.senses.Sight.glance(meiling, west, 0);
            check("sight: a Husk 10 blocks in front: seen and made out; one behind her: not seen", seenOf(one, front).map(x -> x.recognised()
                    && x.what().equals("a Husk") && x.where() == local.maidbrain.senses.Sight.Where.CENTRE).orElse(false) && seenOf(one, behind).isEmpty(), one);
            meiling.setYHeadRot(west);
            var round = local.maidbrain.senses.Sight.lookAround(meiling);
            check("sight: looking all round, the one behind her too", seenOf(round, front).isPresent() && seenOf(round, behind).isPresent()
                    && local.maidbrain.senses.Sight.describe(meiling, round, 12).contains("a Husk 4 blocks east"), local.maidbrain.senses.Sight.describe(meiling, round, 12));
            behind.discard();
            fill(obs.offset(-5, 0, -1), obs.offset(-5, 3, 1), Blocks.STONE.defaultBlockState());
            boolean wall = seenOf(local.maidbrain.senses.Sight.glance(meiling, west, 0), front).isPresent();
            fill(obs.offset(-5, 0, -1), obs.offset(-5, 3, 1), Blocks.GLASS.defaultBlockState());
            boolean glass = seenOf(local.maidbrain.senses.Sight.glance(meiling, west, 0), front).isPresent();
            fill(obs.offset(-5, 0, -1), obs.offset(-5, 3, 1), Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            boolean leaves = seenOf(local.maidbrain.senses.Sight.glance(meiling, west, 0), front).isPresent();
            fill(obs.offset(-5, 0, -1), obs.offset(-5, 3, 1), Blocks.AIR.defaultBlockState());
            check("sight: not through stone, through glass, not through leaves", !wall && glass && !leaves, wall + " / " + glass + " / " + leaves);
            var sideways = husk(obs.offset(-3, 0, -7));
            var side = local.maidbrain.senses.Sight.glance(meiling, west, 0);
            check("sight: at the side of her view (about 67°): noticed, not made out (\"someone\")", seenOf(side, sideways).map(x -> !x.recognised()
                    && x.where() == local.maidbrain.senses.Sight.Where.SIDE && x.what().equals("someone")).orElse(false), side);
            sideways.discard();
            front.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 600, 0, false, false));
            front.setInvisible(true); // the effect sets it at the mob's next tick
            boolean invisible = seenOf(local.maidbrain.senses.Sight.glance(meiling, west, 0), front).isPresent();
            front.discard();
            check("sight: an invisible Husk 10 blocks off: not seen", !invisible, invisible);
            var near = new net.minecraft.world.entity.item.ItemEntity(level, obs.getX() - 9.5, obs.getY() + 0.1, obs.getZ() + 0.5, new ItemStack(Items.BREAD, 3));
            var far = new net.minecraft.world.entity.item.ItemEntity(level, obs.getX() - 19.5, obs.getY() + 0.1, obs.getZ() + 0.5, new ItemStack(Items.BREAD, 3));
            for (var it : List.of(near, far)) {
                it.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                it.setPickUpDelay(32767);
                level.addFreshEntity(it);
            }
            var items = local.maidbrain.senses.Sight.glance(meiling, west, 0);
            check("sight: bread on the ground 10 blocks off: seen; 20 blocks off: too small to see", seenOf(items, near).map(x -> x.what().equals("Bread on the ground")).orElse(false)
                    && seenOf(items, far).isEmpty(), items);
            near.discard();
            far.discard();
        }, () -> true, () -> {});
        s.then("sight: by day under a roof", 20, () -> {
            fill(obs.offset(-14, 3, -4), obs.offset(-6, 3, 4), Blocks.STONE.defaultBlockState());
            husk(obs.offset(-10, 0, 0));
            dayBefore = level.getDayTime();
            level.setDayTime(6000);
        }, () -> level.getSkyDarken() == 0, () -> {
            var h = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, new net.minecraft.world.phys.AABB(obs.offset(-11, 0, -1).getCenter(), obs.offset(-9, 2, 1).getCenter())).getFirst();
            int light = local.maidbrain.senses.Sight.light(level, h.blockPosition().above());
            check("sight: a Husk under a roof by day (light " + light + "): seen", seenOf(local.maidbrain.senses.Sight.glance(meiling, west, 0), h).isPresent(), light);
            level.setDayTime(18000);
        });
        s.then("sight: by night under a roof", 40, () -> {}, () -> level.getSkyDarken() >= 10, () -> {
            var h = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, new net.minecraft.world.phys.AABB(obs.offset(-11, 0, -1).getCenter(), obs.offset(-9, 2, 1).getCenter())).getFirst();
            int light = local.maidbrain.senses.Sight.light(level, h.blockPosition().above());
            var night = local.maidbrain.senses.Sight.glance(meiling, west, 0);
            check("sight: the same Husk by night (light " + light + "): too dark to see at 10 blocks", light < 2 && seenOf(night, h).isEmpty(), light + " " + night);
            String report = local.maidbrain.senses.Sight.report(meiling, night);
            check("sight: her words say how dark it is", report.endsWith("(dark)") || report.endsWith("(dim light)"), report);
            h.discard();
            fill(obs.offset(-14, 3, -4), obs.offset(-6, 3, 4), Blocks.AIR.defaultBlockState());
            level.setDayTime(dayBefore);
        });
        s.then("look-around: an errand to look (one Husk in sight, one shut in a stone box)", 2400, () -> {
            BlockPos look = obs.offset(-2, 0, 0);
            Places.get(server).mark(owner, new Places.Place("lookout", "minecraft:overworld", look, "", "test", 1));
            husk(look.offset(-12, 0, 0));
            BlockPos boxed = look.offset(6, 0, -5);
            fill(boxed.offset(-1, 0, -1), boxed.offset(1, 3, 1), Blocks.STONE.defaultBlockState());
            level.setBlock(boxed, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(boxed.above(), Blocks.AIR.defaultBlockState(), 3);
            husk(boxed);
            sakuya.setHomeModeEnable(false);
            last = WorldTools.goTo(sakuya, "lookout", "return", 0, true);
            check("go_to_place with look_around: says she'll look", last.contains("You'll look all round when you get there."), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            String r = lastText(sakuya, "errand_done");
            check("look-around done: what she saw, reported; not the Husk shut in the box", r.startsWith("Went to lookout and came back. Looked around there: a Husk about ")
                    && r.contains(" blocks west")
                    && !r.contains("2 Husk") && r.contains("Meiling, a maid"), r);
            check("look_around (here, now): what she sees from where she stands", WorldTools.lookAroundNow(meiling).startsWith("You looked all round: "), WorldTools.lookAroundNow(meiling));
            for (var h : level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, new net.minecraft.world.phys.AABB(obs).inflate(30))) h.discard();
            BlockPos boxed = obs.offset(4, 0, -5);
            fill(boxed.offset(-1, 0, -1), boxed.offset(1, 3, 1), Blocks.AIR.defaultBlockState());
        });
        // 0.19.1: check_seen: a door she remembers open (seen an hour ago) is shut now; she goes, looks, and says so at once
        s.then("check_seen: the cherry door she remembers open is shut now", 2400, () -> {
            String none = WorldTools.checkSeen(sakuya, "unicorn", "");
            check("check_seen: nothing remembered by that name, no place: nowhere to go", none.startsWith("You don't remember seeing any \"unicorn\"")
                    && Errands.get(sakuya) == null, none);
            BlockPos door = obs.offset(-4, 0, 5);
            level.setBlock(door.below(), Blocks.STONE.defaultBlockState(), 3);
            net.minecraft.world.level.block.state.BlockState d = Blocks.CHERRY_DOOR.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.NORTH);
            level.setBlock(door, d.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 3);
            level.setBlock(door.above(), d.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
            local.maidbrain.senses.BlockMemory.seen(sakuya, "minecraft:overworld", door, d.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true),
                    local.maidbrain.senses.BlockKinds.of(Blocks.CHERRY_DOOR), level.getGameTime() - 1500);
            String rec = WorldTools.recallSeen(sakuya, "cherry door", "");
            check("recall_seen (0.19.1): a door seen over an hour ago may well have changed; check_seen offered", rec.contains("an open Cherry Door")
                    && rec.contains("may well have changed") && rec.contains("check_seen goes and looks"), rec);
            last = WorldTools.checkSeen(sakuya, "cherry door", "");
            check("check_seen: she sets off to the door she remembers", last.startsWith("You're on your way to check on the Cherry Door at "), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            String r = lastText(sakuya, "errand_done");
            List<ReportStore.Entry> done = reports(sakuya, "errand_done");
            check("check_seen: told at once what she found against what she remembered (the door shut now, open before), not told again on her way back",
                    r.startsWith("Checked on the Cherry Door at ") && r.contains("a shut Cherry Door (it was an open Cherry Door when she saw it ")
                            && r.endsWith("Coming back now.") && (done.size() < 2 || !done.get(done.size() - 2).text().getString().startsWith("Checked on the Cherry Door")), r);
            // 0.21.4: the report is in her master's words, her journal gets a short line (no "also in sight")
            String mine = local.maidbrain.journal.Journal.entries(level.getServer(), sakuya.getUUID()).stream().map(local.maidbrain.journal.Journal.Entry::text)
                    .filter(t -> t.startsWith("Checked on the Cherry Door")).reduce((x, y) -> y).orElse("");
            check("check_seen (0.21.4): told to her master as \"she\", not \"you\"; her journal: what she checked on, short, no subject",
                    !r.contains("you saw it") && !r.contains("your master") && mine.contains("a shut Cherry Door (was an open Cherry Door when seen ")
                            && !mine.contains("also in sight") && !mine.contains("Coming back") && !mine.contains(" you"), r + " || " + mine);
            String sightWords = "your master (Bob) 2 blocks north-west; a Husk 10 blocks east, coming at you; a Zombie about 15 blocks south, after your master; "
                    + "a Cow right by you (it hit you); a Bat 4 blocks north above you (good light)";
            String toMaster = local.maidbrain.senses.Sight.forMaster(sightWords);
            check("sight in a report (0.21.4): her master is \"you\", she is \"her\", good light left out",
                    toMaster.equals("you 2 blocks north-west; a Husk 10 blocks east, coming at her; a Zombie about 15 blocks south, after you; "
                            + "a Cow right by her (it hit her); a Bat 4 blocks north above her")
                            && local.maidbrain.senses.Sight.forMaster("a Husk 3 blocks east (dim light, rain)").equals("a Husk 3 blocks east (dim light, rain)")
                            && local.maidbrain.senses.Sight.forMaster("nothing living in sight (good light, rain)").equals("nothing living in sight (rain)"), toMaster);
            BlockPos door = obs.offset(-4, 0, 5);
            level.setBlock(door.above(), Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(door, Blocks.AIR.defaultBlockState(), 3);
        });
        // 0.21.5: lead_to: she walks ahead, waits for her master, goes on when they come, says when they're there; stops if they don't come
        BlockPos[] leadTo = new BlockPos[1];
        s.then("lead_to: her master stays behind: she waits for them", 600, () -> {
            WorldTools.cancel(sakuya, "all");
            sakuya.teleportTo(obs.getX() + 0.5, obs.getY(), obs.getZ() + 0.5);
            SelfTest.p.moveTo(obs.getX() + 1.5, obs.getY(), obs.getZ() + 1.5, 0, 0);
            leadTo[0] = new BlockPos(obs.getX() - 18, y(obs.getX() - 18, obs.getZ()), obs.getZ());
            Places.get(server).mark(owner, new Places.Place("lead spot", "minecraft:overworld", leadTo[0], "", "test", 1));
            last = WorldTools.leadTo(sakuya, "lead spot", "stay", 1);
            check("lead_to: she sets off, asked to tell her master to follow", last.startsWith("You're leading your master to lead spot (") && last.contains("Tell them to follow you"), last);
        }, () -> Errands.get(sakuya) != null && Errands.get(sakuya).leadPaused, () -> {
            double md = sakuya.distanceTo(SelfTest.p);
            check("lead_to: ten blocks or so ahead, she stops and waits for her master", md > Errands.LEAD_WAIT && md < Errands.LEAD_WAIT + 4
                    && Errands.doing(sakuya).contains("waiting for her master to catch up"), Math.round(md) + " | " + Errands.doing(sakuya));
        });
        s.then("lead_to: her master follows: she goes on and they arrive", 900, () -> {}, () -> {
            double dx = sakuya.getX() - leadTo[0].getX(), dz = sakuya.getZ() - leadTo[0].getZ(), d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            SelfTest.p.moveTo(sakuya.getX() + 3 * dx / d, sakuya.getY(), sakuya.getZ() + 3 * dz / d, 0, 0); // three blocks behind her
            return lastText(sakuya, "errand_done").startsWith("Led you to lead spot");
        }, () -> {
            Errand e = Errands.get(sakuya);
            check("lead_to: there, she says so (as news) and stays a while", lastText(sakuya, "errand_done").equals("Led you to lead spot.")
                    && sakuya.blockPosition().distSqr(leadTo[0]) <= 25 && e != null && e.step() != null && e.step().type() == Errand.Type.WAIT
                    && !local.maidbrain.report.ReportKinds.alarm("errand_done"), lastText(sakuya, "errand_done") + " | " + (e == null ? null : e.step()));
        });
        int[] doneBefore = new int[1];
        s.then("lead_to (0.21.7): an errand that ends where they arrive reports once", 600, () -> {
            WorldTools.cancel(sakuya, "all");
            sakuya.setHomeModeEnable(false); // following: nothing comes after the lead
            SelfTest.p.moveTo(sakuya.getX() + 2, sakuya.getY(), sakuya.getZ(), 0, 0);
            doneBefore[0] = reports(sakuya, "errand_done").size();
            last = WorldTools.leadTo(sakuya, (sakuya.getBlockX() - 6) + " " + sakuya.getBlockY() + " " + sakuya.getBlockZ(), "", 0);
        }, () -> {
            SelfTest.p.moveTo(sakuya.getX() + 2, sakuya.getY(), sakuya.getZ(), 0, 0);
            return Errands.get(sakuya) == null;
        }, () -> {
            List<String> after = reports(sakuya, "errand_done").stream().skip(doneBefore[0]).map(x -> x.text().getString()).toList();
            check("lead_to (0.21.7): ... \"Led you to …\" only, no generic \"Errand done\" before it", after.size() == 1 && after.getFirst().startsWith("Led you to "),
                    last + " | " + after);
            sakuya.setHomeModeEnable(true);
        });
        s.then("lead_to: her master doesn't follow: she stops after a while", 600, () -> {
            WorldTools.cancel(sakuya, "all");
            Errands.LEAD_GIVE_UP = 60;
            SelfTest.p.moveTo(sakuya.getX() + 16, sakuya.getY(), sakuya.getZ(), 0, 0);
            last = WorldTools.leadTo(sakuya, obs.getX() + " " + obs.getY() + " " + obs.getZ(), "return", 0);
            check("lead_to: to coordinates", last.startsWith("You're leading your master to " + obs.getX() + ", " + obs.getY() + ", " + obs.getZ()), last);
        }, () -> Errands.get(sakuya) == null, () -> {
            Errands.LEAD_GIVE_UP = 1200;
            String r = lastText(sakuya, "errand_cancelled");
            check("lead_to: stopped (news, not an alarm): her master stopped following", r.contains("you stopped following her") && reports(sakuya, "errand_failed").stream()
                    .noneMatch(x -> x.text().getString().contains(obs.getX() + ", " + obs.getY())), r);
            Places.get(server).remove(owner, "lead spot");
            SelfTest.p.moveTo(base.getX() - 3 + 0.5, base.getY(), base.getZ() - 3 + 0.5, 0, 0);
        });
        return s;
    }

    // --- Momiji: getting to safety, and reports she can act on (0.14.0) ---------------------------------------------

    static EntityMaid momiji;
    static BlockPos mStart, bunker;
    static List<Entity> husks = new ArrayList<>();
    static int watched;
    static boolean everTarget, everWork, everPanic;
    static java.util.function.Function<EntityMaid, net.minecraft.world.entity.LivingEntity> masterBefore;
    static BlockPos sitAt;
    static int doneBefore;

    static net.minecraft.world.entity.monster.Husk tHusk(BlockPos at) {
        var h = husk(at);
        h.setInvulnerable(true); // her sword mustn't end the fight before the test does
        husks.add(h);
        return h;
    }

    static void clearHusks() {
        husks.forEach(Entity::discard);
        husks.clear();
    }

    static float max() {
        return momiji.getMaxHealth();
    }

    /**
     * 0.25.3: her health when she decided to fall back, as words match it: set to 30 %, or a point more when she healed
     * one before Safety's next look (a full run of 0.25.3 had 7/20 for 6/20 in three checks; she regenerates).
     */
    static String hurt() {
        int at = (int) Math.ceil(max() * 0.3f), of = (int) Math.ceil(max());
        return "(" + at + "|" + (at + 1) + ")/" + of;
    }

    static String hp(float share) {
        return (int) Math.ceil(max() * share) + "/" + (int) Math.ceil(max());
    }

    static Places.Place bunkerPlace() {
        return Places.get(server).find(owner, "bunker");
    }

    static Script scriptE() {
        Script s = new Script();
        var attack = net.minecraft.resources.ResourceLocation.parse("touhou_little_maid:attack");
        var idle = net.minecraft.resources.ResourceLocation.parse("touhou_little_maid:idle");
        s.then("safety: safe places, danger, where to (no walking)", 20, () -> {
            String dim = "minecraft:overworld";
            mStart = new BlockPos(bx - 2, y(bx - 2, bz - 16), bz - 16);
            bunker = new BlockPos(bx - 18, y(bx - 18, bz - 6), bz - 6);
            momiji = aiMaid(mStart, "Momiji");
            Places places = Places.get(server);
            places.mark(owner, new Places.Place("bunker", dim, bunker, "", "test", 1));
            places.mark(owner, new Places.Place("east field", dim, store.offset(-6, 0, -10), "", "test", 1));
            places.mark(owner, new Places.Place("west field", dim, store.offset(-12, 0, -10), "", "test", 1));
            String r = WorldTools.safe(momiji, "bunker", true);
            check("place_safe: the bunker is a safe place now", r.startsWith("\"bunker\" is a safe place now") && places.isSafe(owner, bunkerPlace())
                    && r.contains("safe places: bunker."), r);
            check("place_safe: again: already one", WorldTools.safe(momiji, "bunker", true).startsWith("\"bunker\" already is a safe place."), WorldTools.safe(momiji, "bunker", true));
            check("place_safe: an unknown place", WorldTools.safe(momiji, "nowhere at all", true).startsWith("No place called"), WorldTools.safe(momiji, "nowhere at all", true));
            String list = WorldTools.list(momiji), line = WorldTools.placesLine(momiji, 40);
            check("place_list and her context say which places are safe", list.contains("bunker: ") && list.contains("; a safe place;")
                    && line.contains("bunker (safe place, ") && !line.contains("east field (safe"), line);
            Places loaded = Places.load(places.save(new CompoundTag(), server.registryAccess()), server.registryAccess());
            check("safe places: saved and loaded", loaded.isSafe(owner, bunkerPlace()) && !loaded.isSafe(owner, places.find(owner, "east field")), "safe");
            places.mark(owner, new Places.Place("old shed", dim, bunker.offset(2, 0, 2), "", "test", 1));
            WorldTools.safe(momiji, "old shed", true);
            WorldTools.forget(momiji, "old shed");
            places.mark(owner, new Places.Place("old shed", dim, bunker.offset(2, 0, 2), "", "test", 1));
            check("safe places: forgetting a place forgets that it was safe (marked again: not safe)", !places.isSafe(owner, places.find(owner, "old shed")), "old shed");
            WorldTools.forget(momiji, "old shed");

            momiji.setHealth(max());
            check("danger: none with no threat near", local.maidbrain.world.Safety.danger(momiji) == null, "-");
            tHusk(mStart.offset(-6, 0, 0));
            check("danger: none at full health with a Husk near", local.maidbrain.world.Safety.danger(momiji) == null, "-");
            momiji.setHealth(max() * 0.3f);
            var d1 = local.maidbrain.world.Safety.danger(momiji);
            check("danger: badly hurt (30%) with a Husk near", d1 != null && !d1.outmatched() && d1.threats().size() == 1, d1);
            momiji.setHealth(max() * 0.55f);
            check("danger: none at 55% with one Husk", local.maidbrain.world.Safety.danger(momiji) == null, "-");
            for (int i = 0; i < 3; i++) tHusk(mStart.offset(-4, 0, 3 - 2 * i));
            var d2 = local.maidbrain.world.Safety.danger(momiji);
            check("danger: outmatched at 55% by 4 Husks", d2 != null && d2.outmatched() && d2.threats().size() == 4, d2);
            while (husks.size() > 1) husks.removeLast().discard();
            momiji.setHealth(max() * 0.3f);
            check("where to: the nearest safe place (the bunker)", local.maidbrain.world.Safety.destination(momiji).equals("place bunker"),
                    local.maidbrain.world.Safety.destination(momiji));
            var atBunker = tHusk(bunker.offset(3, 0, 0));
            check("where to: danger at the bunker too: her master (she follows)", local.maidbrain.world.Safety.destination(momiji).equals("master"),
                    local.maidbrain.world.Safety.destination(momiji));
            atBunker.discard();
            husks.remove(atBunker);
            MaidBrainConfig.SAFETY_MAX_DISTANCE.set(8);
            SelfTest.p.moveTo(mStart.getX() + 60.5, mStart.getY(), mStart.getZ() + 0.5, 0, 0);
            check("where to: a safe place too far off doesn't count, nor her master that far (0.14.1): away", local.maidbrain.world.Safety.destination(momiji).equals("away"),
                    local.maidbrain.world.Safety.destination(momiji));
            SelfTest.p.moveTo(mStart.getX() + 4.5, mStart.getY(), mStart.getZ() + 0.5, 0, 0);
            check("where to: a safe place too far off doesn't count; her master near enough: her master", local.maidbrain.world.Safety.destination(momiji).equals("master"),
                    local.maidbrain.world.Safety.destination(momiji));
            SelfTest.p.moveTo(base.getX() - 3 + 0.5, base.getY(), base.getZ() - 3 + 0.5, 0, 0);
            MaidBrainConfig.SAFETY_MAX_DISTANCE.set(256);
            places.setSafe(owner, bunkerPlace(), false);
            momiji.getSchedulePos().load(SelfTest.schedulePos(mStart.offset(-30, 0, 8), "minecraft:overworld", true), momiji);
            momiji.setHomeModeEnable(true);
            check("where to: no safe place, home area: home", local.maidbrain.world.Safety.destination(momiji).equals("home"),
                    local.maidbrain.world.Safety.destination(momiji));
            momiji.getSchedulePos().load(SelfTest.schedulePos(mStart, "minecraft:overworld", true), momiji);
            check("where to: danger at home too: away", local.maidbrain.world.Safety.destination(momiji).equals("away"),
                    local.maidbrain.world.Safety.destination(momiji));
            momiji.setHomeModeEnable(false);
            places.setSafe(owner, bunkerPlace(), true);
            momiji.setLeashedTo(SelfTest.p, false);
            local.maidbrain.world.Safety.tryNow(momiji);
            check("safety: not on a lead (TLM's brain doesn't move her then)", momiji.isLeashed() && !local.maidbrain.world.Safety.retreating(momiji), Errands.describe(momiji));
            momiji.dropLeash(false, false);
            momiji.setHealth(max());
        }, () -> true, () -> {});
        s.then("safety: a fight (TLM's melee task, a sword, a Husk): she takes it on", 300, () -> {
            momiji.setTask(com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(attack).orElseThrow());
            momiji.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        }, () -> momiji.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET), () -> {
            check("fight: her task set the Husk as her target", momiji.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET)
                    .map(t -> t == husks.getFirst()).orElse(false), "target");
            momiji.setHealth(max() * 0.3f);
        });
        s.then("safety: badly hurt in the fight: she falls back to the bunker", 100, () -> {}, () -> local.maidbrain.world.Safety.retreating(momiji), () -> {
            Errand e = Errands.get(momiji);
            check("safety: falling back to the bunker: walk there, then recover", e.what.equals("bunker") && e.steps.size() == 2
                    && e.steps.get(0).type() == Errand.Type.GO_TO && e.steps.get(1).type() == Errand.Type.RECOVER
                    && e.safetyWhy.matches("badly hurt \\(" + hurt() + "\\), by Husk"), e.what + " " + e.steps + " " + e.safetyWhy);
            var brain = momiji.getBrain();
            check("safety: the errand's activity on (not work)", brain.isActive(Errands.ERRAND.get()) && !brain.isActive(net.minecraft.world.entity.schedule.Activity.WORK),
                    brain.getActiveActivities());
            String r = lastText(momiji, "safety");
            check("safety: her master is told at once", r.matches("Falling back to bunker \\(.*\\): badly hurt \\(" + hurt() + "\\), by Husk\\."), r);
        });
        // 0.17.4: within a few ticks, not in the same one: TLM's melee sensor can set the Husk again in the tick she
        // turns to go (seen once, 2026-11-24), and Safety drops it on the next
        s.then("safety: her target dropped", 10, () -> {},
                () -> !momiji.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET), () -> {
                    check("safety: her target dropped", true, "");
                    watched = 0;
                });
        s.then("safety: on her way her combat task doesn't take her back", 60, () -> {}, () -> {
            var brain = momiji.getBrain();
            everTarget |= brain.hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
            everWork |= brain.isActive(net.minecraft.world.entity.schedule.Activity.WORK);
            everPanic |= brain.isActive(net.minecraft.world.entity.schedule.Activity.PANIC);
            return ++watched >= 40;
        }, () -> check("safety: 40 ticks with the Husk still near: no target, no work activity, no panic", !everTarget && !everWork && !everPanic,
                everTarget + " / " + everWork + " / " + everPanic));
        s.then("safety: she gets to the bunker and recovers there", 1200, () -> {}, () -> {
            Errand.Step st = step(momiji);
            return st != null && st.type() == Errand.Type.RECOVER;
        }, () -> {
            check("safety: at the bunker", momiji.blockPosition().distSqr(bunker) <= 16, momiji.blockPosition().toShortString());
            check("safety: her context says she's recovering there", Errands.describe(momiji).startsWith("recovering at bunker ("), Errands.describe(momiji));
            clearHusks();
            momiji.setHealth(max() * 0.9f);
        });
        s.then("safety: recovered: she reports and goes back to her usual ways", 100, () -> {}, () -> Errands.get(momiji) == null, () -> {
            String r = lastText(momiji, "errand_done");
            check("safety: the report", r.matches("Got to safety \\(bunker\\): badly hurt \\(" + hurt() + "\\), by Husk; recovered, " + hp(0.9f) + " health now\\."), r);
            check("safety: her task is still the melee task", momiji.getTask().getUid().equals(attack), momiji.getTask().getUid());
            tHusk(momiji.blockPosition().offset(-5, 0, 0));
            momiji.setHealth(max() * 0.3f);
            local.maidbrain.world.Safety.tryNow(momiji);
            check("safety: right after one, not again on her own (cooldown)", !local.maidbrain.world.Safety.retreating(momiji), Errands.describe(momiji));
            local.maidbrain.world.Safety.resetCooldowns();
            local.maidbrain.world.Safety.tryNow(momiji);
            Errand again = Errands.get(momiji);
            check("safety: after it: falls back again; the bunker has a Husk near now, so to her master", again != null && again.what.equals("her master")
                    && again.step().type() == Errand.Type.GO_TO_MASTER, again == null ? "-" : again.what);
            Errands.cancel(momiji, true);
            clearHusks();
            momiji.setHealth(max());
            momiji.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            momiji.setTask(com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(idle).orElseThrow());
        });
        s.then("safety: get_to_safety drops her errands; no panic while she falls back", 20, () -> {
            local.maidbrain.world.Safety.resetCooldowns();
            WorldTools.goTo(momiji, "east field", "return", 0);
            WorldTools.goTo(momiji, "west field", "return", 0);
            boolean panicBefore = com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidPanicTask.canPanic(momiji);
            int safetyReports = reports(momiji, "safety").size();
            String t = WorldTools.getToSafety(momiji, "");
            Errand e = Errands.get(momiji);
            check("get_to_safety: to the nearest safe place, her errands dropped", t.startsWith("You're falling back to bunker (") && t.endsWith("Dropped for it: go to east field, go to west field.")
                    && e != null && WorldTools.SAFETY.equals(e.kind) && e.dropped.equals(List.of("go to east field", "go to west field")) && Errands.queue(momiji).isEmpty(), t);
            check("get_to_safety: sent there she stays a while (walk, an hour, recover); no 'falling back' line (her master sent her)", e.steps.size() == 3
                    && e.steps.get(1).type() == Errand.Type.WAIT && e.steps.get(2).type() == Errand.Type.RECOVER && reports(momiji, "safety").size() == safetyReports, e.steps);
            check("panic: TLM's panic allowed for her idle task, but not while she falls back", panicBefore
                    && !com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidPanicTask.canPanic(momiji), panicBefore);
            check("get_to_safety: not twice", WorldTools.getToSafety(momiji, "").startsWith("You're already falling back"), WorldTools.getToSafety(momiji, ""));
            Errands.cancel(momiji, true);
            check("panic: allowed again after", com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidPanicTask.canPanic(momiji), "-");
            check("get_to_safety: an unknown place", WorldTools.getToSafety(momiji, "nowhere at all").startsWith("No place called"), WorldTools.getToSafety(momiji, "nowhere at all"));
        }, () -> true, () -> {});
        s.then("safety: nowhere safe (no safe place, no master about): she runs from the danger", 300, () -> {
            local.maidbrain.world.Safety.resetCooldowns();
            Places.get(server).setSafe(owner, bunkerPlace(), false);
            masterBefore = Errands.masterOf;
            Errands.masterOf = m -> m == momiji ? null : masterBefore.apply(m);
            momiji.setHealth(max() * 0.3f);
            tHusk(momiji.blockPosition().offset(-3, 0, 0));
            local.maidbrain.world.Safety.tryNow(momiji);
            Errand e = Errands.get(momiji);
            check("safety: away from the danger: run, then recover", e != null && e.what.equals("away from the danger") && e.step().type() == Errand.Type.FLEE, e == null ? "-" : e.steps);
        }, () -> {
            Errand.Step st = step(momiji);
            return st != null && st.type() == Errand.Type.RECOVER;
        }, () -> {
            double dist = momiji.distanceTo(husks.getFirst());
            check("safety: she ran (more than 10 blocks from the Husk now)", dist > 10, Math.round(dist));
            clearHusks();
            momiji.setHealth(max());
        });
        s.then("safety: recovered where she ran to", 100, () -> {}, () -> Errands.get(momiji) == null, () -> {
            String r = lastText(momiji, "errand_done");
            check("safety: the report (away from the danger)", r.matches("Got to safety \\(away from the danger\\): badly hurt \\(" + hurt() + "\\), by Husk; recovered, .*"), r);
            Errands.masterOf = masterBefore;
            Places.get(server).setSafe(owner, bunkerPlace(), true);
        });
        // 0.14.1: sitting, asleep, riding: she gets up for it; one her master had sit sits down again where she sat.
        s.then("safety (0.14.1): sitting: she gets up and falls back", 20, () -> {
            local.maidbrain.world.Safety.resetCooldowns();
            sitAt = mStart;
            momiji.moveTo(sitAt.getX() + 0.5, sitAt.getY(), sitAt.getZ() + 0.5, 90, 0);
            momiji.setYHeadRot(90);
            momiji.setYBodyRot(90);
            momiji.setInSittingPose(true);
            momiji.setHealth(max() * 0.3f);
            tHusk(sitAt.offset(-3, 0, 0));
            int before = reports(momiji, "safety").size();
            local.maidbrain.world.Safety.tryNow(momiji);
            Errand e = Errands.get(momiji);
            check("sitting: she falls back, on her feet now", e != null && WorldTools.SAFETY.equals(e.kind) && !momiji.isMaidInSittingPose() && e.what.equals("bunker"),
                    (e == null ? "-" : e.what) + " sitting " + momiji.isMaidInSittingPose());
            check("sitting: where she sat kept for afterwards", e != null && "sat".equals(e.up) && e.sitBack != null && e.sitBack.type() == Errand.Type.SIT
                    && sitAt.equals(e.sitBack.pos()) && e.sitBack.count() == 90, e == null ? "-" : e.up + " " + e.sitBack);
            String r = lastText(momiji, "safety");
            check("sitting: her master is told she got up", reports(momiji, "safety").size() == before + 1
                    && r.endsWith(" Got up for it (she was sitting); once it's over she goes back to where she sat and sits down again."), r);
        }, () -> true, () -> {});
        s.then("safety (0.14.1): sitting: at the bunker she recovers", 900, () -> {}, () -> {
            Errand.Step st = step(momiji);
            return st != null && st.type() == Errand.Type.RECOVER && momiji.blockPosition().distSqr(bunker) <= 16;
        }, () -> {
            doneBefore = reports(momiji, "errand_done").size();
            momiji.setHealth(max());
        });
        s.then("safety (0.14.1): sitting: recovered; danger still where she sat, so she waits", 200, () -> {},
                () -> Errands.get(momiji) != null && WorldTools.SIT_BACK.equals(Errands.get(momiji).kind), () -> {
            String r = lastText(momiji, "errand_done");
            check("sitting: the report says she goes back to sit down", reports(momiji, "errand_done").size() == doneBefore + 1
                    && r.startsWith("Got to safety (bunker): ") && r.endsWith(" Going back to where she sat, to sit down again."), r);
            doneBefore = reports(momiji, "errand_done").size();
        });
        s.then("safety (0.14.1): sitting: waits while the Husk is there", 80, () -> watched = 0, () -> ++watched >= 40, () -> {
            String d = Errands.describe(momiji);
            check("sitting: waiting at the bunker for the danger to clear", momiji.blockPosition().distSqr(bunker) <= 25 && d.startsWith("waiting for the danger to clear"),
                    momiji.blockPosition().toShortString() + " " + d);
            clearHusks();
        });
        s.then("safety (0.14.1): sitting: the Husk gone, she goes back and sits down again", 900, () -> {}, () -> Errands.get(momiji) == null, () -> {
            double off = Math.sqrt(Math.pow(momiji.getX() - (sitAt.getX() + 0.5), 2) + Math.pow(momiji.getZ() - (sitAt.getZ() + 0.5), 2));
            check("sitting: sitting again, on her spot, facing the way she did", momiji.isMaidInSittingPose() && off < 0.6 && Math.abs(net.minecraft.util.Mth.wrapDegrees(momiji.getYRot() - 90)) < 2,
                    "sitting " + momiji.isMaidInSittingPose() + ", " + Math.round(off * 100) / 100.0 + " off, yaw " + Math.round(momiji.getYRot()));
            check("sitting: nothing more to report (back on her spot)", reports(momiji, "errand_done").size() == doneBefore, lastText(momiji, "errand_done"));
        });
        s.then("safety (0.14.1): a new retreat keeps her way back; one she can't make she sits down where she is", 40, () -> {
            local.maidbrain.world.Safety.resetCooldowns();
            momiji.setInSittingPose(false);
            String dim = "minecraft:overworld";
            Errands.submit(momiji, new Errand(WorldTools.SIT_BACK, "where she sat",
                    new ArrayList<>(List.of(new Errand.Step(Errand.Type.SIT, dim, sitAt.offset(30, 0, 0), "where she sat", "", 45, 0))), server.overworld().getGameTime(), false));
            momiji.setHealth(max() * 0.3f);
            tHusk(momiji.blockPosition().offset(-3, 0, 0));
            local.maidbrain.world.Safety.tryNow(momiji);
            Errand e = Errands.get(momiji);
            check("on her way back, hurt: she falls back, the way back kept (not dropped)", e != null && WorldTools.SAFETY.equals(e.kind) && e.dropped.isEmpty()
                    && e.up.isEmpty() && e.sitBack != null && sitAt.offset(30, 0, 0).equals(e.sitBack.pos()), e == null ? "-" : e.dropped + " " + e.up + " " + e.sitBack);
            Errands.cancel(momiji, true);
            clearHusks();
            momiji.setHealth(max());
            doneBefore = reports(momiji, "errand_done").size();
            Errands.submit(momiji, new Errand(WorldTools.SIT_BACK, "where she sat",
                    new ArrayList<>(List.of(new Errand.Step(Errand.Type.SIT, "minecraft:the_nether", sitAt, "where she sat", "", 0, 0))), server.overworld().getGameTime(), false));
        }, () -> Errands.get(momiji) == null, () -> {
            String r = lastText(momiji, "errand_done");
            check("can't get back (another dimension): she sits down where she is, and says so", momiji.isMaidInSittingPose() && reports(momiji, "errand_done").size() == doneBefore + 1
                    && r.equals("Couldn't get back to where she was sitting (it's in another dimension), so she sat down where she is."), r);
        });
        s.then("safety (0.14.1): asleep, on a seat, riding", 20, () -> {
            var level = server.overworld();
            momiji.setInSittingPose(false);
            momiji.setHealth(max());
            BlockPos at = momiji.blockPosition();

            local.maidbrain.world.Safety.resetCooldowns();
            momiji.startSleeping(at);
            momiji.setHealth(max() * 0.3f);
            tHusk(at.offset(-3, 0, 0));
            boolean slept = momiji.isSleeping();
            local.maidbrain.world.Safety.tryNow(momiji);
            Errand e = Errands.get(momiji);
            check("asleep: she wakes up and falls back", slept && !momiji.isSleeping() && e != null && WorldTools.SAFETY.equals(e.kind) && "asleep".equals(e.up) && e.sitBack == null
                    && lastText(momiji, "safety").endsWith(" Woke up for it."), slept + " " + momiji.isSleeping() + " " + lastText(momiji, "safety"));
            Errands.cancel(momiji, true);

            local.maidbrain.world.Safety.resetCooldowns();
            var seat = new com.github.tartaricacid.touhoulittlemaid.entity.item.EntitySit(level, momiji.position(), "test", momiji.blockPosition());
            level.addFreshEntity(seat);
            momiji.startRiding(seat, true);
            boolean seated = momiji.getVehicle() == seat;
            local.maidbrain.world.Safety.tryNow(momiji);
            e = Errands.get(momiji);
            check("on one of TLM's seats: she gets up and falls back", seated && !momiji.isPassenger() && e != null && WorldTools.SAFETY.equals(e.kind) && "seat".equals(e.up)
                    && lastText(momiji, "safety").endsWith(" Got up from her seat for it."), seated + " " + momiji.isPassenger() + " " + lastText(momiji, "safety"));
            Errands.cancel(momiji, true);
            seat.discard();

            local.maidbrain.world.Safety.resetCooldowns();
            var boat = new net.minecraft.world.entity.vehicle.Boat(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            level.addFreshEntity(boat);
            momiji.startRiding(boat, true);
            boolean rode = momiji.getVehicle() == boat;
            local.maidbrain.world.Safety.tryNow(momiji);
            e = Errands.get(momiji);
            String boatName = boat.getName().getString();
            check("riding a boat, alone: she gets off and falls back", rode && !momiji.isPassenger() && e != null && WorldTools.SAFETY.equals(e.kind) && ("off:" + boatName).equals(e.up)
                    && lastText(momiji, "safety").endsWith(" Got off the " + boatName + " for it."), rode + " " + momiji.isPassenger() + " " + lastText(momiji, "safety"));
            Errands.cancel(momiji, true);

            local.maidbrain.world.Safety.resetCooldowns();
            momiji.startRiding(boat, true);
            boat.setDeltaMovement(0.4, 0, 0);
            local.maidbrain.world.Safety.tryNow(momiji);
            check("riding a moving boat: she stays on for now", momiji.getVehicle() == boat && !local.maidbrain.world.Safety.retreating(momiji), Errands.describe(momiji));
            boat.setDeltaMovement(0, 0, 0);
            boat.xo = boat.getX();
            boat.zo = boat.getZ();

            // NeoForge's FakePlayer refuses to ride anything, so her master here is a stand-in on the boat (through the seam)
            var standIn = new net.minecraft.world.entity.npc.Villager(net.minecraft.world.entity.EntityType.VILLAGER, level);
            standIn.moveTo(boat.getX(), boat.getY(), boat.getZ(), 0, 0);
            standIn.setNoAi(true);
            level.addFreshEntity(standIn);
            standIn.startRiding(boat, true);
            masterBefore = Errands.masterOf;
            Errands.masterOf = m -> m == momiji ? standIn : masterBefore.apply(m);
            local.maidbrain.world.Safety.tryNow(momiji);
            check("riding with her master: she stays aboard (he's her way out)", standIn.getVehicle() == boat && momiji.getVehicle() == boat
                    && !local.maidbrain.world.Safety.retreating(momiji), "master on " + standIn.getVehicle() + ", her on " + momiji.getVehicle() + ", " + Errands.describe(momiji));
            Errands.masterOf = masterBefore;
            standIn.discard();
            momiji.stopRiding();
            boat.discard();
            Errands.cancel(momiji, true);
            clearHusks();
            momiji.setHealth(max());
            local.maidbrain.world.Safety.resetCooldowns();
        }, () -> true, () -> {});
        s.then("reports she can act on: which get tools; nothing lined up twice; the limit; the wait; her history", 20, () -> {
            var rw = local.maidbrain.report.ReportWording.class;
            check("tools on reports: done and arrived; not failed, stopped or the safety line",
                    local.maidbrain.report.ReportWording.offersTools(momiji, "errand_done") && local.maidbrain.report.ReportWording.offersTools(momiji, "errand_arrived")
                    && !local.maidbrain.report.ReportWording.offersTools(momiji, "errand_failed") && !local.maidbrain.report.ReportWording.offersTools(momiji, "errand_cancelled")
                    && !local.maidbrain.report.ReportWording.offersTools(momiji, "safety"), rw.getSimpleName());
            MaidBrainConfig.WORDING_REMEMBER.set(false);
            check("tools on reports: not when she doesn't remember reports (her calls would be in her history without the event)",
                    !local.maidbrain.report.ReportWording.offersTools(momiji, "errand_done"), "-");
            MaidBrainConfig.WORDING_REMEMBER.set(true);

            WorldTools.goTo(momiji, "east field", "return", 0);
            String twice = WorldTools.goTo(momiji, "east field", "return", 0);
            WorldTools.goTo(momiji, "west field", "return", 0);
            String twice2 = WorldTools.goTo(momiji, "west field", "return", 0);
            check("nothing twice: the same errand again is refused (the one she's on; one waiting)", twice.contains("already lined up (the one you're on)")
                    && twice2.contains("already lined up (number 1 waiting)") && Errands.queue(momiji).size() == 1, twice + " | " + twice2);
            Errands.cancel(momiji, true);

            var isFlow = local.maidbrain.report.ReportWording.isReportFlow;
            local.maidbrain.report.ReportWording.isReportFlow = cb -> true;
            local.maidbrain.mind.MindTrace.CURRENT.set(new com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback(momiji.getAiChatManager(), new ArrayList<>(), true));
            WorldTools.CALL.set("call_report_test");
            List<String> got = new ArrayList<>();
            try {
                local.maidbrain.report.ReportWording.masterSpoke(momiji);
                for (String place : List.of("east field", "west field", "bunker", "lookout")) got.add(WorldTools.goTo(momiji, place, "return", 0));
                int counted = local.maidbrain.report.ReportWording.selfStartedCount(momiji);
                local.maidbrain.report.ReportWording.masterSpoke(momiji);
                got.add(WorldTools.goTo(momiji, "lookout", "return", 0));
                check("the limit: from reports, 3 errands on her own; the 4th refused until her master speaks", counted == 3
                        && got.subList(0, 3).stream().noneMatch(x -> x.contains("on your own")) && got.get(3).contains("on your own from reports since your master last spoke")
                        && !got.get(4).contains("on your own"), got);
                Errands.cancel(momiji, true);
                local.maidbrain.report.ReportWording.selfStarted(momiji);
                local.maidbrain.report.ReportWording.selfStarted(momiji);
                local.maidbrain.report.ReportWording.selfStarted(momiji);
                check("the limit: no tools offered on a report once it's reached", !local.maidbrain.report.ReportWording.offersTools(momiji, "errand_done"), "-");
                momiji.setHealth(max() * 0.3f);
                tHusk(momiji.blockPosition().offset(-3, 0, 0));
                String safe = WorldTools.getToSafety(momiji, "");
                check("the limit: getting to safety is never refused for it", local.maidbrain.world.Safety.retreating(momiji), safe);
                Errands.cancel(momiji, true);
                clearHusks();
                momiji.setHealth(max());
            } finally {
                WorldTools.CALL.remove();
                local.maidbrain.mind.MindTrace.CURRENT.remove();
                local.maidbrain.report.ReportWording.isReportFlow = isFlow;
                local.maidbrain.report.ReportWording.masterSpoke(momiji);
            }

            var owners = local.maidbrain.report.ReportTriggers.owners;
            var starter = local.maidbrain.report.ReportWording.start;
            List<local.maidbrain.report.ReportWording.Request> started = new ArrayList<>();
            local.maidbrain.report.ReportTriggers.owners = (sv, id) -> id.equals(owner) ? SelfTest.p : null;
            local.maidbrain.report.ReportWording.start = r -> started.add(r);
            try {
                local.maidbrain.report.ReportTriggers.resetCooldowns();
                local.maidbrain.report.ReportTriggers.report(momiji, "errand_done", Component.literal("Went to east field and came back."));
                local.maidbrain.report.ReportTriggers.report(momiji, "errand_failed", Component.literal("Errand failed (go to west field): test."));
                check("the wording request: tools for the done report, none for the failed one", started.size() == 2 && started.get(0).tools() && !started.get(1).tools(),
                        started.stream().map(r -> r.entry().kind() + "=" + r.tools()).toList());
                long id = started.get(0).entry().id();
                int dl = local.maidbrain.report.ReportTriggers.deadlineOf(id);
                local.maidbrain.report.ReportTriggers.extendWait(id, dl + 1200);
                local.maidbrain.report.ReportTriggers.extendWait(id, dl);
                check("the wait: longer after a tool round, never shorter", local.maidbrain.report.ReportTriggers.deadlineOf(id) == dl + 1200,
                        dl + " -> " + local.maidbrain.report.ReportTriggers.deadlineOf(id));
                var deque = momiji.getAiChatManager().getHistory().getDeque();
                int before = deque.size();
                local.maidbrain.report.ReportTriggers.onWords(server, owner, momiji.getUUID(), id, "Off to the docks next!", "Off!", true);
                check("her history: after tool calls (the event went in before them), only her words are added", deque.size() == before + 1
                        && deque.peekFirst().message().equals("Off to the docks next!---Off!"), deque.size() - before);
                local.maidbrain.report.ReportTriggers.expirePending(server, Integer.MAX_VALUE);
            } finally {
                local.maidbrain.report.ReportTriggers.owners = owners;
                local.maidbrain.report.ReportWording.start = starter;
            }
        }, () -> true, () -> {});
        return s;
    }

    /** How many of an item a maid carries. */
    static final class ChestCount {
        static int of(EntityMaid m, net.minecraft.world.item.Item item) {
            return MaidItems.count(m, net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString(), null);
        }
    }

    /** TLM's home work range. */
    static final class MaidRange {
        static int work() {
            return com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig.MAID_WORK_RANGE.get();
        }
    }
}
