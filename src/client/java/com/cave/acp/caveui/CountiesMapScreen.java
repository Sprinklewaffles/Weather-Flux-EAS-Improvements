package com.cave.acp.caveui;

import com.cave.acp.AwipsCavePlugin;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public class CountiesMapScreen extends Screen {

    private final int anchorChunkX;
    private final int anchorChunkZ;

    private static final int MAP_CHUNKS = 256;
    private static final Identifier MAP_TEX_ID = AwipsCavePlugin.id("counties_fixed_map_tex");

    private DynamicTexture mapTexture;
    private int lastCacheRevision = -1;

    private double camChunkX = 0.0;
    private double camChunkZ = 0.0;
    private double pixelsPerChunk = 4.0;

    public CountiesMapScreen(BlockPos centerPos) {
        super(Component.literal("Counties Map"));
        this.anchorChunkX = centerPos.getX() >> 4;
        this.anchorChunkZ = centerPos.getZ() >> 4;
    }

    @Override
    protected void init() {
        super.init();
        if (this.minecraft != null && this.mapTexture == null) {
            this.mapTexture = new DynamicTexture(() -> "CountiesFixedMap", MAP_CHUNKS, MAP_CHUNKS, false);
            this.minecraft.getTextureManager().register(MAP_TEX_ID, this.mapTexture);
            this.lastCacheRevision = -1;
        }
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

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFF101418);

        updateFixedTextureIfNeeded();

        if (this.mapTexture != null) {
            int drawSize = (int) Math.round(MAP_CHUNKS * this.pixelsPerChunk);
            int halfDraw = drawSize / 2;
            int centerX = (int) Math.round((this.width / 2.0) - (this.camChunkX * this.pixelsPerChunk));
            int centerY = (int) Math.round((this.height / 2.0) - (this.camChunkZ * this.pixelsPerChunk));

            int left = centerX - halfDraw;
            int top = centerY - halfDraw;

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

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (event.button() == 0) {
            this.camChunkX -= deltaX / this.pixelsPerChunk;
            this.camChunkZ -= deltaY / this.pixelsPerChunk;
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double oldScale = this.pixelsPerChunk;
        double factor = scrollY > 0 ? 1.25 : (1.0 / 1.25);
        double newScale = Math.clamp(oldScale * factor, 1.5, 16.0);

        double worldOffsetX = (mouseX - this.width / 2.0) / oldScale + this.camChunkX;
        double worldOffsetZ = (mouseY - this.height / 2.0) / oldScale + this.camChunkZ;

        this.pixelsPerChunk = newScale;
        this.camChunkX = worldOffsetX - (mouseX - this.width / 2.0) / newScale;
        this.camChunkZ = worldOffsetZ - (mouseY - this.height / 2.0) / newScale;
        return true;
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