package com.cave.acp.network;

import com.cave.acp.caveui.ClientWarningState;
import net.minecraft.server.level.ServerPlayer;
import com.cave.acp.network.ServerWarningManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = "cave", bus = EventBusSubscriber.Bus.MOD)
public class ModNetworking {

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(
                IssueWarningPacket.TYPE,
                IssueWarningPacket.CODEC,
                (payload, context) -> {
                    context.enqueueWork(() -> {
                        if (context.player() instanceof ServerPlayer player) {
                            ServerWarningManager.handleIssuePacket(payload.warning(), player);
                        }
                    });
                }
        );

        registrar.playToClient(
                SyncWarningsPacket.TYPE,
                SyncWarningsPacket.CODEC,
                (payload, context) -> {
                    context.enqueueWork(() -> {
                        ClientWarningState.updateWarnings(payload.warnings());
                    });
                }
        );
    }
}