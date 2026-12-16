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
        String equipmentName = switch (type) {
            case STOVE -> "плиту";
            case OVEN -> "духовку";
        };
        Semaphore permits = equipment.get(type);
        if (permits == null) {
            throw new IllegalArgumentException("Нет оборудования для блюда " + dish.getDisplayName());
        }

        // Нулевой таймаут позволяет проверить доступность с учётом очереди поваров.
        if (!permits.tryAcquire(0, TimeUnit.NANOSECONDS)) {
            RestaurantLog.event("Повар %d, заказ №%d: ждёт свободную %s", chefId, orderId, equipmentName);
            permits.acquire();
        }
        try {
            long acquired = System.nanoTime();
            RestaurantLog.event("Повар %d, заказ №%d: начинает готовить блюдо «%s» (%d мс)",
                    chefId, orderId, dish.getDisplayName(), dish.getCookingTimeMs());
            long start = System.nanoTime();
            Thread.sleep(dish.getCookingTimeMs());
            return new CookingTime(acquired, System.nanoTime() - start);
        } finally {
            permits.release();
            RestaurantLog.event("Повар %d, заказ №%d: освободил %s", chefId, orderId, equipmentName);
        }
    }
}
