package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import local.maidbrain.research.BlockCensus;
import local.maidbrain.senses.BlockKinds;
import local.maidbrain.senses.Noticeable.Kind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;

/**
 * 0.17.9 (step 8, layer 2's first piece): what she'd see blocks as, by the noticeable-blocks data map and the rules,
 * and the block census that lists it for the whole pack. Known answers for vanilla blocks and for Create, Spore and
 * TLM, which the dev server has.
 */
final class BlockKindsSelfTest {
    private BlockKindsSelfTest() {}

    /** id → the kind expected (null: not noticed), with the state property and the reason where it matters. */
    record Want(String id, Kind kind, String state, String why) {}

    static void run(MinecraftServer server) {
        BlockKinds.clear();
        List<Want> vanilla = List.of(
                new Want("minecraft:chest", Kind.CONTAINER, null, null), new Want("minecraft:barrel", Kind.CONTAINER, "open", null),
                new Want("minecraft:shulker_box", Kind.CONTAINER, null, null),
                new Want("minecraft:furnace", Kind.WORKSTATION, "lit", null), new Want("minecraft:crafting_table", Kind.WORKSTATION, null, null),
                new Want("minecraft:wheat", Kind.CROP, "age", null), new Want("minecraft:sweet_berry_bush", Kind.CROP, "age", null),
                new Want("minecraft:torch", Kind.LIGHT, null, null), new Want("minecraft:lantern", Kind.LIGHT, null, null),
                new Want("minecraft:redstone_lamp", Kind.LIGHT, "lit", null), new Want("minecraft:campfire", Kind.LIGHT, "lit", "campfire"),
                new Want("minecraft:fire", Kind.FIRE, null, "fire"), new Want("minecraft:soul_fire", Kind.FIRE, null, "fire"),
                new Want("minecraft:lava", Kind.FIRE, null, "lava"), new Want("minecraft:magma_block", Kind.FIRE, null, "magma"),
                new Want("minecraft:oak_door", Kind.DOOR, "open", null), new Want("minecraft:oak_fence_gate", Kind.DOOR, "open", null),
                new Want("minecraft:iron_trapdoor", Kind.DOOR, "open", null), new Want("minecraft:red_bed", Kind.BED, "occupied", null),
                new Want("minecraft:oak_sign", Kind.SIGN, null, null), new Want("minecraft:oak_hanging_sign", Kind.SIGN, null, null),
                new Want("minecraft:spawner", Kind.SPAWNER, null, null), new Want("minecraft:nether_portal", Kind.PORTAL, null, null),
                new Want("minecraft:end_portal_frame", Kind.PORTAL, null, null), new Want("minecraft:tnt", Kind.EXPLOSIVE, "unstable", null),
                new Want("minecraft:iron_ore", Kind.ORE, null, null), new Want("minecraft:bell", Kind.LANDMARK, null, null),
                new Want("minecraft:composter", Kind.LANDMARK, "level", null),
                new Want("minecraft:stone", null, null, null), new Want("minecraft:glass", null, null, null), new Want("minecraft:light", null, null, null),
                new Want("minecraft:glow_lichen", Kind.GLOW, null, "glows"), new Want("minecraft:brown_mushroom", null, null, null),
                new Want("minecraft:crying_obsidian", Kind.GLOW, null, "glows"), new Want("minecraft:cave_vines", Kind.GLOW, "berries", "glows"),
                new Want("minecraft:redstone_torch", Kind.LIGHT, "lit", "a light someone made"), new Want("minecraft:glowstone", Kind.LIGHT, null, "a light someone made"),
                new Want("minecraft:sculk_catalyst", null, null, null),
                new Want("minecraft:dispenser", Kind.MACHINE, null, "data map"), new Want("minecraft:vault", Kind.LANDMARK, null, "data map"),
                new Want("minecraft:powder_snow", Kind.HAZARD, null, "data map"), new Want("minecraft:wither_rose", Kind.HAZARD, null, "data map"),
                new Want("minecraft:oak_sapling", null, null, null), new Want("minecraft:oak_planks", null, null, null));
        List<Want> mods = List.of(
                new Want("create:mechanical_press", Kind.MACHINE, null, "data map"), new Want("create:water_wheel", Kind.MACHINE, null, "data map"),
                new Want("create:shaft", null, null, null), new Want("create:cogwheel", null, null, null),
                new Want("create:white_seat", Kind.SEAT, null, "data map"), new Want("create:item_vault", Kind.CONTAINER, null, "data map"),
                new Want("spore:biomass_block", Kind.INFECTION, null, "data map"), new Want("spore:infested_stone", Kind.INFECTION, null, "data map"),
                new Want("spore:lab_block", null, null, null),
                new Want("spore:bile", Kind.INFECTION, null, "data map"), new Want("spore:cabinet", Kind.CONTAINER, null, "data map"),
                new Want("create:lit_blaze_burner", Kind.MACHINE, null, "data map"), new Want("create:track_station", Kind.LANDMARK, null, "data map"), new Want("create:white_postbox", Kind.LANDMARK, null, "data map"),
                new Want("touhou_little_maid:maid_bed", Kind.BED, null, "data map"), new Want("touhou_little_maid:altar", Kind.LANDMARK, null, "data map"));
        for (List<Want> group : List.of(vanilla, mods)) {
            List<String> wrong = new ArrayList<>();
            for (Want w : group) {
                Block b = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(w.id())).orElse(null);
                if (b == null) {
                    wrong.add(w.id() + ": not in the dev server");
                    continue;
                }
                BlockKinds.Result r = BlockKinds.classify(b);
                boolean ok = w.kind() == null ? r == null
                        : r != null && r.kind() == w.kind() && (w.state() == null || w.state().equals(r.state())) && (w.why() == null || w.why().equals(r.why()));
                if (!ok) wrong.add(w.id() + " → " + (r == null ? "not noticed" : r.kind() + " " + r.state() + " (" + r.why() + ")"));
            }
            check("blocks (0.17.10): " + (group == vanilla ? "vanilla blocks by the rules: storage, workstations, crops, lights (a campfire a light, not fire; a redstone torch a light though dim), natural glow as glow (glow lichen, crying obsidian, cave vines by their berries; not a dim device), fire, lava, doors, beds, signs, spawners, portals, TNT, ores, landmarks, hazards, a dispenser as a machine and a trial vault as a landmark by the data map; stone, glass, the light block, a sapling not"
                    : "the pack's blocks by the data map: Create's machines but not its shafts, its seats and vaults, train stations and postboxes as landmarks, Spore's infection (bile too) and its cabinet as a container but not its lab blocks, TLM's maid bed and altar"), wrong.isEmpty(), wrong);
        }
        Block wheat = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("minecraft:wheat")), magma = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("minecraft:magma_block"));
        BlockKinds.Result w = BlockKinds.of(wheat), m = BlockKinds.of(magma);
        check("blocks: a field is one thing to her (crops make areas), magma counts for less than fire, a kept answer is the same as a fresh one",
                w != null && w.area() && m != null && m.weight() < Kind.FIRE.weight && w.equals(BlockKinds.classify(wheat)), w + " " + m);

        long t0 = System.nanoTime();
        List<BlockCensus.Row> rows = BlockCensus.take(server);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        int all = BuiltInRegistries.BLOCK.size();
        BlockCensus.Row shaft = rows.stream().filter(r -> r.id().equals("create:shaft")).findFirst().orElse(null);
        BlockCensus.Row lab = rows.stream().filter(r -> r.id().equals("spore:lab_block")).findFirst().orElse(null);
        check("census: every block, the unnoticed worth a look marked (a Create shaft as a kinetic block not listed, a Spore lab block as a Spore block not listed)",
                rows.size() == all && shaft != null && "a Create kinetic block not listed as a machine".equals(shaft.hint())
                        && lab != null && "a Spore block not listed as infection".equals(lab.hint()), rows.size() + "/" + all + " " + shaft + " " + lab);
        SelfTest.LOG.info("[SELFTEST] CALIBRATE block census: " + all + " blocks in " + ms + " ms, " + rows.stream().filter(r -> r.result() != null).count() + " noticed, "
                + rows.stream().filter(r -> r.hint() != null).count() + " worth a look");
        Path file = BlockCensus.write(rows, ms);
        String text = "";
        try {
            text = file == null ? "" : Files.readString(file);
        } catch (Exception ignored) {
        }
        check("census: the file has its sections, with the kinds and why, and what errand storage holds (a chest 27 slots, takes anything)", file != null && text.contains("## By kind") && text.contains("## By mod")
                && text.contains("## Errand storage") && text.contains("minecraft:chest\tChest\t27\tyes")
                && text.contains("## Noticed") && text.contains("## Worth a look") && text.contains("machine\t4\tcreate:mechanical_press")
                && text.contains("fire\t3\tminecraft:magma_block"), file);
    }
}
