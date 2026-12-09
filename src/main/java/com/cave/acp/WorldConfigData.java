package com.cave.acp;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class WorldConfigData {

    private static final Map<String, Integer> CONFIG = new LinkedHashMap<>();

    private static boolean loaded = false;
    private static Path activeWorldDir = null;

    private WorldConfigData() {}

    // Bind configuration to the active world
    public static synchronized void bindServer(MinecraftServer server) {
        CONFIG.clear();
        loaded = false;

        activeWorldDir = server != null
                ? server.getWorldPath(LevelResource.ROOT)
                .resolve("data")
                .resolve("awipscaveplugin")
                : null;

        ensureLoaded();
    }

    // Unbind configuration from the active world
    public static synchronized void unbindServer() {
        if (loaded && activeWorldDir != null) {
            save();
        }

        CONFIG.clear();
        loaded = false;
        activeWorldDir = null;
    }

    // Get configuration save path
    private static Path getSavePath() {
        if (activeWorldDir != null) {
            return activeWorldDir.resolve("worldconfig.nbt");
        }

        return FabricLoader.getInstance()
                .getConfigDir()
                .resolve("awipscaveplugin_worldconfig.nbt");
    }

    // Load configuration
    public static synchronized void ensureLoaded() {
        if (loaded) return;

        loaded = true;
        CONFIG.clear();

        Path path = getSavePath();

        // Load existing configuration
        if (Files.exists(path)) {
            try {
                CompoundTag root = NbtIo.read(path);

                if (root != null) {
                    ListTag configList = root.getListOrEmpty("Config");

                    for (Tag tag : configList) {
                        if (tag instanceof CompoundTag configTag) {

                            String key = configTag.getStringOr("Key", "");
                            int value = configTag.getIntOr("Value", 0);

                            if (!key.isEmpty()) {
                                CONFIG.put(key, value);
                            }
                        }
                    }
                }

            } catch (Exception e) {
                AwipsCavePlugin.LOGGER.error(
                        "Failed to load WorldConfigData", e
                );
            }
        }

        // Register default configurations
        CONFIG.putIfAbsent("townSize", 128);
        CONFIG.putIfAbsent("toggleSurvivalTownCreation", 1);

        // Save defaults and any newly registered configurations
        save();
    }

    // Save configuration
    public static synchronized void save() {
        try {
            CompoundTag root = new CompoundTag();
            ListTag configList = new ListTag();

            for (Map.Entry<String, Integer> entry : CONFIG.entrySet()) {

                CompoundTag configTag = new CompoundTag();

                configTag.putString("Key", entry.getKey());
                configTag.putInt("Value", entry.getValue());

                configList.add(configTag);
            }

            root.put("Config", configList);

            Path path = getSavePath();

            Files.createDirectories(path.getParent());

            NbtIo.write(root, path);

        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error(
                    "Failed to save WorldConfigData", e
            );
        }
    }

    // Retrieve a configuration value
    public static synchronized int getInt(String key, int defaultValue) {
        ensureLoaded();

        return CONFIG.getOrDefault(key, defaultValue);
    }

    // Set a configuration value
    public static synchronized void setInt(String key, int value) {
        ensureLoaded();

        CONFIG.put(key, value);

        save();
    }

    // Check whether a configuration exists
    public static synchronized boolean contains(String key) {
        ensureLoaded();

        return CONFIG.containsKey(key);
    }

    // Remove a configuration
    public static synchronized void remove(String key) {
        ensureLoaded();

        CONFIG.remove(key);

        save();
    }

    // Retrieve all configuration entries
    public static synchronized Map<String, Integer> getConfigSnapshot() {
        ensureLoaded();

        return new LinkedHashMap<>(CONFIG);
    }

    // Replace all configuration entries
    public static synchronized void replaceAll(Map<String, Integer> newConfig) {
        ensureLoaded();

        CONFIG.clear();
        CONFIG.putAll(newConfig);

        save();
    }
}