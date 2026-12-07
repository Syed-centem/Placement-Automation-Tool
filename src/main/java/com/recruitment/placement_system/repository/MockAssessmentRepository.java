package com.recruitment.placement_system.repository;

import com.recruitment.placement_system.entity.MockAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MockAssessmentRepository extends JpaRepository<MockAssessment, Long> {
    List<MockAssessment> findByIsActiveTrueOrderByCreatedAtDesc();
    List<MockAssessment> findAllByOrderByCreatedAtDesc();
}
