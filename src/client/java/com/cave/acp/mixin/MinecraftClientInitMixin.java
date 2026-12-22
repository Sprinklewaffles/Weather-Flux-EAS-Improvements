package com.cave.acp.mixin;

import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.BroadcasterAwipsData;
import com.cave.acp.caveui.JurisdictionMapScreen;
import com.cave.acp.caveui.WorldCanvasScreen;
import com.cave.acp.caveui.WorldMapTerrainCache;
import com.cave.acp.network.BroadcasterAwipsNetwork.BroadcasterAwipsActionPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.OpenWorldCanvasPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.RequestBroadcasterAwipsPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.SyncBroadcasterAwipsPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.SyncChunkBiomesPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.SyncWorldCanvasPayload;
import com.weatherflux.client.EasBroadcasterScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

@Mixin(Minecraft.class)
public abstract class MinecraftClientInitMixin {

    @Unique private static BlockPos acp$broadcasterPos = BlockPos.ZERO;
    @Unique private static boolean acp$spcMode = false;
    @Unique private static boolean acp$canToggleSpc = false;
    @Unique private static int acp$wfoLevel = 0;
    @Unique private static String acp$jurisName = "Local NWS Office";
    @Unique private static List<String> acp$selectedCountyIds = new ArrayList<>();
    @Unique private static int acp$autoWarnGenMode = BroadcasterAwipsData.AUTO_WARN_ON;
    @Unique private static List<BroadcasterAwipsData.BoundTerminal> acp$terminals = new ArrayList<>();
    @Unique private static boolean acp$synced = false;
    @Unique private static boolean acp$requestedThisOpen = false;
    @Unique private static boolean acp$rebuilding = false;
    @Unique private static boolean acp$drawerExpanded = false;

    @Unique private static Button acp$drawerToggleBtn;
    @Unique private static Button acp$broadcasterModeBtn;
    @Unique private static Button acp$editJurisBtn;
    @Unique private static Button acp$autoWarnBtn;
    @Unique private static final List<AbstractWidget> acp$terminalWidgets = new ArrayList<>();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void cave$registerClientReceivers(GameConfig gameConfig, CallbackInfo ci) {
        ClientPlayNetworking.registerGlobalReceiver(OpenWorldCanvasPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> context.client().setScreen(
                    new WorldCanvasScreen(payload.centerPos(), payload.counties(), payload.towns())
            ));
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncChunkBiomesPayload.TYPE, (payload, context) -> {
            WorldMapTerrainCache.applyBiomeGrid(payload);
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncWorldCanvasPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                WorldMapTerrainCache.applySyncedCanvas(payload.counties(), payload.towns());
                if (context.client().screen instanceof WorldCanvasScreen canvas) {
                    canvas.applyServerSync(payload.counties(), payload.towns());
                }
            });
        });

        BroadcasterAwipsClientNetwork.setListener(payload -> {
            acp$canToggleSpc = payload.canToggleSpc();
            acp$wfoLevel = payload.wfoLevel();
            if (payload.pos() != null && !payload.pos().equals(BlockPos.ZERO)) {
                acp$broadcasterPos = payload.pos();
                acp$spcMode = payload.spcMode();
                acp$jurisName = payload.jurisName();
                acp$selectedCountyIds = new ArrayList<>(payload.selectedCountyIds());
                acp$autoWarnGenMode = BroadcasterAwipsData.clampAutoWarnMode(payload.autoWarnGenMode());
                acp$terminals = new ArrayList<>(payload.terminals());
                acp$synced = true;
            }

            Screen current = Minecraft.getInstance().screen;
            if (acp$isEasBroadcaster(current)) {
                if (acp$broadcasterModeBtn != null) {
                    acp$broadcasterModeBtn.setMessage(Component.literal(acp$getBroadcasterModeLabel()));
                    acp$broadcasterModeBtn.active = acp$canToggleSpc;
                }
                if (acp$editJurisBtn != null) {
                    acp$editJurisBtn.active = !acp$spcMode && acp$canEditCurrentBroadcaster();
                }
                if (acp$autoWarnBtn != null) {
                    acp$autoWarnBtn.setMessage(Component.literal(acp$getAutoWarnLabel(160)));
                    acp$autoWarnBtn.active = acp$canEditCurrentBroadcaster();
                }
                acp$rebuildTerminalWidgets(current);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncBroadcasterAwipsPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> BroadcasterAwipsClientNetwork.applySync(payload));
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!acp$isEasBroadcaster(screen)) {
                return;
            }

            acp$drawerExpanded = false;
            BlockPos resolved = acp$resolveBroadcasterPos(screen);
            if (!resolved.equals(BlockPos.ZERO) && !resolved.equals(acp$broadcasterPos)) {
                acp$requestedThisOpen = false;
                acp$synced = false;
            }

            acp$forceSettingsModeIfNeeded(screen);
            acp$enforceSettingsOnlyAndSetupPanel(client, screen);

            ScreenEvents.beforeRender(screen).register((scr, g, mouseX, mouseY, tickDelta) -> {
                acp$forceSettingsModeIfNeeded(scr);
                acp$enforceSettingsOnlyAndSetupPanel(client, scr);
            });

            ScreenEvents.afterRender(screen).register((scr, g, mouseX, mouseY, tickDelta) -> {
                acp$onRender(scr, g, mouseX, mouseY, tickDelta);
            });
        });
    }

    @Unique
    private static int[] acp$computePanelBounds(Screen screen) {
        int wfX = acp$getField(screen, "x", (screen.width / 2) - 130);
        int tabsY = acp$getField(screen, "tabsY", (screen.height / 2) - 82);
        int availableLeft = wfX - 10;
        boolean compactDrawer = availableLeft < 120;
        int panelW = compactDrawer ? Math.min(160, Math.max(126, screen.width - 12)) : Math.min(160, availableLeft);
        int panelH = Math.min(166, Math.max(132, screen.height - 32));
        int panelX = compactDrawer ? 4 : Math.max(4, wfX - 6 - panelW);
        int panelY = Math.max(22, Math.min(tabsY, screen.height - panelH - 6));
        return new int[]{panelX, panelY, panelW, panelH, compactDrawer ? 1 : 0};
    }

    @Unique
    private static void acp$forceSettingsModeIfNeeded(Screen screen) {
        if (acp$rebuilding) return;

        boolean wasSendTab = acp$getField(screen, "sendTab", false);
        boolean hasAlertButton = false;
        for (AbstractWidget w : Screens.getButtons(screen)) {
            if (w == acp$broadcasterModeBtn || w == acp$editJurisBtn || w == acp$autoWarnBtn
                    || w == acp$drawerToggleBtn || acp$terminalWidgets.contains(w)) {
                continue;
            }
            String txt = w.getMessage().getString().trim();
            if (txt.equalsIgnoreCase("Tornado Emergency")
                    || txt.equalsIgnoreCase("End alert in force")
                    || txt.equalsIgnoreCase("Hurricane Warning")) {
                hasAlertButton = true;
                break;
            }
        }

        if (wasSendTab || hasAlertButton) {
            acp$setField(screen, "sendTab", false);
            acp$rebuilding = true;
            try {
                acp$rebuildScreen(screen);
            } finally {
                acp$rebuilding = false;
            }
        }
    }

    @Unique
    private static void acp$rebuildScreen(Screen screen) {
        try {
            for (Class<?> c = screen.getClass(); c != null; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getParameterCount() == 0 && m.getName().equals("rebuildWidgets")) {
                        m.setAccessible(true);
                        m.invoke(screen);
                        return;
                    }
                }
            }
            screen.init(screen.width, screen.height);
        } catch (Throwable ignored) {
        }
    }

    @Unique
    private static boolean acp$isEasBroadcaster(Screen screen) {
        if (screen == null) return false;
        if (screen instanceof EasBroadcasterScreen) return true;
        String cls = screen.getClass().getName().toLowerCase();
        if (cls.contains("easbroadcaster") || cls.contains("broadcasterscreen")) {
            return true;
        }
        Component title = screen.getTitle();
        return title != null && "EAS Broadcaster".equalsIgnoreCase(title.getString().trim());
    }

    @Unique
    private static void acp$enforceSettingsOnlyAndSetupPanel(Minecraft client, Screen screen) {
        acp$setField(screen, "sendTab", false);

        BlockPos resolved = acp$resolveBroadcasterPos(screen);
        if (!resolved.equals(BlockPos.ZERO)) {
            if (!resolved.equals(acp$broadcasterPos)) {
                acp$broadcasterPos = resolved;
                acp$requestedThisOpen = false;
                acp$synced = false;
            }
            if (!acp$requestedThisOpen) {
                acp$requestedThisOpen = true;
                ClientPlayNetworking.send(new RequestBroadcasterAwipsPayload(acp$broadcasterPos));
            }
        }

        List<AbstractWidget> buttons = Screens.getButtons(screen);

        int tabsY = acp$getField(screen, "tabsY", (screen.height / 2) - 82);
        int wfX = acp$getField(screen, "x", (screen.width / 2) - 130);
        boolean canEditBroadcaster = acp$canEditCurrentBroadcaster();

        buttons.removeIf(w -> {
            if (w == acp$broadcasterModeBtn || w == acp$editJurisBtn || w == acp$autoWarnBtn
                    || w == acp$drawerToggleBtn || acp$terminalWidgets.contains(w)) {
                return false;
            }
            if (w instanceof net.minecraft.client.gui.components.EditBox && w.getY() < tabsY + 55) {
                return true;
            }
            String txt = w.getMessage().getString().trim();
            return txt.equalsIgnoreCase("Send alert")
                    || txt.startsWith("Alerts:")
                    || txt.startsWith("List:");
        });

        try {
            for (Class<?> c = screen.getClass(); c != null && c != Screen.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    f.setAccessible(true);
                    Object val = f.get(screen);
                    if (val instanceof net.minecraft.client.gui.components.EditBox box) {
                        if (box.getY() < tabsY + 55) {
                            box.visible = false;
                            box.active = false;
                            box.setFocused(false);
                        } else {
                            box.active = canEditBroadcaster;
                            if (!canEditBroadcaster) {
                                box.setFocused(false);
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        for (AbstractWidget w : buttons) {
            if (w == acp$broadcasterModeBtn || w == acp$editJurisBtn || w == acp$autoWarnBtn
                    || w == acp$drawerToggleBtn || acp$terminalWidgets.contains(w)) {
                continue;
            }
            String txt = w.getMessage().getString().trim();
            if (txt.equalsIgnoreCase("Settings") && (tabsY < 0 || Math.abs(w.getY() - tabsY) <= 4)) {
                w.setX(wfX);
                w.setWidth(260);
                w.active = false;
            } else if (!txt.equalsIgnoreCase("Done") && !txt.equalsIgnoreCase("Close")) {
                w.active = canEditBroadcaster;
            }
        }

        int modeBtnY = Math.max(0, tabsY) + 28;
        if (acp$broadcasterModeBtn == null || !buttons.contains(acp$broadcasterModeBtn)) {
            acp$broadcasterModeBtn = Button.builder(Component.literal(acp$getBroadcasterModeLabel()), b -> {
                if (!acp$canToggleSpc) return;
                acp$spcMode = !acp$spcMode;
                b.setMessage(Component.literal(acp$getBroadcasterModeLabel()));
                acp$rebuildTerminalWidgets(screen);
                if (!acp$broadcasterPos.equals(BlockPos.ZERO)) {
                    ClientPlayNetworking.send(new BroadcasterAwipsActionPayload(
                            acp$broadcasterPos,
                            3,
                            -1,
                            acp$jurisName,
                            acp$selectedCountyIds,
                            acp$autoWarnGenMode
                    ));
                }
            }).bounds(wfX, modeBtnY, 260, 20).build();
            acp$broadcasterModeBtn.active = acp$canToggleSpc;
            buttons.add(acp$broadcasterModeBtn);
        } else {
            acp$broadcasterModeBtn.setPosition(wfX, modeBtnY);
            acp$broadcasterModeBtn.setWidth(260);
            acp$broadcasterModeBtn.setMessage(Component.literal(acp$getBroadcasterModeLabel()));
            acp$broadcasterModeBtn.visible = true;
            acp$broadcasterModeBtn.active = acp$canToggleSpc;
        }

        int[] bounds = acp$computePanelBounds(screen);
        int panelX = bounds[0];
        int panelY = bounds[1];
        int panelW = bounds[2];
        boolean compactDrawer = bounds[4] == 1;
        boolean showPanelBody = !compactDrawer || acp$drawerExpanded;

        boolean blockUnderlyingControls = compactDrawer && acp$drawerExpanded;
        if (acp$broadcasterModeBtn != null) {
            acp$broadcasterModeBtn.visible = !blockUnderlyingControls;
            acp$broadcasterModeBtn.active = !blockUnderlyingControls && acp$canToggleSpc;
        }

        for (AbstractWidget w : buttons) {
            if (w == acp$broadcasterModeBtn || w == acp$editJurisBtn || w == acp$autoWarnBtn
                    || w == acp$drawerToggleBtn || acp$terminalWidgets.contains(w)) {
                continue;
            }
            String txt = w.getMessage().getString().trim();
            if (txt.equalsIgnoreCase("Done") || txt.equalsIgnoreCase("Close")) {
                continue;
            }
            if (blockUnderlyingControls) {
                w.visible = false;
                w.active = false;
            } else {
                w.visible = true;
                if (!txt.equalsIgnoreCase("Settings")) {
                    w.active = canEditBroadcaster;
                }
            }
        }

        if (acp$drawerToggleBtn == null || !buttons.contains(acp$drawerToggleBtn)) {
            acp$drawerToggleBtn = Button.builder(Component.literal("AWIPS \u25B8"), b -> {
                acp$drawerExpanded = !acp$drawerExpanded;
                acp$rebuildTerminalWidgets(screen);
            }).bounds(4, 4, 58, 16).build();
            buttons.add(acp$drawerToggleBtn);
        }
        acp$drawerToggleBtn.visible = compactDrawer;
        acp$drawerToggleBtn.active = compactDrawer;
        acp$drawerToggleBtn.setPosition(4, 4);
        acp$drawerToggleBtn.setWidth(acp$drawerExpanded ? 66 : 58);
        acp$drawerToggleBtn.setMessage(Component.literal(acp$drawerExpanded ? "AWIPS \u25C2" : "AWIPS \u25B8"));

        int btnW = panelW - 12;
        if (acp$editJurisBtn == null || !buttons.contains(acp$editJurisBtn)) {
            acp$editJurisBtn = Button.builder(Component.literal("Edit Jurisdiction Map"), b -> {
                if (!acp$spcMode && acp$canEditCurrentBroadcaster() && !acp$broadcasterPos.equals(BlockPos.ZERO)) {
                    client.setScreen(new JurisdictionMapScreen(
                            screen,
                            acp$broadcasterPos,
                            acp$jurisName,
                            acp$selectedCountyIds,
                            acp$autoWarnGenMode
                    ));
                }
            }).bounds(panelX + 6, panelY + 40, btnW, 18).build();
            buttons.add(acp$editJurisBtn);
        }
        acp$editJurisBtn.setPosition(panelX + 6, panelY + 40);
        acp$editJurisBtn.setWidth(btnW);
        acp$editJurisBtn.setMessage(Component.literal(panelW < 145 ? "Edit Juris." : "Edit Jurisdiction Map"));
        acp$editJurisBtn.visible = showPanelBody && !acp$spcMode;
        acp$editJurisBtn.active = showPanelBody && !acp$spcMode && canEditBroadcaster;

        int autoWarnY = acp$spcMode ? (panelY + 40) : (panelY + 61);
        if (acp$autoWarnBtn == null || !buttons.contains(acp$autoWarnBtn)) {
            acp$autoWarnBtn = Button.builder(Component.literal(acp$getAutoWarnLabel(panelW)), b -> {
                if (!acp$canEditCurrentBroadcaster()) return;
                acp$autoWarnGenMode = (acp$autoWarnGenMode + 1) % 3;
                b.setMessage(Component.literal(acp$getAutoWarnLabel(panelW)));
                if (!acp$broadcasterPos.equals(BlockPos.ZERO)) {
                    ClientPlayNetworking.send(new BroadcasterAwipsActionPayload(
                            acp$broadcasterPos,
                            0,
                            -1,
                            acp$jurisName,
                            acp$selectedCountyIds,
                            acp$autoWarnGenMode
                    ));
                }
            }).bounds(panelX + 6, autoWarnY, btnW, 18).build();
            acp$autoWarnBtn.active = showPanelBody && canEditBroadcaster;
            buttons.add(acp$autoWarnBtn);
        } else {
            acp$autoWarnBtn.setPosition(panelX + 6, autoWarnY);
            acp$autoWarnBtn.setWidth(btnW);
            acp$autoWarnBtn.setMessage(Component.literal(acp$getAutoWarnLabel(panelW)));
            acp$autoWarnBtn.visible = showPanelBody;
            acp$autoWarnBtn.active = showPanelBody && canEditBroadcaster;
        }

        for (AbstractWidget tw : acp$terminalWidgets) {
            tw.visible = showPanelBody;
            tw.active = showPanelBody && canEditBroadcaster;
        }

        boolean missingTerminalWidget = false;
        for (AbstractWidget tw : acp$terminalWidgets) {
            if (!buttons.contains(tw)) {
                missingTerminalWidget = true;
                break;
            }
        }
        if (missingTerminalWidget || (acp$terminalWidgets.isEmpty() && !acp$terminals.isEmpty())) {
            acp$rebuildTerminalWidgets(screen);
        }
    }

    @Unique
    private static void acp$onRender(Screen screen, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;

        int[] bounds = acp$computePanelBounds(screen);
        int panelX = bounds[0];
        int panelY = bounds[1];
        int panelW = bounds[2];
        int panelH = bounds[3];
        boolean compactDrawer = bounds[4] == 1;

        if (compactDrawer && !acp$drawerExpanded) {
            if (acp$broadcasterModeBtn != null && acp$broadcasterModeBtn.visible) {
                acp$broadcasterModeBtn.render(g, mouseX, mouseY, partialTick);
            }
            if (acp$drawerToggleBtn != null && acp$drawerToggleBtn.visible) {
                acp$drawerToggleBtn.render(g, mouseX, mouseY, partialTick);
            }
            return;
        }

        if (compactDrawer) {
            g.fill(0, 0, screen.width, screen.height, 0xA0000000);
        }
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xFF161B22);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFF4B5563);
        g.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + 3, 0xFF38B6FF);

        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF0161B22);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFF4B5563);
        g.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + 3, 0xFF38B6FF);

        g.drawString(font, "AWIPS / CAVE Link", panelX + 6, panelY + 7, 0xFF58C4FF, true);

        String officeLine = acp$spcMode ? "SPC" : acp$jurisName;
        if (font.width(officeLine) > panelW - 12) {
            officeLine = font.plainSubstrByWidth(officeLine, panelW - 18) + "...";
        }
        g.drawString(font, officeLine, panelX + 6, panelY + 18, 0xFFFFFFFF, true);

        String countySummary = acp$spcMode
                ? "Jurisdiction: Global"
                : ("Juris: " + acp$selectedCountyIds.size()
                   + (acp$selectedCountyIds.size() == 1 ? " county" : " counties"));
        g.drawString(font, countySummary, panelX + 6, panelY + 29, 0xFFD0D7DE, true);

        int dividerY = acp$spcMode ? (panelY + 62) : (panelY + 83);
        int listTitleY = acp$spcMode ? (panelY + 67) : (panelY + 88);
        int listStartY = acp$spcMode ? (panelY + 79) : (panelY + 100);

        g.fill(panelX + 5, dividerY, panelX + panelW - 5, dividerY + 1, 0xFF3B4450);
        g.drawString(font, "Bound Laptops (" + acp$terminals.size() + ")", panelX + 6, listTitleY, 0xFFE6EDF3, true);

        if (!(compactDrawer && acp$drawerExpanded)
                && acp$broadcasterModeBtn != null
                && acp$broadcasterModeBtn.visible) {
            acp$broadcasterModeBtn.render(g, mouseX, mouseY, partialTick);
        } else {
            int maxRows = Math.min(3, acp$terminals.size());
            int nameMaxW = Math.max(36, panelW - 68);
            for (int i = 0; i < maxRows; i++) {
                BroadcasterAwipsData.BoundTerminal t = acp$terminals.get(i);
                int rowY = listStartY + i * 18;
                String pName = font.plainSubstrByWidth(t.playerName(), nameMaxW);
                g.drawString(font, pName, panelX + 6, rowY + 4, 0xFFFFFFFF, true);
            }
        }

        if (acp$broadcasterModeBtn != null && acp$broadcasterModeBtn.visible) {
            acp$broadcasterModeBtn.render(g, mouseX, mouseY, partialTick);
        }
        if (acp$drawerToggleBtn != null && acp$drawerToggleBtn.visible) {
            acp$drawerToggleBtn.render(g, mouseX, mouseY, partialTick);
        }
        if (acp$editJurisBtn != null && acp$editJurisBtn.visible) {
            acp$editJurisBtn.render(g, mouseX, mouseY, partialTick);
        }
        if (acp$autoWarnBtn != null && acp$autoWarnBtn.visible) {
            acp$autoWarnBtn.render(g, mouseX, mouseY, partialTick);
        }
        for (AbstractWidget tw : acp$terminalWidgets) {
            if (tw.visible) {
                tw.render(g, mouseX, mouseY, partialTick);
            }
        }
    }

    @Unique
    private static boolean acp$canEditCurrentBroadcaster() {
        if (acp$spcMode) {
            return acp$canToggleSpc;
        }
        return acp$wfoLevel >= BroadcasterAwipsData.WFO_LEVEL_MANAGER;
    }

    @Unique
    private static String acp$getBroadcasterModeLabel() {
        return acp$spcMode ? "Broadcaster: SPC" : "Broadcaster: WFO";
    }

    @Unique
    private static String acp$getAutoWarnLabel(int panelW) {
        String label = BroadcasterAwipsData.getAutoWarnModeLabel(acp$autoWarnGenMode);
        if (panelW < 145 && label.startsWith("Auto-WarnGen: ")) {
            return "AutoWarn: " + label.substring("Auto-WarnGen: ".length());
        }
        return label;
    }

    @Unique
    private static void acp$rebuildTerminalWidgets(Screen screen) {
        List<AbstractWidget> buttons = Screens.getButtons(screen);
        buttons.removeAll(acp$terminalWidgets);
        acp$terminalWidgets.clear();

        int[] bounds = acp$computePanelBounds(screen);
        int panelX = bounds[0];
        int panelY = bounds[1];
        int panelW = bounds[2];
        boolean compactDrawer = bounds[4] == 1;
        boolean showPanelBody = !compactDrawer || acp$drawerExpanded;
        boolean canEditBroadcaster = acp$canEditCurrentBroadcaster();
        int listStartY = acp$spcMode ? (panelY + 78) : (panelY + 99);

        int maxRows = Math.min(3, acp$terminals.size());
        for (int i = 0; i < maxRows; i++) {
            final int idx = i;
            BroadcasterAwipsData.BoundTerminal t = acp$terminals.get(i);
            int rowY = listStartY + i * 18;

            Button warnToggle = Button.builder(Component.literal(t.modeLabel(acp$spcMode)), b -> {
                if (!acp$canEditCurrentBroadcaster()) return;
                BlockPos targetPos = acp$resolveBroadcasterPos(screen);
                if (targetPos.equals(BlockPos.ZERO)) {
                    targetPos = BroadcasterAwipsClientNetwork.getBoundBroadcasterPos();
                }
                if (!targetPos.equals(BlockPos.ZERO) && idx < acp$terminals.size()) {
                    BroadcasterAwipsData.BoundTerminal cur = acp$terminals.get(idx);
                    int activeMode = acp$spcMode ? BroadcasterAwipsData.MODE_SPC : BroadcasterAwipsData.MODE_WARN;
                    int nextMode = (cur.permissionMode() == BroadcasterAwipsData.MODE_VIEW)
                            ? activeMode
                            : BroadcasterAwipsData.MODE_VIEW;
                    BroadcasterAwipsData.BoundTerminal updated = new BroadcasterAwipsData.BoundTerminal(
                            cur.playerUuid(), cur.playerName(), cur.laptopPos(), nextMode, cur.receiveLiveRadar()
                    );
                    acp$terminals.set(idx, updated);
                    b.setMessage(Component.literal(updated.modeLabel(acp$spcMode)));

                    ClientPlayNetworking.send(new BroadcasterAwipsActionPayload(
                            targetPos,
                            1,
                            idx,
                            acp$jurisName,
                            acp$selectedCountyIds,
                            acp$autoWarnGenMode
                    ));
                }
            }).bounds(panelX + panelW - 60, rowY, 32, 16).build();

            Button unbindBtn = Button.builder(Component.literal("X"), b -> {
                if (!acp$canEditCurrentBroadcaster()) return;
                BlockPos targetPos = acp$resolveBroadcasterPos(screen);
                if (targetPos.equals(BlockPos.ZERO)) {
                    targetPos = BroadcasterAwipsClientNetwork.getBoundBroadcasterPos();
                }
                if (!targetPos.equals(BlockPos.ZERO) && idx < acp$terminals.size()) {
                    acp$terminals.remove(idx);
                    acp$rebuildTerminalWidgets(screen);

                    ClientPlayNetworking.send(new BroadcasterAwipsActionPayload(
                            targetPos,
                            2,
                            idx,
                            acp$jurisName,
                            acp$selectedCountyIds,
                            acp$autoWarnGenMode
                    ));
                }
            }).bounds(panelX + panelW - 26, rowY, 20, 16).build();

            warnToggle.visible = showPanelBody;
            warnToggle.active = showPanelBody && canEditBroadcaster;
            unbindBtn.visible = showPanelBody;
            unbindBtn.active = showPanelBody && canEditBroadcaster;

            acp$terminalWidgets.add(warnToggle);
            acp$terminalWidgets.add(unbindBtn);
            buttons.add(warnToggle);
            buttons.add(unbindBtn);
        }
    }

    @Unique
    private static BlockPos acp$resolveBroadcasterPos(Screen screen) {
        try {
            for (Class<?> c = screen.getClass(); c != null && c != Screen.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    f.setAccessible(true);
                    Object val = f.get(screen);
                    if (val instanceof BlockPos pos && !pos.equals(BlockPos.ZERO)) {
                        return pos;
                    }
                    if (val != null) {
                        for (Method m : val.getClass().getMethods()) {
                            if (m.getParameterCount() == 0 && BlockPos.class.isAssignableFrom(m.getReturnType())) {
                                Object res = m.invoke(val);
                                if (res instanceof BlockPos pos && !pos.equals(BlockPos.ZERO)) {
                                    return pos;
                                }
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            return ((BlockHitResult) mc.hitResult).getBlockPos();
        }
        return acp$broadcasterPos;
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static <T> T acp$getField(Object target, String name, T fallback) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            Object val = f.get(target);
            return val != null ? (T) val : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    @Unique
    private static void acp$setField(Object target, String name, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Throwable ignored) {
        }
    }
}