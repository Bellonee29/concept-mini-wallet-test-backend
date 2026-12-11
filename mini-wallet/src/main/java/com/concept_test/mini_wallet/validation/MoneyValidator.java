package com.concept_test.mini_wallet.validation;

import com.concept_test.mini_wallet.exception.InvalidAmountException;

import java.math.BigDecimal;

/**
 * Amounts arrive as JSON numbers deserialized straight into BigDecimal, so the original
 * scale is preserved (e.g. "10.005" keeps scale 3) - we reject extra precision instead of
 * rounding it away.
 */
public final class MoneyValidator {

    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");

    private MoneyValidator() {
    }

    public static void validate(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidAmountException("amount is required");
        }
        if (amount.scale() > 2) {
            throw new InvalidAmountException("amount must have at most 2 decimal places");
        }
        if (amount.signum() <= 0) {
            throw new InvalidAmountException("amount must be positive");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidAmountException("amount exceeds the maximum of 1,000,000.00 per transaction");
        }
    }
}
