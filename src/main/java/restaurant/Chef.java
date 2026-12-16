package restaurant;

import java.util.concurrent.BlockingQueue;

public class Chef implements Runnable {
    private final int id;
    private final BlockingQueue<Order> queue;
    private final KitchenEquipment kitchen;
    private final Statistics statistics;

    public Chef(int id, BlockingQueue<Order> queue, KitchenEquipment kitchen, Statistics statistics) {
        this.id = id;
        this.queue = queue;
        this.kitchen = kitchen;
        this.statistics = statistics;
    }

    @Override
    public void run() {
        try {
            while (true) {
                Order order = queue.take();
                if (order.isPoisonPill()) {
                    return;
                }
                prepare(order);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void prepare(Order order) throws InterruptedException {
        RestaurantLog.event("Повар %d получил заказ №%d", id, order.getId());
        long waiting = 0;
        long cooking = 0;
        boolean firstDish = true;
        for (Dish dish : order.getDishes()) {
            KitchenEquipment.CookingTime time = kitchen.cook(id, order.getId(), dish);
            if (firstDish) {
                waiting = time.startNanos() - order.getAcceptedAtNanos();
                firstDish = false;
            }
            cooking += time.durationNanos();
        }
        statistics.recordCompleted(id, waiting, cooking);
        RestaurantLog.event("Повар %d выполнил заказ №%d", id, order.getId());
    }
}
