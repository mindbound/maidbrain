package local.maidbrain.mind;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.ToolCall;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.net.Payloads;
import local.maidbrain.report.ReportWording;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The Mind tab's Trace (0.13.0): what went on in her AI, per maid, in memory only (lost on restart): her master's
 * messages, the requests to her LLM site (the whole of the last few kept), her tool calls and what they returned, her
 * words, reports and their wording, errands started, failures. Called from TLM's callbacks (on HTTP threads too), so
 * everything here is synchronized.
 */
public final class MindTrace {
    /** Events kept per maid, and whole requests. */
    static final int MAX_EVENTS = 80, MAX_FULL = 8, MAX_TEXT = 600, MAX_RAW = 3000;
    /** 0.21.8: most characters of one part (text, note, details) in a log line. */
    static final int MAX_LOG = 4000;

    private static final AtomicLong SEQ = new AtomicLong();
    private static final Map<UUID, Deque<Payloads.MindEvent>> EVENTS = new HashMap<>();
    private static final Map<UUID, LinkedHashMap<Long, String>> FULL = new HashMap<>();
    /** Each callback's flow (its requests, calls, results and words share it), and the starters waiting for their request. */
    private static final Map<LLMCallback, Long> FLOWS = new java.util.WeakHashMap<>();
    private static final Map<UUID, Long> PENDING_YOU = new HashMap<>(), PENDING_REPORT = new HashMap<>();
    /** The callback whose tool is being carried out (on the server thread), so an errand joins its flow. */
    public static final ThreadLocal<LLMCallback> CURRENT = new ThreadLocal<>();

    private MindTrace() {}

    // --- reading -----------------------------------------------------------------------------------------------------

    /** Her events after {@code since}, oldest first. */
    public static synchronized List<Payloads.MindEvent> since(UUID maid, long since) {
        Deque<Payloads.MindEvent> d = EVENTS.get(maid);
        if (d == null) return List.of();
        List<Payloads.MindEvent> out = new ArrayList<>();
        for (Payloads.MindEvent e : d) if (e.seq() > since) out.add(e);
        return out;
    }

    /** 0.25.1: one of her events still kept, or null. */
    @Nullable
    public static synchronized Payloads.MindEvent event(UUID maid, long seq) {
        Deque<Payloads.MindEvent> d = EVENTS.get(maid);
        if (d == null) return null;
        for (Payloads.MindEvent e : d) if (e.seq() == seq) return e;
        return null;
    }

    /** The oldest event still kept (0: none). */
    public static synchronized long first(UUID maid) {
        Deque<Payloads.MindEvent> d = EVENTS.get(maid);
        return d == null || d.isEmpty() ? 0 : d.peekFirst().seq();
    }

    /** The whole request of an event, or "" when it's no longer kept. */
    public static synchronized String full(UUID maid, long seq) {
        Map<Long, String> m = FULL.get(maid);
        String s = m == null ? null : m.get(seq);
        return s == null ? "" : s;
    }

    public static synchronized void clear() {
        EVENTS.clear();
        FULL.clear();
        FLOWS.clear();
        ROUNDS.clear();
        USED.clear();
        PENDING_YOU.clear();
        PENDING_REPORT.clear();
    }

    /** A callback's flow; 0 when it has none yet. */
    static synchronized long flow(@Nullable LLMCallback cb) {
        Long f = cb == null ? null : FLOWS.get(cb);
        return f == null ? 0 : f;
    }

    // --- writing -----------------------------------------------------------------------------------------------------

    static synchronized long add(EntityMaid maid, String kind, String text, String note, String raw, @Nullable String full) {
        return add(maid, 0, kind, text, note, raw, full);
    }

    /** An event in a flow (0: it starts one of its own). */
    static synchronized long add(EntityMaid maid, long flow, String kind, String text, String note, String raw, @Nullable String full) {
        return add(maid, flow, kind, text, note, raw, full, null);
    }

    /** {@code logged}: what the game log gets after the details instead of nothing (0.22.0: a request's diagnostics), or null. */
    static synchronized long add(EntityMaid maid, long flow, String kind, String text, String note, String raw, @Nullable String full,
                                 @Nullable java.util.function.Supplier<String> logged) {
        return add(maid, flow, kind, text, note, raw, full, logged, "");
    }

    /** {@code outcome} (0.25.1): the outcome log line the event is about, or "". */
    static synchronized long add(EntityMaid maid, long flow, String kind, String text, String note, String raw, @Nullable String full,
                                 @Nullable java.util.function.Supplier<String> logged, String outcome) {
        long seq = SEQ.incrementAndGet();
        long dayTime = maid.level().getDayTime();
        Payloads.MindEvent e = new Payloads.MindEvent(seq, flow == 0 ? seq : flow, Journal.day(dayTime), Journal.clock(dayTime), kind, cut(text, MAX_TEXT), cut(note, MAX_TEXT),
                cut(raw, MAX_RAW), full != null, outcome == null ? "" : outcome);
        log(maid, dayTime, kind, text, note, raw, logged);
        Deque<Payloads.MindEvent> d = EVENTS.computeIfAbsent(maid.getUUID(), k -> new ArrayDeque<>());
        d.addLast(e);
        while (d.size() > MAX_EVENTS) d.removeFirst();
        if (full != null) {
            LinkedHashMap<Long, String> m = FULL.computeIfAbsent(maid.getUUID(), k -> new LinkedHashMap<>());
            m.put(seq, cut(full, Payloads.MindFull.MAX));
            Iterator<Long> it = m.keySet().iterator();
            while (m.size() > MAX_FULL && it.hasNext()) {
                it.next();
                it.remove();
            }
        }
        return seq;
    }

    /** Her master's message (TLM's chat starts: from Maid Brain's screen, TLM's own or Tell Maids). */
    public static synchronized void you(EntityMaid maid, String message) {
        PENDING_YOU.put(maid.getUUID(), add(maid, "you", message, "", "", null));
    }

    /** A request to her LLM site: what it's for, how much went with it, whether tools were offered; the whole kept. */
    public static synchronized void request(LLMCallback cb, String site, String model) {
        EntityMaid maid = cb.getMaid();
        if (maid == null) return;
        // its flow: the callback's own (a follow-up after a tool call), else the message or report it answers, else a new one
        long flow = flow(cb);
        if (flow == 0) {
            String l = label(cb);
            Long starter = l.equals("chat") ? PENDING_YOU.remove(maid.getUUID()) : l.equals("report wording") ? PENDING_REPORT.remove(maid.getUUID()) : null;
            flow = starter == null ? SEQ.get() + 1 : starter; // a new flow starts at this request itself
            FLOWS.put(cb, flow);
        }
        List<LLMMessage> messages = cb.getMessages();
        String what = label(cb);
        int history = 0;
        for (LLMMessage m : messages) if (m.role() != Role.SYSTEM) history++;
        String tools = cb.needAddTools ? "tools offered" : "no tools offered";
        StringBuilder full = new StringBuilder();
        full.append("To ").append(site).append(" (").append(model).append("), ").append(what).append(", ").append(tools).append(".\n");
        for (LLMMessage m : messages) {
            full.append("\n[").append(m.role().name().toLowerCase(java.util.Locale.ROOT));
            if (m.toolCallId() != null) full.append(" ").append(m.toolCallId());
            full.append("]\n").append(m.message() == null ? "" : m.message()).append('\n');
            if (m.toolCalls() != null) {
                for (ToolCall c : m.toolCalls()) full.append("→ ").append(c.getFunction().getName()).append(" ").append(c.getFunction().getArguments()).append('\n');
            }
        }
        String parts; // 0.26.8: by part, and the tool list's size
        try {
            parts = " (" + local.maidbrain.context.RequestTrims.parts(maid, messages) + ")";
            if (cb.needAddTools) {
                int[] tl = local.maidbrain.context.RequestTrims.toolList(maid);
                parts += " · tool list " + tl[0] + " tools, " + String.format("%,d", tl[1]) + " characters";
            }
        } catch (RuntimeException | LinkageError e) {
            parts = "";
        }
        ROUNDS.merge(cb, 1, Integer::sum);
        add(maid, flow, "request", what, tools, "to " + site + " (" + model + ") · " + messages.size() + " messages (" + history + " not system) · "
                + full.length() + " characters" + parts, full.toString(), () -> diagnostics(maid, what, messages));
    }

    /** 0.26.8: each callback's requests so far, and the one whose usage was traced last (an answer may come in twice). */
    private static final Map<LLMCallback, Integer> ROUNDS = new java.util.WeakHashMap<>(), USED = new java.util.WeakHashMap<>();

    /** 0.26.8: the token usage her LLM site reported with an answer, as a line in her trace and the game log. */
    public static synchronized void usage(LLMCallback cb, @Nullable String body) {
        EntityMaid maid = cb.getMaid();
        if (maid == null) return;
        String text = usageText(body);
        if (text == null) return;
        int round = ROUNDS.getOrDefault(cb, 0);
        Integer done = USED.get(cb);
        if (done != null && done == round) return;
        USED.put(cb, round);
        add(maid, flow(cb), "usage", text, label(cb), "", null);
    }

    /**
     * "49,212 tokens in (31,488 from the cache, 17,724 not), 186 out", from an answer's {@code usage}: DeepSeek's
     * {@code prompt_cache_hit_tokens} and {@code prompt_cache_miss_tokens}, else OpenAI's
     * {@code prompt_tokens_details.cached_tokens}; without either, no cache figures. Null without a usage.
     */
    @Nullable
    public static String usageText(@Nullable String body) {
        if (body == null || body.isBlank()) return null;
        try {
            JsonElement root = JsonParser.parseString(body);
            if (!root.isJsonObject() || !root.getAsJsonObject().has("usage") || !root.getAsJsonObject().get("usage").isJsonObject()) return null;
            JsonObject u = root.getAsJsonObject().getAsJsonObject("usage");
            long in = num(u, "prompt_tokens"), out = num(u, "completion_tokens");
            if (in <= 0 && out <= 0) return null;
            long hit = -1, miss = -1;
            if (u.has("prompt_cache_hit_tokens") || u.has("prompt_cache_miss_tokens")) {
                hit = num(u, "prompt_cache_hit_tokens");
                miss = u.has("prompt_cache_miss_tokens") ? num(u, "prompt_cache_miss_tokens") : Math.max(0, in - hit);
            } else if (u.has("prompt_tokens_details") && u.get("prompt_tokens_details").isJsonObject()
                    && u.getAsJsonObject("prompt_tokens_details").has("cached_tokens")) {
                hit = num(u.getAsJsonObject("prompt_tokens_details"), "cached_tokens");
                miss = Math.max(0, in - hit);
            }
            String cache = hit < 0 ? " (no cache figures)" : " (" + String.format("%,d", hit) + " from the cache, " + String.format("%,d", miss) + " not)";
            return String.format("%,d", in) + " tokens in" + cache + ", " + String.format("%,d", out) + " out";
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static long num(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsLong() : 0;
    }

    /** A request's message longer than this is cut in the game log. */
    static final int LOG_ASKED = 600;

    /**
     * 0.22.0, the user's ask (2026-11-27): a request's line in the game log carries what's most useful to tell why she
     * answered as she did, not the whole request (680 messages, 140,000 characters in the pack): what it asked, when
     * that isn't her master's message (logged on its own line as "you"): Self-Talk's prompt, a report to word, a tool's
     * result she goes on from; and what her senses told her then, her context's own lines ({@link
     * local.maidbrain.context.MaidContext#logLines}).
     */
    public static String diagnostics(EntityMaid maid, String what, List<LLMMessage> messages) {
        StringBuilder b = new StringBuilder();
        if (!what.equals("chat")) {
            for (int i = messages.size() - 1; i >= 0; i--) {
                LLMMessage m = messages.get(i);
                if (m.role() == Role.SYSTEM || m.message() == null || m.message().isBlank()) continue;
                String asked = m.message();
                if (asked.length() > LOG_ASKED) // 0.22.2: its start and its end (Self-Talk's prompt opens with its own context; what it asks is at the end)
                    asked = asked.substring(0, LOG_ASKED / 2) + " … " + asked.substring(asked.length() - LOG_ASKED / 2);
                b.append("asked (").append(m.role().name().toLowerCase(java.util.Locale.ROOT)).append("): ").append(asked).append(" | ");
                break;
            }
        }
        b.append("knew: ").append(local.maidbrain.context.MaidContext.logLines(maid));
        return b.toString();
    }

    /** Her tool calls, one event each: the tool and its arguments in words; the JSON and the call's id for Details. */
    public static void calls(LLMCallback cb, @Nullable List<ToolCall> calls) {
        EntityMaid maid = cb.getMaid();
        if (maid == null || calls == null) return;
        for (ToolCall c : calls) {
            String name = c.getFunction() == null ? "?" : c.getFunction().getName();
            String args = c.getFunction() == null ? "" : c.getFunction().getArguments();
            add(maid, flow(cb), "call", name + readable(args), "", args + " · " + c.getId(), null);
        }
    }

    /** What a tool returned. */
    public static void result(LLMCallback cb, String result, String toolId) {
        EntityMaid maid = cb.getMaid();
        if (maid == null) return;
        add(maid, flow(cb), "result", result, "", toolId + " · " + (result == null ? 0 : result.length()) + " characters", null);
    }

    /** Her answer in words (a self-talk line, if Self-Talk's callback). */
    public static void said(LLMCallback cb, String chat, String tts) {
        EntityMaid maid = cb.getMaid();
        if (maid == null) return;
        boolean self = cb.getClass().getName().contains("SelfTalk");
        add(maid, flow(cb), self ? "self" : "said", chat, "", tts == null || tts.equals(chat) ? "" : "voice: " + tts, null);
    }

    /** A reply that was a tool call written out as text (0.12.1's guard). */
    public static void guard(@Nullable LLMCallback cb, EntityMaid maid, String where, List<String> tools, String raw) {
        add(maid, flow(cb), "guard", "her answer was a tool call written out as text" + (tools.isEmpty() ? "" : " (" + String.join(", ", tools) + ")"),
                where, raw, null);
    }

    /** A request that failed. */
    public static void failed(LLMCallback cb, int code, @Nullable Throwable t) {
        EntityMaid maid = cb.getMaid();
        if (maid == null) return;
        add(maid, flow(cb), "error", label(cb) + " failed" + (t == null || t.getMessage() == null ? "" : ": " + t.getMessage()), "", "error code " + code, null);
    }

    /** A Maid Brain report about her. */
    public static synchronized void report(EntityMaid maid, String kind, String text) {
        // 0.25.1: an errand's or a run's end carries its line, for her master's mark
        String outcome = OUTCOME_REPORTS.contains(kind) ? local.maidbrain.outcomes.Outcomes.justWritten(maid, false) : "";
        PENDING_REPORT.put(maid.getUUID(), add(maid, 0, "report", text, kind, "", null, null, outcome));
    }

    /** 0.25.1: the reports of an errand's or a run's end. */
    static final java.util.Set<String> OUTCOME_REPORTS = java.util.Set.of("errand_done", "errand_failed", "errand_cancelled", "routine_stopped");

    /**
     * 0.25.1: her master marked an outcome good or bad, or stopped her ({@code verdict} stop): in the flow of the event he
     * marked (0: a new one); {@code note}: his note, or for a stop what came of it.
     */
    public static void mark(EntityMaid maid, long flow, String outcome, String verdict, String text, String note) {
        add(maid, flow, "mark", text, note, verdict, null, null, outcome);
    }

    /** Her words for a report, or why there are none. */
    public static void words(LLMCallback cb, EntityMaid maid, String chat) {
        add(maid, flow(cb), "words", chat, "", "", null);
    }

    public static void wordsFailed(LLMCallback cb, EntityMaid maid, String why) {
        add(maid, flow(cb), "error", "the report stays in its own words: " + why, "", "", null);
    }

    /** An errand asked of her: started, waiting, joined, or refused (and why). */
    public static void errand(EntityMaid maid, Errand e, Errands.Taken taken) {
        String what = Errands.summary(e);
        String text = switch (taken.how()) {
            case STARTED -> "errand started: " + what;
            case QUEUED -> "errand waits its turn (" + taken.position() + " in line): " + what;
            case JOINED -> "joined the hand-over she's on: " + what;
            case REFUSED -> "errand refused: " + what + " (" + taken.detail() + ")";
        };
        add(maid, flow(CURRENT.get()), "errand", text, "", e.kind + " · " + e.steps.size() + " steps" + (e.callId.isEmpty() ? "" : " · " + e.callId), null);
    }

    /** 0.17.0: a routine's piece as it runs: "store all Wheat at shed: done". */
    public static void routineStep(EntityMaid maid, String routine, String piece, String how) {
        // 0.25.1: a step's end carries its line, the run's end its run line, for her master's mark
        String outcome = piece.equals("end") ? local.maidbrain.outcomes.Outcomes.justWritten(maid, false)
                : how.startsWith("done") || how.startsWith("failed") || how.startsWith("the time was up") ? local.maidbrain.outcomes.Outcomes.justWritten(maid, true) : "";
        add(maid, 0, "routine", piece + ": " + how, routine, "routine " + routine, null, null, outcome);
    }

    /** Her own pathfinder (0.16.0): a plan for one of her own walks, a fallback to TLM's, a new plan, giving up. */
    public static void path(EntityMaid maid, String text, String raw) {
        add(maid, "path", text, "", raw, null);
    }

    /** 0.17.5: she got up from a Create seat she didn't choose. */
    public static void seat(EntityMaid maid, String text) {
        add(maid, "path", text, "", "", null);
    }

    /** An errand that ended without a report (her AI cancelled it, or reports are off). */
    public static void errandEnded(EntityMaid maid, Errand e, String how) {
        add(maid, 0, "errand", "errand " + how + ": " + Errands.summary(e), "", e.kind, null, null, local.maidbrain.outcomes.Outcomes.justWritten(maid, false)); // 0.25.1: its line
    }

    /**
     * 0.21.8: the event in the game log too, as {@code mind.logTrace} says: one line each, its text, note and details uncut
     * up to {@link #MAX_LOG} (a tool's result whole, where the Mind tab cuts it at 600), line breaks shown as \n.
     */
    static void log(EntityMaid maid, long dayTime, String kind, @Nullable String text, @Nullable String note, @Nullable String raw) {
        log(maid, dayTime, kind, text, note, raw, null);
    }

    static void log(EntityMaid maid, long dayTime, String kind, @Nullable String text, @Nullable String note, @Nullable String raw,
                    @Nullable java.util.function.Supplier<String> logged) {
        MaidBrainConfig.LogTrace how;
        try {
            how = MaidBrainConfig.LOG_TRACE.get();
        } catch (RuntimeException notLoaded) {
            return;
        }
        if (how == MaidBrainConfig.LogTrace.OFF) return;
        if (how == MaidBrainConfig.LogTrace.AI && (kind.equals("path") || kind.equals("routine"))) return;
        String extra = "";
        if (logged != null) {
            try {
                String x = logged.get();
                if (x != null && !x.isEmpty()) extra = " | " + oneLine(x);
            } catch (RuntimeException e) {
                extra = " | (" + e + ")";
            }
        }
        MaidBrain.LOG.info("[Mind] {}, day {} {}, {}: {}{}{}{}", maid.getName().getString(), Journal.day(dayTime), Journal.clock(dayTime), kind,
                oneLine(text), note == null || note.isEmpty() ? "" : " (" + oneLine(note) + ")", raw == null || raw.isEmpty() ? "" : " | " + oneLine(raw), extra);
    }

    static String oneLine(@Nullable String s) {
        return cut(s, MAX_LOG).replace("\r", "").replace("\n", "\\n");
    }

    // --- helpers -----------------------------------------------------------------------------------------------------

    /** What a request is for, by its callback. */
    static String label(LLMCallback cb) {
        String n = cb.getClass().getName();
        if (n.equals(LLMCallback.class.getName())) return "chat";
        if (n.startsWith(ReportWording.class.getName())) return "report wording";
        if (n.contains("Diary")) return "diary";
        if (n.contains("SelfTalk")) return "self-talk";
        if (n.contains("HistorySummary")) return "history summary";
        String simple = cb.getClass().getSimpleName();
        return simple.isEmpty() ? n.substring(n.lastIndexOf('.') + 1) : simple;
    }

    /** " · Beach · return · look around": the argument values in words (strings, then numbers, then switches on). */
    static String readable(String json) {
        try {
            JsonElement el = JsonParser.parseString(json == null || json.isBlank() ? "{}" : json);
            if (!el.isJsonObject()) return "";
            JsonObject o = el.getAsJsonObject();
            List<String> strings = new ArrayList<>(), numbers = new ArrayList<>(), flags = new ArrayList<>();
            for (Map.Entry<String, JsonElement> en : o.entrySet()) {
                JsonElement v = en.getValue();
                String key = en.getKey().replace('_', ' ');
                if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean()) {
                    if (v.getAsBoolean()) flags.add(key);
                } else if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) {
                    numbers.add(key + " " + v.getAsString());
                } else if (v.isJsonPrimitive()) {
                    strings.add(v.getAsString());
                } else if (v.isJsonArray()) {
                    List<String> parts = new ArrayList<>();
                    for (JsonElement x : v.getAsJsonArray()) {
                        if (x.isJsonObject() && x.getAsJsonObject().has("item")) {
                            JsonObject xo = x.getAsJsonObject();
                            parts.add((xo.has("count") && xo.get("count").getAsInt() > 0 ? xo.get("count").getAsInt() + " " : "") + xo.get("item").getAsString());
                        } else {
                            parts.add(x.isJsonPrimitive() ? x.getAsString() : x.toString());
                        }
                    }
                    strings.add(String.join(", ", parts));
                }
            }
            List<String> all = new ArrayList<>(strings);
            all.addAll(numbers);
            all.addAll(flags);
            return all.isEmpty() ? "" : " · " + String.join(" · ", all);
        } catch (RuntimeException ex) {
            return "";
        }
    }

    /** Her master's last message in her TLM history (newest first), for an errand's "asked"; "at a report: ..." for an event. */
    public static String lastAsked(EntityMaid maid) {
        try {
            for (LLMMessage m : maid.getAiChatManager().getHistory().getDeque()) {
                if (m.role() != Role.USER || m.message() == null) continue;
                String t = m.message();
                return cut(t.startsWith(ReportWording.MARKER) ? "at a report: " + t.substring(ReportWording.MARKER.length()) : t, 300);
            }
        } catch (RuntimeException ignored) {
        }
        return "";
    }

    static String cut(@Nullable String s, int max) {
        return s == null ? "" : s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
