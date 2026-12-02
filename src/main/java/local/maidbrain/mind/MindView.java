package local.maidbrain.mind;

import local.maidbrain.link.MaidLinks;
import local.maidbrain.net.Payloads;
import local.maidbrain.server.ChatSessions;
import net.minecraft.server.level.ServerPlayer;

/** The Mind tab in Maid Brain's screen (0.13.0): her owner watches her plan and her trace, for maids in reach. */
public final class MindView {
    private MindView() {}

    public static void onRequest(ServerPlayer player, Payloads.MindRequest r) {
        var reach = MaidLinks.find(player, r.maid());
        if (reach == null) return;
        ChatSessions.out.send(player, state(reach.maid(), r.since()));
    }

    public static Payloads.MindState state(com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid maid, long since) {
        return new Payloads.MindState(maid.getUUID(), MindPlan.rows(maid), MindPlan.asked(maid), MindPlan.facts(maid),
                MindTrace.since(maid.getUUID(), since), MindTrace.first(maid.getUUID()));
    }

    /** 0.25.1: her master marks an outcome in her trace good or bad. */
    public static void onMark(ServerPlayer player, Payloads.MindMark m) {
        var reach = MaidLinks.find(player, m.maid());
        if (reach == null) return;
        MindFeedback.mark(reach.maid(), m.seq(), m.verdict(), m.note());
        ChatSessions.out.send(player, state(reach.maid(), 0));
    }

    /** 0.25.1: her master's Stop. */
    public static void onStop(ServerPlayer player, Payloads.MindStop s) {
        var reach = MaidLinks.find(player, s.maid());
        if (reach == null) return;
        MindFeedback.stop(reach.maid(), s.then());
        ChatSessions.out.send(player, state(reach.maid(), 0));
    }

    public static void onFull(ServerPlayer player, Payloads.MindFullRequest r) {
        if (MaidLinks.find(player, r.maid()) == null) return;
        ChatSessions.out.send(player, new Payloads.MindFull(r.maid(), r.seq(), MindTrace.full(r.maid(), r.seq())));
    }
}
