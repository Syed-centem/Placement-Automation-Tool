package com.recruitment.placement_system.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.mail.strict-delivery:false}")
    private boolean strictDelivery;

    public void sendOtpEmail(String toEmail, String otp, String fullName) {
        String subject = "PAT Career OS — Email Verification OTP";
        String body = "Hello " + fullName + ",\n\n" +
                "Your 6-digit verification OTP is: " + otp + "\n\n" +
                "This code expires in 10 minutes.\n\n" +
                "Regards,\nPlacement Automation Tool (PAT)";
        deliver("OTP email", toEmail, subject, body, otp);
    }

    public void sendWelcomeEmail(String toEmail, String fullName) {
        String subject = "Welcome to PAT Career OS — Account Activated";
        String body = "Hello " + fullName + ",\n\n" +
                "Your Placement Portal account is now verified and active.\n" +
                "Log in to complete your profile, analyze your resume ATS score, and apply to campus drives.\n\n" +
                "Regards,\nPlacement Cell";
        deliver("Welcome email", toEmail, subject, body, null);
    }

    @Async
    public void sendDriveNotificationEmail(String toEmail, String studentName, String company, String role, String date, String deadline) {
        String subject = "New Placement Drive: " + company + " — " + role;
        String body = "Hello " + studentName + ",\n\n" +
                "A new placement drive matching your profile is now open!\n\n" +
                "Company: " + company + "\n" +
                "Role: " + role + "\n" +
                "Drive Date: " + (date != null ? date : "TBA") + "\n" +
                "Registration Deadline: " + (deadline != null ? deadline : "TBA") + "\n\n" +
                "Sign in to PAT Career OS to review eligibility and apply with one click.\n\n" +
                "Best of luck,\nTraining & Placement Cell";
        deliver("Drive notification", toEmail, subject, body, null);
    }

    @Async
    public void sendPipelineStageEmail(String toEmail, String studentName, String company, String role, String newStage, String status) {
        String subject = "Application Update: " + company + " (" + role + ") — " + newStage;
        String body = "Hello " + studentName + ",\n\n" +
                "Your application status for " + role + " at " + company + " has been updated.\n\n" +
                "Current Stage: " + newStage + "\n" +
                "Status: " + status + "\n\n" +
                "Check your Placement Portal dashboard for next steps and interview slot availability.\n\n" +
                "Regards,\nTraining & Placement Cell";
        deliver("Pipeline update email", toEmail, subject, body, null);
    }

    @Async
    public void sendGenericEmail(String toEmail, String subject, String body) {
        deliver("Notification email", toEmail, subject, body, null);
    }

    private void deliver(String emailType, String toEmail, String subject, String body, String otp) {
        try {
            ensureMailConfigured();
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("{} sent to {}", emailType, toEmail);
        } catch (Exception e) {
            if (strictDelivery) {
                throw new RuntimeException(emailType + " failed: " + e.getMessage(), e);
            }
            log.info("[MAIL-CONSOLE-FALLBACK] Type={} | To={} | Subject={} | Info={}",
                    emailType, toEmail, subject, otp != null ? "OTP=" + otp : e.getMessage());
        }
    }

    private void ensureMailConfigured() {
        if (mailSender == null || fromEmail == null || fromEmail.isBlank()
                || "YOUR_EMAIL_ID".equalsIgnoreCase(fromEmail)
                || mailPassword == null || mailPassword.isBlank()
                || "YOUR_APP_PASSWORD".equalsIgnoreCase(mailPassword)) {
            throw new IllegalStateException("SMTP credentials are not configured; using graceful log fallback.");
        }
    }
}
