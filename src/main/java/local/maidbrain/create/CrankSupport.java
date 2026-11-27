package local.maidbrain.create;

import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Whether Maid Brain's hand crank work (ported from Maid Use Hand Crank 1.6.2 by sch246, MIT) is on: Create is
 * installed, Maid Use Hand Crank isn't (both would patch Create's crank and register the same block states as a
 * point of interest, which the game refuses), and Create's crank still has the fields and methods the mixins use.
 * Decided once, from the mod list and Create's class files (read straight from its jar, no class loading), so the
 * mixin plugin can ask before any of Create's classes load.
 */
public final class CrankSupport {
    public static final String CREATE = "create", MUHC = "muhc";
    static final String CRANK = "com/simibubi/create/content/kinetics/crank/HandCrankBlockEntity";
    static final String GENERATING = "com/simibubi/create/content/kinetics/base/GeneratingKineticBlockEntity";
    static final String KINETIC = "com/simibubi/create/content/kinetics/base/KineticBlockEntity";
    static final String PROVIDER = "Lnet/minecraft/core/HolderLookup$Provider;";

    private static String whyNot;
    private static boolean decided;

    private CrankSupport() {}

    /** Null when the hand crank work is on, otherwise why it's off. */
    @Nullable
    public static synchronized String whyNot() {
        if (!decided) {
            decided = true;
            whyNot = decide();
        }
        return whyNot;
    }

    public static boolean active() {
        return whyNot() == null;
    }

    /** Create isn't installed: nothing to say about the crank at all. */
    public static boolean noCreate() {
        LoadingModList mods = LoadingModList.get();
        return mods == null || mods.getModFileById(CREATE) == null;
    }

    private static String decide() {
        LoadingModList mods = LoadingModList.get();
        if (mods == null || mods.getModFileById(CREATE) == null) return "Create isn't installed";
        if (mods.getModFileById(MUHC) != null) return "Maid Use Hand Crank is installed (it does the same; remove its jar to use Maid Brain's)";
        ModFileInfo create = mods.getModFileById(CREATE);
        return check(entry -> read(create, entry));
    }

    /** The bytecode half, for any reader of Create's jar (the self-test passes its own). */
    @Nullable
    public static String check(java.util.function.Function<String, byte[]> create) {
        ClassNode crank = node(create.apply(CRANK + ".class")), gen = node(create.apply(GENERATING + ".class")), kin = node(create.apply(KINETIC + ".class"));
        if (crank == null || gen == null || kin == null) return "Create's hand crank classes not found";
        if (!GENERATING.equals(crank.superName)) return "Create's HandCrankBlockEntity is now built on " + crank.superName;
        if (!field(crank, "inUse", "I") || !field(crank, "backwards", "Z")) return "Create's HandCrankBlockEntity has no inUse/backwards fields any more";
        if (method(crank, "write", "(Lnet/minecraft/nbt/CompoundTag;" + PROVIDER + "Z)V") == null
                || method(crank, "read", "(Lnet/minecraft/nbt/CompoundTag;" + PROVIDER + "Z)V") == null
                || method(crank, "tick", "()V") == null || method(crank, "getGeneratedSpeed", "()F") == null) {
            return "Create's HandCrankBlockEntity has no write/read/tick/getGeneratedSpeed of the known shape any more";
        }
        if (method(gen, "updateGeneratedRotation", "()V") == null) return "Create's GeneratingKineticBlockEntity has no updateGeneratedRotation() any more";
        if (method(kin, "calculateAddedStressCapacity", "()F") == null || !field(kin, "lastCapacityProvided", "F")) {
            return "Create's KineticBlockEntity has no calculateAddedStressCapacity()/lastCapacityProvided any more";
        }
        return null;
    }

    /** Create's jar as a reader (entry path to bytes; null when absent), for the self-test. */
    public static java.util.function.Function<String, byte[]> createJar() {
        LoadingModList mods = LoadingModList.get();
        ModFileInfo create = mods == null ? null : mods.getModFileById(CREATE);
        return entry -> create == null ? null : read(create, entry);
    }

    static byte[] read(ModFileInfo info, String entry) {
        try {
            Path p = info.getFile().findResource(entry.split("/"));
            return p != null && Files.isRegularFile(p) ? Files.readAllBytes(p) : null;
        } catch (Exception e) {
            return null;
        }
    }

    static ClassNode node(byte[] bytes) {
        if (bytes == null) return null;
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, ClassReader.SKIP_CODE);
        return n;
    }

    static MethodNode method(ClassNode c, String name, String desc) {
        for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static boolean field(ClassNode c, String name, String desc) {
        for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return true;
        return false;
    }
}
