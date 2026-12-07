package com.recruitment.placement_system.service;

import com.recruitment.placement_system.dto.ApiResponse;
import com.recruitment.placement_system.dto.AuthResponse;
import com.recruitment.placement_system.dto.ForgotPasswordRequest;
import com.recruitment.placement_system.dto.LoginRequest;
import com.recruitment.placement_system.dto.ResetPasswordRequest;
import com.recruitment.placement_system.dto.SignupRequest;
import com.recruitment.placement_system.entity.Role;
import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    private String generateOtp() {
        return String.format("%06d", secureRandom.nextInt(900000) + 100000);
    }

    public ApiResponse signup(SignupRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            User existing = userRepository.findByEmail(normalizedEmail).orElseThrow();
            if (Boolean.TRUE.equals(existing.getIsVerified())) {
                throw new IllegalStateException("Email already registered. Please login.");
            }
            String otp = generateOtp();
            existing.setPassword(passwordEncoder.encode(request.getPassword()));
            existing.setFullName(request.getFullName().trim());
            existing.setPhoneNumber(request.getPhoneNumber());
            existing.setRole(request.getRole() != null ? request.getRole() : Role.STUDENT);
            existing.setIsActive(false);
            existing.setOtp(otp);
            existing.setOtpExpiry(LocalDateTime.now().plusMinutes(10));
            userRepository.save(existing);

            emailService.sendOtpEmail(normalizedEmail, otp, existing.getFullName());
            return new ApiResponse(true, "OTP sent to " + normalizedEmail + ". Please verify your email.");
        }

        String otp = generateOtp();
        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setRole(request.getRole() != null ? request.getRole() : Role.STUDENT);
        user.setIsVerified(false);
        user.setIsActive(false);
        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(10));

        User saved = userRepository.save(user);
        if (saved.getRole() == Role.STUDENT && studentProfileRepository.findByUserId(saved.getId()).isEmpty()) {
            StudentProfile profile = new StudentProfile();
            profile.setUserId(saved.getId());
            profile.setVerificationStatus("PENDING");
            studentProfileRepository.save(profile);
        }

        emailService.sendOtpEmail(normalizedEmail, otp, saved.getFullName());
        return new ApiResponse(true, "Registration successful! OTP sent to " + normalizedEmail);
    }

    public ApiResponse verifyOtp(String email, String otp) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (Boolean.TRUE.equals(user.getIsVerified())) {
            return new ApiResponse(true, "Account already verified");
        }
        if (user.getOtp() == null || !user.getOtp().equals(otp.trim())) {
            throw new IllegalArgumentException("Invalid OTP");
        }
        if (user.getOtpExpiry() == null || user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("OTP expired. Please request a new OTP.");
        }

        user.setIsVerified(true);
        user.setIsActive(true);
        user.setOtp(null);
        user.setOtpExpiry(null);
        userRepository.save(user);

        emailService.sendWelcomeEmail(normalizedEmail, user.getFullName());
        return new ApiResponse(true, "Email verified successfully");
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        if (!Boolean.TRUE.equals(user.getIsVerified())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not verified. Please verify OTP first.");
        }
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account inactive. Contact administrator.");
        }

        String accessToken = jwtUtil.generateAccessToken(user.getEmail(), user.getId(), user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail(), user.getId(), user.getRole().name());

        return new AuthResponse(
                accessToken,
                refreshToken,
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getIsVerified()
        );
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtUtil.validateToken(refreshToken) || !jwtUtil.isRefreshToken(refreshToken)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
        }

        String email = jwtUtil.getEmailFromToken(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        if (!Boolean.TRUE.equals(user.getIsActive()) || !Boolean.TRUE.equals(user.getIsVerified())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account is not active");
        }

        String newAccess = jwtUtil.generateAccessToken(user.getEmail(), user.getId(), user.getRole().name());
        String newRefresh = jwtUtil.generateRefreshToken(user.getEmail(), user.getId(), user.getRole().name());

        return new AuthResponse(
                newAccess,
                newRefresh,
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getIsVerified()
        );
    }

    public ApiResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String otp = generateOtp();
        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(10));
        userRepository.save(user);

        emailService.sendOtpEmail(user.getEmail(), otp, user.getFullName());
        return new ApiResponse(true, "OTP sent to your email");
    }

    public ApiResponse resetPassword(ResetPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.getOtp() == null || !user.getOtp().equals(request.getOtp().trim())) {
            throw new IllegalArgumentException("Invalid OTP");
        }
        if (user.getOtpExpiry() == null || user.getOtpExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("OTP expired");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setOtp(null);
        user.setOtpExpiry(null);
        userRepository.save(user);

        return new ApiResponse(true, "Password reset successful");
    }

    public ApiResponse resendOtp(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (Boolean.TRUE.equals(user.getIsVerified())) {
            return new ApiResponse(true, "Account already verified. Please login.");
        }

        String otp = generateOtp();
        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(10));
        userRepository.save(user);

        emailService.sendOtpEmail(normalizedEmail, otp, user.getFullName());
        return new ApiResponse(true, "New OTP sent to " + normalizedEmail);
    }

    public ApiResponse verifyProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        user.setIsVerified(true);
        user.setIsActive(true);
        userRepository.save(user);
        return new ApiResponse(true, "Profile verified successfully");
    }
}
