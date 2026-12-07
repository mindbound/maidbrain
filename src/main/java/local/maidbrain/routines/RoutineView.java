package local.maidbrain.routines;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.link.MaidLinks;
import local.maidbrain.net.RoutinePayloads;
import local.maidbrain.net.RoutinePayloads.Act;
import local.maidbrain.routine.Diff;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.server.ChatSessions;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The routine editor's server side (0.17.0, section 6 of the build tab): the household's routines for the maid it was
 * opened for, saving (checked again here, with her world), its buttons, and the live view: while the editor is open and
 * she runs a routine, the piece she's on, a few times a second.
 */
public final class RoutineView {
    private RoutineView() {}

    /** Who has the editor open, for which maid; and the live piece last sent. */
    record Watch(UUID maid, String[] last) {}

    static final Map<UUID, Watch> WATCHING = new ConcurrentHashMap<>();
    static final int LIVE_EVERY = 5;

    @Nullable
    static EntityMaid maid(ServerPlayer player, UUID id) {
        MaidLinks.Reach r = MaidLinks.find(player, id);
        if (r == null || !player.getUUID().equals(r.maid().getOwnerUUID())) return null;
        return r.maid();
    }

    static RoutineStore store(EntityMaid maid) {
        return RoutineStore.get(((ServerLevel) maid.level()).getServer());
    }

    public static void onOpen(ServerPlayer player, RoutinePayloads.Open p) {
        EntityMaid maid = maid(player, p.maid());
        if (maid == null) return;
        WATCHING.put(player.getUUID(), new Watch(p.maid(), new String[]{null, null}));
        sendState(player, maid);
    }

    public static void onClose(ServerPlayer player) {
        WATCHING.remove(player.getUUID());
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WATCHING.remove(event.getEntity().getUUID());
    }

    /** The list and what the editor checks with. */
    public static RoutinePayloads.State state(EntityMaid maid) {
        int grid = RoutineTools.grid(maid);
        List<RoutinePayloads.Info> infos = new ArrayList<>();
        UUID owner = maid.getOwnerUUID();
        if (owner != null) for (RoutineStore.Entry e : store(maid).all(owner)) {
            Program prog = ProgramJson.read(e.now().json()).program();
            String by = e.now().author().equals(RoutineStore.YOU) ? "" : e.now().author();
            infos.add(new RoutinePayloads.Info(e.name(), by, prog != null && RoutineTools.fits(prog, grid), prog == null ? 0 : prog.pieces(), e.versions().size(),
                    prog == null ? List.of() : List.copyOf(prog.takes)));
        }
        List<String> places = owner == null ? List.of() : Places.get(((ServerLevel) maid.level()).getServer()).all(owner).stream().map(Places.Place::name).toList();
        List<RoutinePayloads.Task> tasks = new ArrayList<>();
        for (IMaidTask t : TaskManager.getNotHiddenTaskList(maid)) {
            if (t.getUid().equals(RoutineTask.UID) || t == TaskManager.getIdleTask()) continue;
            tasks.add(new RoutinePayloads.Task(t.getUid().toString(), GameWorld.taskName(t)));
        }
        List<String> shared = SharedRoutines.all().stream().map(SharedRoutines.Shared::name).toList(); // 0.26.4
        return new RoutinePayloads.State(maid.getUUID(), grid, Runner.taskRoutineNow(maid), Runner.onTask(maid), infos, places, tasks, shared);
    }

    static void sendState(ServerPlayer player, EntityMaid maid) {
        ChatSessions.out.send(player, state(maid));
    }

    public static void onGet(ServerPlayer player, RoutinePayloads.Get p) {
        EntityMaid maid = maid(player, p.maid());
        if (maid == null || maid.getOwnerUUID() == null) return;
        RoutineStore.Entry e = store(maid).find(maid.getOwnerUUID(), p.name());
        if (e == null) {
            result(player, maid, p.name(), false, "There's no routine called \"" + p.name() + "\" any more.", List.of());
            return;
        }
        ChatSessions.out.send(player, new RoutinePayloads.Text(maid.getUUID(), e.name(), RoutineTools.namesNow(maid, e.now().json()))); // 0.26.3
    }

    /**
     * 0.17.3: the History screen: the routine's versions, newest first, each with what changed from the one before it
     * and whether it's the same as the one in use; with version {@code n}'s JSON and the one in use when n > 0.
     */
    public static void onHistory(ServerPlayer player, RoutinePayloads.HistoryAsk p) {
        EntityMaid maid = maid(player, p.maid());
        if (maid == null || maid.getOwnerUUID() == null) return;
        RoutineStore.Entry e = store(maid).find(maid.getOwnerUUID(), p.name());
        if (e == null) {
            result(player, maid, p.name(), false, "There's no routine called \"" + p.name() + "\" any more.", List.of());
            return;
        }
        ChatSessions.out.send(player, history(maid.getUUID(), e, p.n()));
    }

    /** The History screen's payload for one routine (also for the self-test). */
    public static RoutinePayloads.History history(UUID maid, RoutineStore.Entry e, int n) {
        List<RoutinePayloads.Row> rows = new ArrayList<>();
        List<RoutineStore.Version> vs = e.versions();
        String now = e.now().json();
        for (int i = vs.size() - 1; i >= 0; i--) {
            RoutineStore.Version v = vs.get(i);
            String before = i == 0 ? null : vs.get(i - 1).json();
            String summary = Diff.summary(before, v.json());
            if (i > 0 && summary.equals("no change")) summary = "the same as version " + vs.get(i - 1).n(); // 0.17.5: say against what
            if (i > 0 && vs.get(i - 1).n() != v.n() - 1) summary += " (since version " + vs.get(i - 1).n() + ")";
            rows.add(new RoutinePayloads.Row(v.n(), v.author(), v.day(), v.from(), summary, v.json().equals(now)));
        }
        RoutineStore.Version asked = n > 0 ? e.version(n) : null;
        return new RoutinePayloads.History(maid, e.name(), rows, asked == null ? 0 : n, asked == null ? "" : asked.json(), asked == null ? "" : now);
    }

    public static void onSave(ServerPlayer player, RoutinePayloads.Save p) {
        EntityMaid maid = maid(player, p.maid());
        if (maid == null || maid.getOwnerUUID() == null) return;
        RoutineStore s = store(maid);
        UUID owner = maid.getOwnerUUID();
        String name = p.name().trim();
        if (name.isEmpty()) {
            result(player, maid, p.from(), false, "Give it a name first.", List.of());
            return;
        }
        boolean renaming = !p.from().isBlank() && !RoutineStore.key(p.from()).equals(RoutineStore.key(name)) && s.find(owner, p.from()) != null;
        if (renaming && s.find(owner, name) != null) {
            result(player, maid, p.from(), false, "Another routine is called \"" + name + "\" already.", List.of());
            return;
        }
        if (renaming && !s.rename(owner, p.from(), name)) {
            result(player, maid, p.from(), false, "It couldn't be renamed.", List.of());
            return;
        }
        RoutineTools.Saved r = RoutineTools.save(maid, name, p.json(), RoutineStore.YOU);
        result(player, maid, r.saved() || renaming ? name : p.from(), r.saved(), r.text().replace("your grid", "her grid")
                .replace("your " , "her "), lines(r.problems()));
        sendState(player, maid);
    }

    public static void onDo(ServerPlayer player, RoutinePayloads.Do p) {
        EntityMaid maid = maid(player, p.maid());
        if (maid == null || maid.getOwnerUUID() == null) return;
        RoutineStore s = store(maid);
        UUID owner = maid.getOwnerUUID();
        String her = maid.getName().getString();
        boolean noEntry = p.act() == Act.IMPORT || p.act() == Act.STOP || p.act() == Act.IMPORT_SHARED;
        RoutineStore.Entry e = noEntry ? null : s.find(owner, p.name());
        if (e == null && !noEntry) {
            result(player, maid, p.name(), false, "There's no routine called \"" + p.name() + "\".", List.of());
            return;
        }
        switch (p.act()) {
            case RUN_ONCE -> {
                String why = RoutineTools.whyNotRun(maid, e);
                if (why != null) {
                    result(player, maid, e.name(), false, her + " can't run it: " + mine(why) + ".", List.of());
                    break;
                }
                Errands.Taken t = Runner.runOnce(maid, e.name(), e.now().json());
                String text = switch (t.how()) {
                    case STARTED, JOINED -> her + " is running \"" + e.name() + "\" once.";
                    case QUEUED -> her + " runs \"" + e.name() + "\" once after what she's doing (" + t.position() + " in line).";
                    case REFUSED -> her + " can't run it now: " + mine(t.detail()) + ".";
                };
                if (t.how() != Errands.How.REFUSED) text += followNote(maid); // 0.26.8
                result(player, maid, e.name(), t.how() != Errands.How.REFUSED, text, List.of());
            }
            case MAKE_TASK -> {
                String why = RoutineTools.whyNotRun(maid, e);
                if (why != null && !why.startsWith("you're sitting")) {
                    result(player, maid, e.name(), false, "It can't be her routine: " + mine(why) + ".", List.of());
                    break;
                }
                Runner.setTaskRoutine(maid, e.name());
                if (!Runner.onTask(maid)) maid.setTask(RoutineTools.taskInstance());
                String waits = "";
                if (Runner.waitsWhileFollowing(maid)) { // 0.26.8: said here, so no report says it again
                    Runner.toldWaiting(maid);
                    waits = " She's following you, so it waits: set her to Stay home and she starts.";
                }
                result(player, maid, e.name(), true, "\"" + e.name() + "\" is " + her + "'s routine now: she runs it over and over in her work shift." + waits, List.of());
            }
            case STOP -> { // 0.17.3: the same stop as her cancel_errand "routine" (Idle also in a Work as step)
                local.maidbrain.outcomes.Outcomes.endBy(maid, "master", "stop"); // 0.24.0
                boolean was = Runner.stopForGood(maid) != null;
                result(player, maid, p.name(), was, was ? her + " stopped her routine." : her + " isn't running a routine.", List.of());
            }
            case DELETE -> {
                String callers = RoutineTools.callersWarning(maid, e.name(), null); // 0.26.3: warn and allow
                s.delete(owner, e.name());
                result(player, maid, "", true, "Deleted \"" + e.name() + "\"." + (callers == null ? "" : " " + callers + "."), List.of());
            }
            case COPY -> {
                String name = s.freeName(owner, e.name() + " copy");
                try {
                    s.put(owner, name, e.now().json(), RoutineStore.YOU, today(maid));
                    result(player, maid, name, true, "Copied as \"" + name + "\".", List.of());
                } catch (IllegalStateException x) {
                    result(player, maid, e.name(), false, "Not copied: " + x.getMessage() + ".", List.of());
                }
            }
            case APPLY -> { // 0.17.3: an earlier version, saved again as the newest
                int n;
                try {
                    n = Integer.parseInt(p.arg().trim());
                } catch (NumberFormatException x) {
                    n = 0;
                }
                RoutineStore.Applied a = s.apply(owner, e.name(), n, RoutineStore.YOU, today(maid));
                String text = switch (a) {
                    case DONE -> "Version " + n + " is in use again, saved as version " + s.find(owner, e.name()).now().n() + " (the one it replaced is kept).";
                    case SAME -> "Version " + n + " is the one in use already.";
                    case NO_VERSION -> "Version " + n + " isn't kept any more.";
                    case NO_ROUTINE -> "There's no routine called \"" + e.name() + "\" any more.";
                };
                result(player, maid, e.name(), a == RoutineStore.Applied.DONE, text, List.of());
            }
            case IMPORT -> {
                ProgramJson.Read r = ProgramJson.read(p.arg());
                if (r.program() == null) {
                    result(player, maid, "", false, "That isn't a routine: " + (r.problems().isEmpty() ? "it can't be read" : r.problems().getFirst().line()) + ".",
                            lines(r.problems()));
                    break;
                }
                String base = r.program().name == null || r.program().name.isBlank() ? "Imported" : r.program().name;
                String name = s.freeName(owner, base);
                RoutineTools.Saved saved = RoutineTools.save(maid, name, p.arg(), RoutineStore.YOU);
                result(player, maid, saved.saved() ? name : "", saved.saved(), saved.saved() ? "Imported as \"" + name + "\"." : saved.text(), lines(saved.problems()));
            }
            case SHARE -> { // 0.26.4: the routine and every routine it calls, to the shared folder
                SharedRoutines.Done d = SharedRoutines.share(maid, e.name());
                result(player, maid, e.name(), d.ok(), d.text(), List.of());
            }
            case IMPORT_SHARED -> { // 0.26.4
                SharedRoutines.Done d = SharedRoutines.importShared(maid, p.arg());
                result(player, maid, d.ok() ? d.name() : "", d.ok(), d.text(), lines(d.problems()));
                SharedRoutines.Shared sh = d.ok() ? null : SharedRoutines.find(p.arg());
                if (sh != null && maid.getOwnerUUID() != null) { // 0.26.6: refused: opened in the editor unsaved, to be put right there
                    ChatSessions.out.send(player, new RoutinePayloads.Text(maid.getUUID(), sh.name(), RoutineTools.namesNow(maid, sh.json()), true));
                }
            }
        }
        sendState(player, maid);
    }

    /** Her AI's wording ("you're sitting") for her master. */
    static String mine(String why) {
        return why.replace("you're sitting; your master has to let you stand up first", "she's sitting").replace("your ", "her ")
                .replace("you're", "she's");
    }

    static long today(EntityMaid maid) {
        return Journal.today(((ServerLevel) maid.level()).getServer());
    }

    static List<RoutinePayloads.ProblemLine> lines(List<Problem> ps) {
        List<RoutinePayloads.ProblemLine> out = new ArrayList<>();
        for (Problem q : ps) out.add(new RoutinePayloads.ProblemLine(q.error(), q.path(), q.message()));
        return out;
    }

    static void result(ServerPlayer player, EntityMaid maid, String name, boolean ok, String text, List<RoutinePayloads.ProblemLine> problems) {
        ChatSessions.out.send(player, new RoutinePayloads.Result(maid.getUUID(), name == null ? "" : name, ok, text, problems));
    }

    /** The live view: the piece she's on, sent when it changes, while the editor is open. */
    public static void onServerTick(ServerTickEvent.Post event) {
        if (WATCHING.isEmpty() || event.getServer().getTickCount() % LIVE_EVERY != 0) return;
        for (Map.Entry<UUID, Watch> w : WATCHING.entrySet()) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(w.getKey());
            if (player == null) {
                WATCHING.remove(w.getKey());
                continue;
            }
            EntityMaid maid = maid(player, w.getValue().maid());
            String name = "", at = "";
            if (maid != null) {
                Errand e = Errands.get(maid);
                Runner.Run r = Runner.isRoutine(e) ? Runner.run(maid, e) : null;
                if (r != null) {
                    name = r.name;
                    String a = Runner.livePath(maid, r.name);
                    at = a == null ? "" : a;
                }
            }
            String[] last = w.getValue().last();
            if (Objects.equals(last[0], name) && Objects.equals(last[1], at)) continue;
            last[0] = name;
            last[1] = at;
            ChatSessions.out.send(player, new RoutinePayloads.Live(w.getValue().maid(), name, at));
        }
    }

    /** Whether routines are on (the editor's button is shown only then). */
    public static boolean enabled() {
        return MaidBrainConfig.ROUTINES.get();
    }

    /**
     * 0.26.8: for Run once while she follows her master and Touhou Little Maid Personality's follow movement is on: it jumps
     * a following maid over gaps toward her master, also on her way somewhere ("" otherwise).
     */
    static String followNote(EntityMaid maid) {
        if (local.maidbrain.routines.WorkAs.realHomeMode(maid) || !Boolean.TRUE.equals(local.maidbrain.server.Alerts.followJumps.get())) return "";
        return " She's following you: on her way she may be set back toward you (Touhou Little Maid Personality's follow movement jumps"
                + " a following maid over gaps toward you). For work around the home, set her to Stay home first.";
    }

}
