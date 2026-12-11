package com.concept_test.mini_wallet.repository;

import com.concept_test.mini_wallet.domain.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    Optional<Wallet> findByUsername(String username);

    boolean existsByUsername(String username);

    /**
     * Takes a row lock (SELECT ... FOR UPDATE) so concurrent fund/debit calls on the
     * same wallet serialize instead of racing on a stale balance read.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.id = :id")
    Optional<Wallet> findByIdForUpdate(UUID id);
}
