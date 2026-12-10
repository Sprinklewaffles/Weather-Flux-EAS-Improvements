package com.cave.acp.helpui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

public class TownHelpScreen extends Screen {

    private final Screen parent;

    private final List<String> helpLines = List.of(
            "TOWN HELP",
            "",
            "/town create <name> <color> - Survival friendly command that makes a town",
            "/town remove - Survival friendly command that removes the player executing the command's town"
    );

    private final List<FormattedCharSequence> visibleLines =
            new ArrayList<>();

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;

    private int contentLeft;
    private int contentTop;
    private int contentWidth;
    private int contentBottom;

    private int scrollOffset = 0;

    public TownHelpScreen(Screen parent) {
        super(Component.literal("Town Help"));
        this.parent = parent;
    }

    @Override
    protected void init() {

        panelWidth = Math.min(600, this.width - 40);
        panelHeight = Math.min(430, this.height - 40);

        panelLeft = (this.width - panelWidth) / 2;
        panelTop = (this.height - panelHeight) / 2;

        contentLeft = panelLeft + 20;
        contentTop = panelTop + 60;
        contentWidth = panelWidth - 40;
        contentBottom = panelTop + panelHeight - 60;

        rebuildWrappedLines();

        int buttonWidth = 100;
        int buttonHeight = 20;
        int buttonY = panelTop + panelHeight - 35;

        addRenderableWidget(
                Button.builder(Component.literal("Back"), button -> {
                    this.minecraft.setScreen(parent);
                }).bounds(
                        panelLeft + 20,
                        buttonY,
                        buttonWidth,
                        buttonHeight
                ).build()
        );

        addRenderableWidget(
                Button.builder(Component.literal("Done"), button -> {
                    this.onClose();
                }).bounds(
                        panelLeft + panelWidth - buttonWidth - 20,
                        buttonY,
                        buttonWidth,
                        buttonHeight
                ).build()
        );
    }

    private void rebuildWrappedLines() {

        visibleLines.clear();

        for (String line : helpLines) {

            String text = line.isEmpty() ? " " : line;

            visibleLines.addAll(
                    this.font.split(
                            Component.literal(text),
                            contentWidth
                    )
            );
        }

        scrollOffset = Math.max(
                0,
                Math.min(scrollOffset, getMaxScroll())
        );
    }

    private int getMaxScroll() {

        int visibleHeight = contentBottom - contentTop;
        int visibleLineCount = Math.max(1, visibleHeight / 12);

        return Math.max(
                0,
                visibleLines.size() - visibleLineCount
        );
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        // renderBackground(graphics, mouseX, mouseY, partialTick);

        // Main window
        graphics.fill(
                panelLeft,
                panelTop,
                panelLeft + panelWidth,
                panelTop + panelHeight,
                0xFF252525
        );

        // Window border
        graphics.fill(
                panelLeft,
                panelTop,
                panelLeft + panelWidth,
                panelTop + 2,
                0xFF0078D7
        );

        // Title bar
        graphics.fill(
                panelLeft,
                panelTop,
                panelLeft + panelWidth,
                panelTop + 35,
                0xFF0078D7
        );

        graphics.drawCenteredString(
                this.font,
                "Town Help",
                this.width / 2,
                panelTop + 12,
                0xFFFFFFFF
        );

        // Content area
        graphics.fill(
                contentLeft - 5,
                contentTop - 5,
                contentLeft + contentWidth + 5,
                contentBottom + 5,
                0xFF171717
        );

        // Clip text to the content area
        graphics.enableScissor(
                contentLeft,
                contentTop,
                contentLeft + contentWidth,
                contentBottom
        );

        int lineY = contentTop - (scrollOffset * 12);

        for (FormattedCharSequence line : visibleLines) {

            graphics.drawString(
                    this.font,
                    line,
                    contentLeft,
                    lineY,
                    0xFFFFFFFF
            );

            lineY += 12;
        }

        graphics.disableScissor();

        // Scroll indicator
        if (getMaxScroll() > 0) {

            graphics.drawString(
                    this.font,
                    "Scroll: " + (scrollOffset + 1)
                            + " / " + (getMaxScroll() + 1),
                    panelLeft + panelWidth - 115,
                    panelTop + panelHeight - 48,
                    0xFFAAAAAA
            );
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double scrollX,
            double scrollY
    ) {

        if (mouseX >= contentLeft
                && mouseX <= contentLeft + contentWidth
                && mouseY >= contentTop
                && mouseY <= contentBottom) {

            scrollOffset -= (int) Math.signum(scrollY);

            scrollOffset = Math.max(
                    0,
                    Math.min(scrollOffset, getMaxScroll())
            );

            return true;
        }

        return super.mouseScrolled(
                mouseX,
                mouseY,
                scrollX,
                scrollY
        );
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}