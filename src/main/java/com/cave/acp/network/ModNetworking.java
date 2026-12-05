package com.cave.acp.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModNetworking {
    private ModNetworking() {}

    public static void registerCommon() {

        // Register laptop GUI packet
        CaveNetwork.registerCommon();

        // Register warning packets
        PayloadTypeRegistry.playC2S().register(
                IssueWarningPacket.TYPE,
                IssueWarningPacket.CODEC
        );

        PayloadTypeRegistry.playS2C().register(
                SyncWarningsPacket.TYPE,
                SyncWarningsPacket.CODEC
        );

        // Register warning receiver
        ServerPlayNetworking.registerGlobalReceiver(
                IssueWarningPacket.TYPE,
                (payload, context) ->
                        ServerWarningManager.handleIssuePacket(
                                payload.warning(),
                                context.player()
                        )
        );
    }
}