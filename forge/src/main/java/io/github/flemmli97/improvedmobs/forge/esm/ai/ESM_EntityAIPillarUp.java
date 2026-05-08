package io.github.flemmli97.improvedmobs.forge.esm.ai;

import io.github.flemmli97.improvedmobs.forge.esm.config.ESMConfig;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public class ESM_EntityAIPillarUp extends Goal {
    public static ResourceLocation blockName = new ResourceLocation("minecraft:cobblestone");
    public static boolean updateBlock = false;
    private static BlockState pillarBlock = Blocks.COBBLESTONE.defaultBlockState();
    private static final Direction[] placeSurface = new Direction[]{Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private int placeDelay = 15;
    private Mob builder;
    public BlockPos target;
    private BlockPos blockPos;

    public ESM_EntityAIPillarUp(Mob entity) {
        this.builder = entity;
    }

    @Override
    public boolean canUse() {
        if (!ESMRuntimeConfig.pillarEnabled || !ESMRuntimeConfig.globalAIEnabled)
            return false;

        this.target = this.getTarget();
        if (this.target == null) {
            return false;
        }

        double dist = getDistance(this.builder, this.target.getX(), this.builder.getY(), this.target.getZ());

        if (this.builder.getNavigation().isDone() && (dist < 4.0 && this.builder.onGround() || this.builder.isPassenger() || this.builder.isVehicle())) {
            BlockPos tmpPos = this.builder.blockPosition();
            int xOff = (int) Math.signum(Mth.floor((float) this.target.getX()) - tmpPos.getX());
            int zOff = (int) Math.signum(Mth.floor((float) this.target.getZ()) - tmpPos.getZ());
            boolean canPlace = false;
            for (Direction dir : placeSurface) {
                if (!this.builder.level().getBlockState(tmpPos.relative(dir)).isAir())
                    continue;
                canPlace = true;
                break;
            }

            if ((double) this.target.getY() - this.builder.getY() < 16.0 &&
                this.builder.level().getBlockState(tmpPos.offset(0, -2, 0)).isAir() &&
                this.builder.level().getBlockState(tmpPos.offset(0, -1, 0)).isAir()) {

                if (this.builder.level().getBlockState(tmpPos.offset(xOff, -1, 0)).isSolid()) {
                    tmpPos = tmpPos.offset(xOff, -1, 0);
                } else if (this.builder.level().getBlockState(tmpPos.offset(0, -1, zOff)).isSolid()) {
                    tmpPos = tmpPos.offset(0, -1, zOff);
                } else if ((double) this.target.getY() <= this.builder.getY()) {
                    return false;
                }
            } else if ((double) this.target.getY() <= this.builder.getY()) {
                return false;
            }

            if (!canPlace || !this.builder.level().getBlockState(tmpPos.offset(0, 2, 0)).isAir()) {
                return false;
            }
            this.blockPos = tmpPos;
            return true;
        }
        return false;
    }

    private double getDistance(LivingEntity entity, double x, double y, double z) {
        double d0 = entity.getX() - x;
        double d1 = entity.getY() - y;
        double d2 = entity.getZ() - z;
        return d0 * d0 + d1 * d1 + d2 * d2;
    }

    private BlockPos getTarget() {
        LivingEntity builderTarget = this.builder.getTarget();
        return builderTarget != null && builderTarget.isAlive() ? builderTarget.blockPosition() : null;
    }

    @Override
    public void start() {
        this.placeDelay = 15;
        if (updateBlock) {
            this.updatePillarBlock();
            updateBlock = false;
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void tick() {
        if (this.placeDelay > 0 || this.target == null) {
            --this.placeDelay;
        } else if (this.blockPos != null) {
            this.placeDelay = 15;
            this.builder.setPos(this.blockPos.getX() + 0.5, this.blockPos.getY() + 1.0, this.blockPos.getZ() + 0.5);
            if (this.builder.level().getBlockState(this.blockPos).isAir()) {
                this.builder.level().setBlockAndUpdate(this.blockPos, pillarBlock);
            }
            if (this.builder.getNavigation().createPath(this.target, 0) != null)
                this.builder.getNavigation().moveTo(this.builder.getNavigation().createPath(this.target, 0), this.builder.getSpeed());
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return false;
    }

    private void updatePillarBlock() {
        Iterable<? extends String> pillarBlocksIter = ESMConfig.COMMON.ESM_pillarBlocks.get();
        java.util.List<String> pillarBlocks = pillarBlocksIter instanceof java.util.List ? (java.util.List<String>) pillarBlocksIter : java.util.stream.StreamSupport.stream(pillarBlocksIter.spliterator(), false).collect(java.util.stream.Collectors.toList());
        String cfgBlockName = pillarBlocks.isEmpty() ? "minecraft:cobblestone" : pillarBlocks.get(this.builder.getRandom().nextInt(pillarBlocks.size()));
        String[] cfgSplit = cfgBlockName.split(":");
        if (cfgSplit.length >= 2) {
            blockName = new ResourceLocation(cfgSplit[0], cfgSplit[1]);
        } else {
            blockName = new ResourceLocation("minecraft", cfgSplit[0]);
        }
        try {
            Block b = ForgeRegistries.BLOCKS.getValue(blockName);
            pillarBlock = b == null || b == Blocks.AIR ? Blocks.COBBLESTONE.defaultBlockState() : b.defaultBlockState();
        } catch (Exception e) {
            pillarBlock = Blocks.COBBLESTONE.defaultBlockState();
        }
    }
}