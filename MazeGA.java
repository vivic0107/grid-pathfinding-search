import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class MazeGA {
    // Number of individuals in each generation
    private static final int POPULATION_SIZE = 50;
    
    // Number of generations
    private static final int MAX_GENERATIONS = 20;
    
    // Grid size
    private static final int GRID_SIZE = 5;
    
    // Goal position
    private static final int GOAL_X = 4;
    private static final int GOAL_Y = 4;
    
    // Dynamic chromosome length based on grid size and goal position
    // Calculated as Manhattan distance from (0,0) to goal times a safety multiplier
    private static final int MANHATTAN_DISTANCE = (GOAL_X - 0) + (GOAL_Y - 0);
    private static final int CHROMOSOME_LENGTH = MANHATTAN_DISTANCE * 6; // 8x safety margin for larger grids
    
    // Valid movement genes (directions)
    private static final String GENES = "LRUD";
    
    // Function to generate random numbers in given range
    private static int randomNum(int start, int end) {
        Random rand = new Random();
        return rand.nextInt(end - start + 1) + start;
    }
    
    // Create random genes for mutation
    private static char mutatedGenes() {
        int len = GENES.length();
        int r = randomNum(0, len - 1);
        return GENES.charAt(r);
    }
    
    // Create chromosome or string of genes
    private static String createGnome() {
        StringBuilder gnome = new StringBuilder();
        for (int i = 0; i < CHROMOSOME_LENGTH; i++)
            gnome.append(mutatedGenes());
        return gnome.toString();
    }
    
    // Class representing individual in population
    private static class Individual implements Comparable<Individual> {
        String chromosome;
        double fitness;
        int finalX, finalY;
        int stepsUsed;
        int wastedSteps;
        int unusedSteps; // Steps not processed after reaching goal
        boolean goalReached;
        String effectivePath; // Track the actual path taken
        String markedChromosome; // Chromosome with effective steps marked
        
        Individual(String chromosome) {
            this.chromosome = chromosome;
            this.finalX = 0;
            this.finalY = 0;
            this.stepsUsed = 0;
            this.wastedSteps = 0;
            this.unusedSteps = 0;
            this.goalReached = false;
            this.effectivePath = "";
            this.markedChromosome = "";
            fitness = calFitness();
        }
        
        // Perform mating and produce new offspring
        Individual mate(Individual par2) {
            StringBuilder childChromosome = new StringBuilder();
            
            int len = chromosome.length();
            for (int i = 0; i < len; i++) {
                // random probability
                float p = randomNum(0, 100) / 100f;
                
                // if prob is less than 0.45, insert gene from parent 1
                if (p < 0.45)
                    childChromosome.append(chromosome.charAt(i));
                
                // if prob is between 0.45 and 0.90, insert gene from parent 2
                else if (p < 0.90)
                    childChromosome.append(par2.chromosome.charAt(i));
                
                // otherwise insert random gene(mutate), for maintaining diversity
                else
                    childChromosome.append(mutatedGenes());
            }
            
            // create new Individual(offspring) using generated chromosome for offspring
            return new Individual(childChromosome.toString());
        }
        
        // Calculate fitness score using two indicators: distance and steps used
        private double calFitness() {
            // Simulate random movement through the maze
            int currentX = 0, currentY = 0; // Start at (0,0)
            int effectiveSteps = 0; // Count effective steps taken
            int wastedMoves = 0; // Count wasted steps (out of bounds)
            int unusedMoves = 0; // Count unused steps (not processed after reaching goal)
            boolean reachedGoal = false;
            
            StringBuilder pathBuilder = new StringBuilder();
            StringBuilder markedChromosomeBuilder = new StringBuilder();
            pathBuilder.append("(0,0)"); // Start position
            
            // Process each step in the chromosome
            for (int i = 0; i < chromosome.length(); i++) {
                char direction = chromosome.charAt(i);
                int nextX = currentX;
                int nextY = currentY;
                
                // Calculate next position based on direction
                switch (direction) {
                    case 'L' -> // Left
                        nextX = currentX - 1;
                    case 'R' -> // Right
                        nextX = currentX + 1;
                    case 'U' -> // Up
                        nextY = currentY - 1;
                    case 'D' -> // Down
                        nextY = currentY + 1;
                }
                
                // Boundary check - if outside grid, stay in place (waste move)
                if (nextX >= 0 && nextX < GRID_SIZE && nextY >= 0 && nextY < GRID_SIZE) {
                    currentX = nextX;
                    currentY = nextY;
                    effectiveSteps++; // Count as effective step
                    markedChromosomeBuilder.append(Character.toUpperCase(direction)); // Mark as effective
                    pathBuilder.append("->(").append(currentX).append(",").append(currentY).append(")");
                    
                    // Check if goal is reached - STOP IMMEDIATELY
                    if (currentX == GOAL_X && currentY == GOAL_Y) {
                        reachedGoal = true;
                        // Count remaining moves as unused (not processed)
                        unusedMoves = chromosome.length() - i - 1;
                        // Don't append unused moves to marked chromosome - only show effective steps
                        break; // Exit the loop immediately when goal is reached
                    }
                } else {
                    // If out of bounds, count as wasted step
                    wastedMoves++;
                    markedChromosomeBuilder.append(Character.toLowerCase(direction)); // Mark as wasted
                }
            }
            
            // Store final position, steps used, goal status, and path
            this.finalX = currentX;
            this.finalY = currentY;
            this.stepsUsed = effectiveSteps;
            this.wastedSteps = wastedMoves;
            this.unusedSteps = unusedMoves;
            this.goalReached = reachedGoal;
            this.effectivePath = pathBuilder.toString();
            this.markedChromosome = markedChromosomeBuilder.toString();
            
            // Calculate Euclidean distance to goal
            double distance = Math.sqrt(Math.pow(currentX - GOAL_X, 2) + Math.pow(currentY - GOAL_Y, 2));
            
            // Three-element fitness calculation:
            // Element 1: Steps used (effective steps - lower is better)
            // Element 2: Goal reached status (0 if reached, large penalty if not reached)
            // Element 3: Waste steps (wasted moves penalty - lower is better)
            double combinedFitness;
            
            // Element 1: Effective steps component
            double stepsComponent = effectiveSteps;
            
            // Element 2: Goal reached status (highest priority)
            // 0 if goal reached, large penalty if not reached to ensure goal-reachers always rank higher
            double goalStatusComponent = reachedGoal ? 0.0 : 10000.0;
            
            // Element 3: Waste steps penalty (efficiency penalty)
            // Penalize wasted moves to encourage efficient paths
            double wasteStepsComponent = wastedMoves * 0.5;
            
            if (reachedGoal) {
                // GOAL REACHED: Fitness = steps + waste penalty (lower is better)
                // All goal-reachers have fitness < 10000, so they rank above non-goal-reachers
                combinedFitness = stepsComponent + wasteStepsComponent;
            } else {
                // GOAL NOT REACHED: Fitness = goal penalty + distance + steps + waste penalty
                // Distance is multiplied to prioritize getting closer to goal among non-goal-reachers
                combinedFitness = goalStatusComponent + (distance * 10.0) + stepsComponent + wasteStepsComponent;
            }
            
            return combinedFitness;
        }
        
        @Override
        public int compareTo(Individual o) {
            return Double.compare(this.fitness, o.fitness);
        }
    }
    
    // Helper method to calculate average fitness
    private static double calculateAverageFitness(List<Individual> population) {
        double sum = 0;
        for (Individual individual : population) {
            sum += individual.fitness;
        }
        return sum / population.size();
    }
    
    // Helper method to get the run number of the best/worst result
    private static int getRunNumber(int[] results, int value) {
        for (int i = 0; i < results.length; i++) {
            if (results[i] == value) {
                return i + 1;
            }
        }
        return -1; // Should not happen if value is in results
    }
    
    // Driver code
    public static void main(String[] args) {
        // Array to store best steps from each of 10 runs
        int[] bestStepsFromRuns = new int[10];
        
        // Open file writer for all runs
        try (FileWriter writer = new FileWriter("maze_genetic_algorithm_results.txt")) {
            
            // Run GA 10 times
            for (int run = 0; run < 10; run++) {
                System.out.println("\n" + "=".repeat(80));
                System.out.println("RUN " + (run + 1) + " / 10");
                System.out.println("=".repeat(80));
                
                // Write run header to file
                writer.write("\n" + "=".repeat(80) + "\n");
                writer.write("RUN " + (run + 1) + " / 10\n");
                writer.write("=".repeat(80) + "\n");
                writer.write("Population Size: " + POPULATION_SIZE + "\n");
                writer.write("Chromosome Length: " + CHROMOSOME_LENGTH + "\n");
                writer.write("Goal Position: (" + GOAL_X + "," + GOAL_Y + ")\n\n");
                
                // current generation
                int generation = 0;
                
                List<Individual> population = new ArrayList<>();
                
                // create initial population - all randomly generated
                for (int i = 0; i < POPULATION_SIZE; i++) {
                    String gnome = createGnome();
                    population.add(new Individual(gnome));
                }
                
                // Run GA for this run (generations loop)
                while (generation < MAX_GENERATIONS) {
                    // Sort only for analysis purposes - all individuals are equally random
                    Collections.sort(population);
                    
                    // Write generation results to file
                    Individual best = population.get(0);
                    Individual worst = population.get(population.size()-1);
                    double bestDistance = Math.sqrt(Math.pow(best.finalX - GOAL_X, 2) + Math.pow(best.finalY - GOAL_Y, 2));
                    double worstDistance = Math.sqrt(Math.pow(worst.finalX - GOAL_X, 2) + Math.pow(worst.finalY - GOAL_Y, 2));
                    
                    writer.write("Generation " + (generation + 1) + " (All " + POPULATION_SIZE + " individuals randomly exploring together):\n");
                    for (int i = 0; i < population.size(); i++) {
                        Individual individual = population.get(i);
                        writer.write("m" + (i + 1) + " = \"" + individual.markedChromosome + "\" (UPPERCASE=effective, lowercase=wasted)"+ "\n");
                        writer.write("    Path: " + individual.effectivePath + "\n");
                        writer.write("    f = " + String.format("%.5f", individual.fitness) + " (Distance: " + 
                                   String.format("%.2f", Math.sqrt(Math.pow(individual.finalX - GOAL_X, 2) + Math.pow(individual.finalY - GOAL_Y, 2))) + 
                                   ", Steps: " + individual.stepsUsed + ", Wasted: " + individual.wastedSteps + ", Unused: " + individual.unusedSteps + ")\n\n");
                    }
                    writer.write("\n");
                    
                    // Print to console
                    System.out.print("Generation: " + (generation + 1) + "\t");
                    System.out.print("Best: f=" + String.format("%.3f", best.fitness) + " (d=" + String.format("%.2f", bestDistance) + ", s=" + best.stepsUsed + ")\t");
                    System.out.print("Worst: f=" + String.format("%.3f", worst.fitness) + " (d=" + String.format("%.2f", worstDistance) + ", s=" + worst.stepsUsed + ")\t");
                    System.out.println("Avg: " + String.format("%.3f", calculateAverageFitness(population)));
                    
                    // Otherwise generate new offsprings for new generation
                    List<Individual> newGeneration = new ArrayList<>();
                    
                    // Perform Elitism, that mean 10% of fittest population goes to the next generation
                    int s = (10 * POPULATION_SIZE) / 100;
                    for (int i = 0; i < s; i++)
                        newGeneration.add(population.get(i));
                    
                    // From 50% of fittest population, Individuals will mate to produce offspring
                    s = (90 * POPULATION_SIZE) / 100;
                    int selectionSize = POPULATION_SIZE / 2; // Top 50% of population
                    for (int i = 0; i < s; i++) {
                        int r = randomNum(0, selectionSize - 1); // Select from top 50%
                        Individual parent1 = population.get(r);
                        r = randomNum(0, selectionSize - 1); // Select from top 50%
                        Individual parent2 = population.get(r);
                        Individual offspring = parent1.mate(parent2);
                        newGeneration.add(offspring);
                    }
                    population = newGeneration;
                    
                    generation++;
                }
                
                // Capture best result from this run
                Individual finalBest = population.get(0);
                double finalDistance = Math.sqrt(Math.pow(finalBest.finalX - GOAL_X, 2) + Math.pow(finalBest.finalY - GOAL_Y, 2));
                
                // Write final results to file
                writer.write("Evolution completed for Run " + (run + 1) + "!\n");
                writer.write("Final best individual:\n");
                writer.write("Original Chromosome: " + finalBest.chromosome + "\n");
                writer.write("Marked Chromosome:   " + finalBest.markedChromosome + " (UPPERCASE=effective, lowercase=wasted)"  + "\n");
                writer.write("Path Taken: " + finalBest.effectivePath + "\n");
                writer.write("Final Position: (" + finalBest.finalX + "," + finalBest.finalY + ")\n");
                writer.write("Goal Reached: " + (finalBest.goalReached ? "YES" : "NO") + "\n");
                writer.write("Steps Used: " + finalBest.stepsUsed + "\n");
                writer.write("Wasted Steps: " + finalBest.wastedSteps + "\n");
                writer.write("Unused Steps: " + finalBest.unusedSteps + "\n");
                writer.write("Total Steps Used (for fitness): " + (finalBest.stepsUsed + finalBest.wastedSteps) + "\n");
                writer.write("Total Steps: " + (finalBest.stepsUsed + finalBest.wastedSteps + finalBest.unusedSteps) + "\n");
                writer.write("Fitness: " + String.format("%.5f", finalBest.fitness) + "\n\n");
                
                System.out.print("Final Generation: " + (generation + 1) + "\t");
                System.out.print("Best Fitness: " + String.format("%.3f", finalBest.fitness) + "\t");
                System.out.print("Distance: " + String.format("%.2f", finalDistance) + "\t");
                System.out.print("Steps: " + finalBest.stepsUsed + "\t");
                System.out.print("Wasted: " + finalBest.wastedSteps + "\t");
                System.out.print("Unused: " + finalBest.unusedSteps + "\t");
                System.out.print("Total Used: " + (finalBest.stepsUsed + finalBest.wastedSteps) + "\t");
                System.out.print("Goal: " + (finalBest.goalReached ? "YES" : "NO") + "\t");
                System.out.println("Position: (" + finalBest.finalX + "," + finalBest.finalY + ")");
                
                System.out.println("Best Path: " + finalBest.effectivePath);
                System.out.println("Marked: " + finalBest.markedChromosome + " (UPPERCASE=effective, lowercase=wasted)" + 
                                 (finalBest.goalReached ? " [Goal reached - unused steps not shown]" : ""));
                
                // Store best fitness (total steps used) for this run
                bestStepsFromRuns[run] = finalBest.stepsUsed + finalBest.wastedSteps;
                
                System.out.println(">>> Run " + (run + 1) + " Best Steps: " + finalBest.stepsUsed + " (Wasted: " + finalBest.wastedSteps + ", Unused: " + finalBest.unusedSteps + ", Total Used: " + (finalBest.stepsUsed + finalBest.wastedSteps) + ")");
            }
            
            // Now write the summary of all 10 runs at the end
            writer.write("\n" + "=".repeat(80) + "\n");
            writer.write("SUMMARY OF ALL 10 RUNS\n");
            writer.write("=".repeat(80) + "\n");
            writer.write("Population Size: " + POPULATION_SIZE + "\n");
            writer.write("Chromosome Length: " + CHROMOSOME_LENGTH + "\n");
            writer.write("Max Generations per run: " + MAX_GENERATIONS + "\n");
            writer.write("Goal Position: (" + GOAL_X + "," + GOAL_Y + ")\n");
            writer.write("Manhattan Distance (Optimal): " + MANHATTAN_DISTANCE + " steps\n");
            writer.write("\n");
            
            writer.write("Best Fitness from Each of 10 Runs (Total Steps Used):\n");
            writer.write("-".repeat(80) + "\n");
            
            for (int i = 0; i < bestStepsFromRuns.length; i++) {
                writer.write("Run " + String.format("%2d", (i + 1)) + ": " + bestStepsFromRuns[i] + " steps");
                
                // Calculate difference from optimal (Manhattan distance is theoretical minimum)
                int difference = bestStepsFromRuns[i] - MANHATTAN_DISTANCE;
                double efficiency = (double) MANHATTAN_DISTANCE / bestStepsFromRuns[i] * 100;
                
                writer.write(" (Optimal: " + MANHATTAN_DISTANCE + ", Difference: +" + difference + ", Efficiency: " + String.format("%.1f", efficiency) + "%)\n");
            }
            
            writer.write("\n");
            writer.write("Statistics:\n");
            writer.write("-".repeat(80) + "\n");
            
            // Calculate statistics
            int best = Integer.MAX_VALUE;
            int worst = Integer.MIN_VALUE;
            int sum = 0;
            
            for (int steps : bestStepsFromRuns) {
                if (steps < best) best = steps;
                if (steps > worst) worst = steps;
                sum += steps;
            }
            
            double average = (double) sum / bestStepsFromRuns.length;
            
            writer.write("Best Result:  " + best + " steps (Run " + getRunNumber(bestStepsFromRuns, best) + ")\n");
            writer.write("Worst Result: " + worst + " steps (Run " + getRunNumber(bestStepsFromRuns, worst) + ")\n");
            writer.write("Average:      " + String.format("%.2f", average) + " steps\n");
            writer.write("\n");
            
            // GA efficiency
            double averageEfficiency = (double) MANHATTAN_DISTANCE / average * 100;
            writer.write("GA Performance: " + String.format("%.1f", averageEfficiency) + "% efficient compared to optimal\n");
            
            writer.write("\n");
            writer.write("All 10 runs completed successfully!\n");
            
            System.out.println("\n" + "=".repeat(80));
            System.out.println("ALL 10 RUNS COMPLETED!");
            System.out.println("Results saved to: maze_genetic_algorithm_results.txt");
            System.out.println("=".repeat(80));
            
        } catch (IOException e) {
            System.err.println("Error writing to file: " + e.getMessage());
        }
    }
}
