package com.cave.acp;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import com.cave.acp.command.acp;

@EventBusSubscriber(modid = AwipsCavePlugin.MOD_ID)
public class CommandEvents {
    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        acp.register(event.getDispatcher());
    }
}
