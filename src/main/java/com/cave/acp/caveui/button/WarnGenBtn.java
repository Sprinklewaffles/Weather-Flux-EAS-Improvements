package com.cave.acp.caveui.button;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class WarnGenBtn extends Button {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("acp", "textures/gui/button/warngen.png");

    public WarnGenBtn(int x, int y, int width, int height, OnPress onPress) {
        super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
    }

    private static final int FRAME_WIDTH = 50;
    private static final int FRAME_HEIGHT = 20;

    @Override
    protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int u = isHovered() ? width : 0;

        graphics.blit(
                TEXTURE,
                getX(),
                getY(),
                u,
                0,
                FRAME_WIDTH,
                FRAME_HEIGHT,
                100,
                20
        );
    }
}
