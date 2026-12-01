package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.net.Payloads;
import local.maidbrain.report.ReportText;
import local.maidbrain.report.ReportTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 0.22.0: her hearing (step 8, layer 3; the plan in the roadmap's "Hearing and her recent events" tab, part 2). Her ears
 * are the sound census's hooks (0.9.3): every sound the server plays (with its volume and range), blocks broken (level
 * event 2001, with the block), and a few game events: a block broken, a door or (0.24.3) a container opened and by whom
 * (to tell her own doings from others'), a shot fired, lightning, an explosion. Wing flaps and the rest are dropped first.
 * <p>
 * Per sound, the maids within its range; for each, how loud it is at her ears (falling off with distance as the game
 * does, then muffled along a line from the sound to her head, each block taking off a share by its kind: solid, wool,
 * glass, leaves, liquid, a closed door, a part block), against a threshold raised by rain and thunder where she is and
 * by sleep. Heard: what she makes of it (clearly: "a Zombie groaning"; faintly: "something groaning"), and where (one of
 * eight directions, close, nearby or far, above or below, with an error that grows with distance and muffling). A
 * creature heard goes into her creature memory ({@link Tracks#heard}: threats, getting to safety); an explosion, a
 * shot, a cannon, blocks broken, a door into her recent events ({@link Events#heard}); an explosion or gunfire at a
 * household place while her master is away is reported. A sound she keeps hearing at the same place stops making
 * events and reports (getting used to it).
 * <p>
 * Work is gathered through the tick and done at its end: a sound and its game event for the same happening count once,
 * and her own doings (a door she opened, a block she broke) don't count. Muffling lines are kept a second per source
 * block and head block, and limited per maid per second, loudest first.
 */
public final class Hearing {
    private Hearing() {}

    /** Tests: on or off regardless of the config (null: the config). */
    @Nullable
    public static Boolean testEnabled;
    /** Tests: how much of the error in where she places a sound (0: none, 1: as in play). */
    public static double errorScale = 1;
    /** Tests: her weather's masking regardless of the weather (null: her weather's, see {@link #mask}). */
    @Nullable
    public static Double testMask;
    /** The gun in a shooter's hands, by name, or null (Scorched Guns'; the tests put in their own). */
    public static java.util.function.Function<LivingEntity, String> guns = Hearing::gunOf;

    public static boolean enabled() {
        if (testEnabled != null) return testEnabled;
        try {
            return MaidBrainConfig.HEARING.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    /** Heard at least this many times her threshold: heard clearly (she can tell what it is). */
    static final double CLEAR = 3;
    /** Asleep, she hears only sounds at least this loud at her ears (and stays asleep). */
    static final double ASLEEP = 0.4;
    /** A muffling line is kept this long for the same source block and head block (ticks). */
    static final int RAY_KEEP = 20;
    /** Getting used to a sound: its count per kind and place (16-block cube) halves in this long (ticks). */
    static final long HABIT_HALF = 6000;
    /** Used to it at this count; an alarming sound (gunfire, an explosion) at the higher one. */
    static final double HABIT_AT = 6, HABIT_ALARMING = 20;
    /** Sounds kept per maid for the memory command and the tests. */
    static final int KEEP = 32;
    /** Her master counts as there when within this of the sound (blocks): no report then. */
    static final double AWAY = 48;

    /** One happening that makes a sound, before anyone hears it. */
    static final class Noise {
        final Audible.Kind kind;
        final Vec3 at;
        final float volume;
        final double range;
        int alarm;
        @Nullable
        final ResourceLocation id;
        /** What made it (a creature's voice or steps; a TNT's fuse). */
        @Nullable
        Entity source;
        /** Who did it (broke the block, opened the door, fired the gun). */
        @Nullable
        Entity cause;
        @Nullable
        BlockState block;
        /** The data map's words for it, or null. */
        @Nullable
        String words;
        /** A creature's: "groaning". */
        @Nullable
        String verb;
        /** A door or container opening (else closing). */
        boolean open;
        boolean silenced, autocannon;
        /** 0.22.1: an attack, or something banging on a door: never a noise she's used to. */
        boolean escalation;
        /** The gun's name ("Revolver"), when a gun fired. */
        @Nullable
        String gun;
        /**
         * 0.23.0, for a recording's truth only (never her perception): what made it as the game tells it, how the game
         * told it ("named": its event names it; "spot": an entity exactly at the sound's spot), and the game event or
         * level event it came from when there's no sound id.
         */
        @Nullable
        Entity truth;
        @Nullable
        String truthHow, origin;

        Noise(Audible.Kind kind, Vec3 at, float volume, double range, int alarm, @Nullable ResourceLocation id) {
            this.kind = kind;
            this.at = at;
            this.volume = volume;
            this.range = range;
            this.alarm = alarm;
            this.id = id;
        }
    }

    record Cand(Noise noise, double distance, double base) {}

    /**
     * A sound as she took it: {@code what} in her words, {@code where} ("nearby to the north"), {@code est} where she
     * thinks it was, {@code loud} its loudness at her ears after muffling ({@code base} before; {@code factor} what the
     * blocks between let through), {@code heard} over her threshold, {@code clear} well over it, {@code used} one she's
     * used to, {@code rayless} skipped for the per-second limit.
     */
    /**
     * 0.23.4: {@code through}, what the sound came through on its way to her (bits 1 &lt;&lt; {@link #SOLID} and so on, 0 for
     * nothing): her ears' sense of glass, stone, leaves or water between, beside how muffled ({@code factor}) and
     * {@code blocked} (solid, wool or a closed door). For Planner, whose rule took "muffled" for "behind something she
     * can't see through".
     */
    public record Heard(Audible.Kind kind, String what, String where, Vec3 at, Vec3 est, double distance, double loud, double base, double factor,
                        boolean blocked, int through, boolean heard, boolean clear, boolean used, boolean rayless, long time) {}

    /** Per maid. */
    static final class Ears {
        long window = Long.MIN_VALUE;
        int rays;
        double mask = 1;
        long maskAt = Long.MIN_VALUE;
        final Map<Long, double[]> habit = new HashMap<>();
        final ArrayDeque<Heard> recent = new ArrayDeque<>();
        final List<Heard> toShow = new ArrayList<>();
        final Map<String, Long> reported = new HashMap<>();
    }

    record Mark(long pos, Entity cause) {}

    record RayKey(int level, long from, long to) {}

    record Ray(double factor, boolean blocked, int through, long time) {}

    static final Map<UUID, Ears> EARS = new HashMap<>();
    static final Map<ServerLevel, List<Noise>> PENDING = new IdentityHashMap<>();
    static final Map<ServerLevel, List<Mark>> MARKS = new IdentityHashMap<>();
    static final Map<RayKey, Ray> RAYS = new HashMap<>();
    /** Per level, its owned maids (refreshed every second): a sound no maid could hear is dropped at once. */
    static final Map<ServerLevel, List<EntityMaid>> MAIDS = new IdentityHashMap<>();
    /** Game events that aren't hers (wing flaps and the like), once looked at. */
    static final Map<Holder<GameEvent>, Boolean> OTHER_EVENTS = new IdentityHashMap<>();

    /** Where the time goes (tests): the hook, finding who hears, muffling, her take on it, what comes of it. */
    public static final long[] PHASE = new long[5];
    /** 0.22.2: a tick's hearing work longer than this (ns) counts as a spike (most likely the game pausing in it, or a slow call). */
    static final long SPIKE = 2_000_000;
    static long longest, spikes;
    // counters for /maidbrain sight memory
    static long noises, pairs, heardCount, rays, cachedRays, nanos, maidTicks;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Hearing::onSound);
        NeoForge.EVENT_BUS.addListener(Hearing::onGameEvent);
        NeoForge.EVENT_BUS.addListener(Hearing::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> clearAll());
    }

    static void clearAll() {
        EARS.clear();
        PENDING.clear();
        MARKS.clear();
        RAYS.clear();
        MAIDS.clear();
        OTHER_EVENTS.clear();
    }

    // ---- her ears: the hooks ----------------------------------------------------------------------------------------

    static void onSound(PlayLevelSoundEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level) || event.getSound() == null || !enabled()) return;
        float volume = event.getNewVolume();
        if (volume <= 0) return;
        Holder<SoundEvent> sound = event.getSound();
        Entity source = null;
        Vec3 at;
        if (event instanceof PlayLevelSoundEvent.AtEntity e) {
            source = e.getEntity();
            at = source.position();
        } else if (event instanceof PlayLevelSoundEvent.AtPosition p) {
            at = p.getPosition();
        } else {
            return;
        }
        sound(level, sound, at, volume, source);
    }

    /** A sound the server plays at a spot (or by an entity): heard by the maids near enough. */
    public static void sound(ServerLevel level, Holder<SoundEvent> sound, Vec3 at, float volume, @Nullable Entity source) {
        if (!level.getServer().isSameThread()) return; // a mod playing sounds off the server thread: not hers to hear (her state isn't shared)
        long t0 = System.nanoTime();
        try {
            soundAt(level, sound, at, volume, source);
        } finally {
            long dt = System.nanoTime() - t0;
            nanos += dt;
            PHASE[0] += dt;
        }
    }

    static void soundAt(ServerLevel level, Holder<SoundEvent> sound, Vec3 at, float volume, @Nullable Entity source) {
        Audible data = Audible.of(sound);
        double range = data != null && data.range().isPresent() ? data.range().get() : volume > 1 ? 16.0 * volume : 16.0;
        if (!anyMaidNear(level, at, range)) return;
        ResourceLocation id = sound.unwrapKey().map(ResourceKey::location).orElseGet(() -> sound.value().getLocation());
        boolean named = source != null;
        if (source == null) source = entityAt(level, at);
        Audible.Kind kind = data != null ? data.kind() : Audible.classify(id, source);
        if (kind == Audible.Kind.IGNORE) return;
        int alarm = data != null && data.alarm() >= 0 ? data.alarm() : kind.alarm;
        if (kind == Audible.Kind.CREATURE && alarm == 0 && source instanceof Enemy) alarm = threatMod(source) ? 2 : 1;
        if (kind == Audible.Kind.GUNSHOT) { // 0.23.2: a gun's own sound (a mob's or a maid's shot sends no shot event)
            gunSound(level, at, id, source, named);
            return;
        }
        Noise n = new Noise(kind, at, volume, range, alarm, id);
        n.source = source;
        n.truth = source;
        n.truthHow = source == null ? null : named ? "named" : "spot";
        n.words = data == null ? null : data.words().orElse(null);
        if (kind == Audible.Kind.CREATURE || kind == Audible.Kind.ALARM) n.verb = Audible.verb(id, source);
        n.escalation = kind == Audible.Kind.CREATURE && source instanceof Enemy && n.verb != null
                && (n.verb.equals("attacking") || n.verb.contains("door")); // 0.22.1
        if (kind == Audible.Kind.DOOR || kind == Audible.Kind.CONTAINER) n.open = id.getPath().endsWith("open");
        add(level, n);
    }

    /**
     * 0.23.2: a gun's fire sound as a shot, the same noise as the game's shot event makes (so a player's shot, which
     * sends both, merges into one: {@link #merge} keys shots by who fired). The shooter is whoever stands at the sound's
     * spot (the guns play it there), else the nearest one with a gun within 2 blocks (her ears' guess, not the game's
     * word, so no truth then).
     */
    static void gunSound(ServerLevel level, Vec3 at, ResourceLocation id, @Nullable Entity source, boolean named) {
        boolean silenced = Audible.silencedSound(id);
        double range = silenced ? 16 : 64;
        if (!anyMaidNear(level, at, range)) return;
        LivingEntity shooter = source instanceof LivingEntity le ? le : null;
        boolean guessed = false;
        if (shooter == null) {
            double best = 4;
            for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2), e -> e.isAlive() && guns.apply(e) != null)) {
                double d = le.position().distanceToSqr(at);
                if (d < best) {
                    best = d;
                    shooter = le;
                }
            }
            guessed = shooter != null;
        }
        Noise n = new Noise(Audible.Kind.GUNSHOT, at, silenced ? 1 : 4, range, 2, id);
        n.cause = shooter;
        n.gun = shooter == null ? null : guns.apply(shooter);
        n.silenced = silenced;
        if (shooter != null && !guessed) {
            n.truth = shooter;
            n.truthHow = named ? "named" : "spot";
        }
        add(level, n);
    }

    static void onGameEvent(VanillaGameEvent event) {
        Holder<GameEvent> h = event.getVanillaEvent();
        if (OTHER_EVENTS.containsKey(h)) return;
        // 0.24.3: a container opened or closed too (a chest she opened herself was news to her: "the chests near you were just
        // opening", the user's test); someone else's is theirs, and not news while she sees them
        // 0.24.6: a block changed too: TLM's Farm cuts a ripe crop by playing its breaking (level event 2001, no one named),
        // setting it back to age 0 and then sending BLOCK_CHANGE with her as the cause, so she heard her own harvest as news
        // ("wheat crops breaking right by her (7 times)", Planner's reading of the user's recording)
        boolean mark = h == GameEvent.BLOCK_DESTROY || h == GameEvent.BLOCK_OPEN || h == GameEvent.BLOCK_CLOSE || h == GameEvent.BLOCK_PLACE
                || h == GameEvent.BLOCK_CHANGE || h == GameEvent.CONTAINER_OPEN || h == GameEvent.CONTAINER_CLOSE;
        if (mark && event.getCause() instanceof com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid own
                && event.getLevel() instanceof ServerLevel sl && sl.getServer().isSameThread()) {
            BlockSight.ownHand(own, sl, BlockPos.containing(event.getEventPosition())); // 0.24.6: what she did to a block, she knows
        }
        boolean shot = h == GameEvent.PROJECTILE_SHOOT, lightning = h == GameEvent.LIGHTNING_STRIKE, explode = h == GameEvent.EXPLODE;
        boolean silenced = !mark && !shot && !lightning && !explode && silencedShot(h);
        if (!mark && !shot && !lightning && !explode && !silenced) {
            if (OTHER_EVENTS.size() < 512) OTHER_EVENTS.put(h, Boolean.TRUE);
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level) || !enabled() || !level.getServer().isSameThread()) return;
        gameEvent(level, h, event.getEventPosition(), event.getCause(), mark, shot, lightning, explode, silenced);
    }

    static void gameEvent(ServerLevel level, Holder<GameEvent> h, Vec3 at, @Nullable Entity cause, boolean mark, boolean shot, boolean lightning,
                          boolean explode, boolean silenced) {
        if (mark) {
            if (cause != null) MARKS.computeIfAbsent(level, k -> new ArrayList<>()).add(new Mark(BlockPos.containing(at).asLong(), cause));
            return;
        }
        if (shot || silenced) {
            if (cause instanceof LivingEntity shooter) {
                String gun = guns.apply(shooter);
                if (gun == null && !silenced) return; // bows and the like make sounds of their own
                double range = silenced ? 16 : 64;
                if (!anyMaidNear(level, at, range)) return;
                Noise n = new Noise(Audible.Kind.GUNSHOT, at, silenced ? 1 : 4, range, 2, null);
                n.cause = shooter;
                n.truth = shooter;
                n.truthHow = "named";
                n.origin = key(h);
                n.gun = gun;
                n.silenced = silenced;
                add(level, n);
            } else if (cause == null) { // a cannon's shell leaving the barrel (Create Big Cannons): the projectile is at the spot
                if (!anyMaidNear(level, at, 128)) return;
                Entity p = projectileAt(level, at);
                if (p == null) return;
                ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(p.getType());
                if (!type.getNamespace().equals("createbigcannons")) return;
                boolean auto = type.getPath().contains("autocannon") || type.getPath().contains("bullet");
                Noise n = new Noise(Audible.Kind.CANNON, at, auto ? 4 : 8, auto ? 64 : 128, 2, null);
                n.autocannon = auto;
                n.source = p;
                n.truth = p;
                n.truthHow = "spot";
                n.origin = key(h);
                add(level, n);
            }
            return;
        }
        if (lightning) {
            if (!anyMaidNear(level, at, 160)) return;
            Noise n = new Noise(Audible.Kind.THUNDER, at, 10, 160, 0, null);
            n.truth = cause;
            n.truthHow = cause == null ? null : "named";
            n.origin = key(h);
            add(level, n);
            return;
        }
        if (!anyMaidNear(level, at, 64)) return;
        Noise n = new Noise(Audible.Kind.EXPLOSION, at, 4, 64, 2, null);
        n.cause = cause;
        n.truth = cause;
        n.truthHow = cause == null ? null : "named";
        n.origin = key(h);
        add(level, n);
    }

    /** 0.23.0: a game event's id, for a recording's truth. */
    static String key(Holder<GameEvent> h) {
        return h.unwrapKey().map(k -> k.location().toString()).orElse("game_event");
    }

    /** Level events she hears: a block broken (2001), and (0.22.1) a mob banging on a door or breaking it down (1019-1021). */
    public static boolean heardLevelEvent(int type) {
        return type == 2001 || type >= 1019 && type <= 1021;
    }

    /**
     * From the {@code ServerLevel.levelEvent} mixin: a block broken (2001, with the block state; the player who broke it,
     * if one did); 0.22.1: a mob banging on a wooden door (1019) or an iron one (1020), or breaking one down (1021), which
     * the client plays at volume 2: whoever is at it (the nearest hostile within 3 blocks) makes it, and it's never a
     * noise she's used to.
     */
    public static void onLevelEvent(ServerLevel level, int type, BlockPos pos, int data, @Nullable Player by) {
        if (!heardLevelEvent(type) || !enabled() || !level.getServer().isSameThread()) return;
        Vec3 at = Vec3.atCenterOf(pos);
        if (type != 2001) {
            if (!anyMaidNear(level, at, 32)) return;
            Entity mob = null;
            double best = 9;
            for (Entity e : level.getEntities((Entity) null, new AABB(pos).inflate(3), e -> e instanceof Enemy && e.isAlive())) {
                double d = e.distanceToSqr(at);
                if (d < best) {
                    best = d;
                    mob = e;
                }
            }
            Noise n = new Noise(Audible.Kind.CREATURE, at, 2, 32, mob != null && threatMod(mob) || mob == null ? 2 : 1, null);
            n.source = mob;
            n.verb = type == 1021 ? "breaking a door down" : "banging on a door";
            n.escalation = true;
            n.origin = "level_event:" + type; // whoever is at it is her ears' guess, not the game's word: no truth
            add(level, n);
            return;
        }
        if (!anyMaidNear(level, at, 16)) return;
        Noise n = new Noise(Audible.Kind.BREAK, at, 1, 16, 0, null);
        n.block = Block.stateById(data);
        n.cause = by;
        n.truth = by;
        n.truthHow = by == null ? null : "named";
        n.origin = "level_event:2001";
        add(level, n);
    }

    static boolean silencedShot(Holder<GameEvent> h) {
        return h.unwrapKey().map(k -> k.location().getPath().equals("silenced_gunshot")).orElse(false);
    }

    /** The gun in its hands (Scorched Guns), by name, or null. */
    @Nullable
    static String gunOf(LivingEntity e) {
        for (ItemStack s : new ItemStack[]{e.getMainHandItem(), e.getOffhandItem()}) {
            if (s.isEmpty()) continue;
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(s.getItem());
            if (key.getNamespace().equals("scguns") && s.getItem().getClass().getSimpleName().contains("Gun")) return s.getHoverName().getString();
        }
        return null;
    }

    static boolean threatMod(Entity e) {
        try {
            return MaidBrainConfig.THREAT_MODS.get().contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace());
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    /** The entity that made a sound at exactly this spot (the game plays an entity's sounds at its feet), living ones first. */
    @Nullable
    static Entity entityAt(ServerLevel level, Vec3 at) {
        Entity found = null, fallen = null;
        for (Entity e : level.getEntities((Entity) null, new AABB(at.x - 0.01, at.y - 0.01, at.z - 0.01, at.x + 0.01, at.y + 0.01, at.z + 0.01),
                e -> e.position().distanceToSqr(at) < 1e-4)) {
            if (e instanceof LivingEntity le) {
                if (le.deathTime == 0) return e; // alive, or dying this very tick (its death cry)
                if (fallen == null) fallen = e; // 0.22.2: one that died a moment ago and lies there still: only if there's no other
            } else if (found == null) {
                found = e;
            }
        }
        return fallen != null ? fallen : found;
    }

    /** A projectile just fired at this spot. */
    @Nullable
    static Entity projectileAt(ServerLevel level, Vec3 at) {
        for (Entity e : level.getEntities((Entity) null, new AABB(at, at).inflate(0.6), e -> e instanceof Projectile && e.tickCount <= 3)) return e;
        return null;
    }

    static void add(ServerLevel level, Noise n) {
        PENDING.computeIfAbsent(level, k -> new ArrayList<>()).add(n);
    }

    /** Whether one of the level's maids is within {@code range} of the spot (the list refreshed every second). */
    static boolean anyMaidNear(ServerLevel level, Vec3 at, double range) {
        List<EntityMaid> list = MAIDS.get(level);
        if (list == null) list = refresh(level);
        double r2 = range * range;
        for (EntityMaid m : list) if (m.isAlive() && m.level() == level && m.distanceToSqr(at) <= r2) return true;
        return false;
    }

    /** The level's owned maids, looked up afresh (every second, and by the tests after spawning one). */
    public static List<EntityMaid> refresh(ServerLevel level) {
        List<EntityMaid> list = new ArrayList<>(level.getEntities(EntityMaid.TYPE, m -> m.isAlive() && m.getOwnerUUID() != null));
        MAIDS.put(level, list);
        return list;
    }

    // ---- the end of the tick: who hears what --------------------------------------------------------------------------

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!enabled()) {
            if (!PENDING.isEmpty()) PENDING.clear();
            MARKS.clear();
            return;
        }
        flush(server);
        if (server.getTickCount() % 20 == 0) {
            for (ServerLevel l : server.getAllLevels()) maidTicks += 20L * refresh(l).size();
            long now = server.overworld().getGameTime();
            RAYS.values().removeIf(r -> now - r.time() > RAY_KEEP || r.time() > now);
            if (RAYS.size() > 20000) RAYS.clear();
        }
    }

    /** Everything heard this tick, worked out (at the tick's end; the tests call it themselves). */
    public static void flush(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            MARKS.clear();
            return;
        }
        for (ServerLevel level : new ArrayList<>(PENDING.keySet())) flush(level);
        MARKS.clear();
    }

    static void flush(ServerLevel level) {
        List<Noise> list = PENDING.remove(level);
        List<Mark> marks = MARKS.remove(level);
        if (list == null || list.isEmpty()) return;
        long t0 = System.nanoTime();
        if (marks != null) { // who broke the block, opened the door: the game event at the same block says
            for (Noise n : list) {
                if (n.cause != null || !(n.kind == Audible.Kind.BREAK || n.kind == Audible.Kind.PLACE || n.kind == Audible.Kind.DOOR
                        || n.kind == Audible.Kind.CONTAINER || n.kind == Audible.Kind.NOTE)) continue;
                long p = BlockPos.containing(n.at).asLong();
                for (Mark m : marks) {
                    if (m.pos() == p) {
                        n.cause = m.cause();
                        break;
                    }
                }
            }
        }
        Map<EntityMaid, List<Cand>> byMaid = new IdentityHashMap<>();
        List<EntityMaid> maids = MAIDS.get(level);
        if (maids == null) maids = refresh(level);
        for (Noise n : merge(list)) {
            noises++;
            double r = n.range;
            for (EntityMaid m : maids) {
                if (!m.isAlive() || m.level() != level || m == n.source || m == n.cause) continue; // her own doing
                if (n.source == null && local.maidbrain.doors.Doors.ownSound(m, n.at, level.getGameTime())) continue; // 0.24.4: a door she opened as her master or with a card
                double d = m.getEyePosition().distanceTo(n.at);
                if (d > r) continue;
                double base = Math.min(1, n.volume) * (1 - d / r);
                if (base <= 0) continue;
                byMaid.computeIfAbsent(m, k -> new ArrayList<>()).add(new Cand(n, d, base));
            }
        }
        long now = level.getGameTime();
        PHASE[1] += System.nanoTime() - t0;
        for (Map.Entry<EntityMaid, List<Cand>> en : byMaid.entrySet()) hear(en.getKey(), en.getValue(), now);
        long dt = System.nanoTime() - t0;
        nanos += dt;
        if (dt > longest) longest = dt;
        if (dt > SPIKE) spikes++;
    }

    /** One happening, one noise: a block's break event and its game event, a shot's two events, an explosion's sound and event. */
    static List<Noise> merge(List<Noise> list) {
        Map<String, Noise> out = null;
        List<Noise> plain = new ArrayList<>(list.size());
        int i = 0;
        for (Noise n : list) {
            String key = switch (n.kind) {
                case BREAK -> "break:" + BlockPos.containing(n.at).asLong();
                case GUNSHOT -> "shot:" + (n.cause == null ? "n" + i : n.cause.getId());
                case CANNON -> "cannon:" + BlockPos.containing(n.at).asLong();
                case EXPLOSION -> "boom:" + (Math.floorDiv((int) Math.floor(n.at.x), 4)) + "," + Math.floorDiv((int) Math.floor(n.at.y), 4) + ","
                        + Math.floorDiv((int) Math.floor(n.at.z), 4);
                default -> null;
            };
            i++;
            if (key == null) { // a creature's voice, steps, a door: nothing else says the same
                plain.add(n);
                continue;
            }
            if (out == null) out = new LinkedHashMap<>();
            Noise had = out.get(key);
            if (had == null) {
                out.put(key, n);
                continue;
            }
            // keep what each knows: the block, who did it, the louder one's range and words
            Noise keep = n.range > had.range ? n : had, other = keep == n ? had : n;
            if (keep.block == null) keep.block = other.block;
            if (keep.cause == null) keep.cause = other.cause;
            if (keep.words == null) keep.words = other.words;
            if (keep.gun == null) keep.gun = other.gun;
            if (keep.truth == null) {
                keep.truth = other.truth;
                keep.truthHow = other.truthHow;
            }
            if (keep.origin == null) keep.origin = other.origin;
            out.put(key, keep);
        }
        if (out != null) plain.addAll(out.values());
        return plain;
    }

    static Ears ears(EntityMaid maid) {
        return EARS.computeIfAbsent(maid.getUUID(), k -> new Ears());
    }

    /** Her threshold now: the config's, raised by rain (2×), a downpour and thunder (1.5× each) where she is; asleep, only loud sounds. */
    static double threshold(EntityMaid maid, Ears ears, long now) {
        if (testMask != null) {
            ears.mask = testMask;
        } else if (now - ears.maskAt >= MASK_TICKS || now < ears.maskAt) {
            double m = 1;
            try {
                m = mask(Weather.here(maid));
            } catch (RuntimeException e) {
                // no weather: no masking
            }
            ears.mask = m;
            ears.maskAt = now;
        }
        double t = SightTuning.get(SightTuning.Key.HEAR_THRESHOLD) * ears.mask;
        return maid.isSleeping() ? Math.max(t, ASLEEP) : t;
    }

    /**
     * 0.23.1, the user's option 1: how loud a sound must be for her to tell what it was: {@link #CLEAR} times her waking
     * threshold, asleep too. Sleep decides what reaches her; what does is loud, and she knows what it was. Before, asleep
     * it was 3 times her sleeping threshold (0.4), above any loudness, so a shot 6 blocks off was only "a sharp crack".
     */
    static double clearAt(Ears ears) {
        return SightTuning.get(SightTuning.Key.HEAR_THRESHOLD) * ears.mask * CLEAR;
    }

    /**
     * 0.22.2: her weather is read again for masking after this long (ticks): reading it asks Create: Atmospherics for a
     * forecast too, which is dear in the pack; rain doesn't start and stop by the second (it was every 5 s).
     */
    static final long MASK_TICKS = 600;

    /** How much her weather raises her threshold: rain she sees or hears on the roof 2×, a downpour 1.5× more, thunder 1.5× more. */
    public static double mask(Weather.Here h) {
        double m = 1;
        if (h.wet()) m *= 2;
        if (h.wet() && h.kind().contains("heavy")) m *= 1.5;
        if (h.thunder()) m *= 1.5;
        return m;
    }

    static void hear(EntityMaid maid, List<Cand> cands, long now) {
        Ears ears = ears(maid);
        double threshold = threshold(maid, ears, now);
        boolean watched = SightShow.watched(maid);
        cands.sort((a, b) -> Double.compare(b.base(), a.base()));
        if (ears.window != now / 20) {
            ears.window = now / 20;
            ears.rays = 0;
        }
        int budget = (int) SightTuning.get(SightTuning.Key.HEAR_RAYS);
        Vec3 ear = maid.getEyePosition();
        for (Cand c : cands) {
            pairs++;
            Noise n = c.noise();
            if (c.base() < threshold) { // can't reach her even with nothing between
                if (watched) ears.toShow.add(heard(maid, n, ear, c, 1, false, 0, false, false, false, false, now));
                continue;
            }
            long p0 = System.nanoTime();
            Ray r = n.kind == Audible.Kind.THUNDER ? new Ray(1, false, 0, now) : muffle(maid.level(), n.at, ear, ears, budget, now);
            PHASE[2] += System.nanoTime() - p0;
            if (r == null) {
                if (watched) ears.toShow.add(heard(maid, n, ear, c, 1, false, 0, false, false, false, true, now));
                continue;
            }
            double loud = c.base() * r.factor();
            boolean isHeard = loud >= threshold;
            boolean clear = isHeard && loud >= clearAt(ears);
            long p1 = System.nanoTime();
            boolean used = isHeard && used(ears, n, loud, c.distance(), r.factor(), now);
            Heard h = heard(maid, n, ear, c, r.factor(), r.blocked(), r.through(), isHeard, clear, used, false, now);
            PHASE[3] += System.nanoTime() - p1;
            if (watched) ears.toShow.add(h);
            if (!isHeard) continue;
            heardCount++;
            ears.recent.addLast(h);
            while (ears.recent.size() > KEEP) ears.recent.removeFirst();
            long p2 = System.nanoTime();
            effects(maid, ears, n, h, now);
            PHASE[4] += System.nanoTime() - p2;
            if (Recorder.on(maid)) Recorder.heard(maid, n, h, threshold, now); // 0.23.0, after effects: her memory's link is made
        }
        if (watched && !ears.toShow.isEmpty()) {
            SightShow.sendHeard(maid, view(maid, ears.toShow));
            ears.toShow.clear();
        }
    }

    static Heard heard(EntityMaid maid, Noise n, Vec3 ear, Cand c, double factor, boolean blocked, int through, boolean isHeard, boolean clear,
                       boolean used, boolean rayless, long now) {
        Vec3 est = estimate(maid, ear, n.at, factor, c.distance(), n.range);
        return new Heard(n.kind, words(n, clear), where(ear, est, factor), n.at, est, c.distance(), c.base() * factor, c.base(), factor, blocked,
                through, isHeard, clear, used, rayless, now);
    }

    /** What the blocks between a sound and her ears let through (1: nothing between), kept a second; null when over her limit. */
    @Nullable
    static Ray muffle(Level level, Vec3 from, Vec3 to, @Nullable Ears ears, int budget, long now) {
        RayKey key = new RayKey(System.identityHashCode(level), BlockPos.containing(from).asLong(), BlockPos.containing(to).asLong());
        Ray r = RAYS.get(key);
        if (r != null && now - r.time() <= RAY_KEEP && r.time() <= now) {
            cachedRays++;
            return r;
        }
        if (ears != null) {
            if (ears.rays >= budget) return null;
            ears.rays++;
        }
        rays++;
        r = trace(level, from, to, now);
        RAYS.put(key, r);
        return r;
    }

    static final int NONE = 0, SOLID = 1, WOOL = 2, GLASS = 3, LEAVES = 4, LIQUID = 5, DOOR = 6, PARTIAL = 7;
    /** 0.23.4: the kinds' names in a recording's {@code heard.through}. */
    static final String[] KIND_NAMES = {"none", "solid", "wool", "glass", "leaves", "liquid", "door", "partial"};

    /** 0.23.4: what a {@link Heard#through()} names, in the kinds' order. */
    public static List<String> through(int mask) {
        List<String> out = new ArrayList<>();
        for (int k = 1; k < KIND_NAMES.length; k++) if ((mask & (1 << k)) != 0) out.add(KIND_NAMES[k]);
        return out;
    }

    /**
     * Along the line from the sound to her head (not the sound's own block, nor her head's), each block takes its share
     * for each block's length of the line inside it: a wall crossed straight takes its share once, crossed at a slant a
     * little more, whichever blocks the slant passes through.
     */
    static Ray trace(Level level, Vec3 from, Vec3 to, long now) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1e-6) return new Ray(1, false, 0, now);
        double ux = d.x / len, uy = d.y / len, uz = d.z / len;
        int x = Mth.floor(from.x), y = Mth.floor(from.y), z = Mth.floor(from.z);
        int ex = Mth.floor(to.x), ey = Mth.floor(to.y), ez = Mth.floor(to.z);
        int sx = ux > 0 ? 1 : -1, sy = uy > 0 ? 1 : -1, sz = uz > 0 ? 1 : -1;
        double inf = Double.POSITIVE_INFINITY;
        double tdx = ux != 0 ? 1 / Math.abs(ux) : inf, tdy = uy != 0 ? 1 / Math.abs(uy) : inf, tdz = uz != 0 ? 1 / Math.abs(uz) : inf;
        double tmx = ux != 0 ? (ux > 0 ? x + 1 - from.x : from.x - x) * tdx : inf;
        double tmy = uy != 0 ? (uy > 0 ? y + 1 - from.y : from.y - y) * tdy : inf;
        double tmz = uz != 0 ? (uz > 0 ? z + 1 - from.z : from.z - z) * tdz : inf;
        double[] inside = new double[8];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double t = 0;
        boolean first = true;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE;
        net.minecraft.world.level.chunk.LevelChunk chunk = null;
        for (int guard = 0; t < len && guard < 3 * (int) len + 8; guard++) {
            double next = Math.min(len, Math.min(tmx, Math.min(tmy, tmz)));
            boolean last = x == ex && y == ey && z == ez;
            if (!first && !last) { // not the sound's own block, nor her head's
                if (x >> 4 != cx || z >> 4 != cz) { // the chunk looked up once per chunk the line crosses
                    cx = x >> 4;
                    cz = z >> 4;
                    chunk = level.getChunkSource().getChunkNow(cx, cz);
                }
                if (chunk != null && !level.isOutsideBuildHeight(y)) {
                    p.set(x, y, z);
                    BlockState bs = chunk.getBlockState(p);
                    if (!bs.isAir()) {
                        int k = kind(level, p, bs);
                        if (k != NONE) inside[k] += next - t;
                    }
                }
            }
            if (last) break;
            first = false;
            t = next;
            if (tmx <= tmy && tmx <= tmz) {
                x += sx;
                tmx += tdx;
            } else if (tmy <= tmz) {
                y += sy;
                tmy += tdy;
            } else {
                z += sz;
                tmz += tdz;
            }
        }
        double log = 0;
        for (int k = 1; k < inside.length; k++) if (inside[k] > 0) log += inside[k] * Math.log(Math.max(1e-6, 1 - share(k)));
        boolean blocked = inside[SOLID] + inside[WOOL] + inside[DOOR] > 0.25;
        int through = 0;
        for (int k = 1; k < inside.length; k++) if (inside[k] > 0.05) through |= 1 << k; // 0.23.4: more than a sliver of it
        return new Ray(Math.exp(log), blocked, through, now);
    }

    /** What a block is to a sound going through it. */
    static int kind(Level level, BlockPos p, BlockState s) {
        if (s.isAir()) return NONE;
        Block b = s.getBlock();
        if (b instanceof LiquidBlock) return LIQUID;
        if (s.is(BlockTags.WOOL) || s.is(BlockTags.WOOL_CARPETS)) return WOOL;
        if (s.is(BlockTags.LEAVES)) return LEAVES;
        if (b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock) {
            return s.hasProperty(BlockStateProperties.OPEN) && s.getValue(BlockStateProperties.OPEN) ? NONE : DOOR;
        }
        if (s.is(Tags.Blocks.GLASS_BLOCKS) || s.is(Tags.Blocks.GLASS_PANES) || b instanceof IronBarsBlock || b instanceof TransparentBlock) return GLASS;
        if (s.isCollisionShapeFullBlock(level, p)) return SOLID;
        if (!s.getCollisionShape(level, p).isEmpty()) return PARTIAL;
        if (!s.getFluidState().isEmpty()) return LIQUID;
        return NONE;
    }

    static double share(int kind) {
        return SightTuning.get(switch (kind) {
            case SOLID -> SightTuning.Key.MUFFLE_SOLID;
            case WOOL -> SightTuning.Key.MUFFLE_WOOL;
            case GLASS -> SightTuning.Key.MUFFLE_GLASS;
            case LEAVES -> SightTuning.Key.MUFFLE_LEAVES;
            case LIQUID -> SightTuning.Key.MUFFLE_LIQUID;
            case DOOR -> SightTuning.Key.MUFFLE_DOOR;
            default -> SightTuning.Key.MUFFLE_PARTIAL;
        });
    }

    /** Where she thinks it was: off by an angle and a share of the distance that grow with distance and muffling. */
    static Vec3 estimate(EntityMaid maid, Vec3 ear, Vec3 at, double factor, double d, double range) {
        if (errorScale <= 0) return at;
        var r = maid.getRandom();
        double spread = Math.toRadians(6 + 25 * (1 - factor) + 10 * Math.min(1, d / Math.max(1, range))) * errorScale;
        double a = (r.nextDouble() * 2 - 1) * spread;
        double k = 1 + (r.nextDouble() * 2 - 1) * (0.1 + 0.3 * (1 - factor)) * errorScale;
        double dx = at.x - ear.x, dy = at.y - ear.y, dz = at.z - ear.z;
        double cos = Math.cos(a), sin = Math.sin(a);
        return new Vec3(ear.x + (dx * cos - dz * sin) * k, ear.y + dy * k, ear.z + (dx * sin + dz * cos) * k);
    }

    /** 0.22.1: an alarming sound this many times louder than she's used to from that kind and place is new again. */
    static final double LOUDER = 2;
    /** 0.22.1: a hostile heard this close (blocks) with next to nothing between is new again. */
    static final double CLOSE = 8;

    /**
     * Getting used to it: a count per kind of sound and place, fading by half in {@link #HABIT_HALF}. 0.22.1, the user's
     * choice: what escalates breaks through and starts the count over: an attack or a mob at a door; and for alarming
     * sounds (hostiles, shots, explosions, cannons) one twice as loud as the usual from there (a door left open, the
     * fight coming nearer), or a hostile close by with nothing between (it got in).
     */
    static boolean used(Ears ears, Noise n, double loud, double distance, double factor, long now) {
        Object what = n.source != null ? n.source.getType() : n.block != null ? n.block.getBlock() : n.id != null ? n.id : n.kind;
        long cube = BlockPos.asLong(((int) Math.floor(n.at.x)) >> 4, ((int) Math.floor(n.at.y)) >> 4, ((int) Math.floor(n.at.z)) >> 4);
        long key = cube * 31 + ((long) n.kind.ordinal() << 48) + what.hashCode() * 0x9E3779B97F4A7C15L;
        double[] c = ears.habit.computeIfAbsent(key, k -> new double[]{0, now, 0}); // count, when, her usual loudness from there
        c[0] = c[0] * Math.pow(0.5, Math.max(0, now - c[1]) / (double) HABIT_HALF);
        c[1] = now;
        boolean alarming = n.alarm >= 1 && (n.kind == Audible.Kind.CREATURE || n.kind == Audible.Kind.EXPLOSION || n.kind == Audible.Kind.GUNSHOT
                || n.kind == Audible.Kind.CANNON);
        boolean escalates = n.escalation || alarming && (c[2] > 0 && loud >= LOUDER * c[2]
                || n.kind == Audible.Kind.CREATURE && n.source instanceof Enemy && distance <= CLOSE && factor >= 0.9);
        if (escalates) c[0] = 0;
        boolean used = c[0] >= (n.alarm >= 2 ? HABIT_ALARMING : HABIT_AT);
        c[0] += 1;
        c[2] = c[2] <= 0 ? loud : c[2] * 0.8 + loud * 0.2;
        if (ears.habit.size() > 512) ears.habit.values().removeIf(h -> h[0] * Math.pow(0.5, Math.max(0, now - h[1]) / (double) HABIT_HALF) < 0.5);
        return used;
    }

    // ---- words --------------------------------------------------------------------------------------------------------

    /** What she makes of it: clearly "a Zombie groaning", "stone breaking", "a door opening"; faintly "something groaning", "a creak". */
    static String words(Noise n, boolean clear) {
        if (clear && n.words != null) return n.words;
        return switch (n.kind) {
            case CREATURE -> (clear && n.source != null ? creature(n.source) : "something") + " " + (n.verb == null ? "making noise" : n.verb);
            case STEPS -> clear ? "someone walking" : "footsteps";
            case BREAK -> clear ? blockWord(n) + " breaking" : "something breaking";
            case PLACE -> clear ? "someone placing blocks" : "a knock";
            case DOOR -> clear ? Events.article(doorWord(n)) + (n.open ? " opening" : " closing") : "a creak";
            case CONTAINER -> clear ? Events.article(containerWord(n)) + (n.open ? " opening" : " closing") : "a creak";
            case EXPLOSION -> clear ? "an explosion" : "a boom";
            case GUNSHOT -> n.silenced ? "a muffled shot" : clear ? "a gunshot" : "a sharp crack";
            case CANNON -> clear ? (n.autocannon ? "an autocannon firing" : "a cannon firing") : "a boom";
            case THUNDER -> "thunder";
            case NOTE -> clear ? "a note block" : "a faint note";
            case ALARM -> { // 0.23.5: a horn (a goat horn, Create's or a raid's) is a horn, not a bell (found in Planner's horn scene)
                boolean horn = n.id != null && n.id.getPath().contains("horn");
                yield clear ? (n.words != null ? n.words : horn ? "a horn sounding" : "a bell ringing") : horn ? "a far-off horn" : "a faint ringing";
            }
            default -> "a noise";
        };
    }

    /** A creature as she'd name it by ear: "a Zombie"; a maid by her name; a person is "someone". */
    static String creature(Entity e) {
        if (e instanceof EntityMaid m) return m.getName().getString();
        if (e instanceof Player) return "someone";
        if (e.hasCustomName()) return Events.article(Events.typeName(e));
        return NAMES.computeIfAbsent(e.getType(), t -> Events.article(Events.typeName(e)));
    }

    /** "a Zombie" per creature type (names don't change while the game runs). */
    static final Map<net.minecraft.world.entity.EntityType<?>, String> NAMES = new IdentityHashMap<>();

    static String blockWord(Noise n) {
        if (n.block != null && !n.block.isAir()) return n.block.getBlock().getName().getString().toLowerCase(Locale.ROOT);
        if (n.id != null) { // "block.stone.break" → "stone"
            String[] parts = n.id.getPath().split("\\.");
            if (parts.length >= 3) return parts[parts.length - 2].replace('_', ' ');
        }
        return "something";
    }

    static String doorWord(Noise n) {
        String p = n.id == null ? "" : n.id.getPath();
        return p.contains("trapdoor") ? "trapdoor" : p.contains("gate") ? "gate" : "door";
    }

    static String containerWord(Noise n) {
        String p = n.id == null ? "" : n.id.getPath();
        return p.contains("barrel") ? "barrel" : p.contains("shulker") ? "shulker box" : p.contains("crate") ? "crate" : "chest";
    }

    /** "close by to the north", "nearby to the south-east, above", "far to the west"; well muffled: "from somewhere to the north". */
    static String where(Vec3 ear, Vec3 est, double factor) {
        double dx = est.x - ear.x, dy = est.y - ear.y, dz = est.z - ear.z;
        double horiz = Math.sqrt(dx * dx + dz * dz), d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        String dir = Sight.direction(ear, est);
        String s;
        if (dir.startsWith("right here")) s = dy > 2 ? "right above her" : dy < -2 ? "right below her" : "right by her";
        else {
            s = factor < 0.3 ? "from somewhere to the " + dir : (d < 8 ? "close by" : d < 24 ? "nearby" : "far") + " to the " + dir;
            if (Math.abs(dy) > 4 && Math.abs(dy) > horiz * 0.5) s += dy > 0 ? ", above" : ", below";
        }
        return s;
    }

    // ---- what comes of it -------------------------------------------------------------------------------------------

    static void effects(EntityMaid maid, Ears ears, Noise n, Heard h, long now) {
        if (n.source instanceof LivingEntity le && le != maid && (le.isDeadOrDying() || n.kind == Audible.Kind.CREATURE && "dying".equals(n.verb))) {
            // 0.22.2: a death cry plays just before the death: not a creature still there, but one she knows has died (muffled
            // too: it's the one she heard there, and a cry is unmistakable). 0.23.1: so does any sound of one that's dead or
            // dying: MCA's villagers scream as they die (not "dying" to us), and a falling body's steps put Úlfar back in her
            // memory a moment after he died (the user's first recording, 2026-11-28)
            Tracks.died(maid, le.getUUID());
        } else if (n.source instanceof LivingEntity le && le != maid
                && (n.kind == Audible.Kind.CREATURE || n.kind == Audible.Kind.STEPS || n.kind == Audible.Kind.ALARM)) {
            Tracks.heard(maid, le, h.est(), h.clear() && n.kind == Audible.Kind.CREATURE, creature(le), h.what(), h.blocked(), h.used(), now);
        }
        if (h.used()) return;
        Entity who = n.cause != null ? n.cause : n.source;
        if (who != null && Events.seenNow(maid, who, now)) return; // she saw it: her eyes have it
        if (Events.enabled()) event(maid, ears, n, h, now);
        report(maid, ears, n, h, now);
    }

    /** Into her recent events: what has no creature to track. */
    /** 0.22.2: gunfire goes into her journal at most once per direction in this long (ticks; 10 minutes), the user's choice. */
    static final long SHOTS_JOURNAL = 12000;

    static void event(EntityMaid maid, Ears ears, Noise n, Heard h, long now) {
        String sector = Sight.direction(maid.getEyePosition(), h.est());
        String w = h.where();
        switch (n.kind) {
            case EXPLOSION -> Events.heard(maid, "heard:boom:" + sector, "heard " + h.what() + " " + w, null, 600, now, 3);
            case CANNON -> Events.heard(maid, "heard:cannon:" + sector, "heard " + h.what() + " " + w, null, 600, now, 3);
            case GUNSHOT -> {
                String gun = h.clear() && n.gun != null && !n.silenced ? " (" + Events.article(n.gun) + ", by the sound)" : "";
                String one = n.silenced ? "heard a muffled shot " + w : "heard a gunshot " + w + gun;
                String many = (n.silenced ? "heard %d muffled shots " : "heard %d gunshots ") + w + gun;
                Long journaled = ears.reported.get("journal:shot:" + sector);
                boolean journal = journaled == null || now - journaled >= SHOTS_JOURNAL || now < journaled;
                Events.Event e = Events.heard(maid, "heard:shot:" + n.silenced + ":" + sector, one, many, 300, now, journal ? 3 : 0);
                if (journal && e != null && e.count == 1) ears.reported.put("journal:shot:" + sector, now);
            }
            case BREAK, DOOR, CONTAINER, NOTE -> Events.heard(maid, "heard:" + h.what() + ":" + sector, "heard " + h.what() + " " + w, null, 400, now, 0);
            case THUNDER -> {
                if (h.distance() < 32) Events.heard(maid, "heard:lightning:" + sector, "heard lightning strike " + w, null, 600, now, 0);
            }
            case ALARM -> Events.heard(maid, "heard:" + h.what() + ":" + sector, "heard " + h.what() + " " + w, null, 600, now, n.alarm >= 2 ? 3 : 0);
            case CREATURE -> {
                if (n.words != null && n.alarm >= 2 || n.escalation) // 0.22.1: and a hostile attacking, or at a door
                    Events.heard(maid, "heard:" + h.what() + ":" + sector, "heard " + h.what() + " " + w, null, 300, now, n.verb != null && n.verb.contains("door") ? 3 : 0);
            }
            default -> {
            }
        }
    }

    /** An explosion, a cannon or gunfire at a household place while her master is away: reported (once per place and kind per cooldown). */
    static void report(EntityMaid maid, Ears ears, Noise n, Heard h, long now) {
        if (!(n.kind == Audible.Kind.EXPLOSION || n.kind == Audible.Kind.CANNON || n.kind == Audible.Kind.GUNSHOT && !n.silenced)) return;
        if (!Hazards.reportsOn() || maid.getOwnerUUID() == null || maid.getServer() == null) return;
        ServerPlayer master = maid.getServer().getPlayerList().getPlayer(maid.getOwnerUUID());
        if (master != null && master.level() == maid.level() && master.position().distanceTo(n.at) <= AWAY) return; // he's there: he heard it too
        BlockMemory.Household home = BlockMemory.household(maid); // 0.22.2: only then (it reads the map's waypoints)
        BlockPos at = BlockPos.containing(h.est());
        int i = home.nearest(BlockMemory.dim(maid.level()), at.asLong());
        if (i < 0) return;
        String place = home.names().get(i);
        String key = n.kind.name() + "|" + place;
        Long last = ears.reported.get(key);
        if (last != null && now - last < Hazards.cooldown() * 20L && now >= last) return;
        ears.reported.put(key, now);
        ReportTriggers.report(maid, "hazard", ReportText.tr("maidbrain.report.heard_at_place", h.what(), place, Hazards.where(maid, at)));
    }

    // ---- for others -------------------------------------------------------------------------------------------------

    /**
     * Whether she hears a sound at a spot, for a happening that doesn't come through her ears' hooks (a death: its cry
     * plays before the death is known); no line limit, no effects. Null: too far, or hearing off.
     */
    @Nullable
    public static Heard perceive(EntityMaid maid, Vec3 at, float volume, double range) {
        if (!enabled()) return null;
        Vec3 ear = maid.getEyePosition();
        double d = ear.distanceTo(at);
        if (d > range) return null;
        double base = Math.min(1, volume) * (1 - d / range);
        long now = maid.level().getGameTime();
        Ears ears = ears(maid);
        double threshold = threshold(maid, ears, now);
        Noise n = new Noise(Audible.Kind.CREATURE, at, volume, range, 0, null);
        n.verb = "crying out";
        if (base < threshold) return heard(maid, n, ear, new Cand(n, d, base), 1, false, 0, false, false, false, false, now);
        Ray r = muffle(maid.level(), at, ear, null, 0, now);
        double loud = base * r.factor();
        boolean isHeard = loud >= threshold;
        return heard(maid, n, ear, new Cand(n, d, base), r.factor(), r.blocked(), r.through(), isHeard, isHeard && loud >= clearAt(ears), false, false, now);
    }

    /** Her latest heard sounds, oldest first (tests). */
    public static List<Heard> recent(EntityMaid maid) {
        Ears e = EARS.get(maid.getUUID());
        return e == null ? List.of() : new ArrayList<>(e.recent);
    }

    /** "a Zombie groaning nearby to the north, 5 seconds ago; ..." (the memory command), newest first. */
    public static String recentWords(EntityMaid maid, int max) {
        List<Heard> list = recent(maid);
        if (list.isEmpty()) return "nothing heard lately";
        long now = maid.level().getGameTime();
        List<String> parts = new ArrayList<>();
        for (int i = list.size() - 1; i >= 0 && parts.size() < max; i--) {
            Heard h = list.get(i);
            parts.add(h.what() + " " + h.where() + (h.used() ? " (used to it)" : "") + ", " + Tracks.ago(now - h.time()));
        }
        return String.join("; ", parts);
    }

    /** Forgets what she heard and got used to (tests). */
    public static void clear(EntityMaid maid) {
        EARS.remove(maid.getUUID());
    }

    /** Forgets the kept muffling lines (tests change blocks between sounds). */
    public static void clearRays() {
        RAYS.clear();
    }

    /** "312 sounds near maids, 40 heard, 25 lines (10 kept), 0.012 ms per maid per second". */
    public static String stats() {
        Locale r = Locale.ROOT;
        double maidSeconds = maidTicks / 20.0;
        String perMaid = maidSeconds > 0 ? String.format(r, "%.4f ms per maid per second", nanos / 1e6 / maidSeconds) : "no time counted yet";
        return noises + " sounds near maids, " + pairs + " reached a maid, " + heardCount + " heard, " + rays + " muffling lines (" + cachedRays
                + " kept), " + String.format(r, "%.3f", nanos / 1e6) + " ms in all, " + perMaid
                + String.format(r, " (where it went, ms: her ears %.1f, who hears %.1f, muffling %.1f, her take %.1f, what came of it %.1f;"
                + " the longest tick %.2f, %d over %d ms)", PHASE[0] / 1e6, PHASE[1] / 1e6, PHASE[2] / 1e6, PHASE[3] / 1e6, PHASE[4] / 1e6,
                longest / 1e6, spikes, SPIKE / 1_000_000);
    }

    public static void resetStats() {
        noises = pairs = heardCount = rays = cachedRays = nanos = maidTicks = longest = spikes = 0;
        java.util.Arrays.fill(PHASE, 0);
    }

    /** Adds to the per-maid time count (the cost test, which works without the server's ticks). */
    public static void countMaidTicks(long ticks) {
        maidTicks += ticks;
    }

    public static long nanos() {
        return nanos;
    }

    // ---- the visualiser ---------------------------------------------------------------------------------------------

    public static final byte HEARD = 1, CLEAR_F = 2, USED = 4, RAYLESS = 8, BLOCKED = 16;

    static Payloads.HeardView view(EntityMaid maid, List<Heard> list) {
        int n = Math.min(Payloads.HeardView.MAX, list.size());
        float[] src = new float[n * 3], est = new float[n * 3], loud = new float[n];
        byte[] flags = new byte[n];
        for (int i = 0; i < n; i++) {
            Heard h = list.get(i);
            src[i * 3] = (float) h.at().x;
            src[i * 3 + 1] = (float) h.at().y;
            src[i * 3 + 2] = (float) h.at().z;
            est[i * 3] = (float) h.est().x;
            est[i * 3 + 1] = (float) h.est().y;
            est[i * 3 + 2] = (float) h.est().z;
            loud[i] = (float) h.loud();
            flags[i] = (byte) ((h.heard() ? HEARD : 0) | (h.clear() ? CLEAR_F : 0) | (h.used() ? USED : 0) | (h.rayless() ? RAYLESS : 0)
                    | (h.blocked() ? BLOCKED : 0));
        }
        Vec3 ear = maid.getEyePosition();
        return new Payloads.HeardView(maid.getId(), (float) ear.x, (float) ear.y, (float) ear.z, src, est, loud, flags);
    }
}
