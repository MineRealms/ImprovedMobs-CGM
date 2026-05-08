package io.github.flemmli97.improvedmobs.gun.compat;

import io.github.flemmli97.improvedmobs.ImprovedMobs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

/**
 * Compatibility layer for CGM (MrCrayfish's Gun Mod).
 * Uses reflection to avoid hard dependency on CGM.
 */
public class CGMCompat {

    private static boolean CGM_LOADED = false;
    private static boolean INITIALIZED = false;

    // Reflected classes
    private static Class<?> gunItemClass;
    private static Class<?> gunClass;
    private static Class<?> mobGunCompatClass;

    // Reflected methods
    private static Method isGunMethod;
    private static Method getGunPropertiesMethod;
    private static Method fireMobGunMethod;
    private static Method getProjectileMethod;
    private static Method getGeneralMethod;
    private static Method getSpeedMethod;
    private static Method getLifeMethod;
    private static Method getMaxAmmoMethod;

    /**
     * Initialize CGM compatibility.
     * Call this during mod setup.
     * @param modChecker Function to check if mod is loaded
     */
    public static void initialize(java.util.function.Predicate<String> modChecker) {
        if (INITIALIZED) return;
        INITIALIZED = true;

        CGM_LOADED = modChecker.test("cgm");

        if (!CGM_LOADED) {
            ImprovedMobs.logger.info("CGM not found, gun-wielding mobs feature will be disabled");
            return;
        }

        try {
            // Load classes
            gunItemClass = Class.forName("com.mrcrayfish.guns.item.GunItem");
            gunClass = Class.forName("com.mrcrayfish.guns.common.Gun");
            mobGunCompatClass = Class.forName("com.mrcrayfish.guns.compat.MobGunCompat");

            // Load methods from MobGunCompat
            isGunMethod = mobGunCompatClass.getMethod("isGun", ItemStack.class);
            getGunPropertiesMethod = mobGunCompatClass.getMethod("getGunProperties", ItemStack.class);
            fireMobGunMethod = mobGunCompatClass.getMethod("fireMobGun",
                    LivingEntity.class, ItemStack.class, gunItemClass, gunClass);

            // Load Gun methods
            Class<?> projectileClass = Class.forName("com.mrcrayfish.guns.common.Gun$Projectile");
            Class<?> generalClass = Class.forName("com.mrcrayfish.guns.common.Gun$General");

            getProjectileMethod = gunClass.getMethod("getProjectile");
            getGeneralMethod = gunClass.getMethod("getGeneral");
            getSpeedMethod = projectileClass.getMethod("getSpeed");
            getLifeMethod = projectileClass.getMethod("getLife");
            getMaxAmmoMethod = generalClass.getMethod("getMaxAmmo");

            ImprovedMobs.logger.info("CGM compatibility initialized successfully");
        } catch (Exception e) {
            ImprovedMobs.logger.error("Failed to initialize CGM compatibility: " + e.getMessage());
            CGM_LOADED = false;
        }
    }

    /**
     * Check if CGM is loaded and initialized.
     */
    public static boolean isLoaded() {
        return CGM_LOADED && INITIALIZED;
    }

    /**
     * Check if an item is a gun.
     */
    public static boolean isGun(ItemStack stack) {
        if (!isLoaded()) return false;

        try {
            return (boolean) isGunMethod.invoke(null, stack);
        } catch (Exception e) {
            ImprovedMobs.logger.error("Error checking if item is gun: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get gun properties from an item stack.
     * Returns null if not a gun or CGM not loaded.
     */
    public static Object getGunProperties(ItemStack gunStack) {
        if (!isLoaded()) return null;

        try {
            return getGunPropertiesMethod.invoke(null, gunStack);
        } catch (Exception e) {
            ImprovedMobs.logger.error("Error getting gun properties: " + e.getMessage());
            return null;
        }
    }

    /**
     * Fire a gun for a mob.
     */
    public static boolean fireMobGun(LivingEntity shooter, ItemStack gunStack) {
        if (!isLoaded()) return false;

        try {
            // Get gun properties
            Object gunProperties = getGunProperties(gunStack);
            if (gunProperties == null) {
                ImprovedMobs.logger.error("Gun properties is null for stack: " + gunStack);
                return false;
            }

            // Get gun item and verify it's the correct type
            Object gunItem = gunStack.getItem();
            if (gunItem == null) {
                ImprovedMobs.logger.error("Gun item is null for stack: " + gunStack);
                return false;
            }

            // Verify the item is actually a GunItem
            if (!gunItemClass.isInstance(gunItem)) {
                ImprovedMobs.logger.error("Item is not a GunItem: " + gunItem.getClass().getName());
                return false;
            }

            ImprovedMobs.logger.info("Firing gun for mob: " + shooter.getName().getString() +
                ", gun: " + gunItem.getClass().getName() +
                ", properties: " + gunProperties.getClass().getName());

            // Invoke the method - gunItem and gunProperties are already the correct types
            return (boolean) fireMobGunMethod.invoke(null, shooter, gunStack, gunItem, gunProperties);
        } catch (Exception e) {
            ImprovedMobs.logger.error("Error firing mob gun", e);
            return false;
        }
    }

    /**
     * Get the effective range of a gun.
     */
    public static float getGunRange(Object gunProperties) {
        if (!isLoaded() || gunProperties == null) return 0;

        try {
            Object projectile = getProjectileMethod.invoke(gunProperties);
            double speed = (double) getSpeedMethod.invoke(projectile);
            int life = (int) getLifeMethod.invoke(projectile);
            return (float) (speed * life);
        } catch (Exception e) {
            ImprovedMobs.logger.error("Error getting gun range: " + e.getMessage());
            return 0;
        }
    }

    /**
     * Get the magazine size of a gun.
     */
    public static int getMagazineSize(Object gunProperties) {
        if (!isLoaded() || gunProperties == null) return 0;

        try {
            Object general = getGeneralMethod.invoke(gunProperties);
            return (int) getMaxAmmoMethod.invoke(general);
        } catch (Exception e) {
            ImprovedMobs.logger.error("Error getting magazine size: " + e.getMessage());
            return 0;
        }
    }

    /**
     * Get bullet speed from gun properties.
     */
    public static double getBulletSpeed(Object gunProperties) {
        if (!isLoaded() || gunProperties == null) return 0;

        try {
            Object projectile = getProjectileMethod.invoke(gunProperties);
            return (double) getSpeedMethod.invoke(projectile);
        } catch (Exception e) {
            ImprovedMobs.logger.error("Error getting bullet speed: " + e.getMessage());
            return 0;
        }
    }
}
