package com.meteor.command;

import com.meteor.event.MeteorEventManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

public class MeteorCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("meteor")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> {
                    ServerCommandSource source = context.getSource();
                    ServerPlayerEntity player = source.getPlayer();
                    if (player != null) {
                        ServerWorld world = source.getWorld();
                        MeteorEventManager.triggerMeteorNearPlayer(world, player, 40);
                        source.sendFeedback(() -> Text.literal("§c§lLOOK UP! Meteor incoming!"), true);
                    }
                    return 1;
                })
                .then(CommandManager.argument("distance", IntegerArgumentType.integer(20, 200))
                        .executes(context -> {
                            ServerCommandSource source = context.getSource();
                            ServerPlayerEntity player = source.getPlayer();
                            int distance = IntegerArgumentType.getInteger(context, "distance");
                            if (player != null) {
                                ServerWorld world = source.getWorld();
                                MeteorEventManager.triggerMeteorNearPlayer(world, player, distance);
                                source.sendFeedback(() -> Text.literal("§c§lLOOK UP! Meteor incoming " + distance + " blocks away!"), true);
                            }
                            return 1;
                        })));
    }
}
