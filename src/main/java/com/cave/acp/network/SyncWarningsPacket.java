package com.cave.acp.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record SyncWarningsPacket(List<CustomWarning> warnings) implements CustomPacketPayload {

    public static final Type<SyncWarningsPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cave", "sync_warnings"));

    public static final StreamCodec<FriendlyByteBuf, SyncWarningsPacket> CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeInt(packet.warnings().size());
                for (CustomWarning w : packet.warnings()) {
                    buf.writeUUID(w.id());
                    buf.writeUtf(w.type());
                    buf.writeInt(w.xs().length);
                    for (double x : w.xs()) buf.writeDouble(x);
                    buf.writeInt(w.zs().length);
                    for (double z : w.zs()) buf.writeDouble(z);
                    buf.writeInt(w.color());
                    buf.writeLong(w.issueTime());
                    buf.writeLong(w.expireTime());
                    buf.writeUtf(w.textProduct());
                }
            },
            buf -> {
                int count = buf.readInt();
                List<CustomWarning> list = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    var id = buf.readUUID();
                    var type = buf.readUtf();
                    int xLen = buf.readInt();
                    double[] xs = new double[xLen];
                    for (int x = 0; x < xLen; x++) xs[x] = buf.readDouble();
                    int zLen = buf.readInt();
                    double[] zs = new double[zLen];
                    for (int z = 0; z < zLen; z++) zs[z] = buf.readDouble();
                    int color = buf.readInt();
                    long issueTime = buf.readLong();
                    long expireTime = buf.readLong();
                    String textProduct = buf.readUtf();

                    list.add(new CustomWarning(id, type, xs, zs, color, issueTime, expireTime, textProduct));
                }
                return new SyncWarningsPacket(list);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}