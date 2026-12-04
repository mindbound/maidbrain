package local.maidbrain.client;

import java.util.HashMap;
import java.util.Map;
import local.maidbrain.MaidBrain;
import local.maidbrain.routine.Grid;
import local.maidbrain.routine.Spec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The routine pieces' icons (0.17.0): style A of the pixel sheet (the user's choice, 2026-11-22), white glyphs with a
 * 1-px shadow, 16 × 16, in one atlas made by {@code tools/icons/atlas_px.py} in the order printed here.
 */
public final class RoutineIcons {
    private RoutineIcons() {}

    public static final ResourceLocation ATLAS = MaidBrain.id("textures/gui/routine_icons.png");
    static final int ATLAS_W = 256, ATLAS_H = 80; // 0.26.3: a fifth row (Return, Call, Arg; 0.26.4: Crossing)

    /** The glyphs, in the atlas's order (atlas_px.py prints this list). */
    static final String[] NAMES = {"Start", "If", "Else", "Repeat", "While", "Wait until", "Try", "Stop", "Return", "Go to", "Come to you", "Stay", "Work as", "Until",
            "Take", "Store", "Look in", "Look around", "Hand over", "Report", "Note", "Call", "Mark place", "Forget place", "Place", "Item", "Text",
            "Hours", "Arg", "True", "False", "Number", "in bag", "in containers", "hostiles in sight", "health", "food", "time", "raining", "season",
            "master near", "place exists", "favorability", "last step worked", "loop count", "last step why", "containers known", "looked in ago",
            "room at", "ripe at", "crops at", "crops seen ago", "+", "-", "×", "÷", "=", "≠", "<", "≤", ">", "≥", "and", "or", "not", "Connector",
            "Connector (turn)", "Crossing"};
    static final Map<String, Integer> INDEX = new HashMap<>();

    /** Operators as the routine's JSON writes them, to their glyphs. */
    static final Map<String, String> OP_GLYPH = Map.of("*", "×", "/", "÷", "!=", "≠", "<=", "≤", ">=", "≥");

    static {
        for (int i = 0; i < NAMES.length; i++) INDEX.put(NAMES[i], i);
    }

    /** Draws a glyph by its sheet name at (x, y); false when there's none. */
    public static boolean draw(GuiGraphics g, String glyph, int x, int y) {
        Integer i = INDEX.get(glyph);
        if (i == null) return false;
        g.blit(ATLAS, x, y, (i % 16) * 16, (i / 16) * 16, 16, 16, ATLAS_W, ATLAS_H);
        return true;
    }

    /** The glyph for a step kind ("go_to" → "Go to"). */
    public static String step(String kind) {
        Spec.StepSpec s = Spec.STEPS.get(kind);
        return s == null ? kind : s.name();
    }

    /** The glyph for an operator or a sensor ("in_bag" → "in bag", ">=" → "≥"). */
    public static String fn(String name) {
        String op = OP_GLYPH.get(name);
        if (op != null) return op;
        return name.replace('_', ' ');
    }

    /** The glyph of a grid piece (constants have their own drawing: see the screen). */
    public static String of(Grid.Piece p) {
        return switch (p.type) {
            case Grid.START -> "Start";
            case Grid.ELSE -> "Else";
            case Grid.UNTIL -> "Until";
            case Grid.STEP -> step(p.name);
            case Grid.CONNECTOR -> "Connector";
            default -> p.name.equals(Grid.ARG) ? "Arg" : fn(p.name);
        };
    }
}
