package ru.aurelle.catalog;

import ru.aurelle.checkout.Money;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public record CatalogFilter(Category category, Metal metal, String q, String collection,
                            BigDecimal min, BigDecimal max, Boolean sale, Boolean fresh,
                            Boolean available, String sort) {
    public CatalogFilter {
        sale = Boolean.TRUE.equals(sale);
        fresh = Boolean.TRUE.equals(fresh);
        available = Boolean.TRUE.equals(available);
        q = q == null ? "" : q.strip();
        collection = collection == null ? "" : collection.strip();
        sort = sort == null ? "" : sort;
    }

    public String heading() {
        if (!q.isBlank()) return "Поиск «" + q + "»";
        if (!collection.isBlank()) return collection;
        if (category != null) return category.getLabel();
        if (sale) return "Скидки";
        if (fresh) return "Новинки";
        return "Все украшения";
    }

    public List<Product> apply(List<Product> products, Money money) {
        Comparator<Product> order = switch (sort) {
            case "asc" -> Comparator.comparingInt(Product::getSalePrice);
            case "desc" -> Comparator.comparingInt(Product::getSalePrice).reversed();
            case "recent" -> Comparator.comparing(Product::getId).reversed();
            case "discount" -> Comparator.comparingInt(Product::getDiscount).reversed();
            default -> Comparator.comparing(Product::isNovelty).reversed();
        };
        return products.stream()
                .filter(p -> category == null || category == p.getCategory())
                .filter(p -> metal == null || metal == p.getMetal())
                .filter(p -> !sale || p.getDiscount() > 0)
                .filter(p -> !fresh || p.isNovelty())
                .filter(p -> !available || p.getTotalStock() > 0)
                .filter(p -> collection.isBlank() || collection.equals(p.getCollectionName()))
                .filter(p -> min == null || money.amount(p.getSalePrice()).compareTo(min) >= 0)
                .filter(p -> max == null || money.amount(p.getSalePrice()).compareTo(max) <= 0)
                .filter(p -> matches(p, q)).sorted(order).toList();
    }

    static boolean matches(Product p, String query) {
        String text = String.join(" ", p.getTitle(), p.getCategory().getLabel(), p.getMetal().getLabel(),
                p.getStone(), p.getCollectionName(), "AU-" + p.getId());
        return normalize(text).contains(normalize(query));
    }

    private static String normalize(String text) {
        return text.strip().toLowerCase(Locale.ROOT).replace('ё', 'е');
    }
}
