package com.atm.management.dto;

import com.atm.management.entity.AccountStatus;
import com.atm.management.entity.AccountType;

import java.time.LocalDateTime;

public record CustomerProfileResponse(
        Long customerId,
        String fullName,
        String email,
        String mobileNumber,
        String address,
        String accountNumber,
        AccountType accountType,
        AccountStatus accountStatus,
        LocalDateTime createdAt) {
}