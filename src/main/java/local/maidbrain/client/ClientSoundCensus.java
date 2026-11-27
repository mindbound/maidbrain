package local.maidbrain.client;

import local.maidbrain.MaidBrain;
import local.maidbrain.research.SoundCensus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The client's half of the sound census (single player): every sound the client plays while the census runs, and (0.11.1)
 * the ones already playing when it starts: loops like a machine's hum start once and would otherwise be missed.
 */
public final class ClientSoundCensus {
    private ClientSoundCensus() {}

    static void init() {
        SoundCensus.onStart = () -> Minecraft.getInstance().execute(ClientSoundCensus::snapshot);
    }

    static void onPlaySound(PlaySoundEvent event) {
        if (!SoundCensus.running()) return;
        SoundInstance s = event.getOriginalSound();
        if (s != null) record(s, null);
    }

    /** What kind of sound: "loop", "follows something", and a note. */
    static String kind(SoundInstance s, String note) {
        List<String> k = new ArrayList<>();
        if (s.isLooping()) k.add("loop");
        if (s instanceof TickableSoundInstance) k.add("follows something");
        if (note != null) k.add(note);
        return k.isEmpty() ? null : String.join(", ", k);
    }

    static void record(SoundInstance s, String note) {
        // Its volume needs the resolved sound, which comes later; where it is does not.
        boolean placed = !s.isRelative() && s.getAttenuation() != SoundInstance.Attenuation.NONE;
        var level = Minecraft.getInstance().level;
        SoundCensus.recordClient(s.getLocation(), s.getSource().getName(), level == null ? null : level.dimension(),
                placed ? new Vec3(s.getX(), s.getY(), s.getZ()) : null, kind(s, note));
    }

    /** The sounds playing right now (the sound engine's own list; read through reflection, as it isn't public). */
    @SuppressWarnings("unchecked")
    public static List<SoundInstance> playing() {
        try {
            Field engine = SoundManager.class.getDeclaredField("soundEngine");
            engine.setAccessible(true);
            Field channels = SoundEngine.class.getDeclaredField("instanceToChannel");
            channels.setAccessible(true);
            Map<SoundInstance, ?> map = (Map<SoundInstance, ?>) channels.get(engine.get(Minecraft.getInstance().getSoundManager()));
            return new ArrayList<>(map.keySet());
        } catch (ReflectiveOperationException | RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: the sound census can't list the sounds already playing ({})", e.toString());
            return null;
        }
    }

    static void snapshot() {
        if (!SoundCensus.running()) return;
        List<SoundInstance> now = playing();
        if (now != null) for (SoundInstance s : now) record(s, "playing at start");
    }
}
