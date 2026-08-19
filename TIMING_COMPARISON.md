# Execution Time Comparison: GA vs Hill Climbing

## Changes Made

### 1. **Hill Climbing Modifications**
- **Deterministic Start**: Always starts from the same initial solution (alternating R/D pattern from position 0,0)
- **No Random Restarts**: Removed random restart mechanism - runs multiple times from same starting point (like GA runs)
- **Same Parameters as GA**: 
  - Max iterations: 3000 (same as GA generations)
  - Number of runs: Adaptive (10-15, same as GA)
  - Chromosome length: Manhattan Distance × 5 (same as GA)

### 2. **Timing Measurements Added**
Both algorithms now measure and report:
- Total execution time in seconds
- Total execution time in minutes
- Time is measured from start to finish of all grid size tests

## Expected Time Differences

### **Why Hill Climbing Should Be Faster:**
1. **Simpler Operations**: 
   - Hill Climbing: Only evaluates neighbors and moves to best
   - GA: Maintains population, sorts, crossover, mutation, elitism

2. **Less Memory Overhead**:
   - Hill Climbing: Stores only current solution
   - GA: Stores entire population (100-150 individuals)

3. **Fewer Fitness Evaluations**:
   - Hill Climbing: Evaluates only neighbors (10-20 per iteration)
   - GA: Evaluates entire population (100-150 per generation)

### **Why GA Might Be Slower:**
1. **Population Management**: Sorting, selection, crossover operations
2. **More Fitness Evaluations**: Entire population evaluated each generation
3. **Complex Operations**: Crossover and mutation require more computation

### **Expected Results:**
- **Small Grids (5×5 to 50×50)**: Hill Climbing likely 2-3× faster
- **Medium Grids (50×50 to 200×200)**: Hill Climbing likely 3-5× faster  
- **Large Grids (200×200 to 500×500)**: Hill Climbing likely 4-8× faster

**However**: Hill Climbing may need more iterations to find solutions, so the speed advantage may decrease for harder problems.

## How to Compare

After running both algorithms, compare:

1. **Total Execution Time**:
   - Check console output for "Total Execution Time"
   - Compare seconds/minutes for each algorithm

2. **Time per Grid Size**:
   - Hill Climbing may be faster per grid but may need more iterations
   - GA may be slower per grid but finds solutions in fewer generations

3. **Efficiency vs Speed Trade-off**:
   - If Hill Climbing is faster but finds worse solutions → speed vs quality trade-off
   - If GA is slower but finds better solutions → quality vs speed trade-off

## Analysis Questions

1. **Is Hill Climbing faster?** (Expected: Yes)
2. **How much faster?** (Measure the ratio)
3. **Does speed come at a cost?** (Compare solution quality)
4. **Which is more time-efficient?** (Time per solution quality)

## Notes

- Both algorithms start from the same position (0,0)
- Both use the same problem representation
- Both use the same fitness function
- Both test the same grid sizes
- Fair comparison of algorithm efficiency, not implementation differences
