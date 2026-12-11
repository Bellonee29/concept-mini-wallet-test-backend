package com.concept_test.mini_wallet.service;

import com.concept_test.mini_wallet.domain.Transaction;
import com.concept_test.mini_wallet.domain.Wallet;
import com.concept_test.mini_wallet.dto.TransactionResponse;
import com.concept_test.mini_wallet.dto.WalletResponse;

final class WalletMapper {

    private WalletMapper() {
    }

    static WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getUsername(),
                wallet.getFullName(),
                wallet.getBalance(),
                wallet.getCurrency(),
                wallet.getCreatedAt()
        );
    }

    static TransactionResponse toResponse(Transaction txn) {
        return new TransactionResponse(
                txn.getId(),
                txn.getWalletId(),
                txn.getType(),
                txn.getAmount(),
                txn.getBalanceAfter(),
                txn.getDescription(),
                txn.getMerchant(),
                txn.getCardLast4(),
                txn.getIdempotencyKey(),
                txn.getCreatedAt()
        );
    }
}
