package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.dto.*;
import com.recruitment.placement_system.entity.Role;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.service.ApplicationService;
import com.recruitment.placement_system.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private ApplicationService applicationService;

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.ok(authService.signup(request));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse> verifyOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String otp = body.get("otp");
        if (email == null || email.isBlank() || otp == null || otp.isBlank()) {
            throw new IllegalArgumentException("Email and OTP are required");
        }
        return ResponseEntity.ok(authService.verifyOtp(email, otp));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse> resendOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        return ResponseEntity.ok(authService.resendOtp(email));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request.getRefreshToken()));
    }

    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR','HR','RECRUITER')")
    public ResponseEntity<List<Map<String, Object>>> getStudents() {
        List<Map<String, Object>> students = userRepository.findAll().stream()
                .filter(user -> user.getRole() == Role.STUDENT)
                .map(this::toStudentSummary)
                .collect(Collectors.toList());
        return ResponseEntity.ok(students);
    }

    @DeleteMapping("/students/{id}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR')")
    public ResponseEntity<ApiResponse> deleteStudent(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        if (user.getRole() != Role.STUDENT) {
            throw new RuntimeException("Only student accounts can be deleted from this endpoint");
        }

        studentProfileRepository.findByUserId(id).ifPresent(studentProfileRepository::delete);
        applicationService.deleteApplicationsByStudent(Math.toIntExact(id), user.getEmail());
        userRepository.delete(user);

        return ResponseEntity.ok(new ApiResponse(true, "Student deleted successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(authService.forgotPassword(request));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return ResponseEntity.ok(authService.resetPassword(request));
    }

    private Map<String, Object> toStudentSummary(User user) {
        Map<String, Object> student = new LinkedHashMap<>();
        student.put("id", user.getId());
        student.put("name", user.getFullName());
        student.put("email", user.getEmail());
        student.put("isVerified", user.getIsVerified());
        student.put("isActive", user.getIsActive());
        studentProfileRepository.findByUserId(user.getId()).ifPresent(p -> {
            student.put("cgpa", p.getCgpa());
            student.put("department", p.getDepartment());
            student.put("gradYear", p.getGradYear());
            student.put("verificationStatus", p.getVerificationStatus());
            student.put("placedCompany", p.getPlacedCompany());
            student.put("placedCtc", p.getPlacedCtc());
            student.put("placedTier", p.getPlacedTier());
            student.put("placementFrozen", p.getPlacementFrozen());
        });
        return student;
    }
}
