package com.amazonia.io;

import com.amazonia.model.Grid;
import com.amazonia.model.TileType;
import com.amazonia.simulation.WarehouseController;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;

public class ScenarioLoader {

    public static WarehouseController loadScenario(String filePath) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            InputStream is = ScenarioLoader.class.getResourceAsStream(filePath);
            JsonNode root;
            
            if (is != null) root = mapper.readTree(is);
            else root = mapper.readTree(new java.io.File(filePath));

            // 1. Setup Controller & Grid (But don't spawn robots yet)
            int width = root.get("width").asInt();
            int height = root.get("height").asInt();
            int robotCount = root.has("robots") ? root.get("robots").asInt() : 5;

            WarehouseController controller = new WarehouseController(width, height);
            Grid grid = controller.getGrid();

            // 2. Load Infrastructure (Build the Map)
            if (root.has("shelves")) {
                for (JsonNode node : root.get("shelves")) {
                    grid.setTile(node.get("x").asInt(), node.get("y").asInt(), TileType.SHELF);
                }
            }
            if (root.has("chargers")) {
                for (JsonNode node : root.get("chargers")) {
                    grid.setTile(node.get("x").asInt(), node.get("y").asInt(), TileType.CHARGING_STATION);
                }
            }
            if (root.has("inbound")) {
                for (JsonNode node : root.get("inbound")) {
                    grid.setTile(node.get("x").asInt(), node.get("y").asInt(), TileType.INBOUND_DOCK);
                }
            }
            if (root.has("outbound")) {
                for (JsonNode node : root.get("outbound")) {
                    grid.setTile(node.get("x").asInt(), node.get("y").asInt(), TileType.OUTBOUND_DOCK);
                }
            }

            // 3. NOW it is safe to spawn robots
            controller.startSimulation(robotCount);

            System.out.println("Scenario Loaded: " + filePath);
            return controller;

        } catch (Exception e) {
            e.printStackTrace();
            // Fallback
            WarehouseController c = new WarehouseController(50, 30);
            c.startSimulation(5);
            return c;
        }
    }
}