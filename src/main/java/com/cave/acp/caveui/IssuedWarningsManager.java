package com.cave.acp.caveui;

import java.util.*;

public class IssuedWarningsManager {

    private static final IssuedWarningsManager INSTANCE = new IssuedWarningsManager();
    private List<IssuedWarning> activeWarnings = new ArrayList<>();
    private Map<String, Integer> warningCountsByMinute = new HashMap<>();

    private IssuedWarningsManager() {
    }

    public static IssuedWarningsManager getInstance() {
        return INSTANCE;
    }

    public void issueWarning(IssuedWarning warning) {
        activeWarnings.add(warning);

        String minuteKey = warning.getWarningId().substring(0, 4);
        warningCountsByMinute.put(minuteKey, warningCountsByMinute.getOrDefault(minuteKey, 0) + 1);
    }

    public List<IssuedWarning> getActiveWarnings() {
        return new ArrayList<>(activeWarnings);
    }

    public IssuedWarning getWarningById(String warningId) {
        return activeWarnings.stream()
                .filter(w -> w.getWarningId().equals(warningId))
                .findFirst()
                .orElse(null);
    }

    public void updateWarning(IssuedWarning warning) {
        for (int i = 0; i < activeWarnings.size(); i++) {
            if (activeWarnings.get(i).getWarningId().equals(warning.getWarningId())) {
                activeWarnings.set(i, warning);
                return;
            }
        }
    }

    public void removeWarning(String warningId) {
        activeWarnings.removeIf(w -> w.getWarningId().equals(warningId));
    }

    public int getWarningCount() {
        return activeWarnings.size();
    }

    public void clear() {
        activeWarnings.clear();
        warningCountsByMinute.clear();
    }
}