# Transmission Lines

At high frequencies, a cable or circuit board track behaves differently from a plain wire: signals travel along it as waves, and can reflect off whatever is connected to the end. This app calculates how a line behaves and shows the waves moving along it.

![Forward and reflected waves on a coaxial line](images/waves.gif)

*A wave travelling towards the load on the right, the part that reflects back, and the two added together.*

## Features

- **Four types of line:** coaxial, two-wire, parallel-plate and microstrip, each with a labelled diagram.
- **Line parameters:** resistance, inductance, conductance and capacitance per metre, from the sizes and materials.
- **Line properties:** propagation constant, characteristic impedance, phase velocity, wavelength and attenuation.
- **Effect of the load:** reflection coefficient, voltage standing wave ratio (VSWR) and input impedance.
- **Six types of load:** a fixed impedance, three combinations of resistor, inductor and capacitor that change with frequency, a short circuit and an open circuit.
- **Graphs:** animated travelling waves, standing waves, and six properties against frequency.

![Results for a coaxial line](images/results.png)

![Standing wave on a coaxial line](images/standing-wave.png)

## Using it

1. Choose a type of line, and enter its sizes, materials and frequency.
2. Choose a load and enter the length of the line.
3. Click **Calculate**, then look through the tabs.

The starting values are for a 50 Ω coaxial cable with a mismatched load.

## How it works

A short piece of any line can be modelled as a small circuit: a resistor and inductor in series, with a conductance and capacitor across the line. Each type of line has its own formulas for those four values. Everything else in the app is calculated from them, including losses.

## Accuracy

The tests compare the app with textbook values and special cases that have exact answers:

| Case | Expected | App |
| --- | --- | --- |
| Air-filled coaxial line, 0.6 cm and 1.2 cm diameters | L' = 0.14 µH/m, C' = 80.3 pF/m | 0.139 µH/m, 80.3 pF/m |
| Two wires of 1 mm radius, 2 cm apart | L' = 1.20 µH/m, C' = 9.29 pF/m | 1.20 µH/m, 9.29 pF/m |
| 50 Ω microstrip on sapphire (εr = 9) | w/h = 1.056 | 49.9 Ω at that ratio |
| Quarter-wavelength line | Zin = Z0² / ZL | Matches |

## Limitations

- Conductors are assumed to be thick compared with the skin depth, so resistance is too low at low frequencies.
- Parallel-plate formulas ignore the field at the edges, so the plates should be much wider than the gap.
- Microstrip losses are approximate, and its formulas assume the insulation isn't magnetic.
