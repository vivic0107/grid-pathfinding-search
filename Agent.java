import java.util.ArrayList;

public class Agent {
    private int x;
    private int y;
    private ArrayList<String> history;
    private ArrayList<String> movementHistory;
    
    public Agent(int startX, int startY) {
        this.x = startX;
        this.y = startY;
        this.history = new ArrayList<>();
        this.movementHistory = new ArrayList<>();
        // Record initial position
        this.history.add("(" + x + "," + y + ")");
    }
    
    public void move(int newX, int newY) {
        this.x = newX;
        this.y = newY;
        // Record new position in history
        this.history.add("(" + x + "," + y + ")");
    }

    public void move(int newX, int newY, char direction) {
        this.x = newX;
        this.y = newY;
        this.history.add("(" + x + "," + y + ")");
        this.movementHistory.add(direction + " -> (" + x + "," + y + ")");
    }
    
    public int getX() {
        return x;
    }
    
    public int getY() {
        return y;
    }
    
    public ArrayList<String> getHistory() {
        return history;
    }
    
    public ArrayList<String> getMovementHistory() {
        return movementHistory;
    }
    
    public void printHistory() {
        System.out.println("Agent position history:");
        for (int i = 0; i < history.size(); i++) {
            System.out.println("Step " + i + ": " + history.get(i));
        }
    }

    public void printMovementHistory() {
        System.out.println("Agent movement history (direction -> position):");
        for (int i = 0; i < movementHistory.size(); i++) {
            System.out.println("Step " + (i + 1) + ": " + movementHistory.get(i));
        }
    }
}
