#!/usr/bin/env python3
"""
Generate UniME-style Software Engineering & OOP diagrams for the Autonomous Warehouse DES report.
Covers: UniME crest, Agile/Scrum overview, 5-layer Conceptual Architecture, 6-Sprint burn charts,
UML Activity diagrams, Deployment+Component diagram, Data Structure class diagram,
3-Actor Use Case diagrams, and 4 Module-level UML Class diagrams.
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

# Clean academic palette
NAVY = "#1E3A5F"
BLUE = "#2563EB"
TEAL = "#0D9488"
SLATE = "#334155"
MUTED = "#64748B"
LIGHT_BG = "#F8FAFC"
BOX_BLUE = "#EFF6FF"
BOX_TEAL = "#F0FDFA"
BOX_AMBER = "#FFFBEB"
BOX_PURPLE = "#FAF5FF"
AMBER = "#D97706"
PURPLE = "#7C3AED"
RED = "#DC2626"
BORDER = "#94A3B8"


def draw_uml_class(ax, x, y, w, h, title, fields, methods, stereotype=None, header_color=NAVY, bg="#FFFFFF"):
    """Draw a clean 3-compartment UML class box."""
    # Outer box
    rect = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.02,rounding_size=0.08",
                          facecolor=bg, edgecolor=header_color, linewidth=1.3, zorder=3)
    ax.add_patch(rect)
    hdr_h = 0.58 if stereotype else 0.42
    hdr = Rectangle((x, y + h - hdr_h), w, hdr_h, facecolor=header_color, edgecolor=header_color, zorder=4)
    ax.add_patch(hdr)

    if stereotype:
        ax.text(x + w / 2, y + h - 0.17, f"<<{stereotype}>>", color="#CBD5E1",
                fontsize=6.5, ha="center", va="center", style="italic", zorder=5)
        ax.text(x + w / 2, y + h - 0.40, title, color="white",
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
        ty = y + h - hdr_h - 0.18
        step = min(0.22, (y + h - hdr_h - sep_y - 0.12) / max(1, len(fields)))
        for f in fields:
            ax.text(x + 0.10, ty, f, color=SLATE, fontsize=6.4, family="monospace",
                    ha="left", va="top", zorder=5)
            ty -= step

    if methods:
        start_y = (sep_y if fields else y + h - hdr_h) - 0.15
        avail = (sep_y if fields else y + h - hdr_h) - y - 0.18
        step = min(0.22, avail / max(1, len(methods)))
        ty = start_y
        for m in methods:
            ax.text(x + 0.10, ty, m, color="#0F172A", fontsize=6.4, family="monospace",
                    ha="left", va="top", zorder=5)
            ty -= step


def arrow(ax, p1, p2, style="-|>", ls="-", color=SLATE, label=None, label_offset=(0, 0.12)):
    arr = FancyArrowPatch(p1, p2, arrowstyle=style, linestyle=ls, color=color,
                          mutation_scale=11, linewidth=1.2, zorder=2)
    ax.add_patch(arr)
    if label:
        mx = (p1[0] + p2[0]) / 2 + label_offset[0]
        my = (p1[1] + p2[1]) / 2 + label_offset[1]
        ax.text(mx, my, label, fontsize=6.5, color=color, ha="center", va="center",
                bbox=dict(boxstyle="round,pad=0.12", fc="white", ec="none", alpha=0.85), zorder=6)


def make_unime_seal():
    fig, ax = plt.subplots(figsize=(3.2, 3.2), dpi=220)
    ax.set_xlim(-1.2, 1.2)
    ax.set_ylim(-1.2, 1.2)
    ax.axis("off")

    c_outer = Circle((0, 0), 1.05, facecolor="#365F91", edgecolor=NAVY, linewidth=2.5)
    c_mid = Circle((0, 0), 0.78, facecolor="white", edgecolor="#365F91", linewidth=1.8)
    c_inner = Circle((0, 0), 0.72, facecolor="#F1F5F9", edgecolor="#94A3B8", linewidth=0.8)
    ax.add_patch(c_outer)
    ax.add_patch(c_mid)
    ax.add_patch(c_inner)

    # Stylized shield/columns inside seal
    ax.text(0, 0.22, "UNIME", color=NAVY, fontsize=18, fontweight="bold", ha="center", va="center", family="serif")
    ax.plot([-0.42, 0.42], [0.02, 0.02], color=NAVY, linewidth=1.5)
    ax.text(0, -0.18, "MIFT • L-31", color=SLATE, fontsize=9.5, fontweight="bold", ha="center", va="center", family="serif")
    ax.text(0, -0.40, "MESSINA", color=MUTED, fontsize=8.5, ha="center", va="center", family="serif")

    # Circular text approximation (top and bottom arc)
    top_text = "STUDIORUM UNIVERSITAS MESSANAE"
    angles = np.linspace(155, 25, len(top_text))
    for ch, ang in zip(top_text, angles):
        rad = math.radians(ang)
        ax.text(0.91 * math.cos(rad), 0.91 * math.sin(rad), ch, color="white",
                fontsize=7.3, fontweight="bold", ha="center", va="center",
                rotation=ang - 90, family="serif")

    bot_text = "A.D. 1548"
    b_angles = np.linspace(235, 305, len(bot_text))
    for ch, ang in zip(bot_text, b_angles):
        rad = math.radians(ang)
        ax.text(0.91 * math.cos(rad), 0.91 * math.sin(rad), ch, color="white",
                fontsize=8.2, fontweight="bold", ha="center", va="center",
                rotation=ang + 90, family="serif")

    fig.savefig(os.path.join(OUT_DIR, "fig_unime_seal.png"), bbox_inches="tight", transparent=True, dpi=220)
    plt.close(fig)


def make_agile_scrum_overview():
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(11.5, 4.3), dpi=220)
    for ax in (ax1, ax2):
        ax.set_xlim(0, 10)
        ax.set_ylim(0, 6)
        ax.axis("off")

    # Left: Plan-Driven vs Agile
    ax1.set_title("Plan-Driven vs. Iterative Agile Delivery", fontsize=10.5, fontweight="bold", color=NAVY, pad=8)
    ax1.text(0.3, 5.2, "Plan-Driven (Waterfall)", fontsize=8.8, fontweight="bold", color=SLATE)
    stages = ["Requirements", "Design", "Build", "Test", "Deploy"]
    colors = ["#CBD5E1", "#93C5FD", "#6EE7B7", "#FDE68A", "#FCA5A5"]
    for i, (st, col) in enumerate(zip(stages, colors)):
        bx = 0.3 + i * 1.9
        ax1.add_patch(FancyBboxPatch((bx, 4.15), 1.65, 0.72, boxstyle="round,pad=0.04", fc=col, ec=SLATE, lw=0.9))
        ax1.text(bx + 0.82, 4.51, st, fontsize=7.2, fontweight="bold", ha="center", va="center", color="#0F172A")
        if i < len(stages) - 1:
            arrow(ax1, (bx + 1.67, 4.51), (bx + 1.88, 4.51), color=SLATE)

    ax1.text(0.3, 3.25, "Iterative Scrum Sprints (Adopted for Warehouse DES)", fontsize=8.8, fontweight="bold", color=TEAL)
    sprints = ["S1: Models", "S2: Routing", "S3: DES", "S4: UI", "S5: GA/IO", "S6: QA"]
    for i, sp in enumerate(sprints):
        bx = 0.3 + i * 1.58
        ax1.add_patch(FancyBboxPatch((bx, 1.55), 1.42, 1.35, boxstyle="round,pad=0.04", fc=BOX_TEAL, ec=TEAL, lw=1.1))
        ax1.text(bx + 0.71, 2.55, sp, fontsize=7.0, fontweight="bold", ha="center", va="center", color=NAVY)
        ax1.text(bx + 0.71, 2.00, "Plan->Code\nTest->Demo", fontsize=6.2, ha="center", va="center", color=SLATE)
        if i < len(sprints) - 1:
            arrow(ax1, (bx + 1.44, 2.22), (bx + 1.56, 2.22), color=TEAL)
    ax1.text(5.0, 0.85, "Every sprint delivers a runnable, JUnit-verified Maven increment.",
             fontsize=7.6, style="italic", color=MUTED, ha="center")

    # Right: Scrum Roles & Cycle
    ax2.set_title("Scrum Framework & Ceremony Cycle", fontsize=10.5, fontweight="bold", color=NAVY, pad=8)
    nodes = [
        (1.6, 4.5, "Product\nBacklog", BOX_BLUE, BLUE),
        (5.0, 4.9, "Sprint\nPlanning", BOX_TEAL, TEAL),
        (8.4, 4.5, "Sprint\nBacklog", BOX_AMBER, AMBER),
        (8.4, 2.0, "2-Week Sprint\n(Daily Sync)", BOX_PURPLE, PURPLE),
        (5.0, 1.1, "Sprint Review\n& Demo", BOX_TEAL, TEAL),
        (1.6, 2.0, "Retrospective\n& Increment", BOX_BLUE, BLUE),
    ]
    for cx, cy, lbl, fc, ec in nodes:
        ax2.add_patch(FancyBboxPatch((cx - 1.15, cy - 0.55), 2.3, 1.1, boxstyle="round,pad=0.05", fc=fc, ec=ec, lw=1.2))
        ax2.text(cx, cy, lbl, fontsize=7.6, fontweight="bold", ha="center", va="center", color=NAVY)

    arrow(ax2, (2.78, 4.7), (3.82, 4.9), color=SLATE)
    arrow(ax2, (6.18, 4.9), (7.22, 4.7), color=SLATE)
    arrow(ax2, (8.4, 3.92), (8.4, 2.58), color=SLATE)
    arrow(ax2, (7.22, 1.65), (6.18, 1.25), color=SLATE)
    arrow(ax2, (3.82, 1.25), (2.78, 1.65), color=SLATE)
    arrow(ax2, (1.6, 2.58), (1.6, 3.92), color=SLATE, ls="--")

    ax2.text(5.0, 3.15, "Team (2 Devs):\nEyoas & Abenezer\nSupervisor:\nProf. S. Distefano",
             fontsize=7.3, ha="center", va="center", color=SLATE,
             bbox=dict(boxstyle="round,pad=0.35", fc="#F8FAFC", ec=BORDER, lw=0.9))

    plt.tight_layout()
    fig.savefig(os.path.join(OUT_DIR, "fig_agile_scrum_overview.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def make_conceptual_architecture():
    fig, ax = plt.subplots(figsize=(10.5, 5.6), dpi=220)
    ax.set_xlim(0, 12)
    ax.set_ylim(0, 7.2)
    ax.axis("off")
    ax.set_title("Five-Layer Conceptual Component Architecture", fontsize=11.5, fontweight="bold", color=NAVY, pad=10)

    layers = [
        (0.6, 5.7, 7.6, 1.05, "Presentation Layer (com.warehouse.ui)",
         "MainWindow (JFrame)  |  WarehousePanel (2D Canvas)  |  SidebarPanel  |  StatsPanel  |  CustomizationPanel", BOX_BLUE, BLUE),
        (0.6, 4.35, 7.6, 1.05, "Application Layer (com.warehouse.simulation)",
         "WarehouseController  |  Dispatcher  |  TrafficManager  |  StuckMonitor  |  Pick/StowTaskCommand", BOX_TEAL, TEAL),
        (0.6, 3.0, 7.6, 1.05, "Domain & DES Kernel Layer (com.warehouse.model, com.warehouse.des)",
         "AbstractAgent / Robot (Movable, Rechargeable)  |  Station Hierarchy  |  SimulationEngine  |  DockDispatcher", BOX_PURPLE, PURPLE),
        (0.6, 1.65, 7.6, 1.05, "Optimization & Strategy Layer (com.warehouse.optimizer, simulation)",
         "AbstractGridPathfinder (A*, Highway, Greedy)  |  TaskAssignmentStrategy  |  GeneticOptimizer", BOX_AMBER, AMBER),
        (0.6, 0.3, 7.6, 1.05, "Persistence Layer (com.warehouse.io)",
         "ScenarioLoader (Jackson JSON)  |  ScenarioWriter  |  MetricsCollector (RFC-4180 CSV)  |  InvalidScenarioException", "#F1F5F9", SLATE),
    ]
    for x, y, w, h, title, desc, fc, ec in layers:
        ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.04", fc=fc, ec=ec, lw=1.4))
        ax.text(x + 0.25, y + h - 0.28, title, fontsize=8.8, fontweight="bold", color=NAVY, va="center")
        ax.text(x + 0.25, y + 0.32, desc, fontsize=7.0, color=SLATE, va="center")

    # Vertical arrows between layers
    for y_top, lbl in [(5.7, "invokes / observes"), (4.35, "orchestrates"), (3.0, "delegates strategies"), (1.65, "loads / persists")]:
        arrow(ax, (4.4, y_top), (4.4, y_top - 0.30), color=NAVY, label=lbl, label_offset=(1.1, 0))

    # Cross-cutting Infrastructure Pillar on the right
    ax.add_patch(FancyBboxPatch((8.8, 0.3), 2.7, 6.45, boxstyle="round,pad=0.05", fc="#F8FAFC", ec=NAVY, lw=1.4, linestyle="--"))
    ax.text(10.15, 6.42, "Infrastructure &\nCross-Cutting", fontsize=9.0, fontweight="bold", color=NAVY, ha="center", va="center")
    items = [
        "JDK 17 Runtime\n(JVM + Swing EDT)",
        "Multithreading &\nSynchronization",
        "Exception Hierarchy\n(Checked & Runtime)",
        "Maven 3.9 + Shade\nPackaging",
        "JUnit 5 Automated\nTest Harness (33)",
        "PropertyChangeSupport\nEvent Bus",
    ]
    for idx, it in enumerate(items):
        iy = 5.45 - idx * 0.92
        ax.add_patch(FancyBboxPatch((9.02, iy - 0.32), 2.26, 0.72, boxstyle="round,pad=0.03", fc="white", ec=BORDER, lw=0.9))
        ax.text(10.15, iy + 0.04, it, fontsize=7.0, ha="center", va="center", color=SLATE)
        arrow(ax, (8.8, iy + 0.04), (8.22, iy + 0.04), ls="--", color=MUTED)

    fig.savefig(os.path.join(OUT_DIR, "fig_conceptual_architecture.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def make_sprint_burn_charts():
    fig, axes = plt.subplots(2, 3, figsize=(12.2, 6.4), dpi=220)
    sprint_data = [
        ("Sprint 1: Core Models & Grid", [40, 34, 29, 25, 19, 14, 9, 4, 0], [40, 35, 30, 25, 20, 15, 10, 5, 0]),
        ("Sprint 2: Pathfinding & Auction", [45, 40, 36, 30, 22, 16, 11, 5, 0], [45, 39.4, 33.8, 28.1, 22.5, 16.9, 11.2, 5.6, 0]),
        ("Sprint 3: DES Engine Upgrade", [50, 46, 41, 35, 28, 20, 12, 4, 0], [50, 43.8, 37.5, 31.2, 25.0, 18.8, 12.5, 6.2, 0]),
        ("Sprint 4: Swing UI & Map Builder", [48, 42, 37, 31, 24, 18, 10, 3, 0], [48, 42, 36, 30, 24, 18, 12, 6, 0]),
        ("Sprint 5: JSON I/O & GA Optimizer", [42, 38, 33, 27, 21, 14, 8, 3, 0], [42, 36.8, 31.5, 26.2, 21.0, 15.8, 10.5, 5.2, 0]),
        ("Sprint 6: OOP Refactor & JUnit 5", [52, 44, 36, 28, 20, 13, 6, 2, 0], [52, 45.5, 39.0, 32.5, 26.0, 19.5, 13.0, 6.5, 0]),
    ]
    days = np.arange(1, 10)
    for ax, (title, rem, ideal) in zip(axes.flat, sprint_data):
        total = rem[0]
        completed = [total - r for r in rem]
        ax.plot(days, ideal, "--", color=MUTED, linewidth=1.2, label="Ideal Burndown")
        ax.plot(days, rem, "-o", color=BLUE, markersize=3.8, linewidth=1.6, label="Remaining Effort (hrs)")
        ax.plot(days, completed, "-s", color=TEAL, markersize=3.5, linewidth=1.5, label="Completed Work (hrs)")
        ax.fill_between(days, 0, completed, color=TEAL, alpha=0.08)
        ax.set_title(title, fontsize=8.6, fontweight="bold", color=NAVY)
        ax.set_xlabel("Sprint Day", fontsize=7.5, color=SLATE)
        ax.set_ylabel("Effort (Hours)", fontsize=7.5, color=SLATE)
        ax.grid(True, linestyle=":", alpha=0.5)
        ax.tick_params(labelsize=7.0)
        ax.set_ylim(-2, total + 6)

    handles, labels = axes[0, 0].get_legend_handles_labels()
    fig.legend(handles, labels, loc="upper center", ncol=3, frameon=True, fontsize=8.5, bbox_to_anchor=(0.5, 1.02))
    fig.suptitle("Six-Sprint Iterative Development: Burn-Down & Burn-Up Progress", fontsize=11.5, fontweight="bold", color=NAVY, y=1.06)
    plt.tight_layout()
    fig.savefig(os.path.join(OUT_DIR, "fig_sprint_burn_charts.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def draw_activity_node(ax, x, y, w, h, text, fc=BOX_BLUE, ec=NAVY):
    ax.add_patch(FancyBboxPatch((x - w / 2, y - h / 2), w, h, boxstyle="round,pad=0.03,rounding_size=0.18",
                                fc=fc, ec=ec, lw=1.1, zorder=3))
    ax.text(x, y, text, fontsize=7.1, color="#0F172A", ha="center", va="center", zorder=4)


def draw_decision(ax, x, y, r, text):
    pts = [(x, y + r), (x + r * 1.45, y), (x, y - r), (x - r * 1.45, y)]
    ax.add_patch(Polygon(pts, closed=True, fc=BOX_AMBER, ec=AMBER, lw=1.2, zorder=3))
    ax.text(x, y, text, fontsize=6.4, fontweight="bold", color=NAVY, ha="center", va="center", zorder=4)


def make_activity_order_lifecycle():
    fig, ax = plt.subplots(figsize=(9.6, 7.6), dpi=220)
    ax.set_xlim(0, 11)
    ax.set_ylim(0, 10.2)
    ax.axis("off")
    ax.set_title("UML Activity Diagram — Autonomous Order Dispatch, Movement & Charging", fontsize=11.0, fontweight="bold", color=NAVY, pad=8)

    # Start node
    ax.add_patch(Circle((5.5, 9.75), 0.16, fc="#0F172A", ec="#0F172A", zorder=4))
    draw_activity_node(ax, 5.5, 9.0, 4.4, 0.52, "OrderArrivalEvent Enqueues Order (Inbound / Outbound)")
    arrow(ax, (5.5, 9.59), (5.5, 9.28))

    draw_activity_node(ax, 5.5, 8.1, 4.8, 0.52, "Dispatcher Invokes TaskAssignmentStrategy.selectRobot()")
    arrow(ax, (5.5, 8.74), (5.5, 8.38))

    draw_decision(ax, 5.5, 7.15, 0.42, "Idle Robot\nAvailable?")
    arrow(ax, (5.5, 7.84), (5.5, 7.57))

    # No branch
    draw_activity_node(ax, 9.3, 7.15, 2.3, 0.50, "Keep Order in\nPriorityQueue", fc="#F1F5F9", ec=SLATE)
    arrow(ax, (6.11, 7.15), (8.14, 7.15), label="No", label_offset=(0, 0.18))

    # Yes branch
    draw_activity_node(ax, 5.5, 6.1, 4.8, 0.52, "PathfindingStrategy.findPath() & Schedule MoveEvent", fc=BOX_TEAL, ec=TEAL)
    arrow(ax, (5.5, 6.73), (5.5, 6.38), label="Yes", label_offset=(0.3, 0))

    draw_decision(ax, 5.5, 5.1, 0.42, "Next Tile\nOccupied?")
    arrow(ax, (5.5, 5.84), (5.5, 5.52))

    # Occupied -> P2P yield
    draw_activity_node(ax, 1.85, 5.1, 2.9, 0.62, "P2P Negotiation:\npeer.tryYieldTo(robot)\nor Reroute", fc=BOX_PURPLE, ec=PURPLE)
    arrow(ax, (4.89, 5.1), (3.32, 5.1), label="Yes", label_offset=(0, 0.18))
    arrow(ax, (1.85, 4.78), (1.85, 4.10))
    arrow(ax, (1.85, 4.10), (3.1, 4.10))

    # Move step
    draw_activity_node(ax, 5.5, 4.1, 4.8, 0.52, "Advance Tile, Drain Battery & Check Target Arrival")
    arrow(ax, (5.5, 4.68), (5.5, 4.38), label="No", label_offset=(0.3, 0))

    draw_decision(ax, 5.5, 3.1, 0.44, "Battery <=\nThreshold?")
    arrow(ax, (5.5, 3.84), (5.5, 3.54))

    # Low battery -> ChargingStation
    draw_activity_node(ax, 9.25, 3.1, 2.5, 0.64, "Acquire ChargingStation\n& ChargingCompletedEvent", fc=BOX_AMBER, ec=AMBER)
    arrow(ax, (6.14, 3.1), (7.98, 3.1), label="Yes", label_offset=(0, 0.18))

    # Execute TaskCommand
    draw_activity_node(ax, 5.5, 2.0, 5.0, 0.54, "Acquire Dock/Shelf Station & Execute TaskCommand\n(StowTaskCommand / PickTaskCommand)", fc=BOX_TEAL, ec=TEAL)
    arrow(ax, (5.5, 2.66), (5.5, 2.28), label="No", label_offset=(0.3, 0))

    draw_activity_node(ax, 5.5, 1.05, 4.8, 0.50, "Record MetricsCollector Snapshot & Notify Swing UI")
    arrow(ax, (5.5, 1.72), (5.5, 1.32))

    # End node (bullseye)
    ax.add_patch(Circle((5.5, 0.35), 0.18, fc="white", ec="#0F172A", lw=1.4, zorder=4))
    ax.add_patch(Circle((5.5, 0.35), 0.10, fc="#0F172A", ec="#0F172A", zorder=5))
    arrow(ax, (5.5, 0.80), (5.5, 0.54))

    fig.savefig(os.path.join(OUT_DIR, "fig_activity_order_lifecycle.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def make_activity_map_builder():
    fig, ax = plt.subplots(figsize=(9.2, 6.2), dpi=220)
    ax.set_xlim(0, 11)
    ax.set_ylim(0, 8.2)
    ax.axis("off")
    ax.set_title("UML Activity Diagram — 8-Brush Map Builder & JSON Scenario Persistence", fontsize=11.0, fontweight="bold", color=NAVY, pad=8)

    ax.add_patch(Circle((5.5, 7.75), 0.16, fc="#0F172A", ec="#0F172A", zorder=4))
    draw_activity_node(ax, 5.5, 7.05, 4.4, 0.50, "User Opens CustomizationPanel / Map Builder")
    arrow(ax, (5.5, 7.59), (5.5, 7.31))

    draw_decision(ax, 5.5, 6.0, 0.42, "Edit Mode?")
    arrow(ax, (5.5, 6.79), (5.5, 6.42))

    # Left: Paint brush
    draw_activity_node(ax, 2.2, 4.85, 3.3, 0.62, "Select 1 of 8 Tile Brushes\n& Paint Grid Cells Live", fc=BOX_TEAL, ec=TEAL)
    arrow(ax, (4.89, 6.0), (2.2, 6.0), label="Paint", label_offset=(0, 0.18))
    arrow(ax, (2.2, 6.0), (2.2, 5.18))

    # Center: Procedural
    draw_activity_node(ax, 5.5, 4.85, 3.0, 0.62, "ProceduralLayoutGenerator\n(Grid Size, Density, Fleet)", fc=BOX_PURPLE, ec=PURPLE)
    arrow(ax, (5.5, 5.58), (5.5, 5.18), label="Generate", label_offset=(0.55, 0))

    # Right: Load JSON
    draw_activity_node(ax, 8.85, 4.85, 3.2, 0.62, "ScenarioLoader.loadGrid()\n(Validate JSON Schema)", fc=BOX_AMBER, ec=AMBER)
    arrow(ax, (6.11, 6.0), (8.85, 6.0), label="Load JSON", label_offset=(0, 0.18))
    arrow(ax, (8.85, 6.0), (8.85, 5.18))

    draw_decision(ax, 8.85, 3.7, 0.38, "Valid\nJSON?")
    arrow(ax, (8.85, 4.54), (8.85, 4.08))
    draw_activity_node(ax, 8.85, 2.6, 3.2, 0.52, "Throw InvalidScenarioException\n& Show JOptionPane Error", fc="#FEF2F2", ec=RED)
    arrow(ax, (8.85, 3.32), (8.85, 2.88), label="No", label_offset=(0.3, 0))

    draw_activity_node(ax, 4.2, 3.45, 5.0, 0.54, "Rebuild Station Registry, Highway Grid & Spawn Fleet", fc=BOX_BLUE, ec=BLUE)
    arrow(ax, (2.2, 4.54), (2.2, 3.45))
    arrow(ax, (2.2, 3.45), (1.7, 3.45))
    arrow(ax, (5.5, 4.54), (5.5, 3.74))
    arrow(ax, (8.30, 3.7), (6.72, 3.7), label="Yes", label_offset=(0, 0.18))

    draw_activity_node(ax, 4.2, 2.3, 5.0, 0.50, "Optional: ScenarioWriter.saveScenario() -> JSON File")
    arrow(ax, (4.2, 3.18), (4.2, 2.56))

    draw_activity_node(ax, 4.2, 1.3, 5.0, 0.50, "Resume DES SimulationEngine & Update Swing Canvas")
    arrow(ax, (4.2, 2.04), (4.2, 1.56))

    ax.add_patch(Circle((4.2, 0.55), 0.17, fc="white", ec="#0F172A", lw=1.4, zorder=4))
    ax.add_patch(Circle((4.2, 0.55), 0.09, fc="#0F172A", ec="#0F172A", zorder=5))
    arrow(ax, (4.2, 1.04), (4.2, 0.73))

    fig.savefig(os.path.join(OUT_DIR, "fig_activity_map_builder.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def make_deployment_component():
    fig, ax = plt.subplots(figsize=(11.2, 5.2), dpi=220)
    ax.set_xlim(0, 12.5)
    ax.set_ylim(0, 6.2)
    ax.axis("off")
    ax.set_title("Combined Deployment & Component Architecture (Java 17 JVM)", fontsize=11.5, fontweight="bold", color=NAVY, pad=8)

    # Node 1: Developer / Operator Workstation (JVM)
    ax.add_patch(FancyBboxPatch((0.3, 0.4), 7.8, 5.3, boxstyle="round,pad=0.05", fc="#F8FAFC", ec=NAVY, lw=1.5))
    ax.text(4.2, 5.42, "<<Execution Node>>  Local Workstation / Java 17 JVM (NetBeans IDE or Shaded JAR)",
            fontsize=8.3, fontweight="bold", color=NAVY, ha="center")

    # Swing EDT box
    ax.add_patch(FancyBboxPatch((0.6, 3.15), 3.4, 1.95, boxstyle="round,pad=0.04", fc=BOX_BLUE, ec=BLUE, lw=1.2))
    ax.text(2.3, 4.82, "<<Thread>> Swing EDT", fontsize=7.8, fontweight="bold", color=BLUE, ha="center")
    ax.text(2.3, 4.02, "MainWindow\nWarehousePanel (2D Render)\nSidebarPanel & StatsPanel\nCustomizationPanel (Map Builder)",
            fontsize=6.9, color=SLATE, ha="center", va="center")

    # Background DES Thread box
    ax.add_patch(FancyBboxPatch((4.45, 3.15), 3.35, 1.95, boxstyle="round,pad=0.04", fc=BOX_TEAL, ec=TEAL, lw=1.2))
    ax.text(6.12, 4.82, "<<Thread>> SimulationEngine", fontsize=7.8, fontweight="bold", color=TEAL, ha="center")
    ax.text(6.12, 4.02, "WarehouseController\nSimulationEngine (Min-Heap)\nTrafficManager & Dispatcher\nDockDispatcher & Strategies",
            fontsize=6.9, color=SLATE, ha="center", va="center")

    # Core Model & Optimizer
    ax.add_patch(FancyBboxPatch((0.6, 0.7), 3.4, 1.95, boxstyle="round,pad=0.04", fc=BOX_PURPLE, ec=PURPLE, lw=1.2))
    ax.text(2.3, 2.38, "<<Component>> Domain Model", fontsize=7.8, fontweight="bold", color=PURPLE, ha="center")
    ax.text(2.3, 1.55, "Robot Hierarchy (Movable,\nRechargeable), Station Hierarchy,\nEntityRegistry<T>, Grid, Order",
            fontsize=6.9, color=SLATE, ha="center", va="center")

    ax.add_patch(FancyBboxPatch((4.45, 0.7), 3.35, 1.95, boxstyle="round,pad=0.04", fc=BOX_AMBER, ec=AMBER, lw=1.2))
    ax.text(6.12, 2.38, "<<CLI / Headless>> Optimizer & QA", fontsize=7.8, fontweight="bold", color=AMBER, ha="center")
    ax.text(6.12, 1.55, "OptimizerRunner (--optimize)\nGeneticOptimizer & Chromosomes\nJUnit 5 Suite (33 Tests / 10 Files)",
            fontsize=6.9, color=SLATE, ha="center", va="center")

    arrow(ax, (4.45, 4.15), (4.02, 4.15), label="invokeLater", label_offset=(0, 0.25), color=NAVY)
    arrow(ax, (6.12, 3.15), (6.12, 2.67), ls="--", color=SLATE)
    arrow(ax, (4.45, 3.5), (4.02, 2.15), ls="--", color=SLATE)

    # Node 2: Local Filesystem & Artifacts
    ax.add_patch(FancyBboxPatch((8.65, 0.4), 3.55, 5.3, boxstyle="round,pad=0.05", fc="#FFFDF7", ec=SLATE, lw=1.4))
    ax.text(10.42, 5.42, "<<Storage>> Local Filesystem", fontsize=8.3, fontweight="bold", color=NAVY, ha="center")

    files = [
        ("Bundled Scenarios (JSON)", "mega_warehouse.json\nCustom User Layouts", BOX_AMBER, AMBER),
        ("CSV Telemetry Exports", "warehouse_metrics.csv\n(Locale.US, RFC-4180)", BOX_TEAL, TEAL),
        ("Packaged Distribution", "warehouse-sim-1.0-shaded.jar\n(Jackson 2.17.0 bundled)", BOX_BLUE, BLUE),
    ]
    for i, (t, d, fc, ec) in enumerate(files):
        fy = 3.85 - i * 1.55
        ax.add_patch(FancyBboxPatch((8.92, fy), 3.0, 1.2, boxstyle="round,pad=0.04", fc=fc, ec=ec, lw=1.1))
        ax.text(10.42, fy + 0.88, t, fontsize=7.5, fontweight="bold", color=NAVY, ha="center")
        ax.text(10.42, fy + 0.38, d, fontsize=6.7, color=SLATE, ha="center", va="center")

    arrow(ax, (7.8, 4.45), (8.92, 4.45), label="Jackson IO", label_offset=(0, 0.2), color=NAVY)
    arrow(ax, (7.8, 2.9), (8.92, 2.9), label="CSV Export", label_offset=(0, 0.2), color=TEAL)

    fig.savefig(os.path.join(OUT_DIR, "fig_deployment_component.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def make_datastructure_class():
    fig, ax = plt.subplots(figsize=(11.5, 5.8), dpi=220)
    ax.set_xlim(0, 12.2)
    ax.set_ylim(0, 6.4)
    ax.axis("off")
    ax.set_title("Data Structure Class Diagram — Core Models, Value Objects & Persistence Schema", fontsize=11.0, fontweight="bold", color=NAVY, pad=8)

    draw_uml_class(ax, 0.3, 3.55, 2.6, 2.4, "Position",
                   ["-x: int (final)", "-y: int (final)"],
                   ["+x(): int", "+y(): int", "+manhattanDistance(Position)"],
                   stereotype="record", header_color=PURPLE, bg=BOX_PURPLE)

    draw_uml_class(ax, 3.3, 3.55, 2.8, 2.4, "Grid",
                   ["-width: int", "-height: int", "-tiles: TileType[][]"],
                   ["+getTile(int,int): TileType", "+setTile(int,int,TileType)", "+isValid(Position): boolean"],
                   header_color=NAVY, bg=BOX_BLUE)

    draw_uml_class(ax, 6.5, 3.55, 2.5, 2.4, "TileType",
                   ["EMPTY, SHELF", "INBOUND_DOCK", "OUTBOUND_DOCK", "CHARGING_STATION", "PARKING_SPOT"],
                   ["+isWalkable(): boolean"],
                   stereotype="enumeration", header_color=TEAL, bg=BOX_TEAL)

    draw_uml_class(ax, 9.4, 3.55, 2.5, 2.4, "RobotState",
                   ["IDLE, RECEIVING", "STOWING, PICKING", "SHIPPING, CHARGING", "STUCK, CRASHED"],
                   ["+canMove(): boolean", "+isActiveMission(): boolean", "+isCarryingLoad(): boolean"],
                   stereotype="enumeration", header_color=TEAL, bg=BOX_TEAL)

    draw_uml_class(ax, 0.3, 0.45, 2.7, 2.5, "Order",
                   ["-orderId: String", "-type: OrderType", "-pkg: Package", "-priority: int", "-arrivalTick: long"],
                   ["+compareTo(Order): int", "+getPackage(): Package"],
                   header_color=NAVY, bg="#FFFFFF")

    draw_uml_class(ax, 3.4, 0.45, 2.6, 2.5, "Package",
                   ["-id: String", "-weight: double", "-itemName: String"],
                   ["+getWeight(): double", "+isHeavy(): boolean"],
                   header_color=NAVY, bg="#FFFFFF")

    draw_uml_class(ax, 6.4, 0.45, 2.7, 2.5, "EntityRegistry<T>",
                   ["-byId: Map<String,T>"],
                   ["+register(T): void", "+findById(String): Optional<T>", "+findAll(Predicate): List<T>", "+findByType(Class<S>): List<S>"],
                   stereotype="generic", header_color=AMBER, bg=BOX_AMBER)

    draw_uml_class(ax, 9.4, 0.45, 2.5, 2.5, "SimulationConfig",
                   ["-fleetSize: int", "-pathfindingMode", "-assignmentMode", "-dockCapacity: int", "-batteryDrainMult: double"],
                   ["+buildOrderComparator()", "+copy(): SimulationConfig"],
                   header_color=SLATE, bg="#F8FAFC")

    arrow(ax, (3.3, 4.75), (2.92, 4.75), label="uses", label_offset=(0, 0.18))
    arrow(ax, (6.1, 4.75), (6.48, 4.75), label="stores", label_offset=(0, 0.18))
    arrow(ax, (3.0, 1.7), (3.38, 1.7), label="1 has 1", label_offset=(0, 0.18))

    fig.savefig(os.path.join(OUT_DIR, "fig_datastructure_class.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def draw_stick_actor(ax, x, y, name):
    ax.add_patch(Circle((x, y + 0.52), 0.16, fc="white", ec=NAVY, lw=1.3, zorder=4))
    ax.plot([x, x], [y + 0.36, y - 0.05], color=NAVY, lw=1.3, zorder=4)
    ax.plot([x - 0.22, x + 0.22], [y + 0.22, y + 0.22], color=NAVY, lw=1.3, zorder=4)
    ax.plot([x, x - 0.18], [y - 0.05, y - 0.35], color=NAVY, lw=1.3, zorder=4)
    ax.plot([x, x + 0.18], [y - 0.05, y - 0.35], color=NAVY, lw=1.3, zorder=4)
    ax.text(x, y - 0.56, name, fontsize=7.6, fontweight="bold", color=NAVY, ha="center", va="top")


def make_use_case_diagrams():
    fig, axes = plt.subplots(1, 3, figsize=(12.2, 4.8), dpi=220)
    specs = [
        ("Simulation Operator", BLUE, BOX_BLUE,
         ["Start / Pause / Step DES", "Scale Fleet Size Live", "Hot-Swap Pathfinding\n& Auction Strategies", "Inspect Robot Telemetry\n& Export CSV"]),
        ("Floor Designer / Architect", TEAL, BOX_TEAL,
         ["Paint 8-Brush Floor Tiles", "Generate Procedural\nWarehouse Topologies", "Save / Load JSON\nScenarios", "Tune Dock Capacity &\nBattery Stress"]),
        ("Automated DES &\nGA Optimizer", PURPLE, BOX_PURPLE,
         ["Schedule Async Move &\nDockService Events", "Negotiate P2P Yielding\n& Auto-Charging", "Evolve Shelf Layouts\n(GeneticOptimizer)", "Run 33 JUnit 5\nRegression Benchmarks"]),
    ]
    for ax, (actor, ec, fc, cases) in zip(axes, specs):
        ax.set_xlim(0, 6.2)
        ax.set_ylim(0, 6.2)
        ax.axis("off")
        # System boundary
        ax.add_patch(FancyBboxPatch((2.0, 0.35), 4.0, 5.5, boxstyle="round,pad=0.04", fc="#FFFFFF", ec=BORDER, lw=1.2))
        ax.text(4.0, 5.62, "Warehouse DES System", fontsize=7.8, fontweight="bold", color=NAVY, ha="center")
        draw_stick_actor(ax, 0.85, 3.1, actor)

        ys = [4.75, 3.55, 2.35, 1.15]
        for cy, uc in zip(ys, cases):
            ax.add_patch(Ellipse((4.0, cy), 3.35, 0.88, fc=fc, ec=ec, lw=1.1, zorder=3))
            ax.text(4.0, cy, uc, fontsize=6.9, color="#0F172A", ha="center", va="center", zorder=4)
            ax.plot([1.22, 2.32], [3.15, cy], color=SLATE, lw=0.95, zorder=2)

    fig.suptitle("Use Case View — Primary System Actors and Functional Use Cases", fontsize=11.5, fontweight="bold", color=NAVY, y=1.01)
    plt.tight_layout()
    fig.savefig(os.path.join(OUT_DIR, "fig_use_case_diagrams.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


def make_module_class_diagrams():
    # Module 1: Core Agents & Stations
    fig, ax = plt.subplots(figsize=(11.5, 6.0), dpi=220)
    ax.set_xlim(0, 12.2)
    ax.set_ylim(0, 6.8)
    ax.axis("off")
    ax.set_title("Module 1 UML Class Diagram — Core Autonomous Agents, Interfaces & Stations (com.warehouse.model)",
                 fontsize=10.2, fontweight="bold", color=NAVY, pad=6)

    draw_uml_class(ax, 0.3, 4.75, 2.6, 1.75, "Movable", [], ["+getX(): int", "+getY(): int", "+moveTo(Position)", "+moveTo(int,int)", "+getStepDuration()"],
                   stereotype="interface", header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 3.25, 4.75, 2.8, 1.75, "AbstractAgent", ["-id: String (final)", "-x, -y: int"], ["+tick(Grid, List)", "+moveTo(Position)", "+moveTo(int,int)"],
                   stereotype="abstract", header_color=NAVY, bg=BOX_BLUE)
    draw_uml_class(ax, 6.4, 4.75, 2.75, 1.75, "Rechargeable", [], ["+getBatteryLevel()", "+recharge()", "+recharge(double)", "+needsRecharge(double)"],
                   stereotype="interface", header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 9.45, 4.55, 2.5, 1.95, "EntityRegistry<T>", ["-byId: Map<String,T>"], ["+register(T)", "+findById(String)", "+findByType(Class<S>)"],
                   stereotype="generic", header_color=AMBER, bg=BOX_AMBER)

    draw_uml_class(ax, 3.05, 2.25, 3.25, 2.05, "Robot", ["-battery: double", "-state: RobotState", "-load: Package", "-path: Queue<Point>"],
                   ["+tick(Grid, List)", "+tryYieldTo(Robot,...)", "+interactWithStation(...)", "+getTaskAffinity(Package)", "+recharge() / recharge(double)"],
                   stereotype="abstract", header_color=NAVY, bg=BOX_BLUE)

    draw_uml_class(ax, 0.3, 0.25, 2.55, 1.5, "StandardRobot", [], ["+getStepDuration(): 1.0", "+getChargeRatePerTick(): 10", "+getTaskAffinity(): 1.0"], header_color=BLUE)
    draw_uml_class(ax, 3.15, 0.25, 2.75, 1.5, "FastRobot", [], ["+getStepDuration(): 0.5", "+getChargeRatePerTick(): 12", "+getTaskAffinity(): 0.85 (light)"], header_color=BLUE)
    draw_uml_class(ax, 6.2, 0.25, 2.85, 1.5, "HeavyCarrierRobot", [], ["+getStepDuration(): 1.5", "+getChargeRatePerTick(): 8", "+getTaskAffinity(): 0.72 (heavy)"], header_color=BLUE)

    draw_uml_class(ax, 9.45, 2.25, 2.5, 1.85, "Station", ["-stationId: String", "-position: Position", "-resource: CapacityResource"],
                   ["+requestAccess(...)", "+acceptStow(...)", "+dispensePick(...)"],
                   stereotype="abstract", header_color=PURPLE, bg=BOX_PURPLE)
    draw_uml_class(ax, 9.45, 0.25, 2.5, 1.55, "Dock / Shelf / Charging", ["DockStation (cap K)", "ShelfStation (slot)", "ChargingStation (bay)"],
                   ["+estimateRechargeTicks(\n   Rechargeable)"], header_color=PURPLE)

    arrow(ax, (4.65, 4.30), (4.65, 4.74), style="-|>", color=NAVY)
    arrow(ax, (3.4, 4.30), (1.8, 4.74), style="-|>", ls="--", color=TEAL)
    arrow(ax, (5.9, 4.30), (7.6, 4.74), style="-|>", ls="--", color=TEAL)
    arrow(ax, (1.55, 1.75), (3.5, 2.25), style="-|>", color=BLUE)
    arrow(ax, (4.5, 1.75), (4.5, 2.25), style="-|>", color=BLUE)
    arrow(ax, (7.6, 1.75), (5.8, 2.25), style="-|>", color=BLUE)
    arrow(ax, (10.7, 1.80), (10.7, 2.24), style="-|>", color=PURPLE)
    arrow(ax, (6.32, 3.2), (9.42, 3.2), ls="--", color=SLATE, label="interacts", label_offset=(0, 0.16))

    fig.savefig(os.path.join(OUT_DIR, "fig_mod1_model_class.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # Module 2: DES Engine
    fig, ax = plt.subplots(figsize=(11.2, 5.2), dpi=220)
    ax.set_xlim(0, 12.0)
    ax.set_ylim(0, 5.8)
    ax.axis("off")
    ax.set_title("Module 2 UML Class Diagram — Discrete Event Simulation Kernel (com.warehouse.des)",
                 fontsize=10.4, fontweight="bold", color=NAVY, pad=6)

    draw_uml_class(ax, 0.3, 3.6, 2.7, 1.75, "SimContext", [], ["+now(): double", "+schedule(SimEvent)", "+scheduleAfter(double, ...)"],
                   stereotype="interface", header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 0.3, 0.65, 2.7, 2.35, "SimulationEngine", ["-currentTime: double", "-fel: PriorityQueue<SimEvent>", "-eventsProcessed: long"],
                   ["+schedule(SimEvent)", "+runUntil(double)", "+stepNext(): boolean"], header_color=NAVY, bg=BOX_BLUE)
    draw_uml_class(ax, 3.6, 3.6, 2.6, 1.75, "SimEvent", [], ["+getTime(): double", "+getSequence(): long", "+execute(SimContext)"],
                   stereotype="interface", header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 3.6, 1.45, 2.6, 1.65, "AbstractSimEvent", ["-time: double", "-seq: long"], ["+compareTo(SimEvent)"],
                   stereotype="abstract", header_color=NAVY, bg=BOX_BLUE)

    draw_uml_class(ax, 6.75, 3.6, 2.4, 1.75, "Concrete Events", ["MoveEvent", "DockServiceEvent", "TaskCompleteEvent", "ChargingCompletedEvent", "OrderArrivalEvent"],
                   ["+execute(SimContext)"], header_color=BLUE)
    draw_uml_class(ax, 9.45, 3.5, 2.35, 1.85, "CapacityResource", ["-capacity: int", "-inUse: int", "-waitQueue: Queue"],
                   ["+acquire(id, ctx, cb)", "+release(id, ctx)"], header_color=PURPLE, bg=BOX_PURPLE)
    draw_uml_class(ax, 6.75, 0.65, 5.05, 2.15, "DockDispatcher", ["-dockResources: Map<Position, CapacityResource>", "-dockStations: Map<Position, DockStation>"],
                   ["+registerStation(DockStation): void", "+requestDockService(Robot, Position, ctx, onDone)", "+getTotalActiveDockLoad(): int"],
                   header_color=AMBER, bg=BOX_AMBER)

    arrow(ax, (1.65, 3.0), (1.65, 3.58), style="-|>", ls="--", color=TEAL)
    arrow(ax, (4.9, 3.1), (4.9, 3.58), style="-|>", ls="--", color=TEAL)
    arrow(ax, (3.0, 2.2), (3.58, 2.2), label="FEL", label_offset=(0, 0.16))
    arrow(ax, (6.75, 4.2), (6.22, 2.4), style="-|>", color=BLUE)
    arrow(ax, (9.8, 2.8), (10.5, 3.48), label="manages", label_offset=(-0.55, 0))

    fig.savefig(os.path.join(OUT_DIR, "fig_mod2_des_class.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # Module 3: Simulation Strategies & Control
    fig, ax = plt.subplots(figsize=(11.5, 5.6), dpi=220)
    ax.set_xlim(0, 12.2)
    ax.set_ylim(0, 6.2)
    ax.axis("off")
    ax.set_title("Module 3 UML Class Diagram — Pathfinding, Task Auction, Commands & Control (com.warehouse.simulation)",
                 fontsize=10.0, fontweight="bold", color=NAVY, pad=6)

    draw_uml_class(ax, 0.3, 3.8, 3.0, 2.0, "WarehouseController", ["-grid: Grid", "-robotRegistry: EntityRegistry", "-stations: Map<Pos,Station>", "-engine: SimulationEngine"],
                   ["+startSimulation(int)", "+tick(): void", "+getActivePathfinder()"], header_color=NAVY, bg=BOX_BLUE)
    draw_uml_class(ax, 3.85, 4.15, 2.55, 1.65, "PathfindingStrategy", [], ["+findPath(Grid, Point,\n  Point, Set<Point>)"],
                   stereotype="interface", header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 3.85, 2.1, 2.55, 1.6, "AbstractGridPathfinder", ["#heuristic(Point,Point)"], ["+findPath(...) // Template", "#edgeCost(...): double"],
                   stereotype="abstract", header_color=NAVY, bg=BOX_BLUE)
    draw_uml_class(ax, 3.45, 0.25, 3.35, 1.4, "AStar / Highway / Greedy", ["AStarStrategy", "HighwayStrategy", "GreedyPathStrategy"],
                   ["#edgeCost() / #priority()"], header_color=BLUE)

    draw_uml_class(ax, 6.9, 4.15, 2.5, 1.65, "TaskAssignmentStrategy", [], ["+selectRobot(Order, List)\n  // default method", "+scoreRobot(Robot, Order)"],
                   stereotype="interface", header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 6.9, 2.1, 2.5, 1.6, "Assigner Subclasses", ["BatteryAwareAssigner", "NearestRobotAssigner", "RoundRobinAssigner"],
                   ["+scoreRobot(Robot, Order)"], header_color=BLUE)

    draw_uml_class(ax, 9.7, 4.15, 2.25, 1.65, "TaskCommand", [], ["+execute(): void", "+getDescription()"],
                   stereotype="interface", header_color=PURPLE, bg=BOX_PURPLE)
    draw_uml_class(ax, 9.7, 2.1, 2.25, 1.6, "Pick / Stow Commands", ["PickTaskCommand", "StowTaskCommand"], ["+execute(): void"], header_color=PURPLE)

    draw_uml_class(ax, 0.3, 0.35, 2.85, 2.6, "TrafficManager & Dispatcher", ["-controller: WarehouseController", "-stuckMonitor: StuckMonitor"],
                   ["+moveSingleRobot(Robot)", "+assignPendingOrders()", "+routeToCharger(Robot)"], header_color=AMBER, bg=BOX_AMBER)

    arrow(ax, (3.3, 4.9), (3.83, 4.9))
    arrow(ax, (5.12, 3.7), (5.12, 4.13), style="-|>", ls="--", color=TEAL)
    arrow(ax, (5.12, 1.65), (5.12, 2.08), style="-|>", color=BLUE)
    arrow(ax, (8.15, 3.7), (8.15, 4.13), style="-|>", ls="--", color=TEAL)
    arrow(ax, (10.82, 3.7), (10.82, 4.13), style="-|>", ls="--", color=PURPLE)
    arrow(ax, (1.72, 2.95), (1.72, 3.78), label="coordinates", label_offset=(0.65, 0))

    fig.savefig(os.path.join(OUT_DIR, "fig_mod3_sim_class.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)

    # Module 4: UI, Persistence & Concurrency
    fig, ax = plt.subplots(figsize=(11.2, 5.2), dpi=220)
    ax.set_xlim(0, 12.0)
    ax.set_ylim(0, 5.8)
    ax.axis("off")
    ax.set_title("Module 4 UML Class Diagram — Swing Mission Control UI, Concurrency & I/O (com.warehouse.ui / io)",
                 fontsize=10.2, fontweight="bold", color=NAVY, pad=6)

    draw_uml_class(ax, 0.3, 3.7, 2.5, 1.65, "JFrame / Listener", ["javax.swing.JFrame", "PropertyChangeListener"],
                   ["+propertyChange(evt)"], stereotype="JDK / Observer", header_color=TEAL, bg=BOX_TEAL)
    draw_uml_class(ax, 0.3, 0.55, 3.1, 2.6, "MainWindow", ["-controller: WarehouseController", "-simulationThread: Thread", "-simulationSpeed: volatile int", "-updatePending: AtomicBoolean"],
                   ["+propertyChange(evt)", "-startSimulationThread()", "-rebuildFromConfig()"], header_color=NAVY, bg=BOX_BLUE)

    draw_uml_class(ax, 3.9, 3.2, 2.75, 2.15, "UI Sub-Panels", ["WarehousePanel (2D)", "SidebarPanel", "StatsPanel / FleetTable", "CustomizationPanel"],
                   ["+paintComponent(Graphics)", "+zoomToFit(Dimension)", "+updateExtendedTelemetry(...)"], header_color=BLUE)

    draw_uml_class(ax, 7.2, 3.45, 2.25, 1.9, "ScenarioLoader / Writer", ["-MAPPER: ObjectMapper"],
                   ["+loadGridAndRobots(...)\n  throws InvalidScenario", "+saveScenario(Grid,\n  List<Robot>, String)"], header_color=AMBER, bg=BOX_AMBER)

    draw_uml_class(ax, 9.7, 3.45, 2.05, 1.9, "MetricsCollector", ["-history: List<Snapshot>"],
                   ["+record(...)", "+exportToCSV(String)\n  throws IOException"], header_color=PURPLE, bg=BOX_PURPLE)

    draw_uml_class(ax, 7.2, 0.65, 4.55, 2.1, "Custom Exception Hierarchy",
                   ["InvalidScenarioException extends Exception (Checked)", "WarehouseException extends RuntimeException", "  |- BatteryDepletedException", "  |- GridCollisionException"],
                   ["+getMessage(): String"], header_color=RED, bg="#FEF2F2")

    arrow(ax, (1.55, 3.15), (1.55, 3.68), style="-|>", color=TEAL)
    arrow(ax, (3.4, 2.4), (3.88, 3.6), label="composes", label_offset=(-0.45, 0.2))
    arrow(ax, (6.65, 4.35), (7.18, 4.35), label="Save/Load", label_offset=(0, 0.18))
    arrow(ax, (8.32, 3.45), (8.32, 2.77), ls="--", color=RED, label="throws", label_offset=(0.4, 0))

    fig.savefig(os.path.join(OUT_DIR, "fig_mod4_ui_io_class.png"), bbox_inches="tight", dpi=220)
    plt.close(fig)


if __name__ == "__main__":
    make_unime_seal()
    make_agile_scrum_overview()
    make_conceptual_architecture()
    make_sprint_burn_charts()
    make_activity_order_lifecycle()
    make_activity_map_builder()
    make_deployment_component()
    make_datastructure_class()
    make_use_case_diagrams()
    make_module_class_diagrams()
    print("Generated all UniME diagrams in", OUT_DIR)
