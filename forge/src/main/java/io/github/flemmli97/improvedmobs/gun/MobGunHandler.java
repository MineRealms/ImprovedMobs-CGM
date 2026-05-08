package io.github.flemmli97.improvedmobs.gun;

import io.github.flemmli97.improvedmobs.gun.compat.CGMCompat;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Handler for making mobs compatible with CGM's gun system.
 * Uses reflection to avoid hard dependency on CGM.
 */
public class MobGunHandler {

    /**
     * Fire a gun for a mob entity.
     * Handles projectile spawning, sounds, and effects.
     *
     * @param mob The mob firing
     * @param target The target entity
     * @param gunStack The gun item stack
     * @param accuracy Accuracy multiplier (0.0 - 1.0)
     * @return true if gun was fired successfully
     */
    public static boolean fireMobGun(LivingEntity mob, LivingEntity target, ItemStack gunStack, float accuracy) {
        if (!CGMCompat.isLoaded()) {
            return false;
        }

        if (!CGMCompat.isGun(gunStack)) {
            return false;
        }

        // Get mob gun data to check cooldown
        MobGunData gunData = MobGunData.get(mob);
        if (!gunData.canShoot()) {
            return false;
        }

        // Make mob look at target (only if mob is a Mob instance)
        if (mob instanceof Mob mobEntity) {
            mobEntity.getLookControl().setLookAt(target, 30.0f, 30.0f);
        }

        // Fire using CGM compat layer
        boolean success = CGMCompat.fireMobGun(mob, gunStack);

        if (success) {
            // Update gun data
            gunData.onShoot();
        }

        return success;
    }

    /**
     * Check if a mob can fire their gun.
     */
    public static boolean canMobFire(LivingEntity mob, ItemStack gunStack) {
        if (!CGMCompat.isLoaded()) {
            return false;
        }

        if (!CGMCompat.isGun(gunStack)) {
            return false;
        }

        MobGunData gunData = MobGunData.get(mob);
        return gunData.canShoot();
    }

    /**
     * Get gun properties from an item stack without player context.
     */
    public static Object getGunProperties(ItemStack gunStack) {
        if (!CGMCompat.isLoaded()) {
            return null;
        }

        return CGMCompat.getGunProperties(gunStack);
    }

    /**
     * Get the effective range of a gun.
     */
    public static float getGunRange(Object gun) {
        if (!CGMCompat.isLoaded() || gun == null) {
            return 0;
        }

        return CGMCompat.getGunRange(gun);
    }

    /**
     * Get the optimal engagement range for a gun (60% of max range).
     */
    public static float getOptimalRange(Object gun) {
        return getGunRange(gun) * 0.6f;
    }

    /**
     * Calculate accuracy-based aim offset for a target.
     * Returns a position to aim at with spread applied.
     */
    public static Vec3 calculateAimPoint(LivingEntity shooter, LivingEntity target, float accuracy) {
        Vec3 targetPos = target.position().add(0, target.getEyeHeight() * 0.8, 0);

        // Apply inaccuracy
        if (accuracy < 1.0f) {
            float inaccuracy = (1.0f - accuracy) * 2.0f; // Max 2 blocks of spread
            double offsetX = (shooter.getRandom().nextDouble() - 0.5) * inaccuracy;
            double offsetY = (shooter.getRandom().nextDouble() - 0.5) * inaccuracy;
            double offsetZ = (shooter.getRandom().nextDouble() - 0.5) * inaccuracy;
            targetPos = targetPos.add(offsetX, offsetY, offsetZ);
        }

        return targetPos;
    }

    /**
     * Make a mob aim at a specific point.
     */
    public static void aimAt(LivingEntity mob, Vec3 target) {
        double dx = target.x - mob.getX();
        double dy = target.y - (mob.getY() + mob.getEyeHeight());
        double dz = target.z - mob.getZ();

        double horizontalDist = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        float pitch = (float) (-(Mth.atan2(dy, horizontalDist) * (180.0 / Math.PI)));

        mob.setYRot(yaw);
        mob.setXRot(pitch);
        mob.yRotO = yaw;
        mob.xRotO = pitch;
        mob.yHeadRot = yaw;
        mob.yHeadRotO = yaw;
    }
}
