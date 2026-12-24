package com.atm.management.dto;

import java.math.BigDecimal;

public record OperationResponse(
        String message,
        String referenceNumber,
        BigDecimal updatedBalance) {
}