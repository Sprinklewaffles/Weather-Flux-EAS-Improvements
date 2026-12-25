package com.cave.acp.caveui;

import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.WorldCanvasData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;

public class WarnGen {

    private static final float  PANEL_SCALE   = 0.75f;
    private static final int    TEXT_NORMAL   = 0xFF000000;
    private static final int    TEXT_GRAY     = 0xFF888888;
    private static final int    PANEL_BG      = 0xFFF0F0F0;
    private static final int    PANEL_TITLE   = 0xFF1A538B;
    private static final int    PANEL_SEP     = 0xFFCCCCCC;
    private static final int    PANEL_BDR     = 0xFF999999;
    private static final int    LIST_SEL      = 0xFF3B78D4;
    private static final int    WHITE         = 0xFFFFFFFF;
    private static final int    BLACK         = 0xFF000000;

    private int panelW = 400;
    private int panelH = 500;

    private boolean resizingPanel = false;
    private int resizeMode = 0;
    private static final int RESIZE_MARGIN = 8;
    private static final int    TITLE_H   = 14;
    private static final int    CONTENT_X = 4;
    private static final int    SECTION_INDENT = 12;

    private static final double FRAME_INTERVAL_SECONDS = 15.0;
    public static final long FRAME_INTERVAL_TICKS      = 300L;
    private static final double VECTOR_LENGTH_SCALE    = 2.5;
    private static final double POLY_LENGTH_SCALE      = 2.75;
    private static final double POLY_HALF_W_START      = 450.0;
    private static final double POLY_HALF_W_END        = 600.0;
    private static final int    MAX_POLY_VERTS         = 32;
    private static final int    DOT_SPACING            = 8;
    private static final int    VERTEX_HIT_RADIUS      = 6;
    private static final int    LINE_HIT_RADIUS        = 4;
    private static final double MIN_DRAG_DIST          = 2.0;

    private static final int[] WATCH_DURATION_OPTIONS = {5, 10, 15, 20, 30};

    private int currentFrame = 12;
    private int totalFrames  = 12;

    private boolean open          = false;
    private int     panelX        = 10;
    private int     panelY        = 50;
    private boolean draggingPanel = false;
    private int     dragOffX, dragOffY;
    private int     scrollOffset  = 0;
    private int     maxScroll     = 0;

    public int selectedProduct = 1;
    public int selectedOtherProduct = 4;
    public boolean otherDropdownOpen = false;
    public int selectedTrackType = 0;
    public boolean isLineOfStorms = false;
    public int selectedEditMode = 2;
    public Set<Integer> selectedThreats = new HashSet<>();
    public boolean tornadoTag = false;
    public boolean observedHail = false;
    public boolean observedWind = false;
    public boolean additionalReports = false;
    public int selectedLocations = 1;
    public Set<Integer> torselectedCTAs = new LinkedHashSet<>(List.of(2));
    public Set<Integer> selectedCTAs = new LinkedHashSet<>(List.of(1));
    public Set<Integer> torselectedSpecialCTAs = new LinkedHashSet<>();
    public Set<Integer> selectedSpecialCTAs = new LinkedHashSet<>();
    public Set<Integer> selectedMiscCTAs = new LinkedHashSet<>();
    public boolean reportToLaw = false;
    public int selectedBasis = 0;
    public int selectedWind = 1;
    public int selectedHail = 0;
    public int selectedTorType = 1;
    public int selectedWatchType = 0;
    public int selectedWatchThreat = 1;
    public int selectedWatchCTA = 0;
    public boolean hazardTornado = false;
    public boolean hazardDamage = false;

    public int selectedSpsMode = 0;
    public int selectedSpsWind = 1;
    public int selectedSpsHail = 0;

    public int selectedWinterLevel = 0;
    public int selectedWinterSource = 0;
    public int selectedWinterSnow = 1;
    public int selectedWinterIce = 0;
    public int selectedWinterWind = 1;
    public int selectedWinterVis = 1;
    public boolean winterFlashFreeze = false;
    public Set<Integer> selectedWinterCTAs = new LinkedHashSet<>(List.of(0));

    public int selectedCycloneStatus = 0;
    public int selectedCycloneCat = 1;
    public int selectedCycloneSurge = 1;
    public Set<Integer> selectedCycloneCTAs = new LinkedHashSet<>(List.of(0));

    public int selectedMesoscaleDiscussionType = 0;
    public static final String[] MESO_DISC_TYPES = {
            "Severe potential",
            "Watch discussion"
    };
    public int selectedMesoscaleDiscussionProbability = 5;

    private int     phase      = 0;
    private double  freeDotX, freeDotY;
    private double  dotAX, dotAY;
    private int     dotAFrame  = -1;
    private long    dotAScan   = -1L;
    private double  dotBX, dotBY;
    private int     dotBFrame  = -1;
    private long    dotBScan   = -1L;
    private double  dotCX, dotCY;
    private int     dotCFrame  = -1;
    private long    dotCScan   = -1L;
    private int     activeDotNumber = 1;

    private double  dragCurrentX, dragCurrentY;

    private double  velX = 0, velY = 0;
    private double  dispVelX = 0, dispVelY = 0;
    private double  dispDotAX = 0, dispDotAY = 0;
    private int     dispDotAFrame = -1;
    private long    dispDotAScan = -1L;
    private double  dispDotBX = 0, dispDotBY = 0;
    private int     dispDotBFrame = -1;
    private long    dispDotBScan = -1L;
    private double  dispDotCX = 0, dispDotCY = 0;
    private int     dispDotCFrame = -1;
    private long    dispDotCScan = -1L;
    private int     dispActiveDotNumber = 1;

    private int     draggingDotIdx = -1;
    public int warningDurationMinutes = 1;
    private boolean durationDropdownOpen = false;

    private long    placedGameTime  = -1L;
    private long    placedRadarScan = -1L;
    private long    lastRadarScan   = -1L;

    private boolean polyCreated     = false;
    private final double[] polyXs   = new double[MAX_POLY_VERTS];
    private final double[] polyYs   = new double[MAX_POLY_VERTS];
    private int     polyVertexCount = 0;
    private int     draggingVertex  = -1;
    private boolean warnedAreaVisible = true;

    private final Set<String> selectedWatchCountyIds = new LinkedHashSet<>();
    private final Set<String> selectedWfoCountyIds = new LinkedHashSet<>();

    public enum CountyHatchOverride { AUTO, EXCLUDED, FORCE_FULL }
    private final Map<String, CountyHatchOverride> countyHatchOverrides = new LinkedHashMap<>();
    private final Map<String, double[]> cachedCountyLabelAnchors = new HashMap<>();
    private boolean countyLabelCacheDirty = true;

    private final List<double[]> cachedHatchDots = new ArrayList<>();
    private boolean hatchDotsCacheDirty = true;
    private double cachedHatchWorldStep = -1.0;

    private double lineHalfWidth = POLY_HALF_W_START;

    private int tbBtnX, tbBtnY, tbBtnW, tbBtnH;
    private int btnFirstX, btnFirstY, btnFirstW, btnFirstH;
    private int btnPrevX,  btnPrevY,  btnPrevW,  btnPrevH;
    private int btnNextX,  btnNextY,  btnNextW,  btnNextH;
    private int btnLastX,  btnLastY,  btnLastW,  btnLastH;

    private int initW, initH, initTopOffset;

    private double radarPanX = 0, radarPanY = 0;
    private double radarZoom = 1.0;
    int mapAreaY = 0, mapWidth = 0, mapHeight = 0;

    private java.util.Map<String, int[]> checkboxPositions = new java.util.HashMap<>();

    private WarningTextGenerator textGenerator = new WarningTextGenerator(this);

    private String editingServerWarningId = null;
    private long editingExpiresTimeMs = 0L;

    public boolean isOpen() {
        return open;
    }

    public boolean isEditingWarning() {
        return editingServerWarningId != null && !editingServerWarningId.isEmpty();
    }

    public String getEditingServerWarningId() {
        return editingServerWarningId;
    }

    public long getEditingExpiresTimeMs() {
        return editingExpiresTimeMs;
    }

    public int getActiveWfoProduct() {
        if (selectedProduct >= 4) {
            return Math.max(4, Math.min(9, selectedOtherProduct));
        }
        return Math.max(0, Math.min(3, selectedProduct));
    }

    public boolean isSpcCycloneMode() {
        return isSpcWatchMode() && (selectedProduct == 4 || selectedProduct == 5 || selectedProduct == 6);
    }

    public boolean isWfoCountyProduct() {
        if (isSpcWatchMode()) return false;
        int active = getActiveWfoProduct();
        return active == 4 || active == 6 || active == 7 || active == 8 || active == 9;
    }

    public boolean isWfoCycloneMode() {
        int active = getActiveWfoProduct();
        return !isSpcWatchMode() && (active == 8 || active == 9);
    }

    public boolean usesLongWatchDurations() {
        if (isSpcWatchMode()) return true;
        int active = getActiveWfoProduct();
        return active == 4 || active == 6 || active == 7 || active == 8 || active == 9;
    }

    public boolean isCountyBasedProduct() {
        if (isSpcWatchMode()) return !isSpcCycloneMode();
        return isWfoCountyProduct();
    }

    public void beginEditingWarning(IssuedWarning w, String serverId) {
        if (w == null || serverId == null || serverId.isEmpty()) return;
        resetState();
        this.editingServerWarningId = serverId;
        this.editingExpiresTimeMs = w.getExpiresTime();
        this.open = true;

        int prod = w.getProductType();
        if (prod >= 10) {
            this.selectedProduct = switch (prod) {
                case 10 -> 0;
                case 11 -> 1;
                case 12 -> 2;
                case 13 -> 3;
                case 14 -> 4;
                case 15 -> 5;
                case 16 -> 6;
                default -> 1;
            };
            this.selectedWatchType = (w.getWfAlertCode() == 2) ? 1 : 0;
            this.selectedWatchCountyIds.clear();
            if (prod != 14 && prod != 15 && prod != 16) {
                for (WorldCanvasData.County c : WorldMapTerrainCache.getClientCounties()) {
                    if (c.vertices.size() >= 3 && polygonIntersectsCounty(
                            w.getPolygonXs(), w.getPolygonYs(),
                            Math.min(w.getPolygonXs().length, w.getPolygonYs().length), c.vertices)) {
                        this.selectedWatchCountyIds.add(c.id);
                    }
                }
            }
        } else if (prod >= 4) {
            this.selectedProduct = 4;
            this.selectedOtherProduct = Math.max(4, Math.min(9, prod));
            this.selectedWinterLevel = (w.getWfAlertCode() == 2) ? 1 : 0;
            if (prod == 8 || prod == 9) {
                this.selectedCycloneCat = Math.max(0, Math.min(5, w.getWfAlertCode()));
            }
            if (prod != 5) {
                this.selectedWfoCountyIds.clear();
                for (WorldCanvasData.County c : WorldMapTerrainCache.getJurisdictionalCounties()) {
                    if (c.vertices.size() >= 3 && polygonIntersectsCounty(
                            w.getPolygonXs(), w.getPolygonYs(),
                            Math.min(w.getPolygonXs().length, w.getPolygonYs().length), c.vertices)) {
                        this.selectedWfoCountyIds.add(c.id);
                    }
                }
            }
        } else {
            this.selectedProduct = Math.max(0, Math.min(3, prod));
            if (prod == 0) {
                this.selectedTorType = Math.max(0, Math.min(3, w.getWfAlertCode()));
            } else {
                this.selectedBasis = Math.max(0, Math.min(5, w.getWfAlertCode()));
            }
        }

        String text = w.getWarningText() != null ? w.getWarningText().toUpperCase(java.util.Locale.ROOT) : "";
        this.tornadoTag = text.contains("TORNADO...POSSIBLE");
        this.observedHail = text.contains("HAIL THREAT...OBSERVED");
        this.observedWind = text.contains("WIND THREAT...OBSERVED");
        if (prod == 16) {
            for (int i = 0; i < MESO_DISC_TYPES.length; i++) {
                if (text.contains("CONCERNING..." + MESO_DISC_TYPES[i].toUpperCase(Locale.ROOT) + "...")) {
                    this.selectedMesoscaleDiscussionType = i;
                }
            }
            for (int probability : new int[]{5, 20, 40, 60, 80, 95}) {
                if (text.contains("PROBABILITY OF WATCH ISSUANCE..." + probability + " PERCENT")) {
                    this.selectedMesoscaleDiscussionProbability = probability;
                }
            }
        }

        if      (text.contains("MAX WIND GUST...100")) this.selectedWind = 5;
        else if (text.contains("MAX WIND GUST...90")) this.selectedWind = 4;
        else if (text.contains("MAX WIND GUST...80")) this.selectedWind = 3;
        else if (text.contains("MAX WIND GUST...70")) this.selectedWind = 2;
        else if (text.contains("MAX WIND GUST...60")) this.selectedWind = 1;

        if      (text.contains("MAX HAIL SIZE...5.00")) this.selectedHail = 12;
        else if (text.contains("MAX HAIL SIZE...4.50")) this.selectedHail = 11;
        else if (text.contains("MAX HAIL SIZE...4.00")) this.selectedHail = 10;
        else if (text.contains("MAX HAIL SIZE...3.00")) this.selectedHail = 9;
        else if (text.contains("MAX HAIL SIZE...2.75")) this.selectedHail = 8;
        else if (text.contains("MAX HAIL SIZE...2.50")) this.selectedHail = 7;
        else if (text.contains("MAX HAIL SIZE...2.00")) this.selectedHail = 6;
        else if (text.contains("MAX HAIL SIZE...1.75")) this.selectedHail = 5;
        else if (text.contains("MAX HAIL SIZE...1.50")) this.selectedHail = 4;
        else if (text.contains("MAX HAIL SIZE...1.25")) this.selectedHail = 3;
        else if (text.contains("MAX HAIL SIZE...1.00")) this.selectedHail = 2;
        else if (text.contains("MAX HAIL SIZE...0.25")) this.selectedHail = 1;
        else this.selectedHail = 0;

        double[] xs = w.getPolygonXs();
        double[] ys = w.getPolygonYs();
        if ((!isSpcWatchMode() || isSpcCycloneMode()) && !isWfoCountyProduct() && xs != null && ys != null) {
            List<double[]> rawPts = new ArrayList<>();
            for (int i = 0; i < Math.min(xs.length, ys.length); i++) {
                if (Double.isNaN(xs[i]) || Double.isNaN(ys[i])) break;
                rawPts.add(new double[]{xs[i], ys[i]});
            }
            if (rawPts.size() >= 3) {
                List<double[]> cleaned = simplifyPolygonVertices(rawPts, Math.min(16, MAX_POLY_VERTS));
                int count = Math.min(cleaned.size(), MAX_POLY_VERTS);
                for (int i = 0; i < count; i++) {
                    polyXs[i] = cleaned.get(i)[0];
                    polyYs[i] = cleaned.get(i)[1];
                }
                polyVertexCount = count;
                polyCreated = true;
                countyLabelCacheDirty = true;
                hatchDotsCacheDirty = true;
                selectedEditMode = 0;
                double cx = 0, cy = 0;
                for (int i = 0; i < count; i++) {
                    cx += polyXs[i];
                    cy += polyYs[i];
                }
                freeDotX = cx / count;
                freeDotY = cy / count;
                dotAX = freeDotX;
                dotAY = freeDotY;
                dotAScan = getLiveScan();
                dispDotAX = freeDotX;
                dispDotAY = freeDotY;
                dispDotAScan = dotAScan;
                dispVelX = 0.001;
                dispVelY = 0.0;
                phase = 2;
            }
        }
    }

    public boolean isSpcWatchMode() {
        return BroadcasterAwipsClientNetwork.isSpcMode();
    }

    public int getEffectiveDurationMinutes() {
        if (usesLongWatchDurations()) {
            int idx = Math.max(0, Math.min(WATCH_DURATION_OPTIONS.length - 1, warningDurationMinutes - 1));
            return WATCH_DURATION_OPTIONS[idx];
        }
        return warningDurationMinutes * 2;
    }

    public Set<String> getSelectedWatchCountyIds() {
        if (!isSpcWatchMode() || isSpcCycloneMode()) {
            selectedWatchCountyIds.clear();
        }
        return Collections.unmodifiableSet(selectedWatchCountyIds);
    }

    public boolean toggleWatchCountyAt(double worldX, double worldZ) {
        if (!isSpcWatchMode() || isSpcCycloneMode() || !open) return false;
        List<WorldCanvasData.County> allCounties = WorldMapTerrainCache.getClientCounties();
        for (int i = allCounties.size() - 1; i >= 0; i--) {
            WorldCanvasData.County c = allCounties.get(i);
            if (c.vertices.size() >= 3 && pointInCounty(worldX, worldZ, c.vertices)) {
                if (selectedWatchCountyIds.contains(c.id)) {
                    selectedWatchCountyIds.remove(c.id);
                } else {
                    selectedWatchCountyIds.add(c.id);
                }
                return true;
            }
        }
        return false;
    }

    public void clearWatchCounties() {
        selectedWatchCountyIds.clear();
    }

    public CountyHatchOverride getCountyHatchOverride(String countyId) {
        return countyHatchOverrides.getOrDefault(countyId, CountyHatchOverride.AUTO);
    }

    public List<WorldCanvasData.County> getWarnedJurisdictionalCounties() {
        List<WorldCanvasData.County> cwaCounties = WorldMapTerrainCache.getJurisdictionalCounties();
        if (cwaCounties.isEmpty()) return List.of();

        if (isWfoCountyProduct()) {
            List<WorldCanvasData.County> result = new ArrayList<>();
            for (WorldCanvasData.County c : cwaCounties) {
                if (c.vertices.size() >= 3 && selectedWfoCountyIds.contains(c.id)) {
                    result.add(c);
                }
            }
            return result;
        }

        List<WorldCanvasData.County> result = new ArrayList<>();
        for (WorldCanvasData.County c : cwaCounties) {
            if (c.vertices.size() < 3) continue;
            CountyHatchOverride ov = getCountyHatchOverride(c.id);
            if (ov == CountyHatchOverride.EXCLUDED) {
                continue;
            }
            if (ov == CountyHatchOverride.FORCE_FULL) {
                result.add(c);
                continue;
            }
            if (polyCreated && polyVertexCount >= 3) {
                if (polygonIntersectsCounty(polyXs, polyYs, polyVertexCount, c.vertices)) {
                    result.add(c);
                }
            } else if (pointInCounty(getCurrentStormX(), getCurrentStormZ(), c.vertices)) {
                result.add(c);
            }
        }
        return result;
    }

    public boolean toggleWfoCountyAt(double worldX, double worldZ) {
        if (!isWfoCountyProduct() || !open) return false;
        List<WorldCanvasData.County> cwaCounties = WorldMapTerrainCache.getJurisdictionalCounties();
        for (int i = cwaCounties.size() - 1; i >= 0; i--) {
            WorldCanvasData.County c = cwaCounties.get(i);
            if (c.vertices.size() >= 3 && pointInCounty(worldX, worldZ, c.vertices)) {
                if (!selectedWfoCountyIds.remove(c.id)) {
                    selectedWfoCountyIds.add(c.id);
                }
                return true;
            }
        }
        return false;
    }

    public Set<String> getSelectedWfoCountyIds() {
        if (!isWfoCountyProduct()) {
            selectedWfoCountyIds.clear();
        }
        return Collections.unmodifiableSet(selectedWfoCountyIds);
    }

    public boolean toggleWarnCountyAt(double worldX, double worldZ) {
        if (isSpcWatchMode() || !polyCreated || polyVertexCount < 3) return false;
        List<WorldCanvasData.County> cwaCounties = WorldMapTerrainCache.getJurisdictionalCounties();
        for (int i = cwaCounties.size() - 1; i >= 0; i--) {
            WorldCanvasData.County c = cwaCounties.get(i);
            if (c.vertices.size() < 3 || !pointInCounty(worldX, worldZ, c.vertices)) continue;

            CountyHatchOverride current = getCountyHatchOverride(c.id);
            boolean insidePoly = pointInPolygon(worldX, worldZ);

            if (current == CountyHatchOverride.EXCLUDED) {
                countyHatchOverrides.remove(c.id);
            } else if (current == CountyHatchOverride.FORCE_FULL) {
                if (insidePoly) {
                    countyHatchOverrides.put(c.id, CountyHatchOverride.EXCLUDED);
                } else {
                    countyHatchOverrides.remove(c.id);
                }
            } else {
                if (insidePoly) {
                    countyHatchOverrides.put(c.id, CountyHatchOverride.EXCLUDED);
                } else {
                    countyHatchOverrides.put(c.id, CountyHatchOverride.FORCE_FULL);
                }
            }
            countyLabelCacheDirty = true;
            hatchDotsCacheDirty = true;
            return true;
        }
        return false;
    }

    private boolean isPointInWarnedArea(double wx, double wz,
                                        List<WorldCanvasData.County> counties,
                                        double[] cMinX, double[] cMaxX, double[] cMinZ, double[] cMaxZ,
                                        boolean inPoly) {
        for (int c = 0; c < counties.size(); c++) {
            if (wx < cMinX[c] || wx > cMaxX[c] || wz < cMinZ[c] || wz > cMaxZ[c]) continue;
            WorldCanvasData.County county = counties.get(c);
            if (county.vertices.size() < 3 || !pointInCounty(wx, wz, county.vertices)) continue;

            CountyHatchOverride ov = getCountyHatchOverride(county.id);
            if (ov == CountyHatchOverride.EXCLUDED) return false;
            if (ov == CountyHatchOverride.FORCE_FULL) return true;
            return inPoly;
        }
        return false;
    }

    public List<WorldCanvasData.County> getSelectedWatchCounties() {
        if (!isSpcWatchMode() || isSpcCycloneMode() || selectedWatchCountyIds.isEmpty()) return List.of();
        List<WorldCanvasData.County> result = new ArrayList<>();
        for (WorldCanvasData.County c : WorldMapTerrainCache.getClientCounties()) {
            if (selectedWatchCountyIds.contains(c.id)) {
                result.add(c);
            }
        }
        return result;
    }

    public double[][] buildEffectivePolygon() {
        if (isWfoCountyProduct()) {
            List<WorldCanvasData.County> wfoCounties = getWarnedJurisdictionalCounties();
            if (wfoCounties.isEmpty()) return null;
            List<Double> xs = new ArrayList<>();
            List<Double> zs = new ArrayList<>();
            for (WorldCanvasData.County county : wfoCounties) {
                if (county.vertices.size() < 3) continue;
                if (!xs.isEmpty()) {
                    xs.add(Double.NaN);
                    zs.add(Double.NaN);
                }
                for (WorldCanvasData.Vertex v : county.vertices) {
                    xs.add((double) v.x());
                    zs.add((double) v.z());
                }
            }
            if (xs.size() >= 3) {
                double[] outX = new double[xs.size()];
                double[] outZ = new double[zs.size()];
                for (int i = 0; i < xs.size(); i++) {
                    outX[i] = xs.get(i);
                    outZ[i] = zs.get(i);
                }
                return new double[][]{outX, outZ};
            }
            return null;
        }

        if (polyCreated && polyVertexCount >= 3) {
            if (isSpcCycloneMode()) {
                return new double[][]{
                        Arrays.copyOf(polyXs, polyVertexCount),
                        Arrays.copyOf(polyYs, polyVertexCount)
                };
            }
            List<WorldCanvasData.County> cwaCounties = WorldMapTerrainCache.getJurisdictionalCounties();
            if (!cwaCounties.isEmpty()) {
                return computeWarnedAreaPolygon();
            }
            return new double[][]{
                    Arrays.copyOf(polyXs, polyVertexCount),
                    Arrays.copyOf(polyYs, polyVertexCount)
            };
        }
        List<WorldCanvasData.County> watchCounties = getSelectedWatchCounties();
        if (!watchCounties.isEmpty()) {
            List<Double> xs = new ArrayList<>();
            List<Double> zs = new ArrayList<>();
            for (int c = 0; c < watchCounties.size(); c++) {
                WorldCanvasData.County county = watchCounties.get(c);
                if (county.vertices.size() < 3) continue;
                if (!xs.isEmpty()) {
                    xs.add(Double.NaN);
                    zs.add(Double.NaN);
                }
                for (WorldCanvasData.Vertex v : county.vertices) {
                    xs.add((double) v.x());
                    zs.add((double) v.z());
                }
            }
            if (xs.size() >= 3) {
                double[] outX = new double[xs.size()];
                double[] outZ = new double[zs.size()];
                for (int i = 0; i < xs.size(); i++) {
                    outX[i] = xs.get(i);
                    outZ[i] = zs.get(i);
                }
                return new double[][]{outX, outZ};
            }
        }
        return null;
    }

    public int getEffectiveProductCode() {
        if (isSpcWatchMode()) {
            return switch (selectedProduct) {
                case 0 -> 10;
                case 1 -> 11;
                case 2 -> 12;
                case 3 -> 13;
                case 4 -> 14;
                case 5 -> 15;
                case 6 -> 16;
                default -> 11;
            };
        }
        return getActiveWfoProduct();
    }

    private void syncProductSelectionForMode() {
        if (isSpcWatchMode()) {
            if (selectedProduct < 0 || selectedProduct > 6) {
                selectedProduct = 1;
            }
            if (isSpcCycloneMode()) {
                selectedWatchCountyIds.clear();
            }
        } else {
            selectedWatchCountyIds.clear();
            if (selectedProduct < 0 || selectedProduct > 4) {
                selectedProduct = 1;
            }
            if (selectedOtherProduct < 4 || selectedOtherProduct > 9) {
                selectedOtherProduct = 4;
            }
        }
    }

    private long getCurrentGameTime() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return mc.level.getGameTime();
        }
        return System.currentTimeMillis() / 50L;
    }

    private long getLiveScan() {
        long baseTicks = (lastRadarScan > 0) ? lastRadarScan : getCurrentGameTime();
        return baseTicks / FRAME_INTERVAL_TICKS;
    }

    private long getCurrentViewedScan() {
        return getLiveScan() + (currentFrame - totalFrames);
    }

    private int getSecondsUntilRefresh() {
        if (lastRadarScan <= 0) return 15;
        long elapsed = getCurrentGameTime() - lastRadarScan;
        long remaining = FRAME_INTERVAL_TICKS - (elapsed % FRAME_INTERVAL_TICKS);
        return (int) Math.max(1, Math.ceil(remaining / 20.0));
    }

    private long getRefreshesPassed() {
        if (placedGameTime < 0) return 0;
        long fromScan = 0;
        if (lastRadarScan > 0 && placedRadarScan > 0 && lastRadarScan > placedRadarScan) {
            fromScan = (lastRadarScan - placedRadarScan) / FRAME_INTERVAL_TICKS;
        }
        long fromTime = (getCurrentGameTime() - placedGameTime) / FRAME_INTERVAL_TICKS;
        return Math.max(fromScan, fromTime);
    }

    public long getFrameGameTime(long currentLevelGameTime) {
        long quantizedLiveTime = (currentLevelGameTime / FRAME_INTERVAL_TICKS) * FRAME_INTERVAL_TICKS;
        long frameOffsetTicks = (long)(currentFrame - totalFrames) * FRAME_INTERVAL_TICKS;
        return quantizedLiveTime + frameOffsetTicks;
    }

    private String getFormattedFrameTime() {
        long currentMs = System.currentTimeMillis();
        long frameMs = currentMs + (long) ((currentFrame - totalFrames) * FRAME_INTERVAL_SECONDS * 1000.0);
        java.time.Instant instant = java.time.Instant.ofEpochMilli(frameMs);
        java.time.ZonedDateTime zdt = instant.atZone(java.time.ZoneOffset.UTC);
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("HH:mm 'UTC' E dd-MMM", java.util.Locale.US);
        return zdt.format(formatter);
    }

    public void init(int screenWidth, int screenHeight, int topOffset) {
        initW = screenWidth; initH = screenHeight; initTopOffset = topOffset;
        freeDotX = 0;
        freeDotY = 0;
        panelX   = 6;
        panelY   = topOffset + 4;
        mapAreaY = topOffset;

        int maxAvailW = Math.max(260, (int) ((screenWidth - 12) / PANEL_SCALE));
        int maxAvailH = Math.max(180, (int) ((screenHeight - topOffset - 10) / PANEL_SCALE));

        panelW = Math.min(maxAvailW, Math.max(320, (int) ((screenWidth * 0.34) / PANEL_SCALE)));
        panelH = Math.min(maxAvailH, Math.max(300, (int) ((screenHeight * 0.72) / PANEL_SCALE)));
    }

    public void setRadarTransform(double panX, double panY, double zoom, int mapW, int mapH, int mapY, long lastScan) {
        this.radarPanX = panX;
        this.radarPanY = panY;
        this.radarZoom = zoom;
        this.mapWidth = mapW;
        this.mapHeight = mapH;
        this.mapAreaY = mapY;
        this.lastRadarScan = lastScan;
    }

    private double worldToScreenX(double wx) {
        return (mapWidth / 2.0) + (wx - radarPanX) * radarZoom;
    }

    private double worldToScreenY(double wy) {
        return mapAreaY + (mapHeight / 2.0) + (wy - radarPanY) * radarZoom;
    }

    public double screenToWorldX(double sx) {
        return radarPanX + (sx - mapWidth/2.0) / radarZoom;
    }

    public double screenToWorldY(double sy) {
        return radarPanY + ((sy - mapAreaY - mapHeight/2.0) / radarZoom);
    }

    public double[] getPolygonXs() {
        return polyXs;
    }

    public double[] getPolygonYs() {
        return polyYs;
    }

    public int getPolygonVertexCount() {
        return polyVertexCount;
    }

    public double getCurrentStormX() {
        if (polyCreated && polyVertexCount >= 3) {
            double sumX = 0;
            for (int i = 0; i < polyVertexCount; i++) sumX += polyXs[i];
            return sumX / polyVertexCount;
        }
        if (isSpcWatchMode() && phase == 0 && !selectedWatchCountyIds.isEmpty()) {
            double sumX = 0;
            int count = 0;
            for (WorldCanvasData.County c : getSelectedWatchCounties()) {
                for (WorldCanvasData.Vertex v : c.vertices) {
                    sumX += v.x();
                    count++;
                }
            }
            if (count > 0) return sumX / count;
        }
        return activeDotX();
    }

    public double getCurrentStormZ() {
        if (polyCreated && polyVertexCount >= 3) {
            double sumZ = 0;
            for (int i = 0; i < polyVertexCount; i++) sumZ += polyYs[i];
            return sumZ / polyVertexCount;
        }
        if (isSpcWatchMode() && phase == 0 && !selectedWatchCountyIds.isEmpty()) {
            double sumZ = 0;
            int count = 0;
            for (WorldCanvasData.County c : getSelectedWatchCounties()) {
                for (WorldCanvasData.Vertex v : c.vertices) {
                    sumZ += v.z();
                    count++;
                }
            }
            if (count > 0) return sumZ / count;
        }
        return activeDotY();
    }

    public double getMotionVelX() {
        return dispVelX;
    }

    public double getMotionVelZ() {
        return dispVelY;
    }

    public boolean hasStatus() {
        return phase > 0 || open || !selectedWatchCountyIds.isEmpty() || !selectedWfoCountyIds.isEmpty() || polyCreated;
    }

    public void toggleOpen() {
        open = !open;
        syncProductSelectionForMode();

        if (open && phase == 0) {
            this.freeDotX = radarPanX;
            this.freeDotY = radarPanY;
        }
    }

    public int  getCurrentFrame() { return currentFrame; }
    public int  getTotalFrames()  { return totalFrames; }
    public void firstFrame()      { currentFrame = 1; }
    public void prevFrame()       { if (currentFrame > 1) currentFrame--; }
    public void nextFrame()       { if (currentFrame < totalFrames) currentFrame++; }
    public void lastFrame()       { currentFrame = totalFrames; }

    public void setFrameNavBounds(int fx, int fy, int fw, int fh, int px, int py, int pw, int ph,
                                  int nx, int ny, int nw, int nh, int lx, int ly, int lw, int lh) {
        btnFirstX=fx; btnFirstY=fy; btnFirstW=fw; btnFirstH=fh;
        btnPrevX=px;  btnPrevY=py;  btnPrevW=pw;  btnPrevH=ph;
        btnNextX=nx;  btnNextY=ny;  btnNextW=nw;  btnNextH=nh;
        btnLastX=lx;  btnLastY=ly;  btnLastW=lw;  btnLastH=lh;
    }

    public boolean mouseScrolled(double scrollY) {
        if (!open) return false;
        double mx = CaveUI.lastMouseX - panelX;
        double my = CaveUI.lastMouseY - panelY;
        if (mx < 0 || mx >= panelW * PANEL_SCALE || my < 0 || my >= panelH * PANEL_SCALE) {
            return false;
        }

        scrollOffset -= (int)(scrollY * 15);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        return true;
    }

    private void resetState() {
        phase=0; dotAFrame=-1; dotBFrame=-1; dotCFrame=-1;
        dotAScan=-1L; dotBScan=-1L; dotCScan=-1L;
        activeDotNumber = 1;
        velX=0; velY=0; dispVelX=0; dispVelY=0;
        dispDotAX=0; dispDotAY=0; dispDotAFrame=-1; dispDotAScan=-1L;
        dispDotBX=0; dispDotBY=0; dispDotBFrame=-1; dispDotBScan=-1L;
        dispDotCX=0; dispDotCY=0; dispDotCFrame=-1; dispDotCScan=-1L;
        dispActiveDotNumber = 1;
        polyCreated=false; polyVertexCount=0;
        selectedWatchCountyIds.clear();
        selectedWfoCountyIds.clear();
        countyHatchOverrides.clear();
        cachedCountyLabelAnchors.clear();
        cachedHatchDots.clear();
        draggingDotIdx=-1; draggingVertex=-1;
        freeDotX=0; freeDotY=0;
        placedGameTime=-1L; placedRadarScan=-1L;
        countyLabelCacheDirty = true;
        hatchDotsCacheDirty = true;

        editingServerWarningId = null;
        editingExpiresTimeMs = 0L;
    }

    public void renderMapElements(GuiGraphics g, Font font) {
        if (isSpcCycloneMode()) {
            renderCyclonePolygonAndCursor(g, font);
            return;
        }
        if (isWfoCountyProduct()) {
            return;
        }
        if (!isSpcWatchMode() && selectedTrackType == 1) {
            if (open) {
                renderLineOfStormsPreview(g, font);
            }
            return;
        }
        boolean showDot = !isSpcWatchMode();
        if (showDot && (open || phase >= 1)) renderDot(g, font);
        if (phase >= 2) renderVector(g, font);
    }

    private void renderLineOfStormsPreview(GuiGraphics g, Font font) {
        double worldX = activeDotX();
        double worldY = activeDotY();
        int lineX = (int) worldToScreenX(worldX);
        int centerY = (int) worldToScreenY(worldY);
        int topY = (int) worldToScreenY(worldY - lineHalfWidth);
        int bottomY = (int) worldToScreenY(worldY + lineHalfWidth);

        g.fill(lineX - 1, topY, lineX + 2, bottomY, BLACK);
        g.fill(lineX, topY, lineX + 1, bottomY, WHITE);

        drawEndpointDot(g, lineX, topY);
        drawEndpointDot(g, lineX, bottomY);

        String label = "Drag line to storm";
        int labelX = lineX + 10;
        int labelY = centerY - fh(font) / 2;
        g.drawString(font, label, labelX - 1, labelY, BLACK, false);
        g.drawString(font, label, labelX + 1, labelY, BLACK, false);
        g.drawString(font, label, labelX, labelY - 1, BLACK, false);
        g.drawString(font, label, labelX, labelY + 1, BLACK, false);
        g.drawString(font, label, labelX, labelY, WHITE, false);
    }

    private void drawEndpointDot(GuiGraphics g, int ix, int iy) {
        int r = 3;
        g.fill(ix - r, iy - r - 1, ix + r, iy + r + 1, BLACK);
        g.fill(ix - r - 1, iy - r, ix + r + 1, iy + r, BLACK);
        g.fill(ix - r, iy - r, ix + r, iy + r, WHITE);

        if (open && selectedEditMode != 0) {
            int rr = 7;
            g.fill(ix - rr - 1, iy - rr - 1, ix + rr + 1, iy - rr + 2, BLACK);
            g.fill(ix - rr - 1, iy + rr - 2, ix + rr + 1, iy + rr + 1, BLACK);
            g.fill(ix - rr - 1, iy - rr - 1, ix - rr + 2, iy + rr + 1, BLACK);
            g.fill(ix + rr - 2, iy - rr - 1, ix + rr + 1, iy + rr + 1, BLACK);

            g.fill(ix - rr, iy - rr, ix + rr, iy - rr + 1, WHITE);
            g.fill(ix - rr, iy + rr - 1, ix + rr, iy + rr, WHITE);
            g.fill(ix - rr, iy - rr, ix - rr + 1, iy + rr, WHITE);
            g.fill(ix + rr - 1, iy - rr, ix + rr, iy + rr, WHITE);
        }
    }

    private void renderCyclonePolygonAndCursor(GuiGraphics g, Font font) {
        if (polyVertexCount > 0) {
            if (polyCreated && polyVertexCount >= 3 && warnedAreaVisible && selectedProduct != 6) {
                renderPolygonDots(g, font);
            }
            int lineCount = polyCreated ? polyVertexCount : (polyVertexCount - 1);
            for (int i = 0; i < lineCount; i++) {
                int next = (i + 1) % polyVertexCount;
                double sx1 = worldToScreenX(polyXs[i]);
                double sy1 = worldToScreenY(polyYs[i]);
                double sx2 = worldToScreenX(polyXs[next]);
                double sy2 = worldToScreenY(polyYs[next]);
                drawOutlinedLine(g, (int) sx1, (int) sy1, (int) sx2, (int) sy2);
            }
            for (int i = 0; i < polyVertexCount; i++) {
                double sx = worldToScreenX(polyXs[i]);
                double sy = worldToScreenY(polyYs[i]);
                drawVertexTriangle(g, (int) sx, (int) sy);
            }
        }

        if (open && polyVertexCount < 3) {
            int cx = (int) CaveUI.lastMouseX;
            int cy = (int) CaveUI.lastMouseY;
            if (cy >= mapAreaY && !(hitPanel(cx, cy, 0, 0, panelW, panelH))) {
                String lbl = "Place at least three vertices (right click)";
                int tx = cx + 10;
                int ty = cy - fh(font) / 2;
                g.drawString(font, lbl, tx - 1, ty, BLACK, false);
                g.drawString(font, lbl, tx + 1, ty, BLACK, false);
                g.drawString(font, lbl, tx, ty - 1, BLACK, false);
                g.drawString(font, lbl, tx, ty + 1, BLACK, false);
                g.drawString(font, lbl, tx, ty, WHITE, false);
            }
        }
    }

    public void resetAndClose() {
        resetState();

        selectedProduct = 1;
        selectedOtherProduct = 4;
        otherDropdownOpen = false;
        selectedTrackType = 0;
        isLineOfStorms = false;
        selectedEditMode = 2;
        selectedThreats.clear();
        tornadoTag = false;
        observedHail = false;
        observedWind = false;
        additionalReports = false;
        selectedLocations = 1;
        torselectedCTAs.clear();
        torselectedCTAs.add(2);
        selectedCTAs.clear();
        selectedCTAs.add(1);
        torselectedSpecialCTAs.clear();
        selectedSpecialCTAs.clear();
        selectedMiscCTAs.clear();
        reportToLaw = false;
        selectedBasis = 0;
        selectedWind = 1;
        selectedHail = 0;
        selectedTorType = 1;
        selectedWatchType = 0;
        selectedWatchThreat = 1;
        selectedWatchCTA = 0;
        hazardTornado = false;
        hazardDamage = false;

        selectedSpsMode = 0;
        selectedSpsWind = 1;
        selectedSpsHail = 0;

        selectedWinterLevel = 0;
        selectedWinterSource = 0;
        selectedWinterSnow = 1;
        selectedWinterIce = 0;
        selectedWinterWind = 1;
        selectedWinterVis = 1;
        winterFlashFreeze = false;
        selectedWinterCTAs.clear();
        selectedWinterCTAs.add(0);

        selectedCycloneStatus = 0;
        selectedCycloneCat = 1;
        selectedCycloneSurge = 1;
        selectedCycloneCTAs.clear();
        selectedCycloneCTAs.add(0);

        selectedMesoscaleDiscussionType = 0;
        selectedMesoscaleDiscussionProbability = 5;

        warningDurationMinutes = 1;
        durationDropdownOpen = false;
        draggingPanel = false;
        resizingPanel = false;

        editingServerWarningId = null;
        editingExpiresTimeMs = 0L;

        this.open = false;
    }

    public void renderUIElements(GuiGraphics g, Font font, int mouseX, int mouseY, int sw, int sh) {
        CaveUI.lastMouseX = mouseX;
        CaveUI.lastMouseY = mouseY;
        syncProductSelectionForMode();
        if (open)        renderPanel(g, font, mouseX, mouseY, sw, sh);
        if (hasStatus()) renderBottomStatus(g, font, sw, sh);
        renderWarningTextScreen(g, mouseX, mouseY);
    }

    private void renderDot(GuiGraphics g, Font font) {
        double worldX = (draggingDotIdx == 0) ? dragCurrentX : activeDotX();
        double worldY = (draggingDotIdx == 0) ? dragCurrentY : activeDotY();
        int ix = (int) worldToScreenX(worldX);
        int iy = (int) worldToScreenY(worldY);
        int r = 3;

        g.fill(ix - r, iy - r - 1, ix + r, iy + r + 1, BLACK);
        g.fill(ix - r - 1, iy - r, ix + r + 1, iy + r, BLACK);

        g.fill(ix - r, iy - r, ix + r, iy + r, WHITE);

        if (open && selectedEditMode != 0) {
            int rr = 7;
            g.fill(ix - rr - 1, iy - rr - 1, ix + rr + 1, iy - rr + 2, BLACK);
            g.fill(ix - rr - 1, iy + rr - 2, ix + rr + 1, iy + rr + 1, BLACK);
            g.fill(ix - rr - 1, iy - rr - 1, ix - rr + 2, iy + rr + 1, BLACK);
            g.fill(ix + rr - 2, iy - rr - 1, ix + rr + 1, iy + rr + 1, BLACK);

            g.fill(ix - rr, iy - rr, ix + rr, iy - rr + 1, WHITE);
            g.fill(ix - rr, iy + rr - 1, ix + rr, iy + rr, WHITE);
            g.fill(ix - rr, iy - rr, ix - rr + 1, iy + rr, WHITE);
            g.fill(ix + rr - 1, iy - rr, ix + rr, iy + rr, WHITE);
        }

        if (phase < 2) {
            String lbl;
            int sec = getSecondsUntilRefresh();
            if (phase == 0) {
                lbl = "Drag me to storm";
            } else {
                long refreshesPassed = getRefreshesPassed();
                lbl = (refreshesPassed == 0)
                        ? "Drag me to storm again when radar refreshes (" + sec + "s)"
                        : "Drag me to storm again";
            }

            int tx = ix + 10;
            int ty = iy - fh(font) / 2;

            g.drawString(font, lbl, tx - 1, ty, BLACK, false);
            g.drawString(font, lbl, tx + 1, ty, BLACK, false);
            g.drawString(font, lbl, tx, ty - 1, BLACK, false);
            g.drawString(font, lbl, tx, ty + 1, BLACK, false);
            g.drawString(font, lbl, tx, ty, WHITE, false);

            String subLbl = "Middle-click me to immediately create a polygon";
            float subScale = 0.72f;
            int subX = (int) (tx / subScale);
            int subY = (int) ((ty + fh(font) + 2) / subScale);
            g.pose().pushMatrix();
            g.pose().scale(subScale, subScale);
            g.drawString(font, subLbl, subX - 1, subY, BLACK, false);
            g.drawString(font, subLbl, subX + 1, subY, BLACK, false);
            g.drawString(font, subLbl, subX, subY - 1, BLACK, false);
            g.drawString(font, subLbl, subX, subY + 1, BLACK, false);
            g.drawString(font, subLbl, subX, subY, 0xFFCCCCCC, false);
            g.pose().popMatrix();
        }
    }

    private void createInstantGenericPolygon() {
        double cx = activeDotX();
        double cy = activeDotY();
        long viewedScan = getCurrentViewedScan();

        dotAX = cx;
        dotAY = cy;
        dotBX = cx;
        dotBY = cy;
        dotCX = cx;
        dotCY = cy;
        dotAFrame = currentFrame;
        dotAScan = viewedScan;
        dotBFrame = currentFrame;
        dotBScan = viewedScan;
        activeDotNumber = 1;

        velX = 10.0;
        velY = 0.0;
        dispVelX = velX;
        dispVelY = velY;
        dispDotAX = dotAX;
        dispDotAY = dotAY;
        dispDotAFrame = dotAFrame;
        dispDotAScan = dotAScan;
        dispDotBX = dotBX;
        dispDotBY = dotBY;
        dispDotBFrame = dotBFrame;
        dispDotBScan = dotBScan;
        dispActiveDotNumber = 1;

        double halfW = POLY_HALF_W_START;
        double halfL = Math.max(POLY_HALF_W_END, warningDurationMinutes * 4 * 10.0 * POLY_LENGTH_SCALE * 0.5);

        polyXs[0] = cx - halfW; polyYs[0] = cy - halfW;
        polyXs[1] = cx + halfL; polyYs[1] = cy - halfL * 0.65;
        polyXs[2] = cx + halfL; polyYs[2] = cy + halfL * 0.65;
        polyXs[3] = cx - halfW; polyYs[3] = cy + halfW;

        polyVertexCount = 4;
        polyCreated = true;
        phase = 4;
        countyHatchOverrides.clear();
        countyLabelCacheDirty = true;
        hatchDotsCacheDirty = true;
    }

    private void drawOutlinedLine(GuiGraphics g, int x0, int y0, int x1, int y1) {
        drawLine(g, x0 - 1, y0, x1 - 1, y1, BLACK);
        drawLine(g, x0 + 1, y0, x1 + 1, y1, BLACK);
        drawLine(g, x0, y0 - 1, x1, y1 - 1, BLACK);
        drawLine(g, x0, y0 + 1, x1, y1 + 1, BLACK);
        drawLine(g, x0, y0, x1, y1, WHITE);
    }

    private void drawVertexTriangle(GuiGraphics g, int cx, int cy) {
        int s = (!isSpcCycloneMode() && selectedEditMode == 1) ? 2 : 5;
        drawOutlinedLine(g, cx-s, cy+s, cx+s, cy+s);
        drawOutlinedLine(g, cx+s, cy+s, cx,   cy-s);
        drawOutlinedLine(g, cx,   cy-s, cx-s, cy+s);
    }

    private void renderVector(GuiGraphics g, Font font) {
        if (dispVelX == 0 && dispVelY == 0) return;
        int framesUntilExpiry = (int) (warningDurationMinutes * 4 * VECTOR_LENGTH_SCALE);
        double dist = Math.sqrt(dispVelX * dispVelX + dispVelY * dispVelY);
        if (dist == 0) return;
        double nx = dispVelX / dist, ny = dispVelY / dist;
        double perpX = -ny, perpY = nx;

        long latestObsScan = (dispActiveDotNumber == 3) ? dispDotCScan : Math.max(dispDotAScan, dispDotBScan);
        long headScan = Math.max(getLiveScan(), latestObsScan);
        double startX = dispDotAX + (headScan - dispDotAScan) * dispVelX;
        double startY = dispDotAY + (headScan - dispDotAScan) * dispVelY;

        double lineStartX = startX - dispVelX;
        double lineStartY = startY - dispVelY;
        double sx1 = worldToScreenX(lineStartX);
        double sy1 = worldToScreenY(lineStartY);
        double endX = startX + dispVelX * framesUntilExpiry;
        double endY = startY + dispVelY * framesUntilExpiry;
        double sxExp = worldToScreenX(endX);
        double syExp = worldToScreenY(endY);
        drawOutlinedLine(g, (int)sx1, (int)sy1, (int)sxExp, (int)syExp);

        for (int f = -1; f <= framesUntilExpiry; f++) {
            double hx = startX + dispVelX * f;
            double hy = startY + dispVelY * f;
            if (Math.abs(hx) > 20000 || Math.abs(hy) > 20000) continue;
            double shx = worldToScreenX(hx);
            double shy = worldToScreenY(hy);
            double tickHalf = (f == 0) ? 6.5 : 5.0;
            drawOutlinedLine(g, (int)(shx - perpX * tickHalf), (int)(shy - perpY * tickHalf),
                    (int)(shx + perpX * tickHalf), (int)(shy + perpY * tickHalf));
        }

        double bx = sxExp - nx * 10, by2 = syExp - ny * 10;
        drawOutlinedLine(g, (int)sxExp, (int)syExp, (int)(bx + perpX * 6), (int)(by2 + perpY * 6));
        drawOutlinedLine(g, (int)sxExp, (int)syExp, (int)(bx - perpX * 6), (int)(by2 - perpY * 6));
        drawOutlinedLine(g, (int)(bx + perpX * 6), (int)(by2 + perpY * 6), (int)(bx - perpX * 6), (int)(by2 - perpY * 6));

        if (polyCreated) {
            if (warnedAreaVisible) renderPolygonDots(g, font);
            for (int i = 0; i < polyVertexCount; i++) {
                int next = (i + 1) % polyVertexCount;
                double sx_i = worldToScreenX(polyXs[i]);
                double sy_i = worldToScreenY(polyYs[i]);
                double sx_next = worldToScreenX(polyXs[next]);
                double sy_next = worldToScreenY(polyYs[next]);
                drawOutlinedLine(g, (int)sx_i, (int)sy_i, (int)sx_next, (int)sy_next);
            }
            for (int i = 0; i < polyVertexCount; i++) {
                double sx = worldToScreenX(polyXs[i]);
                double sy = worldToScreenY(polyYs[i]);
                drawVertexTriangle(g, (int)sx, (int)sy);
            }
        }
    }

    private void renderPolygonDots(GuiGraphics g, Font font) {
        double targetWorldStep = 12.0 / Math.max(0.05, radarZoom);
        double worldStep = 25.0;
        while (worldStep < targetWorldStep) {
            worldStep *= 2.0;
        }
        while (worldStep > targetWorldStep * 2.0 && worldStep > 25.0) {
            worldStep *= 0.5;
        }

        if (hatchDotsCacheDirty || Math.abs(worldStep - cachedHatchWorldStep) > 1e-6) {
            cachedHatchDots.clear();
            cachedHatchWorldStep = worldStep;
            hatchDotsCacheDirty = false;

            List<WorldCanvasData.County> cwaCounties = isSpcCycloneMode()
                    ? WorldMapTerrainCache.getClientCounties()
                    : WorldMapTerrainCache.getJurisdictionalCounties();

            double polyMinWx = Double.POSITIVE_INFINITY, polyMaxWx = Double.NEGATIVE_INFINITY;
            double polyMinWz = Double.POSITIVE_INFINITY, polyMaxWz = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < polyVertexCount; i++) {
                if (polyXs[i] < polyMinWx) polyMinWx = polyXs[i];
                if (polyXs[i] > polyMaxWx) polyMaxWx = polyXs[i];
                if (polyYs[i] < polyMinWz) polyMinWz = polyYs[i];
                if (polyYs[i] > polyMaxWz) polyMaxWz = polyYs[i];
            }

            double boundsMinWx = polyMinWx;
            double boundsMaxWx = polyMaxWx;
            double boundsMinWz = polyMinWz;
            double boundsMaxWz = polyMaxWz;

            int totalCounties = cwaCounties.size();
            List<WorldCanvasData.County> activeCounties = new ArrayList<>();
            double[] cMinX = new double[totalCounties];
            double[] cMaxX = new double[totalCounties];
            double[] cMinZ = new double[totalCounties];
            double[] cMaxZ = new double[totalCounties];
            CountyHatchOverride[] cOverrides = new CountyHatchOverride[totalCounties];

            int activeCount = 0;
            for (WorldCanvasData.County county : cwaCounties) {
                List<WorldCanvasData.Vertex> verts = county.vertices;
                if (verts.size() < 3) continue;

                CountyHatchOverride ov = isSpcCycloneMode()
                        ? CountyHatchOverride.AUTO
                        : getCountyHatchOverride(county.id);

                double x0 = Double.POSITIVE_INFINITY, x1 = Double.NEGATIVE_INFINITY;
                double z0 = Double.POSITIVE_INFINITY, z1 = Double.NEGATIVE_INFINITY;
                for (WorldCanvasData.Vertex v : verts) {
                    double vx = v.x(), vz = v.z();
                    if (vx < x0) x0 = vx;
                    if (vx > x1) x1 = vx;
                    if (vz < z0) z0 = vz;
                    if (vz > z1) z1 = vz;
                }

                boolean overlapsPoly = !(x1 < polyMinWx || x0 > polyMaxWx || z1 < polyMinWz || z0 > polyMaxWz);
                if (!overlapsPoly && ov != CountyHatchOverride.FORCE_FULL) {
                    continue;
                }

                if (ov == CountyHatchOverride.FORCE_FULL) {
                    if (x0 < boundsMinWx) boundsMinWx = x0;
                    if (x1 > boundsMaxWx) boundsMaxWx = x1;
                    if (z0 < boundsMinWz) boundsMinWz = z0;
                    if (z1 > boundsMaxWz) boundsMaxWz = z1;
                }

                activeCounties.add(county);
                cMinX[activeCount] = x0;
                cMaxX[activeCount] = x1;
                cMinZ[activeCount] = z0;
                cMaxZ[activeCount] = z1;
                cOverrides[activeCount] = ov;
                activeCount++;
            }

            if (activeCount > 0) {
                double startWx = Math.floor(boundsMinWx / worldStep) * worldStep;
                double startWz = Math.floor(boundsMinWz / worldStep) * worldStep;

                for (double wz = startWz; wz <= boundsMaxWz; wz += worldStep) {
                    for (double wx = startWx; wx <= boundsMaxWx; wx += worldStep) {
                        boolean inPoly = pointInPolygon(wx, wz);
                        if (isSpcCycloneMode()) {
                            if (inPoly && !isPointInCwa(wx, wz, activeCounties, cMinX, cMaxX, cMinZ, cMaxZ)) {
                                cachedHatchDots.add(new double[]{wx, wz});
                            }
                        } else if (isPointInWarnedAreaFast(wx, wz, activeCounties, activeCount, cMinX, cMaxX, cMinZ, cMaxZ, cOverrides, inPoly)) {
                            cachedHatchDots.add(new double[]{wx, wz});
                        }
                    }
                }
            }
        }

        for (int i = 0, n = cachedHatchDots.size(); i < n; i++) {
            double[] pt = cachedHatchDots.get(i);
            int sx = (int) Math.round(worldToScreenX(pt[0]));
            int sy = (int) Math.round(worldToScreenY(pt[1]));
            if (sx >= 0 && sx < mapWidth && sy >= mapAreaY && sy < mapAreaY + mapHeight) {
                g.fill(sx, sy, sx + 1, sy + 1, WHITE);
            }
        }

        if (!isSpcCycloneMode()) {
            renderWarnedCountyLabels(g, font);
        }
    }

    private void renderWarnedCountyLabels(GuiGraphics g, Font font) {
        List<WorldCanvasData.County> warned = getWarnedJurisdictionalCounties();
        if (warned.isEmpty()) return;

        if (countyLabelCacheDirty) {
            cachedCountyLabelAnchors.clear();
            for (WorldCanvasData.County county : warned) {
                double[] anchor = findCountyWLabelAnchor(county);
                if (anchor != null) {
                    cachedCountyLabelAnchors.put(county.id, anchor);
                }
            }
            countyLabelCacheDirty = false;
        }

        int wWidth = font.width("W");
        int wHeight = fh(font);

        for (WorldCanvasData.County county : warned) {
            double[] anchor = cachedCountyLabelAnchors.get(county.id);
            if (anchor == null) continue;
            int sx = (int) Math.round(worldToScreenX(anchor[0])) - wWidth / 2;
            int sy = (int) Math.round(worldToScreenY(anchor[1])) - wHeight / 2;

            g.drawString(font, "W", sx - 1, sy, BLACK, false);
            g.drawString(font, "W", sx + 1, sy, BLACK, false);
            g.drawString(font, "W", sx, sy - 1, BLACK, false);
            g.drawString(font, "W", sx, sy + 1, BLACK, false);
            g.drawString(font, "W", sx, sy, WHITE, false);
        }
    }

    private boolean isPointInWarnedAreaFast(double wx, double wz,
                                            List<WorldCanvasData.County> counties, int count,
                                            double[] cMinX, double[] cMaxX, double[] cMinZ, double[] cMaxZ,
                                            CountyHatchOverride[] overrides, boolean inPoly) {
        for (int c = 0; c < count; c++) {
            if (wx < cMinX[c] || wx > cMaxX[c] || wz < cMinZ[c] || wz > cMaxZ[c]) continue;
            CountyHatchOverride ov = overrides[c];
            if (ov == CountyHatchOverride.EXCLUDED) continue;
            if (ov == CountyHatchOverride.AUTO && !inPoly) continue;

            WorldCanvasData.County county = counties.get(c);
            if (pointInCounty(wx, wz, county.vertices)) {
                return true;
            }
        }
        return false;
    }

    private double[] findCountyWLabelAnchor(WorldCanvasData.County county) {
        List<WorldCanvasData.Vertex> verts = county.vertices;
        if (verts.size() < 3) return null;

        if (polyCreated && polyVertexCount >= 3) {
            double polyCx = 0, polyCz = 0;
            for (int i = 0; i < polyVertexCount; i++) {
                polyCx += polyXs[i];
                polyCz += polyYs[i];
            }
            polyCx /= polyVertexCount;
            polyCz /= polyVertexCount;

            double insetWorld = 10.0 / Math.max(0.05, radarZoom);
            List<double[]> candidateAnchors = new ArrayList<>();

            for (int i = 0; i < polyVertexCount; i++) {
                int next = (i + 1) % polyVertexCount;
                double x1 = polyXs[i], z1 = polyYs[i];
                double x2 = polyXs[next], z2 = polyYs[next];
                double dx = x2 - x1, dz = z2 - z1;
                double len = Math.hypot(dx, dz);
                if (len < 1e-6) continue;

                double nx = -dz / len;
                double nz = dx / len;
                double midEdgeX = (x1 + x2) * 0.5;
                double midEdgeZ = (z1 + z2) * 0.5;
                if ((polyCx - midEdgeX) * nx + (polyCz - midEdgeZ) * nz < 0) {
                    nx = -nx;
                    nz = -nz;
                }

                for (int s = 1; s <= 16; s++) {
                    double t = s / 17.0;
                    double bx = x1 + dx * t;
                    double bz = z1 + dz * t;
                    if (!pointInCounty(bx, bz, verts)) continue;

                    double ix = bx + nx * insetWorld;
                    double iz = bz + nz * insetWorld;
                    if (pointInPolygon(ix, iz) && pointInCounty(ix, iz, verts)) {
                        candidateAnchors.add(new double[]{ix, iz});
                    } else {
                        candidateAnchors.add(new double[]{bx, bz});
                    }
                }
            }
            if (!candidateAnchors.isEmpty()) {
                return candidateAnchors.get(candidateAnchors.size() / 2);
            }
        }

        double cx = 0, cz = 0;
        for (WorldCanvasData.Vertex v : verts) {
            cx += v.x();
            cz += v.z();
        }
        cx /= verts.size();
        cz /= verts.size();
        if (pointInCounty(cx, cz, verts)) {
            return new double[]{cx, cz};
        }
        return new double[]{verts.get(0).x(), verts.get(0).z()};
    }

    private boolean isPointInCwa(double wx, double wz,
                                 List<WorldCanvasData.County> counties,
                                 double[] cMinX, double[] cMaxX, double[] cMinZ, double[] cMaxZ) {
        for (int c = 0; c < counties.size(); c++) {
            if (wx < cMinX[c] || wx > cMaxX[c] || wz < cMinZ[c] || wz > cMaxZ[c]) continue;
            List<WorldCanvasData.Vertex> verts = counties.get(c).vertices;
            if (verts.size() >= 3 && pointInCounty(wx, wz, verts)) {
                return true;
            }
        }
        return false;
    }

    private boolean pointInCounty(double px, double pz, List<WorldCanvasData.Vertex> verts) {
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

    private boolean pointInPolygonScreen(int px, int py, int[] xs, int[] ys) {
        boolean inside = false;
        int j = polyVertexCount - 1;
        for (int i = 0; i < polyVertexCount; i++) {
            int xi = xs[i], yi = ys[i], xj = xs[j], yj = ys[j];
            if (((yi > py) != (yj > py)) && (px < (long)(xj - xi) * (py - yi) / (yj - yi) + xi)) {
                inside = !inside;
            }
            j = i;
        }
        return inside;
    }

    public int renderToolbarButton(GuiGraphics g, Font font, int x, int y, int height,
                                   double mouseX, double mouseY, float toolbarScale) {
        String btnText = isSpcWatchMode() ? "SPC WatchGen" : "WarnGen";
        int w = font.width(btnText) + 8, h = height - 4, by = y + 2;
        boolean hov = mouseX >= x && mouseX < x + w && mouseY >= by && mouseY < by + h;
        g.fill(x, by, x + w, by + h, 0xFFFFFF00);
        g.drawString(font, btnText, x + 4, by + (h - fh(font)) / 2, 0xFF000000, false);
        if (hov) {
            g.fill(x-2, by-2, x+w+2, by-1,     0xFF00CCCC);
            g.fill(x-2, by+h+1, x+w+2, by+h+2, 0xFF00CCCC);
            g.fill(x-2, by-2, x-1, by+h+2,     0xFF00CCCC);
            g.fill(x+w+1, by-2, x+w+2, by+h+2, 0xFF00CCCC);
        }
        tbBtnX=(int)(x*toolbarScale); tbBtnY=(int)(by*toolbarScale);
        tbBtnW=(int)(w*toolbarScale); tbBtnH=(int)(h*toolbarScale);
        return x + w + 6;
    }

    private void renderPanel(GuiGraphics g, Font font, int mouseX, int mouseY, int sw, int sh) {
        checkboxPositions.clear();

        int maxAvailW = Math.max(260, (int) ((sw - 12) / PANEL_SCALE));
        int maxAvailH = Math.max(180, (int) ((sh - mapAreaY - 10) / PANEL_SCALE));
        panelW = Math.min(panelW, maxAvailW);
        panelH = Math.min(panelH, maxAvailH);
        panelX = Math.max(0, Math.min((int) (sw - panelW * PANEL_SCALE), panelX));
        panelY = Math.max(mapAreaY + 2, Math.min((int) (sh - panelH * PANEL_SCALE - 2), panelY));

        g.pose().pushMatrix();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE);
        int ox=(int)(panelX/PANEL_SCALE), oy=(int)(panelY/PANEL_SCALE);

        g.fill(ox+2,oy+2,ox+panelW+2,oy+panelH+2,0x55000000);
        g.fill(ox,oy,ox+panelW,oy+panelH,PANEL_BG);
        g.fill(ox,oy,ox+panelW,oy+1,PANEL_BDR); g.fill(ox,oy,ox+1,oy+panelH,PANEL_BDR);
        g.fill(ox+panelW-1,oy,ox+panelW,oy+panelH,PANEL_BDR); g.fill(ox,oy+panelH-1,ox+panelW,oy+panelH,PANEL_BDR);
        g.fill(ox+1,oy+1,ox+panelW-1,oy+TITLE_H, isEditingWarning() ? 0xFF8B3A1A : PANEL_TITLE);
        String panelTitle = isEditingWarning()
                ? (isSpcWatchMode() ? "WarnGen - EDITING WATCH" : "WarnGen - EDITING WARNING")
                : (isSpcWatchMode() ? "WarnGen - SPC Watch Mode" : "WarnGen");
        g.drawString(font,panelTitle,ox+5,oy+(TITLE_H-fh(font))/2,WHITE,false);

        int cbX=ox+panelW-13,cbY=oy+2;
        g.fill(cbX,cbY,cbX+10,cbY+10,0xFFCC2020); g.drawString(font,"\u00D7",cbX+2,cbY+1,WHITE,false);

        int contentLeft = ox + CONTENT_X;
        int contentTop = oy + TITLE_H;
        int contentRight = ox + panelW - 10;
        int contentBottom = oy + panelH - 20;

        g.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
        g.pose().pushMatrix();
        g.pose().translate(0, -scrollOffset);

        int cy = contentTop + 4;

        cy = renderTopToolsSection(g, font, ox, cy, panelW);
        cy = renderInstructionsSection(g, font, ox, cy, panelW);
        if (!isSpcWatchMode()) {
            cy = renderRedrawSection(g, font, ox, cy, panelW);
        }
        cy = renderProductTypeSection(g, font, ox, cy, panelW);
        if (!isEditingWarning()) {
            cy = renderTimeRangeSection(g, font, ox, cy, panelW);
        }
        cy = drawRightOptions(g, font, ox, cy, panelW);

        maxScroll = Math.max(0, cy - contentBottom);

        g.pose().popMatrix();
        g.disableScissor();
        if (maxScroll > 0) {
            int trackTop = oy + TITLE_H;
            int trackBottom = oy + panelH - 20;
            int trackHeight = trackBottom - trackTop;

            int totalContentHeight = cy - trackTop;
            int scrollBarH = Math.max(10, (int)(((float)trackHeight / totalContentHeight) * trackHeight));

            float scrollPercentage = (float)scrollOffset / maxScroll;
            int scrollBarY = trackTop + (int)(scrollPercentage * (trackHeight - scrollBarH));

            g.fill(ox + panelW - 8, scrollBarY, ox + panelW - 2, scrollBarY + scrollBarH, 0xFF888888);
        }

        int btnY = oy + panelH - 16;
        String createLabel = isEditingWarning() ? "Create Update Text" : "Create Text";
        int createW = font.width(createLabel) + 8;
        flatBtn(g, font, ox + CONTENT_X, btnY, createW, 12, createLabel, "create_text");
        if (isEditingWarning()) {
            flatBtn(g, font, ox + CONTENT_X + createW + 6, btnY, font.width("Cancel Edit") + 8, 12, "Cancel Edit", "cancel_edit");
        }
        flatBtn(g, font, ox+panelW-font.width("Close")-12, btnY, font.width("Close")+8, 12, "Close", "close_panel");

        g.pose().popMatrix();
    }

    private int renderInstructionsSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Instructions:", cx, cy, TEXT_NORMAL, false);
        cy += fh(font);
        if (isSpcWatchMode()) {
            if (isSpcCycloneMode()) {
                g.drawString(font, "Right-click on Map/Ocean to Place Polygon Vertices", cx, cy, TEXT_GRAY, false);
                cy += fh(font);
                g.drawString(font, "Placed Polygon Vertices: " + polyVertexCount, cx, cy, PANEL_TITLE, false);
            } else {
                g.drawString(font, "Right-click Counties on Map to Add/Remove", cx, cy, TEXT_GRAY, false);
                cy += fh(font);
                g.drawString(font, "Selected Watch Counties: " + selectedWatchCountyIds.size(), cx, cy, PANEL_TITLE, false);
            }
            cy += fh(font) + 2;
            sep(g, ox, cy);
            return cy + 4;
        }
        if (isWfoCountyProduct()) {
            g.drawString(font, "Right-click Jurisdiction Counties to Add/Remove", cx, cy, TEXT_GRAY, false);
            cy += fh(font);
            g.drawString(font, "Selected Warning Counties: " + selectedWfoCountyIds.size(), cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            return cy;
        }
        g.drawString(font, "Move Centroid to Storm", cx, cy, TEXT_GRAY, false);
        cy += fh(font);
        g.drawString(font, "in any Frame", cx, cy, TEXT_GRAY, false);
        cy += fh(font) + 2;
        return cy;
    }

    private void flatBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label, String id) {
        g.fill(x,y,x+w,y+h,PANEL_BG);
        g.fill(x,y,x+w,y+1,PANEL_BDR);g.fill(x,y,x+1,y+h,PANEL_BDR);
        g.fill(x+w-1,y,x+w,y+h,PANEL_BDR);g.fill(x,y+h-1,x+w,y+h,PANEL_BDR);
        g.drawString(font,label,x+3,y+(h-fh(font))/2,TEXT_NORMAL,false);
        checkboxPositions.put(id, new int[]{x, y, w, h});
    }

    private int renderTopToolsSection(GuiGraphics g, Font font, int ox, int cy, int panelW) {
        int cx = ox + CONTENT_X;

        if (isSpcWatchMode()) {
            g.drawString(font, selectedProduct == 6 ? "Discussion Polygon Selection" : isSpcCycloneMode() ? "Cyclone Polygon Selection" : "Watch County Selection", cx, cy, TEXT_NORMAL, false);
            int rowY = cy + fh(font) + 4;
            flatBtn(g, font, cx, rowY, 95, 14, isSpcCycloneMode() ? "Clear Polygon" : "Clear Selection", "reset_tracking");
            cy = rowY + 18;
            sep(g, ox, cy);
            return cy + 4;
        }

        int col1 = cx;
        int col2 = cx + 100;
        int col3 = cx + 220;

        g.drawString(font, "Reset Tracking", col1, cy, TEXT_NORMAL, false);
        g.drawString(font, "Track type", col2, cy, TEXT_NORMAL, false);
        g.drawString(font, "Edit", col3, cy, TEXT_NORMAL, false);

        int rowY = cy + fh(font) + 4;

        flatBtn(g, font, col1, rowY, 60, 14, "Reset", "reset_tracking");

        drawCheckbox(g, font, col2, rowY, selectedTrackType == 0, "Single Storm", "track_0");
        drawCheckboxDisabled(g, font, col2, rowY + 14, false, "Line of Storms");

        drawCheckbox(g, font, col3, rowY, selectedEditMode == 0, "Box", "edit_0");
        drawCheckbox(g, font, col3, rowY + 14, selectedEditMode == 1, "Track", "edit_1");
        drawCheckbox(g, font, col3, rowY + 28, selectedEditMode == 2, "Box and Track", "edit_2");

        cy = rowY + 42 + 8;
        sep(g, ox, cy);
        return cy + 4;
    }

    private int renderRedrawSection(GuiGraphics g, Font font, int ox, int cy, int panelW) {
        int cx = ox + CONTENT_X;

        g.drawString(font, "Redraw Box on Screen from:", cx, cy, TEXT_NORMAL, false);
        drawCheckbox(g, font, ox + panelW - 140, cy, warnedAreaVisible, "Warned Area Visible", "warned_visible");

        cy += fh(font) + 6;

        int b1w = font.width("Track") + 12;
        int b2w = font.width("Warned/Hatched Area") + 12;
        int b3w = font.width("Preset Threat Area") + 12;

        flatBtn(g, font, cx, cy, b1w, 14, "Track", "redraw_track");
        flatBtn(g, font, cx + b1w + 4, cy, b2w, 14, "Warned/Hatched Area", "redraw_hatched");
        flatBtnDisabled(g, font, cx + b1w + b2w + 8, cy, b3w, 14, "Preset Threat Area");

        cy += 18 + 4;
        sep(g, ox, cy);
        return cy + 4;
    }

    private int renderTimeRangeSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Time Range / Duration", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;

        String currentLabel = getEffectiveDurationMinutes() + " minutes";

        flatBtn(g, font, cx, cy, 140, 14, currentLabel, "duration_dropdown_toggle");
        cy += 16;

        if (durationDropdownOpen) {
            for (int m = 1; m <= 5; m++) {
                boolean isSelected = (warningDurationMinutes == m);
                int bg = isSelected ? 0xFF3B78D4 : PANEL_BG;
                int fg = isSelected ? WHITE : TEXT_NORMAL;

                int mins = usesLongWatchDurations() ? WATCH_DURATION_OPTIONS[m - 1] : (m * 2);
                g.fill(cx, cy, cx + 140, cy + 12, bg);
                g.drawString(font, mins + " minutes", cx + 4, cy + 2, fg, false);
                checkboxPositions.put("duration_opt_" + m, new int[]{cx, cy, 140, 12});
                cy += 13;
            }
            cy += 2;
        }

        g.drawString(font, getFormattedFrameTime(), cx, cy, TEXT_GRAY, false);
        cy += fh(font) + 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private String getOtherProductLabel(int code) {
        return switch (code) {
            case 4 -> "Blizzard Warning";
            case 5 -> "Snow Squall Warning";
            case 6 -> "Winter Storm Warning";
            case 7 -> "Winter Weather Advisory";
            case 8 -> "Tropical Storm Warning";
            case 9 -> "Hurricane Warning";
            default -> "Blizzard Warning";
        };
    }

    private int renderProductTypeSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Product type", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;

        if (isSpcWatchMode()) {
            String[] spcProducts = new String[]{
                    "Tornado Watch",
                    "Severe Thunderstorm Watch",
                    "Flash Flood Watch",
                    "Winter Storm Watch",
                    "Tropical Storm Watch/Warning (Polygon)",
                    "Hurricane Watch/Warning (Polygon)",
                    "Mesoscale Discussion (Polygon)"
            };
            for (int i = 0; i < spcProducts.length; i++) {
                drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, spcProducts[i], "product_" + i);
                cy += fh(font) + 1;
            }
            cy += 3;
            sep(g, ox, cy);
            cy += 4;
            return cy;
        }

        String[] products = new String[]{
                "Tornado",
                "Severe Thunderstorm",
                "Special Weather Statement",
                "Special Weather Statement",
                "Flash Flood Warning",
                "Other:"
        };
        for (int i = 0; i < products.length; i++) {
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, products[i], "product_" + i);
            if (i == 4) {
                int dropX = cx + 65;
                int dropW = Math.max(150, pw - CONTENT_X - 78);
                String currentOther = getOtherProductLabel(selectedOtherProduct) + " \u25BE";
                flatBtn(g, font, dropX, cy - 1, dropW, 13, currentOther, "other_dropdown_toggle");
                cy += fh(font) + 3;
                if (otherDropdownOpen) {
                    int[] codes = {4, 5, 6, 7, 8, 9};
                    for (int code : codes) {
                        boolean isSel = (selectedProduct == 4 && selectedOtherProduct == code);
                        int bg = isSel ? LIST_SEL : PANEL_BG;
                        int fg = isSel ? WHITE : TEXT_NORMAL;
                        g.fill(dropX, cy, dropX + dropW, cy + 12, bg);
                        g.drawString(font, getOtherProductLabel(code), dropX + 4, cy + 2, fg, false);
                        checkboxPositions.put("other_opt_" + code, new int[]{dropX, cy, dropW, 12});
                        cy += 13;
                    }
                    cy += 2;
                }
            } else {
                cy += fh(font) + 1;
            }
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private void drawListOption(GuiGraphics g, Font font, int x, int y, int width, boolean selected, String text, String id) {
        int bgColor = selected ? LIST_SEL : PANEL_BG;
        int textColor = selected ? WHITE : TEXT_NORMAL;

        g.fill(x, y, x + width, y + fh(font) + 2, bgColor);
        g.drawString(font, text, x + 4, y, textColor, false);
        checkboxPositions.put(id, new int[]{x, y, width, fh(font) + 2});
    }

    private int drawRightOptions(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        int listWidth = pw - CONTENT_X - 10;

        if (isSpcWatchMode()) {
            if (selectedProduct == 3) {
                cy += 4;
                g.drawString(font, "WINTER STORM WATCH LEVEL", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchType == 0, "STANDARD WINTER STORM WATCH", "wtype_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchType == 1, "HIGH-IMPACT / BLIZZARD POTENTIAL WATCH", "wtype_1"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "PRIMARY WINTER THREATS (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 0, "Heavy snow accumulations of 6 to 12 inches possible", "wthreat_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 1, "Heavy snow and blowing snow with difficult travel", "wthreat_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 2, "Heavy snow combined with significant ice accumulations", "wthreat_2"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "WATCH CALLS TO ACTION (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchCTA == 0, "Monitor forecasts and prepare winter emergency kit", "wcta_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchCTA == 1, "Consider delaying non-essential travel during watch period", "wcta_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchCTA == 2, "Prepare for potential power outages and sub-zero wind chills", "wcta_2"); cy += fh(font) + 2;

                cy += 4; sep(g, ox, cy); cy += 4;
                return cy;
            }

            if (selectedProduct == 4 || selectedProduct == 5) {
                cy += 4;
                g.drawString(font, "TROPICAL PRODUCT TYPE", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneStatus == 0, "WATCH (Tropical/Hurricane Conditions Possible)", "cyc_stat_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneStatus == 1, "WARNING (Tropical/Hurricane Conditions Expected)", "cyc_stat_1"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "CYCLONE INTENSITY / WIND THREAT", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                if (selectedProduct == 4) {
                    drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 0, "Tropical Storm Force Winds (39 - 57 mph)", "cyc_cat_0"); cy += fh(font) + 2;
                    drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 1, "Strong Tropical Storm Winds (58 - 73 mph)", "cyc_cat_1"); cy += fh(font) + 2;
                } else {
                    drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 1, "Category 1 Hurricane (74 - 95 mph)", "cyc_cat_1"); cy += fh(font) + 2;
                    drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 2, "Category 2 Hurricane (96 - 110 mph)", "cyc_cat_2"); cy += fh(font) + 2;
                    drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 3, "Category 3 Major Hurricane (111 - 129 mph)", "cyc_cat_3"); cy += fh(font) + 2;
                    drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 4, "Category 4 Major Hurricane (130 - 156 mph)", "cyc_cat_4"); cy += fh(font) + 2;
                    drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 5, "Category 5 Catastrophic Hurricane (157+ mph)", "cyc_cat_5"); cy += fh(font) + 2;
                }

                cy += 4;
                g.drawString(font, "MARINE & COASTAL SURGE THREAT", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneSurge == 0, "Dangerous surf and rip currents (2 - 4 ft surge)", "cyc_surge_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneSurge == 1, "Life-threatening coastal inundation (4 - 8 ft surge)", "cyc_surge_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneSurge == 2, "Catastrophic storm surge (9+ ft) and battering waves", "cyc_surge_2"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "TROPICAL CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCTAs.contains(0), "Mariners remain in port / seek safe harbor immediately", "cyc_cta_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCTAs.contains(1), "Complete all coastal storm preparations and secure loose objects", "cyc_cta_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCTAs.contains(2), "Heed evacuation orders from local emergency officials", "cyc_cta_2"); cy += fh(font) + 2;

                cy += 4; sep(g, ox, cy); cy += 4;
                return cy;
            }

            if (selectedProduct == 6) {
                cy += 4;
                g.drawString(font, "MESOSCALE DISCUSSION TYPE", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                for (int i = 0; i < MESO_DISC_TYPES.length; i++) {
                    drawListOption(g, font, cx, cy, listWidth, selectedMesoscaleDiscussionType == i, MESO_DISC_TYPES[i].toUpperCase(Locale.ROOT), "meso_disc_type_" + i);
                    cy += fh(font) + 2;
                }

                cy += 4;
                g.drawString(font, "WATCH PROBABILITY", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedMesoscaleDiscussionProbability == 5, "5% chance of watch", "meso_disc_prob_5"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedMesoscaleDiscussionProbability == 20, "20% chance of watch", "meso_disc_prob_20"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedMesoscaleDiscussionProbability == 40, "40% chance of watch", "meso_disc_prob_40"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedMesoscaleDiscussionProbability == 60, "60% chance of watch", "meso_disc_prob_60"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedMesoscaleDiscussionProbability == 80, "80% chance of watch", "meso_disc_prob_80"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedMesoscaleDiscussionProbability == 95, "95% chance of watch", "meso_disc_prob_95"); cy += fh(font) + 2;

                cy += 4; sep(g, ox, cy); cy += 4;
                return cy;
            }

            cy += 4;
            g.drawString(font, "TYPE OF WATCH", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWatchType == 0, "STANDARD SPC WATCH", "wtype_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWatchType == 1, "PARTICULARLY DANGEROUS SITUATION (PDS WATCH)", "wtype_1"); cy += fh(font) + 2;

            if (selectedProduct == 0) {
                cy += 4;
                g.drawString(font, "PRIMARY WATCH THREATS (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 0, "Several tornadoes likely", "wthreat_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 1, "Tornadoes, large hail, and damaging winds", "wthreat_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 2, "Intense tornadoes and widespread wind damage", "wthreat_2"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "MAX HAIL SIZE (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 0,  "NO HAIL",                         "hail_0");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 2,  "Quarter size hail (1\")",         "hail_2");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 4,  "Ping pong size hail (1 1/2\")",   "hail_4");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 5,  "Golf ball size hail (1 3/4\")",   "hail_5");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 6,  "Two Inch hail (2\")",             "hail_6");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 8,  "Baseball size hail (2 3/4\")",    "hail_8");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 10, "Softball size hail (4\")",        "hail_10"); cy += fh(font) + 2;
            } else if (selectedProduct == 1) {
                cy += 4;
                g.drawString(font, "THREAT (CHOOSE UP TO 1 EACH WIND/HAIL)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWind == 1, "60 mph wind gusts", "wind_1");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWind == 2, "70 mph wind gusts", "wind_2");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWind == 3, "80 mph wind gusts", "wind_3");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWind == 4, "90 mph wind gusts", "wind_4");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWind == 5, "100 mph wind gusts", "wind_5"); cy += fh(font) + 2;

                drawListOption(g, font, cx, cy, listWidth, selectedHail == 2,  "Quarter size hail (1\")",         "hail_2");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 4,  "Ping pong size hail (1 1/2\")",   "hail_4");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 5,  "Golf ball size hail (1 3/4\")",   "hail_5");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 6,  "Two Inch hail (2\")",             "hail_6");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 8,  "Baseball size hail (2 3/4\")",    "hail_8");  cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedHail == 10, "Softball size hail (4\")",        "hail_10"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "ISOLATED TORNADO POTENTIAL", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, tornadoTag, "INCLUDE ISOLATED TORNADO RISK IN WATCH", "tornado_tag"); cy += fh(font) + 2;
            } else {
                cy += 4;
                g.drawString(font, "PRIMARY WATCH THREATS (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 0, "Training thunderstorms with heavy rainfall", "wthreat_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 1, "Rapid runoff and low-lying area flooding", "wthreat_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWatchThreat == 2, "Significant flash flooding possible", "wthreat_2"); cy += fh(font) + 2;
            }

            cy += 4;
            g.drawString(font, "LOCATIONS IMPACTED", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 0, "Select for pathcast",                    "loc_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 1, "Select for a list of cities",            "loc_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 2, "Special heads-up for large event/venue", "loc_2"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "WATCH CALLS TO ACTION (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWatchCTA == 0, "Standard Watch - Review safety plan & monitor sky", "wcta_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWatchCTA == 1, "PDS Watch - Conditions favorable for destructive storms", "wcta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWatchCTA == 2, "Keep multiple ways to receive warnings active", "wcta_2"); cy += fh(font) + 2;

            cy += 4; sep(g, ox, cy); cy += 4;
            return cy;
        }

        int activeProd = getActiveWfoProduct();

        if (activeProd == 0) {
            cy += 4;
            g.drawString(font, "TYPE OF WARNING", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedTorType == 0, "Landspout/Very Weak Tornado",      "tor_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedTorType == 1, "BASE TORNADO WARNING",             "tor_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedTorType == 2, "CONSIDERABLE (PDS)",               "tor_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedTorType == 3, "CATASTROPHIC (TORNADO EMERGENCY)", "tor_3"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "BASIS FOR WARNING (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 0, "Doppler radar indicated",                          "basis_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 1, "Squall line w/ embedded tornadoes",                "basis_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 2, "Radar confirmed tornado (TDS sig - OBSERVED tag)", "basis_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 3, "Trained weather spotters reported a tornado",      "basis_3"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 4, "Law enforcement reported a tornado",               "basis_4"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 5, "Emergency management reported a tornado",          "basis_5"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 6, "Broadcast media reported a tornado",               "basis_6"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 7, "Public reported a tornado",                        "basis_7"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 8, "Waterspout moving onshore",                        "basis_8"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 9, "Spotters reported a funnel cloud",                 "basis_9"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "MAX HAIL SIZE (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 0,  "NO HAIL",                         "hail_0");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 1,  "Small Hail",                      "hail_1");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 2,  "Quarter size hail (1\")",         "hail_2");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 3,  "Half Dollar size hail (1 1/4\")", "hail_3");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 4,  "Ping pong size hail (1 1/2\")",   "hail_4");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 5,  "Golf ball size hail (1 3/4\")",   "hail_5");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 6,  "Two Inch hail (2\")",             "hail_6");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 7,  "Tennis ball hail (2 1/2\")",      "hail_7");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 8,  "Baseball size hail (2 3/4\")",    "hail_8");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 9,  "Three Inch hail (3\")",           "hail_9");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 10, "Softball size hail (4\")",        "hail_10"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 11, "Grapefruit size hail (4 1/2\")",  "hail_11"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 12, "DVD size hail (5\")",             "hail_12"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "ADDITIONAL REPORTS", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, additionalReports, "Select to include additional tornado/damage information...", "ar_1"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "LOCATIONS IMPACTED", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 0, "Select for pathcast",                    "loc_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 1, "Select for a list of cities",            "loc_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 2, "Special heads-up for large event/venue", "loc_2"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(0), "**TOR EMERGENCY CTA** (CATASTROPHIC Tag use only)", "tcta_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(1), "TOR Replaces Severe Thunderstorm Warning",          "tcta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(2), "Default safety rules - includes mobile homes",      "tcta_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(3), "Default safety rules for urban - no mobile homes",  "tcta_3"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(4), "Safety rules for motorists",                        "tcta_4"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(5), "Rain wrapped tornado",                              "tcta_5"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(6), "Tornadoes at night",                                "tcta_6"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(7), "Large/Violent tornado",                             "tcta_7"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedCTAs.contains(8), "Report Svr Wx to Law Enforcement Agency",           "tcta_8"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "SPECIAL CASE CALLS TO ACTION", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedSpecialCTAs.contains(1), "Squall line tornadoes",             "tscta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedSpecialCTAs.contains(2), "Over Water - boaters seek shelter", "tscta_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedSpecialCTAs.contains(3), "Wind driven hail indicated",        "tscta_3"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedSpecialCTAs.contains(4), "Wind driven hail observed",         "tscta_4"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, torselectedSpecialCTAs.contains(5), "Torrential rainfall",               "tscta_5"); cy += fh(font) + 2;
        }
        else if (activeProd == 1) {
            cy += 4;
            g.drawString(font, "BASIS FOR WARNING (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 0, "Doppler radar indicated",       "basis_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 1, "Trained spotters reported",     "basis_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 2, "Law Enforcement Reported",      "basis_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 3, "Emergency Management Reported", "basis_3"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 4, "Broadcast Media Reported",      "basis_4"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 5, "Public reported",               "basis_5"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "THREAT (CHOOSE UP TO 1 EACH WIND/HAIL)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWind == 1, "60 mph wind", "wind_1");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWind == 2, "70 mph wind", "wind_2");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWind == 3, "80 mph wind", "wind_3");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWind == 4, "90 mph wind", "wind_4");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWind == 5, "100 mph wind", "wind_5"); cy += fh(font) + 2;

            drawListOption(g, font, cx, cy, listWidth, selectedHail == 1,  "Quarter size hail (1\")",         "hail_1");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 2,  "Half Dollar size hail (1 1/4\")", "hail_2");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 3,  "Ping pong size hail (1 1/2\")",   "hail_3");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 4,  "Golf ball size hail (1 3/4\")",   "hail_4");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 5,  "Two Inch hail (2\")",             "hail_5");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 6,  "Tennis ball hail (2 1/2\")",      "hail_6");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 7,  "Baseball size hail (2 3/4\")",    "hail_7");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 8,  "Three Inch hail (3\")",           "hail_8");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 9,  "Softball size hail (4\")",        "hail_9");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 10, "Grapefruit size hail (4 1/2\")",  "hail_10"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 11, "DVD size hail (5\")",             "hail_11"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "SELECT FROM BELOW IF EITHER", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, observedHail, "Select for Observed Hail", "eobs_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, observedWind, "Select for Observed Wind", "eobs_2"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "TORNADO TAG", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, tornadoTag, "SELECT FOR TORNADO...POSSIBLE TAG", "tornado_tag"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "ADDITIONAL REPORTS", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, additionalReports, "Select to include additional hail and/or wind reports", "additional_reports"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "LOCATIONS IMPACTED", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 0, "Select for pathcast",                    "loc_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 1, "Select for a list of cities",            "loc_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 2, "Special heads-up for large event/venue", "loc_2"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            g.drawString(font, "(B) = Base (E) = Elevated CTA Statements", cx, cy, TEXT_NORMAL, false);
            cy += fh(font) + 2;

            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(0),  "Tor Watch In Effect or TOR...POSSIBLE Tag",                  "cta_0");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(1),  "(B) Generic threat - standard CTA",                          "cta_1");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(2),  "(B) Large Hail and Deadly Lightning",                        "cta_2");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(3),  "(B) Large Hail and Damaging Wind",                           "cta_3");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(4),  "(B) This storm is producing large hail",                     "cta_4");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(5),  "(B) This storm is producing widespread wind damage",         "cta_5");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(6),  "(E) This is a dangerous storm (Large DESTRUCTIVE Hail)",     "cta_6");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(7),  "(E) Winds in excess of 80 mph (Tor-like wind speeds)",       "cta_7");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(8),  "(E) This is a potentially deadly storm",                     "cta_8");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(9),  "(E) This storm is producing widespread wind damage",         "cta_9");  cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(10), "(E) This storm is producing destructive winds/large hail",   "cta_10"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCTAs.contains(11), "Report Svr Wx to Law Enforcement Agency",                    "cta_11"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "SPECIAL CASE CALLS TO ACTION", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedSpecialCTAs.contains(1), "(B) Preceding svr gust front/outflow...no rain/thunder expected",             "scta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedSpecialCTAs.contains(2), "(E) Thunderstorm lines can produce tornadoes (can use w/TOR...POSSIBLE tag)", "scta_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedSpecialCTAs.contains(3), "(E) Supercells can produce all types of svr...includes tornado",              "scta_3"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedSpecialCTAs.contains(4), "(E) Wind driven hail indicated",                                              "scta_4"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedSpecialCTAs.contains(5), "(E) Wind driven hail observed",                                               "scta_5"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "MISCELLANEOUS CALLS TO ACTION", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedMiscCTAs.contains(1), "Lightning in addition to hail/winds", "mcta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedMiscCTAs.contains(2), "Over Lake - Boaters seek shelter",    "mcta_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedMiscCTAs.contains(3), "Torrential rainfall",                 "mcta_3"); cy += fh(font) + 2;
        }
        else if (activeProd == 2) {
            cy += 4;
            g.drawString(font, "SPECIAL WEATHER STATEMENT MODE", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedSpsMode == 0, "Strong Thunderstorms (Sub-Severe)", "sps_mode_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedSpsMode == 1, "Custom Statement (Editable Text & Tags)", "sps_mode_1"); cy += fh(font) + 2;

            if (selectedSpsMode == 0) {
                cy += 4;
                g.drawString(font, "BASIS FOR STATEMENT (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedBasis == 0, "Doppler radar indicated", "basis_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedBasis == 1, "Trained spotters reported", "basis_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedBasis == 2, "Law Enforcement Reported", "basis_2"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedBasis == 5, "Public reported", "basis_5"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "SUB-SEVERE WIND GUSTS (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsWind == 0, "35 mph wind gusts", "sps_wind_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsWind == 1, "40 mph wind gusts", "sps_wind_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsWind == 2, "45 mph wind gusts", "sps_wind_2"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsWind == 3, "50 mph wind gusts", "sps_wind_3"); cy += fh(font) + 2;

                cy += 4;
                g.drawString(font, "SUB-SEVERE HAIL SIZE (< 1\")", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsHail == 0, "No hail (0.00\")", "sps_hail_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsHail == 1, "Pea size hail (0.25\")", "sps_hail_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsHail == 2, "Half-inch hail (0.50\")", "sps_hail_2"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsHail == 3, "Penny size hail (0.75\")", "sps_hail_3"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedSpsHail == 4, "Nickel size hail (0.88\")", "sps_hail_4"); cy += fh(font) + 2;
            } else {
                cy += 4;
                g.drawString(font, "CUSTOM STATEMENT INSTRUCTIONS", cx, cy, PANEL_TITLE, false);
                cy += fh(font) + 2;
                g.drawString(font, "Click 'Create Text' to write custom statement", cx + 4, cy, TEXT_NORMAL, false);
                cy += fh(font) + 1;
                g.drawString(font, "and fill HAZARD / SOURCE / IMPACT tags.", cx + 4, cy, TEXT_GRAY, false);
                cy += fh(font) + 3;
            }
        }
        else if (activeProd == 4) {
            cy += 4;
            g.drawString(font, "TYPE OF BLIZZARD WARNING", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterLevel == 0, "BASE BLIZZARD WARNING", "win_lvl_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterLevel == 1, "PARTICULARLY DANGEROUS SITUATION (PDS)", "win_lvl_1"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "SOURCE FOR WARNING (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 0, "Doppler radar and surface observations", "win_src_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 1, "Trained weather spotters", "win_src_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 2, "Law enforcement and DOT", "win_src_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 3, "Emergency management", "win_src_3"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "BLIZZARD WIND GUSTS & VISIBILITY", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 0, "GUSTS: 35 to 45 mph", "win_wind_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 1, "GUSTS: 45 to 55 mph", "win_wind_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 2, "GUSTS: 60+ mph (Extreme drifting)", "win_wind_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterVis == 1, "VIS: Less Than One Quarter of a Mile", "win_vis_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterVis == 2, "VIS: Near-Zero / Whiteout Conditions", "win_vis_2"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "ADDITIONAL SNOWFALL ACCUMULATIONS", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSnow == 1, "6 to 12 inches of snow", "win_snow_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSnow == 2, "12 to 18 inches of snow", "win_snow_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSnow == 3, "18 to 24+ inches of snow", "win_snow_3"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(0), "Travel should be restricted to emergencies only", "win_cta_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(1), "Carry a winter survival kit if you must travel", "win_cta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(2), "Widespread blowing snow and power outages likely", "win_cta_2"); cy += fh(font) + 2;
        }
        else if (activeProd == 5) {
            cy += 4;
            g.drawString(font, "LEVEL OF IMPACT", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterLevel == 0, "General", "win_lvl_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterLevel == 1, "Significant (WEA)", "win_lvl_1"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "SOURCE FOR WARNING (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 0, "Doppler radar", "win_src_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 1, "Doppler radar and webcams", "win_src_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 2, "Doppler radar and Trained Spotter", "win_src_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 3, "Trained Spotter", "win_src_3"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 4, "Law Enforcement", "win_src_4"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 5, "Emergency Management", "win_src_5"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterSource == 6, "Public", "win_src_6"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "HAZARDS (CHOOSE 1 EACH: GUSTS AND VISIBILITY)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 0, "GUSTS: up to 20 mph", "win_wind_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 1, "GUSTS: up to 35 mph", "win_wind_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 2, "GUSTS: greater than 35 mph", "win_wind_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 3, "GUSTS: greater than 50 mph", "win_wind_3"); cy += fh(font) + 2;

            drawListOption(g, font, cx, cy, listWidth, selectedWinterVis == 0, "VIS: Poor Visibility", "win_vis_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterVis == 1, "VIS: Less Than One Quarter of a Mile", "win_vis_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterVis == 2, "VIS: Whiteout", "win_vis_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, winterFlashFreeze, "FLASH FREEZE -- optional", "win_ff"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "LOCATIONS IMPACTED", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 0, "Select for pathcast", "loc_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedLocations == 1, "Select for a list of cities", "loc_1"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(0), "Generic - Slow Down", "win_cta_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(1), "Reduce Speed & Turn on Headlights", "win_cta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(2), "Avoid or Delay Travel", "win_cta_2"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(3), "Find Nearest Exit", "win_cta_3"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(4), "Highway Not Safe", "win_cta_4"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(5), "Pileup Safety", "win_cta_5"); cy += fh(font) + 2;
        }
        else if (activeProd == 6 || activeProd == 7) {
            boolean isAdvisory = (activeProd == 7);
            cy += 4;
            g.drawString(font, isAdvisory ? "WINTER WEATHER ADVISORY HAZARDS" : "WINTER STORM WARNING HAZARDS", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            if (isAdvisory) {
                drawListOption(g, font, cx, cy, listWidth, selectedWinterSnow == 0, "Snow accumulations of 2 to 5 inches", "win_snow_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWinterSnow == 1, "Snow and sleet accumulations of 3 to 6 inches", "win_snow_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWinterIce == 1, "Light glaze of freezing rain (up to 0.15\")", "win_ice_1"); cy += fh(font) + 2;
            } else {
                drawListOption(g, font, cx, cy, listWidth, selectedWinterSnow == 1, "Heavy snow accumulations of 6 to 10 inches", "win_snow_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWinterSnow == 2, "Heavy snow accumulations of 10 to 16 inches", "win_snow_2"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedWinterIce == 2, "Significant ice accumulations of 0.25 to 0.50\"", "win_ice_2"); cy += fh(font) + 2;
            }

            cy += 4;
            g.drawString(font, "WIND GUSTS & VISIBILITY", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 0, "Wind gusts up to 25 mph", "win_wind_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 1, "Wind gusts up to 35 mph (patchy blowing snow)", "win_wind_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterWind == 2, "Wind gusts up to 45 mph (drifting snow / tree limbs)", "win_wind_2"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(0), "Slow down and use caution while traveling", "win_cta_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(1), "Keep an extra flashlight, food, and water in vehicle", "win_cta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWinterCTAs.contains(2), "Prepare for slippery roads and possible power outages", "win_cta_2"); cy += fh(font) + 2;
        }
        else if (activeProd == 8 || activeProd == 9) {
            boolean isHurricane = (activeProd == 9);
            cy += 4;
            g.drawString(font, isHurricane ? "HURRICANE WARNING INTENSITY" : "TROPICAL STORM WARNING INTENSITY", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            if (!isHurricane) {
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 0, "Tropical Storm Winds (39 - 57 mph)", "cyc_cat_0"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 1, "Strong Tropical Storm Winds (58 - 73 mph)", "cyc_cat_1"); cy += fh(font) + 2;
            } else {
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 1, "Category 1 Hurricane (74 - 95 mph)", "cyc_cat_1"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 2, "Category 2 Hurricane (96 - 110 mph)", "cyc_cat_2"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 3, "Category 3 Major Hurricane (111 - 129 mph)", "cyc_cat_3"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 4, "Category 4 Major Hurricane (130 - 156 mph)", "cyc_cat_4"); cy += fh(font) + 2;
                drawListOption(g, font, cx, cy, listWidth, selectedCycloneCat == 5, "Category 5 Catastrophic Hurricane (157+ mph)", "cyc_cat_5"); cy += fh(font) + 2;
            }

            cy += 4;
            g.drawString(font, "INLAND FLOODING & SURGE THREAT", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCycloneSurge == 0, "Heavy rainfall (4 - 8 in) and isolated spin-up tornadoes", "cyc_surge_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCycloneSurge == 1, "Life-threatening storm surge (4 - 8 ft) and flash flooding", "cyc_surge_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCycloneSurge == 2, "Catastrophic surge (9+ ft) and destructive inland winds", "cyc_surge_2"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "TROPICAL CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCycloneCTAs.contains(0), "Shelter in an interior room away from windows", "cyc_cta_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCycloneCTAs.contains(1), "Complete all storm preparations immediately", "cyc_cta_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedCycloneCTAs.contains(2), "Follow evacuation orders from local emergency officials", "cyc_cta_2"); cy += fh(font) + 2;
        }

        cy += 4; sep(g, ox, cy); cy += 4;
        return cy;
    }

    private void renderBottomStatus(GuiGraphics g, Font font, int sw, int sh) {
        g.pose().pushMatrix();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE);
        String s;
        if (isSpcWatchMode() && selectedProduct == 6) {
            s = "Warngen (SPC Discussion - " + polyVertexCount + " vertices)";
        } else if (isSpcCycloneMode()) {
            s = "Warngen (SPC Cyclone - " + polyVertexCount + " vertices)";
        } else if (isSpcWatchMode()) {
            s = "Warngen (SPC - " + selectedWatchCountyIds.size() + " counties)";
        } else {
            s = "Warngen";
        }
        g.drawString(font, s, (int)((sw - 4) / PANEL_SCALE) - font.width(s), (int)((sh - fh(font) - 2) / PANEL_SCALE), WHITE, false);
        g.pose().popMatrix();
    }

    public boolean mouseClicked(Font font, double screenX, double screenY, double worldX, double worldY,
                                int button, int sw, int sh) {
        if (inRect(screenX,screenY,btnFirstX,btnFirstY,btnFirstW,btnFirstH)) { firstFrame(); return true; }
        if (inRect(screenX,screenY,btnPrevX, btnPrevY, btnPrevW, btnPrevH))  { prevFrame();  return true; }
        if (inRect(screenX,screenY,btnNextX, btnNextY, btnNextW, btnNextH))  { nextFrame();  return true; }
        if (inRect(screenX,screenY,btnLastX, btnLastY, btnLastW, btnLastH))  { lastFrame();  return true; }

        if (button == 1 && isWfoCountyProduct() && open && screenY >= mapAreaY) {
            boolean insideOpenPanel = hitPanel(screenX, screenY, 0, 0, panelW, panelH);
            if (!insideOpenPanel && toggleWfoCountyAt(worldX, worldY)) {
                return true;
            }
        }

        if (button == 1 && isSpcCycloneMode() && open && screenY >= mapAreaY) {
            boolean insideOpenPanel = hitPanel(screenX, screenY, 0, 0, panelW, panelH);
            if (!insideOpenPanel) {
                if (polyVertexCount < MAX_POLY_VERTS) {
                    polyXs[polyVertexCount] = worldX;
                    polyYs[polyVertexCount] = worldY;
                    polyVertexCount++;
                    polyCreated = (polyVertexCount >= 3);
                    hatchDotsCacheDirty = true;
                    if (polyCreated) {
                        double cx = 0, cz = 0;
                        for (int i = 0; i < polyVertexCount; i++) {
                            cx += polyXs[i];
                            cz += polyYs[i];
                        }
                        freeDotX = cx / polyVertexCount;
                        freeDotY = cz / polyVertexCount;
                    }
                }
                return true;
            }
        }

        if (button == 1 && isSpcWatchMode() && !isSpcCycloneMode() && open && screenY >= mapAreaY) {
            boolean insideOpenPanel = hitPanel(screenX, screenY, 0, 0, panelW, panelH);
            if (!insideOpenPanel && toggleWatchCountyAt(worldX, worldY)) {
                return true;
            }
        }

        if (button == 1 && !isSpcWatchMode() && polyCreated && screenY >= mapAreaY) {
            boolean insideOpenPanel = open && hitPanel(screenX, screenY, 0, 0, panelW, panelH);
            if (!insideOpenPanel && toggleWarnCountyAt(worldX, worldY)) {
                return true;
            }
        }

        double dotHitRadius = 15 / radarZoom;
        boolean canInteractDot = !isSpcWatchMode() && !isWfoCountyProduct() && selectedTrackType != 1;
        if (button == 2 && canInteractDot && (open || phase >= 1) && selectedEditMode != 0
                && Math.abs(worldX - activeDotX()) <= dotHitRadius
                && Math.abs(worldY - activeDotY()) <= dotHitRadius) {
            createInstantGenericPolygon();
            return true;
        }

        if (button == 2 && polyCreated && (isSpcCycloneMode() || selectedEditMode != 1)) {
            double clickSx = worldToScreenX(worldX);
            double clickSy = worldToScreenY(worldY);
            int closestIdx = -1;
            double closestDist = 10.0;
            for (int i = 0; i < polyVertexCount; i++) {
                double sx = worldToScreenX(polyXs[i]);
                double sy = worldToScreenY(polyYs[i]);
                double dist = Math.hypot(clickSx - sx, clickSy - sy);
                if (dist <= closestDist) {
                    closestDist = dist;
                    closestIdx = i;
                }
            }
            if (closestIdx >= 0) {
                if (polyVertexCount > 3) removeVertex(closestIdx);
                return true;
            }
            for (int i=0; i<polyVertexCount; i++) {
                int next=(i+1)%polyVertexCount;
                if (pointToSegDist(worldX,worldY,polyXs[i],polyYs[i],polyXs[next],polyYs[next])<=LINE_HIT_RADIUS
                        && polyVertexCount<MAX_POLY_VERTS) {
                    insertVertex(i+1,worldX,worldY); return true;
                }
            }
            return false;
        }
        if (button == 0 && polyCreated && (isSpcCycloneMode() || selectedEditMode != 1)) {
            double clickSx = worldToScreenX(worldX);
            double clickSy = worldToScreenY(worldY);
            int closestIdx = -1;
            double closestDist = 10.0;
            for (int i = 0; i < polyVertexCount; i++) {
                double sx = worldToScreenX(polyXs[i]);
                double sy = worldToScreenY(polyYs[i]);
                double dist = Math.hypot(clickSx - sx, clickSy - sy);
                if (dist <= closestDist) {
                    closestDist = dist;
                    closestIdx = i;
                }
            }
            if (closestIdx >= 0) {
                draggingVertex = closestIdx;
                return true;
            }
        }

        if (open) {
            if (hitPanel(screenX,screenY,panelW-13,2,10,10)) { open=false; return true; }

            double panelLX = toPanelLX(screenX);
            double panelLY = toPanelLY(screenY);

            if (panelLX >= panelW - RESIZE_MARGIN && panelLY >= panelH - RESIZE_MARGIN && panelLX <= panelW && panelLY <= panelH) {
                resizingPanel = true; resizeMode = 3; return true;
            } else if (panelLX >= panelW - RESIZE_MARGIN && panelLX <= panelW && panelLY >= 0 && panelLY <= panelH) {
                resizingPanel = true; resizeMode = 1; return true;
            } else if (panelLY >= panelH - RESIZE_MARGIN && panelLY <= panelH && panelLX >= 0 && panelLX <= panelW) {
                resizingPanel = true; resizeMode = 2; return true;
            }

            if (hitPanel(screenX,screenY,0,0,panelW-26,TITLE_H)) {
                draggingPanel=true; dragOffX=(int)(screenX-panelX); dragOffY=(int)(screenY-panelY); return true;
            }

            if (hitPanel(screenX,screenY,0,0,panelW,panelH)) {
                double lx = screenX / PANEL_SCALE;
                double ly = screenY / PANEL_SCALE;
                int oy = (int)(panelY / PANEL_SCALE);
                int contentTop = oy + TITLE_H;
                int contentBottom = oy + panelH - 20;

                for (java.util.Map.Entry<String, int[]> entry : checkboxPositions.entrySet()) {
                    String id = entry.getKey();
                    int[] pos = entry.getValue();
                    int cbX = pos[0], cbY = pos[1], cbW = pos[2], cbH = pos[3];

                    boolean isFooterBtn = id.equals("create_text") || id.equals("cancel_edit") || id.equals("close_panel");
                    if (!isFooterBtn && (ly < contentTop || ly >= contentBottom)) {
                        continue;
                    }

                    double checkY = isFooterBtn ? ly : ly + scrollOffset;

                    if (lx >= cbX && lx < cbX + cbW && checkY >= cbY && checkY < cbY + cbH) {
                        if (id.startsWith("product_")) {
                            selectedProduct = Integer.parseInt(id.substring(8));
                            selectedBasis = 0;
                            selectedWind = 1;
                            if (selectedProduct != 4) {
                                otherDropdownOpen = false;
                            }
                            if (isSpcCycloneMode()) {
                                selectedWatchCountyIds.clear();
                            } else if (isSpcWatchMode()) {
                                polyCreated = false;
                                polyVertexCount = 0;
                                hatchDotsCacheDirty = true;
                            }
                            return true;
                        }
                        if (id.equals("other_dropdown_toggle")) {
                            selectedProduct = 4;
                            otherDropdownOpen = !otherDropdownOpen;
                            return true;
                        }
                        if (id.startsWith("other_opt_")) {
                            selectedProduct = 4;
                            selectedOtherProduct = Integer.parseInt(id.substring(10));
                            otherDropdownOpen = false;
                            return true;
                        }
                        if (id.startsWith("sps_mode_")) {
                            selectedSpsMode = Integer.parseInt(id.substring(9));
                            return true;
                        }
                        if (id.startsWith("sps_wind_")) {
                            selectedSpsWind = Integer.parseInt(id.substring(9));
                            return true;
                        }
                        if (id.startsWith("sps_hail_")) {
                            selectedSpsHail = Integer.parseInt(id.substring(9));
                            return true;
                        }
                        if (id.startsWith("win_lvl_")) {
                            selectedWinterLevel = Integer.parseInt(id.substring(8));
                            return true;
                        }
                        if (id.startsWith("win_src_")) {
                            selectedWinterSource = Integer.parseInt(id.substring(8));
                            return true;
                        }
                        if (id.startsWith("win_wind_")) {
                            selectedWinterWind = Integer.parseInt(id.substring(9));
                            return true;
                        }
                        if (id.startsWith("win_vis_")) {
                            selectedWinterVis = Integer.parseInt(id.substring(8));
                            return true;
                        }
                        if (id.startsWith("win_snow_")) {
                            selectedWinterSnow = Integer.parseInt(id.substring(9));
                            selectedWinterIce = 0;
                            return true;
                        }
                        if (id.startsWith("win_ice_")) {
                            selectedWinterIce = Integer.parseInt(id.substring(8));
                            return true;
                        }
                        if (id.equals("win_ff")) {
                            winterFlashFreeze = !winterFlashFreeze;
                            return true;
                        }
                        if (id.startsWith("win_cta_")) {
                            int idx = Integer.parseInt(id.substring(8));
                            if (!selectedWinterCTAs.remove(idx)) {
                                selectedWinterCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.startsWith("cyc_stat_")) {
                            selectedCycloneStatus = Integer.parseInt(id.substring(9));
                            return true;
                        }
                        if (id.startsWith("cyc_cat_")) {
                            selectedCycloneCat = Integer.parseInt(id.substring(8));
                            return true;
                        }
                        if (id.startsWith("cyc_surge_")) {
                            selectedCycloneSurge = Integer.parseInt(id.substring(10));
                            return true;
                        }
                        if (id.startsWith("cyc_cta_")) {
                            int idx = Integer.parseInt(id.substring(8));
                            if (!selectedCycloneCTAs.remove(idx)) {
                                selectedCycloneCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.startsWith("meso_disc_type_")) {
                            selectedMesoscaleDiscussionType = Integer.parseInt(id.substring(15));
                            return true;
                        }
                        if (id.startsWith("meso_disc_prob_")) {
                            selectedMesoscaleDiscussionProbability = Integer.parseInt(id.substring(15));
                            return true;
                        }
                        if (id.startsWith("wtype_")) {
                            selectedWatchType = Integer.parseInt(id.substring(6));
                            return true;
                        }
                        if (id.startsWith("wthreat_")) {
                            selectedWatchThreat = Integer.parseInt(id.substring(8));
                            return true;
                        }
                        if (id.startsWith("wcta_")) {
                            selectedWatchCTA = Integer.parseInt(id.substring(5));
                            return true;
                        }
                        if (id.startsWith("tor_")) {
                            selectedTorType = Integer.parseInt(id.substring(4));
                            return true;
                        }
                        if (id.startsWith("basis_")) {
                            selectedBasis = Integer.parseInt(id.substring(6));
                            return true;
                        }
                        if (id.startsWith("wind_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            selectedWind = (selectedWind == idx) ? -1 : idx;
                            return true;
                        }
                        if (id.startsWith("hail_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            selectedHail = (selectedHail == idx) ? -1 : idx;
                            return true;
                        }
                        if (id.startsWith("loc_")) {
                            selectedLocations = Integer.parseInt(id.substring(4));
                            return true;
                        }
                        if (id.equals("duration_dropdown_toggle")) {
                            durationDropdownOpen = !durationDropdownOpen; return true;
                        }
                        if (id.startsWith("duration_opt_")) {
                            warningDurationMinutes = Integer.parseInt(id.substring(13));
                            durationDropdownOpen = false;
                            return true;
                        }
                        if (id.equals("redraw_hatched")) {
                            if (polyCreated && polyVertexCount >= 3) redrawFromWarnedArea();
                            return true;
                        }
                        if (id.equals("tornado_tag")) { tornadoTag = !tornadoTag; return true; }
                        if (id.equals("eobs_1")) { observedHail = !observedHail; return true; }
                        if (id.equals("eobs_2")) { observedWind = !observedWind; return true; }
                        if (id.equals("additional_reports") || id.equals("ar_1")) { additionalReports = !additionalReports; return true; }
                        if (id.startsWith("tcta_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            if (!torselectedCTAs.remove(idx)) {
                                torselectedCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.startsWith("tscta_")) {
                            int idx = Integer.parseInt(id.substring(6));
                            if (!torselectedSpecialCTAs.remove(idx)) {
                                torselectedSpecialCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.startsWith("cta_")) {
                            int idx = Integer.parseInt(id.substring(4));
                            if (!selectedCTAs.remove(idx)) {
                                selectedCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.startsWith("scta_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            if (!selectedSpecialCTAs.remove(idx)) {
                                selectedSpecialCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.startsWith("mcta_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            if (!selectedMiscCTAs.remove(idx)) {
                                selectedMiscCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.equals("create_text")) {
                            openWarningTextScreen();
                            return true;
                        }
                        if (id.equals("cancel_edit")) {
                            resetAndClose();
                            return true;
                        }
                        if (id.equals("report_law")) { reportToLaw = !reportToLaw; return true; }
                        if (id.equals("warned_visible")) { warnedAreaVisible = !warnedAreaVisible; return true; }
                        if (id.equals("reset_tracking")) { resetState(); return true; }
                        if (id.equals("track_0")) { selectedTrackType = 0; isLineOfStorms = false; return true; }
                        if (id.equals("track_1")) { selectedTrackType = 0; isLineOfStorms = false; return true; }
                        if (id.equals("edit_0")) { selectedEditMode = 0; return true; }
                        if (id.equals("edit_1")) { selectedEditMode = 1; return true; }
                        if (id.equals("edit_2")) { selectedEditMode = 2; return true; }
                        if (id.equals("redraw_track")) { if (phase >= 2) createPolygon(); return true; }
                        if (id.equals("close_panel")) { open = false; return true; }
                    }
                }
                return true;
            }
        }

        double hitRadius = 15 / radarZoom;
        boolean canDragDot = !isSpcWatchMode() && !isWfoCountyProduct() && selectedTrackType != 1;
        if (canDragDot && (open || phase >= 1) && selectedEditMode != 0
                && Math.abs(worldX - activeDotX()) <= hitRadius
                && Math.abs(worldY - activeDotY()) <= hitRadius) {
            draggingDotIdx = 0;
            dragCurrentX = worldX;
            dragCurrentY = worldY;
            return true;
        }

        if (inRect(screenX,screenY,tbBtnX,tbBtnY,tbBtnW,tbBtnH)) { toggleOpen(); return true; }

        return false;
    }

    public boolean mouseDraggedPanel(double screenX, double screenY, int sw, int sh) {
        if (resizingPanel) {
            double panelLX = toPanelLX(screenX);
            double panelLY = toPanelLY(screenY);

            if (resizeMode == 1 || resizeMode == 3) {
                panelW = (int) Math.max(300, panelLX);
            }
            if (resizeMode == 2 || resizeMode == 3) {
                panelH = (int) Math.max(400, panelLY);
            }
            return true;
        }
        if (draggingPanel) {
            panelX=(int)(screenX-dragOffX); panelY=(int)(screenY-dragOffY);
            panelX = Math.max(0, Math.min((int)(sw - panelW * PANEL_SCALE), panelX));
            panelY = Math.max(0, Math.min((int)(sh - panelH * PANEL_SCALE), panelY));
            return true;
        }
        return false;
    }

    public boolean mouseDragged(Font font, double screenX, double screenY, int sw, int sh) {
        double wx = screenToWorldX(screenX);
        double wy = screenToWorldY(screenY);

        if (open) {
            int lx = (int)(screenX / PANEL_SCALE);
            int ly = (int)(screenY / PANEL_SCALE);
            int ox = (int)(panelX / PANEL_SCALE);
            int oy = (int)(panelY / PANEL_SCALE);

            int scrollbarLeft = ox + panelW - 14;
            int scrollbarRight = ox + panelW - 4;
            int trackTop = oy + TITLE_H;
            int trackBottom = oy + panelH - 20;

            if (lx >= scrollbarLeft && lx <= scrollbarRight && ly >= trackTop && ly <= trackBottom) {
                int trackHeight = trackBottom - trackTop;
                float dragPercentage = (float) (ly - trackTop) / trackHeight;
                dragPercentage = Math.max(0.0f, Math.min(1.0f, dragPercentage));
                scrollOffset = (int) (dragPercentage * maxScroll);
                return true;
            }
        }

        if (mouseDraggedPanel(screenX, screenY, sw, sh)) {
            return true;
        }

        if (draggingVertex >= 0 && polyCreated) {
            polyXs[draggingVertex] = wx;
            polyYs[draggingVertex] = wy;
            hatchDotsCacheDirty = true;
            return true;
        }

        if (draggingDotIdx == 0) {
            dragCurrentX = wx;
            dragCurrentY = wy;
            long viewedScan = getCurrentViewedScan();

            switch (phase) {
                case 1 -> {
                    if (viewedScan != dotAScan) {
                        dotBX = wx;
                        dotBY = wy;
                        dotBFrame = currentFrame;
                        dotBScan = viewedScan;
                        activeDotNumber = 2;
                        updateVelocity();
                    } else {
                        dotAX = wx;
                        dotAY = wy;
                    }
                }
                case 2, 4 -> {
                    if (viewedScan == dotAScan) {
                        dotAX = wx;
                        dotAY = wy;
                        updateVelocity();
                    } else if (activeDotNumber == 3 && viewedScan == dotCScan) {
                        dotCX = wx;
                        dotCY = wy;
                        long df = dotCScan - dotAScan;
                        if (df != 0) {
                            velX = (dotCX - dotAX) / (double) df;
                            velY = (dotCY - dotAY) / (double) df;
                        }
                    } else if (viewedScan == dotBScan) {
                        dotBX = wx;
                        dotBY = wy;
                        updateVelocity();
                    } else if (viewedScan > dotBScan && viewedScan != dotAScan) {
                        dotCX = wx;
                        dotCY = wy;
                        dotCFrame = currentFrame;
                        dotCScan = viewedScan;
                        activeDotNumber = 3;
                        long df = dotCScan - dotAScan;
                        if (df != 0) {
                            velX = (dotCX - dotAX) / (double) df;
                            velY = (dotCY - dotAY) / (double) df;
                        }
                    } else {
                        dotBX = wx;
                        dotBY = wy;
                        dotBFrame = currentFrame;
                        dotBScan = viewedScan;
                        updateVelocity();
                    }
                }
                default -> {
                    freeDotX = wx;
                    freeDotY = wy;
                }
            }
            return true;
        }
        return false;
    }

    public void mouseReleased() {
        if (draggingVertex >= 0) {
            countyLabelCacheDirty = true;
            hatchDotsCacheDirty = true;
        }
        if (draggingDotIdx == 0) {
            long viewedScan = getCurrentViewedScan();
            if (phase == 0) {
                dotAX = freeDotX; dotAY = freeDotY;
                dotBX = freeDotX; dotBY = freeDotY;
                dotCX = freeDotX; dotCY = freeDotY;
                dotAFrame = currentFrame;
                dotAScan = viewedScan;
                phase = 1;
                activeDotNumber = 1;
                placedGameTime = getCurrentGameTime();
                placedRadarScan = lastRadarScan;
            } else if (phase == 1) {
                double distMoved = Math.hypot(dotBX - dotAX, dotBY - dotAY);
                if (dotBScan != -1L && dotBScan != dotAScan && distMoved >= MIN_DRAG_DIST) {
                    phase = 2;
                    dispVelX = velX; dispVelY = velY;
                    dispDotAX = dotAX; dispDotAY = dotAY; dispDotAFrame = dotAFrame; dispDotAScan = dotAScan;
                    dispDotBX = dotBX; dispDotBY = dotBY; dispDotBFrame = dotBFrame; dispDotBScan = dotBScan;
                    dispActiveDotNumber = activeDotNumber;

                    createPolygon();

                    if (selectedTrackType == 1 && !polyCreated) {
                        phase = 3;
                        freeDotX = dotAX + POLY_HALF_W_START;
                        freeDotY = dotAY;
                        currentFrame = dotAFrame;
                    }
                } else {
                    dotBX = dotAX;
                    dotBY = dotAY;
                    dotBFrame = -1;
                    dotBScan = -1L;
                    activeDotNumber = 1;
                }
            } else if (phase == 2 || phase == 4) {
                dispVelX = velX; dispVelY = velY;
                dispDotAX = dotAX; dispDotAY = dotAY; dispDotAFrame = dotAFrame; dispDotAScan = dotAScan;
                dispDotBX = dotBX; dispDotBY = dotBY; dispDotBFrame = dotBFrame; dispDotBScan = dotBScan;
                dispDotCX = dotCX; dispDotCY = dotCY; dispDotCFrame = dotCFrame; dispDotCScan = dotCScan;
                dispActiveDotNumber = activeDotNumber;
                phase = 4;
            } else if (phase == 3) {
                lineHalfWidth = Math.hypot(freeDotX - dotAX, freeDotY - dotAY);
                createPolygon();
                phase = 4;
            }
        }
        draggingPanel = false; draggingDotIdx = -1; draggingVertex = -1;
        resizingPanel = false;
    }

    private void createPolygon() {
        if (velX == 0 && velY == 0) return;
        int framesUntilExpiry = warningDurationMinutes * 4;
        double velDist = Math.sqrt(velX * velX + velY * velY);
        if (velDist == 0) return;

        long latestObsScan = (activeDotNumber == 3) ? dotCScan : Math.max(dotAScan, dotBScan);
        long headScan = Math.max(getLiveScan(), latestObsScan);
        double currentHashX = dotAX + (headScan - dotAScan) * velX;
        double currentHashY = dotAY + (headScan - dotAScan) * velY;

        double sx = currentHashX - velX;
        double sy = currentHashY - velY;

        double polyLength = velDist * framesUntilExpiry * POLY_LENGTH_SCALE;
        double nx = velX / velDist, ny = velY / velDist;
        double perpX = -ny, perpY = nx;
        double pixelAhead = Math.max(velDist * 0.5, polyLength * 0.05);

        double ex = currentHashX + nx * (polyLength + pixelAhead);
        double ey = currentHashY + ny * (polyLength + pixelAhead);

        double startWidth = (selectedTrackType == 1) ? lineHalfWidth : POLY_HALF_W_START;

        polyXs[0] = sx + perpX * startWidth; polyYs[0] = sy + perpY * startWidth;
        polyXs[1] = ex + perpX * POLY_HALF_W_END;   polyYs[1] = ey + perpY * POLY_HALF_W_END;
        polyXs[2] = ex - perpX * POLY_HALF_W_END;   polyYs[2] = ey - perpY * POLY_HALF_W_END;
        polyXs[3] = sx - perpX * startWidth; polyYs[3] = sy - perpY * startWidth;

        polyVertexCount = 4;
        polyCreated = true;
        countyHatchOverrides.clear();
        dispVelX = velX; dispVelY = velY;
        dispDotAX = dotAX; dispDotAY = dotAY; dispDotAFrame = dotAFrame; dispDotAScan = dotAScan;
        dispDotBX = dotBX; dispDotBY = dotBY; dispDotBFrame = dotBFrame; dispDotBScan = dotBScan;
        dispDotCX = dotCX; dispDotCY = dotCY; dispDotCFrame = dotCFrame; dispDotCScan = dotCScan;
        dispActiveDotNumber = activeDotNumber;
        countyLabelCacheDirty = true;
        hatchDotsCacheDirty = true;
    }

    private void insertVertex(int idx, double x, double y) {
        for(int i=polyVertexCount;i>idx;i--){polyXs[i]=polyXs[i-1];polyYs[i]=polyYs[i-1];}
        polyXs[idx]=x; polyYs[idx]=y; polyVertexCount++;
        countyLabelCacheDirty = true;
        hatchDotsCacheDirty = true;
    }

    private void removeVertex(int idx) {
        for(int i=idx;i<polyVertexCount-1;i++){polyXs[i]=polyXs[i+1];polyYs[i]=polyYs[i+1];}
        polyVertexCount--;
        countyLabelCacheDirty = true;
        hatchDotsCacheDirty = true;
    }

    private boolean pointInPolygon(double px, double py) {
        boolean inside=false; int j=polyVertexCount-1;
        for(int i=0;i<polyVertexCount;i++){
            double xi=polyXs[i],yi=polyYs[i],xj=polyXs[j],yj=polyYs[j];
            if(((yi>py)!=(yj>py))&&(px<(long)(xj-xi)*(py-yi)/(yj-yi)+xi)) inside=!inside;
            j=i;
        }
        return inside;
    }

    private double pointToSegDist(double px, double py, double x1, double y1, double x2, double y2) {
        double dx=x2-x1,dy=y2-y1,lenSq=dx*dx+dy*dy;
        if(lenSq==0) return Math.hypot(px-x1,py-y1);
        double t=Math.max(0,Math.min(1,((px-x1)*dx+(py-y1)*dy)/lenSq));
        return Math.hypot(px-(x1+t*dx),py-(y1+t*dy));
    }

    private double activeDotX() {
        return switch(phase) {
            case 0, 3 -> freeDotX;
            case 1 -> dotAX;
            default -> dotAX + (getCurrentViewedScan() - dotAScan) * velX;
        };
    }

    private double activeDotY() {
        return switch(phase) {
            case 0, 3 -> freeDotY;
            case 1 -> dotAY;
            default -> dotAY + (getCurrentViewedScan() - dotAScan) * velY;
        };
    }

    private void updateVelocity() {
        long df = dotBScan - dotAScan;
        if (df == 0) return;
        velX = (double)(dotBX - dotAX) / df;
        velY = (double)(dotBY - dotAY) / df;
    }

    private void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int dx=Math.abs(x1-x0),sx=x0<x1?1:-1;
        int dy=Math.abs(y1-y0),sy=y0<y1?1:-1;
        int err=dx-dy,maxI=dx+dy+2;
        for(int i=0;i<=maxI;i++){
            g.fill(x0,y0,x0+1,y0+1,color);
            if(x0==x1&&y0==y1) break;
            int e2=2*err; if(e2>-dy){err-=dy;x0+=sx;} if(e2<dx){err+=dx;y0+=sy;}
        }
    }

    private boolean inRect(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    private double toPanelLX(double screenX) {
        return (screenX - panelX) / PANEL_SCALE;
    }

    private double toPanelLY(double screenY) {
        return (screenY - panelY) / PANEL_SCALE;
    }

    private boolean hitPanel(double sx,double sy,int lx,int ly,int lw,int lh){
        return toPanelLX(sx)>=lx&&toPanelLX(sx)<lx+lw&&toPanelLY(sy)>=ly&&toPanelLY(sy)<ly+lh;
    }

    private void sep(GuiGraphics g,int ox,int cy){g.fill(ox+2,cy,ox+panelW-2,cy+1,PANEL_SEP);}

    private void drawRadio(GuiGraphics g, Font font, int cx, int cy, boolean sel, String label, String id) {
        g.fill(cx-3,cy-3,cx+3,cy+3,PANEL_BDR);g.fill(cx-2,cy-2,cx+2,cy+2,WHITE);
        if(sel)g.fill(cx-1,cy-1,cx+1,cy+1,TEXT_NORMAL);
        g.drawString(font,label,cx+5,cy-fh(font)/2,TEXT_NORMAL,false);

        checkboxPositions.put(id, new int[]{cx-3, cy-3, 8 + font.width(label), 8});
    }

    private void flatBtnDisabled(GuiGraphics g, Font font, int x, int y, int w, int h, String label) {
        g.fill(x,y,x+w,y+h,PANEL_BG);
        g.fill(x,y,x+w,y+1,PANEL_BDR);g.fill(x,y,x+1,y+h,PANEL_BDR);
        g.fill(x+w-1,y,x+w,y+h,PANEL_BDR);g.fill(x,y+h-1,x+w,y+h,PANEL_BDR);
        g.drawString(font,label,x+3,y+(h-fh(font))/2,TEXT_GRAY,false);
    }

    private void drawCheckbox(GuiGraphics g, Font font, int x, int y, boolean checked, String label, String id) {
        g.fill(x,y,x+8,y+8,PANEL_BDR);g.fill(x+1,y+1,x+7,y+7,WHITE);
        if(checked)g.drawString(font,"\u2713",x+1,y,TEXT_NORMAL,false);
        g.drawString(font,label,x+11,y,TEXT_NORMAL,false);

        checkboxPositions.put(id, new int[]{x, y, 12 + font.width(label), 8});
    }


    // I am going to keep this in case of future use
    private void drawCheckboxDisabled(GuiGraphics g, Font font, int x, int y, boolean checked, String label) {
        g.fill(x, y, x + 8, y + 8, PANEL_BDR);
        g.fill(x + 1, y + 1, x + 7, y + 7, PANEL_BG);
        if (checked) g.drawString(font, "\u2713", x + 1, y, TEXT_GRAY, false);
        g.drawString(font, label, x + 11, y, TEXT_GRAY, false);
    }

    private void openWarningTextScreen() {
        textGenerator.openWarningTextScreen();
    }

    public boolean warningTextMouseClicked(double mouseX, double mouseY, int button) {
        if (textGenerator != null) {
            return textGenerator.warningTextMouseClicked(mouseX, mouseY, button);
        }
        return false;
    }

    public boolean warningTextMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (textGenerator != null) {
            return textGenerator.warningTextMouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
        return false;
    }

    public boolean warningTextMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (textGenerator != null) {
            return textGenerator.warningTextMouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        return false;
    }

    public boolean warningTextMouseReleased(double mouseX, double mouseY, int button) {
        if (textGenerator != null) {
            return textGenerator.warningTextMouseReleased(mouseX, mouseY, button);
        }
        return false;
    }

    public boolean warningTextKeyPressed(int keyCode, int scanCode, int modifiers) {
        if (textGenerator != null) {
            return textGenerator.warningTextKeyPressed(keyCode, scanCode, modifiers);
        }
        return false;
    }

    public boolean warningTextCharTyped(char codePoint, int modifiers) {
        if (textGenerator != null) {
            return textGenerator.warningTextCharTyped(codePoint, modifiers);
        }
        return false;
    }

    public void renderWarningTextScreen(GuiGraphics g, int mouseX, int mouseY) {
        if (textGenerator != null) {
            textGenerator.renderWarningTextScreen(g, mouseX, mouseY);
        }
    }

    private double[][] computeWarnedAreaPolygon() {
        List<WorldCanvasData.County> cwaCounties = WorldMapTerrainCache.getJurisdictionalCounties();
        if (!polyCreated || polyVertexCount < 3 || cwaCounties.isEmpty()) return null;

        List<double[]> basePoly = new ArrayList<>(polyVertexCount);
        for (int i = 0; i < polyVertexCount; i++) {
            basePoly.add(new double[]{polyXs[i], polyYs[i]});
        }
        basePoly = cleanPolygonRing(basePoly);
        if (basePoly.size() < 3) return null;

        List<List<double[]>> rawPieces = new ArrayList<>();
        for (WorldCanvasData.County county : cwaCounties) {
            if (county.vertices.size() < 3) continue;
            CountyHatchOverride ov = getCountyHatchOverride(county.id);
            if (ov == CountyHatchOverride.EXCLUDED) {
                continue;
            }

            List<double[]> countyRing = new ArrayList<>(county.vertices.size());
            for (WorldCanvasData.Vertex v : county.vertices) {
                countyRing.add(new double[]{v.x(), v.z()});
            }
            countyRing = cleanPolygonRing(countyRing);
            if (countyRing.size() < 3) continue;

            if (ov == CountyHatchOverride.FORCE_FULL) {
                if (Math.abs(polygonSignedArea(countyRing)) >= 25.0) {
                    rawPieces.add(countyRing);
                }
            } else {
                List<List<double[]>> clippedRings = clipSubjectToGeneralCounty(basePoly, countyRing);
                for (List<double[]> ring : clippedRings) {
                    if (ring.size() >= 3 && Math.abs(polygonSignedArea(ring)) >= 25.0) {
                        rawPieces.add(ring);
                    }
                }
            }
        }

        if (rawPieces.isEmpty()) return null;

        List<List<double[]>> mergedLoops = mergeAdjacentPolygons(rawPieces);
        if (mergedLoops.isEmpty()) return null;

        List<Double> outXList = new ArrayList<>();
        List<Double> outZList = new ArrayList<>();
        for (List<double[]> piece : mergedLoops) {
            if (piece.size() < 3 || Math.abs(polygonSignedArea(piece)) < 25.0) continue;
            if (!outXList.isEmpty()) {
                outXList.add(Double.NaN);
                outZList.add(Double.NaN);
            }
            for (double[] pt : piece) {
                outXList.add(pt[0]);
                outZList.add(pt[1]);
            }
        }

        if (outXList.size() < 3) return null;
        double[] outX = new double[outXList.size()];
        double[] outZ = new double[outZList.size()];
        for (int i = 0; i < outXList.size(); i++) {
            outX[i] = outXList.get(i);
            outZ[i] = outZList.get(i);
        }
        return new double[][]{outX, outZ};
    }

    private List<List<double[]>> clipSubjectToGeneralCounty(List<double[]> subject, List<double[]> county) {
        if (isPolygonConvex(county)) {
            List<double[]> single = sutherlandHodgmanClip(subject, county);
            return single.size() >= 3 ? List.of(single) : List.of();
        }

        List<List<double[]>> triangles = triangulatePolygon(county);
        if (triangles.isEmpty()) {
            List<double[]> fallback = sutherlandHodgmanClip(subject, county);
            return fallback.size() >= 3 ? List.of(fallback) : List.of();
        }

        List<List<double[]>> clippedTris = new ArrayList<>();
        for (List<double[]> tri : triangles) {
            List<double[]> clipped = sutherlandHodgmanClip(subject, tri);
            if (clipped.size() >= 3 && Math.abs(polygonSignedArea(clipped)) >= 1.0) {
                clippedTris.add(clipped);
            }
        }
        if (clippedTris.isEmpty()) return List.of();
        return mergeAdjacentPolygons(clippedTris);
    }

    private List<List<double[]>> triangulatePolygon(List<double[]> poly) {
        List<double[]> pts = new ArrayList<>(cleanPolygonRing(poly));
        int n = pts.size();
        if (n < 3) return List.of();
        if (n == 3) return List.of(pts);

        if (polygonSignedArea(pts) < 0) {
            Collections.reverse(pts);
        }

        List<List<double[]>> result = new ArrayList<>();
        int guard = 0;
        while (pts.size() > 3 && guard < n * n + 16) {
            guard++;
            boolean earFound = false;
            int m = pts.size();
            for (int i = 0; i < m; i++) {
                double[] prev = pts.get((i - 1 + m) % m);
                double[] curr = pts.get(i);
                double[] next = pts.get((i + 1) % m);

                double cross = (curr[0] - prev[0]) * (next[1] - prev[1]) - (curr[1] - prev[1]) * (next[0] - prev[0]);
                if (cross <= 1e-6) continue;

                boolean containsOther = false;
                for (int j = 0; j < m; j++) {
                    if (j == (i - 1 + m) % m || j == i || j == (i + 1) % m) continue;
                    if (pointInTriangle(pts.get(j), prev, curr, next)) {
                        containsOther = true;
                        break;
                    }
                }
                if (!containsOther) {
                    result.add(List.of(prev, curr, next));
                    pts.remove(i);
                    earFound = true;
                    break;
                }
            }
            if (!earFound) break;
        }
        if (pts.size() == 3) {
            result.add(List.of(pts.get(0), pts.get(1), pts.get(2)));
        }
        return result;
    }

    private boolean pointInTriangle(double[] p, double[] a, double[] b, double[] c) {
        double c1 = (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]);
        double c2 = (c[0] - b[0]) * (p[1] - b[1]) - (c[1] - b[1]) * (p[0] - b[0]);
        double c3 = (a[0] - c[0]) * (p[1] - c[1]) - (a[1] - c[1]) * (p[0] - c[0]);
        return (c1 >= -1e-6 && c2 >= -1e-6 && c3 >= -1e-6) || (c1 <= 1e-6 && c2 <= 1e-6 && c3 <= 1e-6);
    }

    private List<double[]> splitEdgesAtTJunctions(List<double[]> rawEdges) {
        List<double[]> vertices = new ArrayList<>();
        for (double[] e : rawEdges) {
            addUniqueVertex(vertices, e[0], e[1]);
            addUniqueVertex(vertices, e[2], e[3]);
        }

        List<double[]> splitEdges = new ArrayList<>();
        for (double[] e : rawEdges) {
            double ax = e[0], ay = e[1], bx = e[2], by = e[3];
            double dx = bx - ax, dy = by - ay;
            double lenSq = dx * dx + dy * dy;
            if (lenSq <= 1e-6) continue;
            double len = Math.sqrt(lenSq);

            List<double[]> onSeg = new ArrayList<>();
            onSeg.add(new double[]{0.0, ax, ay});
            onSeg.add(new double[]{1.0, bx, by});

            for (double[] v : vertices) {
                double t = ((v[0] - ax) * dx + (v[1] - ay) * dy) / lenSq;
                if (t <= 1e-4 || t >= 1.0 - 1e-4) continue;
                double projX = ax + t * dx;
                double projY = ay + t * dy;
                if (Math.hypot(v[0] - projX, v[1] - projY) <= 0.25 && len * t > 0.1 && len * (1.0 - t) > 0.1) {
                    onSeg.add(new double[]{t, v[0], v[1]});
                }
            }

            onSeg.sort(Comparator.comparingDouble(o -> o[0]));
            for (int i = 0; i < onSeg.size() - 1; i++) {
                double[] p1 = onSeg.get(i);
                double[] p2 = onSeg.get(i + 1);
                if (Math.hypot(p2[1] - p1[1], p2[2] - p1[2]) > 0.1) {
                    splitEdges.add(new double[]{p1[1], p1[2], p2[1], p2[2]});
                }
            }
        }
        return splitEdges;
    }

    private void addUniqueVertex(List<double[]> vertices, double x, double y) {
        for (double[] v : vertices) {
            if (Math.hypot(v[0] - x, v[1] - y) <= 0.15) return;
        }
        vertices.add(new double[]{x, y});
    }

    private List<List<double[]>> mergeAdjacentPolygons(List<List<double[]>> polys) {
        List<double[]> rawEdges = new ArrayList<>();
        for (List<double[]> poly : polys) {
            List<double[]> ring = new ArrayList<>(poly);
            if (polygonSignedArea(ring) < 0) {
                Collections.reverse(ring);
            }
            int m = ring.size();
            for (int i = 0; i < m; i++) {
                double[] a = ring.get(i);
                double[] b = ring.get((i + 1) % m);
                if (Math.hypot(a[0] - b[0], a[1] - b[1]) <= 0.1) continue;
                rawEdges.add(new double[]{a[0], a[1], b[0], b[1]});
            }
        }

        List<double[]> splitEdges = splitEdgesAtTJunctions(rawEdges);
        List<double[]> edges = new ArrayList<>();
        for (double[] edge : splitEdges) {
            double ax = edge[0], ay = edge[1], bx = edge[2], by = edge[3];
            int reverseIdx = -1;
            for (int k = 0; k < edges.size(); k++) {
                double[] e = edges.get(k);
                if (Math.hypot(e[0] - bx, e[1] - by) <= 0.35 && Math.hypot(e[2] - ax, e[3] - ay) <= 0.35) {
                    reverseIdx = k;
                    break;
                }
            }
            if (reverseIdx >= 0) {
                edges.remove(reverseIdx);
            } else {
                edges.add(edge);
            }
        }

        List<List<double[]>> loops = new ArrayList<>();
        boolean[] used = new boolean[edges.size()];
        for (int i = 0; i < edges.size(); i++) {
            if (used[i]) continue;
            List<double[]> loop = new ArrayList<>();
            double[] first = edges.get(i);
            used[i] = true;
            loop.add(new double[]{first[0], first[1]});
            double curX = first[2], curY = first[3];

            int steps = 0;
            while (steps <= edges.size()) {
                steps++;
                if (Math.hypot(curX - first[0], curY - first[1]) <= 0.35 && loop.size() >= 3) {
                    break;
                }
                loop.add(new double[]{curX, curY});
                int nextEdge = -1;
                double bestDist = 0.35;
                for (int j = 0; j < edges.size(); j++) {
                    if (used[j]) continue;
                    double[] cand = edges.get(j);
                    double d = Math.hypot(cand[0] - curX, cand[1] - curY);
                    if (d <= bestDist) {
                        bestDist = d;
                        nextEdge = j;
                    }
                }
                if (nextEdge < 0) break;
                used[nextEdge] = true;
                curX = edges.get(nextEdge)[2];
                curY = edges.get(nextEdge)[3];
            }

            List<double[]> cleaned = cleanCollinearLoop(cleanPolygonRing(loop));
            if (cleaned.size() >= 3) {
                loops.add(cleaned);
            }
        }
        return loops.isEmpty() ? polys : loops;
    }

    private List<double[]> cleanCollinearLoop(List<double[]> pts) {
        List<double[]> out = new ArrayList<>(pts);
        boolean changed = true;
        while (changed && out.size() > 3) {
            changed = false;
            int n = out.size();
            for (int i = 0; i < n; i++) {
                double[] prev = out.get((i - 1 + n) % n);
                double[] curr = out.get(i);
                double[] next = out.get((i + 1) % n);
                double cross = Math.abs((curr[0] - prev[0]) * (next[1] - curr[1]) - (curr[1] - prev[1]) * (next[0] - curr[0]));
                double len = Math.hypot(next[0] - prev[0], next[1] - prev[1]);
                if (len > 0 && (cross / len) < 0.05) {
                    out.remove(i);
                    changed = true;
                    break;
                }
            }
        }
        return out;
    }

    private List<double[]> sutherlandHodgmanClip(List<double[]> subject, List<double[]> clipPoly) {
        List<double[]> output = new ArrayList<>(subject);
        int clipSize = clipPoly.size();
        if (clipSize < 3 || output.isEmpty()) return List.of();

        double signedArea = polygonSignedArea(clipPoly);
        boolean ccw = signedArea > 0.0;

        for (int i = 0; i < clipSize; i++) {
            if (output.isEmpty()) break;
            double[] cp1 = clipPoly.get(i);
            double[] cp2 = clipPoly.get((i + 1) % clipSize);

            List<double[]> input = output;
            output = new ArrayList<>();

            double[] s = input.get(input.size() - 1);
            boolean sInside = isInsideClipEdge(s, cp1, cp2, ccw);

            for (double[] e : input) {
                boolean eInside = isInsideClipEdge(e, cp1, cp2, ccw);
                if (eInside) {
                    if (!sInside) {
                        double[] inter = lineEdgeIntersection(s, e, cp1, cp2);
                        if (inter != null) output.add(inter);
                    }
                    output.add(e);
                } else if (sInside) {
                    double[] inter = lineEdgeIntersection(s, e, cp1, cp2);
                    if (inter != null) output.add(inter);
                }
                s = e;
                sInside = eInside;
            }
        }
        return cleanPolygonRing(output);
    }

    private boolean isInsideClipEdge(double[] p, double[] a, double[] b, boolean ccw) {
        double cross = (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]);
        return ccw ? (cross >= -1e-6) : (cross <= 1e-6);
    }

    private double[] lineEdgeIntersection(double[] s, double[] e, double[] a, double[] b) {
        double dx1 = e[0] - s[0];
        double dy1 = e[1] - s[1];
        double dx2 = b[0] - a[0];
        double dy2 = b[1] - a[1];
        double denom = dx1 * dy2 - dy1 * dx2;
        if (Math.abs(denom) < 1e-12) {
            return new double[]{e[0], e[1]};
        }
        double t = ((a[0] - s[0]) * dy2 - (a[1] - s[1]) * dx2) / denom;
        t = Math.max(0.0, Math.min(1.0, t));
        return new double[]{s[0] + t * dx1, s[1] + t * dy1};
    }

    private double polygonSignedArea(List<double[]> poly) {
        double area = 0.0;
        int n = poly.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            area += (poly.get(j)[0] * poly.get(i)[1]) - (poly.get(i)[0] * poly.get(j)[1]);
        }
        return area * 0.5;
    }

    private boolean isPolygonConvex(List<double[]> poly) {
        int n = poly.size();
        if (n < 3) return false;
        int sign = 0;
        for (int i = 0; i < n; i++) {
            double[] p0 = poly.get(i);
            double[] p1 = poly.get((i + 1) % n);
            double[] p2 = poly.get((i + 2) % n);
            double cross = (p1[0] - p0[0]) * (p2[1] - p1[1]) - (p1[1] - p0[1]) * (p2[0] - p1[0]);
            if (Math.abs(cross) > 1e-6) {
                int s = cross > 0 ? 1 : -1;
                if (sign == 0) sign = s;
                else if (sign != s) return false;
            }
        }
        return true;
    }

    private List<double[]> cleanPolygonRing(List<double[]> pts) {
        List<double[]> cleaned = new ArrayList<>(pts.size());
        for (double[] p : pts) {
            if (cleaned.isEmpty()) {
                cleaned.add(p);
            } else {
                double[] prev = cleaned.get(cleaned.size() - 1);
                if (Math.hypot(p[0] - prev[0], p[1] - prev[1]) > 0.1) {
                    cleaned.add(p);
                }
            }
        }
        if (cleaned.size() > 1) {
            double[] first = cleaned.get(0);
            double[] last = cleaned.get(cleaned.size() - 1);
            if (Math.hypot(first[0] - last[0], first[1] - last[1]) <= 0.1) {
                cleaned.remove(cleaned.size() - 1);
            }
        }
        return cleaned;
    }

    private void redrawFromWarnedArea() {
        double[][] computed = computeWarnedAreaPolygon();
        if (computed == null) return;
        List<double[]> firstRing = new ArrayList<>();
        for (int i = 0; i < computed[0].length; i++) {
            if (Double.isNaN(computed[0][i]) || Double.isNaN(computed[1][i])) break;
            firstRing.add(new double[]{computed[0][i], computed[1][i]});
        }
        if (firstRing.size() < 3) return;
        firstRing = simplifyPolygonVertices(firstRing, MAX_POLY_VERTS);
        polyVertexCount = Math.min(firstRing.size(), MAX_POLY_VERTS);
        for (int i = 0; i < polyVertexCount; i++) {
            polyXs[i] = firstRing.get(i)[0];
            polyYs[i] = firstRing.get(i)[1];
        }
        countyHatchOverrides.clear();
        countyLabelCacheDirty = true;
        hatchDotsCacheDirty = true;
    }

    private List<double[]> simplifyPolygonVertices(List<double[]> poly, int maxVerts) {
        List<double[]> pts = new ArrayList<>(poly);
        for (int i = pts.size() - 1; i >= 0 && pts.size() > 3; i--) {
            double[] curr = pts.get(i);
            double[] next = pts.get((i + 1) % pts.size());
            if (Math.hypot(curr[0] - next[0], curr[1] - next[1]) < 4.0) {
                pts.remove(i);
            }
        }
        while (pts.size() > maxVerts && pts.size() > 3) {
            int minIdx = 0;
            double minArea = Double.POSITIVE_INFINITY;
            int n = pts.size();
            for (int i = 0; i < n; i++) {
                double[] prev = pts.get((i - 1 + n) % n);
                double[] curr = pts.get(i);
                double[] next = pts.get((i + 1) % n);
                double area = Math.abs((prev[0] - next[0]) * (curr[1] - prev[1])
                        - (prev[0] - curr[0]) * (next[1] - prev[1])) * 0.5;
                if (area < minArea) {
                    minArea = area;
                    minIdx = i;
                }
            }
            pts.remove(minIdx);
        }
        return pts;
    }

    private boolean polygonIntersectsCounty(double[] ax, double[] az, int aCount, List<WorldCanvasData.Vertex> bVerts) {
        int bCount = bVerts.size();
        for (int i = 0; i < aCount; i++) {
            if (pointInCounty(ax[i], az[i], bVerts)) return true;
        }
        for (int i = 0; i < bCount; i++) {
            if (pointInPolygon(bVerts.get(i).x(), bVerts.get(i).z())) return true;
        }
        for (int i = 0; i < aCount; i++) {
            int ni = (i + 1) % aCount;
            for (int j = 0; j < bCount; j++) {
                int nj = (j + 1) % bCount;
                if (segmentsIntersect2D(
                        ax[i], az[i], ax[ni], az[ni],
                        bVerts.get(j).x(), bVerts.get(j).z(),
                        bVerts.get(nj).x(), bVerts.get(nj).z())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean segmentsIntersect2D(double x1, double y1, double x2, double y2,
                                        double x3, double y3, double x4, double y4) {
        double d1 = (x4 - x3) * (y1 - y3) - (y4 - y3) * (x1 - x3);
        double d2 = (x4 - x3) * (y2 - y3) - (y4 - y3) * (x2 - x3);
        double d3 = (x2 - x1) * (y3 - y1) - (y2 - y1) * (x3 - x1);
        double d4 = (x2 - x1) * (y4 - y1) - (y2 - y1) * (x4 - x1);
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0))
                && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0));
    }

    private int fh(Font font){return font.lineHeight;}
}