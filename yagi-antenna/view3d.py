"""
3D views of the antenna: its gain in every direction, and the electric field around it.

    python view3d.py            Opens the gain pattern in a window. Drag to rotate it, scroll to zoom
    python view3d.py --cut      The same, with half of the pattern removed to show the antenna
    python view3d.py --field    The electric field around the antenna
"""
import argparse

import imageio.v2 as imageio
import numpy as np
import pyvista as pv
from matplotlib.colors import LinearSegmentedColormap

RAINBOW = LinearSegmentedColormap.from_list("rainbow", ["#0000ff", "#00ffff", "#00ff00", "#ffff00", "#ff0000"], 512)
WAVES = LinearSegmentedColormap.from_list("waves", ["#0b2a8a", "#2f7de0", "#ffffff", "#f0562f", "#8f0d0d"], 512)
RANGE_DB = 30                 # Gain from the strongest direction down to the centre of the pattern
SIZE = 0.62                   # Distance from the centre to the strongest direction, m


def direction(theta, phi):
    """Direction from the angle to the z axis and the angle around it."""
    return np.sin(theta) * np.cos(phi), np.sin(theta) * np.sin(phi), np.cos(theta)


def pattern_mesh(sim, cut):
    """Surface whose distance from the centre is the gain in dB, and lines on it every 5 degrees."""
    peak = sim.forward_gain()
    end = np.pi if cut else 2 * np.pi

    def points(theta, phi, lift=1.0):
        d = np.stack(direction(theta, phi), -1)
        gain = 10 * np.log10(np.maximum(sim.gain(*np.moveaxis(d, -1, 0)), 1e-12))
        return d * (SIZE * lift * np.clip((gain - peak) / RANGE_DB + 1, 0, None))[..., None], gain

    theta, phi = np.meshgrid(np.linspace(0, np.pi, 181), np.linspace(0, end, 181 if cut else 361), indexing="ij")
    xyz, gain = points(theta, phi)
    surface = pv.StructuredGrid(xyz[..., 0], xyz[..., 1], xyz[..., 2])
    surface["gain"] = gain.ravel(order="F")

    lines = pv.MultiBlock()
    around, down = np.linspace(0, end, 361), np.linspace(0, np.pi, 361)
    for lift in ((0.997, 1.003) if cut else (1.003,)):         # Both sides are visible when it is cut open
        for angle in np.radians(np.arange(5, 180, 5)):
            lines.append(pv.lines_from_points(points(np.full(361, angle), around, lift)[0]))
        for angle in np.arange(0, end + 1e-6, np.radians(5)):
            lines.append(pv.lines_from_points(points(down, np.full(361, angle), lift)[0]))
    return surface, lines.combine()


def add_rods(plotter, rods, colour="#b4b8bf"):
    """The rods at their real size, with the feed point in red."""
    metal = dict(smooth_shading=True, split_sharp_edges=True, specular=0.7, specular_power=25, ambient=0.25, reset_camera=False)
    for i, rod in enumerate(rods):
        place = dict(center=(rod.position, 0, 0), direction=(0, 1, 0), resolution=40)
        plotter.add_mesh(pv.Cylinder(radius=rod.diameter / 2, height=rod.length, **place), color=colour, **metal)
        if i == 1:
            plotter.add_mesh(pv.Cylinder(radius=rod.diameter * 0.75, height=0.02, **place), color="#e8112d", **metal)


def add_axes(plotter):
    for end, name, colour in (((SIZE + 0.1, 0, 0), "X", "#0000ff"), ((0, 0, 0.365), "Z", "#ff0000")):
        plotter.add_mesh(pv.Line((0, 0, 0), end), color=colour, line_width=2.5)
        plotter.add_point_labels([np.array(end) * 1.05], [name], font_size=34, font_family="arial", text_color=colour,
                                 shape=None, show_points=False, always_visible=True)
    plotter.add_axes(x_color="#0000ff", y_color="#00a000", z_color="#ff0000", line_width=4, viewport=(0, 0, 0.16, 0.22))


def add_scale(plotter, actor, title, labels, number="%.1f"):
    plotter.add_text(title, position=(0.03, 0.9), viewport=True, font_size=17, font="arial", color="black")
    plotter.add_scalar_bar(title=" ", mapper=actor.mapper, vertical=True, n_labels=labels, fmt=number, label_font_size=30,
                           font_family="arial", color="black", position_x=0.035, position_y=0.3, width=0.085, height=0.58)


def light(plotter):
    plotter.remove_all_lights()
    for place, strength in (((1.5, -2.5, 3), 0.75), ((-2, -2, 1), 0.35), ((2, -1, -2), 0.35)):
        plotter.add_light(pv.Light(position=place, focal_point=(0.15, 0, 0), intensity=strength))


def new_plotter(show, size):
    plotter = pv.Plotter(off_screen=not show, window_size=size)
    plotter.set_background("white")
    light(plotter)
    return plotter


def finish(plotter, path):
    if path is None:
        plotter.show()
    else:
        plotter.enable_anti_aliasing("ssaa")
        plotter.screenshot(path)
        plotter.close()


def pattern(sim, rods, cut=False, path=None):
    """Gain in every direction. With cut, half of it is removed to show the antenna inside."""
    plotter = new_plotter(path is None, (1500, 960))
    top = 5 * np.round(sim.forward_gain() / 5)
    surface, lines = pattern_mesh(sim, cut)
    actor = plotter.add_mesh(surface, scalars="gain", cmap=RAINBOW, clim=(top - RANGE_DB, top), smooth_shading=True,
                             ambient=0.45, diffuse=0.7, specular=0.12, specular_power=15, show_scalar_bar=False)
    plotter.add_mesh(lines, color="black", line_width=1.6, opacity=0.8)
    add_rods(plotter, rods)
    add_axes(plotter)
    add_scale(plotter, actor, "Total Gain [dBi]", 7)
    plotter.camera_position = [(1.25, -2.0, 1.0), (0.12, 0, -0.03), (0, 0, 1)]
    plotter.camera.zoom(1.42)
    finish(plotter, path)


def field_plane(rods, step):
    """Flat grid through the rods, sized to fit the antenna and one wavelength or so in front of it."""
    boom, longest = rods[-1].position - rods[0].position, max(rod.length for rod in rods)
    x = np.arange(rods[0].position - 0.75 * longest, rods[-1].position + 1.6 * boom, step)
    y = np.arange(-1.3 * longest, 1.3 * longest + step / 2, step)
    grid = np.meshgrid(x, y, [0.0], indexing="ij")
    points = np.stack(grid, -1).reshape(-1, 3, order="F")
    return pv.StructuredGrid(grid[0], grid[1], grid[2] - rods[0].diameter), points     # Drawn just below the rods


def field_view(plotter):
    plotter.camera_position = [(1.33, -2.5, 2.3), (0.38, 0.02, -0.03), (0, 0, 1)]
    plotter.camera.zoom(1.17)


def near_field(sim, rods, path=None):
    """Strength of the electric field around the antenna, with 1 W going into it."""
    plotter = new_plotter(path is None, (1500, 860))
    plane, points = field_plane(rods, 0.005)
    plane["field"] = 20 * np.log10(np.linalg.norm(sim.electric_field(points), axis=-1))
    actor = plotter.add_mesh(plane, scalars="field", cmap=RAINBOW, clim=(10, 50), lighting=False, show_scalar_bar=False)
    add_rods(plotter, rods, "#ffffff")
    add_scale(plotter, actor, "E-Field [dBV/m]", 5, "%.0f")
    field_view(plotter)
    finish(plotter, path)


def waves(sim, rods, path, frames=20):
    """Animation of the electric field over one cycle."""
    plotter = new_plotter(False, (1680, 920))
    plane, points = field_plane(rods, 0.0075)
    field = sim.electric_field(points)[:, 1]
    plane["field"] = field.real
    plotter.add_mesh(plane, scalars="field", cmap=WAVES, clim=(-25, 25), lighting=False, show_scalar_bar=False)
    add_rods(plotter, rods, "#333333")
    field_view(plotter)
    images = []
    for i in range(frames):
        plane["field"] = (field * np.exp(2j * np.pi * i / frames)).real
        plotter.render()
        picture = plotter.screenshot(return_img=True).astype(float)
        smaller = (picture[::2, ::2] + picture[1::2, ::2] + picture[::2, 1::2] + picture[1::2, 1::2]) / 4     # Smooths the edges
        images.append(smaller.round().astype(np.uint8))
    plotter.close()
    imageio.mimsave(path, images, duration=60, loop=0)


def main():
    import yagi
    from solver import C0
    parser = argparse.ArgumentParser(description="Opens a 3D view of the antenna")
    parser.add_argument("--cut", action="store_true", help="cut the pattern open")
    parser.add_argument("--field", action="store_true", help="show the electric field instead")
    options = parser.parse_args()
    rods = yagi.build(yagi.MEASURED_MM) if yagi.MEASURED_MM else yagi.build(yagi.FINAL_DESIGN, C0 / yagi.FREQUENCY)
    sim = yagi.simulate(rods, yagi.FREQUENCY)
    if options.field:
        near_field(sim, rods)
    else:
        pattern(sim, rods, options.cut)


if __name__ == "__main__":
    main()
