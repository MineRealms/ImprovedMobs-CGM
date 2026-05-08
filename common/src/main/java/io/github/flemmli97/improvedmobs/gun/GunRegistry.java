package io.github.flemmli97.improvedmobs.gun;

import io.github.flemmli97.improvedmobs.gun.compat.CGMCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Registry for managing which guns can be equipped by which mob types.
 * Categorizes guns from CGM and AdditionalGuns into appropriate weapon classes.
 * Uses soft dependency - only loads if CGM is present.
 */
public class GunRegistry {

    // Pistols and SMGs for zombies (short-range, close combat)
    private static final List<ResourceLocation> ZOMBIE_GUNS = new ArrayList<>();

    // Rifles and long guns for skeletons (long-range, precision)
    private static final List<ResourceLocation> SKELETON_GUNS = new ArrayList<>();

    // Guns that should never spawn on mobs
    private static final List<ResourceLocation> BLACKLISTED_GUNS = new ArrayList<>();

    private static boolean initialized = false;

    /**
     * Initialize the gun registry by scanning registered items.
     * Should be called during mod initialization.
     * Only initializes if CGM is loaded.
     */
    public static void initialize() {
        if (initialized) return;

        // Check if CGM is loaded
        if (!CGMCompat.isLoaded()) {
            return; // Silently skip if CGM not present
        }

        // CGM Pistols and SMGs (for zombies)
        ZOMBIE_GUNS.add(new ResourceLocation("cgm", "pistol"));
        ZOMBIE_GUNS.add(new ResourceLocation("cgm", "machine_pistol"));

        // CGM Rifles (for skeletons)
        SKELETON_GUNS.add(new ResourceLocation("cgm", "rifle"));
        SKELETON_GUNS.add(new ResourceLocation("cgm", "assault_rifle"));
        SKELETON_GUNS.add(new ResourceLocation("cgm", "heavy_rifle"));

        // AdditionalGuns - Pistols and SMGs (for zombies)
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "desert_eagle"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "glock18"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "usp"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "p250"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "m1911"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "magnum"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "python"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "unica"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "ace_of_spades"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "ravens_claw"));

        // AdditionalGuns - SMGs (for zombies)
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "vector"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "mac10"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "mp7"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "mp7a2"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "pp_19"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "mat_49"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "aks74u"));
        ZOMBIE_GUNS.add(new ResourceLocation("additionalguns", "custom_mac"));

        // AdditionalGuns - Rifles (for skeletons)
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "9a91"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "g11"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "vintorez"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "val"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "aug"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "fn2000"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "schwarzlose"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ots_03"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ak105"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ak104"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "m4a1s"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "m4a4"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "akm"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "akm_custom"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ssg08"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "awm"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ak74"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ak74m"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "m16a2"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ak12"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "ak15"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "scar"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "banshee"));
        SKELETON_GUNS.add(new ResourceLocation("additionalguns", "mammoth"));

        // Blacklist explosive/heavy weapons
        BLACKLISTED_GUNS.add(new ResourceLocation("cgm", "bazooka"));
        BLACKLISTED_GUNS.add(new ResourceLocation("cgm", "grenade_launcher"));
        BLACKLISTED_GUNS.add(new ResourceLocation("cgm", "mini_gun"));
        BLACKLISTED_GUNS.add(new ResourceLocation("cgm", "shotgun"));
        BLACKLISTED_GUNS.add(new ResourceLocation("additionalguns", "m1014"));
        BLACKLISTED_GUNS.add(new ResourceLocation("additionalguns", "usas12"));
        BLACKLISTED_GUNS.add(new ResourceLocation("additionalguns", "over_under"));

        initialized = true;
    }

    /**
     * Check if gun system is available (CGM loaded and initialized).
     */
    public static boolean isAvailable() {
        return CGMCompat.isLoaded() && initialized;
    }

    /**
     * Get a random gun appropriate for the given mob type.
     *
     * @param mobType The entity type of the mob
     * @param random Random source for selection
     * @return ItemStack containing a gun, or empty if no suitable gun found
     */
    public static ItemStack getRandomGun(EntityType<?> mobType, RandomSource random) {
        if (!isAvailable()) return ItemStack.EMPTY;

        List<ResourceLocation> availableGuns = getGunsForMobType(mobType);

        if (availableGuns.isEmpty()) {
            return ItemStack.EMPTY;
        }

        // Try up to 10 times to find a valid gun
        for (int i = 0; i < 10; i++) {
            ResourceLocation gunId = availableGuns.get(random.nextInt(availableGuns.size()));

            // Check if gun is blacklisted
            if (BLACKLISTED_GUNS.contains(gunId)) {
                continue;
            }

            // Try to get the item from registry
            Item item = ForgeRegistries.ITEMS.getValue(gunId);
            if (item != null && CGMCompat.isGun(new ItemStack(item))) {
                ItemStack stack = new ItemStack(item);
                // Set infinite ammo flag for mobs
                stack.getOrCreateTag().putBoolean("IgnoreAmmo", true);
                return stack;
            }
        }

        return ItemStack.EMPTY;
    }

    /**
     * Get the list of guns appropriate for a mob type.
     */
    private static List<ResourceLocation> getGunsForMobType(EntityType<?> mobType) {
        if (mobType == EntityType.ZOMBIE || mobType == EntityType.HUSK ||
            mobType == EntityType.DROWNED || mobType == EntityType.ZOMBIE_VILLAGER) {
            return ZOMBIE_GUNS;
        } else if (mobType == EntityType.SKELETON || mobType == EntityType.STRAY ||
                   mobType == EntityType.WITHER_SKELETON) {
            return SKELETON_GUNS;
        }
        return new ArrayList<>();
    }

    /**
     * Check if an item is a valid gun.
     */
    public static boolean isGun(ItemStack stack) {
        if (!isAvailable()) return false;
        return CGMCompat.isGun(stack);
    }

    /**
     * Check if a mob type can use guns.
     */
    public static boolean canMobUseGuns(EntityType<?> mobType) {
        return mobType == EntityType.ZOMBIE || mobType == EntityType.HUSK ||
               mobType == EntityType.DROWNED || mobType == EntityType.ZOMBIE_VILLAGER ||
               mobType == EntityType.SKELETON || mobType == EntityType.STRAY ||
               mobType == EntityType.WITHER_SKELETON;
    }

    /**
     * Add a gun to the zombie gun list (for config/addon support).
     */
    public static void addZombieGun(ResourceLocation gunId) {
        if (!ZOMBIE_GUNS.contains(gunId)) {
            ZOMBIE_GUNS.add(gunId);
        }
    }

    /**
     * Add a gun to the skeleton gun list (for config/addon support).
     */
    public static void addSkeletonGun(ResourceLocation gunId) {
        if (!SKELETON_GUNS.contains(gunId)) {
            SKELETON_GUNS.add(gunId);
        }
    }

    /**
     * Add a gun to the blacklist.
     */
    public static void blacklistGun(ResourceLocation gunId) {
        if (!BLACKLISTED_GUNS.contains(gunId)) {
            BLACKLISTED_GUNS.add(gunId);
        }
    }

    /**
     * Get all zombie guns (for debugging/config).
     */
    public static List<ResourceLocation> getZombieGuns() {
        return new ArrayList<>(ZOMBIE_GUNS);
    }

    /**
     * Get all skeleton guns (for debugging/config).
     */
    public static List<ResourceLocation> getSkeletonGuns() {
        return new ArrayList<>(SKELETON_GUNS);
    }
}
