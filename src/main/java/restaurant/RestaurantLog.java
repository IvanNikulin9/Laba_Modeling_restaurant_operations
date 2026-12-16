package restaurant;

import java.util.concurrent.TimeUnit;

final class RestaurantLog {
    private static long startedAtNanos = System.nanoTime();

    private RestaurantLog() {
    }

    static synchronized void open() {
        startedAtNanos = System.nanoTime();
        event("Ресторан открыт");
    }

    static synchronized void event(String format, Object... args) {
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAtNanos);
        System.out.printf("[%02d:%02d.%03d] %s%n", elapsedMs / 60_000,
                elapsedMs / 1000 % 60, elapsedMs % 1000, String.format(format, args));
    }
}
