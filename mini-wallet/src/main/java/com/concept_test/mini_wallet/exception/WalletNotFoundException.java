package com.concept_test.mini_wallet.exception;

import java.util.UUID;

public class WalletNotFoundException extends RuntimeException {

    public WalletNotFoundException(UUID walletId) {
        super("Wallet not found: " + walletId);
    }

    public WalletNotFoundException(String username) {
        super("Wallet not found: " + username);
    }
}
