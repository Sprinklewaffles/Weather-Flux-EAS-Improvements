package com.cave.acp.mixin;

import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.WorldCanvasData;
import com.cave.acp.caveui.IssuedWarning;
import com.cave.acp.caveui.IssuedWarningsManager;
import com.cave.acp.caveui.WorldMapTerrainCache;
import com.weatherflux.client.radar.RadarWarnings;
import com.weatherflux.network.SquallSnapshot;
import com.weatherflux.network.TornadoSnapshot;
import com.weatherflux.network.WeatherCellSnapshot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Mixin(value = RadarWarnings.class, remap = false)
public abstract class RadarWarningsMixin {

    @Shadow
    private static long lastCompute;

    @Unique
    private static int acp$lastManualSignature = 0;

    @Unique
    private static List<RadarWarnings.WarnPoly> acp$lastBaseRef = null;

    @Unique
    private static List<RadarWarnings.WarnPoly> acp$cachedCombined = Collections.emptyList();

    @Unique
    private static int acp$cachedCombinedSig = 0;

    @Inject(
            method = "get(Ljava/util/List;Ljava/util/List;Ljava/util/List;FJ)Ljava/util/List;",
            at = @At("HEAD"),
            remap = false
    )
    private static void acp$invalidateCacheOnManualChange(
            List<WeatherCellSnapshot> cells,
            List<TornadoSnapshot> tornadoes,
            List<SquallSnapshot> squalls,
            float windDir,
            long gameTime,
            CallbackInfoReturnable<List<RadarWarnings.WarnPoly>> cir
    ) {
        int sig = acp$computeSignature();
        if (sig != acp$lastManualSignature) {
            acp$lastManualSignature = sig;
            lastCompute = Long.MIN_VALUE;
        }
    }

    @Inject(
            method = "get(Ljava/util/List;Ljava/util/List;Ljava/util/List;FJ)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void acp$appendManualCaveWarnings(
            List<WeatherCellSnapshot> cells,
            List<TornadoSnapshot> tornadoes,
            List<SquallSnapshot> squalls,
            float windDir,
            long gameTime,
            CallbackInfoReturnable<List<RadarWarnings.WarnPoly>> cir
    ) {
        List<RadarWarnings.WarnPoly> base = cir.getReturnValue();
        int sig = acp$lastManualSignature;

        if (base == acp$lastBaseRef && sig == acp$cachedCombinedSig) {
            cir.setReturnValue(acp$cachedCombined);
            return;
        }

        List<RadarWarnings.WarnPoly> combined = new ArrayList<>();

        Set<String> suppressedCounties = BroadcasterAwipsClientNetwork.getSuppressedCountyIds();
        boolean spcWatchSuppressed = BroadcasterAwipsClientNetwork.isSpcAutoWatchSuppressed();

        if (base != null) {
            List<WorldCanvasData.County> allCounties = WorldMapTerrainCache.getClientCounties();
            for (RadarWarnings.WarnPoly wp : base) {
                if (wp == null) continue;
                boolean isAutoWatch = (wp.argb() == RadarWarnings.WATCH_COLOR);
                if (isAutoWatch) {
                    if (spcWatchSuppressed) {
                        continue;
                    }
                    if (!allCounties.isEmpty()) {
                        addPerCountyAutoWatchPolys(combined, wp, allCounties, suppressedCounties);
                    }
                    continue;
                }
                if (!suppressedCounties.isEmpty() && isAutoPolyInSuppressedJurisdiction(wp, suppressedCounties)) {
                    continue;
                }
                combined.add(wp);
            }
        }

        List<WorldCanvasData.County> allCounties = WorldMapTerrainCache.getClientCounties();
        List<IssuedWarning> active = IssuedWarningsManager.getInstance().getActiveWarnings();
        for (IssuedWarning w : active) {
            double[] xs = w.getPolygonXs();
            double[] zs = w.getPolygonYs();
            if (xs == null || zs == null) continue;
            int total = Math.min(xs.length, zs.length);
            if (total < 3) continue;

            int color = w.getWarningColor();
            boolean isWatch = w.isWatch();
            boolean excludeCounties = (w.getProductType() == 14 || w.getProductType() == 15) && !allCounties.isEmpty();

            int segStart = 0;
            while (segStart < total) {
                int segEnd = segStart;
                while (segEnd < total && !Double.isNaN(xs[segEnd]) && !Double.isNaN(zs[segEnd])) {
                    segEnd++;
                }
                int n = segEnd - segStart;
                if (n >= 3) {
                    if (isWatch) {
                        addTranslucentWatchFill(combined, xs, zs, segStart, n, color, excludeCounties, allCounties);
                    }

                    if (n == 4 && !isWatch && !excludeCounties) {
                        combined.add(new RadarWarnings.WarnPoly(
                                new double[]{xs[segStart], xs[segStart + 1], xs[segStart + 2], xs[segStart + 3]},
                                new double[]{zs[segStart], zs[segStart + 1], zs[segStart + 2], zs[segStart + 3]},
                                color
                        ));
                    } else {
                        for (int i = 0; i < n; i++) {
                            int next = (i + 1) % n;
                            double x0 = xs[segStart + i];
                            double z0 = zs[segStart + i];
                            double x1 = xs[segStart + next];
                            double z1 = zs[segStart + next];

                            if (excludeCounties) {
                                addClippedEdgeOutsideCounties(combined, x0, z0, x1, z1, color, isWatch, allCounties);
                            } else if (isWatch) {
                                addDashedEdge(combined, x0, z0, x1, z1, color);
                            } else {
                                combined.add(new RadarWarnings.WarnPoly(
                                        new double[]{x0, x1, x1, x0},
                                        new double[]{z0, z1, z1, z0},
                                        color
                                ));
                            }
                        }
                    }
                }
                segStart = segEnd + 1;
            }
        }

        acp$lastBaseRef = base;
        acp$cachedCombinedSig = sig;
        acp$cachedCombined = Collections.unmodifiableList(combined);
        cir.setReturnValue(acp$cachedCombined);
    }

    @Unique
    private static void addPerCountyAutoWatchPolys(
            List<RadarWarnings.WarnPoly> out,
            RadarWarnings.WarnPoly watchPoly,
            List<WorldCanvasData.County> allCounties,
            Set<String> suppressedCounties
    ) {
        double[] xs = watchPoly.xs();
        double[] zs = watchPoly.zs();
        if (xs == null || zs == null) return;
        int len = Math.min(xs.length, zs.length);
        if (len < 3) return;

        List<double[]> validPts = new ArrayList<>(len);
        for (int i = 0; i < len; i++) {
            if (!Double.isNaN(xs[i]) && !Double.isNaN(zs[i])) {
                validPts.add(new double[]{xs[i], zs[i]});
            }
        }
        if (validPts.size() < 3) return;

        int color = watchPoly.argb();
        for (WorldCanvasData.County county : allCounties) {
            if (suppressedCounties.contains(county.id) || county.vertices.size() < 3) continue;

            boolean overlaps = false;
            double sumX = 0.0, sumZ = 0.0;
            for (WorldCanvasData.Vertex v : county.vertices) {
                sumX += v.x();
                sumZ += v.z();
                if (pointInWarnPoly(v.x(), v.z(), validPts)) {
                    overlaps = true;
                    break;
                }
            }
            if (!overlaps) {
                double cx = sumX / county.vertices.size();
                double cz = sumZ / county.vertices.size();
                if (pointInWarnPoly(cx, cz, validPts)) {
                    overlaps = true;
                }
            }
            if (!overlaps) {
                for (double[] pt : validPts) {
                    if (pointInCountyVerts(pt[0], pt[1], county.vertices)) {
                        overlaps = true;
                        break;
                    }
                }
            }
            if (!overlaps) continue;

            int n = county.vertices.size();
            double[] cxs = new double[n];
            double[] czs = new double[n];
            for (int i = 0; i < n; i++) {
                cxs[i] = county.vertices.get(i).x();
                czs[i] = county.vertices.get(i).z();
            }

            addTranslucentWatchFill(out, cxs, czs, 0, n, color, false, List.of());
            for (int i = 0; i < n; i++) {
                int next = (i + 1) % n;
                addDashedEdge(out, cxs[i], czs[i], cxs[next], czs[next], color);
            }
        }
    }

    @Unique
    private static int acp$computeSignature() {
        List<IssuedWarning> active = IssuedWarningsManager.getInstance().getActiveWarnings();
        int sig = active.size();
        for (IssuedWarning w : active) {
            sig = 31 * sig + System.identityHashCode(w);
            sig = 31 * sig + w.getProductType();
            sig = 31 * sig + w.getWarningColor();
            if (w.getWarningText() != null) {
                sig = 31 * sig + w.getWarningText().hashCode();
            }
            double[] xs = w.getPolygonXs();
            double[] zs = w.getPolygonYs();
            if (xs != null) {
                sig = 31 * sig + java.util.Arrays.hashCode(xs);
            }
            if (zs != null) {
                sig = 31 * sig + java.util.Arrays.hashCode(zs);
            }
        }
        sig = 31 * sig + BroadcasterAwipsClientNetwork.getSuppressedCountyIds().hashCode();
        sig = 31 * sig + (BroadcasterAwipsClientNetwork.isSpcAutoWatchSuppressed() ? 1 : 0);
        return sig;
    }

    @Unique
    private static boolean isAutoPolyInSuppressedJurisdiction(RadarWarnings.WarnPoly wp, Set<String> suppressedCounties) {
        if (wp == null || wp.xs() == null || wp.zs() == null) return false;
        int len = Math.min(wp.xs().length, wp.zs().length);
        if (len == 0) return false;

        List<double[]> validPts = new ArrayList<>(len);
        double sumX = 0.0;
        double sumZ = 0.0;
        for (int i = 0; i < len; i++) {
            double x = wp.xs()[i];
            double z = wp.zs()[i];
            if (Double.isNaN(x) || Double.isNaN(z)) continue;
            validPts.add(new double[]{x, z});
            sumX += x;
            sumZ += z;
        }
        if (validPts.isEmpty()) return false;
        double cx = sumX / validPts.size();
        double cz = sumZ / validPts.size();

        for (WorldCanvasData.County county : WorldMapTerrainCache.getClientCounties()) {
            if (!suppressedCounties.contains(county.id) || county.vertices.size() < 3) continue;
            if (pointInCountyVerts(cx, cz, county.vertices)) {
                return true;
            }
            for (double[] pt : validPts) {
                if (pointInCountyVerts(pt[0], pt[1], county.vertices)) {
                    return true;
                }
            }
            for (WorldCanvasData.Vertex v : county.vertices) {
                if (pointInWarnPoly(v.x(), v.z(), validPts)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static boolean pointInWarnPoly(double px, double pz, List<double[]> poly) {
        boolean inside = false;
        int n = poly.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = poly.get(i)[0], zi = poly.get(i)[1];
            double xj = poly.get(j)[0], zj = poly.get(j)[1];
            if (((zi > pz) != (zj > pz)) && (px < (xj - xi) * (pz - zi) / (zj - zi) + xi)) {
                inside = !inside;
            }
        }
        return inside;
    }

    @Unique
    private static boolean pointInCountyVerts(double px, double pz, List<WorldCanvasData.Vertex> verts) {
        boolean inside = false;
        int n = verts.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = verts.get(i).x(), zi = verts.get(i).z();
            double xj = verts.get(j).x(), zj = verts.get(j).z();
            if (((zi > pz) != (zj > pz)) && (px < (xj - xi) * (pz - zi) / (zj - zi) + xi)) {
                inside = !inside;
            }
        }
        return inside;
    }

    @Unique
    private static void addClippedEdgeOutsideCounties(List<RadarWarnings.WarnPoly> out,
                                                      double x0, double z0, double x1, double z1,
                                                      int color, boolean isWatch,
                                                      List<WorldCanvasData.County> counties) {
        double dist = Math.hypot(x1 - x0, z1 - z0);
        if (dist < 1.0) return;

        int steps = Math.max(1, (int) Math.ceil(dist / 24.0));
        boolean inRun = false;
        double runX0 = 0, runZ0 = 0;

        for (int s = 0; s <= steps; s++) {
            double t = (double) s / steps;
            double px = x0 + (x1 - x0) * t;
            double pz = z0 + (z1 - z0) * t;
            boolean insideCounty = isPointInAnyCounty(px, pz, counties);

            if (!insideCounty) {
                if (!inRun) {
                    inRun = true;
                    runX0 = px;
                    runZ0 = pz;
                }
            } else if (inRun) {
                double prevT = (double) (s - 1) / steps;
                double endX = x0 + (x1 - x0) * prevT;
                double endZ = z0 + (z1 - z0) * prevT;
                emitEdgeSegment(out, runX0, runZ0, endX, endZ, color, isWatch);
                inRun = false;
            }
        }

        if (inRun) {
            emitEdgeSegment(out, runX0, runZ0, x1, z1, color, isWatch);
        }
    }

    @Unique
    private static void emitEdgeSegment(List<RadarWarnings.WarnPoly> out,
                                        double x0, double z0, double x1, double z1,
                                        int color, boolean isWatch) {
        if (Math.hypot(x1 - x0, z1 - z0) < 1.0) return;
        if (isWatch) {
            addDashedEdge(out, x0, z0, x1, z1, color);
        } else {
            out.add(new RadarWarnings.WarnPoly(
                    new double[]{x0, x1, x1, x0},
                    new double[]{z0, z1, z1, z0},
                    color
            ));
        }
    }

    @Unique
    private static boolean isPointInAnyCounty(double px, double pz, List<WorldCanvasData.County> counties) {
        for (WorldCanvasData.County county : counties) {
            if (county.vertices.size() >= 3 && pointInCountyVerts(px, pz, county.vertices)) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static void addTranslucentWatchFill(List<RadarWarnings.WarnPoly> out,
                                                double[] xs, double[] zs, int offset, int n, int baseColor,
                                                boolean excludeCounties, List<WorldCanvasData.County> counties) {
        double minZ = Double.POSITIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            double z = zs[offset + i];
            if (z < minZ) minZ = z;
            if (z > maxZ) maxZ = z;
        }
        double spanZ = maxZ - minZ;
        if (spanZ < 4.0) return;

        int fillArgb = (baseColor & 0x00FFFFFF) | 0x26000000;
        double stepZ = Math.max(32.0, spanZ / 16.0);
        List<Double> nodes = new ArrayList<>(16);

        for (double scanZ = minZ + stepZ * 0.5; scanZ < maxZ; scanZ += stepZ) {
            nodes.clear();
            int j = n - 1;
            for (int i = 0; i < n; i++) {
                double zi = zs[offset + i];
                double zj = zs[offset + j];
                if ((zi < scanZ && zj >= scanZ) || (zj < scanZ && zi >= scanZ)) {
                    double xi = xs[offset + i];
                    double xj = xs[offset + j];
                    nodes.add(xi + (scanZ - zi) / (zj - zi) * (xj - xi));
                }
                j = i;
            }
            Collections.sort(nodes);
            for (int i = 0; i + 1 < nodes.size(); i += 2) {
                double x0 = nodes.get(i);
                double x1 = nodes.get(i + 1);
                if (x1 - x0 <= 1.0) continue;

                if (!excludeCounties) {
                    out.add(new RadarWarnings.WarnPoly(
                            new double[]{x0, x1, x1, x0},
                            new double[]{scanZ, scanZ, scanZ, scanZ},
                            fillArgb
                    ));
                } else {
                    addClippedScanlineOutsideCounties(out, x0, x1, scanZ, fillArgb, counties);
                }
            }
        }
    }

    @Unique
    private static void addClippedScanlineOutsideCounties(List<RadarWarnings.WarnPoly> out,
                                                          double x0, double x1, double scanZ, int fillArgb,
                                                          List<WorldCanvasData.County> counties) {
        double spanX = x1 - x0;
        int steps = Math.max(1, (int) Math.ceil(spanX / 24.0));
        boolean inRun = false;
        double runStartX = x0;

        for (int s = 0; s <= steps; s++) {
            double px = x0 + (spanX * s) / steps;
            boolean insideCounty = isPointInAnyCounty(px, scanZ, counties);

            if (!insideCounty) {
                if (!inRun) {
                    inRun = true;
                    runStartX = px;
                }
            } else if (inRun) {
                double endX = x0 + (spanX * (s - 1)) / steps;
                if (endX - runStartX > 1.0) {
                    out.add(new RadarWarnings.WarnPoly(
                            new double[]{runStartX, endX, endX, runStartX},
                            new double[]{scanZ, scanZ, scanZ, scanZ},
                            fillArgb
                    ));
                }
                inRun = false;
            }
        }

        if (inRun && (x1 - runStartX > 1.0)) {
            out.add(new RadarWarnings.WarnPoly(
                    new double[]{runStartX, x1, x1, runStartX},
                    new double[]{scanZ, scanZ, scanZ, scanZ},
                    fillArgb
            ));
        }
    }

    @Unique
    private static void addDashedEdge(List<RadarWarnings.WarnPoly> out,
                                      double x0, double z0, double x1, double z1, int color) {
        double dx = x1 - x0;
        double dz = z1 - z0;
        double len = Math.hypot(dx, dz);
        if (len < 1.0) return;

        double dashWorld = 96.0;
        double gapWorld = 64.0;
        double step = dashWorld + gapWorld;

        for (double d = 0.0; d < len; d += step) {
            double t0 = d / len;
            double t1 = Math.min(len, d + dashWorld) / len;
            double sx0 = x0 + dx * t0;
            double sz0 = z0 + dz * t0;
            double sx1 = x0 + dx * t1;
            double sz1 = z0 + dz * t1;
            out.add(new RadarWarnings.WarnPoly(
                    new double[]{sx0, sx1, sx1, sx0},
                    new double[]{sz0, sz1, sz1, sz0},
                    color
            ));
        }
    }
}