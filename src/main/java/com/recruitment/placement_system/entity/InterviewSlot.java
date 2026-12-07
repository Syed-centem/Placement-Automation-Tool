package com.recruitment.placement_system.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "interview_slots")
public class InterviewSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long driveId;
    private Long createdByUserId;
    private String roundName;
    private String panelName;
    private String meetingLink;
    private String location;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private Long bookedStudentId;
    private String bookedStudentName;
    private String bookedStudentEmail;

    private String status = "AVAILABLE"; // AVAILABLE, BOOKED, COMPLETED, CANCELLED

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public Long getDriveId() { return driveId; }
    public void setDriveId(Long driveId) { this.driveId = driveId; }
    public Long getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }
    public String getRoundName() { return roundName; }
    public void setRoundName(String roundName) { this.roundName = roundName; }
    public String getPanelName() { return panelName; }
    public void setPanelName(String panelName) { this.panelName = panelName; }
    public String getMeetingLink() { return meetingLink; }
    public void setMeetingLink(String meetingLink) { this.meetingLink = meetingLink; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public Long getBookedStudentId() { return bookedStudentId; }
    public void setBookedStudentId(Long bookedStudentId) { this.bookedStudentId = bookedStudentId; }
    public String getBookedStudentName() { return bookedStudentName; }
    public void setBookedStudentName(String bookedStudentName) { this.bookedStudentName = bookedStudentName; }
    public String getBookedStudentEmail() { return bookedStudentEmail; }
    public void setBookedStudentEmail(String bookedStudentEmail) { this.bookedStudentEmail = bookedStudentEmail; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
