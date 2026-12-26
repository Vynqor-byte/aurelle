package ru.aurelle;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import ru.aurelle.account.CustomerRepository;
import ru.aurelle.catalog.ProductRepository;
import ru.aurelle.checkout.*;
import ru.aurelle.web.ShopException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(properties = "shop.local-dir=")
@AutoConfigureMockMvc
class OrderTests {
    private static final Money RUB = new Money("RUB", BigDecimal.valueOf(90));
    private static final Money USD = new Money("USD", BigDecimal.valueOf(90));
    @Autowired OrderService orders;
    @Autowired OrderRepository saved;
    @Autowired CustomerRepository customers;
    @Autowired ProductRepository products;
    @Autowired JdbcTemplate db;

    private long userId() { return customers.findByEmail("demo@aurelle.test").orElseThrow().getId(); }

    private CheckoutForm form(Basket basket, String result) {
        return new CheckoutForm("Тест", "+7 900 000-00-00", "Примерная улица, 1", basket.quote(), result);
    }

    private int stock(long id, String size) {
        return products.findById(id).orElseThrow().available(size);
    }

    @Test
    void discountShippingAndRounding() {
        var items = Map.of(new Bag.Variant(2, "17"), 1);
        var basket = orders.preview(items, USD);
        assertThat(basket.entries().getFirst().line().getUnitPrice()).isEqualTo(5517);
        assertThat(basket.shipping()).isEqualTo(490);
        assertThat(basket.subtotal()).isEqualByComparingTo("61.30");
        assertThat(basket.total()).isEqualTo("$66,74");
        assertThat(orders.preview(Map.of(new Bag.Variant(2, "17"), 2), RUB).shipping()).isZero();
    }

    @Test
    void failureDoesNotReserveProducts() {
        var items = Map.of(new Bag.Variant(19, "45"), 1);
        int before = stock(19, "45");
        long count = saved.count();
        var summary = orders.preview(items, RUB);
        assertThatThrownBy(() -> orders.place(userId(), items, RUB, form(summary, "decline")))
                .isInstanceOf(ShopException.class).hasMessageContaining("отклонён");
        assertThatThrownBy(() -> orders.place(userId(), items, USD, form(summary, "success")))
                .isInstanceOf(ShopException.class).hasMessageContaining("Изменились");
        assertThat(stock(19, "45")).isEqualTo(before);
        assertThat(saved.count()).isEqualTo(count);
    }

    @Test
    void anotherCustomersOrderCannotBeCancelled() {
        var items = Map.of(new Bag.Variant(1, "17"), 1, new Bag.Variant(1, "18"), 2);
        int before = stock(1, "17");
        var order = orders.place(userId(), items, RUB, form(orders.preview(items, RUB), "success"));
        try {
            assertThat(stock(1, "17")).isEqualTo(before - 1);
            assertThat(stock(1, "18")).isEqualTo(before - 2);
            assertThatThrownBy(() -> orders.changeStatus(order.getId(), OrderStatus.CANCELLED, -1L))
                    .isInstanceOf(ShopException.class);
            assertThatThrownBy(() -> orders.changeStatus(order.getId(), OrderStatus.DELIVERED, null))
                    .isInstanceOf(ShopException.class);
            assertThat(saved.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PAID);
            orders.changeStatus(order.getId(), OrderStatus.PACKING, null);
        } finally {
            orders.changeStatus(order.getId(), OrderStatus.CANCELLED, userId());
        }
        assertThatThrownBy(() -> orders.changeStatus(order.getId(), OrderStatus.CANCELLED, userId()))
                .isInstanceOf(ShopException.class);
        assertThat(stock(1, "17")).isEqualTo(before);
        assertThat(stock(1, "18")).isEqualTo(before);
    }

    @Test
    @Transactional
    void orderStoresOriginalTitleAndPrice() {
        var items = Map.of(new Bag.Variant(7, "Единый"), 1);
        var order = orders.place(userId(), items, RUB, form(orders.preview(items, RUB), "success"));
        saved.flush();
        db.update("update products set title = 'Другая модель', price = 1000 where id = 7");
        assertThat(db.queryForObject("select unit_price from order_items where order_id = ?", Integer.class,
                order.getId())).isEqualTo(27990);
        assertThat(db.queryForObject("select title from order_items where order_id = ?", String.class,
                order.getId())).isEqualTo("Серьги «Золотые капли»");
    }

    @Test
    void twoBuyersCannotTakeTheSameStock() throws Exception {
        int initial = stock(18, "18");
        var items = Map.of(new Bag.Variant(18, "18"), initial);
        var checkout = form(orders.preview(items, RUB), "success");
        long buyer = userId();
        var barrier = new CyclicBarrier(2);
        Callable<Long> buy = () -> {
            barrier.await(10, TimeUnit.SECONDS);
            try {
                return orders.place(buyer, items, RUB, checkout).getId();
            } catch (ShopException expected) {
                return null;
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(buy);
            var b = pool.submit(buy);
            Long first = a.get(15, TimeUnit.SECONDS);
            Long second = b.get(15, TimeUnit.SECONDS);
            assertThat(first == null ^ second == null).isTrue();
            assertThat(stock(18, "18")).isZero();
            orders.changeStatus(first == null ? second : first, OrderStatus.CANCELLED, buyer);
        }
        assertThat(stock(18, "18")).isEqualTo(initial);
    }
}
