# Matching Networks

When a load, such as an antenna, has a different impedance to its cable, some of the signal reflects back. This app designs small circuits that fix the mismatch, and shows how well each one works as the frequency changes.

![The wizard recommending a microstrip stub](images/wizard.png)

## Features

- **Four networks:** quarter-wave transformer, lumped element (shunt first and series first) and single stub (open or short).
- **Circuit diagrams** that show the calculated values.
- **Graphs** of input impedance and standing wave ratio (SWR) against frequency.
- **Microstrip:** track widths and lengths for building the design on a circuit board.
- **Wizard:** designs every suitable network and recommends the best one.

![Input impedance of a quarter-wave transformer](images/input-impedance.png)

## Using it

1. Enter the line impedance, load and frequency.
2. For a circuit board design, also enter the substrate's permittivity and height.
3. Choose a network and click **Solve selected network**, or click **Run wizard**.
4. Use the list at the top right to switch between solutions.

## How the wizard chooses

It only considers designs that match at the chosen frequency. Each one gets a score based on:

- **Bandwidth:** the range of frequencies where the SWR stays below 2.
- **Size:** the total length of transmission line needed.
- **How easy it is to build:** for example, lumped parts score lower above 1 GHz, where they stop behaving like ideal components.

You can ask for a balanced choice, the widest bandwidth or the smallest size. The weights are a design choice, not a standard.

## Accuracy

The tests check the app against worked examples in Pozar's *Microwave Engineering*:

| Example | Load | Result |
| --- | --- | --- |
| 5.1, lumped elements | 200 - j100 Ω on a 100 Ω line, 500 MHz | 38.98 nH and 0.923 pF, or 2.60 pF and 46.1 nH |
| 5.2, single stub | 60 - j80 Ω on a 50 Ω line | d = 0.110 λ and l = 0.095 λ, or d = 0.259 λ and l = 0.405 λ |

## Limitations

- The load impedance is treated as the same at every frequency.
- Lines and components are lossless.
- Microstrip widths use standard approximate formulas, which are usually accurate to about 1%.
