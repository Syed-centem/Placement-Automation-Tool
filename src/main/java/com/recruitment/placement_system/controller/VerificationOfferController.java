package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.Role;
import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.NotificationService;
import com.recruitment.placement_system.service.OfferVaultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@CrossOrigin(origins = "*")
public class VerificationOfferController {

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private OfferVaultService offerVaultService;
    @Autowired private NotificationService notificationService;

    // ── Student Document Verification Workflow ──────────────────────────────
    @GetMapping("/api/verification/students")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR')")
    public ResponseEntity<?> listStudentVerifications() {
        Map<Long, StudentProfile> profiles = profileRepository.findAll().stream()
                .filter(p -> p.getUserId() != null)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));

        List<Map<String, Object>> result = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT)
                .map(u -> {
                    StudentProfile p = profiles.get(u.getId());
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("userId", u.getId());
                    row.put("name", u.getFullName());
                    row.put("email", u.getEmail());
                    row.put("department", p != null ? p.getDepartment() : "");
                    row.put("gradYear", p != null ? p.getGradYear() : "");
                    row.put("cgpa", p != null ? p.getCgpa() : "");
                    row.put("score10", p != null ? p.getScore10() : "");
                    row.put("score12", p != null ? p.getScore12() : "");
                    row.put("activeBacklogs", p != null ? p.getActiveBacklogs() : 0);
                    row.put("resumeUrl", p != null ? p.getResumeUrl() : null);
                    row.put("marksheet10Url", p != null ? p.getMarksheet10Url() : null);
                    row.put("marksheet12Url", p != null ? p.getMarksheet12Url() : null);
                    row.put("degreeTranscriptUrl", p != null ? p.getDegreeTranscriptUrl() : null);
                    row.put("verificationStatus", p != null && p.getVerificationStatus() != null ? p.getVerificationStatus() : "PENDING");
                    row.put("verificationRemarks", p != null ? p.getVerificationRemarks() : "");
                    row.put("verifiedAt", p != null ? p.getVerifiedAt() : null);
                    row.put("placedCompany", p != null ? p.getPlacedCompany() : null);
                    row.put("placedCtc", p != null ? p.getPlacedCtc() : null);
                    return row;
                }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PutMapping("/api/verification/students/{userId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN')")
    public ResponseEntity<?> updateVerification(
            @PathVariable Long userId,
            @RequestBody Map<String, String> body) {
        User student = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        String status = body.getOrDefault("status", "VERIFIED").trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PENDING", "VERIFIED", "FLAGGED").contains(status)) {
            throw new IllegalArgumentException("Status must be PENDING, VERIFIED, or FLAGGED");
        }
        String remarks = body.getOrDefault("remarks", "");

        StudentProfile profile = profileRepository.findByUserId(userId).orElseGet(() -> {
            StudentProfile np = new StudentProfile();
            np.setUserId(userId);
            return np;
        });
        profile.setVerificationStatus(status);
        profile.setVerificationRemarks(remarks);
        profile.setVerifiedBy(SecurityUtils.getCurrentUserId());
        profile.setVerifiedAt(LocalDateTime.now());
        profileRepository.save(profile);

        notificationService.notifyUser(
                userId,
                student.getEmail(),
                "Academic Verification: " + status,
                "TPO marked your academic records as " + status + (remarks.isBlank() ? "." : ". Remarks: " + remarks),
                "VERIFICATION",
                "/student",
                true
        );

        return ResponseEntity.ok(Map.of(
                "message", "Verification updated to " + status,
                "verificationStatus", status,
                "verificationRemarks", remarks
        ));
    }

    // ── Digital Offer Letter Vault ──────────────────────────────────────────
    @PostMapping(value = "/api/offers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> issueOfferMultipart(
            @RequestParam Long studentId,
            @RequestParam(required = false) Long driveId,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Double ctc,
            @RequestParam(required = false) Double baseSalary,
            @RequestParam(required = false) Double variablePay,
            @RequestParam(required = false) Double joiningBonus,
            @RequestParam(required = false) String joiningDate,
            @RequestParam(required = false) String location,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        return ResponseEntity.ok(offerVaultService.issueOffer(
                SecurityUtils.getCurrentUserId(), studentId, driveId, company, role,
                ctc, baseSalary, variablePay, joiningBonus, joiningDate, location, file));
    }

    @PostMapping(value = "/api/offers/json")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> issueOfferJson(@RequestBody Map<String, Object> body) {
        Long studentId = Long.valueOf(body.get("studentId").toString());
        Long driveId = body.get("driveId") != null && !body.get("driveId").toString().isBlank()
                ? Long.valueOf(body.get("driveId").toString()) : null;
        return ResponseEntity.ok(offerVaultService.issueOffer(
                SecurityUtils.getCurrentUserId(),
                studentId,
                driveId,
                str(body.get("company")),
                str(body.get("role")),
                dbl(body.get("ctc")),
                dbl(body.get("baseSalary")),
                dbl(body.get("variablePay")),
                dbl(body.get("joiningBonus")),
                str(body.get("joiningDate")),
                str(body.get("location")),
                null
        ));
    }

    @GetMapping("/api/offers")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> listAllOffers() {
        return ResponseEntity.ok(offerVaultService.listAllOffers());
    }

    @GetMapping("/api/offers/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> listMyOffers() {
        return ResponseEntity.ok(offerVaultService.listStudentOffers(SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/api/offers/{offerId}/respond")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public ResponseEntity<?> respondToOffer(@PathVariable Long offerId, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(offerVaultService.respondToOffer(
                offerId, SecurityUtils.getCurrentUserId(), body.get("decision")));
    }

    private String str(Object o) { return o != null ? o.toString() : null; }

    private Double dbl(Object o) {
        if (o == null || o.toString().isBlank()) return null;
        try { return Double.parseDouble(o.toString()); } catch (Exception e) { return null; }
    }
}
