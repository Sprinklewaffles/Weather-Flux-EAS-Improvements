package com.cave.acp.network;

import com.cave.acp.network.CustomWarning;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class ServerWarningManager {
    private static final List<CustomWarning> ACTIVE_WARNINGS = new ArrayList<>();

    public static void handleIssuePacket(CustomWarning warning, ServerPlayer issuer) {
        ACTIVE_WARNINGS.add(warning);

        // Broadcast chat alert to server
        Component chatAlert = Component.literal("§c[BULLETIN] " + warning.type() + " WARNING ISSUED!");
        issuer.getServer().getPlayerList().broadcastSystemMessage(chatAlert, false);

        // Broadcast updated warnings to ALL connected clients
        PacketDistributor.sendToAllPlayers(new SyncWarningsPacket(ACTIVE_WARNINGS));
    }
}