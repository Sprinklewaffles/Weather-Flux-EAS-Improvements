package com.cave.acp.caveui;

import java.util.*;

public class IssuedWarningsManager {

    private static final IssuedWarningsManager INSTANCE = new IssuedWarningsManager();
    private final List<IssuedWarning> activeWarnings = new ArrayList<>();
    private final Map<String, Integer> warningCountsByMinute = new HashMap<>();
    private final Map<String, String> serverIdToLocalId = new HashMap<>();

    private IssuedWarningsManager() {
    }

    public static IssuedWarningsManager getInstance() {
        return INSTANCE;
    }

    public synchronized void issueWarning(IssuedWarning warning) {
        issueWarning(warning, null);
    }

    public synchronized void issueWarning(IssuedWarning warning, String serverWarningId) {
        cleanupExpired();
        if (serverWarningId != null && !serverWarningId.isEmpty()) {
            String existingLocal = serverIdToLocalId.get(serverWarningId);
            if (existingLocal != null) {
                IssuedWarning existing = getWarningById(existingLocal);
                if (existing != null) {
                    existing.applyEditUpdate(
                            warning.getWarningText(),
                            warning.getPolygonXs(),
                            warning.getPolygonYs(),
                            warning.getIssuedBy(),
                            warning.getProductType(),
                            warning.getWfAlertCode(),
                            warning.getExpiresTime()
                    );
                    return;
                }
            }
            serverIdToLocalId.put(serverWarningId, warning.getWarningId());
        }
        activeWarnings.add(warning);

        if (warning.getWarningId() != null && warning.getWarningId().length() >= 4) {
            String minuteKey = warning.getWarningId().substring(0, 4);
            warningCountsByMinute.put(minuteKey, warningCountsByMinute.getOrDefault(minuteKey, 0) + 1);
        }
    }

    public synchronized String getServerIdForLocalWarning(String localWarningId) {
        if (localWarningId == null) return null;
        for (Map.Entry<String, String> entry : serverIdToLocalId.entrySet()) {
            if (localWarningId.equals(entry.getValue())) {
                return entry.getKey();
            }
        }
        return localWarningId;
    }

    public synchronized void removeByServerOrLocalId(String warningId) {
        if (warningId == null || warningId.isEmpty()) return;
        String mappedLocal = serverIdToLocalId.remove(warningId);
        if (mappedLocal != null) {
            activeWarnings.removeIf(w -> mappedLocal.equals(w.getWarningId()));
        } else {
            activeWarnings.removeIf(w -> warningId.equals(w.getWarningId()));
            serverIdToLocalId.values().removeIf(warningId::equals);
        }
    }

    public synchronized void cleanupExpired() {
        activeWarnings.removeIf(IssuedWarning::isExpired);
        Set<String> validLocals = new HashSet<>();
        for (IssuedWarning w : activeWarnings) {
            validLocals.add(w.getWarningId());
        }
        serverIdToLocalId.values().removeIf(localId -> !validLocals.contains(localId));
    }

    public synchronized List<IssuedWarning> getActiveWarnings() {
        cleanupExpired();
        return new ArrayList<>(activeWarnings);
    }

    public synchronized IssuedWarning getWarningById(String warningId) {
        cleanupExpired();
        return activeWarnings.stream()
                .filter(w -> w.getWarningId().equals(warningId))
                .findFirst()
                .orElse(null);
    }

    public synchronized void updateWarning(IssuedWarning warning) {
        for (int i = 0; i < activeWarnings.size(); i++) {
            if (activeWarnings.get(i).getWarningId().equals(warning.getWarningId())) {
                activeWarnings.set(i, warning);
                return;
            }
        }
    }

    public synchronized void removeWarning(String warningId) {
        removeByServerOrLocalId(warningId);
    }

    public synchronized int getWarningCount() {
        cleanupExpired();
        return activeWarnings.size();
    }

    public synchronized void clear() {
        activeWarnings.clear();
        warningCountsByMinute.clear();
        serverIdToLocalId.clear();
    }
}