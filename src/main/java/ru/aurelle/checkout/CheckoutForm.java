package ru.aurelle.checkout;

import jakarta.validation.constraints.*;

public record CheckoutForm(
        @NotBlank @Size(min = 2, max = 70) String recipient,
        @NotBlank @Size(max = 30) @Pattern(regexp = "[+0-9() -]+") String phone,
        @NotBlank @Size(min = 8, max = 240) String address,
        @NotBlank String quote,
        @NotBlank String payment
) {}
