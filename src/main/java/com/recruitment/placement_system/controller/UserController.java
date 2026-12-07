package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.dto.ApiResponse;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthService authService;

    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getProfile() {
        String email = SecurityUtils.getCurrentEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setPassword(null);
        return ResponseEntity.ok(user);
    }

    @PostMapping("/verify/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','TPO')")
    public ResponseEntity<ApiResponse> verifyProfile(@PathVariable Long userId) {
        return ResponseEntity.ok(authService.verifyProfile(userId));
    }
}
