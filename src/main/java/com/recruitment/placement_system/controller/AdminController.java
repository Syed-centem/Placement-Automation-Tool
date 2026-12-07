package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.Role;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatDriveRepository patDriveRepository;

    public static volatile boolean isMaintenanceMode = false;

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN','TPO')")
    public ResponseEntity<?> getStats() {
        List<User> users = userRepository.findAll();

        long students = users.stream().filter(u -> u.getRole() == Role.STUDENT).count();
        long tpos = users.stream().filter(u -> u.getRole() == Role.TPO).count();
        long coordinators = users.stream().filter(u -> u.getRole() == Role.COORDINATOR).count();
        long recruiters = users.stream().filter(u -> u.getRole() == Role.HR || u.getRole() == Role.RECRUITER).count();

        long activeDrives = patDriveRepository.findAll().stream()
                .filter(d -> "Open".equalsIgnoreCase(d.getStatus()))
                .count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalStudents", students);
        stats.put("totalTpos", tpos);
        stats.put("totalCoordinators", coordinators);
        stats.put("totalRecruiters", recruiters);
        stats.put("activeDrives", activeDrives);
        stats.put("totalUsers", users.size());
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN','TPO')")
    public ResponseEntity<?> getAllUsers() {
        List<Map<String, Object>> userList = userRepository.findAll().stream().map(u -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", u.getId());
            row.put("name", u.getFullName() != null ? u.getFullName() : "Unknown");
            row.put("email", u.getEmail());
            row.put("role", u.getRole() != null ? u.getRole().name() : "STUDENT");
            row.put("isVerified", Boolean.TRUE.equals(u.getIsVerified()));
            row.put("status", Boolean.TRUE.equals(u.getIsActive()) ? "Active" : "Inactive");
            return row;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(userList);
    }

    @PutMapping("/users/{id}/toggle-active")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> toggleUserActive(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setIsActive(!Boolean.TRUE.equals(user.getIsActive()));
        userRepository.save(user);
        return ResponseEntity.ok(Map.of(
                "message", "User status updated",
                "isActive", user.getIsActive()
        ));
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found");
        }
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    @GetMapping("/maintenance")
    public ResponseEntity<?> getMaintenanceStatus() {
        return ResponseEntity.ok(Map.of("maintenanceMode", isMaintenanceMode));
    }

    @PostMapping("/maintenance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> toggleMaintenance(@RequestBody Map<String, Boolean> request) {
        if (request.containsKey("status") && request.get("status") != null) {
            isMaintenanceMode = request.get("status");
        }
        return ResponseEntity.ok(Map.of(
                "message", "Maintenance mode updated",
                "maintenanceMode", isMaintenanceMode
        ));
    }
}
