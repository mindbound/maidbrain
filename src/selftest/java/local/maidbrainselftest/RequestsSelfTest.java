package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.UserPromptContexts;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.FunctionToolCall;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.ToolCall;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.List;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.context.MaidContext;
import local.maidbrain.context.RequestTrims;
import local.maidbrain.mind.MindTrace;
import local.maidbrain.net.Payloads;
import local.maidbrain.server.SelfTalkLines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * 0.26.8, the token doc's trims and measuring (2026-12-07): Self-Talk's lines only from within her TLM history, old
 * tool results stubbed in a request, her self-talk heard, and the trace's usage and parts. Without real requests (the
 * client test sends some through the stub).
 */
final class RequestsSelfTest {
    private RequestsSelfTest() {}

    static void run(MinecraftServer server) {
        boolean window = MaidBrainConfig.SELF_TALK_WINDOW.get();
        int whole = MaidBrainConfig.OLD_TOOL_RESULTS.get();
        try {
            ServerLevel ow = server.overworld();
            BlockPos sp = ow.getSharedSpawnPos();
            EntityMaid tei = SelfTest.maid(ow, sp.offset(7, 0, 7), "Tei", SelfTest.p.getUUID());
            SelfTest.spawned.add(tei);

            // --- Self-Talk's lines within her history -------------------------------------------------------------------
            if (SelfTalkLines.installed()) {
                var archive = com.maidmod.selftalk.AutonomousChatHistoryHost.of(tei);
                archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.SELF_TALK, tei.getUUID(), "Tei", 500, "Long ago.", "Long ago.");
                archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.SELF_TALK, tei.getUUID(), "Tei", 1050, "Meanwhile.", "Meanwhile.");
                archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.WELCOME, tei.getUUID(), "Tei", 1200, "Welcome back!", "Welcome back!");
                List<LLMMessage> history = List.of(new LLMMessage(Role.USER, "Hello, Tei.", 1000), new LLMMessage(Role.ASSISTANT, "Hello, master!", 1100));
                MaidBrainConfig.SELF_TALK_WINDOW.set(true);
                List<LLMMessage> merged = com.maidmod.selftalk.SelfTalkHistoryAssembler.mergeValidSelfTalk(tei, history, new com.maidmod.selftalk.SelfTalkHistoryAssembler.SourceIndex());
                List<String> texts = merged.stream().map(LLMMessage::message).toList();
                check("requests: Self-Talk's lines from within her history go in, older ones stay out (the hook into Self-Talk's merge applies)",
                        texts.contains("Meanwhile.") && texts.contains("Welcome back!") && !texts.contains("Long ago.")
                                && merged.contains(history.get(0)) && merged.contains(history.get(1)) && merged.size() == 4, texts);
                RequestTrims.Merge m = RequestTrims.lastMerge(tei.getUUID());
                check("requests: the merge recorded for the trace: 2 lines in, 1 left out", m != null && m.keptCount() == 2 && m.dropped() == 1
                        && m.droppedChars() == "Long ago.".length(), m);
                MaidBrainConfig.SELF_TALK_WINDOW.set(false);
                List<LLMMessage> all = com.maidmod.selftalk.SelfTalkHistoryAssembler.mergeValidSelfTalk(tei, history, new com.maidmod.selftalk.SelfTalkHistoryAssembler.SourceIndex());
                check("requests: switched off, all of Self-Talk's lines go in", all.size() == 5 && all.stream().anyMatch(x -> "Long ago.".equals(x.message())),
                        all.stream().map(LLMMessage::message).toList());
                MaidBrainConfig.SELF_TALK_WINDOW.set(true);
                com.maidmod.selftalk.SelfTalkHistoryAssembler.mergeValidSelfTalk(tei, history, new com.maidmod.selftalk.SelfTalkHistoryAssembler.SourceIndex());

                // the parts, as the trace tells them (Self-Talk's markers on the lines, as its wrapSegments leaves them)
                List<LLMMessage> request = List.of(new LLMMessage(Role.SYSTEM, "You are Tei.", 0), history.get(0), history.get(1),
                        new LLMMessage(Role.ASSISTANT, "<maid-self-chat>Meanwhile.", 1050), new LLMMessage(Role.ASSISTANT, "Welcome back!</maid-self-chat>", 1200),
                        new LLMMessage(Role.USER, "<context>…</context> How are you?", 0));
                String parts = RequestTrims.parts(tei, request);
                int sys = RequestTrims.block(request.get(0)), hist = RequestTrims.block(history.get(0)) + RequestTrims.block(history.get(1)),
                        self = RequestTrims.block(request.get(3)) + RequestTrims.block(request.get(4)), last = RequestTrims.block(request.get(5));
                check("requests: the trace's parts: system, history, Self-Talk's lines (markers and all) with the ones left out, the newest message",
                        parts.equals("system " + sys + ", history " + hist + ", Self-Talk lines " + self + " (2; 1 older left out), newest " + last), parts);
                check("requests: a message's characters as the trace counts them", RequestTrims.block(request.get(0)) == "\n[system]\nYou are Tei.\n".length(),
                        RequestTrims.block(request.get(0)));

                // her self-talk heard: in her context with Self-Talk installed
                List<String> line = GameContextRegister.getContext(MaidContext.CATEGORY, tei);
                String ctx = UserPromptContexts.addContext(tei, "Hi");
                check("requests: her self-talk heard when her master is near, in her context line",
                        String.join(" ", line).contains(MaidContext.SELF_TALK_HEARD) && ctx.contains("Her self-talk") && ctx.contains("muttered half aloud"), line);
            } else {
                SelfTest.LOG.info("[SELFTEST] NOTE Maid Self-Talk isn't installed in run-selftest/mods; its trims went untested");
            }

            // --- old tool results -------------------------------------------------------------------------------------------
            String look = "x".repeat(770), shortOne = "Saved.";
            List<LLMMessage> msgs = new ArrayList<>();
            msgs.add(new LLMMessage(Role.SYSTEM, "S.", 0));
            msgs.add(new LLMMessage(Role.ASSISTANT, "", 1, List.of(new ToolCall("t1", new FunctionToolCall("look_around", "{}")),
                    new ToolCall("t2", new FunctionToolCall("place_mark", "{}"))), null));
            msgs.add(new LLMMessage(Role.TOOL, look, 1, null, "t1"));
            msgs.add(new LLMMessage(Role.TOOL, shortOne, 1, null, "t2"));
            msgs.add(new LLMMessage(Role.TOOL, "y".repeat(300), 1, null, "t9")); // its call dropped out of the history
            for (int i = 0; i < 130; i++) msgs.add(new LLMMessage(i % 2 == 0 ? Role.USER : Role.ASSISTANT, "m" + i, 2));
            msgs.add(new LLMMessage(Role.ASSISTANT, "", 3, List.of(new ToolCall("t3", new FunctionToolCall("journal_read", "{}"))), null));
            msgs.add(new LLMMessage(Role.TOOL, "z".repeat(900), 3, null, "t3"));
            List<LLMMessage> out = RequestTrims.stubbed(msgs, 128);
            check("requests: a long tool result further back than 128 messages becomes a stub with the tool's name and length",
                    out != null && out.get(2).message().equals(RequestTrims.stub("look_around", 770)) && out.get(2).toolCallId().equals("t1")
                            && out.get(2).role() == Role.TOOL && out.get(2).message().length() < 90, out == null ? null : out.get(2).message());
            check("requests: a short one stays whole, one without its call says \"a tool\", the newest stay whole, nothing else changes",
                    out != null && out.get(3).message().equals(shortOne) && out.get(4).message().equals(RequestTrims.stub(null, 300))
                            && out.getLast().message().length() == 900 && out.size() == msgs.size() && out.get(1) == msgs.get(1)
                            && msgs.get(2).message().equals(look), out == null ? null : out.get(4).message());
            check("requests: a stub isn't stubbed again; with few messages, nothing", RequestTrims.stubbed(out, 128) == null
                    && RequestTrims.stubbed(msgs.subList(0, 100), 128) == null, "");

            MaidBrainConfig.OLD_TOOL_RESULTS.set(128);
            LLMCallback cb = new LLMCallback(tei.getAiChatManager(), new ArrayList<>(msgs));
            RequestTrims.oldToolResults(cb, l -> { throw new IllegalStateException("the list could be changed in place"); });
            List<List<LLMMessage>> replaced = new ArrayList<>();
            LLMCallback fixed = new LLMCallback(tei.getAiChatManager(), List.copyOf(msgs));
            RequestTrims.oldToolResults(fixed, replaced::add);
            check("requests: the request hook stubs in place, or hands over a new list when the list can't change",
                    cb.getMessages().get(2).message().startsWith(RequestTrims.STUB_START) && replaced.size() == 1
                            && replaced.getFirst().get(2).message().startsWith(RequestTrims.STUB_START), replaced.size());
            MaidBrainConfig.OLD_TOOL_RESULTS.set(0);
            LLMCallback off = new LLMCallback(tei.getAiChatManager(), new ArrayList<>(msgs));
            RequestTrims.oldToolResults(off, l -> {});
            check("requests: toolResultsWhole 0: every result whole", off.getMessages().get(2).message().equals(look), "");
            MaidBrainConfig.OLD_TOOL_RESULTS.set(whole);

            // --- usage ------------------------------------------------------------------------------------------------------
            String deepseek = "{\"usage\":{\"prompt_tokens\":49212,\"completion_tokens\":186,\"total_tokens\":49398,"
                    + "\"prompt_cache_hit_tokens\":31488,\"prompt_cache_miss_tokens\":17724}}";
            String openai = "{\"usage\":{\"prompt_tokens\":1000,\"completion_tokens\":20,\"prompt_tokens_details\":{\"cached_tokens\":768}}}";
            String plain = "{\"usage\":{\"prompt_tokens\":120,\"completion_tokens\":30,\"total_tokens\":150}}";
            check("requests: usage, DeepSeek's cache figures", "49,212 tokens in (31,488 from the cache, 17,724 not), 186 out".equals(MindTrace.usageText(deepseek)),
                    MindTrace.usageText(deepseek));
            check("requests: usage, OpenAI's cached tokens; none; no usage at all", "1,000 tokens in (768 from the cache, 232 not), 20 out".equals(MindTrace.usageText(openai))
                    && "120 tokens in (no cache figures), 30 out".equals(MindTrace.usageText(plain)) && MindTrace.usageText("{\"id\":1}") == null
                    && MindTrace.usageText("not json") == null, MindTrace.usageText(openai) + " | " + MindTrace.usageText(plain));

            LLMCallback req = new LLMCallback(tei.getAiChatManager(), new ArrayList<>(List.of(new LLMMessage(Role.SYSTEM, "You are Tei.", 0),
                    new LLMMessage(Role.USER, "Hi", 0))));
            req.needAddTools = true;
            long before = MindTrace.first(tei.getUUID()) == 0 ? 0 : lastSeq(tei);
            MindTrace.request(req, "test", "stub");
            MindTrace.usage(req, deepseek);
            MindTrace.usage(req, deepseek); // Agent Tweaks may hand the same answer in again
            List<Payloads.MindEvent> ev = MindTrace.since(tei.getUUID(), before);
            Payloads.MindEvent rq = ev.stream().filter(e -> e.kind().equals("request")).findFirst().orElse(null);
            long usages = ev.stream().filter(e -> e.kind().equals("usage")).count();
            Payloads.MindEvent us = ev.stream().filter(e -> e.kind().equals("usage")).findFirst().orElse(null);
            check("requests: the request's line has its parts and the tool list's size",
                    rq != null && rq.raw().contains(" characters (system ") && rq.raw().contains(", newest ") && rq.raw().matches(".*· tool list \\d+ tools, [\\d,]+ characters$"),
                    rq == null ? null : rq.raw());
            check("requests: the usage traced once per answer, in the request's flow, saying what it was for",
                    usages == 1 && us != null && rq != null && us.flow() == rq.flow() && us.note().equals("chat") && us.text().startsWith("49,212 tokens in"), ev);
            MindTrace.request(req, "test", "stub");
            MindTrace.usage(req, plain);
            check("requests: a tool round's own answer is traced again",
                    MindTrace.since(tei.getUUID(), before).stream().filter(e -> e.kind().equals("usage")).count() == 2, "");
            int[] tl = RequestTrims.toolList(tei);
            check("requests: the tool list as TLM builds it (Maid Brain's tools among them)", tl[0] >= 26 && tl[1] > 10000, tl[0] + " tools, " + tl[1]);
        } catch (RuntimeException e) {
            check("requests: no exception", false, e);
        } finally {
            MaidBrainConfig.SELF_TALK_WINDOW.set(window);
            MaidBrainConfig.OLD_TOOL_RESULTS.set(whole);
        }
    }

    private static long lastSeq(EntityMaid maid) {
        List<Payloads.MindEvent> all = MindTrace.since(maid.getUUID(), 0);
        return all.isEmpty() ? 0 : all.getLast().seq();
    }
}
