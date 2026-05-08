package io.github.flemmli97.improvedmobs.forge.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for gun-wielding mobs feature.
 */
public class GunMobConfig {

    public static ForgeConfigSpec.BooleanValue enabled;
    public static ForgeConfigSpec.DoubleValue baseSpawnChance;
    public static ForgeConfigSpec.DoubleValue maxSpawnChance;
    public static ForgeConfigSpec.DoubleValue baseAccuracy;
    public static ForgeConfigSpec.DoubleValue maxAccuracy;
    public static ForgeConfigSpec.DoubleValue baseReloadTime;
    public static ForgeConfigSpec.DoubleValue minReloadTime;
    public static ForgeConfigSpec.DoubleValue baseFireRate;
    public static ForgeConfigSpec.DoubleValue maxFireRate;
    public static ForgeConfigSpec.ConfigValue<List<? extends String>> zombieGunWhitelist;
    public static ForgeConfigSpec.ConfigValue<List<? extends String>> skeletonGunWhitelist;
    public static ForgeConfigSpec.ConfigValue<List<? extends String>> gunBlacklist;
    public static ForgeConfigSpec.BooleanValue skeletonPredictiveAiming;
    public static ForgeConfigSpec.DoubleValue zombieOptimalRangeMultiplier;
    public static ForgeConfigSpec.DoubleValue skeletonOptimalRangeMultiplier;
    public static ForgeConfigSpec.BooleanValue requireLineOfSight;
    public static ForgeConfigSpec.DoubleValue minHitProbability;

    public static void init(ForgeConfigSpec.Builder builder) {
        builder.push("gun_mobs");

        enabled = builder
                .comment("Enable gun-wielding mobs feature")
                .define("enabled", true);

        builder.push("spawn");

        baseSpawnChance = builder
                .comment("Base chance for mobs to spawn with guns at difficulty 0 (0.0 - 1.0)")
                .defineInRange("base_spawn_chance", 0.05, 0.0, 1.0);

        maxSpawnChance = builder
                .comment("Maximum chance for mobs to spawn with guns at difficulty 250+ (0.0 - 1.0)")
                .defineInRange("max_spawn_chance", 0.35, 0.0, 1.0);

        builder.pop();

        builder.push("accuracy");

        baseAccuracy = builder
                .comment("Base accuracy for gun-wielding mobs at difficulty 0 (0.0 - 1.0, where 1.0 is perfect accuracy)")
                .defineInRange("base_accuracy", 0.4, 0.0, 1.0);

        maxAccuracy = builder
                .comment("Maximum accuracy for gun-wielding mobs at difficulty 250+ (0.0 - 1.0)")
                .defineInRange("max_accuracy", 0.9, 0.0, 1.0);

        builder.pop();

        builder.push("reload");

        baseReloadTime = builder
                .comment("Base reload time in seconds at difficulty 0")
                .defineInRange("base_reload_time", 10.0, 1.0, 60.0);

        minReloadTime = builder
                .comment("Minimum reload time in seconds at difficulty 250+")
                .defineInRange("min_reload_time", 3.0, 1.0, 60.0);

        builder.pop();

        builder.push("fire_rate");

        baseFireRate = builder
                .comment("Base fire rate multiplier at difficulty 0 (1.0 = normal speed)")
                .defineInRange("base_fire_rate", 0.8, 0.1, 2.0);

        maxFireRate = builder
                .comment("Maximum fire rate multiplier at difficulty 250+ (1.0 = normal speed)")
                .defineInRange("max_fire_rate", 1.2, 0.1, 2.0);

        builder.pop();

        builder.push("gun_lists");

        zombieGunWhitelist = builder
                .comment("Whitelist of guns for zombies (empty = use default pistols/SMGs)",
                        "Format: modid:gunname",
                        "Example: [\"cgm:pistol\", \"additionalguns:glock18\"]")
                .defineList("zombie_gun_whitelist", new ArrayList<>(), obj -> obj instanceof String);

        skeletonGunWhitelist = builder
                .comment("Whitelist of guns for skeletons (empty = use default rifles)",
                        "Format: modid:gunname",
                        "Example: [\"cgm:rifle\", \"additionalguns:ak47\"]")
                .defineList("skeleton_gun_whitelist", new ArrayList<>(), obj -> obj instanceof String);

        gunBlacklist = builder
                .comment("Guns that should never spawn on mobs",
                        "Format: modid:gunname",
                        "Example: [\"cgm:bazooka\", \"cgm:grenade_launcher\"]")
                .defineList("gun_blacklist", List.of(
                        "cgm:bazooka",
                        "cgm:grenade_launcher",
                        "cgm:mini_gun",
                        "cgm:shotgun",
                        "additionalguns:m1014",
                        "additionalguns:usas12",
                        "additionalguns:over_under"
                ), obj -> obj instanceof String);

        builder.pop();

        builder.push("behavior");

        skeletonPredictiveAiming = builder
                .comment("Enable predictive aiming for skeletons (leads moving targets)")
                .define("skeleton_predictive_aiming", true);

        zombieOptimalRangeMultiplier = builder
                .comment("Optimal engagement range for zombies as multiplier of gun max range (0.0 - 1.0)")
                .defineInRange("zombie_optimal_range_multiplier", 0.5, 0.1, 1.0);

        skeletonOptimalRangeMultiplier = builder
                .comment("Optimal engagement range for skeletons as multiplier of gun max range (0.0 - 1.0)")
                .defineInRange("skeleton_optimal_range_multiplier", 0.7, 0.1, 1.0);

        requireLineOfSight = builder
                .comment("Require line of sight to target before firing (prevents shooting through walls)")
                .define("require_line_of_sight", true);

        minHitProbability = builder
                .comment("Minimum probability of hitting target before mob will fire (0.0 - 1.0)")
                .defineInRange("min_hit_probability", 0.6, 0.0, 1.0);

        builder.pop();

        builder.pop();
    }

    /**
     * Calculate spawn chance based on difficulty.
     */
    public static float getSpawnChance(float difficulty) {
        if (!enabled.get()) return 0.0f;

        // Clamp difficulty to 0-250 range
        difficulty = Math.max(0, Math.min(250, difficulty));

        // Linear interpolation
        float progress = difficulty / 250.0f;
        float baseChance = baseSpawnChance.get().floatValue();
        float maxChance = maxSpawnChance.get().floatValue();

        return baseChance + (maxChance - baseChance) * progress;
    }

    /**
     * Calculate accuracy based on difficulty.
     */
    public static float getAccuracy(float difficulty) {
        // Clamp difficulty to 0-250 range
        difficulty = Math.max(0, Math.min(250, difficulty));

        // Linear interpolation
        float progress = difficulty / 250.0f;
        float baseAcc = baseAccuracy.get().floatValue();
        float maxAcc = maxAccuracy.get().floatValue();

        return baseAcc + (maxAcc - baseAcc) * progress;
    }

    /**
     * Calculate reload time in ticks based on difficulty.
     */
    public static long getReloadTimeTicks(float difficulty) {
        // Clamp difficulty to 0-250 range
        difficulty = Math.max(0, Math.min(250, difficulty));

        // Linear interpolation
        float progress = difficulty / 250.0f;
        double baseTime = baseReloadTime.get();
        double minTime = minReloadTime.get();

        double seconds = baseTime - (baseTime - minTime) * progress;
        return (long) (seconds * 20); // Convert seconds to ticks
    }

    /**
     * Calculate fire rate multiplier based on difficulty.
     */
    public static float getFireRateMultiplier(float difficulty) {
        // Clamp difficulty to 0-250 range
        difficulty = Math.max(0, Math.min(250, difficulty));

        // Linear interpolation
        float progress = difficulty / 250.0f;
        float baseRate = baseFireRate.get().floatValue();
        float maxRate = maxFireRate.get().floatValue();

        return baseRate + (maxRate - baseRate) * progress;
    }
}
