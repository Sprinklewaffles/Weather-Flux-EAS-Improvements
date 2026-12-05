package com.cave.acp.caveui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class WarningTextGenerator {

    private final WarnGen warnGen;

    public WarningTextGenerator(WarnGen warnGen) {
        this.warnGen = warnGen;
    }

    public String generateWarningText() {
        StringBuilder sb = new StringBuilder();

        sb.append(getHeader());
        sb.append("\n\n");

        sb.append(getTitleLine());
        sb.append("\n");

        sb.append(getIssuanceLine());
        sb.append("\n\n");

        sb.append(getAffectedAreas());
        sb.append("\n\n");

        sb.append(getExpirationLine());
        sb.append("\n\n");

        sb.append(getStormLocationSection());
        sb.append("\n\n");

        sb.append(getHazardsSection());
        sb.append("\n\n");

        sb.append(getLocationsImpactedSection());
        sb.append("\n\n");

        sb.append("PRECAUTIONARY/PREPAREDNESS ACTIONS...\n\n");
        sb.append(getCallsToAction());
        sb.append("\n\n");

        sb.append(getCoordinatesAndMetadata());
        sb.append("\n\n");

        return sb.toString();
    }

    private String getHeader() {
        return "BULLETIN - IMMEDIATE BROADCAST REQUESTED\nTEST...Severe Thunderstorm Warning...TEST\nNational Weather Service UNLOCALIZED SITE\n417 PM EDT Tue Sep 8 2026\n\n...THIS MESSAGE IS FOR TEST PURPOSES ONLY...\n\nThe National Weather Service in UNLOCALIZED SITE has issued a";
    }

    private String getTitleLine() {
        String productName = getProductName();
        return "\n* THIS IS A TEST MESSAGE. " + productName + " for...";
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

    private String getAffectedAreas() {
        return "  Southeastern Champaign County in west central Ohio...\n" +
                "  Northwestern Franklin County in central Ohio...\n" +
                "  Eastern Clark County in west central Ohio...\n" +
                "  Northeastern Greene County in west central Ohio...\n" +
                "  Southeastern Union County in central Ohio...\n" +
                "  Northern Madison County in central Ohio...";
    }

    private String getIssuanceLine() {
        return "  Southeastern Champaign County in west central Ohio...\n" +
                "  Northwestern Franklin County in central Ohio...\n" +
                "  Eastern Clark County in west central Ohio...\n" +
                "  Northeastern Greene County in west central Ohio...\n" +
                "  Southeastern Union County in central Ohio...\n" +
                "  Northern Madison County in central Ohio...";
    }

    private String getExpirationLine() {
        int durationMinutes = warnGen.warningDurationMinutes * 2;
        return "* THIS IS A TEST MESSAGE. Until " + getExpirationTime(durationMinutes) + " EDT.";
    }

    private String getExpirationTime(int minutes) {
        return "445 PM";
    }

    private String getStormLocationSection() {
        StringBuilder sb = new StringBuilder();
        sb.append("* THIS IS A TEST MESSAGE. At 417 PM EDT...a severe thunderstorm was\n");
        sb.append("  located near Springfield...moving northeast at 55 mph.\n");
        return sb.toString();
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

        sb.append("\n  IMPACT...Expect damage to roofs...siding...and trees.");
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

    private String getLocationsImpactedSection() {
        StringBuilder sb = new StringBuilder();
        sb.append("* THIS IS A TEST MESSAGE. Locations impacted include...\n");
        sb.append("  Mechanicsburg...Rosedale...Choctaw Lake...South\n");
        sb.append("  Vienna...Resaca...US Route 33 at US Route 42...Selma...South\n");
        sb.append("  Charleston...Hilliard...New California...Buck Creek State\n");
        sb.append("  Park...Interstate 70 at US Route 42... West\n");
        sb.append("  Jefferson...Brighton...Amity...Springfield Municipal Airport...\n");
        sb.append("  Harmony...Lisbon...Jefferson...and State Route 29 at State Route\n");
        sb.append("  38.");
        return sb.toString();
    }

    public WarnGen getWarnGen() {
        return warnGen;
    }

    private String getCallsToAction() {
        StringBuilder sb = new StringBuilder();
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

        ctas.add("Move quickly to a safe shelter such as an interior room...a bathroom...or closet on the lowest floor.");

        if (warnGen.torselectedCTAs == 0) {
            ctas.add("This is a TORNADO EMERGENCY situation.");
        } else if (warnGen.torselectedCTAs == 2) {
            ctas.add("Mobile homes will not provide adequate shelter from this tornado. Move to the nearest sturdy building and enter a basement or interior room on the lowest floor.");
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
            ctas.add("Remain alert for a possible tornado! Tornadoes can develop quickly from severe thunderstorms. If you spot a tornado go at once into the basement or small central room in a sturdy structure.");
        }

        ctas.add("For your protection move to an interior room on the lowest floor of a building.");

        if (warnGen.selectedHail > 0 && warnGen.selectedWind > 0) {
            ctas.add("Prepare immediately for large hail and damaging winds. People outside should move immediately to shelter inside a strong building. Stay away from windows.");
        } else if (warnGen.selectedHail > 0) {
            ctas.add("Prepare immediately for large hail. Seek shelter inside a well-built structure. Stay away from windows.");
        } else if (warnGen.selectedWind > 0) {
            ctas.add("Prepare immediately for damaging winds. Seek shelter inside a well-built structure. Stay away from windows.");
        }

        if (warnGen.selectedCTAs == 1) {
            ctas.add("Move to an interior room on the lowest floor of a building.");
        } else if (warnGen.selectedCTAs == 4) {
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
            ctas.add("If on or near a lake...get away from the water and move indoors. Lightning can strike out to 15 miles from the thunderstorm.");
        } else if (warnGen.selectedMiscCTAs == 3) {
            ctas.add("Torrential rainfall is occurring with this storm...and may lead to flash flooding. Do not drive through flooded roadways.");
        }

        if (warnGen.reportToLaw) {
            ctas.add("To report severe weather...contact your nearest law enforcement agency.");
        }

        return String.join("\n\n", ctas);
    }

    private String getCoordinatesAndMetadata() {
        StringBuilder sb = new StringBuilder();
        sb.append("&&\n\n");
        sb.append("THIS IS A TEST MESSAGE. DO NOT TAKE ACTION BASED ON THIS MESSAGE.\n\n");
        sb.append("LAT...LON 3975 8377 3990 8389 4023 8327 4000 8309\n");
        sb.append("TIME...MOT...LOC 2017Z 240DEG 49KT 3987 8374\n\n");

        if (warnGen.selectedProduct == 0) {
            sb.append("TORNADO...CONFIRMED\n");
        } else if (warnGen.selectedProduct == 1) {
            if (warnGen.tornadoTag) {
                sb.append("TORNADO...POSSIBLE\n");
            }
            if (warnGen.selectedHail > 0) {
                sb.append("HAIL THREAT...OBSERVED\n");
                sb.append("MAX HAIL SIZE...").append(getHailSizeInches(warnGen.selectedHail)).append(" IN\n");
            }
            if (warnGen.selectedWind > 0) {
                sb.append("WIND THREAT...OBSERVED\n");
                sb.append("MAX WIND GUST...").append(getWindSpeedMPH(warnGen.selectedWind)).append(" MPH\n");
            }
        }

        sb.append("\n$$\n\n");
        sb.append("!**NAME/INITIALS**!");

        return sb.toString();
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
