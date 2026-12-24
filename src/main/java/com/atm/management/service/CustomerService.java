package com.atm.management.service;

import com.atm.management.dto.BalanceResponse;
import com.atm.management.dto.ChangePinRequest;
import com.atm.management.dto.CustomerProfileResponse;
import com.atm.management.dto.RegistrationRequest;
import com.atm.management.entity.Account;
import com.atm.management.entity.AccountStatus;
import com.atm.management.entity.Customer;
import com.atm.management.exception.ApiException;
import com.atm.management.repository.AccountRepository;
import com.atm.management.repository.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;

@Service
public class CustomerService {

    private static final long ACCOUNT_NUMBER_RANGE = 900_000_000_000L;
    private static final long ACCOUNT_NUMBER_BASE = 100_000_000_000L;

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public CustomerService(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CustomerProfileResponse register(RegistrationRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedMobile = request.mobileNumber().trim();
        if (customerRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", "Email is already registered");
        }
        if (customerRepository.existsByMobileNumber(normalizedMobile)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_MOBILE", "Mobile number is already registered");
        }

        Customer customer = new Customer(
                request.fullName().trim(), normalizedEmail, normalizedMobile, request.address().trim());
        Account account = new Account(
                customer,
                generateAccountNumber(),
                passwordEncoder.encode(request.pin()),
                request.accountType(),
                AccountStatus.ACTIVE,
                BigDecimal.ZERO.setScale(2));
        customer.setAccount(account);
        customerRepository.save(customer);
        return toProfile(customer, account);
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse getProfile(String accountNumber) {
        Account account = getAccount(accountNumber);
        return toProfile(account.getCustomer(), account);
    }

    @Transactional(readOnly = true)
    public BalanceResponse getBalance(String accountNumber) {
        Account account = getAccount(accountNumber);
        return new BalanceResponse(account.getAccountNumber(), account.getBalance());
    }

    @Transactional
    public void changePin(String accountNumber, ChangePinRequest request) {
        Account account = accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));
        ensureActive(account);
        if (!passwordEncoder.matches(request.currentPin(), account.getPinHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_PIN", "Current PIN is invalid");
        }
        if (passwordEncoder.matches(request.newPin(), account.getPinHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PIN_UNCHANGED", "New PIN must differ from current PIN");
        }
        account.setPinHash(passwordEncoder.encode(request.newPin()));
    }

    @Transactional(readOnly = true)
    public Account getAccount(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found"));
    }

    private String generateAccountNumber() {
        for (int attempt = 0; attempt < 20; attempt++) {
            String accountNumber = Long.toString(ACCOUNT_NUMBER_BASE + secureRandom.nextLong(ACCOUNT_NUMBER_RANGE));
            if (!accountRepository.existsByAccountNumber(accountNumber)) {
                return accountNumber;
            }
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ACCOUNT_NUMBER_UNAVAILABLE",
                "Unable to create an account number; please try again");
    }

    private CustomerProfileResponse toProfile(Customer customer, Account account) {
        return new CustomerProfileResponse(
                customer.getId(), customer.getFullName(), customer.getEmail(), customer.getMobileNumber(),
                customer.getAddress(), account.getAccountNumber(), account.getAccountType(),
                account.getAccountStatus(), customer.getCreatedAt());
    }

    private void ensureActive(Account account) {
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_BLOCKED", "Account is blocked");
        }
    }
}