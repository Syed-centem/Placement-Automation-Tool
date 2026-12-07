package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.dto.ConversionMetrics;
import com.recruitment.placement_system.dto.EligibilityResultDto;
import com.recruitment.placement_system.entity.Application;
import com.recruitment.placement_system.entity.PatDrive;
import com.recruitment.placement_system.entity.Role;
import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.ApplicationService;
import com.recruitment.placement_system.service.EligibilityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/applications")
@CrossOrigin(origins = "*")
public class ApplicationController {

    @Autowired private ApplicationService service;
    @Autowired private PatDriveRepository patDriveRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EligibilityService eligibilityService;

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public Application apply(@RequestBody Application application) {
        if (SecurityUtils.hasRole("STUDENT") && SecurityUtils.getCurrentUserId() != null) {
            application.setStudentId(Math.toIntExact(SecurityUtils.getCurrentUserId()));
        }
        return service.apply(application);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public List<Map<String, Object>> getApplications() {
        return service.getApplications().stream()
                .map(service::toEnrichedApplication)
                .collect(Collectors.toList());
    }

    @GetMapping("/drive/{driveId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public List<Map<String, Object>> getApplicationsByDrive(@PathVariable Long driveId) {
        return service.getApplicationsByDrive(driveId).stream()
                .map(service::toEnrichedApplication)
                .collect(Collectors.toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public Application updateStage(
            @PathVariable int id,
            @RequestParam String stage,
            @RequestParam String status) {
        return service.updateStage(id, stage, status);
    }

    @GetMapping("/eligibility")
    @PreAuthorize("isAuthenticated()")
    public EligibilityResultDto checkEligibility(@RequestParam Long studentId, @RequestParam Long driveId) {
        StudentProfile profile = studentProfileRepository.findByUserId(studentId).orElse(null);
        PatDrive drive = patDriveRepository.findById(driveId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Drive not found"));
        return eligibilityService.evaluate(profile, drive);
    }

    @GetMapping("/eligible-students/{driveId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public List<Map<String, Object>> getEligibleStudentsForDrive(@PathVariable Long driveId) {
        PatDrive drive = patDriveRepository.findById(driveId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Drive not found"));
        Map<Long, StudentProfile> profiles = studentProfileRepository.findAll().stream()
                .filter(p -> p.getUserId() != null)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));

        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT)
                .map(u -> {
                    StudentProfile p = profiles.get(u.getId());
                    EligibilityResultDto res = eligibilityService.evaluate(p, drive);
                    if (!res.isEligible()) return null;
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("studentId", u.getId());
                    m.put("name", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("cgpa", p != null ? p.getCgpa() : "");
                    m.put("department", p != null ? p.getDepartment() : "");
                    m.put("gradYear", p != null ? p.getGradYear() : "");
                    m.put("techSkills", p != null ? p.getTechSkills() : "");
                    m.put("resumeUrl", p != null ? p.getResumeUrl() : "");
                    return m;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ConversionMetrics getOverallMetrics() {
        return service.getConversionMetrics(null);
    }

    @GetMapping("/metrics/{driveId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ConversionMetrics getDriveMetrics(@PathVariable Long driveId) {
        return service.getConversionMetrics(driveId);
    }

    @GetMapping("/student/{studentId}/available")
    @PreAuthorize("isAuthenticated()")
    public List<Map<String, Object>> getAvailableDrives(@PathVariable int studentId) {
        StudentProfile profile = studentProfileRepository.findByUserId((long) studentId).orElse(null);

        List<Application> studentApps = service.getApplicationsByStudent(studentId);
        Set<Long> appliedIds = studentApps.stream()
                .map(Application::getDriveId)
                .collect(Collectors.toSet());

        return patDriveRepository.findAll().stream()
                .filter(this::isVisibleToStudents)
                .filter(d -> !appliedIds.contains(d.getId()))
                .map(d -> {
                    EligibilityResultDto elig = eligibilityService.evaluate(profile, d);
                    Map<String, Object> dto = new LinkedHashMap<>();
                    dto.put("id", d.getId());
                    dto.put("company", d.getCompany());
                    dto.put("role", d.getRole());
                    dto.put("jobType", d.getJobType());
                    dto.put("ctc", d.getCtc());
                    dto.put("stipend", d.getStipend());
                    dto.put("location", d.getLocation());
                    dto.put("companyType", d.getCompanyType());
                    dto.put("offerTier", elig.getOfferTier());
                    dto.put("driveDate", d.getDriveDate());
                    dto.put("driveTime", d.getDriveTime());
                    dto.put("venue", d.getVenue());
                    dto.put("driveMode", d.getDriveMode());
                    dto.put("minCgpa", d.getMinCgpa());
                    dto.put("maxBacklogs", d.getMaxBacklogs());
                    dto.put("tenthPercent", d.getTenthPercent());
                    dto.put("twelfthPercent", d.getTwelfthPercent());
                    dto.put("gapYears", d.getGapYears());
                    dto.put("eligibleBranches", d.getEligibleBranches());
                    dto.put("graduationYear", d.getGraduationYear());
                    dto.put("requiredSkills", d.getRequiredSkills());
                    dto.put("rounds", d.getRounds());
                    dto.put("jobDescription", d.getJobDescription());
                    dto.put("registrationDeadline", d.getRegistrationDeadline());
                    dto.put("jdLink", d.getJdLink());
                    dto.put("bondDetails", d.getBondDetails());
                    dto.put("status", d.getStatus());
                    dto.put("eligible", elig.isEligible());
                    dto.put("eligibilityReason", elig.getSummaryReason());
                    dto.put("failedReasons", elig.getFailedReasons());
                    dto.put("autoFrozen", elig.isAutoFrozen());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @GetMapping("/student/{studentId}/applied")
    @PreAuthorize("isAuthenticated()")
    public List<Map<String, Object>> getAppliedDrives(@PathVariable int studentId) {
        return service.getApplicationsByStudent(studentId).stream()
                .map(application -> patDriveRepository.findById(application.getDriveId())
                        .map(drive -> toAppliedDriveResponse(application, drive))
                        .orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public Map<String, String> deleteApplication(@PathVariable int id) {
        service.deleteApplication(id);
        return Map.of("message", "Application deleted");
    }

    private Map<String, Object> toAppliedDriveResponse(Application application, PatDrive drive) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("applicationId", application.getApplicationId());
        response.put("driveId", drive.getId());
        response.put("company", drive.getCompany());
        response.put("role", drive.getRole());
        response.put("jobType", drive.getJobType());
        response.put("ctc", drive.getCtc());
        response.put("offerTier", drive.getOfferTier());
        response.put("driveDate", drive.getDriveDate());
        response.put("driveTime", drive.getDriveTime());
        response.put("venue", drive.getVenue());
        response.put("minCgpa", drive.getMinCgpa());
        response.put("eligibleBranches", drive.getEligibleBranches());
        response.put("rounds", drive.getRounds());
        response.put("driveStatus", drive.getStatus());
        response.put("stage", application.getStage());
        response.put("kanbanStage", application.getKanbanStage() != null ? application.getKanbanStage() : "APPLIED");
        response.put("status", application.getStatus());
        response.put("applicationStatus", application.getStatus());
        response.put("atsScore", application.getAtsScore());
        response.put("appliedAt", application.getAppliedAt());
        response.put("updatedAt", application.getUpdatedAt());
        return response;
    }

    private boolean isVisibleToStudents(PatDrive drive) {
        String status = drive.getStatus();
        if (status == null || status.isBlank()) return true;
        String normalized = status.trim().toLowerCase(Locale.ROOT);
        return !Set.of("closed", "completed", "archived", "deleted", "cancelled", "canceled", "pending approval", "rejected")
                .contains(normalized);
    }
}
