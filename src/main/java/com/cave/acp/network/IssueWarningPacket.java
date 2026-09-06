package com.cave.acp.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IssueWarningPacket(CustomWarning warning) implements CustomPacketPayload {

    public static final Type<IssueWarningPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cave", "issue_warning"));

    public static final StreamCodec<FriendlyByteBuf, IssueWarningPacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.warning().id());
                buf.writeUtf(packet.warning().type());

                buf.writeInt(packet.warning().xs().length);
                for (double x : packet.warning().xs()) buf.writeDouble(x);

                buf.writeInt(packet.warning().zs().length);
                for (double z : packet.warning().zs()) buf.writeDouble(z);

                buf.writeInt(packet.warning().color());
                buf.writeLong(packet.warning().issueTime());
                buf.writeLong(packet.warning().expireTime());
                buf.writeUtf(packet.warning().textProduct());
            },
            buf -> {
                java.util.UUID id = buf.readUUID();
                String type = buf.readUtf();

                int xLen = buf.readInt();
                double[] xs = new double[xLen];
                for (int i = 0; i < xLen; i++) xs[i] = buf.readDouble();

                int zLen = buf.readInt();
                double[] zs = new double[zLen];
                for (int i = 0; i < zLen; i++) zs[i] = buf.readDouble();

                int color = buf.readInt();
                long issueTime = buf.readLong();
                long expireTime = buf.readLong();
                String textProduct = buf.readUtf();

                return new IssueWarningPacket(new CustomWarning(id, type, xs, zs, color, issueTime, expireTime, textProduct));
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}