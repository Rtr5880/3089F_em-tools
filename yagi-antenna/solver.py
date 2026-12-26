"""
Simulates antennas made of straight, parallel rods, such as dipoles and Yagi-Uda antennas.

It uses the method of moments, which Feko also uses for wires. Each rod is split into short
sections, the current is found at every joint between them, and those currents then give the
input impedance, gain and radiation pattern.

The rods point along y and are spaced along x, which is the direction the antenna points in.
There is no ground, boom or cable in the model.
"""
from dataclasses import dataclass

import numpy as np

C0 = 299792458.0              # Speed of light, m/s
MU0 = 4e-7 * np.pi
ETA0 = MU0 * C0               # Impedance of free space, about 377 ohms
GAUSS_X, GAUSS_W = np.polynomial.legendre.leggauss(16)


@dataclass
class Rod:
    position: float           # Distance along the boom, m
    length: float             # Tip to tip, m
    diameter: float           # m


class Simulation:
    """Solves for the currents at one frequency, with 1 V across the middle of the driven rod."""

    def __init__(self, rods, frequency, driven=1, joints=31, conductivity=None):
        if joints % 2 == 0:
            raise ValueError("joints must be odd, so that one of them is at the feed point")
        self.frequency = frequency
        self.k = 2 * np.pi * frequency / C0

        # The joints are closer together near the tips, where the current changes fastest
        points = -np.cos(np.pi * np.arange(joints + 2) / (joints + 1)) / 2
        self.y = np.concatenate([points[1:-1] * rod.length for rod in rods])
        self.before = np.concatenate([np.diff(points)[:-1] * rod.length for rod in rods])     # Section lengths
        self.after = np.concatenate([np.diff(points)[1:] * rod.length for rod in rods])
        self.x = np.repeat([rod.position for rod in rods], joints)
        self.radius = np.repeat([rod.diameter / 2 for rod in rods], joints)
        self.rod = np.repeat(np.arange(len(rods)), joints)

        loss = self._resistance(conductivity) if conductivity else np.zeros((len(self.y),) * 2)
        voltage = np.zeros(len(self.y), complex)
        feed = driven * joints + joints // 2
        voltage[feed] = 1
        self.current = np.linalg.solve(self._coupling() + loss, voltage)
        self.impedance = 1 / self.current[feed]
        self.power_in = 0.5 * self.current[feed].real
        lost = 0.5 * (self.current.conj() @ loss @ self.current).real
        self.efficiency = 1 - lost / self.power_in

    def _coupling(self):
        """Voltage at each joint caused by the current at every other joint."""
        Z = np.zeros((len(self.y),) * 2, complex)
        for a in range(self.rod[-1] + 1):
            for b in range(self.rod[-1] + 1):
                to, source = np.flatnonzero(self.rod == a), np.flatnonzero(self.rod == b)
                Z[np.ix_(to, source)] = self._rod_coupling(to, source)
        return Z

    def _rod_coupling(self, to, source):
        """Part of the table above, from the joints on one rod to the joints on another (or on the same one)."""
        k = self.k
        before, after = self.before[None, source, None], self.after[None, source, None]
        apart, radius = abs(self.x[to[0]] - self.x[source[0]]), self.radius[to[0]]

        def wave(along):
            return point_wave(np.hypot(apart, along), k) if apart else surface_wave(along, radius, k)

        Z = 0
        t, weight = (GAUSS_X + 1) / 2, GAUSS_W / 2
        for side, h in ((-1, self.before[to, None]), (1, self.after[to, None])):     # The two sections that meet at a joint
            u = h * t ** 2                                         # Distance from the joint, with more points close to it
            share = 2 * t * weight * h * np.sin(k * (h - u)) / np.sin(k * h)
            along = (self.y[to, None] + side * u)[:, None, :] - self.y[None, source, None]
            field = (wave(along + before) / np.sin(k * before) + wave(along - after) / np.sin(k * after)
                     - (1 / np.tan(k * before) + 1 / np.tan(k * after)) * wave(along))
            Z = Z + np.einsum("mng,mg->mn", field, share) * 1j * ETA0 / (4 * np.pi)
        return Z

    def _resistance(self, conductivity):
        """Loss in the metal. The current only flows in a thin layer at the surface (skin effect)."""
        k = self.k
        per_metre = np.sqrt(np.pi * self.frequency * MU0 / conductivity) / (2 * np.pi * self.radius)

        def own(h):
            return (h - np.sin(2 * k * h) / (2 * k)) / (2 * np.sin(k * h) ** 2)

        R = np.diag(per_metre * (own(self.before) + own(self.after)))
        for m in range(len(self.y) - 1):
            if self.rod[m] == self.rod[m + 1]:
                h = self.after[m]
                R[m, m + 1] = R[m + 1, m] = (
                    per_metre[m] * (np.sin(k * h) / k - h * np.cos(k * h)) / (2 * np.sin(k * h) ** 2))
        return R

    def gain(self, dx, dy, dz):
        """Gain (not in dB) in the direction (dx, dy, dz), compared to an antenna that radiates equally everywhere."""
        dx, dy, dz = np.broadcast_arrays(*(np.asarray(v, float) for v in (dx, dy, dz)))
        size = np.sqrt(dx ** 2 + dy ** 2 + dz ** 2)
        x, y = (dx / size)[..., None], np.clip(dy / size, -1 + 1e-9, 1 - 1e-9)[..., None]
        k = self.k

        def section(h, y):
            return (np.exp(1j * k * h * y) - np.cos(k * h) - 1j * y * np.sin(k * h)) / (k * (1 - y ** 2) * np.sin(k * h))

        total = (self.current * (section(self.after, y) + section(self.before, -y))
                 * np.exp(1j * k * (x * self.x + y * self.y))).sum(-1)
        field = ETA0 * k / (4 * np.pi) * np.abs(total) * np.sqrt(1 - y[..., 0] ** 2)
        return 4 * np.pi * field ** 2 / (2 * ETA0) / self.power_in

    def electric_field(self, points, watts=1.0):
        """Complex E-field in V/m, as (Ex, Ey, Ez), at an array of points. This also works close to the antenna."""
        k = self.k
        points = np.asarray(points, float)
        sideways = points[..., 0, None] - self.x
        # The current flows on the surface of the rod, so the field is worked out no closer than that
        rho = np.maximum(np.hypot(sideways, points[..., 2, None]), self.radius)
        along = points[..., 1, None] - self.y
        Ey = E_out = 0
        for offset, weight in ((-self.before, 1 / np.sin(k * self.before)), (self.after, 1 / np.sin(k * self.after)),
                               (0, -1 / np.tan(k * self.before) - 1 / np.tan(k * self.after))):
            wave = weight * point_wave(np.hypot(rho, along - offset), k)
            Ey = Ey - wave
            E_out = E_out + (along - offset) * wave
        scale = 1j * ETA0 / (4 * np.pi) * self.current * np.sqrt(watts / self.power_in)
        E_out = scale * E_out / rho ** 2
        return np.stack([(E_out * sideways).sum(-1), (scale * Ey).sum(-1), (E_out * points[..., 2, None]).sum(-1)], -1)

    def forward_gain(self):
        """Gain in the direction the antenna points, in dBi."""
        return float(db(self.gain(1, 0, 0)))

    def front_to_back(self):
        """How much stronger the signal is in front of the antenna than directly behind it, in dB."""
        return self.forward_gain() - float(db(self.gain(-1, 0, 0)))

    def e_plane(self, angles):
        """Gain in dBi around the plane that contains the rods. 0 degrees is forwards."""
        a = np.radians(angles)
        return db(self.gain(np.cos(a), np.sin(a), 0))

    def h_plane(self, angles):
        """Gain in dBi around the plane at right angles to the rods. 0 degrees is forwards."""
        a = np.radians(angles)
        return db(self.gain(np.cos(a), 0, np.sin(a)))


def point_wave(r, k):
    return np.exp(-1j * k * r) / r


def surface_wave(along, radius, k):
    """
    Average of point_wave over the surface of a rod, at a distance along the same rod.
    The current flows on the surface, and ignoring that gives the wrong impedance for thick rods.
    """
    average = 1 / arithmetic_geometric_mean(np.hypot(along, 2 * radius), np.abs(along))     # Exact average of 1/r
    around = (np.arange(8) + 0.5) * np.pi / 8
    for angle in around:
        r = np.hypot(along, 2 * radius * np.sin(angle / 2))
        average = average + (np.exp(-1j * k * r) - 1) / r / len(around)
    return average


def arithmetic_geometric_mean(a, b):
    for _ in range(8):
        a, b = (a + b) / 2, np.sqrt(a * b)
    return a


def db(power_ratio):
    return 10 * np.log10(np.maximum(power_ratio, 1e-12))
