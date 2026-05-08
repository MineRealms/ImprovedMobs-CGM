package io.github.flemmli97.improvedmobs.ai;

import io.github.flemmli97.improvedmobs.forge.config.GunMobConfig;
import io.github.flemmli97.improvedmobs.gun.GunRegistry;
import io.github.flemmli97.improvedmobs.gun.MobGunData;
import io.github.flemmli97.improvedmobs.gun.MobGunHandler;
import io.github.flemmli97.improvedmobs.gun.TrajectoryValidator;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * AI Goal for zombies wielding guns.
 * Handles movement, aiming, and firing behavior.
 */
public class GunWieldingGoal extends Goal {

    protected final Mob mob;
    protected final float difficulty;
    protected float maxRange;
    protected float optimalRange;
    protected float accuracy;
    protected int attackCooldown = 0;
    protected int seeTime = 0;
    protected boolean strafingClockwise;
    protected boolean strafingBackwards;
    protected int strafingTime = -1;

    public GunWieldingGoal(Mob mob, float difficulty) {
        this.mob = mob;
        this.difficulty = difficulty;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));

        // Calculate stats based on difficulty
        this.accuracy = GunMobConfig.getAccuracy(difficulty);

        // Initialize range from gun
        ItemStack gunStack = mob.getMainHandItem();
        if (GunRegistry.isGun(gunStack)) {
            Object gun = MobGunHandler.getGunProperties(gunStack);
            if (gun != null) {
                this.maxRange = MobGunHandler.getGunRange(gun);
                float rangeMultiplier = GunMobConfig.zombieOptimalRangeMultiplier.get().floatValue();
                this.optimalRange = this.maxRange * rangeMultiplier;
            }
        }
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }

        // Check if mob has a gun
        ItemStack gunStack = this.mob.getMainHandItem();
        return GunRegistry.isGun(gunStack);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }

        // Check if still has gun
        ItemStack gunStack = this.mob.getMainHandItem();
        return GunRegistry.isGun(gunStack);
    }

    @Override
    public void start() {
        super.start();
        this.attackCooldown = 0;
        this.seeTime = 0;
    }

    @Override
    public void stop() {
        super.stop();
        this.seeTime = 0;
        this.attackCooldown = 0;
        this.strafingTime = -1;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return;
        }

        ItemStack gunStack = this.mob.getMainHandItem();
        if (!GunRegistry.isGun(gunStack)) {
            return;
        }

        // Update gun data
        MobGunData gunData = MobGunData.get(this.mob);
        gunData.tick(this.mob);

        // Check line of sight
        boolean canSee = this.mob.getSensing().hasLineOfSight(target);
        boolean flag1 = this.seeTime > 0;
        if (canSee != flag1) {
            this.seeTime = 0;
        }
        if (canSee) {
            ++this.seeTime;
        } else {
            --this.seeTime;
        }

        // Get distance to target
        double distance = this.mob.distanceTo(target);
        double distanceSq = this.mob.distanceToSqr(target);

        // Movement behavior
        if (distanceSq <= this.optimalRange * this.optimalRange && this.seeTime >= 20) {
            // At optimal range - strafe
            this.mob.getNavigation().stop();
            ++this.strafingTime;
        } else {
            // Move to optimal range
            this.mob.getNavigation().moveTo(target, 1.0);
            this.strafingTime = -1;
        }

        // Strafing behavior
        if (this.strafingTime >= 20) {
            if (this.mob.getRandom().nextFloat() < 0.3) {
                this.strafingClockwise = !this.strafingClockwise;
            }
            if (this.mob.getRandom().nextFloat() < 0.3) {
                this.strafingBackwards = !this.strafingBackwards;
            }
            this.strafingTime = 0;
        }

        if (this.strafingTime > -1) {
            if (distanceSq > this.optimalRange * this.optimalRange * 0.75) {
                this.strafingBackwards = false;
            } else if (distanceSq < this.optimalRange * this.optimalRange * 0.25) {
                this.strafingBackwards = true;
            }

            this.mob.getMoveControl().strafe(
                    this.strafingBackwards ? -0.5F : 0.5F,
                    this.strafingClockwise ? 0.5F : -0.5F
            );
            this.mob.lookAt(target, 30.0F, 30.0F);
        } else {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        // Shooting logic
        if (this.attackCooldown > 0) {
            --this.attackCooldown;
        }

        if (this.attackCooldown <= 0 && this.seeTime >= 5) {
            // Check if we should fire
            if (this.shouldFire(target, gunStack, distance)) {
                this.fireGun(target, gunStack);

                // Set cooldown based on gun fire rate and difficulty
                Object gun = MobGunHandler.getGunProperties(gunStack);
                if (gun != null) {
                    // Use reflection to get fire rate
                    try {
                        int baseRate = io.github.flemmli97.improvedmobs.gun.compat.CGMCompat.getMagazineSize(gun);
                        float fireRateMultiplier = GunMobConfig.getFireRateMultiplier(this.difficulty);
                        this.attackCooldown = (int) (baseRate / fireRateMultiplier);
                    } catch (Exception e) {
                        this.attackCooldown = 20; // Default 1 second
                    }
                }
            }
        }
    }

    /**
     * Check if the mob should fire at the target.
     */
    protected boolean shouldFire(LivingEntity target, ItemStack gunStack, double distance) {
        // Check if gun can fire
        if (!MobGunHandler.canMobFire(this.mob, gunStack)) {
            return false;
        }

        // Check if in range
        if (distance > this.maxRange) {
            return false;
        }

        // Check trajectory and hit probability
        return TrajectoryValidator.shouldFire(this.mob, target, this.accuracy, this.maxRange);
    }

    /**
     * Fire the gun at the target.
     */
    protected void fireGun(LivingEntity target, ItemStack gunStack) {
        // Calculate aim point with accuracy
        Vec3 aimPoint = MobGunHandler.calculateAimPoint(this.mob, target, this.accuracy);

        // Aim at target
        MobGunHandler.aimAt(this.mob, aimPoint);

        // Fire gun
        MobGunHandler.fireMobGun(this.mob, target, gunStack, this.accuracy);
    }

    /**
     * Get the difficulty level.
     */
    public float getDifficulty() {
        return this.difficulty;
    }

    /**
     * Get the accuracy.
     */
    public float getAccuracy() {
        return this.accuracy;
    }
}
