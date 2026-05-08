package io.github.flemmli97.improvedmobs.forge.esm.ai.additions;

import io.github.flemmli97.improvedmobs.forge.esm.ai.ESM_EntityAIPillarUp;
import io.github.flemmli97.improvedmobs.forge.esm.api.ITaskAddition;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMConfig;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

public class ESM_AdditionPillaring implements ITaskAddition {
    @Override
    public boolean isTargetTask() { return false; }

    @Override
    public int getTaskPriority(Mob entityLiving) { return 10; }

    @Override
    public boolean isValid(Mob entityLiving) {
        return ESMRuntimeConfig.pillarEnabled && ESMRuntimeConfig.globalAIEnabled && ESMConfig.COMMON.ESM_buildingMobs.get();
    }

    @Override
    public Goal getAdditionalAI(Mob entityLiving) {
        return new ESM_EntityAIPillarUp(entityLiving);
    }
}