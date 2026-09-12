package com.cave.acp.caveui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class IssuedWarning {

    private String warningText;
    private double[] polygonXs;
    private double[] polygonYs;
    private String issuedBy;
    private long issuedTime;
    private String warningId;
    private int productType;
    private int warningColor;
    private boolean isEditable;

    public IssuedWarning(String warningText, double[] polygonXs, double[] polygonYs,
                         String issuedBy, int productType) {
        this.warningText = warningText;
        this.polygonXs = polygonXs;
        this.polygonYs = polygonYs;
        this.issuedBy = issuedBy;
        this.productType = productType;
        this.issuedTime = System.currentTimeMillis();
        this.warningId = generateWarningId(issuedBy);
        this.warningColor = getColorForProduct(productType);
        this.isEditable = false;
    }

    private String generateWarningId(String username) {
        long now = System.currentTimeMillis();
        Instant instant = Instant.ofEpochMilli(now);
        java.time.ZonedDateTime zdt = instant.atZone(ZoneId.of("UTC"));

        int hour = zdt.getHour();
        int minute = zdt.getMinute();

        char firstChar = username.length() > 0 && Character.isLetter(username.charAt(0))
                ? Character.toUpperCase(username.charAt(0))
                : (username.length() > 0 ? username.charAt(0) : 'X');

        String hourStr = String.format("%02d", hour);
        String minStr = String.format("%02d", minute);

        return String.format("%c%s%s01", firstChar, hourStr, minStr);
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

    public String getWarningText() { return warningText; }
    public void setWarningText(String text) { this.warningText = text; }

    public double[] getPolygonXs() { return polygonXs; }
    public double[] getPolygonYs() { return polygonYs; }
    public void setPolygonXs(double[] xs) { this.polygonXs = xs; }
    public void setPolygonYs(double[] ys) { this.polygonYs = ys; }

    public String getIssuedBy() { return issuedBy; }
    public long getIssuedTime() { return issuedTime; }
    public String getWarningId() { return warningId; }
    public int getProductType() { return productType; }
    public int getWarningColor() { return warningColor; }
    public boolean isEditable() { return isEditable; }
    public void setEditable(boolean editable) { this.isEditable = editable; }

    public String getFormattedTimestamp() {
        Instant instant = Instant.ofEpochMilli(issuedTime);
        java.time.ZonedDateTime zdt = instant.atZone(ZoneId.of("UTC"));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm UTC");
        return zdt.format(formatter);
    }
}