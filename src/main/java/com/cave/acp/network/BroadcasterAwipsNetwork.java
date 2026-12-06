package com.cave.acp.network;

import com.cave.acp.AwipsCavePlugin;
import com.cave.acp.BroadcasterAwipsData;
import com.cave.acp.ServerActiveWarnings;
import com.cave.acp.WorldCanvasData;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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
import java.util.List;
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
            String jurisName,
            List<String> selectedCountyIds,
            boolean autoWarnGen,
            List<BroadcasterAwipsData.BoundTerminal> terminals
    ) implements CustomPacketPayload {
        public static final Type<SyncBroadcasterAwipsPayload> TYPE =
                new Type<>(AwipsCavePlugin.id("sync_broadcaster_awips"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SyncBroadcasterAwipsPayload> CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeBlockPos(p.pos);
                            buf.writeUtf(p.jurisName);
                            buf.writeInt(p.selectedCountyIds.size());
                            for (String id : p.selectedCountyIds) {
                                buf.writeUtf(id);
                            }
                            buf.writeBoolean(p.autoWarnGen);
                            buf.writeInt(p.terminals.size());
                            for (BroadcasterAwipsData.BoundTerminal t : p.terminals) {
                                buf.writeUUID(t.playerUuid());
                                buf.writeUtf(t.playerName());
                                buf.writeBoolean(t.laptopPos() != null);
                                if (t.laptopPos() != null) {
                                    buf.writeBlockPos(t.laptopPos());
                                }
                                buf.writeBoolean(t.canIssueWarnings());
                                buf.writeBoolean(t.receiveLiveRadar());
                            }
                        },
                        buf -> {
                            BlockPos pos = buf.readBlockPos();
                            String jurisName = buf.readUtf();
                            int countyCount = buf.readInt();
                            List<String> countyIds = new ArrayList<>(countyCount);
                            for (int i = 0; i < countyCount; i++) {
                                countyIds.add(buf.readUtf());
                            }
                            boolean autoWarnGen = buf.readBoolean();
                            int count = buf.readInt();
                            List<BroadcasterAwipsData.BoundTerminal> list = new ArrayList<>(count);
                            for (int i = 0; i < count; i++) {
                                UUID uuid = buf.readUUID();
                                String name = buf.readUtf();
                                BlockPos laptopPos = buf.readBoolean() ? buf.readBlockPos() : null;
                                boolean canWarn = buf.readBoolean();
                                boolean radar = buf.readBoolean();
                                list.add(new BroadcasterAwipsData.BoundTerminal(uuid, name, laptopPos, canWarn, radar));
                            }
                            return new SyncBroadcasterAwipsPayload(pos, jurisName, countyIds, autoWarnGen, list);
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
            boolean autoWarnGen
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
                            buf.writeBoolean(p.autoWarnGen);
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
                            boolean autoWarnGen = buf.readBoolean();
                            return new BroadcasterAwipsActionPayload(pos, actionType, terminalIndex, jurisName, countyIds, autoWarnGen);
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
            double[] polyYs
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
                            return new IssueWarningPayload(pos, code, prod, dur, text, xs, ys);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BroadcastIssuedWarningPayload(
            String issuedBy,
            String jurisName,
            int wfAlertCode,
            int productType,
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
                            buf.writeUtf(p.issuedBy);
                            buf.writeUtf(p.jurisName);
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
                        },
                        buf -> {
                            String by = buf.readUtf();
                            String juris = buf.readUtf();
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
                            return new BroadcastIssuedWarningPayload(by, juris, code, prod, dur, text, xs, ys);
                        }
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void sendSyncToPlayer(ServerPlayer player, BlockPos pos) {
        BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(pos);
        ServerPlayNetworking.send(player, new SyncWorldCanvasPayload(
                WorldCanvasData.getCountiesSnapshot(),
                WorldCanvasData.getTownsSnapshot()
        ));
        ServerPlayNetworking.send(player, new SyncBroadcasterAwipsPayload(
                pos,
                cfg.jurisName,
                List.copyOf(cfg.selectedCountyIds),
                cfg.autoWarnGen,
                List.copyOf(cfg.terminals)
        ));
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
        for (int i = 0; i < n; i++) {
            sumX += polyXs[i];
            sumZ += polyZs[i];
            if (ServerActiveWarnings.isInsideAllowedCounties(polyXs[i], polyZs[i], allowedCountyIds)) {
                return true;
            }
        }
        if (ServerActiveWarnings.isInsideAllowedCounties(sumX / n, sumZ / n, allowedCountyIds)) {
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
                    || upper.startsWith("* UNTIL")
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

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(RequestBroadcasterAwipsPayload.TYPE, RequestBroadcasterAwipsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BroadcasterAwipsActionPayload.TYPE, BroadcasterAwipsActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestChunkBiomesPayload.TYPE, RequestChunkBiomesPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SaveWorldCanvasPayload.TYPE, SaveWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(IssueWarningPayload.TYPE, IssueWarningPayload.CODEC);

        PayloadTypeRegistry.playS2C().register(SyncBroadcasterAwipsPayload.TYPE, SyncBroadcasterAwipsPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenWorldCanvasPayload.TYPE, OpenWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncChunkBiomesPayload.TYPE, SyncChunkBiomesPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncWorldCanvasPayload.TYPE, SyncWorldCanvasPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BroadcastIssuedWarningPayload.TYPE, BroadcastIssuedWarningPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestBroadcasterAwipsPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> sendSyncToPlayer(context.player(), payload.pos()));
        });

        ServerPlayNetworking.registerGlobalReceiver(BroadcasterAwipsActionPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer player = context.player();
                if (payload.actionType() == 0) {
                    BroadcasterAwipsData.updateJurisSettings(
                            payload.pos(),
                            payload.jurisName(),
                            payload.selectedCountyIds(),
                            payload.autoWarnGen()
                    );
                } else if (payload.actionType() == 1) {
                    BroadcasterAwipsData.toggleTerminalWarnPermission(payload.pos(), payload.terminalIndex());
                } else if (payload.actionType() == 2) {
                    BroadcasterAwipsData.unbindTerminal(player.level(), payload.pos(), payload.terminalIndex());
                }
                sendSyncToPlayer(player, payload.pos());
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
                if (!BroadcasterAwipsData.canPlayerIssueWarnings(targetPos, sender.getUUID())) {
                    sender.sendSystemMessage(Component.literal(
                            "§c[AWIPS] Your terminal is set to View-Only on this EAS Broadcaster."
                    ));
                    return;
                }

                BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(targetPos);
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

                ServerActiveWarnings.ActiveWarning created = ServerActiveWarnings.addWarning(
                        sender.getGameProfile().name(),
                        cfg.jurisName,
                        cfg.selectedCountyIds,
                        payload.productType(),
                        payload.wfAlertCode(),
                        payload.durationMinutes(),
                        payload.warningText(),
                        payload.polyXs(),
                        payload.polyYs()
                );

                ServerActiveWarnings.triggerRadiosImmediately(sender.level(), created);

                BroadcastIssuedWarningPayload broadcast = new BroadcastIssuedWarningPayload(
                        sender.getGameProfile().name(),
                        cfg.jurisName,
                        payload.wfAlertCode(),
                        payload.productType(),
                        payload.durationMinutes(),
                        payload.warningText(),
                        payload.polyXs(),
                        payload.polyYs()
                );

                String title = switch (payload.productType()) {
                    case 0 -> switch (payload.wfAlertCode()) {
                        case 3 -> "§4§lTORNADO EMERGENCY";
                        case 2 -> "§c§lPDS TORNADO WARNING";
                        case 0 -> "§c§lTORNADO WARNING (LANDSPOUT)";
                        default -> "§c§lTORNADO WARNING";
                    };
                    case 1 -> "§6§lSEVERE THUNDERSTORM WARNING";
                    case 2 -> "§e§lSPECIAL WEATHER STATEMENT";
                    case 3 -> "§2§lFLASH FLOOD WARNING";
                    default -> "§b§lNWS WEATHER BULLETIN";
                };

                List<String> keyLines = extractBriefWarningLines(payload.warningText());

                for (ServerPlayer online : context.server().getPlayerList().getPlayers()) {
                    ServerPlayNetworking.send(online, broadcast);

                    if (ServerActiveWarnings.isCoveredByWarning(online.getX(), online.getZ(), created)) {
                        online.sendSystemMessage(Component.literal("§8§m----------------------------------------"));
                        online.sendSystemMessage(Component.literal(
                                title + " §7(" + cfg.jurisName + " • " + payload.durationMinutes() + " min)"
                        ));
                        for (String line : keyLines) {
                            online.sendSystemMessage(Component.literal("§f" + line));
                        }
                        online.sendSystemMessage(Component.literal("§8§m----------------------------------------"));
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