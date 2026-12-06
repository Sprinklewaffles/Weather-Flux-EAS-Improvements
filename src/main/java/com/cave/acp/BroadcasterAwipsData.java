package com.cave.acp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BroadcasterAwipsData {

    public record BoundTerminal(
            UUID playerUuid,
            String playerName,
            BlockPos laptopPos,
            boolean canIssueWarnings,
            boolean receiveLiveRadar
    ) {}

    public static final class BroadcasterConfig {
        public String jurisName = "Local NWS Office";
        public final Set<String> selectedCountyIds = new LinkedHashSet<>();
        public boolean autoWarnGen = true;
        public final List<BoundTerminal> terminals = new ArrayList<>();
    }

    private static final class PersistedTerminal {
        String playerUuid;
        String playerName;
        Integer laptopX, laptopY, laptopZ;
        boolean canIssueWarnings;
        boolean receiveLiveRadar;
    }

    private static final class PersistedConfig {
        int x, y, z;
        String jurisName;
        List<String> selectedCountyIds;
        boolean autoWarnGen;
        List<PersistedTerminal> terminals;
    }

    private static final class PersistedRoot {
        List<PersistedConfig> configs = new ArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path SAVE_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("awipscaveplugin_broadcasters.json");

    private static final Map<BlockPos, BroadcasterConfig> CONFIGS = new HashMap<>();
    private static boolean loaded = false;

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        CONFIGS.clear();
        if (!Files.exists(SAVE_PATH)) return;

        try (Reader reader = Files.newBufferedReader(SAVE_PATH)) {
            PersistedRoot root = GSON.fromJson(reader, PersistedRoot.class);
            if (root == null || root.configs == null) return;
            for (PersistedConfig pc : root.configs) {
                BlockPos pos = new BlockPos(pc.x, pc.y, pc.z);
                BroadcasterConfig cfg = new BroadcasterConfig();
                cfg.jurisName = (pc.jurisName == null || pc.jurisName.isBlank()) ? "Local NWS Office" : pc.jurisName;
                if (pc.selectedCountyIds != null) {
                    cfg.selectedCountyIds.addAll(pc.selectedCountyIds);
                }
                cfg.autoWarnGen = pc.autoWarnGen;
                if (pc.terminals != null) {
                    for (PersistedTerminal pt : pc.terminals) {
                        try {
                            UUID uuid = UUID.fromString(pt.playerUuid);
                            BlockPos lapPos = (pt.laptopX != null && pt.laptopY != null && pt.laptopZ != null)
                                    ? new BlockPos(pt.laptopX, pt.laptopY, pt.laptopZ)
                                    : null;
                            cfg.terminals.add(new BoundTerminal(
                                    uuid,
                                    pt.playerName != null ? pt.playerName : "Player",
                                    lapPos,
                                    pt.canIssueWarnings,
                                    pt.receiveLiveRadar
                            ));
                        } catch (Exception ignored) {
                        }
                    }
                }
                CONFIGS.put(pos, cfg);
            }
        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error("Failed to load broadcaster AWIPS data", e);
        }
    }

    private static synchronized void save() {
        try {
            Files.createDirectories(SAVE_PATH.getParent());
            PersistedRoot root = new PersistedRoot();
            for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
                BlockPos pos = entry.getKey();
                BroadcasterConfig cfg = entry.getValue();
                PersistedConfig pc = new PersistedConfig();
                pc.x = pos.getX();
                pc.y = pos.getY();
                pc.z = pos.getZ();
                pc.jurisName = cfg.jurisName;
                pc.selectedCountyIds = new ArrayList<>(cfg.selectedCountyIds);
                pc.autoWarnGen = cfg.autoWarnGen;
                pc.terminals = new ArrayList<>();
                for (BoundTerminal t : cfg.terminals) {
                    PersistedTerminal pt = new PersistedTerminal();
                    pt.playerUuid = t.playerUuid().toString();
                    pt.playerName = t.playerName();
                    if (t.laptopPos() != null) {
                        pt.laptopX = t.laptopPos().getX();
                        pt.laptopY = t.laptopPos().getY();
                        pt.laptopZ = t.laptopPos().getZ();
                    }
                    pt.canIssueWarnings = t.canIssueWarnings();
                    pt.receiveLiveRadar = t.receiveLiveRadar();
                    pc.terminals.add(pt);
                }
                root.configs.add(pc);
            }
            try (Writer writer = Files.newBufferedWriter(SAVE_PATH)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error("Failed to save broadcaster AWIPS data", e);
        }
    }

    public static synchronized BroadcasterConfig getOrCreate(BlockPos pos) {
        ensureLoaded();
        return CONFIGS.computeIfAbsent(pos.immutable(), k -> new BroadcasterConfig());
    }

    public static synchronized void updateJurisSettings(
            BlockPos pos,
            String jurisName,
            List<String> countyIds,
            boolean autoWarnGen
    ) {
        BroadcasterConfig cfg = getOrCreate(pos);
        cfg.jurisName = (jurisName == null || jurisName.isBlank()) ? "Local NWS Office" : jurisName.trim();
        cfg.selectedCountyIds.clear();
        if (countyIds != null) {
            cfg.selectedCountyIds.addAll(countyIds);
        }
        cfg.autoWarnGen = autoWarnGen;
        save();
    }

    public static synchronized boolean isCountyInJurisdiction(BlockPos broadcasterPos, String countyId) {
        BroadcasterConfig cfg = CONFIGS.get(broadcasterPos);
        return cfg != null && cfg.selectedCountyIds.contains(countyId);
    }

    public static synchronized BlockPos findBoundBroadcasterForPlayer(UUID playerUuid) {
        ensureLoaded();
        if (playerUuid == null) return null;
        for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
            for (BoundTerminal t : entry.getValue().terminals) {
                if (t.playerUuid().equals(playerUuid)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    public static synchronized boolean canPlayerIssueWarnings(BlockPos broadcasterPos, UUID playerUuid) {
        ensureLoaded();
        if (broadcasterPos == null || playerUuid == null) return false;
        BroadcasterConfig cfg = CONFIGS.get(broadcasterPos);
        if (cfg == null) return false;
        for (BoundTerminal t : cfg.terminals) {
            if (t.playerUuid().equals(playerUuid)) {
                return t.canIssueWarnings();
            }
        }
        return false;
    }

    public static synchronized void bindPlayerTerminal(
            BlockPos broadcasterPos,
            UUID playerUuid,
            String playerName,
            BlockPos laptopPos
    ) {
        BroadcasterConfig cfg = getOrCreate(broadcasterPos);
        for (int i = 0; i < cfg.terminals.size(); i++) {
            BoundTerminal existing = cfg.terminals.get(i);
            if (existing.playerUuid().equals(playerUuid)) {
                cfg.terminals.set(i, new BoundTerminal(
                        playerUuid,
                        playerName,
                        laptopPos != null ? laptopPos.immutable() : existing.laptopPos(),
                        existing.canIssueWarnings(),
                        existing.receiveLiveRadar()
                ));
                save();
                return;
            }
        }
        cfg.terminals.add(new BoundTerminal(
                playerUuid,
                playerName,
                laptopPos != null ? laptopPos.immutable() : null,
                true,
                true
        ));
        save();
    }

    public static synchronized void markTerminalPickedUp(BlockPos broadcasterPos, BlockPos laptopPos) {
        if (broadcasterPos == null || laptopPos == null) return;
        BroadcasterConfig cfg = getOrCreate(broadcasterPos);

        for (int i = 0; i < cfg.terminals.size(); i++) {
            BoundTerminal existing = cfg.terminals.get(i);
            if (laptopPos.equals(existing.laptopPos())) {
                cfg.terminals.set(i, new BoundTerminal(
                        existing.playerUuid(),
                        existing.playerName(),
                        null,
                        existing.canIssueWarnings(),
                        existing.receiveLiveRadar()
                ));
            }
        }
        save();
    }

    public static synchronized void toggleTerminalWarnPermission(BlockPos broadcasterPos, int index) {
        BroadcasterConfig cfg = getOrCreate(broadcasterPos);
        if (index < 0 || index >= cfg.terminals.size()) return;
        BoundTerminal t = cfg.terminals.get(index);
        cfg.terminals.set(index, new BoundTerminal(
                t.playerUuid(),
                t.playerName(),
                t.laptopPos(),
                !t.canIssueWarnings(),
                t.receiveLiveRadar()
        ));
        save();
    }

    public static synchronized void unbindTerminal(ServerLevel level, BlockPos broadcasterPos, int index) {
        BroadcasterConfig cfg = getOrCreate(broadcasterPos);
        if (index < 0 || index >= cfg.terminals.size()) return;
        BoundTerminal removed = cfg.terminals.remove(index);
        save();

        if (level != null && level.getServer() != null) {
            ServerPlayer online = level.getServer().getPlayerList().getPlayer(removed.playerUuid());
            if (online != null) {
                for (int slot = 0; slot < online.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = online.getInventory().getItem(slot);
                    if (stack.is(AwipsCavePlugin.AWIPS_CAVE_LAPTOP_ITEM)) {
                        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
                        if (customData != null) {
                            CompoundTag tag = customData.copyTag();
                            if (tag.contains("BoundEasX")
                                    && tag.getIntOr("BoundEasX", Integer.MIN_VALUE) == broadcasterPos.getX()
                                    && tag.getIntOr("BoundEasY", Integer.MIN_VALUE) == broadcasterPos.getY()
                                    && tag.getIntOr("BoundEasZ", Integer.MIN_VALUE) == broadcasterPos.getZ()) {
                                tag.remove("BoundEasX");
                                tag.remove("BoundEasY");
                                tag.remove("BoundEasZ");
                                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                            }
                        }
                    }
                }
            }
        }
    }
}