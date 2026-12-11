package com.concept_test.mini_wallet.exception;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(UUID walletId) {
        super("Wallet " + walletId + " has insufficient funds for this debit");
    }
}
