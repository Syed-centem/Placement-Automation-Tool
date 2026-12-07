package com.recruitment.placement_system.service;

import com.recruitment.placement_system.entity.InterviewSlot;
import com.recruitment.placement_system.entity.PatDrive;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.InterviewSlotRepository;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InterviewSlotService {

    @Autowired private InterviewSlotRepository slotRepository;
    @Autowired private PatDriveRepository driveRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationService notificationService;

    public InterviewSlot createSlot(Long creatorId, Map<String, Object> body) {
        Long driveId = Long.valueOf(body.get("driveId").toString());
        LocalDateTime start = LocalDateTime.parse(body.get("startTime").toString());
        LocalDateTime end = body.get("endTime") != null && !body.get("endTime").toString().isBlank()
                ? LocalDateTime.parse(body.get("endTime").toString())
                : start.plusMinutes(45);

        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time");
        }

        InterviewSlot slot = new InterviewSlot();
        slot.setDriveId(driveId);
        slot.setCreatedByUserId(creatorId);
        slot.setRoundName(str(body.get("roundName"), "Technical Interview"));
        slot.setPanelName(str(body.get("panelName"), "Panel A"));
        slot.setMeetingLink(str(body.get("meetingLink"), ""));
        slot.setLocation(str(body.get("location"), "Online / Placement Cell"));
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setStatus("AVAILABLE");
        return slotRepository.save(slot);
    }

    public List<Map<String, Object>> listSlots(Long driveId) {
        List<InterviewSlot> slots = driveId != null
                ? slotRepository.findByDriveIdOrderByStartTimeAsc(driveId)
                : slotRepository.findAllByOrderByStartTimeAsc();
        return slots.stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<Map<String, Object>> listMySlots(Long studentId) {
        return slotRepository.findByBookedStudentIdOrderByStartTimeAsc(studentId)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> bookSlot(Long slotId, Long studentId) {
        InterviewSlot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Interview slot not found"));

        if (!"AVAILABLE".equalsIgnoreCase(slot.getStatus())) {
            throw new IllegalStateException("This interview slot has already been booked or cancelled");
        }

        // Conflict Detector: check student's existing booked slots for overlap
        List<InterviewSlot> existing = slotRepository.findByBookedStudentIdOrderByStartTimeAsc(studentId);
        for (InterviewSlot other : existing) {
            if ("BOOKED".equalsIgnoreCase(other.getStatus())
                    && other.getStartTime().isBefore(slot.getEndTime())
                    && other.getEndTime().isAfter(slot.getStartTime())) {
                throw new IllegalStateException(
                        "Schedule conflict detected! You already have an interview (" + other.getRoundName()
                                + ") booked from " + other.getStartTime() + " to " + other.getEndTime());
            }
            if ("BOOKED".equalsIgnoreCase(other.getStatus())
                    && other.getDriveId().equals(slot.getDriveId())
                    && other.getRoundName().equalsIgnoreCase(slot.getRoundName())) {
                throw new IllegalStateException("You have already booked a slot for " + slot.getRoundName() + " in this drive.");
            }
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        slot.setBookedStudentId(studentId);
        slot.setBookedStudentName(student.getFullName());
        slot.setBookedStudentEmail(student.getEmail());
        slot.setStatus("BOOKED");
        InterviewSlot saved = slotRepository.save(slot);

        PatDrive drive = driveRepository.findById(slot.getDriveId()).orElse(null);
        String company = drive != null ? drive.getCompany() : "Drive #" + slot.getDriveId();

        notificationService.notifyUser(
                studentId,
                student.getEmail(),
                "Interview Slot Confirmed: " + company,
                "Your " + slot.getRoundName() + " with " + company + " is confirmed for " + slot.getStartTime()
                        + (slot.getMeetingLink() != null && !slot.getMeetingLink().isBlank() ? " | Link: " + slot.getMeetingLink() : ""),
                "INTERVIEW",
                "/student",
                true
        );

        return toDto(saved);
    }

    @Transactional
    public Map<String, Object> cancelBooking(Long slotId, Long requesterId, boolean isStaff) {
        InterviewSlot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Interview slot not found"));

        if (!isStaff && (slot.getBookedStudentId() == null || !slot.getBookedStudentId().equals(requesterId))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own booked slot");
        }

        slot.setBookedStudentId(null);
        slot.setBookedStudentName(null);
        slot.setBookedStudentEmail(null);
        slot.setStatus("AVAILABLE");
        return toDto(slotRepository.save(slot));
    }

    public void deleteSlot(Long slotId) {
        if (!slotRepository.existsById(slotId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Slot not found");
        }
        slotRepository.deleteById(slotId);
    }

    public String generateIcsInvite(Long slotId) {
        InterviewSlot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Interview slot not found"));
        PatDrive drive = driveRepository.findById(slot.getDriveId()).orElse(null);
        String company = drive != null ? drive.getCompany() : "Campus Placement";
        String role = drive != null ? drive.getRole() : "Candidate Interview";

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
        String dtStart = slot.getStartTime().atOffset(ZoneOffset.UTC).format(fmt);
        String dtEnd = slot.getEndTime().atOffset(ZoneOffset.UTC).format(fmt);
        String location = (slot.getMeetingLink() != null && !slot.getMeetingLink().isBlank())
                ? slot.getMeetingLink()
                : (slot.getLocation() != null ? slot.getLocation() : "Campus Placement Cell");

        return "BEGIN:VCALENDAR\r\n" +
                "VERSION:2.0\r\n" +
                "PRODID:-//PAT Career OS//Interview Scheduler//EN\r\n" +
                "BEGIN:VEVENT\r\n" +
                "UID:pat-slot-" + slot.getId() + "@pat.edu\r\n" +
                "DTSTAMP:" + LocalDateTime.now().atOffset(ZoneOffset.UTC).format(fmt) + "\r\n" +
                "DTSTART:" + dtStart + "\r\n" +
                "DTEND:" + dtEnd + "\r\n" +
                "SUMMARY:" + company + " - " + slot.getRoundName() + " (" + role + ")\r\n" +
                "DESCRIPTION:Panel: " + (slot.getPanelName() != null ? slot.getPanelName() : "Recruitment Panel") +
                " | Link/Venue: " + location + "\r\n" +
                "LOCATION:" + location + "\r\n" +
                "END:VEVENT\r\n" +
                "END:VCALENDAR\r\n";
    }

    private Map<String, Object> toDto(InterviewSlot s) {
        PatDrive drive = driveRepository.findById(s.getDriveId()).orElse(null);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", s.getId());
        map.put("driveId", s.getDriveId());
        map.put("company", drive != null ? drive.getCompany() : "Drive #" + s.getDriveId());
        map.put("role", drive != null ? drive.getRole() : "");
        map.put("roundName", s.getRoundName());
        map.put("panelName", s.getPanelName());
        map.put("meetingLink", s.getMeetingLink());
        map.put("location", s.getLocation());
        map.put("startTime", s.getStartTime());
        map.put("endTime", s.getEndTime());
        map.put("status", s.getStatus());
        map.put("bookedStudentId", s.getBookedStudentId());
        map.put("bookedStudentName", s.getBookedStudentName());
        map.put("bookedStudentEmail", s.getBookedStudentEmail());
        return map;
    }

    private String str(Object v, String fallback) {
        return v != null && !v.toString().isBlank() ? v.toString().trim() : fallback;
    }
}
