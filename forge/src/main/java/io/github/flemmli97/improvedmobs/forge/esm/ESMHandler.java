package io.github.flemmli97.improvedmobs.forge.esm;

import io.github.flemmli97.improvedmobs.ImprovedMobs;
import io.github.flemmli97.improvedmobs.forge.esm.api.ESMTaskRegistry;
import io.github.flemmli97.improvedmobs.forge.esm.api.ITaskAddition;
import io.github.flemmli97.improvedmobs.forge.esm.ai.additions.ESM_AdditionDigger;
import io.github.flemmli97.improvedmobs.forge.esm.ai.additions.ESM_AdditionDemolition;
import io.github.flemmli97.improvedmobs.forge.esm.ai.additions.ESM_AdditionGrief;
import io.github.flemmli97.improvedmobs.forge.esm.ai.additions.ESM_AdditionJumpAtTarget;
import io.github.flemmli97.improvedmobs.forge.esm.ai.additions.ESM_AdditionPillaring;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMConfig;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public class ESMHandler {

    public static void init() {
        ESMTaskRegistry.INSTANCE.registerTaskAddition(new ESM_AdditionDigger());
        ESMTaskRegistry.INSTANCE.registerTaskAddition(new ESM_AdditionPillaring());
        ESMTaskRegistry.INSTANCE.registerTaskAddition(new ESM_AdditionGrief());
        ESMTaskRegistry.INSTANCE.registerTaskAddition(new ESM_AdditionJumpAtTarget());
        ESMTaskRegistry.INSTANCE.registerTaskAddition(new ESM_AdditionDemolition());
        ImprovedMobs.logger.info("ESM handlers registered");
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        Level level = entity.level();
        if (level.isClientSide || event.loadedFromDisk()) {
            return;
        }
        if (!(entity instanceof Mob mob)) {
            return;
        }

        if (!ESMRuntimeConfig.globalAIEnabled) {
            return;
        }

        for (ITaskAddition addition : ESMTaskRegistry.INSTANCE.getAllAdditions()) {
            try {
                if (addition.isValid(mob)) {
                    Goal goal = addition.getAdditionalAI(mob);
                    if (goal != null) {
                        if (addition.isTargetTask()) {
                            mob.targetSelector.addGoal(addition.getTaskPriority(mob), goal);
                        } else {
                            mob.goalSelector.addGoal(addition.getTaskPriority(mob), goal);
                        }
                    }
                }
            } catch (Exception e) {
                ImprovedMobs.logger.error("Error adding ESM AI: {}", e.getMessage());
            }
        }

        if (ESMRuntimeConfig.globalAIEnabled && ESMConfig.COMMON.ESM_awarenessRadius.get()) {
            var followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (followRange != null && followRange.getBaseValue() < 64.0) {
                followRange.setBaseValue(64.0);
            }
        }
    }
}