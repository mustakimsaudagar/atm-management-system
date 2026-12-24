package com.atm.management.config;

import com.atm.management.entity.AdminUser;
import com.atm.management.repository.AdminUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdminBootstrap(
            AdminUserRepository adminUserRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.bootstrap-username}") String username,
            @Value("${app.admin.bootstrap-password}") String password) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() && password.isBlank()) {
            return;
        }
        if (username.isBlank() || password.isBlank() || password.length() < 12) {
            throw new IllegalStateException(
                    "Set both ATM_ADMIN_USERNAME and ATM_ADMIN_PASSWORD; the password must be at least 12 characters");
        }
        if (!adminUserRepository.existsByUsernameIgnoreCase(username)) {
            adminUserRepository.save(new AdminUser(username.trim(), passwordEncoder.encode(password)));
        }
    }
}