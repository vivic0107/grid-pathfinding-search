import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class GeneticAlgorithm {
    private static final int POPULATION_SIZE = 200;
    private static final int CHROMOSOME_LENGTH = 400; // 400 steps
    private static final int MAX_GENERATIONS = 200;
    private static final double MUTATION_RATE = 0.05; // 5% mutation rate
    private static final double SELECTION_RATE = 0.5; // 50% selection rate
    private static final int GOAL_X = 19;
    private static final int GOAL_Y = 19;
    
    private List<Individual> population;
    private Random random;
    
    public GeneticAlgorithm() {
        this.population = new ArrayList<>();
        this.random = new Random();
        initializePopulation();
    }
    
    private void initializePopulation() {
        for (int i = 0; i < POPULATION_SIZE; i++) {
            population.add(new Individual(CHROMOSOME_LENGTH));
        }
    }
    
    public void runEvolution() {
        try (FileWriter writer = new FileWriter("genetic_algorithm_results.txt")) {
            writer.write("Genetic Algorithm Results\n");
            writer.write("Population Size: " + POPULATION_SIZE + "\n");
            writer.write("Chromosome Length: " + CHROMOSOME_LENGTH + "\n");
            writer.write("Max Generations: " + MAX_GENERATIONS + "\n");
            writer.write("Goal Position: (" + GOAL_X + "," + GOAL_Y + ")\n\n");
            
            for (int generation = 1; generation <= MAX_GENERATIONS; generation++) {
                // Calculate fitness for all individuals
                for (Individual individual : population) {
                    individual.calculateFitness(GOAL_X, GOAL_Y);
                }
                
                // Sort population by fitness (descending - higher fitness is better)
                population.sort((a, b) -> Double.compare(b.getFitness(), a.getFitness()));
                
                // Write generation results
                writer.write("Generation " + generation + ":\n");
                for (int i = 0; i < population.size(); i++) {
                    Individual individual = population.get(i);
                    double distance = Math.sqrt(Math.pow(individual.getFinalX() - GOAL_X, 2) + 
                                              Math.pow(individual.getFinalY() - GOAL_Y, 2));
                    writer.write("m" + (i + 1) + " = \"" + individual.getChromosome() + "\", f = " + 
                               String.format("%.5f", distance) + "\n");
                }
                writer.write("\n");
                
                // Also print to console for monitoring
                System.out.println("Generation " + generation + " - Best fitness: " + 
                                 String.format("%.5f", population.get(0).getFitness()) + 
                                 ", Best distance: " + String.format("%.5f", 
                                 Math.sqrt(Math.pow(population.get(0).getFinalX() - GOAL_X, 2) + 
                                         Math.pow(population.get(0).getFinalY() - GOAL_Y, 2))));
                
                // Create next generation
                List<Individual> newPopulation = new ArrayList<>();
                
                // Elitism: Keep top 10% of the population
                int eliteSize = (int)(POPULATION_SIZE * 0.1);
                for (int i = 0; i < eliteSize; i++) {
                    newPopulation.add(population.get(i));
                }
                
                // Generate remaining individuals through crossover and mutation
                while (newPopulation.size() < POPULATION_SIZE) {
                    // Selection: Choose parents using tournament selection
                    Individual parent1 = tournamentSelection();
                    Individual parent2 = tournamentSelection();
                    
                    // Crossover
                    Individual[] children = Individual.crossover(parent1, parent2);
                    
                    // Mutation
                    children[0].mutate(MUTATION_RATE);
                    children[1].mutate(MUTATION_RATE);
                    
                    // Add children to new population
                    newPopulation.add(children[0]);
                    if (newPopulation.size() < POPULATION_SIZE) {
                        newPopulation.add(children[1]);
                    }
                }
                
                population = newPopulation;
            }
            
            writer.write("Evolution completed.\n");
            writer.write("Final best individual:\n");
            Individual best = population.get(0);
            best.calculateFitness(GOAL_X, GOAL_Y);
            double finalDistance = Math.sqrt(Math.pow(best.getFinalX() - GOAL_X, 2) + 
                                           Math.pow(best.getFinalY() - GOAL_Y, 2));
            writer.write("Chromosome: " + best.getChromosome() + "\n");
            writer.write("Final Position: (" + best.getFinalX() + "," + best.getFinalY() + ")\n");
            writer.write("Distance to Goal: " + String.format("%.5f", finalDistance) + "\n");
            writer.write("Fitness: " + String.format("%.5f", best.getFitness()) + "\n");
            
            System.out.println("Results written to genetic_algorithm_results.txt");
            
        } catch (IOException e) {
            System.err.println("Error writing to file: " + e.getMessage());
        }
    }
    
    private Individual tournamentSelection() {
        int tournamentSize = 5;
        Individual best = null;
        
        for (int i = 0; i < tournamentSize; i++) {
            Individual candidate = population.get(random.nextInt(population.size()));
            if (best == null || candidate.getFitness() > best.getFitness()) {
                best = candidate;
            }
        }
        
        return best;
    }
    
    public void printPopulationStats() {
        double totalFitness = 0;
        double bestFitness = 0;
        double worstFitness = Double.MAX_VALUE;
        
        for (Individual individual : population) {
            individual.calculateFitness(GOAL_X, GOAL_Y);
            double fitness = individual.getFitness();
            totalFitness += fitness;
            
            if (fitness > bestFitness) {
                bestFitness = fitness;
            }
            if (fitness < worstFitness) {
                worstFitness = fitness;
            }
        }
        
        System.out.println("Population Statistics:");
        System.out.println("Average Fitness: " + String.format("%.5f", totalFitness / population.size()));
        System.out.println("Best Fitness: " + String.format("%.5f", bestFitness));
        System.out.println("Worst Fitness: " + String.format("%.5f", worstFitness));
    }
}










