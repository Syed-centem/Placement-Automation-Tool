package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/api/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "PAT Career OS"));
    }

    @GetMapping("/api/notifications")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> myNotifications() {
        Long userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(Map.of(
                "unreadCount", notificationService.getUnreadCount(userId),
                "items", notificationService.getUserNotifications(userId)
        ));
    }

    @PutMapping("/api/notifications/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> markRead(@PathVariable Long id) {
        notificationService.markAsRead(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(Map.of("message", "Marked as read"));
    }

    @PutMapping("/api/notifications/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> markAllRead() {
        notificationService.markAllAsRead(SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }
}
