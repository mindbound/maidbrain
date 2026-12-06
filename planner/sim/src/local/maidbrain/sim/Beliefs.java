package local.maidbrain.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What she believes as a run begins (the build design's section 5): herself, the moment, and for each place the
 * routine names her memory of its containers and crops. Read from a line (slice 1); nothing here is worked out.
 * Times are game ticks; ages are kept as the tick she last looked, so they grow as the simulated run goes on.
 */
public final class Beliefs {
    /** Game time and the level's day time as the run begins. */
    public long tick, dayTime;
    public int day;
    public String season = "", term = "", weather = "";
    public boolean raining, masterNear;
    public double hostiles, hp = 20, food, favorability;
    /** Where she stands, and the household place she is at ("" for none). */
    public double[] at = {0, 0, 0};
    public String place = "";
    /** Her bag by item id, her hands included. */
    public final Map<String, Integer> bag = new LinkedHashMap<>();
    /** How many more items her bag takes; below 0: not known, taken as enough. */
    public int room = -1;
    /** Where her master is, as she believes; null: she does not know. */
    public double[] master;
    public final Map<String, Place> places = new LinkedHashMap<>();
    /** An item's name or class as a routine writes it (lower case) to the ids it means now. */
    public final Map<String, List<String>> names = new LinkedHashMap<>();
    /** Her tasks: a name as a routine writes it (lower case) to the task's id. */
    public final Map<String, String> tasks = new LinkedHashMap<>();
    /** Item ids that count as food (a bare "all" leaves them with her). */
    public final List<String> foods = new ArrayList<>();
    /** From 0.26.6: a Work as's until that reads her eyes is looked over before it ends the step. */
    public boolean untilLooks = true;
    /** 0.26.7 on: she looks around in the background, so every way is seen within some 60 ticks of her work, and an until
     *  that reads her eyes is checked by glances at once; and her farm task is nudged to search when she knows of a ripe crop. */
    public boolean covers, nudge;

    public static final class Place {
        public String name = "";
        public boolean exists = true;
        public double[] at = {0, 0, 0};
        public String dim = "";
        /** Containers she remembers there. */
        public int known;
        /** The tick of her least recent look into one of them; below 0: never. */
        public long lookedAt = -1;
        /** By item id: how many she believes are there, and how many more would fit (absent: not known, taken as enough). */
        public final Map<String, Integer> in = new LinkedHashMap<>(), room = new LinkedHashMap<>();
        /** Her count of the crops there by growth stage (the last is ripe), or null; and the tick she last saw them. */
        public int[] crops;
        public long cropsAt = -1;
        /** The crop's block id, as her lines name it; "crops" when the line did not say. */
        public String cropsBlock = "crops";
        /** Each container she remembers there, by item id what she believes is in it (the named items); empty when not said. */
        public final List<Map<String, Integer>> boxes = new ArrayList<>();

        /** Room for an item no room is said for: below 0, not known (taken as enough). */
        public int roomElse = -1;

        public int ripe() {
            return crops == null || crops.length == 0 ? 0 : crops[crops.length - 1];
        }

        public int total() {
            int n = 0;
            if (crops != null) for (int c : crops) n += c;
            return n;
        }

        Place copy() {
            Place p = new Place();
            p.name = name;
            p.exists = exists;
            p.at = at.clone();
            p.dim = dim;
            p.known = known;
            p.lookedAt = lookedAt;
            p.in.putAll(in);
            p.room.putAll(room);
            p.crops = crops == null ? null : crops.clone();
            p.cropsAt = cropsAt;
            p.roomElse = roomElse;
            p.cropsBlock = cropsBlock;
            for (Map<String, Integer> x : boxes) p.boxes.add(new LinkedHashMap<>(x));
            return p;
        }
    }

    public static String key(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    public Place place(String name) {
        Place p = places.get(key(name));
        return p != null && p.exists ? p : null;
    }

    /** The ids an item's name or class means; a name not listed is taken as an id itself. */
    public List<String> ids(String item) {
        List<String> ids = names.get(key(item));
        return ids != null ? ids : List.of(item.trim());
    }

    public int inBag(String item) {
        int n = 0;
        for (String id : ids(item)) n += bag.getOrDefault(id, 0);
        return n;
    }

    public Beliefs copy() {
        Beliefs b = new Beliefs();
        b.tick = tick;
        b.dayTime = dayTime;
        b.day = day;
        b.season = season;
        b.term = term;
        b.weather = weather;
        b.raining = raining;
        b.masterNear = masterNear;
        b.hostiles = hostiles;
        b.hp = hp;
        b.food = food;
        b.favorability = favorability;
        b.at = at.clone();
        b.place = place;
        b.bag.putAll(bag);
        b.room = room;
        b.master = master == null ? null : master.clone();
        for (Map.Entry<String, Place> e : places.entrySet()) b.places.put(e.getKey(), e.getValue().copy());
        for (Map.Entry<String, List<String>> e : names.entrySet()) b.names.put(e.getKey(), new ArrayList<>(e.getValue()));
        b.tasks.putAll(tasks);
        b.foods.addAll(foods);
        b.untilLooks = untilLooks;
        b.covers = covers;
        b.nudge = nudge;
        return b;
    }

    // Reading. The shape is Planner's draft of the begin line (the design's section 11); Core's may differ.

    public static Beliefs fromJson(JsonObject o) {
        Beliefs b = new Beliefs();
        b.tick = num(o, "t", 0).longValue();
        b.dayTime = num(o, "day_time", num(o, "tod", 0)).longValue();
        b.day = num(o, "day", 0).intValue();
        b.season = str(o, "season");
        b.term = str(o, "term");
        b.weather = str(o, "weather");
        b.raining = o.has("raining") && o.get("raining").getAsBoolean();
        b.masterNear = o.has("master_near") && o.get("master_near").getAsBoolean();
        b.hostiles = num(o, "hostiles", 0).doubleValue();
        b.hp = num(o, "hp", 20).doubleValue();
        b.food = num(o, "food", 0).doubleValue();
        b.favorability = num(o, "favorability", 0).doubleValue();
        if (o.has("at")) b.at = xyz(o.getAsJsonArray("at"));
        b.place = str(o, "place");
        counts(o, "bag", b.bag);
        // the begin line (0.26.6) says her bag's empty slots; a slot taken as a stack of 64
        b.room = o.has("free") ? num(o, "free", 0).intValue() * 64 : num(o, "room", -1).intValue();
        if (o.has("until_looks")) b.untilLooks = o.get("until_looks").getAsBoolean();
        if (o.has("mod")) { // the mod's version her lines were written by: which way of looking and working holds
            String[] v = o.get("mod").getAsString().split("\\.");
            int[] n = new int[3];
            for (int i = 0; i < 3 && i < v.length; i++) n[i] = v[i].matches("\\d+") ? Integer.parseInt(v[i]) : 0;
            int at = n[0] * 1000000 + n[1] * 1000 + n[2];
            b.untilLooks = at == 26006;
            b.covers = b.nudge = at >= 26007;
        }
        if (o.has("covers")) b.covers = o.get("covers").getAsBoolean();
        if (o.has("nudge")) b.nudge = o.get("nudge").getAsBoolean();
        if (o.has("master")) { // a position; or, as the begin line has it from 0.26.7, where she last saw or heard him: at, age, by
            JsonElement m = o.get("master");
            if (m.isJsonArray()) b.master = xyz(m.getAsJsonArray());
            else if (m.isJsonObject() && m.getAsJsonObject().has("at")) b.master = xyz(m.getAsJsonObject().getAsJsonArray("at"));
        }
        if (o.has("places")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("places").entrySet()) {
                JsonObject po = e.getValue().getAsJsonObject();
                Place p = new Place();
                p.name = e.getKey();
                p.exists = !po.has("exists") || po.get("exists").getAsBoolean();
                if (po.has("at")) p.at = xyz(po.getAsJsonArray("at"));
                p.dim = str(po, "dim");
                p.known = num(po, "known", 0).intValue();
                p.lookedAt = po.has("looked_age") ? b.tick - num(po, "looked_age", 0).longValue() : num(po, "looked_at", -1).longValue();
                long freeSlots = 0;
                if (po.has("boxes")) {
                    for (JsonElement x : po.getAsJsonArray("boxes")) {
                        Map<String, Integer> box = new LinkedHashMap<>();
                        counts(x.getAsJsonObject(), "items", box);
                        p.boxes.add(box);
                        freeSlots += num(x.getAsJsonObject(), "free", 0).longValue();
                    }
                }
                counts(po, "in", p.in);
                counts(po, "room", p.room);
                if (po.has("crops")) {
                    JsonElement c = po.get("crops"); // counts by stage; or one crop's, under its block id; or as a line writes them
                    long age = -1;
                    if (c.isJsonObject() && c.getAsJsonObject().has("stages")) {
                        age = num(c.getAsJsonObject(), "age", 0).longValue();
                        c = c.getAsJsonObject().get("stages");
                    }
                    if (c.isJsonObject() && c.getAsJsonObject().size() > 0) {
                        Map.Entry<String, JsonElement> first = c.getAsJsonObject().entrySet().iterator().next();
                        p.cropsBlock = first.getKey();
                        c = first.getValue();
                    }
                    JsonArray a = c.getAsJsonArray();
                    p.crops = new int[a.size()];
                    for (int i = 0; i < a.size(); i++) p.crops[i] = a.get(i).getAsInt();
                    p.cropsAt = age >= 0 ? b.tick - age : num(po, "crops_at", b.tick).longValue();
                }
                // a place with containers and no room said for an item (an item class): what its free slots would take
                if (po.has("boxes")) p.roomElse = (int) Math.min(Integer.MAX_VALUE, freeSlots * 64);
                b.places.put(key(p.name), p);
            }
        }
        if (o.has("names")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("names").entrySet()) {
                List<String> ids = new ArrayList<>();
                for (JsonElement x : e.getValue().getAsJsonArray()) ids.add(x.getAsString());
                b.names.put(key(e.getKey()), ids);
            }
        }
        if (o.has("tasks")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("tasks").entrySet()) b.tasks.put(key(e.getKey()), e.getValue().getAsString());
        if (o.has("foods")) for (JsonElement x : o.getAsJsonArray("foods")) b.foods.add(x.getAsString());
        return b;
    }

    static Number num(JsonObject o, String k, Number or) {
        return o.has(k) && o.get(k).isJsonPrimitive() && o.getAsJsonPrimitive(k).isNumber() ? o.get(k).getAsNumber() : or;
    }

    static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    static double[] xyz(JsonArray a) {
        return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    static void counts(JsonObject o, String k, Map<String, Integer> into) {
        if (!o.has(k)) return;
        for (Map.Entry<String, JsonElement> e : o.getAsJsonObject(k).entrySet()) into.put(e.getKey(), e.getValue().getAsInt());
    }
}
