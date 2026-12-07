package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.AssessmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/assessments")
@CrossOrigin(origins = "*")
public class AssessmentController {

    @Autowired
    private AssessmentService assessmentService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> listAssessments() {
        boolean isStaff = SecurityUtils.hasRole("TPO") || SecurityUtils.hasRole("ADMIN");
        return ResponseEntity.ok(assessmentService.listAssessments(isStaff));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getAssessment(@PathVariable Long id) {
        boolean isStaff = SecurityUtils.hasRole("TPO") || SecurityUtils.hasRole("ADMIN");
        return ResponseEntity.ok(assessmentService.getAssessment(id, isStaff));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TPO','ADMIN')")
    public ResponseEntity<?> createAssessment(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(assessmentService.createAssessment(SecurityUtils.getCurrentUserId(), body));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public ResponseEntity<?> submitAssessment(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(assessmentService.submitAssessment(id, SecurityUtils.getCurrentUserId(), body));
    }

    @GetMapping("/my-submissions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> mySubmissions() {
        return ResponseEntity.ok(assessmentService.getStudentSubmissions(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR')")
    public ResponseEntity<?> analytics() {
        return ResponseEntity.ok(assessmentService.getReadinessAnalytics());
    }
}
