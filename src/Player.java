/** 08-12-2026: Player model with encapsulated statistics, synchronized updates and Comparable sorting. */
import java.util.*;

/** Represents a ChronoQuest detective and their current game statistics. */
public class Player implements Comparable<Player> {
    private final String name;
    private int points, solved, attempts, roomsCleared;
    private final List<String> events = new ArrayList<>();

    public Player(String name) { this.name = name; }
    public String getName() { return name; }
    public synchronized int getPoints() { return points; }
    public synchronized int getSolved() { return solved; }
    public synchronized int getAttempts() { return attempts; }
    public synchronized int getRoomsCleared() { return roomsCleared; }

    public synchronized void addPoints(int value) { points += value; }
    public synchronized void solved() { solved++; recordEventLocked("Challenge solved"); }
    public synchronized void attempted() { attempts++; recordEventLocked("Challenge attempted"); }
    public synchronized void clearRoom() { roomsCleared++; recordEventLocked("Room cleared"); }

    /** A synchronized block protects the shared event list independently of score updates. */
    public void recordEvent(String event) {
        synchronized (events) {
            events.add(event);
        }
    }

    public List<String> getEvents() {
        synchronized (events) { return new ArrayList<>(events); }
    }

    private void recordEventLocked(String event) {
        synchronized (events) { events.add(event); }
    }

    @Override
    public int compareTo(Player other) {
        return Integer.compare(other.getPoints(), this.getPoints());
    }

    public synchronized void reset() {
        points = 0; solved = 0; attempts = 0; roomsCleared = 0;
        synchronized (events) { events.clear(); }
    }

    public synchronized void restore(int points, int solved, int attempts, int roomsCleared) {
        this.points = points;
        this.solved = solved;
        this.attempts = attempts;
        this.roomsCleared = roomsCleared;
    }
}