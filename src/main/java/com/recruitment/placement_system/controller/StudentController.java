package com.recruitment.placement_system.controller;

import com.recruitment.placement_system.entity.Student;
import com.recruitment.placement_system.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/students")
@CrossOrigin(origins = "*")
public class StudentController {

    @Autowired
    private StudentService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR')")
    public Student addStudent(@RequestBody Student student) {
        return service.saveStudent(student);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TPO','ADMIN','COORDINATOR','HR','RECRUITER')")
    public List<Student> getStudents() {
        return service.getStudents();
    }
}
