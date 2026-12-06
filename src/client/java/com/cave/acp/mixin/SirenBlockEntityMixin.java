package com.cave.acp.mixin;

import com.cave.acp.ServerActiveWarnings;
import com.weatherflux.block.SirenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SirenBlockEntity.class, remap = false)
public abstract class SirenBlockEntityMixin {

    @Shadow
    public abstract int triggers();

    @Inject(method = "isThreatNearby", at = @At("HEAD"), cancellable = true, remap = false)
    private void acp$checkCaveActiveWarnings(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (level != null && !level.isClientSide()) {
            double sx = pos.getX() + 0.5;
            double sz = pos.getZ() + 0.5;
            if (ServerActiveWarnings.shouldTriggerSirenAt(sx, sz, this.triggers())) {
                cir.setReturnValue(true);
                return;
            }
            if (level instanceof ServerLevel sl && !ServerActiveWarnings.isAutoWarnGenAllowedAt(sl.getServer(), sx, sz)) {
                cir.setReturnValue(false);
            }
        }
    }
}