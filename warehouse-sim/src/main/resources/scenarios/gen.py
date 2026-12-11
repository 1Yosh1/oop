import json
import random

# --- CONFIGURATION ---
WIDTH = 70          # Width of the warehouse
HEIGHT = 60         # Height of the warehouse
NUM_ROBOTS = 50
NUM_CHARGERS = 25
NUM_INBOUND = 10    # Reduced to spread them out
NUM_OUTBOUND = 10   # Reduced to spread them out
TARGET_SHELVES = 2000

# Tile Types (Must match your Java Enum exactly)
TYPE_EMPTY = "EMPTY"
TYPE_SHELF = "SHELF"
TYPE_INBOUND = "INBOUND_DOCK"
TYPE_OUTBOUND = "OUTBOUND_DOCK"
TYPE_CHARGER = "CHARGING_STATION"

def generate_layout():
    # 1. Initialize empty grid
    # We access grid as grid[x][y]
    grid = [[TYPE_EMPTY for _ in range(HEIGHT)] for _ in range(WIDTH)]
    
    # 2. Place Inbound Docks (Left Wall, spaced out)
    inbound_y_coords = set()
    inbound_spacing = HEIGHT // (NUM_INBOUND + 1)
    for i in range(NUM_INBOUND):
        y = inbound_spacing * (i + 1)
        grid[0][y] = TYPE_INBOUND
        inbound_y_coords.add(y)

    # 3. Place Outbound Docks (Right Wall, spaced out)
    outbound_y_coords = set()
    outbound_spacing = HEIGHT // (NUM_OUTBOUND + 1)
    for i in range(NUM_OUTBOUND):
        y = outbound_spacing * (i + 1)
        grid[WIDTH-1][y] = TYPE_OUTBOUND
        outbound_y_coords.add(y)

    # 4. Place Charging Stations (Top Wall)
    # We place them starting at x=5 to avoid dock congestion
    charger_spacing = (WIDTH - 10) // NUM_CHARGERS
    for i in range(NUM_CHARGERS):
        x = 5 + (i * charger_spacing)
        grid[x][0] = TYPE_CHARGER

    # 5. Generate Shelves (The "Pods" Layout)
    # We leave a buffer zone around the edges for the "Highway"
    buffer_x = 10 # Increased to center the shelves
    buffer_y = 5
    
    shelves_placed = 0
    
    # Layout: Blocks of 2x5 shelves separated by 1-tile aisles
    for x in range(buffer_x, WIDTH - buffer_x):
        for y in range(buffer_y, HEIGHT - buffer_y):
            
            # Logic for Aisles (Two-Way Lanes)
            # We want shelves at specific intervals
            
            # Vertical Aisle every 3rd column (Shelf, Shelf, Aisle, Shelf, Shelf...)
            is_vertical_aisle = (x - buffer_x) % 3 == 2
            
            # Horizontal Cross-Street every 6th row (5 shelves, 1 aisle)
            is_horizontal_aisle = (y - buffer_y) % 6 == 5
            
            # FORCE AISLE IF ALIGNED WITH DOCK
            is_dock_row = (y in inbound_y_coords) or (y in outbound_y_coords)
            
            if not is_vertical_aisle and not is_horizontal_aisle and not is_dock_row:
                if shelves_placed < TARGET_SHELVES:
                    grid[x][y] = TYPE_SHELF
                    shelves_placed += 1

    print(f"Stats: {shelves_placed} Shelves placed (Target: {TARGET_SHELVES})")

    # 6. Generate Robots
    # Spawn robots in random empty spots near the bottom (Parking Zone)
    robots = []
    spawned_count = 0
    while spawned_count < NUM_ROBOTS:
        rx = random.randint(buffer_x, WIDTH - buffer_x)
        ry = random.randint(HEIGHT - 5, HEIGHT - 1) # Bottom 5 rows
        
        if grid[rx][ry] == TYPE_EMPTY:
            # check if spot is already taken by another robot
            taken = any(r['x'] == rx and r['y'] == ry for r in robots)
            if not taken:
                robots.append({
                    "id": f"R{spawned_count}",
                    "x": rx,
                    "y": ry
                })
                spawned_count += 1

    # 7. Construct JSON Object
    # Flatten the grid if your loader expects a 1D list, or keep as 2D if it handles [x][y]
    # NOTE: Most simple loaders iterate y then x, or x then y. 
    # Here we stick to the structure your WarehouseController likely expects.
    
    scenario_data = {
        "width": WIDTH,
        "height": HEIGHT,
        "robots": robots,
        "grid": [] 
    }

    # Flatten grid into a list of objects for the loader
    # Assuming your loader iterates x (0..width) inside y (0..height) or vice versa.
    # We will provide a flat list of tiles.
    for x in range(WIDTH):
        for y in range(HEIGHT):
            scenario_data["grid"].append({
                "x": x,
                "y": y,
                "type": grid[x][y]
            })

    return scenario_data

if __name__ == "__main__":
    data = generate_layout()
    
    filename = "mega_warehouse.json"
    with open(filename, "w") as f:
        json.dump(data, f, indent=2)
        
    print(f"Successfully generated {filename}")