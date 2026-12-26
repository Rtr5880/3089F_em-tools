# Electromagnetics Tools

Two Java desktop apps for radio frequency design, built for EEE3089F at the University of Cape Town, 2025.

| App | What it does |
| --- | --- |
| [Matching networks](matching-networks/README.md) | Designs circuits that connect a load to a transmission line without signal reflecting back |
| [Network coverage](network-coverage/README.md) | Calculates the signal that reaches a receiver from a transmitter mast, including reflections off the ground |

![Signal paths across a valley in the network coverage app](network-coverage/images/paths.png)

*The network coverage app, finding every path from a mast to a receiver across a valley.*

## Skills covered

- **Electromagnetics:** plane waves, polarisation, reflection from lossy ground, radiation patterns and multipath
- **RF design:** quarter-wave transformers, lumped element networks, single stubs and microstrip
- **Java:** object-oriented design, Swing interfaces, charts and unit tests

## Running the apps

You need Java 11 or later and [Maven](https://maven.apache.org/). Maven downloads the chart and maths libraries the first time.

```bash
cd matching-networks
mvn compile exec:java
```

Use `cd network-coverage` for the other app, and `mvn test` to run the tests.

## Author

Mokhele Malepe
