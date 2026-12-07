package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.Drive;
import com.recruitment.placement_system.service.DriveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/drives")
@CrossOrigin(origins = "*")
public class DriveController {

    @Autowired
    private DriveService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public Drive createDrive(@RequestBody Drive drive) {
        return service.createDrive(drive);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<Drive> getDrives() {
        return service.getDrives();
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public Drive getDriveById(@PathVariable int id) {
        return service.getDriveById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN','HR','RECRUITER')")
    public Drive updateDrive(@PathVariable int id, @RequestBody Drive drive) {
        return service.updateDrive(id, drive);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TPO','ADMIN')")
    public String deleteDrive(@PathVariable int id) {
        return service.deleteDrive(id);
    }
}
