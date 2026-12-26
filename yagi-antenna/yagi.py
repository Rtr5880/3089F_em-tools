"""
4-element Yagi-Uda antenna: design, simulation and matching network.

    python yagi.py                      Uses the settings below
    python yagi.py --frequency 433      Scales the design to another frequency (MHz)

To simulate an antenna that has already been built, put its measurements in MEASURED_MM.
"""
import argparse
import csv
from pathlib import Path

import numpy as np

import matching
import plots
import view3d
from solver import C0, Rod, Simulation

# ---------------------------------------------------------------- Settings
FREQUENCY = 309e6             # Hz
Z0 = 50.0                     # Impedance of the cable, ohms
ROD_DIAMETER = 6e-3           # m
CONDUCTIVITY = 3.5e7          # Aluminium, S/m

# Everything here is in wavelengths. Directors are listed from the driven element outwards.
FIRST_DESIGN = dict(reflector=0.482, driven=0.47, directors=(0.432, 0.432), reflector_gap=0.2, director_gaps=(0.2, 0.2))
FINAL_DESIGN = dict(reflector=0.49, driven=0.45, directors=(0.44, 0.42), reflector_gap=0.2, director_gaps=(0.2, 0.25))

# Same names as above, but in millimetres. Leave as None to use FINAL_DESIGN.
MEASURED_MM = None

LEAD_INDUCTANCE = 4e-9        # For a ceramic capacitor with about 2 to 3 mm of wire on each side, H
CUTTING_ERROR = 1e-3          # m
CAPACITOR_TOLERANCE = 0.10
# ------------------------------------------------------------------------

NAMES = ("Reflector", "Driven element", "Director 1", "Director 2")
HERE = Path(__file__).parent


def build(design, wavelength=None):
    """Turns a design into rods, rounded to the nearest millimetre. Without a wavelength, it is already in mm."""
    def metres(value):
        return round(value * wavelength * 1000) / 1000 if wavelength else value / 1000
    positions = [-metres(design["reflector_gap"]), 0.0]
    for gap in design["director_gaps"]:
        positions.append(positions[-1] + metres(gap))
    lengths = [design["reflector"], design["driven"], *design["directors"]]
    return [Rod(x, metres(length), ROD_DIAMETER) for x, length in zip(positions, lengths)]


def simulate(rods, frequency):
    return Simulation(rods, frequency, conductivity=CONDUCTIVITY)


def bandwidth(frequencies, values, limit, f0):
    """Range of frequencies around f0 where values stay below the limit."""
    centre = int(np.argmin(np.abs(frequencies - f0)))
    if values[centre] > limit:
        return None
    low = high = centre
    while low > 0 and values[low - 1] <= limit:
        low -= 1
    while high < len(values) - 1 and values[high + 1] <= limit:
        high += 1
    return frequencies[low], frequencies[high]


def tolerance_check(rods, frequency, L, C, at_antenna, builds=100):
    """Worst and typical SWR when the rods and capacitor are slightly off, before and after adjusting the coil."""
    random = np.random.default_rng(1)
    fixed, tuned = [], []
    for _ in range(builds):
        cut = [Rod(r.position, r.length + random.uniform(-1, 1) * CUTTING_ERROR, r.diameter) for r in rods]
        Z = simulate(cut, frequency).impedance
        actual_C = C * (1 + random.uniform(-1, 1) * CAPACITOR_TOLERANCE)
        fixed.append(matching.swr(matching.input_impedance(Z, frequency, L, actual_C, at_antenna), Z0))
        best = matching.tune_coil(Z, Z0, frequency, actual_C, at_antenna)
        tuned.append(matching.swr(matching.input_impedance(Z, frequency, best, actual_C, at_antenna), Z0))
    return np.array(fixed), np.array(tuned)


def write_nec(rods, frequency, path):
    """Wire model for NEC2 programs such as 4nec2. Feko can also import the wires from it."""
    lines = [f"CM 4-element Yagi-Uda antenna at {frequency / 1e6:g} MHz", "CM Rods along y, pointing along x, in free space", "CE"]
    for tag, rod in enumerate(rods, 1):
        half = rod.length / 2
        lines.append(f"GW {tag} 21 {rod.position:.4f} {-half:.4f} 0 {rod.position:.4f} {half:.4f} 0 {rod.diameter / 2:.5f}")
    lines += ["GE 0", "EK", f"LD 5 0 0 0 {CONDUCTIVITY:.3g}", "EX 0 2 11 0 1 0", f"FR 0 1 0 0 {frequency / 1e6:g} 0",
              "RP 0 37 73 1000 0 0 5 5", "EN"]
    path.write_text("\n".join(lines) + "\n")


def write_pattern(sim, path):
    """Radiation pattern for the network coverage app, with the rods standing vertically."""
    theta = np.arange(0, 360, 5)                              # 0 is up, 90 is forwards and 270 is behind
    a = np.radians(theta)
    gain = sim.gain(np.sin(a), np.cos(a), 0)
    lines = ["% 4-element Yagi-Uda antenna with vertical rods, pointing along +x",
             "% theta is measured in degrees from the z axis. F is normalised power, from 0 to 1.",
             f"f = {sim.frequency / 1e6:g}e6", f"directivity = {gain.max() / sim.efficiency:.3f}", "theta, F"]
    lines += [f"{t}, {g / gain.max():.5f}" for t, g in zip(theta, gain)]
    path.write_text("\n".join(lines) + "\n")


def print_design(title, rods, sim):
    print(f"\n{title}")
    for name, rod in zip(NAMES, rods):
        print(f"  {name:<15}{rod.length * 1000:5.0f} mm long, at {(rod.position - rods[0].position) * 1000:4.0f} mm")
    print(f"  Gain {sim.forward_gain():.1f} dBi, front-to-back {sim.front_to_back():.1f} dB, "
          f"impedance {sim.impedance.real:.1f} {sim.impedance.imag:+.1f}j ohms")


def main():
    parser = argparse.ArgumentParser(description="Designs and simulates a 4-element Yagi-Uda antenna")
    parser.add_argument("--frequency", type=float, default=FREQUENCY / 1e6, help="in MHz")
    f0 = parser.parse_args().frequency * 1e6
    wavelength = C0 / f0
    print(f"Frequency {f0 / 1e6:g} MHz, wavelength {wavelength * 1000:.1f} mm, rods {ROD_DIAMETER * 1000:g} mm thick")

    first = build(FIRST_DESIGN, wavelength)
    print_design("First design, on paper", first, simulate(first, f0))
    rods = build(MEASURED_MM) if MEASURED_MM else build(FINAL_DESIGN, wavelength)
    sim = simulate(rods, f0)
    print_design("Final design", rods, sim)
    print(f"  Efficiency {sim.efficiency * 100:.1f}%")

    ZL = sim.impedance
    L, C, at_antenna = matching.design(ZL, Z0, f0)
    print(f"\nMatching to {Z0:g} ohms\n  Exact values: {L * 1e9:.1f} nH in series, {C * 1e12:.1f} pF across the {'antenna' if at_antenna else 'cable'}")
    C_real = matching.nearest_e12(C)
    L_real = matching.tune_coil(ZL, Z0, f0, C_real, at_antenna)
    coil = matching.wind_coil(L_real)
    R = coil.resistance(f0)
    matched = matching.input_impedance(ZL, f0, L_real, C_real, at_antenna, R)
    print(f"  Real parts: {C_real * 1e12:.1f} pF, and {L_real * 1e9:.1f} nH from {coil.turns} turns of "
          f"{coil.wire * 1000:g} mm wire on a {coil.former * 1000:g} mm former, stretched to {coil.length * 1000:.1f} mm")
    print(f"  Matched impedance {matched.real:.1f} {matched.imag:+.1f}j ohms, S11 {matching.return_loss_db(matched, Z0):.1f} dB, "
          f"SWR {matching.swr(matched, Z0):.2f} (was {matching.swr(ZL, Z0):.1f})")
    in_series = matched.real if at_antenna else ZL.real + R
    print(f"  Lost in the coil: {R / in_series * 100:.1f}%")

    w = 2 * np.pi * f0
    print(f"  With {LEAD_INDUCTANCE * 1e9:g} nH of lead inductance:")
    for value in (C_real, matching.nearest_e12(C_real / 1.2)):
        best = matching.tune_coil(ZL, Z0, f0, value, at_antenna, lead_inductance=LEAD_INDUCTANCE)
        Z = matching.input_impedance(ZL, f0, best, value, at_antenna, lead_inductance=LEAD_INDUCTANCE)
        acts_like = 1 / (w * (1 / (w * value) - w * LEAD_INDUCTANCE))
        print(f"    {value * 1e12:.1f} pF acts like {acts_like * 1e12:.1f} pF, best SWR {matching.swr(Z, Z0):.2f} with {best * 1e9:.1f} nH")

    frequencies = np.linspace(0.93 * f0, 1.07 * f0, 57)
    sweep = [simulate(rods, f) for f in frequencies]
    Z = np.array([s.impedance for s in sweep])
    gain = np.array([s.forward_gain() for s in sweep])
    front_to_back = np.array([s.front_to_back() for s in sweep])
    after = matching.input_impedance(Z, frequencies, L_real, C_real, at_antenna, R)
    fine = np.linspace(frequencies[0], frequencies[-1], 1401)
    fine_swr = np.interp(fine, frequencies, matching.swr(after, Z0))
    band = bandwidth(fine, fine_swr, 2, f0)
    if band:
        print(f"  SWR below 2 from {band[0] / 1e6:.1f} to {band[1] / 1e6:.1f} MHz ({(band[1] - band[0]) / 1e6:.1f} MHz)")

    fixed, tuned = tolerance_check(rods, f0, L_real, C_real, at_antenna)
    print(f"\n{len(fixed)} random builds, rods within {CUTTING_ERROR * 1000:g} mm and capacitor within {CAPACITOR_TOLERANCE * 100:g}%")
    print(f"  Coil left alone: SWR {np.median(fixed):.2f} typical, {fixed.max():.2f} worst")
    print(f"  Coil adjusted:   SWR {np.median(tuned):.2f} typical, {tuned.max():.2f} worst")

    results = HERE / "results" / f"{f0 / 1e6:g}MHz"
    results.mkdir(parents=True, exist_ok=True)
    write_nec(rods, f0, results / "yagi.nec")
    write_pattern(sim, results / "yagi.nri")
    with open(results / "sweep.csv", "w", newline="") as file:
        writer = csv.writer(file)
        writer.writerow(["frequency_MHz", "R_ohm", "X_ohm", "S11_antenna_dB", "S11_matched_dB", "SWR_matched", "gain_dBi", "front_to_back_dB"])
        for i, f in enumerate(frequencies):
            writer.writerow([f"{f / 1e6:.3f}"] + [f"{v:.3f}" for v in (
                Z[i].real, Z[i].imag, matching.return_loss_db(Z[i], Z0), matching.return_loss_db(after[i], Z0),
                matching.swr(after[i], Z0), gain[i], front_to_back[i])])

    plots.antenna(rods, NAMES, results / "antenna.png")
    plots.polar(sim, results / "pattern-polar.png")
    plots.s11(frequencies, matching.return_loss_db(Z, Z0), matching.return_loss_db(after, Z0), f0, results / "s11.png")
    plots.impedance(frequencies, Z, f0, results / "impedance.png")
    plots.gain(frequencies, gain, front_to_back, f0, results / "gain.png")
    plots.circuit(ZL, L_real, C_real, at_antenna, coil, f0, results / "matching-network.png")
    view3d.pattern(sim, rods, path=results / "pattern-3d.png")
    view3d.pattern(sim, rods, cut=True, path=results / "pattern-3d-cut.png")
    view3d.near_field(sim, rods, results / "near-field.png")
    view3d.waves(sim, rods, results / "waves.gif")
    print(f"\nSaved the graphs, model and data in {results.relative_to(HERE)}")


if __name__ == "__main__":
    main()
