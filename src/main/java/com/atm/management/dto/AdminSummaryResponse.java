package com.atm.management.dto;

import java.math.BigDecimal;

public record AdminSummaryResponse(
        long registeredCustomers,
        BigDecimal totalDeposits,
        BigDecimal totalWithdrawals) {
}