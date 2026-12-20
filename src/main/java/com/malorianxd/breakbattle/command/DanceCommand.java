package com.malorianxd.breakbattle.command;

import com.malorianxd.breakbattle.BattleNetwork;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;

public final class DanceCommand {
    private DanceCommand() {}
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dance")
                .requires(source -> source.hasPermission(0))
                .then(Commands.literal("test")
                        .then(Commands.argument("pose", IntegerArgumentType.integer(0, 3))
                                .executes(context -> {
                                    var player = context.getSource().getPlayerOrException();
                                    int pose = IntegerArgumentType.getInteger(context, "pose");
                                    BattleNetwork.sendPose(player, player.getUUID(), pose);
                                    context.getSource().sendSuccess(Component.translatable("message.breakbattle.pose", pose), true);
                                    return 1;
                                }))));
    }
}
