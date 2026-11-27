package local.maidbrain.create;

import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.tree.ClassNode;

/**
 * 0.17.5: whether Maid Brain may decide when Create's seats take a maid. Create seats any living thing but a player that
 * steps onto a free seat, or that its holder leads onto one, or that walks into a seat on a moving contraption; all three
 * ask {@code SeatBlock.canBePickedUp(Entity)} first, which the seat mixin answers for maids. Decided once, from Create's
 * class files (read straight from its jar, before any of Create's classes load), as for the hand crank.
 */
public final class SeatSupport {
    static final String SEAT_BLOCK = "com/simibubi/create/content/contraptions/actors/seat/SeatBlock";
    static final String SEAT_ENTITY = "com/simibubi/create/content/contraptions/actors/seat/SeatEntity";
    static final String CONTRAPTION = "com/simibubi/create/content/contraptions/AbstractContraptionEntity";

    private static String whyNot;
    private static boolean decided;

    private SeatSupport() {}

    /** Null when Maid Brain decides about Create's seats, otherwise why not. */
    @Nullable
    public static synchronized String whyNot() {
        if (!decided) {
            decided = true;
            LoadingModList mods = LoadingModList.get();
            ModFileInfo create = mods == null ? null : mods.getModFileById(CrankSupport.CREATE);
            whyNot = create == null ? "Create isn't installed" : check(entry -> CrankSupport.read(create, entry));
        }
        return whyNot;
    }

    public static boolean active() {
        return whyNot() == null;
    }

    /** The bytecode half, for any reader of Create's jar (the self-test passes its own). */
    @Nullable
    public static String check(java.util.function.Function<String, byte[]> create) {
        ClassNode seat = CrankSupport.node(create.apply(SEAT_BLOCK + ".class"));
        if (seat == null || CrankSupport.node(create.apply(SEAT_ENTITY + ".class")) == null || CrankSupport.node(create.apply(CONTRAPTION + ".class")) == null) {
            return "Create's seat classes not found";
        }
        var m = CrankSupport.method(seat, "canBePickedUp", "(Lnet/minecraft/world/entity/Entity;)Z");
        if (m == null || (m.access & org.objectweb.asm.Opcodes.ACC_STATIC) == 0) return "Create's SeatBlock has no static canBePickedUp(Entity) any more";
        return null;
    }
}
