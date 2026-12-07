package com.recruitment.placement_system.config;

import com.recruitment.placement_system.entity.*;
import com.recruitment.placement_system.repository.*;
import com.recruitment.placement_system.service.EligibilityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private PatDriveRepository driveRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private DriveStudentRepository driveStudentRepository;
    @Autowired private ApplicationAuditLogRepository auditLogRepository;
    @Autowired private InterviewSlotRepository slotRepository;
    @Autowired private MockAssessmentRepository assessmentRepository;
    @Autowired private OfferLetterRepository offerRepository;
    @Autowired private ContentItemRepository contentRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EligibilityService eligibilityService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Seed Core Staff Users
        User admin = createUser("System Administrator", "admin@pat.edu", "Admin@123", "9900000001", Role.ADMIN);
        User tpo = createUser("Dr. Ananya Rao (TPO)", "tpo@pat.edu", "Tpo@123", "9900000002", Role.TPO);
        User coord = createUser("Rohan Kulkarni", "coordinator@pat.edu", "Coord@123", "9900000003", Role.COORDINATOR);
        User hrGoogle = createUser("Meera Krishnan (Google HR)", "hr@pat.edu", "Hr@123", "9900000004", Role.HR);
        User hrRazorpay = createUser("Vikram Mehta (Razorpay Recruiter)", "recruiter@pat.edu", "Recruiter@123", "9900000005", Role.RECRUITER);

        // 2. Seed 8 Realistic Students
        User s1 = createUser("Aarav Sharma", "student@pat.edu", "Student@123", "9876543210", Role.STUDENT);
        User s2 = createUser("Diya Nair", "diya.nair@pat.edu", "Student@123", "9876543211", Role.STUDENT);
        User s3 = createUser("Kabir Verma", "kabir.verma@pat.edu", "Student@123", "9876543212", Role.STUDENT);
        User s4 = createUser("Sneha Reddy", "sneha.reddy@pat.edu", "Student@123", "9876543213", Role.STUDENT);
        User s5 = createUser("Arjun Patil", "arjun.patil@pat.edu", "Student@123", "9876543214", Role.STUDENT);
        User s6 = createUser("Ishita Bose", "ishita.bose@pat.edu", "Student@123", "9876543215", Role.STUDENT);
        User s7 = createUser("Rithvik Joshi", "rithvik.joshi@pat.edu", "Student@123", "9876543216", Role.STUDENT);
        User s8 = createUser("Tanvi Deshmukh", "tanvi.d@pat.edu", "Student@123", "9876543217", Role.STUDENT);

        createProfile(s1.getId(), "9876543210", "CSE", "8.92", "94.5", "91.2", 0, "2026",
                "Java,Spring Boot,React,MySQL,Docker,Data Structures,Algorithms,REST API",
                "Leadership,Communication,System Thinking", "VERIFIED",
                "Aarav Sharma B.Tech CSE 8.92 CGPA. Built distributed placement microservices in Java Spring Boot, React, MySQL, Docker, Redis. Reduced API latency by 42%. GitHub github.com/aarav.",
                "NONE", 0.0, null, false);

        createProfile(s2.getId(), "9876543211", "ISE", "9.34", "96.0", "94.0", 0, "2026",
                "Python,Java,React,TypeScript,AWS,PostgreSQL,Kubernetes,Machine Learning",
                "Problem Solving,Teamwork", "VERIFIED",
                "Diya Nair B.Tech ISE 9.34 CGPA. Full stack engineer skilled in TypeScript, React, Java, AWS, Kubernetes. Published ML research paper.",
                "SUPER_DREAM", 26.0, "Google", true);

        createProfile(s3.getId(), "9876543212", "ECE", "7.85", "88.0", "85.5", 0, "2026",
                "C++,Python,SQL,Embedded Systems,Linux,Git",
                "Adaptability,Presentation", "VERIFIED",
                "Kabir Verma ECE 7.85 CGPA. C++, Python, SQL, Embedded Linux projects.",
                "DREAM", 9.5, "Infosys SP", false);

        createProfile(s4.getId(), "9876543213", "AIML", "8.65", "92.0", "89.4", 0, "2026",
                "Python,PyTorch,TensorFlow,SQL,FastAPI,Docker,React",
                "Analytical Thinking,Storytelling", "PENDING",
                "Sneha Reddy AIML 8.65 CGPA. Deep learning and FastAPI microservices.",
                "NONE", 0.0, null, false);

        createProfile(s5.getId(), "9876543214", "CSE", "6.25", "76.0", "74.0", 2, "2026",
                "HTML,CSS,JavaScript,SQL",
                "Collaboration", "FLAGGED",
                "Arjun Patil CSE 6.25 CGPA. Web fundamentals.",
                "NONE", 0.0, null, false);

        createProfile(s6.getId(), "9876543215", "CSE", "8.45", "91.0", "88.0", 0, "2026",
                "Java,Spring Boot,Microservices,Kafka,MySQL,Redis,Git",
                "Ownership,Mentoring", "VERIFIED",
                "Ishita Bose CSE 8.45 CGPA. Backend systems in Java, Spring Boot, Kafka, Redis.",
                "NONE", 0.0, null, false);

        createProfile(s7.getId(), "9876543216", "MECH", "7.40", "84.0", "81.0", 0, "2026",
                "Python,SQL,CAD,MATLAB,Data Analysis",
                "Operations,Team Leadership", "PENDING",
                "Rithvik Joshi Mechanical 7.40 CGPA. Python automation and SQL analytics.",
                "NONE", 0.0, null, false);

        createProfile(s8.getId(), "9876543217", "ISE", "8.18", "89.0", "87.5", 0, "2026",
                "JavaScript,React,Node.js,MongoDB,Docker,TypeScript",
                "Agile,Communication", "VERIFIED",
                "Tanvi Deshmukh ISE 8.18 CGPA. MERN stack and TypeScript developer.",
                "NONE", 0.0, null, false);

        // 3. Seed Drives
        PatDrive google = createDrive(hrGoogle.getId(), "Google", "Software Engineer (SDE-1)", "Full-time",
                26.0, null, "Bangalore", "Product-based", "2026-08-18", "09:30", "Auditorium + Google Meet",
                "Hybrid", 8.0, 0, 80.0, 80.0, 0, "CSE,ISE,AIML", 2026,
                "Java,Data Structures,Algorithms",
                "Aptitude Test,Coding Round,Technical Interview,HR Interview",
                "Design scalable distributed backend services, write clean algorithms, collaborate across Search & Cloud teams. Strong DSA, Java/Python/Go, SQL, System Design.",
                "2026-08-12", "Open", 12, "TPO");

        PatDrive razorpay = createDrive(hrRazorpay.getId(), "Razorpay", "Backend Platform Engineer", "Full-time",
                18.5, null, "Bangalore", "Product-based", "2026-08-22", "10:00", "Virtual Zoom Panel",
                "Online", 7.5, 0, 75.0, 75.0, 0, "CSE,ISE,ECE,AIML", 2026,
                "Java,Spring Boot,SQL",
                "Coding Round,Technical Interview,HR Interview",
                "Build high-throughput payment APIs with Spring Boot, Kafka, Redis, MySQL, Microservices, Docker, REST API.",
                "2026-08-16", "Open", 8, "TPO");

        PatDrive microsoft = createDrive(tpo.getId(), "Microsoft", "Software Engineer (L59)", "Internship + PPO",
                22.0, 125000.0, "Hyderabad", "Product-based", "2026-08-28", "09:00", "Main Seminar Hall",
                "Offline", 7.5, 0, 75.0, 75.0, 0, "CSE,ISE,ECE,AIML", 2026,
                "Data Structures,Algorithms,SQL",
                "Coding Round,Technical Interview,HR Interview",
                "Cloud & AI developer platform engineering using C++, Java, TypeScript, React, Azure, Kubernetes, System Design.",
                "2026-08-20", "Open", 10, "TPO");

        PatDrive infosys = createDrive(tpo.getId(), "Infosys", "Specialist Programmer (SP)", "Full-time",
                9.5, null, "Pune", "Service-based", "2026-09-02", "10:30", "Placement Block B",
                "Hybrid", 7.0, 1, 70.0, 70.0, 1, "CSE,ISE,ECE,EEE,AIML", 2026,
                "Java,SQL",
                "Aptitude Test,Coding Round,Technical Interview,HR Interview",
                "Full-stack enterprise modernization using Java, Spring Boot, React, SQL, Microservices, Agile.",
                "2026-08-25", "Open", 25, "TPO");

        PatDrive tcs = createDrive(tpo.getId(), "TCS", "TCS Prime & Digital", "Full-time",
                7.2, null, "Chennai", "Service-based", "2026-09-08", "09:00", "Central Auditorium",
                "Offline", 6.0, 1, 60.0, 60.0, 1, "CSE,ISE,ECE,EEE,MECH,CIVIL,AIML", 2026,
                "SQL",
                "Aptitude Test,Technical Interview,HR Interview",
                "Software development and enterprise cloud engineering using Java, Python, SQL, HTML, CSS, JavaScript.",
                "2026-09-01", "Open", 40, "TPO");

        PatDrive pendingDrive = createDrive(hrGoogle.getId(), "Atlassian", "Full Stack Graduate Engineer", "Full-time",
                32.0, null, "Bangalore", "Product-based", "2026-09-15", "11:00", "Online HackerRank + Zoom",
                "Online", 8.0, 0, 80.0, 80.0, 0, "CSE,ISE", 2026,
                "React,Java,TypeScript",
                "Coding Round,Technical Interview,HR Interview",
                "Build collaborative SaaS tools using React, TypeScript, Java, Spring Boot, AWS, Microservices.",
                "2026-09-10", "Pending Approval", 6, "HR");

        // 4. Seed Applications across Kanban Stages
        seedApplication(s1, google, "TECH_1", "In Progress", 88, "Strong Spring Boot & DSA profile", tpo);
        seedApplication(s6, google, "SHORTLISTED", "In Progress", 82, "Cleared initial screening", tpo);
        seedApplication(s2, google, "OFFER", "Selected", 94, "Top score in all technical rounds", tpo);
        seedApplication(s4, google, "TEST", "In Progress", 79, "Scheduled for coding test", tpo);
        seedApplication(s1, razorpay, "HR", "In Progress", 91, "Cleared Tech 1 and Tech 2", hrRazorpay);
        seedApplication(s6, razorpay, "TECH_2", "In Progress", 86, "Solid Kafka + Redis system design", hrRazorpay);
        seedApplication(s8, razorpay, "APPLIED", "Pending", 77, "Awaiting resume review", hrRazorpay);
        seedApplication(s3, infosys, "OFFER", "Selected", 80, "Selected for SP track", tpo);
        seedApplication(s7, tcs, "SHORTLISTED", "In Progress", 72, "Good aptitude score", tpo);

        // 5. Seed Interview Slots
        LocalDateTime base = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        createSlot(google.getId(), tpo.getId(), "Technical Interview 1", "Panel Alpha (Priya N.)", "https://meet.google.com/pat-google-alpha", "Block A - Room 204", base, base.plusMinutes(45), s1, "BOOKED");
        createSlot(google.getId(), tpo.getId(), "Technical Interview 1", "Panel Beta (Arvind K.)", "https://meet.google.com/pat-google-beta", "Block A - Room 205", base.plusHours(1), base.plusHours(1).plusMinutes(45), null, "AVAILABLE");
        createSlot(razorpay.getId(), hrRazorpay.getId(), "HR Leadership Round", "HR Panel 1", "https://zoom.us/j/984512345", "Virtual Room 1", base.plusDays(1).withHour(14), base.plusDays(1).withHour(14).plusMinutes(45), null, "AVAILABLE");
        createSlot(microsoft.getId(), tpo.getId(), "Coding & System Design", "MS Panel Red", "https://teams.microsoft.com/l/meetup-join/pat-ms", "Seminar Hall 2", base.plusDays(2).withHour(11), base.plusDays(2).withHour(11).plusMinutes(60), null, "AVAILABLE");

        // 6. Seed Mock Assessments (3 ready-to-take tests)
        seedAssessments(tpo.getId());

        // 7. Seed Digital Offer Letters
        OfferLetter diyaOffer = new OfferLetter();
        diyaOffer.setStudentId(s2.getId());
        diyaOffer.setStudentName(s2.getFullName());
        diyaOffer.setStudentEmail(s2.getEmail());
        diyaOffer.setDriveId(google.getId());
        diyaOffer.setCompany("Google");
        diyaOffer.setRole("Software Engineer (SDE-1)");
        diyaOffer.setCtc(26.0);
        diyaOffer.setBaseSalary(18.5);
        diyaOffer.setVariablePay(3.5);
        diyaOffer.setJoiningBonus(4.0);
        diyaOffer.setOfferTier("SUPER_DREAM");
        diyaOffer.setJoiningDate("2026-07-15");
        diyaOffer.setLocation("Bangalore");
        diyaOffer.setStatus("ACCEPTED");
        diyaOffer.setIssuedByUserId(tpo.getId());
        diyaOffer.setRespondedAt(LocalDateTime.now().minusDays(2));
        offerRepository.save(diyaOffer);

        OfferLetter kabirOffer = new OfferLetter();
        kabirOffer.setStudentId(s3.getId());
        kabirOffer.setStudentName(s3.getFullName());
        kabirOffer.setStudentEmail(s3.getEmail());
        kabirOffer.setDriveId(infosys.getId());
        kabirOffer.setCompany("Infosys");
        kabirOffer.setRole("Specialist Programmer (SP)");
        kabirOffer.setCtc(9.5);
        kabirOffer.setBaseSalary(7.6);
        kabirOffer.setVariablePay(1.1);
        kabirOffer.setJoiningBonus(0.8);
        kabirOffer.setOfferTier("DREAM");
        kabirOffer.setJoiningDate("2026-08-01");
        kabirOffer.setLocation("Pune");
        kabirOffer.setStatus("ACCEPTED");
        kabirOffer.setIssuedByUserId(tpo.getId());
        kabirOffer.setRespondedAt(LocalDateTime.now().minusDays(1));
        offerRepository.save(kabirOffer);

        OfferLetter pendingOfferForAarav = new OfferLetter();
        pendingOfferForAarav.setStudentId(s1.getId());
        pendingOfferForAarav.setStudentName(s1.getFullName());
        pendingOfferForAarav.setStudentEmail(s1.getEmail());
        pendingOfferForAarav.setDriveId(razorpay.getId());
        pendingOfferForAarav.setCompany("Razorpay");
        pendingOfferForAarav.setRole("Backend Platform Engineer");
        pendingOfferForAarav.setCtc(18.5);
        pendingOfferForAarav.setBaseSalary(14.0);
        pendingOfferForAarav.setVariablePay(2.5);
        pendingOfferForAarav.setJoiningBonus(2.0);
        pendingOfferForAarav.setOfferTier("SUPER_DREAM");
        pendingOfferForAarav.setJoiningDate("2026-07-01");
        pendingOfferForAarav.setLocation("Bangalore");
        pendingOfferForAarav.setStatus("ISSUED");
        pendingOfferForAarav.setIssuedByUserId(hrRazorpay.getId());
        offerRepository.save(pendingOfferForAarav);

        // 8. Seed Public Content Items
        seedContent(coord.getId(), "announcements", "2026 Placement Season Kickoff & Auto-Freeze Policy",
                "Super-Dream offers (>= 15 LPA) lock further applications; Regular/Dream offers permit upgrades at >= 2x CTC. Complete profile verification by Friday.");
        seedContent(coord.getId(), "announcements", "AI Resume ATS Checker Now Live for All Batches",
                "Upload your PDF resume under My Profile & Resume and run the JD Match Analyzer before submitting applications.");
        seedContent(coord.getId(), "companies", "Google India — Campus Engineering",
                "Hiring SDE-1 across Search, Ads, and Cloud Infrastructure in Bangalore & Hyderabad. Package: 26 LPA.");
        seedContent(coord.getId(), "companies", "Razorpay — FinTech Platform",
                "Building India's payments backbone. Hiring Backend Platform Engineers (18.5 LPA).");
        seedContent(coord.getId(), "drives", "August–September 2026 Drive Calendar",
                "Google (Aug 18), Razorpay (Aug 22), Microsoft (Aug 28), Infosys SP (Sep 2), TCS Prime (Sep 8).");
        seedContent(coord.getId(), "partnerships", "50+ Enterprise & High-Growth Recruiting Partners",
                "Strategic campus MoUs with Google, Microsoft, Razorpay, Atlassian, Infosys, and TCS.");
        seedContent(coord.getId(), "global", "Global Alumni & Placement Footprints",
                "Placed graduates working across Bangalore, Hyderabad, Pune, Singapore, London, and Seattle.");

        // 9. Seed Welcome Notification for Primary Demo Student
        Notification n = new Notification();
        n.setUserId(s1.getId());
        n.setTitle("Action Required: Digital Offer from Razorpay (18.5 LPA)");
        n.setMessage("Review your CTC breakdown and accept or decline the offer in your Offer Vault.");
        n.setType("OFFER");
        n.setLink("/student");
        n.setIsRead(false);
        notificationRepository.save(n);
    }

    private User createUser(String name, String email, String rawPassword, String phone, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setPhoneNumber(phone);
        u.setRole(role);
        u.setIsVerified(true);
        u.setIsActive(true);
        return userRepository.save(u);
    }

    private StudentProfile createProfile(Long userId, String phone, String dept, String cgpa, String s10, String s12,
                                         int backlogs, String gradYear, String techSkills, String softSkills,
                                         String verificationStatus, String resumeText, String placedTier,
                                         double placedCtc, String placedCompany, boolean frozen) {
        StudentProfile p = new StudentProfile();
        p.setUserId(userId);
        p.setPhone(phone);
        p.setDepartment(dept);
        p.setCollege("VTU Institute of Technology");
        p.setDegreeName("B.E. / B.Tech");
        p.setSpecialization(dept);
        p.setCgpa(cgpa);
        p.setScore10(s10);
        p.setYear10("2020");
        p.setSchool10("National Public School");
        p.setScore12(s12);
        p.setYear12("2022");
        p.setSchool12("Pre-University Science College");
        p.setGradYear(gradYear);
        p.setYearDegree(gradYear);
        p.setActiveBacklogs(backlogs);
        p.setGapYears(0);
        p.setTechSkills(techSkills);
        p.setSoftSkills(softSkills);
        p.setVerificationStatus(verificationStatus);
        p.setResumeUrl("uploaded");
        p.setResumeText(resumeText);
        p.setPlacedTier(placedTier);
        p.setPlacedCtc(placedCtc);
        p.setPlacedCompany(placedCompany);
        p.setPlacementFrozen(frozen);
        return profileRepository.save(p);
    }

    private PatDrive createDrive(Long ownerId, String company, String role, String jobType, Double ctc, Double stipend,
                                 String location, String companyType, String date, String time, String venue,
                                 String mode, Double minCgpa, int backlogs, Double t10, Double t12, int gap,
                                 String branches, int gradYear, String reqSkills, String rounds, String jd,
                                 String deadline, String status, int positions, String createdByRole) {
        PatDrive d = new PatDrive();
        d.setTpoUserId(ownerId);
        d.setCompany(company);
        d.setRole(role);
        d.setJobType(jobType);
        d.setCtc(ctc);
        d.setStipend(stipend);
        d.setOfferTier(eligibilityService.resolveOfferTier(ctc));
        d.setLocation(location);
        d.setCompanyType(companyType);
        d.setDriveDate(date);
        d.setDriveTime(time);
        d.setVenue(venue);
        d.setDriveMode(mode);
        d.setMinCgpa(minCgpa);
        d.setMaxBacklogs(backlogs);
        d.setTenthPercent(t10);
        d.setTwelfthPercent(t12);
        d.setGapYears(gap);
        d.setEligibleBranches(branches);
        d.setGraduationYear(gradYear);
        d.setYearAllowed("4th year");
        d.setRequiredSkills(reqSkills);
        d.setRounds(rounds);
        d.setJobDescription(jd);
        d.setRegistrationDeadline(deadline);
        d.setStatus(status);
        d.setNumberOfPositions(positions);
        d.setAutoShortlist(true);
        d.setSendEmailAlert(false);
        d.setCreatedByRole(createdByRole);
        return driveRepository.save(d);
    }

    private void seedApplication(User student, PatDrive drive, String kanbanStage, String status, int atsScore, String note, User actor) {
        Application app = new Application();
        app.setStudentId(Math.toIntExact(student.getId()));
        app.setDriveId(drive.getId());
        app.setKanbanStage(kanbanStage);
        app.setStage(com.recruitment.placement_system.service.ApplicationService.humanizeKanbanStage(kanbanStage));
        app.setStatus(status);
        app.setAtsScore(atsScore);
        app.setNotes(note);
        Application saved = applicationRepository.save(app);

        DriveStudent ds = new DriveStudent();
        ds.setDriveId(drive.getId());
        ds.setStudentName(student.getFullName());
        ds.setStudentEmail(student.getEmail());
        ds.setRoundIndex("OFFER".equals(kanbanStage) ? 5 : ("HR".equals(kanbanStage) ? 4 : 2));
        ds.setStatus("Selected".equals(status) ? "Selected" : ("Rejected".equals(status) ? "Rejected" : "Appeared"));
        driveStudentRepository.save(ds);

        ApplicationAuditLog log = new ApplicationAuditLog();
        log.setApplicationId(saved.getApplicationId());
        log.setDriveId(drive.getId());
        log.setStudentId(student.getId());
        log.setFromStage("APPLIED");
        log.setToStage(kanbanStage);
        log.setStatus(status);
        log.setChangedByUserId(actor.getId());
        log.setChangedByEmail(actor.getEmail());
        log.setNote(note);
        auditLogRepository.save(log);
    }

    private void createSlot(Long driveId, Long creatorId, String round, String panel, String link, String loc,
                            LocalDateTime start, LocalDateTime end, User bookedStudent, String status) {
        InterviewSlot s = new InterviewSlot();
        s.setDriveId(driveId);
        s.setCreatedByUserId(creatorId);
        s.setRoundName(round);
        s.setPanelName(panel);
        s.setMeetingLink(link);
        s.setLocation(loc);
        s.setStartTime(start);
        s.setEndTime(end);
        s.setStatus(status);
        if (bookedStudent != null) {
            s.setBookedStudentId(bookedStudent.getId());
            s.setBookedStudentName(bookedStudent.getFullName());
            s.setBookedStudentEmail(bookedStudent.getEmail());
        }
        slotRepository.save(s);
    }

    private void seedAssessments(Long creatorId) {
        MockAssessment dsa = new MockAssessment();
        dsa.setTitle("DSA & Java Backend Readiness");
        dsa.setDescription("Timed technical & coding assessment covering complexity, Spring Boot, concurrency, and array algorithms.");
        dsa.setCategory("TECHNICAL");
        dsa.setDurationMinutes(25);
        dsa.setPassingMarks(30);
        dsa.setTargetBranches("CSE,ISE,AIML");
        dsa.setCreatedByUserId(creatorId);
        dsa.setTotalMarks(50);
        dsa.setQuestions(new ArrayList<>(List.of(
                mcq(dsa, "What is the worst-case time complexity of searching a balanced Binary Search Tree (AVL)?",
                        "O(1)", "O(log n)", "O(n)", "O(n log n)", "B", 10,
                        "AVL trees maintain O(log n) height, guaranteeing O(log n) search."),
                mcq(dsa, "Which HTTP status code should a REST API return when a resource conflict (e.g. duplicate booking) occurs?",
                        "200 OK", "401 Unauthorized", "404 Not Found", "409 Conflict", "D", 10,
                        "409 Conflict indicates the request conflicts with current resource state."),
                mcq(dsa, "In Spring Data JPA, which annotation marks a method to run within a database transaction?",
                        "@Transactional", "@Component", "@Async", "@RestControllerAdvice", "A", 10,
                        "@Transactional manages commit/rollback boundaries automatically."),
                coding(dsa, "Write a function twoSum(nums, target) that returns indices of two numbers adding up to target in O(n) time.",
                        "function twoSum(nums, target) {\n  // Use a HashMap / Map for O(n) lookup\n}",
                        "map,for,return", 20,
                        "Store seen values in a HashMap and check if (target - num) exists.")
        )));
        assessmentRepository.save(dsa);

        MockAssessment apt = new MockAssessment();
        apt.setTitle("Quantitative & Logical Aptitude Sprint");
        apt.setDescription("Core campus placement aptitude drill covering probability, ratios, speed-distance, and SQL.");
        apt.setCategory("APTITUDE");
        apt.setDurationMinutes(20);
        apt.setPassingMarks(20);
        apt.setTargetBranches("ALL");
        apt.setCreatedByUserId(creatorId);
        apt.setTotalMarks(40);
        apt.setQuestions(new ArrayList<>(List.of(
                mcq(apt, "A train 180m long passes a pole in 9 seconds. What is its speed in km/h?",
                        "64 km/h", "72 km/h", "80 km/h", "54 km/h", "B", 10,
                        "180 / 9 = 20 m/s = 20 * 18/5 = 72 km/h."),
                mcq(apt, "If the probability of solving a coding problem is 0.7 for A and 0.6 for B independently, what is P(at least one solves it)?",
                        "0.42", "0.88", "0.12", "0.75", "B", 10,
                        "1 - (0.3 * 0.4) = 1 - 0.12 = 0.88."),
                mcq(apt, "Which SQL clause filters aggregated groups after GROUP BY?",
                        "WHERE", "ORDER BY", "HAVING", "DISTINCT", "C", 10,
                        "HAVING filters grouped rows after aggregation."),
                mcq(apt, "A cache hit ratio improves from 60% to 90%. If hit latency is 2ms and miss latency is 52ms, what is the new average latency?",
                        "7 ms", "12 ms", "5 ms", "15 ms", "A", 10,
                        "0.9 * 2 + 0.1 * 52 = 1.8 + 5.2 = 7 ms.")
        )));
        assessmentRepository.save(apt);
    }

    private AssessmentQuestion mcq(MockAssessment parent, String prompt, String a, String b, String c, String d,
                                   String ans, int marks, String explanation) {
        AssessmentQuestion q = new AssessmentQuestion();
        q.setAssessment(parent);
        q.setQuestionType("MCQ");
        q.setPrompt(prompt);
        q.setOptionA(a);
        q.setOptionB(b);
        q.setOptionC(c);
        q.setOptionD(d);
        q.setCorrectAnswer(ans);
        q.setMarks(marks);
        q.setExplanation(explanation);
        return q;
    }

    private AssessmentQuestion coding(MockAssessment parent, String prompt, String starter, String keywords,
                                      int marks, String explanation) {
        AssessmentQuestion q = new AssessmentQuestion();
        q.setAssessment(parent);
        q.setQuestionType("CODING");
        q.setPrompt(prompt);
        q.setStarterCode(starter);
        q.setCorrectAnswer(keywords);
        q.setMarks(marks);
        q.setExplanation(explanation);
        return q;
    }

    private void seedContent(Long userId, String type, String title, String body) {
        ContentItem item = new ContentItem();
        item.setType(type);
        item.setTitle(title);
        item.setBody(body);
        item.setCoordinatorUserId(userId);
        contentRepository.save(item);
    }
}
