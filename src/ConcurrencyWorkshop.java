/** 08-12-2026: Thread lifecycle, synchronization, bounded producer-consumer and executor demonstrations. */
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;


public class ConcurrencyWorkshop {
    private static final class BoundedBuffer {
        private final Queue<String> queue = new ArrayDeque<>();
        private final int capacity;
        BoundedBuffer(int capacity) { this.capacity = capacity; }

        public synchronized void put(String value) throws InterruptedException {
            while (queue.size() == capacity) wait();       // guarded wait
            queue.offer(value);
            System.out.println("[Producer] added: " + value);
            notifyAll();
        }

        public synchronized String take() throws InterruptedException {
            while (queue.isEmpty()) wait();               // guarded wait
            String value = queue.poll();
            notifyAll();
            return value;
        }
    }

    private static final class SafeCounter {
        private int value;
        public void increment() {
            synchronized (this) { value++; }              // synchronized block / intrinsic lock
        }
        public synchronized int get() { return value; }   // synchronized method
    }

    public static void runDemo() {
        System.out.println("\n========== CHRONOQUEST CONCURRENCY WORKSHOP ==========");
        demonstrateRunAndStart();
        demonstrateThreadStatesAndInterrupt();
        demonstrateRaceAndSynchronization();
        demonstrateProducerConsumer();
        demonstrateExecutors();
        System.out.println("Deadlock/liveness: avoid nested locks where possible; if needed, acquire locks in one consistent order.");
        System.out.println("Daemon threads and priorities are scheduling hints; they do not guarantee execution order.");
    }

    private static void demonstrateRunAndStart() {
        Runnable task = () -> System.out.println("[Runnable] executed by " + Thread.currentThread().getName());
        System.out.println("Calling run() directly:");
        task.run(); // runs on current thread
        System.out.println("Calling start():");
        Thread worker = new Thread(task, "ChronoQuest-Started-Thread");
        worker.setPriority(Thread.NORM_PRIORITY);
        worker.start();
        try { worker.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static void demonstrateThreadStatesAndInterrupt() {
        System.out.println("\n[Thread lifecycle]");
        Thread worker = new Thread(() -> {
            try { Thread.sleep(1500); }
            catch (InterruptedException e) {
                System.out.println("Worker received interrupt while sleeping.");
                Thread.currentThread().interrupt();
            }
        }, "ChronoQuest-State-Worker");
        System.out.println("Before start: " + worker.getState()); // NEW
        worker.setDaemon(true);
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
        System.out.println("After start: " + worker.getState()); // normally RUNNABLE or TIMED_WAITING
        waitForState(worker, Thread.State.TIMED_WAITING, 300);
        System.out.println("During sleep: " + worker.getState()); // TIMED_WAITING
        worker.interrupt();
        try { worker.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        System.out.println("After join: " + worker.getState()); // TERMINATED

        AtomicBoolean keepRunning = new AtomicBoolean(true);
        Thread runnableWorker = new Thread(() -> {
            while (keepRunning.get()) Thread.yield();
        }, "ChronoQuest-Runnable-Worker");
        runnableWorker.start();
        waitForState(runnableWorker, Thread.State.RUNNABLE, 300);
        System.out.println("Active worker state: " + runnableWorker.getState()); // RUNNABLE
        keepRunning.set(false);
        try { runnableWorker.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        // WAITING via Object.wait().
        Object monitor = new Object();
        Thread waiting = new Thread(() -> {
            synchronized (monitor) {
                try { monitor.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        }, "ChronoQuest-Waiting-Worker");
        waiting.start();
        waitForState(waiting, Thread.State.WAITING, 300);
        System.out.println("Object.wait state: " + waiting.getState());
        synchronized (monitor) { monitor.notifyAll(); }
        try { waiting.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        // BLOCKED by a monitor already owned by the current thread.
        Object lock = new Object();
        Thread blocked;
        synchronized (lock) {
            blocked = new Thread(() -> { synchronized (lock) { /* acquire after main releases */ } },
                    "ChronoQuest-Blocked-Worker");
            blocked.start();
            waitForState(blocked, Thread.State.BLOCKED, 300);
            System.out.println("Monitor contention state: " + blocked.getState());
        }
        try { blocked.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        System.out.println("Daemon example: lifecycle worker was daemon; priority set to MIN_PRIORITY.");
    }

    private static void waitForState(Thread thread, Thread.State expected, long timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        while (thread.getState() != expected && System.currentTimeMillis() < end) Thread.yield();
    }

    private static void demonstrateRaceAndSynchronization() {
        System.out.println("\\n[Race condition and synchronization]");
        int[] unsafeValue = {0};
        CountDownLatch bothThreadsRead = new CountDownLatch(2);
        CountDownLatch allowBothWrites = new CountDownLatch(1);
        Runnable unsafeIncrement = () -> {
            int oldValue = unsafeValue[0]; // both threads can read the same old value
            bothThreadsRead.countDown();
            try { allowBothWrites.await(); } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); return;
            }
            unsafeValue[0] = oldValue + 1; // one update is overwritten: a deterministic race
        };
        Thread unsafeA = new Thread(unsafeIncrement, "Unsafe-Counter-A");
        Thread unsafeB = new Thread(unsafeIncrement, "Unsafe-Counter-B");
        unsafeA.start(); unsafeB.start();
        try {
            bothThreadsRead.await();
            allowBothWrites.countDown();
            unsafeA.join(); unsafeB.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("Unsynchronized two-thread result: " + unsafeValue[0] + " / expected 2 (lost update shown).");

        final int loops = 200000;
        SafeCounter safe = new SafeCounter();
        Runnable safeIncrementer = () -> {
            for (int i = 0; i < loops; i++) safe.increment();
        };
        Thread first = new Thread(safeIncrementer, "Safe-Counter-A");
        Thread second = new Thread(safeIncrementer, "Safe-Counter-B");
        first.start(); second.start();
        try { first.join(); second.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        System.out.println("Synchronized counter: " + safe.get() + " / expected " + (loops * 2));
        System.out.println("Visibility/atomicity: synchronized lock release/acquire makes completed updates visible and indivisible.");
    }

    private static void demonstrateProducerConsumer() {
        System.out.println("\n[Bounded producer-consumer using wait/notifyAll]");
        BoundedBuffer buffer = new BoundedBuffer(2);
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 4; i++) buffer.put("Clue-" + i);
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }, "ChronoQuest-Producer");
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 1; i <= 4; i++) System.out.println("[Consumer] processed: " + buffer.take());
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }, "ChronoQuest-Consumer");
        producer.setPriority(Thread.NORM_PRIORITY);
        consumer.setPriority(Thread.NORM_PRIORITY);
        consumer.start();
        producer.start();
        try { producer.join(); consumer.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static void demonstrateExecutors() {
        System.out.println("\n[ExecutorService, fixed thread pool, Callable and Future]");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<Integer>> futures = new ArrayList<>();
        try {
            for (int room = 1; room <= 4; room++) {
                final int roomNumber = room;
                futures.add(pool.submit(() -> roomNumber * 3)); // Callable<Integer>
            }
            for (Future<Integer> future : futures) System.out.println("Challenges in room (Future result): " + future.get());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            System.out.println("Background task failed: " + e.getCause());
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(2, TimeUnit.SECONDS)) pool.shutdownNow();
            } catch (InterruptedException e) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        System.out.println("[ScheduledExecutorService] short scheduled reminder:");
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        try {
            ScheduledFuture<?> reminder = scheduler.schedule(
                    () -> System.out.println("Scheduled reminder: review the four room clues."),
                    100, TimeUnit.MILLISECONDS);
            reminder.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            System.out.println("Scheduled task failed: " + e.getCause());
        } finally {
            scheduler.shutdown();
        }
    }
}
