package com.cave.acp;

import com.weatherflux.block.EasRadioBlockEntity;
import com.weatherflux.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ServerActiveWarnings {

    public record ActiveWarning(
            String id,
            String issuedBy,
            String jurisName,
            List<String> allowedCountyIds,
            int productType,
            int subType,
            String warningText,
            double[] polyXs,
            double[] polyZs,
            long issuedAtMs,
            long expiresAtMs
    ) {}

    private static final List<ActiveWarning> ACTIVE = new ArrayList<>();

    public static synchronized ActiveWarning addWarning(
            String issuedBy,
            String jurisName,
            Collection<String> allowedCountyIds,
            int productType,
            int subType,
            int durationMinutes,
            String warningText,
            double[] polyXs,
            double[] polyZs
    ) {
        cleanupExpired();
        long now = System.currentTimeMillis();
        long durationMs = Math.max(1, durationMinutes) * 60_000L;
        ActiveWarning w = new ActiveWarning(
                UUID.randomUUID().toString(),
                issuedBy,
                jurisName,
                allowedCountyIds != null ? List.copyOf(allowedCountyIds) : List.of(),
                productType,
                subType,
                warningText,
                polyXs.clone(),
                polyZs.clone(),
                now,
                now + durationMs
        );
        ACTIVE.add(w);
        return w;
    }

    public static void triggerRadiosImmediately(ServerLevel level, ActiveWarning warning) {
        if (level == null || warning == null) return;

        double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < warning.polyXs().length; i++) {
            minX = Math.min(minX, warning.polyXs()[i]);
            maxX = Math.max(maxX, warning.polyXs()[i]);
            minZ = Math.min(minZ, warning.polyZs()[i]);
            maxZ = Math.max(maxZ, warning.polyZs()[i]);
        }

        int minChunkX = ((int) Math.floor(minX)) >> 4;
        int maxChunkX = ((int) Math.floor(maxX)) >> 4;
        int minChunkZ = ((int) Math.floor(minZ)) >> 4;
        int maxChunkZ = ((int) Math.floor(maxZ)) >> 4;

        SoundEvent sound = pickEasSound(warning.productType(), warning.subType());
        if (sound == null) return;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                chunk.getBlockEntities().forEach((pos, be) -> {
                    if (be instanceof EasRadioBlockEntity) {
                        if (isCoveredByWarning(pos.getX() + 0.5, pos.getZ() + 0.5, warning)) {
                            playToneOnRadio(level, pos, sound);
                        }
                    }
                });
            }
        }
    }

    public static boolean isCoveredByWarning(double x, double z, ActiveWarning w) {
        if (!isPointInPolygon(x, z, w.polyXs(), w.polyZs())) {
            return false;
        }
        return isInsideAllowedCounties(x, z, w.allowedCountyIds());
    }

    public static boolean isInsideAllowedCounties(double x, double z, Collection<String> allowedCountyIds) {
        if (allowedCountyIds == null || allowedCountyIds.isEmpty()) {
            return false;
        }
        Set<String> allowed = new HashSet<>(allowedCountyIds);
        for (WorldCanvasData.County county : WorldCanvasData.getCountiesSnapshot()) {
            if (!allowed.contains(county.id) || county.vertices.size() < 3) {
                continue;
            }
            int n = county.vertices.size();
            double[] cxs = new double[n];
            double[] czs = new double[n];
            for (int i = 0; i < n; i++) {
                cxs[i] = county.vertices.get(i).x();
                czs[i] = county.vertices.get(i).z();
            }
            if (isPointInPolygon(x, z, cxs, czs)) {
                return true;
            }
        }
        return false;
    }

    public static void playToneOnRadio(ServerLevel level, BlockPos pos, SoundEvent sound) {
        ClientboundStopSoundPacket stopPacket = new ClientboundStopSoundPacket(null, SoundSource.BLOCKS);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0 * 64.0) {
                player.connection.send(stopPacket);
            }
        }
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 4.0F, 1.0F);
    }

    public static SoundEvent pickEasSound(int productType, int subType) {
        return ModSounds.EAS_BROADCASTER.get();
    }

    public static synchronized void cleanupExpired() {
        long now = System.currentTimeMillis();
        Iterator<ActiveWarning> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (it.next().expiresAtMs() <= now) {
                it.remove();
            }
        }
    }

    public static synchronized ActiveWarning getWarningAt(double x, double z) {
        cleanupExpired();
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            ActiveWarning w = ACTIVE.get(i);
            if (isCoveredByWarning(x, z, w)) {
                return w;
            }
        }
        return null;
    }

    public static boolean isPointInPolygon(double px, double pz, double[] polyXs, double[] polyZs) {
        if (polyXs == null || polyZs == null) return false;
        int n = Math.min(polyXs.length, polyZs.length);
        if (n < 3) return false;

        boolean inside = false;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = polyXs[i], zi = polyZs[i];
            double xj = polyXs[j], zj = polyZs[j];
            if (((zi > pz) != (zj > pz)) && (px < (xj - xi) * (pz - zi) / (zj - zi) + xi)) {
                inside = !inside;
            }
        }
        return inside;
    }
}