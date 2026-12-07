package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.ResumeAtsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ats")
@CrossOrigin(origins = "*")
public class ResumeAtsController {

    @Autowired
    private ResumeAtsService atsService;

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public ResponseEntity<?> analyzeWithUpload(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long driveId,
            @RequestParam(required = false) String customJd,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        Long resolvedId = studentId != null && !SecurityUtils.hasRole("STUDENT")
                ? studentId
                : SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(atsService.analyze(resolvedId, driveId, customJd, file));
    }

    @PostMapping("/analyze-profile")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public ResponseEntity<?> analyzeSavedResume(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long driveId,
            @RequestParam(required = false) String customJd) {
        Long resolvedId = studentId != null && !SecurityUtils.hasRole("STUDENT")
                ? studentId
                : SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(atsService.analyze(resolvedId, driveId, customJd, null));
    }

    @GetMapping("/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getHistory(@RequestParam(required = false) Long studentId) {
        Long resolvedId = studentId != null && !SecurityUtils.hasRole("STUDENT")
                ? studentId
                : SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(atsService.getHistory(resolvedId));
    }
}
