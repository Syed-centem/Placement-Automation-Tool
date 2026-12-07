package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.service.AnalyticsAndExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@CrossOrigin(origins = "*")
public class AnalyticsController {

    @Autowired
    private AnalyticsAndExportService analyticsService;

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR','HR','RECRUITER')")
    public ResponseEntity<?> getOverview(
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String batch,
            @RequestParam(required = false) Long driveId) {
        return ResponseEntity.ok(analyticsService.getExecutiveOverview(branch, batch, driveId));
    }

    @GetMapping("/export/excel")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR')")
    public ResponseEntity<byte[]> exportExcel(
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String batch,
            @RequestParam(required = false) Long driveId) {
        byte[] bytes = analyticsService.exportExcelReport(branch, batch, driveId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=PAT_NAAC_NBA_Master_Report.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @GetMapping("/export/csv")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR','HR','RECRUITER')")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String batch,
            @RequestParam(required = false) Long driveId) {
        byte[] bytes = analyticsService.exportCsvShortlist(branch, batch, driveId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=PAT_Shortlist_Export.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=utf-8"))
                .body(bytes);
    }

    @GetMapping("/export/pdf")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR')")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String batch,
            @RequestParam(required = false) Long driveId) {
        byte[] bytes = analyticsService.exportPdfSummaryReport(branch, batch, driveId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=PAT_Placement_Summary_Report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }
}
