package local.maidbrain.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** A maid's report in the corner of the screen, in vanilla's system-toast frame: her name, then the report or her words for it (four lines at most). */
@OnlyIn(Dist.CLIENT)
final class ReportToast implements Toast {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("toast/system");
    private static final long SHOW_MS = 6000;
    private static final int TEXT_X = 28, MAX_LINES = 4;

    private final Component title;
    final Component text; // what it shows (read by the client test)
    private final List<FormattedCharSequence> lines;
    private final int width;

    ReportToast(Component maidName, Component text) {
        Font font = Minecraft.getInstance().font;
        this.title = maidName;
        this.text = text;
        this.width = Math.max(160, Math.min(300, Math.max(font.width(maidName), font.width(text)) + TEXT_X + 8));
        List<FormattedCharSequence> split = font.split(text, width - TEXT_X - 8);
        this.lines = split.size() > MAX_LINES ? split.subList(0, MAX_LINES) : split;
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return 18 + Math.max(1, lines.size()) * 10 + 4;
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent toasts, long time) {
        Font font = toasts.getMinecraft().font;
        g.blitSprite(BACKGROUND, 0, 0, width(), height());
        g.blit(ChatButtons.ICONS, 8, (height() - 12) / 2, 0, 0, 12, 12, 32, 48);
        g.drawString(font, title, TEXT_X, 7, 0xFFFFFF00, false);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), TEXT_X, 18 + i * 10, 0xFFFFFFFF, false);
        return time >= SHOW_MS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
