package demoshop.support;

import java.time.Duration;
import java.time.Instant;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Asks again until the answer is right or the time is over. No fixed sleep in tests. */
public final class Wait {
    private Wait() {}

    public static <T> T until(Supplier<T> ask, Predicate<T> ready, Duration limit) {
        Instant end = Instant.now().plus(limit);
        T last = ask.get();
        while (!ready.test(last)) {
            if (Instant.now().isAfter(end)) {
                throw new AssertionError("Not ready after " + limit + ". Last answer: " + last);
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
            last = ask.get();
        }
        return last;
    }
}
