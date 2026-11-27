package local.maidbrain.client;

import com.github.tartaricacid.touhoulittlemaid.api.event.client.MaidContainerGuiEvent;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.YsmCompat;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * The buttons that open the chat screen: one in the inventory and on the creative screen's survival inventory tab
 * (16 × 16, vanilla button frame with a speech bubble), one on TLM's maid screen (9 × 9, in TLM's row of small buttons,
 * through TLM's own {@link MaidContainerGuiEvent.Init}). Each can be switched off and moved in
 * config/maidbrain-client.toml.
 */
@OnlyIn(Dist.CLIENT)
public final class ChatButtons {
    static final ResourceLocation ICONS = MaidBrain.id("textures/gui/icons.png");
    /** The name the maid screen button is registered under in TLM's button map. */
    public static final String MAID_SCREEN_BUTTON = "maidbrain:chat";
    /** TLM's own AI chat screen (persona, sites, history) for this maid; left of the chat button. */
    public static final String MAID_SCREEN_AI_BUTTON = "maidbrain:ai_chat";
    private static final int DEFAULT_MAID_X = 42;
    /** With Yes Steve Model installed, TLM puts its sound button at 42; ours moves one slot left. */
    private static final int YSM_MAID_X = 32;

    private ChatButtons() {}

    static Tooltip tooltip() {
        return Tooltip.create(Component.translatable("maidbrain.button.tooltip"));
    }

    static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!MaidBrainConfig.INVENTORY_BUTTON.get()) return;
        if (event.getScreen() instanceof CreativeModeInventoryScreen creative) {
            // only on the survival inventory tab
            event.addListener(new InventoryButton(creative, MaidBrainConfig.CREATIVE_BUTTON_X, MaidBrainConfig.CREATIVE_BUTTON_Y,
                    creative::isInventoryOpen));
        } else if (event.getScreen() instanceof InventoryScreen inv) {
            event.addListener(new InventoryButton(inv, MaidBrainConfig.INVENTORY_BUTTON_X, MaidBrainConfig.INVENTORY_BUTTON_Y, () -> true));
        }
    }

    /**
     * Before each frame: follow the panel (the recipe book moves it) and, on the creative screen, show the button only
     * on the survival inventory tab. (A widget can't do this while drawing: a hidden one isn't drawn.)
     */
    static void onScreenRender(ScreenEvent.Render.Pre event) {
        for (var child : event.getScreen().children()) {
            if (child instanceof InventoryButton b) b.update();
        }
    }

    static void onMaidScreenInit(MaidContainerGuiEvent.Init event) {
        EntityMaid maid = event.getGui().getMaid();
        if (maid == null) return;
        int dx = MaidBrainConfig.MAID_SCREEN_BUTTON_X.get();
        if (dx == DEFAULT_MAID_X && YsmCompat.isInstalled()) dx = YSM_MAID_X;
        int x = event.getLeftPos() + dx;
        int y = event.getTopPos() + MaidBrainConfig.MAID_SCREEN_BUTTON_Y.get();
        if (MaidBrainConfig.MAID_SCREEN_BUTTON.get()) {
            event.addButton(MAID_SCREEN_BUTTON, new SmallButton(x, y, 16, Component.translatable("maidbrain.button.tooltip"),
                    b -> MaidBrainScreen.open(maid.getUUID())));
            x -= 10;
        }
        if (MaidBrainConfig.MAID_SCREEN_AI_BUTTON.get()) {
            SmallButton ai = new SmallButton(x, y, 32, Component.translatable("maidbrain.button.ai_chat"), b -> TlmAiChat.open(maid.getId()));
            Component why = TlmAiChat.whyNot(maid.getId());
            if (why != null) {
                ai.active = false;
                ai.setTooltip(Tooltip.create(why));
            }
            event.addButton(MAID_SCREEN_AI_BUTTON, ai);
        }
    }

    /** Placed relative to its screen's panel; shown while {@code shown} says so. */
    static final class InventoryButton extends Button {
        private final AbstractContainerScreen<?> screen;
        private final ModConfigSpec.IntValue dx, dy;
        private final BooleanSupplier shown;

        InventoryButton(AbstractContainerScreen<?> screen, ModConfigSpec.IntValue dx, ModConfigSpec.IntValue dy, BooleanSupplier shown) {
            super(0, 0, 16, 16, Component.translatable("maidbrain.button.tooltip"), b -> MaidBrainScreen.open(null), DEFAULT_NARRATION);
            this.screen = screen;
            this.dx = dx;
            this.dy = dy;
            this.shown = shown;
            setTooltip(tooltip());
            update();
        }

        void update() {
            visible = shown.getAsBoolean();
            setPosition(screen.getGuiLeft() + dx.get(), screen.getGuiTop() + dy.get());
        }

        @Override
        public void renderString(GuiGraphics g, net.minecraft.client.gui.Font font, int colour) {
            // the icon instead of the label
            g.blit(ICONS, getX() + 2, getY() + 2, 0, 0, 12, 12, 32, 48);
        }
    }

    /** TLM-sized: 9 × 9, its own frame, lighter when hovered; its icon at row {@code v} of the atlas. */
    static final class SmallButton extends Button {
        private final int v;

        SmallButton(int x, int y, int v, Component tooltip, OnPress onPress) {
            super(x, y, 9, 9, tooltip, onPress, DEFAULT_NARRATION);
            this.v = v;
            setTooltip(Tooltip.create(tooltip));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            if (!active) g.setColor(0.6F, 0.6F, 0.6F, 1F);
            g.blit(ICONS, getX(), getY(), active && isHoveredOrFocused() ? 9 : 0, v, 9, 9, 32, 48);
            g.setColor(1F, 1F, 1F, 1F);
        }
    }
}
