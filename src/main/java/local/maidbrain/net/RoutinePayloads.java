package local.maidbrain.net;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import local.maidbrain.MaidBrain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The routine editor's messages (0.17.0, section 6 of the build tab). */
public final class RoutinePayloads {
    private RoutinePayloads() {}

    /** Longest routine JSON sent either way (the store's own limit). */
    public static final int MAX_JSON = 64 * 1024;
    static final int MAX_NAME = 128, MAX_TEXT = 8192, MAX_ROUTINES = 128, MAX_LIST = 512, MAX_PROBLEMS = 64, MAX_VERSIONS = 64;

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String name) {
        return new CustomPacketPayload.Type<>(MaidBrain.id(name));
    }

    // --- client to server -----------------------------------------------------------------------------------------

    /** The editor is open for this maid: send the household's routines, and the piece she's on while she runs one. */
    public record Open(UUID maid) implements CustomPacketPayload {
        public static final Type<Open> TYPE = payloadType("routines_open");
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.of((b, p) -> b.writeUUID(p.maid), b -> new Open(b.readUUID()));
        @Override public Type<Open> type() { return TYPE; }
    }

    /** The editor closed. */
    public record Close() implements CustomPacketPayload {
        public static final Type<Close> TYPE = payloadType("routines_close");
        public static final StreamCodec<FriendlyByteBuf, Close> CODEC = StreamCodec.unit(new Close());
        @Override public Type<Close> type() { return TYPE; }
    }

    /** One routine's JSON, please. */
    public record Get(UUID maid, String name) implements CustomPacketPayload {
        public static final Type<Get> TYPE = payloadType("routine_get");
        public static final StreamCodec<FriendlyByteBuf, Get> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.name, MAX_NAME);
                },
                b -> new Get(b.readUUID(), b.readUtf(MAX_NAME)));
        @Override public Type<Get> type() { return TYPE; }
    }

    /** Save this JSON as {@code name} (renaming {@code from} first when it's another routine's name). */
    public record Save(UUID maid, String from, String name, String json) implements CustomPacketPayload {
        public static final Type<Save> TYPE = payloadType("routine_save");
        public static final StreamCodec<FriendlyByteBuf, Save> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.from, MAX_NAME);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeUtf(p.json, MAX_JSON);
                },
                b -> new Save(b.readUUID(), b.readUtf(MAX_NAME), b.readUtf(MAX_NAME), b.readUtf(MAX_JSON)));
        @Override public Type<Save> type() { return TYPE; }
    }

    /** What the editor's buttons ask of the server (0.17.3: APPLY, with the version's number as arg, in place of RESTORE). */
    /** 0.26.4: SHARE (the routine and those it calls to the shared folder), IMPORT_SHARED (arg: a shared routine's name). */
    public enum Act { RUN_ONCE, MAKE_TASK, STOP, DELETE, COPY, APPLY, IMPORT, SHARE, IMPORT_SHARED }

    /** A button: run it once, make it her routine, stop her, delete, copy, put an earlier version back, import JSON. */
    public record Do(UUID maid, String name, Act act, String arg) implements CustomPacketPayload {
        public static final Type<Do> TYPE = payloadType("routine_do");
        public static final StreamCodec<FriendlyByteBuf, Do> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeEnum(p.act);
                    b.writeUtf(p.arg, MAX_JSON);
                },
                b -> new Do(b.readUUID(), b.readUtf(MAX_NAME), b.readEnum(Act.class), b.readUtf(MAX_JSON)));
        @Override public Type<Do> type() { return TYPE; }
    }

    /** 0.17.3: a routine's history, please; with version {@code n}'s JSON and the one in use when n > 0. */
    public record HistoryAsk(UUID maid, String name, int n) implements CustomPacketPayload {
        public static final Type<HistoryAsk> TYPE = payloadType("routine_history_ask");
        public static final StreamCodec<FriendlyByteBuf, HistoryAsk> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeVarInt(p.n);
                },
                b -> new HistoryAsk(b.readUUID(), b.readUtf(MAX_NAME), b.readVarInt()));
        @Override public Type<HistoryAsk> type() { return TYPE; }
    }

    // --- server to client -----------------------------------------------------------------------------------------

    /** A routine in the list: who wrote it, whether it fits her grid, its size, how many versions are kept (0.17.3). */
    /** 0.26.3: {@code takes}, what it takes (its names and types, in order), for the editor's Call piece and its checks. */
    public record Info(String name, String author, boolean fits, int pieces, int versions, List<local.maidbrain.routine.Program.Take> takes) {}

    /** One of her tasks Work as can use: TLM's id and the name her screen shows. */
    public record Task(String id, String name) {}

    /** The household's routines and what the editor needs to check one: her grid, her routine, places, tasks. */
    /** 0.26.4: {@code shared}, the names of the routines in the shared folder (config/maidbrain/routines). */
    public record State(UUID maid, int grid, String taskRoutine, boolean onTask, List<Info> routines, List<String> places,
                        List<Task> tasks, List<String> shared) implements CustomPacketPayload {
        public static final Type<State> TYPE = payloadType("routines_state");
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.of(
                (b, s) -> {
                    b.writeUUID(s.maid);
                    b.writeVarInt(s.grid);
                    b.writeUtf(s.taskRoutine, MAX_NAME);
                    b.writeBoolean(s.onTask);
                    b.writeVarInt(Math.min(s.routines.size(), MAX_ROUTINES));
                    for (Info i : s.routines.subList(0, Math.min(s.routines.size(), MAX_ROUTINES))) {
                        b.writeUtf(i.name, MAX_NAME);
                        b.writeUtf(i.author, MAX_NAME);
                        b.writeBoolean(i.fits);
                        b.writeVarInt(i.pieces);
                        b.writeVarInt(i.versions);
                        b.writeVarInt(Math.min(i.takes.size(), local.maidbrain.routine.Spec.MAX_TAKES)); // 0.26.3
                        for (local.maidbrain.routine.Program.Take t : i.takes.subList(0, Math.min(i.takes.size(), local.maidbrain.routine.Spec.MAX_TAKES))) {
                            b.writeUtf(t.name(), MAX_NAME);
                            b.writeUtf(local.maidbrain.routine.Spec.takeWord(t.type()), MAX_NAME);
                        }
                    }
                    writeStrings(b, s.places);
                    b.writeVarInt(Math.min(s.tasks.size(), MAX_LIST));
                    for (Task t : s.tasks.subList(0, Math.min(s.tasks.size(), MAX_LIST))) {
                        b.writeUtf(t.id, MAX_NAME);
                        b.writeUtf(t.name, MAX_NAME);
                    }
                    writeStrings(b, s.shared); // 0.26.4
                },
                b -> {
                    UUID maid = b.readUUID();
                    int grid = b.readVarInt();
                    String task = b.readUtf(MAX_NAME);
                    boolean on = b.readBoolean();
                    int n = Math.min(b.readVarInt(), MAX_ROUTINES);
                    List<Info> rs = new ArrayList<>();
                    for (int i = 0; i < n; i++) {
                        String name = b.readUtf(MAX_NAME), author = b.readUtf(MAX_NAME);
                        boolean fits = b.readBoolean();
                        int pieces = b.readVarInt(), versions = b.readVarInt();
                        int k = Math.min(b.readVarInt(), local.maidbrain.routine.Spec.MAX_TAKES);
                        List<local.maidbrain.routine.Program.Take> takes = new ArrayList<>();
                        for (int j = 0; j < k; j++) {
                            String tn = b.readUtf(MAX_NAME);
                            local.maidbrain.routine.Spec.Type tt = local.maidbrain.routine.Spec.TAKE_TYPES.get(b.readUtf(MAX_NAME));
                            if (tt != null) takes.add(new local.maidbrain.routine.Program.Take(tn, tt));
                        }
                        rs.add(new Info(name, author, fits, pieces, versions, takes));
                    }
                    List<String> places = readStrings(b);
                    int m = Math.min(b.readVarInt(), MAX_LIST);
                    List<Task> tasks = new ArrayList<>();
                    for (int i = 0; i < m; i++) tasks.add(new Task(b.readUtf(MAX_NAME), b.readUtf(MAX_NAME)));
                    List<String> shared = readStrings(b); // 0.26.4
                    return new State(maid, grid, task, on, rs, places, tasks, shared);
                });
        @Override public Type<State> type() { return TYPE; }
    }

    /** One routine's JSON (with its cells). */
    /** A routine to show; 0.26.6: {@code unsaved}, one not in her household (a shared routine whose import was refused), opened as new. */
    public record Text(UUID maid, String name, String json, boolean unsaved) implements CustomPacketPayload {
        public Text(UUID maid, String name, String json) {
            this(maid, name, json, false);
        }

        public static final Type<Text> TYPE = payloadType("routine_text");
        public static final StreamCodec<FriendlyByteBuf, Text> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeUtf(p.json, MAX_JSON);
                    b.writeBoolean(p.unsaved);
                },
                b -> new Text(b.readUUID(), b.readUtf(MAX_NAME), b.readUtf(MAX_JSON), b.readBoolean()));
        @Override public Type<Text> type() { return TYPE; }
    }

    /**
     * 0.17.3: a version in the History screen: its number, who saved it and the day, the version it put back (0: none),
     * what changed from the one before it, and whether its steps and layout are those in use ({@code same}).
     */
    public record Row(int n, String author, long day, int from, String summary, boolean same) {}

    /** 0.17.3: a routine's versions (newest first) and, when one was asked for, its JSON and the one in use. */
    public record History(UUID maid, String name, List<Row> rows, int n, String json, String now) implements CustomPacketPayload {
        public static final Type<History> TYPE = payloadType("routine_history");
        public static final StreamCodec<FriendlyByteBuf, History> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeVarInt(Math.min(p.rows.size(), MAX_VERSIONS));
                    for (Row r : p.rows.subList(0, Math.min(p.rows.size(), MAX_VERSIONS))) {
                        b.writeVarInt(r.n);
                        b.writeUtf(clip(r.author, MAX_NAME), MAX_NAME);
                        b.writeVarLong(r.day);
                        b.writeVarInt(r.from);
                        b.writeUtf(clip(r.summary, MAX_NAME), MAX_NAME);
                        b.writeBoolean(r.same);
                    }
                    b.writeVarInt(p.n);
                    b.writeUtf(p.json, MAX_JSON);
                    b.writeUtf(p.now, MAX_JSON);
                },
                b -> {
                    UUID maid = b.readUUID();
                    String name = b.readUtf(MAX_NAME);
                    int k = Math.min(b.readVarInt(), MAX_VERSIONS);
                    List<Row> rows = new ArrayList<>();
                    for (int i = 0; i < k; i++) rows.add(new Row(b.readVarInt(), b.readUtf(MAX_NAME), b.readVarLong(), b.readVarInt(), b.readUtf(MAX_NAME), b.readBoolean()));
                    return new History(maid, name, rows, b.readVarInt(), b.readUtf(MAX_JSON), b.readUtf(MAX_JSON));
                });
        @Override public Type<History> type() { return TYPE; }
    }

    /** A problem as the server found it: its tree path ("steps 2 › place") and what's wrong. */
    public record ProblemLine(boolean error, String path, String message) {}

    /** What a button or a save did: done or not, what to say, the routine it's about now, and the problems. */
    public record Result(UUID maid, String name, boolean ok, String text, List<ProblemLine> problems) implements CustomPacketPayload {
        public static final Type<Result> TYPE = payloadType("routine_result");
        public static final StreamCodec<FriendlyByteBuf, Result> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeBoolean(p.ok);
                    b.writeUtf(clip(p.text, MAX_TEXT), MAX_TEXT);
                    b.writeVarInt(Math.min(p.problems.size(), MAX_PROBLEMS));
                    for (ProblemLine l : p.problems.subList(0, Math.min(p.problems.size(), MAX_PROBLEMS))) {
                        b.writeBoolean(l.error);
                        b.writeUtf(clip(l.path, MAX_NAME), MAX_NAME);
                        b.writeUtf(clip(l.message, MAX_TEXT), MAX_TEXT);
                    }
                },
                b -> {
                    UUID maid = b.readUUID();
                    String name = b.readUtf(MAX_NAME);
                    boolean ok = b.readBoolean();
                    String text = b.readUtf(MAX_TEXT);
                    int n = Math.min(b.readVarInt(), MAX_PROBLEMS);
                    List<ProblemLine> ps = new ArrayList<>();
                    for (int i = 0; i < n; i++) ps.add(new ProblemLine(b.readBoolean(), b.readUtf(MAX_NAME), b.readUtf(MAX_TEXT)));
                    return new Result(maid, name, ok, text, ps);
                });
        @Override public Type<Result> type() { return TYPE; }
    }

    /** The piece she's on while she runs a routine ("block#index", as the interpreter names it), or "" when she isn't. */
    public record Live(UUID maid, String name, String at) implements CustomPacketPayload {
        public static final Type<Live> TYPE = payloadType("routine_live");
        public static final StreamCodec<FriendlyByteBuf, Live> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.maid);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeUtf(p.at, MAX_NAME);
                },
                b -> new Live(b.readUUID(), b.readUtf(MAX_NAME), b.readUtf(MAX_NAME)));
        @Override public Type<Live> type() { return TYPE; }
    }

    static String clip(String s, int max) {
        return s == null ? "" : s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    static void writeStrings(FriendlyByteBuf b, List<String> list) {
        int n = Math.min(list.size(), MAX_LIST);
        b.writeVarInt(n);
        for (String s : list.subList(0, n)) b.writeUtf(clip(s, MAX_NAME), MAX_NAME);
    }

    static List<String> readStrings(FriendlyByteBuf b) {
        int n = Math.min(b.readVarInt(), MAX_LIST);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(b.readUtf(MAX_NAME));
        return out;
    }
}
