package com.cave.acp.command;

import com.cave.acp.caveui.CaveUI;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class cave {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("cave")
                        .then(Commands.literal("loadui")
                                .executes(ctx -> {
                                    Minecraft.getInstance().setScreen(new CaveUI());
                                    return 1;
                                })
                        )
        );
    }
}
