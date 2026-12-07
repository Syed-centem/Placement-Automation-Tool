package com.recruitment.placement_system.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_profile")
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private Long userId;

    // Personal Info
    private String phone;
    private String linkedin;
    private String githubUrl;
    private String portfolioUrl;
    private String address;
    private String gradYear;

    // Academic
    private String cgpa;
    private String department;
    private String college;
    private Integer activeBacklogs = 0;
    private Integer gapYears = 0;

    // 10th
    private String school10;
    private String score10;
    private String year10;

    // 12th
    private String school12;
    private String score12;
    private String year12;

    // Degree
    private String degreeName;
    private String specialization;
    private String yearDegree;

    // Identification
    private String aadharNumber;

    // Skills (comma-separated)
    @Column(length = 1000)
    private String softSkills;
    @Column(length = 1000)
    private String techSkills;

    // Resume & Extracted Text (PDFBox)
    private String resumeUrl;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String resumeText;

    // Verification & Document Vault
    private String verificationStatus = "PENDING"; // PENDING, VERIFIED, FLAGGED
    @Column(length = 500)
    private String verificationRemarks;
    private Long verifiedBy;
    private LocalDateTime verifiedAt;
    private String marksheet10Url;
    private String marksheet12Url;
    private String degreeTranscriptUrl;

    // Placement Auto-Freeze Policy
    private String placedTier = "NONE"; // NONE, REGULAR, DREAM, SUPER_DREAM
    private Double placedCtc = 0.0;
    private String placedCompany;
    private Boolean placementFrozen = false;

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLinkedin() { return linkedin; }
    public void setLinkedin(String linkedin) { this.linkedin = linkedin; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getPortfolioUrl() { return portfolioUrl; }
    public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = portfolioUrl; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getGradYear() { return gradYear; }
    public void setGradYear(String gradYear) { this.gradYear = gradYear; }
    public String getCgpa() { return cgpa; }
    public void setCgpa(String cgpa) { this.cgpa = cgpa; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = college; }
    public Integer getActiveBacklogs() { return activeBacklogs; }
    public void setActiveBacklogs(Integer activeBacklogs) { this.activeBacklogs = activeBacklogs; }
    public Integer getGapYears() { return gapYears; }
    public void setGapYears(Integer gapYears) { this.gapYears = gapYears; }
    public String getSchool10() { return school10; }
    public void setSchool10(String school10) { this.school10 = school10; }
    public String getScore10() { return score10; }
    public void setScore10(String score10) { this.score10 = score10; }
    public String getYear10() { return year10; }
    public void setYear10(String year10) { this.year10 = year10; }
    public String getSchool12() { return school12; }
    public void setSchool12(String school12) { this.school12 = school12; }
    public String getScore12() { return score12; }
    public void setScore12(String score12) { this.score12 = score12; }
    public String getYear12() { return year12; }
    public void setYear12(String year12) { this.year12 = year12; }
    public String getDegreeName() { return degreeName; }
    public void setDegreeName(String degreeName) { this.degreeName = degreeName; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public String getYearDegree() { return yearDegree; }
    public void setYearDegree(String yearDegree) { this.yearDegree = yearDegree; }
    public String getAadharNumber() { return aadharNumber; }
    public void setAadharNumber(String aadharNumber) { this.aadharNumber = aadharNumber; }
    public String getSoftSkills() { return softSkills; }
    public void setSoftSkills(String softSkills) { this.softSkills = softSkills; }
    public String getTechSkills() { return techSkills; }
    public void setTechSkills(String techSkills) { this.techSkills = techSkills; }
    public String getResumeUrl() { return resumeUrl; }
    public void setResumeUrl(String resumeUrl) { this.resumeUrl = resumeUrl; }
    public String getResumeText() { return resumeText; }
    public void setResumeText(String resumeText) { this.resumeText = resumeText; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getVerificationRemarks() { return verificationRemarks; }
    public void setVerificationRemarks(String verificationRemarks) { this.verificationRemarks = verificationRemarks; }
    public Long getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(Long verifiedBy) { this.verifiedBy = verifiedBy; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public String getMarksheet10Url() { return marksheet10Url; }
    public void setMarksheet10Url(String marksheet10Url) { this.marksheet10Url = marksheet10Url; }
    public String getMarksheet12Url() { return marksheet12Url; }
    public void setMarksheet12Url(String marksheet12Url) { this.marksheet12Url = marksheet12Url; }
    public String getDegreeTranscriptUrl() { return degreeTranscriptUrl; }
    public void setDegreeTranscriptUrl(String degreeTranscriptUrl) { this.degreeTranscriptUrl = degreeTranscriptUrl; }
    public String getPlacedTier() { return placedTier; }
    public void setPlacedTier(String placedTier) { this.placedTier = placedTier; }
    public Double getPlacedCtc() { return placedCtc; }
    public void setPlacedCtc(Double placedCtc) { this.placedCtc = placedCtc; }
    public String getPlacedCompany() { return placedCompany; }
    public void setPlacedCompany(String placedCompany) { this.placedCompany = placedCompany; }
    public Boolean getPlacementFrozen() { return placementFrozen; }
    public void setPlacementFrozen(Boolean placementFrozen) { this.placementFrozen = placementFrozen; }
}
