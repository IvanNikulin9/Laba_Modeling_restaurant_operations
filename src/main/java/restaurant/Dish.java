package restaurant;

public enum Dish {
    PASTA("Паста", 700, EquipmentType.STOVE),
    SOUP("Суп", 900, EquipmentType.STOVE),
    PIZZA("Пицца", 1200, EquipmentType.OVEN),
    ROAST_VEGETABLES("Запечённые овощи", 1000, EquipmentType.OVEN);

    private final String displayName;
    private final int cookingTimeMs;
    private final EquipmentType equipmentType;

    Dish(String displayName, int cookingTimeMs, EquipmentType equipmentType) {
        this.displayName = displayName;
        this.cookingTimeMs = cookingTimeMs;
        this.equipmentType = equipmentType;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getCookingTimeMs() {
        return cookingTimeMs;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }
}
