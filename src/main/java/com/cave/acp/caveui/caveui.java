package com.cave.acp.caveui;

import com.cave.acp.caveui.button.WarnGenBtn;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class caveui extends Screen {
    public caveui() {
        super(Component.literal("Cave UI"));
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(
                new WarnGenBtn(
                        (this.width - 50) / 2,
                        50,
                        50,
                        20,
                        button -> {
                            System.out.println("Clicked");
                        }
                )
        );
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);

        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(
                this.font,
                "AWIPS CAVE",
                this.width / 2,
                20,
                0xFFFFFF
                // change

        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
