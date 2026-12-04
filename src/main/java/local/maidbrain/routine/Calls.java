package local.maidbrain.routine;

import local.maidbrain.routine.Program.Arg;
import local.maidbrain.routine.Program.Const;
import local.maidbrain.routine.Program.ItemValue;
import local.maidbrain.routine.Program.Op;
import local.maidbrain.routine.Program.Sensor;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 0.26.3 (Planner's calls-and-classes spec, section 2): a routine with its calls filled in. As a run begins, each Call's
 * steps block becomes the called routine's steps, with the names it was given (places, items, tasks) written in; numbers,
 * true-or-false and text stay {@link Arg}s, worked out once as the call is reached. The run holds what it began with. No
 * routine may reach itself; the limits count on the filled-in routine. Pure Java.
 */
public final class Calls {
    private Calls() {}

    /** The household's routines, for filling calls in: by name, renames followed. */
    public interface Routines {
        /** The routine a name means now: its name and JSON, or null. */
        @Nullable
        Found find(String name);
    }

    public record Found(String name, String json) {}

    /** The routine with every call filled in; or, when it can't be, why: key routine_gone, bad_call or limit. */
    public record Filled(@Nullable Program program, @Nullable String key, @Nullable String why) {
        public boolean ok() {
            return program != null;
        }
    }

    private static final class Failure extends RuntimeException {
        final String key;

        Failure(String key, String why) {
            super(why, null, false, false);
            this.key = key;
        }
    }

    /** Whether a routine has a Call anywhere in its steps. */
    public static boolean hasCalls(Program p) {
        for (Step s : p.allSteps()) if (s.kind.equals("call")) return true;
        return false;
    }

    /** 0.26.3: whether a routine uses what only the JSON view and 0.26.3's grid pieces show: calls, takes, args, Return. */
    public static boolean usesCalls(Program p) {
        if (!p.takes.isEmpty()) return true;
        for (Step s : p.allSteps()) {
            if (s.kind.equals("call") || s.kind.equals("return")) return true;
            for (Value v : s.params.values()) {
                List<Value> all = new ArrayList<>();
                Program.values(v, all);
                for (Value x : all) if (x instanceof Arg || x instanceof ItemValue iv && iv.arg != null) return true;
            }
        }
        return false;
    }

    /** The routine with every call filled in, or why not. A routine that takes values can't be run by itself. */
    public static Filled fill(Program root, Routines rs) {
        if (!root.takes.isEmpty()) return new Filled(null, "bad_call", "\"" + root.name + "\" takes values: it can only be called from another routine");
        Program copy = copy(root);
        if (copy == null) return new Filled(null, "bad_call", "\"" + root.name + "\" can't be read");
        try {
            List<String> stack = new ArrayList<>();
            stack.add(root.name);
            fillSteps(copy.steps, rs, stack);
        } catch (Failure f) {
            return new Filled(null, f.key, f.getMessage());
        }
        int pieces = copy.pieces();
        if (pieces > Spec.MAX_PIECES) {
            return new Filled(null, "limit", "with its calls filled in it has " + pieces + " pieces; a routine may have " + Spec.MAX_PIECES);
        }
        int depth = depth(copy.steps, 1);
        if (depth > Spec.MAX_DEPTH) return new Filled(null, "limit", "with its calls filled in it is nested " + depth + " deep; a routine may be " + Spec.MAX_DEPTH);
        return new Filled(copy, null, null);
    }

    private static void fillSteps(List<Step> steps, Routines rs, List<String> stack) {
        for (Step s : steps) {
            if (!s.kind.equals("call")) {
                for (List<Step> b : s.blocks.values()) fillSteps(b, rs, stack);
                continue;
            }
            String name = s.called();
            Found f = name.isEmpty() ? null : rs.find(name);
            if (f == null) throw new Failure("routine_gone", "\"" + name + "\" isn't one of the household's routines any more");
            for (String on : stack) {
                if (key(on).equals(key(f.name()))) {
                    List<String> round = new ArrayList<>(stack.subList(stack.indexOf(on), stack.size()));
                    round.add(f.name());
                    throw new Failure("bad_call", "it can't call itself: " + String.join(" calls ", round));
                }
            }
            Program callee = read(f.json());
            if (callee == null) throw new Failure("bad_call", "\"" + f.name() + "\" can't be read");
            Map<String, Value> with = s.with();
            Set<String> takes = new LinkedHashSet<>();
            for (Program.Take t : callee.takes) takes.add(t.name());
            if (!with.keySet().equals(takes)) {
                throw new Failure("bad_call", "the call to \"" + f.name() + "\" gives " + (with.isEmpty() ? "nothing" : String.join(", ", with.keySet()))
                        + ", and it takes " + (takes.isEmpty() ? "nothing" : String.join(", ", takes)));
            }
            Map<String, String> names = new HashMap<>();
            for (Program.Take t : callee.takes) {
                if (!Spec.nameType(t.type())) continue;
                Value v = with.get(t.name());
                String n = v instanceof Const c && c.value instanceof String str ? str
                        : v instanceof ItemValue iv && iv.arg == null && !iv.isSpecial() && iv.count == null ? iv.item : null;
                if (n == null || n.isBlank()) throw new Failure("bad_call", "the call to \"" + f.name() + "\" gives its " + t.name() + " as no name");
                names.put(t.name(), n.trim());
                s.params.put(Program.WITH + t.name(), new Const(n.trim()));
            }
            List<Step> body = callee.steps;
            substitute(body, names);
            s.params.put("routine", new Const(f.name()));
            s.blocks.put("steps", body);
            s.calledHash = hash8(ProgramJson.stepsOnly(callee)); // of its steps with the names it was given written in
            s.calledRoutineHash = hash8(f.json()); // 0.26.4: of the routine as saved, the same for every caller
            stack.add(f.name());
            fillSteps(body, rs, stack);
            stack.removeLast();
        }
    }

    /** Writes the names a called routine was given into its steps: its args of place, item or task. */
    static void substitute(List<Step> steps, Map<String, String> names) {
        if (names.isEmpty()) return;
        for (Step s : steps) {
            Spec.StepSpec spec = s.spec();
            for (Map.Entry<String, Value> en : s.params.entrySet()) {
                Value v = sub(en.getValue(), names);
                Spec.Param par = spec == null ? null : spec.param(en.getKey());
                if (par != null && par.type() == Spec.Type.ITEMS) v = ProgramJson.items(v);
                en.setValue(v);
            }
            for (List<Step> b : s.blocks.values()) substitute(b, names);
        }
    }

    private static Value sub(Value v, Map<String, String> names) {
        if (v instanceof Arg a && names.containsKey(a.name)) return laid(new Const(names.get(a.name)), v);
        if (v instanceof ItemValue iv) {
            Value count = iv.count == null ? null : sub(iv.count, names);
            if (iv.arg != null && names.containsKey(iv.arg)) return laid(new ItemValue(names.get(iv.arg), count), v);
            if (count != iv.count) return laid(new ItemValue(iv.item, count, iv.arg), v);
            return v;
        }
        if (v instanceof Op o) o.args.replaceAll(x -> sub(x, names));
        if (v instanceof Sensor sn) {
            sn.args.replaceAll(x -> sub(x, names));
            Spec.Fn fn = Spec.SENSORS.get(sn.name);
            if (fn != null) for (int i = 0; i < sn.args.size(); i++) if (fn.arg(i) == Spec.Type.ITEM) sn.args.set(i, ProgramJson.items(sn.args.get(i)));
        }
        return v;
    }

    private static Value laid(Value to, Value from) {
        to.at = from.at;
        to.sides = from.sides;
        return to;
    }

    /** How deep the blocks go (the routine's own steps: 1). */
    static int depth(List<Step> steps, int d) {
        int max = d;
        for (Step s : steps) for (List<Step> b : s.blocks.values()) max = Math.max(max, depth(b, d + 1));
        return max;
    }

    /** A routine as read, or null. */
    @Nullable
    static Program read(String json) {
        try {
            return ProgramJson.read(json).program();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    static Program copy(Program p) {
        return read(ProgramJson.write(p));
    }

    /** A routine's name as names match (case and spaces aside). */
    public static String key(String name) {
        return name == null ? "" : name.toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** 8 hex digits of a text's SHA-1 (the outcome log's hashes). */
    public static String hash8(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) sb.append(String.format("%02x", d[i]));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }

    /** The routines a routine calls, by name as written (each once). */
    public static List<String> called(Program p) {
        Set<String> out = new LinkedHashSet<>();
        for (Step s : p.allSteps()) if (s.kind.equals("call") && !s.called().isEmpty()) out.add(s.called());
        return new ArrayList<>(out);
    }

    /**
     * The round a routine makes back to itself through its calls ("A", "B", "A"), or null when it makes none. Routines
     * that aren't there are left for the other checks.
     */
    @Nullable
    public static List<String> round(Program p, Routines rs) {
        List<String> path = new ArrayList<>();
        path.add(p.name);
        return round(called(p), rs, path, new HashSet<>(), 0);
    }

    @Nullable
    private static List<String> round(List<String> calls, Routines rs, List<String> path, Set<String> seen, int level) {
        if (level > 64) return null;
        for (String c : calls) {
            Found f = rs.find(c);
            String name = f == null ? c : f.name();
            for (int i = 0; i < path.size(); i++) {
                if (key(path.get(i)).equals(key(name))) {
                    List<String> out = new ArrayList<>(path.subList(i, path.size()));
                    out.add(name);
                    return out;
                }
            }
            if (f == null || !seen.add(key(name))) continue;
            Program callee = read(f.json());
            if (callee == null) continue;
            path.add(name);
            List<String> r = round(called(callee), rs, path, seen, level + 1);
            path.removeLast();
            if (r != null) return r;
        }
        return null;
    }

    /** The first routine, among those a routine calls and those they call in turn, with a Stop in it; or null. */
    @Nullable
    public static String stopIn(Program p, Routines rs) {
        return stopIn(called(p), rs, new HashSet<>(), 0);
    }

    @Nullable
    private static String stopIn(List<String> calls, Routines rs, Set<String> seen, int level) {
        if (level > 64) return null;
        for (String c : calls) {
            Found f = rs.find(c);
            if (f == null || !seen.add(key(f.name()))) continue;
            Program callee = read(f.json());
            if (callee == null) continue;
            for (Step s : callee.allSteps()) if (s.kind.equals("stop")) return f.name();
            String deeper = stopIn(called(callee), rs, seen, level + 1);
            if (deeper != null) return deeper;
        }
        return null;
    }

    /**
     * The routines among {@code all} (name to JSON) that call this one (by its name, or an old one a rename followed); for
     * the warning on changing or deleting it.
     */
    public static List<String> callers(String name, Map<String, String> all, Routines rs) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> en : all.entrySet()) {
            if (key(en.getKey()).equals(key(name))) continue;
            Program p = read(en.getValue());
            if (p == null) continue;
            for (String c : called(p)) {
                Found f = rs.find(c);
                if (key(c).equals(key(name)) || f != null && key(f.name()).equals(key(name))) {
                    out.add(en.getKey());
                    break;
                }
            }
        }
        return out;
    }

    /** The call steps of a routine that call this one; with their routine's takes, whether each still fits. */
    public static boolean fits(Step call, Program callee) {
        Set<String> takes = new LinkedHashSet<>();
        for (Program.Take t : callee.takes) takes.add(t.name());
        return call.with().keySet().equals(takes);
    }

}
