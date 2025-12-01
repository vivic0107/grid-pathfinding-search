# Genetic Algorithm for Grid Pathfinding

A comprehensive Java implementation of a Genetic Algorithm (GA) for solving pathfinding problems on grid-based mazes. This project demonstrates the application of evolutionary computation techniques to find optimal paths from a starting position to a goal.

## 🎯 Project Overview

This project implements a genetic algorithm that evolves solutions to navigate from position (0,0) to the goal position (n-1, n-1) on n×n grids. The algorithm uses a three-element fitness function considering path length, goal achievement, and efficiency.

## ✨ Key Features

- **Adaptive Grid Sizing**: Tests grid sizes from 5×5 up to termination condition
- **Intelligent Termination**: Automatically stops when best solution exceeds 3000 steps after 3 attempts
- **Retry Mechanism**: Implements 3-attempt retry logic for each grid size
- **Comprehensive Analysis**: Generates detailed reports with efficiency metrics
- **Visualization**: Creates efficiency charts showing performance across grid sizes
- **Data Export**: Exports results to both formatted text and CSV formats

## 🏗️ Project Structure

```
genetic algorithm/
├── GridSizeExperiment.java    # Main experiment runner with multiple grid sizes
├── MazeGA.java                # Single grid size GA implementation
├── GeneticAlgorithm.java      # Core GA implementation
├── GridSimulation.java        # Grid simulation and visualization
├── Individual.java            # Individual chromosome representation
├── Agent.java                 # Agent movement tracking
└── README.md                  # This file
```

## 🔬 Algorithm Details

### Genetic Algorithm Components

1. **Chromosome Representation**: String of directions (L, R, U, D)
2. **Chromosome Length**: Manhattan distance × 5 (adaptive based on grid size)
3. **Population Size**: 100 individuals
4. **Max Generations**: 3000 per attempt
5. **Selection**: Top 50% for crossover
6. **Elitism**: Top 10% preserved
7. **Crossover Rate**: 90% from top 50%
8. **Mutation Rate**: 10% random genes

### Fitness Function

Three-element fitness calculation:
- **Steps Component**: Effective steps taken (lower is better)
- **Goal Status**: Large penalty (10000) if goal not reached
- **Waste Steps**: Penalty for out-of-bounds moves (0.5× wasted moves)

### Termination Criteria

- **Success**: Optimal solution found (Manhattan distance with 0 waste steps)
- **Failure**: Best solution ≥ 3000 steps after 3 attempts
- **Continuation**: Best solution < 3000 steps (continues to next grid size)

## 📊 Output Files

- `grid_size_experiments.txt`: Formatted table with all results
- `grid_size_experiments.csv`: CSV format for Excel analysis
- `grid_size_efficiency.png`: Efficiency chart visualization
- `maze_genetic_algorithm_results.txt`: Detailed results for single grid runs

## 🚀 Usage

### Running Grid Size Experiments

```bash
javac GridSizeExperiment.java
java GridSizeExperiment
```

This will:
1. Test grid sizes from 5×5, incrementing by 5
2. Run 10 independent runs per grid size
3. Retry up to 3 times if goal not reached
4. Terminate when best solution ≥ 3000 steps
5. Generate comprehensive reports

### Running Single Grid GA

```bash
javac MazeGA.java
java MazeGA
```

Runs GA on a 5×5 grid with detailed generation-by-generation output.

## 📈 Results Analysis

The experiment tracks:
- **Optimal Steps**: Manhattan distance (theoretical minimum)
- **Best Steps Found**: Best solution across all runs
- **Optimal Found**: Whether the optimal solution was discovered
- **Efficiency**: Percentage of optimal (optimal/bestFound × 100)
- **Generation Reached**: When optimal/best solution was found
- **Distance**: Euclidean distance to goal
- **Steps Used**: Effective steps (excluding waste)
- **Waste Steps**: Out-of-bounds moves

## 🎓 Technical Highlights

- **Object-Oriented Design**: Clean class structure with separation of concerns
- **Data Structures**: Efficient use of ArrayList, Collections for sorting
- **File I/O**: Comprehensive result logging and data export
- **Visualization**: Custom chart generation using Java Graphics2D
- **Error Handling**: Robust exception handling and data validation
- **Code Reusability**: Modular design with helper methods

## 📝 Example Output

```
Running experiment for 5x5 grid (Max generations: 3000)...
  Optimal: 8, Best found: 8, Optimal Found: YES, Efficiency: 100.0%, Generation: 12

Running experiment for 10x10 grid (Max generations: 3000)...
  Optimal: 18, Best found: 18, Optimal Found: YES, Efficiency: 100.0%, Generation: 45
```

## 🔧 Requirements

- Java 8 or higher
- Standard Java libraries (no external dependencies)

## 📄 License

This project is available for educational and portfolio purposes.

## 👤 Author

Developed as a demonstration of genetic algorithm implementation and optimization techniques.

---

**Note**: This project demonstrates practical application of evolutionary algorithms, data analysis, and software engineering best practices.

