package com.amazonia.io;

import com.amazonia.model.*;
import com.amazonia.simulation.WarehouseController;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ScenarioLoader {

    public static WarehouseController loadScenario(String filePath) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            
            // Handle loading from resources (classpath) or local file system
            InputStream is = ScenarioLoader.class.getResourceAsStream(filePath);
            JsonNode root;
            if (is != null) {
                root = mapper.readTree(is);
            } else {
                root = mapper.readTree(new File(filePath));
            }

            int width = root.get("width").asInt();
            int height = root.get("height").asInt();
            int robotCount = root.get("robots").asInt();

            // 1. Initialize Controller
            WarehouseController controller = new WarehouseController(width, height, robotCount);
            Grid grid = controller.getGrid();

            // 2. Load Shelves
            if (root.has("shelves")) {
                for (JsonNode node : root.get("shelves")) {
                    int x = node.get("x").asInt();
                    int y = node.get("y").asInt();
                    grid.setTile(x, y, TileType.SHELF);
                }
            }

            // 3. Load Chargers
            if (root.has("chargers")) {
                for (JsonNode node : root.get("chargers")) {
                    int x = node.get("x").asInt();
                    int y = node.get("y").asInt();
                    grid.setTile(x, y, TileType.CHARGING_STATION);
                }
            }

            System.out.println("Scenario Loaded: " + width + "x" + height + " with " + robotCount + " robots.");
            return controller;

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Failed to load scenario. Returning default.");
            return new WarehouseController(50, 30, 5); // Fallback
        }
    }
}