package com.recruitment.placement_system.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "offer_letters")
public class OfferLetter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long studentId;
    private String studentName;
    private String studentEmail;
    private Long driveId;
    private String company;
    private String role;
    private Double ctc;          // LPA
    private Double baseSalary;   // LPA
    private Double variablePay;  // LPA
    private Double joiningBonus; // LPA
    private String offerTier;    // REGULAR, DREAM, SUPER_DREAM
    private String joiningDate;
    private String location;
    private String offerFileUrl;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String extractedText;

    private String status = "ISSUED"; // ISSUED, ACCEPTED, DECLINED
    private Long issuedByUserId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime issuedAt;

    private LocalDateTime respondedAt;

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getStudentEmail() { return studentEmail; }
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
    public Long getDriveId() { return driveId; }
    public void setDriveId(Long driveId) { this.driveId = driveId; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Double getCtc() { return ctc; }
    public void setCtc(Double ctc) { this.ctc = ctc; }
    public Double getBaseSalary() { return baseSalary; }
    public void setBaseSalary(Double baseSalary) { this.baseSalary = baseSalary; }
    public Double getVariablePay() { return variablePay; }
    public void setVariablePay(Double variablePay) { this.variablePay = variablePay; }
    public Double getJoiningBonus() { return joiningBonus; }
    public void setJoiningBonus(Double joiningBonus) { this.joiningBonus = joiningBonus; }
    public String getOfferTier() { return offerTier; }
    public void setOfferTier(String offerTier) { this.offerTier = offerTier; }
    public String getJoiningDate() { return joiningDate; }
    public void setJoiningDate(String joiningDate) { this.joiningDate = joiningDate; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getOfferFileUrl() { return offerFileUrl; }
    public void setOfferFileUrl(String offerFileUrl) { this.offerFileUrl = offerFileUrl; }
    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getIssuedByUserId() { return issuedByUserId; }
    public void setIssuedByUserId(Long issuedByUserId) { this.issuedByUserId = issuedByUserId; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }
}
