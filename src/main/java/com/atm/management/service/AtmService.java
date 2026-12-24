package com.atm.management.service;

import com.atm.management.dto.AmountRequest;
import com.atm.management.dto.OperationResponse;
import com.atm.management.dto.TransactionResponse;
import com.atm.management.dto.TransferRequest;
import com.atm.management.entity.Account;
import com.atm.management.entity.AccountStatus;
import com.atm.management.entity.BankTransaction;
import com.atm.management.entity.TransactionStatus;
import com.atm.management.entity.TransactionType;
import com.atm.management.exception.ApiException;
import com.atm.management.repository.AccountRepository;
import com.atm.management.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class AtmService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BigDecimal maximumWithdrawal;
    private final BigDecimal dailyWithdrawalLimit;

    public AtmService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            @Value("${app.atm.withdrawal.max-per-transaction}") BigDecimal maximumWithdrawal,
            @Value("${app.atm.withdrawal.daily-limit}") BigDecimal dailyWithdrawalLimit) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.maximumWithdrawal = maximumWithdrawal;
        this.dailyWithdrawalLimit = dailyWithdrawalLimit;
    }

    @Transactional
    public OperationResponse withdraw(String accountNumber, AmountRequest request) {
        Account account = lockAccount(accountNumber);
        ensureActive(account);
        BigDecimal amount = request.amount();
        if (amount.compareTo(maximumWithdrawal) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "WITHDRAWAL_LIMIT_EXCEEDED",
                    "Withdrawal exceeds the per-transaction limit");
        }
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        BigDecimal withdrawnToday = transactionRepository.sumAmountForAccountAndTypeBetween(
                account.getId(), TransactionType.WITHDRAWAL, TransactionStatus.SUCCESS, start, end);
        if (withdrawnToday.add(amount).compareTo(dailyWithdrawalLimit) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DAILY_WITHDRAWAL_LIMIT_EXCEEDED",
                    "Withdrawal exceeds the daily limit");
        }
        ensureSufficientBalance(account, amount);
        account.setBalance(account.getBalance().subtract(amount));
        String reference = newReference();
        transactionRepository.save(new BankTransaction(account, TransactionType.WITHDRAWAL, amount, reference,
                "ATM cash withdrawal", TransactionStatus.SUCCESS));
        return new OperationResponse("Withdrawal completed", reference, account.getBalance());
    }

    @Transactional
    public OperationResponse deposit(String accountNumber, AmountRequest request) {
        Account account = lockAccount(accountNumber);
        ensureActive(account);
        account.setBalance(account.getBalance().add(request.amount()));
        String reference = newReference();
        transactionRepository.save(new BankTransaction(account, TransactionType.DEPOSIT, request.amount(), reference,
                "Cash deposit", TransactionStatus.SUCCESS));
        return new OperationResponse("Deposit completed", reference, account.getBalance());
    }

    @Transactional
    public OperationResponse transfer(String senderAccountNumber, TransferRequest request) {
        String receiverAccountNumber = request.receiverAccountNumber();
        if (senderAccountNumber.equals(receiverAccountNumber)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SAME_ACCOUNT_TRANSFER",
                    "A transfer cannot be made to the same account");
        }

        Account firstLocked;
        Account secondLocked;
        if (senderAccountNumber.compareTo(receiverAccountNumber) < 0) {
            firstLocked = lockAccount(senderAccountNumber);
            secondLocked = lockAccount(receiverAccountNumber);
        } else {
            firstLocked = lockAccount(receiverAccountNumber);
            secondLocked = lockAccount(senderAccountNumber);
        }
        Account sender = firstLocked.getAccountNumber().equals(senderAccountNumber) ? firstLocked : secondLocked;
        Account receiver = firstLocked.getAccountNumber().equals(receiverAccountNumber) ? firstLocked : secondLocked;

        ensureActive(sender);
        ensureActive(receiver);
        ensureSufficientBalance(sender, request.amount());
        sender.setBalance(sender.getBalance().subtract(request.amount()));
        receiver.setBalance(receiver.getBalance().add(request.amount()));

        String reference = newReference();
        transactionRepository.save(new BankTransaction(sender, TransactionType.TRANSFER, request.amount(), reference,
                "Transfer to account " + receiverAccountNumber, TransactionStatus.SUCCESS));
        transactionRepository.save(new BankTransaction(receiver, TransactionType.TRANSFER, request.amount(), reference,
                "Transfer from account " + senderAccountNumber, TransactionStatus.SUCCESS));
        return new OperationResponse("Transfer completed", reference, sender.getBalance());
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactions(
            String accountNumber, TransactionType type, LocalDate from, LocalDate to, Pageable pageable) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "From date must not be after to date");
        }
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));
        LocalDateTime fromDate = from == null ? null : from.atStartOfDay();
        LocalDateTime toDate = to == null ? null : to.plusDays(1).atStartOfDay();
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "transactionDate"));
        return transactionRepository.searchByAccount(
                account.getId(), type, fromDate, toDate, sortedPageable).map(this::toTransactionResponse);
    }

    private Account lockAccount(String accountNumber) {
        return accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));
    }

    private void ensureActive(Account account) {
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_BLOCKED", "Account is blocked");
        }
    }

    private void ensureSufficientBalance(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_BALANCE",
                    "Available balance is insufficient");
        }
    }

    private String newReference() {
        return UUID.randomUUID().toString();
    }

    private TransactionResponse toTransactionResponse(BankTransaction transaction) {
        return new TransactionResponse(transaction.getId(), transaction.getAccount().getAccountNumber(),
                transaction.getType(), transaction.getAmount(), transaction.getTransactionDate(),
                transaction.getReferenceNumber(), transaction.getDescription(), transaction.getStatus());
    }
}