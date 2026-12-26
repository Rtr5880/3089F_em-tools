"""Run with: python -m unittest"""
import unittest

import numpy as np

import matching
import yagi
from solver import C0, ETA0, Rod, Simulation

F = 309e6
WAVELENGTH = C0 / F


class SolverTest(unittest.TestCase):
    def test_thin_dipole_matches_theory(self):
        """A very thin dipole, cut to resonance, has a resistance of about 72 ohms and a gain of 2.15 dBi."""
        lengths = np.linspace(0.46, 0.50, 9)
        sims = [Simulation([Rod(0, n * WAVELENGTH, 1e-5)], F, driven=0) for n in lengths]
        reactance = [s.impedance.imag for s in sims]
        self.assertAlmostEqual(np.interp(0, reactance, [s.impedance.real for s in sims]), 72, delta=1.5)
        self.assertAlmostEqual(sims[4].forward_gain(), 2.15, delta=0.03)

    def test_power_in_equals_power_out(self):
        """The gain averaged over every direction is the efficiency."""
        sim = yagi.simulate(yagi.build(yagi.FINAL_DESIGN, WAVELENGTH), F)
        along, weight = np.polynomial.legendre.leggauss(40)
        around = np.radians(np.arange(0, 360, 5))
        across = np.sqrt(1 - along ** 2)[:, None]
        gain = sim.gain(across * np.cos(around), along[:, None], across * np.sin(around))
        self.assertAlmostEqual((gain.mean(1) * weight).sum() / 2, sim.efficiency, delta=0.005)

    def test_field_far_away_gives_the_same_gain(self):
        """The gain can also be worked out from the electric field a long way from the antenna."""
        sim = yagi.simulate(yagi.build(yagi.FINAL_DESIGN, WAVELENGTH), F)
        for way in ((1, 0, 0), (-1, 0, 0), (0.6, 0.48, 0.64)):
            field = np.linalg.norm(sim.electric_field(np.array(way) * 1e4))
            self.assertAlmostEqual(4 * np.pi * 1e8 * field ** 2 / (2 * ETA0), float(sim.gain(*way)), delta=0.01)

    def test_gain_matches_nbs_measurements(self):
        """Within 0.5 dB of the 3, 5 and 6 element antennas in NBS Technical Note 688."""
        from check_with_nec import NBS
        for directors, gap, measured in NBS.values():
            rods = [Rod(-0.2, 0.482, 0.0085), Rod(0, 0.47, 0.0085)]
            rods += [Rod((i + 1) * gap, length, 0.0085) for i, length in enumerate(directors)]
            self.assertAlmostEqual(Simulation(rods, C0).forward_gain(), measured, delta=0.5)

    def test_more_joints_gives_the_same_answer(self):
        rods = yagi.build(yagi.FINAL_DESIGN, WAVELENGTH)
        coarse, fine = Simulation(rods, F), Simulation(rods, F, joints=61)
        self.assertAlmostEqual(coarse.forward_gain(), fine.forward_gain(), delta=0.02)
        self.assertLess(abs(coarse.impedance - fine.impedance), 1)


class MatchingTest(unittest.TestCase):
    def test_exact_values_give_a_perfect_match(self):
        """Covers low and high resistances, and antennas that are too long and too short."""
        for ZL in (30 - 15j, 10 + 0j, 45 + 5j, 30 + 60j, 64 + 27j, 64 - 27j, 120 + 0j):
            L, C, at_antenna = matching.design(ZL, 50, F)
            self.assertGreater(min(L, C), 0)
            self.assertAlmostEqual(abs(matching.input_impedance(ZL, F, L, C, at_antenna) - 50), 0, places=6)

    def test_nearest_e12(self):
        self.assertAlmostEqual(matching.nearest_e12(8.5e-12) * 1e12, 8.2)
        self.assertAlmostEqual(matching.nearest_e12(9.4e-12) * 1e12, 10)

    def test_coil_has_the_inductance_asked_for(self):
        self.assertAlmostEqual(matching.wind_coil(20e-9).inductance * 1e9, 20, places=6)


class DesignTest(unittest.TestCase):
    def test_final_design(self):
        sim = yagi.simulate(yagi.build(yagi.FINAL_DESIGN, WAVELENGTH), F)
        self.assertGreater(sim.forward_gain(), 9.8)
        self.assertGreater(sim.front_to_back(), 15)

    def test_measured_lengths_are_used_as_they_are(self):
        rods = yagi.build(dict(reflector=475, driven=437, directors=(427, 407), reflector_gap=194, director_gaps=(194, 243)))
        self.assertEqual([round(r.length * 1000) for r in rods], [475, 437, 427, 407])
        self.assertAlmostEqual(rods[-1].position - rods[0].position, 0.631)


if __name__ == "__main__":
    unittest.main()
