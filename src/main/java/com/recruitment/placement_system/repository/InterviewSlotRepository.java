package com.recruitment.placement_system.repository;

import com.recruitment.placement_system.entity.InterviewSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewSlotRepository extends JpaRepository<InterviewSlot, Long> {
    List<InterviewSlot> findByDriveIdOrderByStartTimeAsc(Long driveId);
    List<InterviewSlot> findByBookedStudentIdOrderByStartTimeAsc(Long studentId);
    List<InterviewSlot> findAllByOrderByStartTimeAsc();
}
