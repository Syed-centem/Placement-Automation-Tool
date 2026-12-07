package com.recruitment.placement_system.repository;

import com.recruitment.placement_system.entity.AssessmentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssessmentSubmissionRepository extends JpaRepository<AssessmentSubmission, Long> {
    List<AssessmentSubmission> findByStudentIdOrderBySubmittedAtDesc(Long studentId);
    List<AssessmentSubmission> findByAssessmentIdOrderByScoreDesc(Long assessmentId);
}
