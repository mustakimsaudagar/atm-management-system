package com.atm.management.controller;

import com.atm.management.dto.LoginRequest;
import com.atm.management.dto.LoginResponse;
import com.atm.management.dto.RegistrationRequest;
import com.atm.management.dto.CustomerProfileResponse;
import com.atm.management.service.AuthService;
import com.atm.management.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Customer account registration and login")
public class AuthController {

    private final CustomerService customerService;
    private final AuthService authService;

    public AuthController(CustomerService customerService, AuthService authService) {
        this.customerService = customerService;
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a customer", description = "Creates an active account with a securely hashed ATM PIN.")
    @ApiResponse(responseCode = "201", description = "Customer and account created",
            content = @Content(schema = @Schema(implementation = CustomerProfileResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid registration data")
    @ApiResponse(responseCode = "409", description = "Email or mobile number already registered")
    public ResponseEntity<CustomerProfileResponse> register(@Valid @RequestBody RegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Customer login", description = "Authenticates account number and PIN and returns a JWT bearer token.")
    @ApiResponse(responseCode = "200", description = "Login successful",
            content = @Content(schema = @Schema(implementation = LoginResponse.class)))
    @ApiResponse(responseCode = "401", description = "Invalid account number or PIN")
    @ApiResponse(responseCode = "423", description = "Account is blocked")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.loginCustomer(request);
    }
}