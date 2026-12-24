package com.atm.management.controller;

import com.atm.management.dto.AmountRequest;
import com.atm.management.dto.OperationResponse;
import com.atm.management.dto.TransactionResponse;
import com.atm.management.dto.TransferRequest;
import com.atm.management.entity.TransactionType;
import com.atm.management.service.AtmService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Validated
@RestController
@RequestMapping("/api/atm")
@Tag(name = "ATM Operations")
@SecurityRequirement(name = "Bearer Authentication")
public class AtmController {

    private final AtmService atmService;

    public AtmController(AtmService atmService) {
        this.atmService = atmService;
    }

    @PostMapping("/withdraw")
    @Operation(summary = "Withdraw cash", description = "Withdraws cash subject to balance, status, per-transaction and daily limits.")
    @ApiResponse(responseCode = "200", description = "Withdrawal completed")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    @ApiResponse(responseCode = "423", description = "Account is blocked", content = @Content)
    @ApiResponse(responseCode = "422", description = "Insufficient balance", content = @Content)
    public OperationResponse withdraw(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AmountRequest request) {
        return atmService.withdraw(principal.getUsername(), request);
    }

    @PostMapping("/deposit")
    @Operation(summary = "Deposit cash", description = "Adds a positive amount and records the deposit.")
    @ApiResponse(responseCode = "200", description = "Deposit completed")
    @ApiResponse(responseCode = "400", description = "Invalid amount", content = @Content)
    public OperationResponse deposit(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AmountRequest request) {
        return atmService.deposit(principal.getUsername(), request);
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transfer funds", description = "Moves funds atomically and records debit and credit entries sharing a reference.")
    @ApiResponse(responseCode = "200", description = "Transfer completed")
    @ApiResponse(responseCode = "400", description = "Invalid recipient or amount", content = @Content)
    @ApiResponse(responseCode = "422", description = "Insufficient balance", content = @Content)
    public OperationResponse transfer(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody TransferRequest request) {
        return atmService.transfer(principal.getUsername(), request);
    }

    @GetMapping("/transactions")
    @Operation(summary = "Get transaction history", description = "Returns the authenticated customer's paged, newest-first transaction history.")
    @ApiResponse(responseCode = "200", description = "Transactions returned")
    @ApiResponse(responseCode = "400", description = "Invalid filter or pagination", content = @Content)
    public Page<TransactionResponse> transactions(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return atmService.getTransactions(principal.getUsername(), type, from, to,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "transactionDate")));
    }
}