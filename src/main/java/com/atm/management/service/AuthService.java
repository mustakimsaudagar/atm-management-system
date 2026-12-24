package com.atm.management.service;

import com.atm.management.dto.AdminLoginRequest;
import com.atm.management.dto.LoginRequest;
import com.atm.management.dto.LoginResponse;
import com.atm.management.security.AccountUserDetailsService;
import com.atm.management.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import com.atm.management.exception.ApiException;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public LoginResponse loginCustomer(LoginRequest request) {
        return authenticate(request.accountNumber(), request.pin());
    }

    public LoginResponse loginAdmin(AdminLoginRequest request) {
        String subject = AccountUserDetailsService.ADMIN_SUBJECT_PREFIX + request.username().trim();
        return authenticate(subject, request.password());
    }

    private LoginResponse authenticate(String username, String password) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password));
            return new LoginResponse(jwtService.createToken(authentication), "Bearer", jwtService.getExpirationSeconds());
        } catch (DisabledException exception) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_BLOCKED", "Account is blocked or disabled");
        } catch (AuthenticationException exception) {
            if (exception instanceof AuthenticationServiceException) {
                throw exception;
            }
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Account number or credentials are invalid");
        }
    }
}