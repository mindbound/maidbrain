package local.maidbrain.server;

import com.github.tartaricacid.touhoulittlemaid.advancements.maid.TriggerType;
import com.github.tartaricacid.touhoulittlemaid.api.event.MaidTaskEnableEvent;
import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.SchedulePos;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import com.github.tartaricacid.touhoulittlemaid.init.InitTrigger;
import com.github.tartaricacid.touhoulittlemaid.util.ParseI18n;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Predicate;
import local.maidbrain.link.MaidLinks;
import local.maidbrain.link.MaidLinks.Reach;
import local.maidbrain.net.Payloads;
import local.maidbrain.net.Payloads.Action;
import local.maidbrain.net.Payloads.Failure;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * The console's commands and its task picker, done the way TLM 1.5.3's own maid screen does them: its packets
 * {@code MaidConfigPackage} (home mode, pickup, schedule) and {@code MaidTaskPackage} (task), and for sitting, which that
 * screen has no button for, TLM's AI tool {@code SwitchSitTool}. The maid is reached through {@link MaidLinks} (owner,
 * range), so a later link can gate commands as well as chat. No tokens are used; the AI sees the new state in the
 * context of the next message.
 */
public final class MaidCommands {
    /** TLM's limit for turning home mode on: her saved home may be at most this far away (MaidConfigPackage). */
    static final int HOME_MAX_DISTANCE = 32;

    private MaidCommands() {}

    public static Payloads.Status status(EntityMaid maid) {
        return new Payloads.Status(maid.getTask().getUid(), maid.getHealth(), maid.getMaxHealth(), maid.getArmorValue(),
                maid.getExperience() / 120, maid.getFavorabilityManager().getLevel(), maid.isHomeModeEnable(),
                maid.isMaidInSittingPose(), maid.isPickup(), maid.getSchedule().ordinal(), MaidFood.count(maid),
                clip(local.maidbrain.world.Errands.doing(maid), 256));
    }

    private static String clip(String s, int max) {
        return s == null ? "" : s.length() <= max ? s : s.substring(0, max);
    }

    public static void onCommand(ServerPlayer player, Payloads.Command command) {
        List<UUID> applied = new ArrayList<>();
        List<Failure> failures = new ArrayList<>();
        LinkedHashSet<UUID> ids = new LinkedHashSet<>(command.maids());
        int n = 0;
        for (UUID id : ids) {
            if (++n > Payloads.MAX_TARGETS) break;
            Reach r = MaidLinks.find(player, id);
            if (r == null) {
                failures.add(new Failure(id, Component.translatable("maidbrain.error.unreachable")));
                continue;
            }
            Component problem = apply(r.maid(), command.action(), command.value());
            if (problem == null) applied.add(id);
            else failures.add(new Failure(id, problem));
        }
        ChatSessions.out.send(player, new Payloads.CommandResult(applied, failures));
        // the new state at once, not at the next two-second refresh
        ChatSessions.out.send(player, ChatSessions.buildList(player));
    }

    /** Applies one action to one maid; null when done, else why not. */
    @Nullable
    public static Component apply(EntityMaid maid, Action action, String value) {
        switch (action) {
            case FOLLOW -> {
                if (maid.isHomeModeEnable()) {
                    maid.restrictTo(BlockPos.ZERO, MaidConfig.MAID_NON_HOME_RANGE.get());
                    maid.setHomeModeEnable(false);
                }
                return null;
            }
            case STAY -> {
                if (!maid.isHomeModeEnable()) {
                    Component problem = homeProblem(maid);
                    if (problem != null) return problem;
                    maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
                    maid.setHomeModeEnable(true);
                }
                return null;
            }
            case SIT, STAND -> {
                maid.setInSittingPose(action == Action.SIT);
                return null;
            }
            case PICKUP_ON, PICKUP_OFF -> {
                maid.setPickup(action == Action.PICKUP_ON);
                return null;
            }
            case SCHEDULE -> {
                MaidSchedule schedule;
                try {
                    schedule = MaidSchedule.valueOf(value.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    return Component.translatable("maidbrain.error.unknown_schedule", value);
                }
                if (maid.getSchedule() != schedule) {
                    maid.setSchedule(schedule);
                    maid.getSchedulePos().restrictTo(maid);
                    if (maid.isHomeModeEnable()) {
                        BehaviorUtils.setWalkAndLookTargetMemories(maid, maid.getRestrictCenter(), 0.7f, 3);
                    }
                    if (maid.getOwner() instanceof ServerPlayer owner) {
                        InitTrigger.MAID_EVENT.get().trigger(owner, TriggerType.SWITCH_SCHEDULE);
                    }
                }
                return null;
            }
            case TASK -> {
                ResourceLocation uid = ResourceLocation.tryParse(value);
                IMaidTask task = uid == null ? null : TaskManager.findTask(uid).orElse(null);
                if (task == null) return Component.translatable("maidbrain.error.unknown_task", value);
                IMaidTask idle = TaskManager.getIdleTask();
                if (task != idle && NeoForge.EVENT_BUS.post(new MaidTaskEnableEvent(task, maid)).isCanceled()) {
                    return Component.translatable("maidbrain.error.task_refused", task.getName());
                }
                if (!task.isEnable(maid)) return Component.translatable("maidbrain.error.task_unavailable", task.getName());
                maid.setTask(task);
                if (task != idle && maid.getOwner() instanceof ServerPlayer owner) {
                    InitTrigger.MAID_EVENT.get().trigger(owner, TriggerType.SWITCH_TASK);
                }
                return null;
            }
        }
        return Component.literal("?");
    }

    /** TLM's checks before home mode goes on: a saved home in another dimension, or more than 32 blocks away. */
    @Nullable
    static Component homeProblem(EntityMaid maid) {
        SchedulePos pos = maid.getSchedulePos();
        if (!pos.isConfigured()) return null;
        if (!pos.getDimension().equals(maid.level().dimension().location())) {
            return Component.translatable("message.touhou_little_maid.check_schedule_pos.dimension");
        }
        BlockPos nearest = pos.getNearestPos(maid);
        if (nearest != null && nearest.distSqr(maid.blockPosition()) > HOME_MAX_DISTANCE * HOME_MAX_DISTANCE) {
            return Component.translatable("message.touhou_little_maid.check_schedule_pos.too_far");
        }
        return null;
    }

    public static void onTaskOptions(ServerPlayer player, UUID id) {
        Reach r = MaidLinks.find(player, id);
        if (r == null) return;
        ChatSessions.out.send(player, new Payloads.TaskOptions(id, taskOptions(r.maid())));
    }

    /** The tasks TLM's maid screen lists for her, with whether she can take each now and that screen's tooltip. */
    public static List<Payloads.TaskOption> taskOptions(EntityMaid maid) {
        List<Payloads.TaskOption> out = new ArrayList<>();
        IMaidTask idle = TaskManager.getIdleTask();
        for (IMaidTask task : TaskManager.getNotHiddenTaskList(maid)) {
            List<Pair<String, Predicate<EntityMaid>>> enableDesc = new ArrayList<>();
            boolean enabled = true;
            if (task != idle) {
                if (NeoForge.EVENT_BUS.post(new MaidTaskEnableEvent(task, maid, enableDesc)).isCanceled()) {
                    enabled = false;
                } else if (!task.isEnable(maid)) {
                    enableDesc.addAll(task.getEnableConditionDesc(maid));
                    enabled = false;
                }
            }
            out.add(new Payloads.TaskOption(task.getUid(), enabled, tooltip(maid, task, enabled, enableDesc)));
        }
        return out;
    }

    /** As TLM 1.5.3's AbstractMaidContainerGui.getTaskTooltips, evaluated here on the server. */
    static List<Component> tooltip(EntityMaid maid, IMaidTask task, boolean enabled, List<Pair<String, Predicate<EntityMaid>>> enableDesc) {
        List<Component> desc = new ArrayList<>(ParseI18n.keysToTrans(task.getDescription(maid), ChatFormatting.GRAY));
        if (!desc.isEmpty()) desc.addFirst(Component.translatable("task.touhou_little_maid.desc.title").withStyle(ChatFormatting.GOLD));
        String ns = task.getUid().getNamespace(), path = task.getUid().getPath();
        if (!enabled) {
            desc.add(Component.literal(" "));
            desc.add(Component.translatable("task.touhou_little_maid.desc.enable_condition").withStyle(ChatFormatting.GOLD));
            for (Pair<String, Predicate<EntityMaid>> line : enableDesc) {
                desc.add(conditionLine("task.%s.%s.enable_condition.%s".formatted(ns, path, line.getFirst()), line.getSecond().test(maid)));
            }
        }
        List<Pair<String, Predicate<EntityMaid>>> conditions = task.getConditionDescription(maid);
        if (!conditions.isEmpty()) {
            desc.add(Component.literal(" "));
            desc.add(Component.translatable("task.touhou_little_maid.desc.condition").withStyle(ChatFormatting.GOLD));
            for (Pair<String, Predicate<EntityMaid>> line : conditions) {
                desc.add(conditionLine("task.%s.%s.condition.%s".formatted(ns, path, line.getFirst()), line.getSecond().test(maid)));
            }
        }
        return desc;
    }

    private static Component conditionLine(String key, boolean met) {
        MutableComponent c = Component.translatable(key).withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED);
        return Component.literal("- ").append(c);
    }
}
