package com.cave.acp.caveui;

import com.cave.acp.AwipsCavePlugin;
import com.cave.acp.WorldCanvasData;
import com.cave.acp.network.BroadcasterAwipsNetwork.SaveWorldCanvasPayload;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class WorldCanvasScreen extends Screen {

    private final int anchorChunkX;
    private final int anchorChunkZ;

    private static final int MAP_CHUNKS = 1024;
    private static final Identifier MAP_TEX_ID = AwipsCavePlugin.id("world_canvas_fixed_tex");

    private DynamicTexture mapTexture;
    private int lastCacheRevision = -1;

    private double camChunkX = 0.0;
    private double camChunkZ = 0.0;
    private double pixelsPerChunk = 4.0;

    private final List<WorldCanvasData.County> counties = new ArrayList<>();
    private final List<WorldCanvasData.Town> towns = new ArrayList<>();

    private final List<WorldCanvasData.Vertex> draftVertices = new ArrayList<>();

    private int toolMode = 0;

    private static final int[] COUNTY_PALETTE = {
            0xFF38B6FF, // Sky Blue
            0xFFFF595E, // Coral Red
            0xFF8AC926, // Lime Green
            0xFF9B5DE5, // Violet
            0xFFFF924C, // Tangerine
            0xFF00BBF9, // Cyan
            0xFFF15BB5  // Magenta
    };
    private static final int[] TOWN_PALETTE = {
            0xFFFFD166, // Warm Gold
            0xFFFF9F1C, // Amber
            0xFF06D6A0, // Mint
            0xFFEF476F, // Rose
            0xFF4CC9F0  // Ice Blue
    };
    private int colorIndex = 0;

    private EditBox nameInput;
    private Button toolBtn;
    private Button finishBtn;
    private Button undoBtn;
    private Button colorBtn;

    private static final int TOP_BAR_H = 30;
    private static final double SNAP_RADIUS_PX = 10.0;

    public WorldCanvasScreen(
            BlockPos centerPos,
            List<WorldCanvasData.County> initialCounties,
            List<WorldCanvasData.Town> initialTowns
    ) {
        super(Component.literal("World Canvas"));
        this.anchorChunkX = centerPos.getX() >> 4;
        this.anchorChunkZ = centerPos.getZ() >> 4;
        applyServerSync(initialCounties, initialTowns);
    }

    public void applyServerSync(List<WorldCanvasData.County> serverCounties, List<WorldCanvasData.Town> serverTowns) {
        this.counties.clear();
        for (WorldCanvasData.County c : serverCounties) {
            WorldCanvasData.County copy = new WorldCanvasData.County(c.id, c.name, c.sameCode, c.color);
            copy.vertices.addAll(c.vertices);
            this.counties.add(copy);
        }
        this.towns.clear();
        for (WorldCanvasData.Town t : serverTowns) {
            WorldCanvasData.Town copy = new WorldCanvasData.Town(t.id, t.name, t.color);
            copy.vertices.addAll(t.vertices);
            this.towns.add(copy);
        }
        refreshToolbarState();
    }

    private int getActiveColor() {
        if (this.toolMode == 1) {
            return TOWN_PALETTE[this.colorIndex % TOWN_PALETTE.length];
        }
        return COUNTY_PALETTE[this.colorIndex % COUNTY_PALETTE.length];
    }

    @Override
    protected void init() {
        super.init();

        if (this.minecraft != null && this.mapTexture == null) {
            this.mapTexture = new DynamicTexture(() -> "WorldCanvasFixedMap", MAP_CHUNKS, MAP_CHUNKS, false);
            this.minecraft.getTextureManager().register(MAP_TEX_ID, this.mapTexture);
            this.lastCacheRevision = -1;
        }

        int x = 6;
        int y = 6;

        this.toolBtn = Button.builder(Component.literal(""), b -> {
            this.toolMode = (this.toolMode + 1) % 4;
            this.draftVertices.clear();
            refreshToolbarState();
        }).bounds(x, y, 108, 18).build();
        this.addRenderableWidget(this.toolBtn);
        x += 112;

        this.nameInput = new EditBox(this.font, x, y, 130, 18, Component.literal("Name"));
        this.nameInput.setMaxLength(28);
        this.nameInput.setHint(Component.literal("County / Town name"));
        this.addRenderableWidget(this.nameInput);
        x += 134;

        this.colorBtn = Button.builder(Component.literal("Color"), b -> {
            this.colorIndex++;
        }).bounds(x, y, 42, 18).build();
        this.addRenderableWidget(this.colorBtn);
        x += 46;

        this.finishBtn = Button.builder(Component.literal("Finish Shape"), b -> {
            finishCurrentPolygon();
        }).bounds(x, y, 82, 18).build();
        this.addRenderableWidget(this.finishBtn);
        x += 86;

        this.undoBtn = Button.builder(Component.literal("Undo Dot"), b -> {
            if (!this.draftVertices.isEmpty()) {
                this.draftVertices.remove(this.draftVertices.size() - 1);
                refreshToolbarState();
            }
        }).bounds(x, y, 64, 18).build();
        this.addRenderableWidget(this.undoBtn);

        this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
            ClientPlayNetworking.send(new SaveWorldCanvasPayload(this.counties, this.towns));
        }).bounds(this.width - 96, y, 44, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> {
            ClientPlayNetworking.send(new SaveWorldCanvasPayload(this.counties, this.towns));
            this.onClose();
        }).bounds(this.width - 48, y, 42, 18).build());

        refreshToolbarState();
    }

    private void refreshToolbarState() {
        if (this.toolBtn != null) {
            String modeLabel = switch (this.toolMode) {
                case 0 -> "Tool: Draw County";
                case 1 -> "Tool: Draw Town";
                case 2 -> "Tool: Del County";
                default -> "Tool: Del Town";
            };
            this.toolBtn.setMessage(Component.literal(modeLabel));
        }
        if (this.finishBtn != null) {
            this.finishBtn.active = (this.toolMode == 0 || this.toolMode == 1) && this.draftVertices.size() >= 3;
        }
        if (this.undoBtn != null) {
            this.undoBtn.active = !this.draftVertices.isEmpty();
        }
    }

    private void finishCurrentPolygon() {
        if (this.draftVertices.size() < 3) return;
        String raw = this.nameInput.getValue().trim();
        int color = getActiveColor();

        if (this.toolMode == 0) {
            List<WorldCanvasData.Vertex> resolved = resolveCountyNonOverlapping(this.draftVertices);
            if (resolved.size() >= 3) {
                String name = raw.isEmpty() ? ("County " + (this.counties.size() + 1)) : raw;
                String same = String.format("%06d", 1000 + this.counties.size() * 17);
                WorldCanvasData.County county = new WorldCanvasData.County(UUID.randomUUID().toString(), name, same, color);
                county.vertices.addAll(resolved);
                this.counties.add(county);
                this.colorIndex++;
            }
        } else if (this.toolMode == 1) {
            String name = raw.isEmpty() ? ("Town " + (this.towns.size() + 1)) : raw;
            WorldCanvasData.Town town = new WorldCanvasData.Town(UUID.randomUUID().toString(), name, color);
            town.vertices.addAll(this.draftVertices);
            this.towns.add(town);
            this.colorIndex++;
        }

        this.draftVertices.clear();
        this.nameInput.setValue("");
        refreshToolbarState();
    }

    /**
     * Exact vector polygon boolean subtraction using java.awt.geom.Area.
     * Subtracts every existing county mathematically along exact line segments,
     * leaving zero stair-steps and snapping intersection corners onto existing county vertices.
     */
    private List<WorldCanvasData.Vertex> resolveCountyNonOverlapping(List<WorldCanvasData.Vertex> rawPoly) {
        if (this.counties.isEmpty() || rawPoly.size() < 3) {
            return new ArrayList<>(rawPoly);
        }

        Area subjectArea = toAwtArea(rawPoly);
        if (subjectArea.isEmpty()) {
            return Collections.emptyList();
        }

        for (WorldCanvasData.County existing : this.counties) {
            if (existing.vertices.size() < 3) continue;
            Area clipArea = toAwtArea(existing.vertices);
            if (!clipArea.isEmpty()) {
                subjectArea.subtract(clipArea);
            }
        }

        if (subjectArea.isEmpty()) {
            return Collections.emptyList();
        }

        List<WorldCanvasData.Vertex> bestRing = Collections.emptyList();
        double bestArea = 0.0;

        List<WorldCanvasData.Vertex> currentRing = new ArrayList<>();
        double[] coords = new double[6];
        PathIterator it = subjectArea.getPathIterator(null, 0.25);

        while (!it.isDone()) {
            int segType = it.currentSegment(coords);
            if (segType == PathIterator.SEG_MOVETO) {
                currentRing = new ArrayList<>();
                addDedupedSnappedVertex(currentRing, coords[0], coords[1]);
            } else if (segType == PathIterator.SEG_LINETO) {
                addDedupedSnappedVertex(currentRing, coords[0], coords[1]);
            } else if (segType == PathIterator.SEG_CLOSE) {
                if (currentRing.size() > 1 && currentRing.get(0).equals(currentRing.get(currentRing.size() - 1))) {
                    currentRing.remove(currentRing.size() - 1);
                }
                if (currentRing.size() >= 3) {
                    double polyArea = computePolygonArea(currentRing);
                    if (polyArea > bestArea) {
                        bestArea = polyArea;
                        bestRing = currentRing;
                    }
                }
                currentRing = new ArrayList<>();
            }
            it.next();
        }

        return bestRing.size() >= 3 ? bestRing : Collections.emptyList();
    }

    private static Area toAwtArea(List<WorldCanvasData.Vertex> verts) {
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        path.moveTo(verts.get(0).x(), verts.get(0).z());
        for (int i = 1; i < verts.size(); i++) {
            path.lineTo(verts.get(i).x(), verts.get(i).z());
        }
        path.closePath();
        return new Area(path);
    }

    private void addDedupedSnappedVertex(List<WorldCanvasData.Vertex> ring, double rawX, double rawZ) {
        int wx = (int) Math.round(rawX);
        int wz = (int) Math.round(rawZ);

        WorldCanvasData.Vertex snapped = findNearestExistingCountyVertexWorld(wx, wz, 2.0, this.counties);
        WorldCanvasData.Vertex v = (snapped != null) ? snapped : new WorldCanvasData.Vertex(wx, wz);

        if (ring.isEmpty() || !ring.get(ring.size() - 1).equals(v)) {
            ring.add(v);
        }
    }

    private static double computePolygonArea(List<WorldCanvasData.Vertex> poly) {
        double area = 0.0;
        int n = poly.size();
        for (int i = 0; i < n; i++) {
            WorldCanvasData.Vertex a = poly.get(i);
            WorldCanvasData.Vertex b = poly.get((i + 1) % n);
            area += (double) a.x() * b.z() - (double) b.x() * a.z();
        }
        return Math.abs(area) * 0.5;
    }

    private WorldCanvasData.Vertex findNearestExistingCountyVertexWorld(
            int wx,
            int wz,
            double maxBlockDist,
            List<WorldCanvasData.County> searchCounties
    ) {
        WorldCanvasData.Vertex best = null;
        double bestDist = maxBlockDist;
        for (WorldCanvasData.County c : searchCounties) {
            for (WorldCanvasData.Vertex v : c.vertices) {
                double d = Math.hypot(v.x() - wx, v.z() - wz);
                if (d <= bestDist) {
                    bestDist = d;
                    best = v;
                }
            }
        }
        return best;
    }

    private WorldCanvasData.Vertex getSnappedVertexAtCursor(double mouseX, double mouseY, double centerX, double centerY) {
        if (this.toolMode != 0 || this.counties.isEmpty()) {
            return null;
        }

        WorldCanvasData.Vertex bestSnap = null;
        double bestScreenDist = SNAP_RADIUS_PX;

        for (WorldCanvasData.County c : this.counties) {
            for (WorldCanvasData.Vertex v : c.vertices) {
                double sx = worldToScreenX(v.x(), centerX);
                double sy = worldToScreenY(v.z(), centerY);
                double d = Math.hypot(mouseX - sx, mouseY - sy);
                if (d <= bestScreenDist) {
                    bestScreenDist = d;
                    bestSnap = v;
                }
            }
        }
        if (bestSnap != null) {
            return bestSnap;
        }

        for (WorldCanvasData.County c : this.counties) {
            int n = c.vertices.size();
            if (n < 2) continue;
            for (int i = 0; i < n; i++) {
                WorldCanvasData.Vertex a = c.vertices.get(i);
                WorldCanvasData.Vertex b = c.vertices.get((i + 1) % n);
                double ax = worldToScreenX(a.x(), centerX);
                double ay = worldToScreenY(a.z(), centerY);
                double bx = worldToScreenX(b.x(), centerX);
                double by = worldToScreenY(b.z(), centerY);

                double vx = bx - ax;
                double vy = by - ay;
                double lenSq = vx * vx + vy * vy;
                if (lenSq < 1e-4) continue;
                double t = Math.clamp(((mouseX - ax) * vx + (mouseY - ay) * vy) / lenSq, 0.0, 1.0);
                double projX = ax + t * vx;
                double projY = ay + t * vy;
                double d = Math.hypot(mouseX - projX, mouseY - projY);
                if (d <= bestScreenDist) {
                    bestScreenDist = d;
                    int snapWx = (int) Math.round(a.x() + t * (b.x() - a.x()));
                    int snapWz = (int) Math.round(a.z() + t * (b.z() - a.z()));
                    bestSnap = new WorldCanvasData.Vertex(snapWx, snapWz);
                }
            }
        }

        return bestSnap;
    }

    private void updateFixedTextureIfNeeded() {
        if (this.mapTexture == null) return;

        int viewChunkX = this.anchorChunkX + (int) Math.round(this.camChunkX);
        int viewChunkZ = this.anchorChunkZ + (int) Math.round(this.camChunkZ);
        WorldMapTerrainCache.requestFixedRegionIfNeeded(viewChunkX, viewChunkZ);

        int rev = WorldMapTerrainCache.getRevision();
        if (rev == this.lastCacheRevision) return;
        this.lastCacheRevision = rev;

        NativeImage pixels = this.mapTexture.getPixels();
        if (pixels == null) return;

        int half = MAP_CHUNKS / 2;
        for (int py = 0; py < MAP_CHUNKS; py++) {
            int cz = this.anchorChunkZ + (py - half);
            for (int px = 0; px < MAP_CHUNKS; px++) {
                int cx = this.anchorChunkX + (px - half);
                pixels.setPixel(px, py, WorldMapTerrainCache.getChunkColor(cx, cz));
            }
        }
        this.mapTexture.upload();
    }

    private double worldToScreenX(int blockX, double centerX) {
        double pixelsPerBlock = this.pixelsPerChunk / 16.0;
        double anchorBlockX = this.anchorChunkX * 16.0;
        return centerX + (blockX - anchorBlockX) * pixelsPerBlock;
    }

    private double worldToScreenY(int blockZ, double centerY) {
        double pixelsPerBlock = this.pixelsPerChunk / 16.0;
        double anchorBlockZ = this.anchorChunkZ * 16.0;
        return centerY + (blockZ - anchorBlockZ) * pixelsPerBlock;
    }

    private int screenToWorldX(double mouseX, double centerX) {
        double pixelsPerBlock = this.pixelsPerChunk / 16.0;
        double anchorBlockX = this.anchorChunkX * 16.0;
        return (int) Math.round(anchorBlockX + (mouseX - centerX) / pixelsPerBlock);
    }

    private int screenToWorldZ(double mouseY, double centerY) {
        double pixelsPerBlock = this.pixelsPerChunk / 16.0;
        double anchorBlockZ = this.anchorChunkZ * 16.0;
        return (int) Math.round(anchorBlockZ + (mouseY - centerY) / pixelsPerBlock);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFF101418);

        int mapY = TOP_BAR_H;
        int mapH = Math.max(1, this.height - mapY);
        int mapW = Math.max(1, this.width);

        updateFixedTextureIfNeeded();

        g.enableScissor(0, mapY, mapW, this.height);

        double centerX = (mapW / 2.0) - (this.camChunkX * this.pixelsPerChunk);
        double centerY = mapY + (mapH / 2.0) - (this.camChunkZ * this.pixelsPerChunk);

        if (this.mapTexture != null) {
            int drawSize = (int) Math.round(MAP_CHUNKS * this.pixelsPerChunk);
            int halfDraw = drawSize / 2;
            int left = (int) Math.round(centerX) - halfDraw;
            int top = (int) Math.round(centerY) - halfDraw;

            g.blit(
                    RenderPipelines.GUI_TEXTURED,
                    MAP_TEX_ID,
                    left,
                    top,
                    0.0f,
                    0.0f,
                    drawSize,
                    drawSize,
                    drawSize,
                    drawSize
            );
        }

        for (WorldCanvasData.County c : this.counties) {
            renderPolygonShape(g, c.vertices, c.color, 0x48, 2, c.name, 0xFFFFFFFF, centerX, centerY, mapY);
        }

        for (WorldCanvasData.Town t : this.towns) {
            renderPolygonShape(g, t.vertices, t.color, 0x60, 2, t.name, 0xFFFFF0B3, centerX, centerY, mapY);
        }

        WorldCanvasData.Vertex snappedTarget = (mouseY >= mapY)
                ? getSnappedVertexAtCursor(mouseX, mouseY, centerX, centerY)
                : null;
        int targetScreenX = snappedTarget != null ? (int) Math.round(worldToScreenX(snappedTarget.x(), centerX)) : mouseX;
        int targetScreenY = snappedTarget != null ? (int) Math.round(worldToScreenY(snappedTarget.z(), centerY)) : mouseY;

        if ((this.toolMode == 0 || this.toolMode == 1) && !this.draftVertices.isEmpty()) {
            renderDraftPolygon(g, targetScreenX, targetScreenY, centerX, centerY, mapY);
        }

        if (mouseY >= mapY) {
            if (snappedTarget != null) {
                g.renderOutline(targetScreenX - 5, targetScreenY - 5, 11, 11, 0xFFFFFFFF);
                g.fill(targetScreenX - 2, targetScreenY - 2, targetScreenX + 3, targetScreenY + 3, 0xFF00FFAA);
            } else {
                int curColor = (this.toolMode == 0 || this.toolMode == 1) ? getActiveColor() : 0xFFFF5555;
                g.fill(mouseX - 4, mouseY, mouseX + 5, mouseY + 1, curColor);
                g.fill(mouseX, mouseY - 4, mouseX + 1, mouseY + 5, curColor);
            }
        }

        g.disableScissor();

        g.fill(0, 0, this.width, TOP_BAR_H, 0xF0181C22);
        g.fill(0, TOP_BAR_H - 1, this.width, TOP_BAR_H, 0xFF444C56);

        if (this.colorBtn != null) {
            int swatch = getActiveColor();
            int sx = this.colorBtn.getX() + 3;
            int sy = this.colorBtn.getY() + 14;
            g.fill(sx, sy, sx + this.colorBtn.getWidth() - 6, sy + 2, swatch);
        }

        super.render(g, mouseX, mouseY, partialTick);

        String snapNote = (snappedTarget != null) ? " [SNAP]" : "";
        String hint = switch (this.toolMode) {
            case 0 -> "Left-Drag: Pan  |  Scroll: Zoom  |  Right-Click: Add County Dot (" + this.draftVertices.size() + " pts)" + snapNote + "  |  Finish Shape / Double Right-Click";
            case 1 -> "Left-Drag: Pan  |  Scroll: Zoom  |  Right-Click: Add Town Dot (" + this.draftVertices.size() + " pts)  |  Finish Shape / Double Right-Click";
            case 2 -> "Left-Drag: Pan  |  Scroll: Zoom  |  Right-Click inside a County to delete it";
            default -> "Left-Drag: Pan  |  Scroll: Zoom  |  Right-Click inside a Town to delete it";
        };
        g.fill(0, this.height - 15, this.width, this.height, 0xB8000000);
        g.drawCenteredString(this.font, hint, this.width / 2, this.height - 11, 0xFFCCCCCC);
    }

    private void renderPolygonShape(
            GuiGraphics g,
            List<WorldCanvasData.Vertex> verts,
            int baseColor,
            int fillAlpha,
            int borderThickness,
            String label,
            int labelColor,
            double centerX,
            double centerY,
            int mapY
    ) {
        int n = verts.size();
        if (n < 3) return;

        double[] sx = new double[n];
        double[] sy = new double[n];
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double sumX = 0.0;
        double sumY = 0.0;

        for (int i = 0; i < n; i++) {
            sx[i] = worldToScreenX(verts.get(i).x(), centerX);
            sy[i] = worldToScreenY(verts.get(i).z(), centerY);
            if (sy[i] < minY) minY = sy[i];
            if (sy[i] > maxY) maxY = sy[i];
            sumX += sx[i];
            sumY += sy[i];
        }

        int fillColor = (fillAlpha << 24) | (baseColor & 0x00FFFFFF);
        int startY = Math.max(mapY, (int) Math.floor(minY));
        int endY = Math.min(this.height, (int) Math.ceil(maxY));

        List<Double> nodeX = new ArrayList<>(n);
        for (int py = startY; py <= endY; py += 2) {
            nodeX.clear();
            double scanY = py + 0.5;
            int j = n - 1;
            for (int i = 0; i < n; i++) {
                if ((sy[i] < scanY && sy[j] >= scanY) || (sy[j] < scanY && sy[i] >= scanY)) {
                    double ix = sx[i] + (scanY - sy[i]) / (sy[j] - sy[i]) * (sx[j] - sx[i]);
                    nodeX.add(ix);
                }
                j = i;
            }
            Collections.sort(nodeX);
            for (int i = 0; i + 1 < nodeX.size(); i += 2) {
                int x1 = (int) Math.round(nodeX.get(i));
                int x2 = (int) Math.round(nodeX.get(i + 1));
                if (x2 > x1) {
                    g.fill(x1, py, x2, py + 2, fillColor);
                }
            }
        }

        int borderColor = (0xFF << 24) | (baseColor & 0x00FFFFFF);
        for (int i = 0; i < n; i++) {
            int next = (i + 1) % n;
            drawThickLine(g, sx[i], sy[i], sx[next], sy[next], borderThickness, borderColor);
            int vx = (int) Math.round(sx[i]);
            int vy = (int) Math.round(sy[i]);
            g.fill(vx - 2, vy - 2, vx + 3, vy + 3, borderColor);
        }

        int cx = (int) Math.round(sumX / n);
        int cy = (int) Math.round(sumY / n) - 4;
        g.drawCenteredString(this.font, label, cx, cy, labelColor);
    }

    private void renderDraftPolygon(GuiGraphics g, int targetX, int targetY, double centerX, double centerY, int mapY) {
        int activeColor = getActiveColor();
        int lineColor = (0xEE << 24) | (activeColor & 0x00FFFFFF);
        int ghostColor = (0x77 << 24) | (activeColor & 0x00FFFFFF);

        int count = this.draftVertices.size();
        for (int i = 0; i < count; i++) {
            double x1 = worldToScreenX(this.draftVertices.get(i).x(), centerX);
            double y1 = worldToScreenY(this.draftVertices.get(i).z(), centerY);

            if (i + 1 < count) {
                double x2 = worldToScreenX(this.draftVertices.get(i + 1).x(), centerX);
                double y2 = worldToScreenY(this.draftVertices.get(i + 1).z(), centerY);
                drawThickLine(g, x1, y1, x2, y2, 2, lineColor);
            }

            int dx = (int) Math.round(x1);
            int dy = (int) Math.round(y1);
            g.fill(dx - 3, dy - 3, dx + 4, dy + 4, 0xFF000000);
            g.fill(dx - 2, dy - 2, dx + 3, dy + 3, 0xFFFFFFFF);
            g.fill(dx - 1, dy - 1, dx + 2, dy + 2, lineColor);
        }

        if (targetY >= mapY) {
            double lastX = worldToScreenX(this.draftVertices.get(count - 1).x(), centerX);
            double lastY = worldToScreenY(this.draftVertices.get(count - 1).z(), centerY);
            drawThickLine(g, lastX, lastY, targetX, targetY, 1, lineColor);

            if (count >= 2) {
                double firstX = worldToScreenX(this.draftVertices.get(0).x(), centerX);
                double firstY = worldToScreenY(this.draftVertices.get(0).z(), centerY);
                drawThickLine(g, targetX, targetY, firstX, firstY, 1, ghostColor);
            }
        }
    }

    private void drawThickLine(GuiGraphics g, double x1, double y1, double x2, double y2, int thickness, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dist = Math.hypot(dx, dy);
        int steps = Math.max(1, (int) Math.ceil(dist));
        int half = thickness / 2;
        for (int s = 0; s <= steps; s++) {
            double t = (double) s / steps;
            int px = (int) Math.round(x1 + dx * t);
            int py = (int) Math.round(y1 + dy * t);
            g.fill(px - half, py - half, px - half + thickness, py - half + thickness, color);
        }
    }

    private static boolean isPointInPolygon(int wx, int wz, List<WorldCanvasData.Vertex> poly) {
        int n = poly.size();
        if (n < 3) return false;
        boolean inside = false;
        int j = n - 1;
        for (int i = 0; i < n; i++) {
            int xi = poly.get(i).x();
            int zi = poly.get(i).z();
            int xj = poly.get(j).x();
            int zj = poly.get(j).z();
            boolean intersect = ((zi > wz) != (zj > wz))
                    && (wx < (double) (xj - xi) * (wz - zi) / (double) (zj - zi) + xi);
            if (intersect) {
                inside = !inside;
            }
            j = i;
        }
        return inside;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) {
            return true;
        }
        if (event.button() == 1 && event.y() >= TOP_BAR_H) {
            int mapY = TOP_BAR_H;
            int mapH = Math.max(1, this.height - mapY);
            int mapW = Math.max(1, this.width);
            double centerX = (mapW / 2.0) - (this.camChunkX * this.pixelsPerChunk);
            double centerY = mapY + (mapH / 2.0) - (this.camChunkZ * this.pixelsPerChunk);

            if (this.toolMode == 0 || this.toolMode == 1) {
                if (doubled && this.draftVertices.size() >= 3) {
                    finishCurrentPolygon();
                } else {
                    WorldCanvasData.Vertex snapped = getSnappedVertexAtCursor(event.x(), event.y(), centerX, centerY);
                    if (snapped != null) {
                        this.draftVertices.add(snapped);
                    } else {
                        int wx = screenToWorldX(event.x(), centerX);
                        int wz = screenToWorldZ(event.y(), centerY);
                        this.draftVertices.add(new WorldCanvasData.Vertex(wx, wz));
                    }
                    refreshToolbarState();
                }
                return true;
            } else if (this.toolMode == 2) {
                int wx = screenToWorldX(event.x(), centerX);
                int wz = screenToWorldZ(event.y(), centerY);
                for (int i = this.counties.size() - 1; i >= 0; i--) {
                    if (isPointInPolygon(wx, wz, this.counties.get(i).vertices)) {
                        this.counties.remove(i);
                        break;
                    }
                }
                return true;
            } else if (this.toolMode == 3) {
                int wx = screenToWorldX(event.x(), centerX);
                int wz = screenToWorldZ(event.y(), centerY);
                for (int i = this.towns.size() - 1; i >= 0; i--) {
                    if (isPointInPolygon(wx, wz, this.towns.get(i).vertices)) {
                        this.towns.remove(i);
                        break;
                    }
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) && this.draftVertices.size() >= 3) {
            finishCurrentPolygon();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !this.nameInput.isFocused() && !this.draftVertices.isEmpty()) {
            this.draftVertices.remove(this.draftVertices.size() - 1);
            refreshToolbarState();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (event.y() >= TOP_BAR_H && event.button() == 0) {
            this.camChunkX -= deltaX / this.pixelsPerChunk;
            this.camChunkZ -= deltaY / this.pixelsPerChunk;
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY >= TOP_BAR_H) {
            int mapY = TOP_BAR_H;
            int mapH = Math.max(1, this.height - mapY);
            double oldScale = this.pixelsPerChunk;
            double factor = scrollY > 0 ? 1.25 : (1.0 / 1.25);
            double newScale = Math.clamp(oldScale * factor, 0.5, 16.0);

            double worldOffsetX = (mouseX - this.width / 2.0) / oldScale + this.camChunkX;
            double worldOffsetZ = (mouseY - (mapY + mapH / 2.0)) / oldScale + this.camChunkZ;

            this.pixelsPerChunk = newScale;
            this.camChunkX = worldOffsetX - (mouseX - this.width / 2.0) / newScale;
            this.camChunkZ = worldOffsetZ - (mouseY - (mapY + mapH / 2.0)) / newScale;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void removed() {
        if (this.mapTexture != null) {
            this.mapTexture.close();
            this.mapTexture = null;
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}