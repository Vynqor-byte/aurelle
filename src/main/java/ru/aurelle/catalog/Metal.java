package ru.aurelle.catalog;

public enum Metal {
    SILVER("Серебро 925"),
    GOLD("Жёлтое золото 585"),
    ROSE("Розовое золото 585");

    private final String label;

    Metal(String label) { this.label = label; }
    public String getLabel() { return label; }
}
