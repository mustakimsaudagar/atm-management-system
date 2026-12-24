package com.atm.management.service;

import com.atm.management.dto.AmountRequest;
import com.atm.management.entity.Account;
import com.atm.management.entity.AccountStatus;
import com.atm.management.entity.AccountType;
import com.atm.management.entity.TransactionStatus;
import com.atm.management.entity.TransactionType;
import com.atm.management.exception.ApiException;
import com.atm.management.repository.AccountRepository;
import com.atm.management.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtmServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    private AtmService atmService;
    private Account account;

    @BeforeEach
    void setUp() {
        atmService = new AtmService(accountRepository, transactionRepository,
                new BigDecimal("20000.00"), new BigDecimal("50000.00"));
        account = new Account(null, "123456789012", "not-used-in-this-test", AccountType.SAVINGS,
                AccountStatus.ACTIVE, new BigDecimal("1000.00"));
        when(accountRepository.findByAccountNumberForUpdate("123456789012"))
                .thenReturn(Optional.of(account));
    }

    @Test
    void withdrawDeductsBalanceAndPersistsAuditRecord() {
        when(transactionRepository.sumAmountForAccountAndTypeBetween(
                eq(null), eq(TransactionType.WITHDRAWAL), eq(TransactionStatus.SUCCESS), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        atmService.withdraw("123456789012", new AmountRequest(new BigDecimal("250.00")));

        assertEquals(new BigDecimal("750.00"), account.getBalance());
        ArgumentCaptor<com.atm.management.entity.BankTransaction> transaction =
                ArgumentCaptor.forClass(com.atm.management.entity.BankTransaction.class);
        verify(transactionRepository).save(transaction.capture());
        assertEquals(TransactionType.WITHDRAWAL, transaction.getValue().getType());
        assertEquals(new BigDecimal("250.00"), transaction.getValue().getAmount());
    }

    @Test
    void withdrawRejectsInsufficientBalanceWithoutSavingTransaction() {
        when(transactionRepository.sumAmountForAccountAndTypeBetween(
                eq(null), eq(TransactionType.WITHDRAWAL), eq(TransactionStatus.SUCCESS), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        ApiException exception = assertThrows(ApiException.class,
                () -> atmService.withdraw("123456789012", new AmountRequest(new BigDecimal("1500.00"))));

        assertEquals("INSUFFICIENT_BALANCE", exception.getCode());
        assertEquals(new BigDecimal("1000.00"), account.getBalance());
        verify(transactionRepository, never()).save(any());
    }
}