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

import java.util.Map;
import java.util.LinkedHashMap;


import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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
            String jurisName,
            List<String> selectedCountyIds,
            int autoWarnGenMode,
            List<String> suppressedCountyIds,
            List<BroadcasterAwipsData.BoundTerminal> terminals
    ) implements CustomPacketPayload {
        public static final Type<SyncBroadcasterAwipsPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("sync_broadcaster_awips"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SyncBroadcasterAwipsPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.pos);
                            buf.writeBoolean(p.spcMode);
                            buf.writeBoolean(p.canToggleSpc);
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
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            boolean spcMode = buf.readBoolean();
                            boolean canToggleSpc = buf.readBoolean();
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
                            return new SyncBroadcasterAwipsPayload(
                                    pos, spcMode, canToggleSpc, jurisName, countyIds, autoWarnGenMode, suppressedIds, list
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

        ServerPlayNetworking.send(player, new SyncWorldCanvasPayload(
                WorldCanvasData.getCountiesSnapshot(),
                WorldCanvasData.getTownsSnapshot()
        ));
        boolean canToggleSpc = BroadcasterAwipsData.hasSpcRole(player.getUUID());
        if (pos != null && !pos.equals(BlockPos.ZERO)) {
            BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(pos);
            String effectiveName = BroadcasterAwipsData.getEffectiveBroadcasterName(pos);
            ServerPlayNetworking.send(player, new SyncBroadcasterAwipsPayload(
                    pos,
                    cfg.spcMode,
                    canToggleSpc,
                    effectiveName,
                    List.copyOf(cfg.selectedCountyIds),
                    cfg.autoWarnGenMode,
                    suppressedCounties,
                    List.copyOf(cfg.terminals)
            ));
        } else {
            ServerPlayNetworking.send(player, new SyncBroadcasterAwipsPayload(
                    BlockPos.ZERO,
                    false,
                    canToggleSpc,
                    "",
                    List.of(),
                    BroadcasterAwipsData.AUTO_WARN_ON,
                    suppressedCounties,
                    List.of()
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

    private static double[][] clipPolygonToJurisdiction(double[] polyXs, double[] polyZs, Collection<String> allowedCountyIds) {
        if (polyXs == null || polyZs == null || allowedCountyIds == null || allowedCountyIds.isEmpty()) {
            return null;
        }

        List<WorldCanvasData.County> allowedCounties = new ArrayList<>();
        Set<String> allowed = new HashSet<>(allowedCountyIds);
        for (WorldCanvasData.County c : WorldCanvasData.getCountiesSnapshot()) {
            if (allowed.contains(c.id) && c.vertices.size() >= 3) {
                allowedCounties.add(c);
            }
        }
        if (allowedCounties.isEmpty()) return null;

        double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        int valid = 0;
        for (int i = 0; i < Math.min(polyXs.length, polyZs.length); i++) {
            if (Double.isNaN(polyXs[i]) || Double.isNaN(polyZs[i])) continue;
            minX = Math.min(minX, polyXs[i]);
            maxX = Math.max(maxX, polyXs[i]);
            minZ = Math.min(minZ, polyZs[i]);
            maxZ = Math.max(maxZ, polyZs[i]);
            valid++;
        }
        if (valid < 3) return null;

        int gridRes = 128;
        double pad = Math.max(maxX - minX, maxZ - minZ) * 0.05 + 8.0;
        minX -= pad; maxX += pad;
        minZ -= pad; maxZ += pad;
        double stepX = (maxX - minX) / gridRes;
        double stepZ = (maxZ - minZ) / gridRes;

        boolean[][] inside = new boolean[gridRes + 1][gridRes + 1];
        boolean anyInside = false;
        for (int gz = 0; gz <= gridRes; gz++) {
            double wz = minZ + gz * stepZ;
            for (int gx = 0; gx <= gridRes; gx++) {
                double wx = minX + gx * stepX;
                if (ServerActiveWarnings.isPointInPolygon(wx, wz, polyXs, polyZs)
                        && ServerActiveWarnings.isInsideAllowedCounties(wx, wz, allowedCountyIds)) {
                    inside[gz][gx] = true;
                    anyInside = true;
                }
            }
        }
        if (!anyInside) return null;

        List<double[]> segs = new ArrayList<>();
        for (int gz = 0; gz < gridRes; gz++) {
            double z0 = minZ + gz * stepZ;
            double z1 = z0 + stepZ;
            double zm = (z0 + z1) * 0.5;
            for (int gx = 0; gx < gridRes; gx++) {
                double x0 = minX + gx * stepX;
                double x1 = x0 + stepX;
                double xm = (x0 + x1) * 0.5;

                int mask = (inside[gz][gx] ? 1 : 0)
                        | (inside[gz][gx + 1] ? 2 : 0)
                        | (inside[gz + 1][gx + 1] ? 4 : 0)
                        | (inside[gz + 1][gx] ? 8 : 0);

                switch (mask) {
                    case 1, 14 -> segs.add(new double[]{x0, zm, xm, z0});
                    case 2, 13 -> segs.add(new double[]{xm, z0, x1, zm});
                    case 3, 12 -> segs.add(new double[]{x0, zm, x1, zm});
                    case 4, 11 -> segs.add(new double[]{x1, zm, xm, z1});
                    case 5     -> { segs.add(new double[]{x0, zm, xm, z0}); segs.add(new double[]{x1, zm, xm, z1}); }
                    case 6, 9  -> segs.add(new double[]{xm, z0, xm, z1});
                    case 7, 8  -> segs.add(new double[]{x0, zm, xm, z1});
                    case 10    -> { segs.add(new double[]{xm, z0, x1, zm}); segs.add(new double[]{x0, zm, xm, z1}); }
                }
            }
        }
        if (segs.isEmpty()) return null;

        boolean[] used = new boolean[segs.size()];
        List<List<double[]>> loops = new ArrayList<>();
        double eps = Math.min(stepX, stepZ) * 0.25;

        for (int startIdx = 0; startIdx < segs.size(); startIdx++) {
            if (used[startIdx]) continue;
            used[startIdx] = true;
            double[] first = segs.get(startIdx);
            List<double[]> loop = new ArrayList<>();
            loop.add(new double[]{first[0], first[1]});
            double curX = first[2], curZ = first[3];
            loop.add(new double[]{curX, curZ});

            boolean extended = true;
            while (extended) {
                extended = false;
                for (int j = 0; j < segs.size(); j++) {
                    if (used[j]) continue;
                    double[] s = segs.get(j);
                    if (Math.hypot(s[0] - curX, s[1] - curZ) <= eps) {
                        used[j] = true;
                        curX = s[2]; curZ = s[3];
                        loop.add(new double[]{curX, curZ});
                        extended = true;
                        break;
                    } else if (Math.hypot(s[2] - curX, s[3] - curZ) <= eps) {
                        used[j] = true;
                        curX = s[0]; curZ = s[1];
                        loop.add(new double[]{curX, curZ});
                        extended = true;
                        break;
                    }
                }
            }
            if (loop.size() >= 4) {
                loop.remove(loop.size() - 1);
                List<double[]> simplified = simplifyLoopServer(loop, Math.max(stepX, stepZ) * 1.1, 20);
                if (simplified.size() >= 3) {
                    loops.add(simplified);
                }
            }
        }

        if (loops.isEmpty()) return null;

        List<Double> outX = new ArrayList<>();
        List<Double> outZ = new ArrayList<>();
        for (List<double[]> loop : loops) {
            if (!outX.isEmpty()) {
                outX.add(Double.NaN);
                outZ.add(Double.NaN);
            }
            for (double[] pt : loop) {
                outX.add(pt[0]);
                outZ.add(pt[1]);
            }
        }

        double[] finalXs = new double[outX.size()];
        double[] finalZs = new double[outZ.size()];
        for (int i = 0; i < outX.size(); i++) {
            finalXs[i] = outX.get(i);
            finalZs[i] = outZ.get(i);
        }
        return new double[][]{finalXs, finalZs};
    }

    private static List<double[]> simplifyLoopServer(List<double[]> pts, double epsilon, int maxVerts) {
        List<double[]> res = new ArrayList<>(pts);
        for (int i = res.size() - 1; i >= 0 && res.size() > 3; i--) {
            double[] curr = res.get(i);
            double[] next = res.get((i + 1) % res.size());
            if (Math.hypot(curr[0] - next[0], curr[1] - next[1]) < epsilon) {
                res.remove(i);
            }
        }
        while (res.size() > maxVerts && res.size() > 3) {
            int minIdx = 0;
            double minArea = Double.POSITIVE_INFINITY;
            int n = res.size();
            for (int i = 0; i < n; i++) {
                double[] prev = res.get((i - 1 + n) % n);
                double[] curr = res.get(i);
                double[] next = res.get((i + 1) % n);
                double area = Math.abs((prev[0] - next[0]) * (curr[1] - prev[1])
                        - (prev[0] - curr[0]) * (next[1] - prev[1])) * 0.5;
                if (area < minArea) {
                    minArea = area;
                    minIdx = i;
                }
            }
            res.remove(minIdx);
        }
        return res;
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
        PayloadTypeRegistry.playC2S().register(CancelWarningPayload.TYPE, CancelWarningPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SaveConfigPayload.TYPE, SaveConfigPayload.CODEC);

        PayloadTypeRegistry.playS2C().register(SyncBroadcasterAwipsPayload.TYPE, SyncBroadcasterAwipsPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenWorldCanvasPayload.TYPE, OpenWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncChunkBiomesPayload.TYPE, SyncChunkBiomesPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncWorldCanvasPayload.TYPE, SyncWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastIssuedWarningPayload.TYPE, BroadcastIssuedWarningPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastCancelledWarningPayload.TYPE, BroadcastCancelledWarningPayload.CODEC);

        PayloadTypeRegistry.playS2C().register(OpenConfigScreenPayload.TYPE, OpenConfigScreenPayload.CODEC);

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
                if (payload.actionType() == 0) {
                    BroadcasterAwipsData.updateJurisSettings(
                            player.level(),
                            payload.pos(),
                            payload.jurisName(),
                            payload.selectedCountyIds(),
                            payload.autoWarnGenMode()
                    );
                } else if (payload.actionType() == 1) {
                    BroadcasterAwipsData.toggleTerminalPermissionMode(payload.pos(), payload.terminalIndex());
                } else if (payload.actionType() == 2) {
                    BroadcasterAwipsData.unbindTerminal(player.level(), payload.pos(), payload.terminalIndex());
                } else if (payload.actionType() == 3) {
                    if (!BroadcasterAwipsData.hasSpcRole(player.getUUID())) {
                        player.sendSystemMessage(Component.literal(
                                "§c[AWIPS] You do not have the SPC role required to change broadcaster mode."
                        ));
                        sendSyncToPlayer(player, payload.pos());
                        return;
                    }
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

                    double[][] clippedPoly = clipPolygonToJurisdiction(payload.polyXs(), payload.polyYs(), cfg.selectedCountyIds);
                    if (clippedPoly == null || clippedPoly[0].length < 3) {
                        sender.sendSystemMessage(Component.literal(
                                "§c[AWIPS] Warning polygon is completely outside " + cfg.jurisName + "'s jurisdiction."
                        ));
                        return;
                    }
                    finalPolyXs = clippedPoly[0];
                    finalPolyYs = clippedPoly[1];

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

                String upperWarningText = payload.warningText() != null
                        ? payload.warningText().toUpperCase(Locale.ROOT)
                        : "";

                String title = switch (payload.productType()) {
                    case 0 -> switch (payload.wfAlertCode()) {
                        case 3 -> "§4§lTORNADO EMERGENCY";
                        case 2 -> "§c§lPDS TORNADO WARNING";
                        case 0 -> "§c§lTORNADO WARNING (LANDSPOUT)";
                        default -> "§c§lTORNADO WARNING";
                    };
                    case 1 -> {
                        if (upperWarningText.contains("THUNDERSTORM DAMAGE THREAT...DESTRUCTIVE")
                                || upperWarningText.contains("* DESTRUCTIVE SEVERE THUNDERSTORM WARNING")) {
                            yield "§c§lDESTRUCTIVE SEVERE THUNDERSTORM WARNING";
                        } else if (upperWarningText.contains("THUNDERSTORM DAMAGE THREAT...CONSIDERABLE")
                                || upperWarningText.contains("* CONSIDERABLE SEVERE THUNDERSTORM WARNING")) {
                            yield "§6§lCONSIDERABLE SEVERE THUNDERSTORM WARNING";
                        } else {
                            yield "§6§lSEVERE THUNDERSTORM WARNING";
                        }
                    }
                    case 2 -> "§e§lSPECIAL WEATHER STATEMENT";
                    case 3 -> "§2§lFLASH FLOOD WARNING";
                    case 10 -> payload.wfAlertCode() == 2
                            ? "§d§lPDS TORNADO WATCH"
                            : "§c§lTORNADO WATCH";
                    case 11 -> payload.wfAlertCode() == 2
                            ? "§6§lPDS SEVERE THUNDERSTORM WATCH"
                            : "§e§lSEVERE THUNDERSTORM WATCH";
                    case 12 -> "§a§lFLASH FLOOD WATCH";
                    default -> "§b§lNWS WEATHER BULLETIN";
                };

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