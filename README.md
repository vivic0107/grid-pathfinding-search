# Grid Pathfinding with Evolutionary Search

Java experiments that search for a path from `(0,0)` to `(n-1, n-1)` on square grids, then compare how **genetic algorithm**, **hill climbing**, **ant colony**, and **memetic** search scale as `n` grows.

**Author:** [Vivian Cao](https://github.com/vivic0107) · Java 8+ · no external libraries

---

## Why this project

Path planning is a clean testbed for optimization: the shortest path is known (Manhattan distance `2*(n-1)`), so solution quality is measurable. This repo treats algorithms as systems to **implement, instrument, and compare**, not as black-box demos.

Recruiters can see:

- evolutionary computation (selection, crossover, mutation, elitism)
- local search and probabilistic search under the **same** encoding and fitness
- experiment design (matched grid sizes, CSV/TXT logs, charts)
- performance work (early stop, adaptive chromosome length, fewer allocations)

---

## Problem

| Item | Detail |
| --- | --- |
| Grid | `n × n`, start `(0,0)`, goal `(n-1, n-1)` |
| Moves | `L`, `R`, `U`, `D` |
| Encoding | chromosome = string of moves |
| Optimal length | Manhattan distance `2*(n-1)` |
| Fitness | path length + large penalty if goal missed + penalty for wasted / out-of-bounds moves |

Grids are tested from `5×5` up through large sizes (GA runs through `500×500` in the logged experiments).

---

## Algorithms

| Method | File | Idea |
| --- | --- | --- |
| Genetic algorithm | `GridSizeExperiment.java`, `GeneticAlgorithm.java`, `MazeGA.java` | Population search: tournament/top-k selection, crossover, mutation, elitism |
| Hill climbing | `HillClimbingExperiment.java` | Neighbor mutation; greedy improve; restarts on some configs |
| Ant colony (V2) | `AntColonyExperimentV2.java` | Per-cell direction probabilities updated from goal-seeking moves |
| Memetic | `MemeticExperiment.java` | GA global search plus local refinement |

All methods share the same move string, fitness, and reporting columns so comparisons are fair.

---

## Results (high level)

Genetic algorithm (10 runs per size, up to 3000 generations, chromosome length ≈ Manhattan × 5):

| Grid | Optimal steps | Best found | Efficiency |
| --- | ---: | ---: | ---: |
| 5×5 | 8 | 8 | 100% |
| 30×30 | 58 | 58 | 100% |
| 60×60 | 118 | 118 | 100% |
| 100×100 | 198 | 219 | 90.4% |
| 200×200 | 398 | 705 | 56.5% |
| 500×500 | 998 | 3607 | 27.7% |

**Takeaways**

- GA finds **exact optimal** paths through **60×60**, and stays within ~1–4 extra steps through **80×80**.
- Quality then falls smoothly as the search space grows — not a sudden crash.
- Hill climbing is often faster but more likely to stall at local optima on larger grids.
- Ant V2 is easy to interpret (cell-wise probabilities) but trails GA on large grids.

![Efficiency vs grid size](poster_graph_efficiency.png)

![Best path length vs optimal](poster_graph_ratio.png)

Raw tables: `grid_size_experiments.csv`, `hill_climbing_experiments.csv`, `ant_colony_experiments.csv`.

---

## Run it

Requires **JDK 8+**. From this folder:

```bash
# Genetic algorithm across grid sizes (main experiment)
javac GridSizeExperiment.java
java GridSizeExperiment

# Single-grid GA with generation logs
javac MazeGA.java GeneticAlgorithm.java Individual.java Agent.java GridSimulation.java
java MazeGA

# Baselines
javac HillClimbingExperiment.java && java HillClimbingExperiment
javac AntColonyExperimentV2.java && java AntColonyExperimentV2
javac MemeticExperiment.java && java MemeticExperiment
```

Outputs (text table + CSV, and for GA a chart) are written next to the sources.

---

## Repository layout

```text
GridSizeExperiment.java      # GA sweep over grid sizes
MazeGA.java                  # GA on a single maze, verbose log
GeneticAlgorithm.java        # Core GA loop
Individual.java / Agent.java # Chromosome + mover
GridSimulation.java          # Grid / visualization helpers
HillClimbingExperiment.java
AntColonyExperimentV2.java
MemeticExperiment.java
*.csv / *_experiments.txt    # Result tables
poster_graph_*.png           # Comparison charts
```

---

## Design notes

**GA defaults (grid sweep):** population 100, max 3000 generations, elitism ~10%, crossover from the stronger half of the population, mutation ~10%, up to 3 retries if the goal is missed.

**Optimizations that matter in practice:** stop a run when the Manhattan-optimal path is found; skip extra runs after an optimum; grow chromosome length with grid size; avoid string building inside the hot fitness loop.

More detail: `OPTIMIZATIONS.md`, `TIMING_COMPARISON.md`, `HillClimbing_Analysis.md`.

---

## Skills this demonstrates

Java · genetic algorithms · local search · experiment logging · empirical comparison · basic visualization (Java `Graphics2D`)
