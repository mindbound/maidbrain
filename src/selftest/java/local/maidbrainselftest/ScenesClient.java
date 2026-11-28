package local.maidbrainselftest;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The player side of the scripted scenes on the dev client ({@code ./gradlew runClientscenes}): the scenes themselves
 * run on the client's own server ({@link Scenes}, with {@code maidbrain.scenes.player}); this keeps the game from
 * pausing when its window loses focus and closes the client once the last round is written.
 */
final class ScenesClient {
    private ScenesClient() {}

    static void register() {
        Scenes.register();
        NeoForge.EVENT_BUS.addListener(ScenesClient::onTick);
    }

    private static boolean closing;

    private static void onTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        if (Scenes.finished && !closing) {
            closing = true;
            SelfTest.LOG.info("[SCENES] closing the client");
            mc.stop();
        }
    }
}
