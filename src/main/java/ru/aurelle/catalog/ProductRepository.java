package ru.aurelle.catalog;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByVisibleTrueOrderById();
    Optional<Product> findByIdAndVisibleTrue(long id);

    @Query("select p.id from Product p where p.visible = true and p.id in :ids")
    Set<Long> visibleIds(Set<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> lockById(long id);
}
