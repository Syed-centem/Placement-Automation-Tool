package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.Role;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    // ✅ GLOBAL SYSTEM STATE (In-memory for quick toggling)
    public static boolean isMaintenanceMode = false;

    // ── Get System Stats ──────────────────────────────────────────────────────
    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        List<User> users = userRepository.findAll();
        
        long students = users.stream().filter(u -> u.getRole() == Role.STUDENT).count();
        long tpos = users.stream().filter(u -> u.getRole() == Role.TPO).count();
        long coordinators = users.stream().filter(u -> u.getRole() == Role.COORDINATOR).count();
        
        long activeDrives = patDriveRepository.findAll().stream()
            .filter(d -> "Open".equalsIgnoreCase(d.getStatus()))
            .count();

        return ResponseEntity.ok(Map.of(
            "totalStudents", students,
            "totalTpos", tpos,
            "totalCoordinators", coordinators,
            "activeDrives", activeDrives
        ));
    }

    // ── Get All Users ─────────────────────────────────────────────────────────
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        List<Map<String, Object>> userList = userRepository.findAll().stream().map(u -> Map.<String, Object>of(
            "id", u.getId(),
            "name", u.getFullName() != null ? u.getFullName() : "Unknown",
            "email", u.getEmail(),
            "role", u.getRole().name(),
            "status", Boolean.TRUE.equals(u.getIsActive()) ? "Active" : "Inactive"
        )).collect(Collectors.toList());
        
        return ResponseEntity.ok(userList);
    }

    // ── Delete a User ─────────────────────────────────────────────────────────
    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        if (userRepository.existsById(id)) {
            userRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
        }
        return ResponseEntity.badRequest().body(Map.of("message", "User not found"));
    }

    // ── Maintenance Mode Endpoints ────────────────────────────────────────────
    @GetMapping("/maintenance")
    public ResponseEntity<?> getMaintenanceStatus() {
        return ResponseEntity.ok(Map.<String, Object>of("maintenanceMode", isMaintenanceMode));
    }

    @PostMapping("/maintenance")
    public ResponseEntity<?> toggleMaintenance(@RequestBody Map<String, Boolean> request) {
        if (request.containsKey("status")) {
            isMaintenanceMode = request.get("status");
        }
        return ResponseEntity.ok(Map.<String, Object>of(
            "message", "Maintenance mode updated", 
            "maintenanceMode", isMaintenanceMode
        ));
    }
}