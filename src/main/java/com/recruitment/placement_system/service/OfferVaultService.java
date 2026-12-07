package com.recruitment.placement_system.service;

import com.recruitment.placement_system.entity.OfferLetter;
import com.recruitment.placement_system.entity.PatDrive;
import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.OfferLetterRepository;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import com.recruitment.placement_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class OfferVaultService {

    @Autowired private OfferLetterRepository offerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PatDriveRepository driveRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private PdfExtractionService pdfExtractionService;
    @Autowired private EligibilityService eligibilityService;
    @Autowired private NotificationService notificationService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Transactional
    public OfferLetter issueOffer(Long issuerId, Long studentId, Long driveId, String company, String role,
                                  Double ctc, Double baseSalary, Double variablePay, Double joiningBonus,
                                  String joiningDate, String location, MultipartFile file) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        PatDrive drive = driveId != null ? driveRepository.findById(driveId).orElse(null) : null;

        String fileUrl = null;
        String extractedText = "";
        if (file != null && !file.isEmpty()) {
            try {
                Path dir = Paths.get(uploadDir, "offers").toAbsolutePath().normalize();
                Files.createDirectories(dir);
                String safeName = studentId + "_" + UUID.randomUUID() + "_" + file.getOriginalFilename();
                Path target = dir.resolve(safeName);
                Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
                fileUrl = "/uploads/offers/" + safeName;
                extractedText = pdfExtractionService.extractText(file);
            } catch (Exception e) {
                throw new RuntimeException("Failed to store offer PDF: " + e.getMessage(), e);
            }
        }

        // Parse CTC from offer PDF if not explicitly provided
        Double resolvedCtc = ctc;
        if ((resolvedCtc == null || resolvedCtc <= 0) && !extractedText.isBlank()) {
            resolvedCtc = parseCtcFromText(extractedText);
        }
        if ((resolvedCtc == null || resolvedCtc <= 0) && drive != null && drive.getCtc() != null) {
            resolvedCtc = drive.getCtc();
        }
        if (resolvedCtc == null) resolvedCtc = 0.0;

        double resolvedBase = baseSalary != null ? baseSalary : Math.round(resolvedCtc * 0.78 * 100.0) / 100.0;
        double resolvedVar = variablePay != null ? variablePay : Math.round(resolvedCtc * 0.14 * 100.0) / 100.0;
        double resolvedBonus = joiningBonus != null ? joiningBonus : Math.round(resolvedCtc * 0.08 * 100.0) / 100.0;

        OfferLetter offer = new OfferLetter();
        offer.setStudentId(studentId);
        offer.setStudentName(student.getFullName());
        offer.setStudentEmail(student.getEmail());
        offer.setDriveId(driveId);
        offer.setCompany(company != null && !company.isBlank() ? company : (drive != null ? drive.getCompany() : "Partner Company"));
        offer.setRole(role != null && !role.isBlank() ? role : (drive != null ? drive.getRole() : "Software Engineer"));
        offer.setCtc(resolvedCtc);
        offer.setBaseSalary(resolvedBase);
        offer.setVariablePay(resolvedVar);
        offer.setJoiningBonus(resolvedBonus);
        offer.setOfferTier(eligibilityService.resolveOfferTier(resolvedCtc));
        offer.setJoiningDate(joiningDate != null ? joiningDate : "2026-07-01");
        offer.setLocation(location != null && !location.isBlank() ? location : (drive != null ? drive.getLocation() : "Bangalore"));
        offer.setOfferFileUrl(fileUrl);
        offer.setExtractedText(extractedText);
        offer.setStatus("ISSUED");
        offer.setIssuedByUserId(issuerId);

        OfferLetter saved = offerRepository.save(offer);

        notificationService.notifyUser(
                studentId,
                student.getEmail(),
                "Offer Letter Issued: " + saved.getCompany(),
                "Congratulations! " + saved.getCompany() + " has rolled out an offer for " + saved.getRole()
                        + " at " + saved.getCtc() + " LPA (" + saved.getOfferTier() + "). Review and respond in your Offer Vault.",
                "OFFER",
                "/student",
                true
        );
        return saved;
    }

    @Transactional
    public OfferLetter respondToOffer(Long offerId, Long studentId, String decision) {
        OfferLetter offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer letter not found"));

        if (!offer.getStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only respond to your own offers");
        }

        String normalized = decision != null ? decision.trim().toUpperCase() : "";
        if (!"ACCEPTED".equals(normalized) && !"DECLINED".equals(normalized)) {
            throw new IllegalArgumentException("Decision must be ACCEPTED or DECLINED");
        }

        offer.setStatus(normalized);
        offer.setRespondedAt(LocalDateTime.now());
        OfferLetter saved = offerRepository.save(offer);

        if ("ACCEPTED".equals(normalized)) {
            StudentProfile profile = profileRepository.findByUserId(studentId).orElseGet(() -> {
                StudentProfile np = new StudentProfile();
                np.setUserId(studentId);
                return np;
            });
            double currentCtc = profile.getPlacedCtc() != null ? profile.getPlacedCtc() : 0.0;
            if (offer.getCtc() != null && offer.getCtc() >= currentCtc) {
                profile.setPlacedCompany(offer.getCompany());
                profile.setPlacedCtc(offer.getCtc());
                profile.setPlacedTier(offer.getOfferTier());
                if ("SUPER_DREAM".equalsIgnoreCase(offer.getOfferTier())) {
                    profile.setPlacementFrozen(true);
                }
                profileRepository.save(profile);
            }
        }
        return saved;
    }

    public List<OfferLetter> listStudentOffers(Long studentId) {
        return offerRepository.findByStudentIdOrderByIssuedAtDesc(studentId);
    }

    public List<OfferLetter> listAllOffers() {
        return offerRepository.findAllByOrderByIssuedAtDesc();
    }

    private Double parseCtcFromText(String text) {
        Matcher m = Pattern.compile("(\\d{1,2}(?:\\.\\d{1,2})?)\\s*LPA", Pattern.CASE_INSENSITIVE).matcher(text);
        if (m.find()) {
            try { return Double.parseDouble(m.group(1)); } catch (Exception ignored) {}
        }
        return null;
    }
}
