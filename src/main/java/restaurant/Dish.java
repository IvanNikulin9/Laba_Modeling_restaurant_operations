package restaurant;

public enum Dish {
    PASTA(700, EquipmentType.STOVE),
    SOUP(900, EquipmentType.STOVE),
    PIZZA(1200, EquipmentType.OVEN),
    ROAST_VEGETABLES(1000, EquipmentType.OVEN);

    private final int cookingTimeMs;
    private final EquipmentType equipmentType;

    Dish(int cookingTimeMs, EquipmentType equipmentType) {
        this.cookingTimeMs = cookingTimeMs;
        this.equipmentType = equipmentType;
    }

    public int getCookingTimeMs() {
        return cookingTimeMs;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }
}
