package io.github.flemmli97.improvedmobs.forge.esm.ai;

import io.github.flemmli97.improvedmobs.forge.esm.config.ESMConfig;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.List;

public class ESM_EntityAIDigging extends Goal {
    private BlockPos target;
    private float yOffset = 0.0f;
    private Mob digger;
    private BlockPos curBlock;
    private int scanTick = 0;
    private int digTick = 0;
    private BlockPos obsPos = null;
    private int obsTick = 0;

    public ESM_EntityAIDigging(Mob digger) {
        this.digger = digger;
    }

    @Override
    public boolean canUse() {
        if (!ESMRuntimeConfig.diggingEnabled || !ESMRuntimeConfig.globalAIEnabled)
            return false;

        this.target = this.getTarget();
        if (this.target == null || !this.digger.getNavigation().isDone()) {
            return false;
        }
        double dist = getDistance(this.digger, this.target.getX(), this.target.getY(), this.target.getZ());
        double navDist = this.digger.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (dist < 1.0 || dist > navDist * navDist) {
            return false;
        }
        if (this.obsPos == null) {
            this.obsPos = this.digger.blockPosition();
        }
        if (!this.obsPos.equals(this.digger.blockPosition())) {
            this.obsTick = 0;
            this.obsPos = null;
            return false;
        }
        if (++this.obsTick < 20) {
            return false;
        }
        this.curBlock = this.curBlock != null && this.digger.distanceToSqr(Vec3.atCenterOf(this.curBlock)) <= 256.0 && this.canHarvest(this.digger, this.curBlock) ? this.curBlock : this.getNextBlock(this.digger, this.target, 2.0);
        return this.curBlock != null;
    }

    private double getDistance(LivingEntity entity, double x, double y, double z) {
        double d0 = entity.getX() - x;
        double d1 = entity.getY() - y;
        double d2 = entity.getZ() - z;
        return d0 * d0 + d1 * d1 + d2 * d2;
    }

    private BlockPos getTarget() {
        LivingEntity diggerTarget = this.digger.getTarget();
        if (diggerTarget != null && diggerTarget.isAlive()) {
            this.yOffset = diggerTarget.getEyeHeight();
            return diggerTarget.blockPosition();
        }
        this.yOffset = 0.0f;
        return null;
    }

    @Override
    public void start() {
        super.start();
        this.digger.getNavigation().stop();
        this.obsTick = 0;
        this.obsPos = null;
    }

    @Override
    public void stop() {
        this.curBlock = null;
        this.digTick = 0;
        this.obsTick = 0;
        this.obsPos = null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.target != null && this.curBlock != null && this.digger.distanceToSqr(Vec3.atCenterOf(this.curBlock)) <= 256.0 && this.canHarvest(this.digger, this.curBlock);
    }

    @Override
    public void tick() {
        this.digger.getLookControl().setLookAt(this.target.getX(), this.target.getY() + this.yOffset, this.target.getZ(), (float) this.digger.getMaxHeadXRot(), (float) this.digger.getMaxHeadYRot());
        this.digger.getNavigation().stop();
        ++this.digTick;
        float str = getBlockStrength((LivingEntity) this.digger, this.digger.level(), this.curBlock) * ((float) this.digTick + 1.0f);
        ItemStack heldItem = this.digger.getMainHandItem();
        BlockState state = this.digger.level().getBlockState(this.curBlock);
        if (this.digger.level().getBlockState(this.curBlock).isAir()) {
            this.stop();
        } else if (str >= 1.0f) {
            boolean canHarvest = canHarvestBlock(state, heldItem);
            if (canHarvest && this.digger.level() instanceof ServerLevel serverLevel) {
                FakePlayer player = FakePlayerFactory.getMinecraft(serverLevel);
                player.setItemInHand(InteractionHand.MAIN_HAND, heldItem);
                player.setItemInHand(InteractionHand.OFF_HAND, this.digger.getOffhandItem());
                player.setPos(this.digger.position().x(), this.digger.position().y(), this.digger.position().z());
                BlockEntity tile = this.digger.level().getBlockEntity(this.curBlock);
                state.getBlock().playerDestroy(serverLevel, player, this.curBlock, state, tile, heldItem);
            }
            this.digger.level().destroyBlock(this.curBlock, false);
            if (this.digger.getNavigation().createPath(this.target, 0) != null)
                this.digger.getNavigation().moveTo(this.digger.getNavigation().createPath(this.target, 0), this.digger.getSpeed());
            this.stop();
        } else if (this.digTick % 5 == 0) {
            this.digger.level().playSound(null, this.curBlock, state.getSoundType().getHitSound(), SoundSource.BLOCKS, 1.0f, 1.0f);
            this.digger.swing(InteractionHand.MAIN_HAND);
            this.digger.level().destroyBlockProgress(this.digger.getId(), this.curBlock, (int) (str * 10.0f));
        }
    }

    private float getBlockStrength(LivingEntity entity, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir())
            return Float.POSITIVE_INFINITY;
        float f = state.getDestroySpeed(level, pos);
        if (f < 0.0f)
            return 0.0f;
        return f;
    }

    private boolean canHarvestBlock(BlockState state, ItemStack heldItem) {
        return !state.requiresCorrectToolForDrops() || heldItem.isEmpty() || heldItem.isCorrectToolForDrops(state);
    }

    private BlockPos getNextBlock(Mob entityLiving, BlockPos target, double dist) {
        BlockPos p2;
        int digHeight;
        int digWidth = Mth.ceil((float) entityLiving.getBbWidth());
        int passMax = digWidth * digWidth * (digHeight = Mth.ceil((float) entityLiving.getBbHeight()));
        if (passMax <= 0) {
            return null;
        }
        int y = this.scanTick % digHeight;
        int x = this.scanTick % (digWidth * digHeight) / digHeight;
        int z = this.scanTick / (digWidth * digHeight);
        double rayX = (double) x + Math.floor(entityLiving.getX()) + 0.5 - (double) digWidth / 2.0;
        double rayY = (double) y + Math.floor(entityLiving.getY()) + 0.5;
        double rayZ = (double) z + Math.floor(entityLiving.getZ()) + 0.5 - (double) digWidth / 2.0;
        Vec3 rayOrigin = new Vec3(rayX, rayY, rayZ);
        Vec3 rayOffset = new Vec3(Math.floor(target.getX()) + 0.5, Math.floor(target.getY()) + 0.5, Math.floor(target.getZ()) + 0.5);
        rayOffset = rayOffset.add((double) x - (double) digWidth / 2.0, (double) y, (double) z - (double) digWidth / 2.0);
        Vec3 norm = rayOffset.subtract(rayOrigin).normalize();
        if (Math.abs(norm.x) == Math.abs(norm.z) && norm.x != 0.0) {
            norm = new Vec3(norm.x, norm.y, 0.0).normalize();
        }
        rayOffset = rayOrigin.add(norm.scale(dist));
        BlockPos p1 = entityLiving.blockPosition();
        if (getDistanceVec3i(p1, (double) (p2 = target).getX(), (double) p1.getY(), (double) p2.getZ()) < 4.0) {
            if ((double) (p2.getY() - p1.getY()) > 2.0) {
                rayOffset = rayOrigin.add(0.0, dist, 0.0);
            } else if ((double) (p2.getY() - p1.getY()) < -2.0) {
                rayOffset = rayOrigin.add(0.0, -dist, 0.0);
            }
        }
        BlockHitResult ray = entityLiving.level().clip(new ClipContext(rayOrigin, rayOffset, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, null));
        this.scanTick = (this.scanTick + 1) % passMax;
        if (ray != null && ray.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = ray.getBlockPos();
            BlockState state = entityLiving.level().getBlockState(pos);
            if (this.canHarvest(entityLiving, pos)) {
                return pos;
            }
        }
        return null;
    }

    private double getDistanceVec3i(Vec3i from, double x, double y, double z) {
        double d0 = from.getX() - x;
        double d1 = from.getY() - y;
        double d2 = from.getZ() - z;
        return d0 * d0 + d1 * d1 + d2 * d2;
    }

    private boolean canHarvest(Mob entity, BlockPos pos) {
        BlockState state = entity.level().getBlockState(pos);
        if (!state.isAir() && state.getDestroySpeed(entity.level(), pos) >= 0.0f) {
            if (!ESMConfig.COMMON.ESM_diggingRequiresTools.get()) {
                return true;
            }
            ItemStack held = entity.getMainHandItem();
            return !held.isEmpty() && held.isCorrectToolForDrops(state);
        }
        return false;
    }
}