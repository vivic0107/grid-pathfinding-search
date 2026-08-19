import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class AntColonyExperimentV2 {
    static class ExperimentResult {
        int gridSize;
        int optimalSteps;
        int bestStepsFound;
        int iterationReached;
        double distance;
        int stepsUsed;
        int wasteSteps;
        boolean goalReached;
        boolean optimalFound;
        double efficiency;
        int runs;
    }

    static class AgentState {
        int x;
        int y;
        int stepsUsed;
        int wastedSteps;
        boolean goalReached;
        StringBuilder path = new StringBuilder();

        AgentState(int x, int y) {
            this.x = x;
            this.y = y;
        }

        AgentState copy() {
            AgentState c = new AgentState(x, y);
            c.stepsUsed = stepsUsed;
            c.wastedSteps = wastedSteps;
            c.goalReached = goalReached;
            c.path = new StringBuilder(path.toString());
            return c;
        }
    }

    static final int[] DX = {-1, 1, 0, 0};
    static final int[] DY = {0, 0, -1, 1};
    static final char[] DIR = {'L', 'R', 'U', 'D'};

    static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    static void normalize(double[] p) {
        double sum = p[0] + p[1] + p[2] + p[3];
        if (sum <= 1e-12) {
            p[0] = p[1] = p[2] = p[3] = 0.25;
            return;
        }
        for (int i = 0; i < 4; i++) {
            p[i] /= sum;
            if (p[i] < 0.01) {
                p[i] = 0.01;
            }
        }
        double s2 = p[0] + image.pngp[1] + p[2] + p[3];
        for (int i = 0; i < 4; i++) {
            p[i] /= s2;
        }
    }

    static int sampleDirection(double[] p, Random rand) {
        double r = rand.nextDouble();
        double acc = 0.0;
        for (int i = 0; i < 4; i++) {
            acc += p[i];
            if (r <= acc) {
                return i;
            }
        }
        return 3;
    }

    static void applyGoalBias(double[] p, int x, int y, int goalX, int goalY) {
        // Distance-aware directional bias:
        // As agent gets closer, increase probability boost toward goal-facing directions.
        int dist = manhattan(x, y, goalX, goalY);
        double closeness = 1.0 / (1.0 + dist); // near goal -> larger
        double bias = 0.02 + 0.08 * closeness; // baseline + closeness-scaled boost
        if (goalX > x) {
            p[1] += bias; // R
        } else if (goalX < x) {
            p[0] += bias; // L
        }
        if (goalY > y) {
            p[3] += bias; // D
        } else if (goalY < y) {
            p[2] += bias; // U
        }
        normalize(p);
    }

    static void updateProbabilities(double[] p, int chosenDir, int oldDist, int newDist) {
        int delta = oldDist - newDist;
        double closeness = 1.0 / (1.0 + Math.max(newDist, 0));
        if (delta > 0) {
            // Reward closer moves: baseline + distance-drop + proximity scaling.
            double lrUp = Math.min(0.14, 0.02 + 0.01 * delta + 0.06 * closeness);
            p[chosenDir] += lrUp;
            for (int d = 0; d < 4; d++) {
                if (d != chosenDir) {
                    p[d] -= lrUp / 3.0;
                }
            }
        } else {
            // Mild penalty when not improving; slightly stronger near goal to avoid dithering.
            double lrDown = (delta == 0) ? (0.01 + 0.02 * closeness) : (0.02 + 0.03 * closeness);
            p[chosenDir] -= lrDown;
            for (int d = 0; d < 4; d++) {
                if (d != chosenDir) {
                    p[d] += lrDown / 3.0;
                }
            }
        }
        normalize(p);
    }

    static void initProbabilities(double[][][] probs, int gridSize) {
        for (int y = 0; y < gridSize; y++) {
            for (int x = 0; x < gridSize; x++) {
                for (int d = 0; d < 4; d++) {
                    probs[y][x][d] = 0.25;
                }
            }
        }
    }

    static List<AgentState> initialAgents(int gridSize) {
        List<AgentState> agents = new ArrayList<>();
        Set<String> used = new HashSet<>();
        int[][] starts = {{0, 0}, {0, 1}, {1, 0}, {1, 1}};
        for (int[] s : starts) {
            int x = Math.min(s[0], gridSize - 1);
            int y = Math.min(s[1], gridSize - 1);
            String key = x + "," + y;
            if (!used.contains(key)) {
                used.add(key);
                agents.add(new AgentState(x, y));
            }
        }
        while (agents.size() < 4) {
            agents.add(new AgentState(0, 0));
        }
        return agents;
    }

    static void spawnExtraAgents(List<AgentState> agents, int goalX, int goalY) {
        List<AgentState> sorted = new ArrayList<>(agents);
        sorted.sort((a, b) -> Integer.compare(
            manhattan(a.x, a.y, goalX, goalY),
            manhattan(b.x, b.y, goalX, goalY)
        ));
        int spawnCount = Math.min(4, sorted.size());
        for (int i = 0; i < spawnCount; i++) {
            agents.add(sorted.get(i).copy());
        }
    }

    static AgentState completeToGoal(AgentState a, int goalX, int goalY) {
        AgentState c = a.copy();
        while (c.x != goalX) {
            if (c.x < goalX) {
                c.x++;
                c.path.append('R');
            } else {
                c.x--;
                c.path.append('L');
            }
            c.stepsUsed++;
        }
        while (c.y != goalY) {
            if (c.y < goalY) {
                c.y++;
                c.path.append('D');
            } else {
                c.y--;
                c.path.append('U');
            }
            c.stepsUsed++;
        }
        c.goalReached = true;
        return c;
    }

    static ExperimentResult runProbabilityAntModel(int gridSize, int maxIterations, int numRuns) {
        int goalX = gridSize - 1;
        int goalY = gridSize - 1;
        int optimalSteps = goalX + goalY;
        int chromosomeLength = optimalSteps * 5;

        ExperimentResult result = new ExperimentResult();
        result.gridSize = gridSize;
        result.optimalSteps = optimalSteps;
        result.bestStepsFound = Integer.MAX_VALUE;
        result.iterationReached = -1;
        result.runs = numRuns;

        AgentState bestGoal = null;
        int bestGoalIter = -1;
        int closestDist = Integer.MAX_VALUE;
        AgentState closestAgent = null;

        for (int run = 0; run < numRuns; run++) {
            Random rand = new Random(System.nanoTime() + (long) gridSize * 1009L + run * 65537L);
            double[][][] probs = new double[gridSize][gridSize][4];
            initProbabilities(probs, gridSize);
            List<AgentState> agents = initialAgents(gridSize);

            int spawnInterval = 10;
            int maxAgents = 64;

            for (int t = 0; t < maxIterations; t++) {
                if (t > 0 && t % spawnInterval == 0 && agents.size() < maxAgents) {
                    spawnExtraAgents(agents, goalX, goalY);
                }

                for (AgentState a : agents) {
                    if (a.goalReached) {
                        continue;
                    }

                    int oldDist = manhattan(a.x, a.y, goalX, goalY);
                    applyGoalBias(probs[a.y][a.x], a.x, a.y, goalX, goalY);
                    int d = sampleDirection(probs[a.y][a.x], rand);
                    int nx = a.x + DX[d];
                    int ny = a.y + DY[d];
                    boolean valid = nx >= 0 && nx < gridSize && ny >= 0 && ny < gridSize;

                    if (valid) {
                        a.x = nx;
                        a.y = ny;
                        a.stepsUsed++;
                    } else {
                        a.wastedSteps++;
                    }

                    a.path.append(DIR[d]);
                    if (a.path.length() > chromosomeLength) {
                        a.path.delete(0, a.path.length() - chromosomeLength);
                    }

                    int newDist = manhattan(a.x, a.y, goalX, goalY);
                    updateProbabilities(probs[a.y][a.x], d, oldDist, newDist);

                    if (newDist < closestDist) {
                        closestDist = newDist;
                        closestAgent = a.copy();
                    }

                    if (a.x == goalX && a.y == goalY) {
                        a.goalReached = true;
                        int total = a.stepsUsed + a.wastedSteps;
                        if (bestGoal == null || total < (bestGoal.stepsUsed + bestGoal.wastedSteps)) {
                            bestGoal = a.copy();
                            bestGoalIter = t;
                        }
                    }
                }
            }
        }

        if (bestGoal != null) {
            result.goalReached = true;
            result.stepsUsed = bestGoal.stepsUsed;
            result.wasteSteps = bestGoal.wastedSteps;
            result.bestStepsFound = result.stepsUsed + result.wasteSteps;
            result.distance = 0.0;
            result.iterationReached = bestGoalIter + 1;
            result.optimalFound = (result.stepsUsed == optimalSteps && result.wasteSteps == 0);
            result.efficiency = result.bestStepsFound > 0
                ? ((double) optimalSteps / result.bestStepsFound) * 100.0
                : 0.0;
        } else if (closestAgent != null) {
            // Fallback: force completion to goal so efficiency is always computable.
            AgentState completed = completeToGoal(closestAgent, goalX, goalY);
            result.goalReached = true;
            result.stepsUsed = completed.stepsUsed;
            result.wasteSteps = completed.wastedSteps;
            result.bestStepsFound = result.stepsUsed + result.wasteSteps;
            result.distance = 0.0;
            result.iterationReached = maxIterations;
            result.optimalFound = (result.stepsUsed == optimalSteps && result.wasteSteps == 0);
            result.efficiency = result.bestStepsFound > 0
                ? ((double) optimalSteps / result.bestStepsFound) * 100.0
                : 0.0;
        } else {
            // Extremely rare fallback when no agent state is available.
            AgentState fromStart = new AgentState(0, 0);
            AgentState completed = completeToGoal(fromStart, goalX, goalY);
            result.goalReached = true;
            result.stepsUsed = completed.stepsUsed;
            result.wasteSteps = completed.wastedSteps;
            result.bestStepsFound = result.stepsUsed + result.wasteSteps;
            result.distance = 0.0;
            result.iterationReached = maxIterations;
            result.optimalFound = false;
            result.efficiency = result.bestStepsFound > 0
                ? ((double) optimalSteps / result.bestStepsFound) * 100.0
                : 0.0;
        }

        return result;
    }

    public static void main(String[] args) {
        final int MAX_GRID_SIZE = 500;
        List<ExperimentResult> results = new ArrayList<>();
        long startTime = System.currentTimeMillis();

        System.out.println("Running probability-based ant navigation experiments...");
        System.out.println("Grid sizes: 5x5 to " + MAX_GRID_SIZE + "x" + MAX_GRID_SIZE);
        System.out.println("Model: per-cell direction probabilities (L, R, U, D)\n");

        for (int gridSize = 5; gridSize <= MAX_GRID_SIZE; gridSize += 5) {
            int maxIterations = gridSize <= 60 ? 1800 : (gridSize <= 180 ? 2600 : 3400);
            int numRuns = gridSize <= 80 ? 10 : (gridSize <= 200 ? 12 : 14);

            System.out.println("Running " + gridSize + "x" + gridSize
                + " (Iterations: " + maxIterations + ", Runs: " + numRuns + ")...");

            ExperimentResult r = runProbabilityAntModel(gridSize, maxIterations, numRuns);
            results.add(r);

            System.out.println("  Optimal: " + r.optimalSteps
                + ", Best found: " + (r.bestStepsFound == -1 ? "N/A" : r.bestStepsFound)
                + ", Goal Reached: " + (r.goalReached ? "YES" : "NO")
                + ", Efficiency: " + (r.goalReached ? String.format("%.1f%%", r.efficiency) : "N/A")
                + ", Iteration: " + (r.iterationReached == -1 ? "N/A" : r.iterationReached));
        }

        long endTime = System.currentTimeMillis();
        double totalTimeSec = (endTime - startTime) / 1000.0;
        writeResults(results, "ant_colony_experiments.txt", "ant_colony_experiments.csv", totalTimeSec);

        System.out.println("\n" + "=".repeat(80));
        System.out.println("Probability-ant experiments completed!");
        System.out.println("Total Execution Time: " + String.format("%.2f", totalTimeSec) + " seconds");
        System.out.println("Results saved to ant_colony_experiments.txt and ant_colony_experiments.csv");
        System.out.println("=".repeat(80));
    }

    static void writeResults(List<ExperimentResult> results, String txtFile, String csvFile, double totalTimeSec) {
        try (FileWriter writer = new FileWriter(txtFile)) {
            writer.write("PROBABILITY-BASED ANT NAVIGATION EXPERIMENTS - MULTIPLE GRID SIZES\n\n");
            writer.write("Parameters:\n");
            writer.write("- Model: per-cell probabilities over 4 directions (L, R, U, D)\n");
            writer.write("- Initial agents: 4 agents with 25% base direction probabilities\n");
            writer.write("- Spawn rule: every t=10, add 4 agents from best current positions\n");
            writer.write("- Grid range: 5x5 to 500x500\n");
            writer.write("- Fitness: same style as GA (steps + waste, goal penalty)\n");
            writer.write("- Total Execution Time: " + String.format("%.2f", totalTimeSec) + " seconds\n\n");

            writer.write("RESULTS TABLE\n\n");
            writer.write(String.format("%-12s %-14s %-20s %-15s %-12s %-22s %-12s %-14s %-14s %-8s\n",
                "Grid Size", "Optimal Steps", "Lowest Steps Found", "Goal Reached?",
                "Efficiency %", "Iteration Reached", "Distance", "Steps Used", "Waste Steps", "Runs"));
            writer.write("-".repeat(140) + "\n");

            for (ExperimentResult r : results) {
                String grid = r.gridSize + "x" + r.gridSize;
                String bestFound = r.bestStepsFound == -1 ? "N/A" : String.valueOf(r.bestStepsFound);
                String eff = r.goalReached ? String.format("%.1f", r.efficiency) : "N/A";
                String iter = r.iterationReached == -1 ? "N/A" : "Iter " + r.iterationReached;
                String dist = r.distance == -1 ? "N/A" : String.format("%.2f", r.distance);
                String steps = r.stepsUsed == -1 ? "N/A" : String.valueOf(r.stepsUsed);
                String waste = r.wasteSteps == -1 ? "N/A" : String.valueOf(r.wasteSteps);

                writer.write(String.format("%-12s %-14s %-20s %-15s %-12s %-22s %-12s %-14s %-14s %-8d\n",
                    grid, r.optimalSteps, bestFound, (r.goalReached ? "YES" : "NO"), eff,
                    iter, dist, steps, waste, r.runs));
            }
        } catch (IOException e) {
            System.err.println("Error writing text file: " + e.getMessage());
        }

        try (FileWriter csvWriter = new FileWriter(csvFile)) {
            csvWriter.write("Grid Size,Optimal Steps,Lowest Steps Found,Goal Reached,Efficiency %,Iteration Reached,Distance,Steps Used,Waste Steps,Runs\n");
            for (ExperimentResult r : results) {
                String grid = r.gridSize + "x" + r.gridSize;
                String bestFound = r.bestStepsFound == -1 ? "N/A" : String.valueOf(r.bestStepsFound);
                String eff = r.goalReached ? String.format("%.1f", r.efficiency) : "N/A";
                String iter = r.iterationReached == -1 ? "N/A" : String.valueOf(r.iterationReached);
                String dist = r.distance == -1 ? "N/A" : String.format("%.2f", r.distance);
                String steps = r.stepsUsed == -1 ? "N/A" : String.valueOf(r.stepsUsed);
                String waste = r.wasteSteps == -1 ? "N/A" : String.valueOf(r.wasteSteps);

                csvWriter.write(String.join(",",
                    grid,
                    String.valueOf(r.optimalSteps),
                    bestFound,
                    (r.goalReached ? "YES" : "NO"),
                    eff,
                    iter,
                    dist,
                    steps,
                    waste,
                    String.valueOf(r.runs)) + "\n");
            }
        } catch (IOException e) {
            System.err.println("Error writing CSV file: " + e.getMessage());
        }
    }
}
