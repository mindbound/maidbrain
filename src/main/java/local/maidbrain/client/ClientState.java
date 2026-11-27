package local.maidbrain.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import local.maidbrain.net.Payloads;
import local.maidbrain.net.Payloads.Line;
import local.maidbrain.net.Payloads.MaidEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.jetbrains.annotations.Nullable;

/** What the client knows: the maid list, the histories it was sent, who is still thinking, and the screen's memory. */
@OnlyIn(Dist.CLIENT)
public final class ClientState {
    /** How long a maid counts as thinking after a message, at most (TLM's own waiting bubble has no limit). */
    static final long WAIT_MS = 120_000;
    static final long NOTICE_MS = 15_000;
    static final int MAX_SENT = 50;

    static List<MaidEntry> maids = List.of();
    static int tokens, maxTokens = Integer.MAX_VALUE, range = 128;
    static boolean llmEnabled = true, listReceived;

    static final Map<UUID, List<Line>> HISTORIES = new HashMap<>();
    /** Bumped on every history update, so the screen knows when to wrap the lines again. */
    static int historyVersion;
    record Waiting(long since, @Nullable Line lastReplyBefore) {}
    static final Map<UUID, Waiting> WAITING = new HashMap<>();
    static final Set<UUID> UNREAD = new HashSet<>();
    /** The task picker's options per maid, as last sent (asked for each time the picker opens). */
    static final Map<UUID, List<Payloads.TaskOption>> TASK_OPTIONS = new HashMap<>();
    /** Messages sent this game session, newest first (kept apart from vanilla's chat and command history). */
    static final Deque<String> SENT = new ArrayDeque<>();
    @Nullable static Component notice;
    static long noticeAt;
    /**
     * A send is under way (sent, no result yet), and whether TLM sent one of its notices meanwhile. TLM's early stops
     * (no LLM site, the token budget) message the player during the call, so the notice arrives before the result:
     * then the maids aren't thinking, whatever the result says.
     */
    static boolean sending, noticeWhileSending;

    // The screen's selection and unsent text, kept between openings.
    @Nullable static UUID lastViewed;
    static final LinkedHashSet<UUID> lastRecipients = new LinkedHashSet<>();
    static String draft = "";

    /** Notices about the setup from the server (the section under the screen); ids already shown open it only once. */
    static List<Payloads.Alert> alerts = List.of();
    static boolean alertsOpen;
    static final Set<String> SEEN_ALERTS = new HashSet<>();

    private ClientState() {}

    @Nullable
    static MaidEntry entry(UUID id) {
        for (MaidEntry e : maids) if (e.id().equals(id)) return e;
        return null;
    }

    static String nameOf(UUID id) {
        MaidEntry e = entry(id);
        return e == null ? "?" : e.name().getString();
    }

    @Nullable
    static Line lastReply(@Nullable List<Line> lines) {
        if (lines == null) return null;
        for (int i = lines.size() - 1; i >= 0; i--) {
            Line l = lines.get(i);
            if (l.role() == Line.Role.MAID && !l.tag().equals("report")) return l; // her words for a report aren't a reply
        }
        return null;
    }

    /** The newest line from her side (a reply, a self-talk line or a report), for the unread marker. */
    @Nullable
    static Line lastFromHer(@Nullable List<Line> lines) {
        if (lines == null) return null;
        for (int i = lines.size() - 1; i >= 0; i--) {
            Line.Role r = lines.get(i).role();
            if (r == Line.Role.MAID || r == Line.Role.SELF || r == Line.Role.REPORT) return lines.get(i);
        }
        return null;
    }

    static boolean isWaiting(UUID id) {
        Waiting w = WAITING.get(id);
        if (w == null) return false;
        if (System.currentTimeMillis() - w.since() > WAIT_MS) {
            WAITING.remove(id);
            return false;
        }
        return true;
    }

    static void setNotice(Component c) {
        notice = c;
        noticeAt = System.currentTimeMillis();
    }

    @Nullable
    static Component currentNotice() {
        return notice != null && System.currentTimeMillis() - noticeAt < NOTICE_MS ? notice : null;
    }

    static void rememberSent(String message) {
        SENT.remove(message);
        SENT.addFirst(message);
        while (SENT.size() > MAX_SENT) SENT.removeLast();
    }

    // --- from the server ------------------------------------------------------------------------------------------

    public static void onMaidList(Payloads.MaidList list) {
        maids = list.maids();
        tokens = list.tokens();
        maxTokens = list.maxTokens();
        llmEnabled = list.llmEnabled();
        range = list.range();
        alerts = list.alerts();
        for (Payloads.Alert a : alerts) if (SEEN_ALERTS.add(a.id())) alertsOpen = true;
        listReceived = true;
        if (Minecraft.getInstance().screen instanceof MaidBrainScreen s) s.onListUpdated();
    }

    public static void onHistory(Payloads.History h) {
        List<Line> old = HISTORIES.put(h.maid(), h.lines());
        historyVersion++;
        Line reply = lastReply(h.lines());
        Waiting w = WAITING.get(h.maid());
        if (w != null && reply != null && !reply.equals(w.lastReplyBefore())) WAITING.remove(h.maid());
        Line fromHer = lastFromHer(h.lines());
        boolean newReply = old != null && fromHer != null && !fromHer.equals(lastFromHer(old));
        UUID viewed = Minecraft.getInstance().screen instanceof MaidBrainScreen s ? s.viewed() : null;
        if (newReply && !h.maid().equals(viewed)) UNREAD.add(h.maid());
        if (Minecraft.getInstance().screen instanceof MaidBrainScreen s) s.onHistoryUpdated(h.maid());
    }

    static void onSending() {
        notice = null; // a notice is about the last message
        sending = true;
        noticeWhileSending = false;
    }

    public static void onSendResult(Payloads.SendResult r) {
        long now = System.currentTimeMillis();
        boolean stoppedEarly = noticeWhileSending;
        sending = false;
        noticeWhileSending = false;
        if (!stoppedEarly) for (UUID id : r.started()) WAITING.put(id, new Waiting(now, lastReply(HISTORIES.get(id))));
        if (!r.failures().isEmpty()) {
            Payloads.Failure f = r.failures().getFirst();
            Component c = Component.translatable("maidbrain.screen.failed", nameOf(f.id()), f.reason());
            if (r.failures().size() > 1) c = Component.translatable("maidbrain.screen.failed_more", c, r.failures().size() - 1);
            setNotice(c);
        }
    }

    public static void onCommandResult(Payloads.CommandResult r) {
        if (!r.failures().isEmpty()) {
            Payloads.Failure f = r.failures().getFirst();
            Component c = Component.translatable("maidbrain.screen.failed", nameOf(f.id()), f.reason());
            if (r.failures().size() > 1) c = Component.translatable("maidbrain.screen.failed_more", c, r.failures().size() - 1);
            setNotice(c);
        }
    }

    /**
     * A report about one of the player's maids: a toast while the chat screen is closed (if switched on), the unread
     * marker, and in the open screen the notice line unless she is the maid shown (her history brings it there).
     */
    /** 0.21.6: the household's places, for Xaero's Minimap when it's installed. */
    public static void onMapPlaces(Payloads.MapPlaces p) {
        if (net.neoforged.fml.ModList.get().isLoaded("xaerominimap")) XaeroPlaces.onPlaces(p.places());
    }

    public static void onReport(Payloads.Report r) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MaidBrainScreen s) {
            if (!r.maid().equals(s.viewed())) {
                UNREAD.add(r.maid());
                setNotice(Component.translatable(local.maidbrain.report.ReportKinds.alarm(r.kind()) ? "maidbrain.screen.report" : "maidbrain.screen.report.news",
                        r.maidName(), r.text()));
            }
        } else {
            UNREAD.add(r.maid());
            if (local.maidbrain.MaidBrainConfig.REPORT_TOASTS.get()) {
                // her own words when the LLM worded the report, else the fixed text
                mc.getToasts().addToast(new ReportToast(r.maidName(), r.words().isEmpty() ? r.text() : Component.literal(r.words())));
            }
        }
    }

    public static void onTaskOptions(Payloads.TaskOptions t) {
        TASK_OPTIONS.put(t.maid(), t.options());
    }

    /** A maid's journal as far as received: entries from {@code start} on, of {@code total} on the server. */
    record JournalCache(int start, List<Payloads.JournalLine> lines, int total) {
        int next() {
            return start + lines.size();
        }
    }

    static final Map<UUID, JournalCache> JOURNALS = new HashMap<>();
    static int journalVersion;
    /** Kept on the client per maid; older entries are dropped from the view. */
    static final int MAX_JOURNAL_LINES = 1000;

    public static void onJournal(Payloads.JournalPage p) {
        JournalCache have = JOURNALS.get(p.maid());
        JournalCache now;
        if (have != null && p.start() == have.next() && p.total() >= have.next()) {
            if (p.lines().isEmpty() && p.total() == have.total()) return; // nothing new
            List<Payloads.JournalLine> l = new ArrayList<>(have.lines());
            l.addAll(p.lines());
            int drop = Math.max(0, l.size() - MAX_JOURNAL_LINES);
            now = new JournalCache(have.start() + drop, new ArrayList<>(l.subList(drop, l.size())), p.total());
        } else {
            now = new JournalCache(p.start(), new ArrayList<>(p.lines()), p.total());
        }
        JOURNALS.put(p.maid(), now);
        journalVersion++;
    }

    /** A maid's Mind tab as far as received (0.13.0): her plan now, and her trace (oldest first) up to event {@code last}. */
    record MindCache(List<Payloads.MindNode> plan, String asked, List<String> facts, List<Payloads.MindEvent> events, long last) {}

    static final Map<UUID, MindCache> MINDS = new HashMap<>();
    static int mindVersion;
    static final int MAX_MIND_EVENTS = 200;
    /** The last whole request asked for (Mind's full-text view). */
    static Payloads.MindFull mindFull;

    public static void onMind(Payloads.MindState p) {
        MindCache have = MINDS.get(p.maid());
        List<Payloads.MindEvent> ev = new ArrayList<>(have == null ? List.of() : have.events());
        if (have != null && p.first() > have.last() + 1) ev.clear(); // a gap: what's between is gone on the server
        long last = have == null ? 0 : have.last();
        for (Payloads.MindEvent e : p.events()) {
            if (e.seq() > last) {
                ev.add(e);
                last = e.seq();
            }
        }
        ev.removeIf(e -> e.seq() < p.first());
        if (ev.size() > MAX_MIND_EVENTS) ev = new ArrayList<>(ev.subList(ev.size() - MAX_MIND_EVENTS, ev.size()));
        MINDS.put(p.maid(), new MindCache(p.plan(), p.asked(), p.facts(), ev, last));
        mindVersion++;
    }

    public static void onMindFull(Payloads.MindFull f) {
        mindFull = f;
        mindVersion++;
    }

    // --- events ---------------------------------------------------------------------------------------------------

    /**
     * TLM reports AI chat problems (no LLM site, the token budget, a failed request) to the player as system messages.
     * They also show in the screen, and end the waiting: TLM gives up on that message.
     */
    static void onSystemChat(ClientChatReceivedEvent.System event) {
        if (event.isOverlay()) return;
        if (!(event.getMessage().getContents() instanceof TranslatableContents t)) return;
        String key = t.getKey();
        if (!key.startsWith("ai.touhou_little_maid.chat.") && !key.startsWith("message.touhou_little_maid.ai_chat.")) return;
        if (key.equals("ai.touhou_little_maid.chat.download_url")) return; // the second line of the DeepSeek tip
        setNotice(event.getMessage());
        if (sending) noticeWhileSending = true;
        WAITING.clear();
    }

    static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        maids = List.of();
        listReceived = false;
        HISTORIES.clear();
        WAITING.clear();
        UNREAD.clear();
        TASK_OPTIONS.clear();
        notice = null;
        sending = noticeWhileSending = false;
        lastViewed = null;
        lastRecipients.clear();
        alerts = List.of();
        alertsOpen = false;
        SEEN_ALERTS.clear();
        MINDS.clear(); // the server's trace numbering starts over with the next game
        mindFull = null;
    }
}
