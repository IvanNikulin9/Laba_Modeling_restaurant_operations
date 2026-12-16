package restaurant;

import java.util.Locale;

public class Statistics {
    private final long[] busyNanos;
    private int completed;
    private long totalWaitNanos;
    private long maxWaitNanos;

    public Statistics(int chefCount) {
        if (chefCount <= 0) {
            throw new IllegalArgumentException("Нужен хотя бы один повар");
        }
        busyNanos = new long[chefCount];
    }

    public synchronized void recordCompleted(int chefId, long waitNanos, long cookingNanos) {
        busyNanos[chefId - 1] += cookingNanos;
        completed++;
        totalWaitNanos += waitNanos;
        maxWaitNanos = Math.max(maxWaitNanos, waitNanos);
    }

    public synchronized int getCompleted() {
        return completed;
    }

    public synchronized double getAverageWaitMs() {
        return completed == 0 ? 0 : totalWaitNanos / 1_000_000.0 / completed;
    }

    public synchronized double getMaxWaitMs() {
        return maxWaitNanos / 1_000_000.0;
    }

    public synchronized double getLoadPercent(int chefId, long elapsedNanos) {
        return elapsedNanos <= 0 ? 0 : 100.0 * busyNanos[chefId - 1] / elapsedNanos;
    }

    public synchronized void printReport(int accepted, long elapsedNanos) {
        System.out.printf("%nПринято заказов: %d, выполнено: %d%n", accepted, completed);
        System.out.printf(Locale.ROOT, "Ожидание до начала готовки: среднее %.2f мс, максимум %.2f мс%n",
                getAverageWaitMs(), getMaxWaitMs());
        for (int id = 1; id <= busyNanos.length; id++) {
            System.out.printf(Locale.ROOT, "Загрузка повара %d: %.2f%%%n", id, getLoadPercent(id, elapsedNanos));
        }
        System.out.println(accepted == completed
                ? "Все принятые заказы выполнены."
                : "Ошибка: число выполненных заказов не совпадает с числом принятых.");
    }
}
