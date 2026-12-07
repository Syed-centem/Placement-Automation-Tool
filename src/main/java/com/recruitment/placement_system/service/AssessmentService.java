package com.recruitment.placement_system.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recruitment.placement_system.entity.AssessmentQuestion;
import com.recruitment.placement_system.entity.AssessmentSubmission;
import com.recruitment.placement_system.entity.MockAssessment;
import com.recruitment.placement_system.entity.User;
import com.recruitment.placement_system.repository.AssessmentSubmissionRepository;
import com.recruitment.placement_system.repository.MockAssessmentRepository;
import com.recruitment.placement_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AssessmentService {

    @Autowired private MockAssessmentRepository assessmentRepository;
    @Autowired private AssessmentSubmissionRepository submissionRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationService notificationService;

    private final ObjectMapper mapper = new ObjectMapper();

    @Transactional
    public Map<String, Object> createAssessment(Long creatorId, Map<String, Object> body) {
        MockAssessment a = new MockAssessment();
        a.setTitle(str(body.get("title"), "Campus Readiness Assessment"));
        a.setDescription(str(body.get("description"), "Pre-placement aptitude and technical coding test"));
        a.setCategory(str(body.get("category"), "TECHNICAL"));
        a.setDurationMinutes(num(body.get("durationMinutes"), 30));
        a.setPassingMarks(num(body.get("passingMarks"), 50));
        a.setTargetBranches(str(body.get("targetBranches"), "ALL"));
        a.setCreatedByUserId(creatorId);
        a.setIsActive(true);

        int totalMarks = 0;
        List<Map<String, Object>> qList = (List<Map<String, Object>>) body.get("questions");
        if (qList != null) {
            for (Map<String, Object> qm : qList) {
                AssessmentQuestion q = new AssessmentQuestion();
                q.setAssessment(a);
                q.setQuestionType(str(qm.get("questionType"), "MCQ"));
                q.setPrompt(str(qm.get("prompt"), ""));
                q.setOptionA(str(qm.get("optionA"), ""));
                q.setOptionB(str(qm.get("optionB"), ""));
                q.setOptionC(str(qm.get("optionC"), ""));
                q.setOptionD(str(qm.get("optionD"), ""));
                q.setCorrectAnswer(str(qm.get("correctAnswer"), "A"));
                q.setStarterCode(str(qm.get("starterCode"), ""));
                q.setExplanation(str(qm.get("explanation"), ""));
                int marks = num(qm.get("marks"), 10);
                q.setMarks(marks);
                totalMarks += marks;
                a.getQuestions().add(q);
            }
        }
        a.setTotalMarks(totalMarks > 0 ? totalMarks : num(body.get("totalMarks"), 100));
        MockAssessment saved = assessmentRepository.save(a);
        return toDto(saved, true);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAssessments(boolean includeAnswers) {
        return assessmentRepository.findByIsActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(a -> toDto(a, includeAnswers))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAssessment(Long id, boolean includeAnswers) {
        MockAssessment a = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assessment not found"));
        return toDto(a, includeAnswers);
    }

    @Transactional
    public Map<String, Object> submitAssessment(Long assessmentId, Long studentId, Map<String, Object> body) {
        MockAssessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assessment not found"));

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));

        Map<String, String> answers = (Map<String, String>) body.getOrDefault("answers", Map.of());
        int timeTaken = num(body.get("timeTakenSeconds"), 0);

        int earned = 0;
        int total = 0;
        List<Map<String, Object>> breakdown = new ArrayList<>();

        for (AssessmentQuestion q : assessment.getQuestions()) {
            int qMarks = q.getMarks() != null ? q.getMarks() : 10;
            total += qMarks;
            String given = answers.getOrDefault(String.valueOf(q.getId()), "");
            boolean correct = false;
            int qEarned = 0;

            if ("CODING".equalsIgnoreCase(q.getQuestionType())) {
                // Evaluate coding submission against expected keyword/pattern tokens (comma-separated in correctAnswer)
                String normalizedCode = given.toLowerCase(Locale.ROOT);
                String[] expectedTokens = (q.getCorrectAnswer() != null ? q.getCorrectAnswer() : "")
                        .toLowerCase(Locale.ROOT).split(",");
                int matched = 0;
                int nonEmptyTokens = 0;
                for (String tok : expectedTokens) {
                    String t = tok.trim();
                    if (!t.isEmpty()) {
                        nonEmptyTokens++;
                        if (normalizedCode.contains(t)) matched++;
                    }
                }
                if (nonEmptyTokens == 0 && given.trim().length() >= 20) {
                    qEarned = qMarks;
                    correct = true;
                } else if (nonEmptyTokens > 0 && matched > 0) {
                    double ratio = (double) matched / nonEmptyTokens;
                    qEarned = (int) Math.round(qMarks * ratio);
                    correct = ratio >= 0.6;
                }
            } else {
                if (q.getCorrectAnswer() != null && q.getCorrectAnswer().trim().equalsIgnoreCase(given.trim())) {
                    qEarned = qMarks;
                    correct = true;
                }
            }
            earned += qEarned;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("questionId", q.getId());
            item.put("prompt", q.getPrompt());
            item.put("questionType", q.getQuestionType());
            item.put("givenAnswer", given);
            item.put("correctAnswer", q.getCorrectAnswer());
            item.put("correct", correct);
            item.put("marksEarned", qEarned);
            item.put("maxMarks", qMarks);
            item.put("explanation", q.getExplanation());
            breakdown.add(item);
        }

        double pct = total > 0 ? Math.round((earned * 1000.0) / total) / 10.0 : 0.0;
        int passingMarks = assessment.getPassingMarks() != null ? assessment.getPassingMarks() : 50;
        boolean passed = earned >= passingMarks || pct >= 50.0;

        AssessmentSubmission sub = new AssessmentSubmission();
        sub.setAssessmentId(assessment.getId());
        sub.setAssessmentTitle(assessment.getTitle());
        sub.setStudentId(studentId);
        sub.setStudentName(student.getFullName());
        sub.setStudentEmail(student.getEmail());
        sub.setScore(earned);
        sub.setTotalMarks(total);
        sub.setPercentage(pct);
        sub.setPassed(passed);
        sub.setTimeTakenSeconds(timeTaken);
        try {
            sub.setAnswersJson(mapper.writeValueAsString(answers));
        } catch (Exception e) {
            sub.setAnswersJson("{}");
        }
        AssessmentSubmission saved = submissionRepository.save(sub);

        notificationService.notifyUser(
                studentId,
                student.getEmail(),
                "Assessment Graded: " + assessment.getTitle(),
                "You scored " + earned + "/" + total + " (" + pct + "%) — " + (passed ? "PASSED" : "NEEDS PRACTICE"),
                "ASSESSMENT",
                "/student",
                false
        );

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("submissionId", saved.getId());
        res.put("assessmentId", assessment.getId());
        res.put("assessmentTitle", assessment.getTitle());
        res.put("score", earned);
        res.put("totalMarks", total);
        res.put("percentage", pct);
        res.put("passed", passed);
        res.put("breakdown", breakdown);
        res.put("submittedAt", saved.getSubmittedAt());
        return res;
    }

    public List<AssessmentSubmission> getStudentSubmissions(Long studentId) {
        return submissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId);
    }

    public Map<String, Object> getReadinessAnalytics() {
        List<AssessmentSubmission> all = submissionRepository.findAll();
        double avgPct = all.stream().mapToDouble(s -> s.getPercentage() != null ? s.getPercentage() : 0.0).average().orElse(0.0);
        long passedCount = all.stream().filter(s -> Boolean.TRUE.equals(s.getPassed())).count();

        Map<Long, List<AssessmentSubmission>> byStudent = all.stream()
                .collect(Collectors.groupingBy(AssessmentSubmission::getStudentId));

        List<Map<String, Object>> leaderboard = byStudent.entrySet().stream().map(e -> {
            List<AssessmentSubmission> subs = e.getValue();
            double studentAvg = subs.stream().mapToDouble(s -> s.getPercentage() != null ? s.getPercentage() : 0.0).average().orElse(0.0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", e.getKey());
            row.put("studentName", subs.get(0).getStudentName());
            row.put("studentEmail", subs.get(0).getStudentEmail());
            row.put("attempts", subs.size());
            row.put("avgScorePct", Math.round(studentAvg * 10.0) / 10.0);
            return row;
        }).sorted((a, b) -> Double.compare((Double) b.get("avgScorePct"), (Double) a.get("avgScorePct")))
                .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSubmissions", all.size());
        result.put("averagePercentage", Math.round(avgPct * 10.0) / 10.0);
        result.put("passRate", all.isEmpty() ? 0.0 : Math.round((passedCount * 1000.0) / all.size()) / 10.0);
        result.put("leaderboard", leaderboard);
        return result;
    }

    private Map<String, Object> toDto(MockAssessment a, boolean includeAnswers) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", a.getId());
        map.put("title", a.getTitle());
        map.put("description", a.getDescription());
        map.put("category", a.getCategory());
        map.put("durationMinutes", a.getDurationMinutes());
        map.put("totalMarks", a.getTotalMarks());
        map.put("passingMarks", a.getPassingMarks());
        map.put("targetBranches", a.getTargetBranches());
        map.put("questionCount", a.getQuestions().size());
        map.put("questions", a.getQuestions().stream().map(q -> {
            Map<String, Object> qm = new LinkedHashMap<>();
            qm.put("id", q.getId());
            qm.put("questionType", q.getQuestionType());
            qm.put("prompt", q.getPrompt());
            qm.put("optionA", q.getOptionA());
            qm.put("optionB", q.getOptionB());
            qm.put("optionC", q.getOptionC());
            qm.put("optionD", q.getOptionD());
            qm.put("starterCode", q.getStarterCode());
            qm.put("marks", q.getMarks());
            if (includeAnswers) {
                qm.put("correctAnswer", q.getCorrectAnswer());
                qm.put("explanation", q.getExplanation());
            }
            return qm;
        }).collect(Collectors.toList()));
        return map;
    }

    private String str(Object v, String fallback) {
        return v != null && !v.toString().isBlank() ? v.toString().trim() : fallback;
    }

    private int num(Object v, int fallback) {
        if (v == null) return fallback;
        try { return Integer.parseInt(v.toString()); } catch (Exception e) { return fallback; }
    }
}
