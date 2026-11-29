package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ITool;
import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ToolRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.UserPromptContexts;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.ObjectParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Diary;
import local.maidbrain.journal.Journal;
import local.maidbrain.journal.JournalContext;
import local.maidbrain.journal.JournalTools;
import local.maidbrain.journal.JournalView;
import local.maidbrain.net.Payloads;
import local.maidbrain.report.ReportTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 0.8.0: her journal (storage, sensors, tools, context, diary, the Journal view). */
final class JournalSelfTest {
    private JournalSelfTest() {}

    static void run(MinecraftServer server, SelfTest.Recorder rec) throws Exception {
        ServerLevel ow = server.overworld();
        BlockPos sp = ow.getSharedSpawnPos();
        long dayTime = ow.getDayTime();
        var owners = ReportTriggers.owners;
        var diaryStart = Diary.start;
        ReportTriggers.owners = (s, id) -> id.equals(SelfTest.p.getUUID()) ? SelfTest.p : null;
        List<Diary.Request> asked = new ArrayList<>();
        try {
            EntityMaid kaguya = SelfTest.maid(ow, sp.offset(-4, 0, 6), "Kaguya", SelfTest.p.getUUID());
            SelfTest.spawned.add(kaguya);
            UUID id = kaguya.getUUID();
            ow.setDayTime(3 * 24000 + 2000); // day 4, 08:00

            // --- storage and journal_write ------------------------------------------------------------------------
            check("journal: empty at first", Journal.entries(server, id).isEmpty(), Journal.size(server, id));
            String r1 = JournalTools.write(kaguya, "Master told me the spare iron is in the north chest of the storeroom.", "told", 4);
            Journal.Entry e1 = Journal.entries(server, id).getLast();
            check("journal_write: an entry, dated (day 4, 08:00), placed where she is, from her own AI", r1.startsWith("Written")
                    && e1.n() == 1 && e1.day() == 4 && e1.clock().equals("08:00") && e1.kind().equals("told") && e1.source().equals(Journal.SELF)
                    && e1.importance() == 4 && kaguya.blockPosition().equals(e1.pos()) && "minecraft:overworld".equals(e1.dim()), r1 + " " + e1);
            String dup = JournalTools.write(kaguya, "master told me: the spare iron is in the north chest of the storeroom", "told", 4);
            check("journal_write: the same words again aren't written twice", dup.startsWith("Already") && Journal.size(server, id) == 1, dup);
            check("journal_write: nothing for empty text", JournalTools.write(kaguya, "  \n ", "saw", 3).startsWith("Nothing written")
                    && Journal.size(server, id) == 1, Journal.size(server, id));
            JournalTools.write(kaguya, "Reimu's garden needs\u0007 watering\n\n\n\nevery morning.", "gossip", 9);
            Journal.Entry e2 = Journal.entries(server, id).getLast();
            check("journal_write: an unknown kind becomes 'thought', importance capped at 5, control characters and blank lines tidied",
                    e2.kind().equals("thought") && e2.importance() == 5 && e2.text().equals("Reimu's garden needs watering\n\nevery morning."), e2);

            Journal.flush();
            Path file = Journal.file(server, id);
            List<String> lines = Files.readAllLines(file);
            check("journal: one JSON line per entry, in data/maidbrain/journal/<her uuid>.jsonl", lines.size() == 2
                    && file.toString().replace('\\', '/').endsWith("data/maidbrain/journal/" + id + ".jsonl")
                    && JsonParser.parseString(lines.getFirst()).getAsJsonObject().get("kind").getAsString().equals("told"), lines);
            List<Journal.Entry> before = Journal.entries(server, id);
            Journal.reload();
            check("journal: read back from the file unchanged", Journal.entries(server, id).equals(before), Journal.entries(server, id));

            // --- sensors -------------------------------------------------------------------------------------------
            ReportTriggers.resetCooldowns();
            SelfTest.hurt(kaguya, 12);
            List<Journal.Entry> sensed = Journal.entries(server, id).stream().filter(e -> e.source().equals(Journal.SENSOR)).toList();
            check("sensors: her reports go in (nothing to eat, below half), as 'happened', placed",
                    sensed.size() == 2 && sensed.stream().allMatch(e -> e.kind().equals("happened") && e.pos() != null)
                            && sensed.stream().anyMatch(e -> e.importance() == 3 && e.text().contains("health")), sensed);
            kaguya.heal(40);
            MaidBrainConfig.JOURNAL_SENSORS.set(false);
            ReportTriggers.resetCooldowns();
            int n = Journal.size(server, id);
            SelfTest.hurt(kaguya, 12);
            check("sensors: none when switched off (the reports still come)", Journal.size(server, id) == n, Journal.size(server, id));
            MaidBrainConfig.JOURNAL_SENSORS.set(true);
            kaguya.heal(40);

            // --- journal_search and journal_read ----------------------------------------------------------------------
            String s1 = JournalTools.search(kaguya, "Where's the iron?", 0);
            check("journal_search: finds the iron by a word, with day, time and place", s1.contains("north chest") && s1.contains("day 4 08:00")
                    && s1.contains("(at " + kaguya.blockPosition().getX()), s1);
            check("journal_search: plural and stem ('chests', 'storerooms')", JournalTools.search(kaguya, "chests storerooms", 0).contains("north chest"), "");
            String s3 = JournalTools.search(kaguya, "dragon", 0);
            check("journal_search: says when nothing matches", s3.startsWith("Nothing in your journal matches \"dragon\""), s3);
            // 0.24.3: asked about "pillager rocks north-east", twelve entries came back, most only "north-east", and her AI
            // took "six paces north-west" from a golem's (the user's test): now the words weigh by how rare they are
            JournalTools.write(kaguya, "Saw a Gilded Golem about fifteen paces north-east, and a Decimator six paces north-west.", "saw", 3);
            JournalTools.write(kaguya, "Heard a gunshot from somewhere to the north-east.", "happened", 2);
            JournalTools.write(kaguya, "Fire caught at the home area, first west then north-east.", "happened", 2);
            JournalTools.write(kaguya, "Killed three Pillagers and another Pillager near the north-east rocks.", "happened", 3);
            String s5 = JournalTools.search(kaguya, "pillager rocks north-east", 0);
            check("journal_search (0.24.3): the entry about the pillager rocks, not those that only share \"north-east\"",
                    s5.contains("north-east rocks") && !s5.contains("Golem") && !s5.contains("gunshot") && !s5.contains("Fire"), s5);
            // ... and a place named: what the household knows of it, and what she wrote near it, words in common or not
            BlockPos rocks = kaguya.blockPosition().offset(30, 0, 0);
            local.maidbrain.world.Places.get(server).mark(SelfTest.p.getUUID(),
                    new local.maidbrain.world.Places.Place("pillager rocks", "minecraft:overworld", rocks, "", "test", 4));
            net.minecraft.world.phys.Vec3 was = kaguya.position();
            kaguya.teleportTo(rocks.getX() + 0.5, rocks.getY(), rocks.getZ() + 2.5);
            JournalTools.write(kaguya, "Killed a Creeper by the stones.", "happened", 2);
            kaguya.teleportTo(was.x, was.y, was.z);
            String s6 = JournalTools.search(kaguya, "what about pillager rocks", 0);
            check("journal_search (0.24.3): a place named: the place, what she wrote near it (a Creeper killed there), the entries naming it",
                    s6.contains("The place: pillager rocks: 30 blocks east") && s6.contains("Written near it") && s6.contains("Creeper by the stones")
                            && s6.contains("Other entries matching your words") && s6.contains("north-east rocks"), s6);
            local.maidbrain.world.Places.get(server).remove(SelfTest.p.getUUID(), "pillager rocks");
            ow.setDayTime(9 * 24000 + 1000); // day 10
            String s4 = JournalTools.search(kaguya, "iron", 3);
            check("journal_search: only the last days when asked", s4.startsWith("Nothing in your journal from the last 3 days (today is day 10)"), s4);
            String rd = JournalTools.read(kaguya, 4);
            check("journal_read: one day's entries", rd.startsWith("Day 4:") && rd.contains("north chest") && rd.contains("garden"), rd);
            String rd2 = JournalTools.read(kaguya, 7);
            check("journal_read: an empty day names the days that have entries", rd2.startsWith("Nothing written on day 7 (today is day 10)")
                    && rd2.contains(": 4."), rd2);

            // --- the tools in TLM ------------------------------------------------------------------------------------
            check("tools: TLM has journal_write, journal_search and journal_read", ToolRegister.getTool("journal_write") != null
                    && ToolRegister.getTool("journal_search") != null && ToolRegister.getTool("journal_read") != null, ToolRegister.getAllTools().keySet());
            boolean schemas = true;
            for (String t : List.of("journal_write", "journal_search", "journal_read")) {
                ITool<?> tool = ToolRegister.getTool(t);
                schemas &= tool != null && tool.parameters(ObjectParameter.create(), kaguya) != null && !tool.summary(kaguya).isBlank();
            }
            check("tools: parameters and descriptions build", schemas, "");
            var parsed = ToolRegister.getTool("journal_write").codec().parse(JsonOps.INSTANCE, JsonParser.parseString("{\"text\":\"x\"}")).result();
            check("tools: journal_write needs only the text (kind 'thought', importance 3 by default)",
                    parsed.isPresent() && parsed.get().equals(new JournalTools.WriteArgs("x", "thought", 3)), parsed);

            // --- context -------------------------------------------------------------------------------------------
            String ctx = JournalContext.forMessage(kaguya, "hello");
            check("context: her whole journal while it fits, oldest first, with today", ctx.startsWith("all " + Journal.size(server, id) + " entries")
                    && ctx.contains("today is day 10") && ctx.indexOf("north chest") < ctx.indexOf("garden"), ctx);
            String full = UserPromptContexts.addContext(kaguya, "Where did we put the iron?");
            check("context: in TLM's <context> block before the message", full.startsWith("<context>") && full.contains("From her journal")
                    && full.contains("north chest") && full.endsWith("Where did we put the iron?"), full);
            Journal.add(server, id, "saw", Journal.SELF, "The cat sleeps on the windowsill in the kitchen.", 1, null, null);
            for (int i = 1; i <= 30; i++) Journal.add(server, id, "happened", Journal.SELF, "Swept the long hall, part " + i + ".", 2, null, null);
            List<Journal.Entry> all = Journal.entries(server, id);
            String small = JournalContext.block(all, 10, "is the cat in the kitchen?", 700, 3, 2, 2);
            check("context: when it doesn't fit, the entries matching the message, the newest and the most important",
                    small.contains(" of " + all.size() + " entries") && small.contains("windowsill") && small.contains("part 30.")
                            && small.contains("north chest") && !small.contains("part 1.") && small.length() < 700 + 300, small);
            String noMatch = JournalContext.block(all, 10, "hello", 700, 3, 2, 2);
            check("context: without a matching message, no cat", !noMatch.contains("windowsill") && noMatch.contains("part 30."), noMatch);
            int chars = MaidBrainConfig.JOURNAL_CONTEXT_CHARS.get();
            MaidBrainConfig.JOURNAL_CONTEXT_CHARS.set(700);
            String viaTlm = UserPromptContexts.addContext(kaguya, "Is the cat in the kitchen?");
            String viaTlm2 = UserPromptContexts.addContext(kaguya, "hello");
            MaidBrainConfig.JOURNAL_CONTEXT_CHARS.set(chars);
            check("context: TLM hands her the message it's building the context for (the mixin), so matches come in",
                    viaTlm.contains("windowsill") && !viaTlm2.contains("windowsill") && JournalContext.MESSAGE.get() == null, viaTlm);
            check("context: empty journal", JournalContext.block(List.of(), 10, null, 700, 3, 2, 2).startsWith("empty so far (today is day 10"), "");

            // --- her master's pronouns (Minecraft Comes Alive) ---------------------------------------------------------
            boolean mca = net.neoforged.fml.ModList.get().isLoaded("mca");
            var seam = local.maidbrain.context.MasterInfo.mcaGender;
            try {
                local.maidbrain.context.MasterInfo.mcaGender = (s, u) -> "FEMALE";
                String f = local.maidbrain.context.MasterInfo.describe(server, SelfTest.p.getUUID());
                local.maidbrain.context.MasterInfo.mcaGender = (s, u) -> "NEUTRAL";
                String nt = local.maidbrain.context.MasterInfo.describe(server, SelfTest.p.getUUID());
                local.maidbrain.context.MasterInfo.mcaGender = (s, u) -> "UNASSIGNED";
                String un = local.maidbrain.context.MasterInfo.describe(server, SelfTest.p.getUUID());
                check("master: pronouns from MCA's choice (she/her, they/them; only the name when not chosen" + (mca ? ")" : "; without MCA, only the name)"),
                        mca ? f.equals("MaidBrainTester (she/her)") && nt.equals("MaidBrainTester (they/them)") && un.equals("MaidBrainTester")
                                : f.equals("MaidBrainTester") && un.equals("MaidBrainTester"), f + " | " + nt + " | " + un);
            } finally {
                local.maidbrain.context.MasterInfo.mcaGender = seam;
            }
            check("master: nothing for someone unknown (no name, no MCA data)", local.maidbrain.context.MasterInfo.describe(server, UUID.randomUUID()) == null, "");
            kaguya.getAiChatManager().ownerName = "maidbraintester";
            String same = local.maidbrain.context.MasterInfo.describe(kaguya, false);
            kaguya.getAiChatManager().ownerName = "Bob";
            String nick = local.maidbrain.context.MasterInfo.describe(kaguya, false);
            check("master: her TLM Owner Name is what she calls them, when it isn't the name", "MaidBrainTester".equals(same)
                    && "MaidBrainTester; she calls them \"Bob\"".equals(nick), same + " | " + nick);
            if (mca) {
                Class<?> psd = Class.forName("net.conczin.mca.server.world.data.PlayerSaveData");
                Object data = psd.getMethod("get", ServerLevel.class, UUID.class).invoke(null, ow, SelfTest.p.getUUID());
                net.minecraft.nbt.CompoundTag tag = (net.minecraft.nbt.CompoundTag) psd.getMethod("getEntityData").invoke(data);
                tag.putInt("gender", 1); // MCA's Gender.MALE
                psd.getMethod("setEntityData", net.minecraft.nbt.CompoundTag.class).invoke(data, tag);
                String real = local.maidbrain.context.MasterInfo.describe(server, SelfTest.p.getUUID());
                check("master: pronouns read from MCA's real player data (male: he/him), the account name while MCA has none",
                        "MaidBrainTester (he/him)".equals(real), real);
                tag = (net.minecraft.nbt.CompoundTag) psd.getMethod("getEntityData").invoke(data);
                tag.putString("CustomName", "\"Steve\""); // the name set in MCA's editor, as MCA stores it (JSON text)
                psd.getMethod("setEntityData", net.minecraft.nbt.CompoundTag.class).invoke(data, tag);
                List<String> line = com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister.getContext(
                        local.maidbrain.context.MaidContext.CATEGORY, kaguya);
                check("master: MCA's name comes first; her TLM Owner Name as what she calls him; in Maid Brain's context line",
                        "Steve (he/him)".equals(local.maidbrain.context.MasterInfo.describe(server, SelfTest.p.getUUID()))
                                && line.contains("- Her master: Steve (he/him); she calls him \"Bob\""), line);
            }

            // --- the diary ---------------------------------------------------------------------------------------------
            Diary.Parsed p1 = Diary.parse("```json\n{\"entries\":[{\"kind\":\"told\",\"text\":\"A\",\"importance\":5},{\"kind\":\"gossip\",\"text\":\"B\"},"
                    + "{\"text\":\"\"}],\"diary\":\"Long day.\"}\n```", 6);
            check("diary: parses the JSON (fences, an unknown kind, an empty entry)", p1.json() && p1.entries().equals(List.of(
                    new Diary.Item("told", "A", 5), new Diary.Item("thought", "B", 2))) && p1.diary().equals("Long day."), p1);
            Diary.Parsed p2 = Diary.parse("Dear diary, today the rain never stopped.", 6);
            check("diary: plain words are kept as the diary paragraph", !p2.json() && p2.entries().isEmpty()
                    && p2.diary().equals("Dear diary, today the rain never stopped."), p2);
            StringBuilder many = new StringBuilder("{\"entries\":[");
            for (int i = 0; i < 10; i++) many.append(i > 0 ? "," : "").append("{\"text\":\"e").append(i).append("\"}");
            check("diary: at most the entries allowed", Diary.parse(many.append("]}").toString(), 3).entries().size() == 3, "");

            var deque = kaguya.getAiChatManager().getHistory().getDeque();
            deque.addFirst(LLMMessage.userChat(kaguya, "Please keep the blue wool for the banner."));
            deque.addFirst(LLMMessage.assistantChat(kaguya, "Of course, Master! I'll set it aside.---Of course!"));
            try {
                var ins = Diary.class.getDeclaredMethod("instructions", String.class, long.class, int.class, String.class, String.class);
                ins.setAccessible(true);
                String text = (String) ins.invoke(null, "Kaguya", 3L, 6, "English", null);
                check("diary: her journal's event entries win over what she said in a conversation", text.contains("the entries are right, and only what they say"), text);
            } catch (ReflectiveOperationException ex) {
                check("diary: her journal's event entries win over what she said in a conversation", false, ex);
            }
            long since = Diary.since(server, id);
            String material = Diary.material(server, kaguya, since);
            check("diary: what it reads: first diary, the new entries, the conversation (her words without the speech part)", material != null
                    && material.contains("This is your first diary.") && material.contains("north chest")
                    && material.contains("[YOUR MASTER] Please keep the blue wool for the banner.")
                    && material.contains("[YOU] Of course, Master! I'll set it aside.") && !material.contains("---"), material);

            Diary.start = r -> { // only hers: the other test maids' shifts end at the same time
                if (r.maid() != kaguya) return false;
                asked.add(r);
                return true;
            };
            Diary.reset();
            kaguya.setSchedule(MaidSchedule.DAY);
            kaguya.setTask(com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(ResourceLocation.parse("touhou_little_maid:grass")).orElseThrow());
            ow.setDayTime(9 * 24000 + 11000);
            ReportTriggers.scanShifts(server);
            check("diary: nothing while she works", asked.isEmpty(), asked.size());
            ow.setDayTime(9 * 24000 + 12500);
            ReportTriggers.scanShifts(server);
            Diary.Request req = asked.isEmpty() ? null : asked.getFirst();
            check("diary: asked for when her shift ends: her setting first, then the instructions, then what's new",
                    asked.size() == 1 && req.maid() == kaguya && req.messages().getLast().role() == Role.USER
                            && req.messages().getLast().message().contains("[YOUR MASTER] Please keep the blue wool")
                            && req.messages().get(req.messages().size() - 2).role() == Role.SYSTEM
                            && req.messages().get(req.messages().size() - 2).message().contains("writing in your personal journal at the end of day 10")
                            && req.messages().get(req.messages().size() - 2).message().contains(mca ? "your journal and diary. Your master is Steve (he/him); you call him \"Bob\".\n"
                                    : "your journal and diary. Your master is MaidBrainTester; you call them \"Bob\".\n"),
                    req == null ? "-" : req.messages().stream().map(m -> m.role() + ":" + m.message().length()).toList());
            check("diary: once at a time", Diary.pending(id) && !Diary.maybeWrite(kaguya) && asked.size() == 1, asked.size());
            int written = Diary.onAnswer(server, id, "{\"entries\":[{\"kind\":\"told\",\"text\":\"Master wants the blue wool kept for the banner.\",\"importance\":3}],"
                    + "\"diary\":\"A quiet day. I swept the hall thirty times and kept the wool aside.\"}");
            List<Journal.Entry> after = Journal.entries(server, id);
            Journal.Entry told = after.get(after.size() - 2), diary = after.getLast();
            check("diary: her answer goes in: the entries, then the diary paragraph", written == 2 && !Diary.pending(id)
                    && told.kind().equals("told") && told.source().equals(Journal.DIARY) && told.text().startsWith("Master wants the blue wool")
                    && diary.isDiary() && diary.source().equals(Journal.DIARY) && diary.text().startsWith("A quiet day."), after.subList(after.size() - 2, after.size()));
            check("diary: nothing new since, no diary", !Diary.maybeWrite(kaguya) && asked.size() == 1, asked.size());
            SelfTest.advance(ow, 100);
            deque.addFirst(LLMMessage.userChat(kaguya, "Good night!"));
            check("diary: something new, a diary again; it starts from the last one", Diary.maybeWrite(kaguya) && asked.size() == 2
                    && asked.get(1).material().contains("Your last diary was on day 10.") && asked.get(1).material().contains("A quiet day.")
                    && asked.get(1).material().contains("[YOUR MASTER] Good night!") && !asked.get(1).material().contains("blue wool for the banner."),
                    asked.size() < 2 ? "-" : asked.get(1).material());
            Diary.onAnswer(server, id, "Just plain words, no JSON.");
            check("diary: an answer that isn't JSON is her diary paragraph", Journal.entries(server, id).getLast().text().equals("Just plain words, no JSON.")
                    && Journal.entries(server, id).getLast().isDiary(), Journal.entries(server, id).getLast());
            // 0.17.5: an entry the day already has isn't added again (seen in play: her own note copied by the diary)
            int hadDup = Journal.entries(server, id).size();
            int again = Diary.onAnswer(server, id, "{\"entries\":[{\"kind\":\"told\",\"text\":\"master wants the blue  wool kept for the banner\",\"importance\":3},"
                    + "{\"kind\":\"saw\",\"text\":\"A moth at the window.\",\"importance\":1}],\"diary\":\"Moths again.\"}");
            List<Journal.Entry> now = Journal.entries(server, id);
            check("diary (0.17.5): an entry the day already has (case, spacing, the full stop aside) isn't written twice; a new one is",
                    again == 2 && now.size() == hadDup + 2 && now.get(now.size() - 2).text().equals("A moth at the window.") && now.getLast().isDiary(),
                    now.subList(hadDup, now.size()));
            SelfTest.advance(ow, 100);
            deque.addFirst(LLMMessage.userChat(kaguya, "Are you there?"));
            ReportTriggers.owners = (s, u) -> null;
            check("diary: not while her owner is away", !Diary.maybeWrite(kaguya) && asked.size() == 2, asked.size());
            ReportTriggers.owners = (s, u) -> u.equals(SelfTest.p.getUUID()) ? SelfTest.p : null;
            MaidBrainConfig.JOURNAL_DIARY.set(false);
            check("diary: not when switched off", !Diary.maybeWrite(kaguya) && asked.size() == 2, asked.size());
            MaidBrainConfig.JOURNAL_DIARY.set(true);
            kaguya.setSchedule(MaidSchedule.ALL);
            Diary.reset();
            ow.setDayTime(10 * 24000 + 11900);
            Diary.scan(server);
            ow.setDayTime(10 * 24000 + 12100);
            Diary.scan(server);
            check("diary: at dusk on the all-day schedule", asked.size() == 3 && asked.get(2).maid() == kaguya, asked.size());
            Diary.reset();

            // --- the Journal view ------------------------------------------------------------------------------------
            rec.clear();
            JournalView.onRequest(SelfTest.p, new Payloads.JournalRequest(id, -1));
            List<Payloads.JournalPage> pages = rec.of(Payloads.JournalPage.class);
            int total = Journal.size(server, id);
            check("view: her owner gets her journal, all of it while it fits one page", pages.size() == 1 && pages.getFirst().total() == total
                    && pages.getFirst().start() == 0 && pages.getFirst().lines().size() == total
                    && pages.getFirst().lines().stream().anyMatch(l -> l.source().equals("sensor") && l.text().matches(".*\\(-?\\d+ -?\\d+ -?\\d+\\)$")), pages.size());
            rec.clear();
            JournalView.onRequest(SelfTest.p, new Payloads.JournalRequest(id, total));
            check("view: asking from the end: nothing new", rec.of(Payloads.JournalPage.class).size() == 1
                    && rec.of(Payloads.JournalPage.class).getFirst().lines().isEmpty(), rec.sent.size());
            EntityMaid tewi = SelfTest.maid(ow, sp.offset(-6, 0, 6), "Tewi", UUID.randomUUID());
            SelfTest.spawned.add(tewi);
            Journal.add(tewi, "thought", Journal.SELF, "Secrets.", 3, false);
            rec.clear();
            JournalView.onRequest(SelfTest.p, new Payloads.JournalRequest(tewi.getUUID(), -1));
            check("view: not someone else's maid", rec.sent.isEmpty(), rec.sent.size());
            Payloads.JournalPage pg = JournalView.page(server, id, -1);
            check("codec: journal page", SelfTest.roundTrip(Payloads.JournalPage.CODEC, pg, server).equals(pg), pg.lines().size());
            Payloads.JournalRequest jr = new Payloads.JournalRequest(id, -1);
            check("codec: journal request (-1 too)", SelfTest.roundTrip(Payloads.JournalRequest.CODEC, jr, server).equals(jr), jr);

            // --- moving with her (TLM's film gives a new UUID) -------------------------------------------------------
            UUID reborn = UUID.randomUUID();
            Journal.add(server, reborn, "happened", Journal.SENSOR, "Woke up again.", 3, null, null);
            int had = Journal.size(server, id);
            Journal.move(server, id, reborn);
            List<Journal.Entry> moved = Journal.entries(server, reborn);
            check("move: her journal follows her new UUID, anything new after it, numbered again",
                    moved.size() == had + 1 && moved.getLast().text().equals("Woke up again.") && moved.getLast().n() == had + 1
                            && Journal.entries(server, id).isEmpty() && !Files.exists(Journal.file(server, id)), moved.size() + " of " + (had + 1));
            Journal.reload();
            check("move: the moved file reads back", Journal.size(server, reborn) == had + 1, Journal.size(server, reborn));
        } finally {
            ReportTriggers.owners = owners;
            Diary.start = diaryStart;
            Diary.reset();
            MaidBrainConfig.JOURNAL_SENSORS.set(true);
            MaidBrainConfig.JOURNAL_DIARY.set(true);
            ow.setDayTime(dayTime);
        }
    }
}
