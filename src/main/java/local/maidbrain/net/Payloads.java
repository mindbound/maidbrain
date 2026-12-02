package local.maidbrain.net;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import local.maidbrain.MaidBrain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The messages between the chat screen and the server. */
public final class Payloads {
    /** Most maids one message goes to, and most maids watched at once. */
    public static final int MAX_TARGETS = 32;
    /** Longest message; TLM's own chat screen allows 128 characters, a vanilla chat line 256. */
    public static final int MAX_MESSAGE = 256;
    static final int MAX_NAME = 128;
    static final int MAX_DESCRIPTION_LINES = 32;
    static final int MAX_DESCRIPTION_LINE = 1024;
    static final int MAX_LANGUAGE = 32;
    static final int MAX_MAIDS = 256;
    /** Longest history line sent (TLM's replies are usually far shorter). */
    public static final int MAX_LINE = 8192;
    /** Most history lines sent for one maid. */
    public static final int MAX_LINES = 200;

    private Payloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String name) {
        return new CustomPacketPayload.Type<>(MaidBrain.id(name));
    }

    // --- client to server -----------------------------------------------------------------------------------------

    /** The screen is open (or still open): send the maid list. Sent on opening and every two seconds. */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = payloadType("open");
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());
        @Override public Type<Open> type() { return TYPE; }
    }

    /** The screen closed: stop sending history. */
    public record Close() implements CustomPacketPayload {
        public static final Type<Close> TYPE = payloadType("close");
        public static final StreamCodec<FriendlyByteBuf, Close> CODEC = StreamCodec.unit(new Close());
        @Override public Type<Close> type() { return TYPE; }
    }

    /** Send these maids' histories now and whenever they change, until the next Watch or Close. */
    public record Watch(List<UUID> maids) implements CustomPacketPayload {
        public static final Type<Watch> TYPE = payloadType("watch");
        public static final StreamCodec<FriendlyByteBuf, Watch> CODEC = StreamCodec.of(
                (buf, w) -> writeUuids(buf, w.maids),
                buf -> new Watch(readUuids(buf, MAX_TARGETS)));
        @Override public Type<Watch> type() { return TYPE; }
    }

    /**
     * One maid to send a message to, with what TLM's own chat screen sends about her: her name as the client shows it
     * and her model's description (only the client has the model packs). TLM uses both only when it writes a missing
     * character setting itself.
     */
    public record Target(UUID id, String name, List<String> description) {
        static void write(FriendlyByteBuf buf, Target t) {
            buf.writeUUID(t.id);
            buf.writeUtf(clip(t.name, MAX_NAME), MAX_NAME);
            List<String> d = t.description.size() > MAX_DESCRIPTION_LINES ? t.description.subList(0, MAX_DESCRIPTION_LINES) : t.description;
            buf.writeVarInt(d.size());
            for (String line : d) buf.writeUtf(clip(line, MAX_DESCRIPTION_LINE), MAX_DESCRIPTION_LINE);
        }

        static Target read(FriendlyByteBuf buf) {
            UUID id = buf.readUUID();
            String name = buf.readUtf(MAX_NAME);
            int n = checkedSize(buf.readVarInt(), MAX_DESCRIPTION_LINES);
            List<String> d = new ArrayList<>(n);
            for (int i = 0; i < n; i++) d.add(buf.readUtf(MAX_DESCRIPTION_LINE));
            return new Target(id, name, d);
        }
    }

    /** A message for one or more maids. {@code language} is the client's language code, as TLM's screen sends it. */
    public record Send(String message, String language, List<Target> targets) implements CustomPacketPayload {
        public static final Type<Send> TYPE = payloadType("send");
        public static final StreamCodec<FriendlyByteBuf, Send> CODEC = StreamCodec.of(
                (buf, s) -> {
                    buf.writeUtf(clip(s.message, MAX_MESSAGE), MAX_MESSAGE);
                    buf.writeUtf(clip(s.language, MAX_LANGUAGE), MAX_LANGUAGE);
                    List<Target> t = s.targets.size() > MAX_TARGETS ? s.targets.subList(0, MAX_TARGETS) : s.targets;
                    buf.writeVarInt(t.size());
                    for (Target target : t) Target.write(buf, target);
                },
                buf -> {
                    String message = buf.readUtf(MAX_MESSAGE);
                    String language = buf.readUtf(MAX_LANGUAGE);
                    int n = checkedSize(buf.readVarInt(), MAX_TARGETS);
                    List<Target> t = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) t.add(Target.read(buf));
                    return new Send(message, language, t);
                });
        @Override public Type<Send> type() { return TYPE; }
    }

    /** What a console button does. FOLLOW/STAY = TLM's home mode off/on; TASK and SCHEDULE take {@code value}. */
    public enum Action { FOLLOW, STAY, SIT, STAND, PICKUP_ON, PICKUP_OFF, TASK, SCHEDULE }

    /** A console command for one or more maids (the ticked ones). */
    public record Command(List<UUID> maids, Action action, String value) implements CustomPacketPayload {
        public static final Type<Command> TYPE = payloadType("command");
        public static final StreamCodec<FriendlyByteBuf, Command> CODEC = StreamCodec.of(
                (buf, c) -> {
                    writeUuids(buf, c.maids);
                    buf.writeEnum(c.action);
                    buf.writeUtf(clip(c.value, 256), 256);
                },
                buf -> new Command(readUuids(buf, MAX_TARGETS), buf.readEnum(Action.class), buf.readUtf(256)));
        @Override public Type<Command> type() { return TYPE; }
    }

    /** The tasks this maid could be given, as TLM's maid screen lists them. */
    public record TaskOptionsRequest(UUID maid) implements CustomPacketPayload {
        public static final Type<TaskOptionsRequest> TYPE = payloadType("task_options_request");
        public static final StreamCodec<FriendlyByteBuf, TaskOptionsRequest> CODEC = StreamCodec.of(
                (buf, r) -> buf.writeUUID(r.maid), buf -> new TaskOptionsRequest(buf.readUUID()));
        @Override public Type<TaskOptionsRequest> type() { return TYPE; }
    }

    /** Her journal from entry {@code from} on (counted from 0); -1 for the newest {@link JournalPage#MAX_ENTRIES}. */
    public record JournalRequest(UUID maid, int from) implements CustomPacketPayload {
        public static final Type<JournalRequest> TYPE = payloadType("journal_request");
        public static final StreamCodec<FriendlyByteBuf, JournalRequest> CODEC = StreamCodec.of(
                (buf, r) -> {
                    buf.writeUUID(r.maid);
                    buf.writeVarInt(r.from + 1);
                },
                buf -> new JournalRequest(buf.readUUID(), buf.readVarInt() - 1));
        @Override public Type<JournalRequest> type() { return TYPE; }
    }

    // --- server to client -----------------------------------------------------------------------------------------

    /** One journal entry as the Journal view shows it. */
    public record JournalLine(long day, String clock, String kind, String source, String text) {
        static final int MAX_TEXT = 2048;

        static void write(FriendlyByteBuf buf, JournalLine l) {
            buf.writeVarLong(l.day);
            buf.writeUtf(clip(l.clock, 16), 16);
            buf.writeUtf(clip(l.kind, 32), 32);
            buf.writeUtf(clip(l.source, 32), 32);
            buf.writeUtf(clip(l.text, MAX_TEXT), MAX_TEXT);
        }

        static JournalLine read(FriendlyByteBuf buf) {
            return new JournalLine(buf.readVarLong(), buf.readUtf(16), buf.readUtf(32), buf.readUtf(32), buf.readUtf(MAX_TEXT));
        }
    }

    /** Entries {@code start} to {@code start + lines.size()} of her journal, which has {@code total}. */
    public record JournalPage(UUID maid, int start, int total, List<JournalLine> lines) implements CustomPacketPayload {
        public static final Type<JournalPage> TYPE = payloadType("journal_page");
        public static final int MAX_ENTRIES = 300;
        public static final StreamCodec<FriendlyByteBuf, JournalPage> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.maid);
                    buf.writeVarInt(p.start);
                    buf.writeVarInt(p.total);
                    List<JournalLine> l = p.lines.size() > MAX_ENTRIES ? p.lines.subList(0, MAX_ENTRIES) : p.lines;
                    buf.writeVarInt(l.size());
                    for (JournalLine line : l) JournalLine.write(buf, line);
                },
                buf -> {
                    UUID maid = buf.readUUID();
                    int start = buf.readVarInt(), total = buf.readVarInt();
                    int n = checkedSize(buf.readVarInt(), MAX_ENTRIES);
                    List<JournalLine> l = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) l.add(JournalLine.read(buf));
                    return new JournalPage(maid, start, total, l);
                });
        @Override public Type<JournalPage> type() { return TYPE; }
    }


    /**
     * What the console shows about a maid, the values TLM's own maid screen shows: her task, health, armour, level
     * (experience / 120), favorability level, and her follow (home mode off), sitting, item pickup and schedule settings.
     * {@code schedule} is the ordinal of TLM's {@code MaidSchedule} (DAY, NIGHT, ALL). {@code food}: how many items she
     * carries (hands and backpack) that TLM's heal meals let her eat.
     */
    /** Her state for the screen; {@code errand}: what her errand has her doing (English, from the server), or "". */
    public record Status(ResourceLocation task, float health, float maxHealth, int armor, int level, int favorability,
                         boolean home, boolean sitting, boolean pickup, int schedule, int food, String errand) {
        static void write(FriendlyByteBuf buf, Status st) {
            buf.writeResourceLocation(st.task);
            buf.writeFloat(st.health);
            buf.writeFloat(st.maxHealth);
            buf.writeVarInt(st.armor);
            buf.writeVarInt(st.level);
            buf.writeVarInt(st.favorability);
            buf.writeBoolean(st.home);
            buf.writeBoolean(st.sitting);
            buf.writeBoolean(st.pickup);
            buf.writeByte(st.schedule);
            buf.writeVarInt(st.food);
            buf.writeUtf(st.errand, 256);
        }

        static Status read(FriendlyByteBuf buf) {
            return new Status(buf.readResourceLocation(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readByte(), buf.readVarInt(), buf.readUtf(256));
        }
    }

    /** One reachable maid. {@code link} is the link that reaches her (only "maidbrain:direct" for now). */
    public record MaidEntry(UUID id, int entityId, Component name, float distance, String modelId, boolean ysm,
                            ResourceLocation link, Status status) {
        static void write(RegistryFriendlyByteBuf buf, MaidEntry e) {
            buf.writeUUID(e.id);
            buf.writeVarInt(e.entityId);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, e.name);
            buf.writeFloat(e.distance);
            buf.writeUtf(e.modelId, 256);
            buf.writeBoolean(e.ysm);
            buf.writeResourceLocation(e.link);
            Status.write(buf, e.status);
        }

        static MaidEntry read(RegistryFriendlyByteBuf buf) {
            return new MaidEntry(buf.readUUID(), buf.readVarInt(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
                    buf.readFloat(), buf.readUtf(256), buf.readBoolean(), buf.readResourceLocation(), Status.read(buf));
        }
    }

    /**
     * The maids the player can reach, nearest first, and the state of TLM's AI chat for them: tokens used and the limit
     * (TLM's per-player budget), whether the LLM feature is on, and the range.
     */
    /** A notice about the setup, for the notices section under the screen (see {@code server.Alerts}). */
    public record Alert(String id, Component text) {}

    public static final int MAX_ALERTS = 16;

    public record MaidList(List<MaidEntry> maids, int tokens, int maxTokens, boolean llmEnabled, int range, List<Alert> alerts)
            implements CustomPacketPayload {
        public static final Type<MaidList> TYPE = payloadType("maid_list");
        public static final StreamCodec<RegistryFriendlyByteBuf, MaidList> CODEC = StreamCodec.of(
                (buf, l) -> {
                    List<MaidEntry> m = l.maids.size() > MAX_MAIDS ? l.maids.subList(0, MAX_MAIDS) : l.maids;
                    buf.writeVarInt(m.size());
                    for (MaidEntry e : m) MaidEntry.write(buf, e);
                    buf.writeVarInt(l.tokens);
                    buf.writeVarInt(l.maxTokens);
                    buf.writeBoolean(l.llmEnabled);
                    buf.writeVarInt(l.range);
                    List<Alert> a = l.alerts.size() > MAX_ALERTS ? l.alerts.subList(0, MAX_ALERTS) : l.alerts;
                    buf.writeVarInt(a.size());
                    for (Alert alert : a) {
                        buf.writeUtf(alert.id(), 64);
                        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, alert.text());
                    }
                },
                buf -> {
                    int n = checkedSize(buf.readVarInt(), MAX_MAIDS);
                    List<MaidEntry> m = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) m.add(MaidEntry.read(buf));
                    int tokens = buf.readVarInt(), maxTokens = buf.readVarInt();
                    boolean llm = buf.readBoolean();
                    int range = buf.readVarInt();
                    int na = checkedSize(buf.readVarInt(), MAX_ALERTS);
                    List<Alert> alerts = new ArrayList<>(na);
                    for (int i = 0; i < na; i++) alerts.add(new Alert(buf.readUtf(64), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf)));
                    return new MaidList(m, tokens, maxTokens, llm, range, alerts);
                });
        @Override public Type<MaidList> type() { return TYPE; }
    }

    /**
     * One line of a maid's conversation: as TLM's history screen shows it (USER, MAID, TOOL), a line from Self-Talk's
     * archive (SELF; {@code tag} = its source key "self_talk", "welcome" or "inter_chat", a "|", and the speaker's name),
     * or a Maid Brain report (REPORT; {@code tag} = the report's kind). {@code text} is plain words for all but reports.
     */
    public record Line(Role role, Component text, long gameTime, String tag) {
        public enum Role { USER, MAID, TOOL, SELF, REPORT }

        public Line(Role role, String text, long gameTime) {
            this(role, Component.literal(text), gameTime, "");
        }

        /** The words, for plain lines. */
        public String plain() {
            return text.getString();
        }

        static void write(RegistryFriendlyByteBuf buf, Line l) {
            buf.writeByte(l.role.ordinal());
            if (l.role == Role.REPORT) {
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, l.text);
            } else {
                buf.writeUtf(clip(l.text.getString(), MAX_LINE), MAX_LINE);
            }
            buf.writeLong(l.gameTime);
            buf.writeUtf(clip(l.tag, 256), 256);
        }

        static Line read(RegistryFriendlyByteBuf buf) {
            int r = buf.readByte();
            Role role = r >= 0 && r < Role.values().length ? Role.values()[r] : Role.TOOL;
            Component text = role == Role.REPORT ? ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf) : Component.literal(buf.readUtf(MAX_LINE));
            return new Line(role, text, buf.readLong(), buf.readUtf(256));
        }
    }

    /** A maid's whole conversation (the last {@link #MAX_LINES} lines), oldest first. */
    public record History(UUID maid, List<Line> lines) implements CustomPacketPayload {
        public static final Type<History> TYPE = payloadType("history");
        public static final StreamCodec<RegistryFriendlyByteBuf, History> CODEC = StreamCodec.of(
                (buf, h) -> {
                    buf.writeUUID(h.maid);
                    List<Line> l = h.lines.size() > MAX_LINES ? h.lines.subList(h.lines.size() - MAX_LINES, h.lines.size()) : h.lines;
                    buf.writeVarInt(l.size());
                    for (Line line : l) Line.write(buf, line);
                },
                buf -> {
                    UUID maid = buf.readUUID();
                    int n = checkedSize(buf.readVarInt(), MAX_LINES);
                    List<Line> l = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) l.add(Line.read(buf));
                    return new History(maid, l);
                });
        @Override public Type<History> type() { return TYPE; }
    }

    public record Failure(UUID id, Component reason) {}

    /** What became of a Send: the maids now thinking about it, and those it couldn't go to, with why. */
    public record SendResult(List<UUID> started, List<Failure> failures) implements CustomPacketPayload {
        public static final Type<SendResult> TYPE = payloadType("send_result");
        public static final StreamCodec<RegistryFriendlyByteBuf, SendResult> CODEC = StreamCodec.of(
                (buf, r) -> {
                    writeUuids(buf, r.started);
                    buf.writeVarInt(r.failures.size());
                    for (Failure f : r.failures) {
                        buf.writeUUID(f.id);
                        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, f.reason);
                    }
                },
                buf -> {
                    List<UUID> started = readUuids(buf, MAX_TARGETS);
                    int n = checkedSize(buf.readVarInt(), MAX_TARGETS);
                    List<Failure> f = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) f.add(new Failure(buf.readUUID(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf)));
                    return new SendResult(started, f);
                });
        @Override public Type<SendResult> type() { return TYPE; }
    }

    /** What became of a Command: the maids it was applied to, and those it wasn't, with why. */
    public record CommandResult(List<UUID> applied, List<Failure> failures) implements CustomPacketPayload {
        public static final Type<CommandResult> TYPE = payloadType("command_result");
        public static final StreamCodec<RegistryFriendlyByteBuf, CommandResult> CODEC = StreamCodec.of(
                (buf, r) -> {
                    writeUuids(buf, r.applied);
                    writeFailures(buf, r.failures);
                },
                buf -> new CommandResult(readUuids(buf, MAX_TARGETS), readFailures(buf)));
        @Override public Type<CommandResult> type() { return TYPE; }
    }

    /**
     * One task in the picker: whether she can take it now, and the tooltip TLM's maid screen shows for it (description,
     * enable conditions in red and green when it can't be taken, other conditions).
     */
    public record TaskOption(ResourceLocation id, boolean enabled, List<Component> tooltip) {}

    public record TaskOptions(UUID maid, List<TaskOption> options) implements CustomPacketPayload {
        public static final Type<TaskOptions> TYPE = payloadType("task_options");
        static final int MAX_OPTIONS = 256, MAX_TOOLTIP = 32;
        public static final StreamCodec<RegistryFriendlyByteBuf, TaskOptions> CODEC = StreamCodec.of(
                (buf, t) -> {
                    buf.writeUUID(t.maid);
                    List<TaskOption> o = t.options.size() > MAX_OPTIONS ? t.options.subList(0, MAX_OPTIONS) : t.options;
                    buf.writeVarInt(o.size());
                    for (TaskOption opt : o) {
                        buf.writeResourceLocation(opt.id);
                        buf.writeBoolean(opt.enabled);
                        List<Component> tip = opt.tooltip.size() > MAX_TOOLTIP ? opt.tooltip.subList(0, MAX_TOOLTIP) : opt.tooltip;
                        buf.writeVarInt(tip.size());
                        for (Component c : tip) ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, c);
                    }
                },
                buf -> {
                    UUID maid = buf.readUUID();
                    int n = checkedSize(buf.readVarInt(), MAX_OPTIONS);
                    List<TaskOption> o = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        ResourceLocation id = buf.readResourceLocation();
                        boolean enabled = buf.readBoolean();
                        int m = checkedSize(buf.readVarInt(), MAX_TOOLTIP);
                        List<Component> tip = new ArrayList<>(m);
                        for (int j = 0; j < m; j++) tip.add(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
                        o.add(new TaskOption(id, enabled, tip));
                    }
                    return new TaskOptions(maid, o);
                });
        @Override public Type<TaskOptions> type() { return TYPE; }
    }

    /** A new report about one of the player's maids, for the toast and the unread marker; it also enters her history. */
    /** A report for the toast or the notice line; {@code words} = her own words for it (LLM), or empty. */
    /** 0.21.6: one of the household's marked places, for the master's map: whose idea (own: a maid's), who marked it. */
    public record MapPlace(String name, String dim, int x, int y, int z, boolean own, String markedBy) {}

    /** 0.21.6: the household's marked places, sent to the master's client for Xaero's Minimap. */
    public record MapPlaces(List<MapPlace> places) implements CustomPacketPayload {
        public static final Type<MapPlaces> TYPE = payloadType("map_places");
        public static final int MAX = 256;
        public static final StreamCodec<RegistryFriendlyByteBuf, MapPlaces> CODEC = StreamCodec.of(
                (buf, m) -> {
                    List<MapPlace> l = m.places.size() > MAX ? m.places.subList(0, MAX) : m.places;
                    buf.writeVarInt(l.size());
                    for (MapPlace p : l) {
                        buf.writeUtf(clip(p.name(), 96), 96);
                        buf.writeUtf(clip(p.dim(), 128), 128);
                        buf.writeInt(p.x());
                        buf.writeInt(p.y());
                        buf.writeInt(p.z());
                        buf.writeBoolean(p.own());
                        buf.writeUtf(clip(p.markedBy(), 64), 64);
                    }
                },
                buf -> {
                    int n = Math.min(MAX, buf.readVarInt());
                    List<MapPlace> l = new java.util.ArrayList<>();
                    for (int i = 0; i < n; i++) l.add(new MapPlace(buf.readUtf(96), buf.readUtf(128), buf.readInt(), buf.readInt(), buf.readInt(), buf.readBoolean(), buf.readUtf(64)));
                    return new MapPlaces(l);
                });
        @Override public Type<MapPlaces> type() { return TYPE; }
    }

    public record Report(UUID maid, Component maidName, String kind, Component text, String words) implements CustomPacketPayload {
        public static final Type<Report> TYPE = payloadType("report");
        public static final StreamCodec<RegistryFriendlyByteBuf, Report> CODEC = StreamCodec.of(
                (buf, r) -> {
                    buf.writeUUID(r.maid);
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, r.maidName);
                    buf.writeUtf(clip(r.kind, 64), 64);
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, r.text);
                    buf.writeUtf(clip(r.words, MAX_LINE), MAX_LINE);
                },
                buf -> new Report(buf.readUUID(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), buf.readUtf(64),
                        ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), buf.readUtf(MAX_LINE)));
        @Override public Type<Report> type() { return TYPE; }
    }

    // --- helpers --------------------------------------------------------------------------------------------------

    static void writeFailures(RegistryFriendlyByteBuf buf, List<Failure> failures) {
        List<Failure> f = failures.size() > MAX_TARGETS ? failures.subList(0, MAX_TARGETS) : failures;
        buf.writeVarInt(f.size());
        for (Failure x : f) {
            buf.writeUUID(x.id());
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, x.reason());
        }
    }

    static List<Failure> readFailures(RegistryFriendlyByteBuf buf) {
        int n = checkedSize(buf.readVarInt(), MAX_TARGETS);
        List<Failure> f = new ArrayList<>(n);
        for (int i = 0; i < n; i++) f.add(new Failure(buf.readUUID(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf)));
        return f;
    }

    static String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    static int checkedSize(int n, int max) {
        if (n < 0 || n > max) throw new IllegalArgumentException("list too long: " + n + " > " + max);
        return n;
    }

    static void writeUuids(FriendlyByteBuf buf, List<UUID> ids) {
        List<UUID> l = ids.size() > MAX_TARGETS ? ids.subList(0, MAX_TARGETS) : ids;
        buf.writeVarInt(l.size());
        for (UUID id : l) buf.writeUUID(id);
    }

    static List<UUID> readUuids(FriendlyByteBuf buf, int max) {
        int n = checkedSize(buf.readVarInt(), max);
        List<UUID> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) l.add(buf.readUUID());
        return l;
    }

    // --- 0.13.0: the Mind tab -------------------------------------------------------------------------------------

    /**
     * One row of the Plan view: an errand, a step or a line of information, with the rows under it. {@code kind}:
     * errand, step, info, decision, branch; {@code state}: now, done, todo, skipped, waiting, taken, not_taken, none.
     */
    public record MindNode(String kind, String state, String text, String note, String raw, List<MindNode> children) {
        static final int MAX_DEPTH = 8, MAX_CHILDREN = 64, MAX = 4096;

        static void write(FriendlyByteBuf buf, MindNode n, int depth) {
            buf.writeUtf(n.kind, 16);
            buf.writeUtf(n.state, 16);
            buf.writeUtf(cut(n.text, MAX), MAX);
            buf.writeUtf(cut(n.note, MAX), MAX);
            buf.writeUtf(cut(n.raw, MAX), MAX);
            List<MindNode> c = depth >= MAX_DEPTH ? List.of() : n.children.size() > MAX_CHILDREN ? n.children.subList(0, MAX_CHILDREN) : n.children;
            buf.writeVarInt(c.size());
            for (MindNode x : c) write(buf, x, depth + 1);
        }

        static MindNode read(FriendlyByteBuf buf, int depth) {
            String kind = buf.readUtf(16), state = buf.readUtf(16), text = buf.readUtf(MAX), note = buf.readUtf(MAX), raw = buf.readUtf(MAX);
            int n = buf.readVarInt();
            if (n < 0 || n > MAX_CHILDREN || depth >= MAX_DEPTH && n > 0) throw new IllegalArgumentException("bad Mind plan");
            List<MindNode> c = new ArrayList<>(n);
            for (int i = 0; i < n; i++) c.add(read(buf, depth + 1));
            return new MindNode(kind, state, text, note, raw, c);
        }
    }

    /**
     * One event in the Trace view. {@code kind}: you, request, call, result, said, self, report, words, guard, error,
     * errand; {@code flow}: the conversation it belongs to (the event that started it), so concurrent ones don't
     * interleave; {@code full}: the whole request can be asked for ({@link MindFullRequest}); {@code outcome} (0.25.1):
     * the outcome log line it's about (an errand's or a run's end, a routine's step), which her master can mark good or
     * bad ({@link MindMark}), or "" (a mark's own event carries the line it marked).
     */
    public record MindEvent(long seq, long flow, long day, String clock, String kind, String text, String note, String raw, boolean full, String outcome) {
        static final int MAX = 4096;

        static void write(FriendlyByteBuf buf, MindEvent e) {
            buf.writeVarLong(e.seq);
            buf.writeVarLong(e.flow);
            buf.writeVarLong(e.day);
            buf.writeUtf(e.clock, 16);
            buf.writeUtf(e.kind, 16);
            buf.writeUtf(cut(e.text, MAX), MAX);
            buf.writeUtf(cut(e.note, MAX), MAX);
            buf.writeUtf(cut(e.raw, MAX), MAX);
            buf.writeBoolean(e.full);
            buf.writeUtf(cut(e.outcome, 64), 64);
        }

        static MindEvent read(FriendlyByteBuf buf) {
            return new MindEvent(buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readUtf(16), buf.readUtf(16), buf.readUtf(MAX), buf.readUtf(MAX), buf.readUtf(MAX), buf.readBoolean(),
                    buf.readUtf(64));
        }
    }

    /** 0.25.1: her master marks the outcome of an event in her trace ({@code seq}) good or bad, with a note (may be empty). */
    public record MindMark(UUID maid, long seq, String verdict, String note) implements CustomPacketPayload {
        public static final Type<MindMark> TYPE = payloadType("mind_mark");
        public static final int MAX_NOTE = 300;
        public static final StreamCodec<FriendlyByteBuf, MindMark> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.maid);
                    buf.writeVarLong(p.seq);
                    buf.writeUtf(p.verdict, 8);
                    buf.writeUtf(cut(p.note, MAX_NOTE), MAX_NOTE);
                },
                buf -> new MindMark(buf.readUUID(), buf.readVarLong(), buf.readUtf(8), buf.readUtf(MAX_NOTE)));
        @Override public Type<MindMark> type() { return TYPE; }
    }

    /** 0.25.1: her master's Stop in the Mind tab; {@code then}: "come" (she comes to him) or "usual" (her usual ways). */
    public record MindStop(UUID maid, String then) implements CustomPacketPayload {
        public static final Type<MindStop> TYPE = payloadType("mind_stop");
        public static final StreamCodec<FriendlyByteBuf, MindStop> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.maid);
                    buf.writeUtf(p.then, 8);
                },
                buf -> new MindStop(buf.readUUID(), buf.readUtf(8)));
        @Override public Type<MindStop> type() { return TYPE; }
    }

    /** The Mind tab, for one maid: her plan now and her trace after event {@code since} (0: all that's kept). */
    public record MindRequest(UUID maid, long since) implements CustomPacketPayload {
        public static final Type<MindRequest> TYPE = payloadType("mind_request");
        public static final StreamCodec<FriendlyByteBuf, MindRequest> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.maid);
                    buf.writeVarLong(p.since);
                },
                buf -> new MindRequest(buf.readUUID(), buf.readVarLong()));
        @Override public Type<MindRequest> type() { return TYPE; }
    }

    /**
     * Her plan (as rows), where it came from ({@code asked}), the facts behind it ({@code facts}, for Details), and the
     * trace events after the request's {@code since}; {@code first}: the oldest event still kept.
     */
    public record MindState(UUID maid, List<MindNode> plan, String asked, List<String> facts, List<MindEvent> events, long first) implements CustomPacketPayload {
        public static final Type<MindState> TYPE = payloadType("mind_state");
        public static final int MAX_EVENTS = 128;
        public static final StreamCodec<FriendlyByteBuf, MindState> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.maid);
                    List<MindNode> plan = p.plan.size() > MindNode.MAX_CHILDREN ? p.plan.subList(0, MindNode.MAX_CHILDREN) : p.plan;
                    buf.writeVarInt(plan.size());
                    for (MindNode n : plan) MindNode.write(buf, n, 0);
                    buf.writeUtf(cut(p.asked, MindNode.MAX), MindNode.MAX);
                    List<String> facts = p.facts.size() > 16 ? p.facts.subList(0, 16) : p.facts;
                    buf.writeVarInt(facts.size());
                    for (String f : facts) buf.writeUtf(cut(f, MindNode.MAX), MindNode.MAX);
                    List<MindEvent> ev = p.events.size() > MAX_EVENTS ? p.events.subList(p.events.size() - MAX_EVENTS, p.events.size()) : p.events;
                    buf.writeVarInt(ev.size());
                    for (MindEvent e : ev) MindEvent.write(buf, e);
                    buf.writeVarLong(p.first);
                },
                buf -> {
                    UUID maid = buf.readUUID();
                    int n = buf.readVarInt();
                    if (n < 0 || n > MindNode.MAX_CHILDREN) throw new IllegalArgumentException("bad Mind plan");
                    List<MindNode> plan = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) plan.add(MindNode.read(buf, 0));
                    String asked = buf.readUtf(MindNode.MAX);
                    int f = buf.readVarInt();
                    if (f < 0 || f > 16) throw new IllegalArgumentException("bad Mind facts");
                    List<String> facts = new ArrayList<>(f);
                    for (int i = 0; i < f; i++) facts.add(buf.readUtf(MindNode.MAX));
                    int m = buf.readVarInt();
                    if (m < 0 || m > MAX_EVENTS) throw new IllegalArgumentException("bad Mind trace");
                    List<MindEvent> ev = new ArrayList<>(m);
                    for (int i = 0; i < m; i++) ev.add(MindEvent.read(buf));
                    return new MindState(maid, plan, asked, facts, ev, buf.readVarLong());
                });
        @Override public Type<MindState> type() { return TYPE; }
    }

    /** The whole of a request in her trace (kept for her last few). */
    public record MindFullRequest(UUID maid, long seq) implements CustomPacketPayload {
        public static final Type<MindFullRequest> TYPE = payloadType("mind_full_request");
        public static final StreamCodec<FriendlyByteBuf, MindFullRequest> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.maid);
                    buf.writeVarLong(p.seq);
                },
                buf -> new MindFullRequest(buf.readUUID(), buf.readVarLong()));
        @Override public Type<MindFullRequest> type() { return TYPE; }
    }

    /** The whole request (empty when it's no longer kept). */
    public record MindFull(UUID maid, long seq, String text) implements CustomPacketPayload {
        public static final Type<MindFull> TYPE = payloadType("mind_full");
        public static final int MAX = 200_000;
        public static final StreamCodec<FriendlyByteBuf, MindFull> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.maid);
                    buf.writeVarLong(p.seq);
                    buf.writeUtf(cut(p.text, MAX), MAX);
                },
                buf -> new MindFull(buf.readUUID(), buf.readVarLong(), buf.readUtf(MAX)));
        @Override public Type<MindFull> type() { return TYPE; }
    }

    /**
     * A maid's path to draw (0.16.1, {@code /maidbrain path show}): her entity id, which path (a number per maid), from
     * TLM's pathfinder or not, the next step, each step's block, her feet height there and its move (the ordinal of
     * {@code Planner.Move}; 0 for TLM's), whether it reaches the goal and why the search stopped; and, when asked for, the
     * blocks the search looked at (relative to the first step, with the time to get there, her feet height and flags).
     * No steps: nothing to draw.
     */
    public record PathView(int maid, int seq, boolean tlm, int next, int[] xs, int[] ys, int[] zs, float[] feet, byte[] moves, boolean reached, String why,
                           int searched, short[] sx, short[] sy, short[] sz, float[] sticks, float[] sfeet, byte[] sflags) implements CustomPacketPayload {
        public static final Type<PathView> TYPE = payloadType("path_view");
        public static final int MAX_STEPS = 4096, MAX_SEARCHED = 40_000;
        public static final StreamCodec<FriendlyByteBuf, PathView> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.maid);
                    buf.writeVarInt(p.seq);
                    buf.writeBoolean(p.tlm);
                    buf.writeVarInt(p.next);
                    int n = Math.min(MAX_STEPS, p.xs.length);
                    buf.writeVarInt(n);
                    for (int i = 0; i < n; i++) {
                        buf.writeInt(p.xs[i]);
                        buf.writeInt(p.ys[i]);
                        buf.writeInt(p.zs[i]);
                        buf.writeFloat(p.feet[i]);
                        buf.writeByte(p.moves[i]);
                    }
                    buf.writeBoolean(p.reached);
                    buf.writeUtf(cut(p.why, 256), 256);
                    int m = Math.min(MAX_SEARCHED, p.searched);
                    buf.writeVarInt(m);
                    for (int i = 0; i < m; i++) {
                        buf.writeShort(p.sx[i]);
                        buf.writeShort(p.sy[i]);
                        buf.writeShort(p.sz[i]);
                        buf.writeFloat(p.sticks[i]);
                        buf.writeFloat(p.sfeet[i]);
                        buf.writeByte(p.sflags[i]);
                    }
                },
                buf -> {
                    int maid = buf.readVarInt(), seq = buf.readVarInt();
                    boolean tlm = buf.readBoolean();
                    int next = buf.readVarInt(), n = buf.readVarInt();
                    if (n < 0 || n > MAX_STEPS) throw new IllegalArgumentException("bad path view");
                    int[] xs = new int[n], ys = new int[n], zs = new int[n];
                    float[] feet = new float[n];
                    byte[] moves = new byte[n];
                    for (int i = 0; i < n; i++) {
                        xs[i] = buf.readInt();
                        ys[i] = buf.readInt();
                        zs[i] = buf.readInt();
                        feet[i] = buf.readFloat();
                        moves[i] = buf.readByte();
                    }
                    boolean reached = buf.readBoolean();
                    String why = buf.readUtf(256);
                    int m = buf.readVarInt();
                    if (m < 0 || m > MAX_SEARCHED) throw new IllegalArgumentException("bad path search");
                    short[] sx = new short[m], sy = new short[m], sz = new short[m];
                    float[] st = new float[m], sf = new float[m];
                    byte[] fl = new byte[m];
                    for (int i = 0; i < m; i++) {
                        sx[i] = buf.readShort();
                        sy[i] = buf.readShort();
                        sz[i] = buf.readShort();
                        st[i] = buf.readFloat();
                        sf[i] = buf.readFloat();
                        fl[i] = buf.readByte();
                    }
                    return new PathView(maid, seq, tlm, next, xs, ys, zs, feet, moves, reached, why, m, sx, sy, sz, st, sf, fl);
                });
        @Override public Type<PathView> type() { return TYPE; }
    }

    /** Where she is on the path being drawn: its number, the next step, and the point her steering aims at. */
    public record PathProgress(int maid, int seq, int next, float aimX, float aimY, float aimZ) implements CustomPacketPayload {
        public static final Type<PathProgress> TYPE = payloadType("path_progress");
        public static final StreamCodec<FriendlyByteBuf, PathProgress> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.maid);
                    buf.writeVarInt(p.seq);
                    buf.writeVarInt(p.next);
                    buf.writeFloat(p.aimX);
                    buf.writeFloat(p.aimY);
                    buf.writeFloat(p.aimZ);
                },
                buf -> new PathProgress(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat()));
        @Override public Type<PathProgress> type() { return TYPE; }
    }

    /**
     * 0.18.0, the ray visualiser: one of a maid's glances. Her eyes and where she looked, her field of view (centre and
     * side half-angles, degrees) and range; each line's end and whether it got through ({@code rayOk}); each block she
     * considered, with what became of it ({@code status}: {@code BlockSight.Status} ordinal) and its kind
     * ({@code Noticeable.Kind} ordinal, -1 for a block seen gone).
     */
    public record SightView(int maid, float ex, float ey, float ez, float yaw, float pitch, float centre, float side, float range,
                            float[] rays, byte[] rayOk, int[] bx, int[] by, int[] bz, byte[] status, byte[] kind,
                            float[] cbox, byte[] cstatus) implements CustomPacketPayload {
        public static final Type<SightView> TYPE = payloadType("sight_view");
        /** 0.20.0: creatures, as boxes (6 floats each) with what came of each (Sight.Status ordinal). */
        public static final int MAX_RAYS = 512, MAX_BLOCKS = 1024, MAX_CREATURES = 128;
        public static final StreamCodec<FriendlyByteBuf, SightView> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.maid);
                    for (float f : new float[]{p.ex, p.ey, p.ez, p.yaw, p.pitch, p.centre, p.side, p.range}) buf.writeFloat(f);
                    int n = Math.min(MAX_RAYS, p.rayOk.length);
                    buf.writeVarInt(n);
                    for (int i = 0; i < n; i++) {
                        buf.writeFloat(p.rays[i * 3]);
                        buf.writeFloat(p.rays[i * 3 + 1]);
                        buf.writeFloat(p.rays[i * 3 + 2]);
                        buf.writeByte(p.rayOk[i]);
                    }
                    int m = Math.min(MAX_BLOCKS, p.status.length);
                    buf.writeVarInt(m);
                    for (int i = 0; i < m; i++) {
                        buf.writeInt(p.bx[i]);
                        buf.writeInt(p.by[i]);
                        buf.writeInt(p.bz[i]);
                        buf.writeByte(p.status[i]);
                        buf.writeByte(p.kind[i]);
                    }
                    int k = Math.min(MAX_CREATURES, p.cstatus.length);
                    buf.writeVarInt(k);
                    for (int i = 0; i < k; i++) {
                        for (int j = 0; j < 6; j++) buf.writeFloat(p.cbox[i * 6 + j]);
                        buf.writeByte(p.cstatus[i]);
                    }
                },
                buf -> {
                    int maid = buf.readVarInt();
                    float[] h = new float[8];
                    for (int i = 0; i < 8; i++) h[i] = buf.readFloat();
                    int n = Math.min(MAX_RAYS, buf.readVarInt());
                    float[] rays = new float[n * 3];
                    byte[] ok = new byte[n];
                    for (int i = 0; i < n; i++) {
                        rays[i * 3] = buf.readFloat();
                        rays[i * 3 + 1] = buf.readFloat();
                        rays[i * 3 + 2] = buf.readFloat();
                        ok[i] = buf.readByte();
                    }
                    int m = Math.min(MAX_BLOCKS, buf.readVarInt());
                    int[] bx = new int[m], by = new int[m], bz = new int[m];
                    byte[] st = new byte[m], kd = new byte[m];
                    for (int i = 0; i < m; i++) {
                        bx[i] = buf.readInt();
                        by[i] = buf.readInt();
                        bz[i] = buf.readInt();
                        st[i] = buf.readByte();
                        kd[i] = buf.readByte();
                    }
                    int k = Math.min(MAX_CREATURES, buf.readVarInt());
                    float[] cb = new float[k * 6];
                    byte[] cs = new byte[k];
                    for (int i = 0; i < k; i++) {
                        for (int j = 0; j < 6; j++) cb[i * 6 + j] = buf.readFloat();
                        cs[i] = buf.readByte();
                    }
                    return new SightView(maid, h[0], h[1], h[2], h[3], h[4], h[5], h[6], h[7], rays, ok, bx, by, bz, st, kd, cb, cs);
                });
        @Override public Type<SightView> type() { return TYPE; }
    }

    /**
     * 0.22.0: sounds she heard (or that stayed under her threshold) since the last view, for {@code /maidbrain sight show}:
     * where each was, where she thinks it was, its loudness at her ears, and flags (Hearing.HEARD, CLEAR_F, USED, RAYLESS,
     * BLOCKED).
     */
    public record HeardView(int maid, float ex, float ey, float ez, float[] src, float[] est, float[] loud, byte[] flags) implements CustomPacketPayload {
        public static final Type<HeardView> TYPE = payloadType("heard_view");
        public static final int MAX = 128;
        public static final StreamCodec<FriendlyByteBuf, HeardView> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.maid);
                    buf.writeFloat(p.ex);
                    buf.writeFloat(p.ey);
                    buf.writeFloat(p.ez);
                    int n = Math.min(MAX, p.flags.length);
                    buf.writeVarInt(n);
                    for (int i = 0; i < n; i++) {
                        for (int j = 0; j < 3; j++) buf.writeFloat(p.src[i * 3 + j]);
                        for (int j = 0; j < 3; j++) buf.writeFloat(p.est[i * 3 + j]);
                        buf.writeFloat(p.loud[i]);
                        buf.writeByte(p.flags[i]);
                    }
                },
                buf -> {
                    int maid = buf.readVarInt();
                    float ex = buf.readFloat(), ey = buf.readFloat(), ez = buf.readFloat();
                    int n = Math.min(MAX, buf.readVarInt());
                    float[] src = new float[n * 3], est = new float[n * 3], loud = new float[n];
                    byte[] flags = new byte[n];
                    for (int i = 0; i < n; i++) {
                        for (int j = 0; j < 3; j++) src[i * 3 + j] = buf.readFloat();
                        for (int j = 0; j < 3; j++) est[i * 3 + j] = buf.readFloat();
                        loud[i] = buf.readFloat();
                        flags[i] = buf.readByte();
                    }
                    return new HeardView(maid, ex, ey, ez, src, est, loud, flags);
                });
        @Override public Type<HeardView> type() { return TYPE; }
    }

    static String cut(String s, int max) {
        return s == null ? "" : s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
