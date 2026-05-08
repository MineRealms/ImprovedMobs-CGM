package io.github.flemmli97.improvedmobs.forge.esm.api;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

public interface ITaskAddition {
    boolean isTargetTask();
    int getTaskPriority(Mob entityLiving);
    boolean isValid(Mob entityLiving);
    Goal getAdditionalAI(Mob entityLiving);
}