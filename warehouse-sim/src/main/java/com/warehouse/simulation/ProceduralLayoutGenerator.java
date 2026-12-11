package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;

import java.util.HashSet;
import java.util.Set;

/**
 * Procedural warehouse floor generator supporting arbitrary dimensions, shelf pod densities,
 * inbound/outbound dock counts, and charging station distributions while guaranteeing connectivity.
 */
public class ProceduralLayoutGenerator {

    public static void generate(Grid grid, SimulationConfig config) {
        grid.clear();
        int width = grid.getWidth();
        int height = grid.getHeight();

        int numInbound = Math.min(config.getInboundDockCount(), Math.max(1, height - 4));
        int numOutbound = Math.min(config.getOutboundDockCount(), Math.max(1, height - 4));
        int numChargers = Math.min(config.getChargerCount(), Math.max(1, width - 8));

        Set<Integer> dockRows = new HashSet<>();

        // 1. Inbound Docks on West Perimeter (x = 0)
        for (int i = 0; i < numInbound; i++) {
            int y = Math.max(1, Math.min(height - 2, ((i + 1) * height) / (numInbound + 1)));
            grid.setTile(0, y, TileType.INBOUND_DOCK);
            dockRows.add(y);
        }

        // 2. Outbound Docks on East Perimeter (x = width - 1)
        for (int i = 0; i < numOutbound; i++) {
            int y = Math.max(1, Math.min(height - 2, ((i + 1) * height) / (numOutbound + 1)));
            grid.setTile(width - 1, y, TileType.OUTBOUND_DOCK);
            dockRows.add(y);
        }

        // 3. Charging Stations along North Wall (y = 0) and South Overflow if needed
        int usableChargerSpan = Math.max(1, width - 8);
        for (int i = 0; i < numChargers; i++) {
            int x = 4 + ((i * usableChargerSpan) / Math.max(1, numChargers));
            if (x >= 2 && x < width - 2 && grid.getTile(x, 0) == TileType.EMPTY) {
                grid.setTile(x, 0, TileType.CHARGING_STATION);
            } else if (x >= 2 && x < width - 2 && grid.getTile(x, height - 1) == TileType.EMPTY) {
                grid.setTile(x, height - 1, TileType.CHARGING_STATION);
            }
        }

        // 4. Storage Shelf Pods (2-wide pod blocks separated by vertical highway aisles & horizontal cross-streets)
        int bufferX = Math.max(4, Math.min(8, width / 8));
        int bufferY = Math.max(3, Math.min(5, height / 10));

        int interiorArea = Math.max(1, (width - 2 * bufferX) * (height - 2 * bufferY));
        int targetShelves = (interiorArea * config.getShelfDensityPercent()) / 100;
        int placed = 0;

        // Adjust cross-street cadence based on density
        int crossAislePeriod = config.getShelfDensityPercent() > 55 ? 7 : (config.getShelfDensityPercent() < 30 ? 4 : 5);

        for (int x = bufferX; x < width - bufferX; x++) {
            boolean isVerticalAisle = ((x - bufferX) % 3 == 2);
            if (isVerticalAisle) continue;

            for (int y = bufferY; y < height - bufferY; y++) {
                if (placed >= targetShelves) break;
                boolean isHorizontalAisle = ((y - bufferY) % crossAislePeriod == crossAislePeriod - 1);
                if (isHorizontalAisle || dockRows.contains(y)) continue;

                grid.setTile(x, y, TileType.SHELF);
                placed++;
            }
        }
    }
}
