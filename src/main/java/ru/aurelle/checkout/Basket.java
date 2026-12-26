package ru.aurelle.checkout;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public record Basket(List<Entry> entries, Money money) {
    public record Entry(OrderLine line, int remaining) {
        public boolean enough() { return remaining >= line.getQuantity(); }
    }

    public boolean ready() { return !entries.isEmpty() && entries.stream().allMatch(Entry::enough); }

    public int shipping() {
        long rubles = entries.stream().map(Entry::line)
                .mapToLong(line -> (long) line.getUnitPrice() * line.getQuantity()).sum();
        return rubles >= 10000 || rubles == 0 ? 0 : 490;
    }

    public BigDecimal subtotal() {
        return entries.stream().map(entry -> entry.line().total(money)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String total() { return money.display(subtotal().add(money.amount(shipping()))); }

    // Снимок для сравнения с тем, что видел покупатель. Оплата всегда считается заново на сервере.
    public String quote() {
        return money.code() + "/" + money.usdRate() + "/" + shipping() + "/" + entries.stream()
                .map(Entry::line).map(line -> line.getProductId() + ":" + line.getSizeLabel()
                        + ":" + line.getQuantity() + ":" + line.getUnitPrice())
                .collect(Collectors.joining("|"));
    }
}
