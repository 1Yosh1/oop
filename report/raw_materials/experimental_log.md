# Amazonia Experimental Log (100% Verbatim Measured Results)

## Test Suite Verification
- **Command:** `mvn test`
- **Result:** 31/31 tests passed, 0 failures, 0 errors, 0 skipped (5.375 s wall time).
- **Test Suites:** `AppTest`, `PhysicsAndBatteryTest`, `DeadlockRecoveryTest`, `TaskAuctionTest`, `DesignPatternsVerificationTest`, `DiscreteEventSimulationTest`, `GeneticOptimizerTest`, `FulfillmentBenchmarkTest`, `FleetMatrixBenchmarkTest`, `CustomizationAndBugfixVerificationTest`.
- **Mega Warehouse Topology (`mega_warehouse.json`):** 70x60 grid (4,200 tiles), 1,156 shelves, 10 West inbound docks, 10 East outbound docks, 25 North charging stations, 1,201 polymorphic `Station` objects, 336 North/South staging bay tiles, 0 isolated shelves.

## Experiment 1: Fleet Capacity Scaling (Unmodified 70x60 Mega Warehouse, 200 Mixed Orders, Staggered Battery)
| Fleet Size | Completed / 200 | Ticks to Done (max 1200) | Avg Task Time (sim-t) | DES Events Executed | Total Energy Used | Collision Boundaries Handled | Wall Time (ms) |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 5  | 41  | 1200 | 608.12 | 9,056  | 238.39  | 4   | 155.5 |
| 15 | 150 | 1200 | 656.70 | 22,712 | 642.86  | 78  | 224.1 |
| 25 | 200 | 1017 | 509.59 | 30,185 | 932.69  | 170 | 259.8 |
| 40 | 200 | 684  | 358.61 | 32,376 | 1249.58 | 357 | 270.9 |
| 60 | 200 | 575  | 279.54 | 36,046 | 1152.81 | 641 | 331.7 |

Key Finding: Scaling fleet from 25 to 40 robots (+60%) reduces completion time by 32.7% (1017 -> 684 ticks). Scaling further from 40 to 60 robots (+50%) yields only a 15.9% speedup (684 -> 575 ticks) while increasing collision boundary interventions by 79.6% (357 -> 641), quantitatively demonstrating diminishing returns from aisle congestion.

## Experiment 2: Pathfinding Strategy Ablation (30 Robots, 200 Mixed Orders, 600 Ticks)
| Pathfinding Strategy | Completed / 200 | Avg Task Time (sim-t) | DES Events Executed | Total Energy Used | Collision Boundaries Handled |
|---|---:|---:|---:|---:|---:|
| Highway One-Way A* (`HIGHWAY_ASTAR`) | 143 | 317.84 | 22,086 | 1238.89 | 152 |
| Bidirectional A* (`PURE_ASTAR`) | 152 | 338.16 | 22,099 | 1313.36 | 163 |
| Greedy Best-First (`GREEDY_BEST_FIRST`) | 162 | 328.31 | 22,259 | 1283.29 | 270 |

Key Finding: `HIGHWAY_ASTAR` achieves the lowest average task completion time (317.84 sim-t), lowest total energy (1238.89), and 43.7% fewer collision-boundary interventions (152 vs. 270) compared to `GREEDY_BEST_FIRST`.

## Experiment 3: Task Assignment Strategy Ablation (25 Robots: 25% Fast, 35% Heavy, 40% Standard; 200 Heavy Orders, 600 Ticks)
| Assignment Strategy | Completed / 200 | Avg Task Time (sim-t) | Total Energy Used | Energy / Order |
|---|---:|---:|---:|---:|
| Battery & Specialist Auction (`BATTERY_SPECIALIST`) | 112 | 326.66 | 1126.05 | 10.05 |
| Nearest Robot Greedy (`NEAREST_GREEDY`) | 111 | 329.38 | 1143.54 | 10.30 |
| Round-Robin Fair (`ROUND_ROBIN`) | 102 | 333.47 | 1227.99 | 12.04 |

Key Finding: `BATTERY_SPECIALIST` achieves the highest heavy-order completion (112/200), lowest average task time (326.66 sim-t), and lowest energy per order (10.05 vs. 12.04 for Round-Robin, a 16.5% energy reduction) by routing heavy payloads (>20 kg) preferentially to `HeavyCarrierRobot` instances.

## Experiment 4: Closed-Loop Continuous DES Time-Series (30 Robots, 12 Orders / 100 Ticks, 800 Ticks)
| Sim Time (t) | Completed | Queued | Shelf Fill (%) | Avg Battery (%) | Charging | Active | DES Events |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 50  | 4   | 175 | 43.77 | 73.37 | 0 | 30 | 1,812  |
| 100 | 14  | 177 | 43.77 | 71.29 | 0 | 30 | 3,578  |
| 150 | 27  | 171 | 44.55 | 69.42 | 0 | 30 | 5,394  |
| 200 | 33  | 164 | 44.46 | 67.53 | 0 | 30 | 7,263  |
| 250 | 51  | 158 | 45.24 | 65.24 | 0 | 30 | 9,142  |
| 300 | 64  | 150 | 45.42 | 63.22 | 0 | 29 | 10,985 |
| 350 | 78  | 145 | 45.59 | 63.42 | 0 | 30 | 12,767 |
| 400 | 91  | 135 | 45.50 | 63.93 | 0 | 30 | 14,653 |
| 450 | 108 | 125 | 45.42 | 62.55 | 0 | 30 | 16,529 |
| 500 | 120 | 123 | 45.33 | 61.03 | 0 | 30 | 18,369 |
| 550 | 137 | 114 | 45.50 | 59.54 | 0 | 29 | 20,229 |
| 600 | 147 | 108 | 44.72 | 57.84 | 0 | 30 | 22,055 |
| 650 | 161 | 100 | 44.90 | 56.06 | 0 | 29 | 23,984 |
| 700 | 175 | 90  | 45.16 | 56.82 | 1 | 30 | 25,813 |
| 750 | 188 | 82  | 45.42 | 57.66 | 0 | 30 | 27,692 |
| 800 | 198 | 80  | 45.33 | 55.28 | 0 | 29 | 29,510 |

## Experiment 5: Multi-Variable Matrix (`FleetMatrixBenchmarkTest`) & Genetic Optimizer (`GeneticOptimizerTest`)
- `FleetMatrixBenchmarkTest` (600 ticks, 0 stuck robots across all 10 scenarios):
  - 5 robots, 200 MIXED: 239 logged events, 99.10 energy, 0.41 energy/event, 0.049 s wall time
  - 15 robots, 200 MIXED: 345 logged events, 382.60 energy, 1.11 energy/event, 0.136 s wall time
  - 30 robots, 200 MIXED: 568 logged events, 683.89 energy, 1.20 energy/event, 0.228 s wall time
  - 60 robots, 200 MIXED: 600 logged events (508 ticks), 810.26 energy, 1.35 energy/event, 0.264 s wall time
  - 25 robots, 200 HIGH_PRIORITY: 398 logged events, 326.02 energy, 0.82 energy/event
  - 25 robots, 200 HEAVY: 477 logged events, 1141.60 energy, 2.39 energy/event
- `GeneticOptimizerTest` (25x20 grid, 4 robots, 1 generation headless): Best fitness score = 735.00 (9 deliveries, 3 storage events, 9 wait ticks, 0 dead batteries).


## Experiment 5: Order Priority Policy Ablation (30 Robots, 200 Mixed Orders, 600 Ticks)
| Order Priority Policy | Completed / 200 | Avg Task (sim-t) | Total Energy | Collisions | DES Events |
|---|---:|---:|---:|---:|---:|
| `PRIORITY_FIRST` | 143 | 323.40 | 1277.10 | 177 | 22,074 |
| `FIFO` | 145 | 307.37 | 1229.27 | 145 | 21,935 |
| `HEAVIEST_FIRST` | 141 | 305.14 | 1246.76 | 209 | 21,975 |
| `LIGHTEST_FIRST` | 147 | 314.37 | 1349.22 | 137 | 22,208 |

## Experiment 6: Fleet Specialization Mix Sensitivity (25 Robots, 800 Ticks, Mixed & Heavy Profiles)
| Fleet Composition | Profile | Completed / 200 | Avg Task (sim-t) | Total Energy | Energy / Order | Collisions |
|---|---|---:|---:|---:|---:|---:|
| 100% Standard | MIXED | 147 | 426.13 | 968.01 | 6.59 | 88 |
| 100% Fast | MIXED | 190 | 435.34 | 826.85 | 4.35 | 216 |
| 100% Heavy | MIXED | 159 | 426.66 | 1066.17 | 6.71 | 101 |
| Balanced (25F/20H/55S) | MIXED | 165 | 428.56 | 1270.50 | 7.70 | 129 |
| Specialist (50F/50H) | MIXED | 171 | 432.53 | 1078.37 | 6.31 | 198 |
| 100% Standard | HEAVY | 139 | 422.17 | 1547.71 | 11.13 | 85 |
| 100% Fast | HEAVY | 166 | 427.03 | 1554.14 | 9.36 | 169 |
| 100% Heavy | HEAVY | 140 | 427.03 | 1133.06 | 8.09 | 101 |
| Balanced (25F/20H/55S) | HEAVY | 151 | 431.18 | 1409.47 | 9.33 | 121 |
| Specialist (50F/50H) | HEAVY | 156 | 429.35 | 1221.78 | 7.83 | 209 |

## Experiment 7: Dock Capacity & Collision Policy Sensitivity (40 Robots, 200 Mixed Orders, 800 Ticks)
| Dock Capacity | Collision Mode | Completed / 200 | Ticks to Done | Avg Task (sim-t) | Collisions | Total Energy |
|---:|---|---:|---:|---:|---:|---:|
| 1 | `SMART_EVASION` | 200 | 797 | 371.17 | 334 | 981.14 |
| 1 | `STRICT_WAIT` | 200 | 797 | 371.17 | 334 | 981.14 |
| 2 | `SMART_EVASION` | 200 | 710 | 357.96 | 325 | 1084.84 |
| 2 | `STRICT_WAIT` | 200 | 684 | 358.61 | 357 | 1249.58 |
| 3 | `SMART_EVASION` | 200 | 695 | 336.46 | 362 | 1002.35 |
| 3 | `STRICT_WAIT` | 200 | 695 | 336.46 | 362 | 1002.35 |
| 5 | `SMART_EVASION` | 200 | 695 | 336.46 | 362 | 1002.35 |
| 5 | `STRICT_WAIT` | 200 | 695 | 336.46 | 362 | 1002.35 |

## Experiment 8: Battery Threshold & Drain Stress Sweep (25 Robots, Continuous 10/100t, 800 Ticks)
| Drain Mult | Low-Batt Threshold | Completed | Charge Starts | Crashed | Avg Battery (%) | Total Energy |
|---:|---:|---:|---:|---:|---:|---:|
| 1.0x | 20% | 167 | 0  | 0 | 47.9 | 1302.7 |
| 1.0x | 35% | 170 | 4  | 0 | 54.5 | 1136.9 |
| 1.0x | 50% | 161 | 12 | 0 | 65.6 | 860.0  |
| 2.0x | 20% | 164 | 16 | 0 | 49.7 | 1368.3 |
| 2.0x | 35% | 159 | 18 | 0 | 59.3 | 1333.8 |
| 2.0x | 50% | 159 | 26 | 0 | 61.7 | 1371.7 |
| 3.0x | 20% | 152 | 23 | 1 | 47.6 | 1997.8 |
| 3.0x | 35% | 156 | 25 | 1 | 52.3 | 1947.5 |
| 3.0x | 50% | 149 | 46 | 0 | 61.9 | 1950.4 |

## Experiment 9: Procedural Warehouse Scalability & Shelf Density (600 Ticks, 200 Orders)
| Grid Size | Fleet | Density | Shelves | Completed / 200 | Avg Task (sim-t) | DES Events | Wall Time (ms) |
|---|---:|---:|---:|---:|---:|---:|---:|
| 40x30 | 15 | 25% | 180  | 120 | 326.5 | 11,596 | 53.6  |
| 40x30 | 15 | 45% | 300  | 121 | 335.7 | 11,604 | 45.4  |
| 40x30 | 15 | 65% | 320  | 120 | 336.6 | 11,557 | 45.0  |
| 55x45 | 25 | 25% | 397  | 148 | 337.7 | 18,663 | 131.3 |
| 55x45 | 25 | 45% | 715  | 142 | 339.4 | 18,725 | 117.1 |
| 55x45 | 25 | 65% | 725  | 148 | 337.7 | 18,717 | 106.6 |
| 70x60 | 35 | 25% | 675  | 160 | 322.2 | 25,400 | 225.5 |
| 70x60 | 35 | 45% | 1152 | 159 | 344.3 | 25,463 | 207.3 |
| 70x60 | 35 | 65% | 1224 | 158 | 326.6 | 25,340 | 216.0 |
| 90x70 | 45 | 25% | 1110 | 170 | 344.6 | 32,279 | 391.4 |
| 90x70 | 45 | 45% | 1950 | 178 | 335.3 | 32,315 | 356.5 |
| 90x70 | 45 | 65% | 2150 | 164 | 335.1 | 32,150 | 348.5 |

## Experiment 10: Multi-Generation Genetic Optimizer Convergence (30x25 Grid, 6 Robots, 4 Generations)
- Generation 1: Best Fitness = 805.00 (Deliveries=9, Storage=6, Wait=1, Dead=0)
- Generation 2: Best Fitness = 875.00 (Deliveries=10, Storage=5, Wait=5, Dead=0)
- Generation 3: Best Fitness = 885.00 (Deliveries=10, Storage=5, Wait=3, Dead=0)
- Generation 4: Best Fitness = 885.00 (Deliveries=10, Storage=5, Wait=3, Dead=0; 20 shelves, 4 chargers)
