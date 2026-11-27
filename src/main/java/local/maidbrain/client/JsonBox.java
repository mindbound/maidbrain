package local.maidbrain.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import local.maidbrain.routine.JsonTokens;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * 0.17.3: the routine editor's JSON view in colour: keys, strings, numbers, true/false/null and punctuation each in
 * their own colour ({@link JsonTokens}), and the place where JSON that doesn't read goes wrong underlined in red. Draws
 * the lines as the game's box does (same font, so the cursor and the selection stay where they are), piece by piece;
 * if the box's text field can't be reached (another game version), it draws as the game's box.
 */
public final class JsonBox extends MultiLineEditBox {
    static final int KEY = 0xFF9CDCFE, STRING = 0xFFA8D8A0, NUMBER = 0xFFFFC860, LITERAL = 0xFFFF9FD0, PUNCT = 0xFF8A8AA0,
            TEXT = 0xFFE0E0E0, CURSOR = 0xFFD0D0D0, ERROR = 0xFFFF5050, ERROR_BG = 0x60FF3030;
    private static final Field TEXT_FIELD = field();
    /** The selection's record ({@code MultilineTextField.StringView}) isn't ours to name: its two ends, by reflection. */
    private static Method selBegin, selEnd;

    private final Font font;
    private long focusedAt;
    /** The text last coloured, and its colours. */
    private String coloured;
    private byte[] kinds = new byte[0];
    /** Where the JSON goes wrong ({start, end}), or null. */
    @Nullable
    List<int[]> errors = List.of();

    public JsonBox(Font font, int x, int y, int width, int height, Component placeholder, Component message) {
        super(font, x, y, width, height, placeholder, message);
        this.font = font;
    }

    @Nullable
    private static Field field() {
        try {
            Field f = MultiLineEditBox.class.getDeclaredField("textField");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    @Nullable
    MultilineTextField textField() {
        try {
            return TEXT_FIELD == null ? null : (MultilineTextField) TEXT_FIELD.get(this);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Marks where it goes wrong (or nothing, with null). */
    public void setError(@Nullable int[] error) {
        this.errors = error == null ? List.of() : List.<int[]>of(error);
    }

    /** 0.17.4: marks several places (each a {start, end}); empty for none. */
    public void setErrors(List<int[]> errors) {
        this.errors = List.copyOf(errors);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused) focusedAt = Util.getMillis();
    }

    /** The colour of a kind of character. */
    static int colour(byte kind) {
        return switch (kind) {
            case JsonTokens.KEY -> KEY;
            case JsonTokens.STRING -> STRING;
            case JsonTokens.NUMBER -> NUMBER;
            case JsonTokens.LITERAL -> LITERAL;
            case JsonTokens.PUNCT -> PUNCT;
            default -> TEXT;
        };
    }

    @Override
    protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MultilineTextField tf = textField();
        String s = getValue();
        if (tf == null || s.isEmpty()) {
            super.renderContents(g, mouseX, mouseY, partialTick);
            return;
        }
        if (!s.equals(coloured)) {
            coloured = s;
            kinds = JsonTokens.kinds(s);
        }
        int cursor = tf.cursor();
        boolean blink = isFocused() && (Util.getMillis() - focusedAt) / 300L % 2L == 0L;
        int x0 = getX() + innerPadding(), y = getY() + innerPadding();
        int lastY = y, lastEnd = 0;
        List<int[]> lines = lines(s);
        for (int[] line : lines) {
            if (withinContentAreaTopBottom(y, y + 9)) {
                for (int[] error : errors) {
                    if (error[0] >= line[1] + 1 || error[1] <= line[0]) continue;
                    int a = Math.max(error[0], line[0]), b = Math.min(Math.max(error[1], a + 1), line[1]);
                    int xa = x0 + font.width(s.substring(line[0], Math.min(a, line[1]))), xb = b > a ? x0 + font.width(s.substring(line[0], b)) : xa + 4;
                    g.fill(xa - 1, y - 1, xb, y + 8, ERROR_BG); // behind the characters
                    g.fill(xa - 1, y + 8, xb, y + 9, ERROR);    // and under them, within their line
                    g.fill(getX() + 1, y - 1, getX() + 3, y + 8, ERROR);
                }
                drawLine(g, s, line[0], line[1], x0, y);
                if (blink && cursor < s.length() && cursor >= line[0] && cursor <= line[1]) {
                    int xc = x0 + font.width(s.substring(line[0], cursor)) - 1;
                    g.fill(xc, y - 1, xc + 1, y + 10, CURSOR);
                }
            }
            lastY = y;
            lastEnd = line[1];
            y += 9;
        }
        if (blink && cursor >= s.length() && withinContentAreaTopBottom(lastY, lastY + 9)) {
            int lineStart = s.lastIndexOf('\n', Math.max(0, lastEnd - 1)) + 1;
            g.drawString(font, "_", x0 + font.width(s.substring(Math.min(lineStart, lastEnd), lastEnd)), lastY, CURSOR);
        }
        int[] sel = tf.hasSelection() ? selection(tf) : null;
        if (sel != null) {
            int ly = getY() + innerPadding();
            for (int[] line : lines) {
                if (sel[0] > line[1]) {
                    ly += 9;
                    continue;
                }
                if (line[0] > sel[1]) break;
                if (withinContentAreaTopBottom(ly, ly + 9)) {
                    int a = font.width(s.substring(line[0], Math.max(sel[0], line[0])));
                    int b = sel[1] > line[1] ? width - innerPadding() : font.width(s.substring(line[0], sel[1]));
                    g.fill(RenderType.guiTextHighlight(), x0 + a, ly, x0 + b, ly + 9, 0xFF0000FF);
                }
                ly += 9;
            }
        }
    }

    /** The lines as the box wraps them (the game's text field does the same with the same width). */
    List<int[]> lines(String s) {
        List<int[]> out = new ArrayList<>();
        font.getSplitter().splitLines(s, width - totalInnerPadding(), Style.EMPTY, false, (style, start, end) -> out.add(new int[]{start, end}));
        if (!s.isEmpty() && s.charAt(s.length() - 1) == '\n') out.add(new int[]{s.length(), s.length()});
        return out;
    }

    /** The selection's ends, or null when they can't be read. */
    @Nullable
    static int[] selection(MultilineTextField tf) {
        try {
            Object sel = tf.getSelected();
            if (selBegin == null) {
                selBegin = sel.getClass().getDeclaredMethod("beginIndex");
                selEnd = sel.getClass().getDeclaredMethod("endIndex");
                selBegin.setAccessible(true);
                selEnd.setAccessible(true);
            }
            return new int[]{(int) selBegin.invoke(sel), (int) selEnd.invoke(sel)};
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** One line, a run of characters of one kind at a time. */
    private void drawLine(GuiGraphics g, String s, int begin, int end, int x0, int y) {
        int i = begin;
        while (i < end) {
            byte k = i < kinds.length ? kinds[i] : JsonTokens.OTHER;
            int j = i + 1;
            while (j < end && (j < kinds.length ? kinds[j] : JsonTokens.OTHER) == k) j++;
            g.drawString(font, s.substring(i, j), x0 + font.width(s.substring(begin, i)), y, colour(k));
            i = j;
        }
    }
}
