package com.cave.acp;

import com.cave.acp.caveui.CaveUI;
import com.cave.acp.caveui.ClientWarningState;
import com.cave.acp.caveui.IssuedWarningsManager;
import com.cave.acp.caveui.WorldMapTerrainCache;
import com.cave.acp.command.cave;
import com.cave.acp.network.CaveNetwork;
import com.cave.acp.network.SyncWarningsPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ExampleModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BroadcasterAwipsClientNetwork.registerClient();
        ClientPlayNetworking.registerGlobalReceiver(CaveNetwork.OpenCaveUI.TYPE,
                (payload, context) -> context.client().execute(() -> context.client().setScreen(new CaveUI())));
        ClientPlayNetworking.registerGlobalReceiver(SyncWarningsPacket.TYPE,
                (payload, context) -> context.client().execute(() -> ClientWarningState.updateWarnings(payload.warnings())));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                cave.register(dispatcher));
        AwipsCavePlugin.LOGGER.info("EAS Improvements Plugin client initialized");

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            client.execute(() -> {
                IssuedWarningsManager.getInstance().clear();
                WorldMapTerrainCache.clear();
            });
        });
    }
}