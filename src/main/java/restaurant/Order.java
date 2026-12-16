package restaurant;

import java.util.List;

public final class Order {
    private static final Order POISON_PILL = new Order(0, List.of(), 0, true);

    private final int id;
    private final List<Dish> dishes;
    private final long acceptedAtNanos;
    private final boolean poisonPill;

    public Order(int id, List<Dish> dishes, long acceptedAtNanos) {
        this(id, dishes, acceptedAtNanos, false);
        if (this.dishes.isEmpty()) {
            throw new IllegalArgumentException("An order must contain at least one dish");
        }
    }

    private Order(int id, List<Dish> dishes, long acceptedAtNanos, boolean poisonPill) {
        this.id = id;
        this.dishes = List.copyOf(dishes);
        this.acceptedAtNanos = acceptedAtNanos;
        this.poisonPill = poisonPill;
    }

    public static Order poisonPill() {
        return POISON_PILL;
    }

    public int getId() {
        return id;
    }

    public List<Dish> getDishes() {
        return dishes;
    }

    public long getAcceptedAtNanos() {
        return acceptedAtNanos;
    }

    public boolean isPoisonPill() {
        return poisonPill;
    }
}
