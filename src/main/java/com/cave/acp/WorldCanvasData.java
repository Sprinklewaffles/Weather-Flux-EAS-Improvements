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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class WorldCanvasData {

    public record Vertex(int x, int z) {}

    public static final class County {
        public String id;
        public String name;
        public String sameCode;
        public int color;
        public final List<Vertex> vertices = new ArrayList<>();

        public County(String id, String name, String sameCode, int color) {
            this.id = id;
            this.name = name;
            this.sameCode = sameCode;
            this.color = color;
        }
    }

    public static final class Town {
        public String id;
        public String name;
        public int color;
        public final List<Vertex> vertices = new ArrayList<>();

        public Town(String id, String name, int color) {
            this.id = id;
            this.name = name;
            this.color = color;
        }
    }

    private static final List<County> COUNTIES = new ArrayList<>();
    private static final List<Town> TOWNS = new ArrayList<>();
    private static boolean loaded = false;
    private static Path activeWorldDir = null;

    public static synchronized void bindServer(MinecraftServer server) {
        COUNTIES.clear();
        TOWNS.clear();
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
        COUNTIES.clear();
        TOWNS.clear();
        loaded = false;
        activeWorldDir = null;
    }

    private static Path getSavePath() {
        if (activeWorldDir != null) {
            return activeWorldDir.resolve("worldcanvas.nbt");
        }
        return FabricLoader.getInstance().getConfigDir().resolve("awipscaveplugin_worldcanvas.nbt");
    }

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        COUNTIES.clear();
        TOWNS.clear();

        Path path = getSavePath();
        if (!Files.exists(path)) return;

        try {
            CompoundTag root = NbtIo.read(path);
            if (root == null) return;

            ListTag countyList = root.getListOrEmpty("Counties");
            for (Tag tag : countyList) {
                if (tag instanceof CompoundTag cTag) {
                    String id = cTag.getStringOr("Id", UUID.randomUUID().toString());
                    String name = cTag.getStringOr("Name", "Unnamed County");
                    String same = cTag.getStringOr("SameCode", "000000");
                    int color = cTag.getIntOr("Color", 0xFF38B6FF);
                    County c = new County(id, name, same, color);
                    int[] xs = cTag.getIntArray("VertX").orElse(new int[0]);
                    int[] zs = cTag.getIntArray("VertZ").orElse(new int[0]);
                    int len = Math.min(xs.length, zs.length);
                    for (int i = 0; i < len; i++) {
                        c.vertices.add(new Vertex(xs[i], zs[i]));
                    }
                    if (c.vertices.size() >= 3) {
                        COUNTIES.add(c);
                    }
                }
            }

            ListTag townList = root.getListOrEmpty("Towns");
            for (Tag tag : townList) {
                if (tag instanceof CompoundTag tTag) {
                    String id = tTag.getStringOr("Id", UUID.randomUUID().toString());
                    String name = tTag.getStringOr("Name", "Unnamed Town");
                    int color = tTag.getIntOr("Color", 0xFFFFD166);
                    Town t = new Town(id, name, color);
                    int[] xs = tTag.getIntArray("VertX").orElse(new int[0]);
                    int[] zs = tTag.getIntArray("VertZ").orElse(new int[0]);
                    int len = Math.min(xs.length, zs.length);
                    for (int i = 0; i < len; i++) {
                        t.vertices.add(new Vertex(xs[i], zs[i]));
                    }
                    if (t.vertices.size() >= 3) {
                        TOWNS.add(t);
                    }
                }
            }
        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error("Failed to load WorldCanvasData", e);
        }
    }

    public static synchronized void save() {
        try {
            CompoundTag root = new CompoundTag();

            ListTag countyList = new ListTag();
            for (County c : COUNTIES) {
                if (c.vertices.size() < 3) continue;
                CompoundTag cTag = new CompoundTag();
                cTag.putString("Id", c.id);
                cTag.putString("Name", c.name);
                cTag.putString("SameCode", c.sameCode);
                cTag.putInt("Color", c.color);
                int[] xs = new int[c.vertices.size()];
                int[] zs = new int[c.vertices.size()];
                for (int i = 0; i < c.vertices.size(); i++) {
                    xs[i] = c.vertices.get(i).x();
                    zs[i] = c.vertices.get(i).z();
                }
                cTag.putIntArray("VertX", xs);
                cTag.putIntArray("VertZ", zs);
                countyList.add(cTag);
            }
            root.put("Counties", countyList);

            ListTag townList = new ListTag();
            for (Town t : TOWNS) {
                if (t.vertices.size() < 3) continue;
                CompoundTag tTag = new CompoundTag();
                tTag.putString("Id", t.id);
                tTag.putString("Name", t.name);
                tTag.putInt("Color", t.color);
                int[] xs = new int[t.vertices.size()];
                int[] zs = new int[t.vertices.size()];
                for (int i = 0; i < t.vertices.size(); i++) {
                    xs[i] = t.vertices.get(i).x();
                    zs[i] = t.vertices.get(i).z();
                }
                tTag.putIntArray("VertX", xs);
                tTag.putIntArray("VertZ", zs);
                townList.add(tTag);
            }
            root.put("Towns", townList);

            Path path = getSavePath();
            Files.createDirectories(path.getParent());
            NbtIo.write(root, path);
        } catch (Exception e) {
            AwipsCavePlugin.LOGGER.error("Failed to save WorldCanvasData", e);
        }
    }

    public static synchronized List<County> getCountiesSnapshot() {
        ensureLoaded();
        List<County> copy = new ArrayList<>(COUNTIES.size());
        for (County c : COUNTIES) {
            County cCopy = new County(c.id, c.name, c.sameCode, c.color);
            cCopy.vertices.addAll(c.vertices);
            copy.add(cCopy);
        }
        return copy;
    }

    public static synchronized List<Town> getTownsSnapshot() {
        ensureLoaded();
        List<Town> copy = new ArrayList<>(TOWNS.size());
        for (Town t : TOWNS) {
            Town tCopy = new Town(t.id, t.name, t.color);
            tCopy.vertices.addAll(t.vertices);
            copy.add(tCopy);
        }
        return copy;
    }

    public static synchronized void replaceAll(List<County> newCounties, List<Town> newTowns) {
        ensureLoaded();
        COUNTIES.clear();
        for (County c : newCounties) {
            if (c.vertices.size() < 3) continue;
            County cCopy = new County(c.id, c.name, c.sameCode, c.color);
            cCopy.vertices.addAll(c.vertices);
            COUNTIES.add(cCopy);
        }
        TOWNS.clear();
        for (Town t : newTowns) {
            if (t.vertices.size() < 3) continue;
            Town tCopy = new Town(t.id, t.name, t.color);
            tCopy.vertices.addAll(t.vertices);
            TOWNS.add(tCopy);
        }
        save();
    }

    public static synchronized void registerCounty(
            String id,
            String name,
            String sameCode,
            int color,
            List<Vertex> vertices
    ) {
        ensureLoaded();

        // Prevent duplicate IDs
        for (County county : COUNTIES) {
            if (county.id.equalsIgnoreCase(id)) {
                return;
            }
        }

        if (vertices == null || vertices.size() < 3) {
            throw new IllegalArgumentException(
                    "A county must have at least 3 vertices."
            );
        }

        County county = new County(id, name, sameCode, color);
        county.vertices.addAll(vertices);

        COUNTIES.add(county);
        save();
    }

    public static synchronized void registerTown(
            String id,
            String name,
            int color,
            List<Vertex> vertices
    ) {
        ensureLoaded();

        // Prevent duplicate IDs
        for (Town town : TOWNS) {
            if (town.id.equalsIgnoreCase(id)) {
                return;
            }
        }

        if (vertices == null || vertices.size() < 3) {
            throw new IllegalArgumentException(
                    "A town must have at least 3 vertices."
            );
        }

        Town town = new Town(id, name, color);
        town.vertices.addAll(vertices);

        TOWNS.add(town);
        save();
    }
}