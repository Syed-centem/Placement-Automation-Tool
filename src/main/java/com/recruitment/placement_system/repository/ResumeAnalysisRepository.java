package com.recruitment.placement_system.repository;

import com.recruitment.placement_system.entity.ResumeAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResumeAnalysisRepository extends JpaRepository<ResumeAnalysis, Long> {
    List<ResumeAnalysis> findByStudentIdOrderByAnalyzedAtDesc(Long studentId);
}
