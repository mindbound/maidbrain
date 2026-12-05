package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ITool;
import com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ToolRegister;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.ArrayParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.BoolParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.IntegerParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.ObjectParameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.Parameter;
import com.github.tartaricacid.touhoulittlemaid.ai.service.function.schema.parameter.StringParameter;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Her AI's world tools (step 4 of the roadmap). Places: {@code place_mark}, {@code place_list},
 * {@code place_forget}; errands: {@code go_to_place}, {@code cancel_errand}, {@code come_here}; her things:
 * {@code inventory_list}, {@code give_item}; containers at places (0.10.0): {@code fetch_items}, {@code put_away},
 * {@code look_in}, {@code place_contents}. The logic is in the static methods (the self-test calls them), the tools only wrap them. Tools run
 * on the server thread.
 */
public final class WorldTools {
    public static final String GO = "go_to_place", GIVE = "give_item", FETCH = "fetch_items", PUT = "put_away", LOOK = "look_in", COME = "come_here";
    /** 0.19.1: go and look at something she remembers seeing, and say how it is now. */
    public static final String CHECK = "check_seen";
    /** 0.21.5: lead her master somewhere. */
    public static final String LEAD = "lead_to";
    /** 0.14.0: getting to safety, the errand kind and her tool. */
    public static final String SAFETY = "get_to_safety";
    /** 0.14.1: not a tool: after a retreat, back to where her master had her sit (Safety). */
    public static final String SIT_BACK = "sit_back";
    static final double HAND_REACH = 3.5;
    static final int LIST_LIMIT = 40;

    private WorldTools() {}

    public static void register(ToolRegister register) {
        if (!MaidBrainConfig.ERRANDS.get()) return;
        register.register(simple("place_mark", "maidbrain.world.tool.mark", """
                        Remember a named place for your household (your master and all their maids share the list). When your \
                        master names a place or asks you to remember one ("storeroom", "the north gate"), it stays until it's \
                        forgotten. On your own (mine = true), mark a spot worth coming back to: something to check on, deal \
                        with or show your master later ("the bandit camp", "where we left the boat"); your own places last 3 \
                        days unless you say otherwise (days), or until what they mark is gone (keep = until_gone, with at = \
                        something you remember seeing). Not needed for going back to something you remember seeing: go_to_place \
                        and lead_to take that too. Your own places can't take the name of one of your household's other places. \
                        A name that's already marked, with no at (or at = that place, or what it marks): you're told where it is \
                        and until when, and nothing changes; give at to move it, or keep or days to change how long it stays.""",
                (root, maid) -> {
                    root.addProperties("name", StringParameter.create().setDescription("The place's name, a few words"));
                    root.addProperties("at", StringParameter.create().setDescription("Where: master (where your master stands, the default), here "
                            + "(where you stand), a household place, something you remember seeing (\"the infested patch\"), or coordinates \"x y z\". "
                            + "When your master asks you to mark something you saw or told them about, say what it is, not where they stand"), false);
                    root.addProperties("mine", BoolParameter.create().setDescription("true: your own idea, your master didn't ask (a place of yours, "
                            + "for 3 days unless you say otherwise); false (default): your master asked"), false);
                    StringParameter keep = StringParameter.create().setDescription("How long it stays: permanent (until forgotten; the default when "
                            + "your master asks), days (the default for your own: 3, or as many as days says), until_gone (until what it marks is gone)");
                    keep.addEnumValues("permanent", "days", "until_gone");
                    root.addProperties("keep", keep, false);
                    root.addProperties("days", IntegerParameter.create().setDescription("With keep = days: how many (1 to 30; 3 if left out)"), false);
                    root.addProperties("note", StringParameter.create().setDescription("Optional: what it is or what's kept there"), false);
                },
                MarkArgs.CODEC, (a, maid) -> mark(maid, a.name(), a.at(), a.note(), a.mine(), a.keep(), a.days())));
        register.register(simple("place_list", "maidbrain.world.tool.list", """
                        List all the places your household has named, nearest first, with how far and which way each is from you.""",
                (root, maid) -> {}, NoArgs.CODEC, (a, maid) -> list(maid)));
        register.register(simple("place_forget", "maidbrain.world.tool.forget",
                "Remove a named place from your household's list: one of your own when it's no longer needed, any other only when your master asks.",
                (root, maid) -> root.addProperties("name", StringParameter.create().setDescription("The place's name")),
                NameArgs.CODEC, (a, maid) -> forget(maid, a.name())));
        register.register(simple("place_safe", "maidbrain.world.tool.safe", """
                        Make one of your household's places a safe place, or not (safe = false). When you're badly hurt or \
                        outmatched you fall back on your own to the nearest safe place (else home, or your master), and stay \
                        there until you've recovered. Use it when your master says a place is safe to fall back to ("the \
                        bunker is our safe place", "if it gets bad, run to the keep"), or no longer is.""",
                (root, maid) -> {
                    root.addProperties("name", StringParameter.create().setDescription("The place's name, as in your household's list"));
                    root.addProperties("safe", BoolParameter.create().setDescription("true (default): a safe place; false: not any more"), false);
                },
                SafeArgs.CODEC, (a, maid) -> safe(maid, a.name(), a.safe())));
        if (MaidBrainConfig.SAFETY.get()) register.register(simple(SAFETY, "maidbrain.world.tool.get_to_safety", """
                        Fall back now, to safety: you drop what you're doing (your errand and those waiting) and stop \
                        fighting, go to the place (by default the nearest safe place; else home, or your master; else away \
                        from the danger), and stay there until you've recovered, then tell your master. Use it when your \
                        master tells you to get to safety, run, fall back or retreat now. You also do this on your own when \
                        you're badly hurt or outmatched, so don't call it for "if it gets bad" (mark a safe place for that).""",
                (root, maid) -> root.addProperties("place", StringParameter.create().setDescription(
                        "Optional: a household place to go to (any, safe or not); left out: the nearest safe place"), false),
                SafetyArgs.CODEC, (a, maid) -> getToSafety(maid, a.place())));
        register.register(simple(GO, "maidbrain.world.tool.go", """
                        Walk somewhere on your own, as an errand: one of your household's named places, something you remember \
                        seeing ("the infested patch", "the wheat field"), or coordinates. You stop following your master \
                        (or leave your home area) until it's done. then = "stay": you stay there (for "hours" game hours, 24 \
                        if left out) and then come back; then = "return": you come back at once (home, if you keep a home area; \
                        else to your master); then = "to_master": from there you come to your master, wherever they are by \
                        then (you follow them if they move), and tell them what you found; if you keep a home area, you stay \
                        near them a little and then go home. Decide from what your master asked ("go wait at the gate" is \
                        stay; "go to the farm and come back" is return; "come back here", "come back to me", "then come here \
                        and report" is to_master). "Here", "over here", "to me" mean your master: where they are when you come \
                        back (to_master), or, as the place's name "here", the spot where they stand now ("go and wait here"). \
                        Your master gets word when you arrive, or if you can't get there. You walk; far places take a while. Errands line up: one \
                        asked while you're on another waits its turn and starts by itself when that one is done, and you go \
                        straight on to it from where you are instead of coming back first. Your routine task (Task: Routine) \
                        isn't in that line: it pauses by itself for any errand and picks up afterwards. So for a plan of several steps ("the \
                        lookout, then the beach, then come back"), make all the calls now, in that order. A step that depends on \
                        what you find there ("if the beach is quiet, check the docks") you take later: when that errand's \
                        report comes in, you can start it then.""",
                (root, maid) -> {
                    root.addProperties("name", StringParameter.create().setDescription(
                            "Where: a place's name as in your household's list, something you remember seeing (\"the infested patch\"), coordinates "
                                    + "\"x y z\", or \"here\": where your master stands now"));
                    StringParameter then = StringParameter.create().setDescription(
                            "stay: stay there a while, then come back; return: come back at once; to_master: then come to your master wherever they are");
                    then.addEnumValues("stay", "return", "to_master");
                    root.addProperties("then", then);
                    root.addProperties("hours", IntegerParameter.create().setDescription("With stay: how many game hours (1 to 24; 24 if left out)"), false);
                    root.addProperties("look_around", BoolParameter.create().setDescription(
                            "true: when you get there, look all round and tell your master what you saw (\"go and check if it's safe\")"), false);
                },
                GoArgs.CODEC, (a, maid) -> goTo(maid, a.name(), a.then(), a.hours(), a.lookAround())));
        register.register(simple("look_around", "maidbrain.world.tool.look_around", """
                        Look all round where you are and say what you actually see: people, animals, monsters and things on the \
                        ground, with how far and which way. Only what's in sight: not behind walls, not in the dark beyond a few \
                        blocks, not small things far off; things at the edge of your view you only notice, without making out \
                        what they are. Trust this over the game's list of nearby creatures (query_game_context), which also names \
                        things you can't see.""",
                (root, maid) -> {},
                NoArgs.CODEC, (a, maid) -> lookAroundNow(maid)));
        register.register(simple("cancel_errand", "maidbrain.world.tool.cancel", """
                        Stop your errand at once (when your master calls you back or changes their mind). which = "all" \
                        (default): this errand and any waiting after it, and you go back to your usual ways (following your \
                        master, or your home area); which = "current": only this one, and the next waiting one starts. Your \
                        routine task (Task: Routine) needs no stopping for an errand: any errand you start pauses it by itself, \
                        and it picks up where it was afterwards (stopping it here only pauses it the same way). which = \
                        "routine": stop your routine for good, your task becomes Idle: only when your master tells you to stop \
                        your routine or stop working.""",
                (root, maid) -> {
                    StringParameter which = StringParameter.create().setDescription(
                            "all (default): this one and those waiting; current: only this one; routine: your routine task, for good");
                    which.addEnumValues("all", "current", "routine");
                    root.addProperties("which", which, false);
                }, CancelArgs.CODEC, (a, maid) -> cancel(maid, a.which())));
        register.register(simple("inventory_list", "maidbrain.world.tool.inventory", """
                        List what you carry (bag, backpacks, hands) and wear, with counts and item ids. Use it before saying \
                        what you have, or before give_item when unsure of a name.""",
                (root, maid) -> {}, NoArgs.CODEC, (a, maid) -> MaidItems.list(maid)));
        register.register(simple(GIVE, "maidbrain.world.tool.give", """
                        Hand your master items you carry, when asked: straight into your master's inventory (what doesn't fit \
                        drops at their feet). If your master is more than a few steps away, you walk over first (an errand) and then \
                        come back if you keep a home area. Several kinds at once: list them all in "items", in one call. Name each \
                        item as your master did, or by its id; count 0 or left out: all of it. What you don't have (or not enough \
                        of) you're told, so you can tell your master; the rest you bring. For things you don't carry but your household \
                        keeps in its containers, use fetch_items.""",
                (root, maid) -> {
                    ObjectParameter one = ObjectParameter.create();
                    one.addProperties("item", StringParameter.create().setDescription("What to give, e.g. \"bread\", \"iron ingots\" or \"minecraft:torch\""));
                    one.addProperties("count", IntegerParameter.create().setDescription("How many; 0 or leave out for all you have"), false);
                    root.addProperties("items", ArrayParameter.create().setItems(one).setDescription("The items to hand over, one entry per kind"), false);
                    root.addProperties("item", StringParameter.create().setDescription("Or, for a single kind: what to give"), false);
                    root.addProperties("count", IntegerParameter.create().setDescription("With item: how many; 0 or leave out for all you have"), false);
                },
                GiveArgs.CODEC, (a, maid) -> give(maid, a.wants())));
        register.register(simple(FETCH, "maidbrain.world.tool.fetch", """
                        Fetch things from the containers (chests, barrels and the like) at one of your household's named places, \
                        as an errand: you walk there, look through the containers, take what's asked, and then: to = "master" \
                        (default): bring it to your master and hand it over; to = "keep": keep it yourself; to = the name of \
                        another place: put it into the containers there ("bring 10 iron from the storeroom to the forge"). Then you \
                        come back. Name each item as your master did, or by its id; count 0 or left out: all there is (as much as \
                        your bag holds). You find out what's really there when you look; your master hears what you brought and \
                        what wasn't there. If you've looked in there before, you're told what you saw then. Errands line up \
                        (see go_to_place): for several steps, make all the calls now, in order.""",
                (root, maid) -> {
                    root.addProperties("from", StringParameter.create().setDescription("The place to fetch from, as in your household's list"));
                    root.addProperties("items", ArrayParameter.create().setItems(itemParam("What to fetch, e.g. \"bread\", \"iron ingots\" or \"minecraft:torch\""))
                            .setDescription("The items, one entry per kind"), false);
                    root.addProperties("item", StringParameter.create().setDescription("Or, for a single kind: what to fetch"), false);
                    root.addProperties("count", IntegerParameter.create().setDescription("With item: how many; 0 or leave out for all there is"), false);
                    root.addProperties("to", StringParameter.create().setDescription("master (default), keep, or another place's name"), false);
                },
                FetchArgs.CODEC, (a, maid) -> fetch(maid, a.from(), a.wants(), a.to())));
        register.register(simple(PUT, "maidbrain.world.tool.put", """
                        Put things you carry away into the containers at one of your household's named places, as an errand: you \
                        walk there, put each kind into a container that already holds that kind, the rest wherever there's room, \
                        then come back. Name the items (count 0 or left out: all you have of it), or everything = true for all in \
                        your bag and backpacks except food (you keep food to eat) and what's in your hands. Errands line up \
                        (see go_to_place): for several steps, make all the calls now, in order.""",
                (root, maid) -> {
                    root.addProperties("place", StringParameter.create().setDescription("The place, as in your household's list"));
                    root.addProperties("items", ArrayParameter.create().setItems(itemParam("What to put away, as you carry it"))
                            .setDescription("The items, one entry per kind"), false);
                    root.addProperties("everything", BoolParameter.create().setDescription("true: everything in your bag and backpacks but food"), false);
                },
                PutArgs.CODEC, (a, maid) -> putAway(maid, a.place(), a.items(), a.everything())));
        register.register(simple(LOOK, "maidbrain.world.tool.look", """
                        Go to one of your household's named places, look into every container there, and come back; your master \
                        hears what you found, and you remember it (place_contents). Use it when your master asks what's in a place, \
                        or before fetching from a place you've never looked into when you're unsure what's there. Errands line \
                        up (see go_to_place): for several steps, make all the calls now, in order.""",
                (root, maid) -> root.addProperties("place", StringParameter.create().setDescription("The place, as in your household's list")),
                PlaceArgs.CODEC, (a, maid) -> lookIn(maid, a.place())));
        register.register(simple("place_contents", "maidbrain.world.tool.contents", """
                        What you saw in the containers at one of your household's places when you last looked into them (with \
                        when: it may have changed since). Answers at once, without walking.""",
                (root, maid) -> root.addProperties("place", StringParameter.create().setDescription("The place, as in your household's list")),
                PlaceArgs.CODEC, (a, maid) -> contents(maid, a.place())));
        if (local.maidbrain.senses.BlockSight.enabled()) register.register(simple("recall_seen", "maidbrain.world.tool.recall_seen", """
                        What you remember seeing with your own eyes, without looking again: chests and other containers, doors \
                        (open or shut), beds, crops (ripe or not), lights, fire, infection, machines, ores and such, each with \
                        where it is and when you last saw it; and the creatures you saw in the last few minutes (where you last \
                        saw them, what they were doing). For "where did you see a furnace?", "is the wheat ripe?", "is the \
                        bunker door shut?", "where did you see the Ogre?". Whenever you're asked whether you remember seeing \
                        something, ask this: what you saw is kept here, not in your chat memory. It's how it was when you saw \
                        it, so it may have changed since; to know how it is now, look (look_around) if it's near, or go and \
                        look (check_seen). What's inside containers is place_contents.""",
                (root, maid) -> {
                    root.addProperties("what", StringParameter.create().setDescription(
                            "What to recall, in a word or two: a block (\"furnace\", \"wheat\", \"iron door\") or a kind (\"doors\", \"crops\", "
                                    + "\"lights\", \"containers\", \"dangers\"); leave it out for a summary of what you remember"), false);
                    root.addProperties("place", StringParameter.create().setDescription(
                            "Only what's at this household place (as in your household's list), when your master names one"), false);
                },
                RecallArgs.CODEC, (a, maid) -> recallSeen(maid, a.what(), a.place())));
        register.register(simple(LEAD, "maidbrain.world.tool.lead_to", """
                        Lead your master somewhere, as an errand: you walk ahead at their pace, wait when they fall behind, and \
                        they hear when you're there. Use it when your master asks you to show them or take them somewhere ("show \
                        me", "lead the way", "take me to the bandit camp"); tell them to follow you. Where: a household place, \
                        something you remember seeing ("the infested patch"), or coordinates. Your master must be near you to \
                        start. If they stop following (far behind for a minute), you stop. then: follow (you stay with your \
                        master; the default when you follow them), stay (you stay there a while), return (you go back home; \
                        the default when you keep a home area).""",
                (root, maid) -> {
                    root.addProperties("where", StringParameter.create().setDescription(
                            "Where to: a household place, something you remember seeing (\"the infested patch\"), or coordinates \"x y z\""));
                    StringParameter then = StringParameter.create().setDescription(
                            "follow: stay with your master after; stay: stay there a while; return: go back (home, if you keep a home area)");
                    then.addEnumValues("follow", "stay", "return");
                    root.addProperties("then", then, false);
                    root.addProperties("hours", IntegerParameter.create().setDescription("With stay: how many game hours (1 if left out)"), false);
                },
                LeadArgs.CODEC, (a, maid) -> leadTo(maid, a.where(), a.then(), a.hours())));
        if (local.maidbrain.senses.BlockSight.enabled()) register.register(simple(CHECK, "maidbrain.world.tool.check_seen", """
                        Go and look at something you remember seeing, to see how it is now, then come back. Your master hears \
                        at once what you found there, compared with how you remembered it ("the bunker door is shut now; it was \
                        open this morning"). Use it when it matters now and what you remember is old or missing (recall_seen \
                        says when you last saw it); not for what you can see from where you are (look_around). Without a place, \
                        you go to the nearest one you remember; with a place, you look for it there. It's an errand: errands \
                        line up (see go_to_place).""",
                (root, maid) -> {
                    root.addProperties("what", StringParameter.create().setDescription(
                            "What to check on, in a word or two: a block (\"door\", \"wheat\", \"iron door\") or a kind (\"crops\", \"lights\")"));
                    root.addProperties("place", StringParameter.create().setDescription(
                            "Where to look for it: a household place, coordinates \"x y z\", or \"here\"; leave it out to go to the one you remember"), false);
                },
                CheckArgs.CODEC, (a, maid) -> checkSeen(maid, a.what(), a.place())));
        register.register(simple(COME, "maidbrain.world.tool.come", """
                        Come to your master on foot, when they call you ("come here", "come with me"), as an errand. If you \
                        keep a home area: then = "stay" (default): stay near your master for "hours" game hours (2 if left out), \
                        walking along, then go back home (you don't fight meanwhile); then = "follow": follow your master from \
                        now on, leaving your home area (as your master's Follow button does; for "come with me"). If you follow \
                        your master anyway, you just come back to them. If you're on an errand, this waits its turn: stop the \
                        errand first (cancel_errand) if your master wants you now. Your routine task (Task: Routine) is the \
                        exception: it pauses for this by itself and picks up afterwards, so don't stop it.""",
                (root, maid) -> {
                    StringParameter then = StringParameter.create().setDescription("stay (default): stay near your master a while, then go home; follow: follow from now on");
                    then.addEnumValues("stay", "follow");
                    root.addProperties("then", then, false);
                    root.addProperties("hours", IntegerParameter.create().setDescription("With stay: how many game hours (1 to 24; 2 if left out)"), false);
                },
                ComeArgs.CODEC, (a, maid) -> comeHere(maid, a.then(), a.hours())));
        register.register(simple("get_off", "maidbrain.world.tool.get_off", """
                        Get off what you're riding (a boat, a minecart, a horse, a seat), when your master asks you to or wants \
                        you to go somewhere. You stay on while it's moving, where you'd drop more than three blocks, or above \
                        lava, and you're told why. From TLM's chairs and seats you just get up.""",
                (root, maid) -> {},
                NoArgs.CODEC, (a, maid) -> Riding.getOff(maid)));
    }

    static ObjectParameter itemParam(String what) {
        ObjectParameter one = ObjectParameter.create();
        one.addProperties("item", StringParameter.create().setDescription(what));
        one.addProperties("count", IntegerParameter.create().setDescription("How many; 0 or leave out for all"), false);
        return one;
    }

    // --- places ---------------------------------------------------------------------------------------------------------

    public static String mark(EntityMaid maid, String name, String at, String note) {
        return mark(maid, name, at, note, false, "", 0);
    }

    /**
     * 0.21.5: {@code mine}: her own idea (a place of hers, temporary unless she says otherwise); {@code keep}: permanent,
     * days ({@code days}, 3 if 0), until_gone (until what it marks is gone: {@code at} must be something she remembers).
     * Her own places never replace the household's others or the map's.
     */
    public static String mark(EntityMaid maid, String name, String at, String note, boolean mine, String keep, int days) {
        return mark(maid, name, at, note, mine, keep, days, "");
    }

    /** 0.21.5: {@code run}: a routine run's id: keep = "run" makes the place that run's; a routine never changes a place for good. */
    public static String mark(EntityMaid maid, String name, String at, String note, boolean mine, String keep, int days, String run) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return "You have no master to keep places for.";
        String n = Journal.clean(name, Places.MAX_NAME).trim();
        if (Places.key(n).isEmpty()) return "Not marked: the name was empty.";
        String a = at == null ? "" : at.trim();
        String al = a.toLowerCase(java.util.Locale.ROOT);
        String dim = maid.level().dimension().location().toString();
        BlockPos pos;
        String where;
        String seenQuery = "";
        Where.Spot spot = null;
        if (al.isEmpty() || al.equals("master") || al.equals("your master") || al.equals("where your master stands")) {
            LivingEntity master = Errands.masterOf.apply(maid);
            boolean atMaster = master != null && master.level() == maid.level();
            pos = atMaster ? master.blockPosition() : maid.blockPosition();
            where = atMaster ? "where your master stands" : "where you stand";
        } else if (al.equals("here") || al.equals("me") || al.equals("where i stand") || al.equals("where i am")) {
            pos = maid.blockPosition();
            where = "where you stand";
        } else {
            Where.Result r = Where.resolve(maid, a);
            if (r.spot() == null) return "Not marked: " + r.why();
            Where.Spot sp = r.spot();
            spot = sp;
            if (!sp.place().dim().equals(dim)) return "Not marked: " + sp.place().name() + " is in another dimension (" + sp.place().dim() + ").";
            pos = sp.place().pos();
            where = sp.kind() == Where.Kind.REMEMBERED ? "at " + sp.place().name() : sp.kind() == Where.Kind.COORDS ? "at the spot" : "at " + sp.place().name();
            if (sp.kind() == Where.Kind.REMEMBERED) seenQuery = sp.query();
        }
        String k = keep == null ? "" : keep.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
        Places places = Places.get(server);
        Places.Place same = places.markedExact(owner, n);
        String me = maid.getUUID().toString();
        if (k.isEmpty() && days <= 0 && (run == null || run.isEmpty()) && same != null && (a.isEmpty() || sameThing(spot, same, dim, pos))) {
            return alreadyMarked(maid, server, same); // 0.21.9, the user's choice: an already marked place is only said to be so
        }
        if (mine && same == null && (run == null || run.isEmpty())) { // 0.22.2: her own idea, at a spot a place already marks
            Places.Place there = placeAt(server, owner, dim, pos, FROM_DIARY.equals(note) ? null : n);
            if (there != null) return alreadyMarked(maid, server, there);
        }
        if (a.isEmpty() && same != null && same.dim().equals(dim) && (run == null || run.isEmpty())) { // 0.21.9: moved only by an at given
            pos = same.pos();
            where = "where it is";
        }
        if ((note == null || note.isBlank()) && same != null && (run == null || run.isEmpty())) note = same.note();
        long keptTime = 0;
        if (k.isEmpty() && days <= 0 && mine && (run == null || run.isEmpty()) && same != null && same.terms().own() && same.terms().maker().equals(me)) {
            // 0.21.8: marking her own place again without saying how long keeps how long it lasts
            Places.Terms t = same.terms();
            if (!t.untilGone().isEmpty() && remembersNear(maid, t.untilGone(), dim, pos)) {
                k = "until_gone";
                seenQuery = t.untilGone();
            } else if (t.untilTime() > server.overworld().getDayTime()) {
                k = "days";
                keptTime = t.untilTime();
            }
        }
        if (k.isEmpty()) k = mine ? "days" : "permanent";
        long untilTime = 0;
        String untilGone = "";
        int d = days <= 0 ? 3 : Math.min(30, days);
        String forRun = "";
        switch (k) {
            case "run", "this_run" -> {
                if (run == null || run.isEmpty()) return "Not marked: \"for this run\" is only for a routine's Mark place.";
                forRun = run;
            }
            case "days", "temporary" -> untilTime = keptTime > 0 && days <= 0 ? keptTime : server.overworld().getDayTime() + d * 24000L;
            case "until_gone", "gone" -> {
                if (seenQuery.isEmpty()) seenQuery = goneQuery(maid, a, spot, dim, pos);
                if (seenQuery.isEmpty() && spot != null && spot.kind() == Where.Kind.PLACE) return "Not marked: you don't remember seeing \"" + a
                        + "\" at " + spot.place().name() + ", so there's nothing there for the place to wait on. For until_gone, at = what you saw "
                        + "there (\"the infested patch\", \"mycelium\"); or keep = days.";
                if (seenQuery.isEmpty()) return "Not marked: until_gone needs at = something you remember seeing (\"the infested patch\"), "
                        + "so the place can go when that's gone.";
                untilGone = seenQuery;
            }
            default -> k = "permanent";
        }
        if (mine) {
            if (same != null && !(same.terms().own() && same.terms().maker().equals(me))) {
                return "Not marked: \"" + same.name() + "\" is one of your household's places (marked by " + same.markedBy()
                        + "). Pick another name for yours, or ask your master.";
            }
            if (same == null && places.onMapExact(owner, n)) {
                return "Not marked: \"" + n + "\" is a waypoint on your master's map. Pick another name for yours.";
            }
        }
        if (run != null && !run.isEmpty()) {
            if (same != null && same.terms().permanent()) return "Not marked: \"" + same.name() + "\" is a household place for good (a routine doesn't change those).";
            if (same == null && places.onMapExact(owner, n)) return "Not marked: \"" + n + "\" is a waypoint on your master's map.";
        }
        String dropped = "";
        if (mine && same == null) {
            List<Places.Place> own = places.own(owner);
            if (own.size() >= Places.MAX_OWN) {
                Places.Place oldest = own.stream().filter(p -> !p.terms().permanent()).findFirst().orElse(null);
                if (oldest == null) return "Not marked: your household's maids already keep " + Places.MAX_OWN + " places of their own for good. "
                        + "Forget one first (place_forget).";
                places.remove(owner, oldest.name());
                dropped = " To make room, \"" + oldest.name() + "\" (the oldest of the maids' own places) is forgotten.";
            }
        }
        Places.Terms terms = new Places.Terms(mine, me, untilTime, untilGone, forRun);
        Places.Place old;
        try {
            old = places.mark(owner, new Places.Place(n, dim, pos, Journal.clean(note == null ? "" : note, Places.MAX_NOTE), maid.getName().getString(),
                    Journal.today(server), terms));
        } catch (IllegalStateException full) {
            return "Not marked: your household already has " + Places.MAX_PER_OWNER + " places. Forget some first (place_forget).";
        }
        String lasts = lasts(server, terms);
        if (MaidBrainConfig.JOURNAL.get() && (run == null || run.isEmpty())) { // a routine's marks aren't journal news
            Journal.add(maid, "told", Journal.SELF, (mine ? "Marked a place of my own: " : "Named a place for the household: ") + n + " (" + coords(pos) + ")"
                    + (lasts.isEmpty() ? "" : ", " + lasts) + (note == null || note.isBlank() ? "" : ", " + Journal.clean(note, 100)), 2, false);
        }
        String moved = old == null ? "" : old.pos().equals(pos) && old.dim().equals(dim)
                ? " Before, it was " + (!old.terms().own() ? "the household's" : old.markedBy() + "'s own") + ", "
                        + (lasts(server, old.terms()).isEmpty() ? "for good" : lasts(server, old.terms())) + "." // 0.21.9: same spot, new terms
                : " It replaces the old spot (" + coords(old.pos()) + (old.dim().equals(dim) ? "" : " in " + old.dim()) + ", marked by " + old.markedBy() + ").";
        return "Marked \"" + n + "\" " + where + " (" + coords(pos) + ")" + (mine ? " as a place of your own" : "") + (lasts.isEmpty() ? "" : ", " + lasts)
                + "." + moved + dropped;
    }

    /** 0.22.2: within this of a place (blocks), a spot is that place's. */
    static final int SAME_SPOT = 2;

    /** 0.22.2: the note her diary gives the places it names. */
    public static final String FROM_DIARY = "from my diary";

    /**
     * 0.22.2: a place (the household's, hers or another maid's, or one on the map) marking this spot already, by a name like
     * {@code like} (one holds the other, as "forget" matches them), or by any name when {@code like} is null (her diary's
     * places: it names what she wrote about, and a place there already is the one). Her diary had marked (34, 62, 17) a
     * second time as "infested patch near storage" next to her own "infested patch near storage room" (2026-11-28), and
     * "forget" then had two to choose from. A different name at the spot stays her choice ("creeper hole" at the porch).
     */
    @Nullable
    static Places.Place placeAt(MinecraftServer server, UUID owner, String dim, BlockPos pos, @Nullable String like) {
        List<Places.Place> all = new ArrayList<>(Places.get(server).all(owner));
        try {
            all.addAll(MapWaypoints.places(server, owner));
        } catch (RuntimeException ignored) { // the map's waypoints not readable: the saved places only
        }
        String k = like == null ? null : Places.key(like);
        for (Places.Place p : all) {
            if (!p.dim().equals(dim) || p.pos().distSqr(pos) > (double) SAME_SPOT * SAME_SPOT) continue;
            String pk = Places.key(p.name());
            if (k == null || !k.isEmpty() && !pk.isEmpty() && (pk.contains(k) || k.contains(pk))) return p;
        }
        return null;
    }

    /** 0.21.9: whether {@code at} names the place itself, or something she remembers where it is (what it marks). */
    static boolean sameThing(@Nullable Where.Spot sp, Places.Place p, String dim, BlockPos pos) {
        if (sp == null) return false; // master, here: a spot of its own, given on purpose
        if (sp.kind() == Where.Kind.PLACE) return sp.place().name().equalsIgnoreCase(p.name()) && sp.place().dim().equals(p.dim());
        return sp.kind() == Where.Kind.REMEMBERED && p.dim().equals(dim) && pos.distSqr(p.pos()) <= (double) Places.GONE_RADIUS * Places.GONE_RADIUS;
    }

    /** 0.21.9: "Already marked: …" where it is, whose, until when; nothing changed. */
    static String alreadyMarked(EntityMaid maid, MinecraftServer server, Places.Place p) {
        String whose = !p.terms().own() ? "your household's" : p.terms().maker().equals(maid.getUUID().toString()) ? "your own" : p.markedBy() + "'s own";
        String l = lasts(server, p.terms());
        String dim = maid.level().dimension().location().toString();
        return "Already marked: \"" + p.name() + "\" at " + coords(p.pos()) + (p.dim().equals(dim) ? "" : " in " + p.dim()) + ", " + whose
                + " (marked by " + p.markedBy() + " on day " + p.day() + "), " + (l.isEmpty() ? "for good" : l) + ". Nothing changed. To move it, "
                + "give at; to change how long it stays, give keep.";
    }

    /**
     * 0.21.8: what an until_gone place marked at a household place waits on: that place's own (an infection place's
     * "infested"), else what {@code at} says (\"the infested patch\" names the infection place, so it resolves as the place),
     * whichever she remembers there; "" if neither.
     */
    static String goneQuery(EntityMaid maid, String at, @Nullable Where.Spot sp, String dim, BlockPos pos) {
        if (sp == null || sp.kind() != Where.Kind.PLACE) return "";
        String own = sp.place().terms().untilGone();
        if (!own.isEmpty() && remembersNear(maid, own, dim, pos)) return own;
        return !at.isEmpty() && remembersNear(maid, at, dim, pos) ? at : "";
    }

    /** Whether she remembers something {@code q} names near {@code pos}: what keeps an until-gone place (see PlaceSweep). */
    static boolean remembersNear(EntityMaid maid, String q, String dim, BlockPos pos) {
        return !local.maidbrain.senses.Recall.near(maid, q.trim().toLowerCase(java.util.Locale.ROOT), dim, net.minecraft.world.phys.Vec3.atCenterOf(pos),
                Places.GONE_RADIUS, 1).isEmpty();
    }

    /** "for 3 days (until day 53)", "until it's gone (the infested patch)", "for this routine run", "" for good. */
    static String lasts(MinecraftServer server, Places.Terms t) {
        if (!t.run().isEmpty()) return "for this run of the routine";
        if (!t.untilGone().isEmpty()) return "until it's gone (" + t.untilGone() + ")";
        if (t.untilTime() > 0) {
            long left = t.untilTime() - server.overworld().getDayTime();
            long days = Math.max(0, Math.round(left / 24000.0));
            String span = left < 24000 ? "for less than a day more" : "for " + days + (days == 1 ? " more day" : " more days");
            return span + " (until day " + Journal.day(t.untilTime()) + ", " + Journal.clock(t.untilTime()) + ")";
        }
        return "";
    }

    /**
     * One place as place_list says it: "storeroom: 34 blocks north-east (12, 64, -30); flour; you looked into 2 containers
     * there on day 5; marked by Bob on day 3". 0.24.3: also for journal_search, when she's asked about a place.
     */
    public static String placeLine(EntityMaid maid, Places.Place p) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        String dim = maid.level().dimension().location().toString();
        StringBuilder sb = new StringBuilder(p.name()).append(": ").append(Places.whereFrom(p, dim, maid.blockPosition())).append(" (").append(coords(p.pos())).append(')');
        if (!p.note().isEmpty()) sb.append("; ").append(p.note());
        List<ContainerMemory.Seen> seen = ContainerMemory.at(maid, p);
        if (!seen.isEmpty()) sb.append("; you looked into ").append(seen.size()).append(seen.size() == 1 ? " container" : " containers").append(" there on ")
                .append(ContainerMemory.when(maid, seen));
        if (server == null || owner == null) return sb.toString();
        if (Places.get(server).isSafe(owner, p)) sb.append("; a safe place");
        if (MapWaypoints.fromMap(p)) sb.append("; from your master's map");
        else if (p.terms().own()) {
            String l = lasts(server, p.terms());
            sb.append(p.terms().maker().equals(maid.getUUID().toString()) ? "; your own" : "; " + p.markedBy() + "'s own").append(" (marked on day ").append(p.day())
                    .append(l.isEmpty() ? ", for good" : ", " + l).append(')');
        } else {
            String l = lasts(server, p.terms());
            sb.append("; marked by ").append(p.markedBy()).append(" on day ").append(p.day()).append(l.isEmpty() ? "" : ", " + l);
        }
        return sb.toString();
    }

    public static String list(EntityMaid maid) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return "You have no master, so no household places.";
        List<Places.Place> all = sorted(maid, Places.get(server).all(owner));
        if (all.isEmpty()) return "Your household hasn't named any places yet. When your master names one, mark it with place_mark.";
        StringBuilder sb = new StringBuilder("Your household's places (" + all.size() + "), nearest first:");
        for (Places.Place p : all.subList(0, Math.min(LIST_LIMIT, all.size()))) sb.append("\n- ").append(placeLine(maid, p));
        if (all.size() > LIST_LIMIT) sb.append("\n(and ").append(all.size() - LIST_LIMIT).append(" more, farther away)");
        return sb.toString();
    }

    public static String forget(EntityMaid maid, String name) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return "You have no master, so no household places.";
        Places places = Places.get(server);
        Places.Place p = places.forget(owner, name);
        if (p == null) {
            Places.Place onMap = places.find(owner, name);
            if (onMap != null && MapWaypoints.fromMap(onMap)) {
                return "\"" + onMap.name() + "\" is a waypoint on your master's map: it goes when your master removes it there (or marks a household "
                        + "place by that name, which then counts instead).";
            }
            return notFound(places, owner, name);
        }
        return "Forgot \"" + p.name() + "\" (" + coords(p.pos()) + ").";
    }

    /** 0.14.0: a place made safe or not. */
    public static String safe(EntityMaid maid, String name, boolean safe) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return "You have no master, so no household places.";
        Places places = Places.get(server);
        Places.Place p = places.find(owner, name);
        if (p == null) return notFound(places, owner, name);
        boolean changed = places.setSafe(owner, p, safe);
        if (changed && MaidBrainConfig.JOURNAL.get()) {
            Journal.add(maid, "told", Journal.SELF, (safe ? "Made " + p.name() + " a safe place to fall back to" : p.name() + " is no longer a safe place"), 2, false);
        }
        List<String> all = places.safePlaces(owner).stream().map(Places.Place::name).toList();
        String now = all.isEmpty() ? " Your household has no safe place now: badly hurt, you'd fall back home (or to your master), else away from the danger."
                : " Your household's safe places: " + String.join(", ", all) + ".";
        if (!changed) return "\"" + p.name() + "\" already " + (safe ? "is" : "isn't") + " a safe place." + now;
        return (safe ? "\"" + p.name() + "\" is a safe place now: badly hurt or outmatched, you fall back there if it's the nearest."
                : "\"" + p.name() + "\" is no longer a safe place.") + now;
    }

    /** 0.14.0: her master told her to get to safety now. */
    public static String getToSafety(EntityMaid maid, String place) {
        String why = errandsWhyNot(maid);
        if (why != null) return why;
        if (!Safety.on()) return "Getting to safety is switched off in Maid Brain's settings.";
        if (Safety.retreating(maid)) return "You're already falling back: " + Errands.doingNow(maid) + "."; // 0.14.1: sitting, she gets up for it
        Places.Place p = null;
        if (place != null && !place.isBlank()) {
            p = findPlace(maid, place);
            if (p == null) return notFound(Places.get(maid.getServer()), maid.getOwnerUUID(), place);
        }
        return Safety.start(maid, null, p);
    }

    static String notFound(Places places, UUID owner, String name) {
        List<String> similar = places.similar(owner, name);
        if (similar.size() > 1) return "Which place? Several match \"" + name + "\": " + String.join(", ", similar) + ".";
        List<Places.Place> all = places.all(owner);
        if (all.isEmpty()) return "Your household hasn't named any places yet, so there's no \"" + name + "\".";
        return "No place called \"" + name + "\". Your household's places: " + String.join(", ", all.stream().map(Places.Place::name).limit(30).toList()) + ".";
    }

    /** Places nearest first; those in other dimensions last. */
    static List<Places.Place> sorted(EntityMaid maid, List<Places.Place> places) {
        String dim = maid.level().dimension().location().toString();
        BlockPos at = maid.blockPosition();
        List<Places.Place> out = new ArrayList<>(places);
        out.sort(Comparator.comparing((Places.Place p) -> !p.dim().equals(dim)).thenComparingDouble(p -> p.pos().distSqr(at)));
        return out;
    }

    // --- errands --------------------------------------------------------------------------------------------------------

    public static String goTo(EntityMaid maid, String name, String then, int hours) {
        return goTo(maid, name, then, hours, false);
    }

    public static String lookAroundNow(EntityMaid maid) {
        if (maid.isSleeping()) return "You're asleep, so you see nothing.";
        String creatures = local.maidbrain.senses.Sight.report(maid, local.maidbrain.senses.Sight.lookAround(maid));
        if (!local.maidbrain.senses.BlockSight.enabled()) return "You looked all round: " + creatures + ".";
        // 0.18.0: the blocks that matter, too (and into her memory)
        String blocks = local.maidbrain.senses.BlockWords.describe(maid, local.maidbrain.senses.BlockSight.lookAround(maid, true), 12);
        String place = local.maidbrain.senses.PlaceLook.of(maid).words(); // 0.19.0: what the place looks like
        return "You looked all round: " + creatures + ". Where you are: " + place + "."
                + (blocks.isEmpty() ? " No chests, doors, lights, crops or the like in sight." : " Around you: " + blocks + ".");
    }

    public static String goTo(EntityMaid maid, String name, String then, int hours, boolean look) {
        String why = errandsWhyNot(maid);
        if (why != null) return why;
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        Places places = Places.get(server);
        Where.Result wr = Where.resolve(maid, name); // 0.21.5: a place, here, something she remembers, coordinates
        if (wr.spot() == null) return wr.why();
        Places.Place p = wr.spot().place();
        int near = wr.spot().near();
        String dim = maid.level().dimension().location().toString();
        if (!p.dim().equals(dim)) return "\"" + p.name() + "\" is in " + p.dim() + " and you're in " + dim + "; you can't walk there.";
        String t = then == null ? "" : then.trim().toLowerCase(java.util.Locale.ROOT);
        boolean toMaster = t.equals("to_master") || t.equals("come_to_master") || t.equals("to_me");
        boolean stay = !toMaster && !t.equals("return");
        int h = Math.max(1, Math.min(MaidBrainConfig.ERRAND_STAY_HOURS.get(), hours <= 0 ? MaidBrainConfig.ERRAND_STAY_HOURS.get() : hours));
        long now = maid.level().getGameTime();
        List<Errand.Step> steps = new ArrayList<>();
        steps.add(near > 0 ? Errand.Step.goNear(p.dim(), p.pos(), p.name(), near) : Errand.Step.go(p.dim(), p.pos(), p.name()));
        if (look) steps.add(Errand.Step.lookAround(p.dim(), p.pos(), p.name()));
        if (stay) steps.add(Errand.Step.waitAt(p.dim(), p.pos(), p.name(), h));
        if (toMaster) { // 0.13.1: to her master, wherever they are; a home-area maid then stays near a little and goes home
            steps.add(Errand.Step.master());
            if (maid.isHomeModeEnable()) {
                steps.add(Errand.Step.accompany(TO_MASTER_HOURS));
                steps.add(Errand.Step.back());
            }
        } else {
            steps.add(Errand.Step.back());
        }
        String where = Places.whereFrom(p, dim, maid.blockPosition());
        Errand errand = new Errand(GO, p.name(), steps, now, maid.isHomeModeEnable());
        errand.toMaster = toMaster;
        Errands.Taken taken = Errands.submit(maid, errand);
        String back = maid.isHomeModeEnable() ? "home" : "to your master";
        String plan = (look ? "You'll look all round when you get there. " : "") + (toMaster ? "Then you'll come to your master, wherever they are by then, and tell them"
                + (maid.isHomeModeEnable() ? "; you stay near them a little, then go home." : ".")
                : stay ? "You'll stay there " + h + (h == 1 ? " hour" : " hours") + ", then come back " + back + "."
                : "You'll come back " + back + " once you're there.");
        return switch (taken.how()) {
            case REFUSED -> "You can't go: " + taken.detail() + ".";
            case QUEUED -> "You're busy with an errand now (" + you(taken.detail()) + "); going to " + p.name() + " (" + where + ") waits its turn ("
                    + ordinal(taken.position()) + " in line). " + plan;
            default -> "You're on your way to " + p.name() + " (" + where + "). " + plan + " Your master will hear when you arrive or if you can't get there.";
        };
    }

    /** "on her way to X" → "on your way to X": what she's doing, told to her. */
    static String you(String doing) {
        return doing.replace("her way", "your way").replace("her master", "your master");
    }

    static String ordinal(int n) {
        return n + (n % 100 >= 11 && n % 100 <= 13 ? "th" : switch (n % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        });
    }

    public static String cancel(EntityMaid maid) {
        return cancel(maid, "all");
    }

    /**
     * {@code which}: "all" (this one and those waiting), "current" (only this one; the next starts), or (0.17.3)
     * "routine" (her routine task, for good: her task becomes Idle). 0.17.3: her routine task as the errand only pauses,
     * as for an errand coming in (it skipped the step it was on before).
     */
    public static String cancel(EntityMaid maid, String which) {
        String w = which == null ? "" : which.trim().toLowerCase(java.util.Locale.ROOT);
        if (w.equals("routine")) {
            local.maidbrain.outcomes.Outcomes.endBy(maid, "her", "cancel_routine"); // 0.24.0
            String name = local.maidbrain.routines.Runner.stopForGood(maid);
            if (name == null) return "You aren't running a routine (your task isn't Routine), so there's none to stop.";
            String usual = "You're back to your usual ways (" + (maid.isHomeModeEnable() ? "your home area" : "following your master") + ").";
            return "You stopped your routine \"" + name + "\" for good: your task is Idle now; your master can set it again. " + usual;
        }
        Errand current = Errands.get(maid);
        if (current == null) return "You have no errand to stop.";
        if (local.maidbrain.routines.Runner.isTask(current)) {
            String name = local.maidbrain.routines.Runner.run(maid, current) == null ? current.what : local.maidbrain.routines.Runner.run(maid, current).name;
            local.maidbrain.routines.Runner.pausedByHer(maid, current);
            return "Your routine \"" + name + "\" (your task) is paused, not stopped: it picks up where it was by itself once you're "
                    + "free again (in about half a minute if nothing else comes up). There was no need to stop it: any errand you "
                    + "start pauses it by itself. To stop it for good, only when your master says so: which = \"routine\".";
        }
        boolean all = !"current".equals(w);
        String stopped = you(Errands.doingNow(maid)) + " (asked: " + current.what + ")";
        List<Errand> waiting = Errands.queue(maid);
        local.maidbrain.outcomes.Outcomes.endBy(maid, "her", "cancel_errand"); // 0.24.0
        Errands.cancel(maid, all);
        String usual = "You're back to your usual ways (" + (maid.isHomeModeEnable() ? "your home area" : "following your master") + ").";
        if (all) {
            return "You stopped: " + stopped + "." + (waiting.isEmpty() ? "" : " Also dropped what was waiting: "
                    + Errands.and(waiting.stream().map(Errands::summary).toList()) + ".") + " " + usual;
        }
        if (waiting.isEmpty()) return "You stopped: " + stopped + ". Nothing else was waiting. " + usual;
        return "You stopped: " + stopped + ". Next, as it was waiting: " + Errands.summary(waiting.getFirst())
                + (waiting.size() > 1 ? " (then " + (waiting.size() - 1) + " more)" : "") + ".";
    }

    /** One kind of item asked for: what (a name or an id) and how many (0 or less: all she has). */
    public record Want(String item, int count) {
        static final Codec<Want> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("item").forGetter(Want::item),
                Codec.INT.optionalFieldOf("count", 0).forGetter(Want::count)).apply(i, Want::new));
    }

    public static String give(EntityMaid maid, String item, int count) {
        return give(maid, List.of(new Want(item, count)));
    }

    /**
     * Hands her master what's asked: everything she has of it, with a note on what she hasn't (or not enough of). Right
     * there when her master is within reach, else as an errand (joining a hand-over trip she's on, or waiting its turn).
     */
    public static String give(EntityMaid maid, List<Want> wants) {
        LivingEntity owner = Errands.masterOf.apply(maid);
        if (!(owner instanceof Player player)) return "Your master isn't here to take anything.";
        if (wants.isEmpty()) return "Say what to give (items).";
        record Pick(MaidItems.Kind kind, int count) {}
        java.util.LinkedHashMap<String, Pick> picks = new java.util.LinkedHashMap<>();
        List<String> notes = new ArrayList<>();
        for (Want w : wants) {
            MaidItems.Match m = MaidItems.find(maid, w.item());
            if (m instanceof MaidItems.NotFound nf) {
                if (wants.size() == 1) return nf.why();
                notes.add(nf.brief());
                continue;
            }
            MaidItems.Kind k = ((MaidItems.Found) m).kind();
            String key = k.id() + "|" + k.name();
            int taken = picks.containsKey(key) ? picks.get(key).count() : 0, left = k.count() - taken;
            if (left <= 0) {
                notes.add("no more " + k.name() + " (all " + k.count() + " already in this hand-over)");
                continue;
            }
            int n = w.count() <= 0 ? left : Math.min(w.count(), left);
            if (w.count() > left) notes.add("only " + left + " " + k.name() + (taken > 0 ? " more" : "") + " (asked for " + w.count() + ")");
            picks.put(key, new Pick(k, taken + n));
        }
        String missing = notes.isEmpty() ? "" : " Not as asked: " + String.join("; ", notes) + ".";
        if (picks.isEmpty()) return "You can't hand over any of that:" + missing.substring(" Not as asked:".length());
        List<String> what = picks.values().stream().map(pk -> pk.count() + " " + pk.kind().name()).toList();
        if (player.level() == maid.level() && maid.distanceTo(player) <= HAND_REACH) {
            List<String> given = new ArrayList<>(), failed = new ArrayList<>();
            int dropped = 0;
            for (Pick pk : picks.values()) {
                MaidItems.Given g = MaidItems.giveTo(maid, player, pk.kind().id(), pk.kind().name(), pk.count());
                if (g.count() > 0) given.add(g.describe());
                if (g.count() < pk.count()) failed.add(pk.kind().name());
                dropped += g.dropped();
            }
            if (given.isEmpty()) return "You couldn't take " + Errands.and(failed) + " out of your things." + missing;
            return "You handed your master " + Errands.and(given) + (dropped > 0 ? "; " + dropped + " of it dropped at your master's feet (their inventory is full)" : "")
                    + "." + (failed.isEmpty() ? "" : " You couldn't take all of " + Errands.and(failed) + " out of your things.") + missing;
        }
        String why = errandsWhyNot(maid);
        if (why != null) return "Your master is too far away to hand it over, and " + Character.toLowerCase(why.charAt(0)) + why.substring(1) + missing;
        if (player.level() != maid.level()) return "Your master is in another dimension; you can't bring it there." + missing;
        List<Errand.Step> steps = new ArrayList<>();
        steps.add(Errand.Step.master());
        for (Pick pk : picks.values()) steps.add(Errand.Step.give(pk.kind().id(), pk.count(), pk.kind().name()));
        if (maid.isHomeModeEnable()) steps.add(Errand.Step.back());
        String all = Errands.and(what);
        Errands.Taken taken = Errands.submit(maid, new Errand(GIVE, String.join(", ", what), steps, maid.level().getGameTime(), maid.isHomeModeEnable()));
        long dist = Math.round(maid.distanceTo(player));
        return switch (taken.how()) {
            case REFUSED -> "You can't bring it: " + taken.detail() + "." + missing;
            case JOINED -> "You're already on your way to your master with a hand-over; " + all + " goes along (all of it now: " + taken.detail() + ")."
                    + missing;
            case QUEUED -> "You're busy with an errand now (" + you(taken.detail()) + "); bringing your master " + all + " waits its turn ("
                    + ordinal(taken.position()) + " in line)." + missing;
            default -> "Your master is " + dist + " blocks away; you're bringing your master " + all + (maid.isHomeModeEnable() ? ", then you'll go back home." : ".")
                    + " Your master will hear when it's done." + missing;
        };
    }

    // --- containers at places (0.10.0) ----------------------------------------------------------------------------------

    /** The place by name for an errand from here: the place, or why not (as the tool's answer). */
    private record Target(@Nullable Places.Place place, String why) {}

    private static Target target(EntityMaid maid, String name) {
        String why = errandsWhyNot(maid);
        if (why != null) return new Target(null, why);
        Places places = Places.get(maid.getServer());
        Places.Place p = findPlace(maid, name);
        if (p == null) return new Target(null, isHere(name) ? NO_HERE : notFound(places, maid.getOwnerUUID(), name));
        String dim = maid.level().dimension().location().toString();
        if (!p.dim().equals(dim)) return new Target(null, "\"" + p.name() + "\" is in " + p.dim() + " and you're in " + dim + "; you can't walk there.");
        return new Target(p, "");
    }

    /** "come back home" or "come back to your master". */
    private static String back(EntityMaid maid) {
        return maid.isHomeModeEnable() ? "home" : "to your master";
    }

    private static String taken(Errands.Taken t, String doing) {
        return switch (t.how()) {
            case REFUSED -> "You can't: " + t.detail() + ".";
            case QUEUED -> "You're busy with an errand now (" + you(t.detail()) + "); " + doing + " waits its turn (" + ordinal(t.position()) + " in line).";
            default -> "";
        };
    }

    /** How far her master may be from her for her to start leading them. */
    static final double LEAD_START = 24;

    /**
     * 0.21.5: lead her master to a place, something she remembers, or coordinates; then follow them (the default when
     * she follows), stay there {@code hours}, or go back (the default in her home area).
     */
    public static String leadTo(EntityMaid maid, String where, String then, int hours) {
        String why = errandsWhyNot(maid);
        if (why != null) return why;
        LivingEntity master = Errands.masterOf.apply(maid);
        if (master == null || master.level() != maid.level()) return "Your master isn't anywhere near (not online, or in another dimension), so there's no one to lead.";
        double md = maid.distanceTo(master);
        if (md > LEAD_START) return "Your master is " + Math.round(md) + " blocks from you; they need to be with you to be led (come to them first: "
                + "come_here), or tell them the way.";
        Where.Result wr = Where.resolve(maid, where);
        if (wr.spot() == null) return wr.why();
        if (wr.spot().kind() == Where.Kind.MASTER) return "That's where your master already is: nothing to lead them to.";
        Places.Place p = wr.spot().place();
        String dim = maid.level().dimension().location().toString();
        if (!p.dim().equals(dim)) return "\"" + p.name() + "\" is in " + p.dim() + " and you're in " + dim + "; you can't walk there.";
        String t = then == null ? "" : then.trim().toLowerCase(java.util.Locale.ROOT);
        if (!t.equals("follow") && !t.equals("stay") && !t.equals("return")) t = maid.isHomeModeEnable() ? "return" : "follow";
        int h = Math.max(1, Math.min(MaidBrainConfig.ERRAND_STAY_HOURS.get(), hours <= 0 ? 1 : hours));
        long now = maid.level().getGameTime();
        List<Errand.Step> steps = new ArrayList<>();
        steps.add(Errand.Step.lead(p.dim(), p.pos(), p.name(), Math.max(3, wr.spot().near())));
        switch (t) {
            case "stay" -> {
                steps.add(Errand.Step.waitAt(p.dim(), p.pos(), p.name(), h));
                steps.add(Errand.Step.back());
            }
            case "return" -> steps.add(Errand.Step.back());
            default -> {
                if (maid.isHomeModeEnable()) steps.add(Errand.Step.follow());
            }
        }
        Errand errand = new Errand(LEAD, p.name(), steps, now, maid.isHomeModeEnable());
        Errands.Taken tk = Errands.submit(maid, errand);
        String queued = taken(tk, "leading your master to " + p.name());
        if (!queued.isEmpty()) return queued;
        String dist = Places.whereFrom(p, dim, maid.blockPosition());
        String after = switch (t) {
            case "stay" -> "Then you'll stay there " + h + (h == 1 ? " hour" : " hours") + " and come back " + back(maid) + ".";
            case "return" -> "Then you'll go back " + back(maid) + ".";
            default -> "Then you'll stay with your master" + (maid.isHomeModeEnable() ? " (following them)." : ".");
        };
        return "You're leading your master to " + p.name() + " (" + dist + "). Tell them to follow you: you walk ahead, and wait when they fall "
                + "behind. They'll hear when you're there. " + after;
    }

    public static String fetch(EntityMaid maid, String from, List<Want> wants, String to) {
        Target t = target(maid, from);
        if (t.place() == null) return t.why();
        Places.Place p = t.place();
        if (wants.isEmpty()) return "Say what to fetch (items).";
        String deliver = "master";
        String toWords = "bring it to your master";
        String dest = to == null ? "" : to.trim();
        if (dest.equalsIgnoreCase("keep") || dest.equalsIgnoreCase("me") || dest.equalsIgnoreCase("yourself")) {
            deliver = "keep";
            toWords = "keep it";
        } else if (!dest.isEmpty() && !dest.equalsIgnoreCase("master") && !isHere(dest)) { // "here": to her master
            Places places = Places.get(maid.getServer());
            Places.Place q = places.find(maid.getOwnerUUID(), dest);
            if (q == null) return "Where to? " + notFound(places, maid.getOwnerUUID(), dest);
            if (!q.dim().equals(p.dim())) return "\"" + q.name() + "\" is in another dimension; you can't carry it there.";
            if (q.name().equals(p.name())) return "That's the same place; nothing to carry.";
            deliver = "place:" + q.name();
            toWords = "put it into the containers at " + q.name();
        } else {
            LivingEntity owner = Errands.masterOf.apply(maid);
            if (!(owner instanceof Player) || owner.level() != maid.level()) return "Your master isn't here to bring it to (to = \"keep\" to keep it yourself).";
        }
        List<ContainerMemory.Seen> seen = ContainerMemory.at(maid, p);
        List<ContainerMemory.Kind> known = ContainerMemory.totals(seen);
        List<Errand.Item> items = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        for (Want w : wants) {
            String q = MaidItems.norm(w.item());
            if (q.isEmpty()) continue;
            if (!known.isEmpty()) {
                int best = 0;
                java.util.LinkedHashMap<String, ContainerMemory.Kind> top = new java.util.LinkedHashMap<>();
                for (ContainerMemory.Kind k : known) {
                    var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(k.id()));
                    int sc = MaidItems.score(item, k.name(), q);
                    if (sc < 60) continue;
                    if (sc > best) {
                        best = sc;
                        top.clear();
                    }
                    if (sc == best) top.putIfAbsent(k.id(), k);
                }
                if (best < 90 && MaidItems.namesAnItem(w.item())) top.clear(); // 0.21.3: an item's exact name: not another item (below: that item)
                if (top.size() == 1) {
                    ContainerMemory.Kind k = top.values().iterator().next();
                    items.add(new Errand.Item(w.item(), k.id(), k.name(), w.count()));
                    continue;
                }
                if (top.size() > 1) {
                    notes.add("\"" + w.item().trim() + "\" could be " + Errands.or(top.values().stream().map(k -> k.name() + " [" + k.id() + "]").toList())
                            + " (as you saw there); left out: ask your master which");
                    continue;
                }
            }
            net.minecraft.world.item.Item it = MaidItems.resolveAny(w.item());
            if (it != null) {
                items.add(new Errand.Item(w.item(), net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it).toString(), it.getDescription().getString(), w.count()));
                if (!known.isEmpty()) notes.add("you saw no " + it.getDescription().getString() + " there last time (it may be there now)");
            } else {
                items.add(new Errand.Item(w.item(), "", "", w.count()));
            }
        }
        if (items.isEmpty()) return "Nothing to fetch: " + String.join("; ", notes) + ".";
        String what = String.join(", ", items.stream().map(Errand.Item::describe).toList());
        List<Errand.Step> steps = new ArrayList<>();
        steps.add(Errand.Step.go(p.dim(), p.pos(), p.name()));
        steps.add(Errand.Step.take(p.dim(), p.pos(), p.name(), items, deliver));
        steps.add(Errand.Step.back());
        Errands.Taken tk = Errands.submit(maid, new Errand(FETCH, what + " from " + p.name(), steps, maid.level().getGameTime(), maid.isHomeModeEnable()));
        String plan = "You'll look through the containers there for " + Errands.and(items.stream().map(Errand.Item::describe).toList()) + ", " + toWords
                + (deliver.equals("master") && !maid.isHomeModeEnable() ? "." : ", then come back " + back(maid) + ".");
        String memory = seen.isEmpty() ? " You haven't looked into the containers there before."
                : " When you last looked (" + ContainerMemory.when(maid, seen) + "), there was: " + ContainerMemory.list(known, 15) + ".";
        String n = notes.isEmpty() ? "" : " Note: " + String.join("; ", notes) + ".";
        String q = taken(tk, "fetching " + what + " from " + p.name());
        if (!q.isEmpty()) return tk.how() == Errands.How.REFUSED ? q : q + " " + plan + n;
        return "You're on your way to " + p.name() + " (" + Places.whereFrom(p, maid.level().dimension().location().toString(), maid.blockPosition()) + "). "
                + plan + memory + n + " Your master will hear what you found.";
    }

    public static String putAway(EntityMaid maid, String place, List<Want> wants, boolean everything) {
        Target t = target(maid, place);
        if (t.place() == null) return t.why();
        Places.Place p = t.place();
        List<Errand.Item> items = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        if (!everything) {
            if (wants.isEmpty()) return "Say what to put away (items), or everything = true.";
            for (Want w : wants) {
                MaidItems.Match m = MaidItems.find(maid, w.item());
                if (m instanceof MaidItems.NotFound nf) {
                    if (wants.size() == 1) return nf.why();
                    notes.add(nf.brief());
                    continue;
                }
                MaidItems.Kind k = ((MaidItems.Found) m).kind();
                if (k.where().stream().allMatch(x -> x.endsWith("hand"))) {
                    notes.add(k.name() + " is in your hands (you keep that)");
                    continue;
                }
                items.add(new Errand.Item(w.item(), k.id(), k.name(), w.count() <= 0 ? 0 : Math.min(w.count(), k.count())));
            }
            if (items.isEmpty()) return "Nothing to put away: " + String.join("; ", notes) + ".";
        }
        String what = everything ? "everything but food" : String.join(", ", items.stream().map(i -> i.count() > 0 ? i.count() + " " + i.name() : "all your " + i.name()).toList());
        List<Errand.Step> steps = new ArrayList<>();
        steps.add(Errand.Step.go(p.dim(), p.pos(), p.name()));
        steps.add(Errand.Step.store(p.dim(), p.pos(), p.name(), items, everything ? "all" : "listed"));
        steps.add(Errand.Step.back());
        Errands.Taken tk = Errands.submit(maid, new Errand(PUT, what + " at " + p.name(), steps, maid.level().getGameTime(), maid.isHomeModeEnable()));
        String n = notes.isEmpty() ? "" : " Not as asked: " + String.join("; ", notes) + ".";
        String q = taken(tk, "putting away " + what + " at " + p.name());
        if (!q.isEmpty()) return q + n;
        return "You're on your way to " + p.name() + " (" + Places.whereFrom(p, maid.level().dimension().location().toString(), maid.blockPosition())
                + ") to put away " + what + ", each kind where the same kind is, the rest wherever there's room; then you'll come back " + back(maid) + "." + n;
    }

    public static String lookIn(EntityMaid maid, String place) {
        Target t = target(maid, place);
        if (t.place() == null) return t.why();
        Places.Place p = t.place();
        List<Errand.Step> steps = List.of(Errand.Step.go(p.dim(), p.pos(), p.name()), Errand.Step.look(p.dim(), p.pos(), p.name()), Errand.Step.back());
        Errands.Taken tk = Errands.submit(maid, new Errand(LOOK, p.name(), steps, maid.level().getGameTime(), maid.isHomeModeEnable()));
        String q = taken(tk, "looking into the containers at " + p.name());
        if (!q.isEmpty()) return q;
        return "You're on your way to " + p.name() + " (" + Places.whereFrom(p, maid.level().dimension().location().toString(), maid.blockPosition())
                + ") to look into its containers; then you'll come back " + back(maid) + ". Your master will hear what you found.";
    }

    public static String contents(EntityMaid maid, String place) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return "You have no master, so no household places.";
        Places places = Places.get(server);
        Places.Place p = findPlace(maid, place);
        if (p == null) return isHere(place) ? NO_HERE : notFound(places, owner, place);
        List<ContainerMemory.Seen> seen = ContainerMemory.at(maid, p);
        String unopened = unopened(maid, p, seen);
        if (seen.isEmpty()) return "You haven't looked into any containers at " + p.name() + " yet." + unopened + " look_in goes and looks.";
        int free = seen.stream().mapToInt(ContainerMemory.Seen::free).sum();
        return "When you last looked (" + ContainerMemory.when(maid, seen) + "), the " + seen.size() + (seen.size() == 1 ? " container" : " containers") + " at "
                + p.name() + " held: " + ContainerMemory.list(ContainerMemory.totals(seen), 40) + ". Free slots then: " + free + ". It may have changed since."
                + unopened;
    }

    /** 0.19.0: the {@code recall_seen} tool: what she remembers seeing, of {@code what}, optionally at a household place. */
    public static String recallSeen(EntityMaid maid, String what, String place) {
        Places.Place p = null;
        if (place != null && !place.isBlank()) {
            if (maid.getServer() == null || maid.getOwnerUUID() == null) return "You have no master, so no household places.";
            p = findPlace(maid, place);
            if (p == null) return isHere(place) ? NO_HERE : notFound(Places.get(maid.getServer()), maid.getOwnerUUID(), place);
        }
        return local.maidbrain.senses.Recall.recall(maid, what, p);
    }

    /**
     * 0.19.1: the {@code check_seen} tool: an errand to go where she remembers {@code what} (or to the household place
     * {@code place}), look all round, and report how it is now against how she remembered it; then back.
     */
    public static String checkSeen(EntityMaid maid, String what, String place) {
        if (!local.maidbrain.senses.BlockSight.enabled()) return "You don't take in blocks with your own eyes (block sight is off in the config).";
        String q = what == null ? "" : what.trim();
        if (q.isEmpty()) return "Say what to check on (what): \"door\", \"wheat\" and the like.";
        String dim = maid.level().dimension().location().toString();
        BlockPos centre;
        int radius, within;
        String label;
        if (place != null && !place.isBlank()) {
            String why = errandsWhyNot(maid);
            if (why != null) return why;
            Where.Result wr = Where.resolve(maid, place); // 0.21.5: a place, here, coordinates, something she remembers
            if (wr.spot() == null) return wr.why();
            if (!wr.spot().place().dim().equals(dim)) return "\"" + wr.spot().place().name() + "\" is in " + wr.spot().place().dim() + " and you're in " + dim
                    + "; you can't walk there.";
            Target t = new Target(wr.spot().place(), "");
            centre = t.place().pos();
            radius = local.maidbrain.senses.BlockMemory.PLACE_RADIUS;
            within = 0;
            label = "the " + q + " at " + t.place().name();
        } else {
            String why = errandsWhyNot(maid);
            if (why != null) return why;
            local.maidbrain.senses.BlockMemory.Entry e = local.maidbrain.senses.Recall.target(maid, q);
            if (e == null) return "You don't remember seeing any \"" + q + "\" in this dimension, so you don't know where to look. Your master can name a "
                    + "place to check (check_seen with place), or look_around where you are.";
            centre = BlockPos.of(local.maidbrain.senses.Recall.nearestPos(e, maid.position()));
            radius = local.maidbrain.senses.Recall.CHECK_RADIUS;
            within = 4;
            label = local.maidbrain.senses.Recall.label(maid, e);
        }
        long now = maid.level().getGameTime();
        List<Errand.Step> steps = List.of(within > 0 ? Errand.Step.goNear(dim, centre, label, within) : Errand.Step.go(dim, centre, label),
                Errand.Step.lookAround(dim, centre, label), Errand.Step.back());
        Errand errand = new Errand(CHECK, label, steps, now, maid.isHomeModeEnable());
        errand.check = local.maidbrain.senses.Recall.snapshot(maid, q, dim, centre, radius);
        Errands.Taken tk = Errands.submit(maid, errand);
        String queued = taken(tk, "checking on " + label);
        if (!queued.isEmpty()) return queued;
        String where = Places.whereFrom(new Places.Place(label, dim, centre, "", "", 0), dim, maid.blockPosition());
        return "You're on your way to check on " + label + " (" + where + "). You'll look all round there and tell your master at once what "
                + "you see, against what you remembered; then you'll come back " + back(maid) + ".";
    }

    /**
     * 0.19.0: " You've also seen 3 containers there you haven't looked into: a Barrel, 2 Chests." — the containers her eyes
     * remember at the place (within the containers' reach of it) that her container memory doesn't have; "" if none.
     */
    static String unopened(EntityMaid maid, Places.Place p, List<ContainerMemory.Seen> opened) {
        if (!local.maidbrain.senses.BlockSight.enabled() || !maid.hasData(local.maidbrain.senses.BlockMemory.DATA.get())) return "";
        int r = MaidBrainConfig.CONTAINER_RADIUS.get(), h = MaidBrainConfig.CONTAINER_HEIGHT.get();
        java.util.Set<Long> known = new java.util.HashSet<>();
        for (ContainerMemory.Seen s : opened) {
            known.add(s.pos().asLong());
            if (s.other() != null) known.add(s.other().asLong()); // 0.26.7: a double chest she looked into, by either half
        }
        var server = maid.getServer();
        net.minecraft.world.level.Level level = server == null ? null : ErrandTickets.level(server, p.dim());
        java.util.Map<String, Integer> names = new java.util.LinkedHashMap<>();
        int n = 0;
        for (local.maidbrain.senses.BlockMemory.Entry e : local.maidbrain.senses.BlockMemory.of(maid).in(p.dim())) {
            if (e.kind != local.maidbrain.senses.Noticeable.Kind.CONTAINER || known.contains(e.pos)) continue;
            BlockPos q = e.blockPos();
            BlockPos other = ContainerMemory.partner(level, q);
            if (other != null && known.contains(other.asLong())) continue; // 0.26.7: one container, both halves (counted once)
            if (!ContainerMemory.reach(q, p.pos(), r, h) && !ContainerMemory.reach(other, p.pos(), r, h)) continue;
            known.add(e.pos);
            names.merge(e.name(), 1, Integer::sum);
            n++;
        }
        if (n == 0) return "";
        List<String> parts = new ArrayList<>();
        names.forEach((k, v) -> parts.add(v == 1 ? local.maidbrain.senses.BlockWords.withArticle(k) : v + " " + k));
        return " You've also seen " + (n == 1 ? "a container" : n + " containers") + " there you haven't looked into: " + Errands.and(parts) + ".";
    }

    public static String comeHere(EntityMaid maid, String then, int hours) {
        String why = errandsWhyNot(maid);
        if (why != null) return why;
        LivingEntity owner = Errands.masterOf.apply(maid);
        if (!(owner instanceof Player) || owner.level() != maid.level()) return "Your master isn't here (or is in another dimension); you can't walk to them.";
        long dist = Math.round(maid.distanceTo(owner));
        List<Errand.Step> steps = new ArrayList<>();
        steps.add(Errand.Step.master());
        String plan;
        if (!maid.isHomeModeEnable()) {
            if (Errands.get(maid) == null && dist <= 16) return "You're already following your master (" + dist + " blocks away).";
            plan = "you'll follow them as usual.";
        } else if ("follow".equalsIgnoreCase(then == null ? "" : then.trim())) {
            steps.add(Errand.Step.follow());
            plan = "then you'll follow them from now on (your home area is kept for later).";
        } else {
            int h = Math.max(1, Math.min(24, hours <= 0 ? 2 : hours));
            steps.add(Errand.Step.accompany(h));
            steps.add(Errand.Step.back());
            plan = "you'll stay near them " + h + (h == 1 ? " hour" : " hours") + ", then go back home.";
        }
        Errands.Taken tk = Errands.submit(maid, new Errand(COME, "your master", steps, maid.level().getGameTime(), maid.isHomeModeEnable()));
        String q = taken(tk, "coming to your master");
        if (!q.isEmpty()) return q + (tk.how() == Errands.How.QUEUED ? " If your master wants you now, stop it first (cancel_errand)." : "");
        return "You're coming to your master (" + dist + " blocks away); " + plan;
    }

    @Nullable
    static String errandsWhyNot(EntityMaid maid) {
        if (!MaidBrainConfig.ERRANDS.get()) return "Errands are switched off in Maid Brain's settings.";
        String why = ErrandSupport.whyNot();
        if (why != null) return "You can't run errands with this version of TLM (" + why + ").";
        if (maid.getServer() == null || maid.getOwnerUUID() == null) return "You have no master to run errands for.";
        if (!(maid.level() instanceof ServerLevel)) return "Not on a server.";
        return null;
    }

    public static String coords(BlockPos p) {
        return p.getX() + ", " + p.getY() + ", " + p.getZ();
    }

    // --- context --------------------------------------------------------------------------------------------------------

    /** "storeroom (34 blocks north-east), wheat farm (120 blocks south), ..." for her context. */
    public static String placesLine(EntityMaid maid, int max) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return "none";
        List<Places.Place> all = sorted(maid, Places.get(server).all(owner));
        if (all.isEmpty()) return "none named yet";
        String dim = maid.level().dimension().location().toString();
        List<String> parts = new ArrayList<>();
        for (Places.Place p : all.subList(0, Math.min(max, all.size()))) {
            parts.add(p.name() + " (" + (Places.get(server).isSafe(owner, p) ? "safe place, " : "") + (MapWaypoints.fromMap(p) ? "on the map, " : "")
                    + Places.whereFrom(p, dim, maid.blockPosition()) + ")");
        }
        String more = all.size() > max ? "; " + (all.size() - max) + " more (place_list)" : "";
        return String.join(", ", parts) + more;
    }

    // --- the tool plumbing --------------------------------------------------------------------------------------------

    public record NoArgs(String unused) {
        static final Codec<NoArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("unused", "").forGetter(NoArgs::unused)).apply(i, NoArgs::new));
    }

    public record NameArgs(String name) {
        static final Codec<NameArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(NameArgs::name)).apply(i, NameArgs::new));
    }

    public record MarkArgs(String name, String at, String note, boolean mine, String keep, int days) {
        static final Codec<MarkArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(MarkArgs::name),
                Codec.STRING.optionalFieldOf("at", "master").forGetter(MarkArgs::at),
                Codec.STRING.optionalFieldOf("note", "").forGetter(MarkArgs::note),
                Codec.BOOL.optionalFieldOf("mine", false).forGetter(MarkArgs::mine),
                Codec.STRING.optionalFieldOf("keep", "").forGetter(MarkArgs::keep),
                Codec.INT.optionalFieldOf("days", 0).forGetter(MarkArgs::days)).apply(i, MarkArgs::new));
    }

    public record GoArgs(String name, String then, int hours, boolean lookAround) {
        static final Codec<GoArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(GoArgs::name),
                Codec.STRING.optionalFieldOf("then", "stay").forGetter(GoArgs::then),
                Codec.INT.optionalFieldOf("hours", 0).forGetter(GoArgs::hours),
                Codec.BOOL.optionalFieldOf("look_around", false).forGetter(GoArgs::lookAround)).apply(i, GoArgs::new));
    }

    public record GiveArgs(List<Want> items, String item, int count) {
        static final Codec<GiveArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Want.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(GiveArgs::items),
                Codec.STRING.optionalFieldOf("item", "").forGetter(GiveArgs::item),
                Codec.INT.optionalFieldOf("count", 0).forGetter(GiveArgs::count)).apply(i, GiveArgs::new));

        /** The list, plus the single item when given that way too. */
        List<Want> wants() {
            List<Want> out = new ArrayList<>(items);
            if (!item.isBlank()) out.add(new Want(item, count));
            return out;
        }
    }

    public record FetchArgs(String from, List<Want> items, String item, int count, String to) {
        static final Codec<FetchArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("from").forGetter(FetchArgs::from),
                Want.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(FetchArgs::items),
                Codec.STRING.optionalFieldOf("item", "").forGetter(FetchArgs::item),
                Codec.INT.optionalFieldOf("count", 0).forGetter(FetchArgs::count),
                Codec.STRING.optionalFieldOf("to", "master").forGetter(FetchArgs::to)).apply(i, FetchArgs::new));

        List<Want> wants() {
            List<Want> out = new ArrayList<>(items);
            if (!item.isBlank()) out.add(new Want(item, count));
            return out;
        }
    }

    public record PutArgs(String place, List<Want> items, boolean everything) {
        static final Codec<PutArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("place").forGetter(PutArgs::place),
                Want.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(PutArgs::items),
                Codec.BOOL.optionalFieldOf("everything", false).forGetter(PutArgs::everything)).apply(i, PutArgs::new));
    }

    public record PlaceArgs(String place) {
        static final Codec<PlaceArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("place").forGetter(PlaceArgs::place)).apply(i, PlaceArgs::new));
    }

    public record RecallArgs(String what, String place) {
        static final Codec<RecallArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("what", "").forGetter(RecallArgs::what),
                Codec.STRING.optionalFieldOf("place", "").forGetter(RecallArgs::place)).apply(i, RecallArgs::new));
    }

    public record LeadArgs(String where, String then, int hours) {
        static final Codec<LeadArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("where").forGetter(LeadArgs::where),
                Codec.STRING.optionalFieldOf("then", "").forGetter(LeadArgs::then),
                Codec.INT.optionalFieldOf("hours", 0).forGetter(LeadArgs::hours)).apply(i, LeadArgs::new));
    }

    public record CheckArgs(String what, String place) {
        static final Codec<CheckArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("what").forGetter(CheckArgs::what),
                Codec.STRING.optionalFieldOf("place", "").forGetter(CheckArgs::place)).apply(i, CheckArgs::new));
    }

    public record ComeArgs(String then, int hours) {
        static final Codec<ComeArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("then", "stay").forGetter(ComeArgs::then),
                Codec.INT.optionalFieldOf("hours", 0).forGetter(ComeArgs::hours)).apply(i, ComeArgs::new));
    }

    public record SafeArgs(String name, boolean safe) {
        static final Codec<SafeArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(SafeArgs::name),
                Codec.BOOL.optionalFieldOf("safe", true).forGetter(SafeArgs::safe)).apply(i, SafeArgs::new));
    }

    public record SafetyArgs(String place) {
        static final Codec<SafetyArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("place", "").forGetter(SafetyArgs::place)).apply(i, SafetyArgs::new));
    }

    public record CancelArgs(String which) {
        static final Codec<CancelArgs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("which", "all").forGetter(CancelArgs::which)).apply(i, CancelArgs::new));
    }

    public interface Params {
        void add(ObjectParameter root, EntityMaid maid);
    }

    public interface Logic<A> {
        String run(A args, EntityMaid maid);
    }

    /** 0.13.1: "here" and its ways of saying it: where her master stands. */
    static final java.util.Set<String> HERE = java.util.Set.of("here", "over here", "right here", "back here", "where i am", "where i'm standing",
            "where i stand", "where my master is", "where your master is", "my master", "your master");
    static final String NO_HERE = "Your master isn't anywhere you could walk to (not online, or in another dimension), so there's no \"here\".";
    /** How long a home-area maid stays near her master after coming to them (game hours). */
    static final int TO_MASTER_HOURS = 1;

    public static boolean isHere(@Nullable String name) {
        return name != null && HERE.contains(name.trim().toLowerCase(java.util.Locale.ROOT));
    }

    /** A household place by name, or "here": the spot where her master stands now (fixed, not followed); null if neither. */
    @Nullable
    public static Places.Place findPlace(EntityMaid maid, String name) {
        if (isHere(name)) {
            net.minecraft.world.entity.LivingEntity m = Errands.masterOf.apply(maid);
            if (m == null || m.level() != maid.level()) return null;
            return new Places.Place("where your master stands", m.level().dimension().location().toString(), m.blockPosition(),
                    "where your master stood when asked", "", 0);
        }
        return Places.get(maid.getServer()).find(maid.getOwnerUUID(), name);
    }

    /** "12 blocks north-east of you, near Home": where her master is (0.13.1, for her context), so "here" can be placed. */
    public static String masterLine(EntityMaid maid) {
        net.minecraft.world.entity.LivingEntity m = Errands.masterOf.apply(maid);
        if (m == null) return "not around (not online)";
        if (m.level() != maid.level()) return "in " + m.level().dimension().location().toString().replace("minecraft:", "") + " (another dimension)";
        String dim = m.level().dimension().location().toString();
        Places.Place at = new Places.Place("your master", dim, m.blockPosition(), "", "", 0);
        String where = Places.whereFrom(at, maid.level().dimension().location().toString(), maid.blockPosition());
        String near = "";
        MinecraftServer server = maid.getServer();
        if (server != null && maid.getOwnerUUID() != null) {
            Places.Place best = null;
            double bestD = 24 * 24;
            for (Places.Place p : Places.get(server).all(maid.getOwnerUUID())) {
                if (!p.dim().equals(dim)) continue;
                double d = p.pos().distSqr(m.blockPosition());
                if (d < bestD) {
                    bestD = d;
                    best = p;
                }
            }
            if (best != null) near = ", near " + best.name();
        }
        String seen = local.maidbrain.senses.Tracks.glancesOn() && local.maidbrain.senses.BlockSight.enabled()
                ? local.maidbrain.senses.Tracks.masterSeen(maid, maid.level().getGameTime()) : ""; // 0.20.0
        return (where.startsWith("right here") ? "right by you" : where + " of you") + near + seen + " (\"here\" in what they say means there)";
    }

    /** 0.13.0: the id of the tool call being carried out (on the server thread), so an errand knows which call started it. */
    public static final ThreadLocal<String> CALL = new ThreadLocal<>();

    public static <A> ITool<A> simple(String id, String langKey, String summary, Params params, Codec<A> codec, Logic<A> logic) {
        return new ITool<>() {
            @Override public String id() { return id; }

            @Override public String summary(EntityMaid maid) { return summary; }

            @Override
            public Parameter parameters(ObjectParameter root, EntityMaid maid) {
                params.add(root, maid);
                return root;
            }

            @Override public Codec<A> codec() { return codec; }

            @Override
            public LLMCallback onCall(String toolId, A args, LLMCallback callback) {
                String result;
                CALL.set(toolId);
                local.maidbrain.mind.MindTrace.CURRENT.set(callback);
                try {
                    result = logic.run(args, callback.getMaid());
                } catch (RuntimeException e) {
                    local.maidbrain.MaidBrain.LOG.warn("Maid Brain: the {} tool failed", id, e);
                    result = "That didn't work (an error: " + e.getClass().getSimpleName() + ").";
                } finally {
                    CALL.remove();
                    local.maidbrain.mind.MindTrace.CURRENT.remove();
                }
                return callback.addToolResult(result, toolId);
            }

            @Override public Component invocationSummaryComponent(A args) { return Component.translatable(langKey); }
        };
    }
}
