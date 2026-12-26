# Network Coverage

Calculates the electric and magnetic fields at a receiver, given a transmitter mast and the shape of the ground. It is meant for checking coverage before choosing where to put a mast.

![Signal paths across a valley](images/paths.png)

*Blue is the direct path, red paths reflect once and orange paths reflect twice.*

## Features

- Reads the antenna's radiation pattern and the ground profile from files.
- Handles vertical and horizontal polarisation, with a phase shift between them.
- Finds the direct path and every ground reflection, with up to three reflections per path.
- Gives the E and H fields as phasors in x, y and z, for each path and in total.
- Gives the total E-field over time, as an expression and a graph.
- Checks whether hills block any path.

![Field results](images/results.png)

## Using it

1. Load an antenna file and a geometry file. There are examples in [`examples/`](examples).
2. Enter the power, phase shift, frequency and receiver position.
3. Click **Calculate fields**, then look through the tabs.

To try it, load `half_wave_dipole.nri` and `valley.geo`, then put the receiver at x = 500 and z = 45.

## How it works

1. **Find the paths.** Each straight section of ground acts like a mirror. The app finds the mirror image of the transmitter in each section, and a straight line from the image to the receiver gives the reflection point.
2. **Check they are clear.** Any path that passes through the ground is dropped.
3. **Work out the field.** The transmitted power, directivity and radiation pattern set the starting strength. The field then falls with distance and changes phase along the path.
4. **Apply each reflection.** The reflection coefficient depends on the angle, the soil and the polarisation.
5. **Add everything up** as vectors, so waves can strengthen or cancel each other.

## File formats

Anything after a `%` is a comment.

| Antenna file (`.nri`) | Geometry file (`.geo`) |
| --- | --- |
| `f`: frequency in Hz | `Antenna_x`, `Antenna_z`: position in metres |
| `directivity`: maximum, not in dB | `soil_sigma`: conductivity in S/m |
| Then rows of `theta, F` | `soil_epsilon_r`, `soil_mu_r`: relative permittivity and permeability |
| | Then rows of `x, z` for the ground |

`theta` is in degrees and `F` is power from 0 to 1. You can choose whether `theta` is measured from the vertical or the horizontal.

## Limitations

- It works in two dimensions, so it ignores reflections from the sides.
- It ignores signals that bend over hills (diffraction), so a blocked area shows less signal than it would really have.
- The ground is smooth and made of straight sections, with the same soil everywhere.
