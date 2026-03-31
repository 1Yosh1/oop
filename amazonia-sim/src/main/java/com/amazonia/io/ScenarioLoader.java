package com.amazonia.io;

import com.amazonia.model.Grid;
import com.amazonia.model.Robot;
import com.amazonia.model.TileType;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ScenarioLoader {

    /**
     * Loads a scenario from a JSON resource file, populates the given Grid,
     * and returns the list of robots defined in the scenario.
     * @param resourcePath The path to the scenario file in the resources folder.
     * @param gridToPopulate The Grid object to fill with tiles.
     * @return A list of Robots with their initial positions, or null on failure.
     */
    public static List<Robot> loadGridAndRobots(String resourcePath, Grid gridToPopulate) {
        ObjectMapper mapper = new ObjectMapper();
        List<Robot> robots = new ArrayList<>();

        try (InputStream is = ScenarioLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("FATAL: Cannot find scenario file: " + resourcePath);
                return null;
            }
            
            JsonNode scenario = mapper.readTree(is);

            // Populate Grid from the "grid" array in the JSON
            JsonNode gridTiles = scenario.get("grid");
            if (gridTiles != null && gridTiles.isArray()) {
                for (JsonNode tile : gridTiles) {
                    int x = tile.get("x").asInt();
                    int y = tile.get("y").asInt();
                    String typeStr = tile.get("type").asText();
                    gridToPopulate.setTile(x, y, TileType.valueOf(typeStr));
                }
            }

            // Load Robots from the "robots" array in the JSON
            JsonNode robotList = scenario.get("robots");
            if (robotList != null && robotList.isArray()) {
                for (JsonNode robotData : robotList) {
                    String id = robotData.get("id").asText();
                    int x = robotData.get("x").asInt();
                    int y = robotData.get("y").asInt();
                    robots.add(new Robot(id, x, y));
                }
            }
            
            int tileCount = (gridTiles != null && gridTiles.isArray()) ? gridTiles.size() : 0;
            System.out.println("Scenario loaded: " + tileCount + " tiles, " + robots.size() + " robots.");

        } catch (Exception e) {
            System.err.println("FATAL: Failed to load or parse scenario file: " + resourcePath);
            e.printStackTrace();
            return null;
        }
        return robots;
    }
}