package com.cave.acp.command;

import com.cave.acp.caveui.caveui;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class cave {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("cave")
                        .then(Commands.literal("loadui")
                                .executes(ctx -> {
                                    Minecraft.getInstance().setScreen(new caveui());
                                    return 1;
                                })
                        )
        );
    }
}
