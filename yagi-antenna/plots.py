"""Draws the graphs and diagrams used in the README."""
import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

BLUE, ORANGE = "#257de0", "#f47230"
INK, GREY, LINE = "#191919", "#666666", "#dddddd"

plt.rcParams.update({
    "font.family": "DejaVu Sans", "font.size": 10, "text.color": INK, "axes.labelcolor": GREY,
    "xtick.color": GREY, "ytick.color": GREY, "axes.edgecolor": LINE, "axes.grid": True, "grid.color": "#eeeeee",
    "axes.spines.top": False, "axes.spines.right": False, "axes.titlesize": 11, "axes.titlelocation": "left",
    "axes.axisbelow": True, "lines.linewidth": 2, "legend.frameon": False, "savefig.dpi": 150, "savefig.facecolor": "white",
})


def save(figure, path):
    figure.savefig(path, bbox_inches="tight", pad_inches=0.15)
    plt.close(figure)


def mark_frequency(axis, f0):
    axis.axvline(f0 / 1e6, color=GREY, linewidth=1, linestyle=(0, (4, 3)))
    axis.annotate(f"{f0 / 1e6:g} MHz", (f0 / 1e6, 1), xycoords=("data", "axes fraction"), xytext=(5, -4),
                  textcoords="offset points", va="top", color=GREY, fontsize=9)


def antenna(rods, names, path):
    """Top view with every measurement in millimetres."""
    figure, axis = plt.subplots(figsize=(8, 6))
    start = rods[0].position
    longest = max(rod.length for rod in rods) * 1000
    end = (rods[-1].position - start) * 1000
    axis.plot([-25, end + 25], [0, 0], color=LINE, linewidth=7, solid_capstyle="round", zorder=1)
    for i, (rod, name) in enumerate(zip(rods, names)):
        x, half = (rod.position - start) * 1000, rod.length * 500
        colour = ORANGE if i == 1 else BLUE
        for low, high in (((-half, -9), (9, half)) if i == 1 else ((-half, half),)):
            axis.plot([x, x], [low, high], color=colour, linewidth=5, solid_capstyle="butt", zorder=2)
        axis.text(x, longest / 2 + 16, f"{name}\n{rod.length * 1000:.0f} mm", ha="center", va="bottom")
    axis.annotate("Feed point", ((rods[1].position - start) * 1000 + 6, -4), xytext=(30, -42), textcoords="offset points",
                  color=GREY, arrowprops=dict(arrowstyle="-", color=GREY, linewidth=1))
    y = -longest / 2 - 28
    for a, b in zip(rods, rods[1:]):
        left, right = (a.position - start) * 1000, (b.position - start) * 1000
        axis.annotate("", (left, y), (right, y), arrowprops=dict(arrowstyle="<->", color=GREY, linewidth=1, shrinkA=0, shrinkB=0))
        axis.text((left + right) / 2, y - 8, f"{right - left:.0f} mm", ha="center", va="top", color=GREY)
    axis.annotate("", (end + 115, 0), (end + 40, 0), arrowprops=dict(arrowstyle="-|>", color=INK, linewidth=1.5))
    axis.text(end + 78, 12, "Points\nthis way", ha="center", va="bottom")
    axis.set(xlim=(-65, end + 125), ylim=(y - 35, longest / 2 + 75), aspect="equal")
    axis.axis("off")
    save(figure, path)


def polar(sim, path):
    """Gain around the two main planes."""
    angles = np.linspace(-180, 180, 721)
    floor, top = -30, 15
    figure, axis = plt.subplots(figsize=(7.4, 7.4), subplot_kw=dict(projection="polar"))
    axis.set_theta_zero_location("N")
    axis.set_theta_direction(-1)
    for name, gain, colour in (("E-plane, in line with the rods", sim.e_plane(angles), "#0072bd"),
                               ("H-plane, at right angles to the rods", sim.h_plane(angles), "#e8112d")):
        axis.plot(np.radians(angles), np.clip(gain, floor, None), color=colour, linewidth=2.6,
                  label=f"{name} (beamwidth {beamwidth(angles, gain):.0f}°)")
    axis.set(rlim=(floor, top), rticks=[-20, -10, 0, 10])
    axis.set_yticklabels(["-20", "-10", "0", "10"], color=INK)
    axis.set_yticks(np.arange(floor, top, 2.5), minor=True)
    axis.set_rlabel_position(3)
    axis.set_thetagrids(range(0, 360, 30), color=INK, fontsize=12)
    axis.grid(color="#9a9a9a", linestyle=(0, (5, 4)), linewidth=0.7)
    axis.grid(which="minor", axis="y", color="#c4c4c4", linestyle=(0, (5, 4)), linewidth=0.5)
    axis.spines["polar"].set(color=INK, linewidth=1.2)
    axis.set_title(f"Total Gain [dBi], {sim.frequency / 1e6:g} MHz", loc="center", fontsize=14, pad=16)
    axis.legend(loc="upper center", bbox_to_anchor=(0.5, -0.06), frameon=True, fancybox=False, edgecolor=INK, fontsize=11)
    save(figure, path)


def beamwidth(angles, gain):
    """Width of the main beam in degrees, where the power is within half of the maximum."""
    centre = int(np.argmin(np.abs(angles)))
    limit = gain[centre] - 10 * np.log10(2)
    low = high = centre
    while gain[low - 1] >= limit:
        low -= 1
    while gain[high + 1] >= limit:
        high += 1
    return angles[high] - angles[low]


def s11(frequencies, before, after, f0, path):
    figure, axis = plt.subplots(figsize=(8, 4.2))
    f = frequencies / 1e6
    axis.plot(f, before, color=ORANGE, label="Antenna only")
    axis.plot(f, after, color=BLUE, label="With the matching network")
    axis.axhline(-10, color=GREY, linewidth=1, linestyle=(0, (1, 2)))
    axis.text(f[-1], -10.5, "-10 dB", ha="right", va="top", color=GREY, fontsize=9)
    mark_frequency(axis, f0)
    axis.set(xlabel="Frequency (MHz)", ylabel="S11 (dB)", xlim=(f[0], f[-1]), ylim=(-40, 1))
    axis.set_title("Signal reflected back into the 50 Ω cable (lower is better)")
    axis.legend(loc="lower left")
    save(figure, path)


def impedance(frequencies, Z, f0, path):
    figure, axis = plt.subplots(figsize=(8, 4.2))
    f = frequencies / 1e6
    axis.plot(f, Z.real, color=BLUE, label="Resistance")
    axis.plot(f, Z.imag, color=ORANGE, label="Reactance")
    axis.axhline(0, color=GREY, linewidth=1)
    mark_frequency(axis, f0)
    axis.set(xlabel="Frequency (MHz)", ylabel="Ω", xlim=(f[0], f[-1]))
    axis.set_title("Input impedance of the antenna, before matching")
    axis.legend(loc="lower right")
    save(figure, path)


def gain(frequencies, forward, front_to_back, f0, path):
    figure, axes = plt.subplots(1, 2, figsize=(10, 3.8))
    f = frequencies / 1e6
    for axis, values, title, unit in ((axes[0], forward, "Gain", "dBi"), (axes[1], front_to_back, "Front-to-back ratio", "dB")):
        axis.plot(f, values, color=BLUE)
        mark_frequency(axis, f0)
        axis.set(xlabel="Frequency (MHz)", ylabel=unit, xlim=(f[0], f[-1]), ylim=(0, None))
        axis.set_ylim(top=axis.get_ylim()[1] * 1.12)
        axis.set_title(title)
    figure.subplots_adjust(wspace=0.22)
    save(figure, path)


def circuit(ZL, L, C, capacitor_at_antenna, coil, f0, path):
    """Cable on the left, antenna on the right."""
    figure, axis = plt.subplots(figsize=(8, 3.3))
    wire = dict(color=INK, linewidth=1.8, solid_capstyle="round")
    top, bottom = 2.0, 0.0
    c, l = (4.6, 1.2) if capacitor_at_antenna else (2, 3.4)          # Positions of the capacitor and the coil
    axis.plot([0, l], [top, top], **wire)
    turns = np.linspace(0, coil.turns * np.pi, 200)
    axis.plot(l + 1.6 * turns / turns[-1], top + 0.28 * np.abs(np.sin(turns)), color=BLUE, linewidth=2.2)
    axis.plot([l + 1.6, 7.6, 7.6], [top, top, 1.45], **wire)
    axis.plot([0, 7.6, 7.6], [bottom, bottom, 0.55], **wire)
    axis.plot([c, c], [top, 1.12], **wire)
    axis.plot([c, c], [0.88, bottom], **wire)
    for y in (1.12, 0.88):
        axis.plot([c - 0.4, c + 0.4], [y, y], color=ORANGE, linewidth=3)
    axis.add_patch(plt.Rectangle((7.25, 0.55), 0.7, 0.9, facecolor="white", edgecolor=INK, linewidth=1.8))
    for y in (top, bottom):
        axis.plot(0, y, "o", markersize=7, markerfacecolor="white", markeredgecolor=INK, markeredgewidth=1.8)
        axis.plot(c, y, "o", markersize=6, color=INK)
    axis.text(-0.2, 1, "50 Ω\ncable", ha="right", va="center")
    axis.text(c + 0.55, 1, f"C = {C * 1e12:.1f} pF\nceramic", va="center")
    axis.text(l + 0.8, top + 0.42, f"L = {L * 1e9:.1f} nH", ha="center", va="bottom")
    axis.text(l + 0.8, top - 0.15, f"{coil.turns} turns of {coil.wire * 1000:g} mm wire\non a {coil.former * 1000:g} mm former,\n"
              f"{coil.length * 1000:.1f} mm long", ha="center", va="top", color=GREY, fontsize=9)
    sign = "+" if ZL.imag >= 0 else "-"
    axis.text(8.15, 1, f"Antenna at {f0 / 1e6:g} MHz\n{ZL.real:.1f} {sign} j{abs(ZL.imag):.1f} Ω", va="center")
    axis.set(xlim=(-1.2, 11), ylim=(-0.3, 2.9))
    axis.axis("off")
    save(figure, path)
