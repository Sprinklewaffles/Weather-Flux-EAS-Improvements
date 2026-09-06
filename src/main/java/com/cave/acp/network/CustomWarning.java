package com.cave.acp.network;

import java.util.UUID;

public record CustomWarning(
        UUID id,
        String type, // "TOR", "SVR", "FFW"
        double[] xs,
        double[] zs,
        int color,
        long issueTime,
        long expireTime,
        String textProduct
) {}