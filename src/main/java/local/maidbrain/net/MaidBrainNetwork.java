package local.maidbrain.net;

import local.maidbrain.server.ChatSessions;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the payloads. The client handlers are lambdas calling into {@code local.maidbrain.client}, so that package
 * is only loaded when a payload actually reaches a client.
 */
public final class MaidBrainNetwork {
    private MaidBrainNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("14"); // 7: the Mind tab (0.13.0); 8: paths drawn as lines (0.16.1); 9: the routine editor (0.17.0); 10: its history (0.17.3); 11: the Mind tab's marks and Stop, an outcome on its events (0.25.1); 12: what each routine takes (0.26.3); 13: the shared routines (0.26.4); 14: a routine opened unsaved (0.26.6)

        r.playToServer(Payloads.Open.TYPE, Payloads.Open.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ChatSessions.onOpen((ServerPlayer) ctx.player())));
        r.playToServer(Payloads.Close.TYPE, Payloads.Close.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ChatSessions.onClose((ServerPlayer) ctx.player())));
        r.playToServer(Payloads.Watch.TYPE, Payloads.Watch.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ChatSessions.onWatch((ServerPlayer) ctx.player(), p.maids())));
        r.playToServer(Payloads.Send.TYPE, Payloads.Send.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ChatSessions.onSend((ServerPlayer) ctx.player(), p)));
        r.playToServer(Payloads.Command.TYPE, Payloads.Command.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.server.MaidCommands.onCommand((ServerPlayer) ctx.player(), p)));
        r.playToServer(Payloads.TaskOptionsRequest.TYPE, Payloads.TaskOptionsRequest.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.server.MaidCommands.onTaskOptions((ServerPlayer) ctx.player(), p.maid())));
        r.playToServer(Payloads.JournalRequest.TYPE, Payloads.JournalRequest.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.journal.JournalView.onRequest((ServerPlayer) ctx.player(), p)));
        r.playToServer(Payloads.MindRequest.TYPE, Payloads.MindRequest.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.mind.MindView.onRequest((ServerPlayer) ctx.player(), p)));
        r.playToServer(Payloads.MindFullRequest.TYPE, Payloads.MindFullRequest.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.mind.MindView.onFull((ServerPlayer) ctx.player(), p)));
        r.playToServer(Payloads.MindMark.TYPE, Payloads.MindMark.CODEC, // 0.25.1: her master's word on an outcome
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.mind.MindView.onMark((ServerPlayer) ctx.player(), p)));
        r.playToServer(Payloads.MindStop.TYPE, Payloads.MindStop.CODEC, // 0.25.1: her master's Stop
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.mind.MindView.onStop((ServerPlayer) ctx.player(), p)));

        // 0.17.0: the routine editor
        r.playToServer(RoutinePayloads.Open.TYPE, RoutinePayloads.Open.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.routines.RoutineView.onOpen((ServerPlayer) ctx.player(), p)));
        r.playToServer(RoutinePayloads.Close.TYPE, RoutinePayloads.Close.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.routines.RoutineView.onClose((ServerPlayer) ctx.player())));
        r.playToServer(RoutinePayloads.Get.TYPE, RoutinePayloads.Get.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.routines.RoutineView.onGet((ServerPlayer) ctx.player(), p)));
        r.playToServer(RoutinePayloads.Save.TYPE, RoutinePayloads.Save.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.routines.RoutineView.onSave((ServerPlayer) ctx.player(), p)));
        r.playToServer(RoutinePayloads.Do.TYPE, RoutinePayloads.Do.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.routines.RoutineView.onDo((ServerPlayer) ctx.player(), p)));
        r.playToServer(RoutinePayloads.HistoryAsk.TYPE, RoutinePayloads.HistoryAsk.CODEC, // 0.17.3
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.routines.RoutineView.onHistory((ServerPlayer) ctx.player(), p)));
        r.playToClient(RoutinePayloads.State.TYPE, RoutinePayloads.State.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.RoutineClient.onState(p)));
        r.playToClient(RoutinePayloads.Text.TYPE, RoutinePayloads.Text.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.RoutineClient.onText(p)));
        r.playToClient(RoutinePayloads.Result.TYPE, RoutinePayloads.Result.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.RoutineClient.onResult(p)));
        r.playToClient(RoutinePayloads.Live.TYPE, RoutinePayloads.Live.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.RoutineClient.onLive(p)));
        r.playToClient(RoutinePayloads.History.TYPE, RoutinePayloads.History.CODEC, // 0.17.3
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.RoutineClient.onHistory(p)));

        r.playToClient(Payloads.MaidList.TYPE, Payloads.MaidList.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onMaidList(p)));
        r.playToClient(Payloads.History.TYPE, Payloads.History.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onHistory(p)));
        r.playToClient(Payloads.SendResult.TYPE, Payloads.SendResult.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onSendResult(p)));
        r.playToClient(Payloads.CommandResult.TYPE, Payloads.CommandResult.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onCommandResult(p)));
        r.playToClient(Payloads.MapPlaces.TYPE, Payloads.MapPlaces.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onMapPlaces(p)));
        r.playToClient(Payloads.Report.TYPE, Payloads.Report.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onReport(p)));
        r.playToClient(Payloads.TaskOptions.TYPE, Payloads.TaskOptions.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onTaskOptions(p)));
        r.playToClient(Payloads.JournalPage.TYPE, Payloads.JournalPage.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onJournal(p)));
        r.playToClient(Payloads.MindState.TYPE, Payloads.MindState.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onMind(p)));
        r.playToClient(Payloads.MindFull.TYPE, Payloads.MindFull.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.ClientState.onMindFull(p)));
        r.playToClient(Payloads.PathView.TYPE, Payloads.PathView.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.PathLines.onView(p)));
        r.playToClient(Payloads.PathProgress.TYPE, Payloads.PathProgress.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.PathLines.onProgress(p)));
        r.playToClient(Payloads.SightView.TYPE, Payloads.SightView.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.SightLines.onView(p)));
        r.playToClient(Payloads.HeardView.TYPE, Payloads.HeardView.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> local.maidbrain.client.SightLines.onHeard(p)));
    }
}
