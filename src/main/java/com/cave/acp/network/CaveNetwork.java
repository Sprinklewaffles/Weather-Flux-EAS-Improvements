package com.cave.acp.network;

import com.cave.acp.AwipsCavePlugin;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class CaveNetwork {
    public record OpenCaveUI() implements CustomPacketPayload {
        public static final Type<OpenCaveUI> TYPE = new Type<>(AwipsCavePlugin.id("open_cave_ui"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenCaveUI> CODEC = StreamCodec.unit(new OpenCaveUI());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(OpenCaveUI.TYPE, OpenCaveUI.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncWarningsPacket.TYPE, SyncWarningsPacket.CODEC);
    }

    public static void openCaveUI(ServerPlayer player) {
        ServerPlayNetworking.send(player, new OpenCaveUI());
    }


}