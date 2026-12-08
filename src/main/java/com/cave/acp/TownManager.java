package com.cave.acp;

import java.util.List;

public class TownManager {

    public static synchronized void registerTown(
            String id,
            String name,
            int color,
            List<WorldCanvasData.Vertex> vertices
    ) {
        WorldCanvasData.registerTown(
                id,
                name,
                color,
                vertices
        );
    }

    public static WorldCanvasData.Town getTown(String id) {

        for (WorldCanvasData.Town town :
                WorldCanvasData.getTownsSnapshot()) {

            if (town.id.equalsIgnoreCase(id)) {
                return town;
            }
        }

        return null;
    }

    public static boolean townNameExists(String name) {
        return WorldCanvasData.getTownsSnapshot().stream()
                .anyMatch(town -> town.name.equalsIgnoreCase(name));
    }

    public static List<WorldCanvasData.Town> getAllTowns() {
        return WorldCanvasData.getTownsSnapshot();
    }

    public static boolean townExists(String id) {
        return getTown(id) != null;
    }

    public static boolean removeTown(String id) {

        List<WorldCanvasData.Town> towns =
                WorldCanvasData.getTownsSnapshot();

        boolean removed = towns.removeIf(
                town -> town.id.equalsIgnoreCase(id)
        );

        if (removed) {
            WorldCanvasData.replaceAll(
                    WorldCanvasData.getCountiesSnapshot(),
                    towns
            );
        }

        return removed;
    }
}