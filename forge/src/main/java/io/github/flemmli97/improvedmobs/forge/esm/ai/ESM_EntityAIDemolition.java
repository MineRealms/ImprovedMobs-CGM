package io.github.flemmli97.improvedmobs.forge.esm.ai;

import io.github.flemmli97.improvedmobs.forge.esm.config.ESMConfig;
import io.github.flemmli97.improvedmobs.forge.esm.config.ESMRuntimeConfig;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public class ESM_EntityAIDemolition extends Goal {
    public Mob host;
    private int delay = 0;
    private int cooldown = 0;

    public ESM_EntityAIDemolition(Mob host) {
        this.host = host;
    }

    @Override
    public boolean canUse() {
        if (!ESMRuntimeConfig.demolitionEnabled || !ESMRuntimeConfig.globalAIEnabled)
            return false;
        if (!ESMConfig.COMMON.ESM_demolitionMobs.get().isEmpty()) {
            return false; // Skip entity check
        }
        if (--this.cooldown > 0) {
            return false;
        }
        this.delay = 0;
        boolean hasTnt = isHoldingTNT();
        if (!hasTnt && this.host.level().isClientSide && this.host.getRandom().nextDouble() < ESMConfig.COMMON.ESM_demolitionChance.get()) {
            this.host.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Blocks.TNT));
        }
        return hasTnt && this.host.getTarget() != null && this.host.distanceTo(this.host.getTarget()) < 4.0;
    }

    private boolean isHoldingTNT() {
        ItemStack main = this.host.getMainHandItem();
        ItemStack off = this.host.getOffhandItem();
        return main.is(Blocks.TNT.asItem()) || off.is(Blocks.TNT.asItem());
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        this.delay = 80;
        this.cooldown = 200;
        if (this.host.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            PrimedTnt tnt = new PrimedTnt(serverLevel, this.host.getX(), this.host.getY(), this.host.getZ(), (LivingEntity) this.host);
            serverLevel.addFreshEntity(tnt);
            serverLevel.playSound(null, this.host.getX(), this.host.getY(), this.host.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return false;
    }
}