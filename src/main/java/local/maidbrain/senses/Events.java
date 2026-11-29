package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 0.21.0: her recent events, the "recent events" of her picture of the world (senses, layer 4). What happened, how
 * she knows it (saw, felt, did, happened to her), when; per maid, the latest {@value #CAP}, short-term (not saved).
 * Fed from what she sees (her creature memory) and feels; hearing adds to it in 0.22.0. Shown in her context as "What
 * she noticed lately" (the last 10 minutes); the notable ones go into her journal. Takes over Self-Talk's
 * environment-event context (which sees through walls) by the user's plan of 2026-11-25.
 */
public final class Events {
    /** How she knows it. */
    public enum How { SAW, FELT, DID, HAPPENED, HEARD }

    public static final class Event {
        public final String key;
        public final How how;
        public long first, last;
        public int count = 1;
        /** Third person without the subject: "killed 3 Husks", "saw a Zombie kill a Villager", "caught fire". */
        public String text;
        /** For a fight: what she (or someone she watched) killed, by name, with counts, in order. */
        final Map<String, Integer> killed = new LinkedHashMap<>();
        /** Of those, the ones with names of their own (not pluralised). */
        final java.util.Set<String> named = new java.util.HashSet<>();
        /** A state still going on (on fire, out of air) or a fight not over yet. */
        public boolean open;
        @Nullable String journalKind;
        int importance;
        boolean journaled;
        /** 0.22.0, a sound heard again: its words for several ("heard %d gunshots nearby to the north"), or null for "(2 times)". */
        @Nullable String again;
        String once = "";

        Event(String key, How how, long now, String text) {
            this.key = key;
            this.how = how;
            this.first = this.last = now;
            this.text = text;
        }
    }

    public static final int CAP = 40;
    /** What her context shows: the last 10 minutes. */
    public static final long LATELY = 12000;
    /** A blow of the same kind within this many ticks counts as the same event ("3 times"). */
    static final long HURT_MERGE = 100;
    /** Her master hurt by the same cause, seen again within a minute: the same event. */
    static final long MASTER_HURT_MERGE = 1200;
    /** Kills more than half a minute apart are separate fights. */
    static final long FIGHT_GAP = 600;
    /** A creature in her glances of the last second and a half counts as seen at the moment (glances: every 10 ticks). */
    public static final long SEEN_NOW = 30;
    /** How far a death or a hurt can be from her to matter (seen ones are nearer anyway). */
    static final double NEAR = 48;

    static final Map<UUID, Deque<Event>> RECORDS = new HashMap<>();
    /** Per maid: [game time she caught fire, game time her air ran out], 0 when not. */
    static final Map<UUID, long[]> STATE = new HashMap<>();

    private Events() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Events::onDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Events::onDeath);
        NeoForge.EVENT_BUS.addListener(Events::onEntityTick);
        NeoForge.EVENT_BUS.addListener(Events::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            RECORDS.clear();
            STATE.clear();
        });
    }

    public static boolean enabled() {
        try {
            return MaidBrainConfig.RECENT_EVENTS.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    static Deque<Event> of(UUID maid) {
        return RECORDS.computeIfAbsent(maid, k -> new ArrayDeque<>());
    }

    /** Her record, oldest first (a copy). */
    public static List<Event> snapshot(EntityMaid maid) {
        Deque<Event> d = RECORDS.get(maid.getUUID());
        return d == null ? List.of() : new ArrayList<>(d);
    }

    public static void clear(EntityMaid maid) {
        RECORDS.remove(maid.getUUID());
        STATE.remove(maid.getUUID());
    }

    /** The latest event with this key that was last updated within {@code within} ticks, or null. */
    @Nullable
    static Event recent(UUID maid, String key, long now, long within) {
        Deque<Event> d = RECORDS.get(maid);
        if (d == null) return null;
        for (var it = d.descendingIterator(); it.hasNext(); ) {
            Event e = it.next();
            if (e.key.equals(key)) return now - e.last <= within ? e : null;
        }
        return null;
    }

    static Event add(UUID maid, String key, How how, long now, String text) {
        Deque<Event> d = of(maid);
        Event e = new Event(key, how, now, text);
        d.addLast(e);
        while (d.size() > CAP) d.removeFirst();
        return e;
    }

    /** A notable event goes into her journal once (with the journal's own switches). */
    static void journal(EntityMaid maid, Event e, String kind, int importance) {
        e.journalKind = kind;
        e.importance = importance;
        if (e.open) return; // written when it's over (a fight)
        writeJournal(maid, e);
    }

    static void writeJournal(EntityMaid maid, Event e) {
        if (e.journaled || e.journalKind == null) return;
        e.journaled = true;
        try {
            if (!MaidBrainConfig.JOURNAL.get() || !MaidBrainConfig.JOURNAL_SENSORS.get()) return;
            Journal.add(maid, e.journalKind, Journal.SENSOR, capital(e.text.replaceAll(" \\(still [^)]*\\)$", "")) + ".", e.importance, true);
        } catch (RuntimeException ex) {
            MaidBrain.LOG.warn("Maid Brain: couldn't write an event into {}'s journal", maid.getName().getString(), ex);
        }
    }

    // ---- words --------------------------------------------------------------------------------------------------

    static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String article(String name) {
        return ("aeiouAEIOU".indexOf(name.charAt(0)) >= 0 ? "an " : "a ") + name;
    }

    static String plural(String name, int n) {
        if (n == 1) return article(name);
        String p = name.endsWith("s") || name.endsWith("x") || name.endsWith("ch") || name.endsWith("sh") ? name + "es"
                : name.endsWith("y") && name.length() > 1 && "aeiou".indexOf(name.charAt(name.length() - 2)) < 0 ? name.substring(0, name.length() - 1) + "ies"
                : name + "s";
        return n + " " + p;
    }

    /** A creature's kind name, as the game calls it ("Husk"). */
    static String typeName(Entity e) {
        return e.getType().getDescription().getString();
    }

    static boolean person(Entity e) {
        return e instanceof Player || e instanceof Npc || e instanceof AbstractVillager;
    }

    @Nullable
    static UUID ownerOf(Entity e) {
        return e instanceof OwnableEntity o && !(e instanceof EntityMaid) ? o.getOwnerUUID() : null;
    }

    /** Who it is, to her: "her master", "Steve", "Skadi" (a maid), "her master's Wolf", "a Husk"; what she made out. */
    static String who(EntityMaid maid, Entity e) {
        UUID master = maid.getOwnerUUID();
        if (master != null && master.equals(e.getUUID())) return "her master";
        if (e == maid) return "herself";
        if (e instanceof Player || e instanceof EntityMaid || e.hasCustomName()) return e.getName().getString();
        UUID owner = ownerOf(e);
        if (owner != null && owner.equals(master)) return "her master's " + typeName(e);
        Tracks.Track t = Tracks.of(maid).get(e.getUUID());
        if (t != null && !t.madeOut) return t.what.startsWith("something") ? "something" : t.what; // "someone", "an animal or creature"; a felt blow's "something that hit you"
        return article(typeName(e));
    }

    /** What a damage type is, as a noun: "a fall", "lava", "an explosion". */
    static String noun(DamageSource source) {
        String id = source.getMsgId();
        return switch (id) {
            case "inFire", "onFire" -> "fire";
            case "campfire" -> "a campfire";
            case "lightningBolt" -> "lightning";
            case "lava" -> "lava";
            case "hotFloor" -> "a hot floor";
            case "inWall" -> "suffocation";
            case "cramming" -> "crowding";
            case "drown" -> "drowning";
            case "starve" -> "hunger";
            case "cactus" -> "a cactus";
            case "fall" -> "a fall";
            case "flyIntoWall" -> "flying into a wall";
            case "outOfWorld" -> "the void";
            case "magic", "indirectMagic" -> "magic";
            case "wither" -> "withering";
            case "sweetBerryBush" -> "a berry bush";
            case "freeze" -> "the cold";
            case "stalagmite" -> "a stalagmite";
            case "fallingBlock", "fallingStalactite" -> "a falling block";
            case "anvil" -> "an anvil";
            case "explosion", "explosion.player", "badRespawnPoint" -> "an explosion";
            case "thorns" -> "thorns";
            case "generic", "genericKill" -> "something";
            default -> id.replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ').replace('.', ' ').toLowerCase(java.util.Locale.ROOT);
        };
    }

    /** Who or what did it, if anyone: the attacker (a shooter for a shot). */
    @Nullable
    static Entity attacker(DamageSource source) {
        return source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
    }

    // ---- hooks --------------------------------------------------------------------------------------------------

    static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        if (hurt.level().isClientSide() || !enabled() || event.getNewDamage() <= 0) return;
        long now = hurt.level().getGameTime();
        DamageSource source = event.getSource();
        if (hurt instanceof EntityMaid maid) {
            if (maid.getOwnerUUID() == null || maid.getHealth() <= 0) return; // her death is its own event
            String id = source.getMsgId();
            if (id.equals("onFire") || id.equals("inFire") || id.equals("drown")) return; // the fire and air states say it
            Entity by = attacker(source);
            if (by != null && by.distanceToSqr(maid) > 16) { // a blow from further off: she knows what only if she has made it out
                Tracks.Track t = Tracks.of(maid).get(by.getUUID());
                if (t == null || !t.madeOut) by = null;
            }
            String cause = by != null ? (source.getDirectEntity() instanceof Projectile ? "shot by " : "hit by ") + who(maid, by)
                    : source.getEntity() != null || source.getDirectEntity() != null ? "hit by something" : "hurt by " + noun(source);
            if (id.equals("fall")) cause = "fell";
            String key = "hurt:" + cause;
            Event e = recent(maid.getUUID(), key, now, HURT_MERGE);
            if (e != null) {
                e.count++;
                e.last = now;
                e.text = (cause.equals("fell") ? "fell" : "was " + cause) + " (" + e.count + " times)";
            } else {
                add(maid.getUUID(), key, How.FELT, now, cause.equals("fell") ? "fell" : "was " + cause);
            }
            return;
        }
        if (hurt instanceof Player player) masterHurt(player, source, now);
    }

    /** Her master hurt where she sees it: "saw her master hit by a Skeleton", one per cause a minute. */
    public static void masterHurt(Player player, DamageSource source, long now) {
        if (!(player.level() instanceof ServerLevel level)) return;
        for (EntityMaid maid : level.getEntities(EntityMaid.TYPE, player.getBoundingBox().inflate(NEAR),
                m -> m.isAlive() && player.getUUID().equals(m.getOwnerUUID()))) {
            Tracks.Track t = Tracks.of(maid).get(player.getUUID());
            if (t == null || !t.seenWithin(now, SEEN_NOW)) continue;
            Entity by = attacker(source);
            String cause = by != null && by != player ? (source.getDirectEntity() instanceof Projectile ? "shot by " : "hit by ") + who(maid, by)
                    : source.getMsgId().equals("fall") ? "fall" : "hurt by " + noun(source);
            String key = "masterhurt:" + cause;
            Event e = recent(maid.getUUID(), key, now, MASTER_HURT_MERGE);
            String base = cause.equals("fall") ? "saw her master fall" : "saw her master " + cause;
            if (e != null) {
                e.count++;
                e.last = now;
                e.text = base + " (" + e.count + " times)";
            } else {
                add(maid.getUUID(), key, How.SAW, now, base);
            }
        }
    }

    static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (event.isCanceled() || dead.level().isClientSide() || !enabled() || !(dead.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        DamageSource source = event.getSource();
        Entity killer = source.getEntity();
        if (dead instanceof EntityMaid self && self.getOwnerUUID() != null) { // her own death, kept for when she's brought back
            String how = killer != null && killer != self ? "was killed by " + who(self, killer) : "died (" + noun(source) + ")";
            add(self.getUUID(), "died", How.HAPPENED, now, how);
        }
        for (EntityMaid maid : level.getEntities(EntityMaid.TYPE, dead.getBoundingBox().inflate(NEAR),
                m -> m != dead && m.isAlive() && m.getOwnerUUID() != null)) {
            if (killer == maid) { // her kill: she knows, seen or not
                fight(maid, maid, dead, now);
                continue;
            }
            Tracks.Track seen = Tracks.of(maid).get(dead.getUUID());
            boolean mattered = person(dead) || dead instanceof EntityMaid || ownerOf(dead) != null;
            if (seen == null || !seen.seenWithin(now, SEEN_NOW)) { // she didn't see it die; 0.22.0: she may have heard it
                if (mattered && !dead.isSilent()) heardDeath(maid, dead, now);
                continue;
            }
            boolean byHousehold = killer != null && (killer instanceof EntityMaid || killer.getUUID().equals(maid.getOwnerUUID()));
            if (mattered) {
                String victim = who(maid, dead);
                boolean sawKiller = killer != null && killer != dead && seenNow(maid, killer, now);
                String text = sawKiller ? "saw " + who(maid, killer) + " kill " + victim
                        : "saw " + victim + " die" + (killer == null ? " (" + noun(source) + ")" : "");
                Event e = add(maid.getUUID(), "death:" + dead.getUUID(), How.SAW, now, text);
                journal(maid, e, "saw", person(dead) || dead instanceof EntityMaid ? 4 : 3);
            } else if (byHousehold) {
                fight(maid, killer, dead, now);
            }
        }
    }

    /** 0.22.0: a death she heard but didn't see (a person, a maid, an owned animal): "heard a Villager die nearby to the east". */
    static void heardDeath(EntityMaid maid, LivingEntity dead, long now) {
        Hearing.Heard h = Hearing.perceive(maid, dead.position(), 1f, 16);
        if (h == null || !h.heard()) return;
        String who = h.clear() ? who(maid, dead) : "someone";
        if (h.clear()) Tracks.died(maid, dead.getUUID()); // 0.22.2: she knows it's dead
        Event e = add(maid.getUUID(), "death:" + dead.getUUID(), How.HEARD, now, "heard " + who + " die " + h.where());
        journal(maid, e, "happened", person(dead) || dead instanceof EntityMaid ? 3 : 2);
    }

    static boolean seenNow(EntityMaid maid, Entity e, long now) {
        Tracks.Track t = Tracks.of(maid).get(e.getUUID());
        return t != null && t.seenWithin(now, SEEN_NOW);
    }

    /** A kill in a fight, hers or one she watched her master or a maid make: one event per fight. */
    static void fight(EntityMaid maid, Entity killer, Entity dead, long now) {
        boolean hers = killer == maid;
        String key = "kill:" + killer.getUUID();
        Event e = recent(maid.getUUID(), key, now, FIGHT_GAP);
        if (e == null || !e.open) {
            e = add(maid.getUUID(), key, hers ? How.DID : How.SAW, now, "");
            e.open = true;
            if (hers) journal(maid, e, "happened", 2);
        }
        String name = dead.hasCustomName() || dead instanceof Player ? dead.getName().getString() : typeName(dead);
        if (dead.hasCustomName() || dead instanceof Player) e.named.add(name);
        e.killed.merge(name, 1, Integer::sum);
        e.count = e.killed.values().stream().mapToInt(Integer::intValue).sum();
        e.last = now;
        List<String> parts = new ArrayList<>();
        for (var k : e.killed.entrySet()) parts.add(e.named.contains(k.getKey()) ? k.getKey() + (k.getValue() > 1 ? " (" + k.getValue() + " times)" : "") : plural(k.getKey(), k.getValue()));
        String list = parts.size() == 1 ? parts.getFirst() : String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.getLast();
        e.text = hers ? "killed " + list : "saw " + who(maid, killer) + " kill " + list;
    }

    /**
     * 0.22.0: something she heard (an explosion, a shot, blocks broken, a door): one event, or the same one again within
     * {@code merge} ticks counted ("heard 3 gunshots nearby to the north", "heard stone breaking nearby to the west (4
     * times)"). {@code journal}: its importance in her journal (0: not journaled), on the first only.
     */
    public static Event heard(EntityMaid maid, String key, String text, @Nullable String again, long merge, long now, int journal) {
        Event e = recent(maid.getUUID(), key, now, merge);
        if (e != null && e.how == How.HEARD) {
            e.count++;
            e.last = now;
            e.text = e.again != null ? e.again.replace("%d", Integer.toString(e.count)) : e.once + " (" + e.count + " times)";
            return e;
        }
        e = add(maid.getUUID(), key, How.HEARD, now, text);
        e.once = text;
        e.again = again;
        if (journal > 0) journal(maid, e, "happened", journal);
        return e;
    }

    /** Brought back from a film at the shrine (a new entity): her record moves to her new self. */
    public static void onRevived(EntityMaid maid, UUID was) {
        if (!enabled()) return;
        Deque<Event> d = RECORDS.remove(was);
        STATE.remove(was);
        if (d != null) RECORDS.put(maid.getUUID(), d);
        Event e = add(maid.getUUID(), "revived", How.HAPPENED, maid.level().getGameTime(), "was brought back at the shrine");
        journal(maid, e, "happened", 4);
    }

    static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EntityMaid maid) || maid.level().isClientSide() || maid.tickCount % 10 != 0) return;
        check(maid);
    }

    /** Whether she's on fire or out of air now (every half second, and from the self-test). */
    public static void check(EntityMaid maid) {
        if (maid.getOwnerUUID() == null || !maid.isAlive() || !enabled()) return;
        long now = maid.level().getGameTime();
        long[] s = STATE.computeIfAbsent(maid.getUUID(), k -> new long[2]);
        boolean burning = maid.isOnFire(), noAir = maid.getAirSupply() <= 0;
        if (burning && s[0] == 0) {
            s[0] = now;
            Event e = add(maid.getUUID(), "fire", How.FELT, now, maid.isInLava() ? "caught fire in lava (still burning)" : "caught fire (still burning)");
            e.open = true;
            journal(maid, e, "happened", 3);
            writeJournal(maid, e); // at once, not when it's over
        } else if (!burning && s[0] != 0) {
            Event e = recent(maid.getUUID(), "fire", now, Long.MAX_VALUE);
            if (e != null) {
                e.open = false;
                e.last = now;
                e.text = e.text.replace(" (still burning)", "") + " (on fire for " + seconds(now - s[0]) + ")";
            }
            s[0] = 0;
        }
        if (noAir && s[1] == 0) {
            s[1] = now;
            Event e = add(maid.getUUID(), "air", How.FELT, now, "ran out of air under water (still under)");
            e.open = true;
            journal(maid, e, "happened", 3);
            writeJournal(maid, e);
        } else if (!noAir && s[1] != 0) {
            Event e = recent(maid.getUUID(), "air", now, Long.MAX_VALUE);
            if (e != null) {
                e.open = false;
                e.last = now;
                e.text = "ran out of air under water (for " + seconds(now - s[1]) + ")";
            }
            s[1] = 0;
        }
    }

    static String seconds(long ticks) {
        long s = Math.max(1, Math.round(ticks / 20.0));
        return s == 1 ? "a second" : s + " seconds";
    }

    /** Fights end half a minute after their last kill: then they go into her journal (hers only). */
    static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 == 0) closeFights(event.getServer());
    }

    public static void closeFights(MinecraftServer server) {
        if (RECORDS.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (var rec : RECORDS.entrySet()) {
            for (Event e : rec.getValue()) {
                if (!e.open || !e.key.startsWith("kill:") || now - e.last <= FIGHT_GAP) continue;
                e.open = false;
                if (e.journalKind != null && !e.journaled) {
                    Entity m = findMaid(server, rec.getKey());
                    if (m instanceof EntityMaid maid) writeJournal(maid, e);
                }
            }
        }
    }

    @Nullable
    static Entity findMaid(MinecraftServer server, UUID id) {
        for (ServerLevel l : server.getAllLevels()) {
            Entity e = l.getEntity(id);
            if (e != null) return e;
        }
        return null;
    }

    // ---- her context ---------------------------------------------------------------------------------------------

    /** "just now she killed 2 Husks; 3 minutes ago she saw her master hit by a Skeleton"; "nothing lately". */
    public static String lately(EntityMaid maid) {
        Deque<Event> d = RECORDS.get(maid.getUUID());
        long now = maid.level().getGameTime();
        List<String> parts = new ArrayList<>();
        if (d != null) {
            for (var it = d.descendingIterator(); it.hasNext() && parts.size() < 6; ) {
                Event e = it.next();
                if (now - e.last > LATELY) continue;
                parts.add(Tracks.ago(now - e.last) + " she " + e.text);
            }
        }
        return parts.isEmpty() ? "nothing lately" : String.join("; ", parts);
    }
}
