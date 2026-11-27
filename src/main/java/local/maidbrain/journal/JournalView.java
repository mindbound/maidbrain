package local.maidbrain.journal;

import local.maidbrain.link.MaidLinks;
import local.maidbrain.net.Payloads;
import local.maidbrain.server.ChatSessions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The Journal view in Maid Brain's screen: her owner reads her journal (read only), for maids in reach. */
public final class JournalView {
    private JournalView() {}

    public static void onRequest(ServerPlayer player, Payloads.JournalRequest r) {
        if (MaidLinks.find(player, r.maid()) == null) return;
        ChatSessions.out.send(player, page(player.server, r.maid(), r.from()));
    }

    public static Payloads.JournalPage page(MinecraftServer server, UUID maid, int from) {
        List<Journal.Entry> all = Journal.entries(server, maid);
        int total = all.size();
        int start = from < 0 ? Math.max(0, total - Payloads.JournalPage.MAX_ENTRIES) : Math.min(from, total);
        int end = Math.min(total, start + Payloads.JournalPage.MAX_ENTRIES);
        List<Payloads.JournalLine> lines = new ArrayList<>(end - start);
        for (Journal.Entry e : all.subList(start, end)) {
            String text = e.text();
            if (e.pos() != null && e.source().equals(Journal.SENSOR)) {
                text += " (" + e.pos().getX() + " " + e.pos().getY() + " " + e.pos().getZ()
                        + (e.dim() != null && !e.dim().equals("minecraft:overworld") ? ", " + e.dim().replace("minecraft:", "") : "") + ")";
            }
            lines.add(new Payloads.JournalLine(e.day(), e.clock(), e.kind(), e.source(), text));
        }
        return new Payloads.JournalPage(maid, start, total, lines);
    }
}
