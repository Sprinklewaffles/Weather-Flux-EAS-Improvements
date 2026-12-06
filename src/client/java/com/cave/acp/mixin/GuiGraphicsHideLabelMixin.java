package com.cave.acp.mixin;

import com.weatherflux.client.EasBroadcasterScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsHideLabelMixin {

    @Inject(
            method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void acp$hideBroadcasterStringLabel(
            Font font, String text, int x, int y, int color, boolean dropShadow, CallbackInfo ci
    ) {
        if (text != null
                && text.startsWith("Name (the area")
                && Minecraft.getInstance().screen instanceof EasBroadcasterScreen) {
            ci.cancel();
        }
    }

    @Inject(
            method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void acp$hideBroadcasterComponentLabel(
            Font font, Component text, int x, int y, int color, boolean dropShadow, CallbackInfo ci
    ) {
        if (text != null
                && text.getString().startsWith("Name (the area")
                && Minecraft.getInstance().screen instanceof EasBroadcasterScreen) {
            ci.cancel();
        }
    }
}