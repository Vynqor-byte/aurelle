package ru.aurelle.catalog;

import jakarta.persistence.*;
import ru.aurelle.account.Customer;

import java.time.Instant;

@Entity
@Table(name = "reviews")
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private long productId;
    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id")
    private Customer author;
    private int rating;
    private String body;
    private Instant createdAt;

    protected Review() {}

    public Review(long productId, Customer author) {
        this.productId = productId;
        this.author = author;
    }

    public void update(int rating, String body) {
        this.rating = rating;
        this.body = body.strip();
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Customer getAuthor() { return author; }
    public int getRating() { return rating; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
