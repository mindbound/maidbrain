package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import local.maidbrain.outcomes.Outcomes;

/**
 * The container steps of an errand (0.10.0): taking things from the containers at a place, putting things into them,
 * and looking into them. She goes from one container to the next (nearest next), opens it, does what's asked, and
 * closes it; what she saw inside she remembers ({@link ContainerMemory}).
 *
 * <p>Taking: an item named exactly (an id, or a name that fits one item) is taken where she finds it. A loose name
 * ("iron") is matched against what she finds: if one kind of item fits it, she goes back for it; if several do, she
 * takes none and says which ones (her master can say which). Putting away: each kind goes into a container that
 * already holds it; what's left, wherever there's room.
 */
final class ContainerSteps {
    /** Within this many blocks (flat) of a container she can reach into it. */
    static final double REACH = 2.0;
    /** Progress checks without progress before she gives a container up as out of reach. */
    static final int STUCK_LIMIT = 3;
    /** Ticks between opening and taking, and between taking and closing; ticks she waits for someone to close it. */
    static final int HANDLE_TICKS = 10, BUSY_WAIT = 200;
    /** Matching a loose name: at or above this, the item is meant exactly; at or above {@link #LOOSE}, it may be. */
    static final int EXACT = 90, LOOSE = 60;

    private ContainerSteps() {}

    /** One kind asked for, while she looks for it. */
    static final class Want {
        final String query;
        String id, name;
        final int count;
        int got;
        boolean bagFull, settled;
        /** Loose name: the kinds that may be meant, with how many she saw and where. */
        final Map<String, String> candidateNames = new LinkedHashMap<>();
        final Map<String, Integer> candidateCounts = new HashMap<>();
        final Map<String, Set<BlockPos>> candidateAt = new HashMap<>();

        Want(Errand.Item it) {
            query = it.query();
            id = it.id();
            name = it.name();
            count = it.count();
        }

        /** 0.26.2: an item class: its kinds are taken as she finds them, the most first; it never settles on one id. */
        boolean isClass() {
            return ItemClass.is(query);
        }

        int remaining() {
            return count <= 0 ? Integer.MAX_VALUE : count - got;
        }
    }

    /** What's left to put away, by id. */
    static final class Left {
        final String name;
        int count;

        Left(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    /** One pass of a container step (not saved). */
    static final class Visit {
        final List<BlockPos> all;
        List<BlockPos> order;
        int i, phase, round = 1, unreachable, busy;
        /** She opened the current container's front herself (a barrel), so she shuts it. */
        boolean front;
        long phaseAt, waitedSince;
        final List<Want> wants = new ArrayList<>();
        final Map<String, Left> left = new LinkedHashMap<>();
        final Map<BlockPos, Integer> freeAt = new LinkedHashMap<>();
        final Set<BlockPos> looked = new HashSet<>();

        Visit(List<BlockPos> all, List<BlockPos> order) {
            this.all = all;
            this.order = order;
        }
    }

    static void tick(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, long now) {
        if (!level.dimension().location().toString().equals(s.dim())) {
            Errands.fail(maid, new Errands.Why("other_dim", s.label()));
            return;
        }
        Visit vs = e.visit;
        if (vs == null) {
            vs = e.visit = start(level, maid, e, s);
            local.maidbrain.outcomes.Outcomes.containersStart(maid, s, vs.all, wants(s, vs), now); // 0.24.0
            if (vs.all.isEmpty()) {
                if (s.type() == Errand.Type.LOOK) {
                    e.looked = "";
                    Errands.advance(maid, e, now);
                } else {
                    Errands.fail(maid, new Errands.Why("no_containers", s.label()));
                }
                return;
            }
            if (s.type() == Errand.Type.STORE && vs.left.isEmpty()) { // 0.21.1: nothing to put away (it went on the way): done, and no container opened for it
                finish(level, maid, e, s, vs, now);
                return;
            }
        }
        if (now - e.stepStarted > MaidBrainConfig.ERRAND_TRAVEL_MINUTES.get() * 1200L) {
            e.notes.add("ran out of time at " + s.label() + " (" + (vs.order.size() - vs.i) + " containers not looked into)");
            finish(level, maid, e, s, vs, now);
            return;
        }
        if (vs.i >= vs.order.size() || done(s, vs)) {
            if (!nextRound(maid, e, s, vs)) finish(level, maid, e, s, vs, now);
            return;
        }
        BlockPos c = vs.order.get(vs.i);
        IItemHandler h = Containers.handler(level, c);
        if (h == null) { // gone since
            next(maid, e, vs);
            return;
        }
        switch (vs.phase) {
            case 0 -> {
                Errands.Walk w = Errands.walkTo(maid, e, c, null, REACH, now, STUCK_LIMIT);
                if (w == Errands.Walk.STUCK) {
                    vs.unreachable++;
                    next(maid, e, vs);
                    return;
                }
                if (w != Errands.Walk.ARRIVED) return;
                if (!Containers.canReach(level, maid, c)) { // near, but something's in between (a wall): keep walking to it
                    if (now - e.lastWalkSet >= Errands.WALK_REFRESH) {
                        net.minecraft.world.entity.ai.behavior.BehaviorUtils.setWalkAndLookTargetMemories(maid, c, Errands.SPEED, 1);
                        Errands.noteWalk(maid);
                        e.lastWalkSet = now;
                    }
                    if (vs.waitedSince == 0) vs.waitedSince = now;
                    if (now - vs.waitedSince > BUSY_WAIT) {
                        vs.unreachable++;
                        next(maid, e, vs);
                    }
                    return;
                }
                maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
                maid.getBrain().eraseMemory(MemoryModuleType.PATH);
                if (Containers.inUse(level, c)) {
                    if (vs.waitedSince == 0) vs.waitedSince = now;
                    if (now - vs.waitedSince > BUSY_WAIT) {
                        vs.busy++;
                        next(maid, e, vs);
                    }
                    return;
                }
                vs.front = Containers.open(level, maid, c);
                vs.waitedSince = 0;
                vs.phase = 1;
                vs.phaseAt = now;
            }
            case 1 -> {
                maid.getLookControl().setLookAt(Vec3.atCenterOf(c));
                if (now - vs.phaseAt < HANDLE_TICKS) return;
                local.maidbrain.outcomes.Outcomes.containerOpened(maid, s, c, h, now); // 0.24.0: as she opened it, before anything moved
                switch (s.type()) {
                    case TAKE -> take(maid, e, vs, c, h);
                    case STORE -> store(maid, e, vs, c, h);
                    default -> {}
                }
                vs.looked.add(c);
                vs.freeAt.put(c, Containers.free(h));
                ContainerMemory.record(maid, s.dim(), c, h);
                // 0.21.1: what she took or put away so far is saved after each container. (Her errand was saved only as a
                // step began or ended: a save and quit in the middle of a Take lost its counts, and she took it all again.)
                if (s.type() != Errand.Type.LOOK) Errands.save(maid);
                vs.phase = 2;
                vs.phaseAt = now;
            }
            default -> {
                if (now - vs.phaseAt < HANDLE_TICKS) return;
                Containers.close(level, maid, c, vs.front);
                next(maid, e, vs);
            }
        }
    }

    /** On to the next container: a fresh walk. */
    private static void next(EntityMaid maid, Errand e, Visit vs) {
        vs.i++;
        vs.phase = 0;
        vs.waitedSince = 0;
        vs.front = false;
        e.bestDistance = Double.MAX_VALUE;
        e.lastProgressCheck = 0;
        e.stuckChecks = 0;
        e.lastWalkSet = 0;
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
    }

    /** Nothing more to do this round (everything asked is in hand, or put away). */
    private static boolean done(Errand.Step s, Visit vs) {
        return switch (s.type()) {
            case TAKE -> vs.wants.stream().allMatch(w -> w.settled || ((!w.id.isEmpty() || w.isClass()) && w.remaining() <= 0)); // 0.26.3: a class is done when it has its count (Planner's find)
            case STORE -> vs.round == 1 ? false : vs.left.values().stream().allMatch(l -> l.count <= 0);
            default -> false;
        };
    }

    private static Visit start(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s) {
        List<BlockPos> all = Containers.at(level, s.pos());
        Visit vs = new Visit(all, List.of());
        switch (s.type()) {
            case TAKE -> {
                for (Errand.Item it : s.items()) {
                    Want w = new Want(it);
                    // After a reload mid-step (or a routine's Take picked up after a pause): what this action took already
                    // counts. 0.21.1: this action's takes only. It was everything taken on the errand, and a routine's run
                    // is one errand: a second Take of the same item in a run took only what the first left short.
                    for (Errand.Item t : e.actionTaken) {
                        if (!t.query().equals(w.query)) continue;
                        w.got += t.count();
                        if (w.id.isEmpty() && !w.isClass()) {
                            w.id = t.id();
                            w.name = t.name();
                        }
                    }
                    vs.wants.add(w);
                }
                Set<String> ids = new HashSet<>();
                List<String> classes = new ArrayList<>();
                for (Want w : vs.wants) {
                    if (w.isClass()) classes.add(w.query);
                    else if (!w.id.isEmpty()) ids.add(w.id);
                }
                List<BlockPos> first = new ArrayList<>(), rest = new ArrayList<>();
                for (BlockPos p : all) (ids.stream().anyMatch(id -> ContainerMemory.held(maid, s.dim(), p, id))
                        || classes.stream().anyMatch(c -> ContainerMemory.heldClass(maid, s.dim(), p, c)) ? first : rest).add(p);
                List<BlockPos> order = new ArrayList<>(nearestFirst(maid.blockPosition(), first));
                order.addAll(nearestFirst(order.isEmpty() ? maid.blockPosition() : order.getLast(), rest));
                vs.order = order;
            }
            case STORE -> {
                switch (s.item()) {
                    case "all" -> {
                        IItemHandler bag = maid.getAvailableBackpackInv();
                        for (int i = 0; i < bag.getSlots(); i++) {
                            ItemStack st = bag.getStackInSlot(i);
                            if (st.isEmpty() || st.has(DataComponents.FOOD)) continue;
                            vs.left.computeIfAbsent(MaidItems.id(st), k -> new Left(st.getHoverName().getString(), 0)).count += st.getCount();
                        }
                    }
                    case "taken" -> {
                        // 0.21.1: what she took and still has to put away (it was all she ever took on the errand, so a
                        // second Store of "taken" took her own things of that kind). What is no longer in her bag (used
                        // up at work, eaten, taken from her) is not hers to put away any more: it comes off what she
                        // carries, with a note, and is no reason to fail (it counted as "no room").
                        for (Errand.Item it : List.copyOf(e.carried)) {
                            int have = Math.min(it.count(), inBag(maid, it.id()));
                            if (have < it.count()) Errand.takeOff(e.carried, it.id(), it.count() - have);
                            if (have > 0) vs.left.computeIfAbsent(it.id(), k -> new Left(it.name(), 0)).count += have;
                            else e.notes.add("you had none of the " + it.name() + " you took left to put away");
                        }
                    }
                    default -> {
                        // 0.21.2: what this Store put away already counts (after a reload mid-step, or picked up after a
                        // pause of her routine task): it put its whole count away again on top of that. Counted once per
                        // kind, also when two entries name the same kind (a put_away of "2 sticks and 3 sticks").
                        Map<String, Integer> doneLeft = new HashMap<>();
                        for (Errand.Item it : s.items()) {
                            if (ItemClass.is(it.query()) && it.id().isEmpty()) { // 0.26.2: a class: the kinds in her bag, the most first
                                Map<String, Integer> have = Errands.inBagClass(maid, it.query());
                                int done = 0;
                                for (Errand.Item x : e.actionStored) if (ItemClass.holds(it.query(), x.id())) done += x.count();
                                int want = it.count() <= 0 ? 0 : Math.max(0, it.count() - done);
                                if (it.count() > 0 && want == 0) continue;
                                Map<String, String> names = new HashMap<>();
                                IItemHandler bag = maid.getAvailableBackpackInv();
                                for (int i = 0; i < bag.getSlots(); i++) {
                                    ItemStack st = bag.getStackInSlot(i);
                                    if (!st.isEmpty()) names.putIfAbsent(MaidItems.id(st), st.getHoverName().getString());
                                }
                                Map<String, Integer> pick = ItemClass.pick(have, want);
                                for (Map.Entry<String, Integer> en : pick.entrySet()) {
                                    vs.left.computeIfAbsent(en.getKey(), k -> new Left(names.getOrDefault(k, k), 0)).count += en.getValue();
                                }
                                if (pick.isEmpty() && done <= 0) e.notes.add("you had no " + it.query() + " left to put away");
                                continue;
                            }
                            int have = inBag(maid, it.id());
                            int done = Errand.count(e.actionStored, it.id());
                            int free = doneLeft.getOrDefault(it.id(), done);
                            int off = it.count() <= 0 ? 0 : Math.min(free, it.count());
                            doneLeft.put(it.id(), free - off);
                            int n = it.count() <= 0 ? have : Math.min(it.count() - off, have);
                            if (n > 0) vs.left.computeIfAbsent(it.id(), k -> new Left(it.name(), 0)).count += n;
                            else if (done <= 0) e.notes.add("you had no " + it.name() + " left to put away");
                        }
                    }
                }
                vs.order = nearestFirst(maid.blockPosition(), all);
            }
            default -> vs.order = nearestFirst(maid.blockPosition(), all);
        }
        return vs;
    }

    /** How many of the item (by id) are in her bag and backpacks (not her hands). */
    static int inBag(EntityMaid maid, String id) {
        IItemHandler bag = maid.getAvailableBackpackInv();
        int n = 0;
        for (int i = 0; i < bag.getSlots(); i++) {
            ItemStack st = bag.getStackInSlot(i);
            if (!st.isEmpty() && MaidItems.id(st).equals(id)) n += st.getCount();
        }
        return n;
    }

    /** A walking order: always the nearest one not yet visited next. */
    static List<BlockPos> nearestFirst(BlockPos from, List<BlockPos> list) {
        List<BlockPos> left = new ArrayList<>(list), out = new ArrayList<>();
        BlockPos at = from;
        while (!left.isEmpty()) {
            BlockPos best = null;
            double bd = Double.MAX_VALUE;
            for (BlockPos p : left) {
                double d = p.distSqr(at);
                if (d < bd) {
                    bd = d;
                    best = p;
                }
            }
            left.remove(best);
            out.add(best);
            at = best;
        }
        return out;
    }

    private static void take(EntityMaid maid, Errand e, Visit vs, BlockPos c, IItemHandler h) {
        for (Want w : vs.wants) {
            if (w.settled) continue;
            if (w.isClass()) { // 0.26.2: the class's kinds here, the kind there is most of first, then by id
                Map<String, Integer> here = new HashMap<>();
                for (int i = 0; i < h.getSlots(); i++) {
                    ItemStack st = h.getStackInSlot(i);
                    if (ItemClass.holds(w.query, st)) here.merge(MaidItems.id(st), st.getCount(), Integer::sum);
                }
                for (String id : ItemClass.order(here)) {
                    if (w.remaining() <= 0) break;
                    takeFrom(maid, e, w, h, id); // one kind that doesn't fit leaves bagFull set; another may still fit
                }
                continue;
            }
            if (w.id.isEmpty()) {
                for (int i = 0; i < h.getSlots(); i++) {
                    ItemStack st = h.getStackInSlot(i);
                    if (st.isEmpty()) continue;
                    String nm = st.getHoverName().getString();
                    int sc = MaidItems.score(st.getItem(), nm, MaidItems.norm(w.query));
                    if (sc >= EXACT) {
                        w.id = MaidItems.id(st);
                        w.name = nm;
                        break;
                    }
                    if (sc >= LOOSE) {
                        String id = MaidItems.id(st);
                        w.candidateNames.putIfAbsent(id, nm);
                        w.candidateCounts.merge(id, st.getCount(), Integer::sum);
                        w.candidateAt.computeIfAbsent(id, k -> new HashSet<>()).add(c);
                    }
                }
            }
            if (!w.id.isEmpty() && w.remaining() > 0) takeFrom(maid, e, w, h, w.id);
        }
    }

    /** Takes as much of the item (by id: the want's, or 0.26.2 one of its class's kinds) as it needs and her bag holds. */
    private static void takeFrom(EntityMaid maid, Errand e, Want w, IItemHandler h, String id) {
        IItemHandler bag = maid.getAvailableBackpackInv();
        for (int i = 0; i < h.getSlots() && w.remaining() > 0; i++) {
            ItemStack st = h.getStackInSlot(i);
            if (st.isEmpty() || !MaidItems.id(st).equals(id)) continue;
            ItemStack sim = h.extractItem(i, Math.min(w.remaining(), st.getCount()), true);
            if (sim.isEmpty()) continue;
            int fit = sim.getCount() - ItemHandlerHelper.insertItemStacked(bag, sim.copy(), true).getCount();
            if (fit <= 0) {
                w.bagFull = true;
                return;
            }
            if (fit < sim.getCount()) w.bagFull = true;
            ItemStack got = h.extractItem(i, fit, false);
            ItemStack rest = ItemHandlerHelper.insertItemStacked(bag, got, false);
            if (!rest.isEmpty()) h.insertItem(i, rest, false); // shouldn't happen: it fit a moment ago
            int n = got.getCount() - rest.getCount();
            if (n <= 0) continue;
            local.maidbrain.outcomes.Outcomes.moved(maid, "taken", id, n); // 0.24.0
            w.got += n;
            String nm = got.getHoverName().getString();
            if (w.name.isEmpty() && !w.isClass()) w.name = nm;
            addTaken(e, w.query, id, w.isClass() ? nm : w.name, n);
        }
    }

    /**
     * 0.24.0, for the outcome log: the kinds a container step was asked for (a Take's as resolved so far; a Store's as
     * listed, or what she set out to put away for "all" and "taken", 0 for all of it).
     */
    static List<Outcomes.Want> wants(Errand.Step s, Visit vs) {
        List<Outcomes.Want> out = new ArrayList<>();
        switch (s.type()) {
            case TAKE -> {
                for (Want w : vs.wants) out.add(new Outcomes.Want(w.query, w.id, w.count));
            }
            case STORE -> {
                if (!s.items().isEmpty()) for (Errand.Item it : s.items()) out.add(new Outcomes.Want(it.query(), it.id(), it.count()));
                else for (String id : vs.left.keySet()) out.add(new Outcomes.Want("", id, 0));
            }
            default -> {}
        }
        return out;
    }

    static void addTaken(Errand e, String query, String id, String name, int n) {
        Errand.add(e.actionTaken, query, id, name, n, true); // 0.21.1: this action's own count, and what she now carries of it
        Errand.add(e.carried, query, id, name, n, false);
        for (int i = 0; i < e.taken.size(); i++) {
            Errand.Item it = e.taken.get(i);
            if (it.id().equals(id)) {
                e.taken.set(i, new Errand.Item(it.query(), id, it.name(), it.count() + n));
                return;
            }
        }
        e.taken.add(new Errand.Item(query, id, name, n));
    }

    private static void store(EntityMaid maid, Errand e, Visit vs, BlockPos c, IItemHandler h) {
        IItemHandler bag = maid.getAvailableBackpackInv();
        for (Map.Entry<String, Left> en : vs.left.entrySet()) {
            Left l = en.getValue();
            if (l.count <= 0) continue;
            if (vs.round == 1 && !Containers.holds(h, en.getKey())) continue; // first round: only where the same kind is
            int moved = 0;
            for (int i = 0; i < bag.getSlots() && l.count > 0; i++) {
                ItemStack st = bag.getStackInSlot(i);
                if (st.isEmpty() || !MaidItems.id(st).equals(en.getKey())) continue;
                ItemStack out = bag.extractItem(i, Math.min(l.count, st.getCount()), false);
                ItemStack rest = ItemHandlerHelper.insertItemStacked(h, out, false);
                if (!rest.isEmpty()) bag.insertItem(i, rest, false); // no room: back into her bag
                int n = out.getCount() - rest.getCount();
                moved += n;
                l.count -= n;
                if (!rest.isEmpty()) break; // that container is full for it
            }
            if (moved > 0) {
                local.maidbrain.outcomes.Outcomes.moved(maid, "stored", en.getKey(), moved); // 0.24.0
                e.stored.add(moved + " " + l.name);
                Errand.takeOff(e.carried, en.getKey(), moved); // 0.21.1: put away: no longer "taken" for a later Store
                Errand.add(e.actionStored, "", en.getKey(), l.name, moved, false); // 0.21.2: this Store's own count so far
            }
        }
    }

    /** After a round: a second one if it's needed (the one item a loose name fits; leftovers to put wherever there's room). */
    private static boolean nextRound(EntityMaid maid, Errand e, Errand.Step s, Visit vs) {
        if (vs.round > 1) return false;
        if (s.type() == Errand.Type.TAKE) {
            Set<BlockPos> again = new HashSet<>();
            for (Want w : vs.wants) {
                if (w.settled || !w.id.isEmpty() || w.isClass()) continue; // 0.26.2: a class is taken as found, in one round
                if (!w.candidateNames.isEmpty() && MaidItems.namesAnItem(w.query)) { // 0.21.3: an item's exact name: not another item
                    w.settled = true;
                    List<String> which = new ArrayList<>();
                    w.candidateNames.forEach((id, nm) -> which.add(nm + " (" + w.candidateCounts.get(id) + ")"));
                    e.notes.add("no " + w.query.trim() + " there, only " + Errands.and(which) + ", which is another item");
                } else if (w.candidateNames.size() == 1) {
                    w.id = w.candidateNames.keySet().iterator().next();
                    w.name = w.candidateNames.get(w.id);
                    again.addAll(w.candidateAt.get(w.id));
                } else {
                    w.settled = true;
                    if (w.candidateNames.size() > 1) {
                        List<String> which = new ArrayList<>();
                        w.candidateNames.forEach((id, nm) -> which.add(nm + " (" + w.candidateCounts.get(id) + ")"));
                        e.notes.add("\"" + w.query + "\" could be " + Errands.or(which) + ", so none of it (say which)");
                    }
                }
            }
            if (again.isEmpty()) return false;
            vs.order = nearestFirst(maid.blockPosition(), new ArrayList<>(again));
        } else if (s.type() == Errand.Type.STORE) {
            if (vs.left.values().stream().allMatch(l -> l.count <= 0)) return false;
            List<BlockPos> room = new ArrayList<>();
            vs.freeAt.forEach((p, f) -> {
                if (f > 0) room.add(p);
            });
            if (room.isEmpty()) return false;
            vs.order = nearestFirst(maid.blockPosition(), room);
        } else {
            return false;
        }
        vs.round = 2;
        vs.i = 0;
        vs.phase = 0;
        return true;
    }

    private static void finish(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, Visit vs, long now) {
        local.maidbrain.outcomes.Outcomes.containersEnd(maid, wants(s, vs), s.type() == Errand.Type.STORE ? vs.left.values().stream().allMatch(l -> l.count <= 0) : null); // 0.24.0
        if (vs.phase > 0 && vs.i < vs.order.size()) Containers.close(level, maid, vs.order.get(vs.i), vs.front);
        if (vs.unreachable > 0) e.notes.add("you couldn't get to " + vs.unreachable + (vs.unreachable == 1 ? " container" : " containers") + " there");
        if (vs.busy > 0) e.notes.add(vs.busy + (vs.busy == 1 ? " container was" : " containers were") + " in use (someone had it open), so you left it");
        switch (s.type()) {
            case TAKE -> {
                for (Want w : vs.wants) {
                    if (w.settled) continue;
                    String nm = w.name.isEmpty() ? "\"" + w.query + "\"" : w.name;
                    if (w.got == 0) e.notes.add(w.bagFull ? "no room in your bag for " + nm : "no " + nm + " there");
                    else if (w.count > 0 && w.got < w.count) e.notes.add("only " + w.got + " of " + w.count + " " + nm + (w.bagFull ? " (your bag was full)" : " there"));
                    else if (w.count <= 0 && w.bagFull) e.notes.add("your bag was full, so not all the " + nm);
                }
                if (e.actionTaken.isEmpty()) { // 0.21.1: nothing by this action (it was: nothing on the whole errand, so only a run's first Take could fail)
                    // 0.26.0 (Planner's ask): her bag full apart from none there, a planner does different things about them
                    boolean none = false, full = true;
                    for (Want w : vs.wants) {
                        if (w.settled || w.got != 0) continue;
                        none = true;
                        if (!w.bagFull) full = false;
                    }
                    Errands.fail(maid, new Errands.Why(none && full ? "bag_full" : "nothing_found", s.label(), String.join("; ", e.notes.subList(Math.min(e.notesMark, e.notes.size()), e.notes.size()))));
                    return;
                }
                deliver(maid, e, s);
            }
            case STORE -> {
                for (Left l : vs.left.values()) if (l.count > 0) e.notes.add("no room for " + l.count + " " + l.name);
                // 0.21.1: nothing stored by this action (it was: on the whole errand). 0.21.2: nor before a pause of her
                // routine task (the errand that picks the Store up starts with what it put away: Errand.actionStored).
                if (e.actionStored.isEmpty() && e.stored.size() <= e.storedMark && !vs.left.isEmpty()) {
                    Errands.fail(maid, new Errands.Why("no_room", s.label()));
                    return;
                }
            }
            default -> {
                List<ContainerMemory.Seen> seen = ContainerMemory.all(maid).stream()
                        .filter(x -> x.dim().equals(s.dim()) && vs.looked.contains(x.pos())).toList();
                e.looked = vs.looked.size() + (vs.looked.size() == 1 ? " container: " : " containers: ")
                        + ContainerMemory.list(ContainerMemory.totals(seen), 12);
            }
        }
        Errands.advance(maid, e, now);
    }

    /** After taking: to her master (walk over, hand it over), to another place's containers, or nowhere (she keeps it). */
    private static void deliver(EntityMaid maid, Errand e, Errand.Step s) {
        String to = s.item();
        if (to.equals("master")) {
            List<Errand.Step> more = new ArrayList<>();
            more.add(Errand.Step.master());
            for (Errand.Item it : e.taken) more.add(Errand.Step.give(it.id(), it.count(), it.name()));
            e.insertNext(more);
        } else if (to.startsWith("place:")) {
            String name = to.substring("place:".length());
            UUID owner = maid.getOwnerUUID();
            Places.Place p = owner == null || maid.getServer() == null ? null : Places.get(maid.getServer()).find(owner, name);
            if (p == null) {
                e.notes.add(name + " isn't one of your household's places any more, so you kept it");
            } else if (!p.dim().equals(s.dim())) {
                e.notes.add(p.name() + " is in another dimension, so you kept it");
            } else {
                e.insertNext(List.of(Errand.Step.go(p.dim(), p.pos(), p.name()), Errand.Step.store(p.dim(), p.pos(), p.name(), List.of(), "taken")));
            }
        }
    }

    /** What she's at now, for her context: "taking things from the containers at X (2 of 5 looked into)". */
    static String doing(Errand e, Errand.Step s) {
        Visit v = e.visit;
        String of = v == null || v.all.isEmpty() ? "" : " (" + v.looked.size() + " of " + v.all.size() + " looked into)";
        return switch (s.type()) {
            case TAKE -> "taking things from the containers at " + s.label() + of;
            case STORE -> "putting things away at " + s.label() + of;
            default -> "looking in the containers at " + s.label() + of;
        };
    }
}
