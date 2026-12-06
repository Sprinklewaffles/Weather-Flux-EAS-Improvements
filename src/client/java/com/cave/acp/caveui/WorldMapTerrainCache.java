package com.cave.acp.caveui;

import com.cave.acp.WorldCanvasData;
import com.cave.acp.network.BroadcasterAwipsNetwork.RequestChunkBiomesPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.SyncChunkBiomesPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldMapTerrainCache {

    private static final Map<Long, Integer> UNIFIED_CHUNK_CACHE = new ConcurrentHashMap<>();
    private static final List<WorldCanvasData.County> CLIENT_COUNTIES = new ArrayList<>();
    private static final List<WorldCanvasData.Town> CLIENT_TOWNS = new ArrayList<>();

    private static long lastRequestTimeMs = 0L;
    private static int lastReqChunkX = Integer.MIN_VALUE;
    private static int lastReqChunkZ = Integer.MIN_VALUE;
    private static volatile int revision = 0;

    public static int getRevision() {
        return revision;
    }

    private static String clientJurisName = "OVERWORLD WFO";
    private static boolean clientJurisSynced = false;
    private static final Set<String> CLIENT_JURIS_COUNTY_IDS = new HashSet<>();

    public static synchronized boolean isPointInAssignedCounties(double x, double z, Collection<String> countyIds) {
        if (countyIds == null || countyIds.isEmpty()) return false;
        for (WorldCanvasData.County county : CLIENT_COUNTIES) {
            if (!countyIds.contains(county.id) || county.vertices.size() < 3) continue;
            boolean inside = false;
            int n = county.vertices.size();
            for (int i = 0, j = n - 1; i < n; j = i++) {
                double xi = county.vertices.get(i).x();
                double zi = county.vertices.get(i).z();
                double xj = county.vertices.get(j).x();
                double zj = county.vertices.get(j).z();
                if (((zi > z) != (zj > z)) && (x < (xj - xi) * (z - zi) / (zj - zi) + xi)) {
                    inside = !inside;
                }
            }
            if (inside) return true;
        }
        return false;
    }

    public static synchronized void applyBroadcasterJurisdiction(String jurisName, List<String> selectedCountyIds) {
        clientJurisName = (jurisName != null && !jurisName.isBlank()) ? jurisName : "OVERWORLD WFO";
        CLIENT_JURIS_COUNTY_IDS.clear();
        if (selectedCountyIds != null) {
            CLIENT_JURIS_COUNTY_IDS.addAll(selectedCountyIds);
        }
        clientJurisSynced = true;
    }

    public static synchronized String getClientJurisName() {
        return clientJurisName;
    }

    public static synchronized List<WorldCanvasData.County> getJurisdictionalCounties() {
        if (!clientJurisSynced) {
            return List.copyOf(CLIENT_COUNTIES);
        }
        List<WorldCanvasData.County> result = new ArrayList<>();
        for (WorldCanvasData.County c : CLIENT_COUNTIES) {
            if (CLIENT_JURIS_COUNTY_IDS.contains(c.id)) {
                result.add(c);
            }
        }
        return result;
    }

    public static synchronized void applySyncedCanvas(List<WorldCanvasData.County> counties, List<WorldCanvasData.Town> towns) {
        CLIENT_COUNTIES.clear();
        for (WorldCanvasData.County c : counties) {
            WorldCanvasData.County copy = new WorldCanvasData.County(c.id, c.name, c.sameCode, c.color);
            copy.vertices.addAll(c.vertices);
            CLIENT_COUNTIES.add(copy);
        }
        CLIENT_TOWNS.clear();
        for (WorldCanvasData.Town t : towns) {
            WorldCanvasData.Town copy = new WorldCanvasData.Town(t.id, t.name, t.color);
            copy.vertices.addAll(t.vertices);
            CLIENT_TOWNS.add(copy);
        }
    }

    public static synchronized List<WorldCanvasData.County> getClientCounties() {
        return List.copyOf(CLIENT_COUNTIES);
    }

    public static synchronized List<WorldCanvasData.Town> getClientTowns() {
        return List.copyOf(CLIENT_TOWNS);
    }

    public static void applyBiomeGrid(SyncChunkBiomesPayload payload) {
        int size = payload.gridSize();
        int step = payload.chunkStep();
        int half = size / 2;
        int[] colors = payload.colors();

        if (UNIFIED_CHUNK_CACHE.size() > 5_000_000) {
            UNIFIED_CHUNK_CACHE.clear();
        }

        for (int gz = 0; gz < size; gz++) {
            int cz = payload.centerChunkZ() + (gz - half) * step;
            for (int gx = 0; gx < size; gx++) {
                int idx = gz * size + gx;
                if (idx >= colors.length) break;
                int cx = payload.centerChunkX() + (gx - half) * step;
                for (int dz = 0; dz < step; dz++) {
                    for (int dx = 0; dx < step; dx++) {
                        UNIFIED_CHUNK_CACHE.put(ChunkPos.asLong(cx + dx, cz + dz), colors[idx]);
                    }
                }
            }
        }
        revision++;
    }

    public static void requestFixedRegionIfNeeded(int anchorChunkX, int anchorChunkZ) {
        long now = System.currentTimeMillis();
        int snappedX = anchorChunkX & ~127;
        int snappedZ = anchorChunkZ & ~127;

        boolean needsFetch = snappedX != lastReqChunkX || snappedZ != lastReqChunkZ;
        if (needsFetch && (now - lastRequestTimeMs) > 250L) {
            lastRequestTimeMs = now;
            lastReqChunkX = snappedX;
            lastReqChunkZ = snappedZ;
            ClientPlayNetworking.send(new RequestChunkBiomesPayload(snappedX, snappedZ, 4, 128));
        }
    }

    public static int getChunkColor(int chunkX, int chunkZ) {
        Integer color = UNIFIED_CHUNK_CACHE.get(ChunkPos.asLong(chunkX, chunkZ));
        return color != null ? color : 0xFF14181E;
    }

    public static synchronized void clear() {
        UNIFIED_CHUNK_CACHE.clear();
        CLIENT_COUNTIES.clear();
        CLIENT_TOWNS.clear();
        CLIENT_JURIS_COUNTY_IDS.clear();
        clientJurisName = "OVERWORLD WFO";
        clientJurisSynced = false;
        lastRequestTimeMs = 0L;
        lastReqChunkX = Integer.MIN_VALUE;
        lastReqChunkZ = Integer.MIN_VALUE;
        revision++;
    }
}