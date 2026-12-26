package ru.aurelle.checkout;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.aurelle.catalog.Product;
import ru.aurelle.catalog.ProductRepository;
import ru.aurelle.web.ShopException;

import java.util.*;

@Service
public class OrderService {
    private final ProductRepository products;
    private final OrderRepository orders;

    public OrderService(ProductRepository products, OrderRepository orders) {
        this.products = products;
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public Basket preview(Map<Bag.Variant,Integer> items, Money money) {
        Map<Long,Product> selected = new HashMap<>();
        products.findAllById(items.keySet().stream().map(Bag.Variant::productId).toList())
                .forEach(p -> selected.put(p.getId(), p));
        return summarize(items, money, selected);
    }

    private Basket summarize(Map<Bag.Variant,Integer> items, Money money, Map<Long,Product> selected) {
        List<Basket.Entry> entries = new ArrayList<>();
        items.forEach((key, amount) -> {
            Product product = selected.get(key.productId());
            int remaining = product.isVisible() ? product.available(key.size()) : 0;
            entries.add(new Basket.Entry(new OrderLine(product, key.size(), amount), remaining));
        });
        return new Basket(entries, money);
    }

    @Transactional
    public ShopOrder place(long customerId, Map<Bag.Variant,Integer> items, Money money, CheckoutForm form) {
        if (!form.phone().replaceAll("[^0-9]", "").matches("[0-9]{10,15}")
                || form.recipient().strip().length() < 2 || form.address().strip().length() < 8) {
            throw new ShopException("Уточните имя, номер телефона и полный адрес доставки.");
        }
        if (!"success".equals(form.payment())) {
            throw new ShopException("Учебный платёж отклонён. Корзина сохранена, попробуйте ещё раз.");
        }
        // Единый порядок блокировки товаров уменьшает риск взаимных блокировок.
        Map<Long,Product> locked = new HashMap<>();
        items.keySet().stream().map(Bag.Variant::productId).distinct().sorted()
                .forEach(id -> locked.put(id, products.lockById(id).orElseThrow()));
        Basket basket = summarize(items, money, locked);
        if (!basket.ready() || !basket.quote().equals(form.quote())) {
            throw new ShopException("Изменились состав корзины, цены или остатки. Проверьте заказ ещё раз.");
        }
        items.forEach((key, amount) -> locked.get(key.productId()).take(key.size(), amount));
        return orders.save(new ShopOrder(customerId, form, basket));
    }

    @Transactional
    public void changeStatus(long id, OrderStatus next, Long owner) {
        ShopOrder order = orders.lockById(id).orElseThrow(() -> new ShopException("Заказ не найден."));
        if (owner != null && (!owner.equals(order.getCustomerId()) || next != OrderStatus.CANCELLED)) {
            throw new ShopException("Нет доступа к заказу.");
        }
        order.advance(next);
        if (next == OrderStatus.CANCELLED) {
            order.getLines().stream().sorted(Comparator.comparingLong(OrderLine::getProductId))
                    .forEach(line -> products.lockById(line.getProductId()).orElseThrow()
                            .restore(line.getSizeLabel(), line.getQuantity()));
        }
    }
}
