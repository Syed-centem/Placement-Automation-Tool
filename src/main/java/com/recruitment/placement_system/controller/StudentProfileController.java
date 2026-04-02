package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// ✅ Team 3 - Student profile CRUD
@RestController
@RequestMapping("/api/student")
@CrossOrigin(origins = "*")
public class StudentProfileController {

    @Autowired
    private StudentProfileRepository profileRepository;

    public static String UPLOAD_DIRECTORY = System.getProperty("user.dir") + "/uploads/resumes";

    @PostMapping("/profile")
    public ResponseEntity<?> saveProfile(@RequestBody Map<String, String> body) {
        Long userId = Long.parseLong(body.get("userId"));

        StudentProfile profile = profileRepository.findByUserId(userId)
            .orElse(new StudentProfile());

        profile.setUserId(userId);
        profile.setPhone(body.get("phone"));
        profile.setLinkedin(body.get("linkedin"));
        profile.setAddress(body.get("address"));
        profile.setGradYear(body.get("gradYear"));
        profile.setCgpa(body.get("cgpa"));
        profile.setDepartment(body.get("department"));
        profile.setCollege(body.get("college"));
        profile.setSchool10(body.get("school10"));
        profile.setScore10(body.get("score10"));
        profile.setYear10(body.get("year10"));
        profile.setSchool12(body.get("school12"));
        profile.setScore12(body.get("score12"));
        profile.setYear12(body.get("year12"));
        profile.setDegreeName(body.get("degreeName"));
        profile.setSpecialization(body.get("specialization"));
        profile.setYearDegree(body.get("yearDegree"));
        profile.setAadharNumber(body.get("aadharNumber"));
        profile.setSoftSkills(body.get("softSkills"));
        profile.setTechSkills(body.get("techSkills"));
        
        // Only update resumeUrl if it is explicitly passed in the save profile request,
        // though normally it is updated via the file upload endpoint.
        if (body.containsKey("resumeUrl")) {
            profile.setResumeUrl(body.get("resumeUrl"));
        }

        profileRepository.save(profile);
        return ResponseEntity.ok(Map.of("message", "Profile saved successfully"));
    }

    @GetMapping("/profile/{userId}")
    public ResponseEntity<?> getProfile(@PathVariable Long userId) {
        Optional<StudentProfile> profile = profileRepository.findByUserId(userId);
        if (profile.isPresent()) {
            return ResponseEntity.ok(profile.get());
        }
        return ResponseEntity.ok(Map.of("message", "No profile found"));
    }

    // Import this at the top of your file if it's not there:
    // import org.springframework.web.multipart.MultipartHttpServletRequest;

    @PostMapping(value = "/profile/{userId}/resume")
    public ResponseEntity<?> uploadResume(@PathVariable Long userId, jakarta.servlet.http.HttpServletRequest request) {
        System.out.println(">>> --- NEW UPLOAD REQUEST ---");
        System.out.println(">>> Content-Type: " + request.getContentType());
        
        try {
            // 1. Verify the request is actually a file upload request
            if (request.getContentType() == null || !request.getContentType().toLowerCase().startsWith("multipart/")) {
                System.out.println(">>> ERROR: Request is NOT multipart/form-data. It is: " + request.getContentType());
                return ResponseEntity.badRequest().body(Map.of("message", "Browser sent the wrong data type. Expected multipart/form-data."));
            }

            // 2. Force extract the file
            org.springframework.web.multipart.MultipartHttpServletRequest multipartRequest = (org.springframework.web.multipart.MultipartHttpServletRequest) request;
            org.springframework.web.multipart.MultipartFile file = multipartRequest.getFile("file");

            if (file == null || file.isEmpty()) {
                System.out.println(">>> ERROR: Multipart request parsed, but 'file' is null or empty.");
                return ResponseEntity.badRequest().body(Map.of("message", "The file was not received or is empty."));
            }

            System.out.println(">>> SUCCESS: Received File: " + file.getOriginalFilename() + " (" + file.getSize() + " bytes)");

            // 3. Save the file
            java.nio.file.Path uploadPath = java.nio.file.Paths.get(UPLOAD_DIRECTORY).toAbsolutePath().normalize();
            java.nio.file.Files.createDirectories(uploadPath); 
            
            String filename = userId + "_" + java.util.UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
            java.nio.file.Path targetLocation = uploadPath.resolve(filename);
            
            java.nio.file.Files.copy(file.getInputStream(), targetLocation, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            // 4. Update the database
            StudentProfile profile = profileRepository.findByUserId(userId).orElse(new StudentProfile());
            profile.setUserId(userId);
            profile.setResumeUrl("/uploads/resumes/" + filename); 
            profileRepository.save(profile);

            return ResponseEntity.ok(Map.of("message", "Resume uploaded successfully", "resumeUrl", profile.getResumeUrl()));
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("message", "Server error while saving: " + e.getMessage()));
        }
    }
}