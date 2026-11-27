package local.maidbrain.context;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.Role;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.17.2 (the user, 2026-11-23): every request to a maid's LLM site asks her to write in one language, her master's
 * game language by default. Added to the request's first system message (a new one at the start when there's none),
 * once: follow-ups after tool calls carry it already. The language a master's game uses is remembered per master in
 * {@code data/maidbrain_languages.dat}, for requests while they're offline.
 */
public final class Language {
    private Language() {}

    /** How the line starts; also how a request that has it already is recognised. */
    public static final String MARK = "Language: write everything you say in ";

    /** For tests: the language a master's game uses (the game's own answer by default). */
    public static java.util.function.Function<ServerPlayer, String> gameLanguage = p -> p.clientInformation().language();

    /** The language code to ask for, or null for none (off, or not known). */
    @Nullable
    public static String code(EntityMaid maid) {
        String set = MaidBrainConfig.LANGUAGE.get().trim().toLowerCase(Locale.ROOT);
        if (set.isEmpty() || set.equals("off")) return null;
        if (!set.equals("game")) return set;
        UUID owner = maid.getOwnerUUID();
        if (owner == null || !(maid.level() instanceof ServerLevel level)) return null;
        MinecraftServer server = level.getServer();
        boolean main = server.isSameThread(); // a follow-up request can come from another thread: no world data there
        ServerPlayer p = server.getPlayerList().getPlayer(owner);
        String c = p == null ? null : gameLanguage.apply(p);
        if (c != null && !c.isBlank()) {
            c = c.toLowerCase(Locale.ROOT);
            SEEN.put(owner, c);
            if (main) Known.get(server).set(owner, c);
            return c;
        }
        String seen = SEEN.get(owner);
        if (seen != null || !main) return seen;
        seen = Known.get(server).get(owner);
        if (seen != null) SEEN.put(owner, seen);
        return seen;
    }

    /** The languages seen since the server started, for requests made off the server thread. */
    static final Map<UUID, String> SEEN = new ConcurrentHashMap<>();

    /** "English (United States)" for en_us; the code itself when Java doesn't know it. */
    public static String name(String code) {
        Locale l = Locale.forLanguageTag(code.replace('_', '-'));
        String n = l.getLanguage().isEmpty() ? "" : l.getDisplayName(Locale.ENGLISH);
        return n.isBlank() || n.equalsIgnoreCase(code) ? code : n;
    }

    /** 0.17.3: "English (United States, en_us)": the language, its country and the code in one pair of brackets. */
    public static String label(String code) {
        Locale l = Locale.forLanguageTag(code.replace('_', '-'));
        String lang = l.getLanguage().isEmpty() ? "" : l.getDisplayLanguage(Locale.ENGLISH);
        if (lang.isBlank() || lang.equalsIgnoreCase(code) || lang.equalsIgnoreCase(l.getLanguage())) return code;
        String country = l.getDisplayCountry(Locale.ENGLISH);
        return country.isBlank() ? lang + " (" + code + ")" : lang + " (" + country + ", " + code + ")";
    }

    /**
     * 0.20.1: how the reminder at the end of a request's last message starts. Self-Talk 1.4.2's welcome greeting ends in
     * a hard-coded Chinese block (the "current situation" part) after its own "Please always speak in English.", so the
     * text nearest the model's answer was Chinese and some greetings came out in Chinese despite both language lines.
     */
    public static final String TAIL = "(Reply language: ";

    /** The reminder added to the end of a last user message written in Chinese characters when she's to write in another language. */
    public static String tail(String code) {
        return TAIL + label(code) + ". The text above is partly in another language; write your reply in " + label(code) + " all the same.)";
    }

    /** True for text with Chinese characters (CJK Unified Ideographs and Extension A). */
    static boolean hasHan(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if ((ch >= '\u4E00' && ch <= '\u9FFF') || (ch >= '\u3400' && ch <= '\u4DBF')) return true;
        }
        return false;
    }

    /** The line itself. */
    public static String line(String code, boolean game) {
        return MARK + label(code) + ", " + (game ? "the language your master's game is set to" : "the language set for you")
                + ", even where other parts of these instructions or of the conversation are in another language.";
    }

    /** Adds the line to the request (from the hook at the start of TLM's request to her site); never throws. */
    public static void apply(LLMCallback cb, java.util.function.Consumer<List<LLMMessage>> replace) {
        try {
            EntityMaid maid = cb.getMaid();
            if (maid == null) return;
            String code = code(maid);
            if (code == null) return;
            String add = line(code, MaidBrainConfig.LANGUAGE.get().trim().equalsIgnoreCase("game"));
            List<LLMMessage> msgs = cb.getMessages();
            if (msgs == null) return;
            int sys = -1;
            for (int i = 0; i < msgs.size(); i++) {
                LLMMessage m = msgs.get(i);
                if (m.message() != null && m.message().contains(MARK)) return; // a follow-up: it's there already
                if (sys < 0 && m.role() == Role.SYSTEM) sys = i;
            }
            List<LLMMessage> out = new ArrayList<>(msgs);
            // 0.20.1: a last user message in Chinese characters (Self-Talk's prompts) while she's to write in another
            // language gets the reminder at its end, the text nearest her answer. Only this request's copy: Self-Talk keeps
            // only her reply, and TLM's history its own copy of what was said. Not for Chinese itself.
            LLMMessage last = out.isEmpty() ? null : out.getLast();
            if (!code.startsWith("zh") && last != null && last.role() == Role.USER && last.message() != null
                    && hasHan(last.message()) && !last.message().contains(TAIL)) {
                out.set(out.size() - 1, new LLMMessage(Role.USER, last.message() + "\n\n" + tail(code), last.gameTime(), last.toolCalls(), last.toolCallId()));
            }
            if (sys >= 0) {
                LLMMessage m = out.get(sys);
                out.set(sys, new LLMMessage(Role.SYSTEM, (m.message() == null ? "" : m.message()) + "\n\n" + add, m.gameTime(), m.toolCalls(), m.toolCallId()));
            } else {
                out.add(0, new LLMMessage(Role.SYSTEM, add, maid.level().getGameTime()));
            }
            try {
                msgs.clear();
                msgs.addAll(out);
            } catch (UnsupportedOperationException e) {
                replace.accept(out);
            }
        } catch (RuntimeException e) {
            MaidBrain.LOG.debug("Maid Brain: couldn't add the language line to a request", e);
        }
    }

    /** The language each master's game was last seen using. */
    public static final class Known extends SavedData {
        public static final String ID = "maidbrain_languages";
        private final Map<UUID, String> byOwner = new ConcurrentHashMap<>();

        public static Known get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Known::new, Known::load, null), ID);
        }

        @Nullable
        public String get(UUID owner) {
            return byOwner.get(owner);
        }

        public void set(UUID owner, String code) {
            if (!code.equals(byOwner.put(owner, code))) setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag m = new CompoundTag();
            for (Map.Entry<UUID, String> e : byOwner.entrySet()) m.putString(e.getKey().toString(), e.getValue());
            tag.put("languages", m);
            return tag;
        }

        public static Known load(CompoundTag tag, HolderLookup.Provider registries) {
            Known k = new Known();
            CompoundTag m = tag.getCompound("languages");
            for (String key : m.getAllKeys()) {
                try {
                    k.byOwner.put(UUID.fromString(key), m.getString(key));
                } catch (IllegalArgumentException ignored) {
                    // not a UUID: skipped
                }
            }
            return k;
        }
    }
}
