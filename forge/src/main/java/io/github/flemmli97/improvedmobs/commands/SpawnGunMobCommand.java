package io.github.flemmli97.improvedmobs.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.github.flemmli97.improvedmobs.gun.GunSpawnHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Command to spawn gun-wielding mobs for testing.
 * Usage: /spawngunmob <count> <mobtype>
 */
public class SpawnGunMobCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spawngunmob")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 10))
                        .then(Commands.argument("mobtype", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    builder.suggest("zombie");
                                    builder.suggest("skeleton");
                                    return builder.buildFuture();
                                })
                                .executes(SpawnGunMobCommand::execute)
                        )
                )
        );
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        try {
            CommandSourceStack source = context.getSource();
            ServerPlayer player = source.getPlayerOrException();
            int count = IntegerArgumentType.getInteger(context, "count");
            String mobType = StringArgumentType.getString(context, "mobtype");

            // Get spawn position from player's crosshair
            HitResult hitResult = player.pick(20.0, 0.0f, false);
            Vec3 spawnPos = hitResult.getLocation();

            int spawned = 0;
            for (int i = 0; i < count; i++) {
                // Create mob based on type
                Mob mob = createMob(mobType, player);
                if (mob == null) {
                    source.sendFailure(Component.literal("Invalid mob type: " + mobType));
                    return 0;
                }

                // Set spawn position with slight offset to prevent stacking
                double offsetX = (player.getRandom().nextDouble() - 0.5) * 2.0;
                double offsetZ = (player.getRandom().nextDouble() - 0.5) * 2.0;
                mob.moveTo(spawnPos.x + offsetX, spawnPos.y, spawnPos.z + offsetZ,
                        player.getRandom().nextFloat() * 360.0f, 0.0f);

                // Force equip with gun at max difficulty for testing
                GunSpawnHandler.forceEquipGun(mob, 250.0f);

                // Spawn mob
                if (player.level().addFreshEntity(mob)) {
                    spawned++;
                }
            }

            final int finalSpawned = spawned;
            final String finalMobType = mobType;
            source.sendSuccess(() -> Component.literal(
                    "Spawned " + finalSpawned + " gun-wielding " + finalMobType + "(s) at " +
                            String.format("%.1f, %.1f, %.1f", spawnPos.x, spawnPos.y, spawnPos.z)
            ), true);

            return spawned;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static Mob createMob(String mobType, ServerPlayer player) {
        return switch (mobType.toLowerCase()) {
            case "zombie" -> new Zombie(EntityType.ZOMBIE, player.level());
            case "skeleton" -> new Skeleton(EntityType.SKELETON, player.level());
            default -> null;
        };
    }
}
