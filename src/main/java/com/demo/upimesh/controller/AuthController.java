package com.demo.upimesh.controller;

import com.demo.upimesh.model.*;
import com.demo.upimesh.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

/**
 * Auth endpoints for registration, login, PIN verify, and VPA lookup.
 * These are called by the Android app.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private AuthService auth;
    @Autowired private UserRepository users;
    @Autowired private AccountRepository accounts;

    // ---------------------------------------------------------------- REGISTER
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthService.RegisterRequest req) {
        if (req.name() == null || req.phone() == null || req.pin() == null
                || req.bankAccount() == null || req.ifsc() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "All fields required"));
        }
        if (req.pin().length() < 4 || req.pin().length() > 6) {
            return ResponseEntity.badRequest().body(Map.of("error", "PIN must be 4-6 digits"));
        }
        AuthService.AuthResult result = auth.register(req);
        if (!result.success()) {
            return ResponseEntity.badRequest().body(Map.of("error", result.message()));
        }
        return ResponseEntity.ok(Map.of(
                "vpa", result.vpa(),
                "name", result.name(),
                "message", result.message()
        ));
    }

    // ---------------------------------------------------------------- LOGIN
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthService.LoginRequest req) {
        AuthService.AuthResult result = auth.login(req);
        if (!result.success()) {
            return ResponseEntity.status(401).body(Map.of("error", result.message()));
        }
        // Return user + account info
        Account account = accounts.findById(result.vpa()).orElse(null);
        return ResponseEntity.ok(Map.of(
                "vpa", result.vpa(),
                "name", result.name(),
                "balance", account != null ? account.getBalance() : 0,
                "message", "Login successful"
        ));
    }

    // ---------------------------------------------------------------- VERIFY PIN (for payments)
    @PostMapping("/verify-pin")
    public ResponseEntity<?> verifyPin(@RequestBody Map<String, String> body) {
        String vpa = body.get("vpa");
        String pin = body.get("pin");
        if (vpa == null || pin == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "vpa and pin required"));
        }
        boolean ok = auth.verifyPin(vpa, pin);
        return ResponseEntity.ok(Map.of("valid", ok));
    }

    // ---------------------------------------------------------------- LOOKUP VPA (for QR scan)
    @GetMapping("/lookup/{vpa}")
    public ResponseEntity<?> lookup(@PathVariable String vpa) {
        Optional<User> user = auth.findByVpa(vpa);
        if (user.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        // Return only public info (name, vpa) — never return PIN hash or bank details
        return ResponseEntity.ok(Map.of(
                "vpa", user.get().getVpa(),
                "name", user.get().getName()
        ));
    }

    // ---------------------------------------------------------------- PUSH TOKEN
    @PostMapping("/push-token")
    public ResponseEntity<?> updatePushToken(@RequestBody Map<String, String> body) {
        String vpa   = body.get("vpa");
        String token = body.get("token");
        if (vpa == null || token == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "vpa and token required"));
        }
        auth.updatePushToken(vpa, token);
        return ResponseEntity.ok(Map.of("updated", true));
    }

    // ---------------------------------------------------------------- BALANCE
    @GetMapping("/balance/{vpa}")
    public ResponseEntity<?> balance(@PathVariable String vpa) {
        return accounts.findById(vpa)
                .map(a -> ResponseEntity.ok(Map.of(
                        "vpa", a.getVpa(),
                        "balance", a.getBalance(),
                        "holderName", a.getHolderName()
                )))
                .orElse(ResponseEntity.notFound().build());
    }
}
