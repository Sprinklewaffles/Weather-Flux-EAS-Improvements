package com.cave.acp.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class ServerWarningManager {
    private static final List<CustomWarning> ACTIVE_WARNINGS = new ArrayList<>();

    private ServerWarningManager() {}

    public static synchronized void handleIssuePacket(CustomWarning warning, ServerPlayer issuer) {
        ACTIVE_WARNINGS.add(warning);
        issuer.level().getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("§c[BULLETIN] " + warning.type() + " WARNING ISSUED!"), false);
        SyncWarningsPacket packet = new SyncWarningsPacket(List.copyOf(ACTIVE_WARNINGS));
        for (ServerPlayer player : issuer.level().getServer().getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, packet);
        }
    }
}
