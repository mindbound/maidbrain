package local.maidbrain.client;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import local.maidbrain.net.RoutinePayloads;
import local.maidbrain.net.RoutinePayloads.Act;
import local.maidbrain.routine.Checker;
import local.maidbrain.routine.Grid;
import local.maidbrain.routine.Interp;
import local.maidbrain.routine.Layout;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Render;
import local.maidbrain.routine.Spec;
import local.maidbrain.world.Places;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The routine editor (0.17.0, section 6 of the build tab): the household's routines on the left; in the middle the
 * routine on her grid (5 to 9 cells a side by her favorability), or its JSON; on the right the palette and the selected
 * piece's settings; below, what the checks say and the buttons. Pieces join by being next to each other, side to side,
 * as in Psi; the same checks as the server's run as you work, and saving goes through the server, which checks again.
 * While she runs the routine shown, the piece she's on is lit.
 */
public final class RoutineScreen extends Screen {
    // ---- the look (the console's panel; the grid as in the pixel sheet's style A) ----
    static final int PANEL = 0xE0181420, EDGE = 0xFF6A5070, TITLE = 0xFFE0C0E8, TEXT = 0xFFE6E6EE, GREY = 0xFFA8A8BC, DIM = 0xFF8A8AA0,
            RED = 0xFFFF6464, AMBER = 0xFFFFC860, GREEN = 0xFF7FD38A, PINK = 0xFFFF9FD0, BOX = 0x60000000;
    static final int GRID_BG = 0xFF2B2B2B, GRID_LINE = 0xFF3E3E3E, PIECE = 0xFF1C1C1C, FLOW = 0xFFF7A400, VALUE = 0xFFAAAAAA,
            LIVE = 0xFFFFD25A, SELECT = 0xFFFFFFFF;
    static final int CELL = 18, LEFT_W = 130, RIGHT_W = 140, ROW = 11, SLOT = 19, UNDO_MAX = 50;
    /** 0.17.2: the panel grows with the screen up to this (GUI units: 1920 × 1080 at GUI scale 2 is 960 × 540). */
    static final int MAX_W = 900, MAX_H = 520, WIDE = 760;
    /** The list's and the palette's widths: wider on a wide panel. */
    int leftW = LEFT_W, rightW = RIGHT_W;
    static final int UP = 0, RIGHT = 1, DOWN = 2, LEFT = 3;
    static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};
    static final String[] ARROWS = {"↑", "→", "↓", "←"};

    final UUID maid;
    final Component maidName;
    @Nullable
    final Screen parent;

    // ---- the routine on the board ----
    int grid = 5;
    Grid board = new Grid();
    /** What a constant is meant to be when nothing it feeds says so yet: "number", "hours", "text", "place", "items", "task". */
    final Map<Grid.Piece, String> hints = new IdentityHashMap<>();
    /** The routine shown, as it's saved ("" for a new one), and whether the board differs from it. */
    String loaded = "";
    boolean dirty, awaitingText;
    final Deque<Snapshot> undo = new ArrayDeque<>();
    /** 0.26.3: what the routine takes, as loaded, as the JSON view last had it, or as typed with no piece picked. */
    List<Program.Take> takes = new ArrayList<>();
    /** 0.26.3: what's wrong in what was typed for takes. */
    List<Problem> takesProblems = List.of();
    /** 0.26.0: the routine's notes, as loaded or as the JSON view last had them (the grid has no piece for them). */
    @Nullable
    Program.Notes notes;

    record Snapshot(Map<Long, Grid.Piece> cells, Map<Grid.Piece, String> hints, String name, List<Program.Take> takes) {}

    // ---- what the checks found ----
    @Nullable
    Program read;
    List<Problem> problems = List.of();
    List<Problem> jsonProblems = List.of(); // 0.17.4: what the JSON view's text has wrong, until it changes
    final Map<Long, Boolean> marks = new HashMap<>(); // cell → error (true) or warning (false)
    final Map<Long, Object> nodes = new HashMap<>(); // cell → the program's step, value or the program (Start)
    String serverText = "";
    boolean serverOk;
    long serverAt;
    @Nullable
    Act pending;

    // ---- widgets and layout ----
    EditBox nameBox, searchBox, valueBox, maxBox;
    /** 0.21.6: Mark place's keep: this run, days, until gone. */
    Button keepB;
    JsonBox jsonBox; // 0.17.3: in colour
    boolean jsonView;
    Button gridTab, jsonTab, checkB, saveB, runB, taskB, stopB, newB, copyB, deleteB, importB, exportB, historyB, turnB, boolB;
    /** 0.26.4: Share (to the shared folder), and the list's view: the household's routines or the shared ones. */
    Button shareB, sharedB;
    /** 0.26.4: the list shows the shared folder's routines (a click imports one) instead of the household's. */
    boolean sharedView, importingShared;
    final Button[] sideB = new Button[4];
    int px, py, pw, ph, lx, ly, lw, lh, mx0, mw, gx, gy, cs, gridAreaH, rx, ry, rw, paletteTop, paletteH, settingsTop, statusY;
    int listScroll, paletteScroll;
    long deleteArmed;

    // ---- the mouse ----
    @Nullable
    Long selected;
    @Nullable
    Entry held;
    @Nullable
    Long dragFrom;
    boolean dragged;
    List<String> suggestions = List.of();
    int suggestTop;
    /** 0.17.7: an item constant's list (every item, or those matching what's typed), the first one shown, how many rows fit. */
    List<local.maidbrain.world.ItemIndex.Entry> itemList = List.of();
    /** 0.26.4 (the user's suggestion): her tasks with their icons, for a task piece, in the item list's place. */
    List<RoutinePayloads.Task> taskList = List.of();
    int itemScroll, itemRows;
    static final int ITEM_ROW = 18;

    public RoutineScreen(UUID maid, Component maidName, @Nullable Screen parent) {
        super(Component.translatable("maidbrain.routines.title", maidName));
        this.maid = maid;
        this.maidName = maidName;
        this.parent = parent;
    }

    // =================================================================================================================
    // the palette

    /** A piece in the palette: its group, name, glyph, how to make one, and (constants) what it's meant to be. */
    record Entry(String group, String name, String glyph, Supplier<Grid.Piece> make, String hint, String says) {}

    static final List<Entry> PALETTE = new ArrayList<>();

    static Grid.Piece piece(String type, String name, String[] sides) {
        Grid.Piece p = new Grid.Piece(type, name);
        p.sides = sides.clone();
        return p;
    }

    static {
        PALETTE.add(new Entry("control", "Start", "Start", () -> piece(Grid.START, Grid.START, Spec.usualStartSides()), "", "where the routine begins; one per routine"));
        for (Spec.StepSpec s : Spec.STEPS.values()) {
            if (s.action() || s.kind().equals("call")) continue; // 0.26.3: a Call is with the actions
            PALETTE.add(new Entry("control", s.name(), s.name(), () -> piece(Grid.STEP, s.kind(), Spec.usualSides(s.kind())), "", says(s)));
            if (s.kind().equals("if")) PALETTE.add(new Entry("control", "Else", "Else", () -> piece(Grid.ELSE, Grid.ELSE, Spec.usualElseSides()), "",
                    "below an If or a Try: runs its body when the If's condition was false, or a step in the Try failed"));
        }
        for (Spec.StepSpec s : Spec.STEPS.values()) {
            if (!s.action()) continue;
            PALETTE.add(new Entry("action", s.name(), s.name(), () -> piece(Grid.STEP, s.kind(), Spec.usualSides(s.kind())), "", says(s)));
            if (s.kind().equals("work_as")) PALETTE.add(new Entry("action", "Until", "Until", () -> piece(Grid.UNTIL, Grid.UNTIL, Spec.usualUntilSides()), "",
                    "right after a Work as: her work ends when its condition holds, or when its hours are up")); // 0.26.0
        }
        PALETTE.add(new Entry("action", "Call", "Call", () -> piece(Grid.STEP, "call", Spec.usualSides("call")), "", // 0.26.3
                "runs another of the household's routines here, as if its steps were written in its place: the routine in its settings, a side for each value it takes"));
        PALETTE.add(constant("Number", "Number", 1.0, "number", "a number"));
        PALETTE.add(constant("Hours", "Hours", 1.0, "hours", "game hours (1 hour is 50 seconds); ½ is half an hour"));
        PALETTE.add(constant("Text", "Text", "", "text", "text for a Report or a Note"));
        PALETTE.add(constant("Place", "Place", "", "place", "one of the household's places"));
        PALETTE.add(new Entry("value", "Item", "Item", () -> { // 0.17.8: how many comes from a number piece on its count side
            Grid.Piece p = piece(Grid.VALUE, Grid.ITEM, Spec.usualItemSides(true));
            p.value = "";
            return p;
        }, "items", "an item; a number on its count side says how many (none: all of it); \"all\" or \"taken\" for Store"));
        PALETTE.add(constant("Task", "Work as", "", "task", "one of her tasks, for Work as"));
        PALETTE.add(new Entry("value", "Arg", "Arg", () -> { // 0.26.3
            Grid.Piece p = piece(Grid.VALUE, Grid.ARG, Spec.usualValueSides(0));
            p.value = "";
            return p;
        }, "arg", "a value this routine takes, by its name: what the routine that calls it gave (what it takes is set with no piece picked)"));
        PALETTE.add(constant("True", "True", Boolean.TRUE, "", "true"));
        PALETTE.add(constant("False", "False", Boolean.FALSE, "", "false"));
        for (Spec.Fn f : Spec.SENSORS.values()) {
            PALETTE.add(new Entry("sensor", f.name().replace('_', ' '), RoutineIcons.fn(f.name()),
                    () -> piece(Grid.VALUE, f.name(), Spec.usualValueSides(f.args().size())), "", f.says()));
        }
        for (Spec.Fn f : Spec.OPS.values()) {
            PALETTE.add(new Entry("operator", f.name(), RoutineIcons.fn(f.name()), () -> piece(Grid.VALUE, f.name(), Spec.usualValueSides(f.min())), "", f.says()));
        }
        PALETTE.add(new Entry("wire", "Connector", "Connector", () -> piece(Grid.CONNECTOR, Grid.CONNECTOR, new String[]{null, Grid.WIRE, null, Grid.WIRE}), "",
                "carries a wire on through its cell"));
        PALETTE.add(new Entry("wire", "Connector (turn)", "Connector (turn)",
                () -> piece(Grid.CONNECTOR, Grid.CONNECTOR, new String[]{null, null, Grid.WIRE, Grid.WIRE}), "", "carries a wire round a corner"));
        PALETTE.add(new Entry("wire", "Crossing", "Crossing", // 0.26.4
                () -> piece(Grid.CONNECTOR, Grid.CONNECTOR, new String[]{Grid.WIRE, Grid.WIRE, Grid.WIRE, Grid.WIRE}), "",
                "two wires straight across each other: up to down, and left to right"));
    }

    static Entry constant(String name, String glyph, Object value, String hint, String says) {
        return new Entry("value", name, glyph, () -> {
            Grid.Piece p = piece(Grid.VALUE, "const", Spec.usualValueSides(0));
            p.value = value;
            return p;
        }, hint, says);
    }

    static String says(Spec.StepSpec s) {
        switch (s.kind()) { // 0.26.3: Stop and Return, side by side (the lead's lines)
            case "stop" -> {
                return "the run ends here, also when another routine called this one";
            }
            case "return" -> {
                return "this routine ends here; if another called it, that one goes on after the Call";
            }
            default -> {
            }
        }
        StringBuilder b = new StringBuilder();
        for (Spec.Param p : s.params()) {
            if (!Spec.onSide(s.kind(), p.key())) continue;
            b.append(b.isEmpty() ? "takes " : ", ").append(p.key()).append(" (").append(p.type().says).append(p.required() ? "" : ", optional").append(")");
        }
        return b.isEmpty() ? (s.action() ? "an action" : "") : b.toString();
    }

    List<Entry> palette() {
        String q = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return PALETTE;
        List<Entry> out = new ArrayList<>();
        for (Entry e : PALETTE) if (e.name.toLowerCase(Locale.ROOT).contains(q) || e.says.toLowerCase(Locale.ROOT).contains(q) || e.group.contains(q)) out.add(e);
        return out;
    }

    // =================================================================================================================
    // opening, layout, widgets

    @Override
    protected void init() {
        // 0.17.2: built again on a resize (F11, the GUI scale): what was typed stays
        String keepName = nameBox == null ? null : nameBox.getValue();
        String keepJson = jsonBox == null ? null : jsonBox.getValue();
        String keepSearch = searchBox == null ? null : searchBox.getValue();
        pw = Math.min(width - 12, MAX_W);
        ph = Math.min(height - 12, MAX_H);
        leftW = pw >= WIDE ? 160 : LEFT_W;
        rightW = pw >= WIDE ? 180 : RIGHT_W;
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        lx = px + 6;
        ly = py + 20;
        lw = leftW - 6;
        lh = ph - 20 - 72; // 0.26.4: a third row of buttons
        rw = rightW - 8;
        rx = px + pw - rightW + 2;
        ry = py + 20;
        mx0 = px + leftW + 4;
        mw = rx - 6 - mx0;
        statusY = py + ph - 36;
        int top = py + 20 + 18;
        gridAreaH = statusY - 6 - top;
        layoutGrid();

        nameBox = addRenderableWidget(new EditBox(font, mx0, py + 20, Math.max(60, mw - 92), 14, Component.translatable("maidbrain.routines.name")));
        nameBox.setMaxLength(64);
        nameBox.setHint(Component.translatable("maidbrain.routines.name").withStyle(s -> s.withColor(DIM)));
        if (keepName != null) nameBox.setValue(keepName);
        nameBox.setResponder(s -> changed(false));
        gridTab = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.grid"), b -> showJson(false))
                .bounds(mx0 + mw - 88, py + 19, 42, 16).build());
        jsonTab = addRenderableWidget(Button.builder(Component.literal("JSON"), b -> showJson(true)).bounds(mx0 + mw - 44, py + 19, 44, 16).build());
        jsonBox = addRenderableWidget(new JsonBox(font, mx0, top, mw, gridAreaH - 12, Component.translatable("maidbrain.routines.json_hint"),
                Component.literal("JSON")));
        jsonBox.setCharacterLimit(RoutinePayloads.MAX_JSON);
        if (keepJson != null) jsonBox.setValue(keepJson);
        jsonBox.setValueListener(t -> { // 0.17.3: the marks go when the text changes (0.17.4: and what they said)
            jsonBox.setError(null);
            jsonProblems = List.of();
        });
        jsonBox.visible = jsonView;

        int bw = (mw - 4 * 3) / 5, by = statusY + 14;
        checkB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.check"), b -> {
            if (jsonView) checkJson(); // 0.17.4: the JSON view checks its text
            else check(true);
        }).bounds(mx0, by, bw, 18).build());
        saveB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.save"), b -> save(null)).bounds(mx0 + (bw + 3), by, bw, 18).build());
        runB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.run"), b -> act(Act.RUN_ONCE)).bounds(mx0 + 2 * (bw + 3), by, bw, 18).build());
        taskB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.task"), b -> act(Act.MAKE_TASK)).bounds(mx0 + 3 * (bw + 3), by, bw, 18).build());
        stopB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.stop"), b -> act(Act.STOP)).bounds(mx0 + 4 * (bw + 3), by, mw - 4 * (bw + 3), 18).build());

        int lb = (lw - 4) / 3, lby = py + ph - 66;
        newB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.new"), b -> newRoutine()).bounds(lx, lby, lb, 18).build());
        copyB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.copy"), b -> act(Act.COPY)).bounds(lx + lb + 2, lby, lb, 18).build());
        deleteB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.delete"), b -> delete()).bounds(lx + 2 * (lb + 2), lby, lw - 2 * (lb + 2), 18).build());
        importB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.import"), b -> importClipboard()).bounds(lx, lby + 20, lb, 18).build());
        exportB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.export"), b -> exportClipboard()).bounds(lx + lb + 2, lby + 20, lb, 18).build());
        historyB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.history"), b -> openHistory()).bounds(lx + 2 * (lb + 2), lby + 20, lw - 2 * (lb + 2), 18).build());
        int hb = (lw - 2) / 2; // 0.26.4: sharing between worlds
        shareB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.share"), b -> act(Act.SHARE)).bounds(lx, lby + 40, hb, 18).build());
        shareB.setTooltip(Tooltip.create(Component.translatable("maidbrain.routines.share.tooltip")));
        sharedB = addRenderableWidget(Button.builder(Component.empty(), b -> {
            sharedView = !sharedView;
            listScroll = 0;
            updateWidgets();
        }).bounds(lx + hb + 2, lby + 40, lw - hb - 2, 18).build());

        searchBox = addRenderableWidget(new EditBox(font, rx, ry, rw, 14, Component.translatable("maidbrain.routines.search")));
        searchBox.setHint(Component.translatable("maidbrain.routines.search").withStyle(s -> s.withColor(DIM)));
        if (keepSearch != null) searchBox.setValue(keepSearch);
        searchBox.setResponder(s -> paletteScroll = 0);
        paletteTop = ry + 18;
        paletteH = Math.max(SLOT * 3, (ph - 20 - 18) / 2 - 8);
        settingsTop = paletteTop + paletteH + 6;
        valueBox = addRenderableWidget(new EditBox(font, rx, settingsTop + 12, rw, 14, Component.translatable("maidbrain.routines.value")));
        valueBox.setMaxLength(256);
        valueBox.setResponder(this::valueEdited);
        local.maidbrain.world.ItemIndex.get(); // 0.17.7: built once (in single player usually already, by the server)
        boolB = addRenderableWidget(Button.builder(Component.literal("true"), b -> toggleBool()).bounds(rx, settingsTop + 11, 50, 16).build());
        maxBox = addRenderableWidget(new EditBox(font, rx + 60, settingsTop + 12, 40, 14, Component.translatable("maidbrain.routines.max")));
        maxBox.setMaxLength(4);
        maxBox.setResponder(s -> maxEdited());
        keepB = addRenderableWidget(Button.builder(Component.empty(), b -> cycleKeep()).bounds(rx + 40, settingsTop + 11, 70, 16).build());
        for (int i = 0; i < 4; i++) {
            final int side = i;
            sideB[i] = addRenderableWidget(Button.builder(Component.empty(), b -> cycleSide(side)).bounds(rx, 0, rw / 2 - 1, 14).build());
        }
        turnB = addRenderableWidget(Button.builder(Component.translatable("maidbrain.routines.turn"), b -> turnSelected()).bounds(rx, 0, rw, 14).build());

        if (RoutineClient.state != null && RoutineClient.state.maid().equals(maid)) onState(RoutineClient.state);
        PacketDistributor.sendToServer(new RoutinePayloads.Open(maid));
        check(false);
        updateWidgets();
    }

    void layoutGrid() {
        int zoom = Math.max(1, Math.min(2, Math.min(mw / (CELL * grid), gridAreaH / (CELL * grid))));
        cs = CELL * zoom;
        int top = py + 20 + 18;
        gx = mx0 + Math.max(0, (mw - cs * grid) / 2);
        gy = top + Math.max(0, (gridAreaH - cs * grid) / 2);
    }

    @Override
    public void removed() {
        PacketDistributor.sendToServer(new RoutinePayloads.Close());
        super.removed();
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // =================================================================================================================
    // from the server

    void onState(RoutinePayloads.State s) {
        if (!s.maid().equals(maid)) return;
        boolean first = grid != s.grid() || (loaded.isEmpty() && board.cells.isEmpty() && !awaitingText);
        if (grid != s.grid()) {
            grid = s.grid();
            layoutGrid();
        }
        if (first && loaded.isEmpty() && board.cells.isEmpty()) {
            String pick = !s.taskRoutine().isEmpty() ? s.taskRoutine() : s.routines().isEmpty() ? "" : s.routines().getFirst().name();
            if (!pick.isEmpty()) open(pick);
            else newRoutine();
        }
        check(false);
        updateWidgets();
    }

    void onText(RoutinePayloads.Text t) {
        if (!t.maid().equals(maid)) return;
        awaitingText = false;
        ProgramJson.Read r = ProgramJson.read(t.json());
        if (r.program() == null) {
            showServer(false, Component.translatable("maidbrain.routines.unreadable", t.name()).getString());
            return;
        }
        Program p = r.program();
        boolean fits = p.laidOut() && Layout.fits(p, grid);
        if (!fits) fits = Layout.fit(p, grid);
        notes = p.notes; // 0.26.0: kept through every edit of the grid
        takes = new ArrayList<>(p.takes); // 0.26.3
        takesProblems = List.of();
        loaded = t.unsaved() ? "" : t.name(); // 0.26.6: a refused shared import, opened as a new routine to be put right
        nameBox.setValue(t.name());
        undo.clear();
        hints.clear();
        selected = null;
        if (fits) {
            board = Grid.of(p);
            dirty = false;
            showJson(false);
        } else {
            board = new Grid();
            p.clearLayout();
            jsonBox.setValue(ProgramJson.write(p));
            jsonView = true;
            dirty = false;
            showServer(false, Component.translatable("maidbrain.routines.too_big", grid, grid).getString());
        }
        if (t.unsaved()) { // 0.26.6: back from the shared list to the editor, with it unsaved
            dirty = true;
            sharedView = false;
        }
        check(false);
        updateWidgets();
    }

    void onResult(RoutinePayloads.Result r) {
        if (!r.maid().equals(maid)) return;
        showServer(r.ok(), r.text());
        if (importingShared) { // 0.26.4: imported from the shared folder: back to the household, the import shown
            importingShared = false;
            if (r.ok()) {
                sharedView = false;
                if (!r.name().isEmpty()) { // 0.26.5: also when it's the routine shown, now in its next version
                    open(r.name());
                    updateWidgets();
                    return;
                }
            }
        }
        Act then = pending;
        pending = null;
        if (r.ok() && !r.name().isEmpty() && !Objects.equals(r.name(), loaded) && (then == null || then == Act.COPY || then == Act.APPLY)) {
            open(r.name()); // a copy, an import: show it
        } else if (r.ok() && then == Act.APPLY) { // 0.17.3: an earlier version is in use again: show it
            open(r.name());
        } else if (then == Act.APPLY) {
            // not applied (the server says why); nothing to do
        } else if (r.ok() && then != null) {
            loaded = r.name();
            dirty = false;
            PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, loaded, then, ""));
        } else if (r.ok() && !r.name().isEmpty()) {
            loaded = r.name();
            dirty = false;
        } else if (r.ok() && r.name().isEmpty() && r.text().startsWith("Deleted")) {
            loaded = "";
            board = new Grid();
            newRoutine();
        }
        updateWidgets();
    }

    void showServer(boolean ok, String text) {
        serverText = text;
        serverOk = ok;
        serverAt = System.currentTimeMillis();
    }

    // =================================================================================================================
    // the list and its buttons

    void open(String name) {
        if (minecraft == null) return;
        awaitingText = true;
        PacketDistributor.sendToServer(new RoutinePayloads.Get(maid, name));
    }

    void newRoutine() {
        Grid g = new Grid();
        g.put(0, Math.min(1, grid - 1), piece(Grid.START, Grid.START, Spec.usualStartSides()));
        board = g;
        notes = null;
        takes = new ArrayList<>(); // 0.26.3
        takesProblems = List.of();
        hints.clear();
        undo.clear();
        loaded = "";
        selected = null;
        nameBox.setValue(freeName(Component.translatable("maidbrain.routines.new_name").getString()));
        dirty = true;
        showJson(false);
        check(false);
        updateWidgets();
    }

    String freeName(String base) {
        RoutinePayloads.State s = RoutineClient.state;
        if (s == null) return base;
        String n = base;
        for (int i = 2; i < 1000; i++) {
            final String c = n;
            if (s.routines().stream().noneMatch(r -> r.name().equalsIgnoreCase(c))) return n;
            n = base + " " + i;
        }
        return n;
    }

    void delete() {
        if (loaded.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now > deleteArmed) {
            deleteArmed = now + 3000;
            deleteB.setMessage(Component.translatable("maidbrain.routines.delete_sure"));
            return;
        }
        deleteArmed = 0;
        deleteB.setMessage(Component.translatable("maidbrain.routines.delete"));
        PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, loaded, Act.DELETE, ""));
    }

    void importClipboard() {
        if (minecraft == null) return;
        String text = minecraft.keyboardHandler.getClipboard();
        if (text == null || text.isBlank()) {
            showServer(false, Component.translatable("maidbrain.routines.clipboard_empty").getString());
            return;
        }
        PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, "", Act.IMPORT, text.length() > RoutinePayloads.MAX_JSON ? text.substring(0, RoutinePayloads.MAX_JSON) : text));
    }

    void exportClipboard() {
        if (minecraft == null) return;
        String json = currentJson(true);
        if (json == null) return;
        minecraft.keyboardHandler.setClipboard(json);
        showServer(true, Component.translatable("maidbrain.routines.exported").getString());
    }

    /** 0.17.3: the History screen for the routine shown (in place of Revert). */
    void openHistory() {
        if (loaded.isEmpty() || minecraft == null) return;
        minecraft.setScreen(new HistoryScreen(this, maid, loaded));
    }

    /** 0.17.3: from the History screen: version {@code n} saved again as the newest, then shown. */
    void applyVersion(int n) {
        if (loaded.isEmpty()) return;
        pending = Act.APPLY;
        PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, loaded, Act.APPLY, String.valueOf(n)));
    }

    /** Runs, makes her routine, copies, stops: saving first when the board has changes. */
    void act(Act a) {
        if (a == Act.STOP) {
            PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, loaded, a, ""));
            return;
        }
        if (a == Act.COPY) {
            if (loaded.isEmpty()) return;
            pending = a;
            PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, loaded, a, ""));
            return;
        }
        if (dirty || loaded.isEmpty() || !loaded.equals(nameBox.getValue().trim())) save(a);
        else PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, loaded, a, ""));
    }

    void save(@Nullable Act then) {
        if (jsonView && !applyJson()) return;
        String json = currentJson(true);
        if (json == null) return;
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) {
            showServer(false, Component.translatable("maidbrain.routines.need_name").getString());
            return;
        }
        pending = then;
        PacketDistributor.sendToServer(new RoutinePayloads.Save(maid, loaded, name, json));
    }

    /** The routine on the board as JSON (with its cells, or without); null with a message when it can't be read. */
    @Nullable
    String currentJson(boolean cells) {
        if (jsonView) {
            ProgramJson.Read r = ProgramJson.read(jsonBox.getValue());
            if (jsonProblems(r)) return null; // 0.17.4: also for a part it doesn't know, which was dropped
            r.program().name = nameBox.getValue().trim();
            return ProgramJson.write(r.program());
        }
        check(false);
        if (read == null) {
            showServer(false, Component.translatable("maidbrain.routines.no_start").getString());
            return null;
        }
        read.name = nameBox.getValue().trim();
        if (!cells) {
            Program copy = ProgramJson.read(ProgramJson.write(read)).program();
            if (copy == null) return null;
            copy.clearLayout();
            return ProgramJson.write(copy);
        }
        return ProgramJson.write(read);
    }

    // =================================================================================================================
    // Grid and JSON

    void showJson(boolean json) {
        if (json == jsonView) {
            updateWidgets();
            return;
        }
        if (json) {
            String text = currentJson(false);
            if (text == null) return;
            jsonBox.setValue(text);
            jsonView = true;
        } else {
            if (!applyJson()) return;
            jsonView = false;
        }
        updateWidgets();
    }

    /** From the JSON view to the board: the same program keeps its cells; a changed one is laid out again. */
    boolean applyJson() {
        if (!jsonView) return true;
        ProgramJson.Read r = ProgramJson.read(jsonBox.getValue());
        if (jsonProblems(r)) return false;
        Program p = r.program();
        if (p.name != null && !p.name.isBlank() && !p.name.equals(nameBox.getValue().trim())) nameBox.setValue(p.name);
        notes = p.notes; // 0.26.0: as the JSON view has them
        takes = new ArrayList<>(p.takes); // 0.26.3
        takesProblems = List.of();
        String now = noLayout(p);
        String before = read == null ? "" : noLayout(read);
        if (!now.equals(before) || board.cells.isEmpty()) {
            // 0.17.4: only values changed (a number, a place, an item): your layout stays, as for her changes
            boolean had = read != null && !board.cells.isEmpty() && read.laidOut();
            if (had && Program.sameShape(read, p)) Program.copyLayout(read, p);
            else if (had && local.maidbrain.routine.LayoutKeep.keep(read, p, grid)) { // 0.26.4: steps added or removed: the rest stays
                showServer(true, Component.translatable("maidbrain.routines.layout_kept").getString());
            } else if (!Layout.fit(p, grid)) {
                int[] sz = Layout.size(p);
                showServer(false, Component.translatable("maidbrain.routines.too_big_size", sz[0], sz[1], grid, grid).getString());
                return false;
            } else if (had) showServer(true, Component.translatable("maidbrain.routines.relaid").getString());
            snapshot();
            board = Grid.of(p);
            hints.clear();
            selected = null;
            dirty = true;
        }
        jsonView = false;
        check(false);
        return true;
    }

    /**
     * 0.17.4: what the reader found wrong in the JSON view's text, kept in the status line (all of it on hover) with
     * each place marked, until the text changes; false when it reads without errors.
     */
    boolean jsonProblems(ProgramJson.Read r) {
        String text = jsonBox.getValue();
        if (r.program() == null) {
            jsonProblems = r.problems().isEmpty() ? List.of(Problem.error("", "It can't be read.", null)) : List.copyOf(r.problems());
            jsonBox.setError(local.maidbrain.routine.JsonTokens.error(text)); // 0.17.3: where it goes wrong
        } else {
            List<Problem> errors = r.problems().stream().filter(Problem::error).toList();
            if (errors.isEmpty()) return false;
            jsonProblems = errors;
            jsonBox.setErrors(local.maidbrain.routine.JsonTokens.marks(text, errors));
        }
        serverAt = 0;
        return true;
    }

    /** 0.17.4: Check in the JSON view: the reader's checks on its text. */
    void checkJson() {
        ProgramJson.Read r = ProgramJson.read(jsonBox.getValue());
        if (!jsonProblems(r)) showServer(true, Component.translatable("maidbrain.routines.json_reads").getString());
    }

    static String noLayout(Program p) {
        Program copy = ProgramJson.read(ProgramJson.write(p)).program();
        if (copy == null) return "";
        copy.clearLayout();
        copy.name = "";
        return ProgramJson.write(copy);
    }

    // =================================================================================================================
    // the checks (the server's, with what the client knows of her world)

    Checker.Lookup lookup() {
        RoutinePayloads.State s = RoutineClient.state;
        List<String> places = s == null ? List.of() : s.places();
        List<RoutinePayloads.Task> tasks = s == null ? List.of() : s.tasks();
        int g = grid;
        return new Checker.Lookup() {
            @Override
            public String place(String name) {
                for (String p : places) if (Places.key(p).equals(Places.key(name))) return p;
                return null;
            }

            @Override
            public List<String> places() {
                return places;
            }

            @Override
            public boolean item(String name) {
                return itemFor(name) != null;
            }

            @Override
            public int itemClass(String name) {
                return local.maidbrain.world.ItemClass.size(name); // 0.26.2: item tags reach the client with the world
            }

            @Override
            public List<String> itemClasses() {
                return local.maidbrain.world.ItemClass.names();
            }

            @Override
            public String task(String name) {
                RoutinePayloads.Task t = taskFor(name);
                return t == null ? null : t.name();
            }

            @Override
            public List<String> tasks() {
                return tasks.stream().map(RoutinePayloads.Task::name).toList();
            }

            @Override
            public String taskProblem(String task) {
                return null;
            }

            @Override
            public boolean containersKnown(String place) {
                return true;
            }

            @Override
            public boolean seenAt(String item, String place) {
                return true;
            }

            @Override
            public int grid() {
                return g;
            }

            @Override
            @Nullable
            public List<Program.Take> routineTakes(String name) { // 0.26.3: the editor knows what each routine takes
                RoutinePayloads.Info i = name == null ? null : info(name.trim());
                return i == null ? null : i.takes();
            }

            @Override
            public List<String> routineNames() {
                return s == null ? List.of() : s.routines().stream().map(RoutinePayloads.Info::name).toList();
            }
        };
    }

    void check(boolean say) {
        marks.clear();
        nodes.clear();
        Grid.Read r = board.read(nameBox == null ? "" : nameBox.getValue().trim());
        List<Problem> ps = new ArrayList<>(r.problems());
        read = r.program();
        read.notes = notes; // 0.26.0: the grid has no piece for them
        read.takes.addAll(takes); // 0.26.3: nor for what it takes
        ps.addAll(takesProblems);
        boolean hasStart = board.cells.values().stream().anyMatch(p -> p.type.equals(Grid.START));
        if (!hasStart) read = null;
        if (read != null) {
            ps.addAll(Checker.check(read, lookup()));
            if (read.startAt != null) nodes.put(Grid.key(read.startAt[0], read.startAt[1]), read);
            for (Program.Step s : read.allSteps()) {
                if (s.at != null) nodes.put(Grid.key(s.at[0], s.at[1]), s);
                if (s.elseAt != null) nodes.put(Grid.key(s.elseAt[0], s.elseAt[1]), s);
                if (s.untilAt != null) nodes.put(Grid.key(s.untilAt[0], s.untilAt[1]), s);
                for (Program.Value top : s.params.values()) {
                    List<Program.Value> vs = new ArrayList<>();
                    Program.values(top, vs);
                    for (Program.Value v : vs) if (v.at != null) nodes.put(Grid.key(v.at[0], v.at[1]), v);
                }
            }
        }
        problems = ps;
        for (Problem q : ps) {
            Long k = cellOf(q);
            if (k == null) continue;
            if (q.error() || !marks.containsKey(k)) marks.put(k, q.error());
        }
        if (say) serverAt = 0;
    }

    /** The cell a problem is about. */
    @Nullable
    Long cellOf(Problem q) {
        Object n = q.node();
        if (n instanceof Grid.Piece gp) {
            for (Map.Entry<Long, Grid.Piece> e : board.cells.entrySet()) if (e.getValue() == gp) return e.getKey();
            return null;
        }
        if (n instanceof Program.Step s) {
            int[] at = q.path().endsWith("else") && s.elseAt != null ? s.elseAt : s.at;
            return at == null ? null : Grid.key(at[0], at[1]);
        }
        if (n instanceof Program.Value v && v.at != null) return Grid.key(v.at[0], v.at[1]);
        if (n instanceof Program p && p.startAt != null) return Grid.key(p.startAt[0], p.startAt[1]);
        return null;
    }

    // =================================================================================================================
    // editing

    void snapshot() {
        Map<Long, Grid.Piece> cells = new LinkedHashMap<>();
        Map<Grid.Piece, String> h = new IdentityHashMap<>();
        for (Map.Entry<Long, Grid.Piece> e : board.cells.entrySet()) {
            Grid.Piece c = e.getValue().copy();
            cells.put(e.getKey(), c);
            String hint = hints.get(e.getValue());
            if (hint != null) h.put(c, hint);
        }
        undo.push(new Snapshot(cells, h, nameBox.getValue(), List.copyOf(takes)));
        while (undo.size() > UNDO_MAX) undo.removeLast();
    }

    void undo() {
        Snapshot s = undo.poll();
        if (s == null) return;
        board = new Grid();
        board.cells.putAll(s.cells);
        hints.clear();
        hints.putAll(s.hints);
        takes = new ArrayList<>(s.takes); // 0.26.3
        takesProblems = List.of();
        selected = null;
        selectionChanged();
        changed(true);
    }

    void changed(boolean board) {
        dirty = true;
        if (board) serverAt = 0;
        check(false);
        updateWidgets();
    }

    boolean inGrid(int x, int y) {
        return x >= 0 && y >= 0 && x < grid && y < grid;
    }

    void place(int x, int y, Entry e) {
        if (!inGrid(x, y)) return;
        snapshot();
        Grid.Piece p = e.make.get();
        if (!e.hint.isEmpty()) hints.put(p, e.hint);
        if (p.type.equals(Grid.START)) { // one Start: a new one moves it
            board.cells.values().removeIf(q -> q.type.equals(Grid.START));
        }
        orient(x, y, p);
        board.put(x, y, p);
        selected = Grid.key(x, y);
        changed(true);
    }

    /** A new piece turns to what's next to it: a value's output to a free part, a step's flow in to a next or body side. */
    void orient(int x, int y, Grid.Piece p) {
        String want = p.type.equals(Grid.VALUE) ? "out" : p.type.equals(Grid.STEP) || p.type.equals(Grid.ELSE) || p.type.equals(Grid.UNTIL) ? "in" : null;
        if (want == null || p.side(want) < 0) return;
        for (int d = 0; d < 4; d++) {
            Grid.Piece n = board.at(x + DX[d], y + DY[d]);
            if (n == null) continue;
            String role = n.sides[(d + 2) % 4];
            if (role == null) continue;
            boolean fits = want.equals("out") ? isPart(n, role) : role.equals("next") || role.equals("body");
            if (!fits) continue;
            for (int k = 0; k < 4 && p.side(want) != d; k++) turn(p);
            return;
        }
    }

    static boolean isPart(Grid.Piece n, String role) {
        if (n.type.equals(Grid.VALUE)) return role.equals("1") || role.equals("2") || role.equals("3") || n.name.equals(Grid.ITEM) && role.equals("count");
        if (n.type.equals(Grid.UNTIL)) return role.equals("until"); // 0.26.0
        if (n.type.equals(Grid.STEP)) {
            if (n.name.equals("call")) return Spec.withName(role) != null; // 0.26.3
            Spec.StepSpec s = Spec.STEPS.get(n.name);
            return s != null && s.param(role) != null;
        }
        return false;
    }

    static void turn(Grid.Piece p) {
        String[] s = p.sides;
        p.sides = new String[]{s[3], s[0], s[1], s[2]};
    }

    void turnSelected() {
        Grid.Piece p = selectedPiece();
        if (p == null) return;
        snapshot();
        turn(p);
        changed(true);
    }

    void remove(int x, int y) {
        if (board.at(x, y) == null) return;
        snapshot();
        hints.remove(board.at(x, y));
        board.put(x, y, null);
        if (Objects.equals(selected, Grid.key(x, y))) selected = null;
        changed(true);
    }

    void move(long from, int x, int y) {
        Grid.Piece p = board.cells.get(from);
        if (p == null || !inGrid(x, y) || from == Grid.key(x, y)) return;
        snapshot();
        Grid.Piece there = board.at(x, y);
        board.cells.remove(from);
        if (there != null) board.put(Grid.x(from), Grid.y(from), there); // swap
        board.put(x, y, p);
        selected = Grid.key(x, y);
        changed(true);
    }

    @Nullable
    Grid.Piece selectedPiece() {
        return selected == null ? null : board.cells.get(selected);
    }

    /** The roles a side of this piece may have. */
    static List<String> roles(Grid.Piece p) {
        List<String> r = new ArrayList<>();
        r.add(null);
        switch (p.type) {
            case Grid.START -> r.add("next");
            case Grid.ELSE -> r.addAll(List.of("in", "body", "next"));
            case Grid.UNTIL -> r.addAll(List.of("in", "next", "until")); // 0.26.0
            case Grid.CONNECTOR -> r.add(Grid.WIRE);
            case Grid.STEP -> {
                r.addAll(List.of("in", "next"));
                Spec.StepSpec s = Spec.STEPS.get(p.name);
                if (s != null) {
                    if (s.hasBody()) r.add("body");
                    for (Spec.Param q : s.params()) if (Spec.onSide(s.kind(), q.key()) && !Spec.onUntil(s.kind(), q.key())) r.add(q.key());
                }
                if (p.name.equals("call")) { // 0.26.3: a side for each value the routine it calls takes
                    List<Program.Take> ts = takesOf(p.value);
                    if (ts != null) for (Program.Take t : ts) r.add(Program.WITH + t.name());
                    for (String role : p.sides) if (Spec.withName(role) != null && !r.contains(role)) r.add(role);
                }
            }
            default -> {
                r.add("out");
                if (p.name.equals(Grid.ARG)) break; // 0.26.3: a value it takes has no inputs
                if (p.name.equals(Grid.ITEM)) {
                    r.add("count");
                    break;
                }
                int max = p.name.equals("const") ? 0 : Spec.OPS.containsKey(p.name) ? Spec.OPS.get(p.name).max()
                        : Spec.SENSORS.containsKey(p.name) ? Spec.SENSORS.get(p.name).max() : 0;
                for (int i = 1; i <= max; i++) r.add(String.valueOf(i));
            }
        }
        return r;
    }

    void cycleSide(int side) {
        Grid.Piece p = selectedPiece();
        if (p == null) return;
        List<String> roles = roles(p);
        int i = roles.indexOf(p.sides[side]);
        for (int k = 1; k <= roles.size(); k++) {
            String next = roles.get((i + k) % roles.size());
            boolean used = false;
            for (int s = 0; s < 4; s++) if (s != side && next != null && next.equals(p.sides[s]) && !next.equals(Grid.WIRE)) used = true;
            if (!used) {
                snapshot();
                p.sides[side] = next;
                changed(true);
                return;
            }
        }
    }

    // ---- a constant's settings ----

    /** A piece whose value is set in its settings: a constant, or (0.17.8) an item piece. */
    static boolean settable(@Nullable Grid.Piece p) {
        return p != null && p.type.equals(Grid.VALUE) && (p.name.equals("const") || p.name.equals(Grid.ITEM) || p.name.equals(Grid.ARG));
    }

    /** 0.26.3: a Call piece (its routine is set in the value box). */
    static boolean callStep(@Nullable Grid.Piece p) {
        return p != null && p.type.equals(Grid.STEP) && p.name.equals("call");
    }

    /** 0.26.3: what the household's routine of this name takes, or null when the editor knows no such routine. */
    @Nullable
    static List<Program.Take> takesOf(@Nullable Object name) {
        RoutinePayloads.State s = RoutineClient.state;
        if (s == null || !(name instanceof String n) || n.isBlank()) return null;
        for (RoutinePayloads.Info i : s.routines()) if (i.name().equalsIgnoreCase(n.trim())) return i.takes();
        return null;
    }

    /**
     * 0.26.3: a Call's sides for what the routine it calls takes, in its order: what it no longer takes goes, what it takes
     * comes on a free side (up, down, left, right); the flow's sides stay.
     */
    static void sideCall(Grid.Piece p) {
        List<Program.Take> ts = takesOf(p.value);
        if (ts == null) return;
        java.util.Set<String> want = new java.util.LinkedHashSet<>();
        for (Program.Take t : ts) want.add(Program.WITH + t.name());
        for (int i = 0; i < 4; i++) if (Spec.withName(p.sides[i]) != null && !want.contains(p.sides[i]) || "routine".equals(p.sides[i])) p.sides[i] = null;
        for (String w : want) {
            if (p.side(w) >= 0) continue;
            for (int d : new int[]{0, 2, 3, 1}) {
                if (p.sides[d] == null) {
                    p.sides[d] = w;
                    break;
                }
            }
        }
    }

    /** What a constant is: what the part it feeds takes, else what it was made as. */
    String kindOf(long key, Grid.Piece p) {
        if (p.name.equals(Grid.ARG)) return "arg"; // 0.26.3
        if (p.name.equals(Grid.ITEM)) return feeds(Grid.x(key), Grid.y(key), p) == Spec.Type.ITEM ? "item" : "items";
        if (p.value instanceof Boolean) return "bool";
        Spec.Type t = feeds(Grid.x(key), Grid.y(key), p);
        if (t != null) switch (t) {
            case NUMBER -> {
                return isHoursPart(Grid.x(key), Grid.y(key), p) ? "hours" : "number";
            }
            case PLACE -> {
                return "place";
            }
            case TASK -> {
                return "task";
            }
            case ITEM -> {
                return "item";
            }
            case ITEMS -> {
                return p.value instanceof String ? "item" : "items";
            }
            case TEXT -> {
                return p.value instanceof Double ? "number" : "text";
            }
            default -> {
            }
        }
        String h = hints.get(p);
        if (h != null) return h;
        return p.value instanceof Double ? "number" : "text";
    }

    /** What the part this value's output goes into takes (through connectors), or null. */
    @Nullable
    Spec.Type feeds(int x, int y, Grid.Piece p) {
        int[] end = follow(x, y, p.side("out"));
        if (end == null) return null;
        Grid.Piece q = board.at(end[0], end[1]);
        String role = q == null ? null : q.sides[end[2]];
        if (q == null || role == null) return null;
        if (q.type.equals(Grid.STEP)) {
            if (q.name.equals("call") && Spec.withName(role) != null) { // 0.26.3: what the routine it calls takes
                List<Program.Take> ts = takesOf(q.value);
                if (ts != null) for (Program.Take t : ts) if (t.name().equals(Spec.withName(role))) return t.type();
                return null;
            }
            Spec.StepSpec s = Spec.STEPS.get(q.name);
            Spec.Param par = s == null ? null : s.param(role);
            return par == null ? null : par.type();
        }
        if (q.type.equals(Grid.VALUE) && q.name.equals(Grid.ITEM) && role.equals("count")) return Spec.Type.NUMBER;
        if (q.type.equals(Grid.UNTIL) && role.equals("until")) return Spec.Type.BOOL; // 0.26.0
        if (q.type.equals(Grid.VALUE) && role.matches("[123]")) {
            Spec.Fn f = Spec.OPS.containsKey(q.name) ? Spec.OPS.get(q.name) : Spec.SENSORS.get(q.name);
            return f == null ? null : f.arg(Integer.parseInt(role) - 1);
        }
        return null;
    }

    /** 0.17.8: the value piece giving into an item piece's count side (through connectors), or null. */
    @Nullable
    Grid.Piece countPiece(long key, Grid.Piece p) {
        int[] end = follow(Grid.x(key), Grid.y(key), p.side("count"));
        Grid.Piece q = end == null ? null : board.at(end[0], end[1]);
        return q != null && q.type.equals(Grid.VALUE) && "out".equals(q.sides[end[2]]) ? q : null;
    }

    boolean isHoursPart(int x, int y, Grid.Piece p) {
        int[] end = follow(x, y, p.side("out"));
        if (end == null) return false;
        Grid.Piece q = board.at(end[0], end[1]);
        return q != null && q.type.equals(Grid.STEP) && "hours".equals(q.sides[end[2]]);
    }

    /** Where a wire out of (x, y) by side d ends: {x, y, the side it comes in by}; null when it ends in an empty cell. */
    @Nullable
    int[] follow(int x, int y, int d) {
        if (d < 0) return null;
        for (int guard = 0; guard < 200; guard++) {
            int nx = x + DX[d], ny = y + DY[d];
            Grid.Piece q = board.at(nx, ny);
            if (q == null) return null;
            int in = (d + 2) % 4;
            if (!q.type.equals(Grid.CONNECTOR)) return new int[]{nx, ny, in};
            if (!Grid.WIRE.equals(q.sides[in])) return null;
            int other = Grid.through(q, in); // 0.26.4: straight across a crossing
            if (other < 0) return null;
            x = nx;
            y = ny;
            d = other;
        }
        return null;
    }

    boolean settingValue;

    void valueEdited(String s) {
        Grid.Piece p = selectedPiece();
        if (settingValue) return;
        if (p == null && !jsonView) { // 0.26.3: no piece picked: what the routine takes
            List<Problem> ps = new ArrayList<>();
            List<Program.Take> now = ProgramJson.takesText(s, ps);
            snapshotOnce();
            takes = new ArrayList<>(now);
            takesProblems = List.copyOf(ps);
            dirty = true;
            check(false);
            updateWidgets();
            return;
        }
        if (callStep(p)) { // 0.26.3: the routine a Call runs
            snapshotOnce();
            p.value = s.trim();
            sideCall(p);
            suggestions = suggest("routine", s);
            changed(true);
            return;
        }
        if (!settable(p)) return;
        String kind = kindOf(selected, p);
        snapshotOnce();
        switch (kind) {
            case "number", "hours" -> {
                Double d = parseNumber(s);
                if (d != null) p.value = d;
            }
            default -> p.value = s;
        }
        if (kind.equals("item") || kind.equals("items")) {
            suggestions = List.of();
            itemSpecials = specialsFor(s);
            itemList = local.maidbrain.world.ItemIndex.get().search(s);
            itemScroll = 0;
        } else if (kind.equals("task")) { // 0.26.4: her tasks with their icons, those that match what's typed
            suggestions = List.of();
            taskList = tasksFor(s);
            itemScroll = 0;
        } else {
            suggestions = suggest(kind, s);
        }
        changed(true);
    }

    /** 0.26.4: her tasks whose names hold what's typed (all of them for nothing, or for a task's exact name). */
    static List<RoutinePayloads.Task> tasksFor(String typed) {
        RoutinePayloads.State st = RoutineClient.state;
        if (st == null) return List.of();
        String q = typed.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty() || taskFor(typed) != null) return st.tasks();
        return st.tasks().stream().filter(t -> t.name().toLowerCase(Locale.ROOT).contains(q) || t.id().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    /** 0.26.4: the task list for a task piece just selected: all her tasks, from the one it holds. */
    void openTasks(String current) {
        taskList = tasksFor("");
        itemScroll = 0;
        RoutinePayloads.Task t = taskFor(current);
        if (t != null) itemScroll = Math.max(0, taskList.indexOf(t));
    }

    /** 0.26.4: the rows of the list below the pinned ones: items, or her tasks. */
    int listN() {
        return itemList.size() + taskList.size();
    }

    /** 0.17.7: the item list for a piece just selected: every item, from the one it holds (if any). */
    void openItems(String current) {
        local.maidbrain.world.ItemIndex idx = local.maidbrain.world.ItemIndex.get();
        itemSpecials = specialsFor(local.maidbrain.world.ItemClass.is(current) ? current : ""); // 0.26.4: a class's neighbours
        itemList = idx.entries;
        itemScroll = 0;
        Item now = specialWord(current) ? null : itemFor(current);
        local.maidbrain.world.ItemIndex.Entry e = now == null ? null : idx.entry(now);
        if (e != null) itemScroll = Math.max(0, itemList.indexOf(e));
    }

    /** 0.17.8: rows pinned above the items for Store's item piece (or one not joined to a step yet): "all", "taken". */
    List<String> itemSpecials = List.of();

    List<String> specialsFor(String typed) {
        Grid.Piece p = selectedPiece();
        if (p == null || selected == null) return List.of();
        int[] end = follow(Grid.x(selected), Grid.y(selected), p.side("out"));
        Grid.Piece q = end == null ? null : board.at(end[0], end[1]);
        boolean store = q == null || q.type.equals(Grid.STEP) && q.name.equals("store") && "items".equals(q.sides[end[2]]);
        String t = typed.trim().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        if (store) for (String w : List.of("all", "taken")) if (w.startsWith(t)) out.add(w);
        if (t.startsWith("#")) out.addAll(classesFor(t)); // 0.26.4: item classes, pinned above the items
        return out;
    }

    /** 0.26.4: the classes worth knowing first (the skill's seven). */
    static final List<String> USUAL_CLASSES = List.of("#c:seeds", "#c:crops", "#c:foods", "#minecraft:logs", "#minecraft:planks", "#c:ores", "#c:ingots");
    /** 0.26.4: at most this many class rows above the items. */
    static final int CLASS_ROWS = 6;

    /** 0.26.4: item classes that hold what's typed after the "#" (the usual ones first), at most {@link #CLASS_ROWS}. */
    static List<String> classesFor(String typed) {
        String q = typed.trim().toLowerCase(Locale.ROOT);
        String body = q.startsWith("#") ? q.substring(1) : q;
        List<String> out = new ArrayList<>();
        for (String c : USUAL_CLASSES) if (c.contains(body) && local.maidbrain.world.ItemClass.size(c) > 0) out.add(c);
        for (String c : local.maidbrain.world.ItemClass.names()) {
            if (out.size() >= CLASS_ROWS) break;
            if (!out.contains(c) && c.contains(body) && local.maidbrain.world.ItemClass.size(c) > 0) out.add(c);
        }
        return out.size() > CLASS_ROWS ? out.subList(0, CLASS_ROWS) : out;
    }

    int itemTotal() {
        return itemSpecials.size() + listN();
    }

    /** The list's height: the pinned rows, then the item (or task) rows shown. */
    int itemListH() {
        return (itemSpecials.size() + Math.min(itemRows, listN())) * ITEM_ROW;
    }

    /** "all" or "taken": an item piece's words for Store. */
    static boolean specialWord(String s) {
        return s.trim().equalsIgnoreCase("all") || s.trim().equalsIgnoreCase("taken");
    }

    long lastSnapshot;

    /** One undo step for a run of typing. */
    void snapshotOnce() {
        long now = System.currentTimeMillis();
        if (now - lastSnapshot > 1500) snapshot();
        lastSnapshot = now;
    }

    void toggleBool() {
        Grid.Piece p = selectedPiece();
        if (p == null || !(p.value instanceof Boolean b)) return;
        snapshot();
        p.value = !b;
        changed(true);
        selectionChanged();
    }

    /** 0.21.6: Mark place's keep, round: this run → days → until gone. */
    void cycleKeep() {
        Grid.Piece p = selectedPiece();
        if (p == null || !p.type.equals(Grid.STEP) || !p.name.equals("mark_place")) return;
        snapshotOnce();
        String k = Spec.keep(p.keep, p.max == null ? 0 : p.max);
        p.keep = Spec.KEEPS.get((Spec.KEEPS.indexOf(k) + 1) % Spec.KEEPS.size());
        if (p.keep.equals("days") && (p.max == null || p.max < 1)) p.max = 3.0;
        changed(true);
        selectionChanged();
    }

    void maxEdited() {
        Grid.Piece p = selectedPiece();
        if (settingValue || p == null || !p.type.equals(Grid.STEP) || Spec.setting(p.name) == null) return;
        String s = maxBox.getValue().trim();
        snapshotOnce();
        p.max = s.isEmpty() ? null : parseNumber(s);
        changed(true);
    }

    @Nullable
    static Double parseNumber(String s) {
        try {
            String t = s.trim().replace(',', '.').replace("½", ".5").replace("¼", ".25").replace("¾", ".75");
            if (t.startsWith(".")) t = "0" + t;
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Names that match what's typed: places, tasks or items. */
    List<String> suggest(String kind, String typed) {
        String q = typed.trim().toLowerCase(Locale.ROOT);
        RoutinePayloads.State s = RoutineClient.state;
        List<String> out = new ArrayList<>();
        switch (kind) {
            case "place" -> {
                if (s != null) for (String p : s.places()) if (p.toLowerCase(Locale.ROOT).contains(q) && !p.equalsIgnoreCase(typed.trim())) out.add(p);
            }
            case "routine" -> { // 0.26.3: the household's routines but this one
                String self = nameBox == null ? "" : nameBox.getValue().trim();
                if (s != null) for (RoutinePayloads.Info i : s.routines()) {
                    if (i.name().equalsIgnoreCase(self) || i.name().equalsIgnoreCase(loaded)) continue;
                    if (i.name().toLowerCase(Locale.ROOT).contains(q) && !i.name().equalsIgnoreCase(typed.trim())) out.add(i.name());
                }
            }
            case "arg" -> { // 0.26.3: what this routine takes
                for (Program.Take t : takes) if (t.name().contains(q) && !t.name().equals(typed.trim())) out.add(t.name());
            }
            case "task" -> {
                if (s != null) for (RoutinePayloads.Task t : s.tasks()) if (t.name().toLowerCase(Locale.ROOT).contains(q) && !t.name().equalsIgnoreCase(typed.trim())) out.add(t.name());
            }
            case "item", "items" -> { // 0.17.7: names from the index (the grid's item list shows these with icons)
                if (typed.trim().startsWith("#")) { // 0.26.2: item classes, by their tag's id
                    String tq = typed.trim().toLowerCase(Locale.ROOT);
                    for (String c : local.maidbrain.world.ItemClass.names()) {
                        if (c.contains(tq.length() > 1 ? tq.substring(1) : "") && !c.equals(tq)) out.add(c);
                        if (out.size() >= 5) break;
                    }
                    break;
                }
                if (q.length() < 2 || itemFor(typed) != null && itemName(itemFor(typed)).equalsIgnoreCase(typed.trim())) break;
                for (local.maidbrain.world.ItemIndex.Entry e : local.maidbrain.world.ItemIndex.get().search(q)) {
                    out.add(e.name());
                    if (out.size() >= 5) break;
                }
            }
            default -> {
            }
        }
        return out.size() > 5 ? out.subList(0, 5) : out;
    }

    static String itemName(Item i) {
        return new ItemStack(i).getHoverName().getString();
    }

    /** The item a name means: an id, or the name the game shows (ignoring case), or an id's path (0.17.7: from the index). */
    @Nullable
    static Item itemFor(String name) {
        return local.maidbrain.world.ItemIndex.get().find(name);
    }

    @Nullable
    static RoutinePayloads.Task taskFor(String name) {
        RoutinePayloads.State s = RoutineClient.state;
        if (s == null || name == null) return null;
        String q = name.trim().toLowerCase(Locale.ROOT).replace('_', ' ');
        for (RoutinePayloads.Task t : s.tasks()) {
            ResourceLocation id = ResourceLocation.tryParse(t.id());
            if (t.name().toLowerCase(Locale.ROOT).equals(q) || t.id().equalsIgnoreCase(name.trim())
                    || id != null && id.getPath().replace('_', ' ').equals(q)) return t;
        }
        return null;
    }

    static ItemStack taskIcon(String name) {
        RoutinePayloads.Task t = taskFor(name);
        if (t == null) return ItemStack.EMPTY;
        ResourceLocation id = ResourceLocation.tryParse(t.id());
        IMaidTask task = id == null ? null : TaskManager.findTask(id).orElse(null);
        return task == null ? ItemStack.EMPTY : task.getIcon();
    }

    // =================================================================================================================
    // the widgets' state

    void selectionChanged() {
        settingValue = true;
        try {
            Grid.Piece p = selectedPiece();
            suggestions = List.of();
            itemList = List.of();
            itemSpecials = List.of();
            taskList = List.of();
            if (settable(p)) {
                String kind = kindOf(selected, p);
                String v = switch (p.value) {
                    case Double d -> number(d);
                    case null -> "";
                    default -> String.valueOf(p.value);
                };
                valueBox.setValue(v);
                if (kind.equals("place") || kind.equals("arg")) suggestions = suggest(kind, "");
                if (kind.equals("task")) openTasks(v); // 0.26.4: her tasks with their icons
                if (kind.equals("item") || kind.equals("items")) openItems(v);
            } else if (callStep(p)) { // 0.26.3
                valueBox.setValue(p.value instanceof String c ? c : "");
                suggestions = suggest("routine", "");
            } else if (p == null) valueBox.setValue(ProgramJson.takesWords(takes)); // 0.26.3
            if (p != null && p.type.equals(Grid.STEP) && Spec.setting(p.name) != null) maxBox.setValue(p.max == null ? "" : number(p.max));
        } finally {
            settingValue = false;
        }
        updateWidgets();
    }

    static String number(double d) {
        return d == Math.rint(d) && Math.abs(d) < 1e9 ? String.valueOf((long) d) : String.valueOf(Math.round(d * 1000) / 1000.0);
    }

    void updateWidgets() {
        if (nameBox == null) return;
        jsonBox.visible = jsonView;
        jsonBox.active = jsonView;
        gridTab.active = jsonView;
        jsonTab.active = !jsonView;
        RoutinePayloads.State s = RoutineClient.state;
        boolean has = !loaded.isEmpty();
        saveB.active = dirty || !loaded.equals(nameBox.getValue().trim());
        runB.active = jsonView || read != null && takes.isEmpty(); // 0.26.3: a routine that takes values is only called
        taskB.active = runB.active;
        RoutinePayloads.Live live = RoutineClient.LIVE.get(maid);
        stopB.active = s != null && s.onTask() || live != null && !live.name().isEmpty();
        copyB.active = has;
        deleteB.active = has;
        shareB.active = jsonView || read != null; // 0.26.4: saved first, as for Run
        sharedB.setMessage(Component.translatable(sharedView ? "maidbrain.routines.household_view" : "maidbrain.routines.shared_view"));
        sharedB.setTooltip(Tooltip.create(Component.translatable(sharedView ? "maidbrain.routines.household_view.tooltip" : "maidbrain.routines.shared_view.tooltip")));
        exportB.active = jsonView || read != null;
        RoutinePayloads.Info info = info(loaded);
        historyB.active = info != null && info.versions() > 1; // 0.17.3
        historyB.setTooltip(Tooltip.create(Component.translatable("maidbrain.routines.history.tooltip", info == null ? 0 : info.versions())));
        if (deleteArmed != 0 && System.currentTimeMillis() > deleteArmed) {
            deleteArmed = 0;
            deleteB.setMessage(Component.translatable("maidbrain.routines.delete"));
        }

        Grid.Piece p = jsonView ? null : selectedPiece();
        boolean isConst = settable(p);
        String kind = isConst ? kindOf(selected, p) : "";
        boolean calling = callStep(p), taking = p == null && !jsonView && held == null; // 0.26.3
        valueBox.visible = isConst && !kind.equals("bool") || calling || taking;
        if (taking && !valueBox.isFocused() && takesProblems.isEmpty()) {
            String words = ProgramJson.takesWords(takes);
            if (!words.equals(valueBox.getValue())) {
                settingValue = true;
                try {
                    valueBox.setValue(words);
                } finally {
                    settingValue = false;
                }
            }
        }
        boolB.visible = isConst && kind.equals("bool");
        if (boolB.visible) boolB.setMessage(Component.literal(String.valueOf(p.value)));
        boolean marking = p != null && p.type.equals(Grid.STEP) && p.name.equals("mark_place");
        String keepNow = marking ? Spec.keep(p.keep, p.max == null ? 0 : p.max) : "";
        keepB.visible = marking;
        if (marking) keepB.setMessage(Component.translatable("maidbrain.routines.keep." + keepNow));
        maxBox.visible = p != null && p.type.equals(Grid.STEP) && Spec.setting(p.name) != null && (!marking || keepNow.equals("days"));
        maxBox.setX(marking ? rx + 114 : rx + 60);
        maxBox.setWidth(marking ? 30 : 40);
        int y = settingsTop + 12 + (valueBox.visible || boolB.visible || maxBox.visible || keepB.visible ? 18 : 0);
        suggestTop = y;
        y += Math.min(suggestions.size(), 5) * 10 + (suggestions.isEmpty() ? 0 : 4);
        boolean itemKind = isConst && (kind.equals("item") || kind.equals("items"));
        if (!itemKind) {
            itemList = List.of();
            itemSpecials = List.of();
        }
        if (!(isConst && kind.equals("task"))) taskList = List.of(); // 0.26.4
        itemRows = 0;
        if (itemTotal() > 0) { // 0.17.7: as many rows as fit above the side buttons (50 high) and the status line
            itemRows = listN() == 0 ? 0 : Math.max(2, Math.min(8, (statusY - 8 - 50 - y) / ITEM_ROW - itemSpecials.size()));
            itemScroll = Math.max(0, Math.min(itemScroll, listN() - itemRows));
            y += itemListH() + 4;
        }
        for (int i = 0; i < 4; i++) {
            sideB[i].visible = p != null;
            if (p != null) {
                String role = p.sides[i];
                sideB[i].setMessage(Component.literal(ARROWS[i] + " " + (role == null ? "–" : role)));
                sideB[i].setX(rx + (i % 2) * (rw / 2 + 1));
                sideB[i].setY(y + (i / 2) * 15);
                sideB[i].setTooltip(Tooltip.create(Component.translatable("maidbrain.routines.side.tooltip")));
            }
        }
        turnB.visible = p != null;
        turnB.setY(y + 30);
        if (valueBox.visible) valueBox.setHint(Component.translatable(calling ? "maidbrain.routines.call_hint" : taking ? "maidbrain.routines.takes_hint"
                : itemKind ? "maidbrain.routines.item_hint" : "maidbrain.routines.kind." + kind).withStyle(st -> st.withColor(DIM)));
    }

    @Nullable
    RoutinePayloads.Info info(String name) {
        RoutinePayloads.State s = RoutineClient.state;
        if (s == null || name.isEmpty()) return null;
        for (RoutinePayloads.Info i : s.routines()) if (i.name().equalsIgnoreCase(name)) return i;
        return null;
    }

    // =================================================================================================================
    // the mouse and keys

    int[] cellAt(double mx, double my) {
        if (jsonView || mx < gx || my < gy) return null;
        int x = (int) ((mx - gx) / cs), y = (int) ((my - gy) / cs);
        return inGrid(x, y) ? new int[]{x, y} : null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // the list
        if (mx >= lx && mx < lx + lw && my >= ly + 12 && my < ly + lh) {
            RoutinePayloads.State s = RoutineClient.state;
            if (s != null) {
                int i = (int) ((my - ly - 12) / ROW) + listScroll;
                if (sharedView) { // 0.26.4: a shared routine into this world
                    if (i >= 0 && i < s.shared().size()) {
                        importingShared = true;
                        PacketDistributor.sendToServer(new RoutinePayloads.Do(maid, "", Act.IMPORT_SHARED, s.shared().get(i)));
                        return true;
                    }
                } else if (i >= 0 && i < s.routines().size()) {
                    open(s.routines().get(i).name());
                    return true;
                }
            }
        }
        // 0.17.7: the item list: a click sets the item (its id when another item shares its name)
        if (itemTotal() > 0 && mx >= rx && mx < rx + rw && my >= suggestTop && my < suggestTop + itemListH()) {
            int r = (int) ((my - suggestTop) / ITEM_ROW), i = itemScroll + r - itemSpecials.size();
            if (r < itemSpecials.size() || i < listN()) {
                if (r < itemSpecials.size()) valueBox.setValue(itemSpecials.get(r));
                else if (!taskList.isEmpty()) valueBox.setValue(taskList.get(i).name()); // 0.26.4
                else {
                    local.maidbrain.world.ItemIndex.Entry e = itemList.get(i);
                    valueBox.setValue(local.maidbrain.world.ItemIndex.get().shared(e) ? e.id() : e.name());
                }
                itemList = List.of();
                itemSpecials = List.of();
                taskList = List.of();
                updateWidgets();
            }
            return true;
        }
        // suggestions
        if (!suggestions.isEmpty() && mx >= rx && mx < rx + rw && my >= suggestTop && my < suggestTop + suggestions.size() * 10) {
            int i = (int) ((my - suggestTop) / 10);
            String v = suggestions.get(i);
            valueBox.setValue(v);
            suggestions = List.of();
            updateWidgets();
            return true;
        }
        // the palette
        Entry e = paletteAt(mx, my);
        if (e != null) {
            held = e;
            dragFrom = null;
            return true;
        }
        int[] c = cellAt(mx, my);
        if (c != null) {
            setFocused(null);
            if (button == 1) {
                if (held != null) held = null;
                else remove(c[0], c[1]);
                return true;
            }
            if (held != null) {
                place(c[0], c[1], held);
                if (!hasShiftDown()) held = null;
                selectionChanged();
                return true;
            }
            long k = Grid.key(c[0], c[1]);
            selected = board.cells.containsKey(k) ? k : null;
            dragFrom = selected;
            dragged = false;
            selectionChanged();
            return true;
        }
        boolean r = super.mouseClicked(mx, my, button);
        if (!r && held != null && button == 1) held = null;
        return r;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragFrom != null && button == 0) {
            dragged = true;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragFrom != null && button == 0) {
            long from = dragFrom;
            dragFrom = null;
            if (dragged) {
                int[] c = cellAt(mx, my);
                if (c != null) move(from, c[0], c[1]);
                else if (!jsonView && !(mx >= gx && mx < gx + cs * grid && my >= gy && my < gy + cs * grid)
                        && mx >= mx0 && mx < mx0 + mw && my >= gy - 20 && my < statusY) remove(Grid.x(from), Grid.y(from)); // dropped off the grid
                selectionChanged();
            }
            dragged = false;
            return true;
        }
        if (held != null && button == 0) { // dragged in from the palette
            int[] c = cellAt(mx, my);
            if (c != null) {
                place(c[0], c[1], held);
                held = null;
                selectionChanged();
                return true;
            }
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx >= lx && mx < lx + lw && my >= ly && my < ly + lh) {
            RoutinePayloads.State s = RoutineClient.state;
            int rows = (lh - 12) / ROW, n = s == null ? 0 : sharedView ? s.shared().size() : s.routines().size();
            listScroll = Math.max(0, Math.min(Math.max(0, n - rows), listScroll - (int) Math.signum(sy)));
            return true;
        }
        if (itemTotal() > 0 && mx >= rx && mx < rx + rw && my >= suggestTop && my < suggestTop + itemListH()) {
            itemScroll = Math.max(0, Math.min(listN() - itemRows, itemScroll - (int) Math.signum(sy) * 2));
            return true;
        }
        if (mx >= rx && mx < rx + rw && my >= paletteTop && my < paletteTop + paletteH) {
            paletteScroll = Math.max(0, Math.min(maxPaletteScroll(), paletteScroll - (int) Math.signum(sy) * SLOT));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean typing = getFocused() instanceof EditBox || getFocused() instanceof MultiLineEditBox;
        if (key == GLFW.GLFW_KEY_ESCAPE && held != null) {
            held = null;
            return true;
        }
        if (!typing && !jsonView) {
            if (key == GLFW.GLFW_KEY_Z && hasControlDown()) {
                undo();
                return true;
            }
            if (key == GLFW.GLFW_KEY_R && selectedPiece() != null) {
                turnSelected();
                return true;
            }
            if ((key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) && selected != null) {
                remove(Grid.x(selected), Grid.y(selected));
                selectionChanged();
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---- the palette's slots ----

    record Slot(Entry entry, int x, int y) {}

    List<Slot> slots() {
        List<Slot> out = new ArrayList<>();
        int per = Math.max(1, rw / SLOT), i = 0, y = paletteTop - paletteScroll;
        String group = null;
        for (Entry e : palette()) {
            if (group != null && !group.equals(e.group) && i % per != 0) {
                i = 0;
                y += SLOT + 3;
            } else if (group != null && !group.equals(e.group)) {
                y += 3;
            }
            group = e.group;
            out.add(new Slot(e, rx + (i % per) * SLOT, y));
            i++;
            if (i % per == 0) {
                i = 0;
                y += SLOT;
            }
        }
        return out;
    }

    int maxPaletteScroll() {
        List<Slot> s = slots();
        if (s.isEmpty()) return 0;
        int bottom = s.getLast().y + SLOT + paletteScroll;
        return Math.max(0, bottom - paletteTop - paletteH);
    }

    @Nullable
    Entry paletteAt(double mx, double my) {
        if (my < paletteTop || my >= paletteTop + paletteH) return null;
        for (Slot s : slots()) if (mx >= s.x && mx < s.x + SLOT - 1 && my >= s.y && my < s.y + SLOT - 1) return s.entry;
        return null;
    }

    // =================================================================================================================
    // drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        g.fill(px, py, px + pw, py + ph, PANEL);
        g.renderOutline(px, py, pw, ph, EDGE);
        g.fill(lx - 2, ly - 2, lx + lw + 2, ly + lh + 2, BOX);
        g.fill(rx - 2, paletteTop - 2, rx + rw + 2, paletteTop + paletteH + 2, BOX);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (deleteArmed != 0 && System.currentTimeMillis() > deleteArmed) updateWidgets();
        RoutinePayloads.State st = RoutineClient.state;
        RoutinePayloads.Live lv = RoutineClient.LIVE.get(maid);
        stopB.active = st != null && st.onTask() || lv != null && !lv.name().isEmpty(); // the live view says when she runs one
        if (!jsonView && selectedPiece() == null) valueBox.visible = held == null; // 0.26.3: what it takes, unless a piece is in hand
        super.render(g, mx, my, pt);
        g.drawString(font, title, px + 6, py + 6, TITLE, false);
        Component size = Component.translatable("maidbrain.routines.her_grid", grid, grid);
        g.drawString(font, size, px + pw - 6 - font.width(size), py + 6, DIM, false);
        renderList(g, mx, my);
        if (!jsonView) renderGrid(g, mx, my);
        renderPalette(g, mx, my);
        renderSettings(g, mx, my);
        renderStatus(g, mx, my);
        if (held != null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.fill(mx - 8, my - 8, mx + 8, my + 8, 0xA01C1C1C);
            RoutineIcons.draw(g, held.glyph, mx - 8, my - 8);
            g.pose().popPose();
        } else if (dragFrom != null && dragged) {
            Grid.Piece p = board.cells.get(dragFrom);
            if (p != null) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 300);
                drawPiece(g, Grid.x(dragFrom), Grid.y(dragFrom), p, mx - 8, my - 8, 16);
                g.pose().popPose();
            }
        }
        renderTooltips(g, mx, my);
    }

    void renderList(GuiGraphics g, int mx, int my) {
        g.drawString(font, font.plainSubstrByWidth(Component.translatable(sharedView ? "maidbrain.routines.shared" : "maidbrain.routines.household").getString(), lw),
                lx, ly, GREY, false);
        RoutinePayloads.State s = RoutineClient.state;
        if (s == null) return;
        if (sharedView) { // 0.26.4: the shared folder's routines; one this world has a routine of the same name for is dimmed
            int rows = (lh - 12) / ROW;
            for (int i = 0; i < rows && i + listScroll < s.shared().size(); i++) {
                String n = s.shared().get(i + listScroll);
                int y = ly + 12 + i * ROW;
                boolean hover = mx >= lx && mx < lx + lw && my >= y && my < y + ROW;
                if (hover) g.fill(lx - 1, y - 1, lx + lw + 1, y + ROW - 1, 0x20FFFFFF);
                boolean here = info(n) != null;
                g.drawString(font, font.plainSubstrByWidth(n, lw - (here ? 10 : 2)), lx, y, here ? GREY : TEXT, false);
                if (here) g.drawString(font, "≡", lx + lw - 7, y, DIM, false);
            }
            if (s.shared().isEmpty()) {
                int y = ly + 12;
                for (net.minecraft.util.FormattedCharSequence l : font.split(Component.translatable("maidbrain.routines.shared_none"), lw)) {
                    g.drawString(font, l, lx, y, DIM, false);
                    y += 10;
                }
            }
            return;
        }
        int rows = (lh - 12) / ROW;
        for (int i = 0; i < rows && i + listScroll < s.routines().size(); i++) {
            RoutinePayloads.Info r = s.routines().get(i + listScroll);
            int y = ly + 12 + i * ROW;
            boolean shown = r.name().equalsIgnoreCase(loaded);
            boolean hover = mx >= lx && mx < lx + lw && my >= y && my < y + ROW;
            if (shown) g.fill(lx - 1, y - 1, lx + lw + 1, y + ROW - 1, 0x40FFFFFF);
            else if (hover) g.fill(lx - 1, y - 1, lx + lw + 1, y + ROW - 1, 0x20FFFFFF);
            boolean task = r.name().equalsIgnoreCase(s.taskRoutine());
            // 0.17.5: ▶ while her task is Routine; ▷ for the one it would run, kept after Stop or another task
            String mark = task ? (s.onTask() ? "▶ " : "▷ ") : "";
            int colour = !r.fits() ? DIM : task && s.onTask() ? PINK : TEXT;
            String text = font.plainSubstrByWidth(mark + r.name(), lw - (r.fits() ? 2 : 10));
            g.drawString(font, text, lx, y, colour, false);
            if (!r.fits()) g.drawString(font, "✗", lx + lw - 7, y, RED, false);
        }
        if (s.routines().isEmpty()) g.drawString(font, Component.translatable("maidbrain.routines.none"), lx, ly + 12, DIM, false);
    }

    void renderGrid(GuiGraphics g, int mx, int my) {
        int w = cs * grid;
        g.fill(gx - 1, gy - 1, gx + w + 1, gy + w + 1, GRID_LINE);
        g.fill(gx, gy, gx + w, gy + w, GRID_BG);
        for (int i = 0; i <= grid; i++) {
            g.fill(gx + i * cs, gy, gx + i * cs + 1, gy + w, GRID_LINE);
            g.fill(gx, gy + i * cs, gx + w, gy + i * cs + 1, GRID_LINE);
        }
        Long live = liveCell();
        int[] hover = cellAt(mx, my);
        float scale = cs / (float) CELL;
        for (Map.Entry<Long, Grid.Piece> e : board.cells.entrySet()) {
            int x = Grid.x(e.getKey()), y = Grid.y(e.getKey());
            if (!inGrid(x, y)) continue;
            if (dragFrom != null && dragged && dragFrom.equals(e.getKey())) continue;
            int cx = gx + x * cs, cy = gy + y * cs;
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().scale(scale, scale, 1);
            drawPiece(g, x, y, e.getValue(), 1, 1, 16);
            drawMarks(g, e.getValue());
            g.pose().popPose();
        }
        for (Map.Entry<Long, Boolean> m : marks.entrySet()) {
            int x = Grid.x(m.getKey()), y = Grid.y(m.getKey());
            if (inGrid(x, y)) g.renderOutline(gx + x * cs, gy + y * cs, cs + 1, cs + 1, m.getValue() ? RED : AMBER);
        }
        if (live != null && inGrid(Grid.x(live), Grid.y(live))) {
            int x = gx + Grid.x(live) * cs, y = gy + Grid.y(live) * cs;
            int a = (int) (160 + 95 * Math.sin(System.currentTimeMillis() / 160.0));
            g.renderOutline(x - 1, y - 1, cs + 3, cs + 3, (a << 24) | (LIVE & 0xFFFFFF));
            g.renderOutline(x, y, cs + 1, cs + 1, LIVE);
        }
        if (selected != null && inGrid(Grid.x(selected), Grid.y(selected))) { // 0.17.8: just outside the cell, so a red border shows inside it
            g.renderOutline(gx + Grid.x(selected) * cs - 1, gy + Grid.y(selected) * cs - 1, cs + 3, cs + 3, SELECT);
        }
        if (hover != null) g.fill(gx + hover[0] * cs + 1, gy + hover[1] * cs + 1, gx + hover[0] * cs + cs, gy + hover[1] * cs + cs, 0x20FFFFFF);
    }

    /** A piece at (x, y) on screen, size 16, as the grid draws it (without its side marks). */
    void drawPiece(GuiGraphics g, int cellX, int cellY, Grid.Piece p, int x, int y, int size) {
        if (!p.type.equals(Grid.CONNECTOR)) g.fill(x, y, x + 16, y + 16, PIECE);
        switch (p.type) {
            case Grid.CONNECTOR -> {
                int c = x + 7, m = y + 7;
                for (int d = 0; d < 4; d++) {
                    if (!Grid.WIRE.equals(p.sides[d])) continue;
                    for (int k = 0; k <= 8; k += 2) {
                        int dx = c + DX[d] * k, dy = m + DY[d] * k;
                        g.fill(dx, dy, dx + 2, dy + 2, 0xFFDCDCDC);
                    }
                }
            }
            case Grid.VALUE -> {
                if (settable(p)) drawConstant(g, cellX, cellY, p, x, y);
                else RoutineIcons.draw(g, RoutineIcons.of(p), x, y);
            }
            default -> RoutineIcons.draw(g, RoutineIcons.of(p), x, y);
        }
    }

    void drawConstant(GuiGraphics g, int cellX, int cellY, Grid.Piece p, int x, int y) {
        String kind = inGrid(cellX, cellY) && board.at(cellX, cellY) == p ? kindOf(Grid.key(cellX, cellY), p) : p.name.equals(Grid.ITEM) ? "items" : "number";
        switch (kind) {
            case "bool" -> RoutineIcons.draw(g, Boolean.TRUE.equals(p.value) ? "True" : "False", x, y);
            case "place" -> RoutineIcons.draw(g, "Place", x, y);
            case "text" -> RoutineIcons.draw(g, "Text", x, y);
            case "task" -> RoutineIcons.draw(g, "Work as", x, y); // 0.26.4 (the user's suggestion): one icon; the task in the tooltip and settings
            case "item", "items" -> {
                // 0.17.7: one icon for every item (the item is in the tooltip and the settings); 0.17.8: how many is the
                // number piece beside it, and a name no item has turns the border red like any other problem
                RoutineIcons.draw(g, "Item", x, y);
                if (p.value instanceof String s && local.maidbrain.world.ItemClass.is(s)) { // 0.26.2: an item class
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    small(g, "#", x + 13, y + 1, TEXT);
                    g.pose().popPose();
                }
                if (Grid.itemArg(p.value) != null) { // 0.26.3: the item this routine takes
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    small(g, "{" + Grid.itemArg(p.value) + "}", x + 8, y + 10, TEXT);
                    g.pose().popPose();
                }
                if (p.value instanceof String s && specialWord(s)) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    small(g, s.trim().toLowerCase(Locale.ROOT), x + 8, y + 10, TEXT);
                    g.pose().popPose();
                }
            }
            case "arg" -> { // 0.26.3: a value it takes says its name
                String n = p.value instanceof String s ? s.trim() : "";
                small(g, n.isEmpty() ? "{ }" : "{" + n + "}", x + 8, y + 5, TEXT);
            }
            default -> { // numbers and hours
                String t = p.value instanceof Double d ? number(d) : "?";
                if (kind.equals("hours")) t = Render.hours(p.value instanceof Double d ? d : 0).replace(" h", "h").replace(" min", "m");
                small(g, t, x + 8, y + 5, TEXT);
            }
        }
    }

    /** Text centred on (cx, y), scaled down to fit a cell. */
    void small(GuiGraphics g, String t, int cx, int y, int colour) {
        int w = font.width(t);
        float s = w <= 15 ? 1f : Math.max(0.5f, 15f / w);
        g.pose().pushPose();
        g.pose().translate(cx, y + (1 - s) * 4, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, t, -w / 2, 0, colour, true);
        g.pose().popPose();
    }

    /** The marks on a piece's edges: flow out (next, body) in amber, a value's output in grey, parts as small notches. */
    void drawMarks(GuiGraphics g, Grid.Piece p) {
        for (int d = 0; d < 4; d++) {
            String role = p.sides[d];
            if (role == null || role.equals(Grid.WIRE)) continue;
            switch (role) {
                case "next", "body" -> arrow(g, d, true, FLOW, role.equals("body"));
                case "out" -> arrow(g, d, true, VALUE, false);
                case "in" -> {
                }
                default -> notch(g, d);
            }
        }
    }

    /** A small triangle on the cell's edge d (cell coordinates 0..18), pointing out of the cell. */
    static void arrow(GuiGraphics g, int d, boolean out, int colour, boolean twice) {
        int cx = 9, cy = 9;
        int ex = cx + DX[d] * 8, ey = cy + DY[d] * 8;
        for (int k = 0; k < 3; k++) {
            int half = 2 - k;
            int ox = ex + DX[d] * (k - 1), oy = ey + DY[d] * (k - 1);
            if (DX[d] != 0) g.fill(ox, oy - half, ox + 1, oy + half + 1, colour);
            else g.fill(ox - half, oy, ox + half + 1, oy + 1, colour);
        }
        if (twice) {
            int ox = ex - DX[d] * 3, oy = ey - DY[d] * 3;
            if (DX[d] != 0) g.fill(ox, oy - 1, ox + 1, oy + 2, colour);
            else g.fill(ox - 1, oy, ox + 2, oy + 1, colour);
        }
    }

    static void notch(GuiGraphics g, int d) {
        int ex = 9 + DX[d] * 8, ey = 9 + DY[d] * 8;
        if (DX[d] != 0) g.fill(ex, ey - 1, ex + 1, ey + 1, 0xFF6E6E6E);
        else g.fill(ex - 1, ey, ex + 1, ey + 1, 0xFF6E6E6E);
    }

    @Nullable
    Long liveCell() {
        RoutinePayloads.Live l = RoutineClient.LIVE.get(maid);
        if (l == null || l.at().isEmpty() || read == null || dirty || !l.name().equalsIgnoreCase(loaded)) return null;
        int hash = l.at().lastIndexOf('#');
        if (hash < 0) return null;
        try {
            List<Program.Step> block = Interp.block(read, l.at().substring(0, hash));
            int i = Integer.parseInt(l.at().substring(hash + 1));
            Program.Step s = i >= 0 && i < block.size() ? block.get(i) : null;
            return s == null || s.at == null ? null : Grid.key(s.at[0], s.at[1]);
        } catch (RuntimeException e) {
            return null;
        }
    }

    void renderPalette(GuiGraphics g, int mx, int my) {
        g.enableScissor(rx - 2, paletteTop - 2, rx + rw + 2, paletteTop + paletteH + 2);
        for (Slot s : slots()) {
            if (s.y + SLOT < paletteTop || s.y > paletteTop + paletteH) continue;
            boolean hover = mx >= s.x && mx < s.x + SLOT - 1 && my >= s.y && my < s.y + SLOT - 1 && my >= paletteTop && my < paletteTop + paletteH;
            g.fill(s.x, s.y, s.x + 18, s.y + 18, held == s.entry ? 0xFF5A4A20 : hover ? 0xFF3A3A3A : PIECE);
            if (!RoutineIcons.draw(g, s.entry.glyph, s.x + 1, s.y + 1)) small(g, s.entry.name, s.x + 9, s.y + 5, TEXT);
            int stripe = switch (s.entry.group) {
                case "control" -> FLOW;
                case "action" -> 0xFFE2463C;
                case "value" -> 0xFFC8C8C8;
                case "sensor" -> 0xFF6E96E6;
                case "operator" -> 0xFFF0F0F0;
                default -> 0xFF707070;
            };
            g.fill(s.x, s.y + 17, s.x + 18, s.y + 18, stripe);
        }
        g.disableScissor();
        int max = maxPaletteScroll();
        if (max > 0) {
            int bar = Math.max(10, paletteH * paletteH / (paletteH + max));
            int y = paletteTop + (paletteH - bar) * paletteScroll / max;
            g.fill(rx + rw, y, rx + rw + 2, y + bar, 0x80FFFFFF);
        }
    }

    void renderSettings(GuiGraphics g, int mx, int my) {
        Grid.Piece p = jsonView ? null : selectedPiece();
        if (p == null) {
            if (held != null || jsonView) {
                g.drawString(font, Component.translatable(held != null ? "maidbrain.routines.place_hint" : "maidbrain.routines.select_hint"), rx, settingsTop, DIM, false);
                if (held != null) g.drawString(font, font.plainSubstrByWidth(held.name + ": " + held.says, rw), rx, settingsTop + 11, GREY, false);
                return;
            }
            // 0.26.3: no piece picked: what the routine takes (its settings), then the hint
            g.drawString(font, Component.translatable("maidbrain.routines.takes"), rx, settingsTop, TEXT, false);
            int y = settingsTop + 30;
            for (Problem q : takesProblems) {
                for (net.minecraft.util.FormattedCharSequence l : font.split(Component.literal("✗ " + q.message()), rw)) {
                    g.drawString(font, l, rx, y, RED, false);
                    y += 10;
                }
            }
            g.drawString(font, Component.translatable("maidbrain.routines.select_hint"), rx, y + 2, DIM, false);
            return;
        }
        String title = switch (p.type) {
            case Grid.START -> "Start";
            case Grid.ELSE -> "Else";
            case Grid.UNTIL -> "Until";
            case Grid.CONNECTOR -> "Connector";
            case Grid.STEP -> RoutineIcons.step(p.name);
            default -> settable(p) ? Component.translatable("maidbrain.routines.kind." + kindOf(selected, p)).getString() : p.name.replace('_', ' ');
        };
        g.drawString(font, title, rx, settingsTop, TEXT, false);
        if (p.name.equals(Grid.ITEM) && kindOf(selected, p).equals("items")) { // 0.17.8: how many, beside the title
            Grid.Piece n = p.side("count") < 0 ? null : countPiece(selected, p);
            String how = p.value instanceof String w && specialWord(w) ? "" : n == null ? Component.translatable("maidbrain.routines.count_all").getString()
                    : n.name.equals("const") && n.value instanceof Double d ? "× " + number(d) : Component.translatable("maidbrain.routines.count_value").getString();
            g.drawString(font, font.plainSubstrByWidth(how, rw - font.width(title) - 6), rx + font.width(title) + 6, settingsTop, DIM, false);
        }
        if (p.type.equals(Grid.STEP) && Spec.setting(p.name) != null) // While's max rounds, Mark place's days (0.21.5)
            g.drawString(font, Component.translatable(p.name.equals("mark_place") ? "maidbrain.routines.keep" : "maidbrain.routines." + Spec.setting(p.name)),
                    rx, settingsTop + 15, GREY, false);
        for (int i = 0; i < suggestions.size(); i++) {
            int y = suggestTop + i * 10;
            boolean hover = mx >= rx && mx < rx + rw && my >= y && my < y + 10;
            if (hover) g.fill(rx - 1, y - 1, rx + rw, y + 9, 0x30FFFFFF);
            g.drawString(font, font.plainSubstrByWidth("› " + suggestions.get(i), rw), rx, y, hover ? TEXT : GREY, false);
        }
        renderItemList(g, mx, my);
    }

    /**
     * 0.17.7: the item list: each item's icon and name (its mod beside it when another item has the same name), scrollable;
     * 0.17.8: "all" and "taken" pinned above them for Store.
     */
    void renderItemList(GuiGraphics g, int mx, int my) {
        if (itemTotal() == 0) return;
        local.maidbrain.world.ItemIndex idx = local.maidbrain.world.ItemIndex.get();
        int n = listN(), pinned = itemSpecials.size(), shown = Math.min(itemRows, n);
        g.fill(rx - 1, suggestTop - 1, rx + rw, suggestTop + itemListH(), 0x40000000);
        for (int r = 0; r < pinned + shown; r++) {
            int i = itemScroll + r - pinned;
            if (r >= pinned && i >= n) break;
            int y = suggestTop + r * ITEM_ROW;
            boolean hover = mx >= rx && mx < rx + rw && my >= y && my < y + ITEM_ROW;
            if (hover) g.fill(rx - 1, y, rx + rw - 3, y + ITEM_ROW, 0x30FFFFFF);
            if (r < pinned) {
                String w = itemSpecials.get(r);
                RoutineIcons.draw(g, "Item", rx, y + 1);
                boolean cls = local.maidbrain.world.ItemClass.is(w); // 0.26.4: an item class, with how many items it holds
                if (cls) small(g, "#", rx + 13, y + 2, TEXT);
                String w2 = cls ? font.plainSubstrByWidth(w, rw - 60) : w;
                g.drawString(font, w2, rx + 18, y + 5, hover ? TEXT : GREY, false);
                String more = cls ? Component.translatable("maidbrain.routines.class_items", local.maidbrain.world.ItemClass.size(w)).getString()
                        : Component.translatable("maidbrain.routines.special_" + w).getString();
                g.drawString(font, font.plainSubstrByWidth(" · " + more, Math.max(0, rw - 22 - font.width(w2))), rx + 18 + font.width(w2), y + 5, DIM, false);
                continue;
            }
            if (!taskList.isEmpty()) { // 0.26.4 (the user's suggestion): each task with its icon
                RoutinePayloads.Task t = taskList.get(i);
                ItemStack icon = taskIcon(t.name());
                if (icon.isEmpty()) RoutineIcons.draw(g, "Work as", rx, y + 1);
                else g.renderItem(icon, rx, y + 1);
                g.drawString(font, font.plainSubstrByWidth(t.name(), rw - 22), rx + 18, y + 5, hover ? TEXT : GREY, false);
                continue;
            }
            local.maidbrain.world.ItemIndex.Entry e = itemList.get(i);
            g.renderItem(new ItemStack(e.item()), rx, y + 1);
            String mod = idx.shared(e) ? " · " + e.namespace() : "";
            int w = rw - 22;
            String name = font.plainSubstrByWidth(e.name(), Math.max(10, w - font.width(mod)));
            g.drawString(font, name, rx + 18, y + 5, hover ? TEXT : GREY, false);
            if (!mod.isEmpty()) g.drawString(font, mod, rx + 18 + font.width(name), y + 5, DIM, false);
        }
        if (n > shown) { // where the shown rows are in the whole list
            int h = shown * ITEM_ROW, bar = Math.max(6, h * shown / n), y0 = suggestTop + pinned * ITEM_ROW;
            int top = y0 + (h - bar) * itemScroll / Math.max(1, n - shown);
            g.fill(rx + rw - 2, y0, rx + rw - 1, y0 + h, 0x30FFFFFF);
            g.fill(rx + rw - 2, top, rx + rw - 1, top + bar, 0xA0FFFFFF);
        }
    }

    void renderStatus(GuiGraphics g, int mx, int my) {
        String text;
        int colour;
        boolean fresh = serverAt != 0 && System.currentTimeMillis() - serverAt < 8000;
        long errors = problems.stream().filter(Problem::error).count(), warnings = problems.size() - errors;
        if (fresh) {
            text = serverText.lines().findFirst().orElse("");
            colour = serverOk ? GREEN : RED;
        } else if (jsonView && !jsonProblems.isEmpty()) {
            text = jsonProblems.getFirst().line() + (jsonProblems.size() > 1 ? "  (+" + (jsonProblems.size() - 1) + ")" : "");
            colour = RED;
        } else if (jsonView) {
            text = Component.translatable("maidbrain.routines.json_status").getString();
            colour = GREY;
        } else if (read == null) {
            text = Component.translatable("maidbrain.routines.no_start").getString();
            colour = AMBER;
        } else if (errors > 0) {
            Problem first = problems.stream().filter(Problem::error).findFirst().orElseThrow();
            text = line(first) + (errors + warnings > 1 ? "  (+" + (errors + warnings - 1) + ")" : "");
            colour = RED;
        } else if (warnings > 0) {
            text = line(problems.getFirst()) + (warnings > 1 ? "  (+" + (warnings - 1) + ")" : "");
            colour = AMBER;
        } else {
            RoutinePayloads.State s = RoutineClient.state;
            boolean hers = s != null && !loaded.isEmpty() && loaded.equalsIgnoreCase(s.taskRoutine());
            text = Component.translatable("maidbrain.routines.fits", grid, grid, read.pieces()).getString()
                    + (hers ? " · " + Component.translatable(s.onTask() ? "maidbrain.routines.hers" : "maidbrain.routines.hers_kept").getString() : "")
                    + (dirty ? " · " + Component.translatable("maidbrain.routines.unsaved").getString() : "");
            colour = GREEN;
        }
        g.drawString(font, font.plainSubstrByWidth(text, mw), mx0, statusY, colour, false);
    }

    /** A problem as one line: where it is (its tree path, or the grid piece it's on) and what's wrong. */
    static String line(Problem q) {
        if (!q.path().isEmpty() || !(q.node() instanceof Grid.Piece p)) return q.line();
        String name = switch (p.type) {
            case Grid.START -> "Start";
            case Grid.ELSE -> "Else";
            case Grid.UNTIL -> "Until";
            case Grid.CONNECTOR -> "a connector";
            case Grid.STEP -> RoutineIcons.step(p.name);
            default -> p.name.equals("const") ? "a value" : p.name.equals(Grid.ITEM) ? "an item" : p.name.equals(Grid.ARG) ? "an arg" : p.name.replace('_', ' ');
        };
        return name + ": " + q.message();
    }

    void renderTooltips(GuiGraphics g, int mx, int my) {
        if (held != null) return;
        // the status line: every problem
        if (my >= statusY - 1 && my < statusY + 10 && mx >= mx0 && mx < mx0 + mw) {
            List<Component> lines = new ArrayList<>();
            boolean fresh = serverAt != 0 && System.currentTimeMillis() - serverAt < 8000;
            if (fresh) serverText.lines().limit(20).forEach(l -> lines.add(Component.literal(l)));
            else if (jsonView) for (Problem q : jsonProblems.subList(0, Math.min(20, jsonProblems.size())))
                lines.add(Component.literal("✗ " + q.line()).withStyle(st -> st.withColor(RED)));
            else for (Problem q : problems.subList(0, Math.min(20, problems.size())))
                lines.add(Component.literal((q.error() ? "✗ " : "! ") + line(q)).withStyle(s -> s.withColor(q.error() ? RED : AMBER)));
            if (!lines.isEmpty()) g.renderComponentTooltip(font, lines, mx, my);
            return;
        }
        Entry e = paletteAt(mx, my);
        if (e != null) {
            g.renderComponentTooltip(font, List.of(Component.literal(e.name).withStyle(s -> s.withColor(TEXT)),
                    Component.literal(e.says).withStyle(s -> s.withColor(GREY))), mx, my);
            return;
        }
        int[] c = cellAt(mx, my);
        if (c == null || dragged) {
            RoutinePayloads.State s = RoutineClient.state;
            if (s != null && sharedView && mx >= lx && mx < lx + lw && my >= ly + 12 && my < ly + lh) { // 0.26.4
                int i = (int) ((my - ly - 12) / ROW) + listScroll;
                if (i >= 0 && i < s.shared().size()) g.renderComponentTooltip(font, List.of(Component.literal(s.shared().get(i)),
                        Component.translatable("maidbrain.routines.shared_import").withStyle(st -> st.withColor(GREY))), mx, my);
                return;
            }
            if (s != null && mx >= lx && mx < lx + lw && my >= ly + 12 && my < ly + lh) {
                int i = (int) ((my - ly - 12) / ROW) + listScroll;
                if (i >= 0 && i < s.routines().size()) {
                    RoutinePayloads.Info r = s.routines().get(i);
                    List<Component> lines = new ArrayList<>();
                    lines.add(Component.literal(r.name()));
                    lines.add(Component.translatable("maidbrain.routines.by", r.author().isEmpty() ? Component.translatable("maidbrain.routines.you")
                            : Component.literal(r.author())).withStyle(st -> st.withColor(GREY)));
                    lines.add(Component.translatable(r.fits() ? "maidbrain.routines.list_fits" : "maidbrain.routines.list_too_big", r.pieces(), grid, grid)
                            .withStyle(st -> st.withColor(r.fits() ? GREEN : RED)));
                    if (r.name().equalsIgnoreCase(s.taskRoutine())) lines.add(Component.translatable(s.onTask() ? "maidbrain.routines.hers" : "maidbrain.routines.hers_kept")
                            .withStyle(st -> st.withColor(s.onTask() ? PINK : GREY)));
                    g.renderComponentTooltip(font, lines, mx, my);
                }
            }
            return;
        }
        Grid.Piece p = board.at(c[0], c[1]);
        if (p == null) return;
        long k = Grid.key(c[0], c[1]);
        List<Component> lines = new ArrayList<>();
        Object node = nodes.get(k);
        String head = switch (p.type) {
            case Grid.START -> "Start";
            case Grid.ELSE -> "Else";
            case Grid.UNTIL -> "Until";
            case Grid.CONNECTOR -> "Connector";
            case Grid.STEP -> node instanceof Program.Step s && p.type.equals(Grid.STEP) ? Render.step(s) : RoutineIcons.step(p.name);
            default -> node instanceof Program.ItemValue iv ? (iv.arg != null ? "{" + iv.arg + "}" : iv.isSpecial() ? Render.items(iv) : iv.item.isBlank() ? "an item" : iv.item)
                    : node instanceof Program.Value v ? Render.value(v) : settable(p) ? String.valueOf(p.value) : p.name;
        };
        lines.add(Component.literal(head).withStyle(s -> s.withColor(TEXT)));
        if (p.name.equals(Grid.ITEM) && kindOf(k, p).equals("items")) { // 0.17.8: how many
            Grid.Piece n = p.side("count") < 0 ? null : countPiece(k, p);
            String how = node instanceof Program.ItemValue iv && iv.isSpecial() ? "" : n == null
                    ? Component.translatable("maidbrain.routines.count_none").getString()
                    : node instanceof Program.ItemValue iv && iv.count != null ? "how many: " + (iv.count instanceof Program.Const cc && cc.value instanceof Double d
                    ? number(d) : Render.value(iv.count)) : Component.translatable("maidbrain.routines.count_piece").getString();
            if (!how.isEmpty()) lines.add(Component.literal(how).withStyle(s -> s.withColor(GREY)));
        }
        if (p.type.equals(Grid.VALUE) && !p.name.equals("const")) {
            Spec.Fn f = Spec.OPS.containsKey(p.name) ? Spec.OPS.get(p.name) : Spec.SENSORS.get(p.name);
            if (f != null) lines.add(Component.literal(f.says()).withStyle(s -> s.withColor(GREY)));
        }
        StringBuilder sides = new StringBuilder();
        for (int i = 0; i < 4; i++) if (p.sides[i] != null) sides.append(sides.isEmpty() ? "" : "  ").append(ARROWS[i]).append(' ').append(p.sides[i]);
        if (!sides.isEmpty()) lines.add(Component.literal(sides.toString()).withStyle(s -> s.withColor(DIM)));
        for (Problem q : problems) {
            Long qk = cellOf(q);
            if (qk != null && qk == k) lines.add(Component.literal((q.error() ? "✗ " : "! ") + q.message()).withStyle(s -> s.withColor(q.error() ? RED : AMBER)));
        }
        g.renderComponentTooltip(font, lines, mx, my);
    }
}
