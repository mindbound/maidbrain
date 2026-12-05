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
        /** Room for an item no room is said for; below 0: enough. */
        public int roomElse = -1;
        /** Each crop's growth stage, or null when the place has none; and the stage that is ripe. */
        public int[] crops;
        public int ripeStage = 7;
        /** In a drawn world: she remembered no container here, so what it holds is not known; an item is drawn as it is asked for. */
        public boolean unknown;
        /** A crop's chance, each tick, of moving on a stage by itself; 0 where the try was handed what changes. */
        public double growth;
        /** A crop's chance, each tick, of turning ripe outright. */
        public double ripening;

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
    /** For a drawn world: its own draws, and the tick up to which its fields have grown. */
    private java.util.Random rnd;
    private long grown;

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
        if (rnd != null && tick > grown) {
            for (Spot s : spots.values()) grow(s, tick - grown);
            grown = tick;
        }
    }

    /** Whether this world grows its fields by itself (a drawn one), or was handed what changes. */
    public boolean grows() {
        return rnd != null;
    }

    /** Each crop that is not ripe moves on as often in these ticks as its chance has it. */
    private void grow(Spot s, long ticks) {
        if (s.crops == null) return;
        if (s.growth > 0) {
            double stay = Math.log1p(-Math.min(0.999999, s.growth));
            for (int i = 0; i < s.crops.length; i++) {
                long at = 0;
                while (s.crops[i] < s.ripeStage) {
                    at += 1 + (long) Math.floor(Math.log(1 - rnd.nextDouble()) / stay);
                    if (at > ticks) break;
                    s.crops[i]++;
                }
            }
        }
        if (s.ripening > 0) {
            double turns = 1 - Math.exp(-s.ripening * ticks);
            for (int i = 0; i < s.crops.length; i++) if (s.crops[i] < s.ripeStage && rnd.nextDouble() < turns) s.crops[i] = s.ripeStage;
        }
    }

    /**
     * A world as it may be (the design's section 7): what she believes, moved on by her record of being wrong. A
     * field has grown since she last saw it and goes on growing; a container may have been changed by someone else.
     */
    public static World drawn(Beliefs b, Numbers n, java.util.Random r) {
        World w = asBelieved(b);
        w.rnd = r;
        for (Beliefs.Place p : b.places.values()) {
            Spot s = w.spot(p.name);
            if (s.crops != null) {
                double[] g = n.growth(r, p.name, b.term);
                s.growth = Math.max(0, g[0]);
                s.ripening = Math.max(0, g[1]);
                if (p.cropsAt >= 0 && b.tick > p.cropsAt) w.grow(s, b.tick - p.cropsAt);
            }
            if (p.known == 0) { // she remembers nothing here: that is not nothing being here
                s.unknown = true;
                s.containers = r.nextDouble() < n.chanceContainers(p.name) ? 1 : 0;
                s.room.clear();
            }
            double rate = s.items.isEmpty() || p.lookedAt < 0 ? -1 : n.changeRate(r, p.name);
            if (rate > 0 && r.nextDouble() < 1 - Math.exp(-rate * Math.max(0, b.tick - p.lookedAt))) {
                // changed, and nothing on record says by how much: anything from none to twice what she believes
                for (Map.Entry<String, Integer> e : s.items.entrySet()) e.setValue(r.nextInt(2 * e.getValue() + 1));
            }
        }
        return w;
    }

    /** The world as she believes it: every count as she remembers it, her crops spread over as many plants. */
    public static World asBelieved(Beliefs b) {
        World w = new World();
        for (Beliefs.Place p : b.places.values()) {
            Spot s = new Spot();
            s.containers = p.known;
            s.items.putAll(p.in);
            s.room.putAll(p.room);
            s.roomElse = p.roomElse;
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
