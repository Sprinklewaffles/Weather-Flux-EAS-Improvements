package com.cave.acp.mixin;

import com.weatherflux.client.radar.RadarWarnings;
import com.weatherflux.client.radar.RadarWarnings.WarnPoly;
import com.weatherflux.network.TornadoSnapshot;
import com.weatherflux.network.WeatherCellSnapshot;
import com.cave.acp.caveui.ClientWarningState;
import com.cave.acp.network.CustomWarning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = RadarWarnings.class, remap = false)
public class MixinRadarWarnings {

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private static void overrideWarnings(
            List<WeatherCellSnapshot> cells,
            List<TornadoSnapshot> torns,
            float windDir,
            long now,
            CallbackInfoReturnable<List<WarnPoly>> cir
    ) {
        List<WarnPoly> customPolys = new ArrayList<>();

        for (CustomWarning warn : ClientWarningState.getActiveWarnings()) {
            if (now < warn.expireTime()) {
                customPolys.add(new WarnPoly(warn.xs(), warn.zs(), warn.color()));
            }
        }

        cir.setReturnValue(customPolys);
    }
}