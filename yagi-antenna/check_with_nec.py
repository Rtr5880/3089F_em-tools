"""
Runs the same antenna through NEC2, a separate and widely used antenna simulator, and compares the answers.

It needs the nec2c program (on Ubuntu or Debian: sudo apt install nec2c).
"""
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

import yagi
from solver import C0, Rod, Simulation

# Antennas measured by the National Bureau of Standards (Technical Note 688, table 1), in wavelengths.
# All have a 0.482 reflector 0.2 behind the driven element, and rods 0.0085 thick. Gains are in dBi.
# The note uses a folded dipole as the driven element. A plain rod is used here, which doesn't change the gain much.
NBS = {"3 elements": ((0.442,), 0.2, 7.1 + 2.15), "5 elements": ((0.428, 0.424, 0.428), 0.2, 9.2 + 2.15),
       "6 elements": ((0.428, 0.420, 0.420, 0.428), 0.25, 10.2 + 2.15)}


def run_nec(rods, frequency, conductivity):
    """Returns the impedance, forward gain and front-to-back ratio from NEC2."""
    cards = ["CE"]
    for tag, rod in enumerate(rods, 1):
        half = rod.length / 2
        cards.append(f"GW {tag} 41 {rod.position:.6f} {-half:.6f} 0 {rod.position:.6f} {half:.6f} 0 {rod.diameter / 2:.6f}")
    cards += ["GE 0", "EK", f"LD 5 0 0 0 {conductivity}", "EX 0 2 21 0 1 0", f"FR 0 1 0 0 {frequency / 1e6:.6f} 0",
              "RP 0 1 2 1000 90 0 0 180", "EN"]
    with tempfile.TemporaryDirectory() as folder:
        source, result = Path(folder, "in.nec"), Path(folder, "out.txt")
        source.write_text("\n".join(cards) + "\n")
        subprocess.run(["nec2c", "-i", source, "-o", result], check=True)
        text = result.read_text()
    feed = re.search(r"\n\s+2\s+\d+\s+(.*)", text.split("ANTENNA INPUT PARAMETERS")[1])[1].split()
    pattern = text.split("RADIATION PATTERNS")[1].splitlines()
    gains = [float(line.split()[4]) for line in pattern if re.match(r"\s+90\.00\s", line)]
    return complex(float(feed[4]), float(feed[5])), gains[0], gains[0] - gains[1]


def row(name, sim, nec, extra=""):
    print(f"{name:<16}{sim.forward_gain():8.1f}{nec[1]:8.1f}{sim.front_to_back():10.1f}{nec[2]:7.1f}"
          f"{sim.impedance.real:12.1f} {sim.impedance.imag:+6.1f}j{nec[0].real:9.1f} {nec[0].imag:+6.1f}j{extra}")


def main():
    if not shutil.which("nec2c"):
        sys.exit("nec2c is not installed")
    print(f"{'':<16}{'Gain (dBi)':>16}{'Front-to-back':>17}{'Impedance (ohms)':>28}")
    print(f"{'':<16}{'yagi':>8}{'NEC2':>8}{'yagi':>10}{'NEC2':>7}{'yagi':>17}{'NEC2':>17}")
    f0 = yagi.FREQUENCY
    rods = yagi.build(yagi.MEASURED_MM) if yagi.MEASURED_MM else yagi.build(yagi.FINAL_DESIGN, C0 / f0)
    for frequency in (0.97 * f0, 0.985 * f0, f0, 1.015 * f0, 1.03 * f0):
        row(f"{frequency / 1e6:.1f} MHz", yagi.simulate(rods, frequency), run_nec(rods, frequency, yagi.CONDUCTIVITY))
    print("\nAntennas measured by NBS, at 400 MHz")
    f, w = 400e6, C0 / 400e6
    for name, (directors, gap, measured) in NBS.items():
        d = 0.0085 * w
        test = [Rod(-0.2 * w, 0.482 * w, d), Rod(0, 0.47 * w, d)]
        test += [Rod((i + 1) * gap * w, length * w, d) for i, length in enumerate(directors)]
        row(name, Simulation(test, f, conductivity=yagi.CONDUCTIVITY), run_nec(test, f, yagi.CONDUCTIVITY), f"   measured gain {measured:.1f}")


if __name__ == "__main__":
    main()
