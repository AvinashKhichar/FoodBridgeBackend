package com.foodbridgebackend.service;

import com.foodbridgebackend.model.PasswordResetToken;
import com.foodbridgebackend.model.RefreshToken;
import com.foodbridgebackend.model.User;
import com.foodbridgebackend.repository.PasswordResetTokenRepository;
import com.foodbridgebackend.repository.RefreshTokenRepository;
import com.foodbridgebackend.repository.UserRepository;
import com.foodbridgebackend.security.HashEncoder;
import com.foodbridgebackend.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.*;

import com.foodbridgebackend.security.PasswordPolicy;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

@Service
public class AuthService {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final HashEncoder hashEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final String resetBaseUrl;

    public record TokenPair(String accessToken, String refreshToken) {}

    public AuthService(
            JwtService jwtService,
            UserRepository userRepository,
            HashEncoder hashEncoder,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailService emailService,
            @Value("${app.auth.reset-password-url:https://foodbridgebackend-1.onrender.com/auth/reset-password}") String resetBaseUrl
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.hashEncoder = hashEncoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
        this.resetBaseUrl = resetBaseUrl;
    }

    public User register(String name, String username, String email, String password) {

        // Validate required fields
        if (name == null || name.isBlank()
                || username == null || username.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "All fields are required"
            );
        }

        PasswordPolicy.validate(password);

        String normalizedName = name.trim();
        String normalizedUsername = username.trim().toLowerCase();
        String normalizedEmail = email.trim().toLowerCase();

        // Check duplicate email
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email is already registered"
            );
        }

        // Check duplicate username
        if (userRepository.findByUsername(normalizedUsername).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Username is already taken"
            );
        }

        User user = new User();
        user.setName(normalizedName);
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setHashedPassword(hashEncoder.encode(password));

        return userRepository.save(user);
    }

    public TokenPair login(String email, String password) {

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid credentials"));

        if (!hashEncoder.matches(password, user.getHashedPassword())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        if (user.getId() == null) {
            throw new IllegalStateException("User ID is missing");
        }

        String userId = user.getId().toHexString();

        String accessToken = jwtService.generateAccessToken(userId);
        String refreshToken = jwtService.generateRefreshToken(userId);

        storeRefreshToken(user.getId(), refreshToken);

        return new TokenPair(accessToken, refreshToken);
    }

    @Transactional
    public TokenPair refreshToken(String refreshToken) {
        if (!jwtService.isRefreshTokenValid(refreshToken)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }

        String userId = jwtService.extractUserId(refreshToken);
        User user = userRepository.findById(new ObjectId(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        String hashed = hashToken(refreshToken);
        refreshTokenRepository.findByUserIdAndHashedToken(user.getId(), hashed)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token not recognized"));

        refreshTokenRepository.deleteByUserIdAndHashedToken(user.getId(), hashed);

        String newAccessToken = jwtService.generateAccessToken(userId);
        String newRefreshToken = jwtService.generateRefreshToken(userId);
        storeRefreshToken(user.getId(), newRefreshToken);

        return new TokenPair(newAccessToken, newRefreshToken);
    }

    public void requestPasswordReset(String email) {


        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (user == null) {
            return;
        }

        List<PasswordResetToken> activeTokens = passwordResetTokenRepository.findAllByUserIdAndUsedFalse(user.getId());
        for (PasswordResetToken existing : activeTokens) {
            existing.setUsed(true);
        }
        if (!activeTokens.isEmpty()) {
            passwordResetTokenRepository.saveAll(activeTokens);
        }

        String rawToken = UUID.randomUUID().toString();
        String hashed = hashToken(rawToken);

        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(user.getId());
        token.setHashedToken(hashed);
        token.setExpiresAt(Instant.now().plusSeconds(15 * 60));
        token.setUsed(false);
        passwordResetTokenRepository.save(token);

        String resetLink = resetBaseUrl + "?token=" + rawToken;
        emailService.sendResetEmail(user.getEmail(), resetLink);
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        PasswordPolicy.validate(newPassword);

        String hashed = hashToken(rawToken);
        PasswordResetToken tokenEntity = passwordResetTokenRepository.findByHashedToken(hashed)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid reset token"));

        if (tokenEntity.isUsed() || tokenEntity.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reset token expired or already used");
        }

        User user = userRepository.findById(tokenEntity.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        user.setHashedPassword(hashEncoder.encode(newPassword));
        userRepository.save(user);

        tokenEntity.setUsed(true);
        passwordResetTokenRepository.save(tokenEntity);
    }

    private void storeRefreshToken(ObjectId userId, String rawRefreshToken) {
        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setHashedToken(hashToken(rawRefreshToken));
        token.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenValidityMs()));
        refreshTokenRepository.save(token);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}