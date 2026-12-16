package restaurant;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

public class KitchenEquipment {
    private final Map<EquipmentType, Semaphore> equipment = new EnumMap<>(EquipmentType.class);

    public KitchenEquipment(Map<EquipmentType, Integer> counts) {
        counts.forEach((type, count) -> {
            if (count <= 0) {
                throw new IllegalArgumentException("Количество оборудования должно быть положительным");
            }
            equipment.put(type, new Semaphore(count, true));
        });
    }

    public record CookingTime(long startNanos, long durationNanos) {}

    public CookingTime cook(int chefId, int orderId, Dish dish) throws InterruptedException {
        EquipmentType type = dish.getEquipmentType();
        Semaphore permits = equipment.get(type);
        if (permits == null) {
            throw new IllegalArgumentException("Нет оборудования для блюда " + dish + ": " + type);
        }

        // Нулевой таймаут позволяет проверить доступность с учётом очереди поваров.
        if (!permits.tryAcquire(0, TimeUnit.NANOSECONDS)) {
            System.out.printf("Повар %d, заказ №%d: ждёт %s%n", chefId, orderId, type);
            permits.acquire();
        }
        try {
            long start = System.nanoTime();
            Thread.sleep(dish.getCookingTimeMs());
            return new CookingTime(start, System.nanoTime() - start);
        } finally {
            permits.release();
        }
    }
}
