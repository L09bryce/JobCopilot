package com.careerpilot.resume.application;

import com.careerpilot.resume.domain.ProfessionalProfile;
import com.careerpilot.resume.domain.Resume;
import com.careerpilot.resume.infrastructure.ResumeRepository;
import com.careerpilot.resume.infrastructure.ProfessionalProfileRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class ResumeService {
    private static final long MAX_SIZE_BYTES = 10 * 1024 * 1024;
    private static final String PDF = "application/pdf";
    private static final String DOCX =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final ResumeRepository resumeRepository;
    private final ProfessionalProfileRepository profileRepository;
    private final ObjectStorage objectStorage;
    private final DocumentTextExtractor textExtractor;
    private final ProfileExtractor profileExtractor;
    private final Optional<GeminiProfileExtraction> geminiProfileExtraction;

    public ResumeService(ResumeRepository resumeRepository,
                         ProfessionalProfileRepository profileRepository,
                         ObjectStorage objectStorage,
                         DocumentTextExtractor textExtractor,
                         ProfileExtractor profileExtractor,
                         Optional<GeminiProfileExtraction> geminiProfileExtraction) {
        this.resumeRepository = resumeRepository;
        this.profileRepository = profileRepository;
        this.objectStorage = objectStorage;
        this.textExtractor = textExtractor;
        this.profileExtractor = profileExtractor;
        this.geminiProfileExtraction = geminiProfileExtraction;
    }

    @Transactional
    public ResumeUploadResult uploadAndAnalyze(UUID userId, MultipartFile file) {
        validate(file);
        try {
            byte[] content = file.getBytes();
            String checksum = sha256(content);
            UUID resumeId = UUID.randomUUID();
            String objectKey = "users/" + userId + "/resumes/" + resumeId + "/" +
                    sanitizeFilename(file.getOriginalFilename());

            objectStorage.put(objectKey, new java.io.ByteArrayInputStream(content),
                    content.length, file.getContentType());

            Resume resume = new Resume(resumeId, userId, sanitizeFilename(file.getOriginalFilename()),
                    file.getContentType(), content.length, checksum, objectKey);
            resume = resumeRepository.save(resume);

            String text = textExtractor.extract(new java.io.ByteArrayInputStream(content),
                    file.getContentType());
            ProfileExtractionResult extracted = profileExtractor.extract(text);
            ProfessionalProfile profile = profileRepository.save(new ProfessionalProfile(
                    userId, resume.getId(), extracted.fullName(), extracted.role(),
                    extracted.professionalSummary(), extracted.workExperience(),
                    extracted.education(), extracted.skills()));
            resume.markAnalyzed();
            return new ResumeUploadResult(resume, profile);
        } catch (IOException ex) {
            throw new ResumeProcessingException("Unable to read uploaded resume", ex);
        } catch (RuntimeException ex) {
            throw new ResumeProcessingException("Resume analysis failed", ex);
        }
    }

    public ProfileExtractionResult extractWithGemini(MultipartFile file) {
        validate(file);
        GeminiProfileExtraction geminiExtractor = geminiProfileExtraction.orElseThrow(() ->
                new GeminiUnavailableException(
                        "Gemini extraction is unavailable; activate the gemini Spring profile"));

        try {
            byte[] content = file.getBytes();
            String text = textExtractor.extract(new java.io.ByteArrayInputStream(content),
                    file.getContentType());
            return geminiExtractor.extract(text);
        } catch (IOException ex) {
            throw new ResumeProcessingException("Unable to read uploaded resume", ex);
        } catch (RuntimeException ex) {
            throw new ResumeProcessingException("Gemini resume extraction failed", ex);
        }
    }

    @Transactional
    public ProfessionalProfile approveProfile(UUID userId, UUID profileId) {
        ProfessionalProfile profile = profileRepository.findByIdAndUserId(profileId, userId)
                .orElseThrow(() -> new ResumeNotFoundException("Profile not found"));
        profile.approve();
        return profile;
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidResumeException("Resume file is required");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new InvalidResumeException("Resume exceeds the 10 MB limit");
        }
        if (!PDF.equals(file.getContentType()) && !DOCX.equals(file.getContentType())) {
            throw new InvalidResumeException("Only PDF and DOCX resumes are supported");
        }
        if (file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()) {
            throw new InvalidResumeException("Resume filename is required");
        }
    }

    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
