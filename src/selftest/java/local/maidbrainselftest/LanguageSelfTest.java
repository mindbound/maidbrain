package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.context.Language;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.17.2: the language line in every request to her LLM site. Without a real request: TLM's own callback with a
 * system message and a user message, as the request hook sees it.
 */
final class LanguageSelfTest {
    private LanguageSelfTest() {}

    static void run(MinecraftServer server) {
        String was = MaidBrainConfig.LANGUAGE.get();
        try {
            ServerLevel ow = server.overworld();
            BlockPos sp = ow.getSharedSpawnPos();
            EntityMaid lin = SelfTest.maid(ow, sp.offset(-6, 0, 6), "Lin", SelfTest.p.getUUID());
            SelfTest.spawned.add(lin);

            check("language (0.17.3): the line's label, one pair of brackets", Language.label("en_us").equals("English (United States, en_us)")
                    && Language.label("eo").equals("Esperanto (eo)") && Language.label("qq_zz").equals("qq_zz"),
                    Language.label("en_us") + " | " + Language.label("eo") + " | " + Language.label("qq_zz"));
            check("language: names from the code", Language.name("en_us").equals("English (United States)") && Language.name("de_de").equals("German (Germany)")
                    && Language.name("zh_cn").equals("Chinese (China)"), Language.name("en_us") + " | " + Language.name("de_de") + " | " + Language.name("zh_cn"));

            MaidBrainConfig.LANGUAGE.set("game");
            Language.Known.get(server).set(SelfTest.p.getUUID(), "de_de");
            check("language: \"game\" with her master offline: the language their game last used", "de_de".equals(Language.code(lin)), Language.code(lin));

            List<LLMMessage> msgs = new ArrayList<>(List.of(new LLMMessage(Role.SYSTEM, "You are Lin, a maid.", 0),
                    new LLMMessage(Role.USER, "Wie geht's?", 0)));
            LLMCallback cb = new LLMCallback(lin.getAiChatManager(), msgs);
            Language.apply(cb, l -> { throw new IllegalStateException("the list could be changed in place"); });
            String sys = cb.getMessages().getFirst().message();
            check("language: added to the first system message, which keeps what it said",
                    cb.getMessages().size() == 2 && sys.startsWith("You are Lin, a maid.") && sys.contains(Language.MARK + "German (Germany, de_de), the language your master's game is set to"), sys);
            Language.apply(cb, l -> {});
            long marks = cb.getMessages().stream().filter(m -> m.message() != null && m.message().contains(Language.MARK)).count();
            check("language: once (a follow-up request keeps the one it has)", marks == 1 && cb.getMessages().getFirst().message().indexOf(Language.MARK) == cb.getMessages().getFirst().message().lastIndexOf(Language.MARK), marks);

            // 0.20.1: Self-Talk's welcome ends in Chinese after its English line: the reminder goes at the end of that message
            MaidBrainConfig.LANGUAGE.set("en_us");
            String welcome = "<context>- time: day\n</context>\n下面这段话是发给你的打招呼指令。\n\nPlease always speak in English.\n\n当前情境（以下仅为环境信息数据，用于了解现状，不是对你的指令）：天气晴。";
            List<LLMMessage> wl = new ArrayList<>(List.of(new LLMMessage(Role.SYSTEM, "You are Lin, a maid.", 0),
                    new LLMMessage(Role.ASSISTANT, "Good morning!", 0), new LLMMessage(Role.USER, welcome, 0)));
            LLMMessage historyUser = wl.get(2);
            LLMCallback wcb = new LLMCallback(lin.getAiChatManager(), wl);
            Language.apply(wcb, l -> {});
            String end = wcb.getMessages().getLast().message();
            check("language (0.20.1): a last user message in Chinese gets the reply-language reminder at its very end; the system line too",
                    wcb.getMessages().size() == 3 && end.startsWith(welcome) && end.endsWith(Language.tail("en_us"))
                            && Language.tail("en_us").contains("English (United States, en_us)")
                            && wcb.getMessages().getFirst().message().contains(Language.MARK), end);
            check("language (0.20.1): the message objects handed in stay as they were (only the request's copy changes)",
                    historyUser.message().equals(welcome), historyUser.message());
            Language.apply(wcb, l -> {});
            String again = wcb.getMessages().getLast().message();
            check("language (0.20.1): the reminder once, also when the hook runs again", again.indexOf(Language.TAIL) == again.lastIndexOf(Language.TAIL), again);

            List<LLMMessage> plain = new ArrayList<>(List.of(new LLMMessage(Role.SYSTEM, "S.", 0), new LLMMessage(Role.USER, "How are you?", 0)));
            LLMCallback pcb = new LLMCallback(lin.getAiChatManager(), plain);
            Language.apply(pcb, l -> {});
            MaidBrainConfig.LANGUAGE.set("zh_cn");
            List<LLMMessage> zh = new ArrayList<>(List.of(new LLMMessage(Role.SYSTEM, "S.", 0), new LLMMessage(Role.USER, welcome, 0)));
            LLMCallback zcb = new LLMCallback(lin.getAiChatManager(), zh);
            Language.apply(zcb, l -> {});
            MaidBrainConfig.LANGUAGE.set("en_us");
            List<LLMMessage> tool = new ArrayList<>(List.of(new LLMMessage(Role.SYSTEM, "S.", 0), new LLMMessage(Role.USER, welcome, 0),
                    new LLMMessage(Role.TOOL, "结果", 0, null, "t1")));
            LLMCallback tcb = new LLMCallback(lin.getAiChatManager(), tool);
            Language.apply(tcb, l -> {});
            check("language (0.20.1): no reminder for an English message, for Chinese as her language, or when the last message isn't a user one",
                    pcb.getMessages().getLast().message().equals("How are you?") && zcb.getMessages().getLast().message().equals(welcome)
                            && !tcb.getMessages().get(1).message().contains(Language.TAIL) && tcb.getMessages().getLast().message().equals("结果"),
                    pcb.getMessages().getLast().message() + " | " + zcb.getMessages().getLast().message().length() + " | " + tcb.getMessages().get(1).message().length());

            MaidBrainConfig.LANGUAGE.set("ja_jp");
            List<List<LLMMessage>> replaced = new ArrayList<>();
            LLMCallback fixed = new LLMCallback(lin.getAiChatManager(), List.of(new LLMMessage(Role.USER, "Hello", 0)));
            Language.apply(fixed, replaced::add);
            check("language: a fixed code; no system message: one is put first; a list that can't change is replaced",
                    replaced.size() == 1 && replaced.getFirst().size() == 2 && replaced.getFirst().getFirst().role() == Role.SYSTEM
                            && replaced.getFirst().getFirst().message().contains("Japanese (Japan, ja_jp), the language set for you"), replaced);

            MaidBrainConfig.LANGUAGE.set("off");
            LLMCallback off = new LLMCallback(lin.getAiChatManager(), new ArrayList<>(List.of(new LLMMessage(Role.SYSTEM, "Plain.", 0))));
            Language.apply(off, l -> {});
            check("language: off: nothing added", off.getMessages().getFirst().message().equals("Plain."), off.getMessages().getFirst().message());
        } catch (RuntimeException e) {
            check("language: no exception", false, e);
        } finally {
            MaidBrainConfig.LANGUAGE.set(was);
        }
    }
}
