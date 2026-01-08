package com.amazonia.model;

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

    public void setTile(int x, int y, TileType type) {
        if (isValid(x, y)) {
            map[x][y] = type;
        }
    }

    public TileType getTile(int x, int y) {
        return isValid(x, y) ? map[x][y] : TileType.SHELF; // Treat out-of-bounds as walls
    }

    public boolean isValid(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }
    
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}