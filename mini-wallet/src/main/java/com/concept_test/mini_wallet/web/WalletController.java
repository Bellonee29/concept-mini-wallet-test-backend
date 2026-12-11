package com.concept_test.mini_wallet.web;

import com.concept_test.mini_wallet.dto.CreateWalletRequest;
import com.concept_test.mini_wallet.dto.DebitRequest;
import com.concept_test.mini_wallet.dto.FundRequest;
import com.concept_test.mini_wallet.dto.TransactionResponse;
import com.concept_test.mini_wallet.dto.WalletResponse;
import com.concept_test.mini_wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        WalletResponse wallet = walletService.createWallet(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/wallets/" + wallet.id()))
                .body(wallet);
    }

    @GetMapping
    public List<WalletResponse> listWallets() {
        return walletService.listWallets();
    }

    @GetMapping("/{id}")
    public WalletResponse getById(@PathVariable UUID id) {
        return walletService.getById(id);
    }

    @GetMapping("/username/{username}")
    public WalletResponse getByUsername(@PathVariable String username) {
        return walletService.getByUsername(username);
    }

    @PostMapping("/{id}/fund")
    public ResponseEntity<TransactionResponse> fund(
            @PathVariable UUID id,
            @Valid @RequestBody FundRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        TransactionResponse response = walletService.fund(id, request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/debit")
    public ResponseEntity<TransactionResponse> debit(
            @PathVariable UUID id,
            @Valid @RequestBody DebitRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        TransactionResponse response = walletService.debit(id, request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}/transactions")
    public Page<TransactionResponse> getTransactions(
            @PathVariable UUID id,
            @PageableDefault(size = 20) Pageable pageable) {
        return walletService.getTransactionHistory(id, pageable);
    }
}
