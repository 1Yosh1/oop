# Autonomous Warehouse Discrete Event Simulator (`warehouse-sim`)

An Object-Oriented Discrete Event Simulator (DES) for Robotic Mobile Fulfillment Systems (RMFS) written in **Java SE 17**. The simulator models heterogeneous autonomous robots (`StandardRobot`, `FastRobot`, `HeavyCarrierRobot`) navigating a 70×60 Mega Warehouse (or custom procedural/JSON layouts up to 120×100) under capacity-gated docks, one-way rotary highways, 3-zone ABC/physics slotting, and 3-tier staggered battery charging.

---

## 1. Project Overview & OOP Compliance Summary

The codebase (`66` production Java types across `com.warehouse` + `7` functional subpackages, `32/32` passing JUnit 5 tests) is built with **zero external web servers, zero relational database drivers, and zero third-party UI frameworks**. Every core Object-Oriented Programming principle is enforced structurally and verified by automated tests:

### All 11 OOP Principles Implemented
1. **Modularity:** Strict separation across the root launcher (`com.warehouse`) and 7 functional subpackages: `model`, `des`, `des.events`, `simulation`, `optimizer`, `io`, and `ui`.
2. **Hierarchy:** Four clean Liskov-substitutable type trees (`AbstractAgent` → `Robot` → 3 concrete robots; `Station` → `DockStation`, `ChargingStation`, `ShelfStation`; `SimEvent` ← `AbstractSimEvent` → 6 DES events; `PathfindingStrategy` ← `AbstractGridPathfinder` → 3 routers) plus `WarehouseException` → 2 runtime boundary exceptions.
3. **Abstraction:** Abstract classes (`AbstractAgent`, `Robot`, `Station`, `AbstractSimEvent`, `AbstractGridPathfinder`, `WarehouseException`) and narrow interfaces (`SimEvent`, `SimContext`, `PathfindingStrategy`, `TaskAssignmentStrategy`, `TaskCommand`) decouple scheduling and control from concrete implementations.
4. **Encapsulation:** Immutable `Position` record and `Package` payload objects; `RobotState` behavioral 9-state enum (`canMove()`, `isActiveMission()`, `isCarryingLoad()`); defensive coordinate/path copies in `Robot`; and `synchronized` mutations in `WarehouseController` and `ShelfStation`.
5. **Information Hiding:** Internal collections in `WarehouseController` (`reservedResources`, `shelfInventory`, `robotAssignments`, `inboundQueue`, `outboundQueue`, `inboundDocks`, etc.) are exposed strictly through `Collections.unmodifiable*` views, throwing `UnsupportedOperationException` on external mutation.
6. **Inheritance:** Concrete `Robot`, `Station`, `SimEvent`, `AbstractGridPathfinder`, and `WarehouseException` subclasses specialize behavior while inheriting shared validation, ordering, and lifecycle mechanics.
7. **Subtyping:** All `Robot` and `Station` subtypes satisfy Liskov substitutability—interchangeable anywhere `Robot` or `Station` is consumed without changing kernel logic.
8. **Polymorphism:** Dynamic dispatch drives irregular per-agent `MoveEvent` intervals (`getStepDuration()`), battery physics (`getChargeRatePerTick()`, `getBaseMoveDrain()`, `getWeightDrainFactor()`), auction affinity (`getTaskAffinity(Package)` with zero `instanceof` branching), UI accent borders (`getAccentColorRgb()`), and `Station` stow/pick/service dispatch.
9. **Composition:** `Station` composes immutable `Position` and `CapacityResource`; `Robot` composes `Package`, `RobotState`, and `Queue<Point>`; `Order` composes `Package`; `WarehouseController` composes `Grid`, `SimulationEngine`, `DockDispatcher`, `Dispatcher`, `TrafficManager`, `StuckMonitor`, `MetricsCollector`, and all pluggable strategies.
10. **Reuse:** Shared `AbstractGridPathfinder` search primitives, shared `AbstractSimEvent` ordering triple `(timestamp, priority, seqId)`, and a single unified `WarehouseController` + `SimulationEngine` reused across the Swing GUI, all 10 JUnit 5 suites, and the multi-threaded `GeneticOptimizer`.
11. **Exception Handling:** Dual-tier boundary validation:
    - **Unchecked `WarehouseException` hierarchy:** `GridCollisionException` (thrown by `Grid.validateMoveTarget` and recovered via cooperative sidestepping/rerouting in `TrafficManager`) and `BatteryDepletedException` (thrown by `Robot.drainBattery` → `RobotState.CRASHED`).
    - **True Checked Exception:** `InvalidScenarioException extends Exception`, thrown by `ScenarioLoader.loadFromFile` and `peekDimensions` on missing, malformed, or out-of-range JSON layouts.

### 5 Gang of Four (GoF) Design Patterns + Peer-to-Peer Interactions
- **Strategy:** Hot-swappable `PathfindingStrategy` (`HighwayStrategy`, `AStarStrategy`, `GreedyPathStrategy`) and `TaskAssignmentStrategy` (`BatteryAwareAssigner`, `NearestRobotAssigner`, `RoundRobinAssigner`).
- **Command:** `TaskCommand` (`PickTaskCommand`, `StowTaskCommand`) encapsulating outbound pick and inbound stow workflows in live `Dispatcher` and `TrafficManager` execution.
- **Observer:** `PropertyChangeSupport` in `WarehouseController` pushing model updates to `MainWindow` (`PropertyChangeListener`) via lock-free `AtomicBoolean` Swing EDT coalescing.
- **Factory:** `AgentFactory.createRobot(type, id, x, y)` instantiating `StandardRobot`, `FastRobot`, and `HeavyCarrierRobot`.
- **Template Method:** `Robot.tick(...)` orchestrating recharge/consumption through polymorphic subclass hooks (complemented by `AbstractSimEvent` and `AbstractGridPathfinder`).
- *(Note: `RobotState` is modeled cleanly as a behavioral 9-state Java `enum` rather than separate GoF State classes.)*
- **Direct Peer-to-Peer (P2P) Agent & Station Interactions:**
  - `Robot.tryYieldTo(Robot approaching, Grid grid, Predicate<Point> isOccupied)` lets blocked robots negotiate adjacent sidesteps directly with approaching peers.
  - `Robot.interactWithStation(Station station, SimContext ctx, Consumer<SimContext> onGranted)` and polymorphic `Station` hooks (`acceptStow`, `dispensePick`, `hasStoredItem`, `getServiceDuration`) mediate dock/charger admission and shelf storage without `instanceof` switches.

---

## 2. Configuration & Build Guide

### Prerequisites
- **Java Development Kit (JDK) 17** (`<release>17</release>`)
- **Apache Maven 3.x** (or **Apache NetBeans IDE** with bundled Maven support)

### Option A: Apache NetBeans IDE
1. Open **Apache NetBeans IDE**.
2. Click **File → Open Project...** and select the `warehouse-sim/` folder (NetBeans automatically detects `pom.xml` as a Maven project).
3. Right-click the `warehouse-sim` project node in the Projects tree:
   - **Test:** Runs all 10 JUnit 5 suites (`32/32` passing tests).
   - **Build** (or **Clean and Build**): Compiles Java 17 sources, runs tests, and builds both standard and shaded fat-JAR artifacts under `warehouse-sim/target/`.
   - **Run:** Launches the Swing Mission Control UI (`com.warehouse.App`) directly via `exec-maven-plugin:3.3.0`.

### Option B: Maven CLI & Standalone Shaded JAR
Run commands from inside the Maven module (`cd warehouse-sim`):

```bash
# 1. Execute all 10 JUnit 5 suites (32/32 tests, 0 failures, 0 skipped)
mvn test

# 2. Launch the interactive Swing Mission Control UI
mvn exec:java

# 3. Run full test verification and build the self-contained shaded fat-JAR
mvn package

# 4. Run the standalone shaded fat-JAR anywhere (Jackson Databind bundled)
java -jar target/warehouse-sim-1.0-SNAPSHOT-shaded.jar

# 5. Run headless multi-threaded Genetic Layout Optimizer (--optimize)
mvn exec:java -Dexec.args="--optimize"
java -jar target/warehouse-sim-1.0-SNAPSHOT-shaded.jar --optimize --width 50 --height 50 --robots 20 --generations 10 --out optimized_layout.json
```

*(From the repository root, use `java -jar warehouse-sim/target/warehouse-sim-1.0-SNAPSHOT-shaded.jar`.)*

#### `--optimize` CLI Flags (`com.warehouse.OptimizerRunner`)
| Flag | Short | Default | Description |
| :--- | :--- | :--- | :--- |
| `--width <int>` | `-w` | `50` | Warehouse grid width (tiles) |
| `--height <int>` | `-h` | `50` | Warehouse grid height (tiles) |
| `--robots <int>` | `-r` | `20` | Fleet size evaluated per layout |
| `--generations <int>` | `-g` | `10` | Evolutionary generations |
| `--out <path>` | `-o` | `optimized_layout.json` | Output JSON scenario path |

Positional arguments `<width> <height> <robots> <generations>` are also accepted after `--optimize`.

---

## 3. External Libraries & Project Structure

### Dependencies & Maven Toolchain (`warehouse-sim/pom.xml`)
| Artifact | Version | Scope | Role |
| :--- | :--- | :--- | :--- |
| `com.fasterxml.jackson.core:jackson-databind` | `2.15.2` | `compile` | **Sole runtime external library.** Handles dual-schema JSON scenario parsing/writing and `robotType` preservation without brittle manual JSON parsing. |
| `org.junit.jupiter:junit-jupiter-api` | `5.10.2` | `test` | JUnit 5 Jupiter assertions, annotations, and test API. |
| `org.junit.jupiter:junit-jupiter-engine` | `5.10.2` | `test` | JUnit 5 test execution engine. |

**Pinned Maven Plugins:** `maven-compiler-plugin:3.13.0`, `maven-surefire-plugin:3.2.5`, `maven-jar-plugin:3.4.2`, `maven-shade-plugin:3.5.3` (`shaded` classifier with `Main-Class: com.warehouse.App`), `exec-maven-plugin:3.3.0`.

### Project Structure (Root Launcher + 7 Subpackages)
```text
warehouse-sim/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/warehouse/
    │   │   ├── App.java, OptimizerRunner.java          # Root launcher (GUI & --optimize CLI)
    │   │   ├── model/        (19 files)                # Agents, Stations, Grid, Position, Order, Package, Exceptions
    │   │   ├── des/          (6 files)                 # SimulationEngine, SimContext, SimEvent, CapacityResource, DockDispatcher
    │   │   ├── des/events/   (6 files)                 # 6 concrete DES event subclasses
    │   │   ├── simulation/   (19 files)                # WarehouseController, Strategies, Commands, Dispatcher, TrafficManager, MetricsCollector
    │   │   ├── optimizer/    (2 files)                 # GeneticOptimizer, LayoutChromosome
    │   │   ├── io/           (3 files)                 # ScenarioLoader, ScenarioWriter, checked InvalidScenarioException
    │   │   └── ui/           (9 files)                 # MainWindow, HeaderPanel, SidebarPanel, WarehousePanel, CustomizationPanel, Telemetry tabs
    │   └── resources/scenarios/
    │       ├── mega_warehouse.json                     # Default 70x60 Mega Warehouse (1,156 shelves, 20 docks, 25 chargers)
    │       └── basic_layout1.json                      # Compact starter floor template
    └── test/java/com/warehouse/                        # 10 JUnit 5 suites (32/32 passing tests)
```

---

## 4. Interactive User Guide (Swing Mission Control UI)

The desktop window (`MainWindow`) keeps live controls docked next to the zoomable 2D warehouse floor across five tabs: **`Warehouse Floor`**, **`Live Telemetry`**, **`Fleet Table`**, **`Event Log`**, and **`Advanced Settings`**.

- **Top Toolbar (`HeaderPanel`):**
  - **`Pause` / `Run`** toggles live DES simulation playback; **`Step +1`** advances exactly 1 discrete time unit for step-by-step inspection; **`Reset`** restarts the active scenario from tick `0`.
  - **Zoom (`−`, `Fit`, `+`)** scales the offscreen-cached 2D canvas cleanly to any screen size.
  - **Live KPI Strip:** Displays **`Active Fleet`**, separated **`Queued`** vs. **`In-Flight`** order counters (draining cleanly to `0` in default Finite Batch Mode), **`Completed`**, and **`Throughput (/s)`**.
- **1-Click Scenario Presets (`Live Controls` tab):**
  - **`Balanced (25)`:** 70×60 Mega Warehouse, 25 mixed robots, 200 orders (finite batch).
  - **`Compact Demo`:** 40×30 procedural floor, 14 robots, 60 orders.
  - **`Live Rush Stream`:** 70×60 floor, 35 robots with Continuous Order Stream ON (`12` orders / 100 ticks).
  - **`Heavy Freight`:** 70×60 floor, 28 robots (55% HeavyCarriers, 15% Fast) with 140 `HEAVY` orders.
- **Speed, Order Flow & Live Fleet Scaling:**
  - Adjust **`Speed`** (`1×`–`50×`), toggle **`Stream: OFF/ON`**, inject bursts (**`+20 Orders Now`**), toggle the **`Traffic Heatmap`** overlay, or click **`+1 Fast Robot`**, **`+1 Heavy Robot`**, **`+1 Standard`**, and **`−1 Idle Robot`** to scale the fleet live with zero reset.
- **Hot-Swappable Strategies:**
  - Switch **Routing** (`Highway One-Way A*`, `Bidirectional A*`, `Greedy Best-First`), **Assigner** (`Battery & Specialist Auction`, `Nearest Robot (Greedy)`, `Round-Robin Fair`), and **Order Rule** (`Priority > Lighter > FIFO`, `FIFO`, `Heaviest Payload First`, `Lightest Payload First`) mid-run. Open **`Advanced Settings`** for `Collision & Yield Policy`, battery thresholds, and drain multipliers.
- **8-Brush Interactive Map Builder (`Map Builder` tab):**
  - Select any of the 8 tools—**`Inspect Robot`**, **`Erase to Floor`**, **`Paint Shelf`**, **`Place Charger ⚡`**, **`Inbound Dock`**, **`Outbound Dock`**, **`Drop Fast Robot`**, or **`Drop Heavy Robot`**—and click/drag directly on the running floor (occupied/reserved tiles remain protected, and `HighwayStrategy` re-analyzes corridors live).
  - Generate custom procedural floors (`40×30`, `55×45`, `70×60`, `90×70` with `20%–70%` shelf density) in one click.
- **JSON Save/Load & CSV Export:**
  - **`Load`** and **`Save`** persist full layouts plus polymorphic `robotType` snapshots via `ScenarioLoader`/`ScenarioWriter`.
  - **`CSV`** exports the event log via `MetricsCollector.dumpToCSV` as locale-independent UTF-8 (`Locale.US`) 7-column rows (`Tick,Type,OrderID,Item,Weight,Location,RobotID`).
- **Persistent Robot Inspector:**
  - Click any robot with **`Inspect Robot`** active to highlight its planned waypoint path and view live ID, position, polymorphic class, `RobotState`, assigned order/destination, battery progress bar, and exact power rate (`+charge` / `−drain` per tick).
