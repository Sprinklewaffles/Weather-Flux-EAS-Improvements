package com.cave.acp;

import com.cave.acp.caveui.CaveUI;
import com.cave.acp.caveui.ClientWarningState;
import com.cave.acp.caveui.IssuedWarningsManager;
import com.cave.acp.caveui.WorldMapTerrainCache;
import com.cave.acp.configui.ConfigScreen;
import com.cave.acp.helpui.OpHelpScreen;
import com.cave.acp.helpui.TownHelpScreen;
import com.cave.acp.network.BroadcasterAwipsNetwork;
import com.cave.acp.network.CaveNetwork;
import com.cave.acp.network.SyncWarningsPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class ExampleModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BroadcasterAwipsClientNetwork.registerClient();
        ClientPlayNetworking.registerGlobalReceiver(CaveNetwork.OpenCaveUI.TYPE,
                (payload, context) -> context.client().execute(() -> context.client().setScreen(new CaveUI())));
        ClientPlayNetworking.registerGlobalReceiver(SyncWarningsPacket.TYPE,
                (payload, context) -> context.client().execute(() -> ClientWarningState.updateWarnings(payload.warnings())));
        ClientPlayNetworking.registerGlobalReceiver(
                BroadcasterAwipsNetwork.OpenConfigScreenPayload.TYPE,
                (payload, context) -> {
                    AwipsCavePlugin.LOGGER.info(
                            "[CAVE CONFIG] Client received {} entries: {}",
                            payload.config().size(),
                            payload.config()
                    );

                    context.client().execute(() ->
                            context.client().setScreen(
                                    new ConfigScreen(payload.config())
                            )
                    );
                }
        );
        ClientPlayNetworking.registerGlobalReceiver(
                BroadcasterAwipsNetwork.OpenHelpScreenPayload.TYPE,
                (payload, context) -> {
                    context.client().execute(() -> {
                        if (payload.screenType() == 0) {
                            context.client().setScreen(
                                    new OpHelpScreen(context.client().screen)
                            );
                        } else if (payload.screenType() == 1) {
                            context.client().setScreen(
                                    new TownHelpScreen(context.client().screen)
                            );
                        }
                    });
                }
        );
        AwipsCavePlugin.LOGGER.info("EAS Improvements Plugin client initialized");

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (client.isLocalServer()) {
                return;
            }
            client.execute(() -> {
                if (!ClientPlayNetworking.canSend(BroadcasterAwipsNetwork.RequestBroadcasterAwipsPayload.TYPE)) {
                    handler.getConnection().disconnect(
                            Component.literal("This server does not have the Weather Flux EAS Improvements addon installed.")
                    );
                }
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            client.execute(() -> {
                IssuedWarningsManager.getInstance().clear();
                WorldMapTerrainCache.clear();
            });
        });
    }
}