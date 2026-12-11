package com.concept_test.mini_wallet.dto;

import com.concept_test.mini_wallet.domain.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        UUID walletId,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String description,
        String merchant,
        String cardLast4,
        String idempotencyKey,
        Instant createdAt
) {
}
