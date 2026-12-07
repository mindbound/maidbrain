package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.UserPromptContexts;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.List;
import java.util.function.Supplier;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.context.MaidContext;
import local.maidbrain.net.Payloads;
import local.maidbrain.report.ReportStore;
import local.maidbrain.server.Alerts;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/**
 * Maid Brain's notices (Personality's prompt injection) and its lines in TLM's message context, against the real TLM
 * (and Touhou Little Maid Personality 1.6.0 when it's in run-selftest/mods, with promptInject = false in
 * run-selftest/config as in the pack).
 */
final class ContextSelfTest {
    private ContextSelfTest() {}

    static void run(MinecraftServer server) {
        Supplier<Boolean> real = Alerts.promptInject;
        List<? extends String> mods = MaidBrainConfig.THREAT_MODS.get();
        try {
            // --- notices ----------------------------------------------------------------------------------------
            var realCrank = Alerts.crankWhyNot;
            Alerts.crankWhyNot = () -> null; // the crank's own notice is checked by CrankSelfTest
            Alerts.promptInject = () -> true;
            List<Payloads.Alert> on = Alerts.collect();
            check("notices: Personality's prompt injection on: one notice naming the setting, worded for the Personality line being there",
                    on.size() == 1 && on.getFirst().id().equals(Alerts.PROMPT_INJECT) && on.getFirst().text().getString().contains("promptInject")
                            && on.getFirst().text().getString().contains("already gives") == local.maidbrain.context.MaidContext.personalityActive
                            && local.maidbrain.context.MaidContext.personalityActive == ModList.get().isLoaded(Alerts.PERSONALITY),
                    on.isEmpty() ? "none" : on.getFirst().text().getString());
            Alerts.promptInject = () -> false;
            boolean off = Alerts.collect().isEmpty();
            Alerts.promptInject = () -> null;
            check("notices: none when it's off, or when Personality isn't there", off && Alerts.collect().isEmpty(), off);
            Alerts.promptInject = real;
            Alerts.crankWhyNot = realCrank;
            boolean personality = ModList.get().isLoaded(Alerts.PERSONALITY);
            Boolean read = real.get();
            check("notices: Personality's promptInject read from its loaded config (false here, as in the pack)",
                    personality ? Boolean.FALSE.equals(read) : read == null, personality + " " + read);

            // --- Maid Brain's context line ----------------------------------------------------------------------
            ServerLevel ow = server.overworld();
            BlockPos sp = ow.getSharedSpawnPos();
            EntityMaid ran = SelfTest.maid(ow, sp.offset(-3, 0, 6), "Ran", SelfTest.p.getUUID());
            SelfTest.spawned.add(ran);
            List<String> line = GameContextRegister.getContext(MaidContext.CATEGORY, ran);
            boolean mca = net.neoforged.fml.ModList.get().isLoaded("mca");
            boolean selfTalk = local.maidbrain.server.SelfTalkLines.installed(); // 0.26.8: her self-talk heard
            int st = selfTalk ? 1 : 0;
            check("context: Maid Brain's category registered with TLM: food, favorability, threats, latest report, where she is, hazards she's seen (0.19.0), "
                            + "what she noticed lately (0.21.0)" + (selfTalk ? ", her self-talk (0.26.8, with Self-Talk)" : "") + (mca ? ", her master (with MCA)" : ""),
                    line.size() == (mca ? 8 : 7) + st && line.get(0).startsWith("- Food she carries: ") && line.get(1).startsWith("- Favorability: ")
                            && line.get(2).startsWith("- Threats near her: ") && line.get(3).startsWith("- Her latest report: ")
                            && line.get(4).startsWith("- Where she is: ") && line.get(5).equals("- Hazards she's seen nearby: none")
                            && line.get(6).equals("- What she noticed lately: nothing lately")
                            && (!selfTalk || line.get(7).equals("- Her self-talk: " + MaidContext.SELF_TALK_HEARD))
                            && (!mca || line.get(7 + st).startsWith("- Her master: ")), line);
            String message = UserPromptContexts.addContext(ran, "Hello");
            check("context: in the <context> block TLM puts before her message",
                    message.startsWith("<context>") && message.contains("- Food she carries: nothing to heal with")
                            && message.contains("- Her latest report: none") && message.endsWith("</context>\nHello"), message);

            ran.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
            check("context: food she carries", MaidContext.valueFor("maidbrain_food", ran).equals("3 healing food items"),
                    MaidContext.valueFor("maidbrain_food", ran));
            check("context: favorability", MaidContext.valueFor("maidbrain_favorability", ran).equals("level 0 of 3 (0 points)"),
                    MaidContext.valueFor("maidbrain_favorability", ran));

            MaidBrainConfig.THREAT_MODS.set(List.of("minecraft"));
            String none = MaidContext.valueFor("maidbrain_threats", ran);
            var z1 = EntityType.ZOMBIE.create(ow);
            z1.moveTo(ran.getX() + 5, ran.getY(), ran.getZ(), 0, 0);
            z1.setNoAi(true);
            var z2 = EntityType.ZOMBIE.create(ow);
            z2.moveTo(ran.getX() - 9, ran.getY(), ran.getZ(), 0, 0);
            z2.setNoAi(true);
            var skel = EntityType.SKELETON.create(ow);
            skel.moveTo(ran.getX(), ran.getY(), ran.getZ() + 7, 0, 0);
            skel.setNoAi(true);
            ow.addFreshEntity(z1);
            ow.addFreshEntity(z2);
            ow.addFreshEntity(skel);
            String some = MaidContext.valueFor("maidbrain_threats", ran);
            z1.discard();
            z2.discard();
            skel.discard();
            check("context: threats near her (the reports' threat mods and range), counted by kind, nearest first",
                    none.equals("none within 16 blocks") && some.equals("2 Zombie and 1 Skeleton, the nearest 5 blocks away"), none + " | " + some);

            long now = ow.getGameTime();
            ReportStore.get(server).add(SelfTest.p.getUUID(), ran.getUUID(), "hurt_half", Component.literal("Hurt: health down to 8."), now);
            String recent = MaidContext.valueFor("maidbrain_report", ran);
            ReportStore.get(server).add(SelfTest.p.getUUID(), ran.getUUID(), "threat", Component.literal("Old news."), now - 3500);
            String hours = MaidContext.valueFor("maidbrain_report", ran);
            ReportStore.get(server).add(SelfTest.p.getUUID(), ran.getUUID(), "threat", Component.literal("Older news."),
                    now - MaidBrainConfig.CONTEXT_REPORT_HOURS.get() * 1000L - 1);
            String old = MaidContext.valueFor("maidbrain_report", ran);
            check("context: her latest report with its age in game hours; none once older than reportHours",
                    recent.equals("Hurt: health down to 8. (just now)") && hours.equals("Old news. (3 hours ago)") && old.equals("none recently"),
                    recent + " | " + hours + " | " + old);

            // --- the pack's other mods -----------------------------------------------------------------------------
            check("context: compass directions (north is -z)", local.maidbrain.context.PackContext.direction(0, -10).equals("north")
                    && local.maidbrain.context.PackContext.direction(10, -10).equals("north-east") && local.maidbrain.context.PackContext.direction(10, 0).equals("east")
                    && local.maidbrain.context.PackContext.direction(-10, 10).equals("south-west") && local.maidbrain.context.PackContext.direction(0.5, 0.5).equals("here"),
                    "n ne e sw here");
            String prompt = UserPromptContexts.addContext(ran, "Hi");
            List<String> tools = GameContextRegister.allToolCategories().stream().map(c -> c.id()).toList();
            if (ModList.get().isLoaded("eclipticseasons")) {
                String season = local.maidbrain.context.PackContext.valueFor("maidbrain_season", ran);
                check("context: Ecliptic Seasons: the season and solar term in every message (0.17.1: its weather line is gone; TLM's Weather line has hers)",
                        season.matches("(early|mid|late) (spring|summer|autumn|winter) \\(solar term [A-Z][a-z ]+, day \\d+ of \\d+\\)")
                                && prompt.contains("- Season: " + season) && !prompt.contains("Weather where she is"), season);
            } else {
                check("context: no season line without Ecliptic Seasons", !prompt.contains("- Season: "), "absent");
            }
            if (ModList.get().isLoaded("spore")) {
                check("context: Spore: a category for the AI to ask for, not in every message",
                        tools.contains(local.maidbrain.context.PackContext.SPORE) && !prompt.contains("Infected within"), tools);
                String outbreak = local.maidbrain.context.PackContext.valueFor("maidbrain_spore_outbreak", ran);
                if (ModList.get().isLoaded("packfixes")) {
                    // packfixes' gate: a fresh world starts closed; /sporegate start opens it today.
                    ow.getServer().getCommands().performPrefixedCommand(ow.getServer().createCommandSourceStack(), "sporegate start");
                    String begun = local.maidbrain.context.PackContext.valueFor("maidbrain_spore_outbreak", ran);
                    ow.getServer().getCommands().performPrefixedCommand(ow.getServer().createCommandSourceStack(), "sporegate stop");
                    check("context: Spore: whether the infection has begun, from packfixes' gate (closed in a fresh world; started today)",
                            outbreak.startsWith("not begun yet") && begun.equals("begun on day 1, today"), outbreak + " | " + begun);
                } else {
                    check("context: Spore: without packfixes the infection counts as begun (Spore's own rule)",
                            outbreak.startsWith("begun (no infection gate"), outbreak);
                }
                var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse("spore:inf_human"));
                var inf = type.create(ow);
                inf.moveTo(ran.getX() + 6, ran.getY(), ran.getZ(), 0, 0);
                if (inf instanceof net.minecraft.world.entity.Mob mob) mob.setNoAi(true);
                ow.addFreshEntity(inf);
                String infected = local.maidbrain.context.PackContext.valueFor("maidbrain_spore_infected", ran);
                inf.discard();
                String hives = local.maidbrain.context.PackContext.valueFor("maidbrain_spore_hiveminds", ran);
                var myc = ow.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.MOB_EFFECT)
                        .getHolder(net.minecraft.resources.ResourceLocation.parse("spore:mycelium_ef")).orElseThrow();
                // Personality's Kuudere keeps harmful effects off a maid; give her no rolled traits for this
                if (personality) PersonalityPart.noTraits(ran);
                String clean = local.maidbrain.context.PackContext.valueFor("maidbrain_spore_mycelium", ran);
                ran.addEffect(new net.minecraft.world.effect.MobEffectInstance(myc, 600, 1));
                String sick = local.maidbrain.context.PackContext.valueFor("maidbrain_spore_mycelium", ran);
                ran.removeAllEffects();
                check("context: Spore: the infected near her by kind with the nearest's direction; no hiveminds; Mycelium on her",
                        infected.equals("1 Infected Human; the nearest 6 blocks east") && hives.equals("none")
                                && clean.equals("she isn't infected; her master not online") && sick.equals("she is infected (level 2); her master not online"),
                        infected + " | " + hives + " | " + clean + " | " + sick);
            }
            if (ModList.get().isLoaded("legendarysurvivaloverhaul")) {
                String air = local.maidbrain.context.PackContext.valueFor("maidbrain_air_temperature", ran);
                check("context: Legendary Survival Overhaul: a category to ask for; the air where she is; her master's state needs him online",
                        tools.contains(local.maidbrain.context.PackContext.SURVIVAL) && !prompt.contains("Air where she is")
                                && List.of("freezing (frostbite)", "cold", "comfortable", "hot", "scorching (heat stroke)").contains(air)
                                && local.maidbrain.context.PackContext.valueFor("maidbrain_master_thirst", ran).equals("unknown (not online)"),
                        air + " | " + tools);
            }

            // --- skills in Maid Brain's jar ---------------------------------------------------------------------------
            var spore = com.github.tartaricacid.touhoulittlemaid.ai.agent.skill.SkillLoader.getSkill("spore_infection");
            check("skills: TLM loaded the Spore skill from Maid Brain's jar, as a plain skill (its body goes to the AI as is)",
                    spore != null && !spore.isKnowledgeType() && spore.description().startsWith("Spore's fungal infection")
                            && spore.body().contains("## The Proto Hivemind") && spore.body().contains("maidbrain_spore")
                            && com.github.tartaricacid.touhoulittlemaid.ai.agent.skill.SkillLoader.getSkillSummary().contains("<name>spore_infection</name>"),
                    spore == null ? "missing; skills: " + com.github.tartaricacid.touhoulittlemaid.ai.agent.skill.SkillLoader.getAllSkills().keySet()
                            : spore.body().length() + " chars, " + com.github.tartaricacid.touhoulittlemaid.ai.agent.skill.SkillLoader.getAllSkills().keySet());
            for (String[] s : new String[][]{
                    {"working_with_create", "Working with Create's machines", "## Staying safe", "maidbrain:hand_crank"},
                    {"create_in_this_pack", "What Create and its many add-ons", "## Physics vehicles", "Electro Energetics"}}) {
                var skill = com.github.tartaricacid.touhoulittlemaid.ai.agent.skill.SkillLoader.getSkill(s[0]);
                check("skills: TLM loaded the Create skill " + s[0] + " from Maid Brain's jar, as a plain skill",
                        skill != null && !skill.isKnowledgeType() && skill.description().startsWith(s[1])
                                && skill.body().contains(s[2]) && skill.body().contains(s[3])
                                && com.github.tartaricacid.touhoulittlemaid.ai.agent.skill.SkillLoader.getSkillSummary().contains("<name>" + s[0] + "</name>"),
                        skill == null ? "missing" : skill.body().length() + " chars");
            }

            // --- Personality --------------------------------------------------------------------------------------
            List<String> pl = GameContextRegister.getContext(MaidContext.PERSONALITY_CATEGORY, ran);
            if (personality) {
                PersonalityPart.run(ran, pl);
            } else {
                check("context: no Personality line without Personality", pl.isEmpty(), pl);
            }
        } finally {
            Alerts.promptInject = real;
            MaidBrainConfig.THREAT_MODS.set(mods);
        }
    }

    /** Touches Personality's classes: only loaded when Personality is installed. */
    static final class PersonalityPart {
        private PersonalityPart() {}

        static void noTraits(EntityMaid maid) {
            cn.blockforge.touhou_little_maid_personality.capability.PersonalityCapabilities.of(maid).orElseThrow().setRolls(0, 0);
        }

        static void run(EntityMaid ran, List<String> line) {
            check("context: Personality's line registered: traits, feelings, a note",
                    line.size() == 3 && line.get(0).startsWith("- Her personality: ") && line.get(1).startsWith("- Her feelings toward her master: ")
                            && line.get(2).equals("- Note: let her personality and feelings colour her words; never quote them"), line);
            var data = cn.blockforge.touhou_little_maid_personality.capability.PersonalityCapabilities.of(ran).orElseThrow();
            data.setRolls(0, 0);
            String noneTraits = local.maidbrain.context.PersonalityContext.traitsFor(ran);
            data.setRolls(13, 0); // Tsundere (PersonalityLogic.TSUNDERE)
            String one = local.maidbrain.context.PersonalityContext.traitsFor(ran);
            data.setRolls(13, 3); // and Glutton
            String two = local.maidbrain.context.PersonalityContext.traitsFor(ran);
            check("context: her traits in Personality's words: none, one (with speech style), a secondary one",
                    noneTraits.equals("none") && one.startsWith("Tsundere: ") && one.contains(" Speech: ") && !one.contains("Secondary")
                            && two.startsWith("Tsundere: ") && two.contains("Secondary trait, where it doesn't clash: Gluttonous: "),
                    noneTraits + " | " + one + " | " + two);
            cn.blockforge.touhou_little_maid_personality.emotion.MaidStatsStore.change(ran, 21, 0, 0, 0, 0);
            String feelings = local.maidbrain.context.PersonalityContext.feelingsFor(ran);
            var stats = cn.blockforge.touhou_little_maid_personality.emotion.MaidStatsStore.get(ran);
            check("context: her five feelings with Personality's sentence for each band",
                    feelings.startsWith("Closeness " + stats.closeness + ": ") && feelings.contains(" Mood " + stats.mood + ": ")
                            && feelings.contains(" Resentment " + stats.resentment + ": ") && feelings.contains(" Loyalty " + stats.loyalty + ": ")
                            && feelings.contains(" Obsession " + stats.obsession + ": "), feelings);
        }
    }
}
