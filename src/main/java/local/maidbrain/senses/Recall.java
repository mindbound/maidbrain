package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The {@code recall_seen} tool's answers (0.19.0, seeing blocks phase 2): what she remembers seeing, from her block
 * memory, without looking again: "where did you see a furnace?", "is the wheat ripe?", "is the bunker door shut?".
 * Each with where it is, how it was and when she last saw it ("this morning"), since it may have changed since.
 */
public final class Recall {
    private Recall() {}

    /** At most this many things in one answer. */
    static final int MAX = 8;
    /** 0.19.1: how far round the spot she goes to check (blocks). */
    public static final int CHECK_RADIUS = 12;

    /** Words that name a kind rather than a block ("doors", "crops", "lights", "dangers"). */
    static final Map<String, Set<Noticeable.Kind>> KIND_WORDS = Map.ofEntries(
            Map.entry("container", Set.of(Noticeable.Kind.CONTAINER)), Map.entry("storage", Set.of(Noticeable.Kind.CONTAINER)),
            Map.entry("workstation", Set.of(Noticeable.Kind.WORKSTATION)), Map.entry("bed", Set.of(Noticeable.Kind.BED)),
            Map.entry("seat", Set.of(Noticeable.Kind.SEAT)), Map.entry("chair", Set.of(Noticeable.Kind.SEAT)),
            Map.entry("door", Set.of(Noticeable.Kind.DOOR)), Map.entry("gate", Set.of(Noticeable.Kind.DOOR)),
            Map.entry("crop", Set.of(Noticeable.Kind.CROP)), Map.entry("field", Set.of(Noticeable.Kind.CROP)), Map.entry("farm", Set.of(Noticeable.Kind.CROP)),
            Map.entry("light", Set.of(Noticeable.Kind.LIGHT, Noticeable.Kind.GLOW)), Map.entry("lamp", Set.of(Noticeable.Kind.LIGHT)),
            Map.entry("fire", Set.of(Noticeable.Kind.FIRE)), Map.entry("machine", Set.of(Noticeable.Kind.MACHINE)),
            Map.entry("infection", Set.of(Noticeable.Kind.INFECTION)), Map.entry("infested", Set.of(Noticeable.Kind.INFECTION)),
            Map.entry("explosive", Set.of(Noticeable.Kind.EXPLOSIVE)), Map.entry("bomb", Set.of(Noticeable.Kind.EXPLOSIVE)),
            Map.entry("portal", Set.of(Noticeable.Kind.PORTAL)), Map.entry("sign", Set.of(Noticeable.Kind.SIGN)),
            Map.entry("spawner", Set.of(Noticeable.Kind.SPAWNER)), Map.entry("landmark", Set.of(Noticeable.Kind.LANDMARK)),
            Map.entry("ore", Set.of(Noticeable.Kind.ORE)), Map.entry("glow", Set.of(Noticeable.Kind.GLOW)),
            Map.entry("thruster", Set.of(Noticeable.Kind.THRUSTER)), Map.entry("engine", Set.of(Noticeable.Kind.THRUSTER)),
            Map.entry("warning", Set.of(Noticeable.Kind.WARNING)), Map.entry("marking", Set.of(Noticeable.Kind.WARNING)),
            Map.entry("hazard", Set.of(Noticeable.Kind.FIRE, Noticeable.Kind.INFECTION, Noticeable.Kind.EXPLOSIVE, Noticeable.Kind.HAZARD,
                    Noticeable.Kind.SPAWNER)),
            Map.entry("danger", Set.of(Noticeable.Kind.FIRE, Noticeable.Kind.INFECTION, Noticeable.Kind.EXPLOSIVE, Noticeable.Kind.HAZARD,
                    Noticeable.Kind.SPAWNER)));

    /**
     * What she remembers of {@code what} ("" or "anything": a summary by kind), nearest to her first, or to the
     * household place {@code place} when given (only what's within {@value BlockMemory#PLACE_RADIUS} blocks of it).
     */
    public static String recall(EntityMaid maid, @Nullable String what, @Nullable Places.Place place) {
        if (!BlockSight.enabled()) return "You don't take in blocks with your own eyes (her block sight is off in the config).";
        String q = what == null ? "" : what.trim().toLowerCase(Locale.ROOT);
        if (q.equals("anything") || q.equals("everything") || q.equals("all")) q = "";
        String blocks = recallBlocks(maid, what, place, q);
        // 0.20.0: creatures she remembers (her short-term creature memory)
        long now = maid.level().getGameTime();
        if (q.isEmpty()) {
            List<Tracks.Track> all = creatures(maid, "", place);
            if (all.isEmpty()) return blocks;
            String head = blocks.startsWith("You don't remember seeing anything") ? "No blocks that matter in your memory yet." : blocks;
            return head + " Creatures in mind (" + all.size() + "): " + creatureWords(maid, all, now, 4) + ".";
        }
        List<Tracks.Track> cr = creatures(maid, q, place);
        if (cr.isEmpty()) return blocks;
        String creatures = "Creatures you remember seeing (they move: where they are now, only a look tells): " + creatureWords(maid, cr, now, MAX) + ".";
        return blocks.startsWith(NONE) || blocks.startsWith("You don't remember seeing anything") ? creatures : blocks + " " + creatures;
    }

    static final String NONE = "You don't remember seeing any";

    /** Creature kind words: what they pick out. */
    static boolean kindWord(String w, Tracks.Track t) {
        return switch (w) {
            case "hostile", "monster", "threat", "enemy", "enemie", "mob", "danger" -> t.hostile;
            case "animal", "creature" -> !t.hostile && !t.person && !t.maid && !t.item && !t.master;
            case "people", "person", "someone", "player" -> t.person;
            case "maid" -> t.maid;
            case "master" -> t.master;
            case "item" -> t.item;
            default -> false;
        };
    }

    /** The creatures she has in mind that {@code q} names (its name or type, or a kind word), nearest first; all for "". */
    static List<Tracks.Track> creatures(EntityMaid maid, String q, @Nullable Places.Place place) {
        List<Tracks.Track> out = new ArrayList<>();
        if (place != null && !place.dim().equals(BlockMemory.dim(maid.level()))) return out;
        List<String> words = new ArrayList<>();
        for (String w : q.split("[\\s,]+")) if (w.length() >= 3 && !STOP.contains(w)) words.add(singular(w));
        for (Tracks.Track t : Tracks.of(maid).all()) {
            if (place != null && (t.at == null || t.at.distanceToSqr(Vec3.atCenterOf(place.pos())) > (double) BlockMemory.PLACE_RADIUS * BlockMemory.PLACE_RADIUS)) continue;
            boolean m = q.isEmpty();
            if (!m) {
                String name = ((t.what == null ? "" : t.what) + " " + t.type.substring(t.type.indexOf(':') + 1).replace('_', ' ')).toLowerCase(Locale.ROOT);
                m = name.contains(q) || name.contains(singular(q));
                for (String w : words) m |= name.contains(w) || kindWord(w, t);
            }
            if (m) out.add(t);
        }
        Vec3 from = maid.position();
        out.sort(Comparator.comparingDouble(t -> t.at == null ? 1e9 : t.at.distanceToSqr(from)));
        return out;
    }

    static String creatureWords(EntityMaid maid, List<Tracks.Track> ts, long now, int max) {
        List<String> parts = new ArrayList<>();
        for (Tracks.Track t : ts.subList(0, Math.min(max, ts.size()))) parts.add(Tracks.words(maid, t, now, true));
        return String.join("; ", parts) + (ts.size() > max ? "; and " + (ts.size() - max) + " more" : "");
    }

    /** The blocks part of {@link #recall} (as in 0.19.x). */
    static String recallBlocks(EntityMaid maid, @Nullable String what, @Nullable Places.Place place, String q) {
        String here = BlockMemory.dim(maid.level());
        String dim = place != null ? place.dim() : here;
        Vec3 from = place != null ? Vec3.atCenterOf(place.pos()) : maid.position();
        if (!maid.hasData(BlockMemory.DATA.get()) || BlockMemory.of(maid).size() == 0) return "You don't remember seeing anything that matters yet.";
        BlockMemory.Store store = BlockMemory.of(maid);
        List<BlockMemory.Entry> found = new ArrayList<>();
        int elsewhere = 0, best = 1;
        if (!q.isEmpty()) for (BlockMemory.Entry e : store.all()) best = Math.max(best, match(e, q)); // the closest kind of match there is
        for (BlockMemory.Entry e : store.all()) {
            if (!q.isEmpty() && match(e, q) < best) continue;
            if (!e.dim.equals(dim)) {
                elsewhere++;
                continue;
            }
            if (place != null && nearest(e, from) > BlockMemory.PLACE_RADIUS) continue;
            found.add(e);
        }
        String at = place != null ? " at " + place.name() : "";
        if (q.isEmpty()) return summary(maid, found, at);
        if (found.isEmpty()) {
            String other = elsewhere > 0 ? " (You remember " + elsewhere + " in another dimension.)" : "";
            return NONE + " \"" + what.trim() + "\"" + at + "." + other + " What you remember" + at + ": "
                    + kinds(place != null ? nearPlace(store, dim, from) : store.in(here)) + ". To see for yourself: look_around where you are, "
                    + "or check_seen with a place to go and look there.";
        }
        found.sort(Comparator.comparingDouble(e -> nearest(e, from)));
        List<String> parts = new ArrayList<>();
        long now = maid.level().getGameTime();
        boolean old = false;
        for (BlockMemory.Entry e : found.subList(0, Math.min(MAX, found.size()))) {
            boolean stale = stale(e, now);
            old |= stale;
            parts.add(line(maid, e, dim.equals(here)) + (stale ? " (long enough ago that it may well have changed)" : ""));
        }
        String more = found.size() > MAX ? " And " + (found.size() - MAX) + " more farther off." : "";
        String other = elsewhere > 0 ? " (And " + elsewhere + " in another dimension.)" : "";
        String check = old ? " If it matters now, check_seen goes and looks." : "";
        return "What you remember seeing" + at + " (as it was then: it may have changed since): " + String.join("; ", parts) + "." + more + other + check;
    }

    /** One thing: what it is, how it was, where, when she last saw it. */
    static String line(EntityMaid maid, BlockMemory.Entry e, boolean sameDim) {
        BlockPos p = e.isArea() ? e.centre() : e.blockPos();
        String where;
        if (!sameDim) where = "at " + p.toShortString();
        else {
            BlockPos n = BlockPos.of(nearestPos(e, maid.position()));
            double d = Math.sqrt(n.distToCenterSqr(maid.position()));
            String dir = Sight.direction(maid.position(), Vec3.atCenterOf(n));
            String height = n.getY() - maid.getY() > 4 ? ", above you" : maid.getY() - n.getY() > 4 ? ", below you" : "";
            where = (d < 1.5 || dir.startsWith("right here") ? "right by you" : BlockWords.dist(d, true) + " " + dir + " of you" + height)
                    + " (" + p.toShortString() + ")";
        }
        BlockMemory.Household home = BlockMemory.household(maid);
        int h = home.nearest(e.dim, p.asLong());
        String place = h >= 0 ? ", at " + home.names().get(h) : "";
        return BlockWords.entry(e) + ", " + where + place + ", seen " + Ages.words(maid.level(), e.last);
    }

    /** "12 containers, 3 doors, a field of crops...": what she remembers, by kind. */
    static String summary(EntityMaid maid, List<BlockMemory.Entry> found, String at) {
        if (found.isEmpty()) return "You don't remember seeing anything that matters" + at + ".";
        Vec3 from = maid.position();
        Map<Noticeable.Kind, List<BlockMemory.Entry>> byKind = new EnumMap<>(Noticeable.Kind.class);
        for (BlockMemory.Entry e : found) byKind.computeIfAbsent(e.kind, k -> new ArrayList<>()).add(e);
        List<String> parts = new ArrayList<>();
        byKind.forEach((k, l) -> {
            l.sort(Comparator.comparingDouble(e -> nearest(e, from)));
            BlockMemory.Entry n = l.getFirst();
            parts.add(count(k, l) + " (the nearest: " + BlockWords.entry(n) + ", seen " + Ages.words(maid.level(), n.last) + ")");
        });
        return "What you remember seeing" + at + ", by kind: " + String.join("; ", parts) + ". Ask about one (recall_seen with what) for where and how.";
    }

    static String kinds(Iterable<BlockMemory.Entry> entries) {
        Map<Noticeable.Kind, List<BlockMemory.Entry>> byKind = new EnumMap<>(Noticeable.Kind.class);
        for (BlockMemory.Entry e : entries) byKind.computeIfAbsent(e.kind, k -> new ArrayList<>()).add(e);
        if (byKind.isEmpty()) return "nothing";
        List<String> parts = new ArrayList<>();
        byKind.forEach((k, l) -> parts.add(count(k, l)));
        return String.join(", ", parts);
    }

    private static List<BlockMemory.Entry> nearPlace(BlockMemory.Store store, String dim, Vec3 from) {
        List<BlockMemory.Entry> out = new ArrayList<>();
        for (BlockMemory.Entry e : store.in(dim)) if (nearest(e, from) <= BlockMemory.PLACE_RADIUS) out.add(e);
        return out;
    }

    /**
     * 0.19.1: what she saw is old enough to have changed: a door, a fire, a light, a seat or a machine after a game hour,
     * crops and infection after a quarter of a day. Containers, ores and the like don't go stale (that they're there).
     */
    static boolean stale(BlockMemory.Entry e, long now) {
        long age = now - e.last;
        return switch (e.kind) {
            case DOOR, FIRE, EXPLOSIVE, SEAT, BED, THRUSTER, MACHINE, LIGHT, WORKSTATION -> !e.state.isEmpty() && age > 1000;
            case CROP, INFECTION -> age > 6000;
            default -> false;
        };
    }

    // ---- 0.19.1: check_seen ----

    /** The nearest thing she remembers that {@code q} names best, in her dimension; null if none. */
    @org.jetbrains.annotations.Nullable
    public static BlockMemory.Entry target(EntityMaid maid, String q) {
        if (!maid.hasData(BlockMemory.DATA.get())) return null;
        String query = q.trim().toLowerCase(Locale.ROOT);
        Vec3 from = maid.position();
        int best = 1;
        BlockMemory.Entry out = null;
        double bd = Double.MAX_VALUE;
        for (BlockMemory.Entry e : BlockMemory.of(maid).in(BlockMemory.dim(maid.level()))) {
            int m = match(e, query);
            if (m < best) continue;
            double d = nearest(e, from);
            if (m > best || d < bd) {
                best = m;
                bd = d;
                out = e;
            }
        }
        return out;
    }

    /** "the Oak Door at the bunker", "the field of Wheat Crops at -140, 64, 22". */
    public static String label(EntityMaid maid, BlockMemory.Entry e) {
        String what = !e.isArea() ? "the " + e.name() : switch (e.kind) {
            case CROP -> "the field of " + e.name();
            case ORE -> "the " + e.name() + " vein";
            case INFECTION -> "the infested patch";
            case FIRE -> "the fire";
            default -> "the " + e.name();
        };
        BlockMemory.Household home = BlockMemory.household(maid);
        int h = home.nearest(e.dim, e.pos);
        return what + " at " + (h >= 0 ? home.names().get(h) : BlockPos.of(nearestPos(e, maid.position())).toShortString());
    }

    /**
     * How she remembers {@code q} around {@code centre} now, to compare after she has looked: the match level, and each
     * entry's positions (at most 256), words and when she last saw it.
     */
    public static net.minecraft.nbt.CompoundTag snapshot(EntityMaid maid, String q, String dim, BlockPos centre, int radius) {
        net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
        String query = q.trim().toLowerCase(Locale.ROOT);
        t.putString("q", q.trim());
        t.putString("dim", dim);
        t.putLong("at", centre.asLong());
        t.putInt("r", radius);
        List<BlockMemory.Entry> near = near(maid, query, dim, Vec3.atCenterOf(centre), radius, 0);
        int lvl = 0;
        for (BlockMemory.Entry e : near) lvl = Math.max(lvl, match(e, query));
        t.putInt("lvl", lvl);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (BlockMemory.Entry e : near) {
            if (match(e, query) < lvl) continue;
            net.minecraft.nbt.CompoundTag x = new net.minecraft.nbt.CompoundTag();
            long[] ps = e.positions();
            if (ps.length > 256) ps = java.util.Arrays.copyOf(ps, 256);
            x.putLongArray("p", ps);
            x.putString("d", BlockWords.entry(e));
            x.putLong("l", e.last);
            list.add(x);
        }
        t.put("before", list);
        return t;
    }

    /** What she remembers matching {@code q} (at least level {@code min}, else any) within {@code radius} of {@code at}. */
    public static List<BlockMemory.Entry> near(EntityMaid maid, String q, String dim, Vec3 at, int radius, int min) {
        List<BlockMemory.Entry> out = new ArrayList<>();
        if (!maid.hasData(BlockMemory.DATA.get())) return out;
        for (BlockMemory.Entry e : BlockMemory.of(maid).in(dim)) {
            if (match(e, q) >= Math.max(1, min) && nearest(e, at) <= radius) out.add(e);
        }
        out.sort(Comparator.comparingDouble(e -> nearest(e, at)));
        return out;
    }

    /**
     * After her look-around ({@code lookFrom}: when it began): how it is now against the snapshot, at most 6 things:
     * "a shut Oak Door (it was an open Oak Door when you saw it this morning)", "a field of 30 Wheat Crops, 22 ripe (it
     * was ..., 15 ripe ...)", "a Chest, as you remembered it", "a Barrel (new to you)", "the Furnace you remembered is
     * gone", "a Torch you couldn't see from where you stood (as you saw it yesterday)".
     */
    public static String checked(EntityMaid maid, net.minecraft.nbt.CompoundTag snap, long lookFrom) {
        return checked(maid, snap, lookFrom, Voice.HER);
    }

    /**
     * 0.21.4: who it's told to: her (her tool's answer, "as you remembered it"), her master (the report, "as she
     * remembered it"), or her journal (short, no subject: "as before").
     */
    public enum Voice { HER, MASTER, JOURNAL }

    public static String checked(EntityMaid maid, net.minecraft.nbt.CompoundTag snap, long lookFrom, Voice v) {
        String q = snap.getString("q"), query = q.toLowerCase(Locale.ROOT), dim = snap.getString("dim");
        Vec3 at = Vec3.atCenterOf(BlockPos.of(snap.getLong("at")));
        int lvl = snap.getInt("lvl");
        net.minecraft.nbt.ListTag before = snap.getList("before", net.minecraft.nbt.Tag.TAG_COMPOUND);
        it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap was = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
        was.defaultReturnValue(-1);
        for (int i = 0; i < before.size(); i++) for (long p : before.getCompound(i).getLongArray("p")) was.put(p, i);
        List<BlockMemory.Entry> now = near(maid, query, dim, at, snap.getInt("r"), lvl);
        if (lvl == 0 && !now.isEmpty()) { // nothing remembered there before: the best match among what's there now
            int best = 0;
            for (BlockMemory.Entry e : now) best = Math.max(best, match(e, query));
            final int b = best;
            now.removeIf(e -> match(e, query) < b);
        }
        boolean[] matched = new boolean[before.size()];
        List<String> parts = new ArrayList<>();
        int shown = 0;
        for (BlockMemory.Entry e : now) {
            int b = -1;
            for (long p : e.positions()) {
                b = was.get(p);
                if (b >= 0) break;
            }
            if (b >= 0) matched[b] = true;
            String words = BlockWords.entry(e);
            String part;
            if (e.last < lookFrom) {
                String age = Ages.words(maid.level(), e.last);
                part = switch (v) {
                    case HER -> words + " you couldn't see from where you stood (as you saw it " + age + ")";
                    case MASTER -> words + " she couldn't see from where she stood (as she saw it " + age + ")";
                    case JOURNAL -> words + ", out of sight from there (as seen " + age + ")";
                };
            } else if (b < 0) {
                part = words + (v == Voice.HER ? " (new to you)" : v == Voice.MASTER ? " (new to her)" : " (new)");
            } else {
                net.minecraft.nbt.CompoundTag x = before.getCompound(b);
                if (x.getString("d").equals(words)) {
                    part = words + (v == Voice.HER ? ", as you remembered it" : v == Voice.MASTER ? ", as she remembered it" : ", as before");
                } else {
                    String age = Ages.words(maid.level(), x.getLong("l"));
                    part = words + switch (v) {
                        case HER -> " (it was " + x.getString("d") + " when you saw it " + age + ")";
                        case MASTER -> " (it was " + x.getString("d") + " when she saw it " + age + ")";
                        case JOURNAL -> " (was " + x.getString("d") + " when seen " + age + ")";
                    };
                }
            }
            if (shown < 6) parts.add(part);
            shown++;
        }
        int gone = 0;
        for (int i = 0; i < before.size(); i++) {
            if (matched[i]) continue;
            if (gone < 3) parts.add(before.getCompound(i).getString("d") + switch (v) {
                case HER -> " that you remembered: gone now";
                case MASTER -> " that she remembered: gone now";
                case JOURNAL -> " seen there before: gone";
            });
            gone++;
        }
        if (parts.isEmpty()) return (v == Voice.HER ? "you saw no \"" : v == Voice.MASTER ? "she saw no \"" : "no \"") + q + "\" there";
        String more = shown > 6 ? "; and " + (shown - 6) + " more" : "";
        return String.join("; ", parts) + more + (gone > 3 ? "; " + (gone - 3) + " more gone" : "");
    }

    /** "3 containers", "2 fields of crops", "1 door". */
    static String count(Noticeable.Kind k, List<BlockMemory.Entry> l) {
        int n = l.size();
        String name = switch (k) {
            case CROP -> n == 1 ? "field or patch of crops" : "fields or patches of crops";
            case ORE -> n == 1 ? "ore vein" : "ore veins";
            case INFECTION -> n == 1 ? "infested patch" : "infested patches";
            case GLOW -> n == 1 ? "glowing patch" : "glowing patches";
            case WARNING -> n == 1 ? "warning" : "warnings";
            case HAZARD -> n == 1 ? "hazard" : "hazards";
            case FIRE -> n == 1 ? "fire or lava" : "fires or lava";
            default -> k.getSerializedName() + (n == 1 ? "" : k.getSerializedName().endsWith("s") || k.getSerializedName().endsWith("ch") ? "es" : "s");
        };
        return n + " " + name;
    }

    static final Set<String> STOP = Set.of("the", "a", "an", "of", "my", "our", "your", "at", "in", "on", "by", "any", "some", "where", "is", "are",
            "it", "near", "there", "that", "this", "with", "and", "or", "to", "from", "ripe", "open", "shut", "closed", "lit", "full", "empty");

    /**
     * How well {@code q} (lower case) names this: 3 its block's name or id as a whole ("iron door"), 2 one word of it
     * ("ripe wheat"), 1 its kind ("doors", "crops", "dangers"), 0 not at all. Only the best kind of match found is kept.
     */
    static int match(BlockMemory.Entry e, String q) {
        List<String> words = new ArrayList<>();
        for (String w : q.split("[\\s,]+")) if (w.length() >= 3 && !STOP.contains(w) && !words.contains(w)) words.add(w);
        int best = 0;
        for (Block b : e.blocksNow()) {
            String name = blockName(b).toLowerCase(Locale.ROOT), id = BuiltInRegistries.BLOCK.getKey(b).getPath().replace('_', ' ');
            if (name.contains(q) || id.contains(q) || name.contains(singular(q)) || id.contains(singular(q))) return 3;
            for (String w : words) if (name.contains(singular(w)) || id.contains(singular(w))) best = 2;
        }
        if (best > 0) return best;
        for (String w : words) {
            Set<Noticeable.Kind> kinds = KIND_WORDS.get(singular(w));
            if (kinds != null && kinds.contains(e.kind) || singular(w).equals(e.kind.getSerializedName())) return 1;
        }
        return 0;
    }

    static String blockName(Block b) {
        BlockKinds.Result r = BlockKinds.of(b);
        return r != null && r.name() != null ? r.name() + " " + b.getName().getString() : b.getName().getString();
    }

    /** "chests" → "chest", "torches" → "torch", "boxes" → "box"; else as it is. */
    static String singular(String w) {
        if (w.endsWith("ches") || w.endsWith("shes") || w.endsWith("xes") || w.endsWith("sses")) return w.substring(0, w.length() - 2);
        if (w.endsWith("ies") && w.length() > 4) return w.substring(0, w.length() - 3) + "y";
        if (w.endsWith("s") && !w.endsWith("ss") && w.length() > 3) return w.substring(0, w.length() - 1);
        return w;
    }

    /** How near (blocks) the nearest of its blocks is. */
    static double nearest(BlockMemory.Entry e, Vec3 from) {
        return Math.sqrt(BlockPos.of(nearestPos(e, from)).distToCenterSqr(from));
    }

    public static long nearestPos(BlockMemory.Entry e, Vec3 from) {
        if (!e.isArea()) return e.pos;
        long best = e.pos;
        double bd = Double.MAX_VALUE;
        for (long p : e.positions()) {
            double d = BlockPos.of(p).distToCenterSqr(from);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }
}
