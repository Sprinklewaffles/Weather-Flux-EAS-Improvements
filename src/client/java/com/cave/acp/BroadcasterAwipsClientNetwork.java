package com.cave.acp;

import com.cave.acp.caveui.IssuedWarning;
import com.cave.acp.caveui.IssuedWarningsManager;
import com.cave.acp.caveui.WorldMapTerrainCache;
import com.cave.acp.network.BroadcasterAwipsNetwork.BroadcastIssuedWarningPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.SyncBroadcasterAwipsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class BroadcasterAwipsClientNetwork {

    private static Consumer<SyncBroadcasterAwipsPayload> listener;
    private static BlockPos boundBroadcasterPos = BlockPos.ZERO;
    private static BlockPos activeLaptopPos = null;
    private static String boundJurisName = "";
    private static List<String> boundCountyIds = List.of();
    private static int localPermissionMode = BroadcasterAwipsData.MODE_VIEW;
    private static int localWfoLevel = BroadcasterAwipsData.WFO_LEVEL_NONE;
    private static Set<String> suppressedCountyIds = Set.of();
    private static boolean spcAutoWatchSuppressed = false;
    private static Map<String, String> claimedCounties = Map.of();
    private static List<String> takenWfoNames = List.of();
    private static List<String> takenWfoCodes = List.of();

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(BroadcastIssuedWarningPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                IssuedWarning warning = new IssuedWarning(
                        payload.warningText(),
                        payload.polyXs(),
                        payload.polyYs(),
                        payload.issuedBy(),
                        payload.productType(),
                        payload.wfAlertCode(),
                        payload.durationMinutes()
                );
                IssuedWarningsManager.getInstance().issueWarning(warning, payload.warningId());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(
                com.cave.acp.network.BroadcasterAwipsNetwork.BroadcastCancelledWarningPayload.TYPE,
                (payload, context) -> {
                    context.client().execute(() -> {
                        IssuedWarningsManager.getInstance().removeByServerOrLocalId(payload.warningId());
                    });
                }
        );
    }

    public static void setListener(Consumer<SyncBroadcasterAwipsPayload> syncListener) {
        listener = syncListener;
    }

    public static BlockPos getBoundBroadcasterPos() {
        return boundBroadcasterPos;
    }

    public static void setBoundBroadcasterPos(BlockPos pos) {
        if (pos != null && !pos.equals(BlockPos.ZERO)) {
            boundBroadcasterPos = pos.immutable();
        }
    }

    public static void setActiveLaptopPos(BlockPos pos) {
        activeLaptopPos = (pos != null) ? pos.immutable() : null;
    }

    public static BlockPos getActiveLaptopPos() {
        return activeLaptopPos;
    }

    public static String getBoundJurisName() {
        return boundJurisName;
    }

    public static List<String> getBoundCountyIds() {
        return boundCountyIds;
    }

    public static int getLocalPermissionMode() {
        return localPermissionMode;
    }

    public static Set<String> getSuppressedCountyIds() {
        return suppressedCountyIds;
    }

    public static boolean isSpcAutoWatchSuppressed() {
        return spcAutoWatchSuppressed;
    }

    public static Map<String, String> getClaimedCounties() {
        return claimedCounties;
    }

    public static List<String> getTakenWfoNames() {
        return takenWfoNames;
    }

    public static List<String> getTakenWfoCodes() {
        return takenWfoCodes;
    }

    public static boolean isSpcMode() {
        return localPermissionMode == BroadcasterAwipsData.MODE_SPC;
    }

    public static boolean canIssueAnyProduct() {
        return localPermissionMode == BroadcasterAwipsData.MODE_WARN
                || localPermissionMode == BroadcasterAwipsData.MODE_SPC;
    }

    public static boolean isLaptopInJurisdiction() {
        if (boundBroadcasterPos == null || boundBroadcasterPos.equals(BlockPos.ZERO)) {
            return false;
        }
        if (boundCountyIds == null || boundCountyIds.isEmpty()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        double x;
        double z;
        if (activeLaptopPos != null) {
            x = activeLaptopPos.getX() + 0.5;
            z = activeLaptopPos.getZ() + 0.5;
        } else if (mc != null && mc.player != null) {
            x = mc.player.getX();
            z = mc.player.getZ();
        } else {
            return false;
        }
        return WorldMapTerrainCache.isPointInAssignedCounties(x, z, boundCountyIds);
    }

    public static void applySync(SyncBroadcasterAwipsPayload payload) {
        localWfoLevel = payload.wfoLevel();
        if (payload.suppressedCountyIds() != null) {
            suppressedCountyIds = Set.copyOf(new LinkedHashSet<>(payload.suppressedCountyIds()));
        }
        spcAutoWatchSuppressed = payload.spcAutoWatchSuppressed();
        claimedCounties = payload.claimedCounties() != null
                ? Map.copyOf(new LinkedHashMap<>(payload.claimedCounties()))
                : Map.of();
        takenWfoNames = payload.takenWfoNames() != null ? List.copyOf(payload.takenWfoNames()) : List.of();
        takenWfoCodes = payload.takenWfoCodes() != null ? List.copyOf(payload.takenWfoCodes()) : List.of();

        Minecraft mc = Minecraft.getInstance();
        boolean playerStillBound = false;
        BlockPos foundLaptopPos = null;
        int foundPermissionMode = BroadcasterAwipsData.MODE_VIEW;

        if (mc != null && mc.player != null && payload.terminals() != null) {
            UUID myUuid = mc.player.getUUID();
            for (BroadcasterAwipsData.BoundTerminal t : payload.terminals()) {
                if (myUuid.equals(t.playerUuid())) {
                    playerStillBound = true;
                    foundLaptopPos = t.laptopPos();
                    foundPermissionMode = t.permissionMode();
                    break;
                }
            }
        }

        if (playerStillBound) {
            if (payload.pos() != null && !payload.pos().equals(BlockPos.ZERO)) {
                boundBroadcasterPos = payload.pos().immutable();
            }
            activeLaptopPos = (foundLaptopPos != null) ? foundLaptopPos.immutable() : null;
            boundJurisName = payload.jurisName() != null ? payload.jurisName() : "";
            boundCountyIds = payload.selectedCountyIds() != null ? List.copyOf(payload.selectedCountyIds()) : List.of();
            localPermissionMode = foundPermissionMode;

            WorldMapTerrainCache.applyBroadcasterJurisdiction(
                    payload.jurisName(),
                    payload.selectedCountyIds()
            );
        } else if (payload.pos() != null && payload.pos().equals(boundBroadcasterPos)) {
            boundBroadcasterPos = BlockPos.ZERO;
            activeLaptopPos = null;
            boundJurisName = "";
            boundCountyIds = List.of();
            localPermissionMode = BroadcasterAwipsData.MODE_VIEW;
        }

        if (listener != null) {
            listener.accept(payload);
        }
        if (mc != null && mc.screen instanceof BroadcasterAwipsSyncTarget target) {
            target.cave$applyServerSync(payload);
        }
    }

    public static int getLocalWfoLevel() {
        return localWfoLevel;
    }

    public static boolean hasWfoLevel(int requiredLevel) {
        return localWfoLevel >= requiredLevel;
    }
}