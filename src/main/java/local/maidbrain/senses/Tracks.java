package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Her short-term memory of creatures (0.20.0, step 8: layer 4's other half, "the tracks of moving things"; option C,
 * decided 2026-11-25): each living thing or item on the ground she has seen, or felt hit her, with what it is to her,
 * when she first and last saw it, where it was last and which way it was going, and what it was doing. Not saved:
 * a creature's place goes stale in minutes. Forgotten by kind (items soonest, threats latest). How often she has seen a
 * kind lately is kept too (for habituation, layer 5).
 * <p>
 * The threat reports, her context's threats, getting to safety and the routines' "hostiles in sight" read this instead
 * of scanning the world through walls ({@code senses.threatsFromSight}; off: they scan as before 0.20.0).
 */
public final class Tracks {
    private Tracks() {}

    /** One creature as she knows it. */
    public static final class Track {
        public final UUID id;
        /** Its type's id ("minecraft:husk"), for the threat mods' check. */
        public final String type;
        /** What it is to her at best: "a Husk", "your master (Bob)"; "someone" if she never made it out. */
        public String what;
        /** What she'd tell without making it out: someone, an animal or creature, something on the ground. */
        public String kind;
        /** She made it out at least once (seen in the centre, near enough). */
        public boolean madeOut;
        /** A hostile (vanilla's Enemy), known only once made out (or felt in a blow up close). */
        public boolean hostile;
        public boolean item, person, maid, master;
        public long first, last;
        /** Where she last saw it (its feet), and the sighting before, for which way it goes. */
        public Vec3 at, before;
        public long beforeTime;
        /** What she noticed it doing ("coming at you", "moving"), or null. */
        @Nullable
        public String doing;
        /** 0.23.0: when she last saw it with a clear line (a full look, not a quick re-glance where it still was). */
        public long lined;
        /**
         * 0.23.3: where it was at that full look. A passive glance's shortcut goes by this, not by {@link #at}: before, the
         * shortcut moved {@code at} to where the creature really was, so one creeping under a block a glance was "seen"
         * behind a wall and her memory followed it there (Planner's scripted scenes).
         */
        public Vec3 linedAt;
        /** 0.23.0: what it held in its main hand when she last made the hand out ("" empty), null if she never did; and when. */
        @Nullable
        public String hand;
        public long handAt;
        /** She felt it hit her (game time), 0 if never. */
        public long felt;
        public int sightings;
        /** 0.22.0: she last heard it (game time), 0 if never; where she thinks it was; what she heard ("a Zombie groaning"). */
        public long heard;
        @Nullable
        public Vec3 heardAt;
        @Nullable
        public String heardWords;
        /** The last sound came through a wall; it was one she's used to (no report for it). */
        public boolean heardBlocked, heardUsed;
        public int heardCount;

        Track(UUID id, String type) {
            this.id = id;
            this.type = type;
        }

        /** When she last saw, felt or heard it. */
        public long latest() {
            long t = Math.max(felt, heard);
            return sightings == 0 ? t : Math.max(last, t);
        }

        /** Heard within {@code ticks} of {@code now}. */
        public boolean heardWithin(long now, long ticks) {
            return heard > 0 && now - heard <= ticks;
        }

        /** What she knows of it now is by ear: heard since she last saw it (or never seen). */
        public boolean byEar() {
            return heard > 0 && heardAt != null && (sightings == 0 || heard > last) && heard >= felt;
        }

        /** Where she thinks it is: where she last saw it, or where she heard it since. */
        @Nullable
        public Vec3 place() {
            return byEar() ? heardAt : at;
        }

        /** Seen (not only felt) within {@code ticks} of {@code now}. */
        public boolean seenWithin(long now, long ticks) {
            return sightings > 0 && now - last <= ticks;
        }

        /** Known now: seen or heard within {@code ticks}, or felt within {@code feltTicks}. */
        public boolean knownWithin(long now, long ticks, long feltTicks) {
            return seenWithin(now, ticks) || heardWithin(now, ticks) || felt > 0 && now - felt <= feltTicks;
        }

        /** "east", "north-west"... from the sighting before to the last, or null if it hardly moved. */
        @Nullable
        public String heading() {
            if (before == null || at == null) return null;
            Vec3 d = at.subtract(before);
            if (d.horizontalDistanceSqr() < 1) return null;
            return Sight.direction(before, at);
        }

        public String typeNamespace() {
            int i = type.indexOf(':');
            return i < 0 ? "minecraft" : type.substring(0, i);
        }
    }

    /** All she remembers of creatures, and how often she has seen each kind lately. */
    public static final class Store {
        final LinkedHashMap<UUID, Track> tracks = new LinkedHashMap<>();
        /** Per type: a count of sightings that fades (half in {@link #HABIT_HALF} ticks), and when it was last updated. */
        final Map<String, double[]> habit = new HashMap<>();

        public Collection<Track> all() {
            return tracks.values();
        }

        @Nullable
        public Track get(UUID id) {
            return tracks.get(id);
        }
    }

    /** What changed for her with a sighting. */
    public enum Event { NEW, AGAIN }

    static final Map<EntityMaid, Store> STORES = new WeakHashMap<>();
    /** At most this many creatures in mind; the longest unseen go first. */
    static final int CAP = 256;
    /** A creature unseen this long and seen again counts as seen again (for reports: "again"). */
    public static final long LOST = 1200;
    /** Habituation: a kind's sightings count half after this long. */
    static final long HABIT_HALF = 6000;
    /** Tests: per maid (her id), whether threats come from her senses; {@link #testDefault} for the rest; null: the config. */
    public static final Map<UUID, Boolean> TEST_FROM_SIGHT = new HashMap<>();
    @Nullable
    public static Boolean testDefault;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Tracks::onHurt);
        NeoForge.EVENT_BUS.addListener(Tracks::onDeath); // 0.22.2
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> forgetDied());
    }

    /** 0.22.2: a creature she saw die this long ago at most (ticks) is one she knows is dead. */
    static final long SAW_DIE = 40;

    /**
     * 0.22.2: she knows it's dead: it leaves her creature memory (a threat she saw killed stayed in "Threats near her" for
     * a minute, and its death cry, heard, made it a threat behind a wall; 2026-11-28).
     */
    public static void died(EntityMaid maid, UUID id) {
        Store st = STORES.get(maid);
        if (st != null) st.tracks.remove(id);
    }

    record Died(EntityMaid maid, UUID id) {}

    /** 0.22.2: forgotten at the tick's end: her recent events ask, in the death's own handling, whether she saw it die. */
    static final List<Died> DIED = new ArrayList<>();

    public static void forgetDied() {
        if (DIED.isEmpty()) return;
        for (Died d : DIED) {
            Recorder.died(d.maid(), d.id(), d.maid().level().getGameTime()); // 0.23.0: out of her sight by dying
            died(d.maid(), d.id());
        }
        DIED.clear();
    }

    /** 0.22.2: a death near her maids: those that killed it or saw it die forget it (one heard dying: {@link Hearing}, its cry). */
    static void onDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (event.isCanceled() || !(dead.level() instanceof ServerLevel level) || STORES.isEmpty()) return;
        long now = level.getGameTime();
        Entity killer = event.getSource().getEntity();
        for (EntityMaid maid : level.getEntities(EntityMaid.TYPE, dead.getBoundingBox().inflate(64), m -> m != dead && m.isAlive())) {
            Store st = STORES.get(maid);
            if (st == null) continue;
            Track t = st.tracks.get(dead.getUUID());
            if (t != null && (killer == maid || t.seenWithin(now, SAW_DIE))) DIED.add(new Died(maid, dead.getUUID()));
        }
    }

    public static Store of(EntityMaid maid) {
        return STORES.computeIfAbsent(maid, m -> new Store());
    }

    /** Whether threats come from her senses (0.20.0) or the old scan. */
    public static boolean fromSight(EntityMaid maid) {
        Boolean t = TEST_FROM_SIGHT.get(maid.getUUID());
        if (t != null) return t;
        if (testDefault != null) return testDefault;
        try {
            return MaidBrainConfig.THREATS_FROM_SIGHT.get() && BlockSight.enabled();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    /** Whether her passive glances take in creatures. */
    public static boolean glancesOn() {
        try {
            return MaidBrainConfig.CREATURE_GLANCES.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    /** How long she keeps a creature in mind after she last saw it, by what it is. */
    static long keep(Track t) {
        if (t.item) return 600;
        if (t.hostile || t.felt > 0) return 6000;
        if (t.person || t.maid || t.master) return 6000;
        return 2400;
    }

    /** She sees it now: remembered or brought up to date. Returns NEW, AGAIN (after losing it a minute), or null. */
    @Nullable
    public static Event saw(EntityMaid maid, Sight.Seen s, long now) {
        Store st = of(maid);
        Track t = st.tracks.get(s.id());
        Event ev = null;
        if (t == null) {
            t = new Track(s.id(), BuiltInRegistries.ENTITY_TYPE.getKey(s.entity().getType()).toString());
            t.first = now;
            st.tracks.put(s.id(), t);
            ev = Event.NEW;
        } else if (t.sightings == 0 || now - t.last > LOST) {
            ev = Event.AGAIN;
        }
        if (t.at != null && now - t.last >= 10) {
            t.before = t.at;
            t.beforeTime = t.last;
        }
        Entity e = s.entity();
        t.at = e.position();
        t.last = now;
        t.lined = now;
        t.linedAt = t.at;
        t.sightings++;
        t.kind = s.kind();
        t.item = e instanceof ItemEntity;
        if (s.recognised()) {
            t.madeOut = true;
            t.what = s.what();
            t.hostile = s.hostile() || e instanceof Enemy || "coming at you".equals(s.doing()); // a wolf after her is a threat too
            t.person = e instanceof Player;
            t.maid = e instanceof EntityMaid;
            t.master = maid.getOwnerUUID() != null && maid.getOwnerUUID().equals(e.getUUID());
            t.doing = s.doing();
            if (s.hand() != null) {
                t.hand = s.hand();
                t.handAt = now;
            }
        } else if (!t.madeOut) {
            t.what = s.kind();
            t.doing = s.moving() ? "moving" : null;
        }
        if (ev != null) habit(st, t.type, now);
        if (st.tracks.size() > CAP) prune(maid, now);
        return ev;
    }

    /** Seen again a moment after, where it still is (a passive glance's shortcut): only where and when. */
    static void refresh(Track t, Entity e, long now) {
        if (t.at != null && now - t.last >= 10) {
            t.before = t.at;
            t.beforeTime = t.last;
        }
        // 0.23.3: where she last looked at it, not where it is (she didn't look; it's within half a block of there)
        t.last = now;
        t.sightings++;
    }

    /** She felt it hit her: known to her, where it struck from (made out if it was within reach of a blow). */
    public static void felt(EntityMaid maid, LivingEntity by, long now) {
        if (by == maid) return;
        Store st = of(maid);
        Track t = st.tracks.computeIfAbsent(by.getUUID(), k -> {
            Track n = new Track(by.getUUID(), BuiltInRegistries.ENTITY_TYPE.getKey(by.getType()).toString());
            n.first = now;
            n.what = "something that hit you";
            n.kind = Sight.kind(by);
            return n;
        });
        t.felt = now;
        if (by.distanceToSqr(maid) <= 16) { // a blow up close: she knows what it is
            t.madeOut = true;
            t.what = by instanceof Player p ? p.getName().getString() : "a " + by.getType().getDescription().getString();
            t.hostile = by instanceof Enemy;
            t.person = by instanceof Player;
            t.maid = by instanceof EntityMaid;
        }
        if (t.at == null || t.sightings == 0) t.at = by.position();
    }

    /**
     * 0.22.0: she heard it: where she thinks it is, what she heard. Heard clearly ({@code clear}: a creature's own voice,
     * well over her threshold), she can tell what it is ({@code name}: "a Zombie") and whether it's hostile; faintly, it
     * stays "something". Joined with what she saw of it (the same creature), and settled when she sees it again.
     */
    public static void heard(EntityMaid maid, LivingEntity e, Vec3 est, boolean clear, String name, String words, boolean blocked, boolean used, long now) {
        if (e == maid) return;
        Store st = of(maid);
        Track t = st.tracks.get(e.getUUID());
        if (t == null) {
            t = new Track(e.getUUID(), BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
            t.first = now;
            t.what = e instanceof Player ? "someone" : "something";
            t.kind = Sight.kind(e);
            st.tracks.put(e.getUUID(), t);
            habit(st, t.type, now);
        }
        t.heard = now;
        t.heardAt = est;
        t.heardWords = words;
        t.heardBlocked = blocked;
        t.heardUsed = used;
        t.heardCount++;
        if (clear) {
            if (!t.madeOut) t.what = name;
            if (e instanceof Enemy) t.hostile = true;
            t.person = e instanceof Player;
            t.maid = e instanceof EntityMaid;
            t.master = maid.getOwnerUUID() != null && maid.getOwnerUUID().equals(e.getUUID());
        }
        if (st.tracks.size() > CAP) prune(maid, now);
    }

    /** Where she believes a creature is: her memory's place for it, else where it really is (one she has no track of). */
    public static Vec3 believed(EntityMaid maid, Entity e) {
        Track t = of(maid).tracks.get(e.getUUID());
        Vec3 p = t == null ? null : t.place();
        return p == null ? e.position() : p;
    }

    static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof EntityMaid maid) || maid.level().isClientSide()) return;
        if (event.getSource().getEntity() instanceof LivingEntity by) felt(maid, by, maid.level().getGameTime());
    }

    static void habit(Store st, String type, long now) {
        double[] h = st.habit.computeIfAbsent(type, k -> new double[]{0, now});
        h[0] = h[0] * Math.pow(0.5, (now - h[1]) / (double) HABIT_HALF) + 1;
        h[1] = now;
    }

    /** How used she is to a kind: its recent sightings, fading (0: never or long ago). */
    public static double familiarity(EntityMaid maid, String type, long now) {
        double[] h = of(maid).habit.get(type);
        return h == null ? 0 : h[0] * Math.pow(0.5, (now - h[1]) / (double) HABIT_HALF);
    }

    /** Forgets what she hasn't seen (or felt) for longer than its kind keeps; then the oldest past the cap. */
    public static void prune(EntityMaid maid, long now) {
        Store st = of(maid);
        st.tracks.values().removeIf(t -> now - t.latest() > keep(t));
        if (st.tracks.size() > CAP) {
            List<Track> all = new ArrayList<>(st.tracks.values());
            all.sort(java.util.Comparator.comparingLong(Track::latest));
            for (int i = 0; i < all.size() - CAP; i++) st.tracks.remove(all.get(i).id);
        }
        st.habit.values().removeIf(h -> h[0] * Math.pow(0.5, (now - h[1]) / (double) HABIT_HALF) < 0.05);
    }

    // ---- what reads it ----

    /**
     * She knows it for a threat now: made out as a hostile (or seen coming at her) within {@code ticks}, or felt hit her
     * within the last five seconds. Only noticed ("someone" at the side) isn't enough: she can't tell it's hostile.
     */
    public static boolean knowsThreat(EntityMaid maid, UUID id, long now, long ticks) {
        Track t = of(maid).tracks.get(id);
        return t != null && (t.hostile && (t.seenWithin(now, ticks) || t.heardWithin(now, ticks)) || t.felt > 0 && now - t.felt <= 100);
    }

    /** The threats she knows of: made-out hostiles of the given mods (empty: any mod) seen within {@code ticks}, or felt lately. */
    public static List<Track> threats(EntityMaid maid, @Nullable List<? extends String> mods, long now, long ticks) {
        List<Track> out = new ArrayList<>();
        for (Track t : of(maid).tracks.values()) {
            if (!t.hostile || !t.knownWithin(now, ticks, 100)) continue;
            if (mods != null && !mods.contains(t.typeNamespace())) continue;
            out.add(t);
        }
        Vec3 from = maid.position();
        out.sort(java.util.Comparator.comparingDouble(t -> t.place() == null ? 1e9 : t.place().distanceToSqr(from)));
        return out;
    }

    /** Hostiles she made out in her latest glance or two (the routines' sensor). */
    public static int hostilesInSight(EntityMaid maid, long now) {
        int n = 0;
        long window = 2L * Math.max(1, SightTuning.glanceTicks()) + 1;
        for (Track t : of(maid).tracks.values()) if (t.hostile && t.seenWithin(now, window)) n++;
        return n;
    }

    /** Hostiles she has seen near a spot within {@code ticks} (getting to safety: is that place safe, as far as she knows). */
    public static boolean hostileSeenNear(EntityMaid maid, Vec3 spot, double radius, long now, long ticks) {
        for (Track t : of(maid).tracks.values()) {
            if (!t.hostile) continue;
            if (t.at != null && t.seenWithin(now, ticks) && t.at.distanceToSqr(spot) <= radius * radius) return true;
            if (t.heardAt != null && t.heardWithin(now, ticks) && t.heardAt.distanceToSqr(spot) <= radius * radius) return true; // 0.22.0
        }
        return false;
    }

    /** "just now", "20 seconds ago", "3 minutes ago". */
    public static String ago(long ticks) {
        if (ticks < 30) return "just now";
        if (ticks < 1200) return (Math.max(5, Math.round(ticks / 20.0 / 5) * 5)) + " seconds ago";
        long m = Math.round(ticks / 1200.0);
        return m == 1 ? "a minute ago" : m + " minutes ago";
    }

    /** "an Ogre, last seen 15 blocks east of you 20 seconds ago, coming at you" (or "felt hit you ..."). */
    public static String words(EntityMaid maid, Track t, long now, boolean ofYou) {
        StringBuilder b = new StringBuilder(t.what == null ? "something" : t.what);
        if (t.byEar()) { // 0.22.0: "an Ogre, heard about 15 blocks north-east of you 20 seconds ago, behind a wall"
            b.append(", heard ").append(heardWhere(maid, t, ofYou)).append(' ').append(ago(now - t.heard));
            if (t.heardBlocked) b.append(", behind a wall");
            return b.toString();
        }
        if (t.at != null) {
            double d = Math.sqrt(t.at.distanceToSqr(maid.position()));
            String dir = Sight.direction(maid.position(), t.at);
            String where = d < 1.5 || dir.startsWith("right here") ? "right by " + (ofYou ? "you" : "her")
                    : BlockWords.dist(d, true) + " " + dir + (ofYou ? " of you" : " of her");
            if (t.sightings > 0) b.append(", last seen ").append(where).append(' ').append(ago(now - t.last));
            else b.append(", felt ").append(where).append(' ').append(ago(now - t.felt));
        }
        String heading = t.heading();
        if (t.doing != null && !t.doing.equals("moving")) b.append(", ").append(ofYou ? t.doing : third(t.doing));
        else if (heading != null && t.sightings > 1 && now - t.beforeTime < 400) b.append(", going ").append(heading);
        if (t.felt > 0 && t.sightings > 0 && now - t.felt < 1200) b.append(" (it hit ").append(ofYou ? "you" : "her").append(")");
        return b.toString();
    }

    /** "coming at you" → "coming at her", "after your master" → "after her master". */
    static String third(String doing) {
        return doing.replace("your master", "her master").replace("at you", "at her");
    }

    /** "about 15 blocks north-east of you", "right by her": where she heard it, roughly. */
    static String heardWhere(EntityMaid maid, Track t, boolean ofYou) {
        double d = Math.sqrt(t.heardAt.distanceToSqr(maid.position()));
        String dir = Sight.direction(maid.position(), t.heardAt);
        if (d < 1.5 || dir.startsWith("right here")) return "right by " + (ofYou ? "you" : "her");
        String dist = BlockWords.dist(d, true);
        return (dist.startsWith("about") ? dist : "about " + dist) + " " + dir + (ofYou ? " of you" : " of her");
    }

    /** "15 blocks east, coming at her", "right by her" (reports, in her master's words about her). */
    public static String where(EntityMaid maid, Track t) {
        if (t.byEar()) { // 0.22.0: "about 15 blocks north-east, behind a wall"
            String w = heardWhere(maid, t, false).replace(" of her", "");
            return t.heardBlocked ? w + ", behind a wall" : w;
        }
        String w;
        if (t.at == null) w = "near her";
        else {
            double d = Math.sqrt(t.at.distanceToSqr(maid.position()));
            String dir = Sight.direction(maid.position(), t.at);
            w = d < 1.5 || dir.startsWith("right here") ? "right by her" : BlockWords.dist(d, true) + " " + dir;
        }
        if (t.doing != null && !t.doing.equals("moving")) w += ", " + third(t.doing);
        return w;
    }

    /** Her master in her memory: " (in sight)", " (you last saw your master 2 minutes ago)", " (you haven't seen your master lately)". */
    public static String masterSeen(EntityMaid maid, long now) {
        UUID owner = maid.getOwnerUUID();
        if (owner == null) return "";
        Track t = of(maid).tracks.get(owner);
        if (t == null || t.sightings == 0) return " (you haven't seen your master lately)";
        if (now - t.last <= 2L * Math.max(1, SightTuning.glanceTicks()) + 1) return " (in sight)";
        return " (you last saw your master " + ago(now - t.last) + ")";
    }

    /** Forgets every creature (tests). */
    public static void clear(EntityMaid maid) {
        STORES.remove(maid);
    }

    /** Ticks a test can use to age a track. */
    public static void age(EntityMaid maid, UUID id, long ticks) {
        Track t = of(maid).tracks.get(id);
        if (t != null) {
            t.last -= ticks;
            t.first -= ticks;
            if (t.felt > 0) t.felt -= ticks;
        }
    }

    static void forgetLevel(ServerLevel level) {
        for (Iterator<Map.Entry<EntityMaid, Store>> it = STORES.entrySet().iterator(); it.hasNext(); ) {
            if (it.next().getKey().level() == level) it.remove();
        }
    }

    /** How many creatures she has in mind, and the nearest few in words (the memory command). */
    public static String summary(EntityMaid maid, long now, int max) {
        List<Track> all = new ArrayList<>(of(maid).tracks.values());
        if (all.isEmpty()) return "no creatures in mind";
        Vec3 from = maid.position();
        all.sort(java.util.Comparator.comparingDouble(t -> t.at == null ? 1e9 : t.at.distanceToSqr(from)));
        List<String> parts = new ArrayList<>();
        for (Track t : all.subList(0, Math.min(max, all.size()))) parts.add(words(maid, t, now, false));
        return all.size() + (all.size() == 1 ? " creature" : " creatures") + " in mind: " + String.join("; ", parts);
    }

    /** Copy for a store's tracks (tests). */
    public static Map<UUID, Track> snapshot(EntityMaid maid) {
        return new LinkedHashMap<>(of(maid).tracks);
    }
}
