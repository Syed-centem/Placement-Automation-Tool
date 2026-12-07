package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.dto.EligibilityResultDto;
import com.recruitment.placement_system.entity.DriveStudent;
import com.recruitment.placement_system.entity.PatDrive;
import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.ApplicationRepository;
import com.recruitment.placement_system.repository.DriveStudentRepository;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.ApplicationService;
import com.recruitment.placement_system.service.EligibilityService;
import com.recruitment.placement_system.service.EmailService;
import com.recruitment.placement_system.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/tpo")
@CrossOrigin(origins = "*")
public class TpoDriveController {

    @Autowired private PatDriveRepository driveRepository;
    @Autowired private DriveStudentRepository driveStudentRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private ApplicationService applicationService;
    @Autowired private EmailService emailService;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EligibilityService eligibilityService;
    @Autowired private NotificationService notificationService;

    @PostMapping("/drive")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> createDrive(@RequestBody PatDrive drive) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (drive.getTpoUserId() == null && currentUserId != null) {
            drive.setTpoUserId(currentUserId);
        }
        boolean isHrOrRecruiter = SecurityUtils.hasRole("HR") || SecurityUtils.hasRole("RECRUITER");
        if (isHrOrRecruiter) {
            drive.setStatus("Pending Approval");
            drive.setCreatedByRole("HR");
        } else {
            if (drive.getStatus() == null || drive.getStatus().isBlank()) {
                drive.setStatus("Open");
            }
            drive.setCreatedByRole("TPO");
        }
        if (drive.getOfferTier() == null || drive.getOfferTier().isBlank()) {
            drive.setOfferTier(eligibilityService.resolveOfferTier(drive.getCtc()));
        }

        PatDrive saved = driveRepository.save(drive);
        if ("Open".equalsIgnoreCase(saved.getStatus()) && Boolean.TRUE.equals(saved.getSendEmailAlert())) {
            notifyEligibleStudents(saved);
        }
        return ResponseEntity.ok(Map.of(
                "message", "Drive created successfully",
                "driveId", saved.getId().toString(),
                "status", saved.getStatus()
        ));
    }

    @PutMapping("/drive/{driveId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> updateDrive(@PathVariable Long driveId, @RequestBody PatDrive updated) {
        PatDrive existing = driveRepository.findById(driveId)
                .orElseThrow(() -> new RuntimeException("Drive not found"));
        existing.setCompany(updated.getCompany() != null ? updated.getCompany() : existing.getCompany());
        existing.setRole(updated.getRole() != null ? updated.getRole() : existing.getRole());
        existing.setCtc(updated.getCtc() != null ? updated.getCtc() : existing.getCtc());
        existing.setLocation(updated.getLocation() != null ? updated.getLocation() : existing.getLocation());
        existing.setMinCgpa(updated.getMinCgpa() != null ? updated.getMinCgpa() : existing.getMinCgpa());
        existing.setMaxBacklogs(updated.getMaxBacklogs() != null ? updated.getMaxBacklogs() : existing.getMaxBacklogs());
        existing.setTenthPercent(updated.getTenthPercent() != null ? updated.getTenthPercent() : existing.getTenthPercent());
        existing.setTwelfthPercent(updated.getTwelfthPercent() != null ? updated.getTwelfthPercent() : existing.getTwelfthPercent());
        existing.setEligibleBranches(updated.getEligibleBranches() != null ? updated.getEligibleBranches() : existing.getEligibleBranches());
        existing.setGraduationYear(updated.getGraduationYear() != null ? updated.getGraduationYear() : existing.getGraduationYear());
        existing.setRequiredSkills(updated.getRequiredSkills() != null ? updated.getRequiredSkills() : existing.getRequiredSkills());
        existing.setJobDescription(updated.getJobDescription() != null ? updated.getJobDescription() : existing.getJobDescription());
        existing.setStatus(updated.getStatus() != null ? updated.getStatus() : existing.getStatus());
        existing.setOfferTier(eligibilityService.resolveOfferTier(existing.getCtc()));
        return ResponseEntity.ok(driveRepository.save(existing));
    }

    @PutMapping("/drive/{driveId}/approve")
    @PreAuthorize("hasAnyRole('TPO','ADMIN')")
    public ResponseEntity<?> approveDrive(@PathVariable Long driveId) {
        PatDrive d = driveRepository.findById(driveId)
                .orElseThrow(() -> new RuntimeException("Drive not found"));
        d.setStatus("Open");
        PatDrive saved = driveRepository.save(d);
        if (Boolean.TRUE.equals(saved.getSendEmailAlert()) || saved.getSendEmailAlert() == null) {
            notifyEligibleStudents(saved);
        }
        return ResponseEntity.ok(Map.of("message", "Drive approved and eligible students notified"));
    }

    @PutMapping("/drive/{driveId}/reject")
    @PreAuthorize("hasAnyRole('TPO','ADMIN')")
    public ResponseEntity<?> rejectDrive(@PathVariable Long driveId) {
        PatDrive d = driveRepository.findById(driveId)
                .orElseThrow(() -> new RuntimeException("Drive not found"));
        d.setStatus("Rejected");
        driveRepository.save(d);
        return ResponseEntity.ok(Map.of("message", "Drive rejected"));
    }

    @GetMapping("/drives/all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getAllDrives() {
        return ResponseEntity.ok(driveRepository.findAll());
    }

    @GetMapping("/drives/{tpoUserId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> getDrives(@PathVariable Long tpoUserId) {
        return ResponseEntity.ok(driveRepository.findByTpoUserId(tpoUserId));
    }

    @DeleteMapping("/drive/{driveId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> deleteDrive(@PathVariable Long driveId) {
        List<DriveStudent> driveStudents = driveStudentRepository.findByDriveId(driveId);
        if (!driveStudents.isEmpty()) driveStudentRepository.deleteAll(driveStudents);
        applicationRepository.deleteAll(applicationRepository.findByDriveId(driveId));
        driveRepository.deleteById(driveId);
        return ResponseEntity.ok(Map.of("message", "Drive deleted"));
    }

    @PostMapping("/drive/student")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> addStudent(@RequestBody Map<String, String> body) {
        DriveStudent s = new DriveStudent();
        s.setDriveId(Long.parseLong(body.get("driveId")));
        s.setStudentName(body.get("studentName"));
        s.setStudentEmail(body.get("studentEmail"));
        s.setRoundIndex(Integer.parseInt(body.getOrDefault("roundIndex", "1")));
        s.setStatus("Appeared");
        return ResponseEntity.ok(Map.of("studentId", driveStudentRepository.save(s).getId().toString()));
    }

    @PutMapping("/drive/student/{studentId}/status")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> updateStatus(@PathVariable Long studentId, @RequestBody Map<String, String> body) {
        DriveStudent s = driveStudentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Drive student entry not found"));
        s.setStatus(body.get("status"));
        driveStudentRepository.save(s);
        applicationService.syncDriveStudentProgress(s.getDriveId(), s.getStudentEmail(), s.getRoundIndex(), s.getStatus());
        return ResponseEntity.ok(Map.of("message", "Status updated"));
    }

    @PostMapping("/drive/student/promote")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> promoteStudent(@RequestBody Map<String, Object> body) {
        Long sourceId = Long.parseLong(body.get("studentId").toString());
        DriveStudent s = driveStudentRepository.findById(sourceId)
                .orElseThrow(() -> new RuntimeException("Drive student entry not found"));
        s.setStatus("Selected");
        driveStudentRepository.save(s);
        DriveStudent next = new DriveStudent();
        next.setDriveId(s.getDriveId());
        next.setStudentName(s.getStudentName());
        next.setStudentEmail(s.getStudentEmail());
        next.setRoundIndex(s.getRoundIndex() + 1);
        next.setStatus("Appeared");
        DriveStudent saved = driveStudentRepository.save(next);
        applicationService.syncDriveStudentProgress(saved.getDriveId(), saved.getStudentEmail(), saved.getRoundIndex(), saved.getStatus());
        return ResponseEntity.ok(Map.of("newStudentId", saved.getId().toString()));
    }

    @GetMapping("/drive/{driveId}/students")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> getStudents(@PathVariable Long driveId) {
        return ResponseEntity.ok(driveStudentRepository.findByDriveId(driveId));
    }

    private void notifyEligibleStudents(PatDrive drive) {
        List<StudentProfile> profiles = studentProfileRepository.findAll();
        for (StudentProfile profile : profiles) {
            EligibilityResultDto res = eligibilityService.evaluate(profile, drive);
            if (res.isEligible() && profile.getUserId() != null) {
                userRepository.findById(profile.getUserId()).ifPresent(u -> {
                    notificationService.notifyUser(
                            u.getId(),
                            u.getEmail(),
                            "New Eligible Drive: " + drive.getCompany(),
                            drive.getCompany() + " is hiring for " + drive.getRole() + " (" + drive.getCtc() + " LPA). You match all eligibility rules!",
                            "DRIVE",
                            "/student",
                            false
                    );
                    emailService.sendDriveNotificationEmail(
                            u.getEmail(), u.getFullName(), drive.getCompany(),
                            drive.getRole(), drive.getDriveDate(), drive.getRegistrationDeadline()
                    );
                });
            }
        }
    }
}
