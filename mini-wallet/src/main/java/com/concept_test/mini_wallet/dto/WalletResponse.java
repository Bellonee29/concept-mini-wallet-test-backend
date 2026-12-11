package com.concept_test.mini_wallet.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletResponse(
        UUID id,
        String username,
        String fullName,
        BigDecimal balance,
        String currency,
        Instant createdAt
) {
}
