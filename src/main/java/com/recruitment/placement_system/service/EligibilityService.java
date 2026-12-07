package com.recruitment.placement_system.service;

import com.recruitment.placement_system.dto.EligibilityResultDto;
import com.recruitment.placement_system.entity.PatDrive;
import com.recruitment.placement_system.entity.StudentProfile;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EligibilityService {

    public String resolveOfferTier(Double ctc) {
        if (ctc == null || ctc < 8.0) return "REGULAR";
        if (ctc < 15.0) return "DREAM";
        return "SUPER_DREAM";
    }

    public EligibilityResultDto evaluate(StudentProfile profile, PatDrive drive) {
        List<String> reasons = new ArrayList<>();
        String driveTier = (drive.getOfferTier() != null && !drive.getOfferTier().isBlank())
                ? drive.getOfferTier()
                : resolveOfferTier(drive.getCtc());

        boolean autoFrozen = false;

        if (profile == null) {
            reasons.add("Complete your Student Profile before applying");
            return new EligibilityResultDto(false, reasons.get(0), reasons, driveTier, false);
        }

        // 1. Placement Auto-Freeze Policy
        double placedCtc = profile.getPlacedCtc() != null ? profile.getPlacedCtc() : 0.0;
        double driveCtc = drive.getCtc() != null ? drive.getCtc() : 0.0;
        String placedTier = profile.getPlacedTier() != null ? profile.getPlacedTier() : "NONE";

        if (Boolean.TRUE.equals(profile.getPlacementFrozen()) || placedCtc > 0.0) {
            if ("SUPER_DREAM".equalsIgnoreCase(placedTier)) {
                autoFrozen = true;
                reasons.add("Auto-Frozen: You already hold a Super-Dream offer (" + profile.getPlacedCompany() + " - " + placedCtc + " LPA)");
            } else if (placedCtc > 0.0 && driveCtc < placedCtc * 2.0) {
                autoFrozen = true;
                reasons.add(String.format(Locale.ROOT,
                        "Auto-Frozen: Placed at %.1f LPA (%s). Policy allows upgrades only >= %.1f LPA (2x CTC)",
                        placedCtc, placedTier, placedCtc * 2.0));
            }
        }

        // 2. CGPA Check
        if (drive.getMinCgpa() != null && drive.getMinCgpa() > 0) {
            Double studentCgpa = parseDoubleSafe(profile.getCgpa());
            if (studentCgpa == null) {
                reasons.add("Missing CGPA (Required: " + drive.getMinCgpa() + ")");
            } else if (studentCgpa < drive.getMinCgpa()) {
                reasons.add("CGPA " + studentCgpa + " is below cutoff " + drive.getMinCgpa());
            }
        }

        // 3. 10th % Check
        if (drive.getTenthPercent() != null && drive.getTenthPercent() > 0) {
            Double score10 = parseDoubleSafe(profile.getScore10());
            if (score10 == null) {
                reasons.add("Missing 10th % (Required: " + drive.getTenthPercent() + "%)");
            } else if (score10 < drive.getTenthPercent()) {
                reasons.add("10th score " + score10 + "% is below " + drive.getTenthPercent() + "%");
            }
        }

        // 4. 12th % Check
        if (drive.getTwelfthPercent() != null && drive.getTwelfthPercent() > 0) {
            Double score12 = parseDoubleSafe(profile.getScore12());
            if (score12 == null) {
                reasons.add("Missing 12th % (Required: " + drive.getTwelfthPercent() + "%)");
            } else if (score12 < drive.getTwelfthPercent()) {
                reasons.add("12th score " + score12 + "% is below " + drive.getTwelfthPercent() + "%");
            }
        }

        // 5. Branch Check
        if (drive.getEligibleBranches() != null && !drive.getEligibleBranches().isBlank()) {
            Set<String> allowed = Arrays.stream(drive.getEligibleBranches().split(","))
                    .map(s -> s.trim().toUpperCase(Locale.ROOT))
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet());
            String dept = profile.getDepartment() != null ? profile.getDepartment().trim().toUpperCase(Locale.ROOT) : "";
            if (dept.isEmpty()) {
                reasons.add("Department missing in profile (Allowed: " + drive.getEligibleBranches() + ")");
            } else if (!allowed.contains(dept)) {
                reasons.add("Branch " + dept + " not in allowed branches (" + drive.getEligibleBranches() + ")");
            }
        }

        // 6. Active Backlogs Check
        if (drive.getMaxBacklogs() != null) {
            int studentBacklogs = profile.getActiveBacklogs() != null ? profile.getActiveBacklogs() : 0;
            if (studentBacklogs > drive.getMaxBacklogs()) {
                reasons.add("Active backlogs (" + studentBacklogs + ") exceed limit (" + drive.getMaxBacklogs() + ")");
            }
        }

        // 7. Gap Years Check
        if (drive.getGapYears() != null) {
            int studentGap = profile.getGapYears() != null ? profile.getGapYears() : 0;
            if (studentGap > drive.getGapYears()) {
                reasons.add("Gap years (" + studentGap + ") exceed allowed (" + drive.getGapYears() + ")");
            }
        }

        // 8. Graduation Year Check
        if (drive.getGraduationYear() != null && drive.getGraduationYear() > 0) {
            Integer studentGradYear = parseIntSafe(profile.getGradYear());
            if (studentGradYear == null) {
                reasons.add("Graduation year missing (Required: " + drive.getGraduationYear() + ")");
            } else if (!studentGradYear.equals(drive.getGraduationYear())) {
                reasons.add("Graduation year " + studentGradYear + " does not match " + drive.getGraduationYear());
            }
        }

        // 9. Mandatory Skill Tags Check
        if (drive.getRequiredSkills() != null && !drive.getRequiredSkills().isBlank()) {
            String combinedSkills = ((profile.getTechSkills() != null ? profile.getTechSkills() : "") + ","
                    + (profile.getSoftSkills() != null ? profile.getSoftSkills() : "")).toLowerCase(Locale.ROOT);
            List<String> missingSkills = Arrays.stream(drive.getRequiredSkills().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .filter(req -> !combinedSkills.contains(req.toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
            if (!missingSkills.isEmpty()) {
                reasons.add("Missing required skill(s): " + String.join(", ", missingSkills));
            }
        }

        boolean eligible = reasons.isEmpty();
        String summary = eligible
                ? "Eligible (" + driveTier.replace('_', ' ') + ")"
                : reasons.get(0);

        return new EligibilityResultDto(eligible, summary, reasons, driveTier, autoFrozen);
    }

    private Double parseDoubleSafe(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            String cleaned = raw.replace("%", "").trim();
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseIntSafe(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
