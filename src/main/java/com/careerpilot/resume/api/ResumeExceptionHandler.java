package com.careerpilot.resume.api;

import com.careerpilot.resume.application.InvalidResumeException;
import com.careerpilot.resume.application.GeminiUnavailableException;
import com.careerpilot.resume.application.ResumeNotFoundException;
import com.careerpilot.resume.application.ResumeProcessingException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ResumeExceptionHandler {
    @ExceptionHandler(InvalidResumeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> invalidResume(InvalidResumeException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(ResumeNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String, String> notFound(ResumeNotFoundException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(ResumeProcessingException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    Map<String, String> processing(ResumeProcessingException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(GeminiUnavailableException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> geminiUnavailable(GeminiUnavailableException ex) {
        return Map.of("error", ex.getMessage());
    }
}
