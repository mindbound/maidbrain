package local.maidbrain.routine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import local.maidbrain.routine.Program.Const;
import local.maidbrain.routine.Program.Connector;
import local.maidbrain.routine.Program.ItemValue;
import local.maidbrain.routine.Program.Op;
import local.maidbrain.routine.Program.Sensor;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;
import local.maidbrain.routine.Problem.Path;
import org.jetbrains.annotations.Nullable;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads a routine from its JSON and writes it back (0.17.0). Reading builds as much as it can and lists what it couldn't
 * make sense of as errors with their place in the tree; types, missing parts and names are the {@link Checker}'s job.
 */
public final class ProgramJson {
    private ProgramJson() {}

    public record Read(@Nullable Program program, List<Problem> problems) {}

    /** Width the pretty printer aims for. */
    public static final int WIDTH = 100;

    // ---- reading ------------------------------------------------------------------------------------------------

    public static Read read(String text) {
        List<Problem> problems = new ArrayList<>();
        JsonElement root;
        try {
            root = parse(stripFence(text), problems);
        } catch (Exception e) {
            problems.clear();
            problems.add(Problem.error("", "not valid JSON" + jsonError(e), null));
            return new Read(null, problems);
        }
        if (!root.isJsonObject()) {
            problems.add(Problem.error("", "a routine is a JSON object: {\"routine\": \"name\", \"steps\": [...]}", null));
            return new Read(null, problems);
        }
        return new Read(fromJson(root.getAsJsonObject(), problems), problems);
    }

    public static Program fromJson(JsonObject o, List<Problem> problems) {
        String name = "";
        List<Step> steps = new ArrayList<>();
        int[] startAt = null;
        List<Connector> connectors = new ArrayList<>();
        Program p = new Program(name, steps);
        for (Map.Entry<String, JsonElement> en : o.entrySet()) {
            String k = en.getKey();
            JsonElement v = en.getValue();
            switch (k) {
                case "routine", "name" -> {
                    if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) p.name = v.getAsString().trim();
                    else problems.add(Problem.error(k, "the routine's name is text", p));
                }
                case "steps" -> {
                    if (v.isJsonArray()) p.steps.addAll(steps(v.getAsJsonArray(), new Path(List.of("steps")), problems, 1));
                    else problems.add(Problem.error("steps", "steps is a list: [{\"do\": ...}, ...]", p));
                }
                case "start_at" -> p.startAt = cell(v, new Path(List.of("start_at")), problems, p);
                case "notes" -> p.notes = notes(v, new Path(List.of("notes")), problems, p); // 0.26.0
                case "takes" -> takes(v, new Path(List.of("takes")), problems, p); // 0.26.3
                case "connectors" -> {
                    if (!v.isJsonArray()) {
                        problems.add(Problem.error("connectors", "connectors is a list", p));
                        break;
                    }
                    int i = 0;
                    for (JsonElement c : v.getAsJsonArray()) {
                        Path at = new Path(List.of("connectors")).index(i++);
                        Connector con = connector(c, at, problems);
                        if (con != null) p.connectors.add(con);
                    }
                }
                default -> problems.add(Problem.error(k, "unknown part \"" + k + "\"" + closeTo(k, List.of("routine", "notes", "takes", "steps", "start_at", "connectors"))
                        + " (a routine has routine, steps, notes, takes, and from the editor start_at and connectors)", p));
            }
        }
        Layout.complete(p); // 0.17.8: an older routine's counts get pieces of their own
        return p;
    }

    /**
     * 0.26.0: a routine's notes (Planner's spec, section 3): achieves (text), applies_when (a true-or-false value, checked
     * like a when, never run), assumes (texts), from (by: master, maid or planner; goal; model). Every key may be left out.
     * Its form is read here; the limits and applies_when's sense are the checker's.
     */
    @Nullable
    static Program.Notes notes(JsonElement v, Path path, List<Problem> problems, Program p) {
        if (!v.isJsonObject()) {
            problems.add(Problem.error(path.toString(), "notes is an object: {\"achieves\": \"...\", \"applies_when\": {...}, \"assumes\": [\"...\"], \"from\": {\"by\": \"master\"}}", p));
            return null;
        }
        Program.Notes n = new Program.Notes();
        for (Map.Entry<String, JsonElement> en : v.getAsJsonObject().entrySet()) {
            String k = en.getKey();
            JsonElement e = en.getValue();
            Path at = path.key(k);
            switch (k) {
                case "achieves" -> {
                    if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) n.achieves = e.getAsString();
                    else problems.add(Problem.error(at.toString(), "achieves is text: what holds when it ends well", p));
                }
                case "applies_when" -> {
                    Value w = value(e, at, problems, 1);
                    if (w != null) {
                        List<Value> all = new ArrayList<>();
                        Program.values(w, all);
                        if (all.stream().anyMatch(x -> x.at != null || x.sides != null)) {
                            problems.add(Problem.error(at.toString(), "notes have no place in the grid: no at or sides in them", p));
                            for (Value x : all) {
                                x.at = null;
                                x.sides = null;
                            }
                        }
                        n.appliesWhen = w;
                    }
                }
                case "assumes" -> {
                    if (!e.isJsonArray()) {
                        problems.add(Problem.error(at.toString(), "assumes is a list of texts: [\"the storage room holds Wheat Seeds\"]", p));
                        break;
                    }
                    int i = 0;
                    for (JsonElement x : e.getAsJsonArray()) {
                        if (x.isJsonPrimitive() && x.getAsJsonPrimitive().isString()) n.assumes.add(x.getAsString());
                        else problems.add(Problem.error(at.index(i).toString(), "assumes is a list of texts", p));
                        i++;
                    }
                }
                case "from" -> {
                    if (!e.isJsonObject()) {
                        problems.add(Problem.error(at.toString(), "from is an object: {\"by\": \"master\", \"goal\": \"...\", \"model\": \"...\"}", p));
                        break;
                    }
                    for (Map.Entry<String, JsonElement> f : e.getAsJsonObject().entrySet()) {
                        Path fat = at.key(f.getKey());
                        JsonElement fv = f.getValue();
                        String text = fv.isJsonPrimitive() && fv.getAsJsonPrimitive().isString() ? fv.getAsString() : null;
                        switch (f.getKey()) {
                            case "by" -> {
                                if (text == null || !Spec.FROM_BY.contains(text)) problems.add(Problem.error(fat.toString(), "by is master, maid or planner", p));
                                else n.fromBy = text;
                            }
                            case "goal", "model" -> {
                                if (text == null) problems.add(Problem.error(fat.toString(), f.getKey() + " is text", p));
                                else if (f.getKey().equals("goal")) n.fromGoal = text;
                                else n.fromModel = text;
                            }
                            default -> problems.add(Problem.error(fat.toString(), "unknown part \"" + f.getKey() + "\" of from" + closeTo(f.getKey(), List.of("by", "goal", "model"))
                                    + " (it takes by, goal, model)", p));
                        }
                    }
                }
                case "at", "sides" -> problems.add(Problem.error(at.toString(), "notes have no place in the grid: no at or sides in them", p));
                default -> problems.add(Problem.error(at.toString(), "unknown part \"" + k + "\" of notes" + closeTo(k, List.of("achieves", "applies_when", "assumes", "from"))
                        + " (notes take achieves, applies_when, assumes, from)", p));
            }
        }
        return n;
    }

    /**
     * 0.26.3 (Planner's calls-and-classes spec, section 2): what a routine takes: a list of none to two
     * {@code {"name": "what", "type": "item"}}. Names are 1 to 16 of a-z, 0-9, _, each once; types number, bool, text,
     * place, item, task.
     */
    static void takes(JsonElement v, Path path, List<Problem> problems, Program p) {
        if (!v.isJsonArray()) {
            problems.add(Problem.error(path.toString(), "takes is a list: [{\"name\": \"what\", \"type\": \"item\"}]", p));
            return;
        }
        JsonArray a = v.getAsJsonArray();
        if (a.size() > Spec.MAX_TAKES) problems.add(Problem.error(path.toString(), "a routine takes at most " + Spec.MAX_TAKES + " values", p));
        for (int i = 0; i < a.size(); i++) {
            Path at = path.index(i);
            JsonElement e = a.get(i);
            if (!e.isJsonObject()) {
                problems.add(Problem.error(at.toString(), "each is {\"name\": \"what\", \"type\": \"item\"}", p));
                continue;
            }
            JsonObject o = e.getAsJsonObject();
            String name = o.get("name") instanceof JsonPrimitive np && np.isString() ? np.getAsString().trim() : null;
            String type = o.get("type") instanceof JsonPrimitive tp && tp.isString() ? tp.getAsString().trim().toLowerCase(java.util.Locale.ROOT) : null;
            for (String k : o.keySet()) {
                if (!k.equals("name") && !k.equals("type")) problems.add(Problem.error(at.key(k).toString(), "unknown part \"" + k + "\"" + closeTo(k, List.of("name", "type")) + " (it takes name and type)", p));
            }
            if (name == null || !Spec.takeName(name)) {
                problems.add(Problem.error(at.key("name").toString(), "a name is 1 to 16 of a-z, 0-9 and _", p));
                continue;
            }
            if (type == null || !Spec.TAKE_TYPES.containsKey(type)) {
                problems.add(Problem.error(at.key("type").toString(), "the type is one of " + String.join(", ", Spec.TAKE_TYPES.keySet()), p));
                continue;
            }
            if (p.takes.stream().anyMatch(t -> t.name().equals(name))) {
                problems.add(Problem.error(at.key("name").toString(), "\"" + name + "\" is taken twice", p));
                continue;
            }
            if (p.takes.size() < Spec.MAX_TAKES) p.takes.add(new Program.Take(name, Spec.TAKE_TYPES.get(type)));
        }
    }

    /**
     * 0.26.3: what a routine takes as the editor's settings write it, {@code what: item, where: place} (none: empty);
     * what's wrong goes into {@code problems} (path "takes"), and what reads is kept.
     */
    public static List<Program.Take> takesText(String text, List<Problem> problems) {
        List<Program.Take> out = new ArrayList<>();
        if (text == null || text.isBlank()) return out;
        for (String part : text.split("[,;]")) {
            String t = part.trim();
            if (t.isEmpty()) continue;
            String[] nt = t.split("\\s*[:\\s]\\s*", 2);
            String name = nt[0].trim().toLowerCase(java.util.Locale.ROOT), type = nt.length > 1 ? nt[1].trim().toLowerCase(java.util.Locale.ROOT) : "";
            if (!Spec.takeName(name)) {
                problems.add(Problem.error("takes", "\"" + nt[0].trim() + "\": a name is 1 to 16 of a-z, 0-9 and _", null));
                continue;
            }
            if (!Spec.TAKE_TYPES.containsKey(type)) {
                problems.add(Problem.error("takes", name + (type.isEmpty() ? " needs a type" : ": \"" + type + "\" isn't a type") + " (" + String.join(", ", Spec.TAKE_TYPES.keySet()) + ")", null));
                continue;
            }
            if (out.stream().anyMatch(x -> x.name().equals(name))) {
                problems.add(Problem.error("takes", "\"" + name + "\" is taken twice", null));
                continue;
            }
            if (out.size() >= Spec.MAX_TAKES) {
                problems.add(Problem.error("takes", "a routine takes at most " + Spec.MAX_TAKES + " values", null));
                break;
            }
            out.add(new Program.Take(name, Spec.TAKE_TYPES.get(type)));
        }
        return out;
    }

    /** 0.26.3: what a routine takes, as the editor's settings show it: {@code what: item, where: place}. */
    public static String takesWords(List<Program.Take> takes) {
        return String.join(", ", takes.stream().map(t -> t.name() + ": " + Spec.takeWord(t.type())).toList());
    }

    /** 0.26.3: what a routine takes, as JSON. */
    public static JsonArray takesJson(List<Program.Take> takes) {
        JsonArray a = new JsonArray();
        for (Program.Take t : takes) {
            JsonObject o = new JsonObject();
            o.addProperty("name", t.name());
            o.addProperty("type", Spec.takeWord(t.type()));
            a.add(o);
        }
        return a;
    }

    /** 0.26.0: notes as JSON, in their own order. */
    public static JsonObject notesJson(Program.Notes n) {
        JsonObject o = new JsonObject();
        if (n.achieves != null) o.addProperty("achieves", n.achieves);
        if (n.appliesWhen != null) o.add("applies_when", valueJson(n.appliesWhen));
        if (!n.assumes.isEmpty()) {
            JsonArray a = new JsonArray();
            for (String x : n.assumes) a.add(x);
            o.add("assumes", a);
        }
        if (n.fromBy != null || n.fromGoal != null || n.fromModel != null) {
            JsonObject f = new JsonObject();
            if (n.fromBy != null) f.addProperty("by", n.fromBy);
            if (n.fromGoal != null) f.addProperty("goal", n.fromGoal);
            if (n.fromModel != null) f.addProperty("model", n.fromModel);
            o.add("from", f);
        }
        return o;
    }

    private static List<Step> steps(JsonArray a, Path path, List<Problem> problems, int depth) {
        List<Step> out = new ArrayList<>();
        for (int i = 0; i < a.size(); i++) {
            Path at = path.index(i);
            JsonElement e = a.get(i);
            if (!e.isJsonObject()) {
                problems.add(Problem.error(at.toString(), "a step is an object: {\"do\": \"go_to\", ...}", null));
                continue;
            }
            for (JsonObject one : oneKindEach(e.getAsJsonObject())) {
                Step s = step(one, at, problems, depth);
                if (s != null) out.add(s);
            }
        }
        return out;
    }

    /**
     * 0.17.8: a step whose items are a list of kinds (her AI's way, and older routines') is read as one step per kind,
     * in order, each with the rest of the step; only the first keeps the step's cell (the layout places the others).
     */
    static List<JsonObject> oneKindEach(JsonObject o) {
        JsonElement its = o.get("items");
        JsonArray list = null;
        if (its != null && its.isJsonArray()) list = its.getAsJsonArray();
        else if (its != null && its.isJsonObject() && its.getAsJsonObject().get("value") instanceof JsonArray a) list = a; // laid out before 0.17.8
        if (list == null || list.isEmpty()) return List.of(o);
        List<JsonObject> out = new ArrayList<>();
        for (int j = 0; j < list.size(); j++) {
            JsonObject c = o.deepCopy();
            c.add("items", list.get(j).deepCopy());
            if (j > 0) {
                c.remove("at");
                c.remove("sides");
            }
            out.add(c);
        }
        return out;
    }

    @Nullable
    private static Step step(JsonObject o, Path path, List<Problem> problems, int depth) {
        JsonElement d = o.get("do");
        if (d == null || !d.isJsonPrimitive() || !d.getAsJsonPrimitive().isString()) {
            problems.add(Problem.error(path.toString(), "a step needs \"do\": which step it is (" + String.join(", ", Spec.STEPS.keySet()) + ")", null));
            return null;
        }
        String kind = d.getAsString().trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_').replace('-', '_');
        Spec.StepSpec spec = Spec.STEPS.get(kind);
        Step s = new Step(kind);
        if (spec == null) {
            problems.add(Problem.error(path.key("do").toString(), "unknown step \"" + d.getAsString() + "\"" + Names.suggest(kind, Spec.STEPS.keySet()), s));
            return null;
        }
        for (Map.Entry<String, JsonElement> en : o.entrySet()) {
            String k = en.getKey();
            JsonElement v = en.getValue();
            Path at = path.key(k);
            if (k.equals("do")) continue;
            if (k.equals("at")) s.at = cell(v, at, problems, s);
            else if (k.equals("sides")) s.sides = sides(v, at, problems, s);
            else if (k.equals("else_at") && Spec.hasElse(kind)) s.elseAt = cell(v, at, problems, s);
            else if (k.equals("else_sides") && Spec.hasElse(kind)) s.elseSides = sides(v, at, problems, s);
            else if (k.equals("until_at") && kind.equals("work_as")) s.untilAt = cell(v, at, problems, s); // 0.26.0
            else if (k.equals("until_sides") && kind.equals("work_as")) s.untilSides = sides(v, at, problems, s);
            else if (k.equals("with") && kind.equals("call")) { // 0.26.3: the values it gives, by the names the routine takes
                if (!v.isJsonObject()) {
                    problems.add(Problem.error(at.toString(), "with is an object: {\"what\": \"Wheat\", \"where\": \"bunker\"}", s));
                    continue;
                }
                for (Map.Entry<String, JsonElement> w : v.getAsJsonObject().entrySet()) {
                    Value val = value(w.getValue(), at.key(w.getKey()), problems, depth);
                    if (val != null) s.params.put(Program.WITH + w.getKey().trim(), val);
                }
            } else if (k.equals("called_hash") && kind.equals("call") && v.isJsonPrimitive()) s.calledHash = v.getAsString(); // filled in for a run
            else if (k.equals("called_routine_hash") && kind.equals("call") && v.isJsonPrimitive()) s.calledRoutineHash = v.getAsString(); // 0.26.4
            else if (spec.param(k) != null) {
                Value val = value(v, at, problems, depth);
                if (val != null && spec.param(k).type() == Spec.Type.ITEMS) val = items(val);
                if (val != null) s.params.put(k, val);
            } else if (spec.blocks().contains(k)) {
                if (!v.isJsonArray()) problems.add(Problem.error(at.toString(), k + " is a list of steps: [{\"do\": ...}, ...]", s));
                else s.blocks.put(k, steps(v.getAsJsonArray(), at, problems, depth + 1));
            } else {
                List<String> takes = new ArrayList<>();
                for (Spec.Param p : spec.params()) takes.add(p.key());
                takes.addAll(spec.blocks());
                List<String> could = new ArrayList<>(takes);
                could.addAll(List.of("at", "sides"));
                if (Spec.hasElse(kind)) could.addAll(List.of("else_at", "else_sides"));
                if (kind.equals("work_as")) could.addAll(List.of("until_at", "until_sides"));
                if (kind.equals("call")) {
                    takes.add("with");
                    could.add("with");
                }
                problems.add(Problem.error(at.toString(), "unknown part \"" + k + "\" for " + kind + closeTo(k, could)
                        + (takes.isEmpty() ? " (it takes none)" : " (it takes " + String.join(", ", takes) + ")"), s));
            }
        }
        // keep the spec's order, whatever order the JSON had
        reorder(s, spec);
        return s;
    }

    private static void reorder(Step s, Spec.StepSpec spec) {
        Map<String, Value> ps = new java.util.LinkedHashMap<>(s.params);
        s.params.clear();
        for (Spec.Param p : spec.params()) if (ps.containsKey(p.key())) s.params.put(p.key(), ps.get(p.key()));
        for (Map.Entry<String, Value> en : ps.entrySet()) if (en.getKey().startsWith(Program.WITH)) s.params.put(en.getKey(), en.getValue()); // 0.26.3: a call's values, as written
        Map<String, List<Step>> bs = new java.util.LinkedHashMap<>(s.blocks);
        s.blocks.clear();
        for (String b : spec.blocks()) if (bs.containsKey(b)) s.blocks.put(b, bs.get(b));
    }

    @Nullable
    static Value value(JsonElement e, Path path, List<Problem> problems, int depth) {
        if (e == null || e.isJsonNull()) {
            problems.add(Problem.error(path.toString(), "empty: a value goes here", null));
            return null;
        }
        if (e.isJsonPrimitive()) {
            JsonPrimitive p = e.getAsJsonPrimitive();
            if (p.isBoolean()) return new Const(p.getAsBoolean());
            if (p.isNumber()) return new Const(p.getAsDouble());
            return new Const(p.getAsString());
        }
        if (e.isJsonArray()) {
            problems.add(Problem.error(path.toString(), "a list goes only in a step's items (it's read as one step per kind)", null));
            return null;
        }
        JsonObject o = e.getAsJsonObject();
        if (o.has("value")) {
            Value inner = value(o.get("value"), path.key("value"), problems, depth);
            if (inner == null) return null;
            if (!(inner instanceof Const)) {
                problems.add(Problem.error(path.toString(), "\"value\" holds a constant (a number, text, true or false)", inner));
                return null;
            }
            layout(o, inner, path, problems, Set.of("value"));
            return inner;
        }
        if (o.has("item")) {
            ItemValue iv = itemValue(o, path, problems, depth);
            if (iv == null) return null;
            layout(o, iv, path, problems, Set.of("item", "count"));
            return iv;
        }
        if (o.has("arg")) { // 0.26.3: a value the routine takes
            JsonElement n = o.get("arg");
            if (!n.isJsonPrimitive() || !n.getAsJsonPrimitive().isString() || n.getAsString().isBlank()) {
                problems.add(Problem.error(path.key("arg").toString(), "arg names a value the routine takes: {\"arg\": \"what\"}", null));
                return null;
            }
            Program.Arg a = new Program.Arg(n.getAsString().trim());
            layout(o, a, path, problems, Set.of("arg"));
            return a;
        }
        String name = null;
        for (String k : o.keySet()) {
            if (Spec.LAYOUT_KEYS.contains(k)) continue;
            if (name != null) {
                problems.add(Problem.error(path.toString(), "an operator or sensor is an object with one key, such as {\">=\": [a, b]} or {\"in_bag\": \"Wheat\"}", null));
                return null;
            }
            name = k;
        }
        if (name == null) {
            problems.add(Problem.error(path.toString(), "empty object: a value goes here", null));
            return null;
        }
        String opName = Spec.OP_ALIASES.getOrDefault(name, name);
        JsonElement argsJ = o.get(name);
        List<Value> args = new ArrayList<>();
        Value out;
        if (Spec.OPS.containsKey(opName)) {
            Path ap = path.key(opName);
            if (argsJ.isJsonArray()) {
                JsonArray a = argsJ.getAsJsonArray();
                for (int i = 0; i < a.size(); i++) {
                    Value v = value(a.get(i), ap.index(i), problems, depth + 1);
                    if (v != null) args.add(v);
                }
            } else {
                Value v = value(argsJ, ap, problems, depth + 1);
                if (v != null) args.add(v);
            }
            out = new Op(opName, args);
        } else if (Spec.SENSORS.containsKey(name)) {
            Path ap = path.key(name);
            if (argsJ.isJsonArray()) {
                JsonArray a = argsJ.getAsJsonArray();
                for (int i = 0; i < a.size(); i++) {
                    Value v = value(a.get(i), ap.index(i), problems, depth + 1);
                    if (v != null) args.add(v);
                }
            } else if (!argsJ.isJsonNull() && !(argsJ.isJsonObject() && argsJ.getAsJsonObject().size() == 0)
                    && !(argsJ.isJsonPrimitive() && argsJ.getAsJsonPrimitive().isBoolean() && argsJ.getAsBoolean())) {
                Value v = value(argsJ, ap, problems, depth + 1);
                if (v != null) args.add(v);
            }
            Spec.Fn fn = Spec.SENSORS.get(name);
            for (int i = 0; i < args.size(); i++) if (fn.arg(i) == Spec.Type.ITEM) args.set(i, items(args.get(i))); // 0.17.8: an item piece
            out = new Sensor(name, args);
        } else {
            List<String> all = new ArrayList<>(Spec.OPS.keySet());
            all.addAll(Spec.SENSORS.keySet());
            problems.add(Problem.error(path.toString(), "unknown operator or sensor \"" + name + "\"" + Names.suggest(name, all), null));
            return null;
        }
        layout(o, out, path, problems, Set.of(name));
        return out;
    }

    /** Text where an item goes: "all", "taken", or one item's name (all of it), as an item piece (0.17.8). */
    static Value items(Value v) {
        if (v instanceof Program.Arg a) { // 0.26.3: the item a routine takes, as an item piece (all of it)
            ItemValue out = new ItemValue("", null, a.name);
            out.at = v.at;
            out.sides = v.sides;
            return out;
        }
        if (!(v instanceof Const c) || !(c.value instanceof String s)) return v;
        String t = s.trim();
        ItemValue out = new ItemValue(special(t) ? t.toLowerCase(java.util.Locale.ROOT) : t, null);
        out.at = v.at;
        out.sides = v.sides;
        return out;
    }

    static boolean special(String t) {
        return t.equalsIgnoreCase("all") || t.equalsIgnoreCase("taken");
    }

    /** Reads "at" and "sides" from an object onto a piece; anything else but {@code own} is an error. */
    private static void layout(JsonObject o, Program.Piece piece, Path path, List<Problem> problems, Set<String> own) {
        for (Map.Entry<String, JsonElement> en : o.entrySet()) {
            String k = en.getKey();
            if (own.contains(k)) continue;
            if (k.equals("at")) piece.at = cell(en.getValue(), path.key(k), problems, piece);
            else if (k.equals("sides")) piece.sides = sides(en.getValue(), path.key(k), problems, piece);
            else {
                List<String> could = new ArrayList<>(own);
                could.addAll(List.of("at", "sides"));
                problems.add(Problem.error(path.key(k).toString(), "unknown part \"" + k + "\" here" + closeTo(k, could), piece));
            }
        }
    }

    /**
     * 0.17.8: {"item": "Bread", "count": 16}: the count a number, a value giving one ({"value": 16, "at": ...} when laid
     * out), or "all" / left out for all of it. Whether it's whole and in range is the {@link Checker}'s job.
     */
    @Nullable
    private static ItemValue itemValue(JsonObject o, Path path, List<Problem> problems, int depth) {
        JsonElement it = o.get("item");
        String arg = null;
        if (it.isJsonObject() && it.getAsJsonObject().size() == 1 && it.getAsJsonObject().get("arg") instanceof JsonPrimitive ap && ap.isString() && !ap.getAsString().isBlank()) {
            arg = ap.getAsString().trim(); // 0.26.3: {"item": {"arg": "what"}}
        } else if (!it.isJsonPrimitive() || !it.getAsJsonPrimitive().isString() || it.getAsString().isBlank()) {
            problems.add(Problem.error(path.key("item").toString(), "\"item\" is the item's name: \"Bread\"", null));
            return null;
        }
        for (String k : o.keySet()) {
            if (!k.equals("item") && !k.equals("count") && !Spec.LAYOUT_KEYS.contains(k)) {
                problems.add(Problem.error(path.key(k).toString(), "unknown part \"" + k + "\" of an item" + closeTo(k, List.of("item", "count")) + " (it takes item and count)", null));
                return null;
            }
        }
        Value count = null;
        JsonElement c = o.get("count");
        if (c != null && !c.isJsonNull() && !(c.isJsonPrimitive() && c.getAsJsonPrimitive().isString() && c.getAsString().equalsIgnoreCase("all"))) {
            if (c.isJsonPrimitive() && c.getAsJsonPrimitive().isNumber()) count = new Const(c.getAsDouble());
            else if (c.isJsonObject()) {
                count = value(c, path.key("count"), problems, depth + 1);
                if (count == null) return null;
            } else {
                problems.add(Problem.error(path.key("count").toString(), "count is a number (or a value that gives one), or \"all\"", null));
                return null;
            }
        }
        if (arg != null) return new ItemValue("", count, arg);
        String name = it.getAsString().trim();
        return new ItemValue(special(name) ? name.toLowerCase(java.util.Locale.ROOT) : name, count);
    }

    @Nullable
    private static int[] cell(JsonElement e, Path path, List<Problem> problems, @Nullable Object node) {
        if (e.isJsonArray() && e.getAsJsonArray().size() == 2) {
            JsonArray a = e.getAsJsonArray();
            if (a.get(0).isJsonPrimitive() && a.get(1).isJsonPrimitive() && a.get(0).getAsJsonPrimitive().isNumber() && a.get(1).getAsJsonPrimitive().isNumber()) {
                double x = a.get(0).getAsDouble(), y = a.get(1).getAsDouble();
                if (x == Math.floor(x) && y == Math.floor(y) && x >= 0 && y >= 0 && x < 64 && y < 64) return new int[]{(int) x, (int) y};
            }
        }
        problems.add(Problem.error(path.toString(), "a cell is [column, row], two whole numbers from 0", node));
        return null;
    }

    @Nullable
    private static String[] sides(JsonElement e, Path path, List<Problem> problems, @Nullable Object node) {
        String[] out = new String[4];
        if (e.isJsonObject()) {
            for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) {
                int i = Spec.SIDES.indexOf(en.getKey());
                if (i < 0) {
                    problems.add(Problem.error(path.key(en.getKey()).toString(), "a side is up, right, down or left", node));
                    return null;
                }
                if (en.getValue().isJsonNull()) continue;
                if (!en.getValue().isJsonPrimitive()) {
                    problems.add(Problem.error(path.key(en.getKey()).toString(), "a side's role is text", node));
                    return null;
                }
                out[i] = en.getValue().getAsString();
            }
            return out;
        }
        problems.add(Problem.error(path.toString(), "sides is {\"up\": ..., \"right\": ..., \"down\": ..., \"left\": ...}", node));
        return null;
    }

    @Nullable
    private static Connector connector(JsonElement e, Path path, List<Problem> problems) {
        if (!e.isJsonObject()) {
            problems.add(Problem.error(path.toString(), "a connector is {\"at\": [column, row], \"from\": side, \"to\": side}", null));
            return null;
        }
        JsonObject o = e.getAsJsonObject();
        int[] at = o.has("at") ? cell(o.get("at"), path.key("at"), problems, null) : null;
        String from = o.has("from") && o.get("from").isJsonPrimitive() ? o.get("from").getAsString() : "";
        String to = o.has("to") && o.get("to").isJsonPrimitive() ? o.get("to").getAsString() : "";
        if (at == null || !Spec.SIDES.contains(from) || !Spec.SIDES.contains(to) || from.equals(to)) {
            problems.add(Problem.error(path.toString(), "a connector needs at, and from and to as two different sides (up, right, down, left)", null));
            return null;
        }
        for (String k : o.keySet()) {
            if (!Set.of("at", "from", "to").contains(k)) problems.add(Problem.error(path.key(k).toString(), "unknown part \"" + k + "\" of a connector" + closeTo(k, List.of("at", "from", "to")), null));
        }
        return new Connector(at, from, to);
    }

    private static JsonElement parse(String text, List<Problem> problems) throws Exception {
        JsonReader r = new JsonReader(new StringReader(text));
        r.setLenient(false);
        JsonElement e = element(r, Path.ROOT, problems);
        if (r.peek() != JsonToken.END_DOCUMENT) throw new IllegalStateException("more after the end, at line " + r.getPath());
        return e;
    }

    /**
     * 0.17.4: Gson's own reading, but a key given twice in one object is an error (Gson keeps the last one without a
     * word, so {"hours": 1, "hours": 2} would read as 2 hours). The paths are the ones the rest of the reading uses.
     */
    private static JsonElement element(JsonReader r, Path path, List<Problem> problems) throws java.io.IOException {
        switch (r.peek()) {
            case BEGIN_OBJECT -> {
                JsonObject o = new JsonObject();
                r.beginObject();
                while (r.hasNext()) {
                    String k = r.nextName();
                    Path at = path.key(k);
                    JsonElement v = element(r, at, problems);
                    if (o.has(k)) problems.add(Problem.error(at.toString(), "\"" + k + "\" is here twice: write it once (only the last one would count)", null));
                    o.add(k, v);
                }
                r.endObject();
                return o;
            }
            case BEGIN_ARRAY -> {
                JsonArray a = new JsonArray();
                r.beginArray();
                int i = 0;
                while (r.hasNext()) a.add(element(r, path.index(i++), problems));
                r.endArray();
                return a;
            }
            case STRING -> {
                return new JsonPrimitive(r.nextString());
            }
            case NUMBER -> {
                return new JsonPrimitive(new com.google.gson.internal.LazilyParsedNumber(r.nextString()));
            }
            case BOOLEAN -> {
                return new JsonPrimitive(r.nextBoolean());
            }
            case NULL -> {
                r.nextNull();
                return JsonNull.INSTANCE;
            }
            default -> throw new IllegalStateException("unexpected " + r.peek() + " at " + r.getPath());
        }
    }

    /** 0.17.4: ": did you mean place?" for a part that's close to one this place takes, else nothing. */
    static String closeTo(String k, java.util.Collection<String> takes) {
        List<String> close = Names.close(k, takes, 2);
        return close.isEmpty() ? "" : ": did you mean " + String.join(" or ", close) + "?";
    }

    /** Models often wrap JSON in a ```json fence. */
    static String stripFence(String text) {
        String t = text == null ? "" : text.trim();
        if (t.startsWith("```")) {
            int nl = t.indexOf('\n');
            if (nl > 0) t = t.substring(nl + 1);
            if (t.endsWith("```")) t = t.substring(0, t.length() - 3);
        }
        return t.trim();
    }

    private static final java.util.regex.Pattern GSON_AT = java.util.regex.Pattern.compile("^(.*?)\\s*at line (\\d+) column (\\d+)(?: path (\\S+))?");

    /** Gson's message, put plainly (0.17.3): ": what" or " at line L, column C: a guess at what's wrong (Gson's words, path)". */
    static String jsonError(Exception e) {
        String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        int cut = m.indexOf("\nSee https");
        if (cut >= 0) m = m.substring(0, cut);
        m = m.replace("com.google.gson.stream.MalformedJsonException: ", "").trim().replaceAll("\\s+", " ");
        boolean strict = m.startsWith("Use JsonReader.setLenient(true) to accept malformed JSON");
        m = m.replace("Use JsonReader.setLenient(true) to accept malformed JSON", "").trim();
        java.util.regex.Matcher mt = GSON_AT.matcher(m);
        if (!mt.find()) return ": " + m;
        String what = mt.group(1).trim(), path = mt.group(4);
        String hint = what.startsWith("Unterminated array") ? "a comma or ] missing just before?"
                : what.startsWith("Unterminated object") ? "a comma or } missing just before?"
                : what.startsWith("Expected name") ? "a key in quotes expected: a comma too many just before?"
                : what.startsWith("Expected ':'") ? "a : missing after the key?"
                : what.startsWith("Unterminated string") ? "a closing \" missing?"
                : what.startsWith("Expected value") ? "a value missing?"
                : strict ? "something JSON doesn't allow: a comma before ] or }, a word without quotes, or more after the end?"
                : null;
        String detail = (what.isEmpty() ? "" : what) + (path == null ? "" : (what.isEmpty() ? "" : ", ") + "path " + path);
        String at = " at line " + mt.group(2) + ", column " + mt.group(3) + ": ";
        if (hint == null) return at + (what.isEmpty() ? "" : what) + (path == null ? "" : " (path " + path + ")");
        return at + hint + (detail.isEmpty() ? "" : " (" + detail + ")");
    }

    // ---- writing ------------------------------------------------------------------------------------------------

    public static JsonObject toJson(Program p) {
        JsonObject o = new JsonObject();
        if (p.name != null && !p.name.isEmpty()) o.addProperty("routine", p.name);
        if (p.notes != null) o.add("notes", notesJson(p.notes)); // 0.26.0
        if (!p.takes.isEmpty()) o.add("takes", takesJson(p.takes)); // 0.26.3
        if (p.startAt != null) o.add("start_at", cellJson(p.startAt));
        if (!p.connectors.isEmpty()) {
            JsonArray cs = new JsonArray();
            for (Connector c : p.connectors) {
                JsonObject co = new JsonObject();
                co.add("at", cellJson(c.at()));
                co.addProperty("from", c.from());
                co.addProperty("to", c.to());
                cs.add(co);
            }
            o.add("connectors", cs);
        }
        o.add("steps", stepsJson(p.steps));
        return o;
    }

    private static JsonArray stepsJson(List<Step> steps) {
        JsonArray a = new JsonArray();
        for (Step s : steps) a.add(stepJson(s));
        return a;
    }

    public static JsonObject stepJson(Step s) {
        JsonObject o = new JsonObject();
        o.addProperty("do", s.kind);
        Spec.StepSpec spec = s.spec();
        JsonObject with = null;
        for (Map.Entry<String, Value> en : s.params.entrySet()) {
            if (en.getKey().startsWith(Program.WITH)) { // 0.26.3: a call's values, as one object
                if (with == null) with = new JsonObject();
                with.add(en.getKey().substring(Program.WITH.length()), valueJson(en.getValue()));
                continue;
            }
            Spec.Param par = spec == null ? null : spec.param(en.getKey());
            o.add(en.getKey(), valueJson(en.getValue(), par != null && par.type() == Spec.Type.ITEMS));
        }
        if (with != null) o.add("with", with);
        if (s.calledHash != null) o.addProperty("called_hash", s.calledHash);
        if (s.calledRoutineHash != null) o.addProperty("called_routine_hash", s.calledRoutineHash); // 0.26.4
        for (Map.Entry<String, List<Step>> en : s.blocks.entrySet()) o.add(en.getKey(), stepsJson(en.getValue()));
        if (s.at != null) o.add("at", cellJson(s.at));
        if (s.sides != null && !Arrays.equals(s.sides, Spec.usualSides(s))) o.add("sides", sidesJson(s.sides));
        if (s.elseAt != null) o.add("else_at", cellJson(s.elseAt));
        if (s.elseSides != null && !Arrays.equals(s.elseSides, Spec.usualElseSides())) o.add("else_sides", sidesJson(s.elseSides));
        if (s.untilAt != null) o.add("until_at", cellJson(s.untilAt)); // 0.26.0
        if (s.untilSides != null && !Arrays.equals(s.untilSides, Spec.usualUntilSides())) o.add("until_sides", sidesJson(s.untilSides));
        return o;
    }

    public static JsonElement valueJson(Value v) {
        return valueJson(v, false);
    }

    /**
     * A value; {@code forItems}: it fills a step's items (0.17.8: an item piece there says "count": "all" when it has no
     * count, as her skill shows; in a sensor it's the item's name alone).
     */
    public static JsonElement valueJson(Value v, boolean forItems) {
        JsonElement core;
        boolean laid = v.at != null || v.sides != null;
        if (v instanceof Program.Arg a) { // 0.26.3
            JsonObject o = new JsonObject();
            o.addProperty("arg", a.name);
            addLayout(o, v, 0);
            return o;
        }
        if (v instanceof ItemValue iv) {
            if (iv.arg == null && !laid && iv.count == null && (iv.isSpecial() || !forItems)) return new JsonPrimitive(iv.item);
            JsonObject o = new JsonObject();
            if (iv.arg != null) {
                JsonObject a = new JsonObject();
                a.addProperty("arg", iv.arg);
                o.add("item", a);
            } else o.addProperty("item", iv.item);
            if (iv.count != null) o.add("count", valueJson(iv.count));
            else if (forItems && !iv.isSpecial()) o.addProperty("count", "all");
            if (v.at != null) o.add("at", cellJson(v.at));
            if (v.sides != null && !Arrays.equals(v.sides, Spec.usualItemSides(iv.count != null))) o.add("sides", sidesJson(v.sides));
            return o;
        }
        if (v instanceof Const c) {
            core = constJson(c.value);
            if (!laid) return core;
            JsonObject o = new JsonObject();
            o.add("value", core);
            addLayout(o, v, 0);
            return o;
        }
        JsonObject o = new JsonObject();
        if (v instanceof Op op) {
            if (op.op.equals("not") && op.args.size() == 1) o.add("not", valueJson(op.args.getFirst()));
            else {
                JsonArray a = new JsonArray();
                for (Value x : op.args) a.add(valueJson(x));
                o.add(op.op, a);
            }
            addLayout(o, v, op.args.size());
        } else if (v instanceof Sensor s) {
            if (s.args.size() == 1) o.add(s.name, valueJson(s.args.getFirst()));
            else {
                JsonArray a = new JsonArray();
                for (Value x : s.args) a.add(valueJson(x));
                o.add(s.name, a);
            }
            addLayout(o, v, s.args.size());
        }
        return o;
    }

    private static void addLayout(JsonObject o, Value v, int inputs) {
        if (v.at != null) o.add("at", cellJson(v.at));
        if (v.sides != null && !Arrays.equals(v.sides, Spec.usualValueSides(inputs))) o.add("sides", sidesJson(v.sides));
    }

    static JsonElement constJson(Object value) {
        if (value instanceof Boolean b) return new JsonPrimitive(b);
        if (value instanceof Double d) return number(d);
        if (value instanceof String s) return new JsonPrimitive(s);
        return JsonNull.INSTANCE;
    }

    static JsonPrimitive number(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return new JsonPrimitive((long) d);
        return new JsonPrimitive(d);
    }

    private static JsonArray cellJson(int[] at) {
        JsonArray a = new JsonArray();
        a.add(at[0]);
        a.add(at[1]);
        return a;
    }

    private static JsonObject sidesJson(String[] sides) {
        JsonObject o = new JsonObject();
        for (int i = 0; i < 4; i++) if (sides[i] != null) o.addProperty(Spec.SIDES.get(i), sides[i]);
        return o;
    }

    /**
     * 0.26.0: the steps alone, as compact JSON: no name, notes or layout. What steps_hash is over (Planner's spec, section 8),
     * and how a save tells whether its steps changed (notes.from).
     */
    public static String stepsOnly(Program p) {
        Program copy = read(write(p)).program();
        if (copy == null) return "";
        copy.clearLayout();
        // 0.26.5 (Planner's find in 0.26.4): a filled-in call's routine as saved (notes and layout in) isn't its steps
        for (Program.Step s : copy.allSteps()) s.calledRoutineHash = null;
        return compact(stepsJson(copy.steps));
    }

    /** The routine's JSON, laid out for reading: short parts on one line, blocks one step a line. */
    public static String write(Program p) {
        return pretty(toJson(p));
    }

    public static String pretty(JsonElement e) {
        StringBuilder sb = new StringBuilder();
        pretty(e, 0, sb);
        return sb.toString();
    }

    public static String compact(JsonElement e) {
        if (e.isJsonObject()) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) {
                if (!first) sb.append(", ");
                sb.append(new JsonPrimitive(en.getKey())).append(": ").append(compact(en.getValue()));
                first = false;
            }
            return sb.append('}').toString();
        }
        if (e.isJsonArray()) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (JsonElement x : e.getAsJsonArray()) {
                if (!first) sb.append(", ");
                sb.append(compact(x));
                first = false;
            }
            return sb.append(']').toString();
        }
        return e.toString();
    }

    private static int column(StringBuilder sb) {
        int nl = sb.lastIndexOf("\n");
        return sb.length() - (nl + 1);
    }

    private static void pretty(JsonElement e, int col, StringBuilder sb) {
        String c = compact(e);
        if (e.isJsonPrimitive() || e.isJsonNull() || col + c.length() <= WIDTH) {
            sb.append(c);
            return;
        }
        if (e.isJsonArray()) {
            sb.append('[');
            boolean first = true;
            for (JsonElement x : e.getAsJsonArray()) {
                if (!first) sb.append(",\n").append(" ".repeat(col + 1));
                pretty(x, col + 1, sb);
                first = false;
            }
            sb.append(']');
            return;
        }
        sb.append('{');
        int start = col + 1;
        boolean first = true;
        for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) {
            String head = new JsonPrimitive(en.getKey()) + ": ";
            JsonElement v = en.getValue();
            String vc = compact(v);
            if (!first) {
                boolean inline = column(sb) + 2 + head.length() + vc.length() <= WIDTH;
                boolean ownLine = start + head.length() + vc.length() <= WIDTH;
                boolean blockHead = isBlock(v) && column(sb) + 2 + head.length() + 1 <= WIDTH;
                if (inline || (blockHead && !ownLine)) sb.append(", ");
                else sb.append(",\n").append(" ".repeat(start));
            }
            sb.append(head);
            if (column(sb) + vc.length() <= WIDTH) sb.append(vc);
            else if (isBlock(v)) {
                sb.append("[\n");
                boolean f = true;
                for (JsonElement x : v.getAsJsonArray()) {
                    if (!f) sb.append(",\n");
                    sb.append(" ".repeat(col + 2));
                    pretty(x, col + 2, sb);
                    f = false;
                }
                sb.append(']');
            } else pretty(v, column(sb), sb);
            first = false;
        }
        sb.append('}');
    }

    private static boolean isBlock(JsonElement v) {
        if (!v.isJsonArray() || v.getAsJsonArray().isEmpty()) return false;
        for (JsonElement x : v.getAsJsonArray()) if (!x.isJsonObject() || !x.getAsJsonObject().has("do")) return false;
        return true;
    }
}
