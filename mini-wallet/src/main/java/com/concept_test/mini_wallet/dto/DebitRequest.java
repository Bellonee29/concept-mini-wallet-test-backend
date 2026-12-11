package com.concept_test.mini_wallet.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record DebitRequest(

        @NotNull(message = "amount is required")
        BigDecimal amount,

        String merchant,

        String cardLast4,

        String description
) {
}
