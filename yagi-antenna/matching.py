"""Designs a lumped element network that matches the antenna to its cable, using parts you can buy or wind."""
from dataclasses import dataclass

import numpy as np

E12 = (1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)
COPPER = 5.8e7                # Conductivity, S/m
MU0 = 4e-7 * np.pi


@dataclass
class Coil:
    """Air-core coil. Lengths are in metres."""
    turns: int
    former: float             # Diameter of the rod it is wound on
    wire: float               # Wire diameter
    length: float

    @property
    def diameter(self):
        """Diameter to the middle of the wire."""
        return self.former + self.wire

    @property
    def inductance(self):
        """Wheeler's formula."""
        r, l = self.diameter / 2 / 0.0254, self.length / 0.0254
        return 1e-6 * r ** 2 * self.turns ** 2 / (9 * r + 10 * l)

    def resistance(self, frequency):
        """Resistance of the wire with skin effect. The real value is higher, since nearby turns affect each other."""
        skin = 1 / np.sqrt(np.pi * frequency * MU0 * COPPER)
        wire_length = np.hypot(np.pi * self.diameter * self.turns, self.length)
        return wire_length / (COPPER * np.pi * self.wire * skin)


def design(ZL, Z0, frequency):
    """
    Coil in series and a capacitor across the line. Returns (L, C, capacitor_at_antenna).

    The capacitor usually goes across the cable. If the antenna's resistance is more than Z0,
    or it is too inductive, the capacitor has to go across the antenna instead.
    """
    if ZL.real <= 0:
        raise ValueError(f"The antenna's resistance must be more than 0, not {ZL.real:.1f} ohms")
    w = 2 * np.pi * frequency
    if ZL.real < Z0:
        X = np.sqrt(ZL.real * (Z0 - ZL.real)) - ZL.imag
        if X > 0:
            return X / w, np.sqrt((Z0 - ZL.real) / ZL.real) / Z0 / w, False
    root = np.sqrt(ZL.real / Z0 * (abs(ZL) ** 2 - Z0 * ZL.real))
    return Z0 / ZL.real * root / w, (ZL.imag + root) / abs(ZL) ** 2 / w, True


def input_impedance(ZL, frequency, L, C, capacitor_at_antenna=False, coil_resistance=0.0, lead_inductance=0.0):
    """Impedance seen by the cable. The leads add inductance in series with the capacitor."""
    w = 2 * np.pi * np.asarray(frequency)
    coil = 1j * w * L + coil_resistance
    capacitor = 1 / (1j * w * C) + 1j * w * lead_inductance
    if capacitor_at_antenna:
        return coil + parallel(ZL, capacitor)
    return parallel(ZL + coil, capacitor)


def parallel(a, b):
    return a * b / (a + b)


def reflection(Z, Z0):
    return np.abs((Z - Z0) / (Z + Z0))


def return_loss_db(Z, Z0):
    """S11 in dB. More negative is better."""
    return 20 * np.log10(np.maximum(reflection(Z, Z0), 1e-6))


def swr(Z, Z0):
    gamma = np.minimum(reflection(Z, Z0), 0.999999)
    return (1 + gamma) / (1 - gamma)


def nearest_e12(value):
    decade = 10.0 ** np.floor(np.log10(value))
    options = [m * d for d in (decade / 10, decade, decade * 10) for m in E12]
    return min(options, key=lambda v: abs(np.log(v / value)))


def tune_coil(ZL, Z0, frequency, C, capacitor_at_antenna=False, **stray):
    """Inductance that gives the best match with a given capacitor. This is what squeezing the coil does."""
    options = np.linspace(1e-9, 100e-9, 9901)
    return options[np.argmin(reflection(input_impedance(ZL, frequency, options, C, capacitor_at_antenna, **stray), Z0))]


def wind_coil(inductance, former=4e-3, wire=0.8e-3):
    """Fewest turns that reach the inductance with the turns at least half a wire apart."""
    for turns in range(1, 30):
        coil = Coil(turns, former, wire, 0)
        r = coil.diameter / 2 / 0.0254
        coil.length = (1e-6 * r ** 2 * turns ** 2 / inductance - 9 * r) / 10 * 0.0254
        if coil.length >= 1.5 * wire * turns:
            return coil
    raise ValueError("No sensible coil. Try a wider former.")
