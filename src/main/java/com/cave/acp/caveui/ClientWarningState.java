package com.cave.acp.caveui;

import com.cave.acp.network.CustomWarning;

import java.util.ArrayList;
import java.util.List;

public class ClientWarningState {
    private static final List<CustomWarning> ACTIVE_WARNINGS = new ArrayList<>();

    public static void updateWarnings(List<CustomWarning> warnings) {
        ACTIVE_WARNINGS.clear();
        ACTIVE_WARNINGS.addAll(warnings);
    }

    public static List<CustomWarning> getActiveWarnings() {
        return ACTIVE_WARNINGS;
    }
}