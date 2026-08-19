import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class MemeticExperiment {

    static class ExperimentResult {
        int gridSize;
        int optimalSteps;
        int bestStepsFound;
        int generationReached;
        double distance;
        int stepsUsed;
        int wasteSteps;
        boolean optimalFound;
        double efficiency;
        int runs;
        int localRefinementsPerGeneration;
    }

    static class Individual implements Comparable<Individual> {
        String path;
        double fitness;
        int finalX;
        int finalY;
        int stepsUsed;
        int wastedSteps;
        boolean goalReached;

        Individual(String path, int gridSize, int goalX, int goalY) {
            this.path = path;
            evaluate(gridSize, goalX, goalY);
        }

        private void evaluate(int gridSize, int goalX, int goalY) {
            int currentX = 0;
            int currentY = 0;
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
            double euclideanDistance = Math.sqrt(dx * dx + dy * dy);

            // Same fitness style as existing experiments for fair comparison.
            double stepsComponent = effectiveSteps;
            double goalStatusComponent = reachedGoal ? 0.0 : 10000.0;
            double wasteStepsComponent = wastedMoves * 0.5;

            if (reachedGoal) {
                this.fitness = stepsComponent + wasteStepsComponent;
            } else {
                this.fitness = goalStatusComponent + (euclideanDistance * 10.0) + stepsComponent + wasteStepsComponent;
            }
        }

        Individual mate(Individual partner, int gridSize, int goalX, int goalY, Random rand) {
            StringBuilder child = new StringBuilder(path.length());
            for (int i = 0; i < path.length(); i++) {
                double p = rand.nextDouble();
                if (p < 0.45) {
                    child.append(this.path.charAt(i));
                } else if (p < 0.90) {
                    child.append(partner.path.charAt(i));
                } else {
                    child.append(randomGene(rand));
                }
            }
            return new Individual(child.toString(), gridSize, goalX, goalY);
        }

        @Override
        public int compareTo(Individual other) {
            return Double.compare(this.fitness, other.fitness);
        }
    }

    static char randomGene(Random rand) {
        char[] genes = {'L', 'R', 'U', 'D'};
        return genes[rand.nextInt(genes.length)];
    }

    static String createRandomPath(int chromosomeLength, Random rand) {
        StringBuilder path = new StringBuilder(chromosomeLength);
        for (int i = 0; i < chromosomeLength; i++) {
            path.append(randomGene(rand));
        }
        return path.toString();
    }

    static Individual mutateOnePosition(Individual source, int gridSize, int goalX, int goalY, Random rand) {
        StringBuilder neighbor = new StringBuilder(source.path);
        int idx = rand.nextInt(neighbor.length());
        char current = neighbor.charAt(idx);
        char replacement = current;
        while (replacement == current) {
            replacement = randomGene(rand);
        }
        neighbor.setCharAt(idx, replacement);
        return new Individual(neighbor.toString(), gridSize, goalX, goalY);
    }

    static Individual localSearch(
        Individual seed,
        int gridSize,
        int goalX,
        int goalY,
        int localIterations,
        int neighborsPerIteration,
        Random rand
    ) {
        Individual current = seed;
        int stagnation = 0;

        for (int iter = 0; iter < localIterations; iter++) {
            Individual bestNeighbor = current;
            boolean improved = false;

            for (int n = 0; n < neighborsPerIteration; n++) {
                Individual candidate = mutateOnePosition(current, gridSize, goalX, goalY, rand);
                if (candidate.fitness < bestNeighbor.fitness) {
                    bestNeighbor = candidate;
                    improved = true;
                }
            }

            if (improved) {
                current = bestNeighbor;
                stagnation = 0;
            } else {
                // Small kick keeps local search from getting trapped immediately.
                current = mutateOnePosition(current, gridSize, goalX, goalY, rand);
                stagnation++;
                if (stagnation > 15) {
                    break;
                }
            }
        }
        return current;
    }

    static ExperimentResult runMemeticExperiment(
        int gridSize,
        int maxGenerations,
        int populationSize,
        int numRuns,
        int localIterations,
        int neighborsPerIteration,
        int refinementsPerGeneration
    ) {
        int goalX = gridSize - 1;
        int goalY = gridSize - 1;
        int optimalSteps = goalX + goalY;
        int chromosomeLength = optimalSteps * 5;

        ExperimentResult result = new ExperimentResult();
        result.gridSize = gridSize;
        result.optimalSteps = optimalSteps;
        result.bestStepsFound = Integer.MAX_VALUE;
        result.generationReached = -1;
        result.runs = numRuns;
        result.localRefinementsPerGeneration = refinementsPerGeneration;

        Individual bestOverall = null;
        int earliestBestGeneration = -1;
        boolean optimalFound = false;

        for (int run = 0; run < numRuns && !optimalFound; run++) {
            Random rand = new Random(System.nanoTime() + (long) gridSize * 1009L + run * 65537L);
            List<Individual> population = new ArrayList<>(populationSize);
            for (int i = 0; i < populationSize; i++) {
                population.add(new Individual(createRandomPath(chromosomeLength, rand), gridSize, goalX, goalY));
            }

            for (int generation = 0; generation < maxGenerations; generation++) {
                Collections.sort(population);
                Individual best = population.get(0);

                if (best.goalReached) {
                    int total = best.stepsUsed + best.wastedSteps;
                    if (bestOverall == null || total < (bestOverall.stepsUsed + bestOverall.wastedSteps)) {
                        bestOverall = best;
                        earliestBestGeneration = generation;
                    }
                    if (best.stepsUsed == optimalSteps && best.wastedSteps == 0) {
                        optimalFound = true;
                        break;
                    }
                }

                List<Individual> nextGen = new ArrayList<>(populationSize);
                int eliteSize = Math.max(2, populationSize / 10);
                for (int i = 0; i < eliteSize; i++) {
                    nextGen.add(population.get(i));
                }

                int selectionSize = Math.max(2, populationSize / 2);
                while (nextGen.size() < populationSize) {
                    Individual p1 = population.get(rand.nextInt(selectionSize));
                    Individual p2 = population.get(rand.nextInt(selectionSize));
                    nextGen.add(p1.mate(p2, gridSize, goalX, goalY, rand));
                }

                Collections.sort(nextGen);
                int refineCount = Math.min(refinementsPerGeneration, nextGen.size());
                for (int i = 0; i < refineCount; i++) {
                    Individual refined = localSearch(
                        nextGen.get(i),
                        gridSize,
                        goalX,
                        goalY,
                        localIterations,
                        neighborsPerIteration,
                        rand
                    );
                    if (refined.fitness < nextGen.get(i).fitness) {
                        nextGen.set(i, refined);
                    }
                }

                population = nextGen;
            }
        }

        result.optimalFound = optimalFound;

        if (bestOverall != null && bestOverall.goalReached) {
            result.bestStepsFound = bestOverall.stepsUsed + bestOverall.wastedSteps;
            result.distance = Math.sqrt(
                Math.pow(bestOverall.finalX - goalX, 2) + Math.pow(bestOverall.finalY - goalY, 2)
            );
            result.stepsUsed = bestOverall.stepsUsed;
            result.wasteSteps = bestOverall.wastedSteps;
            result.generationReached = earliestBestGeneration + 1;
            result.efficiency = result.bestStepsFound > 0
                ? ((double) optimalSteps / result.bestStepsFound) * 100.0
                : 0.0;
        } else {
            result.bestStepsFound = -1;
            result.distance = -1;
            result.stepsUsed = -1;
            result.wasteSteps = -1;
            result.efficiency = 0.0;
        }

        return result;
    }

    static void writeResults(List<ExperimentResult> results, String txtFile, String csvFile, double totalTimeSeconds) {
        try (FileWriter writer = new FileWriter(txtFile)) {
            writer.write("MEMETIC ALGORITHM EXPERIMENTS - MULTIPLE GRID SIZES\n\n");
            writer.write("Parameters:\n");
            writer.write("- Algorithm: Memetic (GA + Hill Climbing local search)\n");
            writer.write("- Max Generations: 3000\n");
            writer.write("- Chromosome Length: Manhattan Distance x 5\n");
            writer.write("- Fitness: Steps + Goal Status + Waste Steps penalty\n");
            writer.write("- Total Execution Time: " + String.format("%.2f", totalTimeSeconds) + " seconds\n\n");

            writer.write("RESULTS TABLE\n\n");
            writer.write(String.format(
                "%-12s %-14s %-20s %-15s %-12s %-24s %-12s %-12s %-12s %-8s %-10s\n",
                "Grid Size",
                "Optimal Steps",
                "Lowest Steps Found",
                "Optimal Found?",
                "Efficiency %",
                "Generation Reached",
                "Distance",
                "Steps Used",
                "Waste Steps",
                "Runs",
                "Refine/Gen"
            ));
            writer.write("-".repeat(160) + "\n");

            for (ExperimentResult result : results) {
                String grid = result.gridSize + "x" + result.gridSize;
                String best = result.bestStepsFound == -1 ? "N/A" : String.valueOf(result.bestStepsFound);
                String eff = result.bestStepsFound == -1 ? "N/A" : String.format("%.1f", result.efficiency);
                String gen = result.generationReached == -1 ? "N/A" : "Gen " + result.generationReached;
                String dist = result.distance == -1 ? "N/A" : String.format("%.2f", result.distance);
                String steps = result.stepsUsed == -1 ? "N/A" : String.valueOf(result.stepsUsed);
                String waste = result.wasteSteps == -1 ? "N/A" : String.valueOf(result.wasteSteps);

                writer.write(String.format(
                    "%-12s %-14d %-20s %-15s %-12s %-24s %-12s %-12s %-12s %-8d %-10d\n",
                    grid,
                    result.optimalSteps,
                    best,
                    result.optimalFound ? "YES" : "NO",
                    eff,
                    gen,
                    dist,
                    steps,
                    waste,
                    result.runs,
                    result.localRefinementsPerGeneration
                ));
            }
        } catch (IOException e) {
            System.err.println("Error writing text file: " + e.getMessage());
        }

        try (FileWriter csvWriter = new FileWriter(csvFile)) {
            csvWriter.write(
                "Grid Size,Optimal Steps,Lowest Steps Found,Optimal Found,Efficiency %,Generation Reached,Distance,Steps Used,Waste Steps,Runs,Refine Per Generation\n"
            );
            for (ExperimentResult result : results) {
                String grid = result.gridSize + "x" + result.gridSize;
                String best = result.bestStepsFound == -1 ? "N/A" : String.valueOf(result.bestStepsFound);
                String eff = result.bestStepsFound == -1 ? "N/A" : String.format("%.1f", result.efficiency);
                String gen = result.generationReached == -1 ? "N/A" : String.valueOf(result.generationReached);
                String dist = result.distance == -1 ? "N/A" : String.format("%.2f", result.distance);
                String steps = result.stepsUsed == -1 ? "N/A" : String.valueOf(result.stepsUsed);
                String waste = result.wasteSteps == -1 ? "N/A" : String.valueOf(result.wasteSteps);
                csvWriter.write(String.join(
                    ",",
                    grid,
                    String.valueOf(result.optimalSteps),
                    best,
                    result.optimalFound ? "YES" : "NO",
                    eff,
                    gen,
                    dist,
                    steps,
                    waste,
                    String.valueOf(result.runs),
                    String.valueOf(result.localRefinementsPerGeneration)
                ) + "\n");
            }
        } catch (IOException e) {
            System.err.println("Error writing CSV file: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        final int MAX_GRID_SIZE = 500;
        List<ExperimentResult> results = new ArrayList<>();

        long startTime = System.currentTimeMillis();

        System.out.println("Running Memetic Algorithm experiments...");
        System.out.println("Testing grid sizes from 5x5 to " + MAX_GRID_SIZE + "x" + MAX_GRID_SIZE);

        for (int gridSize = 5; gridSize <= MAX_GRID_SIZE; gridSize += 5) {
            int maxGenerations = 3000;
            int populationSize = gridSize <= 50 ? 100 : (gridSize <= 200 ? 120 : 150);
            int numRuns = gridSize <= 50 ? 10 : (gridSize <= 200 ? 12 : 15);
            int localIterations = gridSize <= 50 ? 12 : (gridSize <= 200 ? 18 : 24);
            int neighborsPerIteration = gridSize <= 50 ? 10 : (gridSize <= 200 ? 14 : 18);
            int refinementsPerGeneration = Math.max(4, populationSize / 10);

            System.out.println(
                "Testing " + gridSize + "x" + gridSize
                    + " (Gen: " + maxGenerations
                    + ", Pop: " + populationSize
                    + ", Runs: " + numRuns
                    + ", Refine/Gen: " + refinementsPerGeneration + ")..."
            );

            ExperimentResult result = runMemeticExperiment(
                gridSize,
                maxGenerations,
                populationSize,
                numRuns,
                localIterations,
                neighborsPerIteration,
                refinementsPerGeneration
            );
            results.add(result);

            System.out.println(
                "  Optimal: " + result.optimalSteps
                    + ", Best found: " + (result.bestStepsFound == -1 ? "N/A" : result.bestStepsFound)
                    + ", Optimal Found: " + (result.optimalFound ? "YES" : "NO")
                    + ", Efficiency: " + (result.bestStepsFound == -1 ? "N/A" : String.format("%.1f%%", result.efficiency))
            );
        }

        long endTime = System.currentTimeMillis();
        double totalTimeSeconds = (endTime - startTime) / 1000.0;

        writeResults(results, "memetic_experiments.txt", "memetic_experiments.csv", totalTimeSeconds);

        System.out.println("\n" + "=".repeat(80));
        System.out.println("Memetic Algorithm experiments completed!");
        System.out.println("Total execution time: " + String.format("%.2f", totalTimeSeconds) + " seconds");
        System.out.println("Results saved to memetic_experiments.txt and memetic_experiments.csv");
        System.out.println("=".repeat(80));
    }
}
