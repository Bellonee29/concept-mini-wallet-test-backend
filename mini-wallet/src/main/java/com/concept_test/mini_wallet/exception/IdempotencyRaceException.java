package com.concept_test.mini_wallet.exception;

import com.concept_test.mini_wallet.domain.TransactionType;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Thrown when two requests race on the same (walletId, idempotencyKey): the database's
 * unique constraint caught it instead of our pre-check, so the whole write transaction was
 * rolled back. By the time this is handled, the winning request has already committed; the
 * handler re-reads that row and replays it rather than surfacing a 500.
 */
@Getter
public class IdempotencyRaceException extends RuntimeException {

    private final UUID walletId;
    private final String idempotencyKey;
    private final TransactionType type;
    private final BigDecimal amount;
    private final String description;
    private final String merchant;
    private final String cardLast4;

    public IdempotencyRaceException(UUID walletId, String idempotencyKey, TransactionType type,
                                     BigDecimal amount, String description, String merchant,
                                     String cardLast4, Throwable cause) {
        super("Concurrent request already used Idempotency-Key '" + idempotencyKey + "'", cause);
        this.walletId = walletId;
        this.idempotencyKey = idempotencyKey;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.merchant = merchant;
        this.cardLast4 = cardLast4;
    }
}
