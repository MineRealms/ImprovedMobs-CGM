package io.github.flemmli97.improvedmobs.forge.esm.ai;

import io.github.flemmli97.improvedmobs.ai.BlockBreakGoal;
import io.github.flemmli97.improvedmobs.config.Config;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMConfig;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import io.github.flemmli97.improvedmobs.utils.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.ArrayList;
import java.util.List;

public class EnhancedBlockBreakGoal extends Goal {

    private final Mob living;
    private LivingEntity target;
    private BlockPos markedLoc;
    private BlockPos entityPos;
    private int digTimer;
    private int cooldown = Config.CommonConfig.breakerInitCooldown;

    private final List<BlockPos> breakAOE = new ArrayList<>();
    private int breakIndex;
    private final int digHeight;
    private int scanTick = 0;

    private final boolean useRaycast;
    private final boolean useEnhancedDrop;
    private final boolean useSmartBreak;
    private final double minRange;
    private final double maxRange;

    public EnhancedBlockBreakGoal(Mob living, boolean useRaycast, boolean useEnhancedDrop, boolean useSmartBreak, double minRange, double maxRange) {
        this.living = living;
        this.useRaycast = useRaycast;
        this.useEnhancedDrop = useEnhancedDrop;
        this.useSmartBreak = useSmartBreak;
        this.minRange = minRange;
        this.maxRange = maxRange;
        int digWidth = living.getBbWidth() < 1 ? 0 : Mth.ceil(living.getBbWidth());
        this.digHeight = (int) living.getBbHeight() + 1;
        for (int i = this.digHeight; i >= 0; i--)
            this.breakAOE.add(new BlockPos(0, i, 0));
        for (int z = digWidth + 1; z >= -digWidth; z--)
            for (int y = this.digHeight; y >= 0; y--) {
                for (int x = 0; x <= digWidth; x++) {
                    if (z != 0) {
                        this.breakAOE.add(new BlockPos(x, y, z));
                        if (x != 0)
                            this.breakAOE.add(new BlockPos(-x, y, z));
                    }
                }
            }
    }

    public static boolean shouldUseEnhanced(Mob mob) {
        if (!ESMRuntimeConfig.diggingEnabled || !ESMRuntimeConfig.globalAIEnabled)
            return false;
        if (!ESMConfig.COMMON.ESM_diggerMobs.get())
            return false;
        return true;
    }

    @Override
    public boolean canUse() {
        if (!shouldUseEnhanced(this.living))
            return false;

        this.target = this.living.getTarget();
        if (this.entityPos == null) {
            this.entityPos = this.living.blockPosition();
            this.cooldown = Config.CommonConfig.breakerCooldown;
        }
        if (--this.cooldown <= 0) {
            if (!this.entityPos.equals(this.living.blockPosition())) {
                this.entityPos = null;
                this.cooldown = Config.CommonConfig.breakerCooldown;
                return false;
            } else if (this.target != null && this.living.distanceTo(this.target) > 1D) {
                BlockPos blockPos = null;
                if (this.useSmartBreak || this.useRaycast) {
                    blockPos = getRaycastDiggingLocation();
                }
                if (blockPos == null && this.useSmartBreak) {
                    blockPos = getSmartDiggingLocation();
                }
                if (blockPos == null) {
                    blockPos = getFallbackDiggingLocation();
                }
                if (blockPos == null)
                    return false;
                this.cooldown = Config.CommonConfig.breakerCooldown;
                this.markedLoc = blockPos;
                this.entityPos = this.living.blockPosition();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return this.target != null && this.target.isAlive() && this.living.isAlive() && this.markedLoc != null && nearSameSpace(this.entityPos, this.living.blockPosition()) && this.living.distanceTo(this.target) > 1D;
    }

    private boolean nearSameSpace(BlockPos pos1, BlockPos pos2) {
        return pos1 != null && pos2 != null && pos1.getX() == pos2.getX() && pos1.getZ() == pos2.getZ() && Math.abs(pos1.getY() - pos2.getY()) <= 1;
    }

    @Override
    public void stop() {
        this.breakIndex = 0;
        this.scanTick = 0;
        if (this.markedLoc != null)
            this.living.level().destroyBlockProgress(this.living.getId(), this.markedLoc, -1);
        this.markedLoc = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.markedLoc == null || this.living.level().getBlockState(this.markedLoc).getCollisionShape(this.living.level(), this.markedLoc).isEmpty()) {
            this.digTimer = 0;
            return;
        }
        BlockState state = this.living.level().getBlockState(this.markedLoc);
        float str = Utils.getBlockStrength(this.living, state, this.living.level(), this.markedLoc);
        str = str == Float.POSITIVE_INFINITY ? 1 : str / (1 + str * 6) * (this.digTimer * breakSpeedMod() + 1);
        if (str >= 1F) {
            this.digTimer = 0;
            this.cooldown *= 0.5;
            boolean canHarvest = Utils.canHarvest(state, this.living.getMainHandItem()) || Utils.canHarvest(state, this.living.getOffhandItem());
            if (this.useEnhancedDrop && canHarvest && this.living.level() instanceof ServerLevel serverLevel) {
                attemptEnhancedBreak(serverLevel, state, canHarvest);
            } else {
                this.living.level().destroyBlock(this.markedLoc, canHarvest);
            }
            this.living.level().destroyBlockProgress(this.living.getId(), this.markedLoc, -1);
            this.markedLoc = null;
            if (!aboveTarget()) {
                this.living.setSpeed(0);
                this.living.getNavigation().stop();
                this.living.getNavigation().moveTo(this.living.getNavigation().createPath(this.target, 0), 1D);
            }
        } else {
            this.digTimer++;
            if (this.digTimer % 5 == 0) {
                this.living.swing(InteractionHand.MAIN_HAND);
                this.living.getLookControl().setLookAt(this.markedLoc.getX(), this.markedLoc.getY(), this.markedLoc.getZ(), 0.0F, 0.0F);
                this.living.level().destroyBlockProgress(this.living.getId(), this.markedLoc, (int) (str * 10) - 1);
            }
        }
    }

    private void attemptEnhancedBreak(ServerLevel serverLevel, BlockState state, boolean canHarvest) {
        FakePlayer player = FakePlayerFactory.getMinecraft(serverLevel);
        ItemStack heldItem = this.living.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, heldItem);
        player.setItemInHand(InteractionHand.OFF_HAND, this.living.getOffhandItem());
        player.setPos(this.living.position().x(), this.living.position().y(), this.living.position().z());
        var tile = this.living.level().getBlockEntity(this.markedLoc);
        state.getBlock().playerDestroy(serverLevel, player, this.markedLoc, state, tile, heldItem);
        this.living.level().destroyBlock(this.markedLoc, false);
    }

    private float breakSpeedMod() {
        float mod = Config.CommonConfig.breakSpeedBaseMod;
        return mod;
    }

    private BlockPos getRaycastDiggingLocation() {
        if (this.target == null) {
            return null;
        }
        Vec3 start = this.living.position().add(0, this.living.getEyeHeight() * 0.5, 0);
        Vec3 end = this.target.position().add(0, this.target.getEyeHeight() * 0.5, 0);
        double navDist = this.living.getAttributeValue(Attributes.FOLLOW_RANGE);
        double distToTarget = start.distanceTo(end);
        if (distToTarget > navDist || distToTarget < this.minRange) {
            return null;
        }
        Vec3 direction = end.subtract(start).normalize();
        for (double d = this.minRange; d <= Math.min(distToTarget, this.maxRange); d += 0.5) {
            Vec3 checkPos = start.add(direction.scale(d));
            BlockPos pos = BlockPos.containing(checkPos);
            BlockState state = this.living.level().getBlockState(pos);
            if (!state.isAir() && state.getDestroySpeed(this.living.level(), pos) >= 0.0f) {
                if (canBreakSmart(state, pos)) {
                    return pos;
                }
            }
        }
        return null;
    }

    private BlockPos getSmartDiggingLocation() {
        if (this.target == null) {
            return null;
        }
        double navDist = this.living.getAttributeValue(Attributes.FOLLOW_RANGE);
        double distToTarget = this.living.distanceTo(this.target);
        if (distToTarget > navDist || distToTarget < this.minRange) {
            return null;
        }
        double heightDiff = this.target.getY() - this.living.getY();
        if (heightDiff > 0 && heightDiff < 4.0) {
            BlockPos checkPos = this.living.blockPosition().above((int) heightDiff + 1);
            BlockState state = this.living.level().getBlockState(checkPos);
            if (canBreakSmart(state, checkPos)) {
                return checkPos;
            }
        }
        return null;
    }

    private BlockPos getFallbackDiggingLocation() {
        ItemStack item = this.living.getMainHandItem();
        ItemStack itemOff = this.living.getOffhandItem();
        BlockPos pos = this.living.blockPosition();
        BlockState state;
        if (this.living.getTarget() != null) {
            Vec3 target = this.living.getTarget().position();
            if (aboveTarget() && Math.abs(target.x - pos.getX()) <= 1 && Math.abs(target.z - pos.getZ()) <= 1) {
                pos = this.living.blockPosition().below();
                state = this.living.level().getBlockState(pos);
                if (this.canBreak(this.living, state, pos, item, itemOff)) {
                    this.breakIndex = 0;
                    return pos;
                }
            }
        }
        var rot = BlockBreakGoal.getDigDirection(this.living);
        BlockPos offset = this.breakAOE.get(this.breakIndex);
        offset = new BlockPos(offset.getX(), aboveTarget() ? (-(offset.getY() - this.digHeight)) : offset.getY(), offset.getZ());
        pos = pos.offset(offset.rotate(rot));
        state = this.living.level().getBlockState(pos);
        if (this.canBreak(this.living, state, pos, item, itemOff)) {
            this.breakIndex = 0;
            return pos;
        }
        this.breakIndex++;
        if (this.breakIndex == this.breakAOE.size())
            this.breakIndex = 0;
        return null;
    }

    private boolean canBreakSmart(BlockState state, BlockPos pos) {
        ItemStack item = this.living.getMainHandItem();
        ItemStack itemOff = this.living.getOffhandItem();
        return Config.CommonConfig.breakableBlocks.canBreak(state, pos, this.living.level(), this.living, CollisionContext.of(this.living)) && (Utils.canHarvest(state, item) || Utils.canHarvest(state, itemOff));
    }

    private boolean canBreak(LivingEntity entity, BlockState state, BlockPos pos, ItemStack item, ItemStack itemOff) {
        return Config.CommonConfig.breakableBlocks.canBreak(state, pos, entity.level(), entity, CollisionContext.of(entity)) && (Utils.canHarvest(state, item) || Utils.canHarvest(state, itemOff));
    }

    private boolean aboveTarget() {
        return this.target.getY() < this.living.getY() + 1.1;
    }
}