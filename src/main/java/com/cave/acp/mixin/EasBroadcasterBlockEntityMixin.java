package com.cave.acp.mixin;

import com.cave.acp.BroadcasterAwipsData;
import com.cave.acp.ServerActiveWarnings;
import com.weatherflux.block.EasBroadcasterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EasBroadcasterBlockEntity.class)
public abstract class EasBroadcasterBlockEntityMixin {

    @Shadow
    private int pendingCount;

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private void acp$suppressAutoWarnGenBroadcasts(Level level, BlockPos pos, CallbackInfo ci) {
        if (!(level instanceof ServerLevel sl) || pos == null) {
            return;
        }
        BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(pos);
        boolean directlySuppressed = BroadcasterAwipsData.isBroadcasterAutoWarnSuppressed(sl.getServer(), cfg);
        boolean locationSuppressed = !ServerActiveWarnings.isAutoWarnGenAllowedAt(
                sl.getServer(), pos.getX() + 0.5, pos.getZ() + 0.5
        );
        if (directlySuppressed || locationSuppressed) {
            this.pendingCount = 0;
            ci.cancel();
        }
    }
}