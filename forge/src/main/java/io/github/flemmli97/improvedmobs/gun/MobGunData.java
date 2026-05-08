package io.github.flemmli97.improvedmobs.gun;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.WeakHashMap;

/**
 * Tracks gun-related state for mobs.
 * Manages magazine capacity, reload cooldowns, and firing state.
 */
public class MobGunData {

    // Weak hash map to store gun data per mob (automatically cleaned up when mob is removed)
    private static final WeakHashMap<LivingEntity, MobGunData> MOB_GUN_DATA = new WeakHashMap<>();

    private int shotsFired = 0;
    private int magazineSize = 0;
    private long lastReloadTime = 0;
    private long reloadCooldownTicks = 0;
    private boolean isReloading = false;
    private float difficulty = 0;

    /**
     * Get or create gun data for a mob.
     */
    public static MobGunData get(LivingEntity mob) {
        return MOB_GUN_DATA.computeIfAbsent(mob, k -> new MobGunData());
    }

    /**
     * Initialize gun data for a mob with a specific gun and difficulty.
     */
    public void initialize(ItemStack gunStack, float difficulty) {
        this.difficulty = difficulty;
        this.shotsFired = 0;
        this.isReloading = false;
        this.lastReloadTime = 0;

        // Get magazine size from gun using compat layer
        if (io.github.flemmli97.improvedmobs.gun.compat.CGMCompat.isGun(gunStack)) {
            Object gun = io.github.flemmli97.improvedmobs.gun.compat.CGMCompat.getGunProperties(gunStack);
            if (gun != null) {
                this.magazineSize = io.github.flemmli97.improvedmobs.gun.compat.CGMCompat.getMagazineSize(gun);
            }
        }

        // Calculate reload cooldown based on difficulty
        this.reloadCooldownTicks = calculateReloadCooldown(difficulty);
    }

    /**
     * Calculate reload cooldown in ticks based on difficulty.
     * Uses config values for base and min reload times.
     */
    private long calculateReloadCooldown(float difficulty) {
        try {
            // Try to use config values
            return io.github.flemmli97.improvedmobs.forge.config.GunMobConfig.getReloadTimeTicks(difficulty);
        } catch (Exception e) {
            // Fallback to default values if config not loaded
            difficulty = Math.max(0, Math.min(250, difficulty));
            long maxCooldown = 200; // 10 seconds
            long minCooldown = 60;  // 3 seconds
            float progress = difficulty / 250.0f;
            return (long) (maxCooldown - (maxCooldown - minCooldown) * progress);
        }
    }

    /**
     * Check if the mob can shoot.
     */
    public boolean canShoot() {
        // If reloading, check if reload is complete
        if (isReloading) {
            return false;
        }

        // Check if magazine is empty
        if (shotsFired >= magazineSize) {
            return false;
        }

        return true;
    }

    /**
     * Called when the mob shoots.
     */
    public void onShoot() {
        shotsFired++;

        // If magazine is empty, start reload
        if (shotsFired >= magazineSize) {
            startReload();
        }
    }

    /**
     * Start the reload process.
     */
    private void startReload() {
        isReloading = true;
        lastReloadTime = System.currentTimeMillis();
    }

    /**
     * Update gun data (should be called every tick).
     */
    public void tick(LivingEntity mob) {
        if (isReloading) {
            long currentTime = System.currentTimeMillis();
            long elapsedTicks = (currentTime - lastReloadTime) / 50; // Convert ms to ticks (50ms per tick)

            if (elapsedTicks >= reloadCooldownTicks) {
                // Reload complete
                isReloading = false;
                shotsFired = 0;
            }
        }
    }

    /**
     * Check if currently reloading.
     */
    public boolean isReloading() {
        return isReloading;
    }

    /**
     * Get shots remaining in magazine.
     */
    public int getShotsRemaining() {
        return Math.max(0, magazineSize - shotsFired);
    }

    /**
     * Get magazine size.
     */
    public int getMagazineSize() {
        return magazineSize;
    }

    /**
     * Get reload progress (0.0 - 1.0).
     */
    public float getReloadProgress() {
        if (!isReloading) return 1.0f;

        long currentTime = System.currentTimeMillis();
        long elapsedTicks = (currentTime - lastReloadTime) / 50;

        return Math.min(1.0f, (float) elapsedTicks / reloadCooldownTicks);
    }

    /**
     * Force reload (for testing/debugging).
     */
    public void forceReload() {
        startReload();
    }

    /**
     * Reset gun data.
     */
    public void reset() {
        shotsFired = 0;
        isReloading = false;
        lastReloadTime = 0;
    }

    /**
     * Serialize gun data to NBT.
     */
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("ShotsFired", shotsFired);
        tag.putInt("MagazineSize", magazineSize);
        tag.putLong("LastReloadTime", lastReloadTime);
        tag.putLong("ReloadCooldownTicks", reloadCooldownTicks);
        tag.putBoolean("IsReloading", isReloading);
        tag.putFloat("Difficulty", difficulty);
        return tag;
    }

    /**
     * Deserialize gun data from NBT.
     */
    public void deserializeNBT(CompoundTag tag) {
        shotsFired = tag.getInt("ShotsFired");
        magazineSize = tag.getInt("MagazineSize");
        lastReloadTime = tag.getLong("LastReloadTime");
        reloadCooldownTicks = tag.getLong("ReloadCooldownTicks");
        isReloading = tag.getBoolean("IsReloading");
        difficulty = tag.getFloat("Difficulty");
    }

    /**
     * Get difficulty level.
     */
    public float getDifficulty() {
        return difficulty;
    }

    /**
     * Set difficulty level and recalculate reload cooldown.
     */
    public void setDifficulty(float difficulty) {
        this.difficulty = difficulty;
        this.reloadCooldownTicks = calculateReloadCooldown(difficulty);
    }
}
