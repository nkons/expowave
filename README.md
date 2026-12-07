# Expowave

Expowave is a distributed algorithm that schedules the readers of a dense RFID network, so that readers close to each other don't transmit at the same time and interfere. It was introduced in this paper:

> N. Konstantinou, "[Expowave: An RFID anti-collision algorithm for dense and lively environments](https://doi.org/10.1109/TCOMM.2011.112811.100142)", *IEEE Transactions on Communications*, 60(2): 352–356, February 2012. [Full text](https://nkons.github.io/papers/expowave-2012_post_peer_review.pdf) (accepted version).

This repository holds the Java simulator that Nikolaos Konstantinou wrote in 2010 for the paper's experiments. It runs three algorithms, DCS, Colorwave and Expowave, on random networks of readers and measures their throughput and delay.

## How Expowave works

The readers form a graph: each node is a reader, and an edge joins two readers that interfere when they transmit at the same time. Time is divided into slots, and each reader is given one slot, its *color*, in which it reads the tags around it. When two neighbors have the same color, they collide and neither reads its tags.

The simulator compares three algorithms, each one building on the one before:

- **DCS** (Distributed Color Selection): after a collision, a reader picks a new color at random and sends a *kick* to the neighbors that have the same color, so they pick new ones too. The number of colors stays fixed.
- **Colorwave** (Waldrop, Engels and Sarma, 2003): DCS, but each reader also changes its number of colors, `maxColors`, as its rate of collisions goes up or down, and asks its neighbors to do the same.
- **Expowave**: Colorwave with two additions.
  - An upper bound on the number of colors (30), so the time between two rounds of the algorithm can't grow without limit.
  - Exponential backoff: after a collision, the reader waits a random number of iterations before it tries again. The longer its run of collisions, the longer the wait can be, as in slotted ALOHA.

Figure 1 of the paper shows how a reader behaves. Each iteration starts with a kick slot, t<sub>k</sub>, in which readers send kicks and tell their neighbors about changes. A slot for each color follows: c<sub>1</sub>, c<sub>2</sub> and so on. In case I the reader's transmission collides; in case II it succeeds.

![Two timelines of time slots, each iteration being a kick slot t_k followed by color slots c1, c2 and so on. Case I, collision: the reader attempts transmission and experiences a collision; increases colors, chooses another and informs its neighbors; waits random(2^attempts) timeslots; then attempts transmission at another color. Case II, successful transmission: the reader attempts transmission and succeeds; decreases colors and informs its neighbors; then attempts transmission at another color.](docs/expowave-behavior.png)

*Expowave behavior: Figure 1 of the paper, © 2012 IEEE, from the author's accepted version.*

In the paper's experiments, when readers are dense and new tags appear often, Expowave reaches a much higher throughput than Colorwave and DCS, at the cost of a small extra delay.

## Files

| File | What it is |
| --- | --- |
| `src/com/expowave/simulation/Simulation.java` | Runs the experiments: reads a network, runs an algorithm for a number of iterations and writes the measurements as CSV. The experiments are set up in its `main()` method. |
| `src/com/expowave/graph/Node.java` | A reader, and the three algorithms: collisions, kicks, changes to `maxColors` and the backoff |
| `src/com/expowave/graph/Graph.java` | A network: the list of its readers |
| `src/com/expowave/graph/RandomGraphGenerator.java` | Prints a random network |
| `src/com/expowave/util/SMAdoubleVariable.java` | A moving average over the latest measurements, used for every statistic |
| `src/com/expowave/util/SMAfloatVariable.java` | The same for `float` values (not used) |
| `src/com/expowave/util/NodeComparator.java` | Sorts readers by their id |
| `graphs/` | The random networks (see below) |
| `docs/expowave-behavior.png` | Figure 1 of the paper, shown in this README |

## The networks

Each `.graph` file in the `graphs` folder is an adjacency matrix. Line *i* describes reader *i*, and a `1` in column *j* means that readers *i* and *j* are neighbors. The matrix is symmetric, with zeros on the diagonal.

A file's name gives the number of readers and the probability, in percent, that two readers are neighbors: in `graph250-50.graph`, 250 readers, each pair joined with a probability of 50%.

| File | Readers | Probability | Mean number of neighbors |
| --- | ---: | ---: | ---: |
| `graph010-30.graph` | 10 | 30% | 2.20 |
| `graph010-50.graph` | 10 | 50% | 4.80 |
| `graph250-10.graph` | 250 | 10% | 25.08 |
| `graph250-50.graph` | 250 | 50% | 123.79 |
| `graph250-90.graph` | 250 | 90% | 224.45 |
| `graph500-10.graph` | 500 | 10% | 51.04 |
| `graph500-50.graph` | 500 | 50% | 248.94 |
| `graph500-90.graph` | 500 | 90% | 448.77 |
| `graph1000-10.graph` | 1000 | 10% | 99.16 |
| `graph1000-50.graph` | 1000 | 50% | 499.92 |
| `graph1000-90.graph` | 1000 | 90% | 898.90 |

The paper's experiments use the three networks of 250 readers, which it calls the sparse, medium and dense graph.

## Running a simulation

You need a Java Development Kit (JDK), version 8 or later. The code compiles with JDK 8 up to JDK 25. Newer versions print a note about deprecated APIs, which you can ignore.

There is no configuration file and there are no command-line options. As in 2010, you set up an experiment by editing `main()` in `Simulation.java`, then compile and run it.

1. **Choose where the results go.** The CSV files are written to the folder you run the program from. To write them somewhere else, set `measurementsDir`, on [line 205 of `Simulation.java`](src/com/expowave/simulation/Simulation.java#L205), to a folder that already exists, ending with `/`: for example, `"results/"`.

2. **Choose what to measure** by turning on one of the three switches on [lines 47–49](src/com/expowave/simulation/Simulation.java#L47-L49):

   - `graphWise` (on as delivered): after every iteration, one line with the means over all readers. This is what Figures 2a and 2b of the paper show.
   - `meanIterationWise`: σ goes from 0.01 to 0.99, and each value gives one line with the means at the end of its run. This is what Figures 2c and 2d show. The lines are printed in the terminal.
   - `nodeWise`: after every iteration, one line for a single reader, node 9. It wasn't used in the paper.

3. **Set up the runs.** Each run is one call to the constructor:

   ```java
   new Simulation(graphFilename, timeSlots, maxColors, sigma, minTimeInMaxColors, algorithm, fileName);
   ```

   | Parameter | What it is |
   | --- | --- |
   | `graphFilename` | The network, from the `graphFilenames` list: for example, `graphFilenames.get(1)` is `graphs/graph250-50.graph` |
   | `timeSlots` | How many iterations to run, for example 50000 |
   | `maxColors` | How many colors each reader starts with. The paper starts with 12. |
   | `sigma` | σ, the birth probability: the probability that a new tag appears at a reader in an iteration |
   | `minTimeInMaxColors` | How many iterations a reader must wait before it changes `maxColors` again |
   | `algorithm` | `DCS`, `COLORWAVE` or `EXPOWAVE` |
   | `fileName` | The CSV file to write, or `null` to print in the terminal |

   `main()` still holds the runs of the experiments, most of them commented out. As delivered, it runs Colorwave for 100,000 iterations on the medium graph, with σ = 0.89, and writes the results to `graph250-50-colorwave90.csv`. The `graphFilenames` list also names `graph1.graph`, which isn't included.

4. **Compile and run** in the repository's folder, because the program reads the networks from `graphs/` there:

   ```sh
   javac -d out src/com/expowave/graph/*.java src/com/expowave/simulation/*.java src/com/expowave/util/*.java
   java -cp out com.expowave.simulation.Simulation
   ```

   On Windows, write the paths with backslashes, for example `src\com\expowave\graph\*.java`.

   The program prints `done.` when it finishes. As delivered, it takes a minute or two on a recent computer.

### The results

With `graphWise` or `meanIterationWise`, each line has these columns:

| Column | What it is |
| --- | --- |
| `timeSlotId` or `sigma` | The iteration (`graphWise`), or the value of σ (`meanIterationWise`) |
| `meanColors` | The mean of `maxColors` over all readers |
| `meanNeighbors` | The mean number of neighbors |
| `successOverAttempt` | Successful reads divided by attempts |
| `collisionPercentage` | Collisions divided by attempts |
| `Throughput(S2)` | The mean throughput, shown in the paper's figures |
| `meanDelay` | The mean delay, shown in the paper's figures |

Every statistic is a moving average over each reader's latest 500 measurements.

### Settings in `Node.java`

| Field | Value | What it does |
| --- | --- | --- |
| `WINDOW_SIZE` | 500 | How many measurements each moving average keeps |
| `COLOR_UPPER_BOUND` | 30 | The most colors a reader can have |
| `upTrig`, `upSafe` | 0.90, 0.93 | Thresholds that decide, from the reader's rate of collisions, when it adds a color. The values come from the Colorwave paper. |
| `dnTrig`, `dnSafe` | 0.99, 0.98 | The same, for when it removes a color |
| `limitColors` | `true` | Applies `COLOR_UPPER_BOUND` to every algorithm, so that Colorwave and Expowave are compared on an equal basis, as section IV.B of the paper explains |

The backoff is on [line 126 of `Node.java`](src/com/expowave/graph/Node.java#L126).

## Making new networks

`RandomGraphGenerator` prints a random network in the terminal. Its size and probability are set in the code: `MAX = 1000` on [line 6](src/com/expowave/graph/RandomGraphGenerator.java#L6), and `0.9` on [line 14](src/com/expowave/graph/RandomGraphGenerator.java#L14). Change them, compile, and save what it prints to a file:

```sh
java -cp out com.expowave.graph.RandomGraphGenerator > graphs/graph1000-90.graph
```

Then add its path, such as `graphs/graph1000-90.graph`, to `graphFilenames` in `main()` of `Simulation.java`.

## Citing

If you use this code in your work, please cite the paper:

```bibtex
@article{konstantinou2012expowave,
  author  = {Konstantinou, Nikolaos},
  title   = {Expowave: An {RFID} Anti-Collision Algorithm for Dense and Lively Environments},
  journal = {IEEE Transactions on Communications},
  volume  = {60},
  number  = {2},
  pages   = {352--356},
  year    = {2012},
  doi     = {10.1109/TCOMM.2011.112811.100142}
}
```

On GitHub, **Cite this repository** in the sidebar gives the same reference in other formats.

## License

Expowave: Copyright (c) Nikolaos Konstantinou (<https://nkons.github.io>).

Expowave is licensed under the [PolyForm Noncommercial License 1.0.0](https://polyformproject.org/licenses/noncommercial/1.0.0/), a license written for software. In short:

- You may use, copy, change and share it for any **non-commercial** purpose: personal, study, teaching, research.
- If you share it, or something based on it, include the license and the `Required Notice` line with the author's name from [LICENSE.md](LICENSE.md).
- Commercial use is not allowed.

See [LICENSE.md](LICENSE.md) for the full terms. Because commercial use isn't allowed, Expowave is *source-available*, not "open source" in the OSI sense.

The license covers the code and the network files in this repository. It doesn't cover the paper, which is published by IEEE, or the paper's Figure 1 in `docs/expowave-behavior.png`, © 2012 IEEE.
