package local.maidbrain.routine;

import local.maidbrain.routine.Program.Const;
import local.maidbrain.routine.Program.ItemValue;
import local.maidbrain.routine.Program.Op;
import local.maidbrain.routine.Program.Sensor;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;
import local.maidbrain.routine.Problem.Path;
import local.maidbrain.routine.Spec.Type;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The sanity checks (0.17.0, decided 2026-11-22): errors for what can't run (it isn't saved), warnings for likely
 * mistakes (it saves; they're shown, to her AI too). Each problem says where it is as a path in the tree.
 */
public final class Checker {
    private Checker() {}

    /** What the checks need to know about her world. The server answers from the game; the editor from what the server sent. */
    public interface Lookup {
        /** The household place this name means, as errands find it (its own name), or null. */
        @Nullable
        String place(String name);

        List<String> places();

        /** Whether an item of this name or id exists. */
        boolean item(String name);

        /** The task this name means (its shown name), or null. */
        @Nullable
        String task(String name);

        List<String> tasks();

        /** Why she can't do this task right now (TLM's own check), or null when she can. */
        @Nullable
        String taskProblem(String task);

        /** Whether she knows of containers at this place. */
        boolean containersKnown(String place);

        /** Whether the item was in the containers there at her last look. */
        boolean seenAt(String item, String place);

        /** Her grid's size (cells a side), 0 when not known. */
        int grid();

        /** 0.26.2: how many items an item class ({@code #c:seeds}) holds now, or -1 when there's no such item tag. */
        default int itemClass(String name) {
            return -1;
        }

        /** 0.26.2: every item class there is ({@code #c:seeds}), for the nearest when one isn't there. */
        default List<String> itemClasses() {
            return List.of();
        }

        /** 0.26.3: what the household's routine of this name takes (renames followed), or null when there's none. */
        @Nullable
        default List<Program.Take> routineTakes(String name) {
            Calls.Found f = routine(name);
            if (f == null) return null;
            Program p = Calls.read(f.json());
            return p == null ? List.of() : p.takes;
        }

        /** 0.26.3: the routine a name means now, with its JSON (the server's lookup; the editor's knows only takes). */
        @Nullable
        default Calls.Found routine(String name) {
            return null;
        }

        /** 0.26.3: the household's routines' names, for the nearest when one isn't there. */
        default List<String> routineNames() {
            return List.of();
        }
    }

    /** 0.26.2: an item class: {@code #} and an item tag's id, where an item's name goes. */
    public static boolean isClass(@Nullable String name) {
        return name != null && name.trim().startsWith("#");
    }

    /** A place name as places match it (as Places.key): case, spaces and a leading "the", "our", "my", "your" don't count. */
    static String key(String name) {
        String k = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT).replaceAll("[\\s_]+", " ").trim();
        k = k.replaceAll("^(the|our|my|your) ", "");
        return k.replaceAll("[\"'`]", "").trim();
    }

    public static List<Problem> check(Program p, @Nullable Lookup lookup) {
        return check(p, lookup, 0);
    }

    /** 0.26.3: {@code level}: how deep in calls this check is (a called routine's own problems are checked once). */
    static List<Problem> check(Program p, @Nullable Lookup lookup, int level) {
        List<Problem> out = new ArrayList<>();
        new Run(lookup, out, new java.util.HashSet<>(), new boolean[1], new java.util.LinkedHashMap<>(), new int[]{level}).program(p);
        return out;
    }

    /** soft[0]: names that aren't there are warnings, not errors (0.26.0: in notes, which never run). 0.26.3: args, what it takes by name. */
    private record Run(@Nullable Lookup lookup, List<Problem> out, java.util.Set<String> marked, boolean[] soft, Map<String, Type> args, int[] level) {

        void error(Path path, String msg, @Nullable Object node) {
            out.add(Problem.error(path.toString(), msg, node));
        }

        void warn(Path path, String msg, @Nullable Object node) {
            out.add(Problem.warning(path.toString(), msg, node));
        }

        // 0.21.5: marked: the names its Mark place steps give, so later steps may use them.
        void program(Program p) {
            for (Program.Take t : p.takes) args.put(t.name(), t.type()); // 0.26.3
            for (Step s : p.allSteps()) {
                if (s.kind.equals("mark_place") && s.params.get("name") instanceof Const c && c.value instanceof String n && !n.isBlank()) marked.add(key(n));
            }
            takes(p);
            if (p.name == null || p.name.isBlank()) error(Path.ROOT.key("routine"), "a routine needs a name", p);
            else if (p.name.length() > Spec.MAX_NAME) error(Path.ROOT.key("routine"), "the name is longer than " + Spec.MAX_NAME + " characters", p);
            if (p.steps.isEmpty()) error(Path.ROOT.key("steps"), "a routine needs at least one step", p);
            block(p.steps, Path.ROOT.key("steps"), 1);
            if (!p.steps.isEmpty()) { // 0.26.0: no step has ended before the first
                Step first = p.steps.getFirst();
                for (Map.Entry<String, Value> en : first.params.entrySet()) {
                    if (readsLastStep(en.getValue())) warn(Path.ROOT.key("steps").index(0).key(en.getKey()), "no step has ended yet: it reads the step before, and there is none", first);
                }
            }
            notes(p);
            int pieces = p.pieces();
            if (pieces > Spec.MAX_PIECES) error(Path.ROOT, "it has " + pieces + " pieces; a routine may have " + Spec.MAX_PIECES, p);
            layout(p);
            calls(p);
        }

        /** 0.26.3: what a routine takes: each read somewhere, and a Stop in one that can only be called. */
        void takes(Program p) {
            if (p.takes.isEmpty()) return;
            java.util.Set<String> used = new java.util.HashSet<>();
            for (Step s : p.allSteps()) {
                for (Value v : s.params.values()) {
                    List<Value> all = new ArrayList<>();
                    Program.values(v, all);
                    for (Value x : all) {
                        if (x instanceof Program.Arg a) used.add(a.name);
                        if (x instanceof ItemValue iv && iv.arg != null) used.add(iv.arg);
                    }
                }
            }
            for (int i = 0; i < p.takes.size(); i++) {
                if (!used.contains(p.takes.get(i).name())) warn(Path.ROOT.key("takes").index(i), "never used: no {\"arg\": \"" + p.takes.get(i).name() + "\"} reads it", p);
            }
            List<Step> all = p.allSteps();
            for (Step s : all) {
                if (s.kind.equals("stop")) warn(Path.ROOT.key("steps"), "a Stop here ends the caller's run (this routine takes values, so it is always called); a Return ends only this routine", s);
            }
        }

        /**
         * 0.26.3: the calls as a whole, where the lookup has the household's routines: no routine reaches itself, and with
         * every call filled in the routine stays within the limits.
         */
        void calls(Program p) {
            if (lookup == null || !Calls.hasCalls(p)) return;
            Calls.Routines rs = lookup::routine; // the editor's lookup knows no routine's steps: there, only the server's check finds these
            List<String> round = Calls.round(p, rs);
            if (round != null) {
                error(Path.ROOT.key("steps"), "it can't call itself: " + String.join(" calls ", round), p);
                return;
            }
            if (!p.takes.isEmpty()) return; // filled in only when it's called
            Calls.Filled f = Calls.fill(p, rs);
            if (!f.ok() && "limit".equals(f.key())) error(Path.ROOT, f.why(), p);
        }

        void block(List<Step> steps, Path path, int depth) {
            boolean stopped = false;
            for (int i = 0; i < steps.size(); i++) {
                Step s = steps.get(i);
                Path at = path.index(i);
                if (stopped) {
                    warn(at, "never reached: it comes after a " + steps.get(i - 1).kind, s);
                    stopped = false; // once per block
                }
                step(s, at, depth);
                if ((s.kind.equals("stop") || s.kind.equals("return")) && i < steps.size() - 1) stopped = true; // 0.26.3: Return too
            }
        }

        void step(Step s, Path path, int depth) {
            Spec.StepSpec spec = s.spec();
            if (spec == null) return;
            if (depth > Spec.MAX_DEPTH) {
                error(path, "nested deeper than " + Spec.MAX_DEPTH + " blocks", s);
                return;
            }
            for (Spec.Param p : spec.params()) {
                Value v = s.params.get(p.key());
                if (v == null) {
                    if (p.required()) error(path.key(p.key()), s.kind + " needs its " + p.key() + " (" + p.type().says + ")", s);
                    continue;
                }
                value(v, p.type(), path.key(p.key()), 0);
            }
            if (spec.blocks().contains("then") && !s.blocks.containsKey("then")) error(path.key("then"), "if needs then: the steps when it holds", s);
            if (s.kind.equals("call")) { // 0.26.3: its steps are the called routine's, filled in as a run begins
                if (s.blocks.containsKey("steps") && s.calledHash == null) error(path.key("steps"), "a call's steps are the routine's own, filled in as it runs: leave them out", s);
                call(s, path);
                world(s, path);
                return;
            }
            if (spec.blocks().contains("steps") && !s.blocks.containsKey("steps")) error(path.key("steps"), s.kind + " needs its steps", s);
            for (Map.Entry<String, List<Step>> b : s.blocks.entrySet()) {
                if (b.getValue().isEmpty()) warn(path.key(b.getKey()), b.getKey() + " is empty", s);
                block(b.getValue(), path.key(b.getKey()), depth + 1);
            }
            switch (s.kind) {
                case "mark_place" -> { // 0.21.5
                    Value days = s.params.get("days");
                    if (days != null && !(days instanceof Const)) error(path.key("days"), "days is a fixed number (the grid has no side left for a value)", s);
                    whole(s, "days", path);
                    if (days instanceof Const c && c.value instanceof Double d && (d < 0 || d > 30)) error(path.key("days"), "days goes from 1 to 30 (none: for this run)", s);
                    if (s.params.get("name") instanceof Const c && c.value instanceof String n && n.isBlank()) error(path.key("name"), "the place needs a name", s);
                    Value keep = s.params.get("keep"); // 0.21.6
                    if (keep != null && !(keep instanceof Const kc && kc.value instanceof String k && Spec.KEEPS.contains(k)))
                        error(path.key("keep"), "keep is run, days or until_gone", s);
                    if (keep instanceof Const kc && "days".equals(kc.value) && !(days instanceof Const dc && dc.value instanceof Double dd && dd >= 1))
                        error(path.key("days"), "keep days needs days (1 to 30)", s);
                    if (keep instanceof Const kc && "until_gone".equals(kc.value) && !s.params.containsKey("where"))
                        error(path.key("where"), "until_gone needs where: something she remembers seeing (\"the infested patch\")", s);
                }
                case "repeat" -> {
                    whole(s, "times", path);
                    loopHasAction(s, path);
                }
                case "while" -> {
                    Value max = s.params.get("max");
                    if (max != null && !(max instanceof Const)) error(path.key("max"), "max is a fixed number (the grid has no side left for a value)", s);
                    whole(s, "max", path);
                    if (max instanceof Const c && c.value instanceof Double d && d > 64) warn(path.key("max"), "loops stop at 64 rounds", s);
                    constantCondition(s, path);
                    loopHasAction(s, path);
                }
                case "wait_until" -> {
                    positive(s, "hours", path);
                    constantCondition(s, path);
                }
                case "stay" -> positive(s, "hours", path);
                case "work_as" -> {
                    positive(s, "hours", path);
                    Value u = s.params.get("until"); // 0.26.0
                    if (u != null && !hasSensor(u)) warn(path.key("until"), "its condition never changes (it's always true or always false)", s);
                    if (u != null && readsLastStep(u)) warn(path.key("until"), "reads the step before, not this one", s);
                }
                case "try" -> { // 0.26.0
                    List<Step> body = s.blocks.get("steps");
                    if (body != null && !body.isEmpty() && !hasAction(body)) warn(path.key("steps"), "nothing in it can fail: it has no action", s);
                }
                case "take", "hand_over" -> {
                    if (s.params.get("items") instanceof ItemValue iv && iv.isSpecial()) {
                        error(path.key("items"), "\"" + iv.item + "\" works with store only; say which item", iv);
                    }
                }
                case "report", "note" -> {
                    if (s.params.get("text") instanceof Const c && c.value instanceof String t && t.length() > Spec.MAX_TEXT) {
                        error(path.key("text"), "longer than " + Spec.MAX_TEXT + " characters", s);
                    }
                }
                default -> {}
            }
            world(s, path);
        }

        /** 0.26.3: a Call: the routine is there, it is given exactly what it takes, each of its type; and what it calls in turn. */
        void call(Step s, Path path) {
            String name = s.called();
            Map<String, Value> with = s.with();
            if (name.isEmpty()) {
                error(path.key("routine"), "a call names the routine it runs", s);
                return;
            }
            if (lookup == null) {
                for (Map.Entry<String, Value> en : with.entrySet()) value(en.getValue(), Type.ANY, path.key("with").key(en.getKey()), 0);
                return;
            }
            List<Program.Take> takes = lookup.routineTakes(name);
            if (takes == null) {
                error(path.key("routine"), "no routine is called \"" + name + "\"" + listOrClose(name, lookup.routineNames()), s);
                return;
            }
            Map<String, Type> want = new java.util.LinkedHashMap<>();
            for (Program.Take t : takes) want.put(t.name(), t.type());
            for (String t : want.keySet()) {
                if (!with.containsKey(t)) error(path.key("with"), "the call doesn't give " + t + " (" + want.get(t).says + "), which " + name + " takes", s);
            }
            for (Map.Entry<String, Value> en : with.entrySet()) {
                Path wp = path.key("with").key(en.getKey());
                Type t = want.get(en.getKey());
                if (t == null) {
                    error(wp, name + " takes no " + en.getKey() + (want.isEmpty() ? " (it takes nothing)" : " (it takes " + String.join(", ", want.keySet()) + ")"), en.getValue());
                    continue;
                }
                Value v = en.getValue();
                if (Spec.nameType(t)) { // a name, or this routine's own value of that type passed on
                    boolean named = v instanceof Const c && c.value instanceof String str && !str.isBlank();
                    boolean passed = v instanceof Program.Arg a && args.get(a.name) == t || v instanceof ItemValue iv && iv.arg != null && args.get(iv.arg) == Type.ITEM && iv.count == null;
                    boolean isItem = t == Type.ITEM && v instanceof ItemValue iv2 && iv2.arg == null && !iv2.isSpecial() && iv2.count == null;
                    if (!named && !passed && !isItem) {
                        error(wp, "give " + t.says + " as its name" + (args.isEmpty() ? "" : ", or as this routine's own value of that type"), v);
                        continue;
                    }
                    if (named || isItem) {
                        String n = v instanceof Const c ? (String) c.value : ((ItemValue) v).item;
                        if (t == Type.ITEM && (n.trim().equalsIgnoreCase("all") || n.trim().equalsIgnoreCase("taken"))) { // the spec: not all or taken
                            error(wp, "not \"" + n.trim().toLowerCase(java.util.Locale.ROOT) + "\": give one item's name, or a class (#c:seeds)", v);
                            continue;
                        }
                        if (t == Type.PLACE) placeName(n, wp, v);
                        else if (t == Type.ITEM) itemName(n, wp, v);
                        else if (lookup.task(n) == null) error(wp, "\"" + n + "\" isn't one of her tasks" + listOrClose(n, lookup.tasks()), v);
                    } else if (v instanceof Program.Arg a) value(a, t, wp, 0);
                } else value(v, t, wp, 0);
            }
            Calls.Found f = lookup.routine(name);
            if (f == null || level[0] > 8) return; // the editor's lookup knows only what each routine takes: the server checks the rest
            Program callee = Calls.read(f.json());
            if (callee == null) {
                error(path.key("routine"), name + " can't be read", s);
                return;
            }
            callee.name = f.name(); // the name it has in the household (its JSON may not say)
            if (Calls.round(callee, lookup::routine) == null) {
                List<Problem> own = check(callee, lookup, level[0] + 1);
                for (Problem q : own) {
                    if (!q.error()) continue;
                    error(path.key("routine"), name + " has problems of its own: " + q.message() + (q.path().isEmpty() ? "" : " (at " + q.path() + ")"), s);
                    break;
                }
            }
            String stop = callee.allSteps().stream().anyMatch(x -> x.kind.equals("stop")) ? f.name() : Calls.stopIn(callee, lookup::routine);
            if (stop != null) warn(path, "a Stop in " + stop + " ends this run too; a Return there would end only " + stop, s);
        }

        /** 0.26.0: the notes (Planner's spec, sections 3 and 6): their limits, and applies_when checked like a when, softly. */
        void notes(Program p) {
            Program.Notes n = p.notes;
            if (n == null) return;
            Path np = Path.ROOT.key("notes");
            if (n.achieves != null && n.achieves.length() > Spec.MAX_ACHIEVES) error(np.key("achieves"), "longer than " + Spec.MAX_ACHIEVES + " characters", p);
            if (n.assumes.size() > Spec.MAX_ASSUMES) error(np.key("assumes"), "at most " + Spec.MAX_ASSUMES + " of them", p);
            for (int i = 0; i < n.assumes.size(); i++) {
                if (n.assumes.get(i).length() > Spec.MAX_ASSUME) error(np.key("assumes").index(i), "longer than " + Spec.MAX_ASSUME + " characters", p);
            }
            if (n.fromGoal != null && n.fromGoal.length() > Spec.MAX_FROM) error(np.key("from").key("goal"), "longer than " + Spec.MAX_FROM + " characters", p);
            if (n.fromModel != null && n.fromModel.length() > Spec.MAX_FROM) error(np.key("from").key("model"), "longer than " + Spec.MAX_FROM + " characters", p);
            if (n.appliesWhen != null) {
                Path wp = np.key("applies_when");
                soft[0] = true; // a place renamed later mustn't block a save: notes never run
                try {
                    value(n.appliesWhen, Type.BOOL, wp, 0);
                } finally {
                    soft[0] = false;
                }
                if (!hasSensor(n.appliesWhen)) warn(wp, "its condition never changes (it's always true or always false)", p);
                if (readsLastStep(n.appliesWhen)) warn(wp, "reads the step before: in notes there is none", p);
            }
        }

        /** 0.26.0: whether a value reads last_step_worked or last_step_why. */
        static boolean readsLastStep(Value v) {
            List<Value> all = new ArrayList<>();
            Program.values(v, all);
            for (Value x : all) if (x instanceof Sensor s && (s.name.equals("last_step_worked") || s.name.equals("last_step_why"))) return true;
            return false;
        }

        void whole(Step s, String key, Path path) {
            if (s.params.get(key) instanceof Const c && c.value instanceof Double d && (d < 1 || d != Math.floor(d))) {
                error(path.key(key), key + " is a whole number from 1", s);
            }
        }

        void positive(Step s, String key, Path path) {
            if (s.params.get(key) instanceof Const c && c.value instanceof Double d && d <= 0) error(path.key(key), key + " must be more than 0", s);
        }

        void constantCondition(Step s, Path path) {
            Value w = s.params.get("when");
            if (w != null && !hasSensor(w)) warn(path.key("when"), "its condition never changes (it's always true or always false)", s);
        }

        void loopHasAction(Step s, Path path) {
            List<Step> body = s.blocks.get("steps");
            if (body != null && !body.isEmpty() && !hasAction(body)) warn(path.key("steps"), "the loop has no action in it", s);
        }

        static boolean hasSensor(Value v) {
            List<Value> all = new ArrayList<>();
            Program.values(v, all);
            for (Value x : all) if (x instanceof Sensor) return true;
            return false;
        }

        static boolean hasAction(List<Step> steps) {
            for (Step s : steps) {
                Spec.StepSpec sp = s.spec();
                if (sp != null && sp.action()) return true;
                for (List<Step> b : s.blocks.values()) if (hasAction(b)) return true;
            }
            return false;
        }

        /** Checks a value against what its part takes; returns what it gives (null when unknown). */
        @Nullable
        Type value(Value v, Type want, Path path, int depth) {
            if (depth > Spec.MAX_DEPTH) {
                error(path, "nested deeper than " + Spec.MAX_DEPTH, v);
                return null;
            }
            if (v instanceof ItemValue iv) return item(iv, want, path, depth);
            if (v instanceof Program.Arg a) { // 0.26.3: a value the routine takes, of its declared type
                Type t = args.get(a.name);
                if (t == null) {
                    error(path, "this routine takes no " + a.name + (args.isEmpty() ? " (it takes nothing: add it to its takes)" : listOrClose(a.name, new ArrayList<>(args.keySet()))), v);
                    return null;
                }
                boolean ok = switch (want) {
                    case ANY -> true;
                    case TEXT -> t == Type.TEXT || Spec.nameType(t);
                    case ITEMS -> t == Type.ITEM;
                    default -> t == want;
                };
                if (!ok) error(path, "needs " + want.says + ", not " + a.name + " (" + t.says + ")", v);
                return want == Type.ITEMS && t == Type.ITEM ? Type.ITEMS : t;
            }
            if (v instanceof Const c) {
                Type got = switch (c.value) {
                    case Double d -> Type.NUMBER;
                    case Boolean b -> Type.BOOL;
                    default -> Type.TEXT;
                };
                boolean text = got == Type.TEXT;
                boolean ok = switch (want) {
                    case ANY -> true;
                    case TEXT, PLACE, ITEM, TASK -> text;
                    default -> got == want;
                };
                if (!ok) error(path, "needs " + want.says + ", not " + says(got, c), v);
                if (ok && text && (want == Type.PLACE || want == Type.ITEM || want == Type.TASK) && ((String) c.value).isBlank()) {
                    error(path, "needs " + want.says + "'s name", v);
                }
                return ok && text && want != Type.ANY ? want : got;
            }
            Spec.Fn fn = v instanceof Op o ? Spec.OPS.get(o.op) : Spec.SENSORS.get(((Sensor) v).name);
            List<Value> args = v instanceof Op o ? o.args : ((Sensor) v).args;
            String name = v instanceof Op o ? o.op : ((Sensor) v).name;
            if (fn == null) return null;
            if (want == Type.PLACE || want == Type.ITEM || want == Type.TASK || want == Type.ITEMS) {
                error(path, "needs " + want.says + " named here, not " + name);
                return null;
            }
            if (want != Type.ANY && fn.gives() != want) error(path, "needs " + want.says + ", but " + name + " gives " + fn.gives().says, v);
            if (args.size() < fn.min() || args.size() > fn.max()) {
                String n = fn.min() == fn.max() ? String.valueOf(fn.min()) : fn.min() + " to " + fn.max();
                error(path, name + " takes " + (fn.max() == 0 ? "nothing" : n + " value" + (fn.max() == 1 ? "" : "s")) + ", not " + args.size(), v);
            }
            Path ap = path.key(name);
            List<Type> got = new ArrayList<>();
            for (int i = 0; i < args.size(); i++) {
                Type want2 = fn.arg(i);
                Path p = fn.max() == 1 ? ap : ap.index(i);
                got.add(value(args.get(i), want2, p, depth + 1));
                if (v instanceof Sensor sn && !sn.name.equals("place_exists")) sensorArg(args.get(i), want2, p); // 0.21.6: its place needn't exist yet
                if (v instanceof Sensor sn && sn.name.equals("room_at") && want2 == Type.ITEM && classIn(args.get(i))) { // 0.26.2
                    error(p, "room_at counts room for one item, not a class (its kinds stack differently, so room for a class has no one answer)", args.get(i));
                }
            }
            if ((name.equals("=") || name.equals("!=")) && got.size() == 2 && got.get(0) != null && got.get(1) != null && got.get(0) != got.get(1)) {
                error(path, name + " compares " + got.get(0).says + " with " + got.get(1).says, v);
            }
            if ((name.equals("=") || name.equals("!=")) && args.size() == 2) { // 0.26.0: a reason that's no key is never true
                for (int i = 0; i < 2; i++) {
                    if (args.get(i) instanceof Sensor sn && sn.name.equals("last_step_why") && args.get(1 - i) instanceof Const c && c.value instanceof String t
                            && !t.isEmpty() && !Spec.WHY_KEYS.containsKey(t.trim())) {
                        List<String> close = Names.close(t, Spec.WHY_KEYS.keySet(), 1);
                        warn(ap.index(1 - i), "never " + (name.equals("=") ? "true" : "false") + ": \"" + t + "\" is no reason a step fails with"
                                + (close.isEmpty() ? "" : " (did you mean " + close.getFirst() + "?)"), v);
                    }
                }
            }
            if (name.equals("/") && args.size() == 2 && args.get(1) instanceof Const c && c.value instanceof Double d && d == 0) {
                error(ap.index(1), "dividing by 0", v);
            }
            return fn.gives();
        }

        void error(Path path, String msg) {
            error(path, msg, null);
        }

        /**
         * 0.17.8: an item piece: a step's items (one kind, with a count from a number piece or all of it; "all" or
         * "taken" without a count), or the item a sensor counts (the item alone).
         */
        @Nullable
        Type item(ItemValue iv, Type want, Path path, int depth) {
            if (want != Type.ITEMS && want != Type.ITEM) {
                error(path, "needs " + want.says + ", not an item", iv);
                return null;
            }
            if (iv.arg != null) { // 0.26.3: the item the routine takes
                Type t = args.get(iv.arg);
                if (t == null) error(path, "this routine takes no " + iv.arg + (args.isEmpty() ? " (it takes nothing: add it to its takes)" : ""), iv);
                else if (t != Type.ITEM) error(path, "needs an item, not " + iv.arg + " (" + t.says + ")", iv);
            } else if (iv.item.isBlank()) error(path, "needs an item's name", iv);
            if (want == Type.ITEM) {
                if (iv.isSpecial()) error(path, "needs an item's name, not \"" + iv.item + "\"", iv);
                if (iv.count != null) error(path.key("count"), "a count does nothing here: it counts all she has of it (take the count piece off)", iv.count);
                return Type.ITEM;
            }
            if (iv.count == null) return Type.ITEMS;
            Path cp = path.key("count");
            if (iv.isSpecial()) {
                error(cp, "\"" + iv.item + "\" takes no count", iv.count);
                return Type.ITEMS;
            }
            value(iv.count, Type.NUMBER, cp, depth + 1);
            if (iv.count instanceof Const c && c.value instanceof Double d && (d < 1 || d != Math.floor(d) || d > 100_000)) {
                error(cp, "a count is a whole number from 1 to 100,000 (without a count piece it's all of it)", iv.count);
            }
            return Type.ITEMS;
        }

        static String says(Type got, Const c) {
            return switch (got) {
                case TEXT -> "text (\"" + c.value + "\")";
                case NUMBER -> "a number (" + Render.number((Double) c.value) + ")";
                case BOOL -> String.valueOf(c.value);
                default -> got.says;
            };
        }

        /** 0.26.2: whether an item value is a class written here. */
        static boolean classIn(Value v) {
            return v instanceof ItemValue iv && isClass(iv.item) || v instanceof Const c && c.value instanceof String t && isClass(t);
        }

        void sensorArg(Value v, Type want, Path path) {
            if (lookup == null) return;
            if (v instanceof ItemValue iv) {
                if (want == Type.ITEM && !iv.isSpecial() && !iv.item.isBlank()) itemName(iv.item, path, iv);
                return;
            }
            if (!(v instanceof Const c) || !(c.value instanceof String name) || name.isBlank()) return;
            if (want == Type.PLACE) placeName(name, path, v);
            if (want == Type.ITEM) itemName(name, path, v);
        }

        void world(Step s, Path path) {
            if (lookup == null) return;
            String place = null;
            if (s.params.get("place") instanceof Const c && c.value instanceof String name && !name.isBlank()) {
                place = placeName(name, path.key("place"), c);
            }
            if (s.params.get("items") instanceof ItemValue iv && !iv.isSpecial() && !iv.item.isBlank()) itemName(iv.item, path.key("items"), iv);
            if (s.params.get("task") instanceof Const c && c.value instanceof String name && !name.isBlank()) {
                String task = lookup.task(name);
                if (task == null) {
                    error(path.key("task"), "\"" + name + "\" isn't one of her tasks" + listOrClose(name, lookup.tasks()), c);
                } else {
                    String why = lookup.taskProblem(task);
                    if (why != null) warn(path.key("task"), "she can't do " + task + " right now: " + why, c);
                }
            }
            if (place != null && (s.kind.equals("take") || s.kind.equals("store") || s.kind.equals("look_in"))) {
                if (!lookup.containersKnown(place)) {
                    warn(path.key("place"), "she knows of no containers at " + place + " (she looks when she gets there)", s);
                } else if (s.kind.equals("take") && s.params.get("items") instanceof ItemValue iv && !iv.isSpecial() && !iv.item.isBlank()) {
                    if (!lookup.seenAt(iv.item, place)) warn(path.key("items"), iv.item + " wasn't at " + place + " when she last looked", iv);
                }
            }
        }

        @Nullable
        String placeName(String name, Path path, Object node) {
            if (marked.contains(key(name))) return name; // 0.21.5: marked by this routine before it's used
            String place = lookup.place(name);
            if (place == null && soft[0]) warn(path, "\"" + name + "\" isn't one of your household's places" + listOrClose(name, lookup.places()), node);
            else if (place == null) error(path, "\"" + name + "\" isn't one of your household's places" + listOrClose(name, lookup.places()), node);
            return place;
        }

        void itemName(String name, Path path, Object node) {
            if (isClass(name)) { // 0.26.2: an item class
                int n = lookup.itemClass(name.trim());
                if (n < 0) {
                    String msg = "no such item tag: \"" + name.trim() + "\"" + close(name.trim(), lookup.itemClasses());
                    if (soft[0]) warn(path, msg, node);
                    else error(path, msg, node);
                } else if (n == 0) {
                    warn(path, "nothing is in " + name.trim() + " now", node);
                }
                return;
            }
            if (!lookup.item(name) && soft[0]) warn(path, "no item is called \"" + name + "\"", node);
            else if (!lookup.item(name)) error(path, "no item is called \"" + name + "\"", node);
        }

        /** " (close: a, b)" or "": a few names near this one (0.26.2: item tags are too many to list). */
        static String close(String name, List<String> known) {
            List<String> c = Names.close(name, known, 5);
            return c.isEmpty() ? "" : " (close: " + String.join(", ", c) + ")";
        }

        /** ": a, b, c" when there are few; else the close ones, or "". */
        static String listOrClose(String name, List<String> known) {
            if (known.isEmpty()) return " (there are none yet)";
            if (known.size() <= 8) return ": " + String.join(", ", known);
            List<String> close = Names.close(name, known, 5);
            return close.isEmpty() ? "" : " (close: " + String.join(", ", close) + ")";
        }

        void layout(Program p) {
            if (!p.laidOut()) return;
            int grid = lookup == null ? 0 : lookup.grid();
            Map<Long, Object> cells = new HashMap<>();
            List<Object[]> all = new ArrayList<>(); // {cell, node, path}
            if (p.startAt != null) all.add(new Object[]{p.startAt, p, "start"});
            for (Program.Connector c : p.connectors) all.add(new Object[]{c.at(), c, "connectors"});
            collect(p.steps, Path.ROOT.key("steps"), all);
            for (Object[] a : all) {
                int[] at = (int[]) a[0];
                Path path = a[2] instanceof Path pp ? pp : Path.ROOT.key((String) a[2]);
                long key = ((long) at[0] << 32) | at[1];
                Object before = cells.put(key, a[1]);
                if (before instanceof Program.Connector c1 && a[1] instanceof Program.Connector c2 && crosses(c1, c2)) {
                    cells.put(key, Boolean.TRUE); // 0.26.4: a crossing: two straight wires across each other, and no third
                } else if (before != null) error(path, "two pieces in one cell (" + at[0] + ", " + at[1] + ")", a[1]);
                if (grid > 0 && (at[0] >= grid || at[1] >= grid)) {
                    error(path, "outside her " + grid + " × " + grid + " grid (cell " + at[0] + ", " + at[1] + ")", a[1]);
                }
            }
        }

        /** 0.26.4: two connectors that make a crossing: each straight across, one up and down, the other left and right. */
        static boolean crosses(Program.Connector a, Program.Connector b) {
            int af = Spec.SIDES.indexOf(a.from()), at = Spec.SIDES.indexOf(a.to()), bf = Spec.SIDES.indexOf(b.from()), bt = Spec.SIDES.indexOf(b.to());
            return af >= 0 && bf >= 0 && Math.abs(af - at) == 2 && Math.abs(bf - bt) == 2 && af % 2 != bf % 2;
        }

        static void collect(List<Step> steps, Path path, List<Object[]> out) {
            for (int i = 0; i < steps.size(); i++) {
                Step s = steps.get(i);
                Path at = path.index(i);
                if (s.at != null) out.add(new Object[]{s.at, s, at});
                if (s.elseAt != null) out.add(new Object[]{s.elseAt, s, at.key("else")});
                if (s.untilAt != null) out.add(new Object[]{s.untilAt, s, at.key("until")}); // 0.26.0
                for (Map.Entry<String, Value> en : s.params.entrySet()) {
                    List<Value> vs = new ArrayList<>();
                    Program.values(en.getValue(), vs);
                    for (Value v : vs) if (v.at != null) out.add(new Object[]{v.at, v, at.key(en.getKey())});
                }
                for (Map.Entry<String, List<Step>> b : s.blocks.entrySet()) collect(b.getValue(), at.key(b.getKey()), out);
            }
        }
    }
}
