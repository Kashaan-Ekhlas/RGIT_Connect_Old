package com.rgitconnect.auth;

import com.rgitconnect.common.CurrentUserService;
import com.rgitconnect.user.User;
import com.rgitconnect.user.UserRepository;
import com.rgitconnect.service.EmailService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;

@Controller
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final ConfirmationTokenRepository tokenRepository;
    private final PasswordResetCodeRepository passwordResetCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final CurrentUserService currentUserService;
    private final UserDetailsService userDetailsService;

    public AuthController(UserRepository userRepository, ConfirmationTokenRepository tokenRepository, PasswordResetCodeRepository passwordResetCodeRepository, PasswordEncoder passwordEncoder, EmailService emailService, CurrentUserService currentUserService, UserDetailsService userDetailsService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordResetCodeRepository = passwordResetCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.currentUserService = currentUserService;
        this.userDetailsService = userDetailsService;
    }

    @PostMapping("/register")
    @ResponseBody
    public ResponseEntity<?> register(@RequestBody Map<String, String> payload) {
        try {
            String username = payload.get("username");
            String email = payload.get("email");
            String password = payload.get("password");

            if (username == null || email == null || password == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Missing fields"));
            }
            if (userRepository.existsByEmail(email)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Email already registered"));
            }

            tokenRepository.findByPendingEmail(email).ifPresent(tokenRepository::delete);

            String token = generateToken();
            ConfirmationToken ct = new ConfirmationToken();
            ct.setToken(token);
            ct.setPendingUsername(username);
            ct.setPendingEmail(email);
            ct.setPendingPassword(passwordEncoder.encode(password));
            ct.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
            tokenRepository.save(ct);

            // Send confirmation email
            emailService.sendConfirmationEmail(email, username, token);

            return ResponseEntity.ok(Map.of("message", "Registration successful! Please check your email for confirmation link."));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "Registration could not be completed right now. Please try again in a moment."
            ));
        }
    }

    @GetMapping("/confirm")
    public String confirm(@RequestParam("token") String token, HttpServletRequest request) {
        return tokenRepository.findById(token).map(ct -> {
            if (ct.getExpiresAt().isBefore(Instant.now())) {
                tokenRepository.delete(ct);
                return "redirect:/login.html?confirm=expired";
            }

            if (userRepository.existsByEmail(ct.getPendingEmail())) {
                tokenRepository.delete(ct);
                return "redirect:/login.html?error=Email+already+registered";
            }

            User user = new User();
            user.setUsername(ct.getPendingUsername());
            user.setEmail(ct.getPendingEmail());
            user.setPassword(ct.getPendingPassword());
            user.setConfirmed(true);
            userRepository.save(user);
            tokenRepository.delete(ct);

            UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            request.getSession(true).setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    context
            );

            return "redirect:/home.html";
        }).orElse("redirect:/login.html?confirm=invalid");
    }

    @GetMapping("/me")
    @ResponseBody
    public ResponseEntity<?> currentUser() {
        User user = currentUserService.getCurrentUserOrThrow();
        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "email", user.getEmail(),
                "isAdmin", Boolean.TRUE.equals(user.getIsAdmin())
        ));
    }

    @PostMapping("/password-reset/request")
    @ResponseBody
    public ResponseEntity<?> requestPasswordReset(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is required"));
        }

        User user = userRepository.findByEmail(email.trim()).orElse(null);
        if (user == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "No account was found for that email address."));
        }

        passwordResetCodeRepository.findTopByUserEmailOrderByCreatedAtDesc(user.getEmail())
                .ifPresent(passwordResetCodeRepository::delete);

        PasswordResetCode resetCode = new PasswordResetCode();
        resetCode.setUser(user);
        resetCode.setCode(generateNumericCode());
        resetCode.setExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        passwordResetCodeRepository.save(resetCode);

        emailService.sendPasswordResetCode(user.getEmail(), user.getUsername(), resetCode.getCode());
        return ResponseEntity.ok(Map.of("message", "An 8-digit reset code has been sent to your email."));
    }

    @PostMapping("/password-reset/verify")
    @ResponseBody
    public ResponseEntity<?> verifyPasswordResetCode(@RequestBody Map<String, String> payload) {
        PasswordResetCode resetCode = validateResetCode(payload.get("email"), payload.get("code"));
        if (resetCode == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Code invalid"));
        }

        return ResponseEntity.ok(Map.of("message", "Code verified. You can set a new password now."));
    }

    @PostMapping("/password-reset/complete")
    @ResponseBody
    public ResponseEntity<?> completePasswordReset(@RequestBody Map<String, String> payload) {
        String newPassword = payload.get("newPassword");
        if (newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "New password is required"));
        }

        PasswordResetCode resetCode = validateResetCode(payload.get("email"), payload.get("code"));
        if (resetCode == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Code invalid"));
        }

        User user = resetCode.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        passwordResetCodeRepository.delete(resetCode);

        return ResponseEntity.ok(Map.of("message", "Password reset successful. Please sign in again."));
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String generateNumericCode() {
        int value = new SecureRandom().nextInt(100_000_000);
        return String.format("%08d", value);
    }

    private PasswordResetCode validateResetCode(String email, String code) {
        if (email == null || email.isBlank() || code == null || code.isBlank()) {
            return null;
        }

        PasswordResetCode resetCode = passwordResetCodeRepository
                .findTopByUserEmailOrderByCreatedAtDesc(email.trim())
                .orElse(null);
        if (resetCode == null) {
            return null;
        }
        if (!resetCode.getCode().equals(code.trim())) {
            return null;
        }
        if (resetCode.getExpiresAt().isBefore(Instant.now())) {
            passwordResetCodeRepository.delete(resetCode);
            return null;
        }
        return resetCode;
    }
}
