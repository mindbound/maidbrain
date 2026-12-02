package local.maidbrain.client;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.net.Payloads;
import local.maidbrain.net.Payloads.Action;
import local.maidbrain.net.Payloads.Line;
import local.maidbrain.net.Payloads.MaidEntry;
import local.maidbrain.net.Payloads.Status;
import local.maidbrain.net.Payloads.Target;
import local.maidbrain.net.Payloads.TaskOption;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The chat screen and maid console: your maids in reach on the left (click one to talk to her, Ctrl+click or the box to
 * add more, "All" for everyone), and on the right the shown maid's status, buttons that act on every ticked maid
 * (follow or stay home, sit or stand, item pickup, task, schedule), her conversation, and the message line. It doesn't
 * pause the game, so replies arrive while it's open; it stays open after sending.
 */
@OnlyIn(Dist.CLIENT)
public final class MaidBrainScreen extends Screen {
    private static final int ROW_H = 16;
    private static final int LINE_H = 10;
    private static final int POP_ROW = 14;
    private static final int MAID_COLOUR = 0xFF9FD0;
    /** The status block (three lines) and the button row above the conversation. */
    private static final int STATUS_H = 42, BUTTONS_H = 16;
    /** 0.17.4 (the user's wish): as large as the routines editor (it was 460 × 290), up to 1920 × 1080 at GUI scale 2. */
    static final int MAX_W = RoutineScreen.MAX_W, MAX_H = RoutineScreen.MAX_H;
    private static final int SELF_COLOUR = 0xC8B4F0, REPORT_COLOUR = 0xFFC860, NEWS_COLOUR = 0xA9CCE3; // 0.21.4: news reports (✉) in a calm blue
    private static final String[] SCHEDULES = {"DAY", "NIGHT", "ALL"};
    /** The notices section under the panel: a tab hanging from its bottom edge, and the box it opens. */
    private static final int ALERT_TAB_H = 12, ALERT_MIN_PANEL_H = 180;
    private static final int ALERT_BG = 0xE0201810, ALERT_EDGE = 0xFFC08A40, ALERT_TITLE = 0xFF000000 | REPORT_COLOUR, ALERT_TEXT = 0xFFE8DCC8;

    @Nullable private final UUID preselect;
    private final LinkedHashSet<UUID> recipients = new LinkedHashSet<>();
    @Nullable private UUID viewed;
    private boolean selectionReady;
    private boolean opened;
    private int ticks;
    private int listScroll;
    private int convScroll;
    private int recall = -1;
    private String recallDraft = "";

    private EditBox input;
    private Button sendButton;
    private Button allButton;
    private Button followButton, sitButton, pickupButton, taskButton, scheduleButton, aiButton;
    /** The conversation box shows her journal instead of the conversation (read only). */
    private boolean journal;
    /** 0.13.0: the Mind tab is shown (her plan and her trace); her status on one line, no console row. */
    private boolean mind;
    @Nullable private MindPanel mindPanel;

    private enum Popup { NONE, TASK, SCHEDULE }
    private Popup popup = Popup.NONE;
    private int popupScroll;

    // layout
    private int px, py, pw, ph, lx, ly, lw, lh, cx, cy, cw, ch;
    /** Top of the conversation box. */
    private int ct;

    // notices section: wrapped lines, the tab, the open box (0 high when closed), its scroll, and what it was built for
    private List<FormattedCharSequence> alertLines = List.of();
    private int alertTabW, alertBoxH, alertScroll;
    private String alertSig = "";

    // wrapped journal cache
    private List<FormattedCharSequence> wrappedJournal = List.of();
    private int journalVersion = -1, journalWidth = -1;
    @Nullable private UUID journalFor;

    // wrapped conversation cache
    private List<FormattedCharSequence> wrapped = List.of();
    private int wrappedVersion = -1, wrappedWidth = -1;
    @Nullable private UUID wrappedFor;

    private MaidBrainScreen(@Nullable UUID preselect) {
        super(Component.translatable("maidbrain.screen.title"));
        this.preselect = preselect;
    }

    /** Opens the screen, with this maid selected if given (from TLM's maid screen). */
    public static void open(@Nullable UUID preselect) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) return;
        if (!mc.getConnection().hasChannel(Payloads.Open.TYPE)) {
            mc.player.displayClientMessage(Component.translatable("maidbrain.error.no_server_mod").withStyle(ChatFormatting.RED), false);
            return;
        }
        // Coming from TLM's maid screen: close its container properly first.
        if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        mc.setScreen(new MaidBrainScreen(preselect));
    }

    @Nullable
    UUID viewed() {
        return viewed;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        String text = input != null ? input.getValue() : ClientState.draft;
        pw = Math.min(width - 16, MAX_W);
        ph = Math.min(height - 16, MAX_H);
        px = (width - pw) / 2;
        int reserve = layoutAlerts();
        py = Math.max(4, (height - ph - reserve) / 2);
        lw = Math.min(pw >= RoutineScreen.WIDE ? 180 : 150, pw / 3);
        lx = px + 6;
        ly = py + 20;
        lh = ph - 20 - 30;
        cx = lx + lw + 8;
        cw = px + pw - 6 - cx;
        cy = ly;
        ch = ph - 20 - 30 - 12;
        ct = cy + 12 + STATUS_H + BUTTONS_H + 6;
        if (mindPanel == null) mindPanel = new MindPanel(font);
        int rowY = py + ph - 25;

        allButton = addRenderableWidget(Button.builder(Component.translatable("maidbrain.screen.all"), b -> toggleAll())
                .bounds(lx, rowY, lw, 20).build());
        input = new EditBox(font, cx, rowY, cw - 52, 20, Component.translatable("maidbrain.screen.input")) {
            // Leave room for the "_" cursor after the last character: vanilla draws it past the box's edge when the
            // text fills the box.
            @Override
            public int getInnerWidth() {
                return super.getInnerWidth() - MaidBrainScreen.this.font.width("_");
            }
        };
        input.setMaxLength(Payloads.MAX_MESSAGE);
        input.setValue(text);
        input.setHint(Component.translatable("maidbrain.screen.input_hint").withStyle(ChatFormatting.DARK_GRAY));
        addRenderableWidget(input);
        sendButton = addRenderableWidget(Button.builder(Component.translatable("maidbrain.screen.send"), b -> send())
                .bounds(cx + cw - 48, rowY, 48, 20).build());

        int by = cy + 12 + STATUS_H;
        followButton = addRenderableWidget(Button.builder(Component.empty(), b -> command(followAction(), "")).bounds(cx, by, 40, BUTTONS_H).build());
        sitButton = addRenderableWidget(Button.builder(Component.empty(), b -> command(sitAction(), "")).bounds(cx, by, 40, BUTTONS_H).build());
        pickupButton = addRenderableWidget(Button.builder(Component.empty(), b -> command(pickupAction(), "")).bounds(cx, by, 40, BUTTONS_H).build());
        taskButton = addRenderableWidget(Button.builder(Component.translatable("maidbrain.screen.task"), b -> togglePopup(Popup.TASK)).bounds(cx, by, 40, BUTTONS_H).build());
        scheduleButton = addRenderableWidget(Button.builder(Component.translatable("maidbrain.screen.schedule"), b -> togglePopup(Popup.SCHEDULE)).bounds(cx, by, 40, BUTTONS_H).build());
        // TLM's own AI chat screen for the maid shown (her persona, AI settings, history), at the row's right end
        aiButton = addRenderableWidget(Button.builder(Component.translatable("maidbrain.screen.ai"), b -> openAiChat()).bounds(cx, by, 40, BUTTONS_H).build());
        popup = Popup.NONE;

        setInitialFocus(input);
        updateButtons();

        if (!opened) {
            opened = true;
            PacketDistributor.sendToServer(new Payloads.Open());
            if (ClientState.listReceived) onListUpdated();
        }
    }

    /**
     * Wraps the notices and makes room for their section under the panel (the panel gets shorter when the screen is
     * low, down to {@link #ALERT_MIN_PANEL_H}; then the open box gets what's left). Returns the height used below it.
     */
    private int layoutAlerts() {
        List<Payloads.Alert> alerts = ClientState.alerts;
        alertSig = alertSignature();
        alertLines = List.of();
        alertBoxH = 0;
        if (alerts.isEmpty()) return 0;
        Component tab = Component.translatable(ClientState.alertsOpen ? "maidbrain.screen.alerts.open" : "maidbrain.screen.alerts",
                alerts.size());
        alertTabW = font.width(tab) + 10;
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Payloads.Alert a : alerts) {
            if (!lines.isEmpty()) lines.add(FormattedCharSequence.EMPTY);
            lines.addAll(font.split(Component.literal("• ").append(a.text()), pw - 16));
        }
        alertLines = lines;
        if (ClientState.alertsOpen) {
            int full = lines.size() * LINE_H + 8;
            alertBoxH = Math.min(full, Math.max(LINE_H * 3 + 8, height / 4));
            ph = Math.min(MAX_H, height - 16 - ALERT_TAB_H - alertBoxH);
            if (ph < ALERT_MIN_PANEL_H) {
                ph = Math.min(MAX_H, Math.max(ALERT_MIN_PANEL_H, height - 16 - ALERT_TAB_H));
                alertBoxH = Math.max(0, Math.min(full, height - 8 - ph - ALERT_TAB_H));
            }
        } else {
            ph = Math.min(MAX_H, Math.max(Math.min(ALERT_MIN_PANEL_H, height - 16), height - 16 - ALERT_TAB_H));
        }
        alertScroll = Math.max(0, Math.min(alertScroll, Math.max(0, alertLines.size() - alertBoxVisible())));
        return ALERT_TAB_H + alertBoxH;
    }

    private String alertSignature() {
        StringBuilder b = new StringBuilder().append(ClientState.alertsOpen);
        for (Payloads.Alert a : ClientState.alerts) b.append('|').append(a.id()).append('=').append(a.text().getString().hashCode());
        return b.toString();
    }

    private int alertBoxVisible() {
        return Math.max(0, (alertBoxH - 8) / LINE_H);
    }

    private boolean onAlertTab(double mx, double my) {
        return !ClientState.alerts.isEmpty() && mx >= px + 6 && mx < px + 6 + alertTabW && my >= py + ph && my < py + ph + ALERT_TAB_H;
    }

    private boolean onAlertBox(double mx, double my) {
        int top = py + ph + ALERT_TAB_H;
        return alertBoxH > 0 && mx >= px && mx < px + pw && my >= top && my < top + alertBoxH;
    }

    // --- selection ------------------------------------------------------------------------------------------------

    void onListUpdated() {
        if (!alertSignature().equals(alertSig)) rebuildWidgets(); // notices came, went or changed: lay out again
        if (!selectionReady) {
            selectionReady = true;
            if (preselect != null && ClientState.entry(preselect) != null) {
                recipients.add(preselect);
                viewed = preselect;
            } else {
                for (UUID id : ClientState.lastRecipients) if (ClientState.entry(id) != null) recipients.add(id);
                viewed = ClientState.lastViewed != null && ClientState.entry(ClientState.lastViewed) != null
                        ? ClientState.lastViewed : recipients.stream().findFirst().orElse(null);
                if (recipients.isEmpty() && !ClientState.maids.isEmpty()) {
                    viewed = ClientState.maids.getFirst().id(); // the nearest
                    recipients.add(viewed);
                }
            }
            if (viewed != null) ClientState.UNREAD.remove(viewed);
            sendWatch();
        } else if (recipients.removeIf(id -> ClientState.entry(id) == null)) {
            sendWatch();
        }
        updateButtons();
    }

    void onHistoryUpdated(UUID maid) {
        if (maid.equals(viewed)) {
            ClientState.UNREAD.remove(maid);
            convScroll = 0;
        }
    }

    private void select(UUID id, boolean add) {
        if (add) {
            if (!recipients.remove(id)) {
                recipients.add(id);
                viewed = id;
            } else if (id.equals(viewed) && !recipients.isEmpty()) {
                viewed = recipients.getFirst();
            }
        } else {
            recipients.clear();
            recipients.add(id);
            viewed = id;
        }
        if (viewed != null) ClientState.UNREAD.remove(viewed);
        convScroll = 0;
        popup = Popup.NONE;
        sendWatch();
        if (journal) requestJournal(true);
        if (mind) mindPanel.show(viewed, viewed == null ? "" : ClientState.nameOf(viewed));
        updateButtons();
    }

    private void toggleAll() {
        if (allSelected()) {
            recipients.clear();
        } else {
            for (MaidEntry e : ClientState.maids) recipients.add(e.id());
            if (viewed == null && !recipients.isEmpty()) viewed = recipients.getFirst();
        }
        sendWatch();
        updateButtons();
        setFocused(input);
    }

    private boolean allSelected() {
        return !ClientState.maids.isEmpty() && ClientState.maids.stream().allMatch(e -> recipients.contains(e.id()));
    }

    private void sendWatch() {
        LinkedHashSet<UUID> w = new LinkedHashSet<>();
        if (viewed != null) w.add(viewed);
        w.addAll(recipients);
        PacketDistributor.sendToServer(new Payloads.Watch(List.copyOf(w)));
    }

    @Nullable
    private Status viewedStatus() {
        MaidEntry e = viewed == null ? null : ClientState.entry(viewed);
        return e == null ? null : e.status();
    }

    // --- console --------------------------------------------------------------------------------------------------

    private Action followAction() {
        Status s = viewedStatus();
        return s != null && s.home() ? Action.FOLLOW : Action.STAY;
    }

    private Action sitAction() {
        Status s = viewedStatus();
        return s != null && s.sitting() ? Action.STAND : Action.SIT;
    }

    private Action pickupAction() {
        Status s = viewedStatus();
        return s != null && s.pickup() ? Action.PICKUP_OFF : Action.PICKUP_ON;
    }

    /** Applies to every ticked maid. */
    private void command(Action action, String value) {
        if (recipients.isEmpty()) return;
        ClientState.notice = null;
        PacketDistributor.sendToServer(new Payloads.Command(List.copyOf(recipients), action, value));
        popup = Popup.NONE;
        setFocused(input);
    }

    private void togglePopup(Popup p) {
        if (popup == p) {
            popup = Popup.NONE;
        } else {
            popup = p;
            popupScroll = 0;
            if (p == Popup.TASK && viewed != null) {
                ClientState.TASK_OPTIONS.remove(viewed);
                PacketDistributor.sendToServer(new Payloads.TaskOptionsRequest(viewed));
            }
        }
        setFocused(input);
    }

    private void updateButtons() {
        if (sendButton == null) return;
        sendButton.active = ClientState.llmEnabled && !recipients.isEmpty() && !input.getValue().isBlank();
        allButton.active = !ClientState.maids.isEmpty();
        allButton.setMessage(Component.translatable(allSelected() ? "maidbrain.screen.none" : "maidbrain.screen.all"));

        boolean can = !recipients.isEmpty() && viewedStatus() != null;
        for (Button b : List.of(followButton, sitButton, pickupButton, taskButton, scheduleButton, aiButton)) b.visible = !mind; // Mind: no console row
        followButton.setMessage(Component.translatable(followAction() == Action.FOLLOW ? "maidbrain.screen.follow" : "maidbrain.screen.stay"));
        sitButton.setMessage(Component.translatable(sitAction() == Action.SIT ? "maidbrain.screen.sit" : "maidbrain.screen.stand"));
        pickupButton.setMessage(Component.translatable(pickupAction() == Action.PICKUP_ON ? "maidbrain.screen.pickup_on" : "maidbrain.screen.pickup_off"));
        Tooltip tip = Tooltip.create(Component.translatable("maidbrain.screen.applies_to", recipients.size()));
        int x = cx;
        for (Button b : List.of(followButton, sitButton, pickupButton, taskButton, scheduleButton)) {
            b.active = can;
            b.setTooltip(tip);
            b.setWidth(font.width(b.getMessage()) + 10);
            b.setX(x);
            x += b.getWidth() + 3;
        }
        if (!can) popup = Popup.NONE;

        MaidEntry shown = viewed == null ? null : ClientState.entry(viewed);
        Component why = shown == null ? null : TlmAiChat.whyNot(shown.entityId());
        aiButton.active = shown != null && why == null;
        aiButton.setTooltip(Tooltip.create(why != null ? why
                : Component.translatable("maidbrain.screen.ai.tooltip", shown == null ? Component.empty() : shown.name())));
        aiButton.setWidth(font.width(aiButton.getMessage()) + 10);
        aiButton.setX(Math.max(x, cx + cw - aiButton.getWidth()));
    }

    // --- the Chat and Journal tabs, at the right end of the "To:" line ---------------------------------------------

    /** The tabs' spans: {chat from, chat to, journal from, journal to, mind from, mind to}; null when no maid is shown. */
    @Nullable
    private int[] tabs() {
        if (viewed == null) return null;
        int chw = font.width(Component.translatable("maidbrain.screen.tab.chat"));
        int jw = font.width(Component.translatable("maidbrain.screen.tab.journal"));
        int mw = font.width(Component.translatable("maidbrain.screen.tab.mind"));
        int sep = font.width(" | ");
        int mx = cx + cw - mw;
        int jx = mx - sep - jw;
        int chx = jx - sep - chw;
        return new int[]{chx, chx + chw, jx, jx + jw, mx, mx + mw};
    }

    /** 0.17.0: "▶ Routines" left of the tabs (it opens the routine editor for the maid shown): {from, to}, or null. */
    @Nullable
    private int[] routinesLink() {
        int[] t = tabs();
        if (t == null || ClientState.entry(viewed) == null) return null;
        int w = font.width(Component.translatable("maidbrain.screen.routines"));
        int to = t[0] - font.width(" | ");
        return new int[]{to - w, to};
    }

    private boolean onRoutinesLink(double mx, double my) {
        int[] r = routinesLink();
        return r != null && my >= cy - 2 && my < cy + 10 && mx >= r[0] && mx < r[1];
    }

    private boolean onTabs(double mx, double my) {
        return my >= cy - 2 && my < cy + 10 && tabs() != null && mx >= tabs()[0] && mx < tabs()[5];
    }

    private void renderTabs(GuiGraphics g, int mx, int my) {
        int[] t = tabs();
        if (t == null) return;
        boolean over = onTabs(mx, my);
        boolean overChat = over && mx < t[1], overJournal = over && mx >= t[2] && mx < t[3], overMind = over && mx >= t[4];
        tab(g, "maidbrain.screen.tab.chat", t[0], !journal && !mind, overChat);
        g.drawString(font, " | ", t[1], cy, 0xFF5A5060, false);
        tab(g, "maidbrain.screen.tab.journal", t[2], journal, overJournal);
        g.drawString(font, " | ", t[3], cy, 0xFF5A5060, false);
        tab(g, "maidbrain.screen.tab.mind", t[4], mind, overMind);
        int[] r = routinesLink();
        if (r != null) {
            boolean overLink = onRoutinesLink(mx, my);
            g.drawString(font, Component.translatable("maidbrain.screen.routines"), r[0], cy, overLink ? 0xFFFFFFFF : 0xFFB8A8C8, false);
            if (overLink) g.fill(r[0], cy + 9, r[1], cy + 10, 0xFFFFFFFF);
            g.drawString(font, " | ", r[1], cy, 0xFF5A5060, false);
            if (overLink) setTooltipForNextRenderPass(Component.translatable("maidbrain.screen.routines.tooltip", ClientState.nameOf(viewed)));
        }
        if (overJournal && !journal) {
            setTooltipForNextRenderPass(Component.translatable("maidbrain.screen.journal.tooltip", ClientState.nameOf(viewed)));
        } else if (overMind && !mind) {
            setTooltipForNextRenderPass(Component.translatable("maidbrain.screen.mind.tooltip", ClientState.nameOf(viewed)));
        }
    }

    /** The box's top: under the status and console on Chat and Journal; under the one-line status on Mind. */
    private int boxTop() {
        return mind ? cy + 12 + 14 : ct;
    }

    /** Shows one of the three tabs. */
    private void showTab(int which) {
        boolean wasJournal = journal;
        journal = which == 1;
        mind = which == 2;
        convScroll = 0;
        popup = Popup.NONE;
        if (journal && !wasJournal) requestJournal(true);
        if (mind) mindPanel.show(viewed, viewed == null ? "" : ClientState.nameOf(viewed));
        updateButtons();
        setFocused(input);
    }

    boolean mindShown() {
        return mind;
    }

    private void tab(GuiGraphics g, String key, int x, boolean active, boolean hover) {
        Component c = Component.translatable(key).withStyle(st -> st.withUnderlined(active));
        g.drawString(font, c, x, cy, active ? 0xFF000000 | REPORT_COLOUR : hover ? 0xFFE8DCF0 : 0xFF8A8090, false);
    }

    private void toggleJournal() {
        showTab(journal ? 0 : 1);
    }

    /** Asks for her journal: all of it (the newest page) or what's new since the last page. */
    private void requestJournal(boolean full) {
        if (viewed == null) return;
        ClientState.JournalCache c = ClientState.JOURNALS.get(viewed);
        PacketDistributor.sendToServer(new Payloads.JournalRequest(viewed, full || c == null ? -1 : c.next()));
    }

    boolean journalShown() {
        return journal;
    }

    /** 0.17.0: the routine editor, for the maid shown (her grid, her routine). */
    private void openRoutines() {
        MaidEntry shown = viewed == null ? null : ClientState.entry(viewed);
        if (shown == null || minecraft == null) return;
        minecraft.setScreen(new RoutineScreen(shown.id(), shown.name(), this));
    }

    private void openAiChat() {
        MaidEntry shown = viewed == null ? null : ClientState.entry(viewed);
        if (shown != null) TlmAiChat.open(shown.entityId());
    }

    // --- sending --------------------------------------------------------------------------------------------------

    private void send() {
        String message = input.getValue().strip();
        if (message.isEmpty() || recipients.isEmpty() || minecraft == null || minecraft.player == null) return;
        List<Target> targets = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (UUID id : recipients) {
            MaidEntry e = ClientState.entry(id);
            if (e == null) continue;
            String name = e.name().getString();
            names.add(name);
            targets.add(new Target(id, name, ModelDescriptions.of(e)));
        }
        if (targets.isEmpty()) return;
        String language = minecraft.getLanguageManager().getSelected();
        ClientState.onSending();
        PacketDistributor.sendToServer(new Payloads.Send(message, language, targets));
        if (MaidBrainConfig.ECHO_TO_CHAT.get()) {
            minecraft.player.displayClientMessage(Component.translatable("maidbrain.chat.echo",
                    minecraft.player.getName().getString(), String.join(", ", names), message).withStyle(ChatFormatting.GRAY), false);
        }
        ClientState.rememberSent(message);
        input.setValue("");
        recall = -1;
        convScroll = 0;
        updateButtons();
    }

    private void recall(int dir) {
        List<String> sent = List.copyOf(ClientState.SENT);
        if (sent.isEmpty()) return;
        if (recall == -1) recallDraft = input.getValue();
        int next = Math.max(-1, Math.min(sent.size() - 1, recall + dir));
        if (next == recall) return;
        recall = next;
        input.setValue(recall == -1 ? recallDraft : sent.get(recall));
        input.moveCursorToEnd(false);
    }

    // --- input ----------------------------------------------------------------------------------------------------

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (mind && mindPanel.key(key, scan, mods)) return true; // 0.25.1: a mark's note being written
        if (key == GLFW.GLFW_KEY_ESCAPE && popup != Popup.NONE) {
            popup = Popup.NONE;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            send();
            return true;
        }
        if (getFocused() == input && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN)) {
            recall(key == GLFW.GLFW_KEY_UP ? 1 : -1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            int page = Math.max(1, (cy + ch - boxTop()) / LINE_H - 1);
            if (mind) {
                for (int i = 0; i < page; i += 3) mindPanel.scroll(key == GLFW.GLFW_KEY_PAGE_UP ? 1 : -1);
            } else {
                convScroll = Math.max(0, convScroll + (key == GLFW.GLFW_KEY_PAGE_UP ? page : -page));
            }
            return true;
        }
        boolean r = super.keyPressed(key, scan, mods);
        updateButtons();
        return r;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (mind && mindPanel.typed(c, mods)) return true; // 0.25.1
        boolean r = super.charTyped(c, mods);
        recall = -1;
        updateButtons();
        return r;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (popup == Popup.NONE && button == 0 && onAlertTab(mx, my)) {
            ClientState.alertsOpen = !ClientState.alertsOpen;
            rebuildWidgets();
            setFocused(input);
            return true;
        }
        if (popup != Popup.NONE) {
            PopupBox box = popupBox();
            if (box != null && box.contains(mx, my)) {
                if (button == 0) clickPopup(box, my);
                return true;
            }
            // a click elsewhere closes it; on its own button, the button's toggle does
            boolean onAnchor = (popup == Popup.TASK ? taskButton : scheduleButton).isMouseOver(mx, my);
            if (!onAnchor) {
                popup = Popup.NONE;
                return true;
            }
        }
        if (button == 0 && onRoutinesLink(mx, my)) { // 0.17.0
            openRoutines();
            return true;
        }
        if (button == 0 && onTabs(mx, my)) {
            int[] t = tabs();
            showTab(mx < t[1] ? 0 : mx < t[3] ? 1 : 2);
            return true;
        }
        if (mind && button == 0 && mx >= cx && mx < cx + cw && my >= boxTop() && my < cy + ch
                && mindPanel.click(mx, my, cx + 2, boxTop() + 1, cw - 6, cy + ch)) {
            setFocused(input);
            return true;
        }
        int rowsTop = ly + 12;
        int rows = (lh - 12) / ROW_H;
        if (button == 0 && mx >= lx && mx < lx + lw && my >= rowsTop && my < rowsTop + rows * ROW_H) {
            int i = (int) ((my - rowsTop) / ROW_H) + listScroll;
            if (i < ClientState.maids.size()) {
                boolean add = mx < lx + 13 || hasControlDown() || hasShiftDown();
                select(ClientState.maids.get(i).id(), add);
                setFocused(input);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (onAlertBox(mx, my)) {
            alertScroll = Math.max(0, Math.min(Math.max(0, alertLines.size() - alertBoxVisible()), alertScroll - (int) Math.signum(sy)));
            return true;
        }
        PopupBox box = popup == Popup.NONE ? null : popupBox();
        if (box != null && box.contains(mx, my)) {
            popupScroll = Math.max(0, Math.min(Math.max(0, box.total - box.visible), popupScroll - (int) Math.signum(sy)));
            return true;
        }
        if (mx >= lx && mx < lx + lw && my >= ly && my < ly + lh) {
            int rows = (lh - 12) / ROW_H;
            listScroll = Math.max(0, Math.min(Math.max(0, ClientState.maids.size() - rows), listScroll - (int) Math.signum(sy)));
            return true;
        }
        if (mx >= cx && mx < cx + cw && my >= boxTop() && my < cy + ch) {
            if (mind) mindPanel.scroll(sy);
            else convScroll = Math.max(0, convScroll + (int) Math.signum(sy) * 3);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks % 40 == 0) PacketDistributor.sendToServer(new Payloads.Open());
        if (journal && ticks % 60 == 30) requestJournal(false);
        if (mind) mindPanel.tick(ticks);
        updateButtons();
    }

    @Override
    public void removed() {
        PacketDistributor.sendToServer(new Payloads.Close());
        ClientState.lastViewed = viewed;
        ClientState.lastRecipients.clear();
        ClientState.lastRecipients.addAll(recipients);
        ClientState.draft = input == null ? "" : input.getValue();
    }

    // --- popups ---------------------------------------------------------------------------------------------------

    /** One row of a popup: what it shows and what clicking it does. */
    private record PopupEntry(Component label, @Nullable ItemStack icon, boolean enabled, boolean current,
                              List<Component> tooltip, Action action, String value) {}

    private record PopupBox(int x, int y, int w, int visible, int total, List<PopupEntry> entries) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + Math.max(1, visible) * POP_ROW + 4;
        }
    }

    private List<PopupEntry> popupEntries() {
        List<PopupEntry> out = new ArrayList<>();
        Status s = viewedStatus();
        if (popup == Popup.TASK) {
            List<TaskOption> options = viewed == null ? null : ClientState.TASK_OPTIONS.get(viewed);
            if (options == null) return out;
            for (TaskOption o : options) {
                IMaidTask task = TaskManager.findTask(o.id()).orElse(null);
                Component name = task != null ? task.getName() : Component.literal(o.id().toString());
                ItemStack icon = task != null ? task.getIcon() : ItemStack.EMPTY;
                boolean current = s != null && s.task().equals(o.id());
                out.add(new PopupEntry(name, icon, o.enabled(), current, o.tooltip(), Action.TASK, o.id().toString()));
            }
        } else if (popup == Popup.SCHEDULE) {
            for (int i = 0; i < SCHEDULES.length; i++) {
                Component name = Component.translatable("gui.touhou_little_maid.schedule." + SCHEDULES[i].toLowerCase(java.util.Locale.ROOT));
                out.add(new PopupEntry(name, null, true, s != null && s.schedule() == i, List.of(), Action.SCHEDULE, SCHEDULES[i]));
            }
        }
        return out;
    }

    @Nullable
    private PopupBox popupBox() {
        Button anchor = popup == Popup.TASK ? taskButton : popup == Popup.SCHEDULE ? scheduleButton : null;
        if (anchor == null) return null;
        List<PopupEntry> entries = popupEntries();
        int w = popup == Popup.TASK ? 170 : 100;
        for (PopupEntry e : entries) w = Math.max(w, font.width(e.label()) + (e.icon() != null ? 32 : 16));
        int x = Math.min(anchor.getX(), px + pw - 4 - w);
        int y = anchor.getY() + anchor.getHeight() + 1;
        int fit = Math.max(1, (py + ph - 6 - y - 4) / POP_ROW);
        int visible = Math.min(Math.max(1, entries.size()), fit);
        popupScroll = Math.max(0, Math.min(popupScroll, Math.max(0, entries.size() - visible)));
        return new PopupBox(x, y, w, visible, entries.size(), entries);
    }

    private void clickPopup(PopupBox box, double my) {
        int i = (int) ((my - box.y - 2) / POP_ROW) + popupScroll;
        if (i < 0 || i >= box.entries.size()) return;
        PopupEntry e = box.entries.get(i);
        if (e.enabled()) command(e.action(), e.value());
    }

    private void renderPopup(GuiGraphics g, int mx, int my) {
        PopupBox box = popupBox();
        if (box == null) return;
        // draw what's batched so far first, or the text under the popup lands on top of it
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        int h = Math.max(1, box.visible) * POP_ROW + 4;
        g.fill(box.x, box.y, box.x + box.w, box.y + h, 0xFF101018);
        g.renderOutline(box.x, box.y, box.w, h, 0xFF8A7090);
        PopupEntry hovered = null;
        if (box.entries.isEmpty()) {
            g.drawString(font, Component.translatable("maidbrain.screen.loading"), box.x + 6, box.y + 5, 0xFF8A8090, false);
        }
        for (int r = 0; r < box.visible && r + popupScroll < box.entries.size(); r++) {
            PopupEntry e = box.entries.get(r + popupScroll);
            int y = box.y + 2 + r * POP_ROW;
            boolean hover = mx >= box.x && mx < box.x + box.w && my >= y && my < y + POP_ROW;
            if (hover) {
                hovered = e;
                if (e.enabled()) g.fill(box.x + 1, y, box.x + box.w - 1, y + POP_ROW, 0x40FFFFFF);
            }
            int tx = box.x + 6;
            if (e.icon() != null) {
                if (!e.icon().isEmpty()) smallItem(g, e.icon(), tx, y + 1, 0.75f);
                tx += 16;
            }
            int colour = !e.enabled() ? 0xFF6A6070 : e.current() ? (0xFF000000 | MAID_COLOUR) : 0xFFFFFFFF;
            g.drawString(font, e.label(), tx, y + 3, colour, false);
            if (e.current()) g.drawString(font, "•", box.x + box.w - 10, y + 3, 0xFF000000 | MAID_COLOUR, false);
        }
        if (box.total > box.visible) {
            int barH = Math.max(6, h * box.visible / box.total);
            int barY = box.y + (h - barH) * popupScroll / Math.max(1, box.total - box.visible);
            g.fill(box.x + box.w - 2, barY, box.x + box.w, barY + barH, 0xFF8A7090);
        }
        g.pose().popPose();
        if (hovered != null && !hovered.tooltip().isEmpty()) {
            List<Component> tip = new ArrayList<>();
            tip.add(hovered.label().copy().withStyle(ChatFormatting.WHITE));
            tip.addAll(hovered.tooltip());
            g.renderComponentTooltip(font, tip, mx, my);
        }
    }

    static void smallItem(GuiGraphics g, ItemStack stack, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    // --- drawing --------------------------------------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        g.fill(px, py, px + pw, py + ph, 0xE0181420);
        g.renderOutline(px, py, pw, ph, 0xFF6A5070);
        g.fill(lx - 2, ly - 2, lx + lw + 2, ly + lh + 2, 0x60000000);
        g.fill(cx - 2, boxTop() - 2, cx + cw + 2, cy + ch + 2, 0x60000000);
        if (!ClientState.alerts.isEmpty()) {
            int top = py + ph;
            if (alertBoxH > 0) {
                g.fill(px, top + ALERT_TAB_H, px + pw, top + ALERT_TAB_H + alertBoxH, ALERT_BG);
                g.renderOutline(px, top + ALERT_TAB_H - 1, pw, alertBoxH + 1, ALERT_EDGE);
            }
            g.fill(px + 6, top, px + 6 + alertTabW, top + ALERT_TAB_H, ALERT_BG);
            g.fill(px + 6, top + ALERT_TAB_H - 1, px + 7, top + ALERT_TAB_H, ALERT_EDGE);
            g.renderOutline(px + 6, top - 1, alertTabW, ALERT_TAB_H + (alertBoxH > 0 ? 0 : 1), ALERT_EDGE);
            if (alertBoxH > 0) g.fill(px + 7, top + ALERT_TAB_H - 1, px + 5 + alertTabW, top + ALERT_TAB_H, ALERT_BG);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, title, px + 6, py + 6, 0xFFE0C0E8, false);
        Component tokens = ClientState.maxTokens == Integer.MAX_VALUE
                ? Component.translatable("maidbrain.screen.tokens_used", formatTokens(ClientState.tokens))
                : Component.translatable("maidbrain.screen.tokens", formatTokens(ClientState.tokens), formatTokens(ClientState.maxTokens));
        g.drawString(font, tokens, px + pw - 6 - font.width(tokens), py + 6, 0xFF8A8090, false);
        renderList(g, mx, my);
        renderStatus(g);
        renderTabs(g, mx, my);
        if (mind) mindPanel.render(g, cx + 2, boxTop() + 1, cw - 6, cy + ch, mx, my);
        else renderConversation(g);
        renderNotice(g, mx, my);
        renderAlerts(g, mx, my);
        if (popup != Popup.NONE) renderPopup(g, mx, my);
    }

    private void renderAlerts(GuiGraphics g, int mx, int my) {
        if (ClientState.alerts.isEmpty()) return;
        int top = py + ph;
        Component tab = Component.translatable(ClientState.alertsOpen ? "maidbrain.screen.alerts.open" : "maidbrain.screen.alerts",
                ClientState.alerts.size());
        boolean hover = popup == Popup.NONE && onAlertTab(mx, my);
        g.drawString(font, tab, px + 11, top + 2, hover ? 0xFFFFFFFF : ALERT_TITLE, false);
        if (alertBoxH <= 0) return;
        int boxTop = top + ALERT_TAB_H;
        int visible = alertBoxVisible();
        g.enableScissor(px + 1, boxTop, px + pw - 1, boxTop + alertBoxH - 1);
        for (int i = 0; i < visible && i + alertScroll < alertLines.size(); i++) {
            g.drawString(font, alertLines.get(i + alertScroll), px + 8, boxTop + 4 + i * LINE_H, ALERT_TEXT, false);
        }
        g.disableScissor();
        if (alertLines.size() > visible && visible > 0) {
            int h = alertBoxH - 4;
            int barH = Math.max(6, h * visible / alertLines.size());
            int barY = boxTop + 2 + (h - barH) * alertScroll / Math.max(1, alertLines.size() - visible);
            g.fill(px + pw - 4, barY, px + pw - 2, barY + barH, ALERT_EDGE);
        }
    }

    private void renderList(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.translatable("maidbrain.screen.maids", ClientState.range), lx, ly, 0xFFB0A0B8, false);
        int rowsTop = ly + 12;
        List<MaidEntry> maids = ClientState.maids;
        if (maids.isEmpty()) {
            Component c = ClientState.listReceived
                    ? Component.translatable("maidbrain.screen.no_maids", ClientState.range)
                    : Component.translatable("maidbrain.screen.loading");
            g.drawWordWrap(font, c, lx + 2, rowsTop + 2, lw - 4, 0xFF8A8090);
            return;
        }
        int rows = (lh - 12) / ROW_H;
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, maids.size() - rows)));
        for (int r = 0; r < rows && r + listScroll < maids.size(); r++) {
            MaidEntry e = maids.get(r + listScroll);
            int y = rowsTop + r * ROW_H;
            boolean hovered = popup == Popup.NONE && mx >= lx && mx < lx + lw && my >= y && my < y + ROW_H;
            if (e.id().equals(viewed)) g.fill(lx, y, lx + lw, y + ROW_H, 0x50FFFFFF);
            else if (hovered) g.fill(lx, y, lx + lw, y + ROW_H, 0x25FFFFFF);
            // the "send to her" box
            int bx = lx + 2, by = y + 3;
            g.fill(bx, by, bx + 9, by + 9, 0xFF201828);
            g.renderOutline(bx, by, 9, 9, 0xFF8A7090);
            if (recipients.contains(e.id())) g.fill(bx + 2, by + 2, bx + 7, by + 7, 0xFF000000 | MAID_COLOUR);
            // her task's icon
            TaskManager.findTask(e.status().task()).ifPresent(t -> smallItem(g, t.getIcon(), lx + 13, y + 1, 0.75f));

            int nx = lx + 28;
            String dist = e.distance() < 0 ? "-" : String.valueOf(Math.round(e.distance()));
            int distW = font.width(dist);
            String suffix = ClientState.isWaiting(e.id()) ? " " + ".".repeat(1 + (ticks / 8) % 3)
                    : ClientState.UNREAD.contains(e.id()) ? " •" : "";
            int nameW = lx + lw - 3 - distW - 4 - nx - font.width(suffix);
            String name = e.name().getString();
            if (font.width(name) > nameW) name = font.plainSubstrByWidth(name, Math.max(0, nameW - font.width("…"))) + "…";
            g.drawString(font, name, nx, y + 2, 0xFFFFFFFF, false);
            if (!suffix.isEmpty()) g.drawString(font, suffix, nx + font.width(name), y + 2, 0xFF000000 | MAID_COLOUR, false);
            g.drawString(font, dist, lx + lw - 3 - distW, y + 2, 0xFF8A8090, false);
            // a thin health bar under the name
            float hp = e.status().maxHealth() <= 0 ? 0 : Mth.clamp(e.status().health() / e.status().maxHealth(), 0, 1);
            int x1 = lx + lw - 3;
            g.fill(nx, y + 12, x1, y + 14, 0xFF302838);
            int colour = hp > 0.5f ? 0xFF5CC860 : hp > 0.25f ? 0xFFE0C040 : 0xFFE05050;
            g.fill(nx, y + 12, nx + Math.round((x1 - nx) * hp), y + 14, colour);
        }
    }

    private void renderStatus(GuiGraphics g) {
        Component header;
        if (recipients.isEmpty()) {
            header = Component.translatable("maidbrain.screen.select");
        } else {
            String names = recipients.stream().map(ClientState::nameOf).collect(Collectors.joining(", "));
            header = Component.translatable("maidbrain.screen.to", names);
        }
        int[] t = tabs();
        int[] link = routinesLink();
        g.drawString(font, clip(header.getString(), t == null ? cw : (link != null ? link[0] : t[0]) - cx - 8), cx, cy, 0xFFB0A0B8, false);

        int sy = cy + 12;
        Status s = viewedStatus();
        if (s == null) {
            if (viewed != null) {
                g.drawString(font, clip(Component.translatable("maidbrain.screen.status.out_of_reach", ClientState.nameOf(viewed)).getString(), cw),
                        cx, sy + 1, 0xFF8A8090, false);
            }
            return;
        }
        IMaidTask task = TaskManager.findTask(s.task()).orElse(null);
        if (mind) { // one line: what she's doing, health, food, following or home, schedule
            if (task != null) smallItem(g, task.getIcon(), cx, sy, 0.625f);
            String doing = s.errand().isEmpty()
                    ? Component.translatable("maidbrain.screen.status.task", ClientState.nameOf(viewed), task != null ? task.getName() : Component.literal(s.task().toString())).getString()
                    : Component.translatable("maidbrain.screen.status.errand", ClientState.nameOf(viewed), s.errand()).getString();
            String schedule = s.schedule() >= 0 && s.schedule() < SCHEDULES.length
                    ? Component.translatable("gui.touhou_little_maid.schedule." + SCHEDULES[s.schedule()].toLowerCase(java.util.Locale.ROOT)).getString() : "?";
            String line = doing + " · " + Mth.ceil(s.health()) + "/" + Mth.ceil(s.maxHealth()) + " · ";
            String food = Component.translatable("maidbrain.screen.status.food", s.food() < 0 ? "?" : String.valueOf(s.food())).getString();
            String rest = " · " + Component.translatable(s.home() ? "maidbrain.screen.status.home" : "maidbrain.screen.status.following").getString() + " · " + schedule;
            int x = cx + 12, w = cw - 12;
            g.drawString(font, clip(line, w), x, sy + 1, s.errand().isEmpty() ? 0xFFFFFFFF : 0xFFFFE08A, false);
            int used = font.width(line);
            if (used < w) {
                g.drawString(font, clip(food, w - used), x + used, sy + 1, s.food() == 0 ? 0xFFFF7070 : 0xFFB0A8B8, false);
                used += font.width(food);
                if (used < w) g.drawString(font, clip(rest, w - used), x + used, sy + 1, 0xFFB0A8B8, false);
            }
            return;
        }
        if (task != null) g.renderItem(task.getIcon(), cx, sy + 2);
        int tx = cx + 20, tw = cw - 20;
        Component taskName = task != null ? task.getName() : Component.literal(s.task().toString());
        if (s.errand().isEmpty()) {
            g.drawString(font, clip(Component.translatable("maidbrain.screen.status.task", ClientState.nameOf(viewed), taskName).getString(), tw),
                    tx, sy, 0xFFFFFFFF, false);
        } else { // on an errand: what she's doing instead of the task (which doesn't run meanwhile)
            g.drawString(font, clip(Component.translatable("maidbrain.screen.status.errand", ClientState.nameOf(viewed), s.errand()).getString(), tw),
                    tx, sy, 0xFFFFE08A, false);
        }
        String stats = Component.translatable("maidbrain.screen.status.stats", Mth.ceil(s.health()), Mth.ceil(s.maxHealth()), s.armor()).getString()
                + " · ";
        String food = Component.translatable("maidbrain.screen.status.food", s.food() < 0 ? "?" : String.valueOf(s.food())).getString();
        g.drawString(font, clip(stats, tw), tx, sy + 10, 0xFFB0A8B8, false);
        if (font.width(stats) < tw) {
            // the food count in red when she carries nothing to eat
            g.drawString(font, clip(food, tw - font.width(stats)), tx + font.width(stats), sy + 10,
                    s.food() == 0 ? 0xFFFF7070 : 0xFFB0A8B8, false);
        }
        g.drawString(font, clip(Component.translatable("maidbrain.screen.status.level", s.level(), s.favorability()).getString(), tw),
                tx, sy + 20, 0xFFB0A8B8, false);
        String schedule = s.schedule() >= 0 && s.schedule() < SCHEDULES.length
                ? Component.translatable("gui.touhou_little_maid.schedule." + SCHEDULES[s.schedule()].toLowerCase(java.util.Locale.ROOT)).getString() : "?";
        String states = String.join(" · ",
                Component.translatable(s.home() ? "maidbrain.screen.status.home" : "maidbrain.screen.status.following").getString(),
                Component.translatable(s.sitting() ? "maidbrain.screen.status.sitting" : "maidbrain.screen.status.standing").getString(),
                schedule,
                Component.translatable(s.pickup() ? "maidbrain.screen.status.pickup" : "maidbrain.screen.status.no_pickup").getString());
        g.drawString(font, clip(states, tw), tx, sy + 30, 0xFFB0A8B8, false);
    }

    private String clip(String s, int width) {
        return font.width(s) <= width ? s : font.plainSubstrByWidth(s, Math.max(0, width - font.width("…"))) + "…";
    }

    private void renderConversation(GuiGraphics g) {
        int top = ct, bottom = cy + ch;
        int width = cw - 6;
        List<FormattedCharSequence> lines = new ArrayList<>(journal ? wrappedJournal(width) : wrapped(width));
        List<Line> history = viewed == null ? null : ClientState.HISTORIES.get(viewed);
        if (journal && lines.isEmpty()) {
            Component c = viewed == null ? Component.empty()
                    : ClientState.JOURNALS.get(viewed) == null ? Component.translatable("maidbrain.screen.journal.loading")
                    : Component.translatable("maidbrain.screen.journal.empty", ClientState.nameOf(viewed));
            g.drawWordWrap(font, c, cx + 2, top + 2, width, 0xFF8A8090);
            return;
        }
        if (!journal && viewed != null && ClientState.isWaiting(viewed)) {
            if (!lines.isEmpty()) lines.add(FormattedCharSequence.EMPTY);
            lines.add(Component.translatable("maidbrain.screen.thinking", ClientState.nameOf(viewed))
                    .append(".".repeat(1 + (ticks / 8) % 3)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC).getVisualOrderText());
        }
        if (lines.isEmpty()) {
            Component c = viewed == null ? Component.empty()
                    : history == null ? Component.translatable("maidbrain.screen.loading")
                    : Component.translatable("maidbrain.screen.empty_history", ClientState.nameOf(viewed));
            g.drawWordWrap(font, c, cx + 2, top + 2, width, 0xFF8A8090);
            return;
        }
        int visible = Math.max(1, (bottom - top - 2) / LINE_H);
        int maxScroll = Math.max(0, lines.size() - visible);
        convScroll = Math.min(convScroll, maxScroll);
        int first = Math.max(0, lines.size() - visible - convScroll);
        g.enableScissor(cx - 2, top, cx + cw + 2, bottom);
        for (int i = first, y = top + 2; i < lines.size() && y + LINE_H <= bottom + 1; i++, y += LINE_H) {
            g.drawString(font, lines.get(i), cx + 2, y, 0xFFFFFFFF, false);
        }
        g.disableScissor();
        if (maxScroll > 0) {
            // a thin scroll bar
            int barH = Math.max(8, (bottom - top) * visible / lines.size());
            int barY = top + (bottom - top - barH) * (maxScroll - convScroll) / maxScroll;
            g.fill(cx + cw, barY, cx + cw + 2, barY + barH, 0xFF8A7090);
        }
    }

    private static final int JOURNAL_DAY = 0xFFC860, JOURNAL_CLOCK = 0x8A8090;

    static int kindColour(String kind) {
        return switch (kind) {
            case "told" -> 0x8FC8FF;
            case "saw" -> 0xE8E8E8;
            case "happened" -> 0xFFB070;
            case "felt" -> MAID_COLOUR;
            case "thought" -> SELF_COLOUR;
            default -> 0xF0E0A0; // diary
        };
    }

    /** Her journal, wrapped: days as headings, each entry with its time, kind and text; the diary in italics. */
    private List<FormattedCharSequence> wrappedJournal(int width) {
        if (journalVersion == ClientState.journalVersion && Objects.equals(journalFor, viewed) && journalWidth == width) return wrappedJournal;
        List<FormattedCharSequence> out = new ArrayList<>();
        ClientState.JournalCache c = viewed == null ? null : ClientState.JOURNALS.get(viewed);
        if (c != null) {
            if (c.start() > 0) out.addAll(font.split(Component.translatable("maidbrain.screen.journal.older", c.start())
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC), width));
            long day = Long.MIN_VALUE;
            for (Payloads.JournalLine l : c.lines()) {
                if (l.day() != day) {
                    day = l.day();
                    if (!out.isEmpty()) out.add(FormattedCharSequence.EMPTY);
                    out.addAll(font.split(Component.literal("— ").append(Component.translatable("maidbrain.screen.journal.day", day)).append(" —")
                            .withStyle(st -> st.withColor(JOURNAL_DAY).withBold(true)), width));
                }
                int colour = kindColour(l.kind());
                String mark = switch (l.source()) {
                    case "sensor" -> "• ";
                    case "diary" -> "~ ";
                    default -> "✎ ";
                };
                MutableComponent line = Component.literal(l.clock() + " ").withStyle(st -> st.withColor(JOURNAL_CLOCK))
                        .append(Component.literal(mark).withStyle(st -> st.withColor(colour)));
                if ("diary".equals(l.kind())) {
                    line.append(Component.translatable("maidbrain.journal.kind.diary").append(": ").withStyle(st -> st.withColor(colour).withBold(true)))
                            .append(Component.literal(l.text()).withStyle(st -> st.withColor(colour).withItalic(true)));
                } else {
                    line.append(Component.translatable("maidbrain.journal.kind." + l.kind()).append(": ").withStyle(st -> st.withColor(colour)))
                            .append(Component.literal(l.text()).withStyle(ChatFormatting.WHITE));
                }
                out.addAll(font.split(line, width));
            }
        }
        wrappedJournal = out;
        journalVersion = ClientState.journalVersion;
        journalFor = viewed;
        journalWidth = width;
        return out;
    }

    /** The journal lines as shown (for the client test). */
    List<FormattedCharSequence> journalLines() {
        return wrappedJournal(cw - 6);
    }

    private List<FormattedCharSequence> wrapped(int width) {
        if (wrappedVersion == ClientState.historyVersion && Objects.equals(wrappedFor, viewed) && wrappedWidth == width) return wrapped;
        List<FormattedCharSequence> out = new ArrayList<>();
        List<Line> history = viewed == null ? null : ClientState.HISTORIES.get(viewed);
        if (history != null) {
            String maidName = ClientState.nameOf(viewed);
            for (Line l : history) {
                MutableComponent c = switch (l.role()) {
                    case USER -> Component.literal("<").append(Component.translatable("maidbrain.screen.you")).append("> ")
                            .withStyle(ChatFormatting.GOLD).append(Component.literal(l.plain()).withStyle(ChatFormatting.WHITE));
                    case MAID -> Component.literal("<" + maidName + "> ").withStyle(st -> st.withColor(MAID_COLOUR))
                            .append(Component.literal(l.plain()).withStyle(ChatFormatting.WHITE));
                    case TOOL -> Component.literal("⚙ ").append(Component.translatable("maidbrain.screen.tool", l.plain()))
                            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
                    case SELF -> selfLine(l, maidName);
                    case REPORT -> {
                        boolean alarm = local.maidbrain.report.ReportKinds.alarm(l.tag());
                        yield Component.literal(local.maidbrain.report.ReportKinds.glyph(l.tag()) + " ").append(l.text().copy())
                                .withStyle(st -> st.withColor(alarm ? REPORT_COLOUR : NEWS_COLOUR));
                    }
                };
                if (!out.isEmpty()) out.add(FormattedCharSequence.EMPTY);
                out.addAll(font.split(c, width));
            }
        }
        wrapped = out;
        wrappedVersion = ClientState.historyVersion;
        wrappedFor = viewed;
        wrappedWidth = width;
        return out;
    }

    /**
     * A line from Self-Talk's archive, in italics and a softer colour, labelled with Self-Talk's own words for its source:
     * "<Marisa · Self-talk> ...", "<Marisa · Welcome> ...", and for maid-to-maid chat the speaker: "<Reimu · Inter-chat> ...".
     */
    static MutableComponent selfLine(Line l, String maidName) {
        String tag = l.tag();
        int bar = tag.indexOf('|');
        String source = bar < 0 ? tag : tag.substring(0, bar);
        String speaker = bar < 0 ? "" : tag.substring(bar + 1);
        if (speaker.isBlank()) speaker = maidName;
        String key = "chat.maid_self_talk.history.source." + source;
        Component label = net.minecraft.locale.Language.getInstance().has(key) ? Component.translatable(key)
                : Component.translatable("maidbrain.screen.self." + source);
        return Component.literal("<" + speaker + " · ").append(label).append("> ").append(l.plain())
                .withStyle(st -> st.withColor(SELF_COLOUR).withItalic(true));
    }

    private void renderNotice(GuiGraphics g, int mx, int my) {
        int y = py + ph - 37;
        Component notice = ClientState.currentNotice();
        Component c;
        int colour;
        if (notice != null) {
            c = notice;
            colour = 0xFFFFD070;
        } else if (!ClientState.llmEnabled) {
            c = Component.translatable("maidbrain.screen.llm_off");
            colour = 0xFFFF7070;
        } else {
            c = Component.translatable("maidbrain.screen.hint");
            colour = 0xFF6A6070;
        }
        String s = c.getString();
        boolean cut = font.width(s) > cw;
        if (cut) s = clip(s, cw);
        g.drawString(font, s, cx, y, colour, false);
        // the whole text when it didn't fit
        if (cut && popup == Popup.NONE && mx >= cx && mx < cx + cw && my >= y - 1 && my < y + font.lineHeight + 1) {
            g.renderTooltip(font, font.split(c, Math.max(200, cw)), mx, my);
        }
    }

    static String formatTokens(int n) {
        if (n < 1000) return String.valueOf(n);
        if (n < 1_000_000) return String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0);
        return String.format(java.util.Locale.ROOT, "%.1fM", n / 1_000_000.0);
    }
}
