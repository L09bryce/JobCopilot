package com.careerpilot.resume.application;

import com.careerpilot.resume.domain.ProfessionalProfile;
import com.careerpilot.resume.domain.Resume;

public record ResumeUploadResult(Resume resume, ProfessionalProfile profile) {
}
