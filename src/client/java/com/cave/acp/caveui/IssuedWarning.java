package com.cave.acp.caveui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class IssuedWarning {

    private static int localSequence = 1;

    private String warningText;
    private double[] polygonXs;
    private double[] polygonYs;
    private String issuedBy;
    private long issuedTime;
    private long expiresTime;
    private String warningId;
    private int productType;
    private int wfAlertCode;
    private int warningColor;
    private boolean isEditable;

    public IssuedWarning(String warningText, double[] polygonXs, double[] polygonYs,
                         String issuedBy, int productType) {
        this(warningText, polygonXs, polyYsOrEmpty(polygonYs), issuedBy, productType, 1, productType >= 10 ? 5 : 2);
    }

    private static double[] polyYsOrEmpty(double[] ys) {
        return ys != null ? ys : new double[0];
    }

    public IssuedWarning(String warningText, double[] polygonXs, double[] polygonYs,
                         String issuedBy, int productType, int wfAlertCode, int durationMinutes) {
        this.warningText = warningText;
        this.polygonXs = polygonXs != null ? polygonXs.clone() : new double[0];
        this.polygonYs = polygonYs != null ? polygonYs.clone() : new double[0];
        this.issuedBy = issuedBy;
        this.productType = productType;
        this.wfAlertCode = wfAlertCode;
        this.issuedTime = System.currentTimeMillis();
        this.expiresTime = this.issuedTime + Math.max(1, durationMinutes) * 60_000L;
        this.warningId = generateWarningId(issuedBy);
        this.warningColor = getColorForProduct(productType, wfAlertCode, warningText);
        this.isEditable = false;
    }

    public void applyEditUpdate(String newText, double[] newXs, double[] newYs,
                                String updatedBy, int newProductType, int newWfAlertCode, long newExpiresTime) {
        this.warningText = newText;
        this.polygonXs = newXs != null ? newXs.clone() : new double[0];
        this.polygonYs = newYs != null ? newYs.clone() : new double[0];
        if (updatedBy != null && !updatedBy.isEmpty()) {
            this.issuedBy = updatedBy;
        }
        this.productType = newProductType;
        this.wfAlertCode = newWfAlertCode;
        if (newExpiresTime > 0L) {
            this.expiresTime = newExpiresTime;
        }
        this.warningColor = getColorForProduct(newProductType, newWfAlertCode, newText);
    }

    private synchronized String generateWarningId(String username) {
        long now = System.currentTimeMillis();
        Instant instant = Instant.ofEpochMilli(now);
        java.time.ZonedDateTime zdt = instant.atZone(ZoneId.of("UTC"));

        int hour = zdt.getHour();
        int minute = zdt.getMinute();

        char firstChar = username != null && !username.isEmpty() && Character.isLetter(username.charAt(0))
                ? Character.toUpperCase(username.charAt(0))
                : (username != null && !username.isEmpty() ? username.charAt(0) : 'X');

        int seq = localSequence++;
        if (localSequence > 999) {
            localSequence = 1;
        }

        return String.format("%c%02d%02d%03d", firstChar, hour, minute, seq);
    }

    private int getColorForProduct(int productType, int wfAlertCode, String text) {
        String upper = text != null ? text.toUpperCase(Locale.ROOT) : "";
        return switch (productType) {
            case 0 -> wfAlertCode == 3 ? 0xFFFF00FF : 0xFFFF0000;
            case 1 -> upper.contains("THUNDERSTORM DAMAGE THREAT...DESTRUCTIVE")
                    ? 0xFFFF4500
                    : 0xFFFFB703;
            case 2 -> 0xFFFFFF66;
            case 3 -> 0xFF00CC44;
            case 4 -> wfAlertCode == 2 ? 0xFF9370DB : 0xFFFF4500;
            case 5 -> 0xFFC71585;
            case 6 -> 0xFFFF69B4;
            case 7 -> 0xFF7B68EE;
            case 8 -> 0xFFB22222;
            case 9 -> 0xFFDC143C;
            case 10 -> 0xFFFF3366;
            case 11 -> 0xFFDB7093;
            case 12 -> 0xFF2E8B57;
            case 13 -> 0xFF4682B4;
            case 14 -> 0xFFB22222;
            case 15 -> 0xFFDC143C;
            default -> 0xFF00B4D8;
        };
    }

    public int getSelectionPriority() {
        String upper = warningText != null ? warningText.toUpperCase(Locale.ROOT) : "";
        return switch (productType) {
            case 0 -> 1000 + Math.max(0, wfAlertCode) * 10;
            case 9 -> 900 + Math.max(0, wfAlertCode) * 10;
            case 1 -> 800 + (upper.contains("DESTRUCTIVE") ? 20 : (upper.contains("CONSIDERABLE") ? 10 : 0));
            case 8 -> 750;
            case 4 -> 700 + (wfAlertCode == 2 ? 15 : 0);
            case 3 -> 650;
            case 5 -> 600 + (wfAlertCode == 2 ? 15 : 0);
            case 6 -> 550;
            case 7 -> 500;
            case 2 -> 400;
            case 15 -> 300;
            case 10 -> 280;
            case 14 -> 260;
            case 11 -> 240;
            case 13 -> 220;
            case 12 -> 200;
            default -> 100;
        };
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresTime;
    }

    public boolean isWatch() {
        return productType >= 10;
    }

    public String getWarningText() { return warningText; }
    public void setWarningText(String text) { this.warningText = text; }

    public double[] getPolygonXs() { return polygonXs; }
    public double[] getPolygonYs() { return polygonYs; }
    public void setPolygonXs(double[] xs) { this.polygonXs = xs; }
    public void setPolygonYs(double[] ys) { this.polygonYs = ys; }

    public String getIssuedBy() { return issuedBy; }
    public long getIssuedTime() { return issuedTime; }
    public long getExpiresTime() { return expiresTime; }
    public void setExpiresTime(long expiresTime) { this.expiresTime = expiresTime; }
    public String getWarningId() { return warningId; }
    public int getProductType() { return productType; }
    public int getWfAlertCode() { return wfAlertCode; }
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