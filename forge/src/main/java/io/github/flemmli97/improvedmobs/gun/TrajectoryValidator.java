package io.github.flemmli97.improvedmobs.gun;

import io.github.flemmli97.improvedmobs.forge.config.GunMobConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Utility class for validating line-of-sight and trajectory for gun-wielding mobs.
 * Ensures mobs don't shoot through walls and only fire when they have a clear shot.
 */
public class TrajectoryValidator {

    /**
     * Check if a mob has a clear line of sight to a target.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @return true if there's a clear line of sight
     */
    public static boolean hasLineOfSight(LivingEntity shooter, LivingEntity target) {
        if (!GunMobConfig.requireLineOfSight.get()) {
            return true; // Line of sight check disabled
        }

        Level world = shooter.level();
        Vec3 shooterEye = shooter.getEyePosition();
        Vec3 targetCenter = target.position().add(0, target.getEyeHeight() * 0.5, 0);

        // Perform raycast from shooter to target
        ClipContext context = new ClipContext(
                shooterEye,
                targetCenter,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                shooter
        );

        BlockHitResult result = world.clip(context);

        // If we hit a block before reaching the target, no line of sight
        return result.getType() == HitResult.Type.MISS;
    }

    /**
     * Calculate the probability of hitting the target from the current position.
     * Takes into account distance, accuracy, and obstacles.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @param accuracy The mob's accuracy (0.0 - 1.0)
     * @param gunRange The maximum range of the gun
     * @return Probability of hitting (0.0 - 1.0)
     */
    public static float calculateHitProbability(LivingEntity shooter, LivingEntity target,
                                                 float accuracy, float gunRange) {
        // Base probability from accuracy
        float probability = accuracy;

        // Distance factor - closer = higher probability
        double distance = shooter.distanceTo(target);
        float distanceFactor = 1.0f - (float) Math.min(distance / gunRange, 1.0);
        probability *= (0.5f + distanceFactor * 0.5f); // 50% base + 50% from distance

        // Target movement factor - moving targets are harder to hit
        Vec3 targetVelocity = target.getDeltaMovement();
        double targetSpeed = targetVelocity.horizontalDistance();
        if (targetSpeed > 0.1) {
            float movementPenalty = (float) Math.min(targetSpeed * 0.3, 0.3); // Max 30% penalty
            probability *= (1.0f - movementPenalty);
        }

        // Line of sight check
        if (!hasLineOfSight(shooter, target)) {
            return 0.0f; // Can't hit if no line of sight
        }

        return Math.max(0.0f, Math.min(1.0f, probability));
    }

    /**
     * Check if the mob should fire based on hit probability.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @param accuracy The mob's accuracy
     * @param gunRange The gun's maximum range
     * @return true if the mob should fire
     */
    public static boolean shouldFire(LivingEntity shooter, LivingEntity target,
                                     float accuracy, float gunRange) {
        float hitProbability = calculateHitProbability(shooter, target, accuracy, gunRange);
        float minProbability = GunMobConfig.minHitProbability.get().floatValue();

        return hitProbability >= minProbability;
    }

    /**
     * Check if there are any obstacles between shooter and target at a specific height.
     * Useful for checking if bullets would hit blocks.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @param heightOffset Vertical offset from shooter eye position
     * @return true if path is clear
     */
    public static boolean isPathClear(LivingEntity shooter, LivingEntity target, double heightOffset) {
        Level world = shooter.level();
        Vec3 start = shooter.getEyePosition().add(0, heightOffset, 0);
        Vec3 end = target.position().add(0, target.getEyeHeight() * 0.5 + heightOffset, 0);

        ClipContext context = new ClipContext(
                start,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                shooter
        );

        BlockHitResult result = world.clip(context);
        return result.getType() == HitResult.Type.MISS;
    }

    /**
     * Get the closest point on the target that has line of sight.
     * Useful for aiming around partial cover.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @return The best aim point, or null if no line of sight at all
     */
    public static Vec3 getBestAimPoint(LivingEntity shooter, LivingEntity target) {
        // Try different heights on the target
        double[] heightOffsets = {
                target.getEyeHeight() * 0.9,  // Head
                target.getEyeHeight() * 0.5,  // Chest
                target.getEyeHeight() * 0.2   // Legs
        };

        for (double offset : heightOffsets) {
            Vec3 testPoint = target.position().add(0, offset, 0);
            Vec3 shooterEye = shooter.getEyePosition();

            ClipContext context = new ClipContext(
                    shooterEye,
                    testPoint,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    shooter
            );

            BlockHitResult result = shooter.level().clip(context);
            if (result.getType() == HitResult.Type.MISS) {
                return testPoint;
            }
        }

        // No clear shot found
        return null;
    }

    /**
     * Check if the target is within effective range.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @param gunRange The gun's maximum range
     * @return true if target is within range
     */
    public static boolean isInRange(LivingEntity shooter, LivingEntity target, float gunRange) {
        double distance = shooter.distanceTo(target);
        return distance <= gunRange;
    }

    /**
     * Check if the target is at optimal range for engagement.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @param optimalRange The optimal engagement range
     * @param tolerance Tolerance range (e.g., 0.2 = 20% tolerance)
     * @return true if target is at optimal range
     */
    public static boolean isAtOptimalRange(LivingEntity shooter, LivingEntity target,
                                           float optimalRange, float tolerance) {
        double distance = shooter.distanceTo(target);
        float minRange = optimalRange * (1.0f - tolerance);
        float maxRange = optimalRange * (1.0f + tolerance);

        return distance >= minRange && distance <= maxRange;
    }

    /**
     * Calculate lead for moving targets (predictive aiming).
     * Returns the position where the target will be when the bullet arrives.
     *
     * @param shooter The mob shooting
     * @param target The target entity
     * @param bulletSpeed The speed of the bullet
     * @return The predicted target position
     */
    public static Vec3 calculateLead(LivingEntity shooter, LivingEntity target, double bulletSpeed) {
        Vec3 targetPos = target.position().add(0, target.getEyeHeight() * 0.5, 0);
        Vec3 targetVelocity = target.getDeltaMovement();

        // Calculate time for bullet to reach target
        double distance = shooter.distanceTo(target);
        double travelTime = distance / bulletSpeed;

        // Predict where target will be
        Vec3 predictedPos = targetPos.add(targetVelocity.scale(travelTime));

        return predictedPos;
    }

    /**
     * Check if a position is safe to shoot from (not too close to walls/obstacles).
     * Prevents mobs from shooting when they're pressed against walls.
     *
     * @param shooter The mob shooting
     * @return true if position is safe to shoot from
     */
    public static boolean isSafeShootingPosition(LivingEntity shooter) {
        Level world = shooter.level();
        BlockPos pos = shooter.blockPosition();

        // Check if there's a block directly in front of the mob
        Vec3 lookVec = shooter.getLookAngle();
        BlockPos frontPos = pos.offset(
                (int) Math.round(lookVec.x),
                0,
                (int) Math.round(lookVec.z)
        );

        return world.getBlockState(frontPos).isAir();
    }
}
