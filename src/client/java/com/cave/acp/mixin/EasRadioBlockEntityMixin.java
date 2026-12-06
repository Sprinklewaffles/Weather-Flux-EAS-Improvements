package com.cave.acp.mixin;

import com.cave.acp.ServerActiveWarnings;
import com.weatherflux.block.EasRadioBlockEntity;
import com.weatherflux.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EasRadioBlockEntity.class)
public abstract class EasRadioBlockEntityMixin {

    @Unique
    private String acp$lastAlertId = null;

    @Unique
    private int acp$checkTicks = 0;

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private void acp$tickNativeWarnGenRadio(Level level, BlockPos pos, CallbackInfo ci) {
        if (level == null || level.isClientSide()) return;

        ci.cancel();

        if (++acp$checkTicks < 10) return;
        acp$checkTicks = 0;

        ServerActiveWarnings.ActiveWarning active =
                ServerActiveWarnings.getWarningAt(pos.getX() + 0.5, pos.getZ() + 0.5);

        if (active != null) {
            if (!active.id().equals(acp$lastAlertId)) {
                acp$lastAlertId = active.id();
                if (System.currentTimeMillis() - active.issuedAtMs() > 1500L && level instanceof ServerLevel sl) {
                    SoundEvent sound = ServerActiveWarnings.pickEasSound(active.productType(), active.subType());
                    if (sound != null) {
                        ServerActiveWarnings.playToneOnRadio(sl, pos, sound);
                    }
                }
            }
        } else if (acp$lastAlertId != null) {
            acp$lastAlertId = null;
            if (level instanceof ServerLevel sl) {
                SoundEvent clear = ModSounds.EAS_CLEAR.get();
                if (clear != null) {
                    ServerActiveWarnings.playToneOnRadio(sl, pos, clear);
                }
            }
        }
    }
}