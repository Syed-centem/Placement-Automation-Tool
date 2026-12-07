package com.recruitment.placement_system.repository;

import com.recruitment.placement_system.entity.OfferLetter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OfferLetterRepository extends JpaRepository<OfferLetter, Long> {
    List<OfferLetter> findByStudentIdOrderByIssuedAtDesc(Long studentId);
    List<OfferLetter> findByDriveIdOrderByIssuedAtDesc(Long driveId);
    List<OfferLetter> findAllByOrderByIssuedAtDesc();
}
