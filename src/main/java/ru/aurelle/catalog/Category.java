package ru.aurelle.catalog;

import java.util.List;

public enum Category {
    RINGS("Кольца", "Диаметр, мм", "15.5", "16", "16.5", "17", "17.5", "18", "18.5", "19"),
    EARRINGS("Серьги", "", "Единый"),
    BRACELETS("Браслеты", "Длина, см", "16", "17", "18", "19", "20"),
    NECKLACES("Колье", "Длина, см", "40", "45", "50"),
    PENDANTS("Подвески", "", "Единый"),
    CHARMS("Шармы", "", "Единый");

    private final String label;
    private final String measure;
    private final List<String> sizes;

    Category(String label, String measure, String... sizes) {
        this.label = label;
        this.measure = measure;
        this.sizes = List.of(sizes);
    }

    public String getLabel() { return label; }
    public String getMeasure() { return measure; }
    public List<String> getSizes() { return sizes; }
}
