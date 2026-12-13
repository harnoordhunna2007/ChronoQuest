/** 08-12-2026: Independent countdown thread for the timed story level. */
/** Runs the game countdown independently from the main game/input thread. */
public class GameTimer implements Runnable {
    private final long deadline;
    private volatile boolean running = true;
    private volatile boolean timeUp = false;

    public GameTimer(long deadline) {
        this.deadline = deadline;
    }

    @Override
    public void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            if (System.currentTimeMillis() >= deadline) {
                timeUp = true;
                System.out.println("\n[TIMER THREAD] TIME UP! The mystery remains unsolved.");
                break;
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public boolean isTimeUp() {
        return timeUp || System.currentTimeMillis() >= deadline;
    }

    public void stopTimer() {
        running = false;
    }
}
