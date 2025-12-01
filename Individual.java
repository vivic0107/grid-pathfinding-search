import java.util.Random;

public class Individual {
    private String chromosome; // String of movements like "LRRLUDD"
    private double fitness;
    private int finalX, finalY;
    
    public Individual(int chromosomeLength) {
        this.chromosome = generateRandomChromosome(chromosomeLength);
        this.fitness = 0.0;
        this.finalX = 0;
        this.finalY = 0;
    }
    
    public Individual(String chromosome) {
        this.chromosome = chromosome;
        this.fitness = 0.0;
        this.finalX = 0;
        this.finalY = 0;
    }
    
    private String generateRandomChromosome(int length) {
        char[] directions = {'L', 'R', 'U', 'D'};
        Random random = new Random();
        StringBuilder chromosome = new StringBuilder();
        
        for (int i = 0; i < length; i++) {
            chromosome.append(directions[random.nextInt(4)]);
        }
        
        return chromosome.toString();
    }
    
    public void calculateFitness(int goalX, int goalY) {
        // Simulate the movement and calculate final position
        int currentX = 0, currentY = 0; // Start at (0,0)
        
        for (char direction : chromosome.toCharArray()) {
            int nextX = currentX;
            int nextY = currentY;
            
            switch (direction) {
                case 'L': // Left
                    nextX = currentX - 1;
                    break;
                case 'R': // Right
                    nextX = currentX + 1;
                    break;
                case 'U': // Up
                    nextY = currentY - 1;
                    break;
                case 'D': // Down
                    nextY = currentY + 1;
                    break;
            }
            
            // Boundary check
            if (nextX >= 0 && nextX < 20 && nextY >= 0 && nextY < 20) {
                currentX = nextX;
                currentY = nextY;
            }
            // If out of bounds, stay in place (waste move)
        }
        
        this.finalX = currentX;
        this.finalY = currentY;
        
        // Calculate Euclidean distance to goal
        double distance = Math.sqrt(Math.pow(currentX - goalX, 2) + Math.pow(currentY - goalY, 2));
        
        // Fitness is inverse of distance (closer = better fitness)
        // Add small value to avoid division by zero
        this.fitness = 1.0 / (distance + 0.001);
    }
    
    public String getChromosome() {
        return chromosome;
    }
    
    public void setChromosome(String chromosome) {
        this.chromosome = chromosome;
    }
    
    public double getFitness() {
        return fitness;
    }
    
    public void setFitness(double fitness) {
        this.fitness = fitness;
    }
    
    public int getFinalX() {
        return finalX;
    }
    
    public int getFinalY() {
        return finalY;
    }
    
    // Single point crossover
    public static Individual[] crossover(Individual parent1, Individual parent2) {
        Random random = new Random();
        int crossoverPoint = random.nextInt(parent1.getChromosome().length());
        
        String parent1Chromosome = parent1.getChromosome();
        String parent2Chromosome = parent2.getChromosome();
        
        String child1Chromosome = parent1Chromosome.substring(0, crossoverPoint) + 
                                 parent2Chromosome.substring(crossoverPoint);
        String child2Chromosome = parent2Chromosome.substring(0, crossoverPoint) + 
                                 parent1Chromosome.substring(crossoverPoint);
        
        return new Individual[]{new Individual(child1Chromosome), new Individual(child2Chromosome)};
    }
    
    // Mutation with 5% probability
    public void mutate(double mutationRate) {
        Random random = new Random();
        char[] directions = {'L', 'R', 'U', 'D'};
        StringBuilder newChromosome = new StringBuilder();
        
        for (int i = 0; i < chromosome.length(); i++) {
            if (random.nextDouble() < mutationRate) {
                // Mutate this position
                newChromosome.append(directions[random.nextInt(4)]);
            } else {
                // Keep original
                newChromosome.append(chromosome.charAt(i));
            }
        }
        
        this.chromosome = newChromosome.toString();
    }
    
    @Override
    public String toString() {
        return "Chromosome: " + chromosome + ", Fitness: " + String.format("%.5f", fitness) + 
               ", Final Position: (" + finalX + "," + finalY + ")";
    }
}




