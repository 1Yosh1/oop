package com.warehouse.io;

import com.warehouse.model.AgentFactory;
import com.warehouse.model.Grid;
import com.warehouse.model.Robot;
import com.warehouse.model.TileType;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads warehouse grid layouts and initial robot placements from classpath resources or external JSON files.
 * Supports both unified "grid" array schema and categorized ("shelves", "chargers", "inbound", "outbound") schema.
 */
public class ScenarioLoader {

    public static List<Robot> loadGridAndRobots(String resourcePath, Grid gridToPopulate) {
        try (InputStream is = ScenarioLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("FATAL: Cannot find scenario resource: " + resourcePath);
                return null;
            }
            return parseStream(is, gridToPopulate, resourcePath);
        } catch (Exception e) {
            System.err.println("FATAL: Failed to load or parse scenario resource: " + resourcePath);
            e.printStackTrace();
            return null;
        }
    }

    public static int[] peekResourceDimensions(String resourcePath, int fallbackW, int fallbackH) {
        try (InputStream is = ScenarioLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) return new int[]{fallbackW, fallbackH};
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(is);
            int w = root.has("width") ? root.get("width").asInt(fallbackW) : fallbackW;
            int h = root.has("height") ? root.get("height").asInt(fallbackH) : fallbackH;
            return new int[]{w, h};
        } catch (Exception e) {
            return new int[]{fallbackW, fallbackH};
        }
    }

    public static List<Robot> loadFromFile(File file, Grid gridToPopulate) throws InvalidScenarioException {
        if (file == null || !file.exists()) {
            throw new InvalidScenarioException("Scenario file does not exist: " + file);
        }
        try (InputStream is = new FileInputStream(file)) {
            return parseStream(is, gridToPopulate, file.getAbsolutePath());
        } catch (InvalidScenarioException ise) {
            throw ise;
        } catch (Exception e) {
            throw new InvalidScenarioException("Malformed scenario file: " + e.getMessage(), e);
        }
    }

    public static int[] peekDimensions(File file) throws InvalidScenarioException {
        if (file == null || !file.exists()) {
            throw new InvalidScenarioException("Scenario file does not exist: " + file);
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(file);
            int w = root.has("width") ? root.get("width").asInt(70) : 70;
            int h = root.has("height") ? root.get("height").asInt(60) : 60;
            if (w < 10 || h < 10 || w > 200 || h > 200) {
                throw new InvalidScenarioException("Invalid scenario dimensions: " + w + "x" + h);
            }
            return new int[]{w, h};
        } catch (InvalidScenarioException ise) {
            throw ise;
        } catch (Exception e) {
            throw new InvalidScenarioException("Cannot read scenario dimensions: " + e.getMessage(), e);
        }
    }

    private static List<Robot> parseStream(InputStream is, Grid gridToPopulate, String sourceName) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        List<Robot> robots = new ArrayList<>();

        JsonNode scenario = mapper.readTree(is);
        if (scenario == null || !scenario.isObject()) {
            throw new InvalidScenarioException("Scenario root must be a JSON object: " + sourceName);
        }

        gridToPopulate.clear();
        int tileCount = 0;

        // Schema A: Unified "grid" array
        JsonNode gridTiles = scenario.get("grid");
        if (gridTiles != null && gridTiles.isArray()) {
            for (JsonNode tile : gridTiles) {
                int x = tile.get("x").asInt();
                int y = tile.get("y").asInt();
                String typeStr = tile.get("type").asText();
                if (gridToPopulate.isValid(x, y)) {
                    gridToPopulate.setTile(x, y, TileType.valueOf(typeStr));
                    tileCount++;
                }
            }
        } else {
            // Schema B: Categorized arrays ("shelves", "chargers", "inbound", "outbound")
            tileCount += applyCoordList(scenario.get("shelves"), TileType.SHELF, gridToPopulate);
            tileCount += applyCoordList(scenario.get("chargers"), TileType.CHARGING_STATION, gridToPopulate);
            tileCount += applyCoordList(scenario.get("inbound"), TileType.INBOUND_DOCK, gridToPopulate);
            tileCount += applyCoordList(scenario.get("outbound"), TileType.OUTBOUND_DOCK, gridToPopulate);
        }

        JsonNode robotList = scenario.get("robots");
        if (robotList != null && robotList.isArray()) {
            for (JsonNode robotData : robotList) {
                String id = robotData.get("id").asText();
                int x = robotData.get("x").asInt();
                int y = robotData.get("y").asInt();
                String robotType = robotData.has("robotType") ? robotData.get("robotType").asText("STANDARD") : "STANDARD";
                robots.add(AgentFactory.createRobot(robotType, id, x, y));
            }
        }

        System.out.println("Scenario loaded (" + sourceName + "): " + tileCount + " tiles, " + robots.size() + " robots.");
        return robots;
    }

    private static int applyCoordList(JsonNode list, TileType type, Grid grid) {
        if (list == null || !list.isArray()) return 0;
        int count = 0;
        for (JsonNode pt : list) {
            int x = pt.get("x").asInt();
            int y = pt.get("y").asInt();
            if (grid.isValid(x, y)) {
                grid.setTile(x, y, type);
                count++;
            }
        }
        return count;
    }
}
