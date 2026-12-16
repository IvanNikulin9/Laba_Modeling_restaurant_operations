package restaurant;

import java.util.Locale;

public class Statistics {
    private final long[] busyNanos;
    private final int[] ordersByChef;
    private int completed;
    private long totalWaitNanos;
    private long maxWaitNanos;

    public Statistics(int chefCount) {
        if (chefCount <= 0) {
            throw new IllegalArgumentException("Нужен хотя бы один повар");
        }
        busyNanos = new long[chefCount];
        ordersByChef = new int[chefCount];
    }

    public synchronized void recordCompleted(int chefId, long waitNanos, long cookingNanos) {
        busyNanos[chefId - 1] += cookingNanos;
        ordersByChef[chefId - 1]++;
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
        Locale ru = Locale.forLanguageTag("ru-RU");
        System.out.println("\n=== Итоги работы ресторана ===");
        System.out.printf(ru, "Продолжительность симуляции: %.2f с%n", elapsedNanos / 1_000_000_000.0);
        System.out.println("Принято заказов: " + accepted);
        System.out.println("Выполнено заказов: " + completed);
        System.out.println("Не выполнено заказов: " + Math.max(0, accepted - completed));
        System.out.printf(ru, "Среднее ожидание до начала готовки: %.3f с%n", getAverageWaitMs() / 1000);
        System.out.printf(ru, "Максимальное ожидание: %.3f с%n", getMaxWaitMs() / 1000);

        System.out.printf("%n%7s | %16s | %9s%n", "Повар №", "Готовых заказов", "Загрузка");
        System.out.println("--------+------------------+----------");
        for (int id = 1; id <= busyNanos.length; id++) {
            System.out.printf(ru, "%7d | %16d | %8.2f%%%n",
                    id, ordersByChef[id - 1], getLoadPercent(id, elapsedNanos));
        }

        System.out.println(accepted == completed
                ? "Все принятые заказы выполнены."
                : "Ошибка: число выполненных заказов не совпадает с числом принятых.");
    }
}
