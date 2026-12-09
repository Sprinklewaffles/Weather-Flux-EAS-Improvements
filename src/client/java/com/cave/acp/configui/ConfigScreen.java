package com.cave.acp.configui;

import com.cave.acp.network.BroadcasterAwipsNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

public class ConfigScreen extends Screen {

    private final Map<String, Integer> config = new LinkedHashMap<>();

    private final Map<String, EditBox> textBoxes = new LinkedHashMap<>();

    public ConfigScreen(Map<String, Integer> config) {
        super(Component.literal("AWIPS-CAVE Configuration"));
        this.config.putAll(config);
    }

    @Override
    protected void init() {

        textBoxes.clear();

        int centerX = this.width / 2;

        int startY = 65;
        int rowHeight = 30;

        int index = 0;

        for (Map.Entry<String, Integer> entry : config.entrySet()) {

            String key = entry.getKey();

            int y = startY + index * rowHeight;

            EditBox textBox = new EditBox(
                    this.font,
                    centerX - 10,
                    y,
                    100,
                    20,
                    Component.literal(key)
            );

            textBox.setValue(String.valueOf(entry.getValue()));

            // Only allow integer input.
            textBox.setFilter(value ->
                    value.isEmpty() || value.matches("-?\\d+")
            );

            textBoxes.put(key, textBox);

            this.addRenderableWidget(textBox);

            index++;
        }

        // Save button
        this.addRenderableWidget(
                Button.builder(Component.literal("Save"), button -> {

                    boolean valid = true;

                    for (Map.Entry<String, EditBox> entry : textBoxes.entrySet()) {

                        String key = entry.getKey();
                        String value = entry.getValue().getValue();

                        try {
                            config.put(key, Integer.parseInt(value));
                        } catch (NumberFormatException exception) {
                            valid = false;
                            break;
                        }
                    }

                    if (!valid) {
                        return;
                    }

                    ClientPlayNetworking.send(
                            new BroadcasterAwipsNetwork.SaveConfigPayload(
                                    new LinkedHashMap<>(config)
                            )
                    );

                    this.onClose();

                }).bounds(centerX - 105, this.height - 35, 100, 20).build()
        );

        // Close button
        this.addRenderableWidget(
                Button.builder(Component.literal("Close"), button ->
                        this.onClose()
                ).bounds(centerX + 5, this.height - 35, 100, 20).build()
        );
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        graphics.fill(0, 0, this.width, this.height, 0xFF202020);

        int centerX = this.width / 2;

        graphics.drawCenteredString(
                this.font,
                "AWIPS-CAVE Configuration",
                centerX,
                25,
                0xFFFFFFFF
        );

        graphics.drawString(
                this.font,
                "Setting",
                centerX - 180,
                45,
                0xFFAAAAAA
        );

        graphics.drawString(
                this.font,
                "Value",
                centerX - 10,
                45,
                0xFFAAAAAA
        );

        int index = 0;

        for (String key : config.keySet()) {

            int y = 65 + index * 30;

            graphics.drawString(
                    this.font,
                    key,
                    centerX - 180,
                    y + 6,
                    0xFFFFFFFF
            );

            index++;
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }
}