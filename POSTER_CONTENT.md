# Poster Content

## Introduction
Path planning in grid environments is a fundamental problem in AI navigation. This study compares three optimization approaches—Genetic Algorithm (GA), Hill Climbing (HC), and an Ant-based probability model (V2)—on the same maze task. Starting from `(0,0)`, each method generates a sequence of moves (`L`, `R`, `U`, `D`) to reach `(n-1,n-1)`. The core research question is how solution quality changes as grid size increases.

## Methodology
- **Task:** square grids with identical movement rules across all algorithms.
- **Baseline:** shortest path is Manhattan distance (`2*(n-1)`).
- **Metrics:** `Lowest Steps Found`, `Efficiency (%)`, and convergence index (`Generation/Iteration Reached`).
- **GA:** population-based global search (selection, crossover, mutation).
- **HC:** local search with iterative neighbor improvement.
- **Ant V2:** per-cell directional probabilities `P(L,R,U,D)` that are updated according to whether an action moves the agent closer to the goal.

## Experience
- Built three implementations under the same problem definition for fair comparison.
- Debugged result-quality issues (N/A outputs and inconsistent reporting).
- Refined the ant approach into a stable probability-per-cell model.
- Standardized CSV/TXT outputs for cross-method analysis and visualization.

## Result
- All methods perform well on small grids.
- With larger grids, differences become clear:
  - **GA** keeps the most stable quality trend.
  - **HC** converges quickly but can stall at local optima.
  - **Ant V2** is adaptive and interpretable, but degrades more on very large grids.
- Included graphs:
  1. `poster_graph_efficiency.png` (Efficiency vs Grid Size)
  2. `poster_graph_ratio.png` (Best Steps / Optimal Steps vs Grid Size)

## Conclusion
The comparison shows scale-dependent behavior: GA is strongest for global optimization, HC is efficient but locally limited, and Ant V2 provides distributed probabilistic exploration with moderate large-scale quality. Future work should explore hybrid methods (GA global search + ant local refinement) and deeper parameter sensitivity analysis for large grids.
