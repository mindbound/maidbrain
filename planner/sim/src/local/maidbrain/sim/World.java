package local.maidbrain.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What is there, as one try has it (the design's section 7). In M1 it is handed in: her beliefs taken as the truth,
 * or the test world's truth with what changed by itself while the run went on. Later tries draw it.
 */
public final class World {
    public static final class Spot {
        /** Containers at the place, what is in them by item id, and how many more of an id fit (absent: enough). */
        public int containers;
        public final Map<String, Integer> items = new LinkedHashMap<>(), room = new LinkedHashMap<>();
        /** Each crop's growth stage, or null when the place has none; and the stage that is ripe. */
        public int[] crops;
        public int ripeStage = 7;

        public int ripe() {
            int n = 0;
            if (crops != null) for (int c : crops) if (c >= ripeStage) n++;
            return n;
        }

        public int[] stages() {
            int[] s = new int[ripeStage + 1];
            if (crops != null) for (int c : crops) s[Math.max(0, Math.min(ripeStage, c))]++;
            return s;
        }
    }

    /** Something that changes by itself: at a tick since the run began, a crop at a place comes to a stage. */
    public record Change(long tick, String place, int crop, int to) {}

    public final Map<String, Spot> spots = new LinkedHashMap<>();
    public final List<Change> changes = new ArrayList<>();
    private int next;

    public Spot spot(String place) {
        return spots.get(Beliefs.key(place));
    }

    /** Lets what changes by itself happen, up to this tick since the run began. */
    public void advance(long tick) {
        while (next < changes.size() && changes.get(next).tick() <= tick) {
            Change c = changes.get(next++);
            Spot s = spot(c.place());
            if (s != null && s.crops != null && c.crop() >= 0 && c.crop() < s.crops.length) s.crops[c.crop()] = c.to();
        }
    }

    /** The world as she believes it: every count as she remembers it, her crops spread over as many plants. */
    public static World asBelieved(Beliefs b) {
        World w = new World();
        for (Beliefs.Place p : b.places.values()) {
            Spot s = new Spot();
            s.containers = p.known;
            s.items.putAll(p.in);
            s.room.putAll(p.room);
            if (p.crops != null) {
                s.ripeStage = p.crops.length - 1;
                s.crops = new int[p.total()];
                int i = 0;
                for (int stage = 0; stage < p.crops.length; stage++) for (int k = 0; k < p.crops[stage]; k++) s.crops[i++] = stage;
            }
            w.spots.put(Beliefs.key(p.name), s);
        }
        return w;
    }

    public static World fromJson(JsonObject o) {
        World w = new World();
        if (o.has("places")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("places").entrySet()) {
                JsonObject po = e.getValue().getAsJsonObject();
                Spot s = new Spot();
                s.containers = Beliefs.num(po, "containers", 0).intValue();
                Beliefs.counts(po, "items", s.items);
                Beliefs.counts(po, "room", s.room);
                if (po.has("crops")) {
                    JsonArray a = po.getAsJsonArray("crops");
                    s.crops = new int[a.size()];
                    for (int i = 0; i < a.size(); i++) s.crops[i] = a.get(i).getAsInt();
                    s.ripeStage = Beliefs.num(po, "ripe_stage", 7).intValue();
                }
                w.spots.put(Beliefs.key(e.getKey()), s);
            }
        }
        if (o.has("changes")) {
            for (JsonElement x : o.getAsJsonArray("changes")) {
                JsonObject c = x.getAsJsonObject();
                w.changes.add(new Change(c.get("tick").getAsLong(), c.get("place").getAsString(), c.get("crop").getAsInt(), c.get("to").getAsInt()));
            }
            w.changes.sort((a, b) -> Long.compare(a.tick(), b.tick()));
        }
        return w;
    }
}
