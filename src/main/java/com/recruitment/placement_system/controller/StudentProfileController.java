package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.PdfExtractionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/student")
@CrossOrigin(origins = "*")
public class StudentProfileController {

    @Autowired
    private StudentProfileRepository profileRepository;

    @Autowired
    private PdfExtractionService pdfExtractionService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @PostMapping("/profile")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN','COORDINATOR')")
    public ResponseEntity<?> saveProfile(@RequestBody Map<String, Object> body) {
        Long userId = body.get("userId") != null
                ? Long.parseLong(body.get("userId").toString())
                : SecurityUtils.getCurrentUserId();

        if (SecurityUtils.hasRole("STUDENT") && !userId.equals(SecurityUtils.getCurrentUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Students can only update their own profile");
        }

        StudentProfile profile = profileRepository.findByUserId(userId).orElse(new StudentProfile());
        profile.setUserId(userId);
        profile.setPhone(str(body.get("phone")));
        profile.setLinkedin(str(body.get("linkedin")));
        profile.setGithubUrl(str(body.get("githubUrl")));
        profile.setPortfolioUrl(str(body.get("portfolioUrl")));
        profile.setAddress(str(body.get("address")));
        profile.setGradYear(str(body.get("gradYear")));
        profile.setCgpa(str(body.get("cgpa")));
        profile.setDepartment(str(body.get("department")));
        profile.setCollege(str(body.get("college")));
        profile.setActiveBacklogs(intVal(body.get("activeBacklogs"), profile.getActiveBacklogs() != null ? profile.getActiveBacklogs() : 0));
        profile.setGapYears(intVal(body.get("gapYears"), profile.getGapYears() != null ? profile.getGapYears() : 0));
        profile.setSchool10(str(body.get("school10")));
        profile.setScore10(str(body.get("score10")));
        profile.setYear10(str(body.get("year10")));
        profile.setSchool12(str(body.get("school12")));
        profile.setScore12(str(body.get("score12")));
        profile.setYear12(str(body.get("year12")));
        profile.setDegreeName(str(body.get("degreeName")));
        profile.setSpecialization(str(body.get("specialization")));
        profile.setYearDegree(str(body.get("yearDegree")));
        profile.setAadharNumber(str(body.get("aadharNumber")));
        profile.setSoftSkills(str(body.get("softSkills")));
        profile.setTechSkills(str(body.get("techSkills")));

        if (body.containsKey("resumeUrl") && body.get("resumeUrl") != null) {
            profile.setResumeUrl(body.get("resumeUrl").toString());
        }

        StudentProfile saved = profileRepository.save(profile);
        return ResponseEntity.ok(Map.of("message", "Profile saved successfully", "profile", saved));
    }

    @GetMapping("/profile/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getProfile(@PathVariable Long userId) {
        Optional<StudentProfile> profile = profileRepository.findByUserId(userId);
        if (profile.isPresent()) {
            return ResponseEntity.ok(profile.get());
        }
        return ResponseEntity.ok(Map.of("message", "No profile found"));
    }

    @PostMapping("/profile/{userId}/resume")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public ResponseEntity<?> uploadResume(@PathVariable Long userId, @RequestParam("file") MultipartFile file) {
        if (SecurityUtils.hasRole("STUDENT") && !userId.equals(SecurityUtils.getCurrentUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Students can only upload their own resume");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a resume file to upload");
        }

        try {
            Path dir = Paths.get(uploadDir, "resumes").toAbsolutePath().normalize();
            Files.createDirectories(dir);

            String original = file.getOriginalFilename() != null ? file.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_") : "resume.pdf";
            String filename = userId + "_" + UUID.randomUUID() + "_" + original;
            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            String extractedText = pdfExtractionService.extractText(file);

            StudentProfile profile = profileRepository.findByUserId(userId).orElse(new StudentProfile());
            profile.setUserId(userId);
            profile.setResumeUrl("/uploads/resumes/" + filename);
            if (extractedText != null && !extractedText.isBlank()) {
                profile.setResumeText(extractedText);
            }
            profileRepository.save(profile);

            return ResponseEntity.ok(Map.of(
                    "message", "Resume uploaded and parsed successfully",
                    "resumeUrl", profile.getResumeUrl(),
                    "extractedCharacters", extractedText != null ? extractedText.length() : 0
            ));
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload resume: " + e.getMessage(), e);
        }
    }

    @PostMapping("/profile/{userId}/marksheet")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public ResponseEntity<?> uploadMarksheet(
            @PathVariable Long userId,
            @RequestParam("type") String type,
            @RequestParam("file") MultipartFile file) {
        if (SecurityUtils.hasRole("STUDENT") && !userId.equals(SecurityUtils.getCurrentUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unauthorized upload");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a document file");
        }

        try {
            Path dir = Paths.get(uploadDir, "marksheets").toAbsolutePath().normalize();
            Files.createDirectories(dir);

            String original = file.getOriginalFilename() != null ? file.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_") : "doc.pdf";
            String filename = userId + "_" + type + "_" + UUID.randomUUID() + "_" + original;
            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            String url = "/uploads/marksheets/" + filename;

            StudentProfile profile = profileRepository.findByUserId(userId).orElse(new StudentProfile());
            profile.setUserId(userId);
            switch (type.toLowerCase()) {
                case "10th" -> profile.setMarksheet10Url(url);
                case "12th" -> profile.setMarksheet12Url(url);
                default -> profile.setDegreeTranscriptUrl(url);
            }
            if (!"VERIFIED".equalsIgnoreCase(profile.getVerificationStatus())) {
                profile.setVerificationStatus("PENDING");
            }
            profileRepository.save(profile);

            return ResponseEntity.ok(Map.of(
                    "message", "Document uploaded successfully",
                    "type", type,
                    "url", url
            ));
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload document: " + e.getMessage(), e);
        }
    }

    private String str(Object v) {
        return v != null ? v.toString() : null;
    }

    private Integer intVal(Object v, Integer fallback) {
        if (v == null || v.toString().isBlank()) return fallback;
        try { return Integer.parseInt(v.toString().trim()); } catch (Exception e) { return fallback; }
    }
}
