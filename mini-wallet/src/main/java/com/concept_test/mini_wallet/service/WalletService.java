package com.concept_test.mini_wallet.service;

import com.concept_test.mini_wallet.domain.Transaction;
import com.concept_test.mini_wallet.domain.TransactionType;
import com.concept_test.mini_wallet.domain.Wallet;
import com.concept_test.mini_wallet.dto.CreateWalletRequest;
import com.concept_test.mini_wallet.dto.DebitRequest;
import com.concept_test.mini_wallet.dto.FundRequest;
import com.concept_test.mini_wallet.dto.TransactionResponse;
import com.concept_test.mini_wallet.dto.WalletResponse;
import com.concept_test.mini_wallet.exception.DuplicateUsernameException;
import com.concept_test.mini_wallet.exception.IdempotencyConflictException;
import com.concept_test.mini_wallet.exception.IdempotencyRaceException;
import com.concept_test.mini_wallet.exception.InsufficientFundsException;
import com.concept_test.mini_wallet.exception.InvalidRequestException;
import com.concept_test.mini_wallet.exception.WalletNotFoundException;
import com.concept_test.mini_wallet.repository.TransactionRepository;
import com.concept_test.mini_wallet.repository.WalletRepository;
import com.concept_test.mini_wallet.validation.MoneyValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class WalletService {

    private static final Pattern CARD_LAST4_PATTERN = Pattern.compile("^\\d{4}$");

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        if (walletRepository.existsByUsername(request.username())) {
            throw new DuplicateUsernameException(request.username());
        }
        Wallet wallet = walletRepository.save(new Wallet(request.username(), request.fullName()));
        return WalletMapper.toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public List<WalletResponse> listWallets() {
        return walletRepository.findAll().stream()
                .map(WalletMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WalletResponse getById(UUID id) {
        return WalletMapper.toResponse(findWalletOrThrow(id));
    }

    @Transactional(readOnly = true)
    public WalletResponse getByUsername(String username) {
        Wallet wallet = walletRepository.findByUsername(username)
                .orElseThrow(() -> new WalletNotFoundException(username));
        return WalletMapper.toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionHistory(UUID walletId, Pageable pageable) {
        findWalletOrThrow(walletId);
        return transactionRepository.findByWalletIdOrderByCreatedAtDesc(walletId, pageable)
                .map(WalletMapper::toResponse);
    }

    @Transactional
    public TransactionResponse fund(UUID walletId, FundRequest request, String idempotencyKey) {
        requireIdempotencyKey(idempotencyKey);
        MoneyValidator.validate(request.amount());

        Optional<Transaction> existing = transactionRepository.findByWalletIdAndIdempotencyKey(walletId, idempotencyKey);
        if (existing.isPresent()) {
            return matchOrConflict(existing.get(), TransactionType.FUND, request.amount(),
                    request.description(), null, null);
        }

        Wallet wallet = findWalletForUpdateOrThrow(walletId);

        BigDecimal newBalance = wallet.getBalance().add(request.amount());
        wallet.setBalance(newBalance);

        Transaction txn = new Transaction(walletId, TransactionType.FUND, request.amount(), newBalance, idempotencyKey);
        txn.setDescription(request.description());

        try {
            walletRepository.save(wallet);
            transactionRepository.saveAndFlush(txn);
        } catch (DataIntegrityViolationException e) {
            throw new IdempotencyRaceException(walletId, idempotencyKey, TransactionType.FUND,
                    request.amount(), request.description(), null, null, e);
        }

        return WalletMapper.toResponse(txn);
    }

    @Transactional
    public TransactionResponse debit(UUID walletId, DebitRequest request, String idempotencyKey) {
        requireIdempotencyKey(idempotencyKey);
        MoneyValidator.validate(request.amount());
        requireValidDebitFields(request);

        Optional<Transaction> existing = transactionRepository.findByWalletIdAndIdempotencyKey(walletId, idempotencyKey);
        if (existing.isPresent()) {
            return matchOrConflict(existing.get(), TransactionType.DEBIT, request.amount(),
                    request.description(), request.merchant(), request.cardLast4());
        }

        // Row lock: concurrent fund/debit calls for this wallet serialize here instead of
        // racing on a stale balance read, which is what rule 6 (no overdraw on concurrent
        // debits) depends on.
        Wallet wallet = findWalletForUpdateOrThrow(walletId);

        if (wallet.getBalance().compareTo(request.amount()) < 0) {
            throw new InsufficientFundsException(walletId);
        }

        BigDecimal newBalance = wallet.getBalance().subtract(request.amount());
        wallet.setBalance(newBalance);

        Transaction txn = new Transaction(walletId, TransactionType.DEBIT, request.amount(), newBalance, idempotencyKey);
        txn.setDescription(request.description());
        txn.setMerchant(request.merchant());
        txn.setCardLast4(request.cardLast4());

        try {
            walletRepository.save(wallet);
            transactionRepository.saveAndFlush(txn);
        } catch (DataIntegrityViolationException e) {
            throw new IdempotencyRaceException(walletId, idempotencyKey, TransactionType.DEBIT,
                    request.amount(), request.description(), request.merchant(), request.cardLast4(), e);
        }

        return WalletMapper.toResponse(txn);
    }

    /**
     * Called by the global exception handler after an IdempotencyRaceException rolled back
     * the losing transaction. The winning request has committed by now, so this is a plain
     * read that replays its result (or rejects if the two request bodies actually differ).
     */
    @Transactional(readOnly = true)
    public TransactionResponse resolveIdempotencyRace(IdempotencyRaceException ex) {
        Transaction existing = transactionRepository.findByWalletIdAndIdempotencyKey(ex.getWalletId(), ex.getIdempotencyKey())
                .orElseThrow(() -> ex);
        return matchOrConflict(existing, ex.getType(), ex.getAmount(), ex.getDescription(),
                ex.getMerchant(), ex.getCardLast4());
    }

    private TransactionResponse matchOrConflict(Transaction existing, TransactionType type, BigDecimal amount,
                                                 String description, String merchant, String cardLast4) {
        boolean sameBody = existing.getType() == type
                && existing.getAmount().compareTo(amount) == 0
                && Objects.equals(existing.getDescription(), description)
                && Objects.equals(existing.getMerchant(), merchant)
                && Objects.equals(existing.getCardLast4(), cardLast4);
        if (!sameBody) {
            throw new IdempotencyConflictException(existing.getIdempotencyKey());
        }
        return WalletMapper.toResponse(existing);
    }

    private void requireIdempotencyKey(String idempotencyKey) {
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new InvalidRequestException("Idempotency-Key header is required");
        }
    }

    private void requireValidDebitFields(DebitRequest request) {
        if (!StringUtils.hasText(request.merchant())) {
            throw new InvalidRequestException("merchant is required for debits");
        }
        if (request.cardLast4() == null || !CARD_LAST4_PATTERN.matcher(request.cardLast4()).matches()) {
            throw new InvalidRequestException("cardLast4 must be exactly 4 digits");
        }
    }

    private Wallet findWalletOrThrow(UUID id) {
        return walletRepository.findById(id)
                .orElseThrow(() -> new WalletNotFoundException(id));
    }

    private Wallet findWalletForUpdateOrThrow(UUID id) {
        return walletRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new WalletNotFoundException(id));
    }
}
