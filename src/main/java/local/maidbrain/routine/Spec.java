package local.maidbrain.routine;

import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a routine may say (0.17.0): the steps, their parts, the operators and the sensors, and the type each part takes.
 * Pure Java (no Minecraft classes), shared by the server and the editor.
 */
public final class Spec {
    private Spec() {}

    /** What a part holds. Strings are places, items, tasks or text by the part they fill. */
    public enum Type {
        NUMBER("a number"), BOOL("true or false"), TEXT("text"), PLACE("a place"), ITEM("an item"),
        ITEMS("items"), TASK("a task"), ANY("a value");

        public final String says;

        Type(String says) {
            this.says = says;
        }
    }

    /** A step's part: its key, what it takes, whether it must be there. */
    public record Param(String key, Type type, boolean required) {}

    /** A kind of step: its parts (the first two get the sides above and below), its blocks, and whether it's an action. */
    public record StepSpec(String kind, List<Param> params, List<String> blocks, boolean action, String name) {
        @Nullable
        public Param param(String key) {
            for (Param p : params) if (p.key().equals(key)) return p;
            return null;
        }

        /** A body on the grid (If, Repeat, While, Try). 0.26.3: a Call's steps are filled in as it runs: not on the grid. */
        public boolean hasBody() {
            return !kind.equals("call") && (blocks.contains("steps") || blocks.contains("then"));
        }
    }

    public static final Map<String, StepSpec> STEPS = new LinkedHashMap<>();

    private static void step(String kind, String name, boolean action, List<String> blocks, Param... params) {
        STEPS.put(kind, new StepSpec(kind, List.of(params), blocks, action, name));
    }

    private static Param req(String key, Type t) {
        return new Param(key, t, true);
    }

    private static Param opt(String key, Type t) {
        return new Param(key, t, false);
    }

    static {
        step("go_to", "Go to", true, List.of(), req("place", Type.PLACE));
        step("come_to_master", "Come to you", true, List.of());
        step("stay", "Stay", true, List.of(), req("hours", Type.NUMBER));
        // 0.26.0: until (Planner's spec, section 5): the step ends when it holds, or when its hours (the cap) are up; it sits on
        // an Until piece of its own after the Work as (the user's choice A), as an Else follows an If
        step("work_as", "Work as", true, List.of(), req("task", Type.TASK), req("hours", Type.NUMBER), opt("until", Type.BOOL));
        step("take", "Take", true, List.of(), req("items", Type.ITEMS), req("place", Type.PLACE));
        step("store", "Store", true, List.of(), req("items", Type.ITEMS), req("place", Type.PLACE));
        step("look_in", "Look in", true, List.of(), req("place", Type.PLACE));
        step("look_around", "Look around", true, List.of());
        step("hand_over", "Hand over", true, List.of(), req("items", Type.ITEMS));
        step("report", "Report", false, List.of(), req("text", Type.TEXT), opt("value", Type.ANY));
        step("note", "Note", false, List.of(), req("text", Type.TEXT));
        step("mark_place", "Mark place", false, List.of(), req("name", Type.TEXT), opt("where", Type.TEXT), opt("days", Type.NUMBER), // 0.21.5 ("at" is a piece's cell)
                opt("keep", Type.TEXT)); // 0.21.6: run, days, until_gone
        step("forget_place", "Forget place", false, List.of(), req("place", Type.PLACE));
        step("if", "If", false, List.of("then", "else"), req("when", Type.BOOL));
        step("repeat", "Repeat", false, List.of("steps"), req("times", Type.NUMBER));
        step("while", "While", false, List.of("steps"), req("when", Type.BOOL), opt("max", Type.NUMBER));
        step("wait_until", "Wait until", false, List.of(), req("when", Type.BOOL), req("hours", Type.NUMBER));
        step("stop", "Stop", false, List.of());
        // 0.26.0 (Planner's spec, section 1): a failed action inside steps runs else, and the run goes on
        step("try", "Try", false, List.of("steps", "else"));
        // 0.26.3 (Planner's calls-and-classes spec, section 2): another routine's steps in place, with the values it takes
        // (params with.<name>); its steps block is filled in as a run begins. Return ends the routine it stands in.
        step("call", "Call", false, List.of("steps"), req("routine", Type.TEXT));
        step("return", "Return", false, List.of());
    }

    /** 0.26.3: a routine takes at most this many values (two sides on a Call piece). */
    public static final int MAX_TAKES = 2;

    /** 0.26.3: the types a routine's values may have, by the word written in its takes. */
    public static final Map<String, Type> TAKE_TYPES = new LinkedHashMap<>();

    static {
        TAKE_TYPES.put("number", Type.NUMBER);
        TAKE_TYPES.put("bool", Type.BOOL);
        TAKE_TYPES.put("text", Type.TEXT);
        TAKE_TYPES.put("place", Type.PLACE);
        TAKE_TYPES.put("item", Type.ITEM);
        TAKE_TYPES.put("task", Type.TASK);
    }

    /** 0.26.3: the word a takes type is written with. */
    public static String takeWord(Type t) {
        for (Map.Entry<String, Type> en : TAKE_TYPES.entrySet()) if (en.getValue() == t) return en.getKey();
        return "text";
    }

    /** 0.26.3: a name a routine takes: 1 to 16 of a-z, 0-9, _. */
    public static boolean takeName(String n) {
        return n != null && n.matches("[a-z0-9_]{1,16}");
    }

    /** 0.26.3: whether a takes type is a name, filled in as a run begins (place, item, task). */
    public static boolean nameType(Type t) {
        return t == Type.PLACE || t == Type.ITEM || t == Type.TASK;
    }

    /** An operator or a sensor: what its values must be ({@code args}, the last repeated up to {@code max}), and what it gives. */
    public record Fn(String name, List<Type> args, int min, int max, Type gives, String says) {
        public Type arg(int i) {
            return args.isEmpty() ? Type.ANY : args.get(Math.min(i, args.size() - 1));
        }
    }

    public static final Map<String, Fn> OPS = new LinkedHashMap<>();
    public static final Map<String, Fn> SENSORS = new LinkedHashMap<>();
    /** Other spellings models use (JsonLogic's), read as these. */
    public static final Map<String, String> OP_ALIASES = Map.of("==", "=", "===", "=", "!==", "!=", "!", "not", "×", "*", "÷", "/", "≥", ">=", "≤", "<=", "≠", "!=");

    private static void op(String name, Type arg, int min, int max, Type gives, String says) {
        OPS.put(name, new Fn(name, List.of(arg), min, max, gives, says));
    }

    private static void sensor(String name, Type gives, String says, Type... args) {
        SENSORS.put(name, new Fn(name, List.of(args), args.length, args.length, gives, says));
    }

    static {
        op("+", Type.NUMBER, 2, 3, Type.NUMBER, "plus");
        op("-", Type.NUMBER, 1, 2, Type.NUMBER, "minus");
        op("*", Type.NUMBER, 2, 3, Type.NUMBER, "times");
        op("/", Type.NUMBER, 2, 2, Type.NUMBER, "divided by");
        op("=", Type.ANY, 2, 2, Type.BOOL, "is");
        op("!=", Type.ANY, 2, 2, Type.BOOL, "is not");
        op("<", Type.NUMBER, 2, 2, Type.BOOL, "less than");
        op("<=", Type.NUMBER, 2, 2, Type.BOOL, "at most");
        op(">", Type.NUMBER, 2, 2, Type.BOOL, "more than");
        op(">=", Type.NUMBER, 2, 2, Type.BOOL, "at least");
        op("and", Type.BOOL, 2, 3, Type.BOOL, "and");
        op("or", Type.BOOL, 2, 3, Type.BOOL, "or");
        op("not", Type.BOOL, 1, 1, Type.BOOL, "not");

        sensor("in_bag", Type.NUMBER, "how many she carries", Type.ITEM);
        sensor("in_containers", Type.NUMBER, "how many are in the containers at a place, from her last look", Type.ITEM, Type.PLACE);
        sensor("hostiles_in_sight", Type.NUMBER, "how many hostile mobs she sees");
        sensor("health", Type.NUMBER, "her health, in points (half hearts)");
        sensor("food", Type.NUMBER, "how many pieces of food she carries");
        sensor("time", Type.NUMBER, "the hour of the day, 0 to 24");
        sensor("raining", Type.BOOL, "whether rain, snow or hail falls where she is (seen, or heard on the roof)");
        sensor("season", Type.TEXT, "the season's name");
        sensor("master_near", Type.BOOL, "whether you're within 16 blocks");
        sensor("place_exists", Type.BOOL, "whether your household has a place by that name now (yours, a maid's own, or on your map)", Type.PLACE); // 0.21.6
        sensor("favorability", Type.NUMBER, "her favorability level, 0 to 3");
        sensor("last_step_worked", Type.BOOL, "false when the step before failed");
        sensor("loop_count", Type.NUMBER, "which round of the loop she's in, from 1");
        // 0.26.0 (Planner's spec, sections 2 and 4): why the last action failed (the outcome log's key, "" when it worked),
        // and what she remembers of a place's containers and crops (each as her outcome log writes it)
        sensor("last_step_why", Type.TEXT, "why the step before failed (its reason's key, \"\" when it worked)");
        sensor("containers_known", Type.BOOL, "whether she remembers a container at a place", Type.PLACE);
        sensor("looked_in_ago", Type.NUMBER, "hours since she looked into the container there she looked into least lately (100,000: never)", Type.PLACE);
        sensor("room_at", Type.NUMBER, "how many of an item fit in the containers at a place, by her memory", Type.ITEM, Type.PLACE);
        sensor("ripe_at", Type.NUMBER, "ripe crops she remembers within Work as's reach of a place", Type.PLACE);
        sensor("crops_at", Type.NUMBER, "crops she remembers there, ripe or not", Type.PLACE);
        sensor("crops_seen_ago", Type.NUMBER, "hours since she last saw any of those crops (100,000: never)", Type.PLACE);
    }

    /**
     * 0.26.0: the reasons a step can fail, as last_step_why gives them: the outcome log's own keys (Planner's spec,
     * section 2), with what each means.
     */
    public static final Map<String, String> WHY_KEYS = new LinkedHashMap<>();

    static {
        String[][] k = {{"no_way", "she found no way there"}, {"too_long", "the way took longer than the errand allows"},
                {"other_dim", "the place is in another dimension"}, {"no_way_master", "no way to her master"},
                {"master_gone", "her master isn't around"}, {"master_other_dim", "her master is in another dimension"},
                {"master_not_near", "he wasn't beside her to take it"}, {"nothing_left", "she had none of it left to give"},
                {"no_containers", "no containers at the place"}, {"nothing_found", "she got none of it: none there"},
                {"bag_full", "she got none of it: her bag had no room"}, {"no_room", "none of it went in"},
                {"work_off", "Work as is switched off"}, {"work_task_gone", "the task isn't one of hers any more"},
                {"work_cant", "she can't do the task now"}, {"place_gone", "the place isn't one of the household's any more"},
                {"carries_none", "she carries none of what she was to put away"}, {"bad_value", "a value could not be worked out"},
                {"timeout", "a Wait until's time was up before its condition held"}};
        for (String[] e : k) WHY_KEYS.put(e[0], e[1]);
    }

    /** 0.26.0: "never" for an age in hours (Planner's spec, section 4): a place she never looked at is older than any. */
    public static final double NEVER = 100_000;

    /** 0.26.0: a routine's notes (Planner's spec, section 3): limits, and who may have written its steps. */
    public static final int MAX_ACHIEVES = 400, MAX_ASSUMES = 8, MAX_ASSUME = 200, MAX_FROM = 64;
    public static final List<String> FROM_BY = List.of("master", "maid", "planner");

    /** Keys any step or value may carry for its place in the grid. */
    public static final List<String> LAYOUT_KEYS = List.of("at", "sides");

    /** Grid sides, in the order of a {@code sides} array. */
    public static final List<String> SIDES = List.of("up", "right", "down", "left");

    /** Her grid, by favorability level 0 to 3 (decided 2026-11-22). */
    public static int grid(int favorabilityLevel) {
        return switch (Math.max(0, Math.min(3, favorabilityLevel))) {
            case 0 -> 5;
            case 1 -> 6;
            case 2 -> 7;
            default -> 9;
        };
    }

    // Limits (section 2 and the checks).
    public static final int MAX_DEPTH = 16, MAX_PIECES = 200, MAX_NAME = 48, MAX_TEXT = 400;

    /**
     * The usual sides of a step (up, right, down, left): flow in on the left, next on the right, its first part above and
     * its second below; or (If, Repeat, While) its body on the right and next below. While's max has no side: it's a
     * setting of the piece.
     */
    public static String[] usualSides(String kind) {
        StepSpec s = STEPS.get(kind);
        if (s == null) return new String[4];
        if (kind.equals("call")) return usualCallSides(List.of()); // 0.26.3: its routine is a setting
        String p1 = !s.params().isEmpty() ? s.params().get(0).key() : null;
        String p2 = s.params().size() > 1 ? s.params().get(1).key() : null;
        if (s.hasBody()) return new String[]{p1, "body", "next", "in"};
        return new String[]{p1, "next", p2, "in"};
    }

    /**
     * Whether a step's part has a side in the grid (While's max is a setting of the piece instead). 0.26.0: Work as's until
     * has one, on its Until piece ({@link #onUntil}).
     */
    public static boolean onSide(String kind, String key) {
        return !key.equals(setting(kind)) && !(kind.equals("mark_place") && key.equals("keep")) && !(kind.equals("call") && key.equals("routine"));
    }

    /**
     * 0.26.3: a Call's usual sides: flow in on the left, next on the right, what it gives the called routine above and
     * below (a side each, {@code with.<name>}, in the order given: the called routine's takes).
     */
    public static String[] usualCallSides(List<String> with) {
        return new String[]{!with.isEmpty() ? Program.WITH + with.get(0) : null, "next", with.size() > 1 ? Program.WITH + with.get(1) : null, "in"};
    }

    /** 0.26.3: a step's usual sides: by its kind; a Call's by what it gives. */
    public static String[] usualSides(Program.Step s) {
        return s.kind.equals("call") ? usualCallSides(new java.util.ArrayList<>(s.with().keySet())) : usualSides(s.kind);
    }

    /** 0.26.3: a side's role for what a Call gives under a name ({@code with.what}), or null for another role. */
    @org.jetbrains.annotations.Nullable
    public static String withName(@org.jetbrains.annotations.Nullable String role) {
        return role != null && role.startsWith(Program.WITH) && role.length() > Program.WITH.length() ? role.substring(Program.WITH.length()) : null;
    }

    /** 0.21.6: how long a place Mark place makes stays: for this run (no keep, no days), some days, until what it marks is gone. */
    public static final List<String> KEEPS = List.of("run", "days", "until_gone");

    /** Mark place's keep: as written, or from its days alone (0.21.5 routines: days given → days, none → this run). */
    public static String keep(@org.jetbrains.annotations.Nullable String keep, double days) {
        if (keep != null && KEEPS.contains(keep)) return keep;
        return days > 0 ? "days" : "run";
    }

    /** 0.21.5: a step's setting, a fixed number set beside the grid (no side): While's max rounds, Mark place's days. */
    @org.jetbrains.annotations.Nullable
    public static String setting(String kind) {
        return switch (kind) {
            case "while" -> "max";
            case "mark_place" -> "days";
            default -> null;
        };
    }

    /** 0.26.0: a part that sits on the Until piece after its Work as, not on the Work as. */
    public static boolean onUntil(String kind, String key) {
        return kind.equals("work_as") && key.equals("until");
    }

    /** 0.26.0: steps with an Else piece of their own: If, and Try. */
    public static boolean hasElse(String kind) {
        return kind.equals("if") || kind.equals("try");
    }

    /** 0.26.0: a step's body block (If: then; Repeat, While, Try: steps). */
    public static String bodyBlock(String kind) {
        return kind.equals("if") ? "then" : "steps";
    }

    /**
     * 0.26.0: the Until piece (after its Work as, on the Work as's next side, the user's choice A): flow in on the left,
     * next on the right, its condition above.
     */
    public static String[] usualUntilSides() {
        return new String[]{"until", "next", null, "in"};
    }

    /** Else (its own piece below the If, on the If's next side): flow in from above, its body on the right, next below. */
    public static String[] usualElseSides() {
        return new String[]{"in", "body", "next", null};
    }

    /** Start: next on the right. */
    public static String[] usualStartSides() {
        return new String[]{null, "next", null, null};
    }

    /**
     * 0.17.8: an item piece: its output below, and its count (a number piece) above when it has one. A new one from the
     * palette has the count side, for a number to go there; without a number there it's all of it.
     */
    public static String[] usualItemSides(boolean count) {
        return new String[]{count ? "count" : null, null, "out", null};
    }

    /** A value piece (usually above the piece it feeds): its output below, its inputs above, right, left. */
    public static String[] usualValueSides(int inputs) {
        return new String[]{inputs > 0 ? "1" : null, inputs > 1 ? "2" : null, "out", inputs > 2 ? "3" : null};
    }

    /**
     * 0.26.6 (the lead's decision, 2026-12-05): the sensors her eyes feed. When a Work as step's until reads one of them
     * and first holds, she looks around once and decides again; an until that reads only her bag or her container memory
     * ends at once, as before. Pure, so Planner's simulator can call it as it calls {@link Interp}.
     */
    public static final java.util.Set<String> EYE_SENSORS = java.util.Set.of("ripe_at", "crops_at", "crops_seen_ago", "hostiles_in_sight");

    /** 0.26.6: whether a value reads one of {@link #EYE_SENSORS} anywhere in it. */
    public static boolean readsEyes(@Nullable Program.Value v) {
        if (v instanceof Program.Sensor s) {
            if (EYE_SENSORS.contains(s.name)) return true;
            for (Program.Value a : s.args) if (readsEyes(a)) return true;
        } else if (v instanceof Program.Op o) {
            for (Program.Value a : o.args) if (readsEyes(a)) return true;
        } else if (v instanceof Program.ItemValue iv) {
            for (Program.Value a : iv.args()) if (readsEyes(a)) return true;
        }
        return false;
    }
}
