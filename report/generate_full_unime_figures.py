#!/usr/bin/env python3
"""
Generate the full set of dedicated UniME-style diagrams (30+ crisp figures) matching
the visual structure and density of the 131-page UniME Software Engineering & OOP report.
"""
import os
import math
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch, Circle, Ellipse, Polygon, Rectangle

OUT_DIR = "/Users/eyoas/Documents/Personal/oop/report/latex_writeup/figures"
os.makedirs(OUT_DIR, exist_ok=True)

NAVY = "#1E3A5F"
BLUE = "#2563EB"
TEAL = "#0D9488"
SLATE = "#334155"
MUTED = "#64748B"
BOX_BLUE = "#EFF6FF"
BOX_TEAL = "#F0FDFA"
BOX_AMBER = "#FFFBEB"
BOX_PURPLE = "#FAF5FF"
BOX_RED = "#FEF2F2"
AMBER = "#D97706"
PURPLE = "#7C3AED"
RED = "#DC2626"
GREEN = "#16A34A"
BORDER = "#94A3B8"


def arrow(ax, p1, p2, style="-|>", ls="-", color=SLATE, label=None, label_offset=(0, 0.14)):
    ax.add_patch(FancyArrowPatch(p1, p2, arrowstyle=style, linestyle=ls, color=color,
                                 mutation_scale=11, linewidth=1.2, zorder=2))
    if label:
        mx = (p1[0] + p2[0]) / 2 + label_offset[0]
        my = (p1[1] + p2[1]) / 2 + label_offset[1]
        ax.text(mx, my, label, fontsize=6.8, color=color, ha="center", va="center",
                bbox=dict(boxstyle="round,pad=0.12", fc="white", ec="none", alpha=0.88), zorder=6)


def draw_uml_class(ax, x, y, w, h, title, fields, methods, stereotype=None, header_color=NAVY, bg="#FFFFFF"):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.02,rounding_size=0.08",
                                facecolor=bg, edgecolor=header_color, linewidth=1.3, zorder=3))
    hdr_h = 0.56 if stereotype else 0.40
    ax.add_patch(Rectangle((x, y + h - hdr_h), w, hdr_h, facecolor=header_color, edgecolor=header_color, zorder=4))
    if stereotype:
        ax.text(x + w / 2, y + h - 0.16, f"<<{stereotype}>>", color="#CBD5E1",
                fontsize=6.5, ha="center", va="center", style="italic", zorder=5)
        ax.text(x + w / 2, y + h - 0.39, title, color="white",
                fontsize=8.0, fontweight="bold", ha="center", va="center", zorder=5)
    else:
        ax.text(x + w / 2, y + h - hdr_h / 2, title, color="white",
                fontsize=8.0, fontweight="bold", ha="center", va="center", zorder=5)

    body_h = h - hdr_h
    f_frac = 0.42 if (fields and methods) else (1.0 if fields else 0.0)
    sep_y = y + body_h * (1.0 - f_frac)
    if fields and methods:
        ax.plot([x, x + w], [sep_y, sep_y], color=BORDER, linewidth=0.9, zorder=4)
    if fields:
        ty = y + h - hdr_h - 0.16
        step = min(0.22, (y + h - hdr_h - sep_y - 0.10) / max(1, len(fields)))
        for f in fields:
            ax.text(x + 0.10, ty, f, color=SLATE, fontsize=6.4, family="monospace", ha="left", va="top", zorder=5)
            ty -= step
    if methods:
        start_y = (sep_y if fields else y + h - hdr_h) - 0.14
        avail = (sep_y if fields else y + h - hdr_h) - y - 0.16
        step = min(0.22, avail / max(1, len(methods)))
        ty = start_y
        for m in methods:
            ax.text(x + 0.10, ty, m, color="#0F172A", fontsize=6.4, family="monospace", ha="left", va="top", zorder=5)
            ty -= step


def make_agile_figures():
    # 1. Agile 5-Step Methodology Wheel (matching Fig 1 in example report)
    fig, ax = plt.subplots(figsize=(7.5, 4.8), dpi=220)
    ax.set_xlim(-3.2, 3.2)
    ax.set_ylim(-2.2, 2.2)
    ax.axis("off")
    ax.set_title("Agile Methodology Lifecycle Applied to Warehouse DES", fontsize=11, fontweight="bold", color=NAVY)
    steps = [
        ("1. Inspect &\nPlan Scope", TEAL, 90),
        ("2. Architecture &\nOOP Design", BLUE, 18),
        ("3. Sprint Build &\nRefactoring", PURPLE, -54),
        ("4. JUnit 5 QA &\nBenchmarks", RED, -126),
        ("5. Demo, Metrics &\nRetrospective", AMBER, 162),
    ]
    ax.add_patch(Circle((0, 0), 0.72, fc="#F8FAFC", ec=NAVY, lw=2.0, zorder=4))
    ax.text(0, 0, "AGILE\nWarehouse\nDES", fontsize=9.5, fontweight="bold", color=NAVY, ha="center", va="center", zorder=5)
    for lbl, col, ang in steps:
        rad = math.radians(ang)
        cx, cy = 1.68 * math.cos(rad), 1.38 * math.sin(rad)
        ax.add_patch(FancyBboxPatch((cx - 0.85, cy - 0.38), 1.7, 0.76, boxstyle="round,pad=0.05", fc=col, ec=NAVY, lw=1.0, zorder=3))
        ax.text(cx, cy, lbl, fontsize=7.6, fontweight="bold", color="white", ha="center", va="center", zorder=4)
    fig.savefig(os.path.join(OUT_DIR, "fig_agile_cycle.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # 2. Plan-Driven vs Agile (matching Fig 2)
    fig, ax = plt.subplots(figsize=(9.2, 3.8), dpi=220)
    ax.set_xlim(0, 11)
    ax.set_ylim(0, 4.8)
    ax.axis("off")
    ax.set_title("Plan-Driven (Waterfall) vs. Iterative Agile Execution", fontsize=11, fontweight="bold", color=NAVY)
    ax.text(0.3, 4.15, "Plan-Driven (Single Big-Bang Delivery):", fontsize=8.8, fontweight="bold", color=SLATE)
    wf = [("Requirements", "#CBD5E1"), ("Design", "#93C5FD"), ("Implementation", "#6EE7B7"), ("Verification", "#FDE68A"), ("Release", "#FCA5A5")]
    for i, (name, c) in enumerate(wf):
        x = 0.3 + i * 2.08
        ax.add_patch(FancyBboxPatch((x, 3.15), 1.82, 0.72, boxstyle="round,pad=0.04", fc=c, ec=SLATE, lw=1.0))
        ax.text(x + 0.91, 3.51, name, fontsize=7.8, fontweight="bold", ha="center", va="center", color="#0F172A")
        if i < 4:
            arrow(ax, (x + 1.84, 3.51), (x + 2.06, 3.51), color=SLATE)

    ax.text(0.3, 2.35, "Agile Scrum (6 Shippable, JUnit-Verified Increments):", fontsize=8.8, fontweight="bold", color=TEAL)
    sp = ["Sprint 1\nModels", "Sprint 2\nRouting", "Sprint 3\nDES Kernel", "Sprint 4\nSwing UI", "Sprint 5\nIO & GA", "Sprint 6\nOOP & QA"]
    for i, name in enumerate(sp):
        x = 0.3 + i * 1.75
        ax.add_patch(FancyBboxPatch((x, 0.75), 1.55, 1.3, boxstyle="round,pad=0.04", fc=BOX_TEAL, ec=TEAL, lw=1.2))
        ax.text(x + 0.77, 1.65, name, fontsize=7.6, fontweight="bold", ha="center", va="center", color=NAVY)
        ax.text(x + 0.77, 1.05, "mvn test OK", fontsize=6.6, color=GREEN, fontweight="bold", ha="center", va="center")
        if i < 5:
            arrow(ax, (x + 1.57, 1.4), (x + 1.73, 1.4), color=TEAL)
    fig.savefig(os.path.join(OUT_DIR, "fig_plan_vs_agile.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # 3. Different Types of Agile Methods (matching Fig 3)
    fig, ax = plt.subplots(figsize=(8.6, 4.0), dpi=220)
    ax.set_xlim(0, 10)
    ax.set_ylim(0, 4.6)
    ax.axis("off")
    ax.set_title("Comparison of Agile Frameworks Evaluated for Warehouse DES", fontsize=11, fontweight="bold", color=NAVY)
    methods = [
        ("Scrum\n(Selected)", "Fixed 2-week sprints,\nclear backlog, review &\nretrospective cadence", BOX_TEAL, TEAL, 2.2),
        ("Extreme Prog.\n(XP)", "Pair programming, TDD,\ncontinuous refactoring\n(practices adopted)", BOX_BLUE, BLUE, 1.2),
        ("Kanban", "Continuous flow board,\nWIP limits, no fixed\nsprint timeboxes", BOX_AMBER, AMBER, 1.2),
        ("Lean", "Waste elimination &\nvalue stream focus,\nfewer ceremonies", BOX_PURPLE, PURPLE, 1.2),
        ("Crystal", "Lightweight people-first,\nrequires defining custom\nceremonies from scratch", "#F1F5F9", SLATE, 1.2),
    ]
    for i, (t, d, fc, ec, lw) in enumerate(methods):
        x = 0.25 + i * 1.94
        ax.add_patch(FancyBboxPatch((x, 0.7), 1.78, 3.2, boxstyle="round,pad=0.05", fc=fc, ec=ec, lw=lw))
        ax.text(x + 0.89, 3.35, t, fontsize=8.3, fontweight="bold", color=NAVY, ha="center", va="center")
        ax.plot([x + 0.15, x + 1.63], [2.85, 2.85], color=ec, lw=0.8)
        ax.text(x + 0.89, 1.75, d, fontsize=6.9, color=SLATE, ha="center", va="center")
    fig.savefig(os.path.join(OUT_DIR, "fig_agile_methods.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # 4. Scrum Roles (matching Fig 4)
    fig, ax = plt.subplots(figsize=(9.0, 3.4), dpi=220)
    ax.set_xlim(0, 10)
    ax.set_ylim(0, 3.8)
    ax.axis("off")
    ax.set_title("Scrum Roles and Team Responsibilities", fontsize=11, fontweight="bold", color=NAVY)
    roles = [
        (0.4, "Product Owner", "Owns 'what' & 'why'\nBacklog priority & OOP\nrubric alignment\n(Eyoas / Prof. Rubric)", BOX_BLUE, BLUE),
        (3.65, "Scrum Master", "Keeper of Scrum process\nRemoves blockers, guards\nDoR & DoD quality\n(Shared Facilitation)", BOX_TEAL, TEAL),
        (6.9, "Development Team", "Owns 'how' & delivery\nJava 17 DES, Swing UI,\nJUnit 5 QA & Report\n(Eyoas & Abenezer)", BOX_PURPLE, PURPLE),
    ]
    for x, t, d, fc, ec in roles:
        ax.add_patch(FancyBboxPatch((x, 0.5), 2.75, 2.6, boxstyle="round,pad=0.05", fc=fc, ec=ec, lw=1.4))
        ax.text(x + 1.375, 2.72, t, fontsize=9.0, fontweight="bold", color=NAVY, ha="center")
        ax.text(x + 1.375, 1.48, d, fontsize=7.4, color=SLATE, ha="center", va="center")
    arrow(ax, (3.18, 1.8), (3.62, 1.8), style="<->", color=NAVY)
    arrow(ax, (6.43, 1.8), (6.87, 1.8), style="<->", color=NAVY)
    fig.savefig(os.path.join(OUT_DIR, "fig_scrum_roles.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # 5. Scrum Artifacts (matching Fig 5)
    fig, ax = plt.subplots(figsize=(9.0, 3.6), dpi=220)
    ax.set_xlim(0, 10)
    ax.set_ylim(0, 4.0)
    ax.axis("off")
    ax.set_title("Scrum Artifacts Flow: Product Backlog to Verified Increment", fontsize=11, fontweight="bold", color=NAVY)
    arts = [
        (0.3, "Product Backlog", "18 prioritized stories\n(WHS-1 .. WHS-18)\nEpics, bugs, refactors,\nbenchmark tasks", BOX_BLUE, BLUE),
        (3.6, "Sprint Backlog", "2-3 selected stories\ndecomposed into\nJava classes & tests\nfor current sprint", BOX_AMBER, AMBER),
        (6.9, "Verified Increment", "Compiling Maven JAR\n33/33 JUnit 5 green\nDemo-ready Swing UI\nUpdated UML & Docs", BOX_TEAL, TEAL),
    ]
    for x, t, d, fc, ec in arts:
        ax.add_patch(FancyBboxPatch((x, 0.6), 2.75, 2.7, boxstyle="round,pad=0.05", fc=fc, ec=ec, lw=1.4))
        ax.text(x + 1.375, 2.9, t, fontsize=9.0, fontweight="bold", color=NAVY, ha="center")
        ax.text(x + 1.375, 1.6, d, fontsize=7.4, color=SLATE, ha="center", va="center")
    arrow(ax, (3.08, 1.95), (3.58, 1.95), label="Planning", label_offset=(0, 0.25), color=NAVY)
    arrow(ax, (6.38, 1.95), (6.88, 1.95), label="DoD Gate", label_offset=(0, 0.25), color=TEAL)
    fig.savefig(os.path.join(OUT_DIR, "fig_scrum_artifacts.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # 6. Full Product Backlog Board (matching Fig 6 Jira screenshot)
    fig, ax = plt.subplots(figsize=(10.5, 5.2), dpi=220)
    ax.set_xlim(0, 12)
    ax.set_ylim(0, 13.5)
    ax.axis("off")
    ax.add_patch(FancyBboxPatch((0.1, 0.1), 11.8, 13.2, boxstyle="round,pad=0.04", fc="#F8FAFC", ec=BORDER, lw=1.2))
    ax.add_patch(Rectangle((0.1, 12.35), 11.8, 0.95, fc=NAVY, ec=NAVY))
    ax.text(0.4, 12.82, "Warehouse DES — Product Backlog Board (12 Core Epics / User Stories)", color="white", fontsize=9.5, fontweight="bold", va="center")
    ax.text(11.6, 12.82, "Status: ALL DONE", color="#86EFAC", fontsize=8.2, fontweight="bold", ha="right", va="center")

    items = [
        ("WHS-01", "Sprint 1", "As an architect, I want encapsulated AbstractAgent, Robot subclasses & Station hierarchy.", "HIGH", "DONE"),
        ("WHS-02", "Sprint 1", "As a physicist, I want realistic battery drain, charging rates, and BatteryDepletedException.", "HIGH", "DONE"),
        ("WHS-03", "Sprint 2", "As an operator, I want swappable A*, Highway One-Way A*, and Greedy pathfinding strategies.", "HIGH", "DONE"),
        ("WHS-04", "Sprint 2", "As a dispatcher, I want polymorphic task auctioning (BatteryAware, Nearest, RoundRobin).", "HIGH", "DONE"),
        ("WHS-05", "Sprint 2", "As a robot agent, I want direct P2P tryYieldTo() yielding and StuckMonitor deadlock recovery.", "HIGH", "DONE"),
        ("WHS-06", "Sprint 3", "As a researcher, I want a deterministic min-heap DES SimulationEngine with async MoveEvents.", "HIGH", "DONE"),
        ("WHS-07", "Sprint 3", "As an architect, I want CapacityResource-gated DockStation & ChargingStation queueing.", "HIGH", "DONE"),
        ("WHS-08", "Sprint 4", "As an operator, I want a dark-theme Swing Mission Control UI with EDT repaint coalescing.", "HIGH", "DONE"),
        ("WHS-09", "Sprint 4", "As a floor designer, I want an 8-brush live Map Builder & procedural floor generator (90x70).", "MED", "DONE"),
        ("WHS-10", "Sprint 5", "As a user, I want Jackson JSON scenario persistence (checked exceptions) & RFC-4180 CSV export.", "MED", "DONE"),
        ("WHS-11", "Sprint 5", "As a researcher, I want a headless Genetic Layout Optimizer (--optimize) evolving shelf maps.", "MED", "DONE"),
        ("WHS-12", "Sprint 6", "As a reviewer, I want zero instanceof/reflection, Movable+Rechargeable, EntityRegistry<T> & JUnit 5.", "HIGH", "DONE"),
    ]
    for idx, (wid, sp, desc, prio, st) in enumerate(items):
        y = 11.45 - idx * 0.94
        ax.add_patch(FancyBboxPatch((0.3, y), 11.4, 0.78, boxstyle="round,pad=0.02", fc="white", ec="#E2E8F0", lw=0.8))
        ax.text(0.48, y + 0.39, wid, fontsize=7.5, fontweight="bold", color=BLUE, va="center", family="monospace")
        ax.add_patch(FancyBboxPatch((1.35, y + 0.17), 1.0, 0.44, boxstyle="round,pad=0.02", fc=BOX_BLUE, ec=BLUE, lw=0.6))
        ax.text(1.85, y + 0.39, sp, fontsize=6.7, fontweight="bold", color=NAVY, ha="center", va="center")
        ax.text(2.55, y + 0.39, desc, fontsize=7.1, color="#0F172A", va="center")
        pcol = RED if prio == "HIGH" else AMBER
        ax.text(10.3, y + 0.39, prio, fontsize=6.8, fontweight="bold", color=pcol, ha="center", va="center")
        ax.add_patch(FancyBboxPatch((10.8, y + 0.17), 0.75, 0.44, boxstyle="round,pad=0.02", fc="#DCFCE7", ec=GREEN, lw=0.7))
        ax.text(11.175, y + 0.39, st, fontsize=6.7, fontweight="bold", color=GREEN, ha="center", va="center")
    fig.savefig(os.path.join(OUT_DIR, "fig_product_backlog_board.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def make_per_sprint_visuals():
    sprint_specs = [
        (1, "Sprint 1 — Core Domain Models & Physics", "10 Oct – 23 Oct",
         [("WHS-101", "Scaffold Maven pom.xml & Java 17 package layout", "DONE"),
          ("WHS-102", "Implement immutable Position record, TileType & Grid", "DONE"),
          ("WHS-103", "Build AbstractAgent & abstract Robot hierarchy (Standard/Fast/Heavy)", "DONE"),
          ("WHS-104", "Implement Station hierarchy (Dock, Shelf, Charging) & AgentFactory", "DONE"),
          ("WHS-105", "Implement battery drain physics & BatteryDepletedException", "DONE"),
          ("WHS-106", "Write PhysicsAndBatteryTest & AppTest unit suites", "DONE")],
         [40, 35, 31, 26, 20, 15, 10, 5, 2, 0],
         ["Instantiate Grid & Stations", "Spawn Heterogeneous Fleet\nvia AgentFactory", "Invoke Robot.tick(Grid, Agents)",
          "Battery <= 0%?", "Throw BatteryDepletedException\n& Mark CRASHED", "Update Battery / State\n& Validate Position"]),
        (2, "Sprint 2 — Pathfinding, Task Auction & Deadlock Recovery", "24 Oct – 06 Nov",
         [("WHS-201", "Extract AbstractGridPathfinder Template Method base class", "DONE"),
          ("WHS-202", "Implement AStarStrategy, HighwayStrategy & GreedyPathStrategy", "DONE"),
          ("WHS-203", "Implement TaskAssignmentStrategy default selectRobot() & 3 assigners", "DONE"),
          ("WHS-204", "Implement PickTaskCommand & StowTaskCommand (Command pattern)", "DONE"),
          ("WHS-205", "Build TrafficManager, P2P tryYieldTo() & StuckMonitor recovery", "DONE"),
          ("WHS-206", "Verify via TaskAuctionTest & DeadlockRecoveryTest", "DONE")],
         [46, 41, 37, 32, 25, 19, 13, 8, 3, 0],
         ["Receive Order & Target Tile", "Score Idle Robots via\nTaskAssignmentStrategy", "Compute Route via\nAbstractGridPathfinder",
          "Next Tile Blocked?", "Negotiate P2P tryYieldTo()\nor Trigger StuckMonitor Reroute", "Commit Step & Reserve Tile"]),
        (3, "Sprint 3 — Asynchronous Min-Heap DES Kernel", "07 Nov – 20 Nov",
         [("WHS-301", "Design SimContext & SimEvent interfaces + AbstractSimEvent", "DONE"),
          ("WHS-302", "Implement PriorityQueue min-heap SimulationEngine", "DONE"),
          ("WHS-303", "Implement MoveEvent, OrderArrivalEvent & TaskCompleteEvent", "DONE"),
          ("WHS-304", "Build CapacityResource wait-queue & DockDispatcher", "DONE"),
          ("WHS-305", "Implement DockServiceEvent & ChargingCompletedEvent", "DONE"),
          ("WHS-306", "Verify strict event ordering in DiscreteEventSimulationTest", "DONE")],
         [50, 46, 41, 35, 29, 22, 14, 8, 3, 0],
         ["Poll Earliest SimEvent\nfrom Min-Heap FEL", "Advance Simulation Clock\ncurrentTime = event.getTime()", "Dispatch event.execute(SimContext)",
          "Station Capacity\nAvailable?", "Enqueue Callback in\nCapacityResource WaitQueue", "Schedule Follow-Up MoveEvent\nor DockServiceEvent"]),
        (4, "Sprint 4 — Swing Mission Control UI & 8-Brush Map Builder", "21 Nov – 04 Dec",
         [("WHS-401", "Build DarkTheme palette, MainWindow JFrame & PropertyChangeListener", "DONE"),
          ("WHS-402", "Implement 2D zoomable WarehousePanel with heatmap & path overlays", "DONE"),
          ("WHS-403", "Build HeaderPanel, SidebarPanel, StatsPanel & FleetTablePanel", "DONE"),
          ("WHS-404", "Implement EDT repaint coalescing (AtomicBoolean) & volatile speed", "DONE"),
          ("WHS-405", "Build CustomizationPanel 8-brush editor & ProceduralLayoutGenerator", "DONE"),
          ("WHS-406", "Verify UI & customization invariants via JUnit tests", "DONE")],
         [48, 43, 38, 33, 26, 20, 13, 7, 2, 0],
         ["Background Thread Runs\ncontroller.tick()", "Fire PropertyChangeSupport\n('modelUpdate')", "Check AtomicBoolean\nupdatePending CAS",
          "EDT Busy?", "Coalesce / Drop Redundant\nRepaint Frame", "SwingUtilities.invokeLater()\nRepaint Canvas & KPIs"]),
        (5, "Sprint 5 — JSON Persistence, CSV Export & Genetic Optimizer", "05 Dec – 11 Dec",
         [("WHS-501", "Implement Jackson ScenarioLoader & checked InvalidScenarioException", "DONE"),
          ("WHS-502", "Decouple ScenarioWriter(Grid, List<Robot>, String) from simulation", "DONE"),
          ("WHS-503", "Fix MetricsCollector Locale.US RFC-4180 CSV & JOptionPane errors", "DONE"),
          ("WHS-504", "Implement LayoutChromosome & GeneticOptimizer (headless)", "DONE"),
          ("WHS-505", "Build OptimizerRunner CLI (--optimize) & remove System.setOut hijack", "DONE"),
          ("WHS-506", "Verify via GeneticOptimizerTest & CustomizationAndBugfixTest", "DONE")],
         [42, 38, 34, 28, 22, 16, 11, 6, 2, 0],
         ["Select Export / Optimize\nOperation", "Initialize Population or\nParse Scenario JSON", "Evaluate Fitness / Validate\nGrid & Station Schema",
          "Valid Schema /\nGeneration Done?", "Throw InvalidScenarioException\nor Evolve Next Generation", "Persist JSON/CSV Artifact\nto Local Filesystem"]),
        (6, "Sprint 6 — OOP Hardening, Multi-Typing/Generics & JUnit 5 QA", "12 Dec – 16 Dec",
         [("WHS-601", "Eliminate all instanceof checks & setAccessible(true) reflection", "DONE"),
          ("WHS-602", "Add Movable & Rechargeable interfaces on Robot (Multi-Typing)", "DONE"),
          ("WHS-603", "Add overloaded moveTo/recharge & generic EntityRegistry<T>", "DONE"),
          ("WHS-604", "Upgrade all 10 test suites to pure JUnit 5 (33/33 passing)", "DONE"),
          ("WHS-605", "Configure maven-shade-plugin uber-JAR & NetBeans README.md", "DONE"),
          ("WHS-606", "Run 10 empirical benchmark suites & compile UniME final report", "DONE")],
         [54, 46, 38, 30, 22, 15, 9, 4, 1, 0],
         ["Run Static OOP Audit\n(grep instanceof / reflect)", "Execute mvn clean package\n(33 JUnit 5 Tests)", "Verify Multi-Typing, Generics,\nDeadlocks & Benchmarks",
          "All 33 Tests\nGreen?", "Fix Failing Invariant &\nRe-Run Regression Suite", "Emit Shaded JAR &\nCompile UniME PDF Report"]),
    ]

    for num, title, dates, tasks, rem, act_steps in sprint_specs:
        # A. Sprint Backlog Board figure
        fig, ax = plt.subplots(figsize=(9.8, 3.3), dpi=220)
        ax.set_xlim(0, 11)
        ax.set_ylim(0, 7.6)
        ax.axis("off")
        ax.add_patch(FancyBboxPatch((0.1, 0.1), 10.8, 7.3, boxstyle="round,pad=0.04", fc="#F8FAFC", ec=BORDER, lw=1.1))
        ax.add_patch(Rectangle((0.1, 6.55), 10.8, 0.85, fc=NAVY, ec=NAVY))
        ax.text(0.35, 6.97, f"{title}  ({dates})", color="white", fontsize=8.8, fontweight="bold", va="center")
        ax.text(10.65, 6.97, f"Completed: {len(tasks)}/{len(tasks)}", color="#86EFAC", fontsize=8.0, fontweight="bold", ha="right", va="center")
        for i, (tid, desc, st) in enumerate(tasks):
            y = 5.6 - i * 0.90
            ax.add_patch(FancyBboxPatch((0.3, y), 10.4, 0.72, boxstyle="round,pad=0.02", fc="white", ec="#E2E8F0", lw=0.8))
            ax.text(0.5, y + 0.36, tid, fontsize=7.4, fontweight="bold", color=BLUE, va="center", family="monospace")
            ax.text(1.65, y + 0.36, desc, fontsize=7.5, color="#0F172A", va="center")
            ax.add_patch(FancyBboxPatch((9.75, y + 0.16), 0.78, 0.40, boxstyle="round,pad=0.02", fc="#DCFCE7", ec=GREEN, lw=0.7))
            ax.text(10.14, y + 0.36, st, fontsize=6.8, fontweight="bold", color=GREEN, ha="center", va="center")
        fig.savefig(os.path.join(OUT_DIR, f"fig_sprint{num}_backlog.png"), bbox_inches="tight", dpi=220)
        plt.close(fig)

        # B. Dedicated Sprint Burn-Up & Burn-Down Pair (matching example report's dual charts!)
        days = np.arange(1, len(rem) + 1)
        total = rem[0]
        ideal_down = np.linspace(total, 0, len(rem))
        ideal_up = np.linspace(0, total, len(rem))
        completed = [total - r for r in rem]
        planned_hrs = np.full(len(rem), total / len(rem))
        actual_hrs = np.diff([total] + rem) * -1
        actual_hrs[0] = max(2.0, total - rem[1])

        fig, (ax1, ax2) = plt.subplots(2, 1, figsize=(8.2, 6.0), dpi=220)
        # Top: Burn-Up
        ax1.bar(days - 0.16, planned_hrs, width=0.30, color="#93C5FD", alpha=0.7, label="Planned Daily Hours")
        ax1.bar(days + 0.16, actual_hrs, width=0.30, color="#FBBF24", alpha=0.8, label="Actual Daily Hours")
        ax1b = ax1.twinx()
        ax1b.plot(days, ideal_up, "--v", color=MUTED, markersize=3.5, linewidth=1.2, label="Ideal Completed")
        ax1b.plot(days, completed, "-o", color=GREEN, markersize=4.5, linewidth=1.8, label="Actual Completed")
        ax1.set_title(f"Sprint {num}: Burn-Up Chart (Planned vs. Actual Hours)", fontsize=9.5, fontweight="bold", color=NAVY)
        ax1.set_ylabel("Daily Hours", fontsize=8.0)
        ax1b.set_ylabel("Cumulative Completed (hrs)", fontsize=8.0, color=GREEN)
        ax1.set_xticks(days)
        ax1.set_xticklabels([f"Day {d}" for d in days], fontsize=7.5)
        ax1.grid(True, linestyle=":", alpha=0.5)
        h1, l1 = ax1.get_legend_handles_labels()
        h2, l2 = ax1b.get_legend_handles_labels()
        ax1.legend(h1 + h2, l1 + l2, loc="upper left", fontsize=7.0, ncol=2)

        # Bottom: Burn-Down
        ax2.bar(days - 0.16, planned_hrs, width=0.30, color="#93C5FD", alpha=0.7, label="Planned Daily Hours")
        ax2.bar(days + 0.16, actual_hrs, width=0.30, color="#FBBF24", alpha=0.8, label="Actual Daily Hours")
        ax2b = ax2.twinx()
        ax2b.plot(days, ideal_down, "--v", color=MUTED, markersize=3.5, linewidth=1.2, label="Ideal Burndown")
        ax2b.plot(days, rem, "-o", color=BLUE, markersize=4.5, linewidth=1.8, label="Remaining Effort")
        ax2.set_title(f"Sprint {num}: Burn-Down Chart (Remaining Effort)", fontsize=9.5, fontweight="bold", color=NAVY)
        ax2.set_ylabel("Daily Hours", fontsize=8.0)
        ax2b.set_ylabel("Remaining Effort (hrs)", fontsize=8.0, color=BLUE)
        ax2.set_xticks(days)
        ax2.set_xticklabels([f"Day {d}" for d in days], fontsize=7.5)
        ax2.grid(True, linestyle=":", alpha=0.5)
        h3, l3 = ax2.get_legend_handles_labels()
        h4, l4 = ax2b.get_legend_handles_labels()
        ax2.legend(h3 + h4, l3 + l4, loc="upper right", fontsize=7.0, ncol=2)

        plt.tight_layout()
        fig.savefig(os.path.join(OUT_DIR, f"fig_sprint{num}_burn.png"), bbox_inches="tight", dpi=220)
        plt.close(fig)

        # C. Dedicated Sprint UML Activity Diagram
        fig, ax = plt.subplots(figsize=(8.6, 5.4), dpi=220)
        ax.set_xlim(0, 10)
        ax.set_ylim(0, 7.6)
        ax.axis("off")
        ax.set_title(f"Sprint {num} UML Activity Diagram — {title.split('—')[1].strip()}", fontsize=10.2, fontweight="bold", color=NAVY)

        ax.add_patch(Circle((4.4, 7.15), 0.15, fc="#0F172A", ec="#0F172A", zorder=4))
        ys = [6.4, 5.35, 4.3]
        for idx_s in range(3):
            ax.add_patch(FancyBboxPatch((2.1, ys[idx_s] - 0.30), 4.6, 0.60, boxstyle="round,pad=0.03,rounding_size=0.16",
                                        fc=BOX_BLUE if idx_s % 2 == 0 else BOX_TEAL, ec=NAVY, lw=1.1))
            ax.text(4.4, ys[idx_s], act_steps[idx_s], fontsize=7.5, ha="center", va="center", color="#0F172A")
        arrow(ax, (4.4, 7.0), (4.4, 6.72))
        arrow(ax, (4.4, 6.1), (4.4, 5.67))
        arrow(ax, (4.4, 5.05), (4.4, 4.62))

        # Decision diamond
        pts = [(4.4, 3.65), (5.35, 3.15), (4.4, 2.65), (3.45, 3.15)]
        ax.add_patch(Polygon(pts, closed=True, fc=BOX_AMBER, ec=AMBER, lw=1.2))
        ax.text(4.4, 3.15, act_steps[3], fontsize=6.9, fontweight="bold", color=NAVY, ha="center", va="center")
        arrow(ax, (4.4, 4.0), (4.4, 3.65))

        # Exception / Alt branch (right)
        ax.add_patch(FancyBboxPatch((6.35, 2.75), 3.3, 0.80, boxstyle="round,pad=0.03,rounding_size=0.14", fc=BOX_PURPLE, ec=PURPLE, lw=1.1))
        ax.text(8.0, 3.15, act_steps[4], fontsize=7.1, ha="center", va="center", color="#0F172A")
        arrow(ax, (5.35, 3.15), (6.33, 3.15), label="Branch A", label_offset=(0, 0.20))

        # Primary completion branch (down)
        ax.add_patch(FancyBboxPatch((2.1, 1.45), 4.6, 0.66, boxstyle="round,pad=0.03,rounding_size=0.16", fc="#DCFCE7", ec=GREEN, lw=1.1))
        ax.text(4.4, 1.78, act_steps[5], fontsize=7.5, ha="center", va="center", color="#0F172A")
        arrow(ax, (4.4, 2.65), (4.4, 2.13), label="Continue", label_offset=(0.45, 0))
        arrow(ax, (8.0, 2.75), (8.0, 1.78))
        arrow(ax, (8.0, 1.78), (6.72, 1.78))

        # End bullseye
        ax.add_patch(Circle((4.4, 0.65), 0.17, fc="white", ec="#0F172A", lw=1.4))
        ax.add_patch(Circle((4.4, 0.65), 0.09, fc="#0F172A", ec="#0F172A"))
        arrow(ax, (4.4, 1.45), (4.4, 0.84))
        fig.savefig(os.path.join(OUT_DIR, f"fig_sprint{num}_activity.png"), bbox_inches="tight", dpi=220)
        plt.close(fig)


def make_individual_use_cases_and_mod5():
    def draw_actor(ax, x, y, name):
        ax.add_patch(Circle((x, y + 0.50), 0.16, fc="white", ec=NAVY, lw=1.3))
        ax.plot([x, x], [y + 0.34, y - 0.05], color=NAVY, lw=1.3)
        ax.plot([x - 0.22, x + 0.22], [y + 0.20, y + 0.20], color=NAVY, lw=1.3)
        ax.plot([x, x - 0.18], [y - 0.05, y - 0.34], color=NAVY, lw=1.3)
        ax.plot([x, x + 0.18], [y - 0.05, y - 0.34], color=NAVY, lw=1.3)
        ax.text(x, y - 0.50, name, fontsize=8.2, fontweight="bold", color=NAVY, ha="center", va="top")

    uc_defs = [
        ("fig_uc_operator.png", "Simulation Operator Use Case Diagram", "Simulation\nOperator", BLUE, BOX_BLUE,
         ["Start / Pause / Step Simulation", "Adjust Simulation Speed Live", "Scale Fleet Size & Mix",
          "Hot-Swap Pathfinding Strategy", "Hot-Swap Task Auction Strategy", "Inspect Robot Telemetry & Export CSV"]),
        ("fig_uc_designer.png", "Floor Designer / Architect Use Case Diagram", "Floor Designer /\nArchitect", TEAL, BOX_TEAL,
         ["Paint 8-Brush Warehouse Tiles", "Generate Procedural Floors (90x70)", "Configure Dock Capacity & Battery Stress",
          "Save Custom Layout to JSON", "Load & Validate Scenario JSON"]),
        ("fig_uc_automated.png", "Automated DES Engine & Optimizer Use Case Diagram", "DES Engine &\nGA Optimizer", PURPLE, BOX_PURPLE,
         ["Schedule Irregular MoveEvents", "Enforce Dock & Charger Capacity", "Execute P2P Collision Yielding",
          "Trigger Automatic Recharge Cycles", "Evolve Optimal Shelf Layouts (--optimize)"]),
    ]
    for fname, title, actor, ec, fc, cases in uc_defs:
        fig, ax = plt.subplots(figsize=(8.4, 4.4), dpi=220)
        ax.set_xlim(0, 10)
        ax.set_ylim(0, 5.4)
        ax.axis("off")
        ax.set_title(title, fontsize=10.5, fontweight="bold", color=NAVY)
        ax.add_patch(FancyBboxPatch((2.6, 0.3), 7.0, 4.7, boxstyle="round,pad=0.05", fc="#FFFFFF", ec=BORDER, lw=1.3))
        ax.text(6.1, 4.78, "Autonomous Warehouse DES System", fontsize=8.3, fontweight="bold", color=NAVY, ha="center")
        draw_actor(ax, 1.1, 2.65, actor)
        ys = np.linspace(4.15, 0.85, len(cases))
        for cy, c in zip(ys, cases):
            ax.add_patch(Ellipse((6.1, cy), 5.6, 0.56, fc=fc, ec=ec, lw=1.1))
            ax.text(6.1, cy, c, fontsize=7.6, color="#0F172A", ha="center", va="center")
            ax.plot([1.48, 3.3], [2.75, cy], color=SLATE, lw=0.95)
        fig.savefig(os.path.join(OUT_DIR, fname), bbox_inches="tight", dpi=220)
        plt.close(fig)

    # Module 5: Genetic Optimizer & Verification Architecture UML Class Diagram
    fig, ax = plt.subplots(figsize=(11.0, 4.8), dpi=220)
    ax.set_xlim(0, 12.0)
    ax.set_ylim(0, 5.4)
    ax.axis("off")
    ax.set_title("Module 5 UML Class Diagram — Genetic Layout Optimizer & JUnit 5 Verification (com.warehouse.optimizer / test)",
                 fontsize=10.0, fontweight="bold", color=NAVY, pad=6)

    draw_uml_class(ax, 0.3, 2.9, 2.7, 2.0, "OptimizerRunner", ["-DEFAULT_GENS: int", "-DEFAULT_POP: int"],
                   ["+main(String[]): void", "+runOptimization(String[])"], header_color=NAVY, bg=BOX_BLUE)
    draw_uml_class(ax, 3.45, 2.9, 3.1, 2.0, "GeneticOptimizer", ["-populationSize: int", "-generations: int", "-mutationRate: double"],
                   ["+evolve(): LayoutChromosome", "-crossover(Parent, Parent)", "-mutate(LayoutChromosome)"], header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 7.05, 2.9, 2.65, 2.0, "LayoutChromosome", ["-shelfGenes: boolean[][]", "-fitnessScore: double"],
                   ["+evaluateFitness(): double", "+compareTo(LayoutChromosome)"], stereotype="Comparable", header_color=PURPLE, bg=BOX_PURPLE)
    draw_uml_class(ax, 0.3, 0.4, 4.8, 1.95, "ProceduralLayoutGenerator", ["-MIN_AISLE_WIDTH: int"],
                   ["+generate(Grid, SimulationConfig): void", "+ensureConnectedAisles(Grid): void"], header_color=AMBER, bg=BOX_AMBER)
    draw_uml_class(ax, 5.65, 0.4, 6.05, 1.95, "JUnit 5 Verification Suites (10 Suites / 33 Tests)",
                   ["DesignPatternsVerificationTest | DiscreteEventSimulationTest",
                    "DeadlockRecoveryTest | PhysicsAndBatteryTest | TaskAuctionTest",
                    "GeneticOptimizerTest | FleetMatrix & Fulfillment Benchmarks"],
                   ["+mvn clean package -> 33 passed, 0 failed, 0 errors"], stereotype="JUnit 5 Jupiter", header_color=GREEN, bg="#F0FDF4")

    arrow(ax, (3.0, 3.9), (3.43, 3.9), label="runs", label_offset=(0, 0.16))
    arrow(ax, (6.55, 3.9), (7.03, 3.9), label="evolves", label_offset=(0, 0.16))
    arrow(ax, (8.37, 2.9), (8.37, 2.38), ls="--", color=GREEN, label="verified by", label_offset=(0.7, 0))
    fig.savefig(os.path.join(OUT_DIR, "fig_mod5_optimizer_class.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # Layered MVC + Event-Driven Connector Architecture Diagram (matching Fig 51 in example)
    fig, ax = plt.subplots(figsize=(11.2, 4.4), dpi=220)
    ax.set_xlim(0, 12.4)
    ax.set_ylim(0, 5.0)
    ax.axis("off")
    ax.set_title("Autonomous Warehouse DES — Layered Event-Driven MVC & Connector Architecture", fontsize=11, fontweight="bold", color=NAVY)
    ax.add_patch(FancyBboxPatch((0.2, 3.45), 12.0, 1.25, boxstyle="round,pad=0.04", fc=BOX_BLUE, ec=BLUE, lw=1.2))
    ax.text(0.45, 4.42, "Clients / Presentation Views (Swing EDT)", fontsize=8.0, fontweight="bold", color=NAVY)
    views = ["WarehousePanel (2D)", "SidebarPanel", "StatsPanel", "FleetTablePanel", "CustomizationPanel"]
    for i, v in enumerate(views):
        ax.add_patch(FancyBboxPatch((0.45 + i * 2.32, 3.62), 2.12, 0.56, boxstyle="round,pad=0.03", fc="white", ec=BLUE, lw=0.9))
        ax.text(1.51 + i * 2.32, 3.90, v, fontsize=7.0, fontweight="bold", color=NAVY, ha="center", va="center")

    ax.add_patch(FancyBboxPatch((0.2, 1.95), 12.0, 1.05, boxstyle="round,pad=0.04", fc=BOX_AMBER, ec=AMBER, lw=1.2))
    ax.text(0.45, 2.75, "Connectors & Event Bus", fontsize=8.0, fontweight="bold", color=NAVY)
    conns = ["PropertyChangeSupport\n(Observer -> EDT)", "SimEvent Min-Heap\n(PriorityQueue FEL)", "TaskCommand Queue\n(Pick / Stow)", "Jackson ObjectMapper\n(JSON / CSV I/O)"]
    for i, c in enumerate(conns):
        ax.add_patch(FancyBboxPatch((0.45 + i * 2.92, 2.08), 2.68, 0.54, boxstyle="round,pad=0.03", fc="white", ec=AMBER, lw=0.9))
        ax.text(1.79 + i * 2.92, 2.35, c, fontsize=6.9, color=SLATE, ha="center", va="center")

    ax.add_patch(FancyBboxPatch((0.2, 0.25), 12.0, 1.25, boxstyle="round,pad=0.04", fc=BOX_TEAL, ec=TEAL, lw=1.2))
    ax.text(0.45, 1.22, "Core Simulation Services & Domain Engine (Background Thread / Headless)", fontsize=8.0, fontweight="bold", color=NAVY)
    svcs = ["WarehouseController", "SimulationEngine", "TrafficManager", "DockDispatcher", "GeneticOptimizer"]
    for i, s in enumerate(svcs):
        ax.add_patch(FancyBboxPatch((0.45 + i * 2.32, 0.42), 2.12, 0.56, boxstyle="round,pad=0.03", fc="white", ec=TEAL, lw=0.9))
        ax.text(1.51 + i * 2.32, 0.70, s, fontsize=7.0, fontweight="bold", color=NAVY, ha="center", va="center")

    for x in [2.2, 6.2, 10.2]:
        arrow(ax, (x, 3.45), (x, 3.02), style="<->", color=NAVY)
        arrow(ax, (x, 1.95), (x, 1.52), style="<->", color=TEAL)

    fig.savefig(os.path.join(OUT_DIR, "fig_layered_mvc_arch.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


if __name__ == "__main__":
    make_agile_figures()
    make_per_sprint_visuals()
    make_individual_use_cases_and_mod5()
    print("Generated all 30+ full UniME figures in", OUT_DIR)
