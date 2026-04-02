package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.DriveStudent;
import com.recruitment.placement_system.entity.PatDrive;
import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.ApplicationRepository;
import com.recruitment.placement_system.repository.DriveStudentRepository;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.service.ApplicationService;
import com.recruitment.placement_system.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    // ── Create Drive ────────────────────────────────────────────
    @PostMapping("/drive")
    public ResponseEntity<?> createDrive(@RequestBody PatDrive drive) {
        if (drive.getStatus() == null || drive.getStatus().isEmpty()) {
            drive.setStatus("Open");
        }
        PatDrive saved = driveRepository.save(drive);

        // ✅ ONLY send email immediately if the drive is created as "Open" (e.g., by the TPO)
        if ("Open".equalsIgnoreCase(saved.getStatus()) && Boolean.TRUE.equals(saved.getSendEmailAlert())) {
            sendDriveEmails(saved);
        }

        return ResponseEntity.ok(Map.of("message", "Drive created successfully", "driveId", saved.getId().toString()));
    }

    // ── Approve a Pending Drive ────────────────────────────────────────────
    @PutMapping("/drive/{driveId}/approve")
    public ResponseEntity<?> approveDrive(@PathVariable Long driveId) {
        return driveRepository.findById(driveId).map(d -> {
            d.setStatus("Open");
            PatDrive saved = driveRepository.save(d);
            
            // ✅ Fire emails NOW because the TPO has officially approved it!
            if (Boolean.TRUE.equals(saved.getSendEmailAlert())) {
                sendDriveEmails(saved);
            }
            return ResponseEntity.ok(Map.of("message", "Drive approved and students notified"));
        }).orElse(ResponseEntity.notFound().build());
    }

    // ── Reject a Pending Drive ────────────────────────────────────────────
    @PutMapping("/drive/{driveId}/reject")
    public ResponseEntity<?> rejectDrive(@PathVariable Long driveId) {
        return driveRepository.findById(driveId).map(d -> {
            d.setStatus("Rejected");
            driveRepository.save(d);
            return ResponseEntity.ok(Map.of("message", "Drive rejected"));
        }).orElse(ResponseEntity.notFound().build());
    }

    // ── Get ALL Drives in the System (For TPO Master View) ───────────────
    @GetMapping("/drives/all")
    public ResponseEntity<?> getAllDrives() {
        return ResponseEntity.ok(driveRepository.findAll());
    }

    // ── Get Drives for a Specific User (For HR View) ──────────────────────────
    @GetMapping("/drives/{tpoUserId}")
    public ResponseEntity<?> getDrives(@PathVariable Long tpoUserId) {
        return ResponseEntity.ok(driveRepository.findByTpoUserId(tpoUserId));
    }

    // ── Helper: Fire Emails in Background Thread ──────────────────────────────
    private void sendDriveEmails(PatDrive drive) {
        new Thread(() -> {
            List<StudentProfile> allStudents = studentProfileRepository.findAll();
            for (StudentProfile profile : allStudents) {
                if (isEligible(profile, drive)) {
                    Optional<User> userOpt = userRepository.findById(profile.getUserId());
                    if (userOpt.isPresent()) {
                        User u = userOpt.get();
                        emailService.sendDriveNotificationEmail(u.getEmail(), u.getFullName(), drive.getCompany(), drive.getRole(), drive.getDriveDate(), drive.getRegistrationDeadline());
                    }
                }
            }
        }).start();
    }

    private boolean isEligible(StudentProfile profile, PatDrive drive) {
        if (drive.getEligibleBranches() != null && !drive.getEligibleBranches().trim().isEmpty()) {
            if (profile.getDepartment() == null || profile.getDepartment().trim().isEmpty() || !drive.getEligibleBranches().contains(profile.getDepartment())) return false;
        }
        if (drive.getMinCgpa() != null && drive.getMinCgpa() > 0) {
            if (profile.getCgpa() == null || profile.getCgpa().trim().isEmpty()) return false;
            try {
                if (Double.parseDouble(profile.getCgpa()) < drive.getMinCgpa()) return false;
            } catch (NumberFormatException e) { return false; }
        }
        return true; 
    }

    // ── Delete Drive ──────────────────────────────────────────────────────────
    @DeleteMapping("/drive/{driveId}")
    public ResponseEntity<?> deleteDrive(@PathVariable Long driveId) {
        List<DriveStudent> driveStudents = driveStudentRepository.findByDriveId(driveId);
        if (!driveStudents.isEmpty()) driveStudentRepository.deleteAll(driveStudents);
        applicationRepository.deleteAll(applicationRepository.findByDriveId(driveId));
        driveRepository.deleteById(driveId);
        return ResponseEntity.ok(Map.of("message", "Drive deleted"));
    }

    // ── Student Flow (Add, Update Status, Promote, Get) ───────────────────────
    @PostMapping("/drive/student")
    public ResponseEntity<?> addStudent(@RequestBody Map<String, String> body) {
        DriveStudent s = new DriveStudent();
        s.setDriveId(Long.parseLong(body.get("driveId")));
        s.setStudentName(body.get("studentName"));
        s.setStudentEmail(body.get("studentEmail"));
        s.setRoundIndex(Integer.parseInt(body.get("roundIndex")));
        s.setStatus("Appeared");
        return ResponseEntity.ok(Map.of("studentId", driveStudentRepository.save(s).getId().toString()));
    }

    @PutMapping("/drive/student/{studentId}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long studentId, @RequestBody Map<String, String> body) {
        return driveStudentRepository.findById(studentId).map(s -> {
            s.setStatus(body.get("status"));
            driveStudentRepository.save(s);
            applicationService.syncDriveStudentProgress(s.getDriveId(), s.getStudentEmail(), s.getRoundIndex(), s.getStatus());
            return ResponseEntity.ok(Map.of("message", "Status updated"));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/drive/student/promote")
    public ResponseEntity<?> promoteStudent(@RequestBody Map<String, String> body) {
        Long sourceId = Long.parseLong(body.get("studentId"));
        return driveStudentRepository.findById(sourceId).map(s -> {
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
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/drive/{driveId}/students")
    public ResponseEntity<?> getStudents(@PathVariable Long driveId) {
        return ResponseEntity.ok(driveStudentRepository.findByDriveId(driveId));
    }
}