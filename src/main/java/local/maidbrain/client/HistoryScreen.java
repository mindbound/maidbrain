package local.maidbrain.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import local.maidbrain.net.RoutinePayloads;
import local.maidbrain.routine.Diff;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 0.17.3: a routine's history, in place of the editor's Revert. On the left its versions, newest first: number, who
 * saved it, the day, and what changed from the one before it. On the right the chosen one compared with the one in use,
 * as plain-language steps: lines only in the one in use (they'd go), lines only in the chosen one (they'd come back).
 * Apply saves the chosen one again as the newest version (nothing is lost); it's greyed out when nothing would change,
 * and while the editor has changes that aren't saved.
 */
public final class HistoryScreen extends Screen {
    static final int PANEL = RoutineScreen.PANEL, EDGE = RoutineScreen.EDGE, TITLE = RoutineScreen.TITLE, TEXT = RoutineScreen.TEXT,
            GREY = RoutineScreen.GREY, DIM = RoutineScreen.DIM, RED = 0xFFFF7878, GREEN = 0xFF8FE39A, SELECT = 0x40FFFFFF, ROW_H = 22, CAP = 12;

    final RoutineScreen parent;
    final UUID maid;
    final String routine;
    List<RoutinePayloads.Row> rows = List.of();
    int chosen;
    /** The comparison of the chosen version with the one in use, and what it says above it. */
    List<Diff.Line> lines = List.of();
    String heading = "";
    boolean waiting = true, sameSteps;
    int px, py, pw, ph, lw, listScroll, diffScroll;
    Button applyB, backB;

    public HistoryScreen(RoutineScreen parent, UUID maid, String routine) {
        super(Component.translatable("maidbrain.routines.history.title", routine));
        this.parent = parent;
        this.maid = maid;
        this.routine = routine;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 12, RoutineScreen.MAX_W);
        ph = Math.min(height - 12, RoutineScreen.MAX_H);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        lw = Math.max(170, Math.min(300, pw * 2 / 5));
        int by = py + ph - 24;
        applyB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.history.apply"), b -> apply())
                .bounds(px + pw - 6 - 2 * 92 - 4, by, 92, 18).build());
        backB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.history.back"), b -> onClose())
                .bounds(px + pw - 6 - 92, by, 92, 18).build());
        if (rows.isEmpty()) PacketDistributor.sendToServer(new RoutinePayloads.HistoryAsk(maid, routine, 0));
        updateButtons();
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** From the server: the versions, and (when one was asked for) its JSON and the one in use. */
    void onHistory(RoutinePayloads.History h) {
        if (!h.maid().equals(maid) || !h.name().equalsIgnoreCase(routine)) return;
        boolean first = rows.isEmpty();
        rows = h.rows();
        if (first) {
            chosen = rows.size() > 1 ? rows.get(1).n() : rows.isEmpty() ? 0 : rows.getFirst().n();
            if (chosen > 0) ask(chosen);
        }
        if (h.n() > 0 && h.n() == chosen) compare(h.json(), h.now());
        waiting = false;
        updateButtons();
    }

    void ask(int n) {
        chosen = n;
        lines = List.of();
        heading = "";
        diffScroll = 0;
        waiting = true;
        PacketDistributor.sendToServer(new RoutinePayloads.HistoryAsk(maid, routine, n));
        updateButtons();
    }

    /** The chosen version against the one in use: the lines of the one in use, the chosen one's put in, its own taken out. */
    void compare(String json, String now) {
        List<String> a = Diff.steps(now), b = Diff.steps(json);
        RoutinePayloads.Row cur = rows.isEmpty() ? null : rows.getFirst();
        if (a == null || b == null) {
            lines = List.of();
            heading = Component.translatable("maidbrain.routines.history.unreadable").getString();
            return;
        }
        lines = Diff.lines(a, b);
        sameSteps = a.equals(b);
        String in = cur == null ? "" : String.valueOf(cur.n());
        // 0.17.5: an earlier version with the same JSON as the one in use isn't the one in use (seen in play: "Version 3
        // is the one in use" with version 5 in use, after the hours went 2 → 1 → 2)
        if (json.equals(now)) heading = cur != null && cur.n() != chosen
                ? Component.translatable("maidbrain.routines.history.same_as", chosen, in).getString()
                : Component.translatable("maidbrain.routines.history.same", chosen).getString();
        else if (sameSteps) heading = Component.translatable("maidbrain.routines.history.same_steps", chosen, in, Diff.summary(now, json)).getString();
        else heading = Component.translatable("maidbrain.routines.history.compared", chosen, in).getString();
    }

    @Nullable
    RoutinePayloads.Row row(int n) {
        for (RoutinePayloads.Row r : rows) if (r.n() == n) return r;
        return null;
    }

    void updateButtons() {
        RoutinePayloads.Row r = row(chosen);
        boolean dirty = parent.dirty;
        applyB.active = r != null && !r.same() && !waiting && !dirty;
        applyB.setTooltip(Tooltip.create(Component.translatable(dirty ? "maidbrain.routines.history.apply.dirty"
                : r != null && r.same() ? (r == rows.getFirst() ? "maidbrain.routines.history.apply.same" : "maidbrain.routines.history.apply.same_as")
                : "maidbrain.routines.history.apply.tooltip", chosen)));
    }

    void apply() {
        RoutinePayloads.Row r = row(chosen);
        if (r == null || r.same() || parent.dirty || minecraft == null) return;
        int n = chosen;
        minecraft.setScreen(parent);
        parent.applyVersion(n);
    }

    // =================================================================================================================

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(px, py, px + pw, py + ph, PANEL);
        g.renderOutline(px, py, pw, ph, EDGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, title, px + 6, py + 6, TITLE, false);
        int top = py + 20, bottom = py + ph - 30;
        // the versions
        int x = px + 6, w = lw - 8;
        g.fill(x, top, x + w, bottom, RoutineScreen.BOX);
        // 0.17.5: the list's lines say what changed from the version before (the right side: against the one in use)
        g.drawString(font, font.plainSubstrByWidth(Component.translatable("maidbrain.routines.history.caption").getString(), w - 6), x + 3, top + 3, DIM, false);
        g.enableScissor(x, top + CAP, x + w, bottom);
        int y = top + 2 + CAP - listScroll;
        String full = null; // a summary that doesn't fit, under the mouse
        for (RoutinePayloads.Row r : rows) {
            if (y + ROW_H > top + CAP && y < bottom) {
                if (r.n() == chosen) g.fill(x, y - 1, x + w, y + ROW_H - 3, SELECT);
                String head = Component.translatable("maidbrain.routines.history.row", r.n(), author(r.author()), r.day()).getString()
                        + (r == rows.getFirst() ? "  " + Component.translatable("maidbrain.routines.history.in_use").getString()
                        : r.same() ? "  " + Component.translatable("maidbrain.routines.history.same_mark").getString() : "");
                g.drawString(font, font.plainSubstrByWidth(head, w - 6), x + 3, y, r == rows.getFirst() ? TITLE : TEXT, false);
                String says = r.from() > 0 ? Component.translatable("maidbrain.routines.history.put_back", r.from()).getString() + "; " + r.summary() : r.summary();
                g.drawString(font, font.plainSubstrByWidth(says, w - 10), x + 7, y + 10, GREY, false);
                if (font.width(says) > w - 10 && mouseX >= x && mouseX < x + w && mouseY >= Math.max(y, top + CAP) && mouseY < Math.min(y + ROW_H - 2, bottom)) full = says;
            }
            y += ROW_H;
        }
        g.disableScissor();
        if (rows.isEmpty()) g.drawString(font, Component.translatable("maidbrain.routines.history.loading"), x + 3, top + 3 + CAP, DIM, false);
        // the comparison
        int dx = px + lw + 2, dw = px + pw - 6 - dx;
        g.fill(dx, top, dx + dw, bottom, RoutineScreen.BOX);
        int hy = top + 3;
        for (var l : font.split(Component.literal(waiting && lines.isEmpty() ? Component.translatable("maidbrain.routines.history.loading").getString() : heading), dw - 8)) {
            g.drawString(font, l, dx + 4, hy, TITLE, false);
            hy += 10;
        }
        int ly0 = hy + 4;
        g.enableScissor(dx, ly0, dx + dw, bottom);
        int ly = ly0 - diffScroll;
        if (!sameSteps) for (Diff.Line l : lines) {
            if (ly + 10 > ly0 && ly < bottom) {
                String mark = switch (l.kind()) {
                    case SAME -> "  ";
                    case OUT -> "− ";
                    case IN -> "+ ";
                };
                int c = switch (l.kind()) {
                    case SAME -> DIM;
                    case OUT -> RED;
                    case IN -> GREEN;
                };
                g.drawString(font, font.plainSubstrByWidth(mark + l.text(), dw - 8), dx + 4, ly, c, false);
            }
            ly += 10;
        }
        g.disableScissor();
        if (!lines.isEmpty() && !sameSteps) { // the key, left of the buttons (0.17.3: it ran under them)
            int kx = px + 6, room = applyB.getX() - 8 - kx, ky = applyB.getY() + 5;
            String out = Component.translatable("maidbrain.routines.history.key.out").getString(), in = Component.translatable("maidbrain.routines.history.key.in").getString();
            if (font.width(out) + 12 + font.width(in) <= room) {
                g.drawString(font, out, kx, ky, RED, false);
                g.drawString(font, in, kx + font.width(out) + 12, ky, GREEN, false);
            } else {
                g.drawString(font, font.plainSubstrByWidth(out, room), kx, ky - 5, RED, false);
                g.drawString(font, font.plainSubstrByWidth(in, room), kx, ky + 5, GREEN, false);
            }
        }
        if (full != null) g.renderTooltip(font, font.split(Component.literal(full), 300), mouseX, mouseY);
    }

    String author(String a) {
        return a.isEmpty() || a.equals("you") ? Component.translatable("maidbrain.routines.you").getString() : a;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int top = py + 20, bottom = py + ph - 30, x = px + 6, w = lw - 8;
        if (mx >= x && mx < x + w && my >= top + CAP && my < bottom) {
            int i = (int) ((my - top - CAP - 2 + listScroll) / ROW_H);
            if (i >= 0 && i < rows.size()) {
                ask(rows.get(i).n());
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int top = py + 20, bottom = py + ph - 30;
        if (mx < px + lw) {
            int max = Math.max(0, rows.size() * ROW_H + 4 - (bottom - top - CAP));
            listScroll = (int) Math.max(0, Math.min(max, listScroll - sy * ROW_H));
        } else {
            int max = Math.max(0, lines.size() * 10 + 30 - (bottom - top));
            diffScroll = (int) Math.max(0, Math.min(max, diffScroll - sy * 20));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 264 || key == 265) { // down, up: the next or the one before in the list
            int i = -1;
            for (int k = 0; k < rows.size(); k++) if (rows.get(k).n() == chosen) i = k;
            int j = key == 264 ? i + 1 : i - 1;
            if (j >= 0 && j < rows.size()) ask(rows.get(j).n());
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    /** For the client test: the lines shown. */
    List<String> shown() {
        List<String> out = new ArrayList<>();
        for (Diff.Line l : lines) out.add(l.kind() + " " + l.text());
        return out;
    }
}
