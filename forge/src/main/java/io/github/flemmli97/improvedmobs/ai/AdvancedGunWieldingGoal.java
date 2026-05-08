package io.github.flemmli97.improvedmobs.ai;

import io.github.flemmli97.improvedmobs.forge.config.GunMobConfig;
import io.github.flemmli97.improvedmobs.gun.MobGunHandler;
import io.github.flemmli97.improvedmobs.gun.TrajectoryValidator;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Advanced AI Goal for skeletons wielding guns.
 * Includes predictive aiming for moving targets and prefers longer engagement ranges.
 */
public class AdvancedGunWieldingGoal extends GunWieldingGoal {

    public AdvancedGunWieldingGoal(Mob mob, float difficulty) {
        super(mob, difficulty);

        // Skeletons prefer longer range
        float rangeMultiplier = GunMobConfig.skeletonOptimalRangeMultiplier.get().floatValue();
        this.optimalRange = this.maxRange * rangeMultiplier;
    }

    @Override
    protected void fireGun(LivingEntity target, ItemStack gunStack) {
        Vec3 aimPoint;

        // Use predictive aiming if enabled
        if (GunMobConfig.skeletonPredictiveAiming.get()) {
            aimPoint = calculatePredictiveAimPoint(target, gunStack);
        } else {
            aimPoint = MobGunHandler.calculateAimPoint(this.mob, target, this.accuracy);
        }

        // Aim at predicted position
        MobGunHandler.aimAt(this.mob, aimPoint);

        // Fire gun
        MobGunHandler.fireMobGun(this.mob, target, gunStack, this.accuracy);
    }

    /**
     * Calculate aim point with predictive leading for moving targets.
     */
    protected Vec3 calculatePredictiveAimPoint(LivingEntity target, ItemStack gunStack) {
        Object gun = MobGunHandler.getGunProperties(gunStack);
        if (gun == null) {
            return target.position().add(0, target.getEyeHeight() * 0.8, 0);
        }

        // Get bullet speed using compat layer
        double bulletSpeed = io.github.flemmli97.improvedmobs.gun.compat.CGMCompat.getBulletSpeed(gun);

        // Calculate lead
        Vec3 predictedPos = TrajectoryValidator.calculateLead(this.mob, target, bulletSpeed);

        // Apply accuracy-based spread
        if (this.accuracy < 1.0f) {
            float inaccuracy = (1.0f - this.accuracy) * 1.5f; // Skeletons are more accurate
            double offsetX = (this.mob.getRandom().nextDouble() - 0.5) * inaccuracy;
            double offsetY = (this.mob.getRandom().nextDouble() - 0.5) * inaccuracy;
            double offsetZ = (this.mob.getRandom().nextDouble() - 0.5) * inaccuracy;
            predictedPos = predictedPos.add(offsetX, offsetY, offsetZ);
        }

        return predictedPos;
    }

    @Override
    protected boolean shouldFire(LivingEntity target, ItemStack gunStack, double distance) {
        // Skeletons are more patient - they wait for better shots
        if (!super.shouldFire(target, gunStack, distance)) {
            return false;
        }

        // Additional check: prefer firing when target is moving predictably
        if (GunMobConfig.skeletonPredictiveAiming.get()) {
            Vec3 targetVelocity = target.getDeltaMovement();
            double targetSpeed = targetVelocity.horizontalDistance();

            // If target is moving, check if we can predict their path
            if (targetSpeed > 0.05) {
                // Calculate predicted position
                Object gun = MobGunHandler.getGunProperties(gunStack);
                if (gun != null) {
                    double bulletSpeed = io.github.flemmli97.improvedmobs.gun.compat.CGMCompat.getBulletSpeed(gun);
                    Vec3 predictedPos = TrajectoryValidator.calculateLead(this.mob, target, bulletSpeed);

                    // Check if predicted position is still in range
                    double predictedDistance = this.mob.position().distanceTo(predictedPos);
                    if (predictedDistance > this.maxRange) {
                        return false; // Target will be out of range
                    }
                }
            }
        }

        return true;
    }

    @Override
    public void tick() {
        super.tick();

        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return;
        }

        // Skeletons try to maintain distance - back away if target gets too close
        double distance = this.mob.distanceTo(target);
        double minSafeDistance = this.optimalRange * 0.5;

        if (distance < minSafeDistance && this.seeTime > 0) {
            // Back away from target
            Vec3 awayVector = this.mob.position().subtract(target.position()).normalize();
            Vec3 retreatPos = this.mob.position().add(awayVector.scale(2.0));

            this.mob.getNavigation().moveTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.2);
        }
    }
}
