package com.cave.acp;

import java.util.List;

public class CountyManager {

    public static synchronized void registerCounty(
            String id,
            String name,
            String sameCode,
            int color,
            List<WorldCanvasData.Vertex> vertices
    ) {
        WorldCanvasData.registerCounty(
                id,
                name,
                sameCode,
                color,
                vertices
        );
    }

    public static WorldCanvasData.County getCounty(String id) {

        for (WorldCanvasData.County county :
                WorldCanvasData.getCountiesSnapshot()) {

            if (county.id.equalsIgnoreCase(id)) {
                return county;
            }
        }

        return null;
    }

    public static List<WorldCanvasData.County> getAllCounties() {
        return WorldCanvasData.getCountiesSnapshot();
    }

    public static boolean countyExists(String id) {

        return getCounty(id) != null;
    }

    public static boolean removeCounty(String id) {

        List<WorldCanvasData.County> counties =
                WorldCanvasData.getCountiesSnapshot();

        boolean removed = counties.removeIf(
                county -> county.id.equalsIgnoreCase(id)
        );

        if (removed) {
            WorldCanvasData.replaceAll(
                    counties,
                    WorldCanvasData.getTownsSnapshot()
            );
        }

        return removed;
    }
}