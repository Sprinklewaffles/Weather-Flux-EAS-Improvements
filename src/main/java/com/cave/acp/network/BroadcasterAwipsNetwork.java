package com.cave.acp.network;

import com.cave.acp.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Util;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class BroadcasterAwipsNetwork {

    public record OpenWorldCanvasPayload(
            BlockPos centerPos,
            List<WorldCanvasData.County> counties,
            List<WorldCanvasData.Town> towns
    ) implements CustomPacketPayload {
        public static final Type<OpenWorldCanvasPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("open_world_canvas"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenWorldCanvasPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.centerPos);
                            writeCanvasLists(buf, p.counties, p.towns);
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            CanvasLists lists = readCanvasLists(buf);
                            return new OpenWorldCanvasPayload(pos, lists.counties, lists.towns);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenConfigScreenPayload(
            Map<String, Integer> config
    ) implements CustomPacketPayload {

        public static final Type<OpenConfigScreenPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("open_config_screen"));

        public static final StreamCodec<RegistryFriendlyByteBuf, OpenConfigScreenPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeVarInt(p.config.size());

                            for (Map.Entry<String, Integer> entry : p.config.entrySet()) {
                                buf.writeUtf(entry.getKey());
                                buf.writeVarInt(entry.getValue());
                            }
                        },
                        buf -> {
                            int size = buf.readVarInt();

                            Map<String, Integer> config = new LinkedHashMap<>();

                            for (int i = 0; i < size; i++) {
                                String key = buf.readUtf();
                                int value = buf.readVarInt();

                                config.put(key, value);
                            }

                            return new OpenConfigScreenPayload(config);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenHelpScreenPayload(
            int screenType
    ) implements CustomPacketPayload {

        public static final Type<OpenHelpScreenPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("open_help_screen"));

        public static final StreamCodec<RegistryFriendlyByteBuf, OpenHelpScreenPayload> CODEC =
                StreamCodec.composite(
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT,
                        OpenHelpScreenPayload::screenType,
                        OpenHelpScreenPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void openConfigScreen(ServerPlayer player) {
        WorldConfigData.ensureLoaded();

        Map<String, Integer> config = WorldConfigData.getConfigSnapshot();

        AwipsCavePlugin.LOGGER.info(
                "[CAVE CONFIG] Server sending {} entries: {}",
                config.size(),
                config
        );

        ServerPlayNetworking.send(player, new OpenConfigScreenPayload(config));
    }

    public static void openOpHelpScreen(ServerPlayer player) {
        ServerPlayNetworking.send(
                player,
                new OpenHelpScreenPayload(0)
        );
    }

    public static void openTownHelpScreen(ServerPlayer player) {
        ServerPlayNetworking.send(
                player,
                new OpenHelpScreenPayload(1)
        );
    }

    public record SaveWorldCanvasPayload(
            List<WorldCanvasData.County> counties,
            List<WorldCanvasData.Town> towns
    ) implements CustomPacketPayload {
        public static final Type<SaveWorldCanvasPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("save_world_canvas"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SaveWorldCanvasPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> writeCanvasLists(buf, p.counties, p.towns),
                        buf -> {
                            CanvasLists lists = readCanvasLists(buf);
                            return new SaveWorldCanvasPayload(lists.counties, lists.towns);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SaveConfigPayload(
            Map<String, Integer> config
    ) implements CustomPacketPayload {

        public static final Type<SaveConfigPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("save_config"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SaveConfigPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeVarInt(p.config.size());

                            for (Map.Entry<String, Integer> entry : p.config.entrySet()) {
                                buf.writeUtf(entry.getKey());
                                buf.writeVarInt(entry.getValue());
                            }
                        },
                        buf -> {
                            int size = buf.readVarInt();
                            Map<String, Integer> config = new LinkedHashMap<>();

                            for (int i = 0; i < size; i++) {
                                config.put(buf.readUtf(), buf.readVarInt());
                            }

                            return new SaveConfigPayload(config);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncWorldCanvasPayload(
            List<WorldCanvasData.County> counties,
            List<WorldCanvasData.Town> towns
    ) implements CustomPacketPayload {
        public static final Type<SyncWorldCanvasPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("sync_world_canvas"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncWorldCanvasPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> writeCanvasLists(buf, p.counties, p.towns),
                        buf -> {
                            CanvasLists lists = readCanvasLists(buf);
                            return new SyncWorldCanvasPayload(lists.counties, lists.towns);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private record CanvasLists(List<WorldCanvasData.County> counties, List<WorldCanvasData.Town> towns) {}

    private static void writeCanvasLists(RegistryFriendlyByteBuf buf, List<WorldCanvasData.County> counties, List<WorldCanvasData.Town> towns) {
        buf.writeInt(counties.size());
        for (WorldCanvasData.County c : counties) {
            buf.writeUtf(c.id);
            buf.writeUtf(c.name);
            buf.writeUtf(c.sameCode);
            buf.writeInt(c.color);
            buf.writeInt(c.vertices.size());
            for (WorldCanvasData.Vertex v : c.vertices) {
                buf.writeInt(v.x());
                buf.writeInt(v.z());
            }
        }
        buf.writeInt(towns.size());
        for (WorldCanvasData.Town t : towns) {
            buf.writeUtf(t.id);
            buf.writeUtf(t.name);
            buf.writeInt(t.color);
            buf.writeInt(t.vertices.size());
            for (WorldCanvasData.Vertex v : t.vertices) {
                buf.writeInt(v.x());
                buf.writeInt(v.z());
            }
        }
    }

    private static CanvasLists readCanvasLists(RegistryFriendlyByteBuf buf) {
        int cCount = buf.readInt();
        List<WorldCanvasData.County> counties = new ArrayList<>(cCount);
        for (int i = 0; i < cCount; i++) {
            String id = buf.readUtf();
            String name = buf.readUtf();
            String same = buf.readUtf();
            int color = buf.readInt();
            int vertLen = buf.readInt();
            WorldCanvasData.County c = new WorldCanvasData.County(id, name, same, color);
            for (int j = 0; j < vertLen; j++) {
                c.vertices.add(new WorldCanvasData.Vertex(buf.readInt(), buf.readInt()));
            }
            counties.add(c);
        }
        int tCount = buf.readInt();
        List<WorldCanvasData.Town> towns = new ArrayList<>(tCount);
        for (int i = 0; i < tCount; i++) {
            String id = buf.readUtf();
            String name = buf.readUtf();
            int color = buf.readInt();
            int vertLen = buf.readInt();
            WorldCanvasData.Town t = new WorldCanvasData.Town(id, name, color);
            for (int j = 0; j < vertLen; j++) {
                t.vertices.add(new WorldCanvasData.Vertex(buf.readInt(), buf.readInt()));
            }
            towns.add(t);
        }
        return new CanvasLists(counties, towns);
    }

    public record RequestChunkBiomesPayload(
            int centerChunkX,
            int centerChunkZ,
            int chunkStep,
            int gridSize
    ) implements CustomPacketPayload {
        public static final Type<RequestChunkBiomesPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("request_chunk_biomes"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestChunkBiomesPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeInt(p.centerChunkX);
                            buf.writeInt(p.centerChunkZ);
                            buf.writeInt(p.chunkStep);
                            buf.writeInt(p.gridSize);
                        },
                        buf -> new RequestChunkBiomesPayload(
                                buf.readInt(),
                                buf.readInt(),
                                buf.readInt(),
                                buf.readInt()
                        )
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncChunkBiomesPayload(
            int centerChunkX,
            int centerChunkZ,
            int chunkStep,
            int gridSize,
            int[] colors
    ) implements CustomPacketPayload {
        public static final Type<SyncChunkBiomesPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("sync_chunk_biomes"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncChunkBiomesPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeInt(p.centerChunkX);
                            buf.writeInt(p.centerChunkZ);
                            buf.writeInt(p.chunkStep);
                            buf.writeInt(p.gridSize);
                            buf.writeInt(p.colors.length);
                            for (int c : p.colors) {
                                buf.writeInt(c);
                            }
                        },
                        buf -> {
                            int cx = buf.readInt();
                            int cz = buf.readInt();
                            int step = buf.readInt();
                            int size = buf.readInt();
                            int len = buf.readInt();
                            int[] cols = new int[len];
                            for (int i = 0; i < len; i++) {
                                cols[i] = buf.readInt();
                            }
                            return new SyncChunkBiomesPayload(cx, cz, step, size, cols);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record RequestBroadcasterAwipsPayload(BlockPos pos) implements CustomPacketPayload {
        public static final Type<RequestBroadcasterAwipsPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("request_broadcaster_awips"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestBroadcasterAwipsPayload> CODEC =
                StreamCodec.composite(
                        BlockPos.STREAM_CODEC,
                        RequestBroadcasterAwipsPayload::pos,
                        RequestBroadcasterAwipsPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SyncBroadcasterAwipsPayload(
            BlockPos pos,
            boolean spcMode,
            boolean canToggleSpc,
            int wfoLevel,
            String jurisName,
            List<String> selectedCountyIds,
            int autoWarnGenMode,
            List<String> suppressedCountyIds,
            boolean spcAutoWatchSuppressed,
            List<BroadcasterAwipsData.BoundTerminal> terminals,
            Map<String, String> claimedCounties,
            List<String> takenWfoNames,
            List<String> takenWfoCodes
    ) implements CustomPacketPayload {
        public static final Type<SyncBroadcasterAwipsPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("sync_broadcaster_awips"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SyncBroadcasterAwipsPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.pos);
                            buf.writeBoolean(p.spcMode);
                            buf.writeBoolean(p.canToggleSpc);
                            buf.writeInt(p.wfoLevel);
                            buf.writeUtf(p.jurisName);
                            buf.writeInt(p.selectedCountyIds.size());
                            for (String id : p.selectedCountyIds) {
                                buf.writeUtf(id);
                            }
                            buf.writeInt(p.autoWarnGenMode);
                            List<String> suppressed = p.suppressedCountyIds != null ? p.suppressedCountyIds : List.of();
                            buf.writeInt(suppressed.size());
                            for (String id : suppressed) {
                                buf.writeUtf(id);
                            }
                            buf.writeBoolean(p.spcAutoWatchSuppressed);
                            buf.writeInt(p.terminals.size());
                            for (BroadcasterAwipsData.BoundTerminal t : p.terminals) {
                                buf.writeUUID(t.playerUuid());
                                buf.writeUtf(t.playerName());
                                buf.writeBoolean(t.laptopPos() != null);
                                if (t.laptopPos() != null) {
                                    buf.writeBlockPos(t.laptopPos());
                                }
                                buf.writeInt(t.permissionMode());
                                buf.writeBoolean(t.receiveLiveRadar());
                            }
                            Map<String, String> claimed = p.claimedCounties != null ? p.claimedCounties : Map.of();
                            buf.writeInt(claimed.size());
                            for (Map.Entry<String, String> entry : claimed.entrySet()) {
                                buf.writeUtf(entry.getKey());
                                buf.writeUtf(entry.getValue());
                            }
                            List<String> names = p.takenWfoNames != null ? p.takenWfoNames : List.of();
                            buf.writeInt(names.size());
                            for (String n : names) {
                                buf.writeUtf(n);
                            }
                            List<String> codes = p.takenWfoCodes != null ? p.takenWfoCodes : List.of();
                            buf.writeInt(codes.size());
                            for (String c : codes) {
                                buf.writeUtf(c);
                            }
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            boolean spcMode = buf.readBoolean();
                            boolean canToggleSpc = buf.readBoolean();
                            int wfoLevel = buf.readInt();
                            String jurisName = buf.readUtf();
                            int countyCount = buf.readInt();
                            List<String> countyIds = new ArrayList<>(countyCount);
                            for (int i = 0; i < countyCount; i++) {
                                countyIds.add(buf.readUtf());
                            }
                            int autoWarnGenMode = buf.readInt();
                            int supCount = buf.readInt();
                            List<String> suppressedIds = new ArrayList<>(supCount);
                            for (int i = 0; i < supCount; i++) {
                                suppressedIds.add(buf.readUtf());
                            }
                            boolean spcWatchSuppressed = buf.readBoolean();
                            int count = buf.readInt();
                            List<BroadcasterAwipsData.BoundTerminal> list = new ArrayList<>(count);
                            for (int i = 0; i < count; i++) {
                                UUID uuid = buf.readUUID();
                                String name = buf.readUtf();
                                BlockPos laptopPos = buf.readBoolean() ? buf.readBlockPos() : null;
                                int permissionMode = buf.readInt();
                                boolean radar = buf.readBoolean();
                                list.add(new BroadcasterAwipsData.BoundTerminal(uuid, name, laptopPos, permissionMode, radar));
                            }
                            int claimedCount = buf.readInt();
                            Map<String, String> claimedMap = new LinkedHashMap<>(claimedCount);
                            for (int i = 0; i < claimedCount; i++) {
                                claimedMap.put(buf.readUtf(), buf.readUtf());
                            }
                            int nameCount = buf.readInt();
                            List<String> takenNames = new ArrayList<>(nameCount);
                            for (int i = 0; i < nameCount; i++) {
                                takenNames.add(buf.readUtf());
                            }
                            int codeCount = buf.readInt();
                            List<String> takenCodes = new ArrayList<>(codeCount);
                            for (int i = 0; i < codeCount; i++) {
                                takenCodes.add(buf.readUtf());
                            }
                            return new SyncBroadcasterAwipsPayload(
                                    pos,
                                    spcMode,
                                    canToggleSpc,
                                    wfoLevel,
                                    jurisName,
                                    countyIds,
                                    autoWarnGenMode,
                                    suppressedIds,
                                    spcWatchSuppressed,
                                    list,
                                    claimedMap,
                                    takenNames,
                                    takenCodes
                            );
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BroadcasterAwipsActionPayload(
            BlockPos pos,
            int actionType,
            int terminalIndex,
            String jurisName,
            List<String> selectedCountyIds,
            int autoWarnGenMode
    ) implements CustomPacketPayload {
        public static final Type<BroadcasterAwipsActionPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("broadcaster_awips_action"));

        public static final StreamCodec<RegistryFriendlyByteBuf, BroadcasterAwipsActionPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.pos);
                            buf.writeInt(p.actionType);
                            buf.writeInt(p.terminalIndex);
                            buf.writeUtf(p.jurisName);
                            buf.writeInt(p.selectedCountyIds.size());
                            for (String id : p.selectedCountyIds) {
                                buf.writeUtf(id);
                            }
                            buf.writeInt(p.autoWarnGenMode);
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            int actionType = buf.readInt();
                            int terminalIndex = buf.readInt();
                            String jurisName = buf.readUtf();
                            int countyCount = buf.readInt();
                            List<String> countyIds = new ArrayList<>(countyCount);
                            for (int i = 0; i < countyCount; i++) {
                                countyIds.add(buf.readUtf());
                            }
                            int autoWarnGenMode = buf.readInt();
                            return new BroadcasterAwipsActionPayload(
                                    pos, actionType, terminalIndex, jurisName, countyIds, autoWarnGenMode
                            );
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record IssueWarningPayload(
            BlockPos broadcasterPos,
            int wfAlertCode,
            int productType,
            int durationMinutes,
            String warningText,
            double[] polyXs,
            double[] polyYs,
            List<String> selectedCountyIds
    ) implements CustomPacketPayload {
        public static final Type<IssueWarningPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("issue_warning"));

        public static final StreamCodec<RegistryFriendlyByteBuf, IssueWarningPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.broadcasterPos);
                            buf.writeInt(p.wfAlertCode);
                            buf.writeInt(p.productType);
                            buf.writeInt(p.durationMinutes);
                            buf.writeUtf(p.warningText);
                            int len = Math.min(p.polyXs.length, p.polyYs.length);
                            buf.writeInt(len);
                            for (int i = 0; i < len; i++) {
                                buf.writeDouble(p.polyXs[i]);
                                buf.writeDouble(p.polyYs[i]);
                            }
                            List<String> counties = p.selectedCountyIds != null ? p.selectedCountyIds : List.of();
                            buf.writeInt(counties.size());
                            for (String id : counties) {
                                buf.writeUtf(id);
                            }
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            int code = buf.readInt();
                            int prod = buf.readInt();
                            int dur = buf.readInt();
                            String text = buf.readUtf();
                            int len = buf.readInt();
                            double[] xs = new double[len];
                            double[] ys = new double[len];
                            for (int i = 0; i < len; i++) {
                                xs[i] = buf.readDouble();
                                ys[i] = buf.readDouble();
                            }
                            int countyCount = buf.readInt();
                            List<String> counties = new ArrayList<>(countyCount);
                            for (int i = 0; i < countyCount; i++) {
                                counties.add(buf.readUtf());
                            }
                            return new IssueWarningPayload(pos, code, prod, dur, text, xs, ys, counties);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record EditWarningPayload(
            BlockPos broadcasterPos,
            String warningId,
            int wfAlertCode,
            int productType,
            String warningText,
            double[] polyXs,
            double[] polyYs,
            List<String> selectedCountyIds
    ) implements CustomPacketPayload {
        public static final Type<EditWarningPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("edit_warning"));

        public static final StreamCodec<RegistryFriendlyByteBuf, EditWarningPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.broadcasterPos);
                            buf.writeUtf(p.warningId);
                            buf.writeInt(p.wfAlertCode);
                            buf.writeInt(p.productType);
                            buf.writeUtf(p.warningText);
                            int len = Math.min(p.polyXs.length, p.polyYs.length);
                            buf.writeInt(len);
                            for (int i = 0; i < len; i++) {
                                buf.writeDouble(p.polyXs[i]);
                                buf.writeDouble(p.polyYs[i]);
                            }
                            List<String> counties = p.selectedCountyIds != null ? p.selectedCountyIds : List.of();
                            buf.writeInt(counties.size());
                            for (String id : counties) {
                                buf.writeUtf(id);
                            }
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            String id = buf.readUtf();
                            int code = buf.readInt();
                            int prod = buf.readInt();
                            String text = buf.readUtf();
                            int len = buf.readInt();
                            double[] xs = new double[len];
                            double[] ys = new double[len];
                            for (int i = 0; i < len; i++) {
                                xs[i] = buf.readDouble();
                                ys[i] = buf.readDouble();
                            }
                            int countyCount = buf.readInt();
                            List<String> counties = new ArrayList<>(countyCount);
                            for (int i = 0; i < countyCount; i++) {
                                counties.add(buf.readUtf());
                            }
                            return new EditWarningPayload(pos, id, code, prod, text, xs, ys, counties);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BroadcastIssuedWarningPayload(
            String warningId,
            String issuedBy,
            String jurisName,
            int wfAlertCode,
            int productType,
            long expiresAtMs,
            int durationMinutes,
            String warningText,
            double[] polyXs,
            double[] polyYs
    ) implements CustomPacketPayload {
        public static final Type<BroadcastIssuedWarningPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("broadcast_issued_warning"));

        public static final StreamCodec<RegistryFriendlyByteBuf, BroadcastIssuedWarningPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeUtf(p.warningId != null ? p.warningId : "");
                            buf.writeUtf(p.issuedBy);
                            buf.writeUtf(p.jurisName);
                            buf.writeInt(p.wfAlertCode);
                            buf.writeInt(p.productType);
                            buf.writeLong(p.expiresAtMs);
                            buf.writeInt(p.durationMinutes);
                            buf.writeUtf(p.warningText);
                            int len = Math.min(p.polyXs.length, p.polyYs.length);
                            buf.writeInt(len);
                            for (int i = 0; i < len; i++) {
                                buf.writeDouble(p.polyXs[i]);
                                buf.writeDouble(p.polyYs[i]);
                            }
                        },
                        buf -> {
                            String id = buf.readUtf();
                            String by = buf.readUtf();
                            String juris = buf.readUtf();
                            int code = buf.readInt();
                            int prod = buf.readInt();
                            long expMs = buf.readLong();
                            int dur = buf.readInt();
                            String text = buf.readUtf();
                            int len = buf.readInt();
                            double[] xs = new double[len];
                            double[] ys = new double[len];
                            for (int i = 0; i < len; i++) {
                                xs[i] = buf.readDouble();
                                ys[i] = buf.readDouble();
                            }
                            return new BroadcastIssuedWarningPayload(id, by, juris, code, prod, expMs, dur, text, xs, ys);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void sendSyncToPlayer(ServerPlayer player, BlockPos pos) {
        MinecraftServer server = player.level().getServer();
        List<String> suppressedCounties = List.copyOf(BroadcasterAwipsData.getSuppressedCountyIds(server));
        boolean spcWatchSuppressed = BroadcasterAwipsData.isSpcAutoWatchSuppressed(server);

        ServerPlayNetworking.send(player, new SyncWorldCanvasPayload(
                WorldCanvasData.getCountiesSnapshot(),
                WorldCanvasData.getTownsSnapshot()
        ));
        boolean canToggleSpc = BroadcasterAwipsData.hasSpcRole(player.getUUID());
        int wfoLevel = BroadcasterAwipsData.getWfoLevel(player.getUUID());
        Map<String, String> claimedCounties = BroadcasterAwipsData.getClaimedCountiesExcluding(pos);
        List<String> takenNames = BroadcasterAwipsData.getTakenWfoBaseNamesExcluding(pos);
        List<String> takenCodes = BroadcasterAwipsData.getTakenWfoCodesExcluding(pos);

        if (pos != null && !pos.equals(BlockPos.ZERO)) {
            BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(pos);
            String effectiveName = BroadcasterAwipsData.getEffectiveBroadcasterName(pos);
            ServerPlayNetworking.send(player, new SyncBroadcasterAwipsPayload(
                    pos,
                    cfg.spcMode,
                    canToggleSpc,
                    wfoLevel,
                    effectiveName,
                    List.copyOf(cfg.selectedCountyIds),
                    cfg.autoWarnGenMode,
                    suppressedCounties,
                    spcWatchSuppressed,
                    List.copyOf(cfg.terminals),
                    claimedCounties,
                    takenNames,
                    takenCodes
            ));
        } else {
            ServerPlayNetworking.send(player, new SyncBroadcasterAwipsPayload(
                    BlockPos.ZERO,
                    false,
                    canToggleSpc,
                    wfoLevel,
                    "",
                    List.of(),
                    BroadcasterAwipsData.AUTO_WARN_ON,
                    suppressedCounties,
                    spcWatchSuppressed,
                    List.of(),
                    claimedCounties,
                    takenNames,
                    takenCodes
            ));
        }
    }

    public static void syncPersistedWarningsToPlayer(ServerPlayer player) {
        long now = System.currentTimeMillis();
        for (ServerActiveWarnings.ActiveWarning w : ServerActiveWarnings.getActiveWarningsSnapshot()) {
            long remMs = w.expiresAtMs() - now;
            if (remMs <= 0L) continue;
            int remMins = (int) Math.max(1L, Math.ceil(remMs / 60_000.0));
            ServerPlayNetworking.send(player, new BroadcastIssuedWarningPayload(
                    w.id(),
                    w.issuedBy(),
                    w.jurisName(),
                    w.subType(),
                    w.productType(),
                    w.expiresAtMs(),
                    remMins,
                    w.warningText(),
                    w.polyXs(),
                    w.polyZs()
            ));
        }
    }

    private static int biomeToMapColor(Holder<Biome> biome) {
        MapColor baseColor;
        if (biome.is(BiomeTags.IS_DEEP_OCEAN)) {
            baseColor = MapColor.COLOR_BLUE;
        } else if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
            baseColor = MapColor.WATER;
        } else if (biome.is(BiomeTags.IS_BEACH)) {
            baseColor = MapColor.SAND;
        } else if (biome.is(BiomeTags.IS_BADLANDS)) {
            baseColor = MapColor.TERRACOTTA_ORANGE;
        } else if (biome.is(BiomeTags.IS_SAVANNA)) {
            baseColor = MapColor.COLOR_LIGHT_GREEN;
        } else if (biome.is(BiomeTags.IS_JUNGLE)) {
            baseColor = MapColor.EMERALD;
        } else if (biome.is(BiomeTags.IS_TAIGA)) {
            baseColor = MapColor.PODZOL;
        } else if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL)) {
            baseColor = MapColor.STONE;
        } else if (biome.is(BiomeTags.IS_FOREST)) {
            baseColor = MapColor.PLANT;
        } else if (biome.value().getBaseTemperature() < 0.15f) {
            baseColor = MapColor.SNOW;
        } else if (biome.value().getBaseTemperature() > 1.5f) {
            baseColor = MapColor.SAND;
        } else {
            baseColor = MapColor.GRASS;
        }
        return baseColor.calculateARGBColor(MapColor.Brightness.NORMAL);
    }

    private static BlockPos findTerminalLaptopPos(BroadcasterAwipsData.BroadcasterConfig cfg, UUID playerUuid) {
        if (cfg == null || cfg.terminals == null || playerUuid == null) return null;
        for (BroadcasterAwipsData.BoundTerminal t : cfg.terminals) {
            if (playerUuid.equals(t.playerUuid()) && t.laptopPos() != null) {
                return t.laptopPos();
            }
        }
        return null;
    }

    private static boolean polygonOverlapsJurisdiction(double[] polyXs, double[] polyZs, Collection<String> allowedCountyIds) {
        if (polyXs == null || polyZs == null || allowedCountyIds == null || allowedCountyIds.isEmpty()) {
            return false;
        }
        int n = Math.min(polyXs.length, polyZs.length);
        if (n < 3) return false;

        double sumX = 0.0, sumZ = 0.0;
        int validCount = 0;
        for (int i = 0; i < n; i++) {
            if (Double.isNaN(polyXs[i]) || Double.isNaN(polyZs[i])) continue;
            sumX += polyXs[i];
            sumZ += polyZs[i];
            validCount++;
            if (ServerActiveWarnings.isInsideAllowedCounties(polyXs[i], polyZs[i], allowedCountyIds)) {
                return true;
            }
        }
        if (validCount > 0 && ServerActiveWarnings.isInsideAllowedCounties(sumX / validCount, sumZ / validCount, allowedCountyIds)) {
            return true;
        }

        Set<String> allowed = new HashSet<>(allowedCountyIds);
        for (WorldCanvasData.County county : WorldCanvasData.getCountiesSnapshot()) {
            if (!allowed.contains(county.id)) continue;
            for (WorldCanvasData.Vertex v : county.vertices) {
                if (ServerActiveWarnings.isPointInPolygon(v.x(), v.z(), polyXs, polyZs)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<String> extractBriefWarningLines(String fullText) {
        List<String> out = new ArrayList<>();
        if (fullText == null || fullText.isBlank()) return out;

        for (String raw : fullText.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty()) continue;

            String upper = line.toUpperCase();
            if (upper.startsWith("HAZARD...")
                    || upper.startsWith("SOURCE...")
                    || upper.startsWith("IMPACT...")
                    || upper.startsWith("TORNADO...")
                    || upper.startsWith("HAIL...")
                    || upper.startsWith("WIND...")
                    || upper.startsWith("PRIMARY THREATS...")
                    || upper.startsWith("- PRIMARY THREATS...")
                    || upper.startsWith("* UNTIL")
                    || upper.startsWith("* EFFECTIVE UNTIL")
                    || upper.startsWith("* AT ")) {
                out.add(line);
                if (out.size() >= 5) break;
            }
        }

        if (out.isEmpty()) {
            for (String raw : fullText.split("\n")) {
                String line = raw.trim();
                if (line.startsWith("*")) {
                    out.add(line);
                    if (out.size() >= 3) break;
                }
            }
        }
        return out;
    }

    private static String buildChatHeadline(int productType, int wfAlertCode, String warningText, boolean isUpdate) {
        String upperWarningText = warningText != null ? warningText.toUpperCase(Locale.ROOT) : "";
        String suffix = isUpdate ? " UPDATE" : "";
        return switch (productType) {
            case 0 -> switch (wfAlertCode) {
                case 3 -> "§4§lTORNADO EMERGENCY" + suffix;
                case 2 -> "§c§lPDS TORNADO WARNING" + suffix;
                case 0 -> "§c§lTORNADO WARNING (LANDSPOUT)" + suffix;
                default -> "§c§lTORNADO WARNING" + suffix;
            };
            case 1 -> {
                if (upperWarningText.contains("THUNDERSTORM DAMAGE THREAT...DESTRUCTIVE")
                        || upperWarningText.contains("* DESTRUCTIVE SEVERE THUNDERSTORM WARNING")) {
                    yield "§c§lDESTRUCTIVE SEVERE THUNDERSTORM WARNING" + suffix;
                } else if (upperWarningText.contains("THUNDERSTORM DAMAGE THREAT...CONSIDERABLE")
                        || upperWarningText.contains("* CONSIDERABLE SEVERE THUNDERSTORM WARNING")) {
                    yield "§6§lCONSIDERABLE SEVERE THUNDERSTORM WARNING" + suffix;
                } else {
                    yield "§6§lSEVERE THUNDERSTORM WARNING" + suffix;
                }
            }
            case 2 -> "§e§lSPECIAL WEATHER STATEMENT" + suffix;
            case 3 -> "§2§lFLASH FLOOD WARNING" + suffix;
            case 4 -> upperWarningText.contains("PARTICULARLY DANGEROUS SITUATION")
                    ? "§d§lPDS BLIZZARD WARNING" + suffix
                    : "§b§lBLIZZARD WARNING" + suffix;
            case 5 -> upperWarningText.contains("SNOW SQUALL IMPACT...SIGNIFICANT")
                    ? "§b§lSIGNIFICANT SNOW SQUALL WARNING" + suffix
                    : "§b§lSNOW SQUALL WARNING" + suffix;
            case 6 -> "§d§lWINTER STORM WARNING" + suffix;
            case 7 -> "§9§lWINTER WEATHER ADVISORY" + suffix;
            case 8 -> "§6§lTROPICAL STORM WARNING" + suffix;
            case 9 -> "§4§lHURRICANE WARNING" + suffix;
            case 10 -> wfAlertCode == 2
                    ? "§d§lPDS TORNADO WATCH" + suffix
                    : "§c§lTORNADO WATCH" + suffix;
            case 11 -> wfAlertCode == 2
                    ? "§6§lPDS SEVERE THUNDERSTORM WATCH" + suffix
                    : "§e§lSEVERE THUNDERSTORM WATCH" + suffix;
            case 12 -> "§a§lFLASH FLOOD WATCH" + suffix;
            case 13 -> wfAlertCode == 2
                    ? "§d§lPDS WINTER STORM WATCH" + suffix
                    : "§b§lWINTER STORM WATCH" + suffix;
            case 14 -> upperWarningText.contains("TROPICAL STORM WARNING")
                    ? "§6§lTROPICAL STORM WARNING" + suffix
                    : "§e§lTROPICAL STORM WATCH" + suffix;
            case 15 -> upperWarningText.contains("HURRICANE WARNING")
                    ? "§4§lHURRICANE WARNING" + suffix
                    : "§d§lHURRICANE WATCH" + suffix;
            case 16 -> "§e§lMESOSCALE DISCUSSION" + suffix;
            default -> "§b§lNWS WEATHER BULLETIN" + suffix;
        };
    }

    public record CancelWarningPayload(
            BlockPos broadcasterPos,
            String warningId
    ) implements CustomPacketPayload {
        public static final Type<CancelWarningPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("cancel_warning"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CancelWarningPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.broadcasterPos);
                            buf.writeUtf(p.warningId);
                        },
                        buf -> new CancelWarningPayload(buf.readBlockPos(), buf.readUtf())
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BroadcastCancelledWarningPayload(
            String warningId,
            String cancelledBy,
            String officeLabel
    ) implements CustomPacketPayload {
        public static final Type<BroadcastCancelledWarningPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("broadcast_cancelled_warning"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BroadcastCancelledWarningPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeUtf(p.warningId);
                            buf.writeUtf(p.cancelledBy);
                            buf.writeUtf(p.officeLabel);
                        },
                        buf -> new BroadcastCancelledWarningPayload(buf.readUtf(), buf.readUtf(), buf.readUtf())
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(RequestBroadcasterAwipsPayload.TYPE, RequestBroadcasterAwipsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcasterAwipsActionPayload.TYPE, BroadcasterAwipsActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestChunkBiomesPayload.TYPE, RequestChunkBiomesPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SaveWorldCanvasPayload.TYPE, SaveWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(IssueWarningPayload.TYPE, IssueWarningPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(EditWarningPayload.TYPE, EditWarningPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CancelWarningPayload.TYPE, CancelWarningPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SaveConfigPayload.TYPE, SaveConfigPayload.CODEC);

        PayloadTypeRegistry.playS2C().register(SyncBroadcasterAwipsPayload.TYPE, SyncBroadcasterAwipsPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenWorldCanvasPayload.TYPE, OpenWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncChunkBiomesPayload.TYPE, SyncChunkBiomesPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncWorldCanvasPayload.TYPE, SyncWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastIssuedWarningPayload.TYPE, BroadcastIssuedWarningPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastCancelledWarningPayload.TYPE, BroadcastCancelledWarningPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenConfigScreenPayload.TYPE, OpenConfigScreenPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenHelpScreenPayload.TYPE, OpenHelpScreenPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer joining = handler.getPlayer();
            ServerActiveWarnings.ensureLoaded();
            syncPersistedWarningsToPlayer(joining);

            for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                BlockPos boundPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(online.getUUID());
                sendSyncToPlayer(online, boundPos);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            server.execute(() -> {
                for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                    BlockPos boundPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(online.getUUID());
                    sendSyncToPlayer(online, boundPos);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(RequestBroadcasterAwipsPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> sendSyncToPlayer(context.player(), payload.pos()));
        });

        ServerPlayNetworking.registerGlobalReceiver(
                SaveConfigPayload.TYPE,
                (payload, context) -> {
                    context.server().execute(() -> {
                        WorldConfigData.replaceAll(payload.config());
                    });
                }
        );

        ServerPlayNetworking.registerGlobalReceiver(BroadcasterAwipsActionPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer player = context.player();
                BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(payload.pos());
                boolean hasSpcRole = BroadcasterAwipsData.hasSpcRole(player.getUUID());

                if (!cfg.spcMode && payload.actionType() != 3) {
                    if (!BroadcasterAwipsData.canPlayerManageWfoBroadcaster(player.getUUID())) {
                        player.sendSystemMessage(Component.literal(
                                "§c[AWIPS] You need WFO Level 3 permission to edit or manage a WFO broadcaster."
                        ));
                        sendSyncToPlayer(player, payload.pos());
                        return;
                    }
                }
                if ((cfg.spcMode || payload.actionType() == 3) && !hasSpcRole) {
                    player.sendSystemMessage(Component.literal(
                            "§c[AWIPS] You do not have the SPC role required to modify or toggle an SPC broadcaster."
                    ));
                    sendSyncToPlayer(player, payload.pos());
                    return;
                }

                if (payload.actionType() == 0) {
                    String err = BroadcasterAwipsData.updateJurisSettings(
                            player.level(),
                            payload.pos(),
                            payload.jurisName(),
                            payload.selectedCountyIds(),
                            payload.autoWarnGenMode()
                    );
                    if (err != null) {
                        player.sendSystemMessage(Component.literal("§c[AWIPS] " + err));
                    }
                } else if (payload.actionType() == 1) {
                    BroadcasterAwipsData.toggleTerminalPermissionMode(payload.pos(), payload.terminalIndex());
                } else if (payload.actionType() == 2) {
                    BroadcasterAwipsData.unbindTerminal(player.level(), payload.pos(), payload.terminalIndex());
                } else if (payload.actionType() == 3) {
                    BroadcasterAwipsData.SpcToggleResult result =
                            BroadcasterAwipsData.toggleBroadcasterSpcMode(player.level(), payload.pos());
                    if (result == BroadcasterAwipsData.SpcToggleResult.FAILED_ALREADY_EXISTS) {
                        BlockPos existing = BroadcasterAwipsData.findActiveSpcBroadcasterPos();
                        player.sendSystemMessage(Component.literal(
                                "§c[AWIPS] Another WFO already owns the server's only SPC broadcaster"
                                        + (existing != null ? " at " + existing.toShortString() : "") + "."
                        ));
                    } else if (result == BroadcasterAwipsData.SpcToggleResult.FAILED_NO_NEARBY_WFO) {
                        player.sendSystemMessage(Component.literal(
                                "§c[AWIPS] An SPC broadcaster must be placed within "
                                        + (int) BroadcasterAwipsData.SPC_WFO_PROXIMITY_BLOCKS
                                        + " blocks of an active WFO broadcaster."
                        ));
                    } else if (result == BroadcasterAwipsData.SpcToggleResult.ENABLED) {
                        String hostWfo = BroadcasterAwipsData.getEffectiveBroadcasterName(payload.pos());
                        player.sendSystemMessage(Component.literal(
                                "§b[AWIPS] Enabled SPC Broadcaster mode (hosted by WFO §f" + hostWfo + "§b)."
                        ));
                    }
                }
                for (ServerPlayer online : context.server().getPlayerList().getPlayers()) {
                    sendSyncToPlayer(online, payload.pos());
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(IssueWarningPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer sender = context.player();
                BlockPos targetPos = payload.broadcasterPos();
                if (targetPos == null || targetPos.equals(BlockPos.ZERO)) {
                    targetPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(sender.getUUID());
                }
                if (targetPos == null || targetPos.equals(BlockPos.ZERO)) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] Your CAVE terminal is not bound to an EAS Broadcaster."
                    ));
                    return;
                }

                BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(targetPos);
                int wfoLevel = BroadcasterAwipsData.getWfoLevel(sender.getUUID());
                if (!cfg.spcMode && wfoLevel < BroadcasterAwipsData.WFO_LEVEL_WARN) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] You need WFO Level 1 permission to issue warnings."
                    ));
                    return;
                }
                if (!cfg.spcMode && payload.productType() == 2 && wfoLevel < BroadcasterAwipsData.WFO_LEVEL_CUSTOM_SPS) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] You need WFO Level 2 permission to issue custom Special Weather Statements."
                    ));
                    return;
                }
                int mode = BroadcasterAwipsData.getPlayerPermissionMode(targetPos, sender.getUUID());
                boolean isWatchProduct = payload.productType() >= 10;

                if (mode == BroadcasterAwipsData.MODE_VIEW) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] Your terminal is set to View-Only on this EAS Broadcaster."
                    ));
                    return;
                }
                if (mode == BroadcasterAwipsData.MODE_WARN && isWatchProduct) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] Your terminal is bound to a WFO broadcaster and cannot issue SPC watches."
                    ));
                    return;
                }
                if (mode == BroadcasterAwipsData.MODE_SPC && !isWatchProduct) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] Your terminal is bound to an SPC broadcaster and can only issue watches."
                    ));
                    return;
                }

                Collection<String> allowedCounties;
                String officeLabel;
                double[] finalPolyXs = payload.polyXs();
                double[] finalPolyYs = payload.polyYs();

                if (cfg.spcMode) {
                    boolean isPolygonCyclone = (payload.productType() == 14 || payload.productType() == 15 || payload.productType() == 16);
                    if (isPolygonCyclone) {
                        if (finalPolyXs == null || finalPolyYs == null || Math.min(finalPolyXs.length, finalPolyYs.length) < 3) {
                            sender.sendSystemMessage(Component.literal(
                                    "§c[AWIPS] Please place at least 3 polygon vertices for the Tropical/Hurricane product."
                            ));
                            return;
                        }
                        allowedCounties = List.of();
                    } else {
                        List<WorldCanvasData.County> allCounties = WorldCanvasData.getCountiesSnapshot();
                        if (allCounties.isEmpty()) {
                            sender.sendSystemMessage(Component.literal(
                                    "§c[AWIPS] No counties have been defined on the World Canvas yet."
                            ));
                            return;
                        }
                        Set<String> validIds = new HashSet<>();
                        for (WorldCanvasData.County c : allCounties) {
                            validIds.add(c.id);
                        }

                        List<String> chosenIds = new ArrayList<>();
                        if (payload.selectedCountyIds() != null) {
                            for (String id : payload.selectedCountyIds()) {
                                if (validIds.contains(id) && !chosenIds.contains(id)) {
                                    chosenIds.add(id);
                                }
                            }
                        }

                        if (chosenIds.isEmpty()) {
                            sender.sendSystemMessage(Component.literal(
                                    "§c[AWIPS] Please select at least one county for the SPC Watch."
                            ));
                            return;
                        }
                        allowedCounties = chosenIds;
                    }
                    String wfoName = BroadcasterAwipsData.getEffectiveBroadcasterName(targetPos);
                    officeLabel = (wfoName != null && !wfoName.isBlank()) ? "SPC (" + wfoName + ")" : "SPC";
                } else {
                    if (cfg.selectedCountyIds == null || cfg.selectedCountyIds.isEmpty()) {
                        sender.sendSystemMessage(Component.literal(
                                "§c[AWIPS] This EAS Broadcaster has no counties assigned in its jurisdiction."
                        ));
                        return;
                    }

                    BlockPos laptopPos = findTerminalLaptopPos(cfg, sender.getUUID());
                    double checkX = (laptopPos != null) ? (laptopPos.getX() + 0.5) : sender.getX();
                    double checkZ = (laptopPos != null) ? (laptopPos.getZ() + 0.5) : sender.getZ();

                    if (!ServerActiveWarnings.isInsideAllowedCounties(checkX, checkZ, cfg.selectedCountyIds)) {
                        sender.sendSystemMessage(Component.literal(
                                "§c[AWIPS] This CAVE laptop is located outside " + cfg.jurisName + "'s jurisdiction."
                        ));
                        return;
                    }

                    if (!polygonOverlapsJurisdiction(payload.polyXs(), payload.polyYs(), cfg.selectedCountyIds)) {
                        sender.sendSystemMessage(Component.literal(
                                "§c[AWIPS] Warning polygon is completely outside " + cfg.jurisName + "'s jurisdiction."
                        ));
                        return;
                    }

                    allowedCounties = cfg.selectedCountyIds;
                    officeLabel = cfg.jurisName;
                }

                ServerActiveWarnings.ActiveWarning created = ServerActiveWarnings.addWarning(
                        sender.getGameProfile().name(),
                        officeLabel,
                        allowedCounties,
                        payload.productType(),
                        payload.wfAlertCode(),
                        payload.durationMinutes(),
                        payload.warningText(),
                        finalPolyXs,
                        finalPolyYs
                );

                ServerActiveWarnings.triggerRadiosImmediately(sender.level(), created);

                BroadcastIssuedWarningPayload broadcast = new BroadcastIssuedWarningPayload(
                        created.id(),
                        sender.getGameProfile().name(),
                        officeLabel,
                        payload.wfAlertCode(),
                        payload.productType(),
                        created.expiresAtMs(),
                        payload.durationMinutes(),
                        payload.warningText(),
                        finalPolyXs,
                        finalPolyYs
                );

                String title = buildChatHeadline(payload.productType(), payload.wfAlertCode(), payload.warningText(), false);
                List<String> keyLines = extractBriefWarningLines(payload.warningText());

                for (ServerPlayer online : context.server().getPlayerList().getPlayers()) {
                    ServerPlayNetworking.send(online, broadcast);

                    if (ServerActiveWarnings.isCoveredByWarning(online.getX(), online.getZ(), created)) {
                        online.sendSystemMessage(Component.literal("§8§m----------------------------------------"));
                        online.sendSystemMessage(Component.literal(
                                title + " §7(" + officeLabel + " • " + payload.durationMinutes() + " min)"
                        ));
                        for (String line : keyLines) {
                            online.sendSystemMessage(Component.literal("§f" + line));
                        }
                        online.sendSystemMessage(Component.literal("§8§m----------------------------------------"));
                    }
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(EditWarningPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer sender = context.player();
                BlockPos targetPos = payload.broadcasterPos();
                if (targetPos == null || targetPos.equals(BlockPos.ZERO)) {
                    targetPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(sender.getUUID());
                }
                if (targetPos == null || targetPos.equals(BlockPos.ZERO)) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] Your CAVE terminal is not bound to an EAS Broadcaster."
                    ));
                    return;
                }

                ServerActiveWarnings.ActiveWarning existing = ServerActiveWarnings.getWarningById(payload.warningId());
                if (existing == null) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] That warning has already expired or been cancelled."
                    ));
                    return;
                }

                BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(targetPos);
                int mode = BroadcasterAwipsData.getPlayerPermissionMode(targetPos, sender.getUUID());
                boolean isWatchProduct = payload.productType() >= 10;

                if (mode == BroadcasterAwipsData.MODE_VIEW
                        || (mode == BroadcasterAwipsData.MODE_WARN && isWatchProduct)
                        || (mode == BroadcasterAwipsData.MODE_SPC && !isWatchProduct)) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] You do not have permission to edit this product."
                    ));
                    return;
                }

                Collection<String> allowedCounties;
                double[] finalPolyXs = payload.polyXs();
                double[] finalPolyYs = payload.polyYs();

                if (cfg.spcMode) {
                    boolean isPolygonCyclone = (payload.productType() == 14 || payload.productType() == 15 || payload.productType() == 16);
                    if (isPolygonCyclone) {
                        if (finalPolyXs == null || finalPolyYs == null || Math.min(finalPolyXs.length, finalPolyYs.length) < 3) {
                            sender.sendSystemMessage(Component.literal(
                                    "§c[AWIPS] Please place at least 3 polygon vertices for the Tropical/Hurricane product."
                            ));
                            return;
                        }
                        allowedCounties = List.of();
                    } else {
                        List<WorldCanvasData.County> allCounties = WorldCanvasData.getCountiesSnapshot();
                        Set<String> validIds = new HashSet<>();
                        for (WorldCanvasData.County c : allCounties) {
                            validIds.add(c.id);
                        }
                        List<String> chosenIds = new ArrayList<>();
                        if (payload.selectedCountyIds() != null) {
                            for (String id : payload.selectedCountyIds()) {
                                if (validIds.contains(id) && !chosenIds.contains(id)) {
                                    chosenIds.add(id);
                                }
                            }
                        }
                        if (chosenIds.isEmpty()) {
                            sender.sendSystemMessage(Component.literal(
                                    "§c[AWIPS] Please select at least one county for the SPC Watch."
                            ));
                            return;
                        }
                        allowedCounties = chosenIds;
                    }
                } else {
                    if (cfg.selectedCountyIds == null || cfg.selectedCountyIds.isEmpty()) {
                        sender.sendSystemMessage(Component.literal(
                                "§c[AWIPS] This EAS Broadcaster has no counties assigned in its jurisdiction."
                        ));
                        return;
                    }
                    if (!polygonOverlapsJurisdiction(payload.polyXs(), payload.polyYs(), cfg.selectedCountyIds)) {
                        sender.sendSystemMessage(Component.literal(
                                "§c[AWIPS] Updated polygon is completely outside " + cfg.jurisName + "'s jurisdiction."
                        ));
                        return;
                    }
                    allowedCounties = cfg.selectedCountyIds;
                }

                ServerActiveWarnings.ActiveWarning updated = ServerActiveWarnings.updateWarning(
                        existing.id(),
                        sender.getGameProfile().name(),
                        allowedCounties,
                        payload.productType(),
                        payload.wfAlertCode(),
                        payload.warningText(),
                        finalPolyXs,
                        finalPolyYs
                );
                if (updated == null) return;

                ServerActiveWarnings.triggerRadiosImmediately(sender.level(), updated);

                long remMs = Math.max(60_000L, updated.expiresAtMs() - System.currentTimeMillis());
                int remMins = (int) Math.max(1L, Math.ceil(remMs / 60_000.0));

                BroadcastIssuedWarningPayload broadcast = new BroadcastIssuedWarningPayload(
                        updated.id(),
                        sender.getGameProfile().name(),
                        updated.jurisName(),
                        updated.subType(),
                        updated.productType(),
                        updated.expiresAtMs(),
                        remMins,
                        updated.warningText(),
                        finalPolyXs,
                        finalPolyYs
                );

                String title = buildChatHeadline(updated.productType(), updated.subType(), updated.warningText(), true);
                List<String> keyLines = extractBriefWarningLines(updated.warningText());

                for (ServerPlayer online : context.server().getPlayerList().getPlayers()) {
                    ServerPlayNetworking.send(online, broadcast);

                    if (ServerActiveWarnings.isCoveredByWarning(online.getX(), online.getZ(), updated)) {
                        online.sendSystemMessage(Component.literal("§8§m----------------------------------------"));
                        online.sendSystemMessage(Component.literal(
                                title + " §7(" + updated.jurisName() + " • " + remMins + " min left)"
                        ));
                        for (String line : keyLines) {
                            online.sendSystemMessage(Component.literal("§f" + line));
                        }
                        online.sendSystemMessage(Component.literal("§8§m----------------------------------------"));
                    }
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(CancelWarningPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer sender = context.player();
                BlockPos targetPos = payload.broadcasterPos();
                if (targetPos == null || targetPos.equals(BlockPos.ZERO)) {
                    targetPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(sender.getUUID());
                }
                if (targetPos == null || targetPos.equals(BlockPos.ZERO)) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] Your terminal is not bound to an EAS Broadcaster."
                    ));
                    return;
                }

                int mode = BroadcasterAwipsData.getPlayerPermissionMode(targetPos, sender.getUUID());
                ServerActiveWarnings.ActiveWarning existing = ServerActiveWarnings.getWarningById(payload.warningId());
                if (existing == null) {
                    return;
                }

                boolean isWatch = existing.productType() >= 10;
                if (mode == BroadcasterAwipsData.MODE_VIEW
                        || (mode == BroadcasterAwipsData.MODE_WARN && isWatch)
                        || (mode == BroadcasterAwipsData.MODE_SPC && !isWatch)) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] You do not have permission to cancel this product."
                    ));
                    return;
                }

                ServerActiveWarnings.ActiveWarning cancelled = ServerActiveWarnings.cancelWarningById(payload.warningId());
                if (cancelled != null) {
                    BroadcastCancelledWarningPayload cancelBroadcast = new BroadcastCancelledWarningPayload(
                            cancelled.id(),
                            sender.getGameProfile().name(),
                            cancelled.jurisName()
                    );
                    for (ServerPlayer online : context.server().getPlayerList().getPlayers()) {
                        ServerPlayNetworking.send(online, cancelBroadcast);
                        if (ServerActiveWarnings.isCoveredByWarning(online.getX(), online.getZ(), cancelled)) {
                            online.sendSystemMessage(Component.literal(
                                    "§e[AWIPS] Warning/Watch cancelled by " + sender.getGameProfile().name()
                                            + " (" + cancelled.jurisName() + ")."
                            ));
                        }
                    }
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(SaveWorldCanvasPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer player = context.player();
                if (!player.permissions().hasPermission(Permissions.COMMANDS_OWNER)) {
                    return;
                }
                WorldCanvasData.replaceAll(payload.counties(), payload.towns());
                List<WorldCanvasData.County> savedCounties = WorldCanvasData.getCountiesSnapshot();
                List<WorldCanvasData.Town> savedTowns = WorldCanvasData.getTownsSnapshot();
                for (ServerPlayer online : context.server().getPlayerList().getPlayers()) {
                    ServerPlayNetworking.send(online, new SyncWorldCanvasPayload(savedCounties, savedTowns));
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(RequestChunkBiomesPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            ServerLevel level = player.level();
            BiomeSource biomeSource = level.getChunkSource().getGenerator().getBiomeSource();
            Climate.Sampler sampler = level.getChunkSource().randomState().sampler();

            int size = Math.clamp(payload.gridSize(), 16, 128);
            int step = Math.clamp(payload.chunkStep(), 1, 4);
            int ccx = payload.centerChunkX();
            int ccz = payload.centerChunkZ();

            CompletableFuture.supplyAsync(() -> {
                int[] colors = new int[size * size];
                int half = size / 2;
                for (int gz = 0; gz < size; gz++) {
                    int cz = ccz + (gz - half) * step;
                    int qz = (cz << 2) + 2;
                    for (int gx = 0; gx < size; gx++) {
                        int cx = ccx + (gx - half) * step;
                        int qx = (cx << 2) + 2;
                        Holder<Biome> biome = biomeSource.getNoiseBiome(qx, 16, qz, sampler);
                        colors[gz * size + gx] = biomeToMapColor(biome);
                    }
                }
                return colors;
            }, Util.backgroundExecutor()).thenAccept(colors -> {
                if (!player.hasDisconnected()) {
                    context.server().execute(() ->
                            ServerPlayNetworking.send(player, new SyncChunkBiomesPayload(ccx, ccz, step, size, colors))
                    );
                }
            });
        });
    }
}