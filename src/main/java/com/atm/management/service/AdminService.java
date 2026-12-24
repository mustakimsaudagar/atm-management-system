package com.atm.management.service;

import com.atm.management.dto.AdminCustomerResponse;
import com.atm.management.dto.AdminSummaryResponse;
import com.atm.management.dto.TransactionResponse;
import com.atm.management.entity.Account;
import com.atm.management.entity.AccountStatus;
import com.atm.management.entity.BankTransaction;
import com.atm.management.entity.TransactionStatus;
import com.atm.management.entity.TransactionType;
import com.atm.management.exception.ApiException;
import com.atm.management.repository.AccountRepository;
import com.atm.management.repository.CustomerRepository;
import com.atm.management.repository.TransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AdminService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final TransactionRepository transactionRepository;

    public AdminService(
            AccountRepository accountRepository,
            CustomerRepository customerRepository,
            TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public Page<AdminCustomerResponse> getCustomers(String accountNumber, Pageable pageable) {
        Page<Account> accounts = accountNumber == null || accountNumber.isBlank()
                ? accountRepository.findAllBy(pageable)
                : accountRepository.findByAccountNumberContaining(accountNumber.trim(), pageable);
        return accounts.map(this::toCustomerResponse);
    }

    @Transactional(readOnly = true)
    public AdminCustomerResponse getCustomer(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));
        return toCustomerResponse(account);
    }

    @Transactional
    public AdminCustomerResponse setAccountStatus(Long accountId, AccountStatus status) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));
        account.setAccountStatus(status);
        return toCustomerResponse(account);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactions(Pageable pageable) {
        return transactionRepository.findAllBy(pageable).map(this::toTransactionResponse);
    }

    @Transactional(readOnly = true)
    public AdminSummaryResponse getSummary() {
        BigDecimal deposits = transactionRepository.sumAmountByTypeAndStatus(
                TransactionType.DEPOSIT, TransactionStatus.SUCCESS);
        BigDecimal withdrawals = transactionRepository.sumAmountByTypeAndStatus(
                TransactionType.WITHDRAWAL, TransactionStatus.SUCCESS);
        return new AdminSummaryResponse(customerRepository.count(), deposits, withdrawals);
    }

    private AdminCustomerResponse toCustomerResponse(Account account) {
        return new AdminCustomerResponse(account.getId(), account.getCustomer().getId(),
                account.getCustomer().getFullName(), account.getCustomer().getEmail(),
                account.getCustomer().getMobileNumber(), account.getCustomer().getAddress(),
                account.getAccountNumber(), account.getAccountType(), account.getAccountStatus(),
                account.getBalance(), account.getCustomer().getCreatedAt());
    }

    private TransactionResponse toTransactionResponse(BankTransaction transaction) {
        return new TransactionResponse(transaction.getId(), transaction.getAccount().getAccountNumber(),
                transaction.getType(), transaction.getAmount(), transaction.getTransactionDate(),
                transaction.getReferenceNumber(), transaction.getDescription(), transaction.getStatus());
    }
}