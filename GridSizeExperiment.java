import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;

public class GridSizeExperiment {
    
    // Results data structure
    static class ExperimentResult {
        int gridSize;
        int optimalSteps;
        int bestStepsFound;
        int generationReached;
        double distance;
        int stepsUsed;
        int wasteSteps;
        boolean goalReached;
        boolean optimalFound; // Whether optimal solution was actually found
        double efficiency; // Percentage of optimal (optimal/bestFound * 100)
        int maxGenerationsUsed;
        boolean unreached; // Whether goal was not reached after retries
    }
    
    // Run experiment for a specific grid size (OPTIMIZED)
    static ExperimentResult runExperiment(int gridSize, int maxGenerations, int populationSize, int numRuns) {
        int goalX = gridSize - 1;
        int goalY = gridSize - 1;
        int manhattanDistance = goalX + goalY;
        // Adaptive chromosome length - ensure enough steps for larger grids to reach goal
        int chromosomeMultiplier = gridSize <= 50 ? 5 : (gridSize <= 200 ? 5 : 6);
        int chromosomeLength = manhattanDistance * chromosomeMultiplier;
        int optimalSteps = manhattanDistance;
        
        ExperimentResult result = new ExperimentResult();
        result.gridSize = gridSize;
        result.optimalSteps = optimalSteps;
        result.bestStepsFound = Integer.MAX_VALUE;
        result.generationReached = -1;
        result.maxGenerationsUsed = maxGenerations;
        result.unreached = false;
        
        // Track best solution across all runs
        GridIndividual bestOverall = null;
        int earliestOptimalGeneration = -1;
        int bestSolutionGeneration = -1; // Track when best solution was found (even if not optimal)
        
        // OPTIMIZATION 2: Early exit if optimal found in early runs
        boolean optimalFoundEarly = false;
        
        // Run multiple times to find best result
        for (int run = 0; run < numRuns && !optimalFoundEarly; run++) {
            List<GridIndividual> population = new ArrayList<>(populationSize); // OPTIMIZATION 3: Pre-size ArrayList
            Random rand = new Random();
            
            // Create initial population
            for (int i = 0; i < populationSize; i++) {
                String gnome = createGnome(chromosomeLength, rand);
                population.add(new GridIndividual(gnome, gridSize, goalX, goalY));
            }
            
            // Run generations with early termination
            boolean optimalFoundThisRun = false;
            for (int generation = 0; generation < maxGenerations && !optimalFoundThisRun; generation++) {
                Collections.sort(population);
                GridIndividual best = population.get(0);
                
                // Check if optimal solution found (exactly optimal steps with no waste)
                if (best.goalReached && best.stepsUsed == optimalSteps && best.wastedSteps == 0) {
                    if (earliestOptimalGeneration == -1 || generation < earliestOptimalGeneration) {
                        earliestOptimalGeneration = generation;
                    }
                    optimalFoundThisRun = true;
                    optimalFoundEarly = true;
                    bestOverall = best;
                    bestSolutionGeneration = generation;
                    break; // OPTIMIZATION 4: Early exit when optimal found
                }
                
                // Track best overall result (including non-optimal) and when it was found
                if (best.goalReached) {
                    int totalSteps = best.stepsUsed + best.wastedSteps;
                    if (bestOverall == null || totalSteps < (bestOverall.stepsUsed + bestOverall.wastedSteps)) {
                        bestOverall = best;
                        bestSolutionGeneration = generation; // Track when best was found
                    }
                }
                
                // OPTIMIZATION 5: Skip generation creation if optimal found
                if (optimalFoundThisRun) break;
                
                // Create new generation
                List<GridIndividual> newGeneration = new ArrayList<>(populationSize); // Pre-size
                
                // Elitism: top 10%
                int eliteSize = (10 * populationSize) / 100;
                for (int i = 0; i < eliteSize; i++) {
                    newGeneration.add(population.get(i));
                }
                
                // Crossover: 90% from top 50%
                int selectionSize = populationSize / 2;
                int offspringSize = (90 * populationSize) / 100;
                for (int i = 0; i < offspringSize; i++) {
                    int r1 = rand.nextInt(selectionSize);
                    int r2 = rand.nextInt(selectionSize);
                    GridIndividual parent1 = population.get(r1);
                    GridIndividual parent2 = population.get(r2);
                    GridIndividual offspring = parent1.mate(parent2, gridSize, goalX, goalY, rand);
                    newGeneration.add(offspring);
                }
                
                population = newGeneration;
            }
            
            // Check final generation for best result
            Collections.sort(population);
            GridIndividual finalBest = population.get(0);
            if (finalBest.goalReached) {
                int totalSteps = finalBest.stepsUsed + finalBest.wastedSteps;
                if (bestOverall == null || totalSteps < (bestOverall.stepsUsed + bestOverall.wastedSteps)) {
                    bestOverall = finalBest;
                    bestSolutionGeneration = maxGenerations - 1; // Last generation of this run
                }
                
                // Check if optimal found in final generation
                if (finalBest.stepsUsed == optimalSteps && finalBest.wastedSteps == 0) {
                    if (earliestOptimalGeneration == -1 || maxGenerations - 1 < earliestOptimalGeneration) {
                        earliestOptimalGeneration = maxGenerations - 1;
                    }
                }
            }
        }
        
        // Check if optimal was found
        result.optimalFound = (earliestOptimalGeneration != -1);
        
        // Store generation when optimal was reached (convert 0-based to 1-based)
        if (earliestOptimalGeneration != -1) {
            result.generationReached = earliestOptimalGeneration + 1;
        } else if (bestSolutionGeneration != -1) {
            // Optimal not found, but best solution was found - show when best was found
            result.generationReached = bestSolutionGeneration + 1;
        }
        
        // Store best overall result
        if (bestOverall != null && bestOverall.goalReached) {
            result.bestStepsFound = bestOverall.stepsUsed + bestOverall.wastedSteps;
            result.distance = Math.sqrt(Math.pow(bestOverall.finalX - goalX, 2) + Math.pow(bestOverall.finalY - goalY, 2));
            result.stepsUsed = bestOverall.stepsUsed;
            result.wasteSteps = bestOverall.wastedSteps;
            result.goalReached = bestOverall.goalReached;
            
            // Calculate efficiency (how close to optimal)
            if (result.bestStepsFound > 0) {
                result.efficiency = (double) optimalSteps / result.bestStepsFound * 100.0;
            } else {
                result.efficiency = 0.0;
            }
        } else {
            // If no solution found, set default values
            result.bestStepsFound = -1;
            result.distance = -1;
            result.stepsUsed = -1;
            result.wasteSteps = -1;
            result.goalReached = false;
            result.efficiency = 0.0;
        }
        
        return result;
    }
    
    static void generateEfficiencyChart(List<ExperimentResult> results, String filename) throws IOException {
        int plottedCountEstimate = (int) results.stream().filter(r -> r.bestStepsFound != -1).count();
        int width = Math.max(1200, 120 + plottedCountEstimate * 32);
        int height = 680;
        int margin = 90;
        int chartWidth = width - (2 * margin);
        int chartHeight = height - (2 * margin);
        
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);
            
            g.setColor(Color.BLACK);
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.drawString("Efficiency by Grid Size", margin, margin - 25);
            
            List<ExperimentResult> plotted = new ArrayList<>();
            for (ExperimentResult result : results) {
                if (result.bestStepsFound != -1) {
                    plotted.add(result);
                }
            }
            
            if (plotted.isEmpty()) {
                g.setFont(new Font("SansSerif", Font.PLAIN, 16));
                g.drawString("No efficiency data available (no solutions found).", margin, height / 2);
                ImageIO.write(image, "png", new File(filename));
                return;
            }
            
            int minGrid = plotted.get(0).gridSize;
            int maxGrid = plotted.get(plotted.size() - 1).gridSize;
            double minEff = 100.0;
            double maxEff = 0.0;
            for (ExperimentResult result : plotted) {
                minEff = Math.min(minEff, result.efficiency);
                maxEff = Math.max(maxEff, result.efficiency);
            }
            
            if (minEff == Double.POSITIVE_INFINITY) {
                minEff = 0.0;
            }
            if (maxEff - minEff < 1.0) {
                double mid = (maxEff + minEff) / 2.0;
                minEff = Math.max(0.0, mid - 1.0);
                maxEff = Math.min(100.0, mid + 1.0);
            }
            
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            int xAxisY = height - margin;
            int yAxisX = margin;
            
            g.setStroke(new BasicStroke(1.2f));
            g.drawLine(yAxisX, xAxisY, yAxisX + chartWidth, xAxisY);
            g.drawLine(yAxisX, xAxisY, yAxisX, xAxisY - chartHeight);
            
            g.setFont(new Font("SansSerif", Font.PLAIN, 16));
            g.drawString("Grid Size", yAxisX + chartWidth / 2 - 40, height - margin + 50);
            g.rotate(-Math.PI / 2);
            g.drawString("Efficiency (%)", -(margin + chartHeight / 2 + 50), margin - 50);
            g.rotate(Math.PI / 2);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            
            int yTicks = 5;
            double effRange = maxEff - minEff;
            for (int i = 0; i <= yTicks; i++) {
                double fraction = (double) i / yTicks;
                int y = (int) (xAxisY - fraction * chartHeight);
                g.setColor(new Color(200, 200, 200));
                g.drawLine(yAxisX, y, yAxisX + chartWidth, y);
                g.setColor(Color.BLACK);
                double effValue = minEff + fraction * effRange;
                g.drawString(String.format("%.1f", effValue), yAxisX - 70, y + 5);
            }
            
            double xScale = (maxGrid - minGrid) == 0 ? 0 : (double) chartWidth / (maxGrid - minGrid);
            double yScale = effRange == 0 ? 0 : (double) chartHeight / effRange;
            
            int majorTickStep = 25;
            g.setColor(new Color(210, 210, 210));
            for (int grid = ((minGrid + majorTickStep - 1) / majorTickStep) * majorTickStep; grid <= maxGrid; grid += majorTickStep) {
                int tickX;
                if (xScale == 0) {
                    tickX = yAxisX + chartWidth / 2;
                } else {
                    tickX = (int) (yAxisX + (grid - minGrid) * xScale);
                }
                g.drawLine(tickX, xAxisY, tickX, xAxisY - chartHeight);
            }
            g.setColor(Color.BLACK);
            
            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(47, 128, 237));
            
            int prevX = -1;
            int prevY = -1;
            for (ExperimentResult result : plotted) {
                int currentX;
                if (xScale == 0) {
                    currentX = yAxisX + chartWidth / 2;
                } else {
                    currentX = (int) (yAxisX + (result.gridSize - minGrid) * xScale);
                }
                int currentY;
                if (yScale == 0) {
                    currentY = xAxisY - chartHeight / 2;
                } else {
                    currentY = (int) (xAxisY - (result.efficiency - minEff) * yScale);
                }
                
                if (prevX != -1) {
                    g.drawLine(prevX, prevY, currentX, currentY);
                }
                prevX = currentX;
                prevY = currentY;
            }
            
            g.setColor(new Color(231, 76, 60));
            int pointIndex = 0;
            for (ExperimentResult result : plotted) {
                int currentX;
                if (xScale == 0) {
                    currentX = yAxisX + chartWidth / 2;
                } else {
                    currentX = (int) (yAxisX + (result.gridSize - minGrid) * xScale);
                }
                int currentY;
                if (yScale == 0) {
                    currentY = xAxisY - chartHeight / 2;
                } else {
                    currentY = (int) (xAxisY - (result.efficiency - minEff) * yScale);
                }
                g.fillOval(currentX - 4, currentY - 4, 8, 8);
                g.setColor(Color.BLACK);
                g.drawLine(currentX, xAxisY, currentX, xAxisY + 6);
                boolean labelTick = (result.gridSize - minGrid) % majorTickStep == 0 || pointIndex == plotted.size() - 1 || pointIndex == 0;
                if (labelTick) {
                    g.drawString(String.valueOf(result.gridSize), currentX - 14, xAxisY + 24);
                }
                g.setColor(new Color(231, 76, 60));
                pointIndex++;
            }
            
            ImageIO.write(image, "png", new File(filename));
        } finally {
            g.dispose();
        }
    }
    
    // Helper methods (optimized to reuse Random instances)
    static int randomNum(int start, int end, Random rand) {
        return rand.nextInt(end - start + 1) + start;
    }
    
    static char mutatedGenes(Random rand) {
        String GENES = "LRUD";
        int r = randomNum(0, GENES.length() - 1, rand);
        return GENES.charAt(r);
    }
    
    static String createGnome(int length, Random rand) {
        StringBuilder gnome = new StringBuilder();
        for (int i = 0; i < length; i++) {
            gnome.append(mutatedGenes(rand));
        }
        return gnome.toString();
    }
    
    // Legacy methods for backward compatibility (less efficient)
    static int randomNum(int start, int end) {
        Random rand = new Random();
        return rand.nextInt(end - start + 1) + start;
    }
    
    static char mutatedGenes() {
        String GENES = "LRUD";
        int r = randomNum(0, GENES.length() - 1);
        return GENES.charAt(r);
    }
    
    static String createGnome(int length) {
        StringBuilder gnome = new StringBuilder();
        Random rand = new Random();
        for (int i = 0; i < length; i++) {
            gnome.append(mutatedGenes(rand));
        }
        return gnome.toString();
    }
    
    // Individual class for grid experiment
    static class GridIndividual implements Comparable<GridIndividual> {
        String chromosome;
        double fitness;
        int finalX, finalY;
        int stepsUsed;
        int wastedSteps;
        int unusedSteps;
        boolean goalReached;
        String effectivePath;
        String markedChromosome;
        
        GridIndividual(String chromosome, int gridSize, int goalX, int goalY) {
            this.chromosome = chromosome;
            this.fitness = calFitness(gridSize, goalX, goalY);
        }
        
        GridIndividual mate(GridIndividual par2, int gridSize, int goalX, int goalY, Random rand) {
            StringBuilder childChromosome = new StringBuilder();
            int len = chromosome.length();
            
            for (int i = 0; i < len; i++) {
                float p = randomNum(0, 100, rand) / 100f;
                if (p < 0.45) {
                    childChromosome.append(chromosome.charAt(i));
                } else if (p < 0.90) {
                    childChromosome.append(par2.chromosome.charAt(i));
                } else {
                    childChromosome.append(mutatedGenes(rand));
                }
            }
            
            return new GridIndividual(childChromosome.toString(), gridSize, goalX, goalY);
        }
        
        // Legacy method for backward compatibility
        GridIndividual mate(GridIndividual par2, int gridSize, int goalX, int goalY) {
            Random rand = new Random();
            return mate(par2, gridSize, goalX, goalY, rand);
        }
        
        double calFitness(int gridSize, int goalX, int goalY) {
            int currentX = 0, currentY = 0;
            int effectiveSteps = 0;
            int wastedMoves = 0;
            int unusedMoves = 0;
            boolean reachedGoal = false;
            
            // OPTIMIZATION 8: Skip string building for performance (only build if needed for debugging)
            // These strings are rarely used in the optimized version
            boolean buildStrings = false; // Set to true only for debugging
            StringBuilder pathBuilder = buildStrings ? new StringBuilder() : null;
            StringBuilder markedChromosomeBuilder = buildStrings ? new StringBuilder() : null;
            if (buildStrings) {
            pathBuilder.append("(0,0)");
            }
            
            for (int i = 0; i < chromosome.length(); i++) {
                char direction = chromosome.charAt(i);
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
                    if (buildStrings && markedChromosomeBuilder != null && pathBuilder != null) {
                    markedChromosomeBuilder.append(Character.toUpperCase(direction));
                    pathBuilder.append("->(").append(currentX).append(",").append(currentY).append(")");
                    }
                    
                    if (currentX == goalX && currentY == goalY) {
                        reachedGoal = true;
                        unusedMoves = chromosome.length() - i - 1;
                        break; // OPTIMIZATION 9: Early exit when goal reached
                    }
                } else {
                    wastedMoves++;
                    if (buildStrings && markedChromosomeBuilder != null) {
                    markedChromosomeBuilder.append(Character.toLowerCase(direction));
                    }
                }
            }
            
            this.finalX = currentX;
            this.finalY = currentY;
            this.stepsUsed = effectiveSteps;
            this.wastedSteps = wastedMoves;
            this.unusedSteps = unusedMoves;
            this.goalReached = reachedGoal;
            this.effectivePath = buildStrings ? pathBuilder.toString() : "";
            this.markedChromosome = buildStrings ? markedChromosomeBuilder.toString() : "";
            
            // OPTIMIZATION 10: Use faster distance calculation (avoid Math.pow)
            double dx = currentX - goalX;
            double dy = currentY - goalY;
            double distance = Math.sqrt(dx * dx + dy * dy);
            
            // Three-element fitness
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
        
        @Override
        public int compareTo(GridIndividual o) {
            return Double.compare(this.fitness, o.fitness);
        }
    }
    
    // Read existing results from CSV file
    static List<ExperimentResult> loadExistingResults(String csvFile) {
        List<ExperimentResult> existing = new ArrayList<>();
        File file = new File(csvFile);
        if (!file.exists()) {
            return existing;
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine(); // Skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                
                // Parse CSV line: Grid Size,Optimal Steps,Lowest Steps Found,Optimal Found,Efficiency %,Generation Reached,Distance,Steps Used,Waste Steps
                String[] parts = line.split(",");
                if (parts.length < 9) continue;
                
                try {
                    ExperimentResult result = new ExperimentResult();
                    // Extract grid size (format: "5×5" or "5")
                    String gridStr = parts[0].replace("\"", "").trim();
                    if (gridStr.contains("×")) {
                        result.gridSize = Integer.parseInt(gridStr.split("×")[0]);
                    } else {
                        result.gridSize = Integer.parseInt(gridStr);
                    }
                    result.optimalSteps = Integer.parseInt(parts[1].replace("\"", "").trim());
                    String bestFoundStr = parts[2].replace("\"", "").trim();
                    result.bestStepsFound = bestFoundStr.equals("N/A") ? -1 : Integer.parseInt(bestFoundStr);
                    result.optimalFound = parts[3].replace("\"", "").trim().equals("YES");
                    String effStr = parts[4].replace("\"", "").trim();
                    result.efficiency = effStr.equals("N/A") ? 0.0 : Double.parseDouble(effStr);
                    String genStr = parts[5].replace("\"", "").trim();
                    // Parse generation reached (could be "Gen X" or "UNREACHED" or "No solution")
                    if (genStr.contains("Gen")) {
                        String genNum = genStr.replace("Gen", "").replaceAll("[^0-9]", "").trim();
                        result.generationReached = genNum.isEmpty() ? -1 : Integer.parseInt(genNum);
                    } else if (genStr.contains("UNREACHED")) {
                        result.generationReached = -1;
                        result.unreached = true;
                    } else {
                        result.generationReached = -1;
                    }
                    String distStr = parts[6].replace("\"", "").trim();
                    result.distance = distStr.equals("N/A") ? -1 : Double.parseDouble(distStr);
                    String stepsStr = parts[7].replace("\"", "").trim();
                    result.stepsUsed = stepsStr.equals("N/A") ? -1 : Integer.parseInt(stepsStr);
                    String wasteStr = parts[8].replace("\"", "").trim();
                    result.wasteSteps = wasteStr.equals("N/A") ? -1 : Integer.parseInt(wasteStr);
                    result.goalReached = result.distance == 0.0 && result.bestStepsFound != -1;
                    if (!result.unreached && result.bestStepsFound == -1) {
                        result.unreached = true;
                    }
                    // Set default maxGenerationsUsed for existing results (not in CSV)
                    result.maxGenerationsUsed = 3000;
                    
                    existing.add(result);
                } catch (NumberFormatException e) {
                    // Skip invalid lines
                    continue;
                }
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not read existing results: " + e.getMessage());
        }
        
        return existing;
    }
    
    public static void main(String[] args) {
        int populationSize = 100;
        int numRuns = 10;
        
        // Start fresh - test all grid sizes from 5×5 to 500×500
        List<ExperimentResult> results = new ArrayList<>();
        
        long startTime = System.currentTimeMillis();
        
        System.out.println("Running Genetic Algorithm experiments...");
        System.out.println("Testing all grid sizes from 5×5 to 500×500 (no skipping)");
        System.out.println("This may take a while...\n");
        
        // Run up to 500×500 - test all grid sizes
        final int MAX_GRID_SIZE = 500;
        
        for (int gridSize = 5; gridSize <= MAX_GRID_SIZE; gridSize += 5) {
            
            // Use 3000 max generations for all grid sizes to ensure goal is reached
            int maxGen = 3000;
            // Adaptive population and runs to ensure goal reached for all sizes up to 500×500
            int adaptivePopSize = gridSize <= 50 ? 100 : (gridSize <= 200 ? 120 : 150);
            int adaptiveNumRuns = gridSize <= 50 ? 10 : (gridSize <= 200 ? 12 : 15);
            
            System.out.println("Running experiment for " + gridSize + "x" + gridSize + 
                             " grid (Max generations: " + maxGen + 
                             ", Population: " + adaptivePopSize + 
                             ", Runs: " + adaptiveNumRuns + ")...");
            
            ExperimentResult result = null;
            boolean goalReached = false;
            int retryCount = 0;
            final int maxRetries = 5; // More retries to ensure goal is reached
            
            // Retry with increased parameters if goal not reached
            while (retryCount < maxRetries && !goalReached) {
                if (retryCount > 0) {
                    // Increase population and runs on retry
                    adaptivePopSize = (int)(adaptivePopSize * 1.2);
                    adaptiveNumRuns = (int)(adaptiveNumRuns * 1.2);
                    System.out.println("  Retry attempt " + retryCount + " / " + maxRetries + 
                                     " (Population: " + adaptivePopSize + ", Runs: " + adaptiveNumRuns + ")...");
                }
                
                result = runExperiment(gridSize, maxGen, adaptivePopSize, adaptiveNumRuns);
                goalReached = result.goalReached;
                
                if (goalReached) {
                    System.out.println("  Goal reached on attempt " + (retryCount + 1));
                    break;
                } else {
                    retryCount++;
                    if (retryCount < maxRetries) {
                        System.out.println("  Goal not reached, retrying with increased parameters...");
                    }
                }
            }
            
            // Mark as unreached if goal still not reached after all retries
            if (result != null) {
                result.unreached = !goalReached;
                
                results.add(result);
                System.out.println("  Optimal: " + result.optimalSteps + ", Best found: " + 
                                 (result.bestStepsFound == -1 ? "N/A" : result.bestStepsFound) + 
                                 ", Optimal Found: " + (result.optimalFound ? "YES" : "NO") +
                                 ", Efficiency: " + (result.bestStepsFound == -1 ? "N/A" : String.format("%.1f%%", result.efficiency)) +
                                 ", Generation: " + result.generationReached +
                                 (result.unreached ? " [UNREACHED]" : ""));
                
                if (result.unreached) {
                    System.out.println("  WARNING: Goal not reached for " + gridSize + "×" + gridSize + 
                                     " after " + maxRetries + " attempts with increased parameters.");
                }
            }
        }
        
        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;
        double totalTimeSeconds = totalTime / 1000.0;
        double totalTimeMinutes = totalTimeSeconds / 60.0;
        
        System.out.println("\nExperiment completed: Tested all grid sizes from 5×5 to " + MAX_GRID_SIZE + "×" + MAX_GRID_SIZE + ".\n");
        
        // Sort results by grid size
        results.sort((a, b) -> Integer.compare(a.gridSize, b.gridSize));
        
        // Prepare data for both text and CSV formats
        List<String[]> tableData = new ArrayList<>();
        tableData.add(new String[]{"Grid Size", "Optimal Steps", "Lowest Steps Found", "Optimal Found?", 
                                   "Efficiency %", "Generation Reached", "Distance", "Steps Used", "Waste Steps"});
        
        for (ExperimentResult result : results) {
            String gridStr = result.gridSize + "×" + result.gridSize;
            String optimalStr = String.valueOf(result.optimalSteps);
            String bestFoundStr = result.bestStepsFound == -1 ? "N/A" : String.valueOf(result.bestStepsFound);
            String optimalFoundStr = result.optimalFound ? "YES" : "NO";
            String efficiencyStr = result.bestStepsFound == -1 ? "N/A" : String.format("%.1f", result.efficiency);
            String genStr;
            if (result.unreached) {
                genStr = "UNREACHED (after 3 attempts)";
            } else if (!result.optimalFound) {
                // Optimal NOT found - show when best solution was found
                if (result.bestStepsFound == -1) {
                    genStr = "No solution (max " + result.maxGenerationsUsed + " gens)";
                } else {
                    genStr = "Gen " + result.generationReached + " (best found, not optimal)";
                }
            } else {
                // Optimal WAS found - show generation when optimal was found
                genStr = "Gen " + result.generationReached + " (optimal found)";
            }
            String distanceStr = result.distance == -1 ? "N/A" : String.format("%.2f", result.distance);
            String stepsStr = result.stepsUsed == -1 ? "N/A" : String.valueOf(result.stepsUsed);
            String wasteStr = result.wasteSteps == -1 ? "N/A" : String.valueOf(result.wasteSteps);
            
            tableData.add(new String[]{gridStr, optimalStr, bestFoundStr, optimalFoundStr, efficiencyStr, 
                                      genStr, distanceStr, stepsStr, wasteStr});
        }
        
        // Write formatted text table
        try (FileWriter writer = new FileWriter("grid_size_experiments.txt")) {
            writer.write("GENETIC ALGORITHM EXPERIMENTS - MULTIPLE GRID SIZES\n");
            writer.write("\n");
            writer.write("Parameters:\n");
            writer.write("- Population Size: Adaptive (100-150 based on grid size)\n");
            writer.write("- Number of Runs per Grid Size: Adaptive (10-15 based on grid size)\n");
            writer.write("- Max Generations: 3000 (fixed for all grid sizes)\n");
            writer.write("- Retry Logic: If goal not reached, retry up to 5 times with increased parameters\n");
            writer.write("- Chromosome Length: Manhattan Distance × 5-6 (adaptive)\n");
            writer.write("- Fitness: Three elements (Steps, Goal Status, Waste Steps)\n");
            writer.write("- Total Execution Time: " + String.format("%.2f", totalTimeSeconds) + " seconds (" + 
                         String.format("%.2f", totalTimeMinutes) + " minutes)\n\n");
            
            writer.write("RESULTS TABLE\n");
            writer.write("\n");
            
            // Excel-like table with borders
            int[] columnWidths = {12, 14, 20, 15, 12, 22, 12, 14, 14};
            String[] headers = tableData.get(0);
            
            // Top border
            writer.write("┌");
            for (int i = 0; i < columnWidths.length; i++) {
                writer.write("─".repeat(columnWidths[i]));
                if (i < columnWidths.length - 1) writer.write("┬");
            }
            writer.write("┐\n");
            
            // Header row
            writer.write("│");
            for (int i = 0; i < headers.length; i++) {
                writer.write(String.format(" %-" + (columnWidths[i] - 1) + "s│", headers[i]));
            }
            writer.write("\n");
            
            // Header separator
            writer.write("├");
            for (int i = 0; i < columnWidths.length; i++) {
                writer.write("─".repeat(columnWidths[i]));
                if (i < columnWidths.length - 1) writer.write("┼");
            }
            writer.write("┤\n");
            
            // Data rows
            for (int row = 1; row < tableData.size(); row++) {
                String[] rowData = tableData.get(row);
                writer.write("│");
                for (int i = 0; i < rowData.length; i++) {
                    writer.write(String.format(" %-" + (columnWidths[i] - 1) + "s│", rowData[i]));
                }
                writer.write("\n");
                
                // Bottom border for last row
                if (row == tableData.size() - 1) {
                    writer.write("└");
                    for (int i = 0; i < columnWidths.length; i++) {
                        writer.write("─".repeat(columnWidths[i]));
                        if (i < columnWidths.length - 1) writer.write("┴");
                    }
                    writer.write("┘\n");
                }
            }
            
            List<String> nonOptimalGrids = new ArrayList<>();
            List<String> optimalGrids = new ArrayList<>();
            List<String> unreachedGrids = new ArrayList<>();
            
            for (ExperimentResult result : results) {
                if (result.unreached) {
                    unreachedGrids.add(result.gridSize + "×" + result.gridSize);
                } else if (result.optimalFound) {
                    optimalGrids.add(result.gridSize + "×" + result.gridSize + 
                                     " (Found at generation " + result.generationReached + ")");
                } else if (result.bestStepsFound != -1) {
                    nonOptimalGrids.add(result.gridSize + "×" + result.gridSize + " (Found: " + result.bestStepsFound + 
                                       " steps, Optimal: " + result.optimalSteps + " steps, Efficiency: " + 
                                       String.format("%.1f%%", result.efficiency) + ")");
                }
            }
            
            if (!unreachedGrids.isEmpty()) {
                writer.write("GRID SIZES WHERE GOAL WAS UNREACHED:\n");
                for (String gridInfo : unreachedGrids) {
                    writer.write("  • " + gridInfo + "\n");
                }
                writer.write("\n");
                writer.write("NOTE: The GA did not reach the goal after 3 attempts with 3000 max generations each.\n");
                writer.write("      These grid sizes are too difficult for the current GA parameters.\n\n");
            }

            if (!nonOptimalGrids.isEmpty()) {
                writer.write("GRID SIZES WHERE OPTIMAL WAS NOT FOUND:\n");
                for (String gridInfo : nonOptimalGrids) {
                    writer.write("  • " + gridInfo + "\n");
                }
                writer.write("\n");
                writer.write("NOTE: The GA found valid solutions for these grids but did not find the optimal path.\n");
                writer.write("      This indicates the problem is harder for larger grids or GA parameters may need tuning.\n\n");
            }
            
            if (!optimalGrids.isEmpty()) {
                writer.write("GRID SIZES WHERE OPTIMAL WAS FOUND:\n");
                for (String gridInfo : optimalGrids) {
                    writer.write("  • " + gridInfo + "\n");
                }
                writer.write("\n");
            }
            
            writer.write("DETAILED EXPLANATION:\n");
            writer.write("- Grid Size: Dimensions of the grid (e.g., 5×5 means 5 rows × 5 columns)\n");
            writer.write("- Optimal Steps: Manhattan distance from (0,0) to goal position (gridSize-1, gridSize-1)\n");
            writer.write("- Lowest Steps Found: Best solution found across " + numRuns + " runs (includes waste steps)\n");
            writer.write("- Optimal Found?: Whether the GA actually found the optimal solution (exactly optimal steps with 0 waste)\n");
            writer.write("- Efficiency %: Percentage showing how close to optimal (optimal/bestFound * 100, 100% = optimal)\n");
            writer.write("- Generation Reached: Generation when optimal was found (if optimal found), OR generation when best solution was found (if optimal NOT found)\n");
            writer.write("- Distance: Euclidean distance to goal for best solution (0.00 if goal reached)\n");
            writer.write("- Steps Used: Effective steps taken (excluding wasted steps)\n");
            writer.write("- Waste Steps: Steps that went out of bounds\n\n");
            
            writer.write("IMPORTANT NOTES:\n");
            writer.write("- If 'Optimal Found?' is NO, the GA found a solution but NOT the optimal one.\n");
            writer.write("- 'Generation Reached' shows when optimal was found (if YES) OR when the best solution was found (if NO).\n");
            writer.write("- If 'Generation Reached' shows 'UNREACHED', the goal was not reached after 3 attempts with 3000 max generations each.\n");
            writer.write("- Efficiency % shows how close the best solution is to optimal (100% = optimal, lower = farther from optimal).\n");
            writer.write("- If no solution reached the goal at all, values are marked as 'N/A'.\n");
            
        } catch (IOException e) {
            System.err.println("Error writing to file: " + e.getMessage());
        }
        
        // Write CSV file for Excel import
        try (FileWriter csvWriter = new FileWriter("grid_size_experiments.csv")) {
            // Write CSV header
            csvWriter.write("Grid Size,Optimal Steps,Lowest Steps Found,Optimal Found,Efficiency %,Generation Reached,Distance,Steps Used,Waste Steps\n");
            
            // Write CSV data rows
            for (int row = 1; row < tableData.size(); row++) {
                String[] rowData = tableData.get(row);
                for (int i = 0; i < rowData.length; i++) {
                    // Handle values with commas or special characters
                    String value = rowData[i];
                    if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                        value = "\"" + value.replace("\"", "\"\"") + "\"";
                    }
                    csvWriter.write(value);
                    if (i < rowData.length - 1) {
                        csvWriter.write(",");
                    }
                }
                csvWriter.write("\n");
            }
            
        } catch (IOException e) {
            System.err.println("Error writing CSV file: " + e.getMessage());
        }
        
        try {
            generateEfficiencyChart(results, "grid_size_efficiency.png");
            System.out.println("Efficiency chart saved to grid_size_efficiency.png");
        } catch (IOException e) {
            System.err.println("Error generating efficiency chart: " + e.getMessage());
        }
        
        System.out.println("\n" + "=".repeat(80));
        System.out.println("Genetic Algorithm Experiments Completed!");
        System.out.println("Total Execution Time: " + String.format("%.2f", totalTimeSeconds) + " seconds (" + 
                         String.format("%.2f", totalTimeMinutes) + " minutes)");
        System.out.println("Results saved to:");
        System.out.println("  - grid_size_experiments.txt (formatted table)");
        System.out.println("  - grid_size_experiments.csv (Excel-compatible)");
        System.out.println("=".repeat(80));
    }
}

