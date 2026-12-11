# Amazonia: Autonomous Fulfillment Center Discrete Event Simulator

## Authors & Academic Context
- **Authors:** Eyoas Gizachew Zewdie (548192) & Abenezer Mulugeta Anshiso (548718)
- **Institution:** Department of Mathematical and Computer Sciences, Physical Sciences and Earth Sciences (MIFT), University of Messina, Italy
- **Course:** Object-Oriented Programming (Prof. Salvatore Distefano)
- **Codebase:** Java 17 Maven project (`amazonia-sim`, 64+ main Java classes, 10 JUnit test suites, 31/31 tests passing)

## Core Problem Statement
Modern Robotic Mobile Fulfillment Systems (RMFS) face four coupled operational challenges:
1. **Fleet Capacity Planning:** Under-provisioning autonomous mobile robots causes order backlog and SLA violations; over-provisioning causes aisle gridlock, rising collision contention, and diminishing throughput returns.
2. **Aisle Congestion & Dock Bottlenecks:** Naive shortest-path routing triggers nose-to-nose deadlocks in narrow storage pod aisles and at inbound/outbound dock aprons.
3. **Travel Latency & Slotting Inefficiency:** Unstructured storage forces robots to haul high-priority or heavy payloads across the entire warehouse floor.
4. **Energy Depletion & Synchronized Battery Cliffs:** Unmanaged fleets suffer mid-floor battery crashes or synchronized charging stampedes.

## Architecture & Discrete Event Simulation (DES) Mechanism
- **Package Modularity:**
  - `com.amazonia.des` & `com.amazonia.des.events`: Deterministic min-heap `SimulationEngine` (`PriorityQueue<SimEvent>` ordered by `(timestamp, priority, seqId)`), `SimContext`, `AbstractSimEvent`, `CapacityResource`, `DockDispatcher`, and 6 concrete event subclasses: `OrderArrivalEvent`, `TaskStartEvent`, `MoveEvent`, `DockServiceEvent`, `TaskCompleteEvent`, `ChargingCompletedEvent`.
  - `com.amazonia.model`: Immutable `Position` record, `Package` (immutable weight/priority/UUID), `Order` (`Comparable<Order>`), `Grid` (with `validateMoveTarget` throwing `GridCollisionException`), `AbstractAgent`, `Robot`, `StandardRobot`, `FastRobot`, `HeavyCarrierRobot`, `AgentFactory`, `RobotState`, `TileType`, `BatteryDepletedException`, `GridCollisionException`, and polymorphic `Station` hierarchy (`DockStation`, `ChargingStation`, `ShelfStation`).
  - `com.amazonia.simulation`: `WarehouseController` (strictly encapsulated with unmodifiable collection views), `SimulationConfig`, `ProceduralLayoutGenerator`, `Dispatcher`, `TrafficManager`, `StuckMonitor`, `MetricsCollector`, `PathfindingStrategy` (`HighwayStrategy`, `AStarStrategy`, `GreedyPathStrategy`, `ManhattanStrategy`), `TaskAssignmentStrategy` (`BatteryAwareAssigner`, `NearestRobotAssigner`, `RoundRobinAssigner`), and `TaskCommand` (`PickTaskCommand`, `StowTaskCommand`).
  - `com.amazonia.optimizer`: `GeneticOptimizer` and `LayoutChromosome` (evolutionary warehouse layout search).
  - `com.amazonia.io`: `ScenarioLoader`, `ScenarioWriter`, `OrderLoader`, `InvalidScenarioException`.
  - `com.amazonia.ui`: Swing Mission Control dashboard (`MainWindow`, `HeaderPanel`, `SidebarPanel`, `WarehousePanel`, `CustomizationPanel`, `StatsPanel`, `FleetTablePanel`, `MetricsPanel`, `DarkTheme`).

## Key Algorithmic Innovations
1. **Asynchronous Per-Agent DES Scheduling:** Each robot schedules its own `MoveEvent` chain at irregular polymorphic `getStepDuration()` intervals (`FastRobot`: 0.50 unloaded / 0.85 loaded; `StandardRobot`: 1.00 / 1.05; `HeavyCarrierRobot`: 1.00 / 1.15 heavy), interacting with `Station` service durations via `DockServiceEvent`.
2. **Dock Anti-Jam & Cooperative Traffic:** `CapacityResource`-backed `DockDispatcher.selectAvailableDock` caps concurrent approaches (default 2/dock), `HighwayStrategy` enforces strict non-target shelf/dock/charger obstacles and one-way rotary dock exits, `TrafficManager` resolves `GridCollisionException` boundaries via cooperative idle sidestepping and 2-robot lane passes, and idle robots stage in dedicated North/South Staging Bays.
3. **3-Zone ABC/Physics Slotting & Closed-Loop Inventory:** Shelves seed at 45% fill; `HIGH` priority items route to East Hot-Zone shelves near outbound docks, `HEAVY` (>20kg) items route to South Reinforced Zone, and `NORMAL`/`LOW` items route to nearest inbound shelves. Continuous DES arrivals maintain 30%–60% closed-loop shelf fill.
4. **3-Tier Staggered Charging:** Critical lockout (<18%), proactive post-mission charging (<35%), opportunistic idle charging (<70% when surplus free chargers exist), and surge preemption (>=82% wake-up).

## OOP Principles & Design Patterns Covered (With Exact Code Locations)
- **Encapsulation & Information Hiding:** `Position` record, `Package` private final fields, `WarehouseController` returning `Collections.unmodifiableList/Map/Set/Collection` with domain mutation methods (`storeItemOnShelf`, `pickItemFromShelf`, `reserveResource`, `assignOrderToRobot`).
- **Abstraction:** `AbstractAgent`, `Station`, `AbstractSimEvent`, `PathfindingStrategy`, `TaskAssignmentStrategy`, `TaskCommand`.
- **Inheritance & Subtyping:** `AbstractAgent -> Robot -> {StandardRobot, FastRobot, HeavyCarrierRobot}`; `Station -> {DockStation, ChargingStation, ShelfStation}`; `AbstractSimEvent -> 6 DES events`.
- **Polymorphism:** Dynamic dispatch of `getStepDuration()`, `getChargeRatePerTick()`, `getBaseMoveDrain()`, `getWeightDrainFactor()`, `getServiceDuration()`, `computeAwarePath()`, `selectRobot()`, `execute()`.
- **Composition & Reuse:** `Station` composes `CapacityResource`; `Robot` composes `Package` and `Queue<Point>`; `WarehouseController` composes `Grid`, `SimulationEngine`, `DockDispatcher`, `Dispatcher`, `TrafficManager`, and strategies.
- **Design Patterns:** Strategy (`PathfindingStrategy`, `TaskAssignmentStrategy`), State (`RobotState`), Command (`PickTaskCommand`, `StowTaskCommand` executed live), Observer (`PropertyChangeSupport` + `MainWindow`), Factory (`AgentFactory`), Template Method (`Robot.tick` delegating to polymorphic hooks `getChargeRatePerTick`, `getBaseMoveDrain`, `getWeightDrainFactor`).
- **Exceptions, Concurrency & File I/O:** `BatteryDepletedException`, `GridCollisionException`, `InvalidScenarioException`; background simulation worker thread synchronized with Swing EDT via `AtomicBoolean` throttling; Jackson JSON scenario save/load and CSV event log export.

## Customization & Extensibility Guide
- **Live Controls Sidebar:** 4 one-click scenario presets (`Balanced 25`, `Compact Demo 40x30`, `Live Rush Stream`, `Heavy Freight`), `Pause/Run`, `Step +1`, `Reset`, `− / Fit / +` zoom, `Continuous Stream ON/OFF`, `+20 Orders Now`, live `+1 Fast/+1 Heavy/+1 Standard/−1 Idle` scaling without reset, and live algorithm hot-swapping.
- **Map Builder Sidebar:** 8-button interactive floor brush palette (paint shelves, erase floor, place chargers/docks, drop robots live), procedural custom floor generator (dimensions & shelf density), and JSON/CSV Save/Load/Export.
- **Advanced Settings Studio:** Fine-grained sliders for shelf density, dock capacities, fleet percentages, battery thresholds, drain multipliers, and continuous DES arrival rates.
