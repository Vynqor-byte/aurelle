package ru.aurelle.checkout;

import java.util.List;

public enum OrderStatus {
    PAID("Оплачен"), PACKING("Собирается"), SHIPPED("В пути"), DELIVERED("Получен"), CANCELLED("Отменён");

    private final String label;
    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }

    public List<OrderStatus> next() {
        return switch (this) {
            case PAID -> List.of(PACKING, CANCELLED);
            case PACKING -> List.of(SHIPPED, CANCELLED);
            case SHIPPED -> List.of(DELIVERED);
            default -> List.of();
        };
    }
}
