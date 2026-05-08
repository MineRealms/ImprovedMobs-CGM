package io.github.flemmli97.improvedmobs.forge.esm.ai;

import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class ESM_EntityAIJumpAtTarget extends Goal {
    private final Mob host;
    private net.minecraft.world.entity.LivingEntity target;
    private final double yDistance;
    private BlockPos pausePos = null;
    private int pauseTick = 0;
    private double distance;

    public ESM_EntityAIJumpAtTarget(Mob host, double yDistance) {
        this.host = host;
        this.yDistance = yDistance;
        this.setFlags(EnumSet.of(Goal.Flag.JUMP, Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!ESMRuntimeConfig.jumpAtTargetEnabled || !ESMRuntimeConfig.globalAIEnabled)
            return false;

        if (this.host.isVehicle()) {
            return false;
        }
        this.target = this.host.getTarget();
        if (this.target == null) {
            return false;
        }
        if (!this.target.isAlive() || !this.host.getNavigation().isDone()) {
            return false;
        }
        this.distance = this.host.distanceTo(this.target);
        if (!(this.distance < 4.0) && !(this.distance > 10.0)) {
            if (this.target.getY() < this.host.getY()) {
                return false;
            }
            if (this.pausePos == null) {
                this.pausePos = this.host.blockPosition();
            }
            if (!this.pausePos.equals(this.host.blockPosition())) {
                this.pauseTick = 0;
                this.pausePos = null;
                return false;
            }
            if (++this.pauseTick < 20) {
                return false;
            }
            return this.host.getRandom().nextInt(5) == 0;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return this.target != null && this.target.isAlive() && !this.host.onGround();
    }

    @Override
    public void start() {
        this.host.lookAt(this.target, 30.0f, 30.0f);
        Vec3 vec3 = this.host.getDeltaMovement();
        Vec3 vec31 = new Vec3(this.target.getX() - this.host.getX(), 0.0, this.target.getZ() - this.host.getZ());
        if (vec31.lengthSqr() > 1.0E-7) {
            boolean isLower = this.target.getY() < this.host.getY();
            vec31 = vec31.normalize().scale(this.distance * (isLower ? 0.05 : 0.075)).add(vec3.scale(0.4));
        }
        this.host.setDeltaMovement(vec31.x, this.yDistance, vec31.z);
    }
}