package com.cave.acp.mixin;

import com.cave.acp.caveui.ClientWarningState;
import com.cave.acp.network.CustomWarning;
import com.weatherflux.client.radar.RadarWarnings;
import com.weatherflux.client.radar.RadarWarnings.WarnPoly;
import com.weatherflux.network.TornadoSnapshot;
import com.weatherflux.network.WeatherCellSnapshot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Arrays;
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
            if (now >= warn.expireTime()) continue;

            double[] xs = warn.xs();
            double[] zs = warn.zs();
            if (xs == null || zs == null) continue;

            int color = normalizeRadarColor(warn.color());

            int total = Math.min(xs.length, zs.length);
            int segStart = 0;
            while (segStart < total) {
                int segEnd = segStart;
                while (segEnd < total && !Double.isNaN(xs[segEnd]) && !Double.isNaN(zs[segEnd])) {
                    segEnd++;
                }
                if (segEnd - segStart >= 3) {
                    double[] ringX = Arrays.copyOfRange(xs, segStart, segEnd);
                    double[] ringZ = Arrays.copyOfRange(zs, segStart, segEnd);
                    customPolys.add(new WarnPoly(ringX, ringZ, color));
                }
                segStart = segEnd + 1;
            }
        }

        cir.setReturnValue(customPolys);
    }

    private static int normalizeRadarColor(int rawColor) {
        int argb = (rawColor & 0xFF000000) == 0 ? (rawColor | 0xFF000000) : rawColor;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        if (r > 180 && g > 110 && b < 100) {
            return RadarWarnings.WATCH_COLOR;
        }
        if (r > 180 && b > 120) {
            return RadarWarnings.EMERGENCY_COLOR;
        }
        if (r > 180 && g < 110 && b < 110) {
            return RadarWarnings.WARNING_COLOR;
        }
        return argb;
    }
}