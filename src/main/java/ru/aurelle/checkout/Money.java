package ru.aurelle.checkout;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public record Money(String code, BigDecimal usdRate) {
    public BigDecimal amount(long rubles) {
        BigDecimal value = BigDecimal.valueOf(rubles);
        return "USD".equals(code) ? value.divide(usdRate, 2, RoundingMode.HALF_UP) : value;
    }

    public String format(long rubles) { return display(amount(rubles)); }

    public String display(BigDecimal value) {
        NumberFormat numbers = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU"));
        if ("USD".equals(code)) {
            numbers.setMinimumFractionDigits(2);
            return "$" + numbers.format(value);
        }
        return numbers.format(value) + " ₽";
    }

    public String getSymbol() { return "USD".equals(code) ? "$" : "₽"; }
}
