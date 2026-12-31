package provimet.logic;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;

import provimet.net.Log;

/**
 * Demonstrim për mbrojtjen: pse duhet sinkronizimi. Nuk ka nevojë për server.
 * 30 thread-e kërkojnë 20 vende me katër mënyra; vetëm e para gabon.
 */
public class RaceConditionDemo {

    private static final int STUDENTS = 30;
    private static final int SEATS = 20;

    private int free = SEATS;
    private final Lock lock = new ReentrantLock();
    private final Semaphore semaphore = new Semaphore(SEATS);

    /** E gabuar: mes kontrollit dhe zbritjes hyn një thread tjetër. */
    private boolean withoutSync() {
        if (free > 0) {
            simulateDatabase();
            free--;
            return true;
        }
        return false;
    }

    private synchronized boolean withSynchronized() {
        return withoutSync();
    }

    private boolean withLock() {
        lock.lock();
        try {
            return withoutSync();
        } finally {
            lock.unlock();
        }
    }

    private boolean withSemaphore() {
        if (semaphore.tryAcquire()) {
            simulateDatabase();
            return true;
        }
        return false;
    }

    private static void simulateDatabase() {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Log.useUtf8();
        System.out.println(STUDENTS + " studentë, " + SEATS + " vende\n");
        run("Pa sinkronizim ", new RaceConditionDemo()::withoutSync);
        run("synchronized   ", new RaceConditionDemo()::withSynchronized);
        run("ReentrantLock  ", new RaceConditionDemo()::withLock);
        run("Semaphore      ", new RaceConditionDemo()::withSemaphore);
        System.out.println("\nSemaphore është më i shpejti: puna me databazën kryhet paralelisht, "
                + "ndërsa te dy të parët njëri pret tjetrin.");
    }

    private static void run(String name, BooleanSupplier register) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(STUDENTS);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        for (int i = 0; i < STUDENTS; i++) {
            executor.execute(() -> {
                try {
                    start.await();
                    if (register.getAsBoolean()) {
                        accepted.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        long begin = System.nanoTime();
        start.countDown();
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);
        long ms = (System.nanoTime() - begin) / 1_000_000;
        System.out.printf("%s pranuar: %2d  %-22s %4d ms%n", name, accepted.get(),
                accepted.get() > SEATS ? "GABIM: mbi kapacitet" : "në rregull", ms);
    }
}
