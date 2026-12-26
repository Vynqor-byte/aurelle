package ru.aurelle.checkout;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import ru.aurelle.web.ShopException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shop_orders")
public class ShopOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long customerId;
    private Instant createdAt;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;
    private String recipient;
    private String phone;
    private String address;
    private String currency;
    @Column(precision = 12, scale = 4)
    private BigDecimal usdRate;
    private int shipping;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_items", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_no")
    @BatchSize(size = 25)
    private List<OrderLine> lines = new ArrayList<>();

    protected ShopOrder() {}

    public ShopOrder(long customerId, CheckoutForm form, Basket basket) {
        this.customerId = customerId;
        createdAt = Instant.now();
        status = OrderStatus.PAID;
        recipient = form.recipient().strip();
        phone = form.phone().strip();
        address = form.address().strip();
        currency = basket.money().code();
        usdRate = basket.money().usdRate();
        shipping = basket.shipping();
        basket.entries().forEach(entry -> lines.add(entry.line()));
    }

    public void advance(OrderStatus next) {
        if (!status.next().contains(next)) throw new ShopException("Этот переход статуса недоступен.");
        status = next;
    }

    public Money getMoney() { return new Money(currency, usdRate); }
    public String getTotal() {
        Money money = getMoney();
        return money.display(lines.stream().map(line -> line.total(money))
                .reduce(money.amount(shipping), BigDecimal::add));
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public Instant getCreatedAt() { return createdAt; }
    public OrderStatus getStatus() { return status; }
    public String getRecipient() { return recipient; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public int getShipping() { return shipping; }
    public List<OrderLine> getLines() { return lines; }
}
