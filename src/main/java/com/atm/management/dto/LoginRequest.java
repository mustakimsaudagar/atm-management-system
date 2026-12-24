package com.atm.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequest(
        @NotBlank @Pattern(regexp = "^\\d{12}$") String accountNumber,
        @NotBlank @Pattern(regexp = "^\\d{4,6}$") String pin) {
}