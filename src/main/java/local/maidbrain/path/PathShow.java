package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.net.Payloads;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Seeing what she plans (pathfinder design, section 9; lines since 0.16.1): {@code /maidbrain path show [maid] [search]}
 * draws her path for the player who asked, as lines on the client (through the ground, so nothing hides it), coloured
 * by move: walking white, climbing yellow, swimming blue, jumping and dropping red, a door she opens orange; a path from
 * TLM's pathfinder (a fallback) grey; the steps behind her dim; the step she's making for marked, and a cyan line from
 * her to the point her steering aims at. With {@code search}, also the blocks her searches looked at, from the next
 * search on: coloured from blue (near in time) to red (far), bright where the search went on from, dim where it only
 * reached. {@code hide} stops it; {@code stats} says what her pathfinder has done since the start. Without a maid named,
 * the nearest of your own within 32 blocks. The server sends the path when it changes and her progress every tick.
 */
public final class PathShow {
    /** Per maid, the players watching her path, and whether each wants her searches too. */
    private static final Map<UUID, Map<UUID, Boolean>> SHOWN = new HashMap<>();
    /** Per maid, the path last sent and its number. */
    private static final Map<UUID, Sent> SENT = new HashMap<>();

    private static final class Sent {
        @Nullable
        Path path;
        int seq;
        boolean withSearch;
    }

    private PathShow() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PathShow::onCommands);
        NeoForge.EVENT_BUS.addListener(PathShow::onServerTick);
        NeoForge.EVENT_BUS.addListener(PathShow::onLogout);
    }

    static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("maidbrain").then(Commands.literal("path")
                .then(Commands.literal("stats").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal("Maid Brain: " + PathTrace.stats()), false);
                    return 1;
                }))
                .then(Commands.literal("show").executes(c -> show(c, null, true, false))
                        .then(Commands.literal("search").executes(c -> show(c, null, true, true)))
                        .then(Commands.argument("maid", EntityArgument.entity()).executes(c -> show(c, EntityArgument.getEntity(c, "maid"), true, false))
                                .then(Commands.literal("search").executes(c -> show(c, EntityArgument.getEntity(c, "maid"), true, true)))))
                .then(Commands.literal("hide").executes(c -> show(c, null, false, false))
                        .then(Commands.argument("maid", EntityArgument.entity()).executes(c -> show(c, EntityArgument.getEntity(c, "maid"), false, false))))));
    }

    private static int show(CommandContext<CommandSourceStack> c, @Nullable Entity named, boolean on, boolean search) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        boolean allowed = true;
        try {
            allowed = MaidBrainConfig.PATH_SHOW.get();
        } catch (IllegalStateException ignored) {
        }
        if (on && !allowed && !c.getSource().hasPermission(2)) {
            c.getSource().sendFailure(Component.literal("Maid Brain: showing paths is off (the pathfinder.showPaths setting)."));
            return 0;
        }
        EntityMaid maid = named instanceof EntityMaid m ? m : nearestOwn(player);
        if (maid == null) {
            c.getSource().sendFailure(Component.literal("Maid Brain: no maid of yours within 32 blocks (or name one: /maidbrain path show @e[type=touhou_little_maid:maid,limit=1,sort=nearest])."));
            return 0;
        }
        String name = maid.getName().getString();
        if (on) {
            SHOWN.computeIfAbsent(maid.getUUID(), k -> new HashMap<>()).put(player.getUUID(), search);
            Sent s = SENT.get(maid.getUUID());
            if (s != null) s.path = null; // send the whole path again, to this player too
            update(maid);
            c.getSource().sendSuccess(() -> Component.literal("Maid Brain: showing " + name + "'s path (white walking, yellow climbing, blue swimming, red jumps and drops, "
                    + "orange doors, grey TLM's pathfinder; cyan: where she's heading this moment)"
                    + (search ? "; her searches from the next one on: blue reached soon, red late, bright looked on from, dim only reached." : ".")), false);
        } else {
            Map<UUID, Boolean> s = SHOWN.get(maid.getUUID());
            if (s != null) {
                s.remove(player.getUUID());
                if (s.isEmpty()) {
                    SHOWN.remove(maid.getUUID());
                    SENT.remove(maid.getUUID());
                }
            }
            update(maid);
            PacketDistributor.sendToPlayer(player, empty(maid.getId(), 0));
            c.getSource().sendSuccess(() -> Component.literal("Maid Brain: no longer showing " + name + "'s path."), false);
        }
        return 1;
    }

    /** Whether her searches keep what they looked at: someone wants to see them. */
    private static void update(EntityMaid maid) {
        if (!(maid.getNavigation() instanceof MaidBrainNavigation nav)) return;
        Map<UUID, Boolean> v = SHOWN.get(maid.getUUID());
        nav.recordSearch = v != null && v.containsValue(true);
    }

    @Nullable
    private static EntityMaid nearestOwn(ServerPlayer player) {
        EntityMaid best = null;
        double bd = 32 * 32;
        for (EntityMaid m : player.serverLevel().getEntitiesOfClass(EntityMaid.class, player.getBoundingBox().inflate(32))) {
            if (!player.getUUID().equals(m.getOwnerUUID())) continue;
            double d = m.distanceToSqr(player);
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID who = event.getEntity().getUUID();
        SHOWN.entrySet().removeIf(e -> {
            e.getValue().remove(who);
            if (e.getValue().isEmpty()) {
                SENT.remove(e.getKey());
                return true;
            }
            return false;
        });
    }

    static void onServerTick(ServerTickEvent.Post event) {
        if (SHOWN.isEmpty()) return;
        MinecraftServer server = event.getServer();
        for (Map.Entry<UUID, Map<UUID, Boolean>> e : SHOWN.entrySet()) {
            EntityMaid maid = find(server, e.getKey());
            if (maid == null) continue; // not loaded now: kept for when she is
            if (maid.getNavigation() instanceof MaidBrainNavigation nav) nav.recordSearch = e.getValue().containsValue(true); // also after a reload
            Sent s = SENT.computeIfAbsent(e.getKey(), k -> new Sent());
            Path path = maid.getNavigation().getPath();
            if (path != null && path.isDone()) path = null;
            boolean wantsSearch = e.getValue().containsValue(true);
            if (path != s.path || (path != null && wantsSearch && !s.withSearch && searchOf(path) != null)) {
                s.path = path;
                s.seq++;
                s.withSearch = wantsSearch && path != null && searchOf(path) != null;
                Payloads.PathView plain = path == null ? empty(maid.getId(), s.seq) : view(maid, path, s.seq, false);
                Payloads.PathView full = path != null && s.withSearch ? view(maid, path, s.seq, true) : plain;
                for (Map.Entry<UUID, Boolean> w : e.getValue().entrySet()) {
                    ServerPlayer p = server.getPlayerList().getPlayer(w.getKey());
                    if (p != null && p.level() == maid.level()) PacketDistributor.sendToPlayer(p, w.getValue() ? full : plain);
                }
                continue;
            }
            if (path == null) continue;
            Node n = path.getNextNode();
            var mc = maid.getMoveControl();
            // her steering's aim (the move control keeps the last one); swimming is steered by Maid Brain directly: the next step
            boolean aiming = !(maid.getNavigation() instanceof MaidBrainNavigation nav && nav.swimming());
            Payloads.PathProgress pr = new Payloads.PathProgress(maid.getId(), s.seq, path.getNextNodeIndex(), (float) (aiming ? mc.getWantedX() : n.x + 0.5),
                    (float) (aiming ? mc.getWantedY() : n.y), (float) (aiming ? mc.getWantedZ() : n.z + 0.5));
            for (UUID who : e.getValue().keySet()) {
                ServerPlayer p = server.getPlayerList().getPlayer(who);
                if (p != null && p.level() == maid.level()) PacketDistributor.sendToPlayer(p, pr);
            }
        }
    }

    @Nullable
    private static Planner.Searched searchOf(Path path) {
        return path instanceof BrainPath b ? b.plan.searched() : null;
    }

    static Payloads.PathView empty(int maid, int seq) {
        return new Payloads.PathView(maid, seq, false, 0, new int[0], new int[0], new int[0], new float[0], new byte[0], false, "", 0, new short[0], new short[0],
                new short[0], new float[0], new float[0], new byte[0]);
    }

    /** The path as sent: its steps (a door she opens on the way as move 127), and the search's blocks if wanted. */
    static Payloads.PathView view(EntityMaid maid, Path path, int seq, boolean withSearch) {
        BrainPath bp = path instanceof BrainPath b ? b : null;
        int n = Math.min(path.getNodeCount(), Payloads.PathView.MAX_STEPS);
        int[] xs = new int[n], ys = new int[n], zs = new int[n];
        float[] feet = new float[n];
        byte[] moves = new byte[n];
        for (int i = 0; i < n; i++) {
            Node node = path.getNode(i);
            xs[i] = node.x;
            ys[i] = node.y;
            zs[i] = node.z;
            feet[i] = bp != null ? bp.feet(i) : node.y;
            moves[i] = (byte) (bp != null ? bp.move(i).ordinal() : 0);
            if (bp != null && bp.move(i) == Planner.Move.WALK
                    && maid.level().getBlockState(new BlockPos(node.x, node.y, node.z)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
                moves[i] = (byte) 127;
            }
        }
        Planner.Searched sd = withSearch && bp != null ? bp.plan.searched() : null;
        int m = sd == null || n == 0 ? 0 : Math.min(sd.cells().length, Payloads.PathView.MAX_SEARCHED);
        short[] sx = new short[m], sy = new short[m], sz = new short[m];
        float[] st = new float[m], sf = new float[m];
        byte[] fl = new byte[m];
        int k = 0;
        for (int i = 0; i < m; i++) {
            long c = sd.cells()[i];
            int dx = BlockPos.getX(c) - xs[0], dy = BlockPos.getY(c) - ys[0], dz = BlockPos.getZ(c) - zs[0];
            if (Math.abs(dx) > Short.MAX_VALUE || Math.abs(dy) > Short.MAX_VALUE || Math.abs(dz) > Short.MAX_VALUE) continue;
            sx[k] = (short) dx;
            sy[k] = (short) dy;
            sz[k] = (short) dz;
            st[k] = sd.ticks()[i];
            sf[k] = sd.feet()[i];
            fl[k] = sd.flags()[i];
            k++;
        }
        boolean reached = bp != null ? bp.plan.reached() : path.canReach();
        String why = bp != null ? bp.plan.why() : "TLM's pathfinder";
        return new Payloads.PathView(maid.getId(), seq, bp == null, path.getNextNodeIndex(), xs, ys, zs, feet, moves, reached, why, k, sx, sy, sz, st, sf, fl);
    }

    @Nullable
    private static EntityMaid find(MinecraftServer server, UUID id) {
        for (ServerLevel l : server.getAllLevels()) {
            if (l.getEntity(id) instanceof EntityMaid m) return m;
        }
        return null;
    }
}
