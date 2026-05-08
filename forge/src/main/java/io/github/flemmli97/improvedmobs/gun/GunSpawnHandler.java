package io.github.flemmli97.improvedmobs.gun;

import io.github.flemmli97.improvedmobs.ai.AdvancedGunWieldingGoal;
import io.github.flemmli97.improvedmobs.ai.GunWieldingGoal;
import io.github.flemmli97.improvedmobs.forge.config.GunMobConfig;
import io.github.flemmli97.improvedmobs.difficulty.DifficultyData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Handles spawning gun-wielding mobs based on difficulty.
 * Integrates with ImprovedMobs' difficulty system.
 */
@Mod.EventBusSubscriber
public class GunSpawnHandler {

    /**
     * Called when an entity joins the world.
     * Checks if it should be given a gun based on difficulty.
     */
    @SubscribeEvent
    public static void onEntitySpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }

        if (!GunMobConfig.enabled.get()) {
            return;
        }

        // Check if CGM is loaded
        if (!GunRegistry.isAvailable()) {
            return;
        }

        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }

        // Check if this mob type can use guns
        if (!GunRegistry.canMobUseGuns(mob.getType())) {
            return;
        }

        // Get difficulty for this mob
        float difficulty = getDifficultyForMob(mob);

        // Roll for gun spawn
        float spawnChance = GunMobConfig.getSpawnChance(difficulty);
        if (mob.getRandom().nextFloat() > spawnChance) {
            return;
        }

        // Give mob a gun
        equipMobWithGun(mob, difficulty);
    }

    /**
     * Equip a mob with a gun and set up gun AI.
     */
    public static void equipMobWithGun(Mob mob, float difficulty) {
        // Get appropriate gun for mob type
        ItemStack gun = GunRegistry.getRandomGun(mob.getType(), mob.getRandom());
        if (gun.isEmpty()) {
            return;
        }

        // Equip gun in main hand
        mob.setItemInHand(InteractionHand.MAIN_HAND, gun);

        // Prevent gun from dropping
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.0f);

        // Initialize gun data
        MobGunData gunData = MobGunData.get(mob);
        gunData.initialize(gun, difficulty);

        // Add gun AI goal
        if (mob instanceof Zombie) {
            mob.goalSelector.addGoal(2, new GunWieldingGoal(mob, difficulty));
        } else if (mob instanceof Skeleton) {
            mob.goalSelector.addGoal(2, new AdvancedGunWieldingGoal(mob, difficulty));
        }
    }

    /**
     * Get difficulty for a mob using ImprovedMobs' difficulty system.
     */
    private static float getDifficultyForMob(LivingEntity mob) {
        try {
            // Try to get difficulty from ImprovedMobs
            if (mob.level().getServer() != null) {
                DifficultyData difficultyData = DifficultyData.get(mob.level().getServer());
                if (difficultyData != null) {
                    return difficultyData.getDifficulty();
                }
            }
        } catch (Exception e) {
            // Fallback to default difficulty
        }

        // Default difficulty based on world difficulty
        return switch (mob.level().getDifficulty()) {
            case PEACEFUL -> 0;
            case EASY -> 50;
            case NORMAL -> 125;
            case HARD -> 200;
        };
    }

    /**
     * Force equip a mob with a gun (for testing/commands).
     */
    public static void forceEquipGun(Mob mob, float difficulty) {
        equipMobWithGun(mob, difficulty);
    }
}
