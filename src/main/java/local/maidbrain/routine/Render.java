package local.maidbrain.routine;

import local.maidbrain.routine.Program.Const;
import local.maidbrain.routine.Program.ItemValue;
import local.maidbrain.routine.Program.Items;
import local.maidbrain.routine.Program.Op;
import local.maidbrain.routine.Program.Sensor;
import local.maidbrain.routine.Program.Stack;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;

import java.util.ArrayList;
import java.util.List;

/**
 * Each step as a short line for reading (the Mind tab, her context line, reports, the trace): {@code if in_bag("Wheat")
 * >= 32}, {@code store all Wheat at shed}. One way only: never read back.
 */
public final class Render {
    private Render() {}

    public static String step(Step s) {
        return switch (s.kind) {
            case "go_to" -> "go to " + place(s);
            case "come_to_master" -> "come to you";
            case "stay" -> "stay " + hours(s.params.get("hours"));
            case "work_as" -> s.params.containsKey("until") // 0.26.0
                    ? "work as " + text(s.params.get("task")) + " until " + value(s.params.get("until")) + " (at most " + hours(s.params.get("hours")) + ")"
                    : "work as " + text(s.params.get("task")) + " for " + hours(s.params.get("hours"));
            case "take" -> "take " + items(s.params.get("items")) + " from " + place(s);
            case "store" -> "store " + items(s.params.get("items")) + " at " + place(s);
            case "look_in" -> "look in " + place(s);
            case "look_around" -> "look around";
            case "hand_over" -> "hand over " + items(s.params.get("items"));
            case "report" -> "report " + quoted(s.params.get("text")) + (s.params.containsKey("value") ? " with " + value(s.params.get("value")) : "");
            case "note" -> "note " + quoted(s.params.get("text"));
            case "mark_place" -> "mark place " + quoted(s.params.get("name")) + (s.params.containsKey("where") ? " at " + text(s.params.get("where")) : " here")
                    + switch (Spec.keep(s.params.get("keep") instanceof Program.Const kc && kc.value instanceof String k ? k : null,
                            s.params.get("days") instanceof Program.Const c && c.value instanceof Double d ? d : 0)) {
                        case "until_gone" -> " until it's gone";
                        case "days" -> {
                            double d = s.params.get("days") instanceof Program.Const c && c.value instanceof Double dd ? dd : 0;
                            yield " for " + number(d) + (d == 1 ? " day" : " days");
                        }
                        default -> " for this run";
                    };
            case "forget_place" -> "forget place " + place(s);
            case "if" -> "if " + value(s.params.get("when"));
            case "repeat" -> "repeat " + value(s.params.get("times")) + " times";
            case "while" -> "while " + value(s.params.get("when")) + (s.params.containsKey("max") ? " (at most " + value(s.params.get("max")) + " rounds)" : "");
            case "wait_until" -> "wait until " + value(s.params.get("when")) + " (at most " + hours(s.params.get("hours")) + ")";
            case "stop" -> "stop";
            case "try" -> "try"; // 0.26.0
            case "call" -> { // 0.26.3: "call Put away (what: Wheat, where: bunker)"
                List<String> parts = new ArrayList<>();
                for (java.util.Map.Entry<String, Value> en : s.with().entrySet()) // an item piece given: its name, as a text one's
                    parts.add(en.getKey() + ": " + (en.getValue() instanceof Program.ItemValue iv && iv.count == null && iv.arg == null ? iv.item : text(en.getValue())));
                yield "call " + (s.called().isEmpty() ? "?" : s.called()) + (parts.isEmpty() ? "" : " (" + String.join(", ", parts) + ")");
            }
            case "return" -> "return";
            default -> s.kind;
        };
    }

    /** The whole routine, a line a step, indented by block ("else" on its own line). */
    public static List<String> lines(Program p) {
        List<String> out = new ArrayList<>();
        lines(p.steps, 0, out);
        return out;
    }

    private static void lines(List<Step> steps, int indent, List<String> out) {
        for (Step s : steps) {
            out.add("  ".repeat(indent) + step(s));
            if (s.blocks.containsKey("then")) lines(s.blocks.get("then"), indent + 1, out);
            if (s.blocks.containsKey("steps")) lines(s.blocks.get("steps"), indent + 1, out); // 0.26.0: before a Try's else
            if (s.blocks.containsKey("else")) {
                out.add("  ".repeat(indent) + "else");
                lines(s.blocks.get("else"), indent + 1, out);
            }
        }
    }

    private static String place(Step s) {
        return text(s.params.get("place"));
    }

    private static String text(Value v) {
        if (v == null) return "?";
        if (v instanceof Const c && c.value instanceof String t) return t;
        return value(v);
    }

    private static String quoted(Value v) {
        if (v == null) return "\"?\"";
        if (v instanceof Const c && c.value instanceof String t) return "\"" + t + "\"";
        return value(v);
    }

    public static String hours(Value v) {
        if (v instanceof Const c && c.value instanceof Double d) return hours(d);
        return v == null ? "? h" : value(v) + " h";
    }

    /** Game hours as the editor shows them: ¼ h, ½ h, ¾ h, 2 h, 1 h 30, 20 min. */
    public static String hours(double h) {
        if (h == 0.25) return "¼ h";
        if (h == 0.5) return "½ h";
        if (h == 0.75) return "¾ h";
        long minutes = Math.round(h * 60);
        if (minutes % 60 == 0) return (minutes / 60) + " h";
        if (minutes < 60) return minutes + " min";
        return (minutes / 60) + " h " + String.format("%02d", minutes % 60);
    }

    /** A step's items: "8 Wheat Seeds", "all Wheat", "(16 - in_bag("Bread")) Bread", "everything", "what she took". */
    public static String items(Value v) {
        if (v instanceof ItemValue iv) {
            if (iv.isSpecial()) return iv.item.equalsIgnoreCase("taken") ? "what she took" : "everything";
            String what = iv.arg != null ? "{" + iv.arg + "}" : iv.item; // 0.26.3: the item a routine takes
            if (iv.count == null) return "all " + what;
            String n = iv.count instanceof Const c && c.value instanceof Double d ? number(d) : "(" + value(iv.count) + ")";
            return n + " " + what;
        }
        return v == null ? "?" : value(v);
    }

    public static String items(Items it) {
        if (it.isSpecial()) return it.special().equals("taken") ? "what she took" : "everything";
        List<String> parts = new ArrayList<>();
        for (Stack s : it.stacks()) parts.add((s.count() > 0 ? s.count() : "all") + " " + s.item());
        return String.join(" and ", parts);
    }

    public static String number(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
        String s = String.valueOf(d);
        return s.length() > 8 ? String.format("%.4g", d) : s;
    }

    public static String value(Value v) {
        return value(v, 0);
    }

    /** Binding strength, for parentheses: or 1, and 2, not 3, comparisons 4, + - 5, * / 6. */
    private static int strength(String op) {
        return switch (op) {
            case "or" -> 1;
            case "and" -> 2;
            case "not" -> 3;
            case "=", "!=", "<", "<=", ">", ">=" -> 4;
            case "+", "-" -> 5;
            default -> 6;
        };
    }

    private static String value(Value v, int outer) {
        if (v == null) return "?";
        if (v instanceof Const c) {
            return switch (c.value) {
                case Double d -> number(d);
                case Boolean b -> b.toString();
                case String t -> "\"" + t + "\"";
                default -> String.valueOf(c.value);
            };
        }
        if (v instanceof ItemValue iv) return iv.arg != null ? "{" + iv.arg + "}" : "\"" + iv.item + "\"";
        if (v instanceof Program.Arg a) return "{" + a.name + "}"; // 0.26.3: a value the routine takes
        if (v instanceof Sensor s) {
            List<String> args = new ArrayList<>();
            for (Value a : s.args) args.add(value(a, 0));
            return s.name + "(" + String.join(", ", args) + ")";
        }
        Op o = (Op) v;
        int st = strength(o.op);
        String out;
        if (o.op.equals("not")) out = "not " + value(o.args.isEmpty() ? null : o.args.getFirst(), st + 1);
        else if (o.op.equals("-") && o.args.size() == 1) out = "-" + value(o.args.getFirst(), 7);
        else {
            List<String> parts = new ArrayList<>();
            for (int i = 0; i < o.args.size(); i++) parts.add(value(o.args.get(i), i == 0 ? st : st + 1));
            out = String.join(" " + o.op + " ", parts);
        }
        return st < outer ? "(" + out + ")" : out;
    }
}
