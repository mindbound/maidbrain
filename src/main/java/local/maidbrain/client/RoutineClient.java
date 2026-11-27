package local.maidbrain.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import local.maidbrain.net.RoutinePayloads;
import net.minecraft.client.Minecraft;

/** What the server sent the routine editor (0.17.0); the open editor hears of each. */
public final class RoutineClient {
    private RoutineClient() {}

    public static volatile RoutinePayloads.State state;
    /** The piece each maid is on, by maid. */
    public static final Map<UUID, RoutinePayloads.Live> LIVE = new ConcurrentHashMap<>();

    public static void onState(RoutinePayloads.State p) {
        state = p;
        if (Minecraft.getInstance().screen instanceof RoutineScreen s) s.onState(p);
    }

    public static void onText(RoutinePayloads.Text p) {
        if (Minecraft.getInstance().screen instanceof RoutineScreen s) s.onText(p);
    }

    public static void onResult(RoutinePayloads.Result p) {
        if (Minecraft.getInstance().screen instanceof RoutineScreen s) s.onResult(p);
    }

    /** 0.17.3: a routine's history, for the History screen. */
    public static void onHistory(RoutinePayloads.History p) {
        if (Minecraft.getInstance().screen instanceof HistoryScreen s) s.onHistory(p);
    }

    public static void onLive(RoutinePayloads.Live p) {
        LIVE.put(p.maid(), p);
    }
}
