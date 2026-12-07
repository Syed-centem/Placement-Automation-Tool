package com.recruitment.placement_system.service;

import com.recruitment.placement_system.dto.ConversionMetrics;
import com.recruitment.placement_system.dto.EligibilityResultDto;
import com.recruitment.placement_system.entity.*;
import com.recruitment.placement_system.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    public static final List<String> KANBAN_STAGES = List.of(
            "APPLIED", "SHORTLISTED", "TEST", "TECH_1", "TECH_2", "HR", "OFFER", "REJECTED"
    );

    @Autowired private ApplicationRepository repository;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private PatDriveRepository patDriveRepository;
    @Autowired private DriveStudentRepository driveStudentRepository;
    @Autowired private ApplicationAuditLogRepository auditLogRepository;
    @Autowired private EligibilityService eligibilityService;
    @Autowired private NotificationService notificationService;
    @Autowired private EmailService emailService;

    @Transactional
    public Application apply(Application application) {
        if (repository.findByStudentIdAndDriveId(application.getStudentId(), application.getDriveId()).isPresent()) {
            throw new IllegalStateException("You have already applied for this drive");
        }

        User student = userRepository.findById((long) application.getStudentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        PatDrive drive = patDriveRepository.findById(application.getDriveId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Drive not found"));

        if (!"Open".equalsIgnoreCase(drive.getStatus())) {
            throw new IllegalStateException("Drive is currently not accepting applications (Status: " + drive.getStatus() + ")");
        }

        StudentProfile profile = profileRepository.findByUserId((long) application.getStudentId()).orElse(null);
        EligibilityResultDto eligibility = eligibilityService.evaluate(profile, drive);
        if (!eligibility.isEligible()) {
            throw new IllegalStateException("Not eligible: " + eligibility.getSummaryReason());
        }

        application.setKanbanStage("APPLIED");
        if (application.getStage() == null || application.getStage().isBlank()) {
            application.setStage("Applied");
        }
        if (application.getStatus() == null || application.getStatus().isBlank()) {
            application.setStatus("Pending");
        }

        Application saved = repository.save(application);

        if (driveStudentRepository.findByDriveIdAndStudentEmail(saved.getDriveId(), student.getEmail()).isEmpty()) {
            DriveStudent driveStudent = new DriveStudent();
            driveStudent.setDriveId(saved.getDriveId());
            driveStudent.setStudentName(student.getFullName());
            driveStudent.setStudentEmail(student.getEmail());
            driveStudent.setRoundIndex(1);
            driveStudent.setStatus("Appeared");
            driveStudentRepository.save(driveStudent);
        }

        logAudit(saved, "NONE", "APPLIED", "Pending", student.getId(), student.getEmail(), "Student applied via One-Click Apply");
        notificationService.notifyUser(
                student.getId(),
                student.getEmail(),
                "Application Submitted: " + drive.getCompany(),
                "Your application for " + drive.getRole() + " at " + drive.getCompany() + " has been submitted.",
                "DRIVE",
                "/student",
                false
        );

        return saved;
    }

    public List<Application> getApplications() {
        return repository.findAll();
    }

    public List<Application> getApplicationsByDrive(Long driveId) {
        return repository.findByDriveId(driveId);
    }

    public List<Application> getApplicationsByStudent(int studentId) {
        return repository.findByStudentId(studentId);
    }

    @Transactional
    public Application updateStage(int id, String stage, String status) {
        Application app = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        String prev = app.getKanbanStage() != null ? app.getKanbanStage() : app.getStage();
        app.setStage(stage);
        app.setStatus(status);
        app.setKanbanStage(mapToKanbanStage(stage, status));
        Application saved = repository.save(app);
        logAudit(saved, prev, saved.getKanbanStage(), status, null, "system", "Stage updated");
        return saved;
    }

    @Transactional
    public Map<String, Object> moveKanbanStage(int applicationId, String targetStage, String note, Long actorUserId, String actorEmail) {
        Application app = repository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        String normalizedTarget = targetStage != null ? targetStage.trim().toUpperCase(Locale.ROOT) : "APPLIED";
        if (!KANBAN_STAGES.contains(normalizedTarget)) {
            throw new IllegalArgumentException("Invalid Kanban stage: " + targetStage);
        }

        String fromStage = app.getKanbanStage() != null ? app.getKanbanStage() : "APPLIED";
        app.setKanbanStage(normalizedTarget);
        app.setStage(humanizeKanbanStage(normalizedTarget));
        app.setStatus(statusForKanbanStage(normalizedTarget));
        if (note != null && !note.isBlank()) {
            app.setNotes(note);
        }
        Application saved = repository.save(app);

        User student = userRepository.findById((long) saved.getStudentId()).orElse(null);
        PatDrive drive = patDriveRepository.findById(saved.getDriveId()).orElse(null);

        if (student != null) {
            List<DriveStudent> dsList = driveStudentRepository.findByDriveIdAndStudentEmail(saved.getDriveId(), student.getEmail());
            int roundIdx = roundIndexForKanbanStage(normalizedTarget);
            String dsStatus = "REJECTED".equals(normalizedTarget) ? "Rejected"
                    : ("OFFER".equals(normalizedTarget) ? "Selected" : "Appeared");
            for (DriveStudent ds : dsList) {
                ds.setRoundIndex(roundIdx);
                ds.setStatus(dsStatus);
            }
            if (!dsList.isEmpty()) {
                driveStudentRepository.saveAll(dsList);
            }

            String company = drive != null ? drive.getCompany() : "Placement Drive";
            String role = drive != null ? drive.getRole() : "Candidate";
            String readableStage = humanizeKanbanStage(normalizedTarget);

            notificationService.notifyUser(
                    student.getId(),
                    student.getEmail(),
                    "Pipeline Update: " + company + " — " + readableStage,
                    "Your application for " + role + " at " + company + " moved from "
                            + humanizeKanbanStage(fromStage) + " to " + readableStage + ".",
                    "PIPELINE",
                    "/student",
                    false
            );
            emailService.sendPipelineStageEmail(student.getEmail(), student.getFullName(), company, role, readableStage, saved.getStatus());
        }

        logAudit(saved, fromStage, normalizedTarget, saved.getStatus(), actorUserId, actorEmail, note);
        return toEnrichedApplication(saved);
    }

    public Map<String, Object> getKanbanBoard(Long driveId) {
        List<Application> apps = driveId != null ? repository.findByDriveId(driveId) : repository.findAll();
        List<Map<String, Object>> cards = apps.stream().map(this::toEnrichedApplication).collect(Collectors.toList());
        List<ApplicationAuditLog> logs = driveId != null
                ? auditLogRepository.findByDriveIdOrderByCreatedAtDesc(driveId)
                : auditLogRepository.findAll().stream()
                    .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                    .limit(40)
                    .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stages", KANBAN_STAGES);
        result.put("cards", cards);
        result.put("auditLogs", logs);
        return result;
    }

    public Map<String, Object> toEnrichedApplication(Application app) {
        User user = userRepository.findById((long) app.getStudentId()).orElse(null);
        StudentProfile profile = profileRepository.findByUserId((long) app.getStudentId()).orElse(null);
        PatDrive drive = patDriveRepository.findById(app.getDriveId()).orElse(null);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("applicationId", app.getApplicationId());
        m.put("studentId", app.getStudentId());
        m.put("driveId", app.getDriveId());
        m.put("company", drive != null ? drive.getCompany() : "Drive #" + app.getDriveId());
        m.put("role", drive != null ? drive.getRole() : "");
        m.put("ctc", drive != null ? drive.getCtc() : null);
        m.put("studentName", user != null ? user.getFullName() : "Student #" + app.getStudentId());
        m.put("studentEmail", user != null ? user.getEmail() : "");
        m.put("cgpa", profile != null ? profile.getCgpa() : "");
        m.put("department", profile != null ? profile.getDepartment() : "");
        m.put("gradYear", profile != null ? profile.getGradYear() : "");
        m.put("resumeUrl", profile != null ? profile.getResumeUrl() : "");
        m.put("verificationStatus", profile != null ? profile.getVerificationStatus() : "PENDING");
        m.put("techSkills", profile != null ? profile.getTechSkills() : "");
        m.put("stage", app.getStage());
        m.put("status", app.getStatus());
        m.put("kanbanStage", app.getKanbanStage() != null ? app.getKanbanStage() : "APPLIED");
        m.put("atsScore", app.getAtsScore());
        m.put("notes", app.getNotes());
        m.put("appliedAt", app.getAppliedAt());
        m.put("updatedAt", app.getUpdatedAt());
        return m;
    }

    public ConversionMetrics getConversionMetrics(Long driveId) {
        List<Application> apps = driveId != null ? repository.findByDriveId(driveId) : repository.findAll();
        long total = apps.size();
        long shortlisted = apps.stream().filter(a -> !Set.of("APPLIED", "REJECTED").contains(safeKanban(a))).count();
        long technical = apps.stream().filter(a -> Set.of("TEST", "TECH_1", "TECH_2", "HR", "OFFER").contains(safeKanban(a))).count();
        long hr = apps.stream().filter(a -> Set.of("HR", "OFFER").contains(safeKanban(a))).count();
        long selected = apps.stream().filter(a -> "OFFER".equals(safeKanban(a)) || "Selected".equalsIgnoreCase(a.getStatus())).count();
        long rejected = apps.stream().filter(a -> "REJECTED".equals(safeKanban(a)) || "Rejected".equalsIgnoreCase(a.getStatus())).count();

        double rate = total > 0 ? Math.round((selected * 1000.0) / total) / 10.0 : 0.0;
        return new ConversionMetrics(total, shortlisted, technical, hr, selected, rejected, rate);
    }

    @Transactional
    public void syncDriveStudentProgress(Long driveId, String studentEmail, int roundIndex, String status) {
        if (studentEmail == null || studentEmail.isBlank()) return;
        userRepository.findByEmail(studentEmail)
                .flatMap(user -> repository.findByStudentIdAndDriveId(Math.toIntExact(user.getId()), driveId))
                .ifPresent(application -> {
                    String prev = application.getKanbanStage();
                    String kanban = "Rejected".equalsIgnoreCase(status) ? "REJECTED"
                            : ("Selected".equalsIgnoreCase(status) && roundIndex >= 3 ? "OFFER"
                            : switch (roundIndex) {
                                case 1 -> "SHORTLISTED";
                                case 2 -> "TEST";
                                case 3 -> "TECH_1";
                                case 4 -> "TECH_2";
                                default -> "HR";
                            });
                    application.setKanbanStage(kanban);
                    application.setStage(humanizeKanbanStage(kanban));
                    application.setStatus(statusForKanbanStage(kanban));
                    repository.save(application);
                    logAudit(application, prev, kanban, application.getStatus(), null, "system", "Synced from funnel");
                });
    }

    @Transactional
    public void deleteApplication(int id) {
        Application application = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        repository.delete(application);
        userRepository.findById((long) application.getStudentId())
                .map(User::getEmail)
                .ifPresent(studentEmail -> {
                    List<DriveStudent> linkedEntries =
                            driveStudentRepository.findByDriveIdAndStudentEmail(application.getDriveId(), studentEmail);
                    if (!linkedEntries.isEmpty()) {
                        driveStudentRepository.deleteAll(linkedEntries);
                    }
                });
    }

    @Transactional
    public void deleteApplicationsByStudent(int studentId, String studentEmail) {
        List<Application> studentApplications = repository.findByStudentId(studentId);
        if (!studentApplications.isEmpty()) repository.deleteAll(studentApplications);
        if (studentEmail != null && !studentEmail.isBlank()) {
            List<DriveStudent> driveStudents = driveStudentRepository.findByStudentEmail(studentEmail);
            if (!driveStudents.isEmpty()) driveStudentRepository.deleteAll(driveStudents);
        }
    }

    private void logAudit(Application app, String fromStage, String toStage, String status,
                          Long actorId, String actorEmail, String note) {
        ApplicationAuditLog log = new ApplicationAuditLog();
        log.setApplicationId(app.getApplicationId());
        log.setDriveId(app.getDriveId());
        log.setStudentId((long) app.getStudentId());
        log.setFromStage(fromStage);
        log.setToStage(toStage);
        log.setStatus(status);
        log.setChangedByUserId(actorId);
        log.setChangedByEmail(actorEmail);
        log.setNote(note);
        auditLogRepository.save(log);
    }

    private String safeKanban(Application a) {
        return a.getKanbanStage() != null ? a.getKanbanStage().toUpperCase(Locale.ROOT) : "APPLIED";
    }

    private String mapToKanbanStage(String stage, String status) {
        if ("Rejected".equalsIgnoreCase(status)) return "REJECTED";
        if ("Selected".equalsIgnoreCase(status)) return "OFFER";
        if (stage == null) return "APPLIED";
        String s = stage.toUpperCase(Locale.ROOT);
        if (KANBAN_STAGES.contains(s)) return s;
        if (s.contains("SHORTLIST")) return "SHORTLISTED";
        if (s.contains("TEST") || s.contains("APTITUDE")) return "TEST";
        if (s.contains("TECH") && s.contains("2")) return "TECH_2";
        if (s.contains("TECH")) return "TECH_1";
        if (s.contains("HR")) return "HR";
        if (s.contains("OFFER")) return "OFFER";
        return "APPLIED";
    }

    public static String humanizeKanbanStage(String stage) {
        if (stage == null) return "Applied";
        return switch (stage.toUpperCase(Locale.ROOT)) {
            case "APPLIED" -> "Applied";
            case "SHORTLISTED" -> "Shortlisted";
            case "TEST" -> "Aptitude / Coding Test";
            case "TECH_1" -> "Technical Interview 1";
            case "TECH_2" -> "Technical Interview 2";
            case "HR" -> "HR Round";
            case "OFFER" -> "Offer Rolled Out";
            case "REJECTED" -> "Rejected";
            default -> stage;
        };
    }

    private String statusForKanbanStage(String stage) {
        return switch (stage) {
            case "APPLIED" -> "Pending";
            case "OFFER" -> "Selected";
            case "REJECTED" -> "Rejected";
            default -> "In Progress";
        };
    }

    private int roundIndexForKanbanStage(String stage) {
        return switch (stage) {
            case "APPLIED" -> 1;
            case "SHORTLISTED" -> 2;
            case "TEST" -> 3;
            case "TECH_1" -> 4;
            case "TECH_2" -> 5;
            case "HR" -> 6;
            case "OFFER" -> 7;
            default -> 1;
        };
    }
}
