package io.github.flemmli97.improvedmobs.forge.esm.config;

import io.github.flemmli97.improvedmobs.api.difficulty.DifficultyFetcher;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class ESMRuntimeConfig {
    public static boolean globalAIEnabled = true;
    
    public static boolean diggingEnabled = true;
    public static boolean pillarEnabled = true;
    public static boolean griefingEnabled = true;
    public static boolean jumpAtTargetEnabled = true;
    public static boolean demolitionEnabled = true;

    public static void updateFromConfig() {
        globalAIEnabled = true;
        diggingEnabled = ESMConfig.COMMON.ESM_diggerMobs.get();
        pillarEnabled = ESMConfig.COMMON.ESM_buildingMobs.get();
        griefingEnabled = ESMConfig.COMMON.ESM_griefing.get();
        jumpAtTargetEnabled = ESMConfig.COMMON.ESM_jumping.get();
        demolitionEnabled = ESMConfig.COMMON.ESM_demolition.get();
    }

    public static boolean shouldEnableGriefing(Mob mob) {
        if (!ESMConfig.COMMON.ESM_griefing.get())
            return false;
        if (mob.level() instanceof ServerLevel serverLevel) {
            float difficulty = DifficultyFetcher.getDifficulty(serverLevel, mob.position());
            return difficulty >= ESMConfig.COMMON.ESM_griefMinDifficulty.get();
        }
        return true;
    }

    public static boolean shouldEnableDemolition(Mob mob) {
        if (!ESMConfig.COMMON.ESM_demolition.get())
            return false;
        if (mob.level() instanceof ServerLevel serverLevel) {
            float difficulty = DifficultyFetcher.getDifficulty(serverLevel, mob.position());
            return difficulty >= ESMConfig.COMMON.ESM_demolitionMinDifficulty.get();
        }
        return true;
    }

    public static void setDirty() {}
    public static boolean isDirty() { return false; }
    public static void clearDirty() {}
}