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

        int cx = mapX + mapW / 2;
        int cy = mapY + mapH / 2;
        int radius = Math.min(mapW, mapH) / 2;

        int worldRange = Math.round(WeatherConfig.radarDefaultRange() * zoom);
        float scale = (float) radius / (float) worldRange;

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

    private void drawLine(GuiGraphics g, float x0, float y0, float x1, float y1, float thick, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float)Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-4f) return;

        int t = Math.max(1, Math.round(thick));

        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation((float)Math.atan2(dy, dx)));
        g.fill(0, -t / 2, Math.round(len), t / 2 + 1, color);
        g.pose().popPose();
    }


    private void fillPoly(GuiGraphics g, float[][] poly, float ox, float oy, int argb) {
        var vc = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(net.minecraft.client.renderer.RenderType.gui());
        var m = g.pose().last().pose();

        int a = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int gr = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        float[] xs = poly[0];
        float[] ys = poly[1];
        int n = xs.length;

        float area2 = 0f;
        for (int i = 0; i < n; i++) {
            int k = (i + 1) % n;
            area2 += xs[i] * ys[k] - xs[k] * ys[i];
        }

        boolean flip = area2 > 0f;

        for (int j = 1; j + 1 < n; j++) {
            int ib = flip ? (j + 1) : j;
            int ic = flip ? j : (j + 1);

            vc.addVertex(m, ox + xs[0], oy + ys[0], 0).setColor(r, gr, b, a);
            vc.addVertex(m, ox + xs[ib], oy + ys[ib], 0).setColor(r, gr, b, a);
            vc.addVertex(m, ox + xs[ic], oy + ys[ic], 0).setColor(r, gr, b, a);
            vc.addVertex(m, ox + xs[ic], oy + ys[ic], 0).setColor(r, gr, b, a);
        }
    }


    private void drawCycloneWarnings(GuiGraphics g, int cx, int cy, int radius, float scale,
                                     double px, double pz, long now) {

        List<CycloneSnapshot> cyclones = ClientWeatherState.cyclones();
        if (cyclones.isEmpty()) return;

        for (RadarWarnings.WarnPoly wp : CycloneWarnings.polys(cyclones, now)) {
            float[] xs = new float[4];
            float[] ys = new float[4];

            for (int k = 0; k < 4; k++) {
                xs[k] = (float)((wp.xs()[k] - px) * scale);
                ys[k] = (float)((wp.zs()[k] - pz) * scale);
            }

            float[][] clipped = CycloneWarnings.clipPoly(xs, ys, -radius, radius);
            if (clipped != null) {
                fillPoly(g, clipped, cx, cy, wp.argb() & 0xFFFFFF | 0x38000000);
            }

            for (int i = 0; i < 4; i++) {
                int n = (i + 1) % 4;
                float[] c = RadarWarnings.clip(xs[i], ys[i], xs[n], ys[n], -radius, radius);
                if (c != null) {
                    drawLine(g, cx + c[0], cy + c[1], cx + c[2], cy + c[3], 2.0f, wp.argb());
                }
            }
        }
    }


    private void drawRings(GuiGraphics g, int cx, int cy, int radius, int worldRange) {
        for (int i = 1; i <= 4; i++) {
            int r = radius * i / 4;
            g.renderOutline(cx - r, cy - r, r * 2, r * 2, 0x22333333);
        }

        g.fill(cx - radius, cy - 1, cx + radius, cy, 0x22333333);
        g.fill(cx - 1, cy - radius, cx, cy + radius, 0x22333333);

        for (int i = 1; i <= 4; i++) {
            int r = radius * i / 4;
            g.drawString(Minecraft.getInstance().font,
                    "" + worldRange * i / 4 + "m",
                    cx + r - 10, cy + 2,
                    0x88FFFFFF, false);
        }
    }

    private void drawWarnings(GuiGraphics g, int cx, int cy, int radius, float scale,
                              double px, double pz, long now) {

        drawCycloneWarnings(g, cx, cy, radius, scale, px, pz, now);

        List<RadarWarnings.WarnPoly> polys =
                RadarWarnings.get(ClientWeatherState.cells(),
                        ClientWeatherState.tornadoes,
                        ClientWeatherState.windDir,
                        now);

        for (RadarWarnings.WarnPoly wp : polys) {
            float[] sx = new float[4];
            float[] sy = new float[4];

            for (int k = 0; k < 4; k++) {
                sx[k] = (float)((wp.xs()[k] - px) * scale);
                sy[k] = (float)((wp.zs()[k] - pz) * scale);
            }

            for (int k = 0; k < 4; k++) {
                int n = (k + 1) % 4;
                float[] c = RadarWarnings.clip(sx[k], sy[k], sx[n], sy[n], -radius, radius);
                if (c != null) {
                    drawLine(g, cx + c[0], cy + c[1], cx + c[2], cy + c[3], 2.0f, wp.argb());
                }
            }
        }
    }
}