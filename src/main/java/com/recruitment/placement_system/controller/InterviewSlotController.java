package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.InterviewSlotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/interviews")
@CrossOrigin(origins = "*")
public class InterviewSlotController {

    @Autowired
    private InterviewSlotService slotService;

    @PostMapping("/slots")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> createSlot(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(slotService.createSlot(SecurityUtils.getCurrentUserId(), body));
    }

    @GetMapping("/slots")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> listSlots(@RequestParam(required = false) Long driveId) {
        return ResponseEntity.ok(slotService.listSlots(driveId));
    }

    @GetMapping("/my-slots")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> mySlots() {
        return ResponseEntity.ok(slotService.listMySlots(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/slots/{slotId}/book")
    @PreAuthorize("hasAnyRole('STUDENT','TPO','ADMIN')")
    public ResponseEntity<?> bookSlot(@PathVariable Long slotId) {
        return ResponseEntity.ok(slotService.bookSlot(slotId, SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/slots/{slotId}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> cancelSlot(@PathVariable Long slotId) {
        boolean isStaff = SecurityUtils.hasRole("TPO") || SecurityUtils.hasRole("ADMIN")
                || SecurityUtils.hasRole("HR") || SecurityUtils.hasRole("RECRUITER");
        return ResponseEntity.ok(slotService.cancelBooking(slotId, SecurityUtils.getCurrentUserId(), isStaff));
    }

    @DeleteMapping("/slots/{slotId}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> deleteSlot(@PathVariable Long slotId) {
        slotService.deleteSlot(slotId);
        return ResponseEntity.ok(Map.of("message", "Slot deleted"));
    }

    @GetMapping("/slots/{slotId}/ics")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> downloadIcs(@PathVariable Long slotId) {
        String ics = slotService.generateIcsInvite(slotId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=interview-slot-" + slotId + ".ics")
                .contentType(MediaType.parseMediaType("text/calendar; charset=utf-8"))
                .body(ics.getBytes(StandardCharsets.UTF_8));
    }
}
