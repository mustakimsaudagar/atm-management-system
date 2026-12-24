package com.atm.management.security;

import com.atm.management.entity.Account;
import com.atm.management.entity.AdminUser;
import com.atm.management.repository.AccountRepository;
import com.atm.management.repository.AdminUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountUserDetailsService implements UserDetailsService {

    public static final String ADMIN_SUBJECT_PREFIX = "admin:";

    private final AccountRepository accountRepository;
    private final AdminUserRepository adminUserRepository;

    public AccountUserDetailsService(AccountRepository accountRepository, AdminUserRepository adminUserRepository) {
        this.accountRepository = accountRepository;
        this.adminUserRepository = adminUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username.startsWith(ADMIN_SUBJECT_PREFIX)) {
            String adminUsername = username.substring(ADMIN_SUBJECT_PREFIX.length());
            AdminUser admin = adminUserRepository.findByUsernameIgnoreCase(adminUsername)
                    .orElseThrow(() -> new UsernameNotFoundException("Admin not found"));
            return User.withUsername(ADMIN_SUBJECT_PREFIX + admin.getUsername())
                    .password(admin.getPasswordHash())
                    .roles("ADMIN")
                    .disabled(!admin.isActive())
                    .build();
        }

        Account account = accountRepository.findByAccountNumber(username)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return User.withUsername(account.getAccountNumber())
                .password(account.getPinHash())
                .roles("CUSTOMER")
                .disabled(account.getAccountStatus() != com.atm.management.entity.AccountStatus.ACTIVE)
                .build();
    }
}