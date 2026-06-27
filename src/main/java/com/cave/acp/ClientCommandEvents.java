package com.cave.acp;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import com.cave.acp.command.cave;

@EventBusSubscriber(modid = AwipsCavePlugin.MOD_ID, value = Dist.CLIENT)
public class ClientCommandEvents {
    @SubscribeEvent
    public static void registerClientCommands(RegisterClientCommandsEvent event) {
        cave.register(event.getDispatcher());
    }
}
