package com.concept_test.mini_wallet.dto;

public record ErrorResponse(
        String error,
        String message
) {
}
