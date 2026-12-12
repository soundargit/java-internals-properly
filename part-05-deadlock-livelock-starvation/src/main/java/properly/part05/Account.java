package properly.part05;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/** A bank account with an id, a balance and a lock, plus Part 5's three ways to transfer. */
public final class Account {

    final long id;
    final ReentrantLock lock = new ReentrantLock();
    long balance;

    public Account(long id, long balance) {
        this.id = id;
        this.balance = balance;
    }

    public long balance() {
        synchronized (this) {
            return balance;
        }
    }

    static void move(Account from, Account to, long amount) {
        from.balance -= amount;
        to.balance += amount;
    }

    /** The deadlock: lock "from", then "to". Two opposite transfers lock in opposite orders. */
    public static void transferNaive(Account from, Account to, long amount) {
        synchronized (from) {
            synchronized (to) {
                move(from, to, amount);
            }
        }
    }

    /** Fix 1: a global lock order. The lower id is always locked first. */
    public static void transferOrdered(Account from, Account to, long amount) {
        Account first = from.id < to.id ? from : to;
        Account second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                move(from, to, amount);
            }
        }
    }

    /**
     * Fix 2: tryLock with a timeout, bounded retries and a random pause. Without the random
     * pause, two threads can retreat and collide in lockstep: a livelock.
     */
    public static boolean transferTryLock(Account from, Account to, long amount) throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            if (from.lock.tryLock(50, TimeUnit.MILLISECONDS)) {
                try {
                    if (to.lock.tryLock(50, TimeUnit.MILLISECONDS)) {
                        try {
                            synchronized (from) {
                                synchronized (to) { // monitors only for balance() visibility, never contended for long
                                    move(from, to, amount);
                                }
                            }
                            return true;
                        } finally {
                            to.lock.unlock();
                        }
                    }
                } finally {
                    from.lock.unlock();
                }
            }
            Thread.sleep(ThreadLocalRandom.current().nextLong(1, 10));
        }
        return false;
    }
}
