package com.concept_test.mini_wallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateWalletRequest(

        @NotBlank(message = "username is required")
        @Pattern(regexp = "^[A-Za-z0-9_]{3,30}$",
                message = "username must be 3-30 letters, numbers or underscores")
        String username,

        @NotBlank(message = "fullName is required")
        String fullName
) {
}
