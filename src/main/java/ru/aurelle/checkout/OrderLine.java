package ru.aurelle.checkout;

import jakarta.persistence.Embeddable;
import ru.aurelle.catalog.Product;

import java.math.BigDecimal;

@Embeddable
public class OrderLine {
    private long productId;
    private String title;
    private String photo;
    private String sizeLabel;
    private int unitPrice;
    private int quantity;

    protected OrderLine() {}

    public OrderLine(Product product, String size, int quantity) {
        productId = product.getId();
        title = product.getTitle();
        photo = product.getPhoto();
        sizeLabel = size;
        unitPrice = product.getSalePrice();
        this.quantity = quantity;
    }

    public BigDecimal total(Money money) {
        return money.amount(unitPrice).multiply(BigDecimal.valueOf(quantity));
    }

    public long getProductId() { return productId; }
    public String getTitle() { return title; }
    public String getPhoto() { return photo; }
    public String getSizeLabel() { return sizeLabel; }
    public int getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
