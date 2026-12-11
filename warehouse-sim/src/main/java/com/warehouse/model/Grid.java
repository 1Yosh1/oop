package com.warehouse.model;

public class Grid {
    private final int width;
    private final int height;
    private final TileType[][] map;

    public Grid(int width, int height) {
        this.width = width;
        this.height = height;
        this.map = new TileType[width][height];
        initializeEmpty();
    }

    private void initializeEmpty() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                map[x][y] = TileType.EMPTY;
            }
        }
    }

    public void clear() {
        initializeEmpty();
    }

    public void setTile(int x, int y, TileType type) {
        if (isValid(x, y)) {
            map[x][y] = type;
        }
    }

    public void setTile(Position pos, TileType type) {
        if (pos != null) setTile(pos.x(), pos.y(), type);
    }

    public TileType getTile(int x, int y) {
        return isValid(x, y) ? map[x][y] : TileType.SHELF; // Treat out-of-bounds as walls
    }

    public TileType getTile(Position pos) {
        return pos != null ? getTile(pos.x(), pos.y()) : TileType.SHELF;
    }

    public boolean isValid(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public boolean isValid(Position pos) {
        return pos != null && isValid(pos.x(), pos.y());
    }

    /**
     * Validates a robot move onto {@code target}, throwing {@link GridCollisionException}
     * if out of bounds, blocked by another robot, or colliding with a non-destination shelf.
     */
    public void validateMoveTarget(Position target, Position destination, boolean tileOccupied) {
        if (target == null || !isValid(target)) {
            throw new GridCollisionException("Move out of warehouse bounds: " + target);
        }
        if (tileOccupied) {
            throw new GridCollisionException("Tile already occupied by another robot at " + target);
        }
        TileType tt = getTile(target);
        if (tt == TileType.SHELF && !target.equals(destination)) {
            throw new GridCollisionException("Cannot collide with non-destination shelf at " + target);
        }
    }
    
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}