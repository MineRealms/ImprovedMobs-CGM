package io.github.flemmli97.improvedmobs.forge.esm.ai;

import io.github.flemmli97.improvedmobs.forge.esm.config.ESMConfig;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;

import java.util.EnumSet;

public class ESM_EntityAIGrief extends Goal {
    protected int nextStartTick;
    private Mob entityLiving;
    private BlockPos markedLoc;
    private int digTick = 0;
    protected int verticalSearchStart;

    public ESM_EntityAIGrief(Mob entity) {
        this.entityLiving = entity;
        this.verticalSearchStart = 0;
        this.setFlags(EnumSet.of(Goal.Flag.JUMP, Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!ESMRuntimeConfig.griefingEnabled || !ESMRuntimeConfig.globalAIEnabled)
            return false;

        if (this.nextStartTick > 0) {
            --this.nextStartTick;
            return false;
        }
        this.nextStartTick = this.nextStartTick(this.entityLiving);
        return this.findNearestBlock();
    }

    @Override
    public void start() {
        this.moveMobToBlock();
        super.start();
        this.digTick = 0;
    }

    @Override
    public void stop() {
        this.entityLiving.getNavigation().stop();
        super.stop();
    }

    protected int nextStartTick(Mob mob) {
        return 20 + mob.getRandom().nextInt(40);
    }

    private boolean findNearestBlock() {
        int i = this.entityLiving.getRandom().nextInt(32) - 16;
        int j = this.entityLiving.getRandom().nextInt(16) - 8;
        BlockPos blockpos = this.entityLiving.blockPosition();
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();
        int k = this.verticalSearchStart;
        while (k <= j) {
            for (int l = 0; l < i; ++l) {
                int i1 = 0;
                while (i1 <= l) {
                    int j1;
                    int n = j1 = i1 < l && i1 > -l ? l : 0;
                    while (j1 <= l) {
                        for (int yOffset = 0; yOffset < j; ++yOffset) {
                            blockpos$mutableblockpos.setWithOffset((Vec3i) blockpos, i1, k - 1 + yOffset, j1);
                            if (!this.entityLiving.isWithinRestriction((BlockPos) blockpos$mutableblockpos) || !this.isValidTarget((LevelReader) this.entityLiving.level(), (BlockPos) blockpos$mutableblockpos))
                                continue;
                            this.markedLoc = blockpos$mutableblockpos;
                            return true;
                        }
                        j1 = j1 > 0 ? -j1 : 1 - j1;
                    }
                    i1 = i1 > 0 ? -i1 : 1 - i1;
                }
            }
            k = k > 0 ? -k : 1 - k;
        }
        return false;
    }

    protected boolean isValidTarget(LevelReader reader, BlockPos pos) {
        ChunkAccess chunkaccess = reader.getChunk(SectionPos.blockToSectionCoord((int) pos.getX()), SectionPos.blockToSectionCoord((int) pos.getZ()), ChunkStatus.FULL, false);
        if (chunkaccess == null) {
            return false;
        }
        BlockState state = chunkaccess.getBlockState(pos);
        
        if (state.isAir() || state.getDestroySpeed(this.entityLiving.level(), pos) < 0.0f) {
            return false;
        }
        
        ItemStack item = this.entityLiving.getMainHandItem();
        boolean requiresTools = ESMConfig.COMMON.ESM_diggingRequiresTools.get();
        return !requiresTools || (!item.isEmpty() && item.isCorrectToolForDrops(state)) || !state.requiresCorrectToolForDrops();
    }

    @Override
    public boolean canContinueToUse() {
        if (this.markedLoc == null || !this.entityLiving.isAlive()) {
            this.markedLoc = null;
            return false;
        }
        return this.isValidTarget((LevelReader) this.entityLiving.level(), this.markedLoc);
    }

    protected void moveMobToBlock() {
        this.entityLiving.getNavigation().moveTo((double) this.markedLoc.getX() + 0.5, (double) (this.markedLoc.getY() + 1), (double) this.markedLoc.getZ() + 0.5, 1.0);
    }

    @Override
    public void tick() {
        if (!this.canContinueToUse()) {
            this.digTick = 0;
            return;
        }
        double dist = getDistance((LivingEntity) this.entityLiving, (double) this.markedLoc.getX(), (double) this.markedLoc.getY(), (double) this.markedLoc.getZ());
        if (dist >= 9.0) {
            if (this.entityLiving.getNavigation().isDone()) {
                this.moveMobToBlock();
            }
            this.digTick = 0;
            return;
        }
        BlockState state = this.entityLiving.level().getBlockState(this.markedLoc);
        ++this.digTick;
        float str = getBlockStrength((LivingEntity) this.entityLiving, this.entityLiving.level(), this.markedLoc) * (float) (this.digTick + 1);
        if (str >= 1.0f) {
            this.digTick = 0;
            if (this.markedLoc != null) {
                ItemStack item = this.entityLiving.getMainHandItem();
                boolean canHarvest = !state.requiresCorrectToolForDrops() || (!item.isEmpty() && item.isCorrectToolForDrops(state));
                this.entityLiving.level().destroyBlock(this.markedLoc, canHarvest);
                this.markedLoc = null;
            }
        } else if (this.digTick % 5 == 0) {
            SoundType sndType = state.getSoundType();
            this.entityLiving.playSound(sndType.getHitSound(), sndType.getVolume(), sndType.getPitch());
            this.entityLiving.swing(InteractionHand.MAIN_HAND);
        }
    }

    private double getDistance(LivingEntity entity, double x, double y, double z) {
        double d0 = entity.getX() - x;
        double d1 = entity.getY() - y;
        double d2 = entity.getZ() - z;
        return d0 * d0 + d1 * d1 + d2 * d2;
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
}