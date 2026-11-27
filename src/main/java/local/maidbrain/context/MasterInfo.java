package local.maidbrain.context;

import com.mojang.authlib.GameProfile;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.report.ReportTriggers;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * Who her master is, for her AI: their name, their pronouns, and what she calls them.
 * <ul>
 *   <li>Name: the one set in Minecraft Comes Alive's editor at the start of the world (MCA keeps it with the player's
 *   data as {@code entityData.CustomName}), else the Minecraft account name. MCA comes first: it's the lasting choice.</li>
 *   <li>Pronouns: MCA's gender choice in the same editor ({@code entityData.gender}: unassigned, male, female or
 *   neutral); unknown without MCA or while unset.</li>
 *   <li>What she calls them: TLM's per-maid "Owner Name" (her AI chat settings), when set and different from the name;
 *   TLM itself shows it to her AI as the user's name and fills it into setting templates.</li>
 * </ul>
 * MCA's data ({@code data/mca_player_<uuid>.dat}) is read by reflection, without creating it where there is none.
 */
public final class MasterInfo {
    public enum Gender {
        MALE("he/him"), FEMALE("she/her"), NEUTRAL("they/them"), UNKNOWN(null);

        @Nullable public final String pronouns;

        Gender(@Nullable String pronouns) {
            this.pronouns = pronouns;
        }
    }

    static final String MCA = "mca";
    private static final String SAVE_DATA = "net.conczin.mca.server.world.data.PlayerSaveData";

    /** Reads the gender MCA has for a player: MALE, FEMALE, NEUTRAL, UNASSIGNED or null. (Replaced in the self-test.) */
    public static BiFunction<MinecraftServer, UUID, String> mcaGender = MasterInfo::readMca;
    /** Reads the name the player set in MCA's editor, or null. (Replaced in the self-test.) */
    public static BiFunction<MinecraftServer, UUID, String> mcaName = MasterInfo::readMcaName;

    private static Method getIfPresent, getGender, getEntityData;
    private static boolean broken;

    private MasterInfo() {}

    /** Whether MCA's player data can be asked (MCA installed and the pack context on). */
    public static boolean available() {
        return MaidBrainConfig.CONTEXT_PACK.get() && ModList.get().isLoaded(MCA) && !broken;
    }

    public static Gender gender(MinecraftServer server, UUID player) {
        if (!available()) return Gender.UNKNOWN;
        String g = mcaGender.apply(server, player);
        if (g == null) return Gender.UNKNOWN;
        return switch (g) {
            case "MALE" -> Gender.MALE;
            case "FEMALE" -> Gender.FEMALE;
            case "NEUTRAL" -> Gender.NEUTRAL;
            default -> Gender.UNKNOWN;
        };
    }

    /** Her master's name: MCA's, else the account name (online, else from the server's name cache); null when not known. */
    @Nullable
    public static String name(MinecraftServer server, UUID player) {
        if (available()) {
            String n = mcaName.apply(server, player);
            if (n != null && !n.isBlank()) return n.trim();
        }
        ServerPlayer online = ReportTriggers.owners.apply(server, player);
        if (online != null) return online.getGameProfile().getName();
        var cache = server.getProfileCache();
        return cache == null ? null : cache.get(player).map(GameProfile::getName).orElse(null);
    }

    /** "Steve (he/him)", "Steve" when the pronouns aren't known, "your master (she/her)" without a name; null if neither. */
    @Nullable
    public static String describe(MinecraftServer server, @Nullable UUID player) {
        if (player == null) return null;
        String name = name(server, player);
        String pronouns = gender(server, player).pronouns;
        if (name == null && pronouns == null) return null;
        return (name == null ? "your master" : name) + (pronouns == null ? "" : " (" + pronouns + ")");
    }

    /**
     * Her master as she knows them: {@link #describe} plus, when her TLM "Owner Name" is set and isn't that name, what
     * she calls them: {@code Steve (he/him); she calls him "Bob"}. {@code you} words it for her ("you call him").
     */
    @Nullable
    public static String describe(EntityMaid maid, boolean you) {
        MinecraftServer server = maid.getServer();
        if (server == null) return null;
        UUID owner = maid.getOwnerUUID();
        String d = describe(server, owner);
        String nick = nickname(maid);
        if (owner == null || nick == null) return d;
        String name = name(server, owner);
        if (name != null && name.equalsIgnoreCase(nick)) return d;
        String object = switch (gender(server, owner)) {
            case MALE -> "him";
            case FEMALE -> "her";
            default -> "them";
        };
        return (d == null ? "your master" : d) + (you ? "; you call " : "; she calls ") + object + " \"" + nick + "\"";
    }

    /** Her TLM "Owner Name", if set. */
    @Nullable
    public static String nickname(EntityMaid maid) {
        try {
            String n = maid.getAiChatManager().ownerName;
            return n == null || n.isBlank() ? null : n.trim();
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Nullable
    private static Object mcaData(MinecraftServer server, UUID player) throws ReflectiveOperationException {
        if (getIfPresent == null) {
            Class<?> c = Class.forName(SAVE_DATA);
            getGender = c.getMethod("getGender");
            getEntityData = c.getMethod("getEntityData");
            getIfPresent = c.getMethod("getIfPresent", ServerLevel.class, UUID.class);
        }
        Optional<?> data = (Optional<?>) getIfPresent.invoke(null, server.overworld(), player);
        return data.orElse(null);
    }

    static String readMca(MinecraftServer server, UUID player) {
        try {
            Object data = mcaData(server, player);
            if (data == null) return null;
            Object g = getGender.invoke(data);
            return g instanceof Enum<?> e ? e.name() : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken = true;
            MaidBrain.LOG.warn("Maid Brain: couldn't read Minecraft Comes Alive's player data; her master's pronouns stay unknown", e);
            return null;
        }
    }

    static String readMcaName(MinecraftServer server, UUID player) {
        try {
            Object data = mcaData(server, player);
            if (data == null) return null;
            CompoundTag tag = (CompoundTag) getEntityData.invoke(data);
            if (!tag.contains("CustomName", Tag.TAG_STRING)) return null;
            Component c = Component.Serializer.fromJson(tag.getString("CustomName"), server.registryAccess());
            return c == null ? null : c.getString();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't read the name in Minecraft Comes Alive's player data; using the account name", e);
            return null;
        }
    }
}
