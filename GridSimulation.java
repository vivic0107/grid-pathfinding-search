
public class GridSimulation {
    private static final int GRID_SIZE = 20;
    private char[][] grid;
    private Agent agent;
    
    public GridSimulation() {
        // Initialize 20x20 grid
        this.grid = new char[GRID_SIZE][GRID_SIZE];
        
        // Fill grid with empty spaces
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                grid[i][j] = '.';
            }
        }
        
        // Place agent A at position (0,0) - the beginning
        this.agent = new Agent(0, 0);
        grid[0][0] = 'A';
        
        // Place goal G at position (19,19) - the ending
        grid[19][19] = 'G';
    }
    
    public void moveAgent(int newX, int newY) {
        // Clear current position
        grid[agent.getY()][agent.getX()] = '.';
        
        // Move agent to new position
        agent.move(newX, newY);
        
        // Mark new position (time is t)
        grid[newY][newX] = 'A';
    }
    
    public void printGrid() {
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                System.out.print(grid[i][j] + " ");
            }
            System.out.println();
        }
        System.out.println();
    }
    
    public void printAgentHistory() {
        agent.printHistory();
    }
    
    // Generate 100 random moves; if a move would go out of bounds, stay in place (waste move)
    public void move() {
        int steps = 20;
        for (int t = 0; t < steps; t++) {
            int currentX = agent.getX();
            int currentY = agent.getY();

            // Randomly choose one of four directions: L, R, U, D
            char[] directions = {'L', 'R', 'U', 'D'};
            int randomIndex = (int)(Math.random() * 4);
            char direction = directions[randomIndex];

            int candidateX = currentX;
            int candidateY = currentY;

            // Calculate candidate position based on random direction
            switch (direction) {
                case 'L': // Left
                    candidateX = currentX - 1;
                    break;
                case 'R': // Right
                    candidateX = currentX + 1;
                    break;
                case 'U': // Up
                    candidateY = currentY - 1;
                    break;
                case 'D': // Down
                    candidateY = currentY + 1;
                    break;
            }

            // boundary check: if outside grid, waste move (stay in place)
            boolean outOfBounds = candidateX < 0 || candidateX >= GRID_SIZE || candidateY < 0 || candidateY >= GRID_SIZE;
            int nextX = outOfBounds ? currentX : candidateX;
            int nextY = outOfBounds ? currentY : candidateY;

            // do not erase goal cell if currently on it
            if (grid[currentY][currentX] != 'G') {
                grid[currentY][currentX] = '.';
            }

            // record movement with direction; if wasted, still record the attempted direction
            agent.move(nextX, nextY, direction);

            // mark new position unless it's the goal
            if (grid[nextY][nextX] != 'G') {
                grid[nextY][nextX] = 'A';
            }

            // print grid after each move
            System.out.println("After step " + (t + 1) + " (" + direction + "):");
            printGrid();
        }
    }
    
    public static void main(String[] args) {
        System.out.println("Starting Genetic Algorithm for Maze Navigation...");
        System.out.println("Population: 200 individuals");
        System.out.println("Chromosome Length: 400 steps");
        System.out.println("Generations: 200");
        System.out.println("Goal: Reach position (19,19)");
        System.out.println("Writing results to genetic_algorithm_results.txt...\n");
        
        GeneticAlgorithm ga = new GeneticAlgorithm();
        ga.runEvolution();
        
        System.out.println("\nGenetic Algorithm completed!");
        System.out.println("Check genetic_algorithm_results.txt for detailed results.");
    }
}
