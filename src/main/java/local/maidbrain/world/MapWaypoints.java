package local.maidbrain.world;

import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Xaero's Minimap's waypoints as household places (0.12.0): in single player the waypoint files are on this computer,
 * {@code xaero/minimap/<save folder>/<dim folder>/*.txt}, in Xaero's own line format
 * ({@code waypoint:name:initials:x:y:z:color:disabled:type:set:...}, ':' in names written as "§§", "~" for no height).
 * Read-only and live: what's on the map now (re-read when a file changes); for the maids of the player whose game it
 * is; normal waypoints only (not deaths), not the ones hidden on the map. A household place by the same name wins.
 */
public final class MapWaypoints {
    /** {@link Places.Place#markedBy()} of a waypoint from the map. */
    public static final String MARKED_BY = "your master's map";
    /** How often the files are looked at again for changes, in ms. */
    static final long RECHECK_MS = 2000;

    /** Test seam: a waypoint folder and the owner it belongs to, instead of single player's own. */
    public static volatile Path testRoot;
    public static volatile UUID testOwner;

    private record Cache(Path root, Map<Path, Long> stamps, List<Places.Place> places) {}

    private static volatile Cache cache;
    private static volatile long checkedAt;
    /** Waypoints without a height on the map (Xaero's "~"): placed at the surface when one is used. */
    private static final Set<Places.Place> NO_HEIGHT = Collections.synchronizedSet(new HashSet<>());

    private MapWaypoints() {}

    public static boolean fromMap(Places.Place p) {
        return MARKED_BY.equals(p.markedBy());
    }

    /** The folder of this world's waypoints, if they belong to this owner (single player's player), else null. */
    @Nullable
    static Path root(MinecraftServer server, UUID owner) {
        if (!MaidBrainConfig.MAP_WAYPOINTS.get()) return null;
        if (testRoot != null) return owner.equals(testOwner) ? testRoot : null;
        if (!server.isSingleplayer() || server.getSingleplayerProfile() == null || !owner.equals(server.getSingleplayerProfile().getId())) return null;
        Path save = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        return save == null ? null : FMLPaths.GAMEDIR.get().resolve("xaero").resolve("minimap").resolve(save.toString());
    }

    /** The map's waypoints as places, for this owner (none if they aren't single player's player). */
    public static List<Places.Place> places(MinecraftServer server, UUID owner) {
        Path root = root(server, owner);
        if (root == null) return List.of();
        Cache c = cache;
        long now = System.currentTimeMillis();
        if (c != null && c.root().equals(root) && now - checkedAt < RECHECK_MS) return c.places();
        checkedAt = now;
        Map<Path, Long> stamps = stamps(root);
        if (c != null && c.root().equals(root) && c.stamps().equals(stamps)) return c.places();
        List<Places.Place> read = read(server, root, stamps.keySet());
        cache = new Cache(root, stamps, read);
        return read;
    }

    private static Map<Path, Long> stamps(Path root) {
        Map<Path, Long> out = new LinkedHashMap<>();
        if (!Files.isDirectory(root)) return out;
        try (Stream<Path> dims = Files.list(root)) {
            for (Path dim : dims.filter(Files::isDirectory).filter(d -> d.getFileName().toString().startsWith("dim%")).sorted().toList()) {
                try (Stream<Path> files = Files.list(dim)) {
                    for (Path f : files.filter(f -> f.getFileName().toString().endsWith(".txt")).sorted().toList()) {
                        out.put(f, Files.getLastModifiedTime(f).toMillis());
                    }
                }
            }
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't read the map's waypoint folder {}: {}", root, e.toString());
        }
        return out;
    }

    static List<Places.Place> read(MinecraftServer server, Path root, Iterable<Path> files) {
        List<Places.Place> out = new ArrayList<>();
        Set<String> names = new HashSet<>();
        NO_HEIGHT.clear();
        for (Path f : files) {
            String dim = dimension(f.getParent().getFileName().toString());
            if (dim == null) continue;
            List<String> lines;
            try {
                lines = Files.readAllLines(f, StandardCharsets.UTF_8);
            } catch (IOException e) {
                MaidBrain.LOG.warn("Maid Brain: couldn't read the map's waypoints in {}: {}", f, e.toString());
                continue;
            }
            for (String line : lines) {
                Places.Place p = parse(line, dim);
                if (p == null || !names.add(Places.key(p.name()))) continue; // the first of a name only
                if (p.pos().getY() == Integer.MIN_VALUE) {
                    p = new Places.Place(p.name(), p.dim(), surface(server, p.dim(), p.pos(), false), p.note() + " (no height on the map)", p.markedBy(), p.day());
                    NO_HEIGHT.add(p);
                }
                out.add(p);
            }
        }
        return List.copyOf(out);
    }

    /** One line of a waypoint file as a place: normal, shown waypoints only; y MIN_VALUE when it has none ("~"). */
    @Nullable
    /** 0.21.6: the waypoint set Maid Brain keeps for her places on the master's map (client side, see client.XaeroPlaces). */
    public static final String OWN_SET = "Maid Brain";

    public static Places.Place parse(String line, String dim) {
        if (!line.startsWith("waypoint:")) return null;
        String[] a = line.split(":");
        if (a.length < 10) return null;
        try {
            String name = a[1].replace("§§", ":").trim();
            if (name.isEmpty() || a[7].equals("true") || Integer.parseInt(a[8]) != 0) return null; // hidden, or a death
            int x = Integer.parseInt(a[3]), z = Integer.parseInt(a[5]);
            int y = a[4].equals("~") ? Integer.MIN_VALUE : Integer.parseInt(a[4]);
            String set = a[9];
            if (set.equals(OWN_SET)) return null; // 0.21.6: Maid Brain's own mirror of the household's places
            String note = "a waypoint on your master's map" + (set.equals("gui.xaero_default") ? "" : " (set " + set.replace("§§", ":") + ")");
            if (name.length() > Places.MAX_NAME) name = name.substring(0, Places.MAX_NAME);
            return new Places.Place(name, dim, new BlockPos(x, y, z), note, MARKED_BY, 0);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Xaero's dimension folder name ("dim%0", "dim%-1", "dim%1", "dim%mod$path") as a dimension id. */
    @Nullable
    public static String dimension(String folder) {
        if (!folder.startsWith("dim%")) return null;
        String id = folder.substring(4);
        return switch (id) {
            case "0" -> "minecraft:overworld";
            case "-1" -> "minecraft:the_nether";
            case "1" -> "minecraft:the_end";
            default -> {
                int i = id.indexOf('$');
                if (i <= 0) yield null;
                String path = id.substring(i + 1).replace('%', '/');
                while (path.endsWith(",")) path = path.substring(0, path.length() - 1) + "."; // Xaero writes trailing dots as commas
                yield id.substring(0, i) + ":" + path;
            }
        };
    }

    /** A waypoint without a height, given the ground's height there (loading that one chunk if {@code load}). */
    static BlockPos surface(MinecraftServer server, String dim, BlockPos p, boolean load) {
        ResourceLocation rl = ResourceLocation.tryParse(dim);
        ServerLevel level = rl == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, rl));
        if (level != null && load) {
            level.getChunk(p.getX() >> 4, p.getZ() >> 4);
            return new BlockPos(p.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()), p.getZ());
        }
        // Not loading: only a chunk already loaded (getChunkNow is null off the server thread, so this never blocks).
        var chunk = level == null ? null : level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
        if (chunk != null) return new BlockPos(p.getX(), chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX() & 15, p.getZ() & 15) + 1, p.getZ());
        return new BlockPos(p.getX(), level == null ? 64 : level.getSeaLevel(), p.getZ());
    }

    /** A place about to be walked to: a waypoint without a height gets the ground's height there now. */
    static Places.Place grounded(MinecraftServer server, Places.Place p) {
        if (!NO_HEIGHT.contains(p)) return p;
        return new Places.Place(p.name(), p.dim(), surface(server, p.dim(), p.pos(), true), p.note(), p.markedBy(), p.day());
    }

    /** For tests: forget what was read, so the next look reads again. */
    public static void reset() {
        cache = null;
        checkedAt = 0;
    }
}
