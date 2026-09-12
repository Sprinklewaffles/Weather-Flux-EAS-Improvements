package com.cave.acp.caveui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;

public class WarningIssuanceHelper {

    private WarnGen warnGen;
    private String playerName;

    public WarningIssuanceHelper(WarnGen warnGen) {
        this.warnGen = warnGen;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            this.playerName = mc.player.getGameProfile().getName();
        }
    }

    public boolean issueWarning(String warningText) {
        if (playerName == null || playerName.isEmpty()) {
            System.out.println("[WarnGen] Error: Player name not found");
            return false;
        }

        double[] polygonXs = warnGen.getPolygonXs();
        double[] polygonYs = warnGen.getPolygonYs();

        if (polygonXs == null || polygonYs == null || polygonXs.length == 0) {
            System.out.println("[WarnGen] Error: No polygon drawn");
            return false;
        }

        int productType = warnGen.selectedProduct;

        IssuedWarning warning = new IssuedWarning(
                warningText,
                polygonXs.clone(),
                polygonYs.clone(),
                playerName,
                productType
        );

        IssuedWarningsManager.getInstance().issueWarning(warning);
        System.out.println("[WarnGen] Warning issued! ID: " + warning.getWarningId());

        broadcastToWeatherFlux(warning);

        return true;
    }

    private void broadcastToWeatherFlux(IssuedWarning warning) {
        try {
            double centerX = calculateCenterX(warning.getPolygonXs());
            double centerY = calculateCenterY(warning.getPolygonYs());

            float radius = calculateRadius(warning.getPolygonXs(), warning.getPolygonYs(), centerX, centerY);

            Object warningSnapshot = createWarningSnapshot(
                    centerX, centerY, radius,
                    warning.getProductType(),
                    warning.getIssuedBy(),
                    warning.getWarningId()
            );

            if (warningSnapshot != null) {
                broadcastWarningToEAS(warningSnapshot);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private double calculateCenterX(double[] xs) {
        double sum = 0;
        for (double x : xs) sum += x;
        return sum / xs.length;
    }

    private double calculateCenterY(double[] ys) {
        double sum = 0;
        for (double y : ys) sum += y;
        return sum / ys.length;
    }

    private float calculateRadius(double[] xs, double[] ys, double centerX, double centerY) {
        float maxDist = 0;
        for (int i = 0; i < xs.length; i++) {
            float dist = (float) Math.sqrt(
                    Math.pow(xs[i] - centerX, 2) + Math.pow(ys[i] - centerY, 2)
            );
            maxDist = Math.max(maxDist, dist);
        }
        return maxDist;
    }

    private Object createWarningSnapshot(double x, double y, float radius,
                                         int productType, String issuedBy, String warningId) {
        try {
            Class<?> warningSnapshotClass = Class.forName("com.weatherflux.network.WeatherWarningSnapshot");

            float velocity = 15.0f;
            float velX = (float) Math.cos(Math.random() * 2 * Math.PI) * velocity;
            float velY = (float) Math.sin(Math.random() * 2 * Math.PI) * velocity;

            int color = getColorForProduct(productType);

            Object snapshot = warningSnapshotClass.getConstructor(
                    double.class, double.class, float.class,
                    float.class, float.class, int.class, String.class
            ).newInstance(x, y, radius, velX, velY, color, issuedBy);

            return snapshot;
        } catch (Exception e) {
            return null;
        }
    }

    private void broadcastWarningToEAS(Object warningSnapshot) {
        try {
            Class<?> clientWeatherStateClass = Class.forName("com.weatherflux.client.ClientWeatherState");
            java.lang.reflect.Method addWarningMethod = clientWeatherStateClass.getMethod("addManualWarning", Object.class);
            addWarningMethod.invoke(null, warningSnapshot);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private int getColorForProduct(int productType) {
        return switch (productType) {
            case 0 -> 0xFFFF0000;
            case 1 -> 0xFFFF6600;
            case 2 -> 0xFFFFFF00;
            case 3 -> 0xFF0066FF;
            default -> 0xFF666666;
        };
    }

    public String getPlayerName() {
        return playerName;
    }
}