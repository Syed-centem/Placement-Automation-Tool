package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.security.SecurityUtils;
import com.recruitment.placement_system.service.ApplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/pipeline")
@CrossOrigin(origins = "*")
public class PipelineController {

    @Autowired
    private ApplicationService applicationService;

    @GetMapping("/board")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> getBoard(@RequestParam(required = false) Long driveId) {
        return ResponseEntity.ok(applicationService.getKanbanBoard(driveId));
    }

    @PutMapping("/applications/{applicationId}/stage")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public ResponseEntity<?> moveStage(
            @PathVariable int applicationId,
            @RequestBody Map<String, String> body) {
        String targetStage = body.get("kanbanStage");
        String note = body.get("note");
        return ResponseEntity.ok(applicationService.moveKanbanStage(
                applicationId,
                targetStage,
                note,
                SecurityUtils.getCurrentUserId(),
                SecurityUtils.getCurrentEmail()
        ));
    }
}
