package com.cave.acp.caveui;

import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.WorldCanvasData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class WarningTextGenerator {

    private static int nextSpcWatchNumber = 701;
    private static int nextSpcDiscussionNumber = 1;
    private static int nextWfoEventNumber = 1;
    private static int nextWmoSeqNumber = 280;

    private final WarnGen warnGen;
    private WarningTextScreen warningTextScreen;

    public WarningTextGenerator(WarnGen warnGen) {
        this.warnGen = warnGen;
    }

    private boolean isTornadoEmergency() {
        return warnGen.getActiveWfoProduct() == 0 && warnGen.selectedTorType == 3;
    }

    private boolean isTornadoPds() {
        return warnGen.getActiveWfoProduct() == 0 && warnGen.selectedTorType == 2;
    }

    private boolean isTornadoConfirmed() {
        return warnGen.getActiveWfoProduct() == 0 && (warnGen.selectedBasis >= 2 || isTornadoEmergency());
    }

    private int getSvrDamageTier() {
        if (warnGen.getActiveWfoProduct() != 1) return 0;
        if (warnGen.selectedWind >= 3 || warnGen.selectedHail >= 8) {
            return 2;
        }
        if (warnGen.selectedWind == 2 || warnGen.selectedHail >= 5) {
            return 1;
        }
        return 0;
    }

    private String extractDisplayOfficeName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Hazelton";
        }
        String stripped = raw.replaceAll("\\s*\\[K[A-Za-z]{3}\\]\\s*$", "").trim();
        return stripped.isEmpty() ? "Hazelton" : stripped;
    }

    private String extractCustomOffice3(String raw) {
        if (raw == null || raw.isBlank()) {
            return "HAZ";
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[K([A-Za-z]{3})\\]\\s*$").matcher(raw.trim());
        if (m.find()) {
            return m.group(1).toUpperCase(Locale.ROOT);
        }
        String lettersOnly = raw.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        if (lettersOnly.length() >= 3) {
            return lettersOnly.substring(0, 3);
        }
        return (lettersOnly + "XXX").substring(0, 3);
    }

    public String generateWarningText() {
        List<WorldCanvasData.County> impactedCounties = findImpactedCounties();
        List<WorldCanvasData.Town> impactedTowns = findImpactedTowns();

        if (warnGen.isSpcWatchMode()) {
            if (warnGen.selectedProduct == 6) {
                return generateSpcDiscussionBulletin(impactedCounties);
            }
            return generateSpcWatchBulletin(impactedCounties);
        }

        int activeProd = warnGen.getActiveWfoProduct();
        if (activeProd == 2 && warnGen.selectedSpsMode == 1) {
            return buildCustomSpsBulletin(
                    "Strong to gusty winds and brief heavy rainfall are moving across the area.",
                    "Gusty winds up to 45 mph and small hail.",
                    "",
                    "Gusty winds could knock down tree limbs and blow around unsecured objects."
            );
        }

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

    public String buildCustomSpsBulletin(String customBody, String hazard, String source, String impact) {
        List<WorldCanvasData.County> impactedCounties = findImpactedCounties();
        List<WorldCanvasData.Town> impactedTowns = findImpactedTowns();

        String bodyText = (customBody != null && !customBody.trim().isEmpty())
                ? customBody.trim()
                : "Significant weather conditions are occurring across the warned area.";
        String cleanHazard = hazard != null ? hazard.trim() : "";
        String cleanSource = source != null ? source.trim() : "";
        String cleanImpact = impact != null ? impact.trim() : "";

        StringBuilder sb = new StringBuilder();

        sb.append(getHeader(impactedCounties));
        sb.append("\n\n");

        sb.append("* Special Weather Statement for...\n");
        sb.append(getAffectedAreas(impactedCounties));
        sb.append("\n\n");

        sb.append(getExpirationLine());
        sb.append("\n\n");

        sb.append("* At ").append(formatExpirationClock(0)).append(", ").append(bodyText);
        sb.append("\n\n");

        if (!cleanHazard.isEmpty()) {
            sb.append("  HAZARD...").append(cleanHazard).append("\n\n");
        }
        if (!cleanSource.isEmpty()) {
            sb.append("  SOURCE...").append(cleanSource).append("\n\n");
        }
        if (!cleanImpact.isEmpty()) {
            sb.append("  IMPACT...").append(cleanImpact).append("\n\n");
        }

        sb.append(getLocationsImpactedSection(impactedTowns));
        sb.append("\n\n");

        sb.append("PRECAUTIONARY/PREPAREDNESS ACTIONS...\n\n");
        sb.append("If outdoors, consider seeking shelter inside a building.");
        sb.append("\n\n");

        sb.append(getCoordinatesAndMetadata());
        sb.append("\n\n");

        return sb.toString();
    }

    private String resolveSpcOfficeName() {
        String hostWfo = BroadcasterAwipsClientNetwork.getBoundJurisName();
        if (hostWfo == null || hostWfo.isBlank()) {
            hostWfo = WorldMapTerrainCache.getClientJurisName();
        }
        return extractDisplayOfficeName(hostWfo);
    }

    private String getSiteName() {
        if (warnGen.isSpcWatchMode()) {
            return "Storm Prediction Center " + toTitleCase(resolveSpcOfficeName());
        }
        String raw = WorldMapTerrainCache.getClientJurisName();
        return toTitleCase(extractDisplayOfficeName(raw));
    }

    private String getOffice3LetterCode() {
        String raw = BroadcasterAwipsClientNetwork.getBoundJurisName();
        if (raw == null || raw.isBlank()) {
            raw = WorldMapTerrainCache.getClientJurisName();
        }
        return extractCustomOffice3(raw);
    }

    private String generateSpcWatchBulletin(List<WorldCanvasData.County> impactedCounties) {
        int watchNum = nextSpcWatchNumber++;
        int selDigit = (watchNum % 9) + 1;
        int durationMinutes = warnGen.getEffectiveDurationMinutes();

        ZonedDateTime nowUtc = Instant.now().atZone(ZoneOffset.UTC);
        ZonedDateTime endUtc = nowUtc.plusMinutes(durationMinutes);

        String wmoTimestamp = nowUtc.format(DateTimeFormatter.ofPattern("ddHHmm"));
        String purgeUtc = endUtc.format(DateTimeFormatter.ofPattern("ddHHmm"));
        String vtecStart = nowUtc.format(DateTimeFormatter.ofPattern("yyMMdd'T'HHmm'Z'"));
        String vtecEnd = endUtc.format(DateTimeFormatter.ofPattern("yyMMdd'T'HHmm'Z'"));

        String selIssuedUtcStr = nowUtc.format(DateTimeFormatter.ofPattern("HHmm 'UTC' EEE MMM d yyyy", Locale.ENGLISH));
        String wouIssuedUtcStr = nowUtc.format(DateTimeFormatter.ofPattern("HHmm 'UTC' EEE MMM dd yyyy", Locale.ENGLISH))
                .toUpperCase(Locale.ROOT);
        String startClockStr = nowUtc.format(DateTimeFormatter.ofPattern("HHmm 'UTC'", Locale.ENGLISH));
        String endClockStr = endUtc.format(DateTimeFormatter.ofPattern("HHmm 'UTC'", Locale.ENGLISH));
        String dayPeriodStr = formatDayAndPeriod(nowUtc);

        String spcOffice = resolveSpcOfficeName();
        String spcOfficeUpper = spcOffice.toUpperCase(Locale.ROOT);
        String spcOffice3 = getOffice3LetterCode();
        String spcOffice4 = "K" + spcOffice3;

        String baseWatchName = getSpcBaseWatchName();
        boolean isPds = (warnGen.selectedProduct <= 3 && warnGen.selectedWatchType == 1);
        String pdsPrefix = isPds ? "Particularly Dangerous Situation " : "";
        String fullWatchTitle = pdsPrefix + baseWatchName;
        String upperWatchName = baseWatchName.toUpperCase(Locale.ROOT);

        String wmoHeader = switch (warnGen.selectedProduct) {
            case 2 -> "WGUS64";
            case 3 -> "WWUS40";
            case 4, 5 -> "WTNT34";
            default -> "WWUS20";
        };
        String awipsPil = switch (warnGen.selectedProduct) {
            case 2 -> "FFA" + selDigit;
            case 3 -> "WSA" + selDigit;
            case 4 -> (warnGen.selectedCycloneStatus == 1 ? "TRW" : "TRA") + selDigit;
            case 5 -> (warnGen.selectedCycloneStatus == 1 ? "HUW" : "HUA") + selDigit;
            default -> "SEL" + selDigit;
        };
        String vtecPhenomena = switch (warnGen.selectedProduct) {
            case 0 -> "TO";
            case 2 -> "FF";
            case 3 -> "WS";
            case 4 -> "TR";
            case 5 -> "HU";
            default -> "SV";
        };
        String vtecSig = (warnGen.isSpcCycloneMode() && warnGen.selectedCycloneStatus == 1) ? "W" : "A";

        StringBuilder sameCodes = new StringBuilder();
        if (!impactedCounties.isEmpty()) {
            for (int i = 0; i < impactedCounties.size(); i++) {
                if (i > 0) sameCodes.append("-");
                String code = impactedCounties.get(i).sameCode;
                sameCodes.append(code != null && !code.isBlank() ? code : "000000");
            }
            sameCodes.append("-").append(purgeUtc).append("-");
        } else {
            sameCodes.append(warnGen.isSpcCycloneMode() ? "AMZ000-" : "OVW000-").append(purgeUtc).append("-");
        }

        int resolvedWindMph = getResolvedSpcWindMph();
        String resolvedHailStr = (warnGen.selectedHail > 0)
                ? formatHailDisplay(warnGen.selectedHail)
                : (warnGen.selectedProduct == 0 ? "1 inch" : "1.5 inches");

        StringBuilder sb = new StringBuilder();

        sb.append(String.format("%03d\n", 300 + (watchNum % 99)));
        sb.append(wmoHeader).append(" ").append(spcOffice4).append(" ").append(wmoTimestamp).append("\n");
        sb.append(awipsPil).append("\n");
        sb.append("SPC WW ").append(wmoTimestamp).append("\n");
        sb.append(sameCodes).append("\n\n");

        sb.append("URGENT - IMMEDIATE BROADCAST REQUESTED\n");
        sb.append(baseWatchName).append(" Number ").append(watchNum).append("\n");
        sb.append(warnGen.isSpcCycloneMode()
                ? "NWS National Hurricane Center / SPC " + spcOffice + "\n"
                : "NWS Storm Prediction Center " + spcOffice + "\n");
        sb.append(selIssuedUtcStr).append("\n\n");
        sb.append("The National Weather Service has issued a\n\n");

        sb.append("- ").append(fullWatchTitle).append(" for portions of\n");
        if (impactedCounties.isEmpty()) {
            int sx = (int) Math.round(warnGen.getCurrentStormX());
            int sz = (int) Math.round(warnGen.getCurrentStormZ());
            if (warnGen.isSpcCycloneMode()) {
                sb.append("  Offshore Marine Waters and Adjacent Coastal Zones near X: ").append(sx).append(", Z: ").append(sz).append("\n\n");
            } else {
                sb.append("  Unincorporated Overworld Sector near X: ").append(sx).append(", Z: ").append(sz).append("\n\n");
            }
        } else {
            for (WorldCanvasData.County c : impactedCounties) {
                sb.append("  ").append(c.name.trim()).append("\n");
            }
            sb.append("\n");
        }

        sb.append(wrapIndentedWithBullet(
                "- Effective this " + dayPeriodStr + " from " + startClockStr + " until " + endClockStr + "."
        )).append("\n\n");

        sb.append("- Primary threats include...\n");
        for (String threatLine : buildSpcPrimaryThreatLines(resolvedWindMph, resolvedHailStr)) {
            sb.append("  ").append(threatLine).append("\n");
        }
        sb.append("\n");

        sb.append(wrapParagraph(buildSpcSummaryLine(), 66)).append("\n\n");
        sb.append(wrapParagraph(buildSpcAreaAxisLine(impactedCounties, baseWatchName, selDigit, spcOffice4), 66)).append("\n\n");

        sb.append("PRECAUTIONARY/PREPAREDNESS ACTIONS...\n\n");
        sb.append(wrapParagraph(buildSpcRememberBlock(baseWatchName), 66)).append("\n\n");

        sb.append("&&\n\n");
        sb.append("OTHER WATCH INFORMATION...CONTINUE...WW ").append(watchNum - 2)
                .append("...WW ").append(watchNum - 1).append("...\n\n");
        sb.append(wrapParagraph(buildSpcAviationLine(resolvedWindMph, resolvedHailStr), 66)).append("\n\n");

        double[][] effPoly = warnGen.buildEffectivePolygon();
        if (effPoly != null && effPoly[0].length >= 3) {
            double[] xs = effPoly[0];
            double[] zs = effPoly[1];
            sb.append("POLY...XZ");
            for (int i = 0; i < xs.length; i++) {
                if (Double.isNaN(xs[i]) || Double.isNaN(zs[i])) continue;
                sb.append(" ").append(Math.round(xs[i])).append(" ").append(Math.round(zs[i]));
            }
            sb.append("\n\n");
        }

        sb.append("...!**NAME/INITIALS**!\n\n");

        sb.append("--- --- --- --- ---\n\n");
        sb.append(String.format("%03d\n", 100 + (watchNum % 99)));
        sb.append("WOUS64 ").append(spcOffice4).append(" ").append(wmoTimestamp).append("\n");
        sb.append("WOU").append(selDigit).append("\n\n");
        sb.append(upperWatchName).append(" OUTLINE UPDATE FOR WT ").append(watchNum).append("\n");
        sb.append("NWS STORM PREDICTION CENTER ").append(spcOfficeUpper).append("\n");
        sb.append(wouIssuedUtcStr).append("\n\n");
        sb.append(upperWatchName).append(" ").append(watchNum).append(" IS IN EFFECT UNTIL ")
                .append(endClockStr.toUpperCase(Locale.ROOT)).append(" FOR THE\n");
        sb.append(" FOLLOWING LOCATIONS\n\n");
        sb.append(sameCodes).append("\n");
        sb.append(String.format("/O.NEW.%s.%s.%s.%04d.%s-%s/\n\n", spcOffice4, vtecPhenomena, vtecSig, watchNum, vtecStart, vtecEnd));

        sb.append("OW\n");
        sb.append(".    ").append(spcOfficeUpper).append(" COUNTIES INCLUDED ARE\n\n");
        sb.append(formatCountyColumns(impactedCounties)).append("\n\n");
        sb.append("$$\n");

        return sb.toString();
    }

    private String generateSpcDiscussionBulletin(List<WorldCanvasData.County> impactedCounties) {
        int discussionNum = nextSpcDiscussionNumber++;
        ZonedDateTime nowUtc = Instant.now().atZone(ZoneOffset.UTC);
        ZonedDateTime endUtc = (warnGen.isEditingWarning() && warnGen.getEditingExpiresTimeMs() > 0L)
                ? Instant.ofEpochMilli(warnGen.getEditingExpiresTimeMs()).atZone(ZoneOffset.UTC)
                : nowUtc.plusMinutes(warnGen.getEffectiveDurationMinutes());

        String wmoTimestamp = nowUtc.format(DateTimeFormatter.ofPattern("ddHHmm"));
        String validEnd = endUtc.format(DateTimeFormatter.ofPattern("ddHHmm"));
        String issued = nowUtc.format(DateTimeFormatter.ofPattern("HHmm 'UTC' EEE MMM d yyyy", Locale.ENGLISH));
        String office4 = "K" + getOffice3LetterCode();
        int probability = warnGen.selectedMesoscaleDiscussionProbability;

        StringBuilder areas = new StringBuilder();
        for (WorldCanvasData.County c : impactedCounties) {
            if (areas.length() > 0) areas.append("...");
            areas.append(c.name.trim());
        }
        if (areas.length() == 0) {
            areas.append("Unincorporated Overworld Sector near X: ").append(Math.round(warnGen.getCurrentStormX()))
                    .append(", Z: ").append(Math.round(warnGen.getCurrentStormZ()));
        }

        String outlook;
        if (probability >= 80) {
            outlook = "A watch is likely.";
        } else if (probability >= 40) {
            outlook = "A watch may be needed.";
        } else {
            outlook = "A watch is unlikely at this time.";
        }

        String type = WarnGen.MESO_DISC_TYPES[warnGen.selectedMesoscaleDiscussionType];

        StringBuilder sb = new StringBuilder();
        sb.append("ACUS11 ").append(office4).append(" ").append(wmoTimestamp).append("\n");
        sb.append("SWOMCD\n");
        sb.append("SPC MCD ").append(wmoTimestamp).append("\n\n");
        sb.append(String.format("Mesoscale Discussion %04d\n", discussionNum));
        sb.append("NWS Storm Prediction Center ").append(resolveSpcOfficeName()).append("\n");
        sb.append(issued).append("\n\n");
        sb.append(wrapParagraph("Areas affected..." + areas, 66)).append("\n\n");
        sb.append("Concerning...").append(type).append("...\n\n");
        sb.append("Valid ").append(wmoTimestamp).append("Z - ").append(validEnd).append("Z\n\n");
        sb.append("Probability of Watch Issuance...").append(probability).append(" percent\n\n");
        if (type.equals("Watch discussion")) {
            sb.append("DISCUSSION...TYPE YOUR ALERT HERE\n\n");
        } else {
            sb.append(wrapParagraph("SUMMARY..." + type + " is being monitored across the discussion area. " + outlook, 66)).append("\n\n");
            sb.append(wrapParagraph("DISCUSSION...Trends in radar and observations are being monitored for changes in the " + type.toLowerCase(Locale.ROOT) + ". Persons in and near the discussion area should stay alert for later watches and warnings.", 66)).append("\n\n");
        }
        sb.append("..!**NAME/INITIALS**!\n\n");

        double[][] effPoly = warnGen.buildEffectivePolygon();
        if (effPoly != null && effPoly[0].length >= 3) {
            sb.append("POLY...XZ");
            for (int i = 0; i < effPoly[0].length; i++) {
                if (Double.isNaN(effPoly[0][i]) || Double.isNaN(effPoly[1][i])) continue;
                sb.append(" ").append(Math.round(effPoly[0][i])).append(" ").append(Math.round(effPoly[1][i]));
            }
            sb.append("\n\n");
        }

        sb.append("$$\n");
        return sb.toString();
    }

    private int getResolvedSpcWindMph() {
        if (warnGen.isSpcCycloneMode()) {
            if (warnGen.selectedProduct == 4) {
                return warnGen.selectedCycloneCat == 0 ? 50 : 70;
            }
            return switch (warnGen.selectedCycloneCat) {
                case 2 -> 105;
                case 3 -> 125;
                case 4 -> 145;
                case 5 -> 165;
                default -> 85;
            };
        }
        return (warnGen.selectedWind > 0)
                ? Integer.parseInt(getWindSpeedMPH(warnGen.selectedWind))
                : 70;
    }

    private String formatHailDisplay(int hailIdx) {
        String raw = getHailSizeInches(hailIdx);
        return switch (raw) {
            case "1.00" -> "1 inch";
            case "2.00" -> "2 inches";
            case "3.00" -> "3 inches";
            case "4.00" -> "4 inches";
            case "5.00" -> "5 inches";
            default -> raw + " inches";
        };
    }

    private String getSpcBaseWatchName() {
        return switch (warnGen.selectedProduct) {
            case 0 -> "Tornado Watch";
            case 2 -> "Flash Flood Watch";
            case 3 -> "Winter Storm Watch";
            case 4 -> warnGen.selectedCycloneStatus == 1 ? "Tropical Storm Warning" : "Tropical Storm Watch";
            case 5 -> warnGen.selectedCycloneStatus == 1 ? "Hurricane Warning" : "Hurricane Watch";
            default -> "Severe Thunderstorm Watch";
        };
    }

    private String formatDayAndPeriod(ZonedDateTime zdt) {
        String dayName = zdt.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH));
        int hour = zdt.getHour();
        String period;
        if (hour < 12) {
            period = "morning and afternoon";
        } else if (hour < 17) {
            period = "afternoon and evening";
        } else {
            period = "evening and overnight";
        }
        return dayName + " " + period;
    }

    private List<String> buildSpcPrimaryThreatLines(int resolvedWindMph, String resolvedHailStr) {
        List<String> lines = new ArrayList<>();
        if (warnGen.selectedProduct == 0) {
            if (warnGen.selectedWatchThreat == 0) {
                lines.add("Several tornadoes likely with a couple intense tornadoes possible");
            } else if (warnGen.selectedWatchThreat == 2) {
                lines.add("Numerous tornadoes likely with intense tornadoes possible");
            } else {
                lines.add("A few tornadoes likely with a couple intense tornadoes possible");
            }
            lines.add("Scattered damaging wind gusts to " + resolvedWindMph + " mph likely");
            lines.add("Isolated large hail events to " + resolvedHailStr + " in diameter possible");
        } else if (warnGen.selectedProduct == 1) {
            lines.add("Scattered damaging wind gusts to " + resolvedWindMph + " mph likely");
            lines.add("Scattered large hail events to " + resolvedHailStr + " in diameter possible");
            if (warnGen.tornadoTag) {
                lines.add("A tornado or two possible");
            }
        } else if (warnGen.selectedProduct == 2) {
            lines.add(switch (warnGen.selectedWatchThreat) {
                case 0 -> "Training thunderstorms capable of 2 to 4 inches of rainfall";
                case 2 -> "Significant flash flooding of creeks, streams, and low-lying areas";
                default -> "Locally heavy rainfall and rapid runoff possible";
            });
        } else if (warnGen.selectedProduct == 3) {
            lines.add(switch (warnGen.selectedWatchThreat) {
                case 0 -> "Heavy snow accumulations of 6 to 12 inches possible";
                case 2 -> "Heavy snow combined with significant ice accumulations possible";
                default -> "Heavy snow and blowing snow with difficult to impossible travel";
            });
            lines.add("Gusty winds up to 40 mph causing blowing and drifting snow");
        } else {
            lines.add("Sustained winds and gusts to " + resolvedWindMph + " mph across marine and coastal zones");
            lines.add(switch (warnGen.selectedCycloneSurge) {
                case 0 -> "Dangerous surf and rip currents with 2 to 4 feet of storm surge";
                case 2 -> "Catastrophic storm surge of 9 feet or higher and battering waves";
                default -> "Life-threatening coastal inundation of 4 to 8 feet above ground";
            });
        }
        return lines;
    }

    private String buildSpcSummaryLine() {
        if (warnGen.selectedProduct == 0) {
            return switch (warnGen.selectedWatchThreat) {
                case 0 -> "SUMMARY...The environment will become increasingly favorable for supercells capable of producing tornadoes, damaging winds, and large hail across the watch area.";
                case 2 -> "SUMMARY...A volatile severe weather environment will support discrete supercells and bowing segments capable of intense tornadoes and widespread destructive winds.";
                default -> "SUMMARY...The environment will become increasingly favorable for a combination of supercells and fast-moving bowing segments capable of tornadoes and damaging winds.";
            };
        } else if (warnGen.selectedProduct == 1) {
            return "SUMMARY...Thunderstorms are expected to organize into clusters and bowing line segments capable of producing scattered damaging wind gusts and large hail.";
        } else if (warnGen.selectedProduct == 2) {
            return "SUMMARY...Repeated rounds of slow-moving thunderstorms with intense rainfall rates will create an increasing threat for flash flooding across the watch area.";
        } else if (warnGen.selectedProduct == 3) {
            return "SUMMARY...A strengthening winter storm system will bring heavy snowfall rates, gusty winds, and hazardous travel conditions across the watch area.";
        }
        return "SUMMARY...A strengthening tropical cyclone will produce hazardous marine conditions, storm surge inundation, and destructive winds along the coast and offshore waters.";
    }

    private String buildSpcAreaAxisLine(List<WorldCanvasData.County> impactedCounties, String baseWatchName, int selDigit, String office4) {
        String lowerWatch = baseWatchName.toLowerCase(Locale.ROOT);
        if (impactedCounties.size() >= 2) {
            WorldCanvasData.County first = impactedCounties.get(0);
            WorldCanvasData.County last = impactedCounties.get(impactedCounties.size() - 1);
            double[] c1 = countyCentroid(first);
            double[] c2 = countyCentroid(last);
            int halfWidthBlocks = Math.max(400, (int) Math.round(Math.hypot(c2[0] - c1[0], c2[1] - c1[1]) * 0.35));
            String ref1 = findNearestTownAxisRef(c1[0], c1[1], first.name);
            String ref2 = findNearestTownAxisRef(c2[0], c2[1], last.name);
            return "The " + lowerWatch + " area is approximately along and " + halfWidthBlocks
                    + " blocks north and south of a line from " + ref1 + " to " + ref2
                    + ". For a complete depiction of the watch see the associated watch outline update (WOUS64 " + office4 + " WOU"
                    + selDigit + ").";
        }
        if (impactedCounties.size() == 1) {
            WorldCanvasData.County only = impactedCounties.get(0);
            double[] c = countyCentroid(only);
            String ref = findNearestTownAxisRef(c[0], c[1], only.name);
            return "The " + lowerWatch + " area encompasses " + only.name.trim() + " centered "
                    + ref + ". For a complete depiction of the watch see the associated watch outline update (WOUS64 " + office4 + " WOU"
                    + selDigit + ").";
        }
        int sx = (int) Math.round(warnGen.getCurrentStormX());
        int sz = (int) Math.round(warnGen.getCurrentStormZ());
        String ref = findNearestTownAxisRef(sx, sz, null);
        return "The " + lowerWatch + " area encompasses the designated sector centered "
                + ref + ". For a complete depiction of the watch see the associated watch outline update (WOUS64 " + office4 + " WOU"
                + selDigit + ").";
    }

    private double[] countyCentroid(WorldCanvasData.County c) {
        if (c.vertices.isEmpty()) return new double[]{0, 0};
        double sx = 0, sz = 0;
        for (WorldCanvasData.Vertex v : c.vertices) {
            sx += v.x();
            sz += v.z();
        }
        return new double[]{sx / c.vertices.size(), sz / c.vertices.size()};
    }

    private String findNearestTownAxisRef(double wx, double wz, String fallbackLabel) {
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

        if (nearest != null && bestDist <= 3000.0) {
            if (bestDist < 80.0) {
                return nearest.name;
            }
            double cx = 0, cz = 0;
            for (WorldCanvasData.Vertex v : nearest.vertices) {
                cx += v.x();
                cz += v.z();
            }
            cx /= nearest.vertices.size();
            cz /= nearest.vertices.size();
            String dir = vectorToCompass(wx - cx, wz - cz);
            return Math.round(bestDist) + " blocks " + dir + " of " + nearest.name;
        }
        if (fallbackLabel != null && !fallbackLabel.isBlank()) {
            return "central " + fallbackLabel.trim();
        }
        return "X " + Math.round(wx) + " Z " + Math.round(wz);
    }

    private String buildSpcRememberBlock(String baseWatchName) {
        if (warnGen.isSpcCycloneMode()) {
            List<String> lines = new ArrayList<>();
            if (warnGen.selectedCycloneCTAs.contains(0)) {
                lines.add("Mariners should remain in port, alter course, and secure vessels for severe marine conditions.");
            }
            if (warnGen.selectedCycloneCTAs.contains(1)) {
                lines.add("Complete all coastal storm preparations and secure loose outdoor objects immediately.");
            }
            if (warnGen.selectedCycloneCTAs.contains(2)) {
                lines.add("Heed all evacuation orders from local emergency management officials.");
            }
            return lines.isEmpty()
                    ? "REMEMBER...A " + baseWatchName + " means tropical cyclone conditions are possible or expected. Monitor official advisories closely."
                    : String.join(" ", lines);
        }
        if (warnGen.selectedProduct == 3) {
            return switch (warnGen.selectedWatchCTA) {
                case 1 -> "REMEMBER...A Winter Storm Watch means severe winter weather is possible. Consider delaying non-essential travel during the watch period.";
                case 2 -> "REMEMBER...Prepare for potential power outages, heavy snow, and sub-zero wind chills.";
                default -> "REMEMBER...A Winter Storm Watch means there is potential for significant snow, sleet, or ice accumulations that may impact travel. Monitor later forecasts.";
            };
        }
        String pdsLead = (warnGen.selectedWatchType == 1)
                ? "THIS IS A PARTICULARLY DANGEROUS SITUATION. "
                : "";
        if (warnGen.selectedWatchCTA == 1) {
            return pdsLead + "REMEMBER...A " + baseWatchName + " means conditions are favorable for severe storms and intense tornadoes in and close to the watch area. Stay close to sturdy shelter and monitor NOAA Weather Radio and CAVE alerts closely.";
        } else if (warnGen.selectedWatchCTA == 2) {
            return pdsLead + "REMEMBER...A " + baseWatchName + " means conditions are favorable for severe weather in and close to the watch area. Keep multiple ways to receive warnings active and be ready to act quickly if a Warning is issued.";
        }
        String threatPhrase = (warnGen.selectedProduct == 0)
                ? "tornadoes and severe thunderstorms"
                : (warnGen.selectedProduct == 2 ? "flash flooding" : "severe thunderstorms");
        return pdsLead + "REMEMBER...A " + baseWatchName + " means conditions are favorable for "
                + threatPhrase + " in and close to the watch area. Persons in these areas should be on the lookout for threatening weather conditions and listen for later statements and possible warnings.";
    }

    private String buildSpcAviationLine(int resolvedWindMph, String resolvedHailStr) {
        double moveX = -warnGen.getMotionVelX();
        double moveZ = -warnGen.getMotionVelZ();
        int deg = vectorToDegrees(moveX, moveZ);
        int knots = (int) Math.max(20, Math.min(85, Math.round(Math.hypot(moveX, moveZ) * 4.0 * 0.05)));
        String motVec = String.format("%03d%02d", deg, knots);
        int windKnots = (int) Math.round(resolvedWindMph * 0.87);

        if (warnGen.selectedProduct == 0) {
            return "AVIATION...Tornadoes and a few severe thunderstorms with hail surface and aloft to "
                    + resolvedHailStr + ". Extreme turbulence and surface wind gusts to " + windKnots
                    + " knots. A few cumulonimbi with maximum tops to 500. Mean storm motion vector " + motVec + ".";
        } else if (warnGen.selectedProduct == 1) {
            return "AVIATION...Scattered severe thunderstorms with hail surface and aloft to "
                    + resolvedHailStr + ". Severe turbulence and surface wind gusts to " + windKnots
                    + " knots. A few cumulonimbi with maximum tops to 480. Mean storm motion vector " + motVec + ".";
        } else if (warnGen.selectedProduct == 3) {
            return "AVIATION...Widespread heavy snow, low ceilings, and surface visibility below one-quarter mile in blowing snow. Moderate icing and turbulence below FL180.";
        } else if (warnGen.isSpcCycloneMode()) {
            return "AVIATION...Tropical cyclone spiral rainbands with surface wind gusts to " + windKnots
                    + " knots, severe low-level wind shear, and tops to 520. Center motion vector " + motVec + ".";
        }
        return "AVIATION...Widespread thunderstorms with heavy rain and low ceilings. Moderate to severe turbulence and wind gusts to 45 knots. Maximum tops to 450. Mean storm motion vector " + motVec + ".";
    }

    private String formatCountyColumns(List<WorldCanvasData.County> counties) {
        if (counties.isEmpty()) {
            return warnGen.isSpcCycloneMode() ? "OFFSHORE MARINE ZONES" : "UNINCORPORATED SECTOR";
        }
        List<String> sortedNames = new ArrayList<>();
        for (WorldCanvasData.County c : counties) {
            String clean = c.name.trim().toUpperCase(Locale.ROOT);
            if (clean.endsWith(" COUNTY")) {
                clean = clean.substring(0, clean.length() - 7).trim();
            }
            sortedNames.add(clean);
        }
        Collections.sort(sortedNames);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sortedNames.size(); i++) {
            String col = String.format("%-21s", sortedNames.get(i));
            sb.append(col);
            if ((i + 1) % 3 == 0 && i < sortedNames.size() - 1) {
                sb.append("\n");
            }
        }
        return sb.toString().stripTrailing();
    }

    private String wrapIndentedWithBullet(String text) {
        StringBuilder out = new StringBuilder();
        String[] tokens = text.split(" ");
        int lineLen = 0;
        for (String tok : tokens) {
            if (lineLen > 0 && lineLen + tok.length() + 1 > 66) {
                out.append("\n  ");
                lineLen = 2;
            } else if (lineLen > 0) {
                out.append(" ");
                lineLen++;
            }
            out.append(tok);
            lineLen += tok.length();
        }
        return out.toString();
    }

    String wrapParagraph(String text, int maxCols) {
        StringBuilder out = new StringBuilder();
        String[] tokens = text.split(" ");
        int lineLen = 0;
        for (String tok : tokens) {
            if (lineLen > 0 && lineLen + tok.length() + 1 > maxCols) {
                out.append("\n");
                lineLen = 0;
            } else if (lineLen > 0) {
                out.append(" ");
                lineLen++;
            }
            out.append(tok);
            lineLen += tok.length();
        }
        return out.toString();
    }

    private String toTitleCase(String input) {
        String[] parts = input.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(Character.toUpperCase(parts[i].charAt(0)));
            if (parts[i].length() > 1) {
                sb.append(parts[i].substring(1));
            }
        }
        return sb.toString();
    }

    private String getHeader(List<WorldCanvasData.County> impactedCounties) {
        boolean isEdit = warnGen.isEditingWarning();
        int activeProd = warnGen.getActiveWfoProduct();
        String productName = (isEdit && activeProd == 1)
                ? "SEVERE WEATHER STATEMENT"
                : getProductName();
        String site = getSiteName();
        String issuedTime = formatLocalTime(0);

        int durationMinutes = warnGen.getEffectiveDurationMinutes();
        ZonedDateTime nowUtc = Instant.now().atZone(ZoneOffset.UTC);
        ZonedDateTime endUtc = (isEdit && warnGen.getEditingExpiresTimeMs() > 0L)
                ? Instant.ofEpochMilli(warnGen.getEditingExpiresTimeMs()).atZone(ZoneOffset.UTC)
                : nowUtc.plusMinutes(durationMinutes);

        String wmoTimestamp = nowUtc.format(DateTimeFormatter.ofPattern("ddHHmm"));
        String purgeUtc = endUtc.format(DateTimeFormatter.ofPattern("ddHHmm"));
        String vtecStart = nowUtc.format(DateTimeFormatter.ofPattern("yyMMdd'T'HHmm'Z'"));
        String vtecEnd = endUtc.format(DateTimeFormatter.ofPattern("yyMMdd'T'HHmm'Z'"));

        String office3 = getOffice3LetterCode();
        String office4 = "K" + office3;

        String wmoDataType = switch (activeProd) {
            case 0 -> "WFUS54";
            case 1 -> isEdit ? "WWUS54" : "WUUS54";
            case 2 -> "WWUS84";
            case 3 -> "WGUS54";
            case 4, 5, 6, 7 -> "WWUS44";
            case 8, 9 -> "WTNT34";
            default -> "WUUS54";
        };
        String awipsPilPrefix = switch (activeProd) {
            case 0 -> "TOR";
            case 1 -> isEdit ? "SVS" : "SVR";
            case 2 -> "SPS";
            case 3 -> "FFW";
            case 4 -> "BZW";
            case 5 -> "SQW";
            case 6 -> "WSW";
            case 7 -> "WWY";
            case 8 -> "TRW";
            case 9 -> "HUW";
            default -> "SVR";
        };
        String vtecPhenomena = switch (activeProd) {
            case 0 -> "TO";
            case 1 -> "SV";
            case 2 -> "SPS";
            case 3 -> "FF";
            case 4 -> "BZ";
            case 5 -> "SQ";
            case 6 -> "WS";
            case 7 -> "WW";
            case 8 -> "TR";
            case 9 -> "HU";
            default -> "SV";
        };
        String vtecSig = (activeProd == 2 || activeProd == 7) ? "Y" : "W";
        String vtecAction = isEdit ? "CON" : "NEW";

        int seqNum = nextWmoSeqNumber++;
        if (nextWmoSeqNumber > 999) nextWmoSeqNumber = 100;
        int eventNum = nextWfoEventNumber++;

        StringBuilder topBlock = new StringBuilder();
        topBlock.append(String.format("%03d\n", seqNum));
        topBlock.append(wmoDataType).append(" ").append(office4).append(" ").append(wmoTimestamp).append("\n");
        topBlock.append(awipsPilPrefix).append(office3).append("\n");

        if (!impactedCounties.isEmpty()) {
            for (int i = 0; i < impactedCounties.size(); i++) {
                if (i > 0) topBlock.append("-");
                String code = impactedCounties.get(i).sameCode;
                topBlock.append(code != null && !code.isBlank() ? code : "000000");
            }
            topBlock.append("-").append(purgeUtc).append("-\n");
        } else {
            topBlock.append("OWC000-").append(purgeUtc).append("-\n");
        }

        topBlock.append(String.format("/O.%s.%s.%s.%s.%04d.%s-%s/\n\n",
                vtecAction, office4, vtecPhenomena, vtecSig, eventNum, vtecStart, vtecEnd));

        String leadAction = isEdit ? "has updated the" : "has issued a";
        String bulletinHeader = (activeProd == 2)
                ? productName
                : "BULLETIN - IMMEDIATE BROADCAST REQUESTED\n" + productName;

        return topBlock +
                bulletinHeader + "\n" +
                "National Weather Service " + site + "\n" +
                issuedTime + "\n\n" +
                "The National Weather Service in " + site + " " + leadAction;
    }

    private String getTitleLine() {
        String title = getProductName();
        int activeProd = warnGen.getActiveWfoProduct();
        int svrTier = getSvrDamageTier();
        if (activeProd == 0) {
            if (isTornadoEmergency()) {
                return "* Tornado Warning for...\n  ...TORNADO EMERGENCY FOR THE WARNED AREA...";
            } else if (isTornadoPds()) {
                title = "Particularly Dangerous Situation " + title;
            }
        } else if (activeProd == 1) {
            if (svrTier == 2) {
                title = "Destructive " + title;
            } else if (svrTier == 1) {
                title = "Considerable " + title;
            }
        } else if (activeProd == 4 && warnGen.selectedWinterLevel == 1) {
            title = "Particularly Dangerous Situation " + title;
        } else if (activeProd == 5 && warnGen.selectedWinterLevel == 1) {
            title = "Significant " + title;
        }
        return "* " + title + " for...";
    }

    private String getProductName() {
        if (warnGen.isSpcWatchMode()) {
            String pdsPrefix = (warnGen.selectedProduct <= 3 && warnGen.selectedWatchType == 1)
                    ? "Particularly Dangerous Situation "
                    : "";
            return pdsPrefix + getSpcBaseWatchName();
        }
        return switch (warnGen.getActiveWfoProduct()) {
            case 0 -> "Tornado Warning";
            case 1 -> "Severe Thunderstorm Warning";
            case 2 -> "Special Weather Statement";
            case 3 -> "Flash Flood Warning";
            case 4 -> "Blizzard Warning";
            case 5 -> "Snow Squall Warning";
            case 6 -> "Winter Storm Warning";
            case 7 -> "Winter Weather Advisory";
            case 8 -> "Tropical Storm Warning";
            case 9 -> "Hurricane Warning";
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
            String dir = (warnGen.isSpcWatchMode() || warnGen.isCountyBasedProduct()) ? "" : getCountySubregion(c);
            String trimmedName = c.name.trim();
            String countyLabel = (trimmedName.toLowerCase(Locale.ROOT).startsWith("county")
                    || trimmedName.toLowerCase(Locale.ROOT).endsWith("county"))
                    ? trimmedName
                    : trimmedName + " County";
            sb.append("  ").append(dir).append(countyLabel).append("...");
            if (i < impactedCounties.size() - 1) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    private String getExpirationLine() {
        if (warnGen.isEditingWarning() && warnGen.getEditingExpiresTimeMs() > 0L) {
            ZonedDateTime endUtc = Instant.ofEpochMilli(warnGen.getEditingExpiresTimeMs()).atZone(ZoneOffset.UTC);
            return "* Until " + endUtc.format(DateTimeFormatter.ofPattern("HHmm 'UTC'", Locale.ENGLISH)) + ".";
        }
        int durationMinutes = warnGen.getEffectiveDurationMinutes();
        return "* Until " + formatExpirationClock(durationMinutes) + ".";
    }

    private String formatLocalTime(int addMinutes) {
        ZonedDateTime zdt = Instant.now().atZone(ZoneOffset.UTC).plusMinutes(addMinutes);
        return zdt.format(DateTimeFormatter.ofPattern("HHmm 'UTC' EEE MMM d yyyy", Locale.ENGLISH));
    }

    private String formatExpirationClock(int addMinutes) {
        ZonedDateTime zdt = Instant.now().atZone(ZoneOffset.UTC).plusMinutes(addMinutes);
        return zdt.format(DateTimeFormatter.ofPattern("HHmm 'UTC'", Locale.ENGLISH));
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

        String hazardDesc = switch (warnGen.getActiveWfoProduct()) {
            case 0 -> {
                if (isTornadoEmergency()) {
                    yield "a confirmed large and extremely dangerous tornado";
                } else if (isTornadoPds()) {
                    yield isTornadoConfirmed()
                            ? "a confirmed large and destructive tornado"
                            : "a severe thunderstorm capable of producing a large and destructive tornado";
                } else {
                    yield isTornadoConfirmed()
                            ? "a confirmed tornado"
                            : "a severe thunderstorm capable of producing a tornado";
                }
            }
            case 1 -> "a severe thunderstorm";
            case 2 -> "a strong thunderstorm";
            case 3 -> "heavy rain producing flash flooding";
            case 4 -> "severe blizzard conditions with heavy snow and strong winds";
            case 5 -> "a dangerous snow squall";
            case 6 -> "a major winter storm";
            case 7 -> "wintry precipitation";
            case 8 -> "tropical storm conditions";
            case 9 -> "hurricane conditions";
            default -> "a severe storm";
        };

        return "* At " + timeStr + ", " + hazardDesc + " was located\n" +
                "  " + locationDesc + ", " + motionDesc + ".";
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
        int activeProd = warnGen.getActiveWfoProduct();
        StringBuilder sb = new StringBuilder();

        if (activeProd == 2) {
            int windMph = switch (warnGen.selectedSpsWind) {
                case 0 -> 35;
                case 2 -> 45;
                case 3 -> 50;
                default -> 40;
            };
            String hailDesc = switch (warnGen.selectedSpsHail) {
                case 1 -> "pea size hail (0.25\")";
                case 2 -> "half inch hail (0.50\")";
                case 3 -> "penny size hail (0.75\")";
                case 4 -> "nickel size hail (0.88\")";
                default -> "";
            };
            sb.append("  HAZARD...Wind gusts up to ").append(windMph).append(" mph")
                    .append(hailDesc.isEmpty() ? "" : " and " + hailDesc).append(".\n\n");
            sb.append("  SOURCE...").append(getSVRBasis()).append(".\n\n");
            sb.append("  IMPACT...Gusty winds could knock down tree limbs and blow around\n")
                    .append("           unsecured objects.")
                    .append(hailDesc.isEmpty() ? "" : " Minor damage to outdoor objects is possible.");
            return sb.toString();
        }

        if (activeProd == 4) {
            String windStr = switch (warnGen.selectedWinterWind) {
                case 0 -> "35 to 45 mph";
                case 2 -> "60+ mph";
                default -> "45 to 55 mph";
            };
            String visStr = warnGen.selectedWinterVis == 2
                    ? "near-zero in whiteout conditions"
                    : "less than one quarter of a mile";
            String snowStr = switch (warnGen.selectedWinterSnow) {
                case 2 -> "12 to 18 inches";
                case 3 -> "18 to 24+ inches";
                default -> "6 to 12 inches";
            };
            sb.append("  HAZARD...Blizzard conditions with snow accumulations of ").append(snowStr)
                    .append(" and wind gusts of ").append(windStr).append(". Visibility ").append(visStr).append(".\n\n");
            sb.append("  SOURCE...").append(getWinterSource()).append(".\n\n");
            sb.append("  IMPACT...Travel could be very difficult to impossible. Widespread blowing\n")
                    .append("           snow could significantly reduce visibility and cause power outages.");
            return sb.toString();
        }

        if (activeProd == 5) {
            String windStr = switch (warnGen.selectedWinterWind) {
                case 0 -> "up to 20 mph";
                case 2 -> "greater than 35 mph";
                case 3 -> "greater than 50 mph";
                default -> "up to 35 mph";
            };
            String visStr = switch (warnGen.selectedWinterVis) {
                case 0 -> "poor visibility";
                case 2 -> "whiteout conditions";
                default -> "less than one quarter of a mile";
            };
            sb.append("  HAZARD...Intense bursts of heavy snow and gusty winds ").append(windStr)
                    .append(" with ").append(visStr).append(".\n\n");
            sb.append("  SOURCE...").append(getSnowSquallSource()).append(".\n\n");
            sb.append("  IMPACT...Dangerous life-threatening travel conditions are expected to\n")
                    .append("           develop rapidly in the warning area.")
                    .append(warnGen.winterFlashFreeze ? " Rapidly falling temperatures will cause a flash freeze on roads." : "");
            return sb.toString();
        }

        if (activeProd == 6 || activeProd == 7) {
            boolean isAdvisory = (activeProd == 7);
            String hazardDesc;
            if (warnGen.selectedWinterIce > 0) {
                hazardDesc = isAdvisory
                        ? "Mixed precipitation with freezing rain accumulations up to 0.15 inches"
                        : "Heavy mixed precipitation with significant ice accumulations of 0.25 to 0.50 inches";
            } else if (isAdvisory) {
                hazardDesc = warnGen.selectedWinterSnow == 0
                        ? "Snow accumulations of 2 to 5 inches"
                        : "Snow and sleet accumulations of 3 to 6 inches";
            } else {
                hazardDesc = warnGen.selectedWinterSnow == 2
                        ? "Heavy snow accumulations of 10 to 16 inches"
                        : "Heavy snow accumulations of 6 to 10 inches";
            }
            String windDesc = switch (warnGen.selectedWinterWind) {
                case 0 -> "25 mph";
                case 2 -> "45 mph";
                default -> "35 mph";
            };
            sb.append("  HAZARD...").append(hazardDesc).append(" and wind gusts up to ").append(windDesc).append(".\n\n");
            sb.append("  SOURCE...").append(getWinterSource()).append(".\n\n");
            sb.append("  IMPACT...").append(isAdvisory
                    ? "Plan on slippery road conditions. Hazardous conditions could impact the commute."
                    : "Travel could be very difficult to impossible. Expect power outages and tree damage.");
            return sb.toString();
        }

        if (activeProd == 8 || activeProd == 9) {
            boolean isHurricane = (activeProd == 9);
            String windHazard;
            if (!isHurricane) {
                windHazard = warnGen.selectedCycloneCat == 0
                        ? "Tropical storm force winds of 39 to 57 mph"
                        : "Strong tropical storm force winds of 58 to 73 mph";
            } else {
                windHazard = switch (warnGen.selectedCycloneCat) {
                    case 2 -> "Category 2 hurricane winds of 96 to 110 mph";
                    case 3 -> "Category 3 major hurricane winds of 111 to 129 mph";
                    case 4 -> "Category 4 major hurricane winds of 130 to 156 mph";
                    case 5 -> "Category 5 catastrophic hurricane winds of 157 mph or higher";
                    default -> "Category 1 hurricane winds of 74 to 95 mph";
                };
            }
            String surgeHazard = switch (warnGen.selectedCycloneSurge) {
                case 0 -> "Heavy rainfall of 4 to 8 inches and isolated spin-up tornadoes";
                case 2 -> "Catastrophic storm surge of 9+ feet and destructive inland winds";
                default -> "Life-threatening storm surge of 4 to 8 feet and flash flooding";
            };
            sb.append("  HAZARD...").append(windHazard).append(" and ").append(surgeHazard).append(".\n\n");
            sb.append("  SOURCE...Doppler radar and surface observations.\n\n");
            sb.append("  IMPACT...Widespread structural damage, downed trees and power lines,\n")
                    .append("           and life-threatening flooding.");
            return sb.toString();
        }

        sb.append("  HAZARD...");
        List<String> hazards = new ArrayList<>();

        if (activeProd == 0) {
            if (isTornadoEmergency()) {
                hazards.add("THIS IS A TORNADO EMERGENCY. A confirmed large and extremely dangerous tornado");
            } else if (isTornadoPds()) {
                hazards.add("THIS IS A PARTICULARLY DANGEROUS SITUATION. Damaging tornado");
            } else {
                hazards.add("tornado");
            }
            if (warnGen.selectedHail > 0) {
                hazards.add(getHailSize(warnGen.selectedHail));
            }
        } else if (activeProd == 1) {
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

        if (activeProd == 0) {
            sb.append("  SOURCE...").append(getTornadoBasis()).append(".\n");
        } else if (activeProd == 1) {
            sb.append("  SOURCE...").append(getSVRBasis()).append(".\n");
        }

        int svrTier = getSvrDamageTier();
        if (activeProd == 0) {
            if (isTornadoEmergency()) {
                sb.append("\n  IMPACT...You are in a life-threatening situation. Flying debris may be\n")
                        .append("           deadly to those caught without shelter. Mobile homes will be\n")
                        .append("           destroyed. Considerable damage to homes, businesses, and\n")
                        .append("           vehicles is likely and complete destruction is possible.");
            } else if (isTornadoPds()) {
                sb.append("\n  IMPACT...You are in a life-threatening situation. Flying debris will be\n")
                        .append("           dangerous to those caught without shelter. Mobile homes will be\n")
                        .append("           destroyed. Considerable damage to homes, businesses, and\n")
                        .append("           vehicles is likely.");
            } else {
                sb.append("\n  IMPACT...Flying debris will be dangerous to those caught without\n")
                        .append("           shelter. Structures, crops, and trees will be damaged or destroyed.");
            }
        } else if (svrTier == 2) {
            if (warnGen.selectedWind >= 3 && warnGen.selectedHail >= 8) {
                sb.append("\n  IMPACT...People and animals outdoors will be severely injured. Expect shattered\n")
                        .append("           windows, extensive damage to roofs, siding, and vehicles. Mobile homes\n")
                        .append("           will be heavily damaged or destroyed.");
            } else if (warnGen.selectedHail >= 8) {
                sb.append("\n  IMPACT...People and animals outdoors will be severely injured. Expect shattered\n")
                        .append("           windows, extensive damage to roofs, siding, and vehicles.");
            } else {
                sb.append("\n  IMPACT...Expect considerable damage to roofs...windows...crops...and trees.\n")
                        .append("           Mobile homes will be heavily damaged or destroyed.");
            }
        } else if (svrTier == 1) {
            if (warnGen.selectedWind == 2 && warnGen.selectedHail >= 5) {
                sb.append("\n  IMPACT...People and animals outdoors will be injured. Expect considerable tree\n")
                        .append("           damage as well as damage to roofs, siding, windows, and vehicles.");
            } else if (warnGen.selectedHail >= 5) {
                sb.append("\n  IMPACT...People and animals outdoors will be injured. Expect damage to roofs,\n")
                        .append("           siding, windows, and vehicles.");
            } else {
                sb.append("\n  IMPACT...Expect considerable tree damage. Damage is likely to mobile\n")
                        .append("           homes...roofs...and outbuildings.");
            }
        } else {
            sb.append("\n  IMPACT...Expect damage to roofs, siding, and trees.");
        }
        return sb.toString();
    }

    private String getWinterSource() {
        return switch (warnGen.selectedWinterSource) {
            case 1 -> "Trained weather spotters";
            case 2 -> "Law enforcement and DOT";
            case 3 -> "Emergency management";
            default -> "Doppler radar and surface observations";
        };
    }

    private String getSnowSquallSource() {
        return switch (warnGen.selectedWinterSource) {
            case 1 -> "Doppler radar and webcams";
            case 2 -> "Doppler radar and trained spotter";
            case 3 -> "Trained spotter";
            case 4 -> "Law enforcement";
            case 5 -> "Emergency management";
            case 6 -> "Public";
            default -> "Doppler radar";
        };
    }

    private String getTornadoBasis() {
        return switch (warnGen.selectedBasis) {
            case 0 -> "Radar indicated";
            case 1 -> "Squall line with embedded tornadoes";
            case 2 -> "Radar confirmed tornado";
            case 3 -> "Trained weather spotters";
            case 4 -> "Law enforcement";
            case 5 -> "Emergency management";
            case 6 -> "Broadcast media";
            case 7 -> "Public";
            case 8 -> "Waterspout moving onshore";
            case 9 -> "Funnel cloud reported by spotters";
            default -> "Radar indicated";
        };
    }

    private String getSVRBasis() {
        return switch (warnGen.selectedBasis) {
            case 0 -> "Radar indicated";
            case 1 -> "Trained weather spotters";
            case 2 -> "Law enforcement";
            case 3 -> "Emergency management";
            case 4 -> "Broadcast media";
            case 5 -> "Public";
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
            double[][] effPoly = warnGen.buildEffectivePolygon();
            if (effPoly != null && effPoly[0].length >= 3) {
                double cx = 0, cz = 0;
                double[] xs = effPoly[0];
                double[] zs = effPoly[1];
                int n = xs.length;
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
        int prod = warnGen.getActiveWfoProduct();
        if (prod == 0) {
            return getTornadoWarningCTAs();
        } else if (prod == 1) {
            return getSevereThunderstormCTAs();
        } else if (prod == 2) {
            return "If outdoors, consider seeking shelter inside a building.";
        } else if (prod == 3) {
            return "Turn around, don't drown when encountering flooded roads. Most flood deaths occur in vehicles.";
        } else if (prod == 4) {
            List<String> ctas = new ArrayList<>();
            if (warnGen.selectedWinterCTAs.contains(0)) ctas.add("Travel should be restricted to emergencies only. If you must travel, have a winter survival kit with you.");
            if (warnGen.selectedWinterCTAs.contains(1)) ctas.add("If you get stranded, stay with your vehicle.");
            if (warnGen.selectedWinterCTAs.contains(2)) ctas.add("Prepare for widespread blowing snow, whiteouts, and extended power outages.");
            return ctas.isEmpty() ? "Avoid all non-essential travel until blizzard conditions subside." : String.join("\n\n", ctas);
        } else if (prod == 5) {
            List<String> ctas = new ArrayList<>();
            if (warnGen.selectedWinterCTAs.contains(0)) ctas.add("Slow down! Rapid changes in visibility and slick roadways are likely.");
            if (warnGen.selectedWinterCTAs.contains(1)) ctas.add("Reduce your speed and turn on your headlights! During snow squalls, visibility may suddenly drop to near zero in whiteout conditions.");
            if (warnGen.selectedWinterCTAs.contains(2)) ctas.add("Consider avoiding or delaying travel until the snow squall passes your location.");
            if (warnGen.selectedWinterCTAs.contains(3)) ctas.add("If you are on the highway, find the nearest exit before the snow squall hits.");
            if (warnGen.selectedWinterCTAs.contains(4)) ctas.add("There is no safe place on a highway when a snow squall hits.");
            if (warnGen.selectedWinterCTAs.contains(5)) ctas.add("High-speed pileups are common in snow squalls. Do not slam on your brakes.");
            return ctas.isEmpty() ? "Reduce speed and turn on headlights immediately." : String.join("\n\n", ctas);
        } else if (prod == 6 || prod == 7) {
            List<String> ctas = new ArrayList<>();
            if (warnGen.selectedWinterCTAs.contains(0)) ctas.add("Slow down and use caution while traveling.");
            if (warnGen.selectedWinterCTAs.contains(1)) ctas.add("If you must travel, keep an extra flashlight, food, and water in your vehicle in case of an emergency.");
            if (warnGen.selectedWinterCTAs.contains(2)) ctas.add("Prepare for slippery roads and possible power outages.");
            return ctas.isEmpty() ? "Slow down and use caution while traveling." : String.join("\n\n", ctas);
        } else if (prod == 8 || prod == 9) {
            List<String> ctas = new ArrayList<>();
            if (warnGen.selectedCycloneCTAs.contains(0)) ctas.add("Shelter in an interior room away from windows.");
            if (warnGen.selectedCycloneCTAs.contains(1)) ctas.add("Complete all storm preparations immediately.");
            if (warnGen.selectedCycloneCTAs.contains(2)) ctas.add("Follow evacuation orders from local emergency officials.");
            return ctas.isEmpty() ? "Complete storm preparations and seek safe shelter immediately." : String.join("\n\n", ctas);
        }
        return "Move to an interior room on the lowest floor of a sturdy building.";
    }

    private String getTornadoWarningCTAs() {
        List<String> ctas = new ArrayList<>();
        if (isTornadoEmergency() || warnGen.torselectedCTAs.contains(0)) {
            ctas.add("To repeat, a large, extremely dangerous and potentially deadly tornado is on the ground. To protect your life, TAKE COVER NOW! Move to a basement or an interior room on the lowest floor of a sturdy building. Avoid windows. If you are outdoors, in a mobile home, or in a vehicle, move to the closest substantial shelter and protect yourself from flying debris.");
        } else {
            ctas.add("Move quickly to a safe shelter such as an interior room...a basement...or an underground shelter.");
        }

        if (warnGen.torselectedCTAs.contains(2)) {
            ctas.add("Light structures will not provide adequate shelter from this tornado. Move to the nearest sturdy building and enter an interior room on the lowest floor.");
        } else if (warnGen.torselectedCTAs.contains(3)) {
            ctas.add("Move to an interior room on the lowest floor of a sturdy building. Avoid windows.");
        }

        if (warnGen.torselectedSpecialCTAs.contains(1)) {
            ctas.add("Intense thunderstorm lines can produce brief tornadoes and widespread significant wind damage.");
        } else if (warnGen.torselectedSpecialCTAs.contains(2)) {
            ctas.add("If on or near the water...get away and move to shore immediately.");
        }

        return String.join("\n\n", ctas);
    }

    private String getSevereThunderstormCTAs() {
        List<String> ctas = new ArrayList<>();

        int svrTier = getSvrDamageTier();
        if (svrTier == 2) {
            if (warnGen.selectedWind >= 3 && warnGen.selectedHail >= 8) {
                ctas.add("THIS IS A DESTRUCTIVE STORM. Baseball size hail and winds of 80 mph or greater can shatter windows and cause damage similar to a tornado. Seek shelter immediately in an interior room on the lowest floor of a sturdy building!");
            } else if (warnGen.selectedHail >= 8) {
                ctas.add("THIS IS A DESTRUCTIVE STORM. Baseball size hail or larger can shatter windows and cause severe injury. Seek shelter immediately in an interior room on the lowest floor of a sturdy building!");
            } else {
                ctas.add("THIS IS A DESTRUCTIVE STORM. Straight-line winds of 80 mph or greater can cause damage similar to a tornado. Seek shelter immediately in an interior room on the lowest floor of a sturdy building!");
            }
        } else if (svrTier == 1) {
            if (warnGen.selectedWind == 2 && warnGen.selectedHail >= 5) {
                ctas.add("THIS IS A CONSIDERABLE THREAT STORM. Golf ball size hail and 70 mph wind gusts can injure people outdoors and cause significant damage to roofs, windows, and vehicles. Move to an interior room on the lowest floor of a sturdy building.");
            } else if (warnGen.selectedHail >= 5) {
                ctas.add("THIS IS A CONSIDERABLE THREAT STORM. Golf ball size hail or larger will injure people and animals outdoors and damage roofs, siding, and vehicles. Move to an interior room on the lowest floor of a sturdy building.");
            } else {
                ctas.add("THIS IS A CONSIDERABLE THREAT STORM. Wind gusts of 70 mph can down numerous trees and cause significant structural damage. Move to an interior room on the lowest floor of a sturdy building.");
            }
        }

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

        if (warnGen.selectedCTAs.contains(4)) {
            ctas.add("This storm is producing large hail. SEEK SHELTER NOW inside a sturdy structure and stay away from windows!");
        }
        if (warnGen.selectedCTAs.contains(5)) {
            ctas.add("This is a DANGEROUS SITUATION. This storm is producing widespread wind damage. SEEK SHELTER NOW inside a sturdy structure and stay away from windows!");
        }
        if (warnGen.selectedCTAs.contains(8)) {
            ctas.add("This is a potentially deadly storm. Seek shelter in an interior room on the lowest floor of a well-built structure.");
        }

        if (warnGen.selectedSpecialCTAs.contains(2)) {
            ctas.add("Thunderstorm lines can produce brief tornadoes and widespread significant wind damage.");
        }
        if (warnGen.selectedSpecialCTAs.contains(3)) {
            ctas.add("This thunderstorm is capable of producing all types of severe weather including large hail and destructive winds.");
        }

        if (warnGen.selectedMiscCTAs.contains(2)) {
            ctas.add("If on or near a lake...get away from the water and move indoors. Lightning can strike near the thunderstorm.");
        }
        if (warnGen.selectedMiscCTAs.contains(3)) {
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

        double[][] effPoly = warnGen.buildEffectivePolygon();
        if (effPoly != null && effPoly[0].length >= 3) {
            double[] xs = effPoly[0];
            double[] zs = effPoly[1];
            sb.append("POLY...XZ");
            for (int i = 0; i < xs.length; i++) {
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

        int activeProd = warnGen.getActiveWfoProduct();
        if (activeProd == 0) {
            sb.append(isTornadoConfirmed() ? "TORNADO...OBSERVED\n" : "TORNADO...RADAR INDICATED\n");
            if (isTornadoEmergency()) {
                sb.append("TORNADO DAMAGE THREAT...CATASTROPHIC\n");
            } else if (isTornadoPds()) {
                sb.append("TORNADO DAMAGE THREAT...CONSIDERABLE\n");
            }
        } else if (activeProd == 1) {
            int svrTier = getSvrDamageTier();
            if (svrTier == 2) {
                sb.append("THUNDERSTORM DAMAGE THREAT...DESTRUCTIVE\n");
            } else if (svrTier == 1) {
                sb.append("THUNDERSTORM DAMAGE THREAT...CONSIDERABLE\n");
            }

            if (warnGen.tornadoTag) {
                sb.append("TORNADO...POSSIBLE\n");
            }

            String hailThreatSource = (warnGen.selectedHail > 0 && (warnGen.selectedBasis > 0 || warnGen.observedHail))
                    ? "OBSERVED" : "RADAR INDICATED";
            String hailInches = (warnGen.selectedHail > 0) ? getHailSizeInches(warnGen.selectedHail) : "0.00";
            sb.append("HAIL THREAT...").append(hailThreatSource).append("\n");
            sb.append("MAX HAIL SIZE...").append(hailInches).append(" IN\n");

            String windThreatSource = (warnGen.selectedWind > 0 && (warnGen.selectedBasis > 0 || warnGen.observedWind))
                    ? "OBSERVED" : "RADAR INDICATED";
            String windMph = (warnGen.selectedWind > 0) ? getWindSpeedMPH(warnGen.selectedWind) : "50";
            sb.append("WIND THREAT...").append(windThreatSource).append("\n");
            sb.append("MAX WIND GUST...").append(windMph).append(" MPH\n");
        } else if (activeProd == 2 && warnGen.selectedSpsMode == 0) {
            String hailInches = switch (warnGen.selectedSpsHail) {
                case 1 -> "0.25";
                case 2 -> "0.50";
                case 3 -> "0.75";
                case 4 -> "0.88";
                default -> "0.00";
            };
            int windMph = switch (warnGen.selectedSpsWind) {
                case 0 -> 35;
                case 2 -> 45;
                case 3 -> 50;
                default -> 40;
            };
            sb.append("MAX HAIL SIZE...").append(hailInches).append(" IN\n");
            sb.append("MAX WIND GUST...").append(windMph).append(" MPH\n");
        } else if (activeProd == 4 && warnGen.selectedWinterLevel == 1) {
            sb.append("BLIZZARD DAMAGE THREAT...CATASTROPHIC\n");
        } else if (activeProd == 5) {
            if (warnGen.selectedWinterLevel == 1) {
                sb.append("SNOW SQUALL IMPACT...SIGNIFICANT\n");
            }
            if (warnGen.winterFlashFreeze) {
                sb.append("FLASH FREEZE...POSSIBLE\n");
            }
        }

        sb.append("\n$$\n\n");
        sb.append("!**NAME/INITIALS**!");

        return sb.toString();
    }

    private List<WorldCanvasData.County> findImpactedCounties() {
        if (warnGen.isSpcWatchMode()) {
            List<WorldCanvasData.County> watchCounties = warnGen.getSelectedWatchCounties();
            if (!watchCounties.isEmpty()) {
                return watchCounties;
            }
        }
        return warnGen.getWarnedJurisdictionalCounties();
    }

    private List<WorldCanvasData.Town> findImpactedTowns() {
        List<WorldCanvasData.Town> result = new ArrayList<>();
        List<WorldCanvasData.County> watchCounties = warnGen.isSpcWatchMode()
                ? warnGen.getSelectedWatchCounties()
                : List.of();

        double[][] effPoly = warnGen.buildEffectivePolygon();
        double[] px = effPoly != null ? effPoly[0] : warnGen.getPolygonXs();
        double[] pz = effPoly != null ? effPoly[1] : warnGen.getPolygonYs();
        int n = effPoly != null ? px.length : warnGen.getPolygonVertexCount();

        for (WorldCanvasData.Town t : WorldMapTerrainCache.getClientTowns()) {
            if (t.vertices.size() < 3) continue;
            if (!watchCounties.isEmpty()) {
                for (WorldCanvasData.County c : watchCounties) {
                    if (c.vertices.size() >= 3 && vertexListsIntersect(t.vertices, c.vertices)) {
                        result.add(t);
                        break;
                    }
                }
            } else if (n >= 3) {
                if (polygonsIntersect(px, pz, n, t.vertices)) {
                    result.add(t);
                }
            } else if (pointInVertexList(warnGen.getCurrentStormX(), warnGen.getCurrentStormZ(), t.vertices)) {
                result.add(t);
            }
        }
        return result;
    }

    private boolean vertexListsIntersect(List<WorldCanvasData.Vertex> aVerts, List<WorldCanvasData.Vertex> bVerts) {
        int aCount = aVerts.size();
        int bCount = bVerts.size();
        for (int i = 0; i < aCount; i++) {
            if (pointInVertexList(aVerts.get(i).x(), aVerts.get(i).z(), bVerts)) return true;
        }
        for (int i = 0; i < bCount; i++) {
            if (pointInVertexList(bVerts.get(i).x(), bVerts.get(i).z(), aVerts)) return true;
        }
        for (int i = 0; i < aCount; i++) {
            int ni = (i + 1) % aCount;
            for (int j = 0; j < bCount; j++) {
                int nj = (j + 1) % bCount;
                if (segmentsIntersect(
                        aVerts.get(i).x(), aVerts.get(i).z(),
                        aVerts.get(ni).x(), aVerts.get(ni).z(),
                        bVerts.get(j).x(), bVerts.get(j).z(),
                        bVerts.get(nj).x(), bVerts.get(nj).z())) {
                    return true;
                }
            }
        }
        return false;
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

    public boolean warningTextKeyPressed(int keyCode, int scanCode, int modifiers) {
        if (warningTextScreen != null && warningTextScreen.isOpen()) {
            return warningTextScreen.keyPressed(keyCode, scanCode, modifiers);
        }
        return false;
    }

    public boolean warningTextCharTyped(char codePoint, int modifiers) {
        if (warningTextScreen != null && warningTextScreen.isOpen()) {
            return warningTextScreen.charTyped(codePoint, modifiers);
        }
        return false;
    }
}