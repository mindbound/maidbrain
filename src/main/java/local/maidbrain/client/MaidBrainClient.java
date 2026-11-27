package local.maidbrain.client;

import com.github.tartaricacid.touhoulittlemaid.api.event.client.MaidContainerGuiEvent;
import com.mojang.blaze3d.platform.InputConstants;
import local.maidbrain.MaidBrain;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

/** The client half: the keybind (unbound by default), the buttons, the config screen, and TLM's notices. */
@Mod(value = MaidBrain.MODID, dist = Dist.CLIENT)
public final class MaidBrainClient {
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.maidbrain.open", KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN, "key.categories.maidbrain");

    public MaidBrainClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(MaidBrainClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(MaidBrainClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(ChatButtons::onScreenInit);
        NeoForge.EVENT_BUS.addListener(ChatButtons::onScreenRender);
        NeoForge.EVENT_BUS.addListener(MaidContainerGuiEvent.Init.class, ChatButtons::onMaidScreenInit);
        NeoForge.EVENT_BUS.addListener(ClientState::onSystemChat);
        NeoForge.EVENT_BUS.addListener(ClientSoundCensus::onPlaySound);
        ClientSoundCensus.init();
        NeoForge.EVENT_BUS.addListener(ClientState::onLogout);
        NeoForge.EVENT_BUS.addListener(PathLines::onRender); // /maidbrain path show (0.16.1)
        NeoForge.EVENT_BUS.addListener(PathLines::onLogout);
        NeoForge.EVENT_BUS.addListener(SightLines::onRender); // /maidbrain sight show (0.18.0)
        NeoForge.EVENT_BUS.addListener(SightLines::onLogout);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_KEY);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN_KEY.consumeClick()) {
            if (mc.screen == null && mc.player != null) MaidBrainScreen.open(null);
        }
        if (mc.player != null && mc.player.tickCount % 20 == 0 && net.neoforged.fml.ModList.get().isLoaded("xaerominimap")) XaeroPlaces.tick(); // 0.21.6
    }
}
