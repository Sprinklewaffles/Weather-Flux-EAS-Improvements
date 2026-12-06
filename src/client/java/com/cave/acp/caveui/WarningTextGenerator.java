package com.cave.acp.caveui;

import com.cave.acp.WorldCanvasData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class WarningTextGenerator {

    private final WarnGen warnGen;

    public WarningTextGenerator(WarnGen warnGen) {
        this.warnGen = warnGen;
    }

    public String generateWarningText() {
        List<WorldCanvasData.County> impactedCounties = findImpactedCounties();
        List<WorldCanvasData.Town> impactedTowns = findImpactedTowns();

        StringBuilder sb = new StringBuilder();

        sb.append(getHeader(impactedCounties));
        sb.append("\n\n");

        sb.append(getTitleLine());
        sb.append("\n");

        sb.append(getAffectedAreas(impactedCounties));
        sb.append("\n\n");

        sb.append(getExpirationLine());
        sb.append("\n\n");

        sb.append(getStormLocationSection());
        sb.append("\n\n");

        sb.append(getHazardsSection());
        sb.append("\n\n");

        sb.append(getLocationsImpactedSection(impactedTowns));
        sb.append("\n\n");

        sb.append("PRECAUTIONARY/PREPAREDNESS ACTIONS...\n\n");
        sb.append(getCallsToAction());
        sb.append("\n\n");

        sb.append(getCoordinatesAndMetadata());
        sb.append("\n\n");

        return sb.toString();
    }

    private String getSiteName() {
        return WorldMapTerrainCache.getClientJurisName().toUpperCase(Locale.ROOT);
    }

    private String getHeader(List<WorldCanvasData.County> impactedCounties) {
        String productName = getProductName();
        String site = getSiteName();
        String issuedTime = formatLocalTime(0);

        StringBuilder sameHeader = new StringBuilder();
        if (!impactedCounties.isEmpty()) {
            for (int i = 0; i < impactedCounties.size(); i++) {
                if (i > 0) sameHeader.append("-");
                String code = impactedCounties.get(i).sameCode;
                sameHeader.append(code != null && !code.isBlank() ? code : "000000");
            }
            sameHeader.append("-").append(formatUtcCompact(warnGen.warningDurationMinutes * 2)).append("-\n");
        }

        return sameHeader +
                "BULLETIN - IMMEDIATE BROADCAST REQUESTED\n" +
                productName + "\n" +
                "National Weather Service " + site + "\n" +
                issuedTime + "\n\n" +
                "The National Weather Service in " + site + " has issued a";
    }

    private String getTitleLine() {
        return "\n* " + getProductName() + " for...";
    }

    private String getProductName() {
        int prod = warnGen.selectedProduct;
        return switch (prod) {
            case 0 -> "Tornado Warning";
            case 1 -> "Severe Thunderstorm Warning";
            case 2 -> "Special Weather Statement";
            case 3 -> "Flash Flood Warning";
            default -> "Severe Weather Warning";
        };
    }

    private String getAffectedAreas(List<WorldCanvasData.County> impactedCounties) {
        if (impactedCounties.isEmpty()) {
            int sx = (int) Math.round(warnGen.getCurrentStormX());
            int sz = (int) Math.round(warnGen.getCurrentStormZ());
            return "  Unincorporated Overworld Sector near X: " + sx + ", Z: " + sz + "...";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < impactedCounties.size(); i++) {
            WorldCanvasData.County c = impactedCounties.get(i);
            String dir = getCountySubregion(c);
            String countyLabel = c.name.toLowerCase(Locale.ROOT).endsWith("county")
                    ? c.name
                    : c.name + " County";
            sb.append("  ").append(dir).append(countyLabel).append("...");
            if (i < impactedCounties.size() - 1) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    private String getExpirationLine() {
        int durationMinutes = warnGen.warningDurationMinutes * 2;
        return "* Until " + formatExpirationClock(durationMinutes) + ".";
    }

    private String formatLocalTime(int addMinutes) {
        ZonedDateTime zdt = ZonedDateTime.now().plusMinutes(addMinutes);
        return zdt.format(DateTimeFormatter.ofPattern("h:mm a z EEE MMM d yyyy", Locale.ENGLISH));
    }

    private String formatExpirationClock(int addMinutes) {
        ZonedDateTime zdt = ZonedDateTime.now().plusMinutes(addMinutes);
        return zdt.format(DateTimeFormatter.ofPattern("h:mm a z", Locale.ENGLISH));
    }

    private String formatUtcCompact(int addMinutes) {
        ZonedDateTime utc = Instant.now().atZone(ZoneOffset.UTC).plusMinutes(addMinutes);
        return utc.format(DateTimeFormatter.ofPattern("ddHHmm"));
    }

    private String getStormLocationSection() {
        double stormX = warnGen.getCurrentStormX();
        double stormZ = warnGen.getCurrentStormZ();
        int ix = (int) Math.round(stormX);
        int iz = (int) Math.round(stormZ);

        double moveX = -warnGen.getMotionVelX();
        double moveZ = -warnGen.getMotionVelZ();
        double blocksPerFrame = Math.hypot(moveX, moveZ);

        String locationDesc = findNearestTownReference(stormX, stormZ, ix, iz);
        String hazardDesc = switch (warnGen.selectedProduct) {
            case 0 -> "a confirmed tornado";
            case 1 -> "a severe thunderstorm";
            case 2 -> "a strong thunderstorm";
            case 3 -> "heavy rain producing flash flooding";
            default -> "a severe storm";
        };

        String motionDesc;
        if (blocksPerFrame < 0.5) {
            motionDesc = "nearly stationary";
        } else {
            double blocksPerMin = blocksPerFrame * 4.0;
            int approxMph = (int) Math.max(5, Math.round(blocksPerMin * 0.055));
            String compass = vectorToCompass(moveX, moveZ);
            motionDesc = "moving " + compass + " at " + approxMph + " mph (" + Math.round(blocksPerMin) + " blocks/min)";
        }

        String timeStr = formatExpirationClock(0);
        return "* At " + timeStr + "..." + hazardDesc + " was located\n" +
                "  " + locationDesc + "..." + motionDesc + ".\n";
    }

    private String findNearestTownReference(double wx, double wz, int ix, int iz) {
        List<WorldCanvasData.Town> towns = WorldMapTerrainCache.getClientTowns();
        WorldCanvasData.Town nearest = null;
        double bestDist = Double.POSITIVE_INFINITY;

        for (WorldCanvasData.Town t : towns) {
            if (t.vertices.isEmpty()) continue;
            double cx = 0, cz = 0;
            for (WorldCanvasData.Vertex v : t.vertices) {
                cx += v.x();
                cz += v.z();
            }
            cx /= t.vertices.size();
            cz /= t.vertices.size();
            double d = Math.hypot(wx - cx, wz - cz);
            if (d < bestDist) {
                bestDist = d;
                nearest = t;
            }
        }

        if (nearest != null && bestDist <= 1500.0) {
            if (bestDist < 48.0) {
                return "over " + nearest.name + " (X: " + ix + ", Z: " + iz + ")";
            }
            double cx = 0, cz = 0;
            for (WorldCanvasData.Vertex v : nearest.vertices) {
                cx += v.x();
                cz += v.z();
            }
            cx /= nearest.vertices.size();
            cz /= nearest.vertices.size();
            String dirFromTown = vectorToCompass(wx - cx, wz - cz);
            return Math.round(bestDist) + " blocks " + dirFromTown + " of " + nearest.name + " (X: " + ix + ", Z: " + iz + ")";
        }

        return "near coordinates X: " + ix + ", Z: " + iz;
    }

    private String getHazardsSection() {
        StringBuilder sb = new StringBuilder();
        sb.append("  HAZARD...");

        List<String> hazards = new ArrayList<>();

        if (warnGen.selectedProduct == 0) {
            hazards.add("tornado");
            if (warnGen.selectedHail > 0) {
                hazards.add(getHailSize(warnGen.selectedHail));
            }
        } else if (warnGen.selectedProduct == 1) {
            if (warnGen.selectedWind > 0) {
                hazards.add(getWindSpeed(warnGen.selectedWind));
            }
            if (warnGen.selectedHail > 0) {
                hazards.add(getHailSize(warnGen.selectedHail));
            }
            if (warnGen.tornadoTag) {
                hazards.add("tornado...possible");
            }
        }

        if (hazards.isEmpty()) {
            hazards.add("severe weather");
        }

        for (int i = 0; i < hazards.size(); i++) {
            if (i > 0) sb.append(" and ");
            sb.append(hazards.get(i));
        }
        sb.append(".\n\n");

        if (warnGen.selectedProduct == 0) {
            sb.append("  SOURCE...").append(getTornadoBasis()).append(".\n");
        } else if (warnGen.selectedProduct == 1) {
            sb.append("  SOURCE...").append(getSVRBasis()).append(".\n");
        }

        if (warnGen.selectedProduct == 0) {
            sb.append("\n  IMPACT...Flying debris will be dangerous to those caught without\n")
                    .append("           shelter. Structures, crops, and trees will be damaged or destroyed.");
        } else {
            sb.append("\n  IMPACT...Expect damage to roofs...windows...crops...and trees.");
        }
        return sb.toString();
    }

    private String getTornadoBasis() {
        return switch (warnGen.selectedBasis) {
            case 0 -> "Doppler radar indicated";
            case 1 -> "Squall line with embedded tornadoes";
            case 2 -> "Radar confirmed tornado";
            case 3 -> "Trained weather spotters reported a tornado";
            case 4 -> "Law enforcement reported a tornado";
            case 5 -> "Emergency management reported a tornado";
            case 6 -> "Broadcast media reported a tornado";
            case 7 -> "Public reported a tornado";
            case 8 -> "Waterspout moving onshore";
            case 9 -> "Spotters reported a funnel cloud";
            default -> "Radar indicated";
        };
    }

    private String getSVRBasis() {
        return switch (warnGen.selectedBasis) {
            case 0 -> "Doppler radar indicated";
            case 1 -> "Trained spotters reported";
            case 2 -> "Law Enforcement Reported";
            case 3 -> "Emergency Management Reported";
            case 4 -> "Broadcast Media Reported";
            case 5 -> "Public reported";
            default -> "Radar indicated";
        };
    }

    private String getWindSpeed(int windIdx) {
        return switch (windIdx) {
            case 1 -> "60 mph wind gusts";
            case 2 -> "70 mph wind gusts";
            case 3 -> "80 mph wind gusts";
            case 4 -> "90 mph wind gusts";
            case 5 -> "100 mph wind gusts";
            default -> "damaging wind";
        };
    }

    private String getHailSize(int hailIdx) {
        return switch (hailIdx) {
            case 1 -> "small hail";
            case 2 -> "quarter size hail (1\")";
            case 3 -> "half dollar size hail (1 1/4\")";
            case 4 -> "ping pong size hail (1 1/2\")";
            case 5 -> "golf ball size hail (1 3/4\")";
            case 6 -> "two inch hail (2\")";
            case 7 -> "tennis ball hail (2 1/2\")";
            case 8 -> "baseball size hail (2 3/4\")";
            case 9 -> "three inch hail (3\")";
            case 10 -> "softball size hail (4\")";
            case 11 -> "grapefruit size hail (4 1/2\")";
            case 12 -> "dvd size hail (5\")";
            default -> "hail";
        };
    }

    private String getLocationsImpactedSection(List<WorldCanvasData.Town> impactedTowns) {
        StringBuilder sb = new StringBuilder();
        sb.append("* Locations impacted include...\n");

        if (impactedTowns.isEmpty()) {
            int n = warnGen.getPolygonVertexCount();
            if (n >= 3) {
                double cx = 0, cz = 0;
                double[] xs = warnGen.getPolygonXs();
                double[] zs = warnGen.getPolygonYs();
                for (int i = 0; i < n; i++) {
                    cx += xs[i];
                    cz += zs[i];
                }
                sb.append("  Rural areas near X: ").append(Math.round(cx / n))
                        .append(", Z: ").append(Math.round(cz / n)).append(".");
            } else {
                sb.append("  Mostly rural and unpopulated areas.");
            }
            return sb.toString();
        }

        List<String> names = new ArrayList<>();
        for (WorldCanvasData.Town t : impactedTowns) {
            names.add(t.name);
        }

        if (names.size() == 1) {
            sb.append("  ").append(names.get(0)).append(".");
        } else {
            StringBuilder joined = new StringBuilder();
            for (int i = 0; i < names.size(); i++) {
                if (i == names.size() - 1) {
                    joined.append("and ").append(names.get(i)).append(".");
                } else {
                    joined.append(names.get(i)).append("...");
                }
            }
            sb.append(wrapIndented(joined.toString(), 62));
        }
        return sb.toString();
    }

    private String wrapIndented(String text, int maxCols) {
        StringBuilder out = new StringBuilder();
        String[] tokens = text.split(" ");
        int lineLen = 2;
        out.append("  ");
        for (String tok : tokens) {
            if (lineLen > 2 && lineLen + tok.length() + 1 > maxCols) {
                out.append("\n  ");
                lineLen = 2;
            } else if (lineLen > 2) {
                out.append(" ");
                lineLen++;
            }
            out.append(tok);
            lineLen += tok.length();
        }
        return out.toString();
    }

    public WarnGen getWarnGen() {
        return warnGen;
    }

    private String getCallsToAction() {
        int prod = warnGen.selectedProduct;
        if (prod == 0) {
            return getTornadoWarningCTAs();
        } else if (prod == 1) {
            return getSevereThunderstormCTAs();
        }
        return "Move to an interior room on the lowest floor of a sturdy building.";
    }

    private String getTornadoWarningCTAs() {
        List<String> ctas = new ArrayList<>();
        ctas.add("Move quickly to a safe shelter such as an interior room...a basement...or an underground shelter.");

        if (warnGen.torselectedCTAs == 0) {
            ctas.add("This is a TORNADO EMERGENCY situation. Seek shelter immediately!");
        } else if (warnGen.torselectedCTAs == 2) {
            ctas.add("Light structures will not provide adequate shelter from this tornado. Move to the nearest sturdy building and enter an interior room on the lowest floor.");
        } else if (warnGen.torselectedCTAs == 3) {
            ctas.add("Move to an interior room on the lowest floor of a sturdy building. Avoid windows.");
        }

        if (warnGen.torselectedSpecialCTAs == 1) {
            ctas.add("Intense thunderstorm lines can produce brief tornadoes and widespread significant wind damage.");
        } else if (warnGen.torselectedSpecialCTAs == 2) {
            ctas.add("If on or near the water...get away and move to shore immediately.");
        }

        return String.join("\n\n", ctas);
    }

    private String getSevereThunderstormCTAs() {
        List<String> ctas = new ArrayList<>();

        if (warnGen.tornadoTag) {
            ctas.add("Remain alert for a possible tornado! Tornadoes can develop quickly from severe thunderstorms. If you spot a tornado go at once into a basement or small central room in a sturdy structure.");
        }

        ctas.add("For your protection move to an interior room on the lowest floor of a building.");

        if (warnGen.selectedHail > 0 && warnGen.selectedWind > 0) {
            ctas.add("Prepare immediately for large hail and damaging winds. Players outside should move immediately to shelter inside a strong building. Stay away from windows.");
        } else if (warnGen.selectedHail > 0) {
            ctas.add("Prepare immediately for large hail. Seek shelter inside a well-built structure. Stay away from windows.");
        } else if (warnGen.selectedWind > 0) {
            ctas.add("Prepare immediately for damaging winds. Seek shelter inside a well-built structure. Stay away from windows.");
        }

        if (warnGen.selectedCTAs == 4) {
            ctas.add("This storm is producing large hail. SEEK SHELTER NOW inside a sturdy structure and stay away from windows!");
        } else if (warnGen.selectedCTAs == 5) {
            ctas.add("This is a DANGEROUS SITUATION. This storm is producing widespread wind damage. SEEK SHELTER NOW inside a sturdy structure and stay away from windows!");
        } else if (warnGen.selectedCTAs == 8) {
            ctas.add("This is a potentially deadly storm. Seek shelter in an interior room on the lowest floor of a well-built structure.");
        }

        if (warnGen.selectedSpecialCTAs == 2) {
            ctas.add("Thunderstorm lines can produce brief tornadoes and widespread significant wind damage.");
        } else if (warnGen.selectedSpecialCTAs == 3) {
            ctas.add("This thunderstorm is capable of producing all types of severe weather including large hail and destructive winds.");
        }

        if (warnGen.selectedMiscCTAs == 2) {
            ctas.add("If on or near a lake...get away from the water and move indoors. Lightning can strike near the thunderstorm.");
        } else if (warnGen.selectedMiscCTAs == 3) {
            ctas.add("Torrential rainfall is occurring with this storm...and may lead to flash flooding. Do not drive through flooded roadways.");
        }

        if (warnGen.reportToLaw) {
            ctas.add("To report severe weather...contact your nearest emergency management or server staff.");
        }

        return String.join("\n\n", ctas);
    }

    private String getCoordinatesAndMetadata() {
        StringBuilder sb = new StringBuilder();
        sb.append("&&\n\n");

        int n = warnGen.getPolygonVertexCount();
        if (n >= 3) {
            double[] xs = warnGen.getPolygonXs();
            double[] zs = warnGen.getPolygonYs();
            sb.append("POLY...XZ");
            for (int i = 0; i < n; i++) {
                sb.append(" ").append(Math.round(xs[i])).append(" ").append(Math.round(zs[i]));
            }
            sb.append("\n");
        }

        double moveX = -warnGen.getMotionVelX();
        double moveZ = -warnGen.getMotionVelZ();
        int deg = vectorToDegrees(moveX, moveZ);
        int blocksPerMin = (int) Math.round(Math.hypot(moveX, moveZ) * 4.0);
        int sx = (int) Math.round(warnGen.getCurrentStormX());
        int sz = (int) Math.round(warnGen.getCurrentStormZ());
        String utcTime = Instant.now().atZone(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("HHmm")) + "Z";

        sb.append(String.format("TIME...MOT...LOC %s %03dDEG %dBPM %d %d\n\n", utcTime, deg, blocksPerMin, sx, sz));

        if (warnGen.selectedProduct == 0) {
            sb.append("TORNADO...CONFIRMED\n");
        } else if (warnGen.selectedProduct == 1) {
            if (warnGen.tornadoTag) {
                sb.append("TORNADO...POSSIBLE\n");
            }
            if (warnGen.selectedHail > 0) {
                sb.append("HAIL THREAT...RADAR INDICATED\n");
                sb.append("MAX HAIL SIZE...").append(getHailSizeInches(warnGen.selectedHail)).append(" IN\n");
            }
            if (warnGen.selectedWind > 0) {
                sb.append("WIND THREAT...RADAR INDICATED\n");
                sb.append("MAX WIND GUST...").append(getWindSpeedMPH(warnGen.selectedWind)).append(" MPH\n");
            }
        }

        sb.append("\n$$\n\n");
        sb.append("!**NAME/INITIALS**!");

        return sb.toString();
    }

    private List<WorldCanvasData.County> findImpactedCounties() {
        List<WorldCanvasData.County> result = new ArrayList<>();
        int n = warnGen.getPolygonVertexCount();
        double[] px = warnGen.getPolygonXs();
        double[] pz = warnGen.getPolygonYs();

        for (WorldCanvasData.County c : WorldMapTerrainCache.getJurisdictionalCounties()) {
            if (c.vertices.size() < 3) continue;
            if (n >= 3) {
                if (polygonsIntersect(px, pz, n, c.vertices)) {
                    result.add(c);
                }
            } else if (pointInVertexList(warnGen.getCurrentStormX(), warnGen.getCurrentStormZ(), c.vertices)) {
                result.add(c);
            }
        }
        return result;
    }

    private List<WorldCanvasData.Town> findImpactedTowns() {
        List<WorldCanvasData.Town> result = new ArrayList<>();
        int n = warnGen.getPolygonVertexCount();
        double[] px = warnGen.getPolygonXs();
        double[] pz = warnGen.getPolygonYs();

        for (WorldCanvasData.Town t : WorldMapTerrainCache.getClientTowns()) {
            if (t.vertices.size() < 3) continue;
            if (n >= 3) {
                if (polygonsIntersect(px, pz, n, t.vertices)) {
                    result.add(t);
                }
            } else if (pointInVertexList(warnGen.getCurrentStormX(), warnGen.getCurrentStormZ(), t.vertices)) {
                result.add(t);
            }
        }
        return result;
    }

    private String getCountySubregion(WorldCanvasData.County county) {
        int n = warnGen.getPolygonVertexCount();
        if (n < 3 || county.vertices.isEmpty()) return "";

        double cMinX = Double.POSITIVE_INFINITY, cMaxX = Double.NEGATIVE_INFINITY;
        double cMinZ = Double.POSITIVE_INFINITY, cMaxZ = Double.NEGATIVE_INFINITY;
        for (WorldCanvasData.Vertex v : county.vertices) {
            if (v.x() < cMinX) cMinX = v.x();
            if (v.x() > cMaxX) cMaxX = v.x();
            if (v.z() < cMinZ) cMinZ = v.z();
            if (v.z() > cMaxZ) cMaxZ = v.z();
        }
        double cCenterX = (cMinX + cMaxX) * 0.5;
        double cCenterZ = (cMinZ + cMaxZ) * 0.5;
        double cHalfW = Math.max(1.0, (cMaxX - cMinX) * 0.5);
        double cHalfH = Math.max(1.0, (cMaxZ - cMinZ) * 0.5);

        double[] px = warnGen.getPolygonXs();
        double[] pz = warnGen.getPolygonYs();
        double wCenterX = 0, wCenterZ = 0;
        for (int i = 0; i < n; i++) {
            wCenterX += px[i];
            wCenterZ += pz[i];
        }
        wCenterX /= n;
        wCenterZ /= n;

        double nx = (wCenterX - cCenterX) / cHalfW;
        double nz = (wCenterZ - cCenterZ) / cHalfH;

        String ns = nz < -0.3 ? "Northern " : (nz > 0.3 ? "Southern " : "");
        String ew = nx < -0.3 ? "western " : (nx > 0.3 ? "eastern " : "");
        if (ns.isEmpty() && !ew.isEmpty()) {
            return Character.toUpperCase(ew.charAt(0)) + ew.substring(1);
        }
        if (!ns.isEmpty() && !ew.isEmpty()) {
            return ns.trim() + ew + " ";
        }
        return ns;
    }

    private boolean polygonsIntersect(double[] ax, double[] az, int aCount, List<WorldCanvasData.Vertex> bVerts) {
        int bCount = bVerts.size();
        for (int i = 0; i < aCount; i++) {
            if (pointInVertexList(ax[i], az[i], bVerts)) return true;
        }
        for (int i = 0; i < bCount; i++) {
            if (pointInArray(bVerts.get(i).x(), bVerts.get(i).z(), ax, az, aCount)) return true;
        }
        for (int i = 0; i < aCount; i++) {
            int ni = (i + 1) % aCount;
            for (int j = 0; j < bCount; j++) {
                int nj = (j + 1) % bCount;
                if (segmentsIntersect(
                        ax[i], az[i], ax[ni], az[ni],
                        bVerts.get(j).x(), bVerts.get(j).z(),
                        bVerts.get(nj).x(), bVerts.get(nj).z())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean pointInVertexList(double px, double pz, List<WorldCanvasData.Vertex> verts) {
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

    private boolean pointInArray(double px, double pz, double[] xs, double[] zs, int n) {
        boolean inside = false;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            if (((zs[i] > pz) != (zs[j] > pz)) && (px < (xs[j] - xs[i]) * (pz - zs[i]) / (zs[j] - zs[i]) + xs[i])) {
                inside = !inside;
            }
        }
        return inside;
    }

    private boolean segmentsIntersect(double x1, double y1, double x2, double y2,
                                      double x3, double y3, double x4, double y4) {
        double d1 = cross(x3, y3, x4, y4, x1, y1);
        double d2 = cross(x3, y3, x4, y4, x2, y2);
        double d3 = cross(x1, y1, x2, y2, x3, y3);
        double d4 = cross(x1, y1, x2, y2, x4, y4);
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0))
                && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0));
    }

    private double cross(double ax, double ay, double bx, double by, double cx, double cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    private String vectorToCompass(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        if (angle < 0) angle += 360.0;
        String[] dirs = {"north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest"};
        int idx = (int) Math.round(angle / 45.0) % 8;
        return dirs[idx];
    }

    private int vectorToDegrees(double dx, double dz) {
        double fromAngle = Math.toDegrees(Math.atan2(-dx, dz));
        if (fromAngle < 0) fromAngle += 360.0;
        return (int) Math.round(fromAngle) % 360;
    }

    private String getHailSizeInches(int hailIdx) {
        return switch (hailIdx) {
            case 1 -> "0.25";
            case 2 -> "1.00";
            case 3 -> "1.25";
            case 4 -> "1.50";
            case 5 -> "1.75";
            case 6 -> "2.00";
            case 7 -> "2.50";
            case 8 -> "2.75";
            case 9 -> "3.00";
            case 10 -> "4.00";
            case 11 -> "4.50";
            case 12 -> "5.00";
            default -> "0.00";
        };
    }

    private String getWindSpeedMPH(int windIdx) {
        return switch (windIdx) {
            case 1 -> "60";
            case 2 -> "70";
            case 3 -> "80";
            case 4 -> "90";
            case 5 -> "100";
            default -> "0";
        };
    }

    private WarningTextScreen warningTextScreen;

    public String insertPlayerName(String warningText, String playerName) {
        return warningText.replace("!**NAME/INITIALS**!", playerName);
    }

    public void openWarningTextScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.font != null) {
            if (warningTextScreen == null || !warningTextScreen.isOpen()) {
                warningTextScreen = new WarningTextScreen(
                        this,
                        mc.font,
                        mc.getWindow().getGuiScaledWidth(),
                        mc.getWindow().getGuiScaledHeight()
                );
            }
        }
    }

    public void renderWarningTextScreen(GuiGraphics g, int mouseX, int mouseY) {
        if (warningTextScreen != null && warningTextScreen.isOpen()) {
            warningTextScreen.render(g, mouseX, mouseY);
        }
    }

    public boolean warningTextMouseClicked(double mouseX, double mouseY, int button) {
        if (warningTextScreen != null && warningTextScreen.isOpen()) {
            return warningTextScreen.mouseClicked(mouseX, mouseY, button);
        }
        return false;
    }

    public boolean warningTextMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (warningTextScreen != null && warningTextScreen.isOpen()) {
            return warningTextScreen.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
        return false;
    }

    public boolean warningTextMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (warningTextScreen != null && warningTextScreen.isOpen()) {
            return warningTextScreen.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        return false;
    }

    public boolean warningTextMouseReleased(double mouseX, double mouseY, int button) {
        if (warningTextScreen != null && warningTextScreen.isOpen()) {
            return warningTextScreen.mouseReleased(mouseX, mouseY, button);
        }
        return false;
    }
}