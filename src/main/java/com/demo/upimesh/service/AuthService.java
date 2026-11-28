package com.demo.upimesh.service;

import com.demo.upimesh.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * Handles user registration, login (PIN verification), and bank linking.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Autowired private UserRepository users;
    @Autowired private AccountRepository accounts;

    public record RegisterRequest(
            String name,
            String phone,
            String pin,
            String bankAccount,
            String ifsc
    ) {}

    public record LoginRequest(String vpa, String pin) {}

    public record AuthResult(boolean success, String message, String vpa, String name) {}

    /**
     * Register a new user, create their VPA and seed their wallet.
     */
    @Transactional
    public AuthResult register(RegisterRequest req) {
        if (users.existsByPhone(req.phone())) {
            return new AuthResult(false, "Phone already registered", null, null);
        }

        // Build VPA from first name + payzero
        String baseName = req.name().split("\\s+")[0].toLowerCase()
                .replaceAll("[^a-z0-9]", "");
        String vpa = baseName + "@payzero";

        // If VPA taken, append 4 random digits
        if (users.existsById(vpa)) {
            vpa = baseName + (1000 + new Random().nextInt(8999)) + "@payzero";
        }

        String pinHash = encoder.encode(req.pin());
        User user = new User(vpa, req.name(), req.phone(), pinHash,
                req.bankAccount(), req.ifsc());
        users.save(user);

        // Create account with ₹10,000 simulated starting balance
        if (!accounts.existsById(vpa)) {
            Account account = new Account();
            account.setVpa(vpa);
            account.setHolderName(req.name());
            account.setBalance(new BigDecimal("10000.00"));
            accounts.save(account);
        }

        log.info("Registered new user: {} ({})", vpa, req.name());
        return new AuthResult(true, "Registration successful", vpa, req.name());
    }

    /**
     * Verify PIN and return success/failure.
     */
    public AuthResult login(LoginRequest req) {
        return users.findById(req.vpa()).map(user -> {
            if (encoder.matches(req.pin(), user.getPinHash())) {
                return new AuthResult(true, "OK", user.getVpa(), user.getName());
            }
            return new AuthResult(false, "Invalid PIN", null, null);
        }).orElse(new AuthResult(false, "VPA not found", null, null));
    }

    /**
     * Verify PIN only (for payment confirmation).
     */
    public boolean verifyPin(String vpa, String pin) {
        return users.findById(vpa)
                .map(u -> encoder.matches(pin, u.getPinHash()))
                .orElse(false);
    }

    /**
     * Update push token for real-time notifications.
     */
    @Transactional
    public void updatePushToken(String vpa, String token) {
        users.findById(vpa).ifPresent(u -> {
            u.setPushToken(token);
            users.save(u);
        });
    }

    /**
     * Look up user info by VPA (for QR scan receiver lookup).
     */
    public Optional<User> findByVpa(String vpa) {
        return users.findById(vpa);
    }

    /**
     * Look up user by phone number.
     */
    public Optional<User> findByPhone(String phone) {
        return users.findByPhone(phone);
    }
}
