package ru.aurelle.catalog;

import jakarta.validation.constraints.*;

public record ProductForm(
        @NotBlank @Size(max = 100) String title,
        @NotNull Category category,
        @NotNull Metal metal,
        @NotBlank @Size(max = 70) String stone,
        @NotBlank @Size(max = 1200) String description,
        @NotBlank @Size(max = 60) String collectionName,
        @Min(1) @Max(10000000) int price,
        @Min(0) @Max(80) int discount,
        Boolean novelty, Boolean visible, long version
) {
    public ProductForm {
        novelty = Boolean.TRUE.equals(novelty);
        visible = Boolean.TRUE.equals(visible);
    }
}
