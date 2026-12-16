package restaurant;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            System.out.println("Настройки ресторана (Enter — значение в скобках)");
            Parameters parameters = readParameters(input, System.out);
            System.out.printf("%nОфициантов: %d | Поваров: %d | Плит: %d | Духовок: %d%n",
                    parameters.waiterCount(), parameters.chefCount(), parameters.stoves(), parameters.ovens());
            System.out.printf("Мест в очереди: %d | Приём заказов: %d с | Интервал: %d–%d мс%n%n",
                    parameters.queueCapacity(), parameters.openSeconds(),
                    parameters.minIntervalMs(), parameters.maxIntervalMs());
            Statistics stats = new Statistics(parameters.chefCount());
            KitchenEquipment kitchen = new KitchenEquipment(Map.of(
                    EquipmentType.STOVE, parameters.stoves(),
                    EquipmentType.OVEN, parameters.ovens()
            ));

            RunResult result = run(parameters, orders -> {
                List<Chef> chefs = new ArrayList<>();
                for (int id = 1; id <= parameters.chefCount(); id++) {
                    chefs.add(new Chef(id, orders, kitchen, stats));
                }
                return chefs;
            });

            stats.printReport(result.acceptedOrders(), result.elapsedNanos());
        } catch (NoSuchElementException endOfInput) {
            System.out.println("Ввод завершён. Симуляция отменена.");
        }
    }

    static Parameters readParameters(Scanner input, PrintStream output) {
        int waiters = readInt(input, output, "Количество официантов", 3, 1);
        int chefs = readInt(input, output, "Количество поваров", 2, 1);
        int queueCapacity = readInt(input, output, "Вместимость очереди", 2, 1);
        int openSeconds = readInt(input, output, "Время приёма заказов, с", 5, 1);
        int minIntervalMs = readInt(input, output, "Минимальный интервал между заказами, мс", 150, 0);
        int maxIntervalMs = readInt(input, output, "Максимальный интервал между заказами, мс",
                Math.max(350, minIntervalMs), minIntervalMs);
        int stoves = readInt(input, output, "Количество плит", 1, 1);
        int ovens = readInt(input, output, "Количество духовок", 1, 1);
        return new Parameters(waiters, chefs, queueCapacity, openSeconds,
                minIntervalMs, maxIntervalMs, stoves, ovens);
    }

    private static int readInt(Scanner input, PrintStream output, String label, int defaultValue, int minimum) {
        while (true) {
            output.printf("%s [%d]: ", label, defaultValue);
            output.flush();
            String value = input.nextLine().strip();
            if (value.isEmpty()) {
                return defaultValue;
            }
            try {
                int number = Integer.parseInt(value);
                if (number >= minimum) {
                    return number;
                }
            } catch (NumberFormatException invalidNumber) {
                // Повторяем ввод с тем же ограничением.
            }
            output.printf("Введите целое число не меньше %d.%n", minimum);
        }
    }

    static RunResult run(Parameters parameters,
                         Function<BlockingQueue<Order>, List<? extends Runnable>> createChefs) {
        BlockingQueue<Order> orders = new ArrayBlockingQueue<>(parameters.queueCapacity());
        List<? extends Runnable> chefs = createChefs.apply(orders);
        if (chefs.size() != parameters.chefCount()) {
            throw new IllegalArgumentException("Количество задач поваров должно совпадать с настройками");
        }

        CountDownLatch intakeClosed = new CountDownLatch(1);
        AtomicInteger nextOrderId = new AtomicInteger(1);
        AtomicInteger acceptedOrders = new AtomicInteger();
        List<Thread> chefThreads = new ArrayList<>();
        for (Runnable chef : chefs) {
            chefThreads.add(new Thread(chef, "chef-" + (chefThreads.size() + 1)));
        }
        List<Thread> waiterThreads = new ArrayList<>();
        for (int i = 1; i <= parameters.waiterCount(); i++) {
            Waiter waiter = new Waiter(orders, intakeClosed, nextOrderId, acceptedOrders,
                    parameters.minIntervalMs(), parameters.maxIntervalMs());
            waiterThreads.add(new Thread(waiter, "Официант " + i));
        }

        RestaurantLog.open();
        long startedAtNanos = System.nanoTime();
        chefThreads.forEach(Thread::start);
        waiterThreads.forEach(Thread::start);

        boolean interrupted = false;
        try {
            TimeUnit.SECONDS.sleep(parameters.openSeconds());
        } catch (InterruptedException closeEarly) {
            interrupted = true;
        }

        intakeClosed.countDown();
        RestaurantLog.event("Приём заказов закрыт. Завершаем начатые заказы.");
        for (Thread waiter : waiterThreads) {
            interrupted |= finish(waiter::join);
        }
        RestaurantLog.event("Официанты завершили работу. Передано на кухню: %d", acceptedOrders.get());
        for (int i = 0; i < chefThreads.size(); i++) {
            interrupted |= finish(() -> orders.put(Order.poisonPill()));
        }
        for (Thread chef : chefThreads) {
            interrupted |= finish(chef::join);
        }

        RunResult result = new RunResult(acceptedOrders.get(), System.nanoTime() - startedAtNanos);
        RestaurantLog.event("Ресторан закрыт");
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
        return result;
    }

    private static boolean finish(InterruptibleAction action) {
        boolean interrupted = false;
        while (true) {
            try {
                action.run();
                return interrupted;
            } catch (InterruptedException retry) {
                interrupted = true;
            }
        }
    }

    @FunctionalInterface
    private interface InterruptibleAction {
        void run() throws InterruptedException;
    }

    record Parameters(int waiterCount, int chefCount, int queueCapacity, int openSeconds,
                      int minIntervalMs, int maxIntervalMs, int stoves, int ovens) {
    }

    record RunResult(int acceptedOrders, long elapsedNanos) {
    }
}
