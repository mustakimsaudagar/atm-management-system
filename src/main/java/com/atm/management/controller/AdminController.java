package com.atm.management.controller;

import com.atm.management.dto.AdminCustomerResponse;
import com.atm.management.dto.AdminSummaryResponse;
import com.atm.management.dto.TransactionResponse;
import com.atm.management.entity.AccountStatus;
import com.atm.management.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Administration")
@SecurityRequirement(name = "Bearer Authentication")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/customers")
    @Operation(summary = "List customers", description = "Returns customer accounts, optionally filtered by account number.")
    @ApiResponse(responseCode = "200", description = "Customer page returned")
    @ApiResponse(responseCode = "403", description = "ADMIN role required", content = @Content)
    public Page<AdminCustomerResponse> customers(
            @RequestParam(required = false) String accountNumber,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return adminService.getCustomers(accountNumber, PageRequest.of(page, size, Sort.by("id").ascending()));
    }

    @GetMapping("/customers/{accountId}")
    @Operation(summary = "Get account details")
    @ApiResponse(responseCode = "200", description = "Account details returned")
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content)
    public AdminCustomerResponse customer(@PathVariable Long accountId) {
        return adminService.getCustomer(accountId);
    }

    @GetMapping("/transactions")
    @Operation(summary = "List transactions", description = "Returns all transactions, newest first, with pagination.")
    @ApiResponse(responseCode = "200", description = "Transaction page returned")
    public Page<TransactionResponse> transactions(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return adminService.getTransactions(PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "transactionDate")));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get dashboard summary", description = "Returns customer count and successful deposit/withdrawal totals.")
    @ApiResponse(responseCode = "200", description = "Summary returned")
    public AdminSummaryResponse summary() {
        return adminService.getSummary();
    }

    @PutMapping("/accounts/{accountId}/block")
    @Operation(summary = "Block account")
    @ApiResponse(responseCode = "200", description = "Account blocked")
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content)
    public AdminCustomerResponse block(@PathVariable Long accountId) {
        return adminService.setAccountStatus(accountId, AccountStatus.BLOCKED);
    }

    @PutMapping("/accounts/{accountId}/activate")
    @Operation(summary = "Activate account")
    @ApiResponse(responseCode = "200", description = "Account activated")
    @ApiResponse(responseCode = "404", description = "Account not found", content = @Content)
    public AdminCustomerResponse activate(@PathVariable Long accountId) {
        return adminService.setAccountStatus(accountId, AccountStatus.ACTIVE);
    }
}