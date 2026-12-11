package com.warehouse.io;

import com.warehouse.model.Grid;
import com.warehouse.model.Robot;
import com.warehouse.simulation.WarehouseController;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;

/**
 * Handles writing a warehouse layout (Grid and Robots) to a JSON scenario file.
 */
public class ScenarioWriter {

    /**
     * Saves the current state of a WarehouseController to a JSON file.
     * The format is compatible with ScenarioLoader.
     * @param controller The controller containing the layout to save.
     * @param filename The path of the file to save (e.g., "optimized_layout.json").
     */
    public static void saveScenario(WarehouseController controller, String filename) {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode rootNode = mapper.createObjectNode();

        Grid grid = controller.getGrid();
        rootNode.put("width", grid.getWidth());
        rootNode.put("height", grid.getHeight());

        ArrayNode robotsNode = mapper.createArrayNode();
        for (Robot robot : controller.getRobots()) {
            ObjectNode robotNode = mapper.createObjectNode();
            robotNode.put("id", robot.getId());
            robotNode.put("x", robot.getX());
            robotNode.put("y", robot.getY());
            robotNode.put("robotType", robot.getTypeLabel());
            robotsNode.add(robotNode);
        }
        rootNode.set("robots", robotsNode);

        ArrayNode gridNode = mapper.createArrayNode();
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                ObjectNode tileNode = mapper.createObjectNode();
                tileNode.put("x", x);
                tileNode.put("y", y);
                tileNode.put("type", grid.getTile(x, y).name());
                gridNode.add(tileNode);
            }
        }
        rootNode.set("grid", gridNode);

        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(new File(filename), rootNode);
            System.out.println("✅ Best layout saved to " + filename);
        } catch (IOException e) {
            System.err.println("❌ Failed to save scenario file: " + filename);
            e.printStackTrace();
        }
    }
}