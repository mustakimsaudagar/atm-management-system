package com.atm.management.controller;

import com.atm.management.dto.BalanceResponse;
import com.atm.management.dto.ChangePinRequest;
import com.atm.management.dto.CustomerProfileResponse;
import com.atm.management.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer")
@Tag(name = "Customer")
@SecurityRequirement(name = "Bearer Authentication")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get customer profile", description = "Returns only the authenticated customer's non-secret profile.")
    @ApiResponse(responseCode = "200", description = "Profile returned")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    public CustomerProfileResponse profile(@AuthenticationPrincipal UserDetails principal) {
        return customerService.getProfile(principal.getUsername());
    }

    @GetMapping("/balance")
    @Operation(summary = "Check balance", description = "Returns the authenticated customer's account number and available balance.")
    @ApiResponse(responseCode = "200", description = "Balance returned")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    public BalanceResponse balance(@AuthenticationPrincipal UserDetails principal) {
        return customerService.getBalance(principal.getUsername());
    }

    @PutMapping("/change-pin")
    @Operation(summary = "Change ATM PIN", description = "Checks the current PIN and stores the new PIN as a BCrypt hash.")
    @ApiResponse(responseCode = "204", description = "PIN changed")
    @ApiResponse(responseCode = "400", description = "Invalid or unchanged PIN", content = @Content)
    @ApiResponse(responseCode = "401", description = "Current PIN is invalid", content = @Content)
    public ResponseEntity<Void> changePin(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody ChangePinRequest request) {
        customerService.changePin(principal.getUsername(), request);
        return ResponseEntity.noContent().build();
    }
}