package restaurant;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public final class Waiter implements Runnable {
    private static final Dish[] MENU = Dish.values();
    private static final int MAX_DISHES_PER_ORDER = 3;

    private final BlockingQueue<Order> orders;
    private final CountDownLatch intakeClosed;
    private final AtomicInteger nextOrderId;
    private final AtomicInteger acceptedOrders;
    private final int minIntervalMs;
    private final int maxIntervalMs;

    public Waiter(BlockingQueue<Order> orders, CountDownLatch intakeClosed,
                  AtomicInteger nextOrderId, AtomicInteger acceptedOrders,
                  int minIntervalMs, int maxIntervalMs) {
        if (minIntervalMs < 0 || maxIntervalMs < minIntervalMs) {
            throw new IllegalArgumentException("Invalid order interval");
        }
        this.orders = orders;
        this.intakeClosed = intakeClosed;
        this.nextOrderId = nextOrderId;
        this.acceptedOrders = acceptedOrders;
        this.minIntervalMs = minIntervalMs;
        this.maxIntervalMs = maxIntervalMs;
    }

    @Override
    public void run() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        String waiter = Thread.currentThread().getName();
        try {
            while (!intakeClosed.await(
                    random.nextLong(minIntervalMs, (long) maxIntervalMs + 1),
                    TimeUnit.MILLISECONDS)) {
                int dishCount = random.nextInt(1, MAX_DISHES_PER_ORDER + 1);
                List<Dish> dishes = new ArrayList<>(dishCount);
                for (int i = 0; i < dishCount; i++) {
                    dishes.add(MENU[random.nextInt(MENU.length)]);
                }

                int orderId = nextOrderId.getAndIncrement();
                String dishNames = dishes.stream()
                        .map(Dish::getDisplayName)
                        .collect(Collectors.joining(", "));
                int freeSlots = orders.remainingCapacity();
                String queueStatus = freeSlots == 0 ? "Очередь заполнена" : "Свободных мест: " + freeSlots;
                RestaurantLog.event("%s оформил заказ №%d | %s | %s", waiter, orderId, dishNames, queueStatus);
                Order order = new Order(orderId, dishes, System.nanoTime());
                orders.put(order);
                acceptedOrders.incrementAndGet();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
