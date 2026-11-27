package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import java.util.List;
import java.util.function.Function;
import local.maidbrain.create.CrankSupport;
import local.maidbrain.net.Payloads;
import local.maidbrain.server.Alerts;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/**
 * The Hand Crank task (ported from Maid Use Hand Crank 1.6.2), with Create in run-selftest/mods: the switch, the task
 * and its AI summary, the point of interest, the notices; then over a few hundred ticks a real maid turning a real
 * crank: her capacity at no favorability and at the highest, the longer turns, and an item frame on the crank making
 * her turn it the other way. Create's types stay in {@link Body}.
 */
final class CrankSelfTest {
    private CrankSelfTest() {}

    /** One server tick of the crank checks ({@code t} counts from 1); true when they're done. */
    static boolean tick(MinecraftServer server, int t) {
        try {
            if (t == 1) {
                // --- notices (no Create needed) -------------------------------------------------------------------
                var real = Alerts.crankWhyNot;
                var realInject = Alerts.promptInject;
                Alerts.promptInject = () -> null;
                Alerts.crankWhyNot = () -> "Maid Use Hand Crank is installed (it does the same; remove its jar to use Maid Brain's)";
                List<Payloads.Alert> muhc = Alerts.collect();
                Alerts.crankWhyNot = () -> "Create's HandCrankBlockEntity has no inUse/backwards fields any more";
                List<Payloads.Alert> changed = Alerts.collect();
                Alerts.crankWhyNot = () -> null;
                boolean none = Alerts.collect().isEmpty();
                Alerts.crankWhyNot = real;
                Alerts.promptInject = realInject;
                check("crank notices: muhc still installed; Create's crank changed (with the reason); none when it's on",
                        muhc.size() == 1 && muhc.getFirst().text().getString().contains("Maid Use Hand Crank is still installed")
                                && changed.size() == 1 && changed.getFirst().text().getString().contains("no inUse/backwards") && none,
                        muhc + " | " + changed);
                if (!ModList.get().isLoaded("create")) {
                    check("crank: off without Create, and says nothing", !CrankSupport.active() && CrankSupport.noCreate()
                            && Alerts.crankWhyNot.get() == null, CrankSupport.whyNot());
                    return true;
                }
                if (ModList.get().isLoaded("muhc")) {
                    // Both installed: Maid Brain's stays off (no mixins, no point of interest, no task) and says so.
                    List<Payloads.Alert> now = Alerts.collect();
                    check("crank: off while Maid Use Hand Crank is installed, with the notice; muhc's own task is there, ours isn't",
                            !CrankSupport.active() && now.stream().anyMatch(a -> a.id().equals(Alerts.CRANK))
                                    && com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(local.maidbrain.create.CrankTask.UID).isEmpty()
                                    && com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(net.minecraft.resources.ResourceLocation.parse("muhc:hand_crank_task")).isPresent(),
                            CrankSupport.whyNot());
                    return true;
                }
                check("crank: on with Create 6.0.10 (and without Maid Use Hand Crank)", CrankSupport.active(), CrankSupport.whyNot());
                Function<String, byte[]> jar = CrankSupport.createJar();
                String why = CrankSupport.check(jar);
                String changedWhy = CrankSupport.check(withoutField(jar, "com/simibubi/create/content/kinetics/crank/HandCrankBlockEntity.class", "inUse"));
                check("crank: the check accepts Create's real classes, and stands down when the crank's inUse field is gone",
                        why == null && changedWhy != null && changedWhy.contains("inUse"), why + " | " + changedWhy);
            }
            return ModList.get().isLoaded("create") ? Body.tick(server, t) : true;
        } catch (Throwable e) {
            check("crank: no exception", false, e);
            SelfTest.LOG.error("[SELFTEST] crank", e);
            return true;
        }
    }

    static Function<String, byte[]> withoutField(Function<String, byte[]> jar, String cls, String field) {
        return entry -> {
            byte[] bytes = jar.apply(entry);
            if (!entry.equals(cls) || bytes == null) return bytes;
            ClassNode n = new ClassNode();
            new ClassReader(bytes).accept(n, 0);
            n.fields.removeIf(f -> f.name.equals(field));
            ClassWriter w = new ClassWriter(0);
            n.accept(w);
            return w.toByteArray();
        };
    }

    static final class Body {
        private Body() {}

        static net.minecraft.server.level.ServerLevel level;
        static net.minecraft.core.BlockPos crankPos;
        static com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid maid;
        static net.minecraft.world.entity.decoration.ItemFrame frame;
        static float capacity;
        static double startDist;
        static int maxInUse;
        static boolean turned, back, forward;

        static com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity crank() {
            return level.getBlockEntity(crankPos) instanceof com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity c ? c : null;
        }

        static void reset() {
            capacity = -1;
            maxInUse = 0;
            turned = back = forward = false;
        }

        static void observe() {
            var c = crank();
            if (c == null) return;
            maxInUse = Math.max(maxInUse, c.inUse);
            if (c.getGeneratedSpeed() != 0) {
                turned = true;
                capacity = c.calculateAddedStressCapacity();
                if (c.backwards) back = true;
                else forward = true;
            }
        }

        static void task(String id) {
            maid.setTask(com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager
                    .findTask(net.minecraft.resources.ResourceLocation.parse(id)).orElseThrow());
        }

        static boolean tick(MinecraftServer server, int t) {
            if (t == 1) {
                level = server.overworld();
                var task = com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.findTask(local.maidbrain.create.CrankTask.UID);
                check("crank: the Hand Crank task is registered, and tells the AI what it does",
                        task.isPresent() && task.get().getMaidActionSummary().startsWith("hand_crank: turn Create hand cranks")
                                && task.get().getMaidActionSummary().contains("256 SU at none, 4096 SU at the highest"),
                        task.map(x -> x.getMaidActionSummary()).orElse("missing"));
                var crankBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:hand_crank"));
                check("crank: Create's hand crank is the task's point of interest (every state)",
                        crankBlock.getStateDefinition().getPossibleStates().stream().allMatch(local.maidbrain.create.CrankPoi.HAND_CRANK.get()::is),
                        crankBlock.getStateDefinition().getPossibleStates().size());

                // A stone block, a hand crank on its north face (facing north), the maid in front of it.
                var spawn = level.getSharedSpawnPos();
                int x = spawn.getX() + 60, z = spawn.getZ() + 60;
                // 0.20.1: the 3x3 chunks round the crank, not only its own. With no player online only forced chunks tick
                // their entities, and while idle (t 380-440) she sometimes wandered over the chunk border (4 blocks east or
                // 5 south of the crank) and froze there: the "crank flake" of 0.17 to 0.20.0 (5.1 or 3.9 blocks off, still)
                for (int cx = (x >> 4) - 1; cx <= (x >> 4) + 1; cx++)
                    for (int cz = (z >> 4) - 1; cz <= (z >> 4) + 1; cz++) level.setChunkForced(cx, cz, true);
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
                var stone = new net.minecraft.core.BlockPos(x, y, z);
                crankPos = stone.north();
                level.setBlock(stone, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(crankPos, crankBlock.defaultBlockState()
                        .setValue(com.simibubi.create.content.kinetics.crank.HandCrankBlock.FACING, net.minecraft.core.Direction.NORTH), 3);
                maid = com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid.TYPE.create(level);
                var front = crankPos.north();
                maid.moveTo(front.getX() + 0.5, front.getY(), front.getZ() + 0.5, 180, 0);
                maid.setTame(true, false);
                maid.setOwnerUUID(SelfTest.p.getUUID());
                maid.setSchedule(com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule.ALL);
                maid.setFavorability(0);
                level.addFreshEntity(maid);
                task("maidbrain:hand_crank");
                reset();
                return false;
            }
            observe();
            // A fixed station, as the original recommends: once she has started, sit her down so she can't wander off.
            if (turned && !maid.isInSittingPose() && maid.getTask().getUid().equals(local.maidbrain.create.CrankTask.UID)) maid.setInSittingPose(true);
            if (t % 40 == 0) {
                var c = crank();
                SelfTest.LOG.info("[SELFTEST] (crank t={}: maid {} from the crank{}, task {}, inUse {}, {} rpm)", t,
                        String.format("%.1f", Math.sqrt(crankPos.distToCenterSqr(maid.position()))),
                        level.isPositionEntityTicking(maid.blockPosition()) ? "" : " (NOT TICKING: outside the forced chunks)", maid.getTask().getUid(),
                        c == null ? -1 : c.inUse, c == null ? 0 : c.getGeneratedSpeed());
            }
            switch (t) {
                case 200 -> {
                    check("crank: a maid with no favorability turns it: 256 SU (8 per rpm at 32 rpm), each turn lasting 10 ticks (seen at 9: the crank's own tick comes before the check)",
                            turned && Math.abs(capacity - 8f) < 1e-4 && maxInUse == 9 && forward && !back,
                            "turned " + turned + ", capacity " + capacity + ", longest " + maxInUse);
                    maid.setFavorability(384);
                    reset();
                }
                case 360 -> {
                    check("crank: at the highest favorability: 4096 SU (128 per rpm), each turn lasting 20 ticks (endurance; seen at 19)",
                            turned && Math.abs(capacity - 128f) < 1e-4 && maxInUse == 19, "capacity " + capacity + ", longest " + maxInUse);
                    task("touhou_little_maid:idle");
                    maid.setInSittingPose(false);
                }
                case 440 -> {
                    var c = crank();
                    check("crank: it stops once she's off the task", c != null && c.getGeneratedSpeed() == 0 && c.inUse == 0,
                            c == null ? "no crank" : c.getGeneratedSpeed() + " rpm, inUse " + c.inUse);
                    frame = new net.minecraft.world.entity.decoration.ItemFrame(level, crankPos, net.minecraft.core.Direction.NORTH);
                    check("crank: an item frame can hang where the crank is", frame.survives(), "survives");
                    level.addFreshEntity(frame);
                    reset();
                    // 0.20.1: from a known spot 5 blocks east of the crank, past her reach (4) but inside her search round
                    // herself (no owner online: TLM's non-home range less 2, 6), so she has to walk to it; before, her idle
                    // wandering decided where this check began
                    var away = crankPos.east(5);
                    int ay = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, away.getX(), away.getZ());
                    maid.setInSittingPose(false);
                    maid.getNavigation().stop();
                    maid.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
                    maid.moveTo(away.getX() + 0.5, ay, away.getZ() + 0.5, 90, 0);
                    startDist = Math.sqrt(crankPos.distToCenterSqr(maid.position()));
                    task("maidbrain:hand_crank");
                }
                case 600 -> {
                    check("crank: with the item frame on it she turns it the other way, and the frame stays (0.20.1: having walked to it from "
                                    + "5 blocks off, past her reach)",
                            turned && back && !forward && frame.isAlive() && startDist > 4.5,
                            "back " + back + ", forward " + forward + ", frame " + frame.isAlive() + ", started " + String.format("%.1f", startDist) + " blocks off");
                    frame.discard();
                    maid.discard();
                    level.removeBlock(crankPos, false);
                    return true;
                }
                default -> {}
            }
            return false;
        }
    }
}
