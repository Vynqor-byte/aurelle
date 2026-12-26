package ru.aurelle.catalog;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import ru.aurelle.web.ShopException;

import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private long version;
    private String title;
    @Enumerated(EnumType.STRING)
    private Category category;
    @Enumerated(EnumType.STRING)
    private Metal metal;
    private String stone;
    private String description;
    private String photo;
    private String collectionName;
    private int price;
    private int discount;
    private boolean novelty;
    private boolean visible;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "stock", joinColumns = @JoinColumn(name = "product_id"))
    @MapKeyColumn(name = "size_label")
    @Column(name = "quantity")
    @BatchSize(size = 50)
    private Map<String,Integer> stock = new HashMap<>();

    public void edit(ProductForm form, String image, Map<String,Integer> quantities) {
        title = form.title().strip();
        category = form.category();
        metal = form.metal();
        stone = form.stone().strip();
        description = form.description().strip();
        photo = image;
        collectionName = form.collectionName().strip();
        price = form.price();
        discount = form.discount();
        novelty = form.novelty();
        visible = form.visible();
        stock.clear();
        stock.putAll(quantities);
    }

    public void take(String size, int amount) {
        if (!visible || amount < 1 || available(size) < amount) {
            throw new ShopException("Недостаточно товара «" + title + "». Проверьте размер и количество.");
        }
        stock.put(size, available(size) - amount);
    }

    public void restore(String size, int amount) {
        stock.merge(size, amount, Integer::sum);
    }

    public int available(String size) { return stock.getOrDefault(size, 0); }
    public int getTotalStock() { return stock.values().stream().mapToInt(Integer::intValue).sum(); }
    public int getSalePrice() { return Math.max(1, (int) Math.round(price * (100 - discount) / 100.0)); }
    public Long getId() { return id; }
    public long getVersion() { return version; }
    public String getTitle() { return title; }
    public Category getCategory() { return category; }
    public Metal getMetal() { return metal; }
    public String getStone() { return stone; }
    public String getDescription() { return description; }
    public String getPhoto() { return photo; }
    public String getCollectionName() { return collectionName; }
    public int getPrice() { return price; }
    public int getDiscount() { return discount; }
    public boolean isNovelty() { return novelty; }
    public boolean isVisible() { return visible; }
}
