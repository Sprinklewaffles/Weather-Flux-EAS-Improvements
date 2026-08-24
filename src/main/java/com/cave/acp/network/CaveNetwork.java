package com.cave.acp.network;

import com.cave.acp.AwipsCavePlugin;
import com.cave.acp.caveui.CaveUI;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class CaveNetwork {

    public record OpenCaveUI() implements CustomPacketPayload {

        public static final Type<OpenCaveUI> TYPE =
                new Type<>(
                        ResourceLocation.fromNamespaceAndPath(
                                AwipsCavePlugin.MOD_ID,
                                "open_cave_ui"
                        )
                );

        public static final StreamCodec<RegistryFriendlyByteBuf, OpenCaveUI> STREAM_CODEC =
                StreamCodec.unit(new OpenCaveUI());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus eventBus) {
        eventBus.addListener(CaveNetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {

        var registrar = event.registrar(AwipsCavePlugin.MOD_ID);

        registrar.playToClient(
                OpenCaveUI.TYPE,
                OpenCaveUI.STREAM_CODEC,
                (payload, context) -> {
                    context.enqueueWork(() -> {
                        net.minecraft.client.Minecraft.getInstance()
                                .setScreen(new CaveUI());
                    });
                }
        );
    }

    public static void openCaveUI(ServerPlayer player) {
        PacketDistributor.sendToPlayer(
                player,
                new OpenCaveUI()
        );
    }
}