package local.maidbrain.research;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import local.maidbrain.MaidBrain;
import local.maidbrain.senses.BlockKinds;
import local.maidbrain.senses.Noticeable.Kind;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * The block census (0.17.9, step 8 layer 2's first piece): every block in the pack, sorted into the kinds she'd see it
 * as ({@link BlockKinds}: the noticeable-blocks data map, then rules), with why, and a list of blocks worth a look
 * because they might count but don't (an inventory that isn't storage, a Create machine not listed, a name that sounds
 * like a stove or a bomb). {@code /maidbrain census blocks} writes {@code logs/maidbrain-blocks-<time>.txt}. It only
 * reads the registry; it changes nothing in the game.
 */
public final class BlockCensus {
    /** One block in the census. */
    public record Row(String id, String mod, String name, @Nullable BlockKinds.Result result, @Nullable String hint, @Nullable String storage) {
        Row(String id, String mod, String name, @Nullable BlockKinds.Result result, @Nullable String hint) {
            this(id, mod, name, result, hint, null);
        }
    }

    /** 0.17.10: what a container her errands use gives her: its slots, and whether a cobblestone would go in. */
    static final String ERRAND_RULE = "storage (her errands' rule)";

    /** Names that sound like something she'd notice, for blocks no rule or entry counts (checked in this order). */
    static final Map<String, Pattern> HINTS = new LinkedHashMap<>();

    static {
        HINTS.put("sounds like an explosive", Pattern.compile("bomb|(^|_)mines?($|_)|shell|charge|cartridge|caseless|explosive|tnt|warhead|keg|grenade|nuke|detonat"));
        HINTS.put("sounds like a workstation", Pattern.compile("oven|stove|kiln|furnace|grill|cook|kettle|skillet|cutting_board|_press$|smoker|anvil|forge|crafting|crafter|workbench|gun_bench|exo_suit_bench|pottery_table|spit$"));
        HINTS.put("sounds like a machine", Pattern.compile("engine|generator|motor|turbine|pump($|_)|reactor|compressor|mixer|drill|(^|_)saw($|_)|deployer|bearing|dynamo|boiler"));
        HINTS.put("sounds like a seat or bed", Pattern.compile("seat|sleeping_bag|(^|_)bed($|_)|bench|chair|stool|sofa|couch"));
        HINTS.put("sounds like a light", Pattern.compile("lamp|lantern|(^|_)lights?($|_)|candle|torch|searchlight|floodlight|headlight"));
        HINTS.put("sounds like storage", Pattern.compile("crate|cabinet|drawer|fridge|(^|_)safe($|_)|barrel|chest|vault|shelf|locker|cupboard|wardrobe|dresser"));
        HINTS.put("sounds like a portal", Pattern.compile("portal"));
    }

    private BlockCensus() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BlockCensus::onCommands);
    }

    /** {@code /maidbrain census blocks}; anyone may use it (it only reads). */
    static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("maidbrain").then(Commands.literal("census").then(Commands.literal("blocks").executes(BlockCensus::cmdBlocks))));
    }

    static int cmdBlocks(CommandContext<CommandSourceStack> c) {
        long t0 = System.nanoTime();
        List<Row> rows = take(c.getSource().getServer());
        long ms = (System.nanoTime() - t0) / 1_000_000;
        Path file = write(rows, ms);
        long noticed = rows.stream().filter(r -> r.result() != null).count(), hinted = rows.stream().filter(r -> r.hint() != null).count();
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: block census: " + rows.size() + " blocks, " + noticed + " she'd notice, " + hinted
                + " worth a look (" + ms + " ms); " + (file == null ? "the file couldn't be written (see the log)." : "written to logs/" + file.getFileName() + ".")), false);
        return 1;
    }

    /** Every registered block, as she'd see it. */
    public static List<Row> take(MinecraftServer server) {
        List<Row> out = new ArrayList<>();
        for (Block b : BuiltInRegistries.BLOCK) {
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(b);
            String name;
            try {
                name = b.getName().getString();
            } catch (RuntimeException e) {
                name = key.toString();
            }
            BlockKinds.Result r;
            try {
                r = BlockKinds.classify(b);
            } catch (RuntimeException e) { // one mod's odd block shouldn't stop the census
                MaidBrain.LOG.warn("Maid Brain: block census: {} couldn't be judged", key, e);
                r = null;
            }
            String storage = r != null && ERRAND_RULE.equals(r.why()) ? storageCheck(server, b) : null;
            out.add(new Row(key.toString(), key.getNamespace(), name, r, r == null ? hint(server, b, key) : null, storage));
        }
        return out;
    }

    /**
     * A container her errands use, tried with a block entity made at the origin: "slots\ttakes anything" (yes, no, or
     * why it couldn't be told). Furniture storage came in by name (0.17.10); this shows which really is a box for anything.
     */
    static String storageCheck(MinecraftServer server, Block b) {
        net.minecraft.world.level.block.state.BlockState st = b.defaultBlockState();
        net.minecraft.world.level.block.entity.BlockEntity be = BlockKinds.newEntity(b, st);
        if (be == null) return "\tno block entity";
        net.minecraft.world.item.ItemStack stone = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE);
        try {
            if (be instanceof net.minecraft.world.Container c) {
                boolean takes = false;
                for (int i = 0; i < c.getContainerSize() && !takes; i++) takes = c.canPlaceItem(i, stone);
                return c.getContainerSize() + "\t" + (takes ? "yes" : "no");
            }
            net.neoforged.neoforge.items.IItemHandler h = Capabilities.ItemHandler.BLOCK.getCapability(server.overworld(), BlockPos.ZERO, st, be, null);
            if (h == null) return "\tno item handler (without a world)";
            boolean takes = false;
            for (int i = 0; i < h.getSlots() && !takes; i++) takes = h.insertItem(i, stone.copy(), true).isEmpty();
            return h.getSlots() + "\t" + (takes ? "yes" : "no");
        } catch (RuntimeException e) {
            return "\tcouldn't tell (" + e.getClass().getSimpleName() + ")";
        }
    }

    /** Why a block nothing counts might still be worth counting, or null. */
    @Nullable
    static String hint(MinecraftServer server, Block b, ResourceLocation key) {
        BlockState st = b.defaultBlockState();
        if (st.isAir()) return null;
        if (key.getNamespace().equals("spore")) return "a Spore block not listed as infection";
        BlockEntity be = BlockKinds.newEntity(b, st);
        if (be != null && inventory(server, be)) return "has an inventory, not storage for her errands";
        if (kinetic(b)) return "a Create kinetic block not listed as a machine";
        String path = key.getPath().replaceAll("light_(blue|gray)", "lb"); // the colours aren't lights
        for (Map.Entry<String, Pattern> h : HINTS.entrySet()) if (h.getValue().matcher(path).find()) return h.getKey();
        int light = BlockKinds.maxLight(b);
        if (light > 0) return "gives a little light (" + light + ")";
        return null;
    }

    static boolean inventory(MinecraftServer server, BlockEntity be) {
        if (be instanceof Container) return true;
        try {
            return Capabilities.ItemHandler.BLOCK.getCapability(server.overworld(), BlockPos.ZERO, be.getBlockState(), be, null) != null;
        } catch (Throwable t) { // a provider that needs the block in a world
            return false;
        }
    }

    /** A Create kinetic block (shafts, cogs, machines...), by its class, without needing Create on the class path. */
    static boolean kinetic(Block b) {
        for (Class<?> c = b.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().equals("com.simibubi.create.content.kinetics.base.KineticBlock")) return true;
        }
        return false;
    }

    @Nullable
    public static Path write(List<Row> rows, long ms) {
        StringBuilder sb = new StringBuilder();
        long noticed = rows.stream().filter(r -> r.result() != null).count();
        Map<String, int[]> mods = new TreeMap<>(); // blocks, noticed, worth a look
        for (Row r : rows) {
            int[] m = mods.computeIfAbsent(r.mod(), k -> new int[3]);
            m[0]++;
            if (r.result() != null) m[1]++;
            if (r.hint() != null) m[2]++;
        }
        sb.append("Maid Brain block census, ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .append(": ").append(rows.size()).append(" blocks from ").append(mods.size()).append(" mods, ").append(noticed)
                .append(" she'd notice (").append(ms).append(" ms).\n");
        sb.append("Kinds come from the noticeable-blocks data map (data/<ns>/data_maps/block/noticeable.json) and then rules by kind of block;\n");
        sb.append("#maidbrain:noticeable/ignored keeps a block out. Tab-separated.\n\n");

        sb.append("## By kind\nkind\tblocks\tweight\tfrom the data map\n");
        Map<Kind, List<Row>> byKind = new EnumMap<>(Kind.class);
        for (Row r : rows) if (r.result() != null) byKind.computeIfAbsent(r.result().kind(), k -> new ArrayList<>()).add(r);
        for (Kind k : Kind.values()) {
            List<Row> l = byKind.getOrDefault(k, List.of());
            sb.append(k.getSerializedName()).append('\t').append(l.size()).append('\t').append(k.weight).append('\t')
                    .append(l.stream().filter(r -> r.result().why().equals("data map")).count()).append('\n');
        }
        sb.append("not noticed\t").append(rows.size() - noticed).append("\t\t\n\n");

        sb.append("## By mod\nmod\tblocks\tnoticed\tworth a look\n");
        mods.entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<String, int[]> e) -> -e.getValue()[0]))
                .forEach(e -> sb.append(e.getKey()).append('\t').append(e.getValue()[0]).append('\t').append(e.getValue()[1]).append('\t').append(e.getValue()[2]).append('\n'));
        sb.append('\n');

        sb.append("## Noticed\nkind\tweight\tid\tname\tstate\tarea\twhy\n");
        for (Kind k : Kind.values()) {
            List<Row> l = new ArrayList<>(byKind.getOrDefault(k, List.of()));
            l.sort(Comparator.comparing(Row::id));
            for (Row r : l) {
                BlockKinds.Result x = r.result();
                sb.append(k.getSerializedName()).append('\t').append(x.weight()).append('\t').append(r.id()).append('\t').append(r.name()).append('\t')
                        .append(x.state() == null ? "" : x.state()).append('\t').append(x.area() ? "area" : "").append('\t').append(x.why()).append('\n');
            }
        }
        sb.append('\n');

        List<Row> errand = rows.stream().filter(r -> r.storage() != null).sorted(Comparator.comparing(Row::id)).toList();
        long refused = errand.stream().filter(r -> !r.storage().endsWith("\tyes")).count();
        sb.append("## Errand storage (").append(errand.size()).append(" kinds of container her errands use; ").append(refused)
                .append(" didn't take a cobblestone or couldn't be told)\nid\tname\tslots\ttakes anything\n");
        for (Row r : errand) sb.append(r.id()).append('\t').append(r.name()).append('\t').append(r.storage()).append('\n');
        sb.append('\n');

        sb.append("## Worth a look (not noticed now)\nwhy\tid\tname\n");
        Map<String, List<Row>> byHint = new TreeMap<>();
        for (Row r : rows) if (r.hint() != null) byHint.computeIfAbsent(r.hint(), k -> new ArrayList<>()).add(r);
        for (Map.Entry<String, List<Row>> e : byHint.entrySet()) {
            e.getValue().sort(Comparator.comparing(Row::id));
            for (Row r : e.getValue()) sb.append(e.getKey()).append('\t').append(r.id()).append('\t').append(r.name()).append('\n');
        }

        Path dir = FMLPaths.GAMEDIR.get().resolve("logs");
        Path file = dir.resolve("maidbrain-blocks-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".txt");
        try {
            Files.createDirectories(dir);
            Files.writeString(file, sb.toString());
            return file;
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: the block census couldn't be written to {}", file, e);
            return null;
        }
    }
}
