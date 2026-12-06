package com.cave.acp.caveui;

import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.network.BroadcasterAwipsNetwork.IssueWarningPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.Arrays;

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

        int vertCount = warnGen.getPolygonVertexCount();
        double[] rawXs = warnGen.getPolygonXs();
        double[] rawYs = warnGen.getPolygonYs();

        if (rawXs == null || rawYs == null || vertCount < 3) {
            System.out.println("[WarnGen] Error: No polygon drawn");
            return false;
        }

        double[] polyXs = Arrays.copyOf(rawXs, vertCount);
        double[] polyYs = Arrays.copyOf(rawYs, vertCount);

        int productType = warnGen.selectedProduct;
        int subType = (productType == 0) ? warnGen.selectedTorType : warnGen.selectedBasis;

        IssuedWarning warning = new IssuedWarning(
                warningText,
                polyXs,
                polyYs,
                playerName,
                productType
        );
        IssuedWarningsManager.getInstance().issueWarning(warning);

        BlockPos broadcasterPos = BroadcasterAwipsClientNetwork.getBoundBroadcasterPos();
        if (broadcasterPos == null) {
            broadcasterPos = BlockPos.ZERO;
        }

        ClientPlayNetworking.send(new IssueWarningPayload(
                broadcasterPos,
                subType,
                productType,
                warnGen.warningDurationMinutes * 2,
                warningText,
                polyXs,
                polyYs
        ));

        return true;
    }

    public String getPlayerName() {
        return playerName;
    }
}