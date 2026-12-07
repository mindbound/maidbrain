package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.AbstractMaidContainerGui;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import local.maidbrain.client.ChatButtons;
import local.maidbrain.client.MaidBrainScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client smoke test (xvfb-run ./gradlew runClienttest): joins run-client/saves/maidbraintest, spawns four maids (three
 * the player's, one not) with some conversation, then opens the chat screen, picks two maids, sends them a message and
 * waits for both replies, has TLM refuse a second message (a spent token budget), opens the inventory and TLM's maid
 * screen and presses our button there. Screenshots go to run-client/screenshots; [CLIENTTEST] lines to the log.
 * <p>
 * The replies come from a local stand-in for an LLM site (tools/llm_stub.py on 127.0.0.1:18080, which
 * run-client/config/touhou_little_maid/sites/llm.json points TLM's DeepSeek entry at): nothing leaves the machine.
 */
final class ClientTest {
    private static int tick = -1;
    private static String pendingShot;
    private static String jsonBefore; // 0.17.4: the JSON view's text as it came
    private static java.util.Map<Long, String> cellsBefore; // 0.17.4: the board, moved by hand
    private static UUID reimu, marisa;
    private static volatile boolean diaryStarted;
    private static volatile double errandFrom;
    private static volatile BlockPos errandTo;
    private static int stepHistoryBefore;
    private static int pass, fail;

    private ClientTest() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(ClientTest::onTick);
        NeoForge.EVENT_BUS.addListener(ClientTest::onScreenRendered);
        NeoForge.EVENT_BUS.addListener(ClientTest::onFrameRendered);
    }

    private static String pendingFrameShot;

    /** A screenshot of the whole frame with no screen open (for toasts). */
    private static void frameShot(String name) {
        pendingFrameShot = name;
    }

    private static void onFrameRendered(net.neoforged.neoforge.client.event.RenderFrameEvent.Post e) {
        if (pendingFrameShot == null) return;
        Minecraft mc = Minecraft.getInstance();
        String name = pendingFrameShot;
        pendingFrameShot = null;
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> SelfTest.LOG.info("[CLIENTTEST] screenshot {}: {}", name, msg.getString()));
    }

    private static void hurt(net.minecraft.server.MinecraftServer server, UUID id, float amount) {
        server.submit(() -> {
            EntityMaid m = (EntityMaid) server.getPlayerList().getPlayers().getFirst().serverLevel().getEntity(id);
            m.invulnerableTime = 0;
            m.hurt(m.level().damageSources().generic(), amount);
        }).join();
    }

    private static List<?> lines(UUID id) throws ReflectiveOperationException {
        List<?> l = (List<?>) histories().get(id);
        return l == null ? List.of() : l;
    }

    private static long count(UUID id, String role) throws ReflectiveOperationException {
        return lines(id).stream().filter(l -> l.toString().contains("role=" + role)).count();
    }

    static void check(String name, boolean ok, Object detail) {
        if (ok) pass++; else fail++;
        SelfTest.LOG.info("[CLIENTTEST] {} {} ({})", ok ? "PASS" : "FAIL", name, detail);
    }

    static net.minecraft.world.phys.Vec3 linesFrom;
    /** 0.26.0: what the editor showed lit, tick by tick, from Run once to the check (a piece goes dark between two). */
    static final List<String> liveSeen = new java.util.ArrayList<>();
    static net.minecraft.world.phys.Vec3 sightFrom;
    static BlockPos sightAt;

    private static void shot(String name) {
        pendingShot = name;
    }

    private static void onScreenRendered(ScreenEvent.Render.Post e) {
        if (pendingShot == null) return;
        Minecraft mc = Minecraft.getInstance();
        String name = pendingShot;
        pendingShot = null;
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> SelfTest.LOG.info("[CLIENTTEST] screenshot {}: {}", name, msg.getString()));
    }

    /** The Mind tab's rows as text (its panel's rowsText). */
    @SuppressWarnings("unchecked")
    private static List<String> mindRows() throws ReflectiveOperationException {
        Object p = field(Minecraft.getInstance().screen, "mindPanel");
        return (List<String>) call(p, "rowsText", new Class<?>[0]);
    }

    /** 0.17.0: the live piece the editor heard of, for a check's detail. */
    private static Object RoutineClientLive() {
        return local.maidbrain.client.RoutineClient.LIVE;
    }

    private static Object field(Object o, String name) throws ReflectiveOperationException {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    private static java.util.function.Supplier<Boolean> realPromptInject;

    private static Object staticField(Class<?> c, String name) throws ReflectiveOperationException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }

    /** 0.17.8: the item piece's cell in the item list cases. */
    static Long itemAt;

    private static void setField(Object o, String name, Object value) throws ReflectiveOperationException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(o, value);
                return;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object call(Object o, String name, Class<?>[] types, Object... args) throws ReflectiveOperationException {
        Method m = o.getClass().getDeclaredMethod(name, types);
        m.setAccessible(true);
        return m.invoke(o, args);
    }

    private static Object staticField(String name) throws ReflectiveOperationException {
        Field f = Class.forName("local.maidbrain.client.ClientState").getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }

    private static net.minecraft.world.item.CreativeModeTab tab(net.minecraft.world.item.CreativeModeTab.Type type) {
        return net.minecraft.world.item.CreativeModeTabs.allTabs().stream().filter(t -> t.getType() == type).findFirst().orElseThrow();
    }

    private static boolean ourButtonVisible(net.minecraft.client.gui.screens.Screen screen) {
        return screen.children().stream().anyMatch(c -> c.getClass().getSimpleName().equals("InventoryButton")
                && ((AbstractWidget) c).visible);
    }

    private static int displayPos(EditBox box) throws ReflectiveOperationException {
        Field f = EditBox.class.getDeclaredField("displayPos");
        f.setAccessible(true);
        return f.getInt(box);
    }

    private static Object rc(Object record, String name) throws ReflectiveOperationException {
        Method m = record.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        return m.invoke(record);
    }

    /** Clicks the popup row whose value is {@code value}, as the mouse would (scrolling it into view first). */
    private static void clickPopupEntry(MaidBrainScreen s, String value) throws ReflectiveOperationException {
        Object box = call(s, "popupBox", new Class<?>[0]);
        List<?> entries = (List<?>) rc(box, "entries");
        int idx = -1;
        for (int i = 0; i < entries.size(); i++) if (value.equals(rc(entries.get(i), "value"))) idx = i;
        check("popup lists '" + value + "'", idx >= 0, entries.size());
        if (idx < 0) return;
        int visible = (int) rc(box, "visible");
        int scroll = Math.max(0, idx - visible + 1);
        Field f = MaidBrainScreen.class.getDeclaredField("popupScroll");
        f.setAccessible(true);
        f.setInt(s, scroll);
        int x = (int) rc(box, "x"), y = (int) rc(box, "y");
        s.mouseClicked(x + 8, y + 2 + (idx - scroll) * 14 + 7, 0);
    }

    private static java.util.Map<?, ?> waiting() throws ReflectiveOperationException {
        return (java.util.Map<?, ?>) staticField("WAITING");
    }

    private static java.util.Map<?, ?> histories() throws ReflectiveOperationException {
        return (java.util.Map<?, ?>) staticField("HISTORIES");
    }

    private static java.util.Set<?> unread() throws ReflectiveOperationException {
        return (java.util.Set<?>) staticField("UNREAD");
    }

    private static EntityMaid maid(ServerLevel level, ServerPlayer owner, BlockPos at, String name, boolean owned) {
        EntityMaid m = EntityMaid.TYPE.create(level);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
        m.setYHeadRot(180);
        m.setCustomName(Component.literal(name));
        if (owned) {
            m.setTame(true, false);
            m.setOwnerUUID(owner.getUUID());
        }
        m.setNoAi(true);
        level.addFreshEntity(m);
        return m;
    }

    private static void onTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        tick++;
        var server = mc.getSingleplayerServer();
        try {
            if (tick > 3290 && tick < 3360 && mc.screen != null) { // 0.26.0: the live piece is dark for a moment between two actions
                Object lc = call(mc.screen, "liveCell", new Class<?>[0]);
                String at = lc == null ? "-" : local.maidbrain.routine.Grid.x((Long) lc) + "," + local.maidbrain.routine.Grid.y((Long) lc);
                if (liveSeen.isEmpty() || !liveSeen.getLast().endsWith(" " + at)) liveSeen.add(tick + " " + at);
            }
            switch (tick) {
                case 30 -> {
                    check("welcome (0.26.9): joining noted the login for her greeting (the real login event)",
                            local.maidbrain.server.Welcome.login(mc.player.getUUID()) != null, local.maidbrain.server.Welcome.login(mc.player.getUUID()));
                    // 0.26.9: Self-Talk's own welcome as the user switches it off (the dev client's Self-Talk config has its default,
                    // on); the notices' checks below count Personality's notice alone
                    local.maidbrain.server.Alerts.selfTalkWelcome = () -> false;
                }
                case 40 -> server.execute(() -> {
                    // 0.26.9: this login's greetings would land amid the conversation checks; the welcome is checked at 4662 instead
                    local.maidbrain.server.Welcome.reset();
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    ServerLevel level = p.serverLevel();
                    p.setGameMode(GameType.SURVIVAL);
                    // A flat world spawns slimes on its surface; one killed the player in an earlier run.
                    server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
                    p.setHealth(p.getMaxHealth());
                    level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, server);
                    level.setDayTime(6000);
                    level.setWeatherParameters(20 * 60 * 60, 0, false, false);
                    // clear out maids an earlier run left
                    level.getEntitiesOfClass(EntityMaid.class, p.getBoundingBox().inflate(64)).forEach(EntityMaid::discard);
                    BlockPos at = p.blockPosition();
                    // the self-test's field of stone pillars (0.16.0) stands around the world's spawn: clear the ground the
                    // maids are put on (the player spawns at a random spot nearby; once Marisa was put into a pillar and
                    // suffocated, failing 47 checks)
                    for (BlockPos c : BlockPos.betweenClosed(at.offset(-24, 0, -12), at.offset(24, 12, 44))) {
                        if (!level.getBlockState(c).isAir()) level.setBlock(c, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    }
                    p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 10);
                    EntityMaid a = maid(level, p, at.offset(0, 0, 3), "Reimu", true);
                    EntityMaid b = maid(level, p, at.offset(4, 0, 12), "Marisa", true);
                    maid(level, p, at.offset(-6, 0, 28), "Sakuya", true);
                    maid(level, p, at.offset(-2, 0, 6), "Youmu", false);
                    reimu = a.getUUID();
                    marisa = b.getUUID();
                    var ca = a.getAiChatManager();
                    ca.addUserHistory("Good morning! Could you tidy the storage room today?");
                    ca.addAssistantHistory("Of course! I'll sort the chests by the stairs first, then sweep the floor.---Of course!");
                    ca.addUserHistory("Thanks. Anything you need for it?");
                    ca.addAssistantHistory("", List.of(new com.google.gson.Gson().fromJson(
                            "{\"id\":\"c1\",\"type\":\"function\",\"function\":{\"name\":\"look_around\",\"arguments\":\"{}\"}}",
                            com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.ToolCall.class)));
                    ca.addToolHistory("{\"light\":4}", "c1");
                    ca.addAssistantHistory("A few more torches would help. The corner by the furnace is rather dark, and I keep bumping into the barrels there.");
                    var cb = b.getAiChatManager();
                    cb.addUserHistory("Marisa, did you finish the mine shaft?");
                    cb.addAssistantHistory("Almost! Two more ladders and it's done, ze!");
                });
                case 60 -> server.execute(() -> { // 0.21.6: two places for the map: the household's and a maid's own
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    var pl = local.maidbrain.world.Places.get(server);
                    String dim = p.level().dimension().location().toString();
                    pl.mark(p.getUUID(), new local.maidbrain.world.Places.Place("xaero porch", dim, p.blockPosition().offset(2, 0, 2), "", "Reimu", 1));
                    pl.mark(p.getUUID(), new local.maidbrain.world.Places.Place("xaero camp", dim, p.blockPosition().offset(-5, 0, 9), "", "Reimu", 1,
                            new local.maidbrain.world.Places.Terms(true, reimu.toString(), 0, "", "")));
                });
                case 95 -> {
                    if (net.neoforged.fml.ModList.get().isLoaded("xaerominimap")) {
                        List<String> names = local.maidbrain.client.XaeroPlaces.names();
                        check("map (0.21.6): her places are waypoints in a \"Maid Brain\" set on Xaero's Minimap", names != null && names.contains("xaero porch")
                                && names.contains("xaero camp"), names);
                    } else check("map (0.21.6): Xaero's Minimap isn't in this run (put its jar in run-client/mods)", false, "");
                    server.execute(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                        local.maidbrain.world.Places.get(server).remove(p.getUUID(), "xaero porch");
                        local.maidbrain.world.Places.get(server).remove(p.getUUID(), "xaero camp");
                    });
                }
                case 150 -> {
                    if (net.neoforged.fml.ModList.get().isLoaded("xaerominimap")) {
                        List<String> names = local.maidbrain.client.XaeroPlaces.names();
                        List<local.maidbrain.world.Places.Place> back = local.maidbrain.world.MapWaypoints.places(server, mc.player.getUUID());
                        check("map (0.21.6): forgotten places leave the set; the set isn't read back as map places", names != null && !names.contains("xaero porch")
                                && !names.contains("xaero camp") && back.stream().noneMatch(x -> x.name().startsWith("xaero ")), names + " | " + back);
                    }
                }
                case 100 -> MaidBrainScreen.open(null);
                case 170 -> shot("01_chat_screen");
                case 200 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    check("chat screen open, nearest maid (Reimu) shown", s != null && reimu.equals(call(s, "viewed", new Class<?>[0])), s);
                    call(s, "select", new Class<?>[]{UUID.class, boolean.class}, marisa, true);
                    EditBox input = (EditBox) field(s, "input");
                    input.setValue("Good evening, everyone! Dinner is at seven.");
                }
                case 240 -> shot("02_two_maids_typing");
                case 270 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    @SuppressWarnings("unchecked")
                    java.util.Set<UUID> recipients = (java.util.Set<UUID>) field(s, "recipients");
                    check("two recipients selected", recipients.size() == 2 && recipients.contains(reimu) && recipients.contains(marisa), recipients);
                    call(s, "send", new Class<?>[0]);
                    EditBox input = (EditBox) field(s, "input");
                    check("input cleared after sending", input.getValue().isEmpty(), input.getValue());
                }
                case 300 -> {
                    // the local LLM stand-in answers after 2.5 s
                    shot("03_thinking");
                    check("both maids thinking while TLM waits for the LLM", waiting().keySet().containsAll(List.of(reimu, marisa)), waiting().keySet());
                }
                case 380 -> {
                    // These maids had no character setting: TLM's first call wrote one (with the maid's own name and
                    // model description, which Tell Maids got wrong) and told the player, without answering.
                    Object notice = staticField("notice");
                    check("first message: TLM wrote the missing character settings and said so", notice instanceof Component c
                            && c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                            && t.getKey().equals("ai.touhou_little_maid.chat.llm.auto_gen_setting"), notice);
                    check("first message: nobody left thinking", waiting().isEmpty(), waiting().keySet());
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    ((EditBox) field(s, "input")).setValue("Good evening, everyone! Dinner is at seven.");
                    call(s, "send", new Class<?>[0]);
                }
                case 500 -> {
                    shot("04_replies");
                    check("replies arrived: nobody thinking any more", waiting().isEmpty(), waiting().keySet());
                    List<?> lines = (List<?>) histories().get(marisa);
                    String last = lines == null || lines.isEmpty() ? "" : lines.getLast().toString();
                    check("Marisa's reply shows in the screen (her history was pushed)", last.contains("role=MAID") && last.contains("Dinner at seven, understood!"), last);
                    check("Reimu's reply marked unread (she isn't the one shown)", unread().contains(reimu), unread());
                    int tokens = (int) staticField("tokens");
                    check("TLM counted the tokens, and the screen shows them", tokens > 0, tokens);
                    // Next: TLM stopping early. A budget of 1 token is already spent, so TLM refuses at once.
                    server.execute(() -> com.github.tartaricacid.touhoulittlemaid.config.subconfig.AIConfig.MAX_TOKENS_PER_PLAYER.set(1));
                }
                case 510 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    ((EditBox) field(s, "input")).setValue("One more thing...");
                    call(s, "send", new Class<?>[0]);
                }
                case 550 -> {
                    shot("05_token_limit");
                    check("TLM's early stop: nobody left thinking", waiting().isEmpty(), waiting().keySet());
                    Object notice = staticField("notice");
                    check("TLM's notice shows in the screen", notice instanceof Component c
                            && c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                            && t.getKey().equals("message.touhou_little_maid.ai_chat.max_tokens_limit"), notice);
                    server.execute(() -> com.github.tartaricacid.touhoulittlemaid.config.subconfig.AIConfig.MAX_TOKENS_PER_PLAYER.set(Integer.MAX_VALUE));
                }
                case 570 -> {
                    check("screen still open after sending", mc.screen instanceof MaidBrainScreen, mc.screen);
                    mc.setScreen(new InventoryScreen(mc.player));
                }
                case 620 -> shot("06_inventory");
                case 640 -> {
                    var inv = (InventoryScreen) mc.screen;
                    boolean found = inv.children().stream().anyMatch(c -> c.getClass().getSimpleName().equals("InventoryButton"));
                    check("inventory button present", found, inv.children().size());
                    mc.setScreen(null);
                    server.execute(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                        EntityMaid a = (EntityMaid) p.serverLevel().getEntity(reimu);
                        a.openMaidGui(p);
                    });
                }
                case 700 -> shot("07_maid_screen");
                case 720 -> {
                    check("TLM's maid screen open", mc.screen instanceof AbstractMaidContainerGui<?>, mc.screen);
                    var gui = (AbstractMaidContainerGui<?>) mc.screen;
                    AbstractWidget b = gui.getEventAddButtons().get(ChatButtons.MAID_SCREEN_BUTTON);
                    check("our button added through TLM's event", b != null, gui.getEventAddButtons().keySet());
                    AbstractWidget ai = gui.getEventAddButtons().get(ChatButtons.MAID_SCREEN_AI_BUTTON);
                    check("the AI chat button is there too, active, left of the chat button", ai != null && ai.active
                            && b != null && ai.getX() == b.getX() - 10 && ai.getY() == b.getY(), ai == null ? "-" : ai.getX() + "," + ai.getY());
                    if (b instanceof Button btn) btn.onPress();
                }
                case 780 -> shot("08_from_maid_screen");
                case 800 -> {
                    MaidBrainScreen s = mc.screen instanceof MaidBrainScreen x ? x : null;
                    check("maid screen button opens the chat with that maid", s != null
                            && reimu.equals(call(s, "viewed", new Class<?>[0])), mc.screen);
                    check("the container was closed properly", mc.player.containerMenu == mc.player.inventoryMenu, mc.player.containerMenu);
                    check("Reimu's reply no longer unread once she's shown", !unread().contains(reimu), unread());
                }
                case 820 -> server.execute(() -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE));
                // In creative, the inventory key's InventoryScreen hands over to the creative screen.
                case 840 -> mc.setScreen(new InventoryScreen(mc.player));
                case 860 -> {
                    var cs = (net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) mc.screen;
                    call(cs, "selectTab", new Class<?>[]{net.minecraft.world.item.CreativeModeTab.class}, tab(net.minecraft.world.item.CreativeModeTab.Type.INVENTORY));
                }
                case 900 -> shot("09_creative_inventory");
                case 910 -> {
                    var cs = (net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) mc.screen;
                    check("creative: button shown on the survival inventory tab", cs.isInventoryOpen() && ourButtonVisible(cs), cs.isInventoryOpen());
                    call(cs, "selectTab", new Class<?>[]{net.minecraft.world.item.CreativeModeTab.class}, tab(net.minecraft.world.item.CreativeModeTab.Type.CATEGORY));
                }
                case 930 -> {
                    var cs = (net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) mc.screen;
                    check("creative: button hidden on the other tabs", !cs.isInventoryOpen() && !ourButtonVisible(cs), cs.isInventoryOpen());
                    mc.setScreen(null);
                    server.execute(() -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.SURVIVAL));
                }
                case 950 -> MaidBrainScreen.open(null);
                case 970 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    EditBox input = (EditBox) field(s, "input");
                    input.setValue("Not quite sure yet. What do you think we should do about the storage room, and the barrels by the furnace?");
                    input.moveCursorToEnd(false);
                    input.setFocused(false);
                    input.setFocused(true); // the cursor shows for the first 300 ms after focusing
                    shot("10_long_input");
                    int textRight = mc.font.width(mc.font.plainSubstrByWidth(input.getValue().substring(displayPos(input)), input.getInnerWidth()));
                    check("long input: text plus the '_' cursor fit inside the box", 4 + textRight + mc.font.width("_") <= input.getWidth() - 1,
                            (4 + textRight + mc.font.width("_")) + " <= " + (input.getWidth() - 1));
                }
                // --- the console: two ticked maids, real button presses and picker clicks ---------------------
                case 1000 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    ((EditBox) field(s, "input")).setValue("");
                    @SuppressWarnings("unchecked")
                    java.util.Set<UUID> recipients = (java.util.Set<UUID>) field(s, "recipients");
                    if (!recipients.contains(reimu)) call(s, "select", new Class<?>[]{UUID.class, boolean.class}, reimu, true);
                    if (!recipients.contains(marisa)) call(s, "select", new Class<?>[]{UUID.class, boolean.class}, marisa, true);
                    Button stay = (Button) field(s, "followButton");
                    check("console: button offers 'Stay home' while she follows", stay.getMessage().getString().equals("Stay home"), stay.getMessage().getString());
                    stay.onPress();
                }
                case 1040 -> {
                    shot("11_console_staying");
                    boolean[] home = new boolean[2];
                    server.submit(() -> {
                        var lvl = server.getPlayerList().getPlayers().getFirst().serverLevel();
                        home[0] = ((EntityMaid) lvl.getEntity(reimu)).isHomeModeEnable();
                        home[1] = ((EntityMaid) lvl.getEntity(marisa)).isHomeModeEnable();
                    }).join();
                    check("console: 'Stay home' applied to both ticked maids", home[0] && home[1], home[0] + "," + home[1]);
                    Button follow = (Button) field((MaidBrainScreen) mc.screen, "followButton");
                    check("console: the button now offers 'Follow'", follow.getMessage().getString().equals("Follow"), follow.getMessage().getString());
                    ((Button) field(mc.screen, "taskButton")).onPress();
                }
                case 1090 -> frameShot("12_task_picker"); // 0.17.4: the whole frame (the picker is under the mouse now, with its tooltip)
                case 1100 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    clickPopupEntry(s, "touhou_little_maid:grass");
                }
                case 1140 -> {
                    String[] tasks = new String[2];
                    server.submit(() -> {
                        var lvl = server.getPlayerList().getPlayers().getFirst().serverLevel();
                        tasks[0] = ((EntityMaid) lvl.getEntity(reimu)).getTask().getUid().toString();
                        tasks[1] = ((EntityMaid) lvl.getEntity(marisa)).getTask().getUid().toString();
                    }).join();
                    check("task picker: clicking 'grass' set it for both ticked maids", tasks[0].equals("touhou_little_maid:grass")
                            && tasks[1].equals("touhou_little_maid:grass"), tasks[0] + "," + tasks[1]);
                    ((Button) field(mc.screen, "scheduleButton")).onPress();
                }
                case 1170 -> shot("13_schedule_picker");
                case 1180 -> clickPopupEntry((MaidBrainScreen) mc.screen, "NIGHT");
                case 1220 -> {
                    String[] sch = new String[2];
                    server.submit(() -> {
                        var lvl = server.getPlayerList().getPlayers().getFirst().serverLevel();
                        sch[0] = ((EntityMaid) lvl.getEntity(reimu)).getSchedule().name();
                        sch[1] = ((EntityMaid) lvl.getEntity(marisa)).getSchedule().name();
                    }).join();
                    check("schedule picker: night shift for both", sch[0].equals("NIGHT") && sch[1].equals("NIGHT"), sch[0] + "," + sch[1]);
                    ((Button) field(mc.screen, "sitButton")).onPress();
                }
                case 1260 -> {
                    shot("14_console_sitting");
                    boolean[] sit = new boolean[1];
                    server.submit(() -> sit[0] = ((EntityMaid) server.getPlayerList().getPlayers().getFirst().serverLevel().getEntity(reimu)).isMaidInSittingPose()).join();
                    check("console: 'Sit' applied", sit[0], sit[0]);
                }
                // --- 0.3.0: reports, food, Self-Talk lines -----------------------------------------------------
                case 1280 -> {
                    mc.setScreen(null);
                    server.submit(() -> {
                        var lvl = server.getPlayerList().getPlayers().getFirst().serverLevel();
                        EntityMaid m = (EntityMaid) lvl.getEntity(marisa);
                        m.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 3));
                        // Self-Talk's archive, as its own services fill it (they're off by default; the lines are added directly)
                        EntityMaid r = (EntityMaid) lvl.getEntity(reimu);
                        var archive = com.maidmod.selftalk.AutonomousChatHistoryHost.of(r);
                        long t = lvl.getGameTime();
                        archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.SELF_TALK, r.getUUID(), "Reimu", t,
                                "The storage room is finally tidy. Maybe a cup of tea now...", null);
                        archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.INTER_CHAT, m.getUUID(), "Marisa", t,
                                "Reimu! Did you see where I left my ladders, ze?", null);
                        archive.append(com.maidmod.selftalk.AutonomousChatRecord.Source.INTER_CHAT, r.getUUID(), "Reimu", t,
                                "By the furnace, next to the barrels I keep bumping into.", null);
                    }).join();
                }
                case 1300 -> hurt(server, marisa, 12);
                case 1310 -> check("worded report: the toast waits for her words", mc.getToasts().getToast(
                        (Class) Class.forName("local.maidbrain.client.ReportToast"), net.minecraft.client.gui.components.toasts.Toast.NO_TOKEN) == null, "no toast yet");
                case 1380 -> {
                    frameShot("15_report_toast");
                    Object toast = mc.getToasts().getToast((Class) Class.forName("local.maidbrain.client.ReportToast"), net.minecraft.client.gui.components.toasts.Toast.NO_TOKEN);
                    check("report while the screen is closed: a toast", toast != null, toast);
                    Object text = toast == null ? null : field(toast, "text");
                    check("worded report: the toast shows her words (from the LLM stand-in)", text instanceof Component c
                            && c.getString().startsWith("Ow, that hurt, Master!"), text);
                    check("report while the screen is closed: Marisa marked unread", unread().contains(marisa), unread());
                }
                case 1400 -> MaidBrainScreen.open(marisa);
                case 1460 -> {
                    shot("16_report_in_history");
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    check("opened on Marisa", marisa.equals(call(s, "viewed", new Class<?>[0])), call(s, "viewed", new Class<?>[0]));
                    List<?> ml = lines(marisa);
                    String rep = ml.size() < 2 ? "" : ml.get(ml.size() - 2).toString();
                    String words = ml.isEmpty() ? "" : ml.getLast().toString();
                    check("her history shows the report", rep.contains("role=REPORT") && rep.contains("tag=hurt_half"), rep);
                    check("worded report: her words right below it, as her line", words.contains("role=MAID") && words.contains("tag=report")
                            && words.contains("Ow, that hurt, Master!"), words);
                    check("worded report: the remembered event isn't shown as your message", ml.stream().noneMatch(l -> l.toString().contains("[Maid Brain event")), ml.size());
                    String[] hist = new String[2];
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.getPlayerList().getPlayers().getFirst().serverLevel().getEntity(marisa);
                        var d = m.getAiChatManager().getHistory().getDeque();
                        hist[0] = d.peekFirst().message();
                        hist[1] = new java.util.ArrayList<>(d).get(1).message();
                    }).join();
                    check("worded report: she remembers it (event and her words in her TLM history)", hist[0].startsWith("Ow, that hurt, Master!")
                            && hist[1].startsWith(local.maidbrain.report.ReportWording.MARKER), hist[1] + " / " + hist[0]);
                    Method entry = Class.forName("local.maidbrain.client.ClientState").getDeclaredMethod("entry", UUID.class);
                    entry.setAccessible(true);
                    var st = ((local.maidbrain.net.Payloads.MaidEntry) entry.invoke(null, marisa)).status();
                    check("status: her food (3 bread) and health after the hurt", st.food() == 3 && st.health() >= 8 && st.health() <= 14, st); // 8 after the hurt; she regenerates a little in 160 ticks
                    var rst = ((local.maidbrain.net.Payloads.MaidEntry) entry.invoke(null, reimu)).status();
                    check("status: Reimu has no food", rst.food() == 0, rst);
                }
                case 1470 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    call(s, "select", new Class<?>[]{UUID.class, boolean.class}, reimu, false);
                }
                case 1520 -> {
                    shot("17_self_talk");
                    check("Reimu's history has the three Self-Talk lines", count(reimu, "SELF") == 3, count(reimu, "SELF"));
                    String selfLines = lines(reimu).stream().filter(l -> l.toString().contains("role=SELF")).map(Object::toString).toList().toString();
                    check("Self-Talk lines carry source and speaker", selfLines.contains("tag=self_talk|Reimu") && selfLines.contains("tag=inter_chat|Marisa"), selfLines);
                }
                case 1530 -> hurt(server, marisa, 5);
                case 1600 -> {
                    shot("18_report_notice");
                    Object notice = staticField("notice");
                    check("another maid's report while the screen is open: the notice line (once her words came)", notice instanceof Component c
                            && c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                            && t.getKey().equals("maidbrain.screen.report"), notice);
                    check("... and she's marked unread", unread().contains(marisa), unread());
                    check("... and no toast while the screen is open (the earlier one has gone)", mc.getToasts().getToast((Class) Class.forName("local.maidbrain.client.ReportToast"),
                            net.minecraft.client.gui.components.toasts.Toast.NO_TOKEN) == null, "toasts");
                }
                // --- 0.4.1: TLM's AI chat screen from Maid Brain ---------------------------------------------
                case 1620 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    Button ai = (Button) field(s, "aiButton");
                    check("console: the 'AI' button is active for the maid shown", ai.active && ai.getMessage().getString().startsWith("AI"),
                            ai.getMessage().getString());
                    ai.onPress();
                }
                case 1660 -> {
                    shot("19_tlm_ai_chat");
                    boolean tlm = mc.screen instanceof com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.ai.AIChatScreen c
                            && reimu.equals(c.getMaid().getUUID());
                    check("console 'AI': TLM's own AI chat screen opens for the maid shown (Reimu)", tlm, mc.screen);
                }
                case 1680 -> {
                    mc.setScreen(null);
                    server.execute(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                        // Reimu: 3 blocks away (Marisa's 13 is past the container's reach)
                        ((EntityMaid) p.serverLevel().getEntity(reimu)).openMaidGui(p);
                    });
                }
                case 1730 -> {
                    var gui = (AbstractMaidContainerGui<?>) mc.screen;
                    if (gui.getEventAddButtons().get(ChatButtons.MAID_SCREEN_AI_BUTTON) instanceof Button b) b.onPress();
                }
                case 1770 -> {
                    shot("20_tlm_ai_chat_from_maid_screen");
                    boolean tlm = mc.screen instanceof com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.ai.AIChatScreen c
                            && reimu.equals(c.getMaid().getUUID());
                    check("maid screen AI button: TLM's AI chat screen opens for that maid", tlm, mc.screen);
                    check("... and the maid's container was closed properly", mc.player.containerMenu == mc.player.inventoryMenu, mc.player.containerMenu);
                }
                case 1800 -> {
                    // Notices: Personality's prompt injection reported on (the server's seam; Personality isn't loaded here)
                    if (mc.screen != null) mc.setScreen(null);
                    realPromptInject = local.maidbrain.server.Alerts.promptInject;
                    local.maidbrain.server.Alerts.promptInject = () -> true;
                    MaidBrainScreen.open(null);
                }
                case 1860 -> {
                    Class<?> cs = Class.forName("local.maidbrain.client.ClientState");
                    List<?> alerts = (List<?>) staticField(cs, "alerts");
                    boolean open = (Boolean) staticField(cs, "alertsOpen");
                    check("notices: the server's notice arrives with the maid list and opens the section the first time",
                            alerts.size() == 1 && open && alerts.getFirst().toString().contains("personality_prompt_inject"), alerts + " open=" + open);
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int py = (int) field(s, "py"), ph = (int) field(s, "ph"), box = (int) field(s, "alertBoxH");
                    check("notices: the section sits under the panel, inside the window (the panel moved up for it)",
                            box > 20 && py + ph + 12 + box <= s.height && py >= 4, "py=" + py + " ph=" + ph + " box=" + box + " h=" + s.height);
                    shot("21_notices_open");
                }
                case 1880 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int px = (int) field(s, "px"), py = (int) field(s, "py"), ph = (int) field(s, "ph");
                    s.mouseClicked(px + 6 + 5, py + ph + 5, 0);
                    s.mouseReleased(px + 6 + 5, py + ph + 5, 0);
                }
                case 1890 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    boolean open = (Boolean) staticField(Class.forName("local.maidbrain.client.ClientState"), "alertsOpen");
                    int box = (int) field(s, "alertBoxH");
                    check("notices: a click on the tab folds the section (only the tab stays)", !open && box == 0, "open=" + open + " box=" + box);
                    shot("22_notices_closed");
                    local.maidbrain.server.Alerts.promptInject = () -> false;
                }
                case 1960 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    List<?> alerts = (List<?>) staticField(Class.forName("local.maidbrain.client.ClientState"), "alerts");
                    int py = (int) field(s, "py"), ph = (int) field(s, "ph");
                    check("notices: gone once the setting is off; the panel is centred again", alerts.isEmpty() && py == (s.height - ph) / 2,
                            alerts + " py=" + py + " ph=" + ph);
                    local.maidbrain.server.Alerts.promptInject = realPromptInject;
                }
                // --- 0.8.0: her journal ------------------------------------------------------------------------
                case 1980 -> server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    EntityMaid r = (EntityMaid) p.serverLevel().getEntity(reimu);
                    local.maidbrain.journal.Journal.add(server, reimu, "told", local.maidbrain.journal.Journal.SELF,
                            "Master told me the spare iron is in the north chest of the storeroom.", 4, null, null);
                    local.maidbrain.journal.Journal.add(r, "saw", local.maidbrain.journal.Journal.SENSOR, "Threat: a Zombie, 9 blocks away.", 3, true);
                    local.maidbrain.journal.Journal.add(server, reimu, "felt", local.maidbrain.journal.Journal.SELF, "Glad the garden is finally planted.", 2, null, null);
                    local.maidbrain.journal.Journal.add(server, reimu, "diary", local.maidbrain.journal.Journal.DIARY,
                            "Quiet day. I planted the garden with Master and kept an eye on the zombie by the fence.", 2, null, null);
                    // Marisa's diary through the real request path: her LLM site is the stand-in
                    EntityMaid m = (EntityMaid) p.serverLevel().getEntity(marisa);
                    diaryStarted = local.maidbrain.journal.Diary.maybeWrite(m);
                });
                case 1990 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    call(s, "select", new Class<?>[]{UUID.class, boolean.class}, reimu, false);
                    int[] t = (int[]) call(s, "tabs", new Class<?>[0]);
                    check("journal: the Chat, Journal and Mind tabs for the maid shown, at the right of the 'To:' line", t != null && t[5] == (int) field(s, "cx") + (int) field(s, "cw")
                            && t[0] > (int) field(s, "cx"), t == null ? "-" : java.util.Arrays.toString(t));
                    int ty = (int) field(s, "cy") + 4;
                    s.mouseClicked(t[2] + 2, ty, 0); // a click on "Journal"
                }
                case 2040 -> {
                    shot("23_journal");
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    Map<?, ?> journals = (Map<?, ?>) staticField(Class.forName("local.maidbrain.client.ClientState"), "JOURNALS");
                    List<?> shown = (List<?>) call(s, "journalLines", new Class<?>[0]);
                    String text = shown.stream().map(l -> {
                        StringBuilder sb = new StringBuilder();
                        ((net.minecraft.util.FormattedCharSequence) l).accept((i, st, c) -> {
                            sb.appendCodePoint(c);
                            return true;
                        });
                        return sb.toString();
                    }).collect(java.util.stream.Collectors.joining("\n"));
                    check("journal: her entries reach the screen, read only, in place of the conversation", journals.containsKey(reimu)
                            && (Boolean) call(s, "journalShown", new Class<?>[0]) && text.contains("north chest") && text.contains("Diary:")
                            && text.matches("(?s).*— Day \\d+ —.*") && text.matches("(?s).*Zombie, 9 blocks away\\.\\s\\(-?\\d+\\s-?\\d+\\s-?\\d+\\).*"), text);
                    check("diary: Marisa's diary request went out (her LLM site is the stand-in)", diaryStarted, diaryStarted);
                }
                case 2050 -> server.execute(() -> local.maidbrain.journal.Journal.add(server, reimu, "thought", local.maidbrain.journal.Journal.SELF,
                        "The north chest is nearly full; ask Master for another.", 3, null, null));
                case 2140 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    var c = ((Map<?, ?>) staticField(Class.forName("local.maidbrain.client.ClientState"), "JOURNALS")).get(reimu);
                    check("journal: a new entry arrives while it's open (polled)", c != null && c.toString().contains("nearly full"), c);
                    List<local.maidbrain.journal.Journal.Entry> md = new java.util.ArrayList<>();
                    server.submit(() -> md.addAll(local.maidbrain.journal.Journal.entries(server, marisa))).join();
                    List<local.maidbrain.journal.Journal.Entry> fromDiary = md.stream().filter(je -> je.source().equals("diary")).toList();
                    check("diary: Marisa's answer came back through TLM's site and went into her journal (an entry, then the paragraph)",
                            fromDiary.size() == 2 && fromDiary.getFirst().kind().equals("told") && fromDiary.getFirst().text().startsWith("Master said dinner is at seven")
                                    && fromDiary.getLast().isDiary() && fromDiary.getLast().text().startsWith("A busy day of talking with Master."), fromDiary);
                    java.nio.file.Path log = java.nio.file.Path.of("/tmp/stub-requests.jsonl");
                    if (java.nio.file.Files.exists(log)) {
                        List<String> reqs = java.nio.file.Files.readAllLines(log);
                        String diaryReq = reqs.stream().filter(l -> l.contains("writing in your personal journal")).reduce((a, b2) -> b2).orElse("");
                        check("diary: the request carried her conversation and was sent without tools", diaryReq.contains("[YOUR MASTER]")
                                && diaryReq.contains("[YOU]") && !diaryReq.contains("\"tools\""), diaryReq.length());
                        check("context: her chats carried her journal line", reqs.stream().anyMatch(l -> l.contains("From her journal")), reqs.size());
                    }
                    call(s, "select", new Class<?>[]{UUID.class, boolean.class}, marisa, false);
                }
                case 2190 -> {
                    shot("24_journal_diary");
                    var c = ((Map<?, ?>) staticField(Class.forName("local.maidbrain.client.ClientState"), "JOURNALS")).get(marisa);
                    check("journal: switching maids shows hers (Marisa's diary)", c != null && c.toString().contains("A busy day of talking with Master."), c);
                }
                case 2200 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int[] t = (int[]) call(s, "tabs", new Class<?>[0]);
                    s.mouseClicked(t[0] + 2, (int) field(s, "cy") + 4, 0); // "Chat"
                    check("journal: the Chat tab goes back to the conversation", !(Boolean) call(s, "journalShown", new Class<?>[0]), "");
                }
                case 2210 -> server.execute(() -> {
                    // 0.9.0: errands with a real master (TLM finds the player itself) and the screen's status line.
                    ServerLevel sl = server.overworld();
                    EntityMaid m = (EntityMaid) sl.getEntity(marisa);
                    m.setInSittingPose(false); // she sits in this world; sitting refuses errands
                    var player = server.getPlayerList().getPlayers().getFirst();
                    String marked = local.maidbrain.world.WorldTools.mark(m, "client porch", "master", "");
                    check("errands: place_mark finds the real master (TLM's own owner lookup)", marked.startsWith("Marked \"client porch\" where your master stands ("
                            + player.blockPosition().getX() + ", "), marked);
                    m.setNoAi(true);
                    String noAi = local.maidbrain.world.WorldTools.goTo(m, "client porch", "return", 0);
                    check("errands: refused for a maid without AI (she couldn't take a step)", noAi.startsWith("You can't go: you can't move"), noAi);
                    m.setNoAi(false); // the test's maids are spawned without AI
                    BlockPos far = player.blockPosition().offset(40, 0, 0);
                    far = new BlockPos(far.getX(), sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, far.getX(), far.getZ()), far.getZ());
                    local.maidbrain.world.Places.get(server).mark(player.getUUID(), new local.maidbrain.world.Places.Place("far field", "minecraft:overworld", far, "", "test", 1));
                    errandFrom = Math.sqrt(m.blockPosition().distSqr(far));
                    errandTo = far;
                    String went = local.maidbrain.world.WorldTools.goTo(m, "far field", "return", 0);
                    check("errands: go_to_place starts for the real master's maid", went.startsWith("You're on your way to far field"), went);
                });
                case 2250 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    var st = (local.maidbrain.net.Payloads.Status) call(s, "viewedStatus", new Class<?>[0]);
                    check("errands: the screen's status line shows her errand", st != null && st.errand().startsWith("on her way to far field"), st == null ? null : st.errand());
                    frameShot("25_errand_status");
                }
                case 2260 -> server.execute(() -> {
                    EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                    double now = Math.sqrt(m.blockPosition().distSqr(errandTo));
                    check("errands: she's walking there (in 2.5 seconds, at least 3 blocks nearer)", now < errandFrom - 3, Math.round(errandFrom) + " -> " + Math.round(now)
                            + " | active " + m.getBrain().getActiveNonCoreActivity() + " | walk " + m.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)
                            + " | path " + m.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.PATH).isPresent() + " | sleeping " + m.isSleeping()
                            + " | passenger " + m.isPassenger() + " | noAi " + m.isNoAi() + " | sitting " + m.isMaidInSittingPose() + " | leashed " + m.isLeashed()
                            + " | cantReach " + m.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
                            + " | ticking " + server.overworld().isPositionEntityTicking(m.blockPosition()));
                    String stopped = local.maidbrain.world.WorldTools.cancel(m);
                    check("errands: cancel_errand stops it", stopped.startsWith("You stopped: on your way to far field"), stopped);
                    m.setInSittingPose(true);
                    m.setNoAi(true);
                    local.maidbrain.world.Places.get(server).forget(server.getPlayerList().getPlayers().getFirst().getUUID(), "far field");
                    local.maidbrain.world.Places.get(server).forget(server.getPlayerList().getPlayers().getFirst().getUUID(), "client porch");
                });
                case 2300 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    var st = (local.maidbrain.net.Payloads.Status) call(s, "viewedStatus", new Class<?>[0]);
                    check("errands: and the status line shows her task again", st != null && st.errand().isEmpty(), st == null ? null : st.errand());
                }
                case 2305 -> {
                    local.maidbrain.research.SoundCensus.start();
                    // The test client has no sound system (xvfb), so the event is posted as the sound engine would.
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.sound.PlaySoundEvent(null,
                            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f)));
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.sound.PlaySoundEvent(null,
                            new net.minecraft.client.resources.sounds.SimpleSoundInstance(net.minecraft.sounds.SoundEvents.BEACON_AMBIENT.getLocation(),
                                    net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f, net.minecraft.util.RandomSource.create(), true, 0,
                                    net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR, mc.player.getX(), mc.player.getY(), mc.player.getZ(), false)));
                    for (int i = 0; i < 2; i++) { // the same sound, played once (not looping) twice
                        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.sound.PlaySoundEvent(null,
                                new net.minecraft.client.resources.sounds.SimpleSoundInstance(net.minecraft.sounds.SoundEvents.BEACON_AMBIENT.getLocation(),
                                        net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f, net.minecraft.util.RandomSource.create(), false, 0,
                                        net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR, mc.player.getX(), mc.player.getY(), mc.player.getZ(), false)));
                    }
                }
                case 2310 -> {
                    String peek = local.maidbrain.research.SoundCensus.peek();
                    var file = local.maidbrain.research.SoundCensus.stop(null);
                    check("sound census: the client's own sounds too, marked when the server never played them",
                            peek.contains("\tminecraft:ui.button.click\tclient only") && file != null, peek);
                    check("sound census (0.11.1): a looping sound is marked as a loop; the sounds already playing can be listed",
                            peek.contains("\tminecraft:block.beacon.ambient\tclient only\tloop") && local.maidbrain.client.ClientSoundCensus.playing() != null, peek);
                    check("sound census (0.12.0): a sound played both ways is counted per kind", peek.contains("\tminecraft:block.beacon.ambient\tclient only\tloop 1; plain 2")
                            && peek.contains("\tminecraft:ui.button.click\tclient only\tplain 1"), peek);
                }
                case 2320 -> server.execute(() -> {
                    // 0.12.1: a reply that is a tool call written out as text (the stand-in answers "MARKUP PLEASE" with DSML)
                    EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                    var player = server.getPlayerList().getPlayers().getFirst();
                    m.getAiChatManager().chat("MARKUP PLEASE: go to the beach", new com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.ChatClientInfo(
                            "en_us", "Marisa", List.of()), player);
                });
                case 2420 -> {
                    String[] hist = new String[1];
                    Object[] rep = new Object[1];
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        hist[0] = m.getAiChatManager().getHistory().getDeque().stream().map(x -> x.role() + ": " + x.message()).toList().toString();
                        var player = server.getPlayerList().getPlayers().getFirst();
                        var all = local.maidbrain.report.ReportStore.get(server).of(player.getUUID(), marisa);
                        rep[0] = all.isEmpty() ? null : all.getLast();
                    }).join();
                    check("tool call as text (0.12.1): her reply isn't kept in her TLM history", !hist[0].contains("DSML") && hist[0].contains("MARKUP PLEASE"), hist[0]);
                    check("tool call as text: her master is told nothing was done, naming the tool", rep[0] instanceof local.maidbrain.report.ReportStore.Entry re
                            && re.kind().equals("tool_text") && re.text().getString().contains("(go_to_place)"), rep[0]);
                    List<?> ml = lines(marisa);
                    check("tool call as text: the screen shows the notice, not the markup", !ml.isEmpty() && ml.getLast().toString().contains("tag=tool_text")
                            && ml.stream().noneMatch(l -> l.toString().contains("DSML")), ml.isEmpty() ? "" : ml.getLast());
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        m.invulnerableTime = 0;
                        local.maidbrain.report.ReportTriggers.report(m, "hurt_half", Component.literal("Hurt: MARKUP PLEASE test."));
                    }).join();
                }
                case 2520 -> {
                    String[] hist = new String[1];
                    Object[] rep = new Object[1];
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        hist[0] = m.getAiChatManager().getHistory().getDeque().stream().map(x -> x.role() + ": " + x.message()).toList().toString();
                        var all = local.maidbrain.report.ReportStore.get(server).of(server.getPlayerList().getPlayers().getFirst().getUUID(), marisa);
                        rep[0] = all.isEmpty() ? null : all.getLast();
                    }).join();
                    check("tool call as text in a report's wording (0.12.1): the report keeps its own text, and nothing goes into her history",
                            rep[0] instanceof local.maidbrain.report.ReportStore.Entry re && re.text().getString().equals("Hurt: MARKUP PLEASE test.") && re.words().isEmpty()
                                    && !hist[0].contains("DSML") && !hist[0].contains("Hurt: MARKUP PLEASE test."), rep[0] + " | " + hist[0]);
                    List<?> ml = lines(marisa);
                    check("tool call as text in a report's wording: the screen shows the report, without words below it", !ml.isEmpty()
                            && ml.getLast().toString().contains("tag=hurt_half") && ml.stream().noneMatch(l -> l.toString().contains("DSML")), ml.isEmpty() ? "" : ml.getLast());
                }
                case 2530 -> server.submit(() -> {
                    // 0.13.0, the Mind tab: two errands lined up for Marisa (far enough to still be on them), and a chat with a real
                    // tool call (the stand-in's place_list)
                    ServerLevel sl = server.overworld();
                    EntityMaid m = (EntityMaid) sl.getEntity(marisa);
                    var player = server.getPlayerList().getPlayers().getFirst();
                    m.setInSittingPose(false);
                    m.setNoAi(false);
                    for (int i = 0; i < 2; i++) {
                        BlockPos far = player.blockPosition().offset(60, 0, i * 12);
                        far = new BlockPos(far.getX(), sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, far.getX(), far.getZ()), far.getZ());
                        local.maidbrain.world.Places.get(server).mark(player.getUUID(), new local.maidbrain.world.Places.Place(i == 0 ? "mind field" : "mind meadow",
                                "minecraft:overworld", far, "", "test", 1));
                    }
                    local.maidbrain.world.WorldTools.goTo(m, "mind field", "return", 0);
                    local.maidbrain.world.WorldTools.goTo(m, "mind meadow", "return", 0);
                    m.getAiChatManager().chat("TOOL PLEASE: what places do we have?", new com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.ChatClientInfo(
                            "en_us", "Marisa", List.of()), player);
                }).join();
                case 2540 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int[] t = (int[]) call(s, "tabs", new Class<?>[0]);
                    s.mouseClicked(t[4] + 2, (int) field(s, "cy") + 4, 0); // "Mind"
                    check("Mind (0.13.0): the third tab opens it", (Boolean) call(s, "mindShown", new Class<?>[0]), "");
                }
                case 2555 -> frameShot("26_mind_plan");
                case 2560 -> {
                    List<String> rows = mindRows();
                    check("Mind: Plan shows the errand she's on, its first step now, and the one waiting",
                            rows.stream().anyMatch(r -> r.startsWith("● Go to mind field") && r.endsWith("| now"))
                                    && rows.stream().anyMatch(r -> r.contains("▶ walk to mind field") && r.contains("to go"))
                                    && rows.stream().anyMatch(r -> (r.contains("↷ come back to you") || r.contains("↷ go back home")) && r.endsWith("| skipped: going straight on"))
                                    && rows.stream().anyMatch(r -> r.startsWith("○ Go to mind meadow") && r.endsWith("| 1st in line")), rows);
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    check("Mind: her status on one line, no console row", !((net.minecraft.client.gui.components.Button) field(s, "followButton")).visible
                            && (int) call(s, "boxTop", new Class<?>[0]) == (int) field(s, "cy") + 26, "");
                    Object p = field(s, "mindPanel");
                    int[] h = (int[]) call(p, "header", new Class<?>[]{int.class, int.class}, (int) field(s, "cx") + 2, (int) field(s, "cw") - 6);
                    s.mouseClicked(h[4] + 2, (int) call(s, "boxTop", new Class<?>[0]) + 3, 0); // "Details"
                    check("Mind: the Details switch", (Boolean) field(p, "details"), "");
                }
                case 2570 -> {
                    frameShot("27_mind_plan_details");
                    List<String> rows = mindRows();
                    check("Mind: Details shows the raw state: step types, places, the skip, her brain", rows.stream().anyMatch(r -> r.contains("GO_TO · minecraft:overworld"))
                            && rows.stream().anyMatch(r -> r.contains("RETURN") && r.contains("skip: queue not empty")) && rows.stream().anyMatch(r -> r.startsWith("Brain: activity")), rows);
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    Object p = field(s, "mindPanel");
                    int[] h = (int[]) call(p, "header", new Class<?>[]{int.class, int.class}, (int) field(s, "cx") + 2, (int) field(s, "cw") - 6);
                    s.mouseClicked(h[4] + 2, (int) call(s, "boxTop", new Class<?>[0]) + 3, 0); // Details off
                    s.mouseClicked(h[2] + 2, (int) call(s, "boxTop", new Class<?>[0]) + 3, 0); // "Trace"
                }
                case 2695 -> frameShot("28_mind_trace");
                case 2700 -> {
                    List<String> rows = mindRows();
                    String all = String.join("\n", rows);
                    int you = all.indexOf("» You: “TOOL PLEASE: what places do we have?”"), call = all.indexOf("→ place_list"),
                            result = all.indexOf("← Your household's places"), said = all.indexOf("« Marisa: “Here are our places, Master.");
                    check("Mind: Trace shows your message, her real tool call, its result and her words, together (through TLM's own path)",
                            you >= 0 && call > you && result > call && said > result && (all.indexOf("⚠ Report", you) < 0 || all.indexOf("⚠ Report", you) > said), all);
                    check("Mind: and what went before: the guard's catch, the report kept in its own words, the errands", all.contains("✕ her answer was a tool call written out as text (go_to_place)")
                            && all.contains("⚠ Report: Hurt: MARKUP PLEASE test.") && all.contains("● Errand started: go to mind field"), all);
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    @SuppressWarnings("unchecked") var cache = ((java.util.Map<UUID, ?>) staticField("MINDS")).get(marisa);
                    @SuppressWarnings("unchecked") var events = (List<local.maidbrain.net.Payloads.MindEvent>) call(cache, "events", new Class<?>[0]);
                    long flow = events.stream().filter(ev -> ev.kind().equals("you") && ev.text().startsWith("TOOL PLEASE")).map(local.maidbrain.net.Payloads.MindEvent::flow).findFirst().orElse(-1L);
                    @SuppressWarnings("unchecked") var open = (java.util.Set<Long>) field(p, "open");
                    open.add(flow); // open that conversation
                }
                case 2705 -> frameShot("29_mind_trace_opened");
                case 2710 -> {
                    List<String> rows = mindRows();
                    check("Mind: an opened conversation shows its requests, the call's JSON and id, and a link to the whole request",
                            rows.stream().anyMatch(r -> r.contains("→ asked her site: chat (tools offered)")) && rows.stream().anyMatch(r -> r.contains("{} · call_stub_"))
                                    && rows.stream().anyMatch(r -> r.contains("show the whole request")), rows);
                    String opened = String.join(" ", rows).replaceAll("\\s+", " ");
                    check("Mind (0.26.8): an opened conversation shows what her site counted for each answer: none for the tool call's, the cache's share for the last",
                            opened.contains("her site counted 120 tokens in (no cache figures), 30 out, for the chat")
                                    && opened.contains("her site counted 120 tokens in (96 from the cache, 24 not), 30 out, for the chat"), rows);
                    check("Mind (0.21.4): an errand's news is marked ✉, alarms (hurt) keep ⚠",
                            rows.stream().anyMatch(r -> r.contains("✉ Report: Went to mind field"))
                                    && rows.stream().filter(r -> r.contains("Report: Went to")).allMatch(r -> r.contains("✉ Report"))
                                    && rows.stream().filter(r -> r.contains("Report: Hurt") || r.contains("Report: Badly hurt")).allMatch(r -> r.contains("⚠ Report"))
                                    && rows.stream().anyMatch(r -> r.contains("⚠ Report: Hurt")), rows);
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    for (Object r : (List<?>) field(p, "rows")) {
                        Runnable click = (Runnable) call(r, "click", new Class<?>[0]);
                        StringBuilder b = new StringBuilder();
                        ((net.minecraft.util.FormattedCharSequence) call(r, "text", new Class<?>[0])).accept((i, st, cp) -> { b.appendCodePoint(cp); return true; });
                        if (click != null && b.toString().contains("show the whole request")) {
                            click.run();
                            break;
                        }
                    }
                }
                case 2755 -> frameShot("30_mind_full");
                case 2760 -> {
                    List<String> rows = mindRows();
                    String all = String.join("\n", rows);
                    String joined = String.join(" ", rows).replaceAll("\\s+", " "); // wrapped lines joined back (the splitter drops the space at a break)
                    boolean whole = all.contains("◂ back to the trace") && all.contains("To deepseek (") && rows.contains("[user]")
                            && joined.contains("TOOL PLEASE: what places do we have?");
                    if (!whole) SelfTest.LOG.info("[CLIENTTEST] (whole request rows: {})", rows);
                    check("Mind: the whole request: to her site, with the messages as sent", whole, rows.size() > 8 ? rows.subList(0, 8) : rows);
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    ((Runnable) call(((List<?>) field(p, "rows")).getFirst(), "click", new Class<?>[0])).run(); // back
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        local.maidbrain.world.WorldTools.cancel(m);
                        m.setInSittingPose(true);
                        m.setNoAi(true);
                        var owner = server.getPlayerList().getPlayers().getFirst().getUUID();
                        local.maidbrain.world.Places.get(server).forget(owner, "mind field");
                        local.maidbrain.world.Places.get(server).forget(owner, "mind meadow");
                    }).join();
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int[] t = (int[]) call(s, "tabs", new Class<?>[0]);
                    s.mouseClicked(t[0] + 2, (int) field(s, "cy") + 4, 0); // back to Chat
                    check("Mind: back to Chat, the console row is back", !(Boolean) call(s, "mindShown", new Class<?>[0])
                            && ((net.minecraft.client.gui.components.Button) field(s, "followButton")).visible, "");
                }
                case 2780 -> server.submit(() -> {
                    // 0.14.0, a report she can act on: an errand to a place named STEP PLEASE; its report's wording offers her tools,
                    // and the stand-in takes the plan's next step with a real go_to_place call (to the dock)
                    ServerLevel sl = server.overworld();
                    EntityMaid m = (EntityMaid) sl.getEntity(marisa);
                    var player = server.getPlayerList().getPlayers().getFirst();
                    m.setInSittingPose(false);
                    m.setNoAi(false);
                    for (int i = 0; i < 2; i++) {
                        BlockPos at = m.blockPosition().offset(i == 0 ? 4 : 7, 0, i == 0 ? 0 : 4);
                        at = new BlockPos(at.getX(), sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ());
                        local.maidbrain.world.Places.get(server).mark(player.getUUID(), new local.maidbrain.world.Places.Place(i == 0 ? "STEP PLEASE" : "dock",
                                "minecraft:overworld", at, "", "test", 1));
                    }
                    local.maidbrain.report.ReportWording.masterSpoke(m);
                    stepHistoryBefore = m.getAiChatManager().getHistory().getDeque().size();
                    local.maidbrain.world.WorldTools.goTo(m, "STEP PLEASE", "return", 0);
                }).join();
                case 3080 -> {
                    Object[] out = new Object[5];
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        var owner = server.getPlayerList().getPlayers().getFirst().getUUID();
                        var cur = local.maidbrain.world.Errands.get(m);
                        out[0] = local.maidbrain.report.ReportWording.selfStartedCount(m);
                        out[1] = cur == null ? null : cur.what;
                        List<String> hist = new java.util.ArrayList<>();
                        for (var x : m.getAiChatManager().getHistory().getDeque()) hist.addFirst(x.role() + ": " + x.message()
                                + (x.toolCalls() == null || x.toolCalls().isEmpty() ? "" : " [calls " + x.toolCalls().size() + "]"));
                        out[2] = hist;
                        out[3] = local.maidbrain.report.ReportStore.get(server).of(owner, marisa).stream()
                                .filter(r -> r.text().getString().startsWith("Went to STEP PLEASE")).findFirst().orElse(null);
                        out[4] = local.maidbrain.report.ReportStore.get(server).of(owner, marisa).stream()
                                .anyMatch(r -> r.text().getString().startsWith("Went to dock"));
                    }).join();
                    check("report with tools (0.14.0): she took the plan's next step herself (an errand to the dock, counted as her own)",
                            Integer.valueOf(1).equals(out[0]) && ("dock".equals(out[1]) || Boolean.TRUE.equals(out[4])), out[0] + " / " + out[1] + " / " + out[4]);
                    @SuppressWarnings("unchecked") List<String> hist = (List<String>) out[2];
                    int ev = -1;
                    for (int i = 0; i < hist.size(); i++) if (hist.get(i).contains("[Maid Brain event") && hist.get(i).contains("Went to STEP PLEASE")) ev = i;
                    boolean order = ev >= 0 && ev + 3 < hist.size() && hist.get(ev + 1).contains("[calls 1]") && hist.get(ev + 2).startsWith("TOOL")
                            && hist.get(ev + 2).contains("dock") && hist.get(ev + 3).contains("off to the dock next");
                    if (!order) SelfTest.LOG.info("[CLIENTTEST] (history: {})", hist.subList(Math.max(0, hist.size() - 8), hist.size()));
                    check("report with tools: her history reads event, call, result, words", order, ev < 0 ? "no event" : hist.subList(ev, Math.min(hist.size(), ev + 4)));
                    check("report with tools: the report got her words (after the tool round)", out[3] instanceof local.maidbrain.report.ReportStore.Entry re
                            && re.words().contains("off to the dock next"), out[3]);
                    boolean offered = false;
                    try {
                        for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of("/tmp/stub-requests.jsonl"))) {
                            if (line.contains("Went to STEP PLEASE") && line.contains("\"tools\"") && line.contains("go_to_place")) offered = true;
                        }
                    } catch (java.io.IOException ex) {
                        offered = false;
                    }
                    check("report with tools: the wording request offered her tools", offered, "stub log");
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        local.maidbrain.world.WorldTools.cancel(m);
                        m.setInSittingPose(true);
                        m.setNoAi(true);
                        var owner = server.getPlayerList().getPlayers().getFirst().getUUID();
                        local.maidbrain.world.Places.get(server).forget(owner, "STEP PLEASE");
                        local.maidbrain.world.Places.get(server).forget(owner, "dock");
                        local.maidbrain.report.ReportWording.masterSpoke(m);
                    }).join();
                }
                // --- 0.16.1: her path drawn as lines (/maidbrain path show ... search) -----------------------------
                case 3100 -> {
                    if (mc.screen != null) mc.setScreen(null);
                    mc.options.hideGui = true; // the world only, for the screenshot
                    mc.player.connection.sendCommand("maidbrain path show " + marisa + " search");
                }
                case 3110 -> server.submit(() -> {
                    ServerLevel sl = server.overworld();
                    EntityMaid m = (EntityMaid) sl.getEntity(marisa);
                    var player = server.getPlayerList().getPlayers().getFirst();
                    m.setInSittingPose(false);
                    m.setNoAi(false);
                    BlockPos at = m.blockPosition().offset(-14, 0, 9);
                    at = new BlockPos(at.getX(), sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ());
                    local.maidbrain.world.Places.get(server).mark(player.getUUID(), new local.maidbrain.world.Places.Place("lines spot", "minecraft:overworld", at, "", "test", 1));
                    local.maidbrain.world.WorldTools.goTo(m, "lines spot", "", 1);
                }).join();
                case 3112 -> server.submit(() -> {
                    // from above, looking down on her way (the player was among the pillars), back afterwards
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                    linesFrom = p.position();
                    p.connection.teleport(m.getX() - 4, m.getY() + 12, m.getZ() + 2, -60, 62);
                }).join();
                case 3135 -> server.submit(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    if (linesFrom != null) p.connection.teleport(linesFrom.x, linesFrom.y, linesFrom.z, p.getYRot(), 0);
                }).join();
                case 3124 -> frameShot("31_path_lines");
                case 3126 -> {
                    Class<?> pl = Class.forName("local.maidbrain.client.PathLines");
                    Map<?, ?> views = (Map<?, ?>) staticField(pl, "VIEWS");
                    Object v = views.isEmpty() ? null : views.values().iterator().next();
                    int steps = v == null ? 0 : ((int[]) v.getClass().getMethod("xs").invoke(v)).length;
                    int searched = v == null ? 0 : (int) v.getClass().getMethod("searched").invoke(v);
                    check("path lines (0.16.1): her path arrives on the client while she walks", views.size() == 1 && steps > 3, views.size() + " shown, " + steps + " steps");
                    check("path lines: with 'search', the blocks her search looked at too", searched > steps, searched + " searched");
                    check("path lines: her progress arrives every tick", !((Map<?, ?>) staticField(pl, "PROGRESS")).isEmpty(), "progress");
                }
                case 3130 -> {
                    mc.options.hideGui = false;
                    mc.player.connection.sendCommand("maidbrain path hide " + marisa);
                }
                case 3140 -> {
                    check("path lines: 'hide' takes them away", (int) Class.forName("local.maidbrain.client.PathLines").getMethod("shown").invoke(null) == 0, "shown");
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        local.maidbrain.world.WorldTools.cancel(m);
                        m.setInSittingPose(true);
                        m.setNoAi(true);
                        local.maidbrain.world.Places.get(server).forget(server.getPlayerList().getPlayers().getFirst().getUUID(), "lines spot");
                        local.maidbrain.report.ReportWording.masterSpoke(m);
                    }).join();
                }
                // ---- 0.17.0: the routine editor ----
                case 3150 -> server.submit(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    EntityMaid m = (EntityMaid) server.overworld().getEntity(reimu);
                    m.setInSittingPose(false);
                    m.setNoAi(false);
                    m.setFavorability(192); // level 2: her 7 × 7 grid
                    var places = local.maidbrain.world.Places.get(server);
                    BlockPos at = m.blockPosition();
                    places.mark(p.getUUID(), new local.maidbrain.world.Places.Place("field", "minecraft:overworld", at.offset(6, 0, 4), "", "test", 1));
                    places.mark(p.getUUID(), new local.maidbrain.world.Places.Place("shed", "minecraft:overworld", at.offset(-5, 0, 6), "", "test", 1));
                    var store = local.maidbrain.routines.RoutineStore.get(server);
                    var example = local.maidbrain.routine.ProgramJson.read("""
                            {"routine": "Morning harvest", "steps": [
                              {"do": "repeat", "times": 3, "steps": [
                                {"do": "go_to", "place": "field"},
                                {"do": "work_as", "task": "Farm", "hours": 0.25},
                                {"do": "if", "when": {">=": [{"in_bag": "Wheat"}, 32]},
                                 "then": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "shed"}]}]},
                              {"do": "report", "text": "Harvest done."}]}""").program();
                    local.maidbrain.routine.Layout.fit(example, 7);
                    store.put(p.getUUID(), "Morning harvest", local.maidbrain.routine.ProgramJson.write(example), "you", 1);
                    store.put(p.getUUID(), "Stroll", """
                            {"routine": "Stroll", "steps": [{"do": "go_to", "place": "field"}, {"do": "look_around"},
                              {"do": "stay", "hours": 0.4}, {"do": "go_to", "place": "shed"}]}""", "you", 1);
                }).join();
                case 3160 -> mc.setScreen(new local.maidbrain.client.RoutineScreen(reimu, Component.literal("Reimu"), null));
                case 3220 -> {
                    Object s = mc.screen;
                    check("routines (0.17.0): the editor opens with the household's first routine on her grid", s instanceof local.maidbrain.client.RoutineScreen
                            && "Morning harvest".equals(field(s, "loaded")) && (int) field(s, "grid") == 7, s == null ? null : field(s, "loaded"));
                    local.maidbrain.routine.Grid g = (local.maidbrain.routine.Grid) field(s, "board");
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Problem> ps = (List<local.maidbrain.routine.Problem>) field(s, "problems");
                    check("routines: the main tab's example laid out (17 pieces and its connectors), no problems", g.cells.size() >= 17
                            && ps.stream().noneMatch(local.maidbrain.routine.Problem::error), g.cells.size() + " cells, " + ps);
                }
                case 3225 -> frameShot("32_routine_editor");
                case 3226 -> { // 0.17.2: the editor grows with the screen (1920 × 1080 at GUI scale 2 is 960 × 540)
                    Object s = mc.screen;
                    ((net.minecraft.client.gui.screens.Screen) s).resize(mc, 960, 540);
                    net.minecraft.client.gui.components.Button task = (net.minecraft.client.gui.components.Button) field(s, "taskB");
                    check("routines (0.17.2): at 960 × 540 the editor is 900 × 520, with a wider list and palette and roomier buttons",
                            (int) field(s, "pw") == 900 && (int) field(s, "ph") == 520 && (int) field(s, "leftW") == 160 && (int) field(s, "rightW") == 180
                                    && task.getWidth() >= 100 && "Morning harvest".equals(field(s, "loaded"))
                                    && "Morning harvest".equals(((net.minecraft.client.gui.components.EditBox) field(s, "nameBox")).getValue())
                                    && !(boolean) field(s, "dirty"),
                            field(s, "pw") + " × " + field(s, "ph") + ", buttons " + task.getWidth() + ", " + field(s, "loaded"));
                    ((net.minecraft.client.gui.screens.Screen) s).resize(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                    check("routines: ... and as before at this window's size, its name kept (built again on a resize)", (int) field(s, "pw") == Math.min(mc.getWindow().getGuiScaledWidth() - 12, 900)
                            && "Morning harvest".equals(((net.minecraft.client.gui.components.EditBox) field(s, "nameBox")).getValue())
                            && (int) field(s, "leftW") == ((int) field(s, "pw") >= 760 ? 160 : 130), field(s, "pw"));
                }
                case 3230 -> call(mc.screen, "showJson", new Class<?>[]{boolean.class}, true);
                case 3240 -> frameShot("33_routine_json");
                case 3245 -> {
                    local.maidbrain.routine.Checker.Lookup lk = (local.maidbrain.routine.Checker.Lookup) call(mc.screen, "lookup", new Class<?>[0]);
                    check("routines (0.26.2): the editor's checks know item classes (the tags reach the client)", lk.itemClass("#c:seeds") > 0 && lk.itemClass("#c:no_such_tag") < 0
                            && lk.itemClasses().contains("#c:seeds"), lk.itemClass("#c:seeds"));
                    String json = ((net.minecraft.client.gui.components.MultiLineEditBox) field(mc.screen, "jsonBox")).getValue();
                    check("routines: the JSON view shows it without its cells", json.contains("\"do\": \"repeat\"") && !json.contains("\"at\""), json);
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, false);
                    check("routines: back to the grid, the same program keeps its cells", !(boolean) field(mc.screen, "jsonView")
                            && !(boolean) field(mc.screen, "dirty"), field(mc.screen, "dirty"));
                }
                case 3250 -> {
                    local.maidbrain.routine.Grid g = (local.maidbrain.routine.Grid) field(mc.screen, "board");
                    long k = g.cells.entrySet().stream().filter(en -> "field".equals(en.getValue().value)).findFirst().orElseThrow().getKey();
                    call(mc.screen, "remove", new Class<?>[]{int.class, int.class}, local.maidbrain.routine.Grid.x(k), local.maidbrain.routine.Grid.y(k));
                    @SuppressWarnings("unchecked") Map<Long, Boolean> marks = (Map<Long, Boolean>) field(mc.screen, "marks");
                    check("routines: a missing place marks its step in red", marks.containsValue(true), marks);
                }
                case 3255 -> frameShot("34_routine_problem");
                case 3260 -> {
                    call(mc.screen, "undo", new Class<?>[0]);
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Problem> ps = (List<local.maidbrain.routine.Problem>) field(mc.screen, "problems");
                    check("routines: Ctrl+Z puts it back", ps.stream().noneMatch(local.maidbrain.routine.Problem::error), ps);
                    call(mc.screen, "open", new Class<?>[]{String.class}, "Stroll");
                }
                case 3290 -> {
                    check("routines: another routine opens from the list", "Stroll".equals(field(mc.screen, "loaded")), field(mc.screen, "loaded"));
                    call(mc.screen, "act", new Class<?>[]{local.maidbrain.net.RoutinePayloads.Act.class}, local.maidbrain.net.RoutinePayloads.Act.RUN_ONCE);
                }
                case 3360 -> {
                    Object live = call(mc.screen, "liveCell", new Class<?>[0]);
                    String doing = server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(reimu);
                        local.maidbrain.world.Errand er = local.maidbrain.world.Errands.get(m);
                        return er == null ? "no errand" : er.step() == null ? "between steps" : er.step().type() + " " + er.step().label();
                    }).join();
                    check("routines: Run once starts her, and the piece she's on is lit (0.26.0: lit at some time since)", live != null || liveSeen.stream().anyMatch(l -> !l.endsWith(" -")),
                            RoutineClientLive() + ", seen " + liveSeen + ", now " + doing);
                }
                case 3362 -> frameShot("35_routine_live");
                case 3370 -> call(mc.screen, "act", new Class<?>[]{local.maidbrain.net.RoutinePayloads.Act.class}, local.maidbrain.net.RoutinePayloads.Act.STOP);
                case 3400 -> {
                    boolean idle = server.submit(() -> local.maidbrain.world.Errands.get((EntityMaid) server.overworld().getEntity(reimu)) == null).join();
                    check("routines: Stop stops her", idle, idle);
                    mc.setScreen(null);
                    server.submit(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(reimu);
                        m.getAiChatManager().chat("ROUTINE PLEASE: write a routine to check the field", new com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.ChatClientInfo(
                                "en_us", "Reimu", List.of()), player);
                    }).join();
                }
                case 3640 -> {
                    var drafted = server.submit(() -> local.maidbrain.routines.RoutineStore.get(server).find(server.getPlayerList().getPlayers().getFirst().getUUID(), "Field check")).join();
                    check("routines: her AI's draft, with an error (a place that isn't there), then fixed, is saved under her name",
                            drafted != null && drafted.now().author().equals("Reimu") && drafted.now().json().contains("\"field\""), drafted);
                    MaidBrainScreen.open(reimu);
                }
                case 3700 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int[] r = (int[]) call(s, "routinesLink", new Class<?>[0]);
                    int[] t = (int[]) call(s, "tabs", new Class<?>[0]);
                    net.minecraft.client.gui.components.Button ai = (net.minecraft.client.gui.components.Button) field(s, "aiButton");
                    check("routines: \"Routines\" left of the console's tabs, for the maid shown (the button row stays inside the panel)",
                            r != null && r[1] < t[0] && ai.getX() + ai.getWidth() <= (int) field(s, "cx") + (int) field(s, "cw"), r == null ? null : r[0] + ".." + r[1]);
                }
                case 3705 -> frameShot("36_console_routines");
                case 3710 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int[] r = (int[]) call(s, "routinesLink", new Class<?>[0]);
                    s.mouseClicked(r[0] + 2, (int) field(s, "cy") + 4, 0);
                    check("routines: ... opens the editor", mc.screen instanceof local.maidbrain.client.RoutineScreen, mc.screen);
                }
                case 3760 -> {
                    check("routines: her draft is in the list", local.maidbrain.client.RoutineClient.state != null
                            && local.maidbrain.client.RoutineClient.state.routines().stream().anyMatch(r -> r.name().equals("Field check") && r.author().equals("Reimu")),
                            local.maidbrain.client.RoutineClient.state);
                    mc.setScreen(null);
                }
                // ---- 0.17.3: the History screen, and the JSON view in colour ----
                case 3770 -> {
                    server.submit(() -> {
                        java.util.UUID owner = server.getPlayerList().getPlayers().getFirst().getUUID();
                        var store = local.maidbrain.routines.RoutineStore.get(server);
                        var mh = store.find(owner, "Morning harvest");
                        var p = local.maidbrain.routine.ProgramJson.read(mh.now().json()).program();
                        p.clearLayout();
                        store.put(owner, "Morning harvest", local.maidbrain.routine.ProgramJson.write(p).replace("0.25", "0.5"), "Reimu", 2);
                    }).join();
                    mc.setScreen(new local.maidbrain.client.RoutineScreen(reimu, Component.literal("Reimu"), null));
                }
                case 3800 -> {
                    Object s = mc.screen;
                    net.minecraft.client.gui.components.Button h = (net.minecraft.client.gui.components.Button) field(s, "historyB");
                    check("history (0.17.3): History in place of Revert, on with two versions kept", "Morning harvest".equals(field(s, "loaded")) && h.active,
                            field(s, "loaded") + ", " + h.active);
                    call(s, "openHistory", new Class<?>[0]);
                }
                case 3830 -> {
                    Object s = mc.screen;
                    @SuppressWarnings("unchecked") List<String> shown = s == null ? List.of() : (List<String>) call(s, "shown", new Class<?>[0]);
                    @SuppressWarnings("unchecked") List<local.maidbrain.net.RoutinePayloads.Row> rows = s == null ? List.of() : (List<local.maidbrain.net.RoutinePayloads.Row>) field(s, "rows");
                    check("history: the screen lists both versions, the one before chosen", s instanceof local.maidbrain.client.HistoryScreen && rows.size() == 2
                            && (int) field(s, "chosen") == 1 && rows.getFirst().same() && rows.getFirst().author().equals("Reimu"), rows);
                    check("history: ... compared with the one in use as steps: her work_as hours out, the old ones in",
                            shown.stream().anyMatch(l -> l.startsWith("OUT") && l.contains("work as")) && shown.stream().anyMatch(l -> l.startsWith("IN") && l.contains("work as"))
                                    && shown.stream().anyMatch(l -> l.startsWith("SAME") && l.contains("go to field")), shown);
                    check("history: ... Apply on", ((net.minecraft.client.gui.components.Button) field(s, "applyB")).active, "");
                }
                case 3835 -> frameShot("37_routine_history");
                case 3840 -> call(mc.screen, "apply", new Class<?>[0]);
                case 3880 -> {
                    var mh = server.submit(() -> local.maidbrain.routines.RoutineStore.get(server).find(server.getPlayerList().getPlayers().getFirst().getUUID(), "Morning harvest")).join();
                    check("history: Apply saved version 1 again as version 3, and the editor shows it", mh.now().n() == 3 && mh.now().from() == 1
                            && mh.now().json().contains("0.25") && mc.screen instanceof local.maidbrain.client.RoutineScreen
                            && "Morning harvest".equals(field(mc.screen, "loaded")) && !(boolean) field(mc.screen, "dirty"), mh.versions());
                    // 0.17.4: a layout of your own first: the whole routine one cell over (where the grid has room)
                    local.maidbrain.routine.Grid board = (local.maidbrain.routine.Grid) field(mc.screen, "board");
                    int grid = (int) field(mc.screen, "grid");
                    int maxX = board.cells.keySet().stream().mapToInt(local.maidbrain.routine.Grid::x).max().orElse(0);
                    int maxY = board.cells.keySet().stream().mapToInt(local.maidbrain.routine.Grid::y).max().orElse(0);
                    int dx = maxX < grid - 1 ? 1 : 0, dy = dx == 0 && maxY < grid - 1 ? 1 : 0;
                    var moved = new java.util.LinkedHashMap<Long, local.maidbrain.routine.Grid.Piece>();
                    board.cells.forEach((k, v) -> moved.put(local.maidbrain.routine.Grid.key(local.maidbrain.routine.Grid.x(k) + dx, local.maidbrain.routine.Grid.y(k) + dy), v));
                    board.cells.clear();
                    board.cells.putAll(moved);
                    call(mc.screen, "check", new Class<?>[]{boolean.class}, false);
                    cellsBefore = new java.util.HashMap<>();
                    board.cells.forEach((k, v) -> cellsBefore.put(k, v.type + ":" + v.name));
                    check("json (0.17.4): the routine moved by hand one cell over, and it still reads", dx + dy == 1 && field(mc.screen, "read") != null, dx + "," + dy);
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, true);
                }
                case 3885 -> frameShot("38_routine_json_colours");
                case 3890 -> {
                    Object box = field(mc.screen, "jsonBox");
                    check("history: the JSON view is the coloured box, nothing marked", box instanceof local.maidbrain.client.JsonBox && ((List<?>) field(box, "errors")).isEmpty(), box);
                    jsonBefore = ((local.maidbrain.client.JsonBox) box).getValue();
                    String broken = ((local.maidbrain.client.JsonBox) box).getValue().replaceFirst(",\\s*\\n", "\n");
                    ((local.maidbrain.client.JsonBox) box).setValue(broken);
                    boolean applied = (boolean) call(mc.screen, "applyJson", new Class<?>[0]);
                    check("history: broken JSON (a comma taken out): not applied, the place marked", !applied && !((List<?>) field(box, "errors")).isEmpty(), broken);
                }
                case 3895 -> frameShot("39_routine_json_error");
                case 3900 -> { // 0.17.4: a key it doesn't know isn't dropped on the way to the grid
                    local.maidbrain.client.JsonBox box = (local.maidbrain.client.JsonBox) field(mc.screen, "jsonBox");
                    String typo = jsonBefore.replace("\"place\": \"field\"", "\"palce\": \"field\"");
                    box.setValue(typo);
                    boolean applied = (boolean) call(mc.screen, "applyJson", new Class<?>[0]);
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Problem> ps = (List<local.maidbrain.routine.Problem>) field(mc.screen, "jsonProblems");
                    @SuppressWarnings("unchecked") List<int[]> marks = (List<int[]>) field(box, "errors");
                    check("json: a key it doesn't know: not applied, said with what it's close to, the key marked", !applied && typo.contains("palce") && ps.size() == 1
                            && ps.getFirst().line().contains("unknown part \"palce\" for go_to: did you mean place?") && marks.size() == 1
                            && typo.substring(marks.getFirst()[0], marks.getFirst()[1]).equals("\"palce\""), ps);
                    check("json: ... Save refuses it too", call(mc.screen, "currentJson", new Class<?>[]{boolean.class}, false) == null, "");
                }
                case 3905 -> frameShot("40_routine_json_unknown_key");
                case 3910 -> { // 0.17.4: only a value changed: your layout stays
                    local.maidbrain.client.JsonBox box = (local.maidbrain.client.JsonBox) field(mc.screen, "jsonBox");
                    box.setValue(jsonBefore.replace("0.25", "0.75"));
                    check("json: the mark and the message go when the text changes", ((List<?>) field(box, "errors")).isEmpty() && ((List<?>) field(mc.screen, "jsonProblems")).isEmpty(), "");
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, false); // the Grid button
                    boolean applied = !(boolean) field(mc.screen, "jsonView") && !((local.maidbrain.client.JsonBox) field(mc.screen, "jsonBox")).visible;
                    local.maidbrain.routine.Grid board = (local.maidbrain.routine.Grid) field(mc.screen, "board");
                    java.util.Map<Long, String> now = new java.util.HashMap<>();
                    board.cells.forEach((k, v) -> now.put(k, v.type + ":" + v.name));
                    String json = local.maidbrain.routine.ProgramJson.write((local.maidbrain.routine.Program) field(mc.screen, "read"));
                    check("json: only a value changed (¼ h to ¾ h): back on the grid your layout stays", applied && now.equals(cellsBefore) && json.contains("0.75"), now.size() + " cells; " + json);
                }
                case 3915 -> frameShot("41_routine_layout_kept");
                case 3918 -> { // 0.17.7: one Item icon and the list of every item from the one it holds; 0.17.8: how many is a number piece of its own
                    local.maidbrain.client.JsonBox box = (local.maidbrain.client.JsonBox) field(mc.screen, "jsonBox");
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, true);
                    box.setValue("{\"steps\": [{\"do\": \"take\", \"items\": {\"item\": \"Wheat Seeds\", \"count\": 8}, \"place\": \"field\"}]}");
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, false);
                    local.maidbrain.routine.Grid board = (local.maidbrain.routine.Grid) field(mc.screen, "board");
                    itemAt = null;
                    for (var en : board.cells.entrySet()) if (en.getValue().name.equals(local.maidbrain.routine.Grid.ITEM)) itemAt = en.getKey();
                    var piece = itemAt == null ? null : board.cells.get(itemAt);
                    Object count = itemAt == null ? null : call(mc.screen, "countPiece", new Class<?>[]{long.class, local.maidbrain.routine.Grid.Piece.class}, itemAt, piece);
                    check("items (0.17.8): the count is a number piece of its own, on the item piece's count side", piece != null && "Wheat Seeds".equals(piece.value)
                            && count instanceof local.maidbrain.routine.Grid.Piece cp && cp.name.equals("const") && Double.valueOf(8).equals(cp.value), itemAt + " " + count);
                    setField(mc.screen, "selected", itemAt);
                    call(mc.screen, "selectionChanged", new Class<?>[0]);
                    @SuppressWarnings("unchecked") List<local.maidbrain.world.ItemIndex.Entry> list = (List<local.maidbrain.world.ItemIndex.Entry>) field(mc.screen, "itemList");
                    int scroll = (int) field(mc.screen, "itemScroll");
                    check("items (0.17.7): selecting an item piece lists every item, from the one it holds (0.17.8: no \"all\"/\"taken\" rows for Take)", itemAt != null
                            && list.size() == local.maidbrain.world.ItemIndex.get().entries.size() && scroll < list.size() && ((List<?>) field(mc.screen, "itemSpecials")).isEmpty()
                            && list.get(scroll).item() == net.minecraft.world.item.Items.WHEAT_SEEDS && (int) field(mc.screen, "itemRows") >= 2,
                            itemAt + "; " + list.size() + " items, from " + (scroll < list.size() ? list.get(scroll).name() : "?"));
                }
                case 3923 -> frameShot("42_routine_item_list");
                case 3932 -> {
                    ((net.minecraft.client.gui.components.EditBox) field(mc.screen, "valueBox")).setValue("seed");
                    @SuppressWarnings("unchecked") List<local.maidbrain.world.ItemIndex.Entry> list = (List<local.maidbrain.world.ItemIndex.Entry>) field(mc.screen, "itemList");
                    check("items: typing narrows the list to the items it fits, closest first", !list.isEmpty() && list.size() < 40
                            && list.stream().allMatch(en -> en.lower().contains("seed") || en.id().contains("seed")) && (list.getFirst().lower().startsWith("seed") || list.getFirst().lower().contains(" seed")),
                            list.stream().map(local.maidbrain.world.ItemIndex.Entry::name).limit(8).toList());
                    @SuppressWarnings("unchecked") java.util.Map<Long, Boolean> marks = (java.util.Map<Long, Boolean>) field(mc.screen, "marks");
                    check("items (0.17.8): meanwhile \"seed\" names no item: the piece's border is red, as for any problem (no \"?\")", Boolean.TRUE.equals(marks.get(itemAt)), marks);
                }
                case 3937 -> frameShot("43_routine_item_search");
                case 3946 -> {
                    @SuppressWarnings("unchecked") List<local.maidbrain.world.ItemIndex.Entry> list = (List<local.maidbrain.world.ItemIndex.Entry>) field(mc.screen, "itemList");
                    var first = list.getFirst();
                    int rx = (int) field(mc.screen, "rx"), top = (int) field(mc.screen, "suggestTop");
                    call(mc.screen, "mouseClicked", new Class<?>[]{double.class, double.class, int.class}, (double) rx + 30, (double) top + 5, 0);
                    String v = ((net.minecraft.client.gui.components.EditBox) field(mc.screen, "valueBox")).getValue();
                    Object piece = call(mc.screen, "selectedPiece", new Class<?>[0]);
                    Object value = field(piece, "value");
                    @SuppressWarnings("unchecked") java.util.Map<Long, Boolean> marks = (java.util.Map<Long, Boolean>) field(mc.screen, "marks");
                    var read = (local.maidbrain.routine.Program) field(mc.screen, "read");
                    String line = read == null ? "-" : local.maidbrain.routine.Render.step(read.steps.getFirst());
                    check("items: a click on one sets it on the piece (its name), the list closes, the red border goes, the count piece stays", v.equals(first.name())
                            && ((List<?>) field(mc.screen, "itemList")).isEmpty() && first.name().equals(value) && !Boolean.TRUE.equals(marks.get(itemAt))
                            && line.equals("take 8 " + first.name() + " from field"), v + " | " + value + " | " + line);
                }
                case 3951 -> frameShot("44_routine_item_set");
                case 3956 -> { // 0.17.8: Store's item piece: "all" and "taken" first in its list; no number on its count side: all of it
                    local.maidbrain.client.JsonBox box = (local.maidbrain.client.JsonBox) field(mc.screen, "jsonBox");
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, true);
                    box.setValue("{\"steps\": [{\"do\": \"store\", \"items\": {\"item\": \"Wheat Seeds\", \"count\": \"all\"}, \"place\": \"field\"}]}");
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, false);
                    local.maidbrain.routine.Grid board = (local.maidbrain.routine.Grid) field(mc.screen, "board");
                    itemAt = null;
                    for (var en : board.cells.entrySet()) if (en.getValue().name.equals(local.maidbrain.routine.Grid.ITEM)) itemAt = en.getKey();
                    setField(mc.screen, "selected", itemAt);
                    call(mc.screen, "selectionChanged", new Class<?>[0]);
                    check("items (0.17.8): Store's item piece lists \"all\" and \"taken\" first", List.of("all", "taken").equals(field(mc.screen, "itemSpecials")),
                            field(mc.screen, "itemSpecials"));
                    int rx = (int) field(mc.screen, "rx"), top = (int) field(mc.screen, "suggestTop"), before = (int) field(mc.screen, "itemScroll");
                    call(mc.screen, "mouseScrolled", new Class<?>[]{double.class, double.class, double.class, double.class}, (double) rx + 30, (double) top + 45, 0.0, 1.0);
                    check("items: ... pinned above the items, which open at the one it holds and scroll beneath them",
                            (int) field(mc.screen, "itemScroll") == before - 2 && before > 0, before + " -> " + field(mc.screen, "itemScroll"));
                }
                case 3961 -> frameShot("45_routine_item_store");
                case 3970 -> {
                    int rx = (int) field(mc.screen, "rx"), top = (int) field(mc.screen, "suggestTop");
                    call(mc.screen, "mouseClicked", new Class<?>[]{double.class, double.class, int.class}, (double) rx + 30, (double) top + 5, 0);
                    var read = (local.maidbrain.routine.Program) field(mc.screen, "read");
                    String line = read == null ? "-" : local.maidbrain.routine.Render.step(read.steps.getFirst());
                    check("items: ... a click on \"all\": everything she carries", line.equals("store everything at field"), line);
                }
                case 3980 -> mc.setScreen(null);
                // --- 0.18.0: her eyes for blocks, drawn (/maidbrain sight show) ---------------------------------------
                case 4000 -> {
                    if (mc.screen != null) mc.setScreen(null);
                    mc.options.hideGui = true;
                    server.submit(() -> {
                        ServerLevel sl = server.overworld();
                        ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                        EntityMaid m = (EntityMaid) sl.getEntity(marisa);
                        sl.setDayTime(6000); // 0.22.0: noon, whatever time the copied world had (at night her glances saw nothing: "0 seen")
                        sightFrom = p.position();
                        BlockPos b = p.blockPosition().offset(3, 0, -12);
                        b = new BlockPos(b.getX(), sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ()), b.getZ());
                        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
                        for (int dx = -6; dx <= 10; dx++) for (int dy = 0; dy <= 4; dy++) for (int dz = -8; dz <= 8; dz++) sl.setBlock(b.offset(dx, dy, dz), air, 2);
                        var leaves = net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
                        for (int dz = -5; dz <= 5; dz++) {
                            var w = dz <= -1 ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState() : dz <= 1 ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState() : leaves;
                            for (int dy = 0; dy <= 1; dy++) sl.setBlock(b.offset(5, dy, dz), w, 2);
                        }
                        var chest = net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState();
                        for (int dz : new int[]{-3, 0, 3}) sl.setBlock(b.offset(6, 0, dz), chest, 2);
                        sl.setBlock(b.offset(-4, 0, 0), chest, 2);
                        sl.setBlock(b.offset(3, 0, -4), net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState(), 2);
                        sl.setBlock(b.offset(3, 0, 4), net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, net.minecraft.core.Direction.WEST).setValue(net.minecraft.world.level.block.FurnaceBlock.LIT, true), 2);
                        var door = net.minecraft.world.level.block.Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.WEST)
                                .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true);
                        sl.setBlock(b.offset(8, 0, -6), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 2);
                        sl.setBlock(b.offset(8, 1, -6), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
                        for (int dx = 1; dx <= 3; dx++) for (int dz = 6; dz <= 7; dz++) {
                            sl.setBlock(b.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState(), 2);
                            sl.setBlock(b.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, dx == 1 ? 3 : 7), 2);
                        }
                        m.stopRiding();
                        m.setInSittingPose(false);
                        m.setNoAi(true);
                        // 0.26.0: not in home mode while she stands here: TLM's SchedulePos.tick, every 40 ticks of hers and AI or
                        // not, teleports a maid more than her home radius + 4 from its centre back home (from a client test run:
                        // put here at 4005, home at 4010; it failed whenever her 40th tick fell before the check at 4018)
                        m.setHomeModeEnable(false);
                        m.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                        m.setYRot(-90);
                        m.setYBodyRot(-90);
                        m.setYHeadRot(-90);
                        m.setXRot(0);
                        sightAt = b;
                        p.getAbilities().mayfly = true;
                        p.getAbilities().flying = true;
                        p.onUpdateAbilities();
                        p.connection.teleport(b.getX() - 5.5, b.getY() + 5, b.getZ() + 0.5, -90, 32); // behind and above her, looking where she looks
                    }).join();
                    mc.player.connection.sendCommand("maidbrain sight tune recheckTicks 0"); // 0.18.1: every glance draws all its lines
                    mc.player.connection.sendCommand("maidbrain sight show " + marisa);
                }
                case 4012 -> server.submit(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    if (sightAt != null) p.connection.teleport(sightAt.getX() - 5.5, sightAt.getY() + 5, sightAt.getZ() + 0.5, -90, 32);
                }).join();
                case 4014 -> server.submit(() -> { // 0.22.0: two sounds for her to hear, once 'sight show' has reached the server
                    ServerLevel sl = server.overworld();
                    EntityMaid m = (EntityMaid) sl.getEntity(marisa);
                    if (m != null) {
                        sl.playSeededSound(null, m.getX() + 4, m.getY() + 1.5, m.getZ(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HARP,
                                net.minecraft.sounds.SoundSource.RECORDS, 3f, 1f, 0L); // heard
                        sl.playSeededSound(null, m.getX() - 9, m.getY() + 1.5, m.getZ(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HARP,
                                net.minecraft.sounds.SoundSource.RECORDS, 0.05f, 1f, 0L); // under her threshold: crossed out
                    }
                }).join();
                case 4016 -> frameShot("46_sight_lines");
                case 4018 -> {
                    Class<?> sl = Class.forName("local.maidbrain.client.SightLines");
                    int shown = (int) sl.getMethod("shown").invoke(null);
                    int[] n = (int[]) sl.getMethod("counts").invoke(null);
                    String where = server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        if (m == null) return "no Marisa";
                        return String.format(java.util.Locale.ROOT, "she is at %.1f %.1f %.1f yaw %.0f head %.0f (put at %s), noAi %s, sitting %s, riding %s, errand %s",
                                m.getX(), m.getY(), m.getZ(), m.getYRot(), m.getYHeadRot(), sightAt == null ? "?" : sightAt.toShortString(), m.isNoAi(),
                                m.isMaidInSittingPose(), m.getVehicle(), local.maidbrain.world.Errands.get(m));
                    }).join();
                    check("sight lines (0.18.0): her glances arrive on the client while someone watches, with lines and the blocks she saw",
                            shown == 1 && n[0] > 3 && n[2] >= 4, shown + " shown, " + n[0] + " lines, " + n[1] + " blocks, " + n[2] + " seen; " + where);
                    int heard = (int) sl.getMethod("heardShown").invoke(null);
                    check("sight lines (0.22.0): what she heard arrives too and is drawn (the note block, and the faint one crossed out)", heard >= 2, heard + " sounds");
                    mc.player.connection.sendCommand("maidbrain sight hide " + marisa);
                    mc.player.connection.sendCommand("maidbrain sight tune reset");
                }
                case 4026 -> {
                    check("sight lines: 'hide' takes them away", (int) Class.forName("local.maidbrain.client.SightLines").getMethod("shown").invoke(null) == 0, "shown");
                    mc.options.hideGui = false;
                    server.submit(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                        if (sightFrom != null) p.connection.teleport(sightFrom.x, sightFrom.y, sightFrom.z, p.getYRot(), 0);
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        if (m != null) { // as before the sight test, and back home, where TLM had sent her before (the tests after start there)
                            m.setHomeModeEnable(true);
                            m.getSchedulePos().restrictTo(m);
                            BlockPos home = m.getRestrictCenter();
                            m.teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
                        }
                    }).join();
                }
                // --- 0.25.1: her master's word on an outcome, and his Stop, in the Mind tab -----------------------------
                case 4040 -> server.submit(() -> {
                    ServerLevel sl = server.overworld();
                    EntityMaid m = (EntityMaid) sl.getEntity(marisa);
                    var player = server.getPlayerList().getPlayers().getFirst();
                    m.setInSittingPose(false);
                    m.setNoAi(false);
                    local.maidbrain.world.WorldTools.cancel(m);
                    for (int i = 0; i < 2; i++) {
                        BlockPos at = i == 0 ? m.blockPosition().offset(4, 0, 0) : player.blockPosition().offset(-40, 0, 20);
                        at = new BlockPos(at.getX(), sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ());
                        local.maidbrain.world.Places.get(server).mark(player.getUUID(), new local.maidbrain.world.Places.Place(i == 0 ? "mark spot" : "stop spot",
                                "minecraft:overworld", at, "", "test", 1));
                    }
                    local.maidbrain.world.WorldTools.goTo(m, "mark spot", "return", 0);
                }).join();
                case 4045 -> MaidBrainScreen.open(marisa);
                case 4100 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    int[] t = (int[]) call(s, "tabs", new Class<?>[0]);
                    s.mouseClicked(t[4] + 2, (int) field(s, "cy") + 4, 0); // "Mind"
                    Object p = field(s, "mindPanel");
                    int[] h = (int[]) call(p, "header", new Class<?>[]{int.class, int.class}, (int) field(s, "cx") + 2, (int) field(s, "cw") - 6);
                    s.mouseClicked(h[2] + 2, (int) call(s, "boxTop", new Class<?>[0]) + 3, 0); // "Trace"
                }
                case 4300 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    Object p = field(s, "mindPanel");
                    @SuppressWarnings("unchecked") var cache = ((java.util.Map<UUID, ?>) staticField("MINDS")).get(marisa);
                    @SuppressWarnings("unchecked") var events = (List<local.maidbrain.net.Payloads.MindEvent>) call(cache, "events", new Class<?>[0]);
                    var rep = events.stream().filter(ev -> ev.kind().equals("report") && ev.text().startsWith("Went to mark spot")).findFirst().orElse(null);
                    check("mind (0.25.1): her errand's report in the trace carries its outcome line", rep != null && rep.outcome().startsWith("e-"), rep);
                    @SuppressWarnings("unchecked") var open = (java.util.Set<Long>) field(p, "open");
                    if (rep != null) open.add(rep.flow());
                }
                case 4305 -> {
                    List<String> rows = mindRows();
                    check("mind (0.25.1): opened, the report offers its marks", rows.stream().anyMatch(r -> r.contains("mark it: ✓ good · ✗ bad")),
                            rows.size() + " rows: " + rows.stream().filter(r -> r.contains("mark") || r.contains("▾")).toList());
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    outer:
                    for (Object r : (List<?>) field(p, "rows")) {
                        for (Object sg : (List<?>) call(r, "segs", new Class<?>[0])) {
                            if (((String) call(sg, "text", new Class<?>[0])).contains("bad") && call(sg, "click", new Class<?>[0]) != null) {
                                ((Runnable) call(sg, "click", new Class<?>[0])).run();
                                break outer;
                            }
                        }
                    }
                    check("mind (0.25.1): a click on bad opens the note box under it", field(p, "noting") != null, field(p, "noting"));
                }
                case 4308 -> {
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    net.minecraft.client.gui.components.EditBox box = (net.minecraft.client.gui.components.EditBox) field(p, "noteBox");
                    check("mind (0.25.1): ... shown, with the keys", box.isVisible() && box.isFocused(), box.isVisible() + " " + box.isFocused());
                    for (char c : "you took the long way round".toCharArray()) mc.screen.charTyped(c, 0);
                    shot("47_mind_mark_note");
                }
                case 4312 -> mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0);
                case 4350 -> {
                    Object[] out = new Object[2];
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        var lines = local.maidbrain.outcomes.OutcomeFiles.read(server, marisa);
                        out[0] = lines.stream().filter(o -> o.get("kind").getAsString().equals("feedback")).reduce((a, b) -> b).orElse(null);
                        var j = local.maidbrain.journal.Journal.entries(server, marisa);
                        out[1] = j.isEmpty() ? null : j.getLast();
                    }).join();
                    com.google.gson.JsonObject fb = (com.google.gson.JsonObject) out[0];
                    check("mind (0.25.1): Enter sends it: a feedback line, bad, with what you typed", fb != null && fb.get("verdict").getAsString().equals("bad")
                            && fb.get("note").getAsString().equals("you took the long way round") && fb.get("what").getAsString().startsWith("Went to mark spot"), fb);
                    check("mind (0.25.1): ... and her journal has it", out[1] instanceof local.maidbrain.journal.Journal.Entry je && je.kind().equals("told")
                            && je.text().contains(" marked it bad: Went to mark spot") && je.text().endsWith(" said: \"you took the long way round\""), out[1]); // 0.25.2's words
                    List<String> rows = mindRows();
                    check("mind (0.25.1): ... the trace shows your mark, and the report says it's marked", rows.stream().anyMatch(r -> r.contains("✗ You marked it bad: “you took the long way round”"))
                            && rows.stream().anyMatch(r -> r.contains("Report: Went to mark spot") && r.endsWith("| marked bad")), rows);
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    check("mind (0.25.1): ... the box closed", field(p, "noting") == null && !((net.minecraft.client.gui.components.EditBox) field(p, "noteBox")).isVisible(), "");
                }
                case 4355 -> shot("48_mind_marked");
                case 4360 -> server.submit(() -> local.maidbrain.world.WorldTools.goTo((EntityMaid) server.overworld().getEntity(marisa), "stop spot", "return", 0)).join();
                case 4400 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    Object p = field(s, "mindPanel");
                    int[] h = (int[]) call(p, "header", new Class<?>[]{int.class, int.class}, (int) field(s, "cx") + 2, (int) field(s, "cw") - 6);
                    check("mind (0.25.1): Stop shows while she's on an errand", (Boolean) call(p, "busy", new Class<?>[0]), "");
                    s.mouseClicked(h[6] + 2, (int) call(s, "boxTop", new Class<?>[0]) + 3, 0); // "■ Stop"
                    check("mind (0.25.1): ... a click on it asks what then, at the top of her plan", (Boolean) field(p, "stopAsk") && field(p, "view").toString().equals("PLAN"), "");
                }
                case 4404 -> {
                    List<String> rows = mindRows();
                    check("mind (0.25.1): ... she comes to you, or back to her usual ways, or never mind", rows.size() > 1 && rows.get(0).contains("Stop what Marisa is doing, and then:")
                            && rows.get(1).contains("she comes to you · back to her usual ways · never mind"), rows);
                    shot("49_mind_stop");
                }
                case 4408 -> {
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    for (Object sg : (List<?>) call(((List<?>) field(p, "rows")).get(1), "segs", new Class<?>[0])) {
                        if (((String) call(sg, "text", new Class<?>[0])).contains("usual ways")) ((Runnable) call(sg, "click", new Class<?>[0])).run();
                    }
                }
                case 4440 -> {
                    Object[] out = new Object[3];
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        out[0] = local.maidbrain.world.Errands.get(m);
                        var lines = local.maidbrain.outcomes.OutcomeFiles.read(server, marisa);
                        out[1] = lines.stream().filter(o -> o.get("kind").getAsString().equals("errand")).reduce((a, b) -> b).orElse(null);
                        out[2] = lines.stream().filter(o -> o.get("kind").getAsString().equals("feedback")).reduce((a, b) -> b).orElse(null);
                    }).join();
                    com.google.gson.JsonObject el = (com.google.gson.JsonObject) out[1], fb = (com.google.gson.JsonObject) out[2];
                    check("mind (0.25.1): Stop, then her usual ways: her errand stopped by you (mind_stop), none left", out[0] == null && el != null
                            && el.get("what").getAsString().equals("stop spot") && el.get("outcome").getAsString().equals("stopped") && el.get("how").getAsString().equals("mind_stop"), el);
                    check("mind (0.25.1): ... with a feedback line, verdict stop", fb != null && fb.get("verdict").getAsString().equals("stop")
                            && fb.get("on").getAsString().equals(el == null ? "" : el.get("id").getAsString()) && fb.get("note").getAsString().equals("then back to her usual ways"), fb);
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    Object p = field(s, "mindPanel");
                    int[] h = (int[]) call(p, "header", new Class<?>[]{int.class, int.class}, (int) field(s, "cx") + 2, (int) field(s, "cw") - 6);
                    s.mouseClicked(h[2] + 2, (int) call(s, "boxTop", new Class<?>[0]) + 3, 0); // "Trace"
                }
                case 4444 -> {
                    List<String> rows = mindRows();
                    check("mind (0.25.1): ... in the trace: you stopped her, and then", rows.stream().anyMatch(r -> r.contains("■ You stopped her: ") && r.contains("then back to her usual ways")), rows);
                    shot("50_mind_stopped");
                    server.submit(() -> local.maidbrain.world.WorldTools.goTo((EntityMaid) server.overworld().getEntity(marisa), "stop spot", "return", 0)).join();
                }
                case 4480 -> {
                    MaidBrainScreen s = (MaidBrainScreen) mc.screen;
                    Object p = field(s, "mindPanel");
                    int[] h = (int[]) call(p, "header", new Class<?>[]{int.class, int.class}, (int) field(s, "cx") + 2, (int) field(s, "cw") - 6);
                    s.mouseClicked(h[6] + 2, (int) call(s, "boxTop", new Class<?>[0]) + 3, 0); // "■ Stop"
                }
                case 4484 -> {
                    Object p = field((MaidBrainScreen) mc.screen, "mindPanel");
                    for (Object sg : (List<?>) call(((List<?>) field(p, "rows")).get(1), "segs", new Class<?>[0])) {
                        if (((String) call(sg, "text", new Class<?>[0])).contains("comes to you")) ((Runnable) call(sg, "click", new Class<?>[0])).run();
                    }
                }
                case 4520 -> {
                    Object[] out = new Object[3];
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        var cur = local.maidbrain.world.Errands.get(m);
                        out[0] = cur == null ? "none" : cur.kind;
                        out[1] = local.maidbrain.outcomes.OutcomeFiles.read(server, marisa).stream().filter(o -> o.get("kind").getAsString().equals("feedback"))
                                .reduce((a, b) -> b).orElse(null);
                        out[2] = m.isHomeModeEnable() + " " + Math.round(m.distanceTo(server.getPlayerList().getPlayers().getFirst()));
                    }).join();
                    com.google.gson.JsonObject fb = (com.google.gson.JsonObject) out[1];
                    check("mind (0.25.1): Stop, then she comes to you: on her way (or following you already)", fb != null && fb.get("verdict").getAsString().equals("stop")
                            && fb.get("note").getAsString().equals("then she came to you")
                            && (out[0].equals(local.maidbrain.world.WorldTools.COME) || out[0].equals("none") && out[2].toString().startsWith("false")), out[0] + " | " + out[2] + " | " + fb);
                    server.submit(() -> {
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(marisa);
                        local.maidbrain.world.WorldTools.cancel(m);
                        m.setInSittingPose(true);
                        m.setNoAi(true);
                        var owner = server.getPlayerList().getPlayers().getFirst().getUUID();
                        local.maidbrain.world.Places.get(server).forget(owner, "mark spot");
                        local.maidbrain.world.Places.get(server).forget(owner, "stop spot");
                    }).join();
                    mc.setScreen(null);
                }
                // ---- 0.26.0: routines phase 3: a Try with its Else, a Work as with its Until, notes kept through the editor ----
                case 4545 -> {
                    server.submit(() -> {
                        java.util.UUID owner = server.getPlayerList().getPlayers().getFirst().getUUID();
                        var guarded = local.maidbrain.routine.ProgramJson.read("""
                                {"routine": "Guarded", "notes": {"achieves": "the field's wheat in the shed", "from": {"by": "master"}},
                                 "steps": [
                                  {"do": "try", "steps": [{"do": "go_to", "place": "field"}], "else": [{"do": "note", "text": "no way"}]},
                                  {"do": "work_as", "task": "Farm", "hours": 0.25, "until": {"=": [{"ripe_at": "field"}, 0]}},
                                  {"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "shed"}]}""").program();
                        local.maidbrain.routine.Layout.fit(guarded, 7);
                        local.maidbrain.routines.RoutineStore.get(server).put(owner, "Guarded", local.maidbrain.routine.ProgramJson.write(guarded), "you", 3);
                    }).join();
                    mc.setScreen(new local.maidbrain.client.RoutineScreen(reimu, Component.literal("Reimu"), null));
                }
                case 4570 -> call(mc.screen, "open", new Class<?>[]{String.class}, "Guarded");
                case 4600 -> {
                    Object s = mc.screen;
                    local.maidbrain.routine.Grid g = (local.maidbrain.routine.Grid) field(s, "board");
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Problem> ps = (List<local.maidbrain.routine.Problem>) field(s, "problems");
                    long tries = g.cells.values().stream().filter(q -> q.type.equals(local.maidbrain.routine.Grid.STEP) && q.name.equals("try")).count();
                    long elses = g.cells.values().stream().filter(q -> q.type.equals(local.maidbrain.routine.Grid.ELSE)).count();
                    long untils = g.cells.values().stream().filter(q -> q.type.equals(local.maidbrain.routine.Grid.UNTIL)).count();
                    check("routines (0.26.0): the editor shows a Try with its Else and a Work as with its Until, on her 7 × 7 grid, no errors",
                            "Guarded".equals(field(s, "loaded")) && tries == 1 && elses == 1 && untils == 1 && ps.stream().noneMatch(local.maidbrain.routine.Problem::error),
                            tries + " try, " + elses + " else, " + untils + " until; " + ps);
                    local.maidbrain.routine.Program.Notes n = (local.maidbrain.routine.Program.Notes) field(s, "notes");
                    check("routines (0.26.0): ... its notes are kept beside the grid", n != null && "the field's wheat in the shed".equals(n.achieves), n);
                }
                case 4605 -> frameShot("51_routine_try_until");
                case 4610 -> {
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, true);
                    String json = ((net.minecraft.client.gui.components.MultiLineEditBox) field(mc.screen, "jsonBox")).getValue();
                    check("routines (0.26.0): the JSON view shows the notes, the try and the until", json.contains("\"notes\"") && json.contains("\"do\": \"try\"")
                            && json.contains("\"until\"") && json.contains("ripe_at"), json);
                }
                case 4615 -> frameShot("52_routine_try_until_json");
                case 4620 -> {
                    call(mc.screen, "showJson", new Class<?>[]{boolean.class}, false);
                    String saved = (String) call(mc.screen, "currentJson", new Class<?>[]{boolean.class}, true);
                    check("routines (0.26.0): back on the grid, the same routine with its cells; what would be saved still has its notes and the Until's cell",
                            !(boolean) field(mc.screen, "jsonView") && !(boolean) field(mc.screen, "dirty") && saved != null && saved.contains("\"achieves\"")
                                    && saved.contains("\"until_at\""), saved);
                    @SuppressWarnings("unchecked") List<Object> palette = (List<Object>) staticField(Class.forName("local.maidbrain.client.RoutineScreen"), "PALETTE");
                    List<String> names = new java.util.ArrayList<>();
                    for (Object entry : palette) {
                        Method nm = entry.getClass().getDeclaredMethod("name");
                        nm.setAccessible(true);
                        names.add((String) nm.invoke(entry));
                    }
                    check("routines (0.26.0): the palette has Try, Until and the new sensors", names.containsAll(List.of("Try", "Until", "last step why", "containers known",
                            "looked in ago", "room at", "ripe at", "crops at", "crops seen ago")), names);
                    check("routines (0.26.3): ... and Call, Return and Arg", names.containsAll(List.of("Call", "Return", "Arg")), names);
                }
                // ---- 0.26.3: a Call piece (its routine in its settings, a side for each value it takes), what a routine takes ----
                case 4622 -> {
                    server.submit(() -> {
                        java.util.UUID owner = server.getPlayerList().getPlayers().getFirst().getUUID();
                        local.maidbrain.routines.RoutineStore.get(server).put(owner, "Put away", """
                                {"routine": "Put away", "takes": [{"name": "what", "type": "item"}, {"name": "where", "type": "place"}],
                                 "steps": [{"do": "store", "items": {"item": {"arg": "what"}, "count": "all"}, "place": {"arg": "where"}}]}""", "you", 3);
                    }).join();
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new local.maidbrain.net.RoutinePayloads.Open(reimu)); // the list again, with what each takes
                }
                case 4630 -> {
                    Object s = mc.screen;
                    var st = local.maidbrain.client.RoutineClient.state;
                    var info = st == null ? null : st.routines().stream().filter(i -> i.name().equals("Put away")).findFirst().orElse(null);
                    check("routines (0.26.3): the editor's list knows what Put away takes", info != null && info.takes().size() == 2
                            && info.takes().getFirst().name().equals("what"), info);
                    call(s, "newRoutine", new Class<?>[0]);
                    local.maidbrain.routine.Grid g = (local.maidbrain.routine.Grid) field(s, "board");
                    local.maidbrain.routine.Grid.Piece c = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.STEP, "call");
                    c.sides = local.maidbrain.routine.Spec.usualSides("call");
                    g.put(1, 1, c);
                    setField(s, "selected", local.maidbrain.routine.Grid.key(1, 1));
                    call(s, "selectionChanged", new Class<?>[0]);
                    ((net.minecraft.client.gui.components.EditBox) field(s, "valueBox")).setValue("Put away");
                    check("routines (0.26.3): a Call piece given Put away: a side for what above and where below", "Put away".equals(c.value)
                            && "with.what".equals(c.sides[0]) && "with.where".equals(c.sides[2]) && "in".equals(c.sides[3]) && "next".equals(c.sides[1]),
                            java.util.Arrays.toString(c.sides));
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Problem> ps = (List<local.maidbrain.routine.Problem>) field(s, "problems");
                    check("routines (0.26.3): ... with nothing on them: errors that say so", ps.stream().anyMatch(q -> q.error() && q.message().contains("what")), ps);
                    local.maidbrain.routine.Grid.Piece what = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.VALUE, local.maidbrain.routine.Grid.ITEM);
                    what.sides = local.maidbrain.routine.Spec.usualItemSides(false);
                    what.value = "Wheat";
                    g.put(1, 0, what);
                    local.maidbrain.routine.Grid.Piece where = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.VALUE, "const");
                    where.sides = new String[]{"out", null, null, null};
                    where.value = "shed";
                    g.put(1, 2, where);
                    call(s, "changed", new Class<?>[]{boolean.class}, true);
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Problem> ps2 = (List<local.maidbrain.routine.Problem>) field(s, "problems");
                    var read = (local.maidbrain.routine.Program) field(s, "read");
                    check("routines (0.26.3): ... an item piece and a place: no errors, and it reads as the call", ps2.stream().noneMatch(local.maidbrain.routine.Problem::error)
                            && read != null && local.maidbrain.routine.Render.step(read.steps.getFirst()).equals("call Put away (what: Wheat, where: shed)"),
                            ps2 + " " + (read == null ? "-" : local.maidbrain.routine.Render.lines(read)));
                    check("routines (0.26.3): ... the place piece knows it's a place (what Put away's where takes)", "place".equals(call(s, "kindOf",
                            new Class<?>[]{long.class, local.maidbrain.routine.Grid.Piece.class}, local.maidbrain.routine.Grid.key(1, 2), where)), "");
                }
                case 4632 -> frameShot("53_routine_call");
                case 4634 -> {
                    Object s = mc.screen;
                    setField(s, "selected", null);
                    call(s, "selectionChanged", new Class<?>[0]);
                    ((net.minecraft.client.gui.components.EditBox) field(s, "valueBox")).setValue("n: number, label: text");
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Program.Take> takes = (List<local.maidbrain.routine.Program.Take>) field(s, "takes");
                    @SuppressWarnings("unchecked") List<local.maidbrain.routine.Problem> ps = (List<local.maidbrain.routine.Problem>) field(s, "problems");
                    check("routines (0.26.3): with no piece picked, what the routine takes is typed in its settings; one never read warns",
                            takes.size() == 2 && takes.get(1).type() == local.maidbrain.routine.Spec.Type.TEXT && ps.stream().anyMatch(q -> !q.error() && q.message().contains("never used")),
                            takes + " " + ps);
                    check("routines (0.26.3): ... and a routine that takes values can't be run from here", !((net.minecraft.client.gui.components.Button) field(s, "runB")).active, "");
                    String json = (String) call(s, "currentJson", new Class<?>[]{boolean.class}, false);
                    check("routines (0.26.3): ... what would be saved has its takes", json != null && json.contains("\"takes\"") && json.contains("\"label\""), json);
                }
                case 4636 -> frameShot("54_routine_takes");
                // ---- 0.26.4: the editor's part 6 (the crossing, her tasks with their icons, item classes in the list) and sharing ----
                case 4640 -> {
                    Object s = mc.screen;
                    @SuppressWarnings("unchecked") List<Object> palette = (List<Object>) staticField(Class.forName("local.maidbrain.client.RoutineScreen"), "PALETTE");
                    List<String> names = new java.util.ArrayList<>();
                    for (Object entry : palette) {
                        Method nm = entry.getClass().getDeclaredMethod("name");
                        nm.setAccessible(true);
                        names.add((String) nm.invoke(entry));
                    }
                    check("routines (0.26.4): the palette has the Crossing", names.contains("Crossing"), names);
                    setField(s, "takes", new java.util.ArrayList<>());
                    local.maidbrain.routine.Grid g = (local.maidbrain.routine.Grid) field(s, "board");
                    local.maidbrain.routine.Grid.Piece item = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.VALUE, local.maidbrain.routine.Grid.ITEM);
                    item.sides = local.maidbrain.routine.Spec.usualItemSides(false);
                    item.value = "";
                    g.put(4, 4, item);
                    setField(s, "selected", local.maidbrain.routine.Grid.key(4, 4));
                    call(s, "selectionChanged", new Class<?>[0]);
                    ((net.minecraft.client.gui.components.EditBox) field(s, "valueBox")).setValue("#c:se");
                    @SuppressWarnings("unchecked") List<String> pinned = (List<String>) field(s, "itemSpecials");
                    check("routines (0.26.4): typing # in an item piece lists item classes above the items (#c:seeds among them)", pinned.contains("#c:seeds"), pinned);
                }
                case 4642 -> frameShot("55_routine_item_classes");
                case 4644 -> {
                    Object s = mc.screen;
                    local.maidbrain.routine.Grid g = (local.maidbrain.routine.Grid) field(s, "board");
                    local.maidbrain.routine.Grid.Piece work = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.STEP, "work_as");
                    work.sides = local.maidbrain.routine.Spec.usualSides("work_as");
                    g.put(5, 2, work);
                    local.maidbrain.routine.Grid.Piece task = new local.maidbrain.routine.Grid.Piece(local.maidbrain.routine.Grid.VALUE, "const");
                    task.sides = new String[]{null, null, "out", null};
                    task.value = "";
                    g.put(5, 1, task);
                    call(s, "changed", new Class<?>[]{boolean.class}, true);
                    setField(s, "selected", local.maidbrain.routine.Grid.key(5, 1));
                    call(s, "selectionChanged", new Class<?>[0]);
                    @SuppressWarnings("unchecked") List<local.maidbrain.net.RoutinePayloads.Task> all = (List<local.maidbrain.net.RoutinePayloads.Task>) field(s, "taskList");
                    var st = local.maidbrain.client.RoutineClient.state;
                    check("routines (0.26.4): a task piece lists all her tasks, with their icons, in the item list's place (the user's suggestion)",
                            st != null && !all.isEmpty() && all.size() == st.tasks().size(), all.size() + " of " + (st == null ? "-" : st.tasks().size()));
                    ((net.minecraft.client.gui.components.EditBox) field(s, "valueBox")).setValue("far");
                    @SuppressWarnings("unchecked") List<local.maidbrain.net.RoutinePayloads.Task> some = (List<local.maidbrain.net.RoutinePayloads.Task>) field(s, "taskList");
                    check("routines (0.26.4): ... typing narrows it to the tasks whose names hold it", !some.isEmpty() && some.size() <= all.size()
                            && some.stream().allMatch(t -> t.name().toLowerCase(java.util.Locale.ROOT).contains("far") || t.id().toLowerCase(java.util.Locale.ROOT).contains("far")),
                            some.stream().map(local.maidbrain.net.RoutinePayloads.Task::name).toList());
                    ((net.minecraft.client.gui.components.EditBox) field(s, "valueBox")).setValue("");
                }
                case 4646 -> frameShot("56_routine_task_list");
                case 4648 -> {
                    Object s = mc.screen;
                    net.minecraft.client.gui.components.Button sharedB = (net.minecraft.client.gui.components.Button) field(s, "sharedB");
                    net.minecraft.client.gui.components.Button shareB = (net.minecraft.client.gui.components.Button) field(s, "shareB");
                    check("routines (0.26.4): Share and Shared… under the list", shareB.visible && sharedB.visible && sharedB.getMessage().getString().startsWith("Shared"),
                            sharedB.getMessage().getString());
                    sharedB.onPress();
                    check("routines (0.26.4): ... Shared… shows the shared folder's routines in the list", (boolean) field(s, "sharedView")
                            && sharedB.getMessage().getString().equals("Household"), sharedB.getMessage().getString());
                }
                case 4650 -> frameShot("57_routine_shared");
                case 4652 -> { // 0.26.6: a shared routine whose import is refused opens in the editor, unsaved
                    Object s = mc.screen;
                    java.nio.file.Path f = local.maidbrain.routines.SharedRoutines.folder().resolve("ct refused.json");
                    java.nio.file.Files.createDirectories(f.getParent());
                    java.nio.file.Files.writeString(f, """
                            {"routine": "ct refused", "steps": [{"do": "if", "when": {"<": [{"room_at": ["all", "ct nowhere"]}, 5]}, "then": [{"do": "look_around"}]}]}""");
                    setField(s, "importingShared", true);
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new local.maidbrain.net.RoutinePayloads.Do((java.util.UUID) field(s, "maid"), "",
                            local.maidbrain.net.RoutinePayloads.Act.IMPORT_SHARED, "ct refused"));
                }
                case 4656 -> { // 0.26.8: at 4655 the server's answer came a tick late in two runs (the screenshot at 4656 had it)
                    Object s = mc.screen;
                    check("routines (0.26.6): a refused shared import opens in the editor unsaved: back from the shared list, as a new routine under its name",
                            !(boolean) field(s, "sharedView") && "".equals(field(s, "loaded")) && (boolean) field(s, "dirty")
                                    && "ct refused".equals(((net.minecraft.client.gui.components.EditBox) field(s, "nameBox")).getValue()),
                            field(s, "sharedView") + " " + field(s, "loaded") + " " + field(s, "dirty"));
                    java.nio.file.Files.deleteIfExists(local.maidbrain.routines.SharedRoutines.folder().resolve("ct refused.json"));
                }
                case 4657 -> frameShot("58_routine_import_refused");
                case 4660 -> mc.setScreen(null);
                case 4662 -> {
                    unread().clear();
                    server.execute(() -> { // 0.26.9: her welcome, as if he had just joined (no time saved: she greets him)
                    ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                    local.maidbrain.server.Presence.get(server).forget(p.getUUID());
                    local.maidbrain.server.Welcome.onLogin(p);
                    EntityMaid m = (EntityMaid) server.overworld().getEntity(reimu);
                    if (m != null) m.teleportTo(p.getX() + 2, p.getY(), p.getZ() + 2); // within 16 blocks: her bubble
                    });
                }
                case 4830 -> {
                    Object[] got = new Object[3];
                    server.submit(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                        EntityMaid m = (EntityMaid) server.overworld().getEntity(reimu);
                        got[0] = local.maidbrain.report.ReportStore.get(server).of(p.getUUID(), reimu).stream()
                                .filter(x -> x.kind().equals(local.maidbrain.server.Welcome.KIND)).toList();
                        got[1] = m == null ? -1 : m.getChatBubbleManager().getChatBubbleDataCollection().size();
                        got[2] = local.maidbrain.journal.Journal.entries(server, reimu).stream().filter(x -> x.text().contains(" came back")).count();
                    }).join();
                    List<?> welcomes = (List<?>) got[0];
                    check("welcome (0.26.9): Reimu greeted him once, in her words through TLM's site", welcomes.size() == 1
                            && welcomes.getFirst() instanceof local.maidbrain.report.ReportStore.Entry we && we.words().contains("(reply ")
                            && we.text().getString().startsWith("You're back."), welcomes);
                    check("welcome (0.26.9): a bubble over her head (she's near him) and a line in her journal", (int) got[1] > 0 && (long) got[2] == 1, got[1] + " " + got[2]);
                    boolean asked = false;
                    try {
                        for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of("/tmp/stub-requests.jsonl"))) {
                            if (line.contains("You're back.") && line.contains("Greet him in one or two short sentences") && !line.contains("\"tools\"")) asked = true;
                        }
                    } catch (java.io.IOException ex) {
                        asked = false;
                    }
                    check("welcome (0.26.9): the request asked for a greeting, without tools", asked, "stub log");
                    check("welcome (0.26.9): the report reached his side (the dot after her name; the toast with the screen closed)", unread().contains(reimu), unread());
                }
                case 4840 -> {
                    SelfTest.LOG.info("[CLIENTTEST] DONE: {} passed, {} failed", pass, fail);
                    mc.stop();
                }
                default -> {}
            }
        } catch (Throwable t) {
            fail++;
            SelfTest.LOG.error("[CLIENTTEST] FAIL at tick {}", tick, t);
        }
    }
}
