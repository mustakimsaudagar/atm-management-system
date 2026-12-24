package com.atm.management.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.atm.management.entity.TransactionStatus;
import com.atm.management.entity.TransactionType;

public record TransactionResponse(
        Long transactionId,
        String accountNumber,
        TransactionType type,
        BigDecimal amount,
        LocalDateTime transactionDate,
        String referenceNumber,
        String description,
        TransactionStatus status) {
}