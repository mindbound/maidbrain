package local.maidbrain;

import com.mojang.logging.LogUtils;
import local.maidbrain.net.MaidBrainNetwork;
import local.maidbrain.server.ChatSessions;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Maid Brain: extended capabilities for Touhou Little Maid's AI. Version 0.1 is the chat screen (a GUI replacement
 * for Tell Maids' /tellmaid). The client half is {@link local.maidbrain.client.MaidBrainClient}.
 */
@Mod(MaidBrain.MODID)
public final class MaidBrain {
    public static final String MODID = "maidbrain";
    public static final Logger LOG = LogUtils.getLogger();

    public MaidBrain(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, MaidBrainConfig.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, MaidBrainConfig.CLIENT_SPEC);
        modBus.addListener(MaidBrainNetwork::register);
        if (local.maidbrain.create.CrankSupport.active()) local.maidbrain.create.CrankPoi.register(modBus);
        local.maidbrain.world.Errands.register(modBus);
        local.maidbrain.research.SoundCensus.register();
        local.maidbrain.senses.Noticeable.register(modBus); // 0.17.9: the noticeable-blocks data map (step 8, layer 2)
        local.maidbrain.research.BlockCensus.register(); // 0.17.9: /maidbrain census blocks
        local.maidbrain.senses.BlockSight.register(); // 0.18.0: her eyes for blocks (passive glances, changes seen)
        local.maidbrain.world.FarmNudge.register(); // 0.26.7: TLM's farm search brought forward when she knows of a ripe crop
        local.maidbrain.senses.Tracks.register(); // 0.20.0: her creature memory (blows she feels)
        local.maidbrain.senses.Events.register(); // 0.21.0: her recent events
        local.maidbrain.senses.Hearing.register(); // 0.22.0: her hearing
        local.maidbrain.senses.Recorder.register(); // 0.23.0: /maidbrain record: what she perceives, to a file
        local.maidbrain.outcomes.Outcomes.register(); // 0.24.0: the outcome log (her bag touched during Work as)
        local.maidbrain.senses.Audible.register(modBus); // 0.22.0: what sounds are to her (a data map)
        local.maidbrain.world.PlaceSweep.register(); // 0.21.5: temporary places go
        local.maidbrain.world.PlaceSync.register(); // 0.21.6: her places on the master's map
        local.maidbrain.senses.SightShow.register(); // 0.18.0: /maidbrain sight show|hide|tune|memory
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TagsUpdatedEvent e) -> local.maidbrain.senses.BlockKinds.clear());
        local.maidbrain.path.PathShow.register(); // 0.16.0: /maidbrain path show|hide|stats
        NeoForge.EVENT_BUS.addListener(ChatSessions::onServerTick);
        local.maidbrain.server.Welcome.register(); // 0.26.9: her greeting when her master joins (Self-Talk takeover, phase 2)
        NeoForge.EVENT_BUS.addListener(ChatSessions::onLogout);
        NeoForge.EVENT_BUS.addListener(local.maidbrain.routines.RoutineView::onServerTick); // 0.17.0: the editor's live view
        NeoForge.EVENT_BUS.addListener(local.maidbrain.routines.RoutineView::onLogout);
        NeoForge.EVENT_BUS.addListener(ChatSessions::onServerStopped);
        NeoForge.EVENT_BUS.addListener(local.maidbrain.report.ReportTriggers::onDamagePre);
        NeoForge.EVENT_BUS.addListener(local.maidbrain.report.ReportTriggers::onDamage);
        NeoForge.EVENT_BUS.addListener(local.maidbrain.report.ReportTriggers::onToMaid);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, local.maidbrain.report.ReportTriggers::onDeath);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, local.maidbrain.report.ReportTriggers::onTombstone);
        NeoForge.EVENT_BUS.addListener(local.maidbrain.report.ReportTriggers::onFavorability);
        NeoForge.EVENT_BUS.addListener(local.maidbrain.world.Seats::onMount); // 0.17.5: how she got onto a Create seat
        // 0.17.7: item names indexed while the world loads, not at the first routine check
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> local.maidbrain.world.ItemIndex.get());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> { // 0.12.1
            if (!e.getLevel().isClientSide() && e.getEntity() instanceof com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid maid) {
                local.maidbrain.report.ToolMarkup.scrub(maid);
            }
        });
        NeoForge.EVENT_BUS.addListener(local.maidbrain.report.ReportTriggers::onServerTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> {
            local.maidbrain.journal.Journal.stop();
            local.maidbrain.outcomes.OutcomeFiles.stop(); // 0.24.0
            local.maidbrain.mind.MindTrace.clear();
            local.maidbrain.journal.Diary.reset();
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
