package io.github.flemmli97.improvedmobs.gun;

import com.mrcrayfish.framework.api.network.LevelLocation;
import com.mrcrayfish.guns.Config;
import com.mrcrayfish.guns.common.Gun;
import com.mrcrayfish.guns.common.ProjectileManager;
import com.mrcrayfish.guns.entity.ProjectileEntity;
import com.mrcrayfish.guns.interfaces.IProjectileFactory;
import com.mrcrayfish.guns.item.GunItem;
import com.mrcrayfish.guns.network.PacketHandler;
import com.mrcrayfish.guns.network.message.S2CMessageBulletTrail;
import com.mrcrayfish.guns.network.message.S2CMessageGunSound;
import com.mrcrayfish.guns.util.GunModifierHelper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Handler for making mobs compatible with CGM's gun system.
 * Bridges the gap between player-centric gun mechanics and mob entities.
 */
public class MobGunHandler {

    /**
     * Create a projectile entity from a mob shooter.
     * This bypasses CGM's player-only projectile creation.
     *
     * @param world The world
     * @param shooter The mob shooting
     * @param gunStack The gun item stack
     * @param gunItem The gun item
     * @param modifiedGun The gun properties
     * @param accuracy Accuracy multiplier (0.0 - 1.0)
     * @return The created projectile entity
     */
    public static ProjectileEntity createMobProjectile(
            Level world,
            LivingEntity shooter,
            ItemStack gunStack,
            GunItem gunItem,
            Gun modifiedGun,
            float accuracy) {

        Gun.Projectile projectileProps = modifiedGun.getProjectile();
        IProjectileFactory factory = ProjectileManager.getInstance().getFactory(projectileProps.getItem());

        // Create projectile using the factory
        ProjectileEntity projectile = factory.create(world, shooter, gunStack, gunItem, modifiedGun);
        projectile.setWeapon(gunStack);
        projectile.setAdditionalDamage(Gun.getAdditionalDamage(gunStack));

        // Apply accuracy-based spread
        applyMobSpread(projectile, shooter, modifiedGun, accuracy);

        return projectile;
    }

    /**
     * Apply spread to projectile based on mob accuracy.
     * Lower accuracy = more spread.
     */
    private static void applyMobSpread(ProjectileEntity projectile, LivingEntity shooter,
                                       Gun modifiedGun, float accuracy) {
        // Get base spread from gun
        float baseSpread = modifiedGun.getGeneral().getSpread();

        // Invert accuracy to get spread multiplier (low accuracy = high spread)
        float spreadMultiplier = 1.0f + (1.0f - accuracy) * 3.0f;

        // Calculate final spread
        float finalSpread = baseSpread * spreadMultiplier;

        if (finalSpread > 0) {
            // Apply random spread to projectile direction
            float spreadX = (shooter.getRandom().nextFloat() - 0.5f) * finalSpread;
            float spreadY = (shooter.getRandom().nextFloat() - 0.5f) * finalSpread;

            Vec3 motion = projectile.getDeltaMovement();
            Vec3 spreadMotion = motion.add(spreadX * 0.1, spreadY * 0.1, 0);
            projectile.setDeltaMovement(spreadMotion.normalize().scale(motion.length()));
        }
    }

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
        if (!(gunStack.getItem() instanceof GunItem gunItem)) {
            return false;
        }

        Gun modifiedGun = gunItem.getModifiedGun(gunStack);
        if (modifiedGun == null) {
            return false;
        }

        Level world = mob.level();
        if (world.isClientSide()) {
            return false;
        }

        // Get mob gun data to check cooldown
        MobGunData gunData = MobGunData.get(mob);
        if (!gunData.canShoot()) {
            return false;
        }

        // Make mob look at target
        mob.getLookControl().setLookAt(target, 30.0f, 30.0f);

        // Create and spawn projectiles
        int count = modifiedGun.getGeneral().getProjectileAmount();
        Gun.Projectile projectileProps = modifiedGun.getProjectile();
        ProjectileEntity[] spawnedProjectiles = new ProjectileEntity[count];

        for (int i = 0; i < count; i++) {
            ProjectileEntity projectile = createMobProjectile(world, mob, gunStack, gunItem, modifiedGun, accuracy);
            world.addFreshEntity(projectile);
            spawnedProjectiles[i] = projectile;
            projectile.tick(); // Tick once to initialize
        }

        // Send bullet trail packet if projectile is invisible
        if (!projectileProps.isVisible()) {
            double spawnX = mob.getX();
            double spawnY = mob.getY() + mob.getEyeHeight();
            double spawnZ = mob.getZ();
            double radius = Config.COMMON.network.projectileTrackingRange.get();
            ParticleOptions data = null; // Mobs don't have enchantments
            S2CMessageBulletTrail messageBulletTrail = new S2CMessageBulletTrail(
                    spawnedProjectiles, projectileProps, mob.getId(), data);
            PacketHandler.getPlayChannel().sendToNearbyPlayers(
                    () -> LevelLocation.create(world, spawnX, spawnY, spawnZ, radius),
                    messageBulletTrail);
        }

        // Play gun sound
        ResourceLocation fireSound = getFireSound(gunStack, modifiedGun);
        if (fireSound != null) {
            double posX = mob.getX();
            double posY = mob.getY() + mob.getEyeHeight();
            double posZ = mob.getZ();
            float volume = GunModifierHelper.getFireSoundVolume(gunStack);
            float pitch = 0.9F + world.random.nextFloat() * 0.2F;
            double radius = GunModifierHelper.getModifiedFireSoundRadius(gunStack, Config.SERVER.gunShotMaxDistance.get());
            boolean muzzle = modifiedGun.getDisplay().getFlash() != null;

            S2CMessageGunSound messageSound = new S2CMessageGunSound(
                    fireSound, SoundSource.HOSTILE, (float) posX, (float) posY, (float) posZ,
                    volume, pitch, mob.getId(), muzzle, false);
            PacketHandler.getPlayChannel().sendToNearbyPlayers(
                    () -> LevelLocation.create(world, posX, posY, posZ, radius),
                    messageSound);
        }

        // Update gun data
        gunData.onShoot();

        return true;
    }

    /**
     * Get the fire sound for a gun.
     */
    private static ResourceLocation getFireSound(ItemStack stack, Gun modifiedGun) {
        ResourceLocation fireSound = modifiedGun.getSounds().getFire();
        if (Gun.hasAttachmentEquipped(stack, modifiedGun, com.mrcrayfish.guns.item.attachment.IAttachment.Type.BARREL)) {
            if (GunModifierHelper.isSilencedFire(stack)) {
                fireSound = modifiedGun.getSounds().getSilencedFire();
                if (fireSound == null) {
                    fireSound = modifiedGun.getSounds().getFire();
                }
            }
        }
        return fireSound;
    }

    /**
     * Check if a mob can fire their gun.
     */
    public static boolean canMobFire(LivingEntity mob, ItemStack gunStack) {
        if (!(gunStack.getItem() instanceof GunItem)) {
            return false;
        }

        MobGunData gunData = MobGunData.get(mob);
        return gunData.canShoot();
    }

    /**
     * Get gun properties from an item stack without player context.
     */
    public static Gun getGunProperties(ItemStack gunStack) {
        if (gunStack.getItem() instanceof GunItem gunItem) {
            return gunItem.getModifiedGun(gunStack);
        }
        return null;
    }

    /**
     * Get the effective range of a gun.
     */
    public static float getGunRange(Gun gun) {
        if (gun == null) return 0;

        // Calculate range based on projectile speed and life
        double speed = gun.getProjectile().getSpeed();
        int life = gun.getProjectile().getLife();

        // Range = speed * life (in blocks)
        return (float) (speed * life);
    }

    /**
     * Get the optimal engagement range for a gun (60% of max range).
     */
    public static float getOptimalRange(Gun gun) {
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
