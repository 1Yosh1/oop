#!/usr/bin/env python3
"""
Publication-quality figure generator for the Amazonia OOP Warehouse DES paper.
Generates:
  1. fig_uml_class.png
  2. fig_uml_sequence.png
  3. fig_fleet_and_ablations.png
  4. fig_closed_loop_des.png
"""

import os
import json
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.patches import FancyBboxPatch, Polygon, FancyArrowPatch

OUT_DIR = "/Users/eyoas/Documents/Personal/oop/report/latex_writeup/figures"
os.makedirs(OUT_DIR, exist_ok=True)

# Global publication styling
plt.rcParams.update({
    "font.family": "sans-serif",
    "font.sans-serif": ["DejaVu Sans", "Helvetica", "Arial"],
    "axes.edgecolor": "#334155",
    "axes.linewidth": 0.9,
    "axes.titlesize": 12.5,
    "axes.titleweight": "bold",
    "axes.labelsize": 11,
    "axes.labelweight": "bold",
    "xtick.labelsize": 9.8,
    "ytick.labelsize": 9.8,
    "legend.fontsize": 9.2,
    "figure.facecolor": "white",
    "axes.facecolor": "white",
    "savefig.facecolor": "white",
    "savefig.dpi": 300,
})

# Color palette (high-contrast, colorblind-friendly academic tones)
NAVY = "#1B365D"
BLUE = "#2563EB"
TEAL = "#0F766E"
EMERALD = "#059669"
CORAL = "#D95F02"
AMBER = "#B45309"
PURPLE = "#6D28D9"
SLATE = "#334155"
MUTED = "#64748B"
LIGHT_BG = "#F8FAFC"


# =============================================================================
# UML Helper Primitives
# =============================================================================
def draw_uml_class(
    ax, x, y, w, h, title, stereotype=None, fields=None, methods=None,
    header_bg="#1E3A5F", header_fg="white", body_bg="#FFFFFF", border_col="#1E3A5F",
    title_fs=8.8, body_fs=7.4
):
    """Draw a clean 3-compartment UML class box anchored at bottom-left (x, y)."""
    fields = fields or []
    methods = methods or []

    # Subtle drop shadow
    shadow = FancyBboxPatch(
        (x + 0.22, y - 0.22), w, h,
        boxstyle="round,pad=0.0,rounding_size=0.45",
        facecolor="#CBD5E1", edgecolor="none", alpha=0.45, zorder=2
    )
    ax.add_patch(shadow)

    # Outer box
    outer = FancyBboxPatch(
        (x, y), w, h,
        boxstyle="round,pad=0.0,rounding_size=0.45",
        facecolor=body_bg, edgecolor=border_col, linewidth=1.2, zorder=3
    )
    ax.add_patch(outer)

    # Header height
    has_stereo = stereotype is not None
    header_h = 2.65 if has_stereo else 1.95
    if not fields and not methods:
        header_h = h

    header_y = y + h - header_h
    header = FancyBboxPatch(
        (x, header_y), w, header_h,
        boxstyle="round,pad=0.0,rounding_size=0.45",
        facecolor=header_bg, edgecolor=border_col, linewidth=1.2, zorder=4
    )
    ax.add_patch(header)

    # Square off bottom corners of header if body exists
    if fields or methods:
        rect_fix = patches.Rectangle(
            (x + 0.05, header_y), w - 0.10, min(0.5, header_h / 2),
            facecolor=header_bg, edgecolor="none", zorder=4
        )
        ax.add_patch(rect_fix)
        ax.plot([x, x + w], [header_y, header_y], color=border_col, lw=1.0, zorder=5)

    # Header text
    if has_stereo:
        ax.text(
            x + w / 2, header_y + header_h - 0.72, f"«{stereotype}»",
            ha="center", va="center", fontsize=body_fs - 0.3,
            color="#E2E8F0" if header_fg == "white" else "#475569",
            style="italic", zorder=6
        )
        ax.text(
            x + w / 2, header_y + 0.85, title,
            ha="center", va="center", fontsize=title_fs, fontweight="bold",
            color=header_fg, zorder=6
        )
    else:
        ax.text(
            x + w / 2, header_y + header_h / 2, title,
            ha="center", va="center", fontsize=title_fs, fontweight="bold",
            color=header_fg, zorder=6
        )

    # Body compartments
    if fields or methods:
        body_h = h - header_h
        n_f = len(fields)
        n_m = len(methods)
        total_lines = max(1, n_f + n_m)
        line_h = body_h / (total_lines + (0.6 if (n_f > 0 and n_m > 0) else 0.35))

        cur_y = header_y - line_h * 0.65
        for f in fields:
            ax.text(
                x + 0.45, cur_y, f,
                ha="left", va="center", fontsize=body_fs, color="#1E293B",
                family="monospace", zorder=6
            )
            cur_y -= line_h

        if n_f > 0 and n_m > 0:
            sep_y = cur_y + line_h * 0.42
            ax.plot([x, x + w], [sep_y, sep_y], color="#94A3B8", lw=0.75, zorder=5)
            cur_y -= line_h * 0.25

        for m in methods:
            ax.text(
                x + 0.45, cur_y, m,
                ha="left", va="center", fontsize=body_fs, color="#0F172A",
                family="monospace", zorder=6
            )
            cur_y -= line_h

    return {
        "top": (x + w / 2, y + h),
        "bottom": (x + w / 2, y),
        "left": (x, y + h / 2),
        "right": (x + w, y + h / 2),
        "x": x, "y": y, "w": w, "h": h
    }


def draw_hollow_triangle(ax, tip_x, tip_y, direction="up", size=0.85, color="#1E293B"):
    """Draw a hollow UML generalization/realization triangle with tip at (tip_x, tip_y)."""
    s = size
    w = size * 0.68
    if direction == "up":
        pts = [(tip_x, tip_y), (tip_x - w, tip_y - s), (tip_x + w, tip_y - s)]
    elif direction == "down":
        pts = [(tip_x, tip_y), (tip_x - w, tip_y + s), (tip_x + w, tip_y + s)]
    elif direction == "left":
        pts = [(tip_x, tip_y), (tip_x + s, tip_y - w), (tip_x + s, tip_y + w)]
    elif direction == "right":
        pts = [(tip_x, tip_y), (tip_x - s, tip_y - w), (tip_x - s, tip_y + w)]
    tri = Polygon(pts, closed=True, facecolor="white", edgecolor=color, linewidth=1.2, zorder=8)
    ax.add_patch(tri)


def draw_filled_diamond(ax, anchor_x, anchor_y, direction="right", size=0.85, color="#1E293B"):
    """Draw a filled UML composition diamond anchored at the owner side."""
    s = size
    w = size * 0.48
    if direction == "right":
        pts = [(anchor_x, anchor_y), (anchor_x + s * 0.65, anchor_y + w),
               (anchor_x + s * 1.3, anchor_y), (anchor_x + s * 0.65, anchor_y - w)]
    elif direction == "left":
        pts = [(anchor_x, anchor_y), (anchor_x - s * 0.65, anchor_y + w),
               (anchor_x - s * 1.3, anchor_y), (anchor_x - s * 0.65, anchor_y - w)]
    elif direction == "up":
        pts = [(anchor_x, anchor_y), (anchor_x + w, anchor_y + s * 0.65),
               (anchor_x, anchor_y + s * 1.3), (anchor_x - w, anchor_y + s * 0.65)]
    elif direction == "down":
        pts = [(anchor_x, anchor_y), (anchor_x + w, anchor_y - s * 0.65),
               (anchor_x, anchor_y - s * 1.3), (anchor_x - w, anchor_y - s * 0.65)]
    dia = Polygon(pts, closed=True, facecolor=color, edgecolor=color, linewidth=1.0, zorder=8)
    ax.add_patch(dia)


def draw_poly_line(ax, pts, linestyle="-", color="#334155", lw=1.25, zorder=5):
    xs = [p[0] for p in pts]
    ys = [p[1] for p in pts]
    ax.plot(xs, ys, linestyle=linestyle, color=color, linewidth=lw, zorder=zorder)


# =============================================================================
# FIGURE 1: UML Class Diagram
# =============================================================================
def generate_uml_class():
    fig, ax = plt.subplots(figsize=(20, 12.6))
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 66)
    ax.axis("off")

    # Main Title
    ax.text(
        50, 64.7, "Autonomous Warehouse DES — Object-Oriented Architecture (UML Class Diagram)",
        ha="center", va="center", fontsize=14.5, fontweight="bold", color=NAVY
    )

    # Package Zones
    zones = [
        (1.0, 35.8, 45.8, 27.2, "com.warehouse.model  (Agent Hierarchy & Factory)", "#EFF6FF", "#93C5FD", "#1D4ED8"),
        (52.2, 35.8, 46.8, 27.2, "com.warehouse.model  (Station Hierarchy & Value Objects)", "#F0FDF4", "#86EFAC", "#047857"),
        (1.0, 4.8, 45.8, 28.8, "com.warehouse.des  (DES Engine & Events)", "#FFF7ED", "#FDBA74", "#C2410C"),
        (52.2, 4.8, 46.8, 28.8, "com.warehouse.simulation  (Controller, Strategies & Commands)", "#FAF5FF", "#D8B4FE", "#6D28D9"),
    ]
    for zx, zy, zw, zh, zlabel, zbg, zedge, zfg in zones:
        zbox = FancyBboxPatch(
            (zx, zy), zw, zh,
            boxstyle="round,pad=0.0,rounding_size=0.8",
            facecolor=zbg, edgecolor=zedge, linewidth=1.2, linestyle="--", zorder=1
        )
        ax.add_patch(zbox)
        ax.text(
            zx + 1.0, zy + zh - 1.15, zlabel,
            ha="left", va="center", fontsize=9.1, fontweight="bold", color=zfg, zorder=2
        )

    # -------------------------------------------------------------------------
    # ZONE 1 (Top-Left): Agent Hierarchy & Factory
    # -------------------------------------------------------------------------
    abs_agent = draw_uml_class(
        ax, 19.2, 54.5, 19.2, 6.2,
        "AbstractAgent", stereotype="abstract",
        fields=["- id: String", "- x: int, y: int"],
        methods=["+ tick(grid, agents)", "+ getPosition(): Position"],
        header_bg="#1E40AF", border_col="#1E40AF"
    )

    robot = draw_uml_class(
        ax, 17.5, 44.3, 22.8, 7.6,
        "Robot", stereotype="abstract",
        fields=["- battery: double, state: RobotState", "- load: Package"],
        methods=["+ getStepDuration() / getTaskAffinity()", "+ tryYieldTo(...) / interactWithStation(...)"],
        header_bg="#2563EB", border_col="#1E40AF", body_fs=6.6
    )

    agent_factory = draw_uml_class(
        ax, 2.0, 46.2, 11.4, 5.2,
        "AgentFactory", stereotype="factory",
        methods=["+ createRobot(", "   type, id, x, y)"],
        header_bg="#334155", border_col="#334155", title_fs=8.3, body_fs=6.9
    )

    std_r = draw_uml_class(
        ax, 2.0, 37.0, 13.8, 4.9,
        "StandardRobot",
        methods=["+ step: 1.00 / 1.05", "+ drain: 0.020 | 0.005/kg"],
        header_bg="#3B82F6", border_col="#1D4ED8", title_fs=8.2, body_fs=6.5
    )
    fast_r = draw_uml_class(
        ax, 17.0, 37.0, 13.8, 4.9,
        "FastRobot",
        methods=["+ step: 0.50 / 0.85", "+ drain: 0.014 | aff: 0.70"],
        header_bg="#3B82F6", border_col="#1D4ED8", title_fs=8.2, body_fs=6.5
    )
    heavy_r = draw_uml_class(
        ax, 32.0, 37.0, 13.8, 4.9,
        "HeavyCarrierRobot",
        methods=["+ step: 1.00 / 1.15", "+ wt: 0.0018/kg | aff: 0.65"],
        header_bg="#3B82F6", border_col="#1D4ED8", title_fs=8.0, body_fs=6.3
    )

    # Inheritance: Robot -> AbstractAgent
    draw_poly_line(ax, [robot["top"], (robot["top"][0], abs_agent["bottom"][1] - 0.85)], color="#1E3A8A")
    draw_hollow_triangle(ax, abs_agent["bottom"][0], abs_agent["bottom"][1], "up", color="#1E3A8A")

    # Inheritance: Subclasses -> Robot
    bus_y1 = 43.0
    draw_poly_line(ax, [(robot["bottom"][0], robot["bottom"][1] - 0.85), (robot["bottom"][0], bus_y1)], color="#1E3A8A")
    draw_hollow_triangle(ax, robot["bottom"][0], robot["bottom"][1], "up", color="#1E3A8A")
    draw_poly_line(ax, [(std_r["top"][0], bus_y1), (heavy_r["top"][0], bus_y1)], color="#1E3A8A")
    for sub in (std_r, fast_r, heavy_r):
        draw_poly_line(ax, [sub["top"], (sub["top"][0], bus_y1)], color="#1E3A8A")

    # Dependency: AgentFactory --creates--> Robot
    ax.annotate(
        "", xy=(robot["left"][0], 48.8), xytext=(agent_factory["right"][0], 48.8),
        arrowprops=dict(arrowstyle="->", linestyle="--", color="#475569", lw=1.2), zorder=6
    )
    ax.text((agent_factory["right"][0] + robot["left"][0]) / 2, 49.45, "«creates»",
            ha="center", va="bottom", fontsize=6.9, style="italic", color="#475569")

    # -------------------------------------------------------------------------
    # ZONE 2 (Top-Right): Station Hierarchy & Value Objects
    # -------------------------------------------------------------------------
    station = draw_uml_class(
        ax, 53.5, 48.2, 22.0, 8.6,
        "Station", stereotype="abstract",
        fields=["- position: Position", "- resource: CapacityResource"],
        methods=["+ getServiceDuration(): double", "+ requestAccess(...) / releaseAccess(...)", "+ acceptStow(...) / dispensePick()"],
        header_bg="#065F46", border_col="#065F46", body_fs=6.6
    )

    cap_res = draw_uml_class(
        ax, 79.5, 54.6, 18.4, 5.9,
        "CapacityResource", stereotype="com.warehouse.des",
        fields=["- capacity: int", "- waitQueue: Queue"],
        methods=["+ acquire(...) / release(ctx)"],
        header_bg="#0F766E", border_col="#065F46", title_fs=8.1, body_fs=6.7
    )

    pos_rec = draw_uml_class(
        ax, 79.5, 47.0, 18.4, 5.8,
        "Position", stereotype="record",
        fields=["+ x: int, y: int"],
        methods=["+ manhattanDistanceTo(o): int"],
        header_bg="#0F766E", border_col="#065F46", title_fs=8.3, body_fs=6.6
    )

    dock_st = draw_uml_class(
        ax, 53.5, 37.2, 14.2, 6.2,
        "DockStation",
        fields=["- direction: Direction"],
        methods=["+ getServiceDuration()", "+ getDirection(): Direction"],
        header_bg="#059669", border_col="#065F46", title_fs=8.2, body_fs=6.6
    )
    chg_st = draw_uml_class(
        ax, 68.6, 37.2, 14.2, 6.2,
        "ChargingStation",
        fields=["(capacity = 1 bay)"],
        methods=["+ getServiceDuration(): 1.0", "+ getTileType(): CHARGING"],
        header_bg="#059669", border_col="#065F46", title_fs=8.2, body_fs=6.5
    )
    shf_st = draw_uml_class(
        ax, 83.7, 37.2, 14.2, 6.2,
        "ShelfStation",
        fields=["- storedPackage: Package"],
        methods=["+ acceptStow() / dispensePick()", "+ hasStoredItem(): boolean"],
        header_bg="#059669", border_col="#065F46", title_fs=8.2, body_fs=6.4
    )

    # Composition: Station ◆── CapacityResource & Position
    draw_filled_diamond(ax, station["right"][0], 54.8, "right", size=0.8, color="#065F46")
    draw_poly_line(ax, [(station["right"][0] + 1.04, 54.8), (77.3, 54.8), (77.3, 57.5), (cap_res["left"][0], 57.5)], color="#065F46")
    ax.text(78.4, 58.1, "1", fontsize=7.2, color="#065F46", ha="center")

    draw_filled_diamond(ax, station["right"][0], 50.2, "right", size=0.8, color="#065F46")
    draw_poly_line(ax, [(station["right"][0] + 1.04, 50.2), (pos_rec["left"][0], 50.2)], color="#065F46")
    ax.text(78.4, 50.8, "1", fontsize=7.2, color="#065F46", ha="center")

    # Inheritance: DockStation, ChargingStation, ShelfStation -> Station
    bus_y2 = 45.2
    draw_poly_line(ax, [(station["bottom"][0], station["bottom"][1] - 0.85), (station["bottom"][0], bus_y2)], color="#065F46")
    draw_hollow_triangle(ax, station["bottom"][0], station["bottom"][1], "up", color="#065F46")
    draw_poly_line(ax, [(dock_st["top"][0], bus_y2), (shf_st["top"][0], bus_y2)], color="#065F46")
    for sub in (dock_st, chg_st, shf_st):
        draw_poly_line(ax, [sub["top"], (sub["top"][0], bus_y2)], color="#065F46")

    # -------------------------------------------------------------------------
    # ZONE 3 (Bottom-Left): DES Engine & Event Hierarchy
    # -------------------------------------------------------------------------
    sim_eng = draw_uml_class(
        ax, 2.0, 23.0, 19.0, 8.2,
        "SimulationEngine",
        fields=["- queue: PriorityQueue<SimEvent>", "- currentTime: double"],
        methods=["+ schedule(e: SimEvent)", "+ step(): boolean", "+ runUntil(t: double)"],
        header_bg="#9A3412", border_col="#9A3412", title_fs=8.5, body_fs=6.9
    )

    sim_evt = draw_uml_class(
        ax, 25.0, 25.4, 20.6, 5.8,
        "SimEvent", stereotype="interface",
        methods=["+ getTimestamp(): double", "+ getPriority(): int", "+ execute(ctx: SimContext)"],
        header_bg="#C2410C", border_col="#9A3412", title_fs=8.5, body_fs=7.0
    )

    abs_evt = draw_uml_class(
        ax, 25.0, 17.6, 20.6, 5.3,
        "AbstractSimEvent", stereotype="abstract",
        fields=["# timestamp: double, seqId: long"],
        methods=["+ compareTo(other: SimEvent): int"],
        header_bg="#EA580C", border_col="#9A3412", title_fs=8.3, body_fs=6.9
    )

    # Composition: SimulationEngine ◆── SimEvent
    draw_filled_diamond(ax, sim_eng["right"][0], 28.2, "right", size=0.8, color="#9A3412")
    draw_poly_line(ax, [(sim_eng["right"][0] + 1.04, 28.2), (sim_evt["left"][0], 28.2)], color="#9A3412")
    ax.text(23.9, 28.8, "0..*", fontsize=7.2, color="#9A3412", ha="center")

    # Realization: AbstractSimEvent ..▷ SimEvent
    draw_poly_line(ax, [abs_evt["top"], (abs_evt["top"][0], sim_evt["bottom"][1] - 0.85)], linestyle="--", color="#9A3412")
    draw_hollow_triangle(ax, sim_evt["bottom"][0], sim_evt["bottom"][1], "up", color="#9A3412")

    # 6 Concrete Events (2 rows x 3 cols)
    evt_names_r1 = ["OrderArrivalEvent", "TaskStartEvent", "MoveEvent"]
    evt_names_r2 = ["DockServiceEvent", "TaskCompleteEvent", "ChargingCompletedEvent"]
    e_boxes_r1, e_boxes_r2 = [], []
    for idx, ename in enumerate(evt_names_r1):
        bx = 2.0 + idx * 14.8
        e_boxes_r1.append(draw_uml_class(
            ax, bx, 11.4, 14.0, 3.0, ename,
            header_bg="#F97316", border_col="#9A3412", title_fs=7.5
        ))
    for idx, ename in enumerate(evt_names_r2):
        bx = 2.0 + idx * 14.8
        e_boxes_r2.append(draw_uml_class(
            ax, bx, 6.2, 14.0, 3.0, ename,
            header_bg="#F97316", border_col="#9A3412", title_fs=7.1
        ))

    # Inheritance tree for 6 events -> AbstractSimEvent
    bus_e1 = 15.8
    draw_poly_line(ax, [(abs_evt["bottom"][0], abs_evt["bottom"][1] - 0.85), (abs_evt["bottom"][0], bus_e1)], color="#9A3412")
    draw_hollow_triangle(ax, abs_evt["bottom"][0], abs_evt["bottom"][1], "up", color="#9A3412")
    draw_poly_line(ax, [(e_boxes_r1[0]["top"][0], bus_e1), (e_boxes_r1[2]["top"][0], bus_e1)], color="#9A3412")
    for b in e_boxes_r1:
        draw_poly_line(ax, [b["top"], (b["top"][0], bus_e1)], color="#9A3412")

    # Vertical trunk from bus_e1 down to row 2 bus (routed in gap between col 0 and col 1, x=16.4)
    bus_e2 = 10.3
    trunk_x = 16.4
    draw_poly_line(ax, [(trunk_x, bus_e1), (trunk_x, bus_e2)], color="#9A3412")
    draw_poly_line(ax, [(e_boxes_r2[0]["top"][0], bus_e2), (e_boxes_r2[2]["top"][0], bus_e2)], color="#9A3412")
    for b in e_boxes_r2:
        draw_poly_line(ax, [b["top"], (b["top"][0], bus_e2)], color="#9A3412")

    # -------------------------------------------------------------------------
    # ZONE 4 (Bottom-Right): WarehouseController, Strategies & Commands
    # -------------------------------------------------------------------------
    ctrl = draw_uml_class(
        ax, 60.5, 22.8, 30.2, 8.4,
        "WarehouseController",
        fields=["- grid: Grid, engine: SimulationEngine", "- dispatcher: Dispatcher, traffic: TrafficManager"],
        methods=["+ tick(): void, + assignOrderToRobot(...)", "+ getRobots() / getStations(): unmodifiable"],
        header_bg="#5B21B6", border_col="#5B21B6", title_fs=8.9, body_fs=6.9
    )

    p_strat = draw_uml_class(
        ax, 53.5, 13.8, 14.4, 5.2,
        "PathfindingStrategy", stereotype="interface",
        methods=["+ computeAwarePath(...)"],
        header_bg="#7C3AED", border_col="#5B21B6", title_fs=7.6, body_fs=6.7
    )
    a_strat = draw_uml_class(
        ax, 68.7, 13.8, 15.2, 5.2,
        "TaskAssignmentStrategy", stereotype="interface",
        methods=["+ calculateBid(...)", "+ default selectRobot(...)"],
        header_bg="#7C3AED", border_col="#5B21B6", title_fs=7.4, body_fs=6.5
    )
    t_cmd = draw_uml_class(
        ax, 84.7, 13.8, 13.2, 5.2,
        "TaskCommand", stereotype="interface",
        methods=["+ execute(): void", "+ getOrigin() / getDest()"],
        header_bg="#7C3AED", border_col="#5B21B6", title_fs=7.6, body_fs=6.5
    )

    # Implementations compact boxes
    p_impl = draw_uml_class(
        ax, 53.5, 6.0, 14.4, 5.4,
        "AbstractGridPathfinder",
        methods=["HighwayStrategy", "AStarStrategy", "GreedyPathStrategy"],
        header_bg="#8B5CF6", border_col="#5B21B6", title_fs=7.1, body_fs=6.7
    )
    a_impl = draw_uml_class(
        ax, 68.7, 6.0, 15.2, 5.4,
        "Assigners",
        methods=["BatteryAwareAssigner", "NearestRobotAssigner", "RoundRobinAssigner"],
        header_bg="#8B5CF6", border_col="#5B21B6", title_fs=7.7, body_fs=6.7
    )
    c_impl = draw_uml_class(
        ax, 84.7, 6.0, 13.2, 5.4,
        "Commands",
        methods=["PickTaskCommand", "StowTaskCommand"],
        header_bg="#8B5CF6", border_col="#5B21B6", title_fs=7.7, body_fs=6.8
    )

    # Composition: WarehouseController ◆── 3 interfaces
    bus_c = 20.8
    draw_filled_diamond(ax, ctrl["bottom"][0], ctrl["bottom"][1], "down", size=0.8, color="#5B21B6")
    draw_poly_line(ax, [(ctrl["bottom"][0], ctrl["bottom"][1] - 1.04), (ctrl["bottom"][0], bus_c)], color="#5B21B6")
    draw_poly_line(ax, [(p_strat["top"][0], bus_c), (t_cmd["top"][0], bus_c)], color="#5B21B6")
    for iface in (p_strat, a_strat, t_cmd):
        draw_poly_line(ax, [iface["top"], (iface["top"][0], bus_c)], color="#5B21B6")

    # Realization: Impl ..▷ Interface
    for impl, iface in ((p_impl, p_strat), (a_impl, a_strat), (c_impl, t_cmd)):
        draw_poly_line(ax, [impl["top"], (impl["top"][0], iface["bottom"][1] - 0.85)], linestyle="--", color="#5B21B6")
        draw_hollow_triangle(ax, iface["bottom"][0], iface["bottom"][1], "up", color="#5B21B6")

    # -------------------------------------------------------------------------
    # Cross-zone Composition / Coordination links (routed in clean central gutters)
    # -------------------------------------------------------------------------
    gutter_x = 49.5
    # WarehouseController -> SimulationEngine (via central gutter x=49.5, entering right of zone label)
    draw_filled_diamond(ax, ctrl["left"][0], 29.8, "left", size=0.8, color=NAVY)
    draw_poly_line(ax, [(ctrl["left"][0] - 1.04, 29.8), (gutter_x, 29.8), (gutter_x, 34.7),
                        (23.2, 34.7), (23.2, 23.0 + 3.2), (sim_eng["right"][0], 23.0 + 3.2)], color=NAVY, lw=1.35)
    ax.text(48.8, 35.0, "engine (1)", ha="right", va="bottom", fontsize=7.2, fontweight="bold", color=NAVY)

    # WarehouseController -> Robot & Station (via vertical gutter x=49.5)
    draw_poly_line(ax, [(gutter_x, 34.7), (gutter_x, 51.0)], color=NAVY, lw=1.35)
    ax.annotate(
        "", xy=(46.8, 44.5), xytext=(gutter_x, 44.5),
        arrowprops=dict(arrowstyle="->", color=NAVY, lw=1.35), zorder=6
    )
    ax.text(gutter_x, 42.6, "0..* Robots", ha="center", va="top", fontsize=6.9, fontweight="bold", color=NAVY,
            bbox=dict(boxstyle="round,pad=0.18", facecolor="white", edgecolor="#CBD5E1", lw=0.7), zorder=7)

    ax.annotate(
        "", xy=(53.5, 51.0), xytext=(gutter_x, 51.0),
        arrowprops=dict(arrowstyle="->", color=NAVY, lw=1.35), zorder=6
    )
    ax.text(gutter_x, 52.3, "0..* Stations", ha="center", va="bottom", fontsize=6.9, fontweight="bold", color=NAVY,
            bbox=dict(boxstyle="round,pad=0.18", facecolor="white", edgecolor="#CBD5E1", lw=0.7), zorder=7)

    # -------------------------------------------------------------------------
    # Legend Bar at Bottom
    # -------------------------------------------------------------------------
    leg_y = 2.0
    leg_box = FancyBboxPatch(
        (16.0, 0.7), 68.0, 2.7,
        boxstyle="round,pad=0.0,rounding_size=0.5",
        facecolor="#F8FAFC", edgecolor="#CBD5E1", linewidth=1.0, zorder=2
    )
    ax.add_patch(leg_box)

    # 1. Inheritance
    draw_poly_line(ax, [(18.5, leg_y), (22.0, leg_y)], color="#1E293B")
    draw_hollow_triangle(ax, 22.85, leg_y, "right", size=0.75, color="#1E293B")
    ax.text(23.8, leg_y, "Inheritance (extends)", va="center", ha="left", fontsize=8.4, color="#1E293B")

    # 2. Realization
    draw_poly_line(ax, [(36.8, leg_y), (40.3, leg_y)], linestyle="--", color="#1E293B")
    draw_hollow_triangle(ax, 41.15, leg_y, "right", size=0.75, color="#1E293B")
    ax.text(42.1, leg_y, "Realization (implements)", va="center", ha="left", fontsize=8.4, color="#1E293B")

    # 3. Composition
    draw_filled_diamond(ax, 56.8, leg_y, "right", size=0.75, color="#1E293B")
    draw_poly_line(ax, [(57.8, leg_y), (61.0, leg_y)], color="#1E293B")
    ax.text(61.8, leg_y, "Composition (owns)", va="center", ha="left", fontsize=8.4, color="#1E293B")

    # 4. Dependency
    ax.annotate("", xy=(75.8, leg_y), xytext=(72.0, leg_y),
                arrowprops=dict(arrowstyle="->", linestyle="--", color="#475569", lw=1.2))
    ax.text(76.5, leg_y, "Dependency", va="center", ha="left", fontsize=8.4, color="#1E293B")

    out_path = os.path.join(OUT_DIR, "fig_uml_class.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight", pad_inches=0.18)
    plt.close(fig)
    print(f"Saved {out_path}")


# =============================================================================
# FIGURE 2: UML Sequence Diagram
# =============================================================================
def generate_uml_sequence():
    fig, ax = plt.subplots(figsize=(17.5, 11.2))
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 68)
    ax.axis("off")

    ax.text(
        50, 66.5, "Asynchronous DES Order Fulfillment & Charging Lifecycle (UML Sequence Diagram)",
        ha="center", va="center", fontsize=14, fontweight="bold", color=NAVY
    )

    # 6 Lifelines
    participants = [
        ("SimulationEngine", "«DES min-heap»", 10.5, "#1E3A5F"),
        ("Dispatcher", "«Auction / Slotting»", 26.5, "#0F766E"),
        ("TaskCommand", "«PickTaskCommand»", 42.5, "#6D28D9"),
        ("Robot", "«Polymorphic Agent»", 58.5, "#2563EB"),
        ("TrafficManager", "«& Grid Validator»", 74.5, "#C2410C"),
        ("Station", "«Dock / Charger»", 90.5, "#047857"),
    ]

    top_y = 59.5
    bot_y = 3.5
    box_w = 13.6
    box_h = 4.2

    px = {}
    for name, stereo, cx, col in participants:
        px[name] = cx
        # Dashed lifeline
        ax.plot([cx, cx], [top_y, bot_y], linestyle="--", color="#94A3B8", lw=1.3, zorder=1)
        # Top participant box
        box = FancyBboxPatch(
            (cx - box_w / 2, top_y), box_w, box_h,
            boxstyle="round,pad=0.0,rounding_size=0.45",
            facecolor=col, edgecolor=col, lw=1.2, zorder=4
        )
        ax.add_patch(box)
        ax.text(cx, top_y + box_h - 1.15, stereo, ha="center", va="center", fontsize=7.4, style="italic", color="#E2E8F0", zorder=5)
        ax.text(cx, top_y + 1.35, name, ha="center", va="center", fontsize=8.9, fontweight="bold", color="white", zorder=5)

        # Bottom participant box (mirror for readability)
        bbox = FancyBboxPatch(
            (cx - box_w / 2, bot_y - 2.6), box_w, 2.5,
            boxstyle="round,pad=0.0,rounding_size=0.35",
            facecolor="#F1F5F9", edgecolor=col, lw=1.1, zorder=4
        )
        ax.add_patch(bbox)
        ax.text(cx, bot_y - 1.35, name, ha="center", va="center", fontsize=8.2, fontweight="bold", color=col, zorder=5)

    # Activation bars (x_center, y_bottom, y_top, color)
    activations = [
        ("SimulationEngine", 6.0, 57.5, "#CBD5E1"),
        ("Dispatcher", 50.0, 57.0, "#CCFBF1"),
        ("TaskCommand", 41.2, 54.0, "#EDE9FE"),
        ("Robot", 26.2, 44.5, "#DBEAFE"),
        ("Robot", 6.2, 19.5, "#DBEAFE"),
        ("TrafficManager", 30.8, 34.8, "#FFEDD5"),
        ("Station", 20.5, 25.8, "#D1FAE5"),
        ("Station", 8.2, 13.8, "#D1FAE5"),
    ]
    for name, yb, yt, col in activations:
        cx = px[name]
        rect = patches.Rectangle((cx - 0.65, yb), 1.3, yt - yb, facecolor=col, edgecolor="#475569", lw=0.85, zorder=3)
        ax.add_patch(rect)

    # UML Combined Fragments (loop & opt frames)
    def draw_fragment(x0, y0, w, h, tag, cond, bg_col, edge_col):
        fr = patches.Rectangle((x0, y0), w, h, facecolor=bg_col, edgecolor=edge_col, lw=1.2, linestyle="-", alpha=0.32, zorder=2)
        ax.add_patch(fr)
        fr_border = patches.Rectangle((x0, y0), w, h, facecolor="none", edgecolor=edge_col, lw=1.2, zorder=6)
        ax.add_patch(fr_border)
        # Pentagon tag
        tw = 6.2
        th = 2.05
        pent = Polygon(
            [(x0, y0 + h), (x0 + tw, y0 + h), (x0 + tw, y0 + h - th * 0.65),
             (x0 + tw - 0.9, y0 + h - th), (x0, y0 + h - th)],
            closed=True, facecolor=edge_col, edgecolor=edge_col, zorder=7
        )
        ax.add_patch(pent)
        ax.text(x0 + tw * 0.45, y0 + h - th * 0.5, tag, ha="center", va="center", fontsize=8.0, fontweight="bold", color="white", zorder=8)
        ax.text(x0 + tw + 2.5, y0 + h - th * 0.5, f"[{cond}]", ha="left", va="center", fontsize=8.1, fontweight="bold", color=edge_col,
                bbox=dict(boxstyle="round,pad=0.16", facecolor="white", edgecolor="none", alpha=0.92), zorder=8)

    # Loop fragment for per-robot MoveEvent chain
    draw_fragment(3.5, 26.5, 78.5, 13.2, "loop", "until robot reaches target Shelf or DockStation", "#FFF7ED", "#C2410C")

    # Opt fragment for 3-tier staggered charging
    draw_fragment(3.5, 5.2, 93.5, 11.4, "opt", "battery < 35% (or < 70% opportunistic with surplus free chargers)", "#ECFDF5", "#047857")

    # Message helper
    def draw_msg(src, dst, y, label, dashed=False, color="#1E293B"):
        x1 = px[src]
        x2 = px[dst]
        # Offset slightly to activation bar edge
        if x2 > x1:
            x1_o, x2_o = x1 + 0.65, x2 - 0.65
        else:
            x1_o, x2_o = x1 - 0.65, x2 + 0.65
        style = "->" if not dashed else "->"
        ls = "--" if dashed else "-"
        ax.annotate(
            "", xy=(x2_o, y), xytext=(x1_o, y),
            arrowprops=dict(arrowstyle=style, linestyle=ls, color=color, lw=1.45, mutation_scale=13),
            zorder=8
        )
        mid_x = (x1_o + x2_o) / 2
        ax.text(
            mid_x, y + 0.55, label,
            ha="center", va="bottom", fontsize=8.1, fontweight="bold", color=color,
            bbox=dict(boxstyle="round,pad=0.14", facecolor="white", edgecolor="none", alpha=0.88),
            zorder=9
        )

    # Phase 1: Order Arrival & Assignment
    draw_msg("SimulationEngine", "Dispatcher", 55.8, "1: OrderArrivalEvent.execute(ctx)", color=NAVY)
    draw_msg("Dispatcher", "TaskCommand", 53.0, "2: new PickTaskCommand(ctrl, worker, order, ...)", color="#0F766E")
    draw_msg("Dispatcher", "SimulationEngine", 50.2, "3: schedule(TaskStartEvent, t)", dashed=True, color="#0F766E")

    # Phase 2: Command Execution & Pathing
    draw_msg("SimulationEngine", "TaskCommand", 46.8, "4: TaskStartEvent -> pickCmd.execute()", color="#6D28D9")
    draw_msg("TaskCommand", "Robot", 43.9, "5: startPicking(shelf) & computeAwarePath()", color="#6D28D9")
    draw_msg("TaskCommand", "SimulationEngine", 41.2, "6: schedule(MoveEvent, t + dt_step)", dashed=True, color="#6D28D9")

    # Phase 3: Movement Loop
    draw_msg("SimulationEngine", "Robot", 36.4, "7: MoveEvent.execute(ctx)", color="#1D4ED8")
    draw_msg("Robot", "TrafficManager", 33.8, "8: Grid.validateMoveTarget(nextPos)", color="#C2410C")
    draw_msg("TrafficManager", "Robot", 31.1, "9: OK / blocker.tryYieldTo(r) on GridCollisionException", dashed=True, color="#C2410C")
    draw_msg("Robot", "SimulationEngine", 28.1, "10: schedule(MoveEvent, t + robot.getStepDuration())", dashed=True, color="#1D4ED8")

    # Phase 4: Dock Service & Completion
    draw_msg("SimulationEngine", "Station", 24.3, "11: DockServiceEvent -> interactWithStation() & stow/pick", color="#047857")
    draw_msg("Station", "SimulationEngine", 21.3, "12: schedule(TaskCompleteEvent, t + getServiceDuration())", dashed=True, color="#047857")
    draw_msg("SimulationEngine", "Robot", 18.2, "13: TaskCompleteEvent -> releaseDock(), logMetric(), checkBattery()", color=NAVY)

    # Phase 5: Optional Staggered Charging
    draw_msg("Robot", "Station", 12.6, "14: routeToCharger() & chargerStation.requestAccess(...)", color="#047857")
    draw_msg("Station", "SimulationEngine", 9.8, "15: schedule(ChargingCompletedEvent, t + dt_charge)", dashed=True, color="#047857")
    draw_msg("SimulationEngine", "Robot", 6.9, "16: ChargingCompletedEvent -> releaseAccess(), state=IDLE", color=NAVY)

    out_path = os.path.join(OUT_DIR, "fig_uml_sequence.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight", pad_inches=0.18)
    plt.close(fig)
    print(f"Saved {out_path}")


# =============================================================================
# FIGURE 3: Fleet Capacity Scaling & Strategy Ablations (3-Panel)
# =============================================================================
def generate_fleet_and_ablations():
    fig, axes = plt.subplots(1, 3, figsize=(17.2, 5.4))
    plt.subplots_adjust(wspace=0.38)

    # -------------------------------------------------------------------------
    # Panel (a): Fleet Scaling (Exp 1)
    # -------------------------------------------------------------------------
    ax1 = axes[0]
    fleet = np.array([5, 15, 25, 40, 60])
    ticks = np.array([1200, 1200, 1017, 684, 575])
    collisions = np.array([4, 78, 170, 357, 641])

    ax1.axhline(1200, color="#94A3B8", linestyle=":", lw=1.2, zorder=1)
    ax1.text(39.0, 1218, "Horizon Cap (1200)", ha="center", va="bottom", fontsize=8.0, color="#64748B", style="italic")

    l1, = ax1.plot(fleet, ticks, color=NAVY, marker="o", ms=7.2, lw=2.3, label="Ticks to Done", zorder=4)
    ax1.set_xlabel("Fleet Size (Robots)")
    ax1.set_ylabel("Ticks to Done (sim-t)", color=NAVY)
    ax1.tick_params(axis="y", labelcolor=NAVY)
    ax1.set_xticks(fleet)
    ax1.set_xlim(1, 66)
    ax1.set_ylim(0, 1450)
    ax1.grid(True, linestyle="--", alpha=0.32, zorder=0)

    # Annotations for Ticks to Done
    ax1.annotate("1200*\n(41/200)", (5, 1200), xytext=(5.5, 1250), ha="center", va="bottom",
                 fontsize=7.6, fontweight="bold", color=NAVY)
    ax1.annotate("1200*\n(150/200)", (15, 1200), xytext=(18.5, 1250), ha="center", va="bottom",
                 fontsize=7.6, fontweight="bold", color=NAVY)
    ax1.annotate("1017", (25, 1017), xytext=(26.0, 1058), ha="left", va="bottom",
                 fontsize=8.3, fontweight="bold", color=NAVY)
    ax1.annotate("684", (40, 684), xytext=(39.2, 735), ha="center", va="bottom",
                 fontsize=8.3, fontweight="bold", color=NAVY)
    ax1.annotate("575", (60, 575), xytext=(59.5, 485), ha="center", va="top",
                 fontsize=8.3, fontweight="bold", color=NAVY)

    ax1_r = ax1.twinx()
    l2, = ax1_r.plot(fleet, collisions, color=CORAL, marker="s", ms=6.5, lw=2.1, linestyle="--",
                     label="Collision Boundaries", zorder=3)
    ax1_r.set_ylabel("Collision Boundaries Handled", color=CORAL)
    ax1_r.tick_params(axis="y", labelcolor=CORAL)
    ax1_r.set_ylim(0, 810)

    # Annotations for Collisions
    coll_offsets = [(5, 4, (5, 34), "center"), (15, 78, (15, 108), "center"),
                    (25, 170, (26.5, 130), "left"), (40, 357, (42.0, 305), "left"),
                    (60, 641, (57.5, 675), "center")]
    for fx, fy, (tx, ty), ha in coll_offsets:
        ax1_r.annotate(str(fy), (fx, fy), xytext=(tx, ty), ha=ha, va="bottom",
                       fontsize=8.2, fontweight="bold", color=CORAL)

    ax1.legend([l1, l2], ["Ticks to Done", "Collision Boundaries"], loc="center left",
               bbox_to_anchor=(0.02, 0.50), frameon=True, facecolor="white", framealpha=0.95, edgecolor="#CBD5E1", fontsize=8.4)
    ax1.set_title("(a) Fleet Capacity Scaling (Exp. 1)")
    ax1.spines["top"].set_visible(False)
    ax1_r.spines["top"].set_visible(False)

    # -------------------------------------------------------------------------
    # Panel (b): Pathfinding Strategy Ablation (Exp 2)
    # -------------------------------------------------------------------------
    ax2 = axes[1]
    strats = ["Highway\nA*", "Bidirectional\nA*", "Greedy\nBest-First"]
    avg_time = [317.84, 338.16, 328.31]
    coll_b = [152, 163, 270]
    x = np.arange(len(strats))
    w = 0.34

    b1 = ax2.bar(x - w / 2, avg_time, width=w, color=TEAL, edgecolor="#064E3B", lw=0.8,
                 label="Avg Task Time (sim-t)", zorder=3)
    ax2.set_ylabel("Avg Task Time (sim-t)", color=TEAL)
    ax2.tick_params(axis="y", labelcolor=TEAL)
    ax2.set_ylim(0, 500)
    ax2.set_xticks(x)
    ax2.set_xticklabels(strats)
    ax2.grid(True, axis="y", linestyle="--", alpha=0.32, zorder=0)

    ax2_r = ax2.twinx()
    b2 = ax2_r.bar(x + w / 2, coll_b, width=w, color=CORAL, edgecolor="#9A3412", lw=0.8,
                   alpha=0.9, label="Collision Boundaries", zorder=3)
    ax2_r.set_ylabel("Collision Boundaries Handled", color=CORAL)
    ax2_r.tick_params(axis="y", labelcolor=CORAL)
    ax2_r.set_ylim(0, 420)

    for rect, val in zip(b1, avg_time):
        ax2.text(rect.get_x() + rect.get_width() / 2, val + 8, f"{val:.2f}",
                 ha="center", va="bottom", fontsize=8.2, fontweight="bold", color=TEAL)
    for rect, val in zip(b2, coll_b):
        ax2_r.text(rect.get_x() + rect.get_width() / 2, val + 6, f"{val}",
                   ha="center", va="bottom", fontsize=8.2, fontweight="bold", color=CORAL)

    # Callout for -43.7% collisions directly above the Highway A* orange bar (zero crossings)
    ax2_r.annotate(
        "-43.7% collisions\nvs. Greedy",
        xy=(0 + w / 2, 174), xytext=(0.24, 342),
        ha="center", va="bottom", fontsize=8.0, fontweight="bold", color="#9A3412",
        bbox=dict(boxstyle="round,pad=0.25", facecolor="#FFF7ED", edgecolor=CORAL, lw=0.9),
        arrowprops=dict(arrowstyle="->", color=CORAL, lw=1.25)
    )

    ax2.legend([b1, b2], ["Avg Task Time (sim-t)", "Collision Boundaries"], loc="upper right",
               frameon=True, facecolor="white", framealpha=0.94, edgecolor="#CBD5E1", fontsize=8.2)
    ax2.set_title("(b) Pathfinding Strategy Ablation (Exp. 2)")
    ax2.spines["top"].set_visible(False)
    ax2_r.spines["top"].set_visible(False)

    # -------------------------------------------------------------------------
    # Panel (c): Task Assignment Ablation — Heavy Orders (Exp 3)
    # -------------------------------------------------------------------------
    ax3 = axes[2]
    assigners = ["Battery &\nSpecialist", "Nearest\nGreedy", "Round-\nRobin"]
    energy_per_order = [10.05, 10.30, 12.04]
    completed_heavy = ["112/200", "111/200", "102/200"]
    bar_colors = [EMERALD, "#64748B", "#94A3B8"]
    edge_colors = ["#065F46", "#334155", "#475569"]

    xc = np.arange(len(assigners))
    bars = ax3.bar(xc, energy_per_order, width=0.52, color=bar_colors, edgecolor=edge_colors, lw=1.0, zorder=3)
    ax3.set_ylabel("Energy per Completed Order")
    ax3.set_xticks(xc)
    ax3.set_xticklabels(assigners)
    ax3.set_ylim(0, 15.2)
    ax3.grid(True, axis="y", linestyle="--", alpha=0.32, zorder=0)

    for rect, val, comp in zip(bars, energy_per_order, completed_heavy):
        cx = rect.get_x() + rect.get_width() / 2
        ax3.text(cx, val + 0.25, f"{val:.2f}", ha="center", va="bottom",
                 fontsize=9.2, fontweight="bold", color="#0F172A")
        ax3.text(cx, val * 0.50, f"Done:\n{comp}", ha="center", va="center",
                 fontsize=8.2, fontweight="bold", color="white")

    # Callout for -16.5% energy vs Round-Robin
    ax3.annotate(
        "-16.5% energy/order\nvs. Round-Robin",
        xy=(0, 10.95), xytext=(0.95, 13.1),
        ha="center", va="bottom", fontsize=8.3, fontweight="bold", color="#065F46",
        bbox=dict(boxstyle="round,pad=0.25", facecolor="#ECFDF5", edgecolor=EMERALD, lw=0.9),
        arrowprops=dict(arrowstyle="->", color=EMERALD, lw=1.3)
    )

    ax3.set_title("(c) Assignment Ablation: Heavy Orders (Exp. 3)")
    ax3.spines["top"].set_visible(False)
    ax3.spines["right"].set_visible(False)

    out_path = os.path.join(OUT_DIR, "fig_fleet_and_ablations.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight", pad_inches=0.16)
    plt.close(fig)
    print(f"Saved {out_path}")


# =============================================================================
# FIGURE 4: Closed-Loop Continuous DES Time-Series (Exp 4, 2-Panel)
# =============================================================================
def generate_closed_loop_des():
    t = np.array([50, 100, 150, 200, 250, 300, 350, 400, 450, 500, 550, 600, 650, 700, 750, 800])
    completed = np.array([4, 14, 27, 33, 51, 64, 78, 91, 108, 120, 137, 147, 161, 175, 188, 198])
    queued = np.array([175, 177, 171, 164, 158, 150, 145, 135, 125, 123, 114, 108, 100, 90, 82, 80])
    shelf_fill = np.array([43.77, 43.77, 44.55, 44.46, 45.24, 45.42, 45.59, 45.50,
                           45.42, 45.33, 45.50, 44.72, 44.90, 45.16, 45.42, 45.33])
    avg_batt = np.array([73.37, 71.29, 69.42, 67.53, 65.24, 63.22, 63.42, 63.93,
                         62.55, 61.03, 59.54, 57.84, 56.06, 56.82, 57.66, 55.28])

    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(15.6, 5.1))
    plt.subplots_adjust(wspace=0.25)

    # -------------------------------------------------------------------------
    # Panel (a): Completed Orders & Queued Backlog
    # -------------------------------------------------------------------------
    ax1.plot(t, completed, color=NAVY, marker="o", ms=6.0, lw=2.3, label="Completed Orders", zorder=4)
    ax1.plot(t, queued, color=CORAL, marker="s", ms=5.8, lw=2.2, linestyle="--", label="Queued Backlog", zorder=3)

    ax1.set_xlabel("Simulated Time (t)")
    ax1.set_ylabel("Order Count")
    ax1.set_xlim(25, 835)
    ax1.set_ylim(-5, 222)
    ax1.set_xticks(np.arange(100, 850, 100))
    ax1.grid(True, linestyle="--", alpha=0.32, zorder=0)

    # Endpoint annotations
    ax1.annotate("4", (50, 4), xytext=(50, 16), ha="center", fontsize=8.5, fontweight="bold", color=NAVY)
    ax1.annotate("198", (800, 198), xytext=(785, 206), ha="center", fontsize=8.8, fontweight="bold", color=NAVY)
    ax1.annotate("175", (50, 175), xytext=(50, 187), ha="center", fontsize=8.5, fontweight="bold", color=CORAL)
    ax1.annotate("80", (800, 80), xytext=(795, 63), ha="center", fontsize=8.8, fontweight="bold", color=CORAL)

    # Crossover annotation
    ax1.axvline(505, color="#94A3B8", linestyle=":", lw=1.1, zorder=1)
    ax1.annotate(
        "Throughput overtakes\nbacklog (t ≈ 505)",
        xy=(505, 122), xytext=(330, 182),
        ha="center", va="bottom", fontsize=8.2, fontweight="bold", color=SLATE,
        bbox=dict(boxstyle="round,pad=0.24", facecolor="#F8FAFC", edgecolor="#94A3B8", lw=0.85),
        arrowprops=dict(arrowstyle="->", color=SLATE, lw=1.1)
    )

    ax1.legend(loc="lower right", frameon=True, facecolor="white", framealpha=0.94, edgecolor="#CBD5E1")
    ax1.set_title("(a) Continuous DES Throughput & Queued Backlog")
    ax1.spines["top"].set_visible(False)
    ax1.spines["right"].set_visible(False)

    # -------------------------------------------------------------------------
    # Panel (b): Shelf Occupancy & Avg Fleet Battery
    # -------------------------------------------------------------------------
    ax2.axhspan(30, 60, color=EMERALD, alpha=0.11, zorder=0, label="Shelf Target Band (30%–60%)")
    ax2.axhline(30, color=EMERALD, linestyle=":", lw=0.9, alpha=0.65, zorder=1)
    ax2.axhline(60, color=EMERALD, linestyle=":", lw=0.9, alpha=0.65, zorder=1)

    ax2.plot(t, shelf_fill, color=TEAL, marker="^", ms=6.0, lw=2.2, label="Shelf Occupancy (%)", zorder=4)
    ax2.plot(t, avg_batt, color=PURPLE, marker="o", ms=5.8, lw=2.2, label="Avg Fleet Battery (%)", zorder=5)

    ax2.set_xlabel("Simulated Time (t)")
    ax2.set_ylabel("Percentage (%)")
    ax2.set_xlim(25, 835)
    ax2.set_ylim(24, 83)
    ax2.set_xticks(np.arange(100, 850, 100))
    ax2.grid(True, linestyle="--", alpha=0.32, zorder=0)

    # Annotations
    ax2.annotate("73.37%", (50, 73.37), xytext=(55, 76.5), ha="left", fontsize=8.4, fontweight="bold", color=PURPLE)
    ax2.annotate("55.28%", (800, 55.28), xytext=(784, 49.6), ha="center", fontsize=8.4, fontweight="bold", color=PURPLE)
    ax2.annotate("43.77%", (50, 43.77), xytext=(55, 38.0), ha="left", fontsize=8.4, fontweight="bold", color=TEAL)
    ax2.annotate("45.33%", (800, 45.33), xytext=(785, 39.2), ha="center", fontsize=8.4, fontweight="bold", color=TEAL)

    # Charging rebound annotation at t=700 -> 750
    ax2.annotate(
        "Staggered charging rebound\n(t=700: 56.82% → t=750: 57.66%)",
        xy=(700, 56.82), xytext=(510, 71.5),
        ha="center", va="bottom", fontsize=8.1, fontweight="bold", color=PURPLE,
        bbox=dict(boxstyle="round,pad=0.25", facecolor="#FAF5FF", edgecolor=PURPLE, lw=0.9),
        arrowprops=dict(arrowstyle="->", color=PURPLE, lw=1.2)
    )

    ax2.legend(loc="lower left", frameon=True, facecolor="white", framealpha=0.94, edgecolor="#CBD5E1")
    ax2.set_title("(b) Closed-Loop Shelf Stability & Staggered Fleet Battery")
    ax2.spines["top"].set_visible(False)
    ax2.spines["right"].set_visible(False)

    out_path = os.path.join(OUT_DIR, "fig_closed_loop_des.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight", pad_inches=0.16)
    plt.close(fig)
    print(f"Saved {out_path}")


if __name__ == "__main__":
    generate_uml_class()
    generate_uml_sequence()
    generate_fleet_and_ablations()
    generate_closed_loop_des()
    print("All 4 figures generated successfully.")
