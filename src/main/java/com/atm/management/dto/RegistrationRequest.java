package com.atm.management.dto;

import com.atm.management.entity.AccountType;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Pattern(regexp = "^\\+?[1-9]\\d{7,14}$") String mobileNumber,
        @NotBlank @Size(max = 500) String address,
        @NotBlank @Pattern(regexp = "^\\d{4,6}$") String pin,
        @NotNull AccountType accountType) {
}