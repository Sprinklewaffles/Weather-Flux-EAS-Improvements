package com.cave.acp.caveui;

import com.weatherflux.client.radar.RadarMode;
import com.weatherflux.client.radar.RadarField;
import com.weatherflux.client.radar.RadarWarnings;
import com.weatherflux.client.radar.CycloneWarnings;
import com.weatherflux.client.ClientWeatherState;
import com.weatherflux.config.WeatherConfig;
import com.weatherflux.network.CycloneSnapshot;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;

import java.util.List;

public final class CaveRadarRenderer {

    private static final int STEP = 1;
    private static final float MARGIN = 1.5f;
    private static final long UPDATE_INTERVAL = 300L;
    private static final float MAX_ZOOM = 16.0f;

    private int[] cache;
    private int cacheRows;
    private long lastScan = -1L;

    private float cacheScale = -1f;

    private float zoom = 1.0f;
    double panX = 0.0;
    double panY = 0.0;

    private double cachePanX = 0;
    private double cachePanY = 0;
    private int cacheRadX = 0;
    private int cacheRadY = 0;
    private RadarMode cacheMode = null;

    public long getLastScan() {
        return lastScan;
    }

    public void setZoom(float zoom) {
        this.zoom = Math.min(zoom, MAX_ZOOM);
    }

    public void setPan(double panX, double panY) { this.panX = panX; this.panY = panY; }

    public void render(GuiGraphics g,
                       int mapX, int mapY, int mapW, int mapH,
                       RadarMode mode,
                       boolean showWarnings,
                       long gameTime) {

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !WeatherConfig.weatherIn((Level) mc.level)) return;

        int cx = mapX + mapW / 2;
        int cy = mapY + mapH / 2;

        float exactRadY = mapH / 2.0f;
        int radX = (mapW / 2) + STEP;
        int radY = (mapH / 2) + STEP;

        int currentWorldRange = Math.round(WeatherConfig.radarDefaultRange() * zoom);
        float currentScale = exactRadY / (float) currentWorldRange;

        int maxWorldRange = Math.round(WeatherConfig.radarDefaultRange() * MAX_ZOOM);
        float maxScale = exactRadY / (float) maxWorldRange;

        g.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xCC000000);

        double px = mc.player != null ? mc.player.getX() : 0.0;
        double pz = mc.player != null ? mc.player.getZ() : 0.0;
        double centerX = px + panX;
        double centerZ = pz + panY;

        int scanRadX = (int) (radX * MARGIN);
        int scanRadY = (int) (radY * MARGIN);

        boolean timeElapsed = (gameTime - lastScan >= UPDATE_INTERVAL);
        boolean configChanged = cacheMode != mode || cacheRadX != radX || cacheRadY != radY;

        if (cache == null || timeElapsed || configChanged) {
            cachePanX = panX;
            cachePanY = panY;
            cacheRadX = radX;
            cacheRadY = radY;
            cacheMode = mode;
            cacheScale = maxScale;

            if (timeElapsed || lastScan == -1L) {
                lastScan = gameTime;
            }

            rescan(scanRadX, scanRadY, maxScale, centerX, centerZ, px, pz, gameTime, mode);
        }

        float factor = currentScale / cacheScale;
        double offsetX = (cachePanX - panX) * currentScale;
        double offsetY = (cachePanY - panY) * currentScale;

        int rows = cacheRows;

        for (int sx = -scanRadX; sx < scanRadX; sx += STEP) {
            for (int sy = -scanRadY; sy < scanRadY; sy += STEP) {
                int i = (sx + scanRadX) / STEP;
                int j = (sy + scanRadY) / STEP;
                int color = cache[i * rows + j];

                if ((color >>> 24) >= 8) {
                    double x0 = cx + sx * factor + offsetX;
                    double y0 = cy + sy * factor + offsetY;
                    double x1 = cx + (sx + STEP) * factor + offsetX;
                    double y1 = cy + (sy + STEP) * factor + offsetY;

                    int ix0 = (int) Math.floor(x0);
                    int iy0 = (int) Math.floor(y0);
                    int ix1 = (int) Math.ceil(x1);
                    int iy1 = (int) Math.ceil(y1);

                    if (ix1 >= mapX && ix0 <= mapX + mapW &&
                            iy1 >= mapY && iy0 <= mapY + mapH) {

                        int drawX0 = Math.max(mapX, ix0);
                        int drawY0 = Math.max(mapY, iy0);
                        int drawX1 = Math.min(mapX + mapW, ix1);
                        int drawY1 = Math.min(mapY + mapH, iy1);

                        if (drawX1 > drawX0 && drawY1 > drawY0) {
                            g.fill(drawX0, drawY0, drawX1, drawY1, color);
                        }
                    }
                }
            }
        }

        if (showWarnings) {
            drawWarnings(g, cx, cy, radX, radY, currentScale, centerX, centerZ, gameTime);
        }
    }

    private void rescan(int radX, int radY, float scale, double centerX, double centerZ, double playerX, double playerZ, long now, RadarMode mode) {
        int cols = 2 * radX / STEP + 2;
        int rows = 2 * radY / STEP + 2;
        cacheRows = rows;

        if (cache == null || cache.length != cols * rows) {
            cache = new int[cols * rows];
        }

        float invScale = 1.0f / scale;

        for (int sx = -radX; sx < radX; sx += STEP) {
            for (int sy = -radY; sy < radY; sy += STEP) {
                double wx = centerX + sx * invScale;
                double wz = centerZ + sy * invScale;
                int i = (sx + radX) / STEP;
                int j = (sy + radY) / STEP;
                cache[i * rows + j] = RadarField.sampleColor(mode, playerX, playerZ, wx, wz, now);
            }
        }
    }

    private void drawWarnings(GuiGraphics g, int cx, int cy, int radX, int radY,
                              float scale, double centerX, double centerZ, long now) {

        drawCycloneWarnings(g, cx, cy, radX, radY, scale, centerX, centerZ, now);
        int maxRad = Math.max(radX, radY);

        for (RadarWarnings.WarnPoly wp : RadarWarnings.get(ClientWeatherState.cells(), ClientWeatherState.tornadoes, ClientWeatherState.windDir, now)) {
            float[] sx = new float[4];
            float[] sy = new float[4];

            for (int k = 0; k < 4; ++k) {
                sx[k] = (float) ((wp.xs()[k] - centerX) * scale);
                sy[k] = (float) ((wp.zs()[k] - centerZ) * scale);
            }

            for (int k = 0; k < 4; ++k) {
                int n = (k + 1) % 4;
                float[] c = RadarWarnings.clip(sx[k], sy[k], sx[n], sy[n], -maxRad, maxRad);
                if (c != null) {
                    drawLine(g, cx + c[0], cy + c[1], cx + c[2], cy + c[3], 2.0f, wp.argb());
                }
            }
        }
    }

    private void drawCycloneWarnings(GuiGraphics g, int cx, int cy, int radX, int radY,
                                     float scale, double px, double pz, long now) {

        List<CycloneSnapshot> cyclones = ClientWeatherState.cyclones();
        if (cyclones.isEmpty()) return;

        int maxRad = Math.max(radX, radY);

        for (CycloneWarnings.Cell cell : CycloneWarnings.cells(cyclones, now)) {
            float sx0 = (float) ((cell.x0() - px) * scale);
            float sz0 = (float) ((cell.z0() - pz) * scale);
            float sx1 = (float) ((cell.x1() - px) * scale);
            float sz1 = (float) ((cell.z1() - pz) * scale);

            float cx0 = Math.max(sx0, -maxRad);
            float cz0 = Math.max(sz0, -maxRad);
            float cx1 = Math.min(sx1, maxRad);
            float cz1 = Math.min(sz1, maxRad);

            if (cx0 < cx1 && cz0 < cz1) {
                float[][] clippedBox = { {cx0, cz0}, {cx1, cz0}, {cx1, cz1}, {cx0, cz1} };
                fillPoly(g, clippedBox, cx, cy, cell.argb() & 0xFFFFFF | 0x38000000);
            }

            int edges = cell.strongEdges();
            if (edges > 0) {
                float[][] edgeLines = {
                        {sx0, sz0, sx0, sz1, 1},
                        {sx1, sz0, sx1, sz1, 2},
                        {sx0, sz0, sx1, sz0, 4},
                        {sx0, sz1, sx1, sz1, 8}
                };

                for (float[] edge : edgeLines) {
                    if ((edges & (int) edge[4]) != 0) {
                        float[] c = RadarWarnings.clip(edge[0], edge[1], edge[2], edge[3], -maxRad, maxRad);
                        if (c != null) {
                            drawLine(g, cx + c[0], cy + c[1], cx + c[2], cy + c[3], 2.0f, cell.argb());
                        }
                    }
                }
            }
        }
    }

    private static void fillPoly(GuiGraphics g, float[][] vertices, int cx, int cy, int color) {
        if (vertices.length < 3) return;
        for (int i = 1; i < vertices.length - 1; i++) {
            int x0 = Math.round(cx + vertices[0][0]);
            int y0 = Math.round(cy + vertices[0][1]);
            int x1 = Math.round(cx + vertices[i][0]);
            int y1 = Math.round(cy + vertices[i][1]);
            int x2 = Math.round(cx + vertices[i + 1][0]);
            int y2 = Math.round(cy + vertices[i + 1][1]);
            fillTriangle(g, x0, y0, x1, y1, x2, y2, color);
        }
    }

    private static void fillTriangle(GuiGraphics g, int x0, int y0, int x1, int y1, int x2, int y2, int color) {
        Matrix4f matrix = g.pose().last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferbuilder = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        bufferbuilder.addVertex(matrix, (float) x0, (float) y0, 0.0F).setColor(color);
        bufferbuilder.addVertex(matrix, (float) x1, (float) y1, 0.0F).setColor(color);
        bufferbuilder.addVertex(matrix, (float) x2, (float) y2, 0.0F).setColor(color);

        MeshData meshData = bufferbuilder.buildOrThrow();
        BufferUploader.drawWithShader(meshData);

        RenderSystem.disableBlend();
    }

    private static void drawLine(GuiGraphics g, float x0, float y0, float x1, float y1, float thickness, int color) {
        int ix0 = Math.round(x0);
        int iy0 = Math.round(y0);
        int ix1 = Math.round(x1);
        int iy1 = Math.round(y1);

        int dx = Math.abs(ix1 - ix0);
        int dy = Math.abs(iy1 - iy0);
        int sx = ix0 < ix1 ? 1 : -1;
        int sy = iy0 < iy1 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            g.fill(ix0, iy0, ix0 + 1, iy0 + 1, color);
            if (ix0 == ix1 && iy0 == iy1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; ix0 += sx; }
            if (e2 < dx)  { err += dx; iy0 += sy; }
        }
    }
}