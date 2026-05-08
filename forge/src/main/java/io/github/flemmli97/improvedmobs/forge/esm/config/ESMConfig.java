package io.github.flemmli97.improvedmobs.forge.esm.config;

import io.github.flemmli97.improvedmobs.ImprovedMobs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Mod.EventBusSubscriber(modid = ImprovedMobs.MODID)
public class ESMConfig {
    public static List<ResourceLocation> ESM_AIExempt = new ArrayList<>();
    public static List<String> DEFAULT_GRIEFING = Arrays.asList(
        "minecraft:chest", "minecraft:furnace", "minecraft:crafting_table",
        "#minecraft:fence_gates", "minecraft:melon_block", "minecraft:pumpkin",
        "#forge:glass", "#forge:glass_panes", "#forge:stained_glass",
        "#forge:stained_glass_panes", "#minecraft:crops", "minecraft:brewing_stand",
        "minecraft:enchanting_table", "minecraft:cake", "minecraft:ladder",
        "#minecraft:wooden_doors", "minecraft:farmland", "minecraft:bookshelf",
        "#minecraft:saplings", "#minecraft:beds", "#minecraft:fences", "#minecraft:planks"
    );
    public static List<String> PILLAR_BLOCKS = List.of("minecraft:cobblestone");
    public static ItemStack ESM_DiggerStack = new ItemStack(Items.IRON_PICKAXE);

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading configEvent) {
        ESMConfig.syncConfig(configEvent.getConfig());
        ESMRuntimeConfig.updateFromConfig();
    }

    @SubscribeEvent
    public static void onFileChange(ModConfigEvent.Reloading configEvent) {
        ESMConfig.syncConfig(configEvent.getConfig());
        ESMRuntimeConfig.updateFromConfig();
    }

    public static void syncConfig(ModConfig config) {
        if (config != null && config.getModId().equals(ImprovedMobs.MODID)) {
            ESM_AIExempt.clear();
            for (String s : COMMON.ESM_AI_Blacklist.get()) {
                ESM_AIExempt.add(ResourceLocation.tryParse(s));
            }
        }
    }

    static {
        Pair<Common, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON_SPEC = specPair.getRight();
        COMMON = specPair.getLeft();
    }

    public static class Common {
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> ESM_AI_Blacklist;
        public final ForgeConfigSpec.BooleanValue ESM_awarenessRadius;
        public final ForgeConfigSpec.IntValue ESM_pathingCap;
        
        public final ForgeConfigSpec.BooleanValue ESM_diggerMobs;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> ESM_diggingBlacklist;
        public final ForgeConfigSpec.BooleanValue ESM_diggingBlacklistInverted;
        public final ForgeConfigSpec.BooleanValue ESM_diggingRequiresTools;
        
        public final ForgeConfigSpec.BooleanValue ESM_buildingMobs;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> ESM_pillarBlocks;
        
        public final ForgeConfigSpec.BooleanValue ESM_griefing;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> ESM_griefableBlocks;
        public final ForgeConfigSpec.BooleanValue ESM_griefLightSources;
        
        public final ForgeConfigSpec.BooleanValue ESM_jumping;
        public final ForgeConfigSpec.DoubleValue ESM_jumpHeight;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> ESM_jumpingMobs;

        public final ForgeConfigSpec.BooleanValue ESM_demolition;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> ESM_demolitionMobs;
        public final ForgeConfigSpec.DoubleValue ESM_demolitionChance;
        public final ForgeConfigSpec.IntValue ESM_demolitionMinDifficulty;
        public final ForgeConfigSpec.IntValue ESM_griefMinDifficulty;

        Common(ForgeConfigSpec.Builder builder) {
            builder.comment("ESM settings").push("ESM");
            this.ESM_AI_Blacklist = builder.comment("Mobs exempt from ESM")
                .defineListAllowEmpty(List.of("ESM_AI_Blacklist"), () -> List.of("minecraft:iron_golem"), o -> o instanceof String);
            this.ESM_awarenessRadius = builder.comment("Awareness radius").define("ESM_awarenessRadius", true);
            this.ESM_pathingCap = builder.comment("Maximum number of attackers per target").defineInRange("ESM_pathingCap", 16, 0, 128);
            builder.pop();
            
            builder.comment("ESM Digging settings").push("ESM_Digging");
            this.ESM_diggerMobs = builder.comment("Enable digger mobs").define("ESM_diggerMobs", true);
            this.ESM_diggingBlacklist = builder.comment("Blocks diggers cannot dig")
                .defineListAllowEmpty(List.of("ESM_diggingBlacklist"), () -> List.of(), o -> o instanceof String);
            this.ESM_diggingBlacklistInverted = builder.comment("Invert digging blacklist").define("ESM_diggingBlacklistInverted", false);
            this.ESM_diggingRequiresTools = builder.comment("Digging requires tools").define("ESM_diggingRequiresTools", true);
            builder.pop();
            
            builder.comment("ESM Building/Pillaring settings").push("ESM_Building");
            this.ESM_buildingMobs = builder.comment("Enable building/pillaring").define("ESM_buildingMobs", true);
            this.ESM_pillarBlocks = builder.comment("Pillar blocks")
                .defineListAllowEmpty(List.of("ESM_pillarBlocks"), () -> PILLAR_BLOCKS, o -> o instanceof String);
            builder.pop();
            
            builder.comment("ESM Griefing settings").push("ESM_Griefing");
            this.ESM_griefing = builder.comment("Enable griefing").define("ESM_griefing", true);
            this.ESM_griefableBlocks = builder.comment("Blocks that can be griefed")
                .defineListAllowEmpty(List.of("ESM_griefableBlocks"), () -> DEFAULT_GRIEFING, o -> o instanceof String);
            this.ESM_griefLightSources = builder.comment("Allow griefing light sources").define("ESM_griefLightSources", true);
            builder.pop();
            
            builder.comment("ESM Jumping settings").push("ESM_Jumping");
            this.ESM_jumping = builder.comment("Enable jumping").define("ESM_jumping", true);
            this.ESM_jumpHeight = builder.comment("Jump height").defineInRange("ESM_jumpHeight", 0.4, 0.01, 8.0);
            this.ESM_jumpingMobs = builder.comment("Mobs that can jump")
                .defineListAllowEmpty(List.of("ESM_jumpingMobs"), () -> List.of("minecraft:zombie"), o -> o instanceof String);
            builder.pop();

            builder.comment("ESM Demolition settings").push("ESM_Demolition");
            this.ESM_demolition = builder.comment("Enable demolition (TNT)").define("ESM_demolition", true);
            this.ESM_demolitionMobs = builder.comment("Mobs that can use TNT")
                .defineListAllowEmpty(List.of("ESM_demolitionMobs"), () -> List.of("minecraft:creeper"), o -> o instanceof String);
            this.ESM_demolitionChance = builder.comment("Chance to spawn with TNT").defineInRange("ESM_demolitionChance", 0.3, 0.0, 1.0);
            this.ESM_demolitionMinDifficulty = builder.comment("Minimum difficulty to enable TNT").defineInRange("ESM_demolitionMinDifficulty", 50, 0, 100);
            this.ESM_griefMinDifficulty = builder.comment("Minimum difficulty to enable griefing").defineInRange("ESM_griefMinDifficulty", 10, 0, 100);
            builder.pop();
        }
    }
}