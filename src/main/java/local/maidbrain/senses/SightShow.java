package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import local.maidbrain.net.Payloads;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Seeing what she sees (0.18.0): {@code /maidbrain sight show|hide [maid]}, the ray visualiser (each of her glances
 * sent to whoever watches, drawn by the client's {@code SightLines}); {@code /maidbrain sight tune [name value | reset]},
 * her sight's numbers for this session ({@link SightTuning}); {@code /maidbrain sight memory [maid]}, what she
 * remembers of blocks.
 */
public final class SightShow {
    /** Per maid, the players watching her glances. */
    private static final Map<UUID, Set<UUID>> SHOWN = new HashMap<>();
    /** The last view sent (tests). */
    @Nullable
    public static Payloads.SightView last;

    private SightShow() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SightShow::onCommands);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SHOWN.values().forEach(s -> s.remove(e.getEntity().getUUID())));
    }

    public static boolean watched(EntityMaid maid) {
        Set<UUID> s = SHOWN.get(maid.getUUID());
        return s != null && !s.isEmpty();
    }

    /** Someone watches her glances (tests: no player, only the view kept in {@link #last}). */
    public static void watch(EntityMaid maid, UUID player, boolean on) {
        if (on) SHOWN.computeIfAbsent(maid.getUUID(), k -> new HashSet<>()).add(player);
        else {
            Set<UUID> s = SHOWN.get(maid.getUUID());
            if (s != null) {
                s.remove(player);
                if (s.isEmpty()) SHOWN.remove(maid.getUUID());
            }
        }
    }

    /** The glance as the client draws it. */
    public static Payloads.SightView view(EntityMaid maid, BlockSight.Trace t, @org.jetbrains.annotations.Nullable List<Sight.Look> creatures, float yaw, float pitch) {
        Vec3 eye = maid.getEyePosition();
        int n = Math.min(Payloads.SightView.MAX_RAYS, t.rays.size());
        float[] rays = new float[n * 3];
        byte[] ok = new byte[n];
        for (int i = 0; i < n; i++) {
            double[] r = t.rays.get(i);
            rays[i * 3] = (float) r[0];
            rays[i * 3 + 1] = (float) r[1];
            rays[i * 3 + 2] = (float) r[2];
            ok[i] = (byte) r[3];
        }
        int m = Math.min(Payloads.SightView.MAX_BLOCKS, t.looks.size());
        int[] bx = new int[m], by = new int[m], bz = new int[m];
        byte[] st = new byte[m], kd = new byte[m];
        for (int i = 0; i < m; i++) {
            BlockSight.Look l = t.looks.get(i);
            bx[i] = l.pos().getX();
            by[i] = l.pos().getY();
            bz[i] = l.pos().getZ();
            st[i] = (byte) l.status().ordinal();
            kd[i] = (byte) (l.kind() == null ? -1 : l.kind().kind().ordinal());
        }
        int k = creatures == null ? 0 : Math.min(Payloads.SightView.MAX_CREATURES, creatures.size());
        float[] cb = new float[k * 6];
        byte[] cs = new byte[k];
        for (int i = 0; i < k; i++) {
            net.minecraft.world.phys.AABB b = creatures.get(i).box();
            cb[i * 6] = (float) b.minX;
            cb[i * 6 + 1] = (float) b.minY;
            cb[i * 6 + 2] = (float) b.minZ;
            cb[i * 6 + 3] = (float) b.maxX;
            cb[i * 6 + 4] = (float) b.maxY;
            cb[i * 6 + 5] = (float) b.maxZ;
            cs[i] = (byte) creatures.get(i).status().ordinal();
        }
        return new Payloads.SightView(maid.getId(), (float) eye.x, (float) eye.y, (float) eye.z, yaw, pitch,
                (float) SightTuning.get(SightTuning.Key.CENTRE), (float) SightTuning.get(SightTuning.Key.SIDE), (float) SightTuning.range(),
                rays, ok, bx, by, bz, st, kd, cb, cs);
    }

    public static void send(EntityMaid maid, BlockSight.Trace t, @org.jetbrains.annotations.Nullable List<Sight.Look> creatures, float yaw, float pitch) {
        Set<UUID> s = SHOWN.get(maid.getUUID());
        if (s == null || s.isEmpty() || maid.getServer() == null) return;
        Payloads.SightView v = view(maid, t, creatures, yaw, pitch);
        last = v;
        for (UUID id : s) {
            ServerPlayer p = maid.getServer().getPlayerList().getPlayer(id);
            if (p != null && p.level() == maid.level()) PacketDistributor.sendToPlayer(p, v);
        }
    }

    /** The last heard view sent (tests). */
    @Nullable
    public static Payloads.HeardView lastHeard;

    /** 0.22.0: what she heard, to whoever watches her (tests: kept in {@link #lastHeard}). */
    public static void sendHeard(EntityMaid maid, Payloads.HeardView v) {
        Set<UUID> s = SHOWN.get(maid.getUUID());
        if (s == null || s.isEmpty()) return;
        lastHeard = v;
        if (maid.getServer() == null) return;
        for (UUID id : s) {
            ServerPlayer p = maid.getServer().getPlayerList().getPlayer(id);
            if (p != null && p.level() == maid.level()) PacketDistributor.sendToPlayer(p, v);
        }
    }

    static Payloads.SightView hidden(int maid) {
        return new Payloads.SightView(maid, 0, 0, 0, 0, 0, 0, 0, 0, new float[0], new byte[0], new int[0], new int[0], new int[0], new byte[0], new byte[0],
                new float[0], new byte[0]);
    }

    static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("maidbrain").then(Commands.literal("sight")
                .then(Commands.literal("show").executes(c -> show(c, null, true))
                        .then(Commands.argument("maid", EntityArgument.entity()).executes(c -> show(c, EntityArgument.getEntity(c, "maid"), true))))
                .then(Commands.literal("hide").executes(c -> show(c, null, false))
                        .then(Commands.argument("maid", EntityArgument.entity()).executes(c -> show(c, EntityArgument.getEntity(c, "maid"), false))))
                .then(Commands.literal("memory").executes(c -> memory(c, null))
                        .then(Commands.literal("kind").then(Commands.argument("kind", StringArgumentType.word()).suggests(SightShow::kinds)
                                .executes(c -> memoryKind(c, null, StringArgumentType.getString(c, "kind")))))
                        .then(Commands.argument("maid", EntityArgument.entity()).executes(c -> memory(c, EntityArgument.getEntity(c, "maid")))
                                .then(Commands.literal("kind").then(Commands.argument("kind", StringArgumentType.word()).suggests(SightShow::kinds)
                                        .executes(c -> memoryKind(c, EntityArgument.getEntity(c, "maid"), StringArgumentType.getString(c, "kind")))))))
                .then(Commands.literal("tune").executes(SightShow::tuneList)
                        .then(Commands.literal("reset").executes(SightShow::tuneReset))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(SightTuning.Key.values()).map(k -> k.id), b))
                                .then(Commands.argument("value", DoubleArgumentType.doubleArg()).executes(SightShow::tuneSet))))));
    }

    @Nullable
    static EntityMaid nearestOwn(ServerPlayer player) {
        EntityMaid best = null;
        double bd = Double.MAX_VALUE;
        for (EntityMaid m : player.serverLevel().getEntitiesOfClass(EntityMaid.class, player.getBoundingBox().inflate(32))) {
            if (!player.getUUID().equals(m.getOwnerUUID())) continue;
            double dd = m.distanceToSqr(player);
            if (dd < bd) {
                bd = dd;
                best = m;
            }
        }
        return best;
    }

    @Nullable
    static EntityMaid pick(CommandContext<CommandSourceStack> c, @Nullable Entity named) throws CommandSyntaxException {
        if (named instanceof EntityMaid m) return m;
        if (named != null) {
            c.getSource().sendFailure(Component.literal("Maid Brain: that isn't a maid."));
            return null;
        }
        EntityMaid m = nearestOwn(c.getSource().getPlayerOrException());
        if (m == null) c.getSource().sendFailure(Component.literal("Maid Brain: no maid of yours within 32 blocks (or name one: @e[type=touhou_little_maid:maid,limit=1,sort=nearest])."));
        return m;
    }

    private static int show(CommandContext<CommandSourceStack> c, @Nullable Entity named, boolean on) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        EntityMaid maid = pick(c, named);
        if (maid == null) return 0;
        String name = maid.getName().getString();
        watch(maid, player.getUUID(), on);
        if (on) {
            c.getSource().sendSuccess(() -> Component.literal("Maid Brain: showing " + name + "'s glances (" + SightTuning.glanceTicks()
                    + " ticks apart): lines green where they got through, red where stopped; blocks she saw in their kind's colour, "
                    + "dim at the side of her view; turned away: grey out of view, blue too far, purple too dark, red hidden, white left for later; "
                    + "her field of view cyan (centre) and teal (side)." + (BlockSight.enabled() ? "" : " Her block sight is off (senses.blockSight).")
                    + (Hearing.enabled() ? " Sounds (0.22.0): a box at each, with a line to her head: green heard clearly, yellow faintly, blue one she's "
                    + "used to, grey and crossed out under her threshold, magenta skipped (line limit); brighter when louder at her ears; a white "
                    + "cross where she thinks it was. Tune: hearThreshold and muffleSolid, muffleWool... in /maidbrain sight tune." : "")), false);
        } else {
            PacketDistributor.sendToPlayer(player, hidden(maid.getId()));
            c.getSource().sendSuccess(() -> Component.literal("Maid Brain: no longer showing " + name + "'s glances."), false);
        }
        return 1;
    }

    private static int memory(CommandContext<CommandSourceStack> c, @Nullable Entity named) throws CommandSyntaxException {
        EntityMaid maid = pick(c, named);
        if (maid == null) return 0;
        String name = maid.getName().getString();
        if (!maid.hasData(BlockMemory.DATA.get()) || BlockMemory.of(maid).size() == 0) {
            c.getSource().sendSuccess(() -> Component.literal("Maid Brain: " + name + " remembers no blocks yet."), false);
            return 1;
        }
        BlockMemory.Store s = BlockMemory.of(maid);
        String dim = BlockMemory.dim(maid.level());
        long now = maid.level().getGameTime();
        Map<Noticeable.Kind, Integer> byKind = new java.util.EnumMap<>(Noticeable.Kind.class);
        int areas = 0, inAreas = 0;
        for (BlockMemory.Entry e : s.all()) {
            byKind.merge(e.kind, 1, Integer::sum);
            if (e.isArea()) {
                areas++;
                inAreas += e.count();
            }
        }
        List<BlockMemory.Entry> here = new ArrayList<>(s.in(dim));
        BlockPos at = maid.blockPosition();
        here.sort(Comparator.comparingDouble(e -> Recall.nearest(e, Vec3.atCenterOf(at))));
        StringBuilder sb = new StringBuilder("Maid Brain: " + name + " remembers " + s.size() + " things (of " + BlockMemory.cap() + ")"
                + (areas > 0 ? ", " + areas + " of them areas of " + inAreas + " blocks" : "") + ": ");
        List<String> kinds = new ArrayList<>();
        byKind.forEach((k, n) -> kinds.add(n + " " + k.getSerializedName()));
        sb.append(String.join(", ", kinds)).append(". Nearest: ");
        List<String> near = new ArrayList<>();
        for (BlockMemory.Entry e : here.subList(0, Math.min(8, here.size()))) {
            near.add(BlockWords.entry(e) + " at " + (e.isArea() ? e.centre() : e.blockPos()).toShortString() + ", seen " + ago(now - e.last));
        }
        sb.append(near.isEmpty() ? "none in this dimension" : String.join("; ", near)).append(". Glances: ").append(BlockSight.stats()).append('.');
        // 0.20.0: creatures
        sb.append(" Creatures: ").append(Tracks.summary(maid, now, 4)).append(". ").append(Sight.stats()).append('.');
        // 0.22.0: sounds
        sb.append(" Heard: ").append(Hearing.recentWords(maid, 4)).append(". Hearing: ").append(Hearing.stats()).append('.');
        String rec = Recorder.stats(); // 0.23.0
        if (rec != null) sb.append(" Recording: ").append(rec).append(Recorder.recording(maid.getUUID()) ? ", her own among them" : "").append('.');
        c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> kinds(CommandContext<CommandSourceStack> c,
                                                                                                   com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        return SharedSuggestionProvider.suggest(java.util.Arrays.stream(Noticeable.Kind.values()).map(Noticeable.Kind::getSerializedName), b);
    }

    /** 0.18.1: the blocks of one kind she remembers, nearest first, with their ids (to tell what a box in the drawing is). */
    private static int memoryKind(CommandContext<CommandSourceStack> c, @Nullable Entity named, String kindName) throws CommandSyntaxException {
        EntityMaid maid = pick(c, named);
        if (maid == null) return 0;
        Noticeable.Kind kind = null;
        for (Noticeable.Kind k : Noticeable.Kind.values()) if (k.getSerializedName().equalsIgnoreCase(kindName)) kind = k;
        if (kind == null) {
            c.getSource().sendFailure(Component.literal("Maid Brain: no such kind; these are: "
                    + String.join(", ", java.util.Arrays.stream(Noticeable.Kind.values()).map(Noticeable.Kind::getSerializedName).toList()) + "."));
            return 0;
        }
        String name = maid.getName().getString();
        long now = maid.level().getGameTime();
        String dim = BlockMemory.dim(maid.level());
        BlockPos at = maid.blockPosition();
        List<BlockMemory.Entry> list = new ArrayList<>();
        if (maid.hasData(BlockMemory.DATA.get())) for (BlockMemory.Entry e : BlockMemory.of(maid).in(dim)) if (e.kind == kind) list.add(e);
        list.sort(Comparator.comparingDouble(e -> Recall.nearest(e, Vec3.atCenterOf(at))));
        List<String> parts = new ArrayList<>();
        for (BlockMemory.Entry e : list.subList(0, Math.min(12, list.size()))) {
            parts.add(BlockWords.entry(e) + " (" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(e.block) + (e.isArea() ? "…" : "") + ")"
                    + " at " + (e.isArea() ? e.centre() : e.blockPos()).toShortString() + ", seen " + ago(now - e.last));
        }
        Noticeable.Kind k = kind;
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: " + name + " remembers " + list.size() + " " + k.getSerializedName()
                + (list.size() == 1 ? " thing" : " things") + " in this dimension" + (list.isEmpty() ? "." : ", nearest first: " + String.join("; ", parts)
                + (list.size() > 12 ? "; and " + (list.size() - 12) + " more." : "."))), false);
        return 1;
    }

    static String ago(long ticks) {
        if (ticks < 40) return "just now";
        if (ticks < 1200) return (ticks / 20) + " s ago";
        if (ticks < 72000) return (ticks / 1200) + " min ago";
        return String.format(Locale.ROOT, "%.1f days ago", ticks / 24000.0);
    }

    private static boolean mayTune(CommandSourceStack src) {
        if (src.hasPermission(2)) return true;
        ServerPlayer p = src.getPlayer();
        return p != null && src.getServer().isSingleplayerOwner(p.getGameProfile());
    }

    private static int tuneList(CommandContext<CommandSourceStack> c) {
        List<String> parts = new ArrayList<>();
        for (SightTuning.Key k : SightTuning.Key.values()) {
            parts.add(k.id + " " + fmt(SightTuning.get(k)) + (SightTuning.tuned(k) ? " (config " + fmt(k.configured()) + ")" : ""));
        }
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: her sight now: " + String.join(", ", parts)
                + ". Set one for this session: /maidbrain sight tune <name> <value>; back to the config: /maidbrain sight tune reset. Glances so far: "
                + BlockSight.stats() + "."), false);
        return 1;
    }

    private static int tuneSet(CommandContext<CommandSourceStack> c) {
        if (!mayTune(c.getSource())) {
            c.getSource().sendFailure(Component.literal("Maid Brain: tuning her sight needs operator rights (or the single-player world's owner)."));
            return 0;
        }
        SightTuning.Key k = SightTuning.Key.byId(StringArgumentType.getString(c, "name"));
        if (k == null) {
            c.getSource().sendFailure(Component.literal("Maid Brain: no such number; these are: "
                    + String.join(", ", java.util.Arrays.stream(SightTuning.Key.values()).map(x -> x.id).toList()) + "."));
            return 0;
        }
        double v = SightTuning.set(k, DoubleArgumentType.getDouble(c, "value"));
        BlockSight.resetStats();
        Sight.resetStats();
        Hearing.resetStats();
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: " + k.id + " (" + k.what + ") is " + fmt(v) + " for this session (config "
                + fmt(k.configured()) + "; bounds " + fmt(k.min) + " to " + fmt(k.max) + ")."), false);
        return 1;
    }

    private static int tuneReset(CommandContext<CommandSourceStack> c) {
        if (!mayTune(c.getSource())) {
            c.getSource().sendFailure(Component.literal("Maid Brain: tuning her sight needs operator rights (or the single-player world's owner)."));
            return 0;
        }
        SightTuning.reset();
        BlockSight.resetStats();
        Sight.resetStats();
        Hearing.resetStats();
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: her sight's numbers are the config's again."), false);
        return 1;
    }

    static String fmt(double v) {
        return v == Math.rint(v) && Math.abs(v) < 1e9 ? Long.toString((long) v) : String.format(Locale.ROOT, "%.3f", v);
    }
}
