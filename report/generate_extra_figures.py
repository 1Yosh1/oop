#!/usr/bin/env python3
"""
Extra publication-quality figure generator for the expanded 25+ page Amazonia OOP Warehouse DES report.
Generates 4 300-DPI PNG figures:
  1. fig_fleet_mix_and_priority.png
  2. fig_dock_cap_and_battery_stress.png
  3. fig_procedural_scalability.png
  4. fig_robot_state_machine_and_slotting.png
"""

import os
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch, Circle

OUT_DIR = "/Users/eyoas/Documents/Personal/oop/report/latex_writeup/figures"
os.makedirs(OUT_DIR, exist_ok=True)

# Global publication styling (matches generate_figures.py)
plt.rcParams.update({
    "font.family": "sans-serif",
    "font.sans-serif": ["DejaVu Sans", "Helvetica", "Arial"],
    "axes.edgecolor": "#334155",
    "axes.linewidth": 0.9,
    "axes.titlesize": 12.0,
    "axes.titleweight": "bold",
    "axes.labelsize": 10.8,
    "axes.labelweight": "bold",
    "xtick.labelsize": 9.5,
    "ytick.labelsize": 9.5,
    "legend.fontsize": 9.2,
    "figure.facecolor": "white",
    "axes.facecolor": "white",
    "savefig.facecolor": "white",
    "savefig.dpi": 300,
})

# High-contrast, colorblind-friendly academic palette
NAVY = "#1B365D"
BLUE = "#2563EB"
SKY = "#60A5FA"
TEAL = "#0F766E"
EMERALD = "#059669"
CORAL = "#D95F02"
AMBER = "#D97706"
CRIMSON = "#DC2626"
PURPLE = "#6D28D9"
SLATE = "#334155"
MUTED = "#64748B"
LIGHT_BG = "#F8FAFC"


def style_axes(ax, grid_axis="y"):
    ax.spines["top"].set_visible(False)
    ax.spines["right"].set_visible(False)
    ax.grid(axis=grid_axis, linestyle="--", alpha=0.35, color="#94A3B8", zorder=0)
    ax.set_axisbelow(True)


# =============================================================================
# FIGURE 1: Fleet Specialization Mix (Exp. 6) & Order Priority Policy (Exp. 5)
# =============================================================================
def generate_fig1():
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(14.6, 5.4), gridspec_kw={"width_ratios": [1.18, 1.0]})
    fig.subplots_adjust(wspace=0.28)

    # --- Panel (a): Exp. 6 Fleet Specialization Mix Energy Efficiency ---
    fleets = [
        "100%\nStandard",
        "100%\nFast",
        "100%\nHeavy",
        "Balanced\n(25F/20H/55S)",
        "Specialist\n(50F/50H)",
    ]
    mixed_e = [6.59, 4.35, 6.71, 7.70, 6.31]
    heavy_e = [11.13, 9.36, 8.09, 9.33, 7.83]

    x = np.arange(len(fleets))
    w = 0.36

    b1 = ax1.bar(x - w / 2, mixed_e, width=w, color=TEAL, edgecolor=SLATE, linewidth=0.7,
                 label="MIXED Profile (Energy / Order)", zorder=3)
    b2 = ax1.bar(x + w / 2, heavy_e, width=w, color=CORAL, edgecolor=SLATE, linewidth=0.7,
                 label="HEAVY Profile (Energy / Order)", zorder=3)

    # Highlight Specialist HEAVY bar with stronger border
    b2[4].set_edgecolor(NAVY)
    b2[4].set_linewidth(1.8)

    for bar in b1:
        val = bar.get_height()
        ax1.text(bar.get_x() + bar.get_width() / 2, val + 0.22, f"{val:.2f}",
                 ha="center", va="bottom", fontsize=8.8, fontweight="bold", color=TEAL)
    for idx, bar in enumerate(b2):
        val = bar.get_height()
        fw = "bold"
        col = NAVY if idx == 4 else "#9A3412"
        ax1.text(bar.get_x() + bar.get_width() / 2, val + 0.22, f"{val:.2f}",
                 ha="center", va="bottom", fontsize=8.8, fontweight=fw, color=col)

    # Callout arrow to Specialist HEAVY bar (index 4)
    ax1.annotate(
        "Lowest HEAVY Energy: 7.83\n(-29.6% vs. 100% Standard)",
        xy=(4 + w / 2, 8.65),
        xytext=(2.55, 11.75),
        ha="center", va="center",
        fontsize=8.8, fontweight="bold", color=NAVY,
        bbox=dict(boxstyle="round,pad=0.38", facecolor="#EFF6FF", edgecolor=NAVY, linewidth=1.1),
        arrowprops=dict(arrowstyle="-|>", color=NAVY, lw=1.4, connectionstyle="arc3,rad=-0.18"),
        zorder=5,
    )

    ax1.set_xticks(x)
    ax1.set_xticklabels(fleets, fontsize=9.2)
    ax1.set_ylabel("Energy per Completed Order (units / order)")
    ax1.set_ylim(0, 14.3)
    ax1.set_title("(a) Fleet Specialization Mix Energy Efficiency (Exp. 6, 25 Robots)", pad=12, fontsize=11.3)
    ax1.legend(loc="upper right", frameon=True, facecolor="white", edgecolor="#CBD5E1")
    style_axes(ax1)

    # --- Panel (b): Exp. 5 Order Priority Policy Trade-Offs ---
    policies = [
        "PRIORITY\nFIRST",
        "FIFO",
        "HEAVIEST\nFIRST",
        "LIGHTEST\nFIRST",
    ]
    completed = [143, 145, 141, 147]
    collisions = [177, 145, 209, 137]

    x2 = np.arange(len(policies))
    w2 = 0.36

    p1 = ax2.bar(x2 - w2 / 2, completed, width=w2, color=NAVY, edgecolor=SLATE, linewidth=0.7,
                 label="Completed Orders (out of 200)", zorder=3)
    p2 = ax2.bar(x2 + w2 / 2, collisions, width=w2, color=AMBER, edgecolor=SLATE, linewidth=0.7,
                 label="Collision Boundaries Handled", zorder=3)

    for bar in p1:
        val = bar.get_height()
        ax2.text(bar.get_x() + bar.get_width() / 2, val + 3.5, f"{val}",
                 ha="center", va="bottom", fontsize=9.2, fontweight="bold", color=NAVY)
    for bar in p2:
        val = bar.get_height()
        ax2.text(bar.get_x() + bar.get_width() / 2, val + 3.5, f"{val}",
                 ha="center", va="bottom", fontsize=9.2, fontweight="bold", color="#92400E")

    # Subtle callout noting LIGHTEST_FIRST wins both throughput and lowest collisions
    ax2.annotate(
        "Best throughput (147)\n& lowest collisions (137)",
        xy=(3 + w2 / 2, 152),
        xytext=(2.88, 248),
        ha="center", va="center",
        fontsize=8.3, fontweight="bold", color=TEAL,
        bbox=dict(boxstyle="round,pad=0.32", facecolor="#F0FDFA", edgecolor=TEAL, linewidth=1.0),
        arrowprops=dict(arrowstyle="-|>", color=TEAL, lw=1.3, connectionstyle="arc3,rad=-0.12"),
        zorder=5,
    )

    ax2.set_xticks(x2)
    ax2.set_xticklabels(policies, fontsize=9.2)
    ax2.set_ylabel("Count (Orders / Collision Events)")
    ax2.set_ylim(0, 282)
    ax2.set_title("(b) Order Priority Policy Trade-Offs (Exp. 5, 30 Robots, 600 Ticks)", pad=12, fontsize=11.3)
    ax2.legend(loc="upper left", frameon=True, facecolor="white", edgecolor="#CBD5E1")
    style_axes(ax2)

    out_path = os.path.join(OUT_DIR, "fig_fleet_mix_and_priority.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight")
    plt.close(fig)
    print(f"Saved: {out_path}")


# =============================================================================
# FIGURE 2: Dock Capacity Saturation (Exp. 7) & Battery Stress Matrix (Exp. 8)
# =============================================================================
def generate_fig2():
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(14.4, 5.4))
    fig.subplots_adjust(wspace=0.32)

    # --- Panel (a): Exp. 7 Dock Capacity Saturation Curve ---
    caps = np.array([1, 2, 3, 5])
    ticks_smart = np.array([797, 710, 695, 695])
    ticks_strict = np.array([797, 684, 695, 695])
    avg_task = np.array([371.17, 357.96, 336.46, 336.46])

    # Shade saturation plateau
    ax1.axvspan(3.0, 5.3, color="#F1F5F9", alpha=0.85, zorder=0)
    ax1.axvline(3.0, color=MUTED, linestyle=":", linewidth=1.4, zorder=1)

    l1, = ax1.plot(caps, ticks_smart, color=NAVY, marker="o", markersize=7.5, linewidth=2.4,
                   label="Ticks to 200 (SMART_EVASION)", zorder=4)
    l2, = ax1.plot(caps, ticks_strict, color=BLUE, marker="s", markersize=6.8, linewidth=2.0,
                   linestyle="--", label="Ticks to 200 (STRICT_WAIT)", zorder=3)

    # Data labels for left axis
    ax1.text(1.0, 804, "797", ha="center", va="bottom", fontsize=9.0, fontweight="bold", color=NAVY)
    ax1.text(2.04, 716, "710", ha="left", va="bottom", fontsize=9.0, fontweight="bold", color=NAVY)
    ax1.text(2.0, 676, "684", ha="center", va="top", fontsize=9.0, fontweight="bold", color=BLUE)
    ax1.text(3.0, 703, "695", ha="center", va="bottom", fontsize=9.0, fontweight="bold", color=NAVY)
    ax1.text(5.0, 703, "695", ha="center", va="bottom", fontsize=9.0, fontweight="bold", color=NAVY)

    ax1.set_xticks(caps)
    ax1.set_xticklabels(["1", "2", "3", "5"])
    ax1.set_xlim(0.6, 5.35)
    ax1.set_ylim(640, 845)
    ax1.set_xlabel("Dock Concurrent Capacity (robots / dock)")
    ax1.set_ylabel("Ticks to Complete 200 Orders", color=NAVY)
    ax1.tick_params(axis="y", colors=NAVY)
    style_axes(ax1, grid_axis="y")

    # Right y-axis: Avg Task Time
    ax1_r = ax1.twinx()
    ax1_r.spines["top"].set_visible(False)
    ax1_r.spines["right"].set_color(CORAL)
    ax1_r.spines["right"].set_linewidth(1.0)

    l3, = ax1_r.plot(caps, avg_task, color=CORAL, marker="D", markersize=6.8, linewidth=2.2,
                     linestyle="-.", label="Avg Task Time (sim-t)", zorder=5)

    # Offset right axis cleanly so coral curve sits nicely without colliding with blue labels
    ax1_r.set_ylim(310, 415)
    ax1_r.set_ylabel("Avg Task Time (sim-t)", color=CORAL)
    ax1_r.tick_params(axis="y", colors=CORAL)

    ax1_r.text(0.95, 364.5, "371.2", ha="center", va="top", fontsize=8.8, fontweight="bold", color=CORAL,
               bbox=dict(boxstyle="round,pad=0.12", facecolor="white", edgecolor="none", alpha=0.88), zorder=6)
    ax1_r.text(2.06, 361.5, "358.0", ha="left", va="bottom", fontsize=8.8, fontweight="bold", color=CORAL)
    ax1_r.text(3.0, 330.5, "336.5", ha="center", va="top", fontsize=8.8, fontweight="bold", color=CORAL)
    ax1_r.text(5.0, 330.5, "336.5", ha="center", va="top", fontsize=8.8, fontweight="bold", color=CORAL)

    # Saturation knee annotation
    ax1.annotate(
        "Physical Dock-Mouth\nSaturation Knee (cap = 3)",
        xy=(3.0, 745),
        xytext=(4.15, 772),
        ha="center", va="center",
        fontsize=8.6, fontweight="bold", color=SLATE,
        bbox=dict(boxstyle="round,pad=0.35", facecolor="white", edgecolor=SLATE, linewidth=1.0),
        arrowprops=dict(arrowstyle="-|>", color=SLATE, lw=1.3),
        zorder=6,
    )

    lines = [l1, l2, l3]
    labels = [ln.get_label() for ln in lines]
    ax1.legend(lines, labels, loc="upper right", frameon=True, facecolor="white", edgecolor="#CBD5E1", fontsize=8.5)
    ax1.set_title("(a) Dock Capacity Saturation Curve (Exp. 7, 40 Robots)", pad=12)

    # --- Panel (b): Exp. 8 Battery Drain Stress & Survival Matrix ---
    drains = ["1.0× Drain\n(Nominal)", "2.0× Drain\n(Elevated)", "3.0× Drain\n(Extreme Stress)"]
    c_20 = [0, 16, 23]
    c_35 = [4, 18, 25]
    c_50 = [12, 26, 46]

    x2 = np.arange(len(drains))
    w = 0.25

    b20 = ax2.bar(x2 - w, c_20, width=w, color=CORAL, edgecolor=SLATE, linewidth=0.7,
                  label="20% Low-Battery Threshold", zorder=3)
    b35 = ax2.bar(x2, c_35, width=w, color=BLUE, edgecolor=SLATE, linewidth=0.7,
                  label="35% Low-Battery Threshold", zorder=3)
    b50 = ax2.bar(x2 + w, c_50, width=w, color=TEAL, edgecolor=SLATE, linewidth=0.7,
                  label="50% Low-Battery Threshold", zorder=3)

    for bars, col in [(b20, "#9A3412"), (b35, NAVY), (b50, TEAL)]:
        for bar in bars:
            val = bar.get_height()
            ax2.text(bar.get_x() + bar.get_width() / 2, val + 0.9, f"{val}",
                     ha="center", va="bottom", fontsize=9.0, fontweight="bold", color=col)

    # Crisp red crash markers on 3.0x / 20% and 3.0x / 35%
    ax2.annotate(
        "× 1 crash",
        xy=(2 - w, 26.8),
        xytext=(1.55, 39.0),
        ha="center", va="center",
        fontsize=8.6, fontweight="bold", color="white",
        bbox=dict(boxstyle="round,pad=0.30", facecolor=CRIMSON, edgecolor="#991B1B", linewidth=1.0),
        arrowprops=dict(arrowstyle="-|>", color=CRIMSON, lw=1.4, connectionstyle="arc3,rad=0.14"),
        zorder=6,
    )
    ax2.annotate(
        "× 1 crash",
        xy=(2.0, 28.8),
        xytext=(1.88, 47.0),
        ha="center", va="center",
        fontsize=8.6, fontweight="bold", color="white",
        bbox=dict(boxstyle="round,pad=0.30", facecolor=CRIMSON, edgecolor="#991B1B", linewidth=1.0),
        arrowprops=dict(arrowstyle="-|>", color=CRIMSON, lw=1.4, connectionstyle="arc3,rad=0.08"),
        zorder=6,
    )
    # Green survival badge on 3.0x / 50%
    ax2.annotate(
        "✓ 0 crashes\n(100% survival)",
        xy=(2 + w, 49.5),
        xytext=(2 + w - 0.05, 56.5),
        ha="center", va="center",
        fontsize=8.5, fontweight="bold", color="white",
        bbox=dict(boxstyle="round,pad=0.30", facecolor=EMERALD, edgecolor="#065F46", linewidth=1.0),
        arrowprops=dict(arrowstyle="-|>", color=EMERALD, lw=1.4),
        zorder=6,
    )

    ax2.set_xticks(x2)
    ax2.set_xticklabels(drains, fontsize=9.3)
    ax2.set_ylabel("Charging Cycles Initiated (Charge Starts)")
    ax2.set_ylim(0, 64)
    ax2.set_title("(b) Battery Drain Stress & Survival Matrix (Exp. 8, 25 Robots)", pad=12)
    ax2.legend(loc="upper left", frameon=True, facecolor="white", edgecolor="#CBD5E1")
    style_axes(ax2)

    out_path = os.path.join(OUT_DIR, "fig_dock_cap_and_battery_stress.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight")
    plt.close(fig)
    print(f"Saved: {out_path}")


# =============================================================================
# FIGURE 3: Procedural Floor Scalability (Exp. 9) & DES/GA Convergence (Exp. 9 & 10)
# =============================================================================
def generate_fig3():
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(14.4, 5.4))
    fig.subplots_adjust(wspace=0.28)

    # --- Panel (a): Exp. 9 Procedural Floor Throughput & Density Sensitivity ---
    grids = [
        "40×30\n(15R)",
        "55×45\n(25R)",
        "70×60\n(35R)",
        "90×70\n(45R)",
    ]
    d25 = [120, 148, 160, 170]
    d45 = [121, 142, 159, 178]
    d65 = [120, 148, 158, 164]

    x = np.arange(len(grids))
    w = 0.25

    b1 = ax1.bar(x - w, d25, width=w, color=SKY, edgecolor=SLATE, linewidth=0.7,
                 label="25% Shelf Density", zorder=3)
    b2 = ax1.bar(x, d45, width=w, color=NAVY, edgecolor=SLATE, linewidth=0.7,
                 label="45% Shelf Density", zorder=3)
    b3 = ax1.bar(x + w, d65, width=w, color=TEAL, edgecolor=SLATE, linewidth=0.7,
                 label="65% Shelf Density", zorder=3)

    b2[3].set_edgecolor(CORAL)
    b2[3].set_linewidth(1.8)

    for bars, col in [(b1, BLUE), (b2, NAVY), (b3, TEAL)]:
        for bar in bars:
            val = bar.get_height()
            ax1.text(bar.get_x() + bar.get_width() / 2, val + 2.5, f"{val}",
                     ha="center", va="bottom", fontsize=8.6, fontweight="bold", color=col)

    ax1.annotate(
        "Optimal Peak: 178\n(90×70 @ 45% density)",
        xy=(3.0, 185.5),
        xytext=(2.05, 206),
        ha="center", va="center",
        fontsize=8.6, fontweight="bold", color=CORAL,
        bbox=dict(boxstyle="round,pad=0.33", facecolor="#FFF7ED", edgecolor=CORAL, linewidth=1.1),
        arrowprops=dict(arrowstyle="-|>", color=CORAL, lw=1.4, connectionstyle="arc3,rad=-0.12"),
        zorder=6,
    )

    ax1.set_xticks(x)
    ax1.set_xticklabels(grids, fontsize=9.4)
    ax1.set_ylabel("Completed Orders (out of 200, 600 Ticks)")
    ax1.set_ylim(0, 224)
    ax1.set_title("(a) Procedural Floor Throughput & Density Sensitivity (Exp. 9)", pad=12)
    ax1.legend(loc="upper left", frameon=True, facecolor="white", edgecolor="#CBD5E1")
    style_axes(ax1)

    # --- Panel (b): Exp. 9 DES Kernel Throughput + Exp. 10 GA Fitness Inset ---
    wall_ms = [45.4, 117.1, 207.3, 356.5]
    events_k = [11.6, 18.7, 25.5, 32.3]

    x2 = np.arange(len(grids))
    bar_w = 0.42
    bars_w = ax2.bar(x2, wall_ms, width=bar_w, color="#DBEAFE", edgecolor=NAVY, linewidth=1.1,
                     label="DES Wall Time (ms, 45% density)", zorder=2)

    for idx, bar in enumerate(bars_w):
        val = bar.get_height()
        if idx == 0:
            y_pos, va = val + 8, "bottom"
        elif idx == 3:
            # Place well below the orange 32.3k diamond marker
            y_pos, va = val - 68, "center"
        else:
            y_pos, va = val - 20, "center"
        ax2.text(bar.get_x() + bar.get_width() / 2, y_pos,
                 f"{val:.1f} ms", ha="center", va=va,
                 fontsize=8.5, fontweight="bold", color=NAVY, zorder=4)

    ax2.set_xticks(x2)
    ax2.set_xticklabels(grids, fontsize=9.4)
    ax2.set_ylabel("DES Execution Wall Time (ms)", color=NAVY)
    ax2.tick_params(axis="y", colors=NAVY)
    ax2.set_ylim(0, 465)
    style_axes(ax2)

    ax2_r = ax2.twinx()
    ax2_r.spines["top"].set_visible(False)
    ax2_r.spines["right"].set_color(CORAL)
    ax2_r.spines["right"].set_linewidth(1.0)

    l_ev, = ax2_r.plot(x2, events_k, color=CORAL, marker="D", markersize=7.2, linewidth=2.3,
                       label="DES Events Executed (×10³)", zorder=5)
    for idx, ev in enumerate(events_k):
        if idx == 1:
            # Place slightly below-right of the diamond so it never touches inset x-ticks
            ax2_r.text(x2[idx] + 0.08, ev - 2.4, f"{ev:.1f}k", ha="left", va="top",
                       fontsize=8.7, fontweight="bold", color=CORAL,
                       bbox=dict(boxstyle="round,pad=0.14", facecolor="white", edgecolor="none", alpha=0.88),
                       zorder=6)
        else:
            y_off = 1.7 if idx != 3 else 2.2
            ax2_r.text(x2[idx], ev + y_off, f"{ev:.1f}k", ha="center", va="bottom",
                       fontsize=8.7, fontweight="bold", color=CORAL,
                       bbox=dict(boxstyle="round,pad=0.14", facecolor="white", edgecolor="none", alpha=0.88),
                       zorder=6)

    ax2_r.set_ylabel("DES Events Executed (thousands)", color=CORAL)
    ax2_r.tick_params(axis="y", colors=CORAL)
    ax2_r.set_ylim(0, 45)

    h1, lb1 = ax2.get_legend_handles_labels()
    h2, lb2 = ax2_r.get_legend_handles_labels()
    ax2.legend(h1 + h2, lb1 + lb2, loc="upper right", frameon=True, facecolor="white",
               edgecolor="#CBD5E1", fontsize=8.0)
    ax2.set_title("(b) DES Kernel Scaling & GA Fitness Convergence (Exp. 9 & 10)", pad=12, fontsize=11.3)

    # Inset: Exp. 10 GA Fitness Convergence (cleanly positioned in upper-left open space)
    ax_in = ax2.inset_axes([0.13, 0.59, 0.37, 0.33])
    gens = [1, 2, 3, 4]
    fitness = [805, 875, 885, 885]
    ax_in.plot(gens, fitness, color=EMERALD, marker="o", markersize=5.5, linewidth=2.0, zorder=4)
    ax_in.fill_between(gens, 785, fitness, color=EMERALD, alpha=0.12, zorder=2)

    for g, f in zip(gens, fitness):
        ax_in.text(g, f + 7.0, f"{f}", ha="center", va="bottom",
                   fontsize=7.6, fontweight="bold", color="#065F46")

    ax_in.set_title("Exp. 10: GA Fitness (30×25, 6R)", fontsize=7.9, fontweight="bold", color=SLATE, pad=4)
    ax_in.set_xticks(gens)
    ax_in.set_xticklabels(["G1", "G2", "G3", "G4"], fontsize=7.6)
    ax_in.set_ylabel("Fitness", fontsize=7.6, fontweight="bold", color=SLATE, labelpad=2)
    ax_in.set_ylim(785, 920)
    ax_in.set_xlim(0.65, 4.35)
    ax_in.tick_params(axis="y", labelsize=7.3)
    ax_in.grid(axis="y", linestyle="--", alpha=0.35, color="#94A3B8")
    ax_in.set_facecolor("white")
    for sp in ax_in.spines.values():
        sp.set_edgecolor("#64748B")
        sp.set_linewidth(0.85)

    out_path = os.path.join(OUT_DIR, "fig_procedural_scalability.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight")
    plt.close(fig)
    print(f"Saved: {out_path}")


# =============================================================================
# FIGURE 4: UML State Machine of RobotState & 70x60 Spatial Zone Schematic
# =============================================================================
def draw_state_box(ax, cx, cy, w, h, name, subtitle=None, bg="#FFFFFF", border=NAVY,
                   text_col=NAVY, double_border=False):
    x, y = cx - w / 2, cy - h / 2
    # Shadow
    sh = FancyBboxPatch((x + 0.5, y - 0.5), w, h, boxstyle="round,pad=0.0,rounding_size=2.0",
                        facecolor="#CBD5E1", edgecolor="none", alpha=0.45, zorder=2)
    ax.add_patch(sh)
    # Main rounded state
    box = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.0,rounding_size=2.0",
                         facecolor=bg, edgecolor=border, linewidth=1.6, zorder=3)
    ax.add_patch(box)
    if double_border:
        inner = FancyBboxPatch((x + 0.9, y + 0.9), w - 1.8, h - 1.8,
                               boxstyle="round,pad=0.0,rounding_size=1.4",
                               facecolor="none", edgecolor=border, linewidth=1.0, zorder=4)
        ax.add_patch(inner)

    if subtitle:
        ax.text(cx, cy + 1.15, name, ha="center", va="center", fontsize=8.8,
                fontweight="bold", color=text_col, zorder=5)
        ax.text(cx, cy - 1.65, subtitle, ha="center", va="center", fontsize=6.9,
                color=MUTED, style="italic", zorder=5)
    else:
        ax.text(cx, cy, name, ha="center", va="center", fontsize=8.9,
                fontweight="bold", color=text_col, zorder=5)


def draw_transition(ax, start, end, label="", label_pos=None, rad=0.0, color=SLATE,
                    ls="-", lw=1.25, label_col=None, fs=7.2):
    arr = FancyArrowPatch(
        start, end,
        connectionstyle=f"arc3,rad={rad}",
        arrowstyle="-|>,head_length=5.5,head_width=3.2",
        color=color, linestyle=ls, linewidth=lw, zorder=4
    )
    ax.add_patch(arr)
    if label:
        if label_pos is None:
            lx = (start[0] + end[0]) / 2
            ly = (start[1] + end[1]) / 2
        else:
            lx, ly = label_pos
        ax.text(
            lx, ly, label, ha="center", va="center", fontsize=fs,
            fontweight="bold", color=label_col or color,
            bbox=dict(boxstyle="round,pad=0.16", facecolor="white", edgecolor="none", alpha=0.92),
            zorder=6
        )


def generate_fig4():
    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(15.6, 6.8), gridspec_kw={"width_ratios": [1.02, 1.08]})
    fig.subplots_adjust(wspace=0.14)

    # =========================================================================
    # LEFT PANEL (a): UML State Machine Diagram of RobotState (All 9 States)
    # =========================================================================
    ax1.set_xlim(0, 100)
    ax1.set_ylim(0, 100)
    ax1.axis("off")

    # Subtle diagram frame
    frame = FancyBboxPatch((0.8, 1.2), 98.4, 97.6, boxstyle="round,pad=0.0,rounding_size=1.8",
                           facecolor="#FAFBFD", edgecolor="#CBD5E1", linewidth=1.0, zorder=0)
    ax1.add_patch(frame)

    ax1.set_title("(a) UML State Machine of RobotState (9 Lifecycle States)", pad=10, fontsize=11.8)

    # Initial pseudostate (black filled circle)
    init_dot = Circle((20, 88), radius=1.9, facecolor="#0F172A", edgecolor="#0F172A", zorder=5)
    ax1.add_patch(init_dot)
    ax1.text(20, 92.2, "Initial", ha="center", va="bottom", fontsize=7.6, fontweight="bold", color=SLATE)

    # 9 State Boxes
    # Row 1 (Top): IDLE
    draw_state_box(ax1, 50, 88, 22, 9.2, "IDLE", "awaiting auction", bg="#EFF6FF", border=NAVY, text_col=NAVY)

    # Row 2 (Upper-mid): RECEIVING (left) and PICKING (right)
    draw_state_box(ax1, 18, 65, 22, 9.2, "RECEIVING", "to inbound dock", bg="#FFFFFF", border=BLUE, text_col=BLUE)
    draw_state_box(ax1, 82, 65, 22, 9.2, "PICKING", "to target shelf", bg="#FFFFFF", border=TEAL, text_col=TEAL)

    # Row 3 (Lower-mid): STOWING (left), SHIPPING (center), CARRYING (right)
    draw_state_box(ax1, 18, 41, 22, 9.2, "STOWING", "to assigned shelf", bg="#FFFFFF", border=BLUE, text_col=BLUE)
    draw_state_box(ax1, 50, 51, 21, 9.2, "SHIPPING", "at outbound dock", bg="#FFF7ED", border=CORAL, text_col="#9A3412")
    draw_state_box(ax1, 82, 41, 22, 9.2, "CARRYING", "payload transit", bg="#F0FDFA", border=TEAL, text_col=TEAL)

    # Row 4 (Bottom - Energy & Fault Recovery): CHARGING, STUCK, CRASHED
    draw_state_box(ax1, 18, 13, 23, 9.5, "CHARGING", "north wall dock", bg="#ECFDF5", border=EMERALD, text_col="#065F46")
    draw_state_box(ax1, 50, 13, 22, 9.5, "STUCK", "deadlock evasion", bg="#FFFBEB", border=AMBER, text_col="#92400E")
    draw_state_box(ax1, 82, 13, 23, 9.5, "CRASHED", "terminal state", bg="#FEF2F2", border=CRIMSON,
                   text_col="#991B1B", double_border=True)

    # --- Transitions ---
    # Initial -> IDLE
    draw_transition(ax1, (22.0, 88.0), (38.8, 88.0), "spawn", (30.5, 90.4), color="#0F172A", fs=7.3)

    # Inbound Flow: IDLE -> RECEIVING -> STOWING -> IDLE
    draw_transition(ax1, (39.0, 85.2), (22.5, 69.8), "StowTaskCommand", (26.0, 78.6), rad=0.14, color=BLUE)
    draw_transition(ax1, (18.0, 60.2), (18.0, 45.8), "TaskStartEvent\n(item loaded)", (18.0, 53.0), color=BLUE, fs=7.0)
    draw_transition(ax1, (29.2, 43.2), (43.5, 83.2), "stowed\n(shelf)", (35.5, 66.2), rad=-0.12, color=BLUE, fs=7.0)

    # Outbound Flow: IDLE -> PICKING -> CARRYING -> SHIPPING -> IDLE
    draw_transition(ax1, (61.0, 85.2), (77.5, 69.8), "PickTaskCommand", (74.5, 78.6), rad=-0.14, color=TEAL)
    draw_transition(ax1, (82.0, 60.2), (82.0, 45.8), "TaskStartEvent\n(shelf pick)", (82.0, 53.0), color=TEAL, fs=7.0)
    draw_transition(ax1, (70.8, 43.0), (60.6, 48.2), "at dock", (66.5, 43.4), rad=-0.08, color=CORAL, fs=7.0)
    draw_transition(ax1, (50.0, 55.8), (50.0, 83.2), "delivered", (50.0, 69.8), color=CORAL, fs=7.2)

    # Charging transitions (left outer corridor & bottom-left)
    draw_transition(ax1, (6.8, 63.0), (6.8, 16.5), "battery\n< 35%", (7.6, 29.0), rad=0.22,
                    color=EMERALD, ls="--", fs=6.9)
    draw_transition(ax1, (22.0, 17.9), (41.0, 83.2), "ChargingCompleted\nEvent", (28.5, 29.0), rad=0.10,
                    color=EMERALD, fs=6.9)

    # Deadlock / STUCK transitions
    draw_transition(ax1, (48.0, 46.2), (48.0, 18.0), "wait > 5 ticks", (44.0, 32.0), color=AMBER, ls="--", fs=7.0)
    draw_transition(ax1, (53.2, 18.0), (53.2, 46.2), "evade / replan", (58.2, 26.5), color=AMBER, fs=7.0)

    # Terminal CRASHED transition
    draw_transition(ax1, (82.0, 36.2), (82.0, 18.0), "BatteryDepleted\nException", (82.0, 27.2),
                    color=CRIMSON, ls="--", lw=1.4, fs=7.0)
    # Dashed horizontal hint from STUCK/any active -> CRASHED
    draw_transition(ax1, (61.2, 13.0), (70.3, 13.0), "0% batt", (65.8, 9.8), color=CRIMSON, ls=":", lw=1.2, fs=6.8)

    # =========================================================================
    # RIGHT PANEL (b): 70x60 Mega Warehouse Spatial Zone & Rotary Flow Schematic
    # =========================================================================
    ax2.set_xlim(-4.5, 74.5)
    ax2.set_ylim(64.5, -5.5)  # y=0 at North (top), y=59 at South (bottom)
    ax2.set_aspect("equal")
    ax2.set_title("(b) 70×60 Mega Warehouse Spatial Zones & Rotary Flow", pad=10, fontsize=11.8)

    # Warehouse outer boundary (0..70, 0..60)
    floor = patches.Rectangle((0, 0), 70, 60, facecolor="#F8FAFC", edgecolor=NAVY, linewidth=1.6, zorder=1)
    ax2.add_patch(floor)

    # 1. North Charging Wall (y = 0, 25 chargers)
    ax2.add_patch(patches.Rectangle((4, 0), 62, 2.0, facecolor="#D1FAE5", edgecolor=EMERALD, linewidth=0.9, zorder=2))
    for cx in np.linspace(5.5, 64.5, 25):
        ax2.add_patch(patches.Rectangle((cx - 0.65, 0.25), 1.3, 1.4, facecolor=EMERALD, edgecolor="none", zorder=3))
    ax2.text(35, -2.5, "North Charging Wall (y = 0, 25 Chargers)", ha="center", va="center",
             fontsize=8.3, fontweight="bold", color="#065F46")

    # 2. North & South Staging Bays (y=2..4 and y=56..58)
    ax2.add_patch(patches.Rectangle((5, 2.5), 60, 2.6, facecolor="#E2E8F0", edgecolor="#64748B",
                                    linewidth=0.7, linestyle="--", zorder=2))
    ax2.text(35, 3.8, "North Staging Bay (y = 2..4)", ha="center", va="center",
             fontsize=7.6, fontweight="bold", color=SLATE, zorder=4)

    ax2.add_patch(patches.Rectangle((5, 55.4), 60, 2.6, facecolor="#E2E8F0", edgecolor="#64748B",
                                    linewidth=0.7, linestyle="--", zorder=2))
    ax2.text(35, 56.7, "South Staging Bay (y = 56..58)", ha="center", va="center",
             fontsize=7.6, fontweight="bold", color=SLATE, zorder=4)

    # 3. West Inbound Docks (x = 0, 10 docks)
    ax2.add_patch(patches.Rectangle((0, 7), 2.2, 46, facecolor="#DBEAFE", edgecolor=BLUE, linewidth=0.9, zorder=2))
    for dy in np.linspace(9, 51, 10):
        ax2.add_patch(patches.Rectangle((0.2, dy - 1.1), 1.7, 2.2, facecolor=BLUE, edgecolor="none", zorder=3))
    ax2.text(-2.6, 30, "West Inbound Docks (x = 0, 10 Docks)", ha="center", va="center",
             rotation=90, fontsize=8.3, fontweight="bold", color=BLUE)

    # Rotary exit arrows on West perimeter highway (x = 2.6..5.0)
    for ry in [14, 30, 46]:
        rot_w = FancyArrowPatch((2.4, ry - 2.0), (4.6, ry + 2.2),
                                connectionstyle="arc3,rad=-0.55",
                                arrowstyle="-|>,head_length=4.5,head_width=2.6",
                                color=BLUE, linewidth=1.3, zorder=5)
        ax2.add_patch(rot_w)

    # 4. East Outbound Docks (x = 69, 10 docks)
    ax2.add_patch(patches.Rectangle((67.8, 7), 2.2, 46, facecolor="#FFEDD5", edgecolor=CORAL, linewidth=0.9, zorder=2))
    for dy in np.linspace(9, 51, 10):
        ax2.add_patch(patches.Rectangle((68.1, dy - 1.1), 1.7, 2.2, facecolor=CORAL, edgecolor="none", zorder=3))
    ax2.text(72.6, 30, "East Outbound Docks (x = 69, 10 Docks)", ha="center", va="center",
             rotation=270, fontsize=8.3, fontweight="bold", color=CORAL)

    # Rotary exit arrows on East perimeter highway (x = 65.0..67.4)
    for ry in [14, 30, 46]:
        rot_e = FancyArrowPatch((67.6, ry + 2.0), (65.4, ry - 2.2),
                                connectionstyle="arc3,rad=-0.55",
                                arrowstyle="-|>,head_length=4.5,head_width=2.6",
                                color=CORAL, linewidth=1.3, zorder=5)
        ax2.add_patch(rot_e)

    # 5. Interior Shelf Zones (x = 6..64, y = 7..53)
    # Zone A: Normal Nearest-Inbound (x=6..44, y=7..38)
    ax2.add_patch(patches.Rectangle((6.2, 7.2), 38.2, 31.2, facecolor="#EFF6FF", edgecolor="#93C5FD",
                                    linewidth=1.1, zorder=2))
    # Draw stylized shelf pods inside Normal Zone
    for px in range(8, 43, 6):
        for py in range(9, 36, 5):
            ax2.add_patch(patches.Rectangle((px, py), 4.0, 2.4, facecolor="#BFDBFE", edgecolor="#60A5FA",
                                            linewidth=0.45, zorder=3))
    ax2.text(25.3, 22.8, "Normal Slotting Zone\n(Nearest-Inbound Shelves)",
             ha="center", va="center", fontsize=8.4, fontweight="bold", color=NAVY,
             bbox=dict(boxstyle="round,pad=0.32", facecolor="white", edgecolor=NAVY, alpha=0.93, linewidth=0.9),
             zorder=6)

    # Zone B: South Reinforced Zone (y >= 40, >20 kg) (x=6..44, y=40..53)
    ax2.add_patch(patches.Rectangle((6.2, 40.0), 38.2, 13.4, facecolor="#FEF3C7", edgecolor=AMBER,
                                    linewidth=1.3, linestyle="--", zorder=2))
    for px in range(8, 43, 6):
        for py in [42, 47.5]:
            ax2.add_patch(patches.Rectangle((px, py), 4.0, 2.4, facecolor="#FDE68A", edgecolor=AMBER,
                                            linewidth=0.45, zorder=3))
    ax2.text(25.3, 46.7, "South Reinforced Zone (y ≥ 40, >20 kg)",
             ha="center", va="center", fontsize=8.1, fontweight="bold", color="#92400E",
             bbox=dict(boxstyle="round,pad=0.28", facecolor="white", edgecolor=AMBER, alpha=0.94, linewidth=0.9),
             zorder=6)

    # Zone C: East Hot Zone (HIGH Priority) (x=46..64, y=7..53)
    ax2.add_patch(patches.Rectangle((46.0, 7.2), 17.8, 46.2, facecolor="#FFEDD5", edgecolor=CORAL,
                                    linewidth=1.3, linestyle="--", zorder=2))
    for px in [47.8, 53.4, 59.0]:
        for py in range(9, 51, 5):
            ax2.add_patch(patches.Rectangle((px, py), 3.6, 2.4, facecolor="#FED7AA", edgecolor=CORAL,
                                            linewidth=0.45, zorder=3))
    ax2.text(54.9, 30.0, "East Hot Zone\n(HIGH Priority\nFast-Outbound)",
             ha="center", va="center", fontsize=8.2, fontweight="bold", color="#9A3412",
             bbox=dict(boxstyle="round,pad=0.32", facecolor="white", edgecolor=CORAL, alpha=0.94, linewidth=0.9),
             zorder=6)

    # Subtle one-way highway directional indicators in central corridor (y=39.2) & perimeter
    ax2.annotate("", xy=(42, 39.2), xytext=(12, 39.2),
                 arrowprops=dict(arrowstyle="-|>", color=SLATE, lw=1.1, alpha=0.65), zorder=5)
    ax2.annotate("", xy=(18, 6.2), xytext=(52, 6.2),
                 arrowprops=dict(arrowstyle="-|>", color=SLATE, lw=1.1, alpha=0.65), zorder=5)
    ax2.annotate("", xy=(52, 54.4), xytext=(18, 54.4),
                 arrowprops=dict(arrowstyle="-|>", color=SLATE, lw=1.1, alpha=0.65), zorder=5)

    # Coordinate ticks & clean border styling
    ax2.set_xticks([0, 10, 20, 30, 40, 50, 60, 69])
    ax2.set_yticks([0, 10, 20, 30, 40, 50, 59])
    ax2.set_xlabel("Warehouse X Coordinate (tiles, West → East)", fontsize=9.6, labelpad=4)
    ax2.set_ylabel("Warehouse Y Coordinate (tiles, North → South)", fontsize=9.6, labelpad=4)
    ax2.tick_params(labelsize=8.4)
    for sp in ["top", "right", "left", "bottom"]:
        ax2.spines[sp].set_visible(False)

    # Compact footer note for rotary flow
    ax2.text(35, 62.6, "Curved perimeter arrows denote one-way rotary dock-exit lanes preventing head-on deadlocks.",
             ha="center", va="center", fontsize=7.9, style="italic", color=MUTED)

    out_path = os.path.join(OUT_DIR, "fig_robot_state_machine_and_slotting.png")
    fig.savefig(out_path, dpi=300, bbox_inches="tight")
    plt.close(fig)
    print(f"Saved: {out_path}")


if __name__ == "__main__":
    generate_fig1()
    generate_fig2()
    generate_fig3()
    generate_fig4()
    print("All 4 extra figures generated successfully.")
