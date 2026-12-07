package com.recruitment.placement_system;

import com.recruitment.placement_system.dto.AuthResponse;
import com.recruitment.placement_system.dto.LoginRequest;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.UserRepository;
import com.recruitment.placement_system.service.AnalyticsAndExportService;
import com.recruitment.placement_system.service.AuthService;
import com.recruitment.placement_system.service.ResumeAtsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class PlacementSystemApplicationTests {

    @Autowired private UserRepository userRepository;
    @Autowired private PatDriveRepository driveRepository;
    @Autowired private AuthService authService;
    @Autowired private ResumeAtsService atsService;
    @Autowired private AnalyticsAndExportService analyticsService;

    @Test
    void contextLoadsAndSeedsDemoData() {
        assertThat(userRepository.count()).isGreaterThanOrEqualTo(10);
        assertThat(driveRepository.count()).isGreaterThanOrEqualTo(5);

        LoginRequest login = new LoginRequest();
        login.setEmail("student@pat.edu");
        login.setPassword("Student@123");
        AuthResponse auth = authService.login(login);
        assertThat(auth.getToken()).isNotBlank();
        assertThat(auth.getRefreshToken()).isNotBlank();

        Map<String, Object> ats = atsService.analyze(auth.getUserId(), null,
                "Java Spring Boot React MySQL Docker REST API", null);
        assertThat((Integer) ats.get("atsScore")).isBetween(0, 100);

        byte[] xlsx = analyticsService.exportExcelReport("ALL", "ALL", null);
        byte[] pdf = analyticsService.exportPdfSummaryReport("ALL", "ALL", null);
        assertThat(xlsx.length).isGreaterThan(500);
        assertThat(pdf.length).isGreaterThan(500);
    }
}
