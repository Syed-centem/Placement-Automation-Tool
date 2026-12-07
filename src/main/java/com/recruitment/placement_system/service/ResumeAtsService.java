package com.recruitment.placement_system.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recruitment.placement_system.entity.PatDrive;
import com.recruitment.placement_system.entity.ResumeAnalysis;
import com.recruitment.placement_system.entity.StudentProfile;
import com.recruitment.placement_system.repository.ApplicationRepository;
import com.recruitment.placement_system.repository.PatDriveRepository;
import com.recruitment.placement_system.repository.ResumeAnalysisRepository;
import com.recruitment.placement_system.repository.StudentProfileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ResumeAtsService {

    @Autowired private PdfExtractionService pdfExtractionService;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private PatDriveRepository driveRepository;
    @Autowired private ResumeAnalysisRepository analysisRepository;
    @Autowired private ApplicationRepository applicationRepository;

    @Value("${app.ai.gemini-api-key:}")
    private String geminiApiKey;

    @Value("${app.ai.openai-api-key:}")
    private String openaiApiKey;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private final ObjectMapper mapper = new ObjectMapper();

    private static final List<String> TECH_TAXONOMY = List.of(
            "java", "spring", "spring boot", "python", "javascript", "typescript", "react", "node.js", "nodejs",
            "angular", "vue", "sql", "mysql", "postgresql", "mongodb", "redis", "docker", "kubernetes", "aws",
            "gcp", "azure", "git", "ci/cd", "microservices", "rest api", "graphql", "kafka", "html", "css",
            "tailwind", "c++", "c#", "go", "rust", "data structures", "algorithms", "oop", "system design",
            "machine learning", "deep learning", "tensorflow", "pytorch", "pandas", "numpy", "linux", "junit",
            "agile", "scrum", "hibernate", "jpa", "maven", "gradle", "next.js", "fastapi", "django"
    );

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "from", "have", "will", "your", "you", "are", "our",
            "who", "can", "able", "work", "team", "role", "job", "candidate", "experience", "years", "using",
            "strong", "good", "skills", "knowledge", "required", "preferred", "looking", "build", "develop",
            "software", "engineer", "developer", "must", "plus", "should", "into", "about", "more", "than"
    );

    public Map<String, Object> analyze(Long studentId, Long driveId, String customJd, MultipartFile file) {
        StudentProfile profile = profileRepository.findByUserId(studentId).orElse(null);

        String resumeText = "";
        if (file != null && !file.isEmpty()) {
            resumeText = pdfExtractionService.extractText(file);
        }
        if ((resumeText == null || resumeText.isBlank()) && profile != null) {
            if (profile.getResumeText() != null && !profile.getResumeText().isBlank()) {
                resumeText = profile.getResumeText();
            } else if (profile.getResumeUrl() != null && profile.getResumeUrl().startsWith("/uploads/")) {
                Path p = Paths.get(uploadDir).resolve(profile.getResumeUrl().replaceFirst("^/uploads/", ""));
                resumeText = pdfExtractionService.extractTextFromPath(p);
            }
        }
        if ((resumeText == null || resumeText.isBlank()) && profile != null) {
            // Synthesize profile text if student has filled skills & academics even before PDF upload
            resumeText = String.join(" ",
                    safe(profile.getDegreeName()), safe(profile.getSpecialization()),
                    safe(profile.getDepartment()), "CGPA " + safe(profile.getCgpa()),
                    safe(profile.getTechSkills()), safe(profile.getSoftSkills()));
        }

        if (resumeText == null || resumeText.isBlank()) {
            throw new IllegalArgumentException("Please upload a PDF resume or complete your skills profile first.");
        }

        PatDrive drive = driveId != null ? driveRepository.findById(driveId).orElse(null) : null;
        String jdText = (customJd != null && !customJd.isBlank()) ? customJd : "";
        if (jdText.isBlank() && drive != null) {
            jdText = String.join("\n",
                    safe(drive.getCompany()), safe(drive.getRole()), safe(drive.getJobType()),
                    safe(drive.getRequiredSkills()), safe(drive.getRounds()), safe(drive.getJobDescription()));
        }
        if (jdText.isBlank()) {
            jdText = "Full Stack Software Engineer Java Spring Boot React SQL REST API Git Docker Data Structures Algorithms";
        }

        Set<String> jdKeywords = extractKeywords(jdText, drive != null ? drive.getRequiredSkills() : null);
        String lowerResume = resumeText.toLowerCase(Locale.ROOT);

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String kw : jdKeywords) {
            if (containsKeyword(lowerResume, kw)) {
                matched.add(kw);
            } else {
                missing.add(kw);
            }
        }

        double keywordRatio = jdKeywords.isEmpty() ? 0.7 : (double) matched.size() / jdKeywords.size();
        double tfidfCosine = computeCosineSimilarity(resumeText, jdText);
        int structureBonus = computeStructureBonus(resumeText);

        int rawScore = (int) Math.round(keywordRatio * 62.0 + tfidfCosine * 25.0 + structureBonus);
        int atsScore = Math.max(18, Math.min(99, rawScore));

        String source = "TF_IDF";
        List<String> improvements = null;

        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            List<String> llmSuggestions = callGeminiSuggestions(resumeText, jdText, missing, atsScore);
            if (llmSuggestions != null && !llmSuggestions.isEmpty()) {
                improvements = llmSuggestions;
                source = "GEMINI";
            }
        } else if (openaiApiKey != null && !openaiApiKey.isBlank()) {
            List<String> llmSuggestions = callOpenAiSuggestions(resumeText, jdText, missing, atsScore);
            if (llmSuggestions != null && !llmSuggestions.isEmpty()) {
                improvements = llmSuggestions;
                source = "OPENAI";
            }
        }

        if (improvements == null || improvements.isEmpty()) {
            improvements = buildDeterministicImprovements(resumeText, matched, missing, drive);
        }

        ResumeAnalysis entity = new ResumeAnalysis();
        entity.setStudentId(studentId);
        entity.setDriveId(driveId);
        entity.setCompany(drive != null ? drive.getCompany() : "Custom JD");
        entity.setRole(drive != null ? drive.getRole() : "Target Role");
        entity.setAtsScore(atsScore);
        entity.setMatchedKeywords(String.join(", ", matched));
        entity.setMissingKeywords(String.join(", ", missing));
        entity.setSource(source);
        try {
            entity.setImprovementsJson(mapper.writeValueAsString(improvements));
        } catch (Exception e) {
            entity.setImprovementsJson("[]");
        }
        ResumeAnalysis saved = analysisRepository.save(entity);

        if (driveId != null) {
            applicationRepository.findByStudentIdAndDriveId(Math.toIntExact(studentId), driveId)
                    .ifPresent(app -> {
                        app.setAtsScore(atsScore);
                        applicationRepository.save(app);
                    });
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", saved.getId());
        result.put("atsScore", atsScore);
        result.put("matchedKeywords", matched);
        result.put("missingKeywords", missing);
        result.put("improvements", improvements);
        result.put("source", source);
        result.put("company", saved.getCompany());
        result.put("role", saved.getRole());
        result.put("resumePreview", resumeText.length() > 450 ? resumeText.substring(0, 450) + "..." : resumeText);
        result.put("analyzedAt", saved.getAnalyzedAt());
        return result;
    }

    public List<Map<String, Object>> getHistory(Long studentId) {
        return analysisRepository.findByStudentIdOrderByAnalyzedAtDesc(studentId).stream().map(a -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", a.getId());
            row.put("driveId", a.getDriveId());
            row.put("company", a.getCompany());
            row.put("role", a.getRole());
            row.put("atsScore", a.getAtsScore());
            row.put("matchedKeywords", splitCsv(a.getMatchedKeywords()));
            row.put("missingKeywords", splitCsv(a.getMissingKeywords()));
            row.put("source", a.getSource());
            row.put("analyzedAt", a.getAnalyzedAt());
            try {
                row.put("improvements", mapper.readValue(a.getImprovementsJson(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                row.put("improvements", List.of());
            }
            return row;
        }).collect(Collectors.toList());
    }

    private Set<String> extractKeywords(String jdText, String requiredSkills) {
        LinkedHashSet<String> keywords = new LinkedHashSet<>();
        if (requiredSkills != null && !requiredSkills.isBlank()) {
            Arrays.stream(requiredSkills.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(keywords::add);
        }

        String lowerJd = jdText.toLowerCase(Locale.ROOT);
        for (String term : TECH_TAXONOMY) {
            if (containsKeyword(lowerJd, term)) {
                keywords.add(capitalizeTech(term));
            }
        }

        if (keywords.size() < 8) {
            Matcher m = Pattern.compile("[a-zA-Z][a-zA-Z0-9+#./-]{2,}").matcher(lowerJd);
            Map<String, Integer> freq = new LinkedHashMap<>();
            while (m.find()) {
                String tok = m.group();
                if (!STOP_WORDS.contains(tok) && tok.length() >= 3) {
                    freq.merge(tok, 1, Integer::sum);
                }
            }
            freq.entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .limit(12)
                    .forEach(e -> keywords.add(capitalizeTech(e.getKey())));
        }
        return keywords;
    }

    private boolean containsKeyword(String lowerText, String keyword) {
        String k = keyword.toLowerCase(Locale.ROOT).trim();
        if (k.length() <= 2) {
            return Pattern.compile("\\b" + Pattern.quote(k) + "\\b").matcher(lowerText).find();
        }
        return lowerText.contains(k);
    }

    private double computeCosineSimilarity(String textA, String textB) {
        Map<String, Integer> freqA = tokenizeFreq(textA);
        Map<String, Integer> freqB = tokenizeFreq(textB);
        if (freqA.isEmpty() || freqB.isEmpty()) return 0.0;

        Set<String> all = new HashSet<>(freqA.keySet());
        all.retainAll(freqB.keySet());
        double dot = 0.0;
        for (String k : all) {
            dot += freqA.get(k) * freqB.get(k);
        }
        double normA = Math.sqrt(freqA.values().stream().mapToDouble(v -> v * v).sum());
        double normB = Math.sqrt(freqB.values().stream().mapToDouble(v -> v * v).sum());
        if (normA == 0 || normB == 0) return 0.0;
        return dot / (normA * normB);
    }

    private Map<String, Integer> tokenizeFreq(String text) {
        Map<String, Integer> map = new HashMap<>();
        Matcher m = Pattern.compile("[a-zA-Z0-9+#]{2,}").matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) {
            String w = m.group();
            if (!STOP_WORDS.contains(w)) {
                map.merge(w, 1, Integer::sum);
            }
        }
        return map;
    }

    private int computeStructureBonus(String resumeText) {
        int bonus = 3;
        String lower = resumeText.toLowerCase(Locale.ROOT);
        if (Pattern.compile("\\d+%").matcher(resumeText).find() || Pattern.compile("\\d+\\s*(ms|users|requests|lpa|x)").matcher(lower).find()) {
            bonus += 4;
        }
        if (lower.contains("project")) bonus += 2;
        if (lower.contains("experience") || lower.contains("internship")) bonus += 2;
        if (lower.contains("github") || lower.contains("linkedin")) bonus += 2;
        return bonus;
    }

    private List<String> buildDeterministicImprovements(String resumeText, List<String> matched, List<String> missing, PatDrive drive) {
        List<String> tips = new ArrayList<>();
        if (!missing.isEmpty()) {
            tips.add("Add verified project or coursework bullets showcasing missing keywords: "
                    + missing.stream().limit(5).collect(Collectors.joining(", ")) + ".");
        }
        if (!Pattern.compile("\\d+%").matcher(resumeText).find()) {
            tips.add("Quantify your impact in project bullets (e.g., 'Reduced API latency by 38% using Redis caching and indexed SQL queries').");
        }
        String lower = resumeText.toLowerCase(Locale.ROOT);
        if (!lower.contains("github") && !lower.contains("portfolio")) {
            tips.add("Include clickable GitHub/Portfolio links in the header so technical recruiters can inspect live repositories.");
        }
        if (drive != null && drive.getRole() != null) {
            tips.add("Mirror the target role '" + drive.getRole() + "' in your summary headline and lead with your strongest matching skills ("
                    + (matched.isEmpty() ? "Core CS & Problem Solving" : matched.stream().limit(4).collect(Collectors.joining(", "))) + ").");
        } else {
            tips.add("Start every experience bullet with a strong action verb (Architected, Engineered, Optimized, Automated) followed by tech stack + outcome.");
        }
        return tips;
    }

    private List<String> callGeminiSuggestions(String resumeText, String jdText, List<String> missing, int score) {
        try {
            String prompt = "You are an ATS resume coach. Current ATS score: " + score + "/100. Missing keywords: "
                    + String.join(", ", missing) + ". Give exactly 4 concise, actionable bullet-point improvements "
                    + "as a JSON array of strings. Resume excerpt: "
                    + resumeText.substring(0, Math.min(2000, resumeText.length()))
                    + "\nJD excerpt: " + jdText.substring(0, Math.min(1200, jdText.length()));

            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
            );

            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + geminiApiKey))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = mapper.readTree(response.body());
                String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
                return parseBulletLines(text);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private List<String> callOpenAiSuggestions(String resumeText, String jdText, List<String> missing, int score) {
        try {
            String prompt = "Current ATS score: " + score + "/100. Missing keywords: "
                    + String.join(", ", missing) + ". Return 4 concise bullet-point resume improvements (one per line). Resume: "
                    + resumeText.substring(0, Math.min(2000, resumeText.length()))
                    + "\nJD: " + jdText.substring(0, Math.min(1200, jdText.length()));

            Map<String, Object> body = Map.of(
                    "model", "gpt-4o-mini",
                    "messages", List.of(Map.of("role", "user", "content", prompt)),
                    "max_tokens", 350
            );

            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + openaiApiKey)
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = mapper.readTree(response.body());
                String text = root.path("choices").path(0).path("message").path("content").asText("");
                return parseBulletLines(text);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private List<String> parseBulletLines(String text) {
        if (text == null || text.isBlank()) return null;
        String cleaned = text.replace("```json", "").replace("```", "").trim();
        if (cleaned.startsWith("[")) {
            try {
                return mapper.readValue(cleaned, new TypeReference<List<String>>() {});
            } catch (Exception ignored) {}
        }
        List<String> lines = Arrays.stream(cleaned.split("\\r?\\n"))
                .map(s -> s.replaceFirst("^[-*•\\d.)\\s]+", "").trim())
                .filter(s -> s.length() > 12)
                .limit(5)
                .collect(Collectors.toList());
        return lines.isEmpty() ? null : lines;
    }

    private List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    private String capitalizeTech(String term) {
        if (term.equalsIgnoreCase("sql") || term.equalsIgnoreCase("aws") || term.equalsIgnoreCase("gcp")
                || term.equalsIgnoreCase("jpa") || term.equalsIgnoreCase("oop") || term.equalsIgnoreCase("ci/cd")) {
            return term.toUpperCase(Locale.ROOT);
        }
        if (term.equalsIgnoreCase("rest api")) return "REST API";
        return Arrays.stream(term.split(" "))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(Collectors.joining(" "));
    }

    private String safe(String s) { return s != null ? s : ""; }
}
