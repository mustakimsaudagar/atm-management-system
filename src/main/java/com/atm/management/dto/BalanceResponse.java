package com.atm.management.dto;

import java.math.BigDecimal;

public record BalanceResponse(String accountNumber, BigDecimal availableBalance) {
}