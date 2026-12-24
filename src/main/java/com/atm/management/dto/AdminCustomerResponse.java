package com.atm.management.dto;

import com.atm.management.entity.AccountStatus;
import com.atm.management.entity.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminCustomerResponse(
        Long accountId,
        Long customerId,
        String fullName,
        String email,
        String mobileNumber,
        String address,
        String accountNumber,
        AccountType accountType,
        AccountStatus accountStatus,
        BigDecimal balance,
        LocalDateTime createdAt) {
}