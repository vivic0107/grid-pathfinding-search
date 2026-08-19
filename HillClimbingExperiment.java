import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HillClimbingExperiment {
    
    // Results data structure (same as GA)
    static class ExperimentResult {
        int gridSize;
        int optimalSteps;
        int bestStepsFound;
        int iterationsReached;
        double distance;
        int stepsUsed;
        int wasteSteps;
        boolean goalReached;
        boolean optimalFound;
        double efficiency;
        int maxIterationsUsed;
        int restarts; // Number of restarts needed
    }
    
    // Solution representation (same as GA)
    static class Solution {
        String path; // String of U/D/L/R directions
        double fitness;
        int finalX, finalY;
        int stepsUsed;
        int wastedSteps;
        boolean goalReached;
        
        Solution(String path, int gridSize, int goalX, int goalY) {
            this.path = path;
            this.fitness = calFitness(gridSize, goalX, goalY);
        }
        
        // Calculate fitness (same as GA)
        double calFitness(int gridSize, int goalX, int goalY) {
            int currentX = 0, currentY = 0;
            int effectiveSteps = 0;
            int wastedMoves = 0;
            boolean reachedGoal = false;
            
            for (int i = 0; i < path.length(); i++) {
                char direction = path.charAt(i);
                int nextX = currentX;
                int nextY = currentY;
                
                switch (direction) {
                    case 'L' -> nextX = currentX - 1;
                    case 'R' -> nextX = currentX + 1;
                    case 'U' -> nextY = currentY - 1;
                    case 'D' -> nextY = currentY + 1;
                }
                
                if (nextX >= 0 && nextX < gridSize && nextY >= 0 && nextY < gridSize) {
                    currentX = nextX;
                    currentY = nextY;
                    effectiveSteps++;
                    
                    if (currentX == goalX && currentY == goalY) {
                        reachedGoal = true;
                        break;
                    }
                } else {
                    wastedMoves++;
                }
            }
            
            this.finalX = currentX;
            this.finalY = currentY;
            this.stepsUsed = effectiveSteps;
            this.wastedSteps = wastedMoves;
            this.goalReached = reachedGoal;
            
            double dx = currentX - goalX;
            double dy = currentY - goalY;
            double distance = Math.sqrt(dx * dx + dy * dy);
            
            // Same fitness function as GA
            double stepsComponent = effectiveSteps;
            double goalStatusComponent = reachedGoal ? 0.0 : 10000.0;
            double wasteStepsComponent = wastedMoves * 0.5;
            
            if (reachedGoal) {
                this.fitness = stepsComponent + wasteStepsComponent;
            } else {
                this.fitness = goalStatusComponent + (distance * 10.0) + stepsComponent + wasteStepsComponent;
            }
            
            return this.fitness;
        }
        
        // Generate neighbor by mutating one position
        Solution generateNeighbor(Random rand, int gridSize, int goalX, int goalY) {
            StringBuilder neighbor = new StringBuilder(this.path);
            int pos = rand.nextInt(neighbor.length());
            char[] directions = {'U', 'D', 'L', 'R'};
            neighbor.setCharAt(pos, directions[rand.nextInt(4)]);
            return new Solution(neighbor.toString(), gridSize, goalX, goalY);
        }
        
        // Generate multiple neighbors
        List<Solution> generateNeighbors(int numNeighbors, Random rand, int gridSize, int goalX, int goalY) {
            List<Solution> neighbors = new ArrayList<>();
            for (int i = 0; i < numNeighbors; i++) {
                neighbors.add(generateNeighbor(rand, gridSize, goalX, goalY));
            }
            return neighbors;
        }
    }
    
    static String createRandomPath(int chromosomeLength, Random rand) {
        char[] directions = {'U', 'D', 'L', 'R'};
        StringBuilder path = new StringBuilder(chromosomeLength);
        for (int i = 0; i < chromosomeLength; i++) {
            path.append(directions[rand.nextInt(4)]);
        }
        return path.toString();
    }
    
    // Hill Climbing Algorithm (same start position (0,0), GA-like multiple runs)
    static ExperimentResult runHillClimbing(int gridSize, int maxIterations, int numRuns, 
                                           int chromosomeLength, int neighborsPerIteration) {
        int goalX = gridSize - 1;
        int goalY = gridSize - 1;
        int optimalSteps = goalX + goalY;
        
        ExperimentResult result = new ExperimentResult();
        result.gridSize = gridSize;
        result.optimalSteps = optimalSteps;
        result.bestStepsFound = Integer.MAX_VALUE;
        result.iterationsReached = -1;
        result.maxIterationsUsed = maxIterations;
        result.restarts = 0;
        
        Solution bestSolution = null;
        int bestIteration = -1;
        boolean optimalFound = false;
        Random rand = new Random();
        
        // Run multiple times (like GA): each run starts from (0,0) via simulation,
        // but uses a different random chromosome to fairly explore solution space.
        for (int run = 0; run < numRuns; run++) {
            String initialPath = createRandomPath(chromosomeLength, rand);
            Solution current = new Solution(initialPath, gridSize, goalX, goalY);
            int iteration = 0;
            int stagnationCount = 0;

            // IMPORTANT FIX: record the initial candidate before neighborhood search
            if (current.goalReached) {
                int totalSteps = current.stepsUsed + current.wastedSteps;
                if (bestSolution == null || totalSteps < (bestSolution.stepsUsed + bestSolution.wastedSteps)) {
                    bestSolution = current;
                    bestIteration = 0;
                }
                if (current.stepsUsed == optimalSteps && current.wastedSteps == 0) {
                    optimalFound = true;
                }
            }
            
            // Steepest-ascent hill climbing with small random kicks when stagnating
            while (iteration < maxIterations) {
                boolean improved = false;
                
                // Generate neighbors
                List<Solution> neighbors = current.generateNeighbors(neighborsPerIteration, rand, gridSize, goalX, goalY);
                
                // Find best neighbor
                Solution bestNeighbor = current;
                for (Solution neighbor : neighbors) {
                    if (neighbor.fitness < bestNeighbor.fitness) {
                        bestNeighbor = neighbor;
                        improved = true;
                    }
                }
                
                // Move to best neighbor if better
                if (improved) {
                    current = bestNeighbor;
                    stagnationCount = 0;
                    
                    // Check if optimal found
                    if (current.goalReached && current.stepsUsed == optimalSteps && current.wastedSteps == 0) {
                        optimalFound = true;
                        if (bestIteration == -1 || iteration < bestIteration) {
                            bestIteration = iteration;
                        }
                    }
                    
                    // Track best solution
                    if (current.goalReached) {
                        int totalSteps = current.stepsUsed + current.wastedSteps;
                        if (bestSolution == null || totalSteps < (bestSolution.stepsUsed + bestSolution.wastedSteps)) {
                            bestSolution = current;
                            if (bestIteration == -1) {
                                bestIteration = iteration;
                            }
                        }
                    }
                } else {
                    // If stuck, do a small random kick (not restart point; still from (0,0) simulation)
                    current = current.generateNeighbor(rand, gridSize, goalX, goalY);
                    stagnationCount++;
                    if (stagnationCount > 200) {
                        break;
                    }
                }
                
                iteration++;
                
                // Early exit if optimal found
                if (optimalFound && current.goalReached && current.stepsUsed == optimalSteps && current.wastedSteps == 0) {
                    break;
                }
            }
            
            // If optimal found, can stop early
            if (optimalFound) {
                break;
            }
        }
        
        result.restarts = numRuns; // Kept for backward compatibility; represents run count
        
        // Store results
        result.optimalFound = optimalFound;
        
        if (bestSolution != null && bestSolution.goalReached) {
            result.bestStepsFound = bestSolution.stepsUsed + bestSolution.wastedSteps;
            result.distance = Math.sqrt(Math.pow(bestSolution.finalX - goalX, 2) + 
                                       Math.pow(bestSolution.finalY - goalY, 2));
            result.stepsUsed = bestSolution.stepsUsed;
            result.wasteSteps = bestSolution.wastedSteps;
            result.goalReached = bestSolution.goalReached;
            result.iterationsReached = bestIteration + 1;
            
            if (result.bestStepsFound > 0) {
                result.efficiency = (double) optimalSteps / result.bestStepsFound * 100.0;
            } else {
                result.efficiency = 0.0;
            }
        } else {
            result.bestStepsFound = -1;
            result.distance = -1;
            result.stepsUsed = -1;
            result.wasteSteps = -1;
            result.goalReached = false;
            result.efficiency = 0.0;
        }
        
        return result;
    }
    
    public static void main(String[] args) {
        // Test grid sizes from 5×5 to 500×500
        final int MAX_GRID_SIZE = 500;
        List<ExperimentResult> results = new ArrayList<>();
        
        long startTime = System.currentTimeMillis();
        
        System.out.println("Running Hill Climbing experiments...");
        System.out.println("Testing grid sizes from 5×5 to " + MAX_GRID_SIZE + "×" + MAX_GRID_SIZE);
        System.out.println("Starting each simulation from same position (0,0)\n");
        
        for (int gridSize = 5; gridSize <= MAX_GRID_SIZE; gridSize += 5) {
            int goalX = gridSize - 1;
            int goalY = gridSize - 1;
            int manhattanDistance = goalX + goalY;
            int chromosomeLength = manhattanDistance * 5; // Same as GA
            
            // Use same parameters as GA: 3000 max iterations, adaptive runs
            int maxIterations = 3000; // Same as GA
            int numRuns = gridSize <= 50 ? 10 : (gridSize <= 200 ? 12 : 15); // Same as GA
            int neighborsPerIteration = gridSize <= 50 ? 12 : (gridSize <= 200 ? 18 : 24);
            
            System.out.println("Testing " + gridSize + "×" + gridSize + 
                             " (Max iterations: " + maxIterations + 
                             ", Runs: " + numRuns + 
                             ", Neighbors/iter: " + neighborsPerIteration + ")...");
            
            ExperimentResult result = runHillClimbing(gridSize, maxIterations, numRuns, 
                                                     chromosomeLength, neighborsPerIteration);
            results.add(result);
            
            System.out.println("  Optimal: " + result.optimalSteps + 
                             ", Best found: " + (result.bestStepsFound == -1 ? "N/A" : result.bestStepsFound) +
                             ", Optimal Found: " + (result.optimalFound ? "YES" : "NO") +
                             ", Efficiency: " + (result.bestStepsFound == -1 ? "N/A" : String.format("%.1f%%", result.efficiency)) +
                             ", Iterations: " + result.iterationsReached +
                             ", Runs: " + result.restarts);
        }
        
        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;
        double totalTimeSeconds = totalTime / 1000.0;
        double totalTimeMinutes = totalTimeSeconds / 60.0;
        
        // Write results to file
        writeResults(results, "hill_climbing_experiments.txt", "hill_climbing_experiments.csv", totalTimeSeconds);
        
        System.out.println("\n" + "=".repeat(80));
        System.out.println("Hill Climbing Experiments Completed!");
        System.out.println("Total Execution Time: " + String.format("%.2f", totalTimeSeconds) + " seconds (" + 
                         String.format("%.2f", totalTimeMinutes) + " minutes)");
        System.out.println("Results saved to hill_climbing_experiments.txt and hill_climbing_experiments.csv");
        System.out.println("=".repeat(80));
    }
    
    static void writeResults(List<ExperimentResult> results, String txtFile, String csvFile, double totalTime) {
        // Write text file
        try (FileWriter writer = new FileWriter(txtFile)) {
            writer.write("HILL CLIMBING EXPERIMENTS - MULTIPLE GRID SIZES\n\n");
            writer.write("Parameters:\n");
            writer.write("- Algorithm: Hill Climbing (GA-like runs, local neighborhood search)\n");
            writer.write("- Max Iterations: 3000 (same as GA)\n");
            writer.write("- Number of Runs: Adaptive (10-15 based on grid size, same as GA)\n");
            writer.write("- Neighbors per Iteration: Adaptive (10-20 based on grid size)\n");
            writer.write("- Chromosome Length: Manhattan Distance × 5\n");
            writer.write("- Fitness: Three elements (Steps, Goal Status, Waste Steps)\n");
            writer.write("- Initial Solution per Run: Random chromosome (simulation always starts at (0,0))\n");
            writer.write("- Total Execution Time: " + String.format("%.2f", totalTime) + " seconds\n\n");
            
            writer.write("RESULTS TABLE\n\n");
            
            // Table header
            writer.write(String.format("%-12s %-14s %-20s %-15s %-12s %-22s %-12s %-14s %-14s %-10s\n",
                "Grid Size", "Optimal Steps", "Lowest Steps Found", "Optimal Found?", 
                "Efficiency %", "Iterations Reached", "Distance", "Steps Used", "Waste Steps", "Restarts"));
            writer.write("-".repeat(140) + "\n");
            
            for (ExperimentResult result : results) {
                String gridStr = result.gridSize + "×" + result.gridSize;
                String optimalStr = String.valueOf(result.optimalSteps);
                String bestFoundStr = result.bestStepsFound == -1 ? "N/A" : String.valueOf(result.bestStepsFound);
                String optimalFoundStr = result.optimalFound ? "YES" : "NO";
                String efficiencyStr = result.bestStepsFound == -1 ? "N/A" : String.format("%.1f", result.efficiency);
                String iterStr = result.iterationsReached == -1 ? "N/A" : "Iter " + result.iterationsReached;
                String distanceStr = result.distance == -1 ? "N/A" : String.format("%.2f", result.distance);
                String stepsStr = result.stepsUsed == -1 ? "N/A" : String.valueOf(result.stepsUsed);
                String wasteStr = result.wasteSteps == -1 ? "N/A" : String.valueOf(result.wasteSteps);
                String restartsStr = String.valueOf(result.restarts);
                
                writer.write(String.format("%-12s %-14s %-20s %-15s %-12s %-22s %-12s %-14s %-14s %-10s\n",
                    gridStr, optimalStr, bestFoundStr, optimalFoundStr, efficiencyStr, iterStr, 
                    distanceStr, stepsStr, wasteStr, restartsStr));
            }
            
        } catch (IOException e) {
            System.err.println("Error writing text file: " + e.getMessage());
        }
        
        // Write CSV file
        try (FileWriter csvWriter = new FileWriter(csvFile)) {
            csvWriter.write("Grid Size,Optimal Steps,Lowest Steps Found,Optimal Found,Efficiency %,Iterations Reached,Distance,Steps Used,Waste Steps,Restarts\n");
            
            for (ExperimentResult result : results) {
                String gridStr = result.gridSize + "×" + result.gridSize;
                String optimalStr = String.valueOf(result.optimalSteps);
                String bestFoundStr = result.bestStepsFound == -1 ? "N/A" : String.valueOf(result.bestStepsFound);
                String optimalFoundStr = result.optimalFound ? "YES" : "NO";
                String efficiencyStr = result.bestStepsFound == -1 ? "N/A" : String.format("%.1f", result.efficiency);
                String iterStr = result.iterationsReached == -1 ? "N/A" : String.valueOf(result.iterationsReached);
                String distanceStr = result.distance == -1 ? "N/A" : String.format("%.2f", result.distance);
                String stepsStr = result.stepsUsed == -1 ? "N/A" : String.valueOf(result.stepsUsed);
                String wasteStr = result.wasteSteps == -1 ? "N/A" : String.valueOf(result.wasteSteps);
                String restartsStr = String.valueOf(result.restarts);
                
                csvWriter.write(String.join(",", gridStr, optimalStr, bestFoundStr, optimalFoundStr, 
                    efficiencyStr, iterStr, distanceStr, stepsStr, wasteStr, restartsStr) + "\n");
            }
            
        } catch (IOException e) {
            System.err.println("Error writing CSV file: " + e.getMessage());
        }
    }
}
