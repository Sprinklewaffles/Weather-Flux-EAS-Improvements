package com.cave.acp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.weatherflux.block.EasRadioBlockEntity;
import com.weatherflux.block.SirenBlockEntity;
import com.weatherflux.registry.ModSounds;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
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

    private static final class PersistedWarning {
        String id;
        String issuedBy;
        String jurisName;
        List<String> allowedCountyIds;
        int productType;
        int subType;
        String warningText;
        double[] polyXs;
        double[] polyZs;
        long issuedAtMs;
        long expiresAtMs;
    }

    private static final class PersistedRoot {
        List<PersistedWarning> warnings = new ArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<ActiveWarning> ACTIVE = new ArrayList<>();
    private static boolean loaded = false;
    private static Path activeWorldDir = null;

    public static synchronized void bindServer(MinecraftServer server) {
        ACTIVE.clear();
        loaded = false;
        activeWorldDir = server != null
                ? server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("awipscaveplugin")
                : null;
        ensureLoaded();
    }

    public static synchronized void unbindServer() {
        if (loaded && activeWorldDir != null) {
            save();
        }
        ACTIVE.clear();
        loaded = false;
        activeWorldDir = null;
    }

    private static Path getSavePath() {
        if (activeWorldDir != null) {
            return activeWorldDir.resolve("active_warnings.json");
        }
        return FabricLoader.getInstance()
                .getConfigDir()
                .resolve("awipscaveplugin_active_warnings.json");
    }

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        ACTIVE.clear();
        Path savePath = getSavePath();
        if (!Files.exists(savePath)) return;

        long now = System.currentTimeMillis();
        boolean pruned = false;
        try (Reader reader = Files.newBufferedReader(savePath)) {
            PersistedRoot root = GSON.fromJson(reader, PersistedRoot.class);
            if (root != null && root.warnings != null) {
                for (PersistedWarning pw : root.warnings) {
                    if (pw == null || pw.expiresAtMs <= now) {
                        pruned = true;
                        continue;
                    }
                    if (pw.polyXs == null || pw.polyZs == null || pw.polyXs.length < 3 || pw.polyZs.length < 3) {
                        continue;
                    }
                    ACTIVE.add(new ActiveWarning(
                            pw.id != null ? pw.id : UUID.randomUUID().toString(),
                            pw.issuedBy != null ? pw.issuedBy : "Unknown",
                            pw.jurisName != null ? pw.jurisName : "Local NWS Office",
                            pw.allowedCountyIds != null ? List.copyOf(pw.allowedCountyIds) : List.of(),
                            pw.productType,
                            pw.subType,
                            pw.warningText != null ? pw.warningText : "",
                            pw.polyXs.clone(),
                            pw.polyZs.clone(),
                            pw.issuedAtMs,
                            pw.expiresAtMs
                    ));
                }
            }
        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error("Failed to load persisted manual warnings", e);
        }
        if (pruned) {
            save();
        }
    }

    private static synchronized void save() {
        try {
            Path savePath = getSavePath();
            Files.createDirectories(savePath.getParent());
            PersistedRoot root = new PersistedRoot();
            for (ActiveWarning w : ACTIVE) {
                PersistedWarning pw = new PersistedWarning();
                pw.id = w.id();
                pw.issuedBy = w.issuedBy();
                pw.jurisName = w.jurisName();
                pw.allowedCountyIds = new ArrayList<>(w.allowedCountyIds());
                pw.productType = w.productType();
                pw.subType = w.subType();
                pw.warningText = w.warningText();
                pw.polyXs = w.polyXs().clone();
                pw.polyZs = w.polyZs().clone();
                pw.issuedAtMs = w.issuedAtMs();
                pw.expiresAtMs = w.expiresAtMs();
                root.warnings.add(pw);
            }
            try (Writer writer = Files.newBufferedWriter(savePath)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error("Failed to save persisted manual warnings", e);
        }
    }

    public static synchronized List<ActiveWarning> getActiveWarningsSnapshot() {
        ensureLoaded();
        cleanupExpired();
        return new ArrayList<>(ACTIVE);
    }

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
        ensureLoaded();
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
        save();
        return w;
    }

    public static synchronized ActiveWarning updateWarning(
            String warningId,
            String updatedBy,
            Collection<String> allowedCountyIds,
            int productType,
            int subType,
            String warningText,
            double[] polyXs,
            double[] polyZs
    ) {
        ensureLoaded();
        cleanupExpired();
        if (warningId == null) return null;
        for (int i = 0; i < ACTIVE.size(); i++) {
            ActiveWarning old = ACTIVE.get(i);
            if (warningId.equals(old.id())) {
                ActiveWarning updated = new ActiveWarning(
                        old.id(),
                        updatedBy != null ? updatedBy : old.issuedBy(),
                        old.jurisName(),
                        allowedCountyIds != null ? List.copyOf(allowedCountyIds) : old.allowedCountyIds(),
                        productType,
                        subType,
                        warningText,
                        polyXs.clone(),
                        polyZs.clone(),
                        System.currentTimeMillis(),
                        old.expiresAtMs()
                );
                ACTIVE.set(i, updated);
                save();
                return updated;
            }
        }
        return null;
    }

    public static boolean isAutoWarnGenAllowedAt(MinecraftServer server, double x, double z) {
        Set<String> suppressedCounties = BroadcasterAwipsData.getSuppressedCountyIds(server);
        if (suppressedCounties.isEmpty()) {
            return true;
        }
        return !isInsideAllowedCounties(x, z, suppressedCounties);
    }

    public static void triggerRadiosImmediately(ServerLevel level, ActiveWarning warning) {
        if (level == null || warning == null || warning.productType() == 16) return;

        double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < warning.polyXs().length; i++) {
            double wx = warning.polyXs()[i];
            double wz = warning.polyZs()[i];
            if (Double.isNaN(wx) || Double.isNaN(wz)) continue;
            minX = Math.min(minX, wx);
            maxX = Math.max(maxX, wx);
            minZ = Math.min(minZ, wz);
            maxZ = Math.max(maxZ, wz);
        }
        if (minX > maxX || minZ > maxZ) return;

        int minChunkX = ((int) Math.floor(minX)) >> 4;
        int maxChunkX = ((int) Math.floor(maxX)) >> 4;
        int minChunkZ = ((int) Math.floor(minZ)) >> 4;
        int maxChunkZ = ((int) Math.floor(maxZ)) >> 4;

        SoundEvent sound = pickEasSound(warning.productType(), warning.subType());

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                chunk.getBlockEntities().forEach((pos, be) -> {
                    if (be instanceof EasRadioBlockEntity && sound != null) {
                        if (isCoveredByWarning(pos.getX() + 0.5, pos.getZ() + 0.5, warning)) {
                            playToneOnRadio(level, pos, sound);
                        }
                    } else if (be instanceof SirenBlockEntity siren) {
                        double sx = pos.getX() + 0.5;
                        double sz = pos.getZ() + 0.5;
                        if (isCoveredByWarning(sx, sz, warning) && warningMatchesSirenTriggers(warning, siren.triggers())) {
                            resetSirenCooldown(siren);
                            siren.serverTick(level, pos);
                        }
                    }
                });
            }
        }
    }

    private static void resetSirenCooldown(SirenBlockEntity siren) {
        try {
            Field cooldownField = SirenBlockEntity.class.getDeclaredField("cooldown");
            cooldownField.setAccessible(true);
            cooldownField.setInt(siren, 0);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    public static synchronized boolean shouldTriggerSirenAt(double x, double z, int triggers) {
        ensureLoaded();
        cleanupExpired();
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            ActiveWarning w = ACTIVE.get(i);
            if (!isCoveredByWarning(x, z, w)) {
                continue;
            }
            if (warningMatchesSirenTriggers(w, triggers)) {
                return true;
            }
        }
        return false;
    }

    private static boolean warningMatchesSirenTriggers(ActiveWarning w, int triggers) {
        if ((triggers & SirenBlockEntity.T_TORNADO_WARNING) != 0 && w.productType() == 0) {
            return true;
        }

        if ((triggers & SirenBlockEntity.T_WIND) != 0 && w.productType() == 1) {
            String upper = w.warningText() != null ? w.warningText().toUpperCase(Locale.ROOT) : "";
            if (upper.contains("THUNDERSTORM DAMAGE THREAT...DESTRUCTIVE")
                    || upper.contains("* DESTRUCTIVE SEVERE THUNDERSTORM WARNING")) {
                return true;
            }
        }

        return false;
    }

    public static boolean isCoveredByWarning(double x, double z, ActiveWarning w) {
        if (!isPointInPolygon(x, z, w.polyXs(), w.polyZs())) {
            return false;
        }
        if (w.productType() == 16) {
            return true;
        }
        if (w.productType() == 14 || w.productType() == 15) {
            return !isInsideAnyCounty(x, z);
        }
        return isInsideAllowedCounties(x, z, w.allowedCountyIds());
    }

    public static boolean isInsideAnyCounty(double x, double z) {
        for (WorldCanvasData.County county : WorldCanvasData.getCountiesSnapshot()) {
            if (county.vertices.size() < 3) {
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
        ensureLoaded();
        long now = System.currentTimeMillis();
        boolean changed = false;
        Iterator<ActiveWarning> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (it.next().expiresAtMs() <= now) {
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            save();
        }
    }

    public static synchronized ActiveWarning getWarningAt(double x, double z) {
        ensureLoaded();
        cleanupExpired();
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            ActiveWarning w = ACTIVE.get(i);
            if (w.productType() != 16 && isCoveredByWarning(x, z, w)) {
                return w;
            }
        }
        return null;
    }

    public static synchronized ActiveWarning getWarningById(String id) {
        ensureLoaded();
        cleanupExpired();
        if (id == null) return null;
        for (ActiveWarning w : ACTIVE) {
            if (id.equals(w.id())) {
                return w;
            }
        }
        return null;
    }

    public static synchronized ActiveWarning cancelWarningById(String id) {
        ensureLoaded();
        if (id == null) return null;
        Iterator<ActiveWarning> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveWarning w = it.next();
            if (id.equals(w.id())) {
                it.remove();
                save();
                return w;
            }
        }
        return null;
    }

    public static boolean isPointInPolygon(double px, double pz, double[] polyXs, double[] polyZs) {
        if (polyXs == null || polyZs == null) return false;
        int total = Math.min(polyXs.length, polyZs.length);
        if (total < 3) return false;

        int segStart = 0;
        while (segStart < total) {
            int segEnd = segStart;
            while (segEnd < total && !Double.isNaN(polyXs[segEnd]) && !Double.isNaN(polyZs[segEnd])) {
                segEnd++;
            }
            int n = segEnd - segStart;
            if (n >= 3) {
                boolean inside = false;
                for (int i = 0, j = n - 1; i < n; j = i++) {
                    double xi = polyXs[segStart + i], zi = polyZs[segStart + i];
                    double xj = polyXs[segStart + j], zj = polyZs[segStart + j];
                    if (((zi > pz) != (zj > pz)) && (px < (xj - xi) * (pz - zi) / (zj - zi) + xi)) {
                        inside = !inside;
                    }
                }
                if (inside) return true;
            }
            segStart = segEnd + 1;
        }
        return false;
    }
}