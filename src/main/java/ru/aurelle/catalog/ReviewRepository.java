package ru.aurelle.catalog;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    @EntityGraph(attributePaths = "author")
    List<Review> findByProductIdOrderByCreatedAtDesc(long productId);
    Optional<Review> findByProductIdAndAuthorId(long productId, long authorId);
}
