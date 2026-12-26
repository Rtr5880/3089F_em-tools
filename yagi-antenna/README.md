# Yagi-Uda Antenna

A 4-element Yagi-Uda antenna for 309 MHz, with a matching network that connects it to a 50 Ω cable. The Python code here designs the antenna, simulates it, and works out which capacitor and coil to use.

![Gain of the antenna in every direction, cut open to show the rods](results/309MHz/pattern-3d-cut.png)

*Gain in every direction, cut open to show the rods inside. The antenna points along X, and the feed point is red. These images come from the Python solver here, not from Feko.*

## About this version

This was a design and build project. The antenna was designed on paper, simulated in Feko, then built in the lab with a matching network mounted on it. The original Feko files were lost, so this is a rebuild of the simulation.

All results below come from the rebuilt simulation, not from lab measurements. The lengths may also differ from the antenna that was built.

## Results at 309 MHz

| | |
| --- | --- |
| Gain | 10.0 dBi |
| Front-to-back ratio | 19 dB |
| Half-power beamwidth | 54° in line with the rods, 72° at right angles to them |
| Impedance before matching | 29.8 - j14.9 Ω, SWR 1.9 |
| Impedance after matching | 49.7 + j1.2 Ω, SWR 1.02 |
| SWR below 2 | 296 to 314 MHz |

## The antenna

![Element lengths and spacings](results/309MHz/antenna.png)

Only the driven element is connected to the cable. The other rods pick up its signal and send it out again. The reflector is slightly too long to resonate and the directors are slightly too short, so the signals add up in front of the antenna and mostly cancel behind it.

The wavelength at 309 MHz is 970 mm. The rods are 6 mm thick aluminium.

| Element | Length | Length in wavelengths | Distance from the reflector |
| --- | --- | --- | --- |
| Reflector | 475 mm | 0.49 | 0 mm |
| Driven element | 437 mm | 0.45 | 194 mm |
| Director 1 | 427 mm | 0.44 | 388 mm |
| Director 2 | 407 mm | 0.42 | 631 mm |

### How it was designed

**1. On paper.** [NBS Technical Note 688](https://tf.nist.gov/general/pdf/451.pdf) gives tested lengths for Yagi antennas with 3, 5 and 6 or more elements, but not 4. The first design uses the note's 0.482 wavelength reflector, placed 0.2 wavelengths behind the driven element, and director lengths between those of the 3 and 5 element antennas.

**2. In the simulator.** The first design worked, but it sent too much signal backwards. The note's rods are thicker for their wavelength (0.0085 instead of 0.0062), and thinner rods need to be longer to behave the same way. The lengths and the last spacing were then adjusted for more gain and less signal behind.

| | First design | Final design |
| --- | --- | --- |
| Reflector, driven element, directors | 468, 456, 419, 419 mm | 475, 437, 427, 407 mm |
| Gain | 9.6 dBi | 10.0 dBi |
| Front-to-back ratio | 9.8 dB | 19.2 dB |
| Impedance | 63.9 + j26.9 Ω | 29.8 - j14.9 Ω |

**3. Leaving room for error.** Other lengths gave up to 0.4 dB more gain, but only over a narrow range of frequencies, where small mistakes in cutting the rods would matter. This design keeps between 9.6 and 10.4 dBi from 300 to 318 MHz.

The driven element was also shortened on purpose. This makes the matching coil bigger, and a coil of a few turns is easier to wind and adjust than one of a single turn.

![Gain and front-to-back ratio against frequency](results/309MHz/gain.png)

### Radiation pattern

![Gain in every direction](results/309MHz/pattern-3d.png)

![Gain around the two main planes](results/309MHz/pattern-polar.png)

*0° is the direction the antenna points in.*

### Electric field around the antenna

![Waves leaving the antenna](results/309MHz/waves.gif)

*The electric field over one cycle. The waves build up along the rods and leave from the front, with very little going backwards.*

![Strength of the electric field near the antenna](results/309MHz/near-field.png)

*Strength of the field with 1 W going in. It is strongest at the tips of the rods.*

## The matching network

The antenna's impedance is 29.8 - j14.9 Ω, but the cable needs 50 Ω. Without matching, about 10% of the power reflects back.

![Matching network](results/309MHz/matching-network.png)

The coil goes next to the antenna, and the capacitor goes across the cable.

| | Exact value | Part to use |
| --- | --- | --- |
| Coil | 20.3 nH | 3 turns of 0.8 mm enamelled copper wire on a 4 mm drill bit, stretched to 7.9 mm |
| Capacitor | 8.5 pF | 8.2 pF ceramic |

![S11 before and after matching](results/309MHz/s11.png)

![Input impedance against frequency](results/309MHz/impedance.png)

### Building it

- **Adjust the coil last.** Squeezing it raises the inductance and stretching it lowers it. This makes up for small errors everywhere else.
- **Keep the capacitor's legs short.** At 309 MHz, even a few millimetres of wire act like a small inductor. With 4 nH of lead inductance, an 8.2 pF capacitor behaves like 9.4 pF.
- **Small errors are fine.** The script simulates 100 antennas with rods up to 1 mm off and capacitors up to 10% off. The worst SWR was 1.14 before adjusting the coil.

## Running it

You need Python 3.9 or later.

```bash
pip install -r requirements.txt
python yagi.py
```

It takes about 30 seconds, then saves everything in `results/309MHz/`. For another frequency, use:

```bash
python yagi.py --frequency 433
```

This scales the lengths and designs a new matching network. The rods stay 6 mm thick, so check the gain and adjust the lengths if needed.

To turn the 3D pattern around with your mouse, run `python view3d.py`. Add `--cut` to cut it open, or `--field` to see the electric field.

To simulate an antenna that is already built, enter its lengths and spacings in `MEASURED_MM` at the top of `yagi.py`, and set `ROD_DIAMETER`:

```python
MEASURED_MM = dict(reflector=475, driven=437, directors=(427, 407), reflector_gap=194, director_gaps=(194, 243))
```

If the antenna's resistance is more than 50 Ω, the capacitor goes across the antenna instead of the cable. The script works this out and draws the right circuit.

| File | What it does |
| --- | --- |
| `yagi.py` | Settings, and the main program |
| `solver.py` | Simulates the antenna |
| `matching.py` | Designs the matching network and the coil |
| `plots.py` | Draws the graphs and diagrams |
| `view3d.py` | Draws the 3D patterns and the electric field |
| `check_with_nec.py` | Compares the results with NEC2 |
| `test_yagi.py` | Tests, run with `python -m unittest` |

## How the simulation works

`solver.py` uses the method of moments, which Feko also uses for wires. It splits each rod into short sections and calculates how the current in each one affects all the others. Solving those equations together gives the current everywhere, and from that comes the impedance, gain, radiation pattern and electric field.

The rods are 6 mm thick, so the solver spreads the current over the surface of each rod. Treating them as infinitely thin wires gave an impedance that kept changing as the sections got smaller.

## Accuracy

**Against NEC2**, a separate and widely used antenna simulator:

| Frequency | Gain, this solver | Gain, NEC2 | Impedance, this solver | Impedance, NEC2 |
| --- | --- | --- | --- | --- |
| 299.7 MHz | 9.6 dBi | 9.6 dBi | 33.1 - j28.6 Ω | 33.7 - j27.5 Ω |
| 309.0 MHz | 10.0 dBi | 10.1 dBi | 29.8 - j14.9 Ω | 28.9 - j13.4 Ω |
| 318.3 MHz | 10.1 dBi | 10.0 dBi | 14.0 + j20.0 Ω | 13.3 + j23.6 Ω |

**Against real antennas** measured in NBS Technical Note 688:

| Antenna | Measured gain | Simulated gain |
| --- | --- | --- |
| 3 elements | 9.25 dBi | 9.6 dBi |
| 5 elements | 11.35 dBi | 11.2 dBi |
| 6 elements | 12.35 dBi | 12.4 dBi |

**Against the other projects here:** the [matching networks](../matching-networks/README.md) app gives the same coil and capacitor values.

## Using it in other programs

**Feko.** In CADFEKO, set the model unit to millimetres and draw one line for each rod:

| Rod | Start (x, y, z) | End (x, y, z) |
| --- | --- | --- |
| Reflector | -194, -237.5, 0 | -194, 237.5, 0 |
| Driven element | 0, -218.5, 0 | 0, 218.5, 0 |
| Director 1 | 194, -213.5, 0 | 194, 213.5, 0 |
| Director 2 | 437, -203.5, 0 | 437, 203.5, 0 |

Then add a wire port with a voltage source in the middle of the driven element, set the frequency range, request a 3D far field, and mesh with a wire segment radius of 3 mm. The antenna points along +x.

**4nec2 and other NEC2 programs.** Open `results/309MHz/yagi.nec`. Feko can also import the rods from this file.

**Network coverage.** `results/309MHz/yagi.nri` is the antenna's pattern for the [network coverage](../network-coverage/README.md) app, with the rods standing vertically. Load it there to see the signal this antenna gives at a receiver, including reflections off the ground.

## Limitations

- The antenna is simulated in free space, so there is no ground, boom or cable. A metal boom would need slightly longer elements.
- The rod thickness and material are assumed.
- There is no balun. A coaxial cable connected straight to a dipole can carry current on its outside, which changes the pattern slightly.
- The coil formula is less accurate for only a few turns, so expect to adjust the coil by hand.
