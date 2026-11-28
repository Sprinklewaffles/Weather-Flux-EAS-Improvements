package com.cave.acp.command;

import com.cave.acp.caveui.CaveUI;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public final class cave {
    private cave() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("cave")
                .then(ClientCommandManager.literal("loadui")
                        .executes(context -> {
                            Minecraft.getInstance().setScreen(new CaveUI());
                            return 1;
                        })));
    }
}
