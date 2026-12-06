package com.cave.acp.caveui;

import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.network.BroadcasterAwipsNetwork.IssueWarningPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

public class WarningIssuanceHelper {

    private final WarnGen warnGen;
    private String playerName;

    public WarningIssuanceHelper(WarnGen warnGen) {
        this.warnGen = warnGen;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            this.playerName = mc.player.getGameProfile().name();
        }
    }

    public boolean issueWarning(String warningText) {
        if (playerName == null || playerName.isEmpty()) {
            System.out.println("[WarnGen] Error: Player name not found");
            return false;
        }

        double[][] effPoly = warnGen.buildEffectivePolygon();
        if (effPoly == null || effPoly[0].length < 3) {
            System.out.println("[WarnGen] Error: No polygon drawn or watch counties selected");
            return false;
        }

        double[] polyXs = effPoly[0];
        double[] polyYs = effPoly[1];

        int productType = warnGen.getEffectiveProductCode();
        int subType = warnGen.isSpcWatchMode()
                ? (warnGen.selectedWatchType == 1 ? 2 : 0)
                : ((warnGen.selectedProduct == 0) ? warnGen.selectedTorType : warnGen.selectedBasis);
        int durationMinutes = warnGen.getEffectiveDurationMinutes();

        List<String> selectedCountyIds = warnGen.isSpcWatchMode()
                ? new ArrayList<>(warnGen.getSelectedWatchCountyIds())
                : List.of();

        BlockPos broadcasterPos = BroadcasterAwipsClientNetwork.getBoundBroadcasterPos();
        if (broadcasterPos == null) {
            broadcasterPos = BlockPos.ZERO;
        }

        ClientPlayNetworking.send(new IssueWarningPayload(
                broadcasterPos,
                subType,
                productType,
                durationMinutes,
                warningText,
                polyXs,
                polyYs,
                selectedCountyIds
        ));

        warnGen.clearWatchCounties();
        return true;
    }

    public String getPlayerName() {
        return playerName;
    }
}