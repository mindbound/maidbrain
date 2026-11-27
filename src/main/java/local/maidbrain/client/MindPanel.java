package local.maidbrain.client;

import local.maidbrain.net.Payloads;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Mind tab's content (0.13.0): a header (Plan · Trace, Details) and the view: her plan as an outline (glyphs for
 * done, now, to come, skipped; guides for what belongs to what; notes on the right), or her trace (grouped from your
 * message or a report on, newest at the bottom; a group opens to show everything and the raw data; a request's whole
 * text on a click). The screen hands it its box, clicks, scrolling and ticks.
 */
@OnlyIn(Dist.CLIENT)
final class MindPanel {
    static final int TEXT = 0xFFE6E6EE, GREY = 0xFFA8A8BC, DIM = 0xFF8A8AA0, PINK = 0xFFFF9FD0, AMBER = 0xFFFFC860, LAV = 0xFFC8B4F0,
            GREEN = 0xFF7FD38A, NOW = 0xFFFFD25A, CYAN = 0xFF7FD6E6, RED = 0xFFFF7B7B, NEWS = 0xFFA9CCE3, GUIDE = 0xFF3A3752, LINE = 10, INDENT = 12, TIME_W = 34;

    enum View { PLAN, TRACE }

    /** One drawn row: glyph, text and a note on the right; guides at the given indent levels; what a click does. */
    record Row(int indent, String glyph, int glyphColour, FormattedCharSequence text, int textColour, String note, int noteColour,
               String time, @Nullable Runnable click, List<Integer> guides, int guideColour) {}

    private final Font font;
    View view = View.PLAN;
    boolean details;
    /** Trace groups opened (by their first event's number), and the whole request shown (0: none). */
    final Set<Long> open = new HashSet<>();
    long fullSeq;
    int scroll;
    @Nullable private UUID maid;
    private List<Row> rows = List.of();
    private int builtVersion = -1, builtWidth = -1;
    private boolean builtDetails;
    private View builtView;
    private long builtFull = -1;
    private int builtOpen = -1;
    private String maidName = "";

    MindPanel(Font font) {
        this.font = font;
    }

    /** The maid shown changed: ask for all of hers. */
    void show(@Nullable UUID id, String name) {
        if (id != null && !id.equals(maid)) {
            scroll = 0;
            fullSeq = 0;
            open.clear();
        }
        maid = id;
        maidName = name;
        request();
    }

    void request() {
        if (maid == null) return;
        ClientState.MindCache c = ClientState.MINDS.get(maid);
        PacketDistributor.sendToServer(new Payloads.MindRequest(maid, c == null ? 0 : c.last()));
    }

    void tick(int ticks) {
        if (ticks % 20 == 0) request();
    }

    // --- layout ------------------------------------------------------------------------------------------------------

    /** The header's parts: {plan from, plan to, trace from, trace to, details from, details to}. */
    int[] header(int x, int w) {
        int pw = font.width(Component.translatable("maidbrain.screen.mind.plan")), tw = font.width(Component.translatable("maidbrain.screen.mind.trace"));
        int sep = font.width(" · ");
        int dw = 10 + font.width(Component.translatable("maidbrain.screen.mind.details"));
        return new int[]{x, x + pw, x + pw + sep, x + pw + sep + tw, x + w - dw, x + w};
    }

    void render(GuiGraphics g, int x, int top, int w, int bottom, int mx, int my) {
        int[] h = header(x, w);
        boolean overPlan = my >= top && my < top + LINE && mx >= h[0] && mx < h[1], overTrace = my >= top && my < top + LINE && mx >= h[2] && mx < h[3];
        boolean overDetails = my >= top && my < top + LINE && mx >= h[4] && mx < h[5];
        g.drawString(font, Component.translatable("maidbrain.screen.mind.plan").withStyle(st -> st.withUnderlined(view == View.PLAN)), h[0], top + 1,
                view == View.PLAN ? TEXT : overPlan ? 0xFFE8DCF0 : GREY, false);
        g.drawString(font, " · ", h[1], top + 1, DIM, false);
        g.drawString(font, Component.translatable("maidbrain.screen.mind.trace").withStyle(st -> st.withUnderlined(view == View.TRACE)), h[2], top + 1,
                view == View.TRACE ? TEXT : overTrace ? 0xFFE8DCF0 : GREY, false);
        // the Details switch: a small box, filled when on
        g.renderOutline(h[4], top + 1, 7, 7, overDetails ? TEXT : GREY);
        if (details) g.fill(h[4] + 2, top + 3, h[4] + 5, top + 6, NOW);
        g.drawString(font, Component.translatable("maidbrain.screen.mind.details"), h[4] + 10, top + 1, overDetails ? TEXT : GREY, false);
        g.fill(x, top + LINE + 1, x + w, top + LINE + 2, 0xFF2E2C40);

        int areaTop = top + LINE + 4;
        build(w);
        int visible = Math.max(1, (bottom - areaTop) / LINE);
        int maxScroll = Math.max(0, rows.size() - visible);
        scroll = Math.min(Math.max(0, scroll), maxScroll);
        // the plan reads from the top; the trace, like the chat, from the bottom (scroll counts up from the newest)
        int first = view == View.TRACE && fullSeq == 0 ? Math.max(0, rows.size() - visible - scroll) : scroll;
        g.enableScissor(x - 2, areaTop, x + w + 2, bottom);
        for (int i = first, y = areaTop; i < rows.size() && y + LINE <= bottom + 1; i++, y += LINE) {
            Row r = rows.get(i);
            boolean hover = r.click() != null && my >= y && my < y + LINE && mx >= x && mx < x + w;
            drawRow(g, r, x, y, w, hover);
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int barH = Math.max(8, (bottom - areaTop) * visible / rows.size());
            int pos = view == View.TRACE && fullSeq == 0 ? maxScroll - scroll : scroll;
            int barY = areaTop + (bottom - areaTop - barH) * pos / maxScroll;
            g.fill(x + w + 2, barY, x + w + 4, barY + barH, 0xFF8A7090);
        }
    }

    private void drawRow(GuiGraphics g, Row r, int x, int y, int w, boolean hover) {
        int tx = x + (view == View.TRACE && fullSeq == 0 ? TIME_W : 0);
        if (!r.time().isEmpty()) g.drawString(font, r.time(), x, y, hover ? TEXT : DIM, false);
        for (int level : r.guides()) {
            int gx = tx + level * INDENT + 3;
            g.fill(gx, y, gx + 1, y + LINE, r.guideColour());
        }
        int gx = tx + r.indent() * INDENT;
        if (!r.glyph().isEmpty()) g.drawString(font, r.glyph(), gx, y, r.glyphColour(), false);
        int textX = gx + (r.glyph().isEmpty() ? 0 : INDENT);
        int noteW = r.note().isEmpty() ? 0 : font.width(r.note());
        int room = x + w - textX - (noteW == 0 ? 0 : noteW + 8);
        FormattedCharSequence t = r.text();
        if (font.width(t) > room) t = clip(t, room);
        g.drawString(font, t, textX, y, hover ? TEXT : r.textColour(), false);
        if (noteW > 0 && room > 20) g.drawString(font, r.note(), x + w - noteW, y, r.noteColour(), false);
    }

    private FormattedCharSequence clip(FormattedCharSequence s, int width) {
        StringBuilder b = new StringBuilder();
        s.accept((i, style, cp) -> {
            b.appendCodePoint(cp);
            return true;
        });
        String plain = b.toString();
        return FormattedCharSequence.forward(font.plainSubstrByWidth(plain, Math.max(0, width - font.width("…"))) + "…", net.minecraft.network.chat.Style.EMPTY);
    }

    // --- rows --------------------------------------------------------------------------------------------------------

    private void build(int w) {
        ClientState.MindCache c = maid == null ? null : ClientState.MINDS.get(maid);
        long full = fullSeq;
        if (ClientState.mindVersion == builtVersion && w == builtWidth && details == builtDetails && view == builtView && full == builtFull
                && open.hashCode() == builtOpen) return;
        builtVersion = ClientState.mindVersion;
        builtWidth = w;
        builtDetails = details;
        builtView = view;
        builtFull = full;
        builtOpen = open.hashCode();
        List<Row> out = new ArrayList<>();
        if (c == null) {
            out.add(plain(Component.translatable("maidbrain.screen.mind.loading").getString(), DIM));
        } else if (view == View.PLAN) {
            planRows(c, out, w);
        } else if (full != 0) {
            fullRows(out, w);
        } else {
            traceRows(c, out, w);
        }
        rows = out;
    }

    private Row plain(String text, int colour) {
        return new Row(0, "", 0, FormattedCharSequence.forward(text, net.minecraft.network.chat.Style.EMPTY), colour, "", 0, "", null, List.of(), 0);
    }

    private void wrapInto(List<Row> out, String text, int colour, int indent, int w, List<Integer> guides, int guideColour, int textOffset) {
        int room = Math.max(40, w - textOffset - indent * INDENT);
        for (FormattedCharSequence line : font.split(Component.literal(text), room)) {
            out.add(new Row(indent, "", 0, line, colour, "", 0, "", null, guides, guideColour));
        }
    }

    void planRows(ClientState.MindCache c, List<Row> out, int w) {
        for (Payloads.MindNode n : c.plan()) node(n, 0, out, w, List.of(), GUIDE);
        if (!c.asked().isEmpty()) {
            out.add(plain("", GREY));
            wrapInto(out, c.asked(), GREY, 0, w, List.of(), 0, 0);
        }
        if (details && !c.facts().isEmpty()) {
            out.add(plain("", GREY));
            for (String f : c.facts()) wrapInto(out, f, DIM, 0, w, List.of(), 0, 0);
        }
    }

    private void node(Payloads.MindNode n, int depth, List<Row> out, int w, List<Integer> guides, int guideColour) {
        String glyph;
        int gc, tc, nc = GREY;
        switch (n.state()) {
            case "now" -> {
                glyph = n.kind().equals("errand") ? "●" : "▶";
                gc = n.kind().equals("errand") ? PINK : NOW;
                tc = n.kind().equals("errand") ? TEXT : NOW;
            }
            case "done" -> {
                glyph = "✓";
                gc = GREEN;
                tc = TEXT;
            }
            case "skipped" -> {
                glyph = "↷";
                gc = tc = nc = LAV;
            }
            case "taken" -> {
                glyph = "➜";
                gc = nc = CYAN;
                tc = TEXT;
            }
            case "not_taken" -> {
                glyph = "╳";
                gc = tc = nc = DIM;
            }
            case "none" -> {
                glyph = "·";
                gc = DIM;
                tc = GREY;
            }
            default -> { // todo, waiting
                glyph = "○";
                gc = n.kind().equals("errand") ? GREY : DIM;
                tc = GREY;
            }
        }
        if (n.kind().equals("decision")) {
            glyph = "◆";
            gc = tc = nc = CYAN;
        }
        out.add(new Row(depth, glyph, gc, FormattedCharSequence.forward(n.text(), net.minecraft.network.chat.Style.EMPTY), tc, n.note(), nc, "", null, guides, guideColour));
        List<Integer> inner = new ArrayList<>(guides);
        inner.add(depth);
        int innerColour = n.state().equals("taken") ? CYAN : GUIDE;
        if (details && !n.raw().isEmpty()) wrapInto(out, n.raw(), DIM, depth + 1, w, inner, innerColour, INDENT);
        for (Payloads.MindNode child : n.children()) node(child, depth + 1, out, w, inner, innerColour);
    }

    void traceRows(ClientState.MindCache c, List<Row> out, int w) {
        if (c.events().isEmpty()) {
            wrapInto(out, Component.translatable("maidbrain.screen.mind.no_trace", maidName).getString(), DIM, 0, w - TIME_W, List.of(), 0, 0);
            return;
        }
        // by flow: each conversation under the event that started it, even when another went on meanwhile
        java.util.LinkedHashMap<Long, List<Payloads.MindEvent>> groups = new java.util.LinkedHashMap<>();
        for (Payloads.MindEvent e : c.events()) groups.computeIfAbsent(e.flow(), k -> new ArrayList<>()).add(e);
        for (var en : groups.entrySet()) {
            long group = en.getKey();
            boolean opened = open.contains(group);
            boolean first = true;
            for (Payloads.MindEvent e : en.getValue()) {
                event(e, first, group, opened, out, w);
                first = false;
            }
        }
    }

    private void event(Payloads.MindEvent e, boolean starter, long group, boolean opened, List<Row> out, int w) {
            boolean show = opened || details;
            if (e.kind().equals("request") && !show && !starter && e.text().equals("chat")) return; // an ordinary chat request: only when opened
            String glyph;
            int gc, tc;
            String text;
            int indent = 0;
            switch (e.kind()) {
                case "you" -> { glyph = "»"; gc = GREY; tc = TEXT; text = "You: “" + e.text() + "”"; }
                case "request" -> { glyph = "→"; gc = GREY; tc = GREY; text = "asked her site: " + e.text() + " (" + e.note() + ")"; }
                case "call" -> { glyph = "→"; gc = tc = CYAN; text = e.text(); }
                case "result" -> { glyph = "←"; gc = tc = GREY; text = e.text(); indent = 1; }
                case "said" -> { glyph = "«"; gc = PINK; tc = TEXT; text = maidName + ": “" + e.text() + "”"; }
                case "self" -> { glyph = "«"; gc = tc = LAV; text = maidName + ", to herself: “" + e.text() + "”"; }
                case "report" -> { // 0.21.4: ⚠ for alarms, ✉ for news (the report's kind is the entry's note)
                    boolean alarm = local.maidbrain.report.ReportKinds.alarm(e.note());
                    glyph = local.maidbrain.report.ReportKinds.glyph(e.note());
                    gc = tc = alarm ? AMBER : NEWS;
                    text = "Report: " + e.text();
                }
                case "words" -> { glyph = "«"; gc = AMBER; tc = TEXT; text = maidName + ": “" + e.text() + "”"; }
                case "guard" -> { glyph = "✕"; gc = tc = RED; text = e.text(); }
                case "error" -> { glyph = "✕"; gc = tc = RED; text = e.text(); }
                case "errand" -> { glyph = "●"; gc = PINK; tc = TEXT; text = cap(e.text()); }
                case "routine" -> { glyph = "▶"; gc = PINK; tc = TEXT; text = cap(e.text()); }
                case "path" -> { glyph = "»"; gc = tc = GREY; text = cap(e.text()); }
                default -> { glyph = "·"; gc = tc = GREY; text = e.text(); }
            }
            Runnable toggle = starter ? () -> {
                if (!open.remove(group)) open.add(group);
            } : null;
            String time = starter ? (opened ? "▾ " : "▸ ") + e.clock() : "";
            if (show && !e.text().isEmpty() && font.width(text) > w - TIME_W - (indent + 1) * INDENT) {
                // opened: the whole text, wrapped
                List<FormattedCharSequence> lines = font.split(Component.literal(text), Math.max(40, w - TIME_W - (indent + 1) * INDENT));
                for (int i = 0; i < lines.size(); i++) {
                    out.add(new Row(indent, i == 0 ? glyph : " ", gc, lines.get(i), tc, "", 0, i == 0 ? time : "", i == 0 ? toggle : null, List.of(), 0)); // " ": under the text
                }
            } else {
                out.add(new Row(indent, glyph, gc, FormattedCharSequence.forward(text, net.minecraft.network.chat.Style.EMPTY), tc, "", 0, time, toggle, List.of(), 0));
            }
            if (e.kind().equals("guard") && !e.note().isEmpty()) wrapInto(out, e.note(), GREY, indent + 1, w - TIME_W, List.of(), 0, 0);
            if (show && !e.raw().isEmpty()) wrapInto(out, e.raw(), DIM, indent + 1, w - TIME_W, List.of(), 0, 0);
            if (show && e.full()) {
                long seq = e.seq();
                out.add(new Row(indent + 1, "", 0, Component.translatable("maidbrain.screen.mind.full").withStyle(st -> st.withUnderlined(true)).getVisualOrderText(),
                        LAV, "", 0, "", () -> {
                    fullSeq = seq;
                    scroll = 0;
                    if (maid != null) PacketDistributor.sendToServer(new Payloads.MindFullRequest(maid, seq));
                }, List.of(), 0));
            }
    }

    void fullRows(List<Row> out, int w) {
        out.add(new Row(0, "◂", LAV, Component.translatable("maidbrain.screen.mind.back").getVisualOrderText(), LAV, "", 0, "", () -> {
            fullSeq = 0;
            scroll = 0;
        }, List.of(), 0));
        Payloads.MindFull f = ClientState.mindFull;
        if (f == null || f.seq() != fullSeq || maid == null || !maid.equals(f.maid())) {
            out.add(plain(Component.translatable("maidbrain.screen.mind.full_loading").getString(), DIM));
        } else if (f.text().isEmpty()) {
            wrapInto(out, Component.translatable("maidbrain.screen.mind.full_gone").getString(), DIM, 0, w, List.of(), 0, 0);
        } else {
            for (String para : f.text().split("\n", -1)) {
                if (para.isEmpty()) {
                    out.add(plain("", GREY));
                    continue;
                }
                int colour = para.startsWith("[") ? AMBER : para.startsWith("→ ") ? CYAN : GREY;
                wrapInto(out, para, colour, 0, w, List.of(), 0, 0);
            }
        }
    }

    static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // --- input -------------------------------------------------------------------------------------------------------

    /** A click in the box: the header's parts, or a row that does something. */
    boolean click(double mx, double my, int x, int top, int w, int bottom) {
        int[] h = header(x, w);
        if (my >= top && my < top + LINE) {
            if (mx >= h[0] && mx < h[1]) setView(View.PLAN);
            else if (mx >= h[2] && mx < h[3]) setView(View.TRACE);
            else if (mx >= h[4] && mx < h[5]) details = !details;
            return true;
        }
        int areaTop = top + LINE + 4;
        if (my < areaTop || my >= bottom) return false;
        int visible = Math.max(1, (bottom - areaTop) / LINE);
        int first = view == View.TRACE && fullSeq == 0 ? Math.max(0, rows.size() - visible - scroll) : scroll;
        int i = first + (int) ((my - areaTop) / LINE);
        if (i >= 0 && i < rows.size() && rows.get(i).click() != null) {
            rows.get(i).click().run();
            builtVersion = -1;
            return true;
        }
        return false;
    }

    void setView(View v) {
        if (view != v) scroll = 0;
        view = v;
        fullSeq = 0;
    }

    void scroll(double sy) {
        int step = (int) Math.signum(sy) * 3;
        scroll = Math.max(0, view == View.TRACE && fullSeq == 0 ? scroll + step : scroll - step);
    }

    /** The rows as text (for the client test): time, glyph, text and note. */
    List<String> rowsText() {
        List<String> out = new ArrayList<>();
        for (Row r : rows) {
            StringBuilder b = new StringBuilder();
            r.text().accept((i, st, cp) -> {
                b.appendCodePoint(cp);
                return true;
            });
            out.add((r.time().isEmpty() ? "" : r.time() + " ") + "  ".repeat(r.indent()) + (r.glyph().isEmpty() ? "" : r.glyph() + " ") + b
                    + (r.note().isEmpty() ? "" : "  | " + r.note()));
        }
        return out;
    }
}
