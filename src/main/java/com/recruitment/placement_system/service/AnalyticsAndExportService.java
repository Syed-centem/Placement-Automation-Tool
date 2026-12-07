package com.recruitment.placement_system.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.recruitment.placement_system.entity.*;
import com.recruitment.placement_system.repository.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsAndExportService {

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private PatDriveRepository driveRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private OfferLetterRepository offerLetterRepository;
    @Autowired private AssessmentSubmissionRepository submissionRepository;

    public Map<String, Object> getExecutiveOverview(String branchFilter, String batchFilter, Long driveIdFilter) {
        List<User> studentUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT)
                .collect(Collectors.toList());
        Map<Long, StudentProfile> profileMap = profileRepository.findAll().stream()
                .filter(p -> p.getUserId() != null)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));

        List<User> filteredStudents = studentUsers.stream().filter(u -> {
            StudentProfile p = profileMap.get(u.getId());
            if (branchFilter != null && !branchFilter.isBlank() && !"ALL".equalsIgnoreCase(branchFilter)) {
                if (p == null || p.getDepartment() == null || !branchFilter.equalsIgnoreCase(p.getDepartment())) {
                    return false;
                }
            }
            if (batchFilter != null && !batchFilter.isBlank() && !"ALL".equalsIgnoreCase(batchFilter)) {
                if (p == null || p.getGradYear() == null || !batchFilter.equalsIgnoreCase(p.getGradYear())) {
                    return false;
                }
            }
            return true;
        }).collect(Collectors.toList());

        List<PatDrive> drives = driveRepository.findAll();
        List<Application> applications = driveIdFilter != null
                ? applicationRepository.findByDriveId(driveIdFilter)
                : applicationRepository.findAll();
        List<OfferLetter> offers = driveIdFilter != null
                ? offerLetterRepository.findByDriveIdOrderByIssuedAtDesc(driveIdFilter)
                : offerLetterRepository.findAllByOrderByIssuedAtDesc();

        // Determine placed students via profile.placedCtc > 0 OR accepted offers OR OFFER kanban stage
        Map<Long, Double> studentBestCtc = new LinkedHashMap<>();
        Map<Long, String> studentTier = new LinkedHashMap<>();
        for (User u : filteredStudents) {
            StudentProfile p = profileMap.get(u.getId());
            if (p != null && p.getPlacedCtc() != null && p.getPlacedCtc() > 0) {
                studentBestCtc.put(u.getId(), p.getPlacedCtc());
                studentTier.put(u.getId(), p.getPlacedTier() != null ? p.getPlacedTier() : resolveTier(p.getPlacedCtc()));
            }
        }
        for (OfferLetter o : offers) {
            if ("ACCEPTED".equalsIgnoreCase(o.getStatus()) && o.getStudentId() != null) {
                double ctc = o.getCtc() != null ? o.getCtc() : 0.0;
                studentBestCtc.merge(o.getStudentId(), ctc, Math::max);
                studentTier.putIfAbsent(o.getStudentId(), o.getOfferTier() != null ? o.getOfferTier() : resolveTier(ctc));
            }
        }

        long totalStudents = filteredStudents.size();
        long placedStudents = studentBestCtc.size();
        double placementRate = totalStudents > 0 ? Math.round((placedStudents * 1000.0) / totalStudents) / 10.0 : 0.0;

        List<Double> ctcValues = studentBestCtc.values().stream().filter(v -> v > 0).sorted().collect(Collectors.toList());
        double highestCtc = ctcValues.isEmpty() ? 0.0 : ctcValues.get(ctcValues.size() - 1);
        double avgCtc = ctcValues.isEmpty() ? 0.0 : Math.round(ctcValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 100.0) / 100.0;
        double medianCtc = 0.0;
        if (!ctcValues.isEmpty()) {
            int mid = ctcValues.size() / 2;
            medianCtc = ctcValues.size() % 2 == 0
                    ? (ctcValues.get(mid - 1) + ctcValues.get(mid)) / 2.0
                    : ctcValues.get(mid);
            medianCtc = Math.round(medianCtc * 100.0) / 100.0;
        }

        // Branch-wise stats
        Map<String, List<User>> byBranch = filteredStudents.stream()
                .collect(Collectors.groupingBy(u -> {
                    StudentProfile p = profileMap.get(u.getId());
                    return (p != null && p.getDepartment() != null && !p.getDepartment().isBlank()) ? p.getDepartment() : "Unassigned";
                }));

        List<Map<String, Object>> branchStats = byBranch.entrySet().stream().map(e -> {
            List<User> list = e.getValue();
            long placed = list.stream().filter(u -> studentBestCtc.containsKey(u.getId())).count();
            double bAvg = list.stream()
                    .map(u -> studentBestCtc.get(u.getId()))
                    .filter(Objects::nonNull)
                    .mapToDouble(Double::doubleValue)
                    .average().orElse(0.0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("branch", e.getKey());
            row.put("totalStudents", list.size());
            row.put("placedStudents", placed);
            row.put("placementRate", list.isEmpty() ? 0.0 : Math.round((placed * 1000.0) / list.size()) / 10.0);
            row.put("avgCtc", Math.round(bAvg * 100.0) / 100.0);
            return row;
        }).sorted((a, b) -> Long.compare((Integer) b.get("totalStudents"), (Integer) a.get("totalStudents")))
                .collect(Collectors.toList());

        // Offer-tier distribution
        Map<String, Long> tierCounts = new LinkedHashMap<>();
        tierCounts.put("SUPER_DREAM", studentTier.values().stream().filter("SUPER_DREAM"::equalsIgnoreCase).count());
        tierCounts.put("DREAM", studentTier.values().stream().filter("DREAM"::equalsIgnoreCase).count());
        tierCounts.put("REGULAR", studentTier.values().stream().filter("REGULAR"::equalsIgnoreCase).count());
        tierCounts.put("UNPLACED", Math.max(0, totalStudents - placedStudents));

        List<Map<String, Object>> tierDistribution = tierCounts.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tier", e.getKey().replace('_', ' '));
            m.put("count", e.getValue());
            return m;
        }).collect(Collectors.toList());

        // Company-wise hiring breakdown
        Map<Long, PatDrive> driveMap = drives.stream().collect(Collectors.toMap(PatDrive::getId, d -> d, (a, b) -> a));
        Map<String, Map<String, Object>> companyAgg = new LinkedHashMap<>();
        for (PatDrive d : drives) {
            if ("Rejected".equalsIgnoreCase(d.getStatus())) continue;
            Map<String, Object> row = companyAgg.computeIfAbsent(d.getCompany(), k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("company", k);
                m.put("ctc", d.getCtc() != null ? d.getCtc() : 0.0);
                m.put("applicants", 0L);
                m.put("offers", 0L);
                return m;
            });
            long apps = applications.stream().filter(a -> d.getId().equals(a.getDriveId())).count();
            long offs = applications.stream().filter(a -> d.getId().equals(a.getDriveId())
                    && ("OFFER".equalsIgnoreCase(a.getKanbanStage()) || "Selected".equalsIgnoreCase(a.getStatus()))).count();
            row.put("applicants", (Long) row.get("applicants") + apps);
            row.put("offers", (Long) row.get("offers") + offs);
        }

        // Pipeline stage counts
        List<String> stages = List.of("APPLIED", "SHORTLISTED", "TEST", "TECH_1", "TECH_2", "HR", "OFFER", "REJECTED");
        List<Map<String, Object>> funnelBreakdown = stages.stream().map(st -> {
            long count = applications.stream().filter(a -> st.equalsIgnoreCase(a.getKanbanStage())).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("stage", st);
            m.put("count", count);
            return m;
        }).collect(Collectors.toList());

        // Readiness & Risk Alerts for unplaced students
        Map<Long, Double> avgReadinessByStudent = submissionRepository.findAll().stream()
                .collect(Collectors.groupingBy(AssessmentSubmission::getStudentId,
                        Collectors.averagingDouble(s -> s.getPercentage() != null ? s.getPercentage() : 0.0)));

        List<Map<String, Object>> riskAlerts = new ArrayList<>();
        for (User u : filteredStudents) {
            if (studentBestCtc.containsKey(u.getId())) continue;
            StudentProfile p = profileMap.get(u.getId());
            List<String> flags = new ArrayList<>();
            if (p == null) {
                flags.add("Incomplete profile");
            } else {
                if (p.getResumeUrl() == null || p.getResumeUrl().isBlank()) flags.add("No resume uploaded");
                double cgpa = parseDouble(p.getCgpa(), 0.0);
                if (cgpa > 0 && cgpa < 6.5) flags.add("Low CGPA (" + cgpa + ")");
                if (p.getActiveBacklogs() != null && p.getActiveBacklogs() > 0) flags.add(p.getActiveBacklogs() + " active backlog(s)");
                if (!"VERIFIED".equalsIgnoreCase(p.getVerificationStatus())) flags.add("Docs " + p.getVerificationStatus());
            }
            Double readiness = avgReadinessByStudent.get(u.getId());
            if (readiness != null && readiness < 50.0) {
                flags.add("Low mock score (" + Math.round(readiness) + "%)");
            }
            if (!flags.isEmpty()) {
                Map<String, Object> alert = new LinkedHashMap<>();
                alert.put("studentId", u.getId());
                alert.put("name", u.getFullName());
                alert.put("email", u.getEmail());
                alert.put("department", p != null ? p.getDepartment() : "N/A");
                alert.put("cgpa", p != null ? p.getCgpa() : "N/A");
                alert.put("riskLevel", flags.size() >= 2 ? "HIGH" : "MEDIUM");
                alert.put("reasons", flags);
                riskAlerts.add(alert);
            }
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalStudents", totalStudents);
        response.put("placedStudents", placedStudents);
        response.put("unplacedStudents", Math.max(0, totalStudents - placedStudents));
        response.put("placementRate", placementRate);
        response.put("highestCtc", highestCtc);
        response.put("medianCtc", medianCtc);
        response.put("averageCtc", avgCtc);
        response.put("activeDrives", drives.stream().filter(d -> "Open".equalsIgnoreCase(d.getStatus())).count());
        response.put("totalApplications", applications.size());
        response.put("totalOffers", offers.size());
        response.put("branchStats", branchStats);
        response.put("tierDistribution", tierDistribution);
        response.put("companyBreakdown", new ArrayList<>(companyAgg.values()));
        response.put("funnelBreakdown", funnelBreakdown);
        response.put("riskAlerts", riskAlerts);
        return response;
    }

    public byte[] exportExcelReport(String branchFilter, String batchFilter, Long driveIdFilter) {
        Map<String, Object> overview = getExecutiveOverview(branchFilter, batchFilter, driveIdFilter);
        List<Map<String, Object>> masterRows = buildMasterStudentRows(branchFilter, batchFilter, driveIdFilter);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.INDIGO.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            // Sheet 1: NAAC/NBA Executive Summary
            Sheet summary = workbook.createSheet("NAAC_NBA_Summary");
            String[][] kpis = {
                    {"Report Generated", LocalDate.now().toString()},
                    {"Branch Filter", branchFilter != null ? branchFilter : "ALL"},
                    {"Batch Filter", batchFilter != null ? batchFilter : "ALL"},
                    {"Total Eligible Students", String.valueOf(overview.get("totalStudents"))},
                    {"Total Placed Students", String.valueOf(overview.get("placedStudents"))},
                    {"Placement Percentage", overview.get("placementRate") + "%"},
                    {"Highest CTC (LPA)", String.valueOf(overview.get("highestCtc"))},
                    {"Median CTC (LPA)", String.valueOf(overview.get("medianCtc"))},
                    {"Average CTC (LPA)", String.valueOf(overview.get("averageCtc"))},
                    {"Active Drives", String.valueOf(overview.get("activeDrives"))},
                    {"Total Applications", String.valueOf(overview.get("totalApplications"))}
            };
            for (int i = 0; i < kpis.length; i++) {
                Row r = summary.createRow(i);
                r.createCell(0).setCellValue(kpis[i][0]);
                r.createCell(1).setCellValue(kpis[i][1]);
            }
            summary.autoSizeColumn(0);
            summary.autoSizeColumn(1);

            // Sheet 2: Master Student Sheet
            Sheet master = workbook.createSheet("Master_Student_Placements");
            String[] cols = {"Student ID", "Full Name", "Email", "Branch", "Grad Year", "CGPA",
                    "10th %", "12th %", "Backlogs", "Verification", "Placed Company", "CTC (LPA)", "Offer Tier"};
            Row h = master.createRow(0);
            for (int i = 0; i < cols.length; i++) {
                Cell c = h.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }
            int rowIdx = 1;
            for (Map<String, Object> m : masterRows) {
                Row r = master.createRow(rowIdx++);
                r.createCell(0).setCellValue(String.valueOf(m.get("studentId")));
                r.createCell(1).setCellValue(String.valueOf(m.get("name")));
                r.createCell(2).setCellValue(String.valueOf(m.get("email")));
                r.createCell(3).setCellValue(String.valueOf(m.get("branch")));
                r.createCell(4).setCellValue(String.valueOf(m.get("gradYear")));
                r.createCell(5).setCellValue(String.valueOf(m.get("cgpa")));
                r.createCell(6).setCellValue(String.valueOf(m.get("score10")));
                r.createCell(7).setCellValue(String.valueOf(m.get("score12")));
                r.createCell(8).setCellValue(String.valueOf(m.get("backlogs")));
                r.createCell(9).setCellValue(String.valueOf(m.get("verificationStatus")));
                r.createCell(10).setCellValue(String.valueOf(m.get("placedCompany")));
                r.createCell(11).setCellValue(String.valueOf(m.get("placedCtc")));
                r.createCell(12).setCellValue(String.valueOf(m.get("placedTier")));
            }
            for (int i = 0; i < cols.length; i++) master.autoSizeColumn(i);

            // Sheet 3: Branch-Wise Breakdown
            Sheet branchSheet = workbook.createSheet("Branch_Breakdown");
            String[] bCols = {"Branch", "Total Students", "Placed", "Placement %", "Avg CTC (LPA)"};
            Row bh = branchSheet.createRow(0);
            for (int i = 0; i < bCols.length; i++) {
                Cell c = bh.createCell(i);
                c.setCellValue(bCols[i]);
                c.setCellStyle(headerStyle);
            }
            List<Map<String, Object>> branchStats = (List<Map<String, Object>>) overview.get("branchStats");
            int bRow = 1;
            for (Map<String, Object> bs : branchStats) {
                Row r = branchSheet.createRow(bRow++);
                r.createCell(0).setCellValue(String.valueOf(bs.get("branch")));
                r.createCell(1).setCellValue(String.valueOf(bs.get("totalStudents")));
                r.createCell(2).setCellValue(String.valueOf(bs.get("placedStudents")));
                r.createCell(3).setCellValue(bs.get("placementRate") + "%");
                r.createCell(4).setCellValue(String.valueOf(bs.get("avgCtc")));
            }
            for (int i = 0; i < bCols.length; i++) branchSheet.autoSizeColumn(i);

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Excel report: " + e.getMessage(), e);
        }
    }

    public byte[] exportCsvShortlist(String branchFilter, String batchFilter, Long driveIdFilter) {
        List<Map<String, Object>> rows = buildMasterStudentRows(branchFilter, batchFilter, driveIdFilter);
        StringBuilder sb = new StringBuilder();
        sb.append("StudentID,FullName,Email,Branch,GradYear,CGPA,10th,12th,Backlogs,Verification,PlacedCompany,CTC_LPA,OfferTier\n");
        for (Map<String, Object> r : rows) {
            sb.append(csv(r.get("studentId"))).append(',')
                    .append(csv(r.get("name"))).append(',')
                    .append(csv(r.get("email"))).append(',')
                    .append(csv(r.get("branch"))).append(',')
                    .append(csv(r.get("gradYear"))).append(',')
                    .append(csv(r.get("cgpa"))).append(',')
                    .append(csv(r.get("score10"))).append(',')
                    .append(csv(r.get("score12"))).append(',')
                    .append(csv(r.get("backlogs"))).append(',')
                    .append(csv(r.get("verificationStatus"))).append(',')
                    .append(csv(r.get("placedCompany"))).append(',')
                    .append(csv(r.get("placedCtc"))).append(',')
                    .append(csv(r.get("placedTier"))).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportPdfSummaryReport(String branchFilter, String batchFilter, Long driveIdFilter) {
        Map<String, Object> overview = getExecutiveOverview(branchFilter, batchFilter, driveIdFilter);
        List<Map<String, Object>> branchStats = (List<Map<String, Object>>) overview.get("branchStats");
        List<Map<String, Object>> companies = (List<Map<String, Object>>) overview.get("companyBreakdown");

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 40, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            var titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(30, 41, 59));
            var subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 116, 139));
            var h2Font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(79, 70, 229));

            Paragraph title = new Paragraph("NAAC / NBA Placement Summary Report", titleFont);
            title.setSpacingAfter(4);
            doc.add(title);

            Paragraph meta = new Paragraph(
                    "Generated: " + LocalDate.now()
                            + "  |  Branch: " + (branchFilter != null ? branchFilter : "ALL")
                            + "  |  Batch: " + (batchFilter != null ? batchFilter : "ALL"),
                    subFont);
            meta.setSpacingAfter(16);
            doc.add(meta);

            doc.add(new Paragraph("1. Executive Placement KPIs", h2Font));
            PdfPTable kpiTable = new PdfPTable(4);
            kpiTable.setWidthPercentage(100);
            kpiTable.setSpacingBefore(8);
            kpiTable.setSpacingAfter(16);
            addHeaderCells(kpiTable, "Total Students", "Placed Students", "Placement %", "Highest / Avg CTC");
            kpiTable.addCell(String.valueOf(overview.get("totalStudents")));
            kpiTable.addCell(String.valueOf(overview.get("placedStudents")));
            kpiTable.addCell(overview.get("placementRate") + "%");
            kpiTable.addCell(overview.get("highestCtc") + " / " + overview.get("averageCtc") + " LPA");
            doc.add(kpiTable);

            doc.add(new Paragraph("2. Branch-Wise Placement Breakdown", h2Font));
            PdfPTable bTable = new PdfPTable(5);
            bTable.setWidthPercentage(100);
            bTable.setSpacingBefore(8);
            bTable.setSpacingAfter(16);
            addHeaderCells(bTable, "Branch", "Students", "Placed", "Placement %", "Avg CTC (LPA)");
            for (Map<String, Object> b : branchStats) {
                bTable.addCell(String.valueOf(b.get("branch")));
                bTable.addCell(String.valueOf(b.get("totalStudents")));
                bTable.addCell(String.valueOf(b.get("placedStudents")));
                bTable.addCell(b.get("placementRate") + "%");
                bTable.addCell(String.valueOf(b.get("avgCtc")));
            }
            doc.add(bTable);

            doc.add(new Paragraph("3. Recruiting Partners Breakdown", h2Font));
            PdfPTable cTable = new PdfPTable(4);
            cTable.setWidthPercentage(100);
            cTable.setSpacingBefore(8);
            addHeaderCells(cTable, "Company", "CTC (LPA)", "Applicants", "Offers");
            for (Map<String, Object> c : companies) {
                cTable.addCell(String.valueOf(c.get("company")));
                cTable.addCell(String.valueOf(c.get("ctc")));
                cTable.addCell(String.valueOf(c.get("applicants")));
                cTable.addCell(String.valueOf(c.get("offers")));
            }
            doc.add(cTable);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report: " + e.getMessage(), e);
        }
    }

    private void addHeaderCells(PdfPTable table, String... headers) {
        var font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, font));
            cell.setBackgroundColor(new Color(79, 70, 229));
            cell.setHorizontalAlignment(Element.ALIGN_LEFT);
            cell.setPadding(6);
            table.addCell(cell);
        }
    }

    private List<Map<String, Object>> buildMasterStudentRows(String branchFilter, String batchFilter, Long driveIdFilter) {
        Map<Long, StudentProfile> profileMap = profileRepository.findAll().stream()
                .filter(p -> p.getUserId() != null)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));

        Set<Long> driveStudentIds = null;
        if (driveIdFilter != null) {
            driveStudentIds = applicationRepository.findByDriveId(driveIdFilter).stream()
                    .map(a -> (long) a.getStudentId())
                    .collect(Collectors.toSet());
        }

        final Set<Long> finalDriveIds = driveStudentIds;
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT)
                .filter(u -> finalDriveIds == null || finalDriveIds.contains(u.getId()))
                .filter(u -> {
                    StudentProfile p = profileMap.get(u.getId());
                    if (branchFilter != null && !branchFilter.isBlank() && !"ALL".equalsIgnoreCase(branchFilter)) {
                        if (p == null || !branchFilter.equalsIgnoreCase(p.getDepartment())) return false;
                    }
                    if (batchFilter != null && !batchFilter.isBlank() && !"ALL".equalsIgnoreCase(batchFilter)) {
                        if (p == null || !batchFilter.equalsIgnoreCase(p.getGradYear())) return false;
                    }
                    return true;
                })
                .map(u -> {
                    StudentProfile p = profileMap.get(u.getId());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("studentId", u.getId());
                    m.put("name", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("branch", p != null && p.getDepartment() != null ? p.getDepartment() : "N/A");
                    m.put("gradYear", p != null && p.getGradYear() != null ? p.getGradYear() : "N/A");
                    m.put("cgpa", p != null && p.getCgpa() != null ? p.getCgpa() : "N/A");
                    m.put("score10", p != null && p.getScore10() != null ? p.getScore10() : "N/A");
                    m.put("score12", p != null && p.getScore12() != null ? p.getScore12() : "N/A");
                    m.put("backlogs", p != null && p.getActiveBacklogs() != null ? p.getActiveBacklogs() : 0);
                    m.put("verificationStatus", p != null && p.getVerificationStatus() != null ? p.getVerificationStatus() : "PENDING");
                    m.put("placedCompany", p != null && p.getPlacedCompany() != null ? p.getPlacedCompany() : "Unplaced");
                    m.put("placedCtc", p != null && p.getPlacedCtc() != null ? p.getPlacedCtc() : 0.0);
                    m.put("placedTier", p != null && p.getPlacedTier() != null ? p.getPlacedTier() : "NONE");
                    return m;
                }).collect(Collectors.toList());
    }

    private String resolveTier(double ctc) {
        if (ctc >= 15.0) return "SUPER_DREAM";
        if (ctc >= 8.0) return "DREAM";
        return "REGULAR";
    }

    private double parseDouble(String raw, double fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try { return Double.parseDouble(raw.replace("%", "").trim()); } catch (Exception e) { return fallback; }
    }

    private String csv(Object v) {
        String s = v == null ? "" : v.toString().replace("\"", "\"\"");
        return "\"" + s + "\"";
    }
}
