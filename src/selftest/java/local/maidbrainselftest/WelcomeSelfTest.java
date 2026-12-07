package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.net.Payloads;
import local.maidbrain.report.ReportStore;
import local.maidbrain.report.ReportTriggers;
import local.maidbrain.report.ReportWording;
import local.maidbrain.server.Alerts;
import local.maidbrain.server.Presence;
import local.maidbrain.server.Welcome;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * 0.26.9: her welcome greeting (Self-Talk takeover, phase 2). Driven through {@link Welcome#tick(MinecraftServer, long)}
 * with its own ticks, the tester (a fake player) handed in through the seams, and the LLM request captured.
 */
final class WelcomeSelfTest {
    private WelcomeSelfTest() {}

    static void run(MinecraftServer server) {
        var players = Welcome.players;
        var canTalk = Welcome.canTalk;
        var clock = Welcome.clock;
        var owners = ReportTriggers.owners;
        var starter = ReportWording.start;
        var selfTalkWelcome = Alerts.selfTalkWelcome;
        boolean was = MaidBrainConfig.WELCOME.get();
        EntityMaid sleeper = null;
        try {
            ServerLevel ow = server.overworld();
            BlockPos sp = ow.getSharedSpawnPos();
            var p = SelfTest.p;
            UUID me = p.getUUID();
            Welcome.players = (s, id) -> id.equals(me) ? p : null;
            java.util.Set<EntityMaid> ours = new java.util.HashSet<>(); // only the test's own maids greet (the others' reports stay as they are)
            Welcome.canTalk = (m, pl) -> ours.contains(m);
            ReportTriggers.owners = (s, id) -> id.equals(me) ? p : null;
            List<ReportWording.Request> started = new ArrayList<>();
            ReportWording.start = r -> started.add(r);
            MaidBrainConfig.WELCOME.set(true);

            // --- words ------------------------------------------------------------------------------------------------
            check("welcome: how long by the clock, in words", Welcome.span(30_000).equals("a moment") && Welcome.span(20 * 60_000L).equals("about 20 minutes")
                    && Welcome.span(3 * 3_600_000L).equals("about 3 hours") && Welcome.span(70 * 60_000L).equals("about an hour") && Welcome.span(2 * 86_400_000L).equals("about 2 days")
                    && Welcome.span(21 * 86_400_000L).equals("about 3 weeks"),
                    Welcome.span(30_000) + " | " + Welcome.span(20 * 60_000L) + " | " + Welcome.span(3 * 3_600_000L) + " | " + Welcome.span(2 * 86_400_000L) + " | " + Welcome.span(21 * 86_400_000L));

            EntityMaid kana = SelfTest.maid(ow, sp.offset(4, 0, 9), "Kana", me);
            SelfTest.spawned.add(kana);
            ours.add(kana);
            kana.setHomeModeEnable(true);
            long g = ow.getGameTime();
            String sp1 = Welcome.text(kana, new Welcome.Login(0, 2 * 86_400_000L, g, g, java.util.Set.of()), g);
            check("welcome: single player: time away, the world stood still, where things stand",
                    sp1.equals("You're back after about 2 days away (real time; nothing moved in this world meanwhile). She's idle, at home."), sp1);
            String unknown = Welcome.text(kana, new Welcome.Login(0, -1, -1, g, java.util.Set.of()), g);
            check("welcome: an absence it doesn't know: no time", unknown.equals("You're back. She's idle, at home."), unknown);
            ReportStore.get(server).add(me, kana.getUUID(), "favorability", Component.literal("Fonder of you: level 2."), g + 100);
            String server1 = Welcome.text(kana, new Welcome.Login(0, 3_600_000L, g, g + 30_000, java.util.Set.of()), g + 30_000);
            check("welcome: on a server: how long the world ran on, and what she reported meanwhile",
                    server1.startsWith("You're back after about an hour away (real time; about a day passed in this world). She's idle, at home.")
                            && server1.contains("While you were away: 1 report: \"Fonder of you: level 2.\""), server1);

            // --- joining: who greets, when, once ---------------------------------------------------------------------------
            sleeper = SelfTest.maid(ow, sp.offset(-4, 0, 9), "Nemu", me);
            SelfTest.spawned.add(sleeper);
            ours.add(sleeper);
            sleeper.startSleeping(sleeper.blockPosition());
            EntityMaid mei = SelfTest.maid(ow, sp.offset(-6, 0, -9), "Mei", me); // a second greeter: one a second
            SelfTest.spawned.add(mei);
            ours.add(mei);
            EntityMaid stranger = SelfTest.maid(ow, sp.offset(4, 0, -9), "Stray", UUID.randomUUID());
            SelfTest.spawned.add(stranger);
            ours.add(stranger);

            Welcome.reset();
            Welcome.clock = () -> 1_000_000_000L;
            Welcome.onLogout(p);
            Presence.Seen left = Presence.get(server).seen(me);
            check("welcome: leaving notes the time, by the clock and the world's", left != null && left.realMs() == 1_000_000_000L && left.gameTime() == ow.getGameTime(), left);
            Welcome.clock = () -> 1_000_000_000L + 2 * 86_400_000L;
            Welcome.onLogin(p);
            Welcome.Login l = Welcome.login(me);
            check("welcome: joining after 2 days: the absence known", l != null && l.awayMs() == 2 * 86_400_000L, l);
            long t0 = l == null ? 0 : l.tick();
            Welcome.tick(server, t0 + 10);
            check("welcome: nobody greets in the first 2 seconds", started.isEmpty(), started.size());
            List<Long> at = new ArrayList<>();
            List<UUID> who = new ArrayList<>();
            for (long t = t0 + 40; t <= t0 + 30 * 20; t += 5) {
                int before = started.size();
                Welcome.tick(server, t);
                if (started.size() > before) {
                    at.add(t);
                    who.add(started.getLast().maid().getUUID());
                }
            }
            boolean spaced = true;
            for (int i = 1; i < at.size(); i++) spaced &= at.get(i) - at.get(i - 1) >= 20;
            final EntityMaid sleeping = sleeper;
            check("welcome: Kana and Mei greet once each, a second apart; the sleeping one and someone else's maid don't",
                    who.size() == 2 && who.contains(kana.getUUID()) && who.contains(mei.getUUID()) && !who.contains(sleeping.getUUID())
                            && !who.contains(stranger.getUUID()) && spaced, who.size() + " greeted, at " + at);
            ReportWording.Request kr = started.stream().filter(r -> r.maid() == kana).findFirst().orElse(null);
            String prompt = kr == null ? "" : ReportWording.prompt(kr.entry());
            check("welcome: a report of kind welcome, worded with a greeting's instruction, without tools",
                    kr != null && kr.entry().kind().equals(Welcome.KIND) && !kr.tools() && kr.entry().text().getString().startsWith("You're back after about 2 days away")
                            && prompt.contains("Greet him in one or two short sentences"), prompt);
            started.stream().filter(r -> r.maid() == mei).forEach(r -> ReportTriggers.onWordsFailed(server, r.entry().id())); // nothing left waiting
            Welcome.tick(server, t0 + 30 * 20 + 1);
            check("welcome: after the window, the login is gone", Welcome.login(me) == null, "");

            // her words: in her history, and a bubble over her head (he's near)
            int bubbles = kana.getChatBubbleManager().getChatBubbleDataCollection().size();
            int hist = kana.getAiChatManager().getHistory().getDeque().size();
            if (kr != null) ReportTriggers.onWords(server, me, kana.getUUID(), kr.entry().id(), "Welcome back, Master! It's been two days.", "Welcome back.");
            check("welcome: her words go into her history (the event and her words) and over her head as a bubble",
                    kana.getAiChatManager().getHistory().getDeque().size() == hist + 2
                            && kana.getChatBubbleManager().getChatBubbleDataCollection().size() > bubbles, bubbles + " " + hist);
            check("welcome: her journal: he came back", Journal.entries(server, kana.getUUID()).stream()
                    .anyMatch(e -> e.text().contains("came back after about 2 days away")), "");

            // a short absence: no greeting; switched off: none
            started.clear();
            Welcome.reset();
            Welcome.clock = () -> 2_000_000_000L;
            Welcome.onLogout(p);
            Welcome.clock = () -> 2_000_000_000L + 3 * 60_000L;
            Welcome.onLogin(p);
            Welcome.tick(server, Welcome.login(me).tick() + 40);
            check("welcome: after 3 minutes away, no greeting (welcome.minMinutes 10)", started.isEmpty() && Welcome.login(me) == null, started.size());
            Welcome.reset();
            Presence.get(server).forget(me);
            MaidBrainConfig.WELCOME.set(false);
            Welcome.onLogin(p);
            Welcome.tick(server, Welcome.login(me).tick() + 40);
            check("welcome: switched off, no greeting", started.isEmpty(), started.size());
            MaidBrainConfig.WELCOME.set(true);
            boolean wording = MaidBrainConfig.WORDING.get();
            MaidBrainConfig.WORDING.set(false);
            Welcome.reset();
            Presence.get(server).forget(me);
            Welcome.onLogin(p);
            Welcome.tick(server, Welcome.login(me).tick() + 40);
            MaidBrainConfig.WORDING.set(wording);
            check("welcome: with the report wording off, no greeting (no fixed-text stand-in)", started.isEmpty(), started.size());

            // the notice while Self-Talk greets too; its setting read from Self-Talk's own config (on by default, as on the dev server)
            check("welcome: Self-Talk's welcome.enabled read from its config", Boolean.TRUE.equals(SelfTest.selfTalkWelcomeReal.get()), SelfTest.selfTalkWelcomeReal.get());
            MaidBrainConfig.WELCOME.set(true);
            Alerts.selfTalkWelcome = () -> true;
            boolean twice = Alerts.collect().stream().anyMatch(a -> a.id().equals(Alerts.WELCOME_TWICE));
            Alerts.selfTalkWelcome = () -> false;
            boolean once = Alerts.collect().stream().noneMatch(a -> a.id().equals(Alerts.WELCOME_TWICE));
            check("welcome: a notice while Self-Talk's welcome is on too, none when it's off", twice && once, twice + " " + once);
        } catch (RuntimeException e) {
            check("welcome: no exception", false, e);
        } finally {
            if (sleeper != null) sleeper.stopSleeping();
            Welcome.players = players;
            Welcome.canTalk = canTalk;
            Welcome.clock = clock;
            Welcome.reset();
            ReportTriggers.owners = owners;
            ReportWording.start = starter;
            Alerts.selfTalkWelcome = selfTalkWelcome;
            MaidBrainConfig.WELCOME.set(was);
        }
    }
}
