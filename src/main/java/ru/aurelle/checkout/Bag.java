package ru.aurelle.checkout;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;
import ru.aurelle.catalog.Product;
import ru.aurelle.web.ShopException;

import java.util.*;

@Component
@SessionScope
public class Bag {
    public record Variant(long productId, String size) {}

    private final Map<Variant,Integer> items = new LinkedHashMap<>();
    private final Set<Long> guestFavorites = new HashSet<>();
    private String currency = "RUB";

    public synchronized void add(Product product, String size) {
        Variant key = new Variant(product.getId(), size);
        change(product, key, items.getOrDefault(key, 0) + 1);
    }

    public synchronized void change(Product product, Variant key, int quantity) {
        if (quantity == 0) {
            items.remove(key);
            return;
        }
        if (quantity < 1 || quantity > 99 || !product.isVisible() || quantity > product.available(key.size())) {
            throw new ShopException("Проверьте размер и доступное количество товара.");
        }
        items.put(key, quantity);
    }

    public synchronized Map<Variant,Integer> snapshot() { return new LinkedHashMap<>(items); }
    public synchronized int count() { return items.values().stream().mapToInt(Integer::intValue).sum(); }
    public synchronized void clear() { items.clear(); }
    public synchronized Set<Long> favorites() { return Set.copyOf(guestFavorites); }
    public synchronized Set<Long> toggleFavorite(long id) {
        if (!guestFavorites.remove(id)) guestFavorites.add(id);
        return favorites();
    }
    public synchronized void clearFavorites() { guestFavorites.clear(); }
    public String getCurrency() { return currency; }
    public void setCurrency(String code) { currency = "USD".equals(code) ? "USD" : "RUB"; }
}
