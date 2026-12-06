package com.cave.acp;

import com.cave.acp.network.BroadcasterAwipsNetwork.SyncBroadcasterAwipsPayload;

public interface BroadcasterAwipsSyncTarget {
    void cave$applyServerSync(SyncBroadcasterAwipsPayload payload);
}