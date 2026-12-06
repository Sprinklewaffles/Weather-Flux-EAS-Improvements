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
    @Unique private static String acp$jurisName = "Local NWS Office";
    @Unique private static List<String> acp$selectedCountyIds = new ArrayList<>();
    @Unique private static int acp$autoWarnGenMode = BroadcasterAwipsData.AUTO_WARN_ON;
    @Unique private static List<BroadcasterAwipsData.BoundTerminal> acp$terminals = new ArrayList<>();
    @Unique private static boolean acp$synced = false;
    @Unique private static boolean acp$requestedThisOpen = false;
    @Unique private static boolean acp$rebuilding = false;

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
                if (acp$autoWarnBtn != null) {
                    acp$autoWarnBtn.setMessage(Component.literal(acp$getAutoWarnLabel()));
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
    private static void acp$forceSettingsModeIfNeeded(Screen screen) {
        if (acp$rebuilding) return;

        boolean wasSendTab = acp$getField(screen, "sendTab", false);
        boolean hasAlertButton = false;
        for (AbstractWidget w : Screens.getButtons(screen)) {
            if (w == acp$broadcasterModeBtn || w == acp$editJurisBtn || w == acp$autoWarnBtn || acp$terminalWidgets.contains(w)) {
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
        buttons.removeIf(w -> {
            if (w == acp$broadcasterModeBtn || w == acp$editJurisBtn || w == acp$autoWarnBtn || acp$terminalWidgets.contains(w)) {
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
                    if (val instanceof net.minecraft.client.gui.components.EditBox box && box.getY() < tabsY + 55) {
                        box.visible = false;
                        box.active = false;
                        box.setFocused(false);
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        for (AbstractWidget w : buttons) {
            if (w == acp$broadcasterModeBtn || w == acp$editJurisBtn || w == acp$autoWarnBtn || acp$terminalWidgets.contains(w)) {
                continue;
            }
            String txt = w.getMessage().getString().trim();
            if (txt.equalsIgnoreCase("Settings") && (tabsY < 0 || Math.abs(w.getY() - tabsY) <= 4)) {
                w.setX(wfX);
                w.setWidth(260);
                w.active = false;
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

        int panelW = 160;
        int panelX = Math.max(6, (screen.width / 2) - 165 - panelW);
        int panelY = Math.max(24, (screen.height / 2) - 82);

        if (acp$editJurisBtn == null || !buttons.contains(acp$editJurisBtn)) {
            acp$editJurisBtn = Button.builder(Component.literal("Edit Jurisdiction Map"), b -> {
                if (!acp$spcMode && !acp$broadcasterPos.equals(BlockPos.ZERO)) {
                    client.setScreen(new JurisdictionMapScreen(
                            screen,
                            acp$broadcasterPos,
                            acp$jurisName,
                            acp$selectedCountyIds,
                            acp$autoWarnGenMode
                    ));
                }
            }).bounds(panelX + 8, panelY + 42, panelW - 16, 18).build();
            buttons.add(acp$editJurisBtn);
        }
        acp$editJurisBtn.setPosition(panelX + 8, panelY + 42);
        acp$editJurisBtn.visible = !acp$spcMode;
        acp$editJurisBtn.active = !acp$spcMode;

        int autoWarnY = acp$spcMode ? (panelY + 42) : (panelY + 64);
        if (acp$autoWarnBtn == null || !buttons.contains(acp$autoWarnBtn)) {
            acp$autoWarnBtn = Button.builder(Component.literal(acp$getAutoWarnLabel()), b -> {
                acp$autoWarnGenMode = (acp$autoWarnGenMode + 1) % 3;
                b.setMessage(Component.literal(acp$getAutoWarnLabel()));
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
            }).bounds(panelX + 8, autoWarnY, panelW - 16, 18).build();
            buttons.add(acp$autoWarnBtn);
        } else {
            acp$autoWarnBtn.setPosition(panelX + 8, autoWarnY);
            acp$autoWarnBtn.setMessage(Component.literal(acp$getAutoWarnLabel()));
            acp$autoWarnBtn.visible = !acp$spcMode;
            acp$autoWarnBtn.active = !acp$spcMode;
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

        int panelW = 160;
        int panelH = 166;
        int panelX = Math.max(6, (screen.width / 2) - 165 - panelW);
        int panelY = Math.max(24, (screen.height / 2) - 82);

        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xFF161B22);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFF4B5563);
        g.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + 3, 0xFF38B6FF);

        g.drawString(font, "AWIPS / CAVE Link", panelX + 8, panelY + 8, 0xFF58C4FF, true);

        String officeLine = acp$spcMode ? "SPC" : acp$jurisName;
        if (font.width(officeLine) > panelW - 16) {
            officeLine = font.plainSubstrByWidth(officeLine, panelW - 22) + "...";
        }
        g.drawString(font, officeLine, panelX + 8, panelY + 20, 0xFFFFFFFF, true);

        String countySummary = acp$spcMode
                ? "Jurisdiction: Global"
                : ("Jurisdiction: " + acp$selectedCountyIds.size()
                   + (acp$selectedCountyIds.size() == 1 ? " county" : " counties"));
        g.drawString(font, countySummary, panelX + 8, panelY + 31, 0xFFD0D7DE, true);

        int dividerY = acp$spcMode ? (panelY + 46) : (panelY + 87);
        int listTitleY = acp$spcMode ? (panelY + 51) : (panelY + 92);
        int listStartY = acp$spcMode ? (panelY + 64) : (panelY + 105);

        g.fill(panelX + 6, dividerY, panelX + panelW - 6, dividerY + 1, 0xFF3B4450);
        g.drawString(font, "Bound Laptops (" + acp$terminals.size() + ")", panelX + 8, listTitleY, 0xFFE6EDF3, true);

        if (acp$terminals.isEmpty()) {
            g.drawString(font, acp$synced ? "None bound" : "Syncing...", panelX + 8, listStartY + 1, 0xFF9CA3AF, true);
        } else {
            int maxRows = Math.min(3, acp$terminals.size());
            for (int i = 0; i < maxRows; i++) {
                BroadcasterAwipsData.BoundTerminal t = acp$terminals.get(i);
                int rowY = listStartY + i * 19;
                String pName = font.plainSubstrByWidth(t.playerName(), 70);
                g.drawString(font, pName, panelX + 8, rowY + 4, 0xFFFFFFFF, true);
            }
        }

        if (acp$broadcasterModeBtn != null && acp$broadcasterModeBtn.visible) {
            acp$broadcasterModeBtn.render(g, mouseX, mouseY, partialTick);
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
    private static String acp$getBroadcasterModeLabel() {
        return acp$spcMode ? "Broadcaster: SPC" : "Broadcaster: WFO";
    }

    @Unique
    private static String acp$getAutoWarnLabel() {
        return BroadcasterAwipsData.getAutoWarnModeLabel(acp$autoWarnGenMode);
    }

    @Unique
    private static void acp$rebuildTerminalWidgets(Screen screen) {
        List<AbstractWidget> buttons = Screens.getButtons(screen);
        buttons.removeAll(acp$terminalWidgets);
        acp$terminalWidgets.clear();

        int panelW = 160;
        int panelX = Math.max(6, (screen.width / 2) - 165 - panelW);
        int panelY = Math.max(24, (screen.height / 2) - 82);
        int listStartY = acp$spcMode ? (panelY + 63) : (panelY + 104);

        int maxRows = Math.min(3, acp$terminals.size());
        for (int i = 0; i < maxRows; i++) {
            final int idx = i;
            BroadcasterAwipsData.BoundTerminal t = acp$terminals.get(i);
            int rowY = listStartY + i * 19;

            Button warnToggle = Button.builder(Component.literal(t.modeLabel(acp$spcMode)), b -> {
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
            }).bounds(panelX + panelW - 70, rowY, 35, 16).build();

            Button unbindBtn = Button.builder(Component.literal("X"), b -> {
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
            }).bounds(panelX + panelW - 32, rowY, 24, 16).build();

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