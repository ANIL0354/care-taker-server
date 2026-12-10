package com.careride.auth.service;

import com.careride.auth.dto.AuthResponse;
import com.careride.auth.dto.ForgotPasswordRequest;
import com.careride.auth.dto.LoginRequest;
import com.careride.auth.dto.MessageResponse;
import com.careride.auth.dto.ResetPasswordRequest;
import com.careride.auth.dto.SignupRequest;
import com.careride.auth.entity.PasswordResetOtp;
import com.careride.auth.mapper.AuthMapper;
import com.careride.auth.repository.AuthRepository;
import com.careride.auth.repository.PasswordResetOtpRepository;
import com.careride.security.JwtService;
import com.careride.user.entity.Role;
import com.careride.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthRepository authRepository;
    private final PasswordResetOtpRepository passwordResetOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthMapper authMapper;
    private final EmailService emailService;

    @Value("${app.password-reset.otp-length:6}")
    private int otpLength;

    @Value("${app.password-reset.otp-expiry-minutes:10}")
    private long otpExpiryMinutes;

    @Value("${app.password-reset.max-attempts:5}")
    private int maxAttempts;

    @Override
    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = normalize(request.email());
        if (authRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }
        User user = authRepository.save(User.builder()
                .name(request.name().trim())
                .email(email)
                .phone(request.phone().trim())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.CARETAKER)
                .build());
        return withToken(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = authRepository.findByEmail(normalize(request.email()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        return withToken(user);
    }

    @Override
    @Transactional
    public MessageResponse requestPasswordReset(ForgotPasswordRequest request) {
        String email = normalize(request.email());
        authRepository.findByEmail(email).ifPresent(user -> {
            passwordResetOtpRepository.invalidateActiveOtps(user.getId());

            String otp = generateOtp();
            LocalDateTime now = LocalDateTime.now();
            passwordResetOtpRepository.save(PasswordResetOtp.builder()
                    .userId(user.getId())
                    .otpHash(passwordEncoder.encode(otp))
                    .expiresAt(now.plusMinutes(otpExpiryMinutes))
                    .used(false)
                    .attempts(0)
                    .createdAt(now)
                    .build());

            emailService.sendPasswordResetOtp(user.getEmail(), otp, otpExpiryMinutes);
        });

        return new MessageResponse("If the email is registered, a password reset OTP has been sent.");
    }

    @Override
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        User user = authRepository.findByEmail(normalize(request.email()))
                .orElseThrow(AuthServiceImpl::invalidOtp);

        PasswordResetOtp otp = passwordResetOtpRepository
                .findFirstByUserIdAndUsedFalseOrderByCreatedAtDesc(user.getId())
                .orElseThrow(AuthServiceImpl::invalidOtp);

        if (otp.getExpiresAt().isBefore(LocalDateTime.now()) || otp.getAttempts() >= maxAttempts) {
            otp.setUsed(true);
            passwordResetOtpRepository.save(otp);
            throw invalidOtp();
        }

        if (!passwordEncoder.matches(request.otp().trim(), otp.getOtpHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            passwordResetOtpRepository.save(otp);
            throw invalidOtp();
        }

        otp.setUsed(true);
        passwordResetOtpRepository.save(otp);

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        authRepository.save(user);

        return new MessageResponse("Password has been reset successfully.");
    }

    private AuthResponse withToken(User user) {
        GrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + user.getRole().name());
        UserDetails userDetails = new org.springframework.security.core.userdetails.User(
                user.getEmail(), user.getPassword(), List.of(authority));
        AuthResponse response = authMapper.toResponse(user);
        return new AuthResponse(jwtService.generateToken(userDetails), response.name(), response.role());
    }

    private String generateOtp() {
        StringBuilder otp = new StringBuilder(otpLength);
        for (int i = 0; i < otpLength; i++) {
            otp.append(SECURE_RANDOM.nextInt(10));
        }
        return otp.toString();
    }

    private static IllegalArgumentException invalidOtp() {
        return new IllegalArgumentException("OTP is invalid or has expired");
    }

    private String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
