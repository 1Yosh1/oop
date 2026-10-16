# Project Kickoff: Amazonia - Autonomous Fulfillment Center Simulation

## Current Status
- Phase: DES Upgrade & Engine Optimization [COMPLETED]
- Maven Path: `/tmp/apache-maven-3.9.6/bin/mvn`
- Verification: 26/26 tests passed (0 failures, 0 errors)

## Key Fixes & Architecture Upgrades
1. **Shelf Fill Ratio & Inventory Model** [COMPLETED]:
   - Shelves start half-full because 50% split reserved empty slots for inbound stow tasks.
   - Dynamic dock allocation integrated with initial inventory seeding.

2. **Outbound Dock Balancing** [COMPLETED]:
   - Bug: `dockIndex = 0` was local variable reset every tick, starving docks 2..9.
   - Fixed with dynamic `DockDispatcher` selecting least loaded and shortest distance across all 10 outbound docks.

3. **Battery Management & Charging** [COMPLETED]:
   - Added proactive charging (<40% after mission) and opportunistic charging (<70% when idle).
   - Added low battery lockout (<20%) in task auction to prevent dead robots.
   - Charging stations actively charge robots to 100% and transition them back to idle fleet.

4. **Discrete Event Simulation (DES) Engine (`com.amazonia.des`)** [COMPLETED]:
   - Built deterministic min-heap `SimulationEngine` (`SimEvent`, `SimContext`).
   - Built `CapacityResource` for resource constraint modeling.
   - Built `DockDispatcher` for dynamic dock allocation.
   - Integrated Hybrid DES into `WarehouseController.tick()`.

5. **GUI & Log Synchronization** [COMPLETED]:
   - Thread-safe snapshot list in `MetricsCollector` preventing race conditions.
   - Added missing event types: `CHARGING_STARTED`, `CHARGING_COMPLETED`, `DOCK_ASSIGNED`, `ORDER_QUEUED`, `ROBOT_DISPATCHED`.
   - Throttled EDT updates using `AtomicBoolean` to eliminate Swing EDT lag and lockstep logs with GUI.
