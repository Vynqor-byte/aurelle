package ru.aurelle.account;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "customers")
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String name;
    private String passwordHash;
    private boolean admin;
    private boolean enabled = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "favorites", joinColumns = @JoinColumn(name = "customer_id"))
    @Column(name = "product_id")
    private Set<Long> favorites = new HashSet<>();

    protected Customer() {}

    public Customer(String email, String name, String passwordHash, boolean admin) {
        this.email = email;
        this.name = name;
        this.passwordHash = passwordHash;
        this.admin = admin;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isAdmin() { return admin; }
    public boolean isEnabled() { return enabled; }
    public Set<Long> getFavorites() { return favorites; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setName(String name) { this.name = name; }
}
