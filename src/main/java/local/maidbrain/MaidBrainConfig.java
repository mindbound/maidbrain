package local.maidbrain;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * config/maidbrain-common.toml (the server side's settings; single-player reads it too) and
 * config/maidbrain-client.toml (buttons, echo). Both can also be edited in game: Mods → Maid Brain → Config.
 */
public final class MaidBrainConfig {
    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec.IntValue RANGE;
    public static final ModConfigSpec.BooleanValue REPORT_HURT;
    public static final ModConfigSpec.BooleanValue REPORT_NO_FOOD;
    public static final ModConfigSpec.BooleanValue REPORT_THREAT;
    public static final ModConfigSpec.BooleanValue REPORT_DEATH;
    public static final ModConfigSpec.BooleanValue REPORT_FAVORABILITY;
    public static final ModConfigSpec.BooleanValue REPORT_SHIFT;
    public static final ModConfigSpec.BooleanValue REPORT_ERRANDS;
    public static final ModConfigSpec.BooleanValue WORDING;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> WORDING_KINDS;
    public static final ModConfigSpec.BooleanValue WORDING_REMEMBER;
    public static final ModConfigSpec.BooleanValue WORDING_ERRANDS;
    public static final ModConfigSpec.BooleanValue ERRANDS, ERRAND_LOAD_AREA, SEATS_CHOSEN;
    public static final ModConfigSpec.IntValue ERRAND_TRAVEL_MINUTES, ERRAND_STAY_HOURS, CONTEXT_PLACES;
    /** 0.17.0: routines. */
    public static final ModConfigSpec.BooleanValue ROUTINES;
    public static final ModConfigSpec.BooleanValue ROUTINE_FOLLOW_WAITS; // 0.26.8
    public static final ModConfigSpec.IntValue ROUTINE_ROUNDS, ROUTINE_ACTIONS, ROUTINE_VALUES, ROUTINE_RESTART_SECONDS;
    public static final ModConfigSpec.IntValue CONTAINER_RADIUS, CONTAINER_HEIGHT, CONTAINER_MAX;
    public static final ModConfigSpec.BooleanValue MAP_WAYPOINTS;
    public static final ModConfigSpec.BooleanValue SAFETY, SAFETY_NOTIFY, WORDING_TOOLS;
    public static final ModConfigSpec.BooleanValue DOORS, DOORS_GUESS, DOORS_MASTER;
    public static final ModConfigSpec.BooleanValue PATH, PATH_OWN, PATH_FOLLOW, PATH_TASKS, PATH_SHOW;
    public static final ModConfigSpec.IntValue PATH_NODES, PATH_INSTANT, PATH_INSTANT_MS;
    public static final ModConfigSpec.DoubleValue PATH_SWIM_BOOST;
    public static final ModConfigSpec.DoubleValue SAFETY_HURT, SAFETY_OUTMATCHED_HEALTH, SAFETY_RECOVER;
    public static final ModConfigSpec.IntValue SAFETY_OUTMATCHED_COUNT, SAFETY_RANGE, SAFETY_RECOVER_MINUTES, SAFETY_MAX_DISTANCE, SAFETY_COOLDOWN,
            WORDING_TOOLS_LIMIT;
    public static final ModConfigSpec.IntValue SIGHT_RANGE, SIGHT_CENTRE, SIGHT_SIDE;
    /** 0.18.0: seeing blocks (step 8, layer 2). */
    public static final ModConfigSpec.BooleanValue BLOCK_SIGHT, GLANCES;
    public static final ModConfigSpec.IntValue GLANCE_TICKS, RAYS_PER_BLOCK, RAYS_PER_GLANCE, BLOCK_MEMORY, FADE_TICKS, RECHECK_TICKS;
    public static final ModConfigSpec.IntValue COVER_TASK, COVER_IDLE, AIM_EVERY, CROP_STAGE_TICKS; // 0.26.7
    public static final ModConfigSpec.BooleanValue AIM_TURNS_HEAD; // 0.26.8, temporary
    /** 0.20.0: her passive glances take in creatures; threats come from what she has seen (off: the old scan through walls). */
    public static final ModConfigSpec.BooleanValue CREATURE_GLANCES, THREATS_FROM_SIGHT, RECENT_EVENTS, HEARING;
    /** 0.23.0: the senses recording. */
    public static final ModConfigSpec.BooleanValue RECORD_ON_LOAD;
    public static final ModConfigSpec.IntValue RECORD_MAX_MB;
    /** 0.24.0: the outcome log (roadmap step 12, phase 1). */
    public static final ModConfigSpec.BooleanValue OUTCOMES;
    public static final ModConfigSpec.IntValue OUTCOME_DAYS;
    /** 0.25.0: what she makes of the outcome log (roadmap step 12, phase 1's second half). */
    public static final ModConfigSpec.IntValue OUTCOME_TRACK_DAYS, OUTCOME_CONTEXT_CHARS;
    public static final ModConfigSpec.DoubleValue OUTCOME_UNUSUAL;
    public static final ModConfigSpec.BooleanValue OUTCOME_DAILY, OUTCOME_DETAIL;
    /** 0.21.5: places she marks by herself (infection, her diary). */
    public static final ModConfigSpec.BooleanValue AUTO_PLACES;
    /** 0.21.6: her places on the master's Xaero's Minimap. */
    public static final ModConfigSpec.BooleanValue PLACES_ON_MAP;
    /** 0.21.8: how much of her Mind trace also goes to the game log. */
    public enum LogTrace { OFF, AI, ALL }
    public static final ModConfigSpec.EnumValue<LogTrace> LOG_TRACE;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> THREAT_MODS;
    public static final ModConfigSpec.IntValue THREAT_RANGE;
    public static final ModConfigSpec.IntValue THREAT_COOLDOWN;
    public static final ModConfigSpec.IntValue NO_FOOD_COOLDOWN;
    /** 0.19.0: hazards she sees (fire or infection at a household place, explosives armed), and how often per hazard. */
    public static final ModConfigSpec.BooleanValue REPORT_HAZARD;
    public static final ModConfigSpec.IntValue HAZARD_COOLDOWN;
    /** 0.19.0: her context gets what she sees: where she is and hazards in sight. */
    public static final ModConfigSpec.BooleanValue CONTEXT_SIGHT;
    public static final ModConfigSpec.BooleanValue CONTEXT_SELF_TALK_HEARD;
    public static final ModConfigSpec.BooleanValue SELF_TALK_WINDOW;
    public static final ModConfigSpec.IntValue OLD_TOOL_RESULTS;
    public static final ModConfigSpec.BooleanValue WELCOME;
    public static final ModConfigSpec.IntValue WELCOME_SECONDS;
    public static final ModConfigSpec.IntValue WELCOME_MIN_MINUTES;
    public static final ModConfigSpec.BooleanValue CONTEXT;
    public static final ModConfigSpec.BooleanValue CONTEXT_PERSONALITY;
    public static final ModConfigSpec.BooleanValue CONTEXT_PACK;
    public static final ModConfigSpec.BooleanValue CONTEXT_WEATHER;
    public static final ModConfigSpec.ConfigValue<String> LANGUAGE;
    public static final ModConfigSpec.IntValue CONTEXT_REPORT_HOURS;
    public static final ModConfigSpec.BooleanValue JOURNAL, JOURNAL_SENSORS, JOURNAL_DIARY;
    public static final ModConfigSpec.IntValue JOURNAL_DIARY_ENTRIES, JOURNAL_CONTEXT_CHARS, JOURNAL_CONTEXT_NEWEST, JOURNAL_CONTEXT_MATCHES,
            JOURNAL_CONTEXT_IMPORTANT;
    public static final ModConfigSpec.IntValue CRANK_PRIORITY, CRANK_CENTER_RADIUS, CRANK_MAID_RADIUS, CRANK_REACH, CRANK_BUBBLE_INTERVAL,
            CRANK_INTERVAL, CRANK_DURATION, CRANK_BASE_STRESS, CRANK_STRESS_PER_POINT;
    public static final ModConfigSpec.BooleanValue CRANK_CLAIM_AHEAD, CRANK_RANDOM_WALK, CRANK_ITEM_FRAMES, CRANK_ENDURANCE, CRANK_TWO_HANDED;

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec.BooleanValue INVENTORY_BUTTON;
    public static final ModConfigSpec.IntValue INVENTORY_BUTTON_X;
    public static final ModConfigSpec.IntValue INVENTORY_BUTTON_Y;
    public static final ModConfigSpec.IntValue CREATIVE_BUTTON_X;
    public static final ModConfigSpec.IntValue CREATIVE_BUTTON_Y;
    public static final ModConfigSpec.BooleanValue MAID_SCREEN_BUTTON;
    public static final ModConfigSpec.IntValue MAID_SCREEN_BUTTON_X;
    public static final ModConfigSpec.IntValue MAID_SCREEN_BUTTON_Y;
    public static final ModConfigSpec.BooleanValue MAID_SCREEN_AI_BUTTON;
    public static final ModConfigSpec.BooleanValue ECHO_TO_CHAT;
    public static final ModConfigSpec.BooleanValue REPORT_TOASTS;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();
        common.push("chat");
        RANGE = common
                .comment("How far away (in blocks, in your dimension) your maids can be to show up in the chat screen.",
                        "Tell Maids' /tellmaid used 128. Maids must also be loaded (in loaded chunks) to chat.")
                .defineInRange("range", 128, 4, 4096);
        common.pop();
        common.push("reports");
        REPORT_HURT = common.comment("Report when a maid's health falls below half, and again below a quarter.").define("hurt", true);
        REPORT_NO_FOOD = common.comment("Report when a maid is hurt and carries nothing she can eat to heal.").define("noFood", true);
        REPORT_THREAT = common.comment("Report when a hostile mob from one of the threat mods (below) is near a maid.").define("threat", true);
        REPORT_DEATH = common.comment("Report when a maid dies, and where her tombstone is.").define("death", true);
        REPORT_FAVORABILITY = common.comment("Report when a maid's favorability level goes up.").define("favorability", true);
        REPORT_SHIFT = common.comment("Report when a maid's work shift ends (day shift at 18:00, night shift at 6:00) while she has a task.")
                .define("shiftOver", true);
        REPORT_ERRANDS = common.comment("Report how a maid's errands go: arrived (to stay), done, failed, stopped.").define("errands", true);
        THREAT_MODS = common
                .comment("Mod ids whose hostile mobs count as threats: Spore (spore), WariumCE (wariumce), Cult of Azazel (netherman).")
                .defineListAllowEmpty("threatMods", java.util.List.of("spore", "wariumce", "netherman"), () -> "", o -> o instanceof String);
        THREAT_RANGE = common.comment("How close (in blocks) a threat must be to a maid.").defineInRange("threatRange", 16, 4, 64);
        THREAT_COOLDOWN = common.comment("Seconds before the same maid reports threats again.").defineInRange("threatCooldown", 120, 10, 3600);
        NO_FOOD_COOLDOWN = common.comment("Seconds before the same maid reports having nothing to eat again.").defineInRange("noFoodCooldown", 120, 10, 3600);
        REPORT_HAZARD = common.comment("0.19.0: report hazards she sees with her own eyes (senses.blockSight): fire or infection at or near one of",
                "her household's places (not a hearth fire on netherrack or magma, not a campfire), and an explosive block that's armed",
                "or lit, wherever she is.").define("hazards", true);
        HAZARD_COOLDOWN = common.comment("Seconds before the same maid reports the same hazard (the same kind at the same place) again.")
                .defineInRange("hazardCooldown", 300, 10, 7200);
        common.pop();
        common.push("wording");
        WORDING = common
                .comment("Have the LLM word reports in the maid's own voice (her LLM site and character setting, as her chats; costs tokens).",
                        "The fixed report stays; her words show below it and in the toast. Needs TLM's LLM on and a character setting.")
                .define("enabled", true);
        WORDING_KINDS = common
                .comment("Which reports she words: hurt, no_food, threat, hazard, favorability, shift_over. (Death and tombstone never: she can't speak.)",
                        "hazard (0.19.0) goes with threat when the list doesn't name it.")
                .defineListAllowEmpty("kinds", java.util.List.of("hurt", "no_food", "threat", "favorability", "shift_over"), () -> "", o -> o instanceof String);
        WORDING_REMEMBER = common
                .comment("Add the event and her words to her AI history, so she remembers it in later chats.")
                .define("remember", true);
        WORDING_ERRANDS = common.comment("Word her errand reports too (arrived, done, failed, stopped).").define("errands", true);
        WORDING_TOOLS = common.comment("When an errand is done or she has arrived, the request that words the report offers her tools, so she",
                "can take the next step herself (\"if the beach is quiet, check the docks\"). Never when her master stopped her (0.14.0).")
                .define("errandTools", true);
        WORDING_TOOLS_LIMIT = common.comment("At most this many errands she starts from reports on her own before her master speaks to her again.")
                .defineInRange("errandToolsLimit", 3, 0, 20);
        common.pop();
        common.push("context");
        CONTEXT = common
                .comment("Add a line about her to the <context> block TLM puts before every message to a maid: food she carries,",
                        "favorability, threats near her (threatMods, threatRange above) and her latest report. A few words each.",
                        "Read at startup: change it, then restart the game.")
                .define("enabled", true);
        CONTEXT_PERSONALITY = common
                .comment("With Touhou Little Maid Personality installed: also her personality traits and her five feelings toward you",
                        "(closeness, mood, resentment, loyalty, obsession), in Personality's own words. Meant for promptInject = false in",
                        "Personality's config, where Personality no longer writes them into her persona. Read at startup.")
                .define("personality", true);
        CONTEXT_PACK = common
                .comment("Context from the pack's other mods, each only when it's installed: Ecliptic Seasons (the season and solar",
                        "term, in every message), Spore (infected near her, Proto Hiveminds, Mycelium infection) and Legendary",
                        "Survival Overhaul (her master's temperature, thirst and hurt body parts; the air where she is); the last two",
                        "only when the AI asks for them (TLM's query_game_context tool). Read at startup.")
                .define("pack", true);
        CONTEXT_WEATHER = common
                .comment("TLM's Weather line in every message tells her own sense of the weather where she is (0.17.1): what falls and",
                        "how heavy, fog, thunder; under the open sky also the wind and what the sky shows for the next hour; under cover",
                        "only what she hears on the roof; the air temperature. From Create: Atmospherics when installed, else Ecliptic",
                        "Seasons, else the game's own. Off: TLM's own line (the world's sunny, raining or thundering, the same everywhere).",
                        "Her sight and the routines' raining() use her sense of the weather either way.")
                .define("weather", true);
        LANGUAGE = common
                .comment("0.17.2: the language every request to her AI asks her to write in (chats, worded reports, her diary, Self-Talk's",
                        "lines): \"game\", her master's game language (as their game tells the server; remembered for when they're",
                        "offline), a Minecraft language code such as \"en_us\" or \"de_de\", or \"off\" for no such line. Self-Talk's own",
                        "selfTalkLanguage (in maid_self_talk-common.toml) should be the same language.")
                .define("language", "game");
        CONTEXT_REPORT_HOURS = common
                .comment("How old (in game hours) her latest report may be to still be mentioned.")
                .defineInRange("reportHours", 12, 1, 240);
        CONTEXT_SIGHT = common
                .comment("0.19.0: with senses.blockSight on, two more lines: where she is (\"a small room, windows to the north\", \"a cave\",",
                        "\"outdoors, water to the east\") and hazards in her sight now (fire, infection, armed explosives...). Read at startup.")
                .define("sight", true);
        CONTEXT_SELF_TALK_HEARD = common
                .comment("0.26.8: with Maid Self-Talk installed, one more line: her self-talk (the lines marked <maid-self-chat>) is muttered",
                        "half aloud, so her master hears it when he's near. Read at startup.")
                .define("selfTalkHeard", true);
        common.pop();
        common.comment("0.26.8: what goes into each request to her LLM site, kept lean (the request only: what TLM and Self-Talk keep",
                "stays whole).").push("requests");
        SELF_TALK_WINDOW = common
                .comment("With Maid Self-Talk installed: its lines go in only from as far back as her TLM history reaches (TLM keeps her",
                        "last 512 messages). Older lines, which Self-Talk would put in as a block before them, stay out; her journal",
                        "covers those days.")
                .define("selfTalkWithinHistory", true);
        OLD_TOOL_RESULTS = common
                .comment("A tool's result further back in a request than this many messages goes as a short stub naming the tool and",
                        "its length, when it's longer than 200 characters (her own words about it stay). 0: every result whole.")
                .defineInRange("toolResultsWhole", 128, 0, 4096);
        common.pop();
        common.comment("0.26.9: when you join the world, each of your maids that Maid Brain's chat reaches (loaded, within chat.range in",
                "your dimension, awake, her LLM set up) greets you once, in her voice, with how long you were away by the clock and",
                "where things stand (on a server, also what she reported meanwhile): a report she words, a bubble over her head when",
                "she's near you, remembered in her history. It takes over Self-Talk's welcome: set [welcome] enabled = false in",
                "config/maid_self_talk-common.toml, or both greet you.").push("welcome");
        WELCOME = common.comment("Her greeting when you join.").define("enabled", true);
        WELCOME_SECONDS = common.comment("For how long after you join your maids may still greet you (one a second), in seconds.")
                .defineInRange("seconds", 30, 5, 600);
        WELCOME_MIN_MINUTES = common.comment("No greeting after a shorter absence than this, in minutes (by the clock); the first time, she greets you.")
                .defineInRange("minMinutes", 10, 0, 10080);
        common.pop();
        common.comment("Her journal: one per maid, in the world's data/maidbrain/journal/<her uuid>.jsonl (plain text, only ever added",
                "to). Written by Maid Brain's sensors (what she reports), by her AI (the journal_write tool) and by her end-of-day",
                "diary; read in every message (the context below), by her search tools, and by you in the screen's Journal view.").push("journal");
        JOURNAL = common.comment("The journal at all: its tools and its context are registered at startup (restart to change).")
                .define("enabled", true);
        JOURNAL_SENSORS = common.comment("Write her reports into her journal (hurt, nothing to eat, threats, death and tombstone, favorability;",
                "only the kinds she is set to report).").define("sensors", true);
        JOURNAL_DIARY = common.comment("Her end-of-day diary: when her work shift ends (at dusk on the all-day schedule), one LLM request turns",
                "what's new since her last diary (journal and conversation) into entries worth keeping and a diary paragraph.",
                "Only with something new, her owner online and her LLM site usable; counts against her owner's tokens.").define("diary", true);
        JOURNAL_DIARY_ENTRIES = common.comment("At most this many entries per diary (besides the paragraph).")
                .defineInRange("diaryEntries", 6, 0, 20);
        JOURNAL_CONTEXT_CHARS = common.comment("Room for her journal in every message, in characters (about 4 per token). While her whole journal fits,",
                "all of it; then the entries matching the message, her newest, her latest diary and her most important. 0: none (she",
                "can still search it). Read at startup for 0 or not.").defineInRange("contextChars", 8000, 0, 400000);
        JOURNAL_CONTEXT_NEWEST = common.comment("Once it doesn't all fit: how many of her newest entries.").defineInRange("contextNewest", 12, 0, 200);
        JOURNAL_CONTEXT_MATCHES = common.comment("Once it doesn't all fit: how many entries matching the message's words.").defineInRange("contextMatches", 6, 0, 100);
        JOURNAL_CONTEXT_IMPORTANT = common.comment("Once it doesn't all fit: how many of her most important entries (importance 4 and 5).")
                .defineInRange("contextImportant", 6, 0, 100);
        common.pop();
        common.comment("Errands and named places (world tools): her AI can mark, list and forget places shared by her master's",
                "household, walk to one (to stay a while or come straight back), list what she carries and hand it to her master",
                "(walking over first if needed). While on an errand she doesn't follow her master or keep to her home area.").push("errands");
        ERRANDS = common.comment("The world tools at all (read at startup: restart to change).").define("enabled", true);
        ERRAND_LOAD_AREA = common.comment("While she walks on an errand, keep the 3x3 chunks around her loaded (moving with her), so she",
                "keeps going when you're far away. Never while she waits somewhere.").define("loadArea", true);
        SEATS_CHOSEN = common.comment("Create's seats take a maid only when it's chosen (0.17.5): her master leads her onto one, or he's aboard",
                "a contraption near her (she follows him onto a train). Create would otherwise seat her on any seat she walks over;",
                "one she's on without a reason she gets up from (once it stands still). Off: Create's own rule.").define("createSeatsOnlyChosen", true);
        ERRAND_TRAVEL_MINUTES = common.comment("Longest walk of one errand step, in minutes (game time); then she gives up.")
                .defineInRange("travelMinutes", 10, 1, 120);
        ERRAND_STAY_HOURS = common.comment("Longest (and default) stay at a place, in game hours.").defineInRange("stayHours", 24, 1, 72);
        CONTEXT_PLACES = common.comment("How many of the nearest places her context names (in every message); 0: none (place_list still works).")
                .defineInRange("contextPlaces", 8, 0, 40);
        CONTAINER_RADIUS = common.comment("The containers at a place: within this many blocks of its spot, sideways (0.10.0).")
                .defineInRange("containerRadius", 8, 1, 32);
        CONTAINER_HEIGHT = common.comment("... and this many blocks above or below it.").defineInRange("containerHeight", 4, 0, 16);
        CONTAINER_MAX = common.comment("At most this many containers at one place (the nearest to its spot).").defineInRange("containerMax", 24, 1, 128);
        MAP_WAYPOINTS = common.comment("Single player: the waypoints on your Xaero's Minimap (normal, shown ones) count as your household's places",
                "too, read-only and up to date; a place marked with the same name wins (0.12.0).").define("mapWaypoints", true);
        AUTO_PLACES = common.comment("0.21.5: places she marks by herself: Spore's infection at a household place (\"infested patch near",
                "Home\"), hers until she sees it gone; and up to two from her nightly diary, for a few days. Off: only the places",
                "she's asked to mark, or marks in conversation.").define("autoPlaces", true);
        PLACES_ON_MAP = common.comment("0.21.6, single player: your household's marked places as waypoints in a set of their own, \"Maid Brain\", on",
                "your Xaero's Minimap, kept in step with the places (Xaero draws a set that isn't the current one when its",
                "\"Render all waypoint sets\" is on). Maid Brain changes only that set, and doesn't read it back as map places.").define("placesOnMap", true);
        common.pop();
        common.comment("Getting to safety on her own (0.14.0): a maid who is badly hurt or outmatched falls back to the nearest safe place",
                "(a household place or map waypoint marked safe), else her home (home area), else her master (following), else away from",
                "the danger, whatever task she has (her combat task doesn't keep her fighting); there she recovers, then reports.",
                "Sitting, asleep or riding she gets up for it (0.14.1); not on a lead, nor riding with her master. Needs errands on.").push("safety");
        SAFETY = common.comment("Fall back on her own at all.").define("enabled", true);
        SAFETY_HURT = common.comment("Badly hurt: health at or below this share of her most, with danger near (a hostile, or whoever hurt her).")
                .defineInRange("hurtHealth", 0.35, 0.05, 0.95);
        SAFETY_OUTMATCHED_COUNT = common.comment("Outmatched: this many hostiles near her ...").defineInRange("outmatchedCount", 4, 2, 50);
        SAFETY_OUTMATCHED_HEALTH = common.comment("... with her health at or below this share.").defineInRange("outmatchedHealth", 0.6, 0.05, 1.0);
        SAFETY_RANGE = common.comment("Near: within this many blocks.").defineInRange("dangerRange", 12, 4, 48);
        SAFETY_RECOVER = common.comment("At the safe place she stays until her health is back to this share ...").defineInRange("recoverHealth", 0.7, 0.1, 1.0);
        SAFETY_RECOVER_MINUTES = common.comment("... or this many minutes have passed.").defineInRange("recoverMinutes", 5, 1, 60);
        SAFETY_MAX_DISTANCE = common.comment("Safe places, and her master, farther than this (blocks, sideways) don't count; then she runs from the danger.").defineInRange("maxDistance", 256, 16, 4096);
        SAFETY_COOLDOWN = common.comment("Seconds after one retreat ends before she falls back on her own again.").defineInRange("cooldownSeconds", 30, 0, 600);
        SAFETY_NOTIFY = common.comment("Tell her master at once when she falls back (a line in fixed text; the report when she's safe comes anyway).")
                .define("notify", true);
        common.pop();
        common.comment("Doors (0.15.0): the doors TLM's maids don't open by themselves. TLM opens vanilla-type doors in #minecraft:wooden_doors",
                "and fence gates (its maid setting \"open doors\" covers these too); Maid Brain opens other vanilla-type doors that open by",
                "hand (copper doors, Create Deco's metal doors, ...), other mods' doors (right-clicked as her master would; #maidbrain:maid_doors",
                "adds any, #maidbrain:not_maid_doors keeps any out), Create: Lights & Controls' keycard doors with a matching card from her",
                "inventory, and Create: Stats & Power's powered doors with her master's clearance.").push("doors");
        DOORS = common.comment("Open those doors at all.").define("enabled", true);
        DOORS_GUESS = common.comment("Also treat another mod's block as a door when its id ends in \"door\" and it has an \"open\" state.")
                .define("guessCustom", true);
        DOORS_MASTER = common.comment("Open doors that check who may pass as her master (his clearance); off: as a nameless stand-in.")
                .define("masterClearance", true);
        common.pop();
        common.comment("Her own pathfinder (roadmap step 11, 0.16.0): Maid Brain's navigation in place of TLM's on every maid. It plans on a",
                "worker thread with costs in ticks, swims against currents (Create: Atmospherics' rivers too), climbs out over banks, and",
                "falls back to TLM's pathfinder when a scope below is off, when it finds no way at all, and while she's on a Sable ship.").push("pathfinder");
        PATH = common.comment("Use it at all (off: TLM's pathfinder everywhere, as before 0.16.0).").define("enabled", true);
        PATH_OWN = common.comment("For her own walks: errands, getting to safety, sitting back down.").define("ownWalks", true);
        PATH_FOLLOW = common.comment("For following her master.").define("following", true);
        PATH_TASKS = common.comment("For TLM's tasks (and its other walks): farming, feeding, fighting, idle strolls, reachability checks.").define("tasks", true);
        PATH_NODES = common.comment("The most steps a search on the worker thread may try (TLM's pathfinder stops at 1,024).")
                .defineInRange("searchSteps", 40000, 2000, 400000);
        PATH_INSTANT = common.comment("The most steps an instant search (on the main thread, for checks that want an answer at once) may try.")
                .defineInRange("instantSteps", 2000, 200, 20000);
        PATH_INSTANT_MS = common.comment("... and the longest it may take, in milliseconds (a game tick is 50): past either, the worker thread searches on",
                "(0.17.6; 50 before: in a large pack a step can cost 20 microseconds, so 2,000 steps took a whole tick).")
                .defineInRange("instantMillis", 5, 1, 50);
        PATH_SWIM_BOOST = common.comment("How much faster she swims on her own walks than TLM's pace (1 = the same).")
                .defineInRange("swimBoost", 1.3, 1.0, 3.0);
        PATH_SHOW = common.comment("Let players show a maid's planned path with /maidbrain path <maid> show.").define("showPaths", true);
        common.pop();
        common.comment("Her senses (roadmap step 8): what she actually sees, used by her look-around (0.11.0). Starting values, to tune.").push("senses");
        SIGHT_RANGE = common.comment("The farthest she sees anything, in good light and clear weather (big enough things; small ones less far).")
                .defineInRange("sightRange", 48, 8, 128);
        SIGHT_CENTRE = common.comment("Half the angle, in degrees, of the centre of her view, where she can tell what she sees.").defineInRange("centreAngle", 60, 10, 90);
        SIGHT_SIDE = common.comment("Half the angle of her whole field of view; beyond the centre she only notices something, at half the distance.")
                .defineInRange("sideAngle", 100, 30, 180);
        BLOCK_SIGHT = common.comment("0.18.0: she sees the blocks that matter (containers, doors, crops, lights, fire, machines...: the noticeable-blocks",
                "data map) and remembers what she saw, as she saw it. Off: she sees only living things and things on the ground.").define("blockSight", true);
        GLANCES = common.comment("A glance every glanceTicks ticks wherever her head points, as she walks or works (off: blocks only when she looks",
                "around or arrives on an errand).").define("passiveGlances", true);
        GLANCE_TICKS = common.comment("Ticks between her passive glances.").defineInRange("glanceTicks", 10, 2, 200);
        COVER_TASK = common.comment("0.26.7: looking around in the background: some passive glances are aimed where a look is worth most, so that every",
                "direction is seen within this many ticks during a task (an errand, a routine, her TLM task at work). 0: aimed glances off.")
                .defineInRange("coverTask", 60, 0, 2400);
        COVER_IDLE = common.comment("0.26.7: the same while she's idle (ticks; 0: aimed glances off while idle).").defineInRange("coverIdle", 200, 0, 12000);
        AIM_EVERY = common.comment("0.26.7: one passive glance in this many may be aimed (the others go where her head points).").defineInRange("aimEvery", 3, 1, 10);
        CROP_STAGE_TICKS = common.comment("0.26.7: her guess at a crop's ticks per growth stage, for where to look while she works (until she learns it).")
                .defineInRange("cropStageTicks", 5000, 100, 72000);
        AIM_TURNS_HEAD = common.comment("0.26.8, temporary (to see in game whether it looks natural): an aimed passive glance also turns her head that",
                "way, through her look control, over a few ticks (her task or her master may turn it back). Off: she looks without turning.")
                .define("aimTurnsHead", false);
        RAYS_PER_BLOCK = common.comment("Lines from her eyes she tries to each block (to the faces turned towards her), until one gets through.")
                .defineInRange("raysPerBlock", 3, 1, 6);
        RAYS_PER_GLANCE = common.comment("Most lines per glance; the nearest and most central blocks first, the rest wait for her next glance.")
                .defineInRange("raysPerGlance", 160, 8, 4000);
        RECHECK_TICKS = common.comment("0.18.1: in her passive glances, a block she saw lately just as she remembers it, or one hidden from about the",
                "same spot lately, isn't looked at again for this many ticks (0: every glance; look_around always looks afresh).").defineInRange("recheckTicks", 60, 0, 1200);
        BLOCK_MEMORY = common.comment("Most blocks she remembers; past this the least important and oldest go first.").defineInRange("blockMemory", 1000, 50, 10000);
        FADE_TICKS = common.comment("Blocks of little weight (a torch, an ore) away from her household's places are forgotten this long after she last",
                "saw them (24000: a game day).").defineInRange("fadeTicks", 24000, 1200, 2_400_000);
        CREATURE_GLANCES = common.comment("0.20.0: her passive glances also take in creatures (living things and items on the ground), kept in a",
                "short-term memory (not saved): what each is, where she last saw it, which way it went, what it was doing.").define("creatureGlances", true);
        THREATS_FROM_SIGHT = common.comment("0.20.0: the threat reports, her context's \"Threats near her\", getting to safety and the routines'",
                "\"hostiles in sight\" go by what she has seen (or felt hit her) instead of scanning the world through walls; 0.22.0: and what",
                "she has heard clearly (senses.hearing). Off: the scan as before 0.20.0.").define("threatsFromSight", true);
        RECENT_EVENTS = common.comment("0.21.0: her recent events: what happened around her and to her (her hurts and their causes, catching fire,",
                "running out of air, her kills, deaths she saw, her master hurt where she saw it, being brought back at the shrine), the",
                "latest 40, short-term; her context's \"What she noticed lately\" (the last 10 minutes), the notable ones in her journal.",
                "Takes over Self-Talk's event_context (switch that off, it sees through walls).").define("recentEvents", true);
        HEARING = common.comment("0.22.0: her hearing: the sounds the server plays (creatures, steps, doors, blocks broken, explosions, shots,",
                "cannons, thunder), fainter with distance and through walls (wool most, then stone, doors, water, glass, leaves),",
                "harder to hear in rain and thunder, and only loud ones while she sleeps. A creature she hears clearly goes into her",
                "creature memory (threat reports, \"Threats near her\", getting to safety); explosions, shots, blocks broken and doors",
                "into her recent events; an explosion or gunfire at a household place while you're away is reported. Off: as in 0.21.").define("hearing", true);
        RECORD_ON_LOAD = common.comment("0.23.0: record what each maid sees and hears from the moment she loads, a new file per maid per session in",
                "logs/maidbrain-senses/ (as /maidbrain record start does: for study, e.g. Planner's experiments). Off: only by the command.")
                .define("recordOnLoad", false);
        RECORD_MAX_MB = common.comment("0.23.0: the largest a recording's file grows (MB); then it stops, saying so in its last line.")
                .defineInRange("recordMaxMB", 64, 1, 4096);
        common.pop();
        common.comment("Routines (0.17.0): programs of steps for her, run once or as her task (TLM's Routine task), made in the",
                "editor (the console's Routines button) or by her AI. Limits are per run.").push("routines");
        ROUTINES = common.comment("Routines at all (the editor, her tools, the Routine task's runs).").define("enabled", true);
        ROUTINE_ROUNDS = common.comment("Most rounds of one loop (a While also stops at its own max).").defineInRange("maxRounds", 64, 1, 1024);
        ROUTINE_ACTIONS = common.comment("Most actions in one run.").defineInRange("maxActions", 256, 1, 4096);
        ROUTINE_VALUES = common.comment("Most value pieces worked out in one tick (the rest waits for the next tick).").defineInRange("valuesPerTick", 200, 50, 5000);
        ROUTINE_RESTART_SECONDS = common.comment("As her task: seconds between the end of one run and the start of the next.")
                .defineInRange("restartSeconds", 10, 1, 3600);
        ROUTINE_FOLLOW_WAITS = common.comment("0.26.8 (the user's decision): her routine as her task waits while she follows you (home mode off): between",
                "runs Touhou Little Maid's following takes her back to you, and Touhou Little Maid Personality's follow movement can set her",
                "back on her way. She tells you once; set her to Stay home and she starts. Off: she runs it in follow mode too.")
                .define("taskWaitsWhileFollowing", true);
        common.pop();
        common.comment("The outcome log (0.24.0, roadmap step 12): Maid Brain counts how her errands, routine runs and their steps turn",
                "out, one line each in data/maidbrain/outcomes/<her uuid>.jsonl in the world. Since 0.25.0 she sees what it adds up to:",
                "her track record in every message, a daily line at the end of her shift, and detail when something fails or runs unusually.").push("outcomes");
        OUTCOMES = common.comment("Keep the outcome log at all.").define("enabled", true);
        OUTCOME_DAYS = common.comment("Game days its lines are kept (by game time; Work as steps and routines' definitions are kept with no limit).")
                .defineInRange("days", 60, 1, 3650);
        OUTCOME_TRACK_DAYS = common.comment("0.25.0: game days her track record looks back (the block in every message, and \"usually\" in her reports).")
                .defineInRange("trackDays", 7, 1, 60);
        OUTCOME_CONTEXT_CHARS = common.comment("0.25.0: room for her track record in every message, in characters (about 4 per token); 0: none.")
                .defineInRange("contextChars", 1200, 0, 20000);
        OUTCOME_UNUSUAL = common.comment("0.25.0: a run or errand that took more than this many times its usual time (or way) says so in her report,",
                "once there are at least 5 earlier ones to compare with.").defineInRange("unusual", 1.5, 1.05, 100.0);
        OUTCOME_DAILY = common.comment("0.25.0: at the end of her work shift (at dusk on the all-day schedule), a line in her journal and her shift report",
                "for each routine she ran as her task: runs done, stopped or failed, the usual time, what she harvested and stored.").define("dailyLine", true);
        OUTCOME_DETAIL = common.comment("0.25.0: when an errand or routine fails or stops, her report says how (time on the step, new plans, the longest,",
                "how far short); a done one that took unusually long says that too.").define("detail", true);
        common.pop();
        common.comment("Her Mind trace (the console's Mind tab): what went on in her AI, kept in memory only (the last 80 events per maid).")
                .push("mind");
        LOG_TRACE = common.comment("0.21.8: the trace also written to the game log (logs/latest.log), one line per event starting \"[Mind]\", so",
                "it can be read after the game is closed. OFF: not logged. AI: her master's messages, each request to her LLM site",
                "(one line, not the whole request), her tool calls with their arguments and what they returned, her words, reports,",
                "errands and errors. ALL: also her pathfinder and routine steps (many lines).").defineEnum("logTrace", LogTrace.OFF);
        common.pop();
        common.comment("The Hand Crank task (with Create installed): maids turn Create's hand cranks (and Create Connected's crank",
                "wheels). Ported from Maid Use Hand Crank 1.6.2 by sch246 (MIT), with the same settings and defaults; off while that",
                "mod is installed.").push("crank");
        CRANK_PRIORITY = common.comment("The task's brain priority (takes effect when the task is set again).").defineInRange("priority", 5, 0, Integer.MAX_VALUE);
        CRANK_CENTER_RADIUS = common.comment("Search radius for cranks around her work centre (home, or her master while following); 0 = her",
                "home or follow radius. Either radius is enough.").defineInRange("centerSearchRadius", 0, 0, Integer.MAX_VALUE);
        CRANK_MAID_RADIUS = common.comment("Search radius for cranks around the maid herself; 0 = the reach radius.").defineInRange("maidSearchRadius", 0, 0, Integer.MAX_VALUE);
        CRANK_REACH = common.comment("How far (blocks) she can turn a crank from; beyond it she walks to it, or stops.").defineInRange("reachRadius", 4, 0, Integer.MAX_VALUE);
        CRANK_CLAIM_AHEAD = common.comment("She claims a crank before walking to it, so maids don't race for one.").define("claimsBeforehand", true);
        CRANK_RANDOM_WALK = common.comment("She may wander while working (then no worker lines; sit her down at a crank for a fixed station).").define("randomWalk", true);
        CRANK_ITEM_FRAMES = common.comment("An item frame can hang on a crank's spot, and makes her turn that crank the other way.").define("itemFrameInteraction", true);
        CRANK_BUBBLE_INTERVAL = common.comment("Average ticks between worker lines at a fixed station.").defineInRange("bubbleInterval", 600, 1, Integer.MAX_VALUE);
        CRANK_INTERVAL = common.comment("Ticks between turns; 1 or 2 less than operationDuration keeps the rotation continuous.").defineInRange("operationInterval", 8, 1, Integer.MAX_VALUE);
        CRANK_DURATION = common.comment("Ticks a crank keeps turning after one turn.").defineInRange("operationDuration", 10, 1, Integer.MAX_VALUE);
        CRANK_BASE_STRESS = common.comment("Stress (SU) she gives at zero favorability.").defineInRange("baseStress", 256, 0, Integer.MAX_VALUE);
        CRANK_STRESS_PER_POINT = common.comment("Extra stress (SU) per favorability point (384 at the highest level).").defineInRange("stressPerFavorability", 10, 0, Integer.MAX_VALUE);
        CRANK_ENDURANCE = common.comment("From half favorability (192) a turn lasts twice as long, so she keeps two cranks going.").define("enduranceOperation", true);
        CRANK_TWO_HANDED = common.comment("At the highest favorability (384) she uses both hands: twice the cranks again.").define("twoHandedOperation", true);
        common.pop();
        COMMON_SPEC = common.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.push("buttons");
        INVENTORY_BUTTON = client
                .comment("Show a button in the inventory screen that opens the chat screen (also on the creative screen's",
                        "survival inventory tab).")
                .define("inventoryButton", true);
        INVENTORY_BUTTON_X = client
                .comment("The inventory button's position, from the inventory panel's top left corner.",
                        "The default sits right of the recipe book button; move it if another mod's button is there.")
                .defineInRange("inventoryButtonX", 128, -200, 400);
        INVENTORY_BUTTON_Y = client.defineInRange("inventoryButtonY", 61, -200, 400);
        CREATIVE_BUTTON_X = client
                .comment("The button's position on the creative screen's survival inventory tab, from that panel's top left corner.")
                .defineInRange("creativeButtonX", 150, -200, 400);
        CREATIVE_BUTTON_Y = client.defineInRange("creativeButtonY", 20, -200, 400);
        MAID_SCREEN_BUTTON = client
                .comment("Show a button on Touhou Little Maid's maid screen that opens the chat screen with that maid selected.")
                .define("maidScreenButton", true);
        MAID_SCREEN_BUTTON_X = client
                .comment("The maid screen button's position, from the maid screen's top left corner.",
                        "The default sits in TLM's row of small buttons above the maid (info, sound, skin).")
                .defineInRange("maidScreenButtonX", 42, -200, 400);
        MAID_SCREEN_BUTTON_Y = client.defineInRange("maidScreenButtonY", 14, -200, 400);
        MAID_SCREEN_AI_BUTTON = client
                .comment("Show a button in Touhou Little Maid's maid screen, left of the chat button, that opens TLM's own AI chat",
                        "screen for that maid: her persona and Owner Name, LLM and voice settings, history. (TLM itself opens it only",
                        "with the Chat key while you look at her.)")
                .define("maidScreenAiButton", true);
        client.pop();
        client.push("chat");
        ECHO_TO_CHAT = client
                .comment("Also print what you send in the normal chat, in grey (as /tellmaid did).")
                .define("echoToChat", true);
        client.pop();
        client.push("reports");
        REPORT_TOASTS = client
                .comment("Show a toast (corner notice) for a maid's report while the chat screen is closed.")
                .define("toasts", true);
        client.pop();
        CLIENT_SPEC = client.build();
    }

    private MaidBrainConfig() {}
}
