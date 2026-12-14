package com.cave.acp.caveui;

import com.cave.acp.AwipsCavePlugin;
import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.BroadcasterAwipsData;
import com.cave.acp.WorldCanvasData;
import com.cave.acp.network.BroadcasterAwipsNetwork.BroadcasterAwipsActionPayload;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class JurisdictionMapScreen extends Screen {

    private final Screen parent;
    private final BlockPos broadcasterPos;

    private final int anchorChunkX;
    private final int anchorChunkZ;

    private final int autoWarnGenMode;

    private String jurisName;
    private String wfoCode = "";
    private final Set<String> selectedCountyIds = new LinkedHashSet<>();

    private EditBox nameBox;
    private EditBox wfoCodeBox;
    private Button saveBtn;

    private static final int MAP_CHUNKS = 256;
    private static final Identifier MAP_TEX_ID = AwipsCavePlugin.id("jurisdiction_fixed_map_tex");

    private DynamicTexture mapTexture;
    private int lastCacheRevision = -1;

    private double camChunkX = 0.0;
    private double camChunkZ = 0.0;
    private double pixelsPerChunk = 4.0;

    private static final int HEADER_H = 30;

    public JurisdictionMapScreen(
            Screen parent,
            BlockPos broadcasterPos,
            String jurisName,
            List<String> initialSelectedCountyIds,
            int autoWarnGenMode
    ) {
        super(Component.literal("Edit Jurisdiction Area"));
        this.parent = parent;
        this.broadcasterPos = broadcasterPos;
        this.anchorChunkX = broadcasterPos.getX() >> 4;
        this.anchorChunkZ = broadcasterPos.getZ() >> 4;
        String rawName = jurisName != null ? jurisName : "Local NWS Office";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(.*?)\\s*\\[K([A-Za-z]{3})\\]\\s*$").matcher(rawName);
        if (m.matches()) {
            this.jurisName = m.group(1).trim();
            this.wfoCode = m.group(2).toUpperCase(Locale.ROOT);
        } else {
            this.jurisName = rawName;
            this.wfoCode = "";
        }
        if (initialSelectedCountyIds != null) {
            this.selectedCountyIds.addAll(initialSelectedCountyIds);
        }
        this.autoWarnGenMode = autoWarnGenMode;
    }

    private String getValidationError() {
        String cleanBase = (this.jurisName == null || this.jurisName.isBlank())
                ? "Local NWS Office"
                : this.jurisName.trim();
        for (String existingName : BroadcasterAwipsClientNetwork.getTakenWfoNames()) {
            if (existingName.equalsIgnoreCase(cleanBase)) {
                return "Name \"" + existingName + "\" is already used by another WFO";
            }
        }
        if (this.wfoCode != null && !this.wfoCode.isEmpty()) {
            for (String existingCode : BroadcasterAwipsClientNetwork.getTakenWfoCodes()) {
                if (existingCode.equalsIgnoreCase(this.wfoCode)) {
                    return "Callsign K" + existingCode + " is already used by another WFO";
                }
            }
        }
        return null;
    }

    private void updateSaveButtonState() {
        if (this.saveBtn == null) return;
        boolean canManageWfo = BroadcasterAwipsClientNetwork.hasWfoLevel(BroadcasterAwipsData.WFO_LEVEL_MANAGER);
        this.saveBtn.active = canManageWfo && (getValidationError() == null);
    }

    @Override
    protected void init() {
        super.init();

        boolean canManageWfo = BroadcasterAwipsClientNetwork.hasWfoLevel(BroadcasterAwipsData.WFO_LEVEL_MANAGER);

        if (this.minecraft != null && this.mapTexture == null) {
            this.mapTexture = new DynamicTexture(() -> "JurisdictionFixedMap", MAP_CHUNKS, MAP_CHUNKS, false);
            this.minecraft.getTextureManager().register(MAP_TEX_ID, this.mapTexture);
            this.lastCacheRevision = -1;
        }

        this.nameBox = new EditBox(this.font, 10, 6, 120, 18, Component.literal("Jurisdiction Name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setValue(this.jurisName);
        this.nameBox.setEditable(canManageWfo);
        this.nameBox.setResponder(val -> {
            this.jurisName = val;
            updateSaveButtonState();
        });
        this.addRenderableWidget(this.nameBox);

        this.wfoCodeBox = new EditBox(this.font, 144, 6, 34, 18, Component.literal("WFO Code"));
        this.wfoCodeBox.setMaxLength(3);
        this.wfoCodeBox.setHint(Component.literal("XXX"));
        this.wfoCodeBox.setValue(this.wfoCode);
        this.wfoCodeBox.setEditable(canManageWfo);
        this.wfoCodeBox.setResponder(val -> {
            String cleaned = val.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
            if (cleaned.length() > 3) cleaned = cleaned.substring(0, 3);
            this.wfoCode = cleaned;
            if (!val.equals(cleaned)) {
                this.wfoCodeBox.setValue(cleaned);
            }
            updateSaveButtonState();
        });
        this.addRenderableWidget(this.wfoCodeBox);

        this.addRenderableWidget(Button.builder(Component.literal("Center"), b -> {
            this.camChunkX = 0.0;
            this.camChunkZ = 0.0;
        }).bounds(184, 6, 48, 18).build());

        Button clearBtn = Button.builder(Component.literal("Clear"), b -> {
            if (!BroadcasterAwipsClientNetwork.hasWfoLevel(BroadcasterAwipsData.WFO_LEVEL_MANAGER)) return;
            this.selectedCountyIds.clear();
        }).bounds(236, 6, 42, 18).build();
        clearBtn.active = canManageWfo;
        this.addRenderableWidget(clearBtn);

        this.saveBtn = Button.builder(Component.literal("Save & Close"), b -> {
            if (!BroadcasterAwipsClientNetwork.hasWfoLevel(BroadcasterAwipsData.WFO_LEVEL_MANAGER)) {
                if (this.minecraft != null) {
                    this.minecraft.setScreen(this.parent);
                }
                return;
            }
            if (getValidationError() != null) {
                return;
            }
            Map<String, String> claimedElsewhere = BroadcasterAwipsClientNetwork.getClaimedCounties();
            List<String> savedIds = new ArrayList<>();
            for (String id : this.selectedCountyIds) {
                if (!claimedElsewhere.containsKey(id)) {
                    savedIds.add(id);
                }
            }
            String cleanJuris = (this.jurisName == null || this.jurisName.isBlank()) ? "Local NWS Office" : this.jurisName.trim();
            String encodedJuris = (this.wfoCode != null && this.wfoCode.length() == 3)
                    ? cleanJuris + " [K" + this.wfoCode + "]"
                    : cleanJuris;

            ClientPlayNetworking.send(new BroadcasterAwipsActionPayload(
                    this.broadcasterPos,
                    0,
                    -1,
                    encodedJuris,
                    savedIds,
                    this.autoWarnGenMode
            ));
            if (this.minecraft != null) {
                this.minecraft.setScreen(this.parent);
            }
        }).bounds(this.width - 146, 6, 84, 18).build();
        this.addRenderableWidget(this.saveBtn);
        updateSaveButtonState();

        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(this.parent);
            }
        }).bounds(this.width - 58, 6, 50, 18).build());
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

        int mapY = HEADER_H;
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

        List<WorldCanvasData.County> allCounties = WorldMapTerrainCache.getClientCounties();
        List<WorldCanvasData.Town> allTowns = WorldMapTerrainCache.getClientTowns();
        Map<String, String> claimedElsewhere = BroadcasterAwipsClientNetwork.getClaimedCounties();

        String hoveredCountyId = null;
        if (mouseY >= mapY) {
            int hoverWx = screenToWorldX(mouseX, centerX);
            int hoverWz = screenToWorldZ(mouseY, centerY);
            for (int i = allCounties.size() - 1; i >= 0; i--) {
                if (isPointInPolygon(hoverWx, hoverWz, allCounties.get(i).vertices)) {
                    hoveredCountyId = allCounties.get(i).id;
                    break;
                }
            }
        }

        for (WorldCanvasData.County c : allCounties) {
            String claimedBy = claimedElsewhere.get(c.id);
            boolean isClaimedElsewhere = (claimedBy != null);
            boolean isSelected = !isClaimedElsewhere && this.selectedCountyIds.contains(c.id);
            boolean isHovered = c.id.equals(hoveredCountyId);

            int renderColor;
            int fillAlpha;
            int borderThick;
            int labelColor;
            String subLabel = null;

            if (isClaimedElsewhere) {
                renderColor = 0xFFD97706;
                fillAlpha = isHovered ? 0x55 : 0x42;
                borderThick = 2;
                labelColor = 0xFFFCD34D;
                subLabel = "[" + claimedBy + "]";
            } else if (isSelected) {
                renderColor = 0xFF38B6FF;
                fillAlpha = isHovered ? 0x70 : 0x58;
                borderThick = 3;
                labelColor = 0xFFFFFFFF;
            } else {
                renderColor = c.color;
                fillAlpha = isHovered ? 0x3A : 0x1E;
                borderThick = 1;
                labelColor = 0xFFBBBBBB;
            }

            renderPolygonShape(g, c.vertices, renderColor, fillAlpha, borderThick, c.name, subLabel, labelColor, centerX, centerY, mapY);
        }

        for (WorldCanvasData.Town t : allTowns) {
            renderPolygonShape(g, t.vertices, t.color, 0x35, 1, t.name, null, 0xFFFFE699, centerX, centerY, mapY);
        }

        double bScreenX = worldToScreenX(this.broadcasterPos.getX(), centerX);
        double bScreenY = worldToScreenY(this.broadcasterPos.getZ(), centerY);
        drawBroadcasterMarker(g, bScreenX, bScreenY);

        g.disableScissor();

        g.fill(0, 0, this.width, HEADER_H, 0xE6181C22);
        g.fill(0, HEADER_H - 1, this.width, HEADER_H, 0xFF444C56);

        super.render(g, mouseX, mouseY, partialTick);
        updateSaveButtonState();

        g.drawString(this.font, "K", 136, 11, 0xFFFFFFFF, false);
        String info = "Counties: " + this.selectedCountyIds.size()
                + "  |  Pos: " + this.broadcasterPos.getX() + ", " + this.broadcasterPos.getZ();
        g.drawString(this.font, info, 284, 11, 0xFFCCCCCC, false);

        String validationErr = getValidationError();
        if (validationErr != null) {
            g.fill(0, HEADER_H, this.width, HEADER_H + 14, 0xD07F1D1D);
            g.drawCenteredString(this.font, "⚠ " + validationErr, this.width / 2, HEADER_H + 3, 0xFFFCA5A5);
        }

        String hint = allCounties.isEmpty()
                ? "No counties created yet — run /eas-improvements worldcanvas to draw counties first"
                : "Left-Drag: Pan  |  Scroll: Zoom  |  Right-Click Unclaimed County: Toggle Jurisdiction Coverage";
        g.fill(0, this.height - 16, this.width, this.height, 0xB0000000);
        g.drawCenteredString(this.font, hint, this.width / 2, this.height - 12, 0xFFBBBBBB);
    }

    private void renderPolygonShape(
            GuiGraphics g,
            List<WorldCanvasData.Vertex> verts,
            int baseColor,
            int fillAlpha,
            int borderThickness,
            String label,
            String subLabel,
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
        }

        int cx = (int) Math.round(sumX / n);
        int cy = (int) Math.round(sumY / n) - (subLabel != null ? 8 : 4);
        g.drawCenteredString(this.font, label, cx, cy, labelColor);
        if (subLabel != null) {
            g.drawCenteredString(this.font, subLabel, cx, cy + 10, 0xFFFDE68A);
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

    private void drawBroadcasterMarker(GuiGraphics g, double lx, double ly) {
        int x = (int) Math.round(lx);
        int y = (int) Math.round(ly);

        g.fill(x - 4, y - 4, x + 5, y + 5, 0xFF000000);
        g.fill(x - 3, y - 3, x + 4, y + 4, 0xFFFFFFFF);
        g.fill(x - 2, y - 2, x + 3, y + 3, 0xFFFF5555);
        g.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) {
            return true;
        }
        if (event.button() == 1 && event.y() >= HEADER_H) {
            if (!BroadcasterAwipsClientNetwork.hasWfoLevel(BroadcasterAwipsData.WFO_LEVEL_MANAGER)) {
                return true;
            }
            int mapY = HEADER_H;
            int mapH = Math.max(1, this.height - mapY);
            int mapW = Math.max(1, this.width);
            double centerX = (mapW / 2.0) - (this.camChunkX * this.pixelsPerChunk);
            double centerY = mapY + (mapH / 2.0) - (this.camChunkZ * this.pixelsPerChunk);

            int wx = screenToWorldX(event.x(), centerX);
            int wz = screenToWorldZ(event.y(), centerY);

            Map<String, String> claimedElsewhere = BroadcasterAwipsClientNetwork.getClaimedCounties();
            List<WorldCanvasData.County> allCounties = WorldMapTerrainCache.getClientCounties();
            for (int i = allCounties.size() - 1; i >= 0; i--) {
                WorldCanvasData.County c = allCounties.get(i);
                if (isPointInPolygon(wx, wz, c.vertices)) {
                    if (claimedElsewhere.containsKey(c.id)) {
                        return true;
                    }
                    if (this.selectedCountyIds.contains(c.id)) {
                        this.selectedCountyIds.remove(c.id);
                    } else {
                        this.selectedCountyIds.add(c.id);
                    }
                    return true;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (event.y() >= HEADER_H && event.button() == 0) {
            this.camChunkX -= deltaX / this.pixelsPerChunk;
            this.camChunkZ -= deltaY / this.pixelsPerChunk;
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY >= HEADER_H) {
            int mapY = HEADER_H;
            int mapH = Math.max(1, this.height - mapY);
            double oldScale = this.pixelsPerChunk;
            double factor = scrollY > 0 ? 1.25 : (1.0 / 1.25);
            double newScale = Math.clamp(oldScale * factor, 1.5, 16.0);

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