package com.warehouse.io;

import com.warehouse.model.Grid;
import com.warehouse.model.Robot;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Persists a warehouse layout (Grid and polymorphic Robot fleet) to a JSON scenario file
 * compatible with {@link ScenarioLoader}. Depends strictly on {@code com.warehouse.model}
 * to avoid circular dependencies with {@code com.warehouse.simulation}.
 */
public class ScenarioWriter {

    /**
     * Saves the given grid topology and robot fleet to a JSON file.
     *
     * @param grid     the warehouse grid topology
     * @param robots   the current fleet snapshot
     * @param filename target file path (e.g. {@code optimized_layout.json})
     * @throws IOException if the file cannot be written
     */
    public static void saveScenario(Grid grid, List<Robot> robots, String filename) throws IOException {
        if (grid == null) {
            throw new IllegalArgumentException("Grid must not be null");
        }
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode rootNode = mapper.createObjectNode();

        rootNode.put("width", grid.getWidth());
        rootNode.put("height", grid.getHeight());

        ArrayNode robotsNode = mapper.createArrayNode();
        if (robots != null) {
            for (Robot robot : robots) {
                ObjectNode robotNode = mapper.createObjectNode();
                robotNode.put("id", robot.getId());
                robotNode.put("x", robot.getX());
                robotNode.put("y", robot.getY());
                robotNode.put("robotType", robot.getTypeLabel());
                robotsNode.add(robotNode);
            }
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

        mapper.writerWithDefaultPrettyPrinter().writeValue(new File(filename), rootNode);
    }
}
