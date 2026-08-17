package com.cave.acp.caveui;

import com.weatherflux.client.radar.RadarMode;
import com.weatherflux.client.radar.RadarField;
import com.weatherflux.client.radar.RadarWarnings;
import com.weatherflux.client.radar.CycloneWarnings;
import com.weatherflux.client.ClientWeatherState;
import com.weatherflux.config.WeatherConfig;
import com.weatherflux.network.CycloneSnapshot;
import com.weatherflux.weather.Atmosphere;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.List;

public final class CaveRadarRenderer {

    private int[] cache;
    private int cacheRadius;
    private int cacheCols;
    private int cacheRange;
    private long lastScan = Long.MIN_VALUE;
    private RadarMode cacheMode;
    private float zoom = 1.0f;

    public void render(GuiGraphics g,
                       int mapX, int mapY, int mapW, int mapH,
                       RadarMode mode,
                       boolean showWarnings) {

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !WeatherConfig.weatherIn((Level) mc.level)) return;

        // Center and radius based on map area, proportional to screen
        int cx = mapX + mapW / 2;
        int cy = mapY + mapH / 2;
        int radius = Math.min(mapW, mapH) / 2 - 20;

        int worldRange = Math.round(WeatherConfig.radarDefaultRange() * zoom);
        float scale = (float) radius / (float) worldRange;

        // Background for radar area
        g.fill(cx - radius, cy - radius, cx + radius, cy + radius, 0xCC000000);

        double px = mc.player != null ? mc.player.getX() : 0.0;
        double pz = mc.player != null ? mc.player.getZ() : 0.0;
        long now = mc.level.getGameTime();

        if (cache == null || cacheRadius != radius || cacheMode != mode ||
                cacheRange != worldRange || now - lastScan >= WeatherConfig.radarUpdateTicks()) {
            rescan(radius, scale, worldRange, px, pz, now, mode);
        }

        int cols = cacheCols;
        for (int sx = -radius; sx < radius; sx += 4) {
            for (int sy = -radius; sy < radius; sy += 4) {
                int i = (sx + radius) / 4;
                int j = (sy + radius) / 4;
                int color = cache[i * cols + j];
                if ((color >>> 24) >= 8) {
                    g.fill(cx + sx, cy + sy, cx + sx + 4, cy + sy + 4, color);
                }
            }
        }

        if (mode != RadarMode.CLOUD_COVERAGE) {
            drawRings(g, cx, cy, radius, worldRange);
        }

        if (showWarnings) {
            drawWarnings(g, cx, cy, radius, scale, px, pz, now);
        }
    }

    private void rescan(int radius, float scale, int worldRange,
                        double px, double pz, long now, RadarMode mode) {

        int cols = 2 * radius / 4 + 2;
        cache = new int[cols * cols];
        cacheCols = cols;
        cacheRadius = radius;
        cacheMode = mode;
        cacheRange = worldRange;
        lastScan = now;

        float invScale = 1.0f / scale;
        for (int sx = -radius; sx < radius; sx += 4) {
            for (int sy = -radius; sy < radius; sy += 4) {
                double wx = px + (sx * invScale);
                double wz = pz + (sy * invScale);
                int i = (sx + radius) / 4;
                int j = (sy + radius) / 4;
                cache[i * cols + j] = RadarField.sampleColor(mode, px, pz, wx, wz, now);
            }
        }
    }

    // Simple range rings for context
    private void drawRings(GuiGraphics g, int cx, int cy, int radius, int worldRange) {
        int ringCount = 4;
        int step = radius / ringCount;
        int color = 0x55FFFFFF;

        for (int r = step; r <= radius; r += step) {
            drawCircle(g, cx, cy, r, color);
        }
    }

    private void drawCircle(GuiGraphics g, int cx, int cy, int r, int color) {
        int x = r;
        int y = 0;
        int err = 0;

        while (x >= y) {
            plotCirclePoints(g, cx, cy, x, y, color);
            y++;
            if (err <= 0) {
                err += 2 * y + 1;
            } else {
                x--;
                err -= 2 * x + 1;
            }
        }
    }

    private void plotCirclePoints(GuiGraphics g, int cx, int cy, int x, int y, int color) {
        g.fill(cx + x, cy + y, cx + x + 1, cy + y + 1, color);
        g.fill(cx + y, cy + x, cx + y + 1, cy + x + 1, color);
        g.fill(cx - y, cy + x, cx - y + 1, cy + x + 1, color);
        g.fill(cx - x, cy + y, cx - x + 1, cy + y + 1, color);
        g.fill(cx - x, cy - y, cx - x + 1, cy - y + 1, color);
        g.fill(cx - y, cy - x, cx - y + 1, cy - x + 1, color);
        g.fill(cx + y, cy - x, cx + y + 1, cy - x + 1, color);
        g.fill(cx + x, cy - y, cx + x + 1, cy - y + 1, color);
    }

    // Placeholder for warning overlays; can be expanded later
    private void drawWarnings(GuiGraphics g, int cx, int cy, int radius, float scale,
                              double px, double pz, long now) {
        // Intentionally left minimal for now.
    }
}
