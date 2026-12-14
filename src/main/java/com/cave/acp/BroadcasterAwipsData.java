package com.cave.acp;

import com.cave.acp.network.BroadcasterAwipsNetwork;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.weatherflux.block.EasBroadcasterBlockEntity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BroadcasterAwipsData {

    public static final int MODE_VIEW = 0;
    public static final int MODE_WARN = 1;
    public static final int MODE_SPC = 2;

    public static final int AUTO_WARN_ON = 0;
    public static final int AUTO_WARN_OFF_WHEN_OWNER = 1;
    public static final int AUTO_WARN_OFF = 2;

    public static final double SPC_WFO_PROXIMITY_BLOCKS = 48.0;

    private static final Pattern WFO_NAME_CODE_PATTERN =
            Pattern.compile("^(.*?)\\s*\\[K([A-Za-z]{3})\\]\\s*$");

    public record BoundTerminal(
            UUID playerUuid,
            String playerName,
            BlockPos laptopPos,
            int permissionMode,
            boolean receiveLiveRadar
    ) {
        public boolean canIssueWarnings() {
            return permissionMode == MODE_WARN;
        }

        public boolean canIssueWatches() {
            return permissionMode == MODE_SPC;
        }

        public String modeLabel(boolean isSpcBroadcaster) {
            if (isSpcBroadcaster) {
                return permissionMode == MODE_SPC ? "SPC" : "View";
            }
            return permissionMode == MODE_WARN ? "Warn" : "View";
        }
    }

    public static final class BroadcasterConfig {
        public boolean spcMode = false;
        public String jurisName = "Local NWS Office";
        public final Set<String> selectedCountyIds = new LinkedHashSet<>();
        public int autoWarnGenMode = AUTO_WARN_ON;
        public final List<BoundTerminal> terminals = new ArrayList<>();
    }

    public enum SpcToggleResult {
        ENABLED,
        DISABLED,
        FAILED_ALREADY_EXISTS,
        FAILED_NO_NEARBY_WFO
    }

    private static final class PersistedTerminal {
        String playerUuid;
        String playerName;
        Integer laptopX, laptopY, laptopZ;
        Integer permissionMode;
        boolean canIssueWarnings;
        boolean receiveLiveRadar;
    }

    private static final class PersistedConfig {
        int x, y, z;
        boolean spcMode;
        String jurisName;
        List<String> selectedCountyIds;
        Integer autoWarnGenMode;
        Boolean autoWarnGen;
        List<PersistedTerminal> terminals;
    }

    private static final class PersistedRoot {
        List<String> spcRoleUuids = new ArrayList<>();
        Map<String, Integer> wfoLevels = new HashMap<>();
        List<PersistedConfig> configs = new ArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<BlockPos, BroadcasterConfig> CONFIGS = new HashMap<>();
    private static final Set<UUID> SPC_ROLE_PLAYERS = new LinkedHashSet<>();
    private static final Map<UUID, Integer> WFO_ROLE_LEVELS = new HashMap<>();
    public static final int WFO_LEVEL_NONE = 0;
    public static final int WFO_LEVEL_WARN = 1;
    public static final int WFO_LEVEL_CUSTOM_SPS = 2;
    public static final int WFO_LEVEL_MANAGER = 3;
    private static boolean loaded = false;
    private static Path activeWorldDir = null;

    public static synchronized void bindServer(MinecraftServer server) {
        CONFIGS.clear();
        SPC_ROLE_PLAYERS.clear();
        loaded = false;
        activeWorldDir = server != null
                ? server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("awipscaveplugin")
                : null;
        ensureLoaded();
    }

    public static synchronized void unbindServer() {
        if (loaded && activeWorldDir != null) {
            save();
        }
        CONFIGS.clear();
        SPC_ROLE_PLAYERS.clear();
        loaded = false;
        activeWorldDir = null;
    }

    private static Path getSavePath() {
        if (activeWorldDir != null) {
            return activeWorldDir.resolve("broadcasters.json");
        }
        return FabricLoader.getInstance()
                .getConfigDir()
                .resolve("awipscaveplugin_broadcasters.json");
    }

    public static int clampAutoWarnMode(int mode) {
        if (mode < AUTO_WARN_ON || mode > AUTO_WARN_OFF) {
            return AUTO_WARN_ON;
        }
        return mode;
    }

    public static String getAutoWarnModeLabel(int mode) {
        return switch (clampAutoWarnMode(mode)) {
            case AUTO_WARN_OFF_WHEN_OWNER -> "Auto-WarnGen: OFF (Bound)";
            case AUTO_WARN_OFF -> "Auto-WarnGen: OFF";
            default -> "Auto-WarnGen: ON";
        };
    }

    public static String extractBaseJurisName(String rawName) {
        if (rawName == null || rawName.isBlank()) return "Local NWS Office";
        Matcher m = WFO_NAME_CODE_PATTERN.matcher(rawName.trim());
        if (m.matches()) {
            String base = m.group(1).trim();
            return base.isEmpty() ? "Local NWS Office" : base;
        }
        return rawName.trim();
    }

    public static String extractWfoCode(String rawName) {
        if (rawName == null || rawName.isBlank()) return "";
        Matcher m = WFO_NAME_CODE_PATTERN.matcher(rawName.trim());
        if (m.matches()) {
            return m.group(2).toUpperCase(Locale.ROOT);
        }
        return "";
    }

    private static void setBroadcasterEntityName(ServerLevel level, BlockPos pos, String newName) {
        if (level == null || pos == null || newName == null) return;
        if ((Object) level.getBlockEntity(pos) instanceof EasBroadcasterBlockEntity be) {
            try {
                Field nameField = EasBroadcasterBlockEntity.class.getDeclaredField("name");
                nameField.setAccessible(true);
                nameField.set(be, newName);
                be.setChanged();
                level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), 3);
            } catch (Exception e) {
                AwipsCavePlugin.LOGGER.debug("Could not update EasBroadcasterBlockEntity name via reflection", e);
            }
        }
    }

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        CONFIGS.clear();
        SPC_ROLE_PLAYERS.clear();
        Path savePath = getSavePath();
        if (!Files.exists(savePath)) return;

        try (Reader reader = Files.newBufferedReader(savePath)) {
            PersistedRoot root = GSON.fromJson(reader, PersistedRoot.class);
            if (root == null) return;
            if (root.spcRoleUuids != null) {
                for (String rawUuid : root.spcRoleUuids) {
                    try {
                        SPC_ROLE_PLAYERS.add(UUID.fromString(rawUuid));
                    } catch (Exception ignored) {
                    }
                }
            }
            if (root.wfoLevels != null) {
                for (Map.Entry<String, Integer> e : root.wfoLevels.entrySet()) {
                    try {
                        UUID u = UUID.fromString(e.getKey());
                        int lvl = Math.clamp(e.getValue() != null ? e.getValue() : 0, 0, 3);
                        if (lvl > 0) {
                            WFO_ROLE_LEVELS.put(u, lvl);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            if (root.configs == null) return;
            boolean alreadyHasSpc = false;
            for (PersistedConfig pc : root.configs) {
                BlockPos pos = new BlockPos(pc.x, pc.y, pc.z);
                BroadcasterConfig cfg = new BroadcasterConfig();
                if (pc.spcMode && !alreadyHasSpc) {
                    cfg.spcMode = true;
                    alreadyHasSpc = true;
                } else {
                    cfg.spcMode = false;
                }
                cfg.jurisName = (pc.jurisName == null || pc.jurisName.isBlank()) ? "Local NWS Office" : pc.jurisName;
                if (pc.selectedCountyIds != null) {
                    cfg.selectedCountyIds.addAll(pc.selectedCountyIds);
                }
                if (pc.autoWarnGenMode != null) {
                    cfg.autoWarnGenMode = clampAutoWarnMode(pc.autoWarnGenMode);
                } else if (pc.autoWarnGen != null) {
                    cfg.autoWarnGenMode = pc.autoWarnGen ? AUTO_WARN_ON : AUTO_WARN_OFF;
                } else {
                    cfg.autoWarnGenMode = AUTO_WARN_ON;
                }
                if (pc.terminals != null) {
                    for (PersistedTerminal pt : pc.terminals) {
                        try {
                            UUID uuid = UUID.fromString(pt.playerUuid);
                            BlockPos lapPos = (pt.laptopX != null && pt.laptopY != null && pt.laptopZ != null)
                                    ? new BlockPos(pt.laptopX, pt.laptopY, pt.laptopZ)
                                    : null;
                            int defaultActiveMode = cfg.spcMode ? MODE_SPC : MODE_WARN;
                            int mode;
                            if (pt.permissionMode != null) {
                                mode = (pt.permissionMode == MODE_VIEW) ? MODE_VIEW : defaultActiveMode;
                            } else {
                                mode = pt.canIssueWarnings ? defaultActiveMode : MODE_VIEW;
                            }
                            cfg.terminals.add(new BoundTerminal(
                                    uuid,
                                    pt.playerName != null ? pt.playerName : "Player",
                                    lapPos,
                                    mode,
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
            Path savePath = getSavePath();
            Files.createDirectories(savePath.getParent());
            PersistedRoot root = new PersistedRoot();
            for (UUID uuid : SPC_ROLE_PLAYERS) {
                root.spcRoleUuids.add(uuid.toString());
            }
            for (Map.Entry<UUID, Integer> entry : WFO_ROLE_LEVELS.entrySet()) {
                if (entry.getValue() != null && entry.getValue() > 0) {
                    root.wfoLevels.put(entry.getKey().toString(), entry.getValue());
                }
            }
            for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
                BlockPos pos = entry.getKey();
                BroadcasterConfig cfg = entry.getValue();
                PersistedConfig pc = new PersistedConfig();
                pc.x = pos.getX();
                pc.y = pos.getY();
                pc.z = pos.getZ();
                pc.spcMode = cfg.spcMode;
                pc.jurisName = cfg.jurisName;
                pc.selectedCountyIds = new ArrayList<>(cfg.selectedCountyIds);
                pc.autoWarnGenMode = cfg.autoWarnGenMode;
                pc.autoWarnGen = (cfg.autoWarnGenMode == AUTO_WARN_ON);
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
                    pt.permissionMode = t.permissionMode();
                    pt.canIssueWarnings = t.permissionMode() != MODE_VIEW;
                    pt.receiveLiveRadar = t.receiveLiveRadar();
                    pc.terminals.add(pt);
                }
                root.configs.add(pc);
            }
            try (Writer writer = Files.newBufferedWriter(savePath)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error("Failed to save broadcaster AWIPS data", e);
        }
    }

    public static synchronized Map<String, String> getClaimedCountiesExcluding(BlockPos excludePos) {
        ensureLoaded();
        Map<String, String> claimed = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
            if (excludePos != null && entry.getKey().equals(excludePos)) continue;
            BroadcasterConfig cfg = entry.getValue();
            if (cfg.spcMode) continue;
            String ownerLabel = (cfg.jurisName == null || cfg.jurisName.isBlank()) ? "Another WFO" : cfg.jurisName;
            for (String countyId : cfg.selectedCountyIds) {
                claimed.putIfAbsent(countyId, ownerLabel);
            }
        }
        return claimed;
    }

    public static synchronized List<String> getTakenWfoBaseNamesExcluding(BlockPos excludePos) {
        ensureLoaded();
        List<String> names = new ArrayList<>();
        for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
            if (excludePos != null && entry.getKey().equals(excludePos)) continue;
            BroadcasterConfig cfg = entry.getValue();
            if (cfg.spcMode) continue;
            String base = extractBaseJurisName(cfg.jurisName);
            if (!base.isEmpty() && !base.equalsIgnoreCase("Local NWS Office")) {
                names.add(base);
            }
        }
        return names;
    }

    public static synchronized List<String> getTakenWfoCodesExcluding(BlockPos excludePos) {
        ensureLoaded();
        List<String> codes = new ArrayList<>();
        for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
            if (excludePos != null && entry.getKey().equals(excludePos)) continue;
            BroadcasterConfig cfg = entry.getValue();
            if (cfg.spcMode) continue;
            String code = extractWfoCode(cfg.jurisName);
            if (!code.isEmpty()) {
                codes.add(code);
            }
        }
        return codes;
    }

    public static synchronized boolean isBroadcasterAutoWarnSuppressed(MinecraftServer server, BroadcasterConfig cfg) {
        if (cfg == null) return false;
        int mode = clampAutoWarnMode(cfg.autoWarnGenMode);
        if (mode == AUTO_WARN_OFF) {
            return true;
        }
        if (mode == AUTO_WARN_OFF_WHEN_OWNER) {
            if (server == null || cfg.terminals == null || cfg.terminals.isEmpty()) {
                return false;
            }
            for (BoundTerminal t : cfg.terminals) {
                if (t.playerUuid() != null && server.getPlayerList().getPlayer(t.playerUuid()) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    public static synchronized Set<String> getSuppressedCountyIds(MinecraftServer server) {
        ensureLoaded();
        Set<String> suppressed = new LinkedHashSet<>();
        for (BroadcasterConfig cfg : CONFIGS.values()) {
            if (cfg.spcMode || cfg.selectedCountyIds.isEmpty()) continue;
            if (isBroadcasterAutoWarnSuppressed(server, cfg)) {
                suppressed.addAll(cfg.selectedCountyIds);
            }
        }
        return suppressed;
    }

    public static synchronized boolean isSpcAutoWatchSuppressed(MinecraftServer server) {
        ensureLoaded();
        BlockPos spcPos = findActiveSpcBroadcasterPos();
        if (spcPos == null) return false;
        BroadcasterConfig cfg = CONFIGS.get(spcPos);
        return isBroadcasterAutoWarnSuppressed(server, cfg);
    }

    public static synchronized boolean hasSpcRole(UUID playerUuid) {
        ensureLoaded();
        return playerUuid != null && SPC_ROLE_PLAYERS.contains(playerUuid);
    }

    public static synchronized boolean grantSpcRole(UUID playerUuid) {
        ensureLoaded();
        if (playerUuid == null) return false;
        boolean added = SPC_ROLE_PLAYERS.add(playerUuid);
        if (added) {
            save();
        }
        return added;
    }

    public static synchronized boolean revokeSpcRole(UUID playerUuid) {
        ensureLoaded();
        if (playerUuid == null) return false;
        boolean removed = SPC_ROLE_PLAYERS.remove(playerUuid);
        if (removed) {
            save();
        }
        return removed;
    }

    public static synchronized List<UUID> getSpcRolePlayersSnapshot() {
        ensureLoaded();
        return new ArrayList<>(SPC_ROLE_PLAYERS);
    }

    public static synchronized int getWfoLevel(UUID playerUuid) {
        ensureLoaded();
        if (playerUuid == null) return WFO_LEVEL_NONE;
        return WFO_ROLE_LEVELS.getOrDefault(playerUuid, WFO_LEVEL_NONE);
    }

    public static synchronized boolean setWfoLevel(UUID playerUuid, int level) {
        ensureLoaded();
        if (playerUuid == null) return false;
        int clamped = Math.clamp(level, WFO_LEVEL_NONE, WFO_LEVEL_MANAGER);
        int prev = WFO_ROLE_LEVELS.getOrDefault(playerUuid, WFO_LEVEL_NONE);
        if (prev == clamped) return false;
        if (clamped == WFO_LEVEL_NONE) {
            WFO_ROLE_LEVELS.remove(playerUuid);
        } else {
            WFO_ROLE_LEVELS.put(playerUuid, clamped);
        }
        save();
        return true;
    }

    public static synchronized boolean canPlayerIssueCustomSps(UUID playerUuid) {
        return getWfoLevel(playerUuid) >= WFO_LEVEL_CUSTOM_SPS;
    }

    public static synchronized boolean canPlayerManageWfoBroadcaster(UUID playerUuid) {
        return getWfoLevel(playerUuid) >= WFO_LEVEL_MANAGER;
    }

    public static synchronized BroadcasterConfig getOrCreate(BlockPos pos) {
        ensureLoaded();
        return CONFIGS.computeIfAbsent(pos.immutable(), k -> new BroadcasterConfig());
    }

    public static synchronized BlockPos findActiveSpcBroadcasterPos() {
        ensureLoaded();
        for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
            if (entry.getValue().spcMode) {
                return entry.getKey();
            }
        }
        return null;
    }

    public static synchronized BlockPos findNearbyWfoBroadcaster(BlockPos origin, double maxDistance) {
        ensureLoaded();
        if (origin == null) return null;
        double maxDistSq = maxDistance * maxDistance;
        BlockPos bestPos = null;
        double bestDistSq = Double.POSITIVE_INFINITY;

        for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.equals(origin)) continue;
            if (entry.getValue().spcMode) continue;
            double dSq = pos.distSqr(origin);
            if (dSq <= maxDistSq && dSq < bestDistSq) {
                bestDistSq = dSq;
                bestPos = pos;
            }
        }
        return bestPos;
    }

    public static synchronized List<BlockPos> findBroadcastersWithin(BlockPos origin, double maxDistance) {
        ensureLoaded();
        List<BlockPos> result = new ArrayList<>();
        if (origin == null) return result;
        double maxDistSq = maxDistance * maxDistance;
        for (BlockPos pos : CONFIGS.keySet()) {
            if (!pos.equals(origin) && pos.distSqr(origin) <= maxDistSq) {
                result.add(pos);
            }
        }
        return result;
    }

    public static synchronized String getEffectiveBroadcasterName(BlockPos pos) {
        ensureLoaded();
        if (pos == null || pos.equals(BlockPos.ZERO)) return "";
        BroadcasterConfig cfg = CONFIGS.get(pos);
        if (cfg == null) return "Local NWS Office";
        if (cfg.spcMode) {
            BlockPos nearbyWfo = findNearbyWfoBroadcaster(pos, SPC_WFO_PROXIMITY_BLOCKS);
            if (nearbyWfo != null) {
                BroadcasterConfig wfoCfg = CONFIGS.get(nearbyWfo);
                if (wfoCfg != null && wfoCfg.jurisName != null && !wfoCfg.jurisName.isBlank()) {
                    return wfoCfg.jurisName;
                }
            }
        }
        return cfg.jurisName;
    }

    public static synchronized void syncSpcNameWithNearbyWfo(ServerLevel level, BlockPos wfoOrSpcPos) {
        ensureLoaded();
        BlockPos spcPos = findActiveSpcBroadcasterPos();
        if (spcPos == null) return;
        BroadcasterConfig spcCfg = CONFIGS.get(spcPos);
        if (spcCfg == null) return;

        BlockPos nearbyWfo = findNearbyWfoBroadcaster(spcPos, SPC_WFO_PROXIMITY_BLOCKS);
        if (nearbyWfo != null) {
            BroadcasterConfig wfoCfg = CONFIGS.get(nearbyWfo);
            if (wfoCfg != null && wfoCfg.jurisName != null && !wfoCfg.jurisName.isBlank()) {
                spcCfg.jurisName = wfoCfg.jurisName;
                save();
                setBroadcasterEntityName(level, spcPos, "SPC (" + wfoCfg.jurisName + ")");
            }
        }
    }

    public static synchronized void onBroadcasterRemoved(ServerLevel level, BlockPos removedPos) {
        ensureLoaded();
        if (removedPos == null) return;
        BroadcasterConfig removedCfg = CONFIGS.remove(removedPos);
        boolean changed = (removedCfg != null);

        BlockPos activeSpc = findActiveSpcBroadcasterPos();
        if (activeSpc != null && findNearbyWfoBroadcaster(activeSpc, SPC_WFO_PROXIMITY_BLOCKS) == null) {
            BroadcasterConfig spcCfg = CONFIGS.get(activeSpc);
            if (spcCfg != null && spcCfg.spcMode) {
                if (removedCfg != null && !removedCfg.spcMode) {
                    transferWfoTraitsToSpc(level, removedPos, removedCfg, activeSpc, spcCfg);
                } else {
                    spcCfg.spcMode = false;
                    normalizeTerminalModes(spcCfg);
                    setBroadcasterEntityName(level, activeSpc, spcCfg.jurisName);
                }
                changed = true;
            }
        }

        if (changed) {
            save();
        }
    }

    private static void transferWfoTraitsToSpc(
            ServerLevel level,
            BlockPos oldWfoPos,
            BroadcasterConfig oldWfoCfg,
            BlockPos newWfoPos,
            BroadcasterConfig targetCfg
    ) {
        targetCfg.spcMode = false;
        targetCfg.jurisName = (oldWfoCfg.jurisName == null || oldWfoCfg.jurisName.isBlank())
                ? "Local NWS Office"
                : oldWfoCfg.jurisName;
        targetCfg.selectedCountyIds.clear();
        targetCfg.selectedCountyIds.addAll(oldWfoCfg.selectedCountyIds);
        targetCfg.autoWarnGenMode = clampAutoWarnMode(oldWfoCfg.autoWarnGenMode);

        Map<UUID, BoundTerminal> merged = new LinkedHashMap<>();
        for (BoundTerminal existing : targetCfg.terminals) {
            int normMode = (existing.permissionMode() == MODE_VIEW) ? MODE_VIEW : MODE_WARN;
            merged.put(existing.playerUuid(), new BoundTerminal(
                    existing.playerUuid(),
                    existing.playerName(),
                    existing.laptopPos(),
                    normMode,
                    existing.receiveLiveRadar()
            ));
        }
        for (BoundTerminal wfoTerm : oldWfoCfg.terminals) {
            int normMode = (wfoTerm.permissionMode() == MODE_VIEW) ? MODE_VIEW : MODE_WARN;
            merged.putIfAbsent(wfoTerm.playerUuid(), new BoundTerminal(
                    wfoTerm.playerUuid(),
                    wfoTerm.playerName(),
                    wfoTerm.laptopPos(),
                    normMode,
                    wfoTerm.receiveLiveRadar()
            ));
        }
        targetCfg.terminals.clear();
        targetCfg.terminals.addAll(merged.values());

        setBroadcasterEntityName(level, newWfoPos, targetCfg.jurisName);

        if (level != null) {
            for (BoundTerminal t : targetCfg.terminals) {
                if (t.laptopPos() != null && level.getBlockEntity(t.laptopPos()) instanceof AwipsCaveLaptopBlockEntity laptopBe) {
                    laptopBe.setBoundBroadcasterPos(newWfoPos);
                }
            }
            if (level.getServer() != null) {
                for (ServerPlayer online : level.getServer().getPlayerList().getPlayers()) {
                    for (int slot = 0; slot < online.getInventory().getContainerSize(); slot++) {
                        ItemStack stack = online.getInventory().getItem(slot);
                        if (stack.is(AwipsCavePlugin.AWIPS_CAVE_LAPTOP_ITEM)) {
                            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
                            if (customData != null) {
                                CompoundTag tag = customData.copyTag();
                                if (tag.contains("BoundEasX")
                                        && tag.getIntOr("BoundEasX", Integer.MIN_VALUE) == oldWfoPos.getX()
                                        && tag.getIntOr("BoundEasY", Integer.MIN_VALUE) == oldWfoPos.getY()
                                        && tag.getIntOr("BoundEasZ", Integer.MIN_VALUE) == oldWfoPos.getZ()) {
                                    tag.putInt("BoundEasX", newWfoPos.getX());
                                    tag.putInt("BoundEasY", newWfoPos.getY());
                                    tag.putInt("BoundEasZ", newWfoPos.getZ());
                                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void normalizeTerminalModes(BroadcasterConfig cfg) {
        int activeMode = cfg.spcMode ? MODE_SPC : MODE_WARN;
        for (int i = 0; i < cfg.terminals.size(); i++) {
            BoundTerminal t = cfg.terminals.get(i);
            int normalizedMode = (t.permissionMode() == MODE_VIEW) ? MODE_VIEW : activeMode;
            cfg.terminals.set(i, new BoundTerminal(
                    t.playerUuid(),
                    t.playerName(),
                    t.laptopPos(),
                    normalizedMode,
                    t.receiveLiveRadar()
            ));
        }
    }

    public static synchronized String updateJurisSettings(
            ServerLevel level,
            BlockPos pos,
            String jurisName,
            List<String> countyIds,
            int autoWarnGenMode
    ) {
        BroadcasterConfig cfg = getOrCreate(pos);
        String cleanName = (jurisName == null || jurisName.isBlank()) ? "Local NWS Office" : jurisName.trim();
        if (cfg.spcMode) {
            BlockPos nearbyWfo = findNearbyWfoBroadcaster(pos, SPC_WFO_PROXIMITY_BLOCKS);
            if (nearbyWfo != null) {
                cleanName = getEffectiveBroadcasterName(pos);
            }
        } else {
            String proposedBase = extractBaseJurisName(cleanName);
            String proposedCode = extractWfoCode(cleanName);

            for (String existingBase : getTakenWfoBaseNamesExcluding(pos)) {
                if (existingBase.equalsIgnoreCase(proposedBase)) {
                    return "Another WFO is already named \"" + existingBase + "\".";
                }
            }
            if (!proposedCode.isEmpty()) {
                for (String existingCode : getTakenWfoCodesExcluding(pos)) {
                    if (existingCode.equalsIgnoreCase(proposedCode)) {
                        return "Another WFO is already using callsign K" + existingCode + ".";
                    }
                }
            }
        }

        Map<String, String> claimedElsewhere = getClaimedCountiesExcluding(pos);
        cfg.jurisName = cleanName;
        cfg.selectedCountyIds.clear();
        if (countyIds != null) {
            for (String id : countyIds) {
                if (!claimedElsewhere.containsKey(id)) {
                    cfg.selectedCountyIds.add(id);
                }
            }
        }
        cfg.autoWarnGenMode = clampAutoWarnMode(autoWarnGenMode);

        if (!cfg.spcMode) {
            syncSpcNameWithNearbyWfo(level, pos);
        }
        save();
        return null;
    }

    public static synchronized SpcToggleResult toggleBroadcasterSpcMode(ServerLevel level, BlockPos pos) {
        BroadcasterConfig cfg = getOrCreate(pos);
        if (cfg.spcMode) {
            cfg.spcMode = false;
            normalizeTerminalModes(cfg);
            setBroadcasterEntityName(level, pos, cfg.jurisName);
            save();
            return SpcToggleResult.DISABLED;
        }

        BlockPos existingSpc = findActiveSpcBroadcasterPos();
        if (existingSpc != null && !existingSpc.equals(pos)) {
            return SpcToggleResult.FAILED_ALREADY_EXISTS;
        }

        BlockPos nearbyWfo = findNearbyWfoBroadcaster(pos, SPC_WFO_PROXIMITY_BLOCKS);
        if (nearbyWfo == null) {
            return SpcToggleResult.FAILED_NO_NEARBY_WFO;
        }

        BroadcasterConfig wfoCfg = getOrCreate(nearbyWfo);
        cfg.spcMode = true;
        cfg.jurisName = (wfoCfg.jurisName == null || wfoCfg.jurisName.isBlank())
                ? "Local NWS Office"
                : wfoCfg.jurisName;
        normalizeTerminalModes(cfg);

        setBroadcasterEntityName(level, pos, "SPC (" + cfg.jurisName + ")");

        save();
        return SpcToggleResult.ENABLED;
    }

    public static synchronized boolean isCountyInJurisdiction(BlockPos broadcasterPos, String countyId) {
        ensureLoaded();
        BroadcasterConfig cfg = CONFIGS.get(broadcasterPos);
        if (cfg == null) return false;
        if (cfg.spcMode) return true;
        return cfg.selectedCountyIds.contains(countyId);
    }

    public static synchronized boolean isTerminalBound(BlockPos broadcasterPos, UUID playerUuid, BlockPos laptopPos) {
        ensureLoaded();
        if (broadcasterPos == null) return false;
        BroadcasterConfig cfg = CONFIGS.get(broadcasterPos);
        if (cfg == null) return false;
        for (BoundTerminal t : cfg.terminals) {
            if (playerUuid != null && playerUuid.equals(t.playerUuid())) {
                return true;
            }
            if (laptopPos != null && laptopPos.equals(t.laptopPos())) {
                return true;
            }
        }
        return false;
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

    public static synchronized int getPlayerPermissionMode(BlockPos broadcasterPos, UUID playerUuid) {
        ensureLoaded();
        if (broadcasterPos == null || playerUuid == null) return MODE_VIEW;
        BroadcasterConfig cfg = CONFIGS.get(broadcasterPos);
        if (cfg == null) return MODE_VIEW;
        for (BoundTerminal t : cfg.terminals) {
            if (t.playerUuid().equals(playerUuid)) {
                if (t.permissionMode() == MODE_VIEW) return MODE_VIEW;
                return cfg.spcMode ? MODE_SPC : MODE_WARN;
            }
        }
        return MODE_VIEW;
    }

    public static synchronized boolean canPlayerIssueWarnings(BlockPos broadcasterPos, UUID playerUuid) {
        return getPlayerPermissionMode(broadcasterPos, playerUuid) == MODE_WARN;
    }

    public static synchronized boolean canPlayerIssueWatches(BlockPos broadcasterPos, UUID playerUuid) {
        return getPlayerPermissionMode(broadcasterPos, playerUuid) == MODE_SPC;
    }

    public static synchronized boolean canPlayerBindBroadcaster(BlockPos broadcasterPos, UUID playerUuid) {
        BroadcasterConfig cfg = getOrCreate(broadcasterPos);
        return !cfg.spcMode || hasSpcRole(playerUuid);
    }

    public static synchronized boolean bindPlayerTerminal(
            BlockPos broadcasterPos,
            UUID playerUuid,
            String playerName,
            BlockPos laptopPos
    ) {
        BroadcasterConfig cfg = getOrCreate(broadcasterPos);
        if (cfg.spcMode && !hasSpcRole(playerUuid)) {
            return false;
        }
        int activeMode = cfg.spcMode
                ? MODE_SPC
                : (getWfoLevel(playerUuid) >= WFO_LEVEL_WARN ? MODE_WARN : MODE_VIEW);
        for (int i = 0; i < cfg.terminals.size(); i++) {
            BoundTerminal existing = cfg.terminals.get(i);
            if (existing.playerUuid().equals(playerUuid)) {
                int normalized = (existing.permissionMode() == MODE_VIEW) ? MODE_VIEW : activeMode;
                cfg.terminals.set(i, new BoundTerminal(
                        playerUuid,
                        playerName,
                        laptopPos != null ? laptopPos.immutable() : existing.laptopPos(),
                        normalized,
                        existing.receiveLiveRadar()
                ));
                save();
                return true;
            }
        }
        cfg.terminals.add(new BoundTerminal(
                playerUuid,
                playerName,
                laptopPos != null ? laptopPos.immutable() : null,
                activeMode,
                true
        ));
        save();
        return true;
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
                        existing.permissionMode(),
                        existing.receiveLiveRadar()
                ));
            }
        }
        save();
    }

    public static synchronized BlockPos removeTerminalByLaptopPos(BlockPos laptopPos) {
        ensureLoaded();
        if (laptopPos == null) return null;
        BlockPos modifiedBroadcaster = null;
        for (Map.Entry<BlockPos, BroadcasterConfig> entry : CONFIGS.entrySet()) {
            BroadcasterConfig cfg = entry.getValue();
            boolean removed = cfg.terminals.removeIf(t -> laptopPos.equals(t.laptopPos()));
            if (removed) {
                modifiedBroadcaster = entry.getKey();
            }
        }
        if (modifiedBroadcaster != null) {
            save();
        }
        return modifiedBroadcaster;
    }

    public static synchronized boolean removeTerminalByPlayerUuid(BlockPos broadcasterPos, UUID playerUuid) {
        ensureLoaded();
        if (broadcasterPos == null || playerUuid == null) return false;
        BroadcasterConfig cfg = CONFIGS.get(broadcasterPos);
        if (cfg == null) return false;
        boolean removed = cfg.terminals.removeIf(t -> playerUuid.equals(t.playerUuid()));
        if (removed) {
            save();
        }
        return removed;
    }

    public static synchronized boolean toggleTerminalPermissionMode(BlockPos pos, int index) {
        BroadcasterConfig cfg = getOrCreate(pos);
        if (index < 0 || index >= cfg.terminals.size()) return false;
        BoundTerminal t = cfg.terminals.get(index);
        int activeMode = cfg.spcMode ? MODE_SPC : MODE_WARN;
        int nextMode;
        if (t.permissionMode() == MODE_VIEW) {
            if (!cfg.spcMode && getWfoLevel(t.playerUuid()) < WFO_LEVEL_WARN) {
                WFO_ROLE_LEVELS.put(t.playerUuid(), WFO_LEVEL_WARN);
            }
            nextMode = activeMode;
        } else {
            nextMode = MODE_VIEW;
        }
        cfg.terminals.set(index, new BoundTerminal(
                t.playerUuid(),
                t.playerName(),
                t.laptopPos(),
                nextMode,
                t.receiveLiveRadar()
        ));
        save();
        return true;
    }

    public static synchronized void unbindTerminal(ServerLevel level, BlockPos broadcasterPos, int index) {
        BroadcasterConfig cfg = getOrCreate(broadcasterPos);
        if (index < 0 || index >= cfg.terminals.size()) return;
        BoundTerminal removed = cfg.terminals.remove(index);
        save();

        if (level != null) {
            if (removed.laptopPos() != null && level.getBlockEntity(removed.laptopPos()) instanceof AwipsCaveLaptopBlockEntity laptopBe) {
                laptopBe.setBoundBroadcasterPos(null);
            }
            if (level.getServer() != null) {
                for (ServerPlayer online : level.getServer().getPlayerList().getPlayers()) {
                    BroadcasterAwipsNetwork.sendSyncToPlayer(online, broadcasterPos);
                }
                ServerPlayer targetPlayer = level.getServer().getPlayerList().getPlayer(removed.playerUuid());
                if (targetPlayer != null) {
                    for (int slot = 0; slot < targetPlayer.getInventory().getContainerSize(); slot++) {
                        ItemStack stack = targetPlayer.getInventory().getItem(slot);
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
                                    tag.remove("BoundOwnerUuid");
                                    tag.remove("BoundOwnerName");
                                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}