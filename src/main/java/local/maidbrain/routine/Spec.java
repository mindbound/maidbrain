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

        public boolean hasBody() {
            return blocks.contains("steps") || blocks.contains("then");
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
        step("work_as", "Work as", true, List.of(), req("task", Type.TASK), req("hours", Type.NUMBER));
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
    }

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
        String p1 = !s.params().isEmpty() ? s.params().get(0).key() : null;
        String p2 = s.params().size() > 1 ? s.params().get(1).key() : null;
        if (s.hasBody()) return new String[]{p1, "body", "next", "in"};
        return new String[]{p1, "next", p2, "in"};
    }

    /** Whether a step's part has a side in the grid (While's max is a setting of the piece instead). */
    public static boolean onSide(String kind, String key) {
        return !key.equals(setting(kind)) && !(kind.equals("mark_place") && key.equals("keep"));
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
}
