package com.careerpilot.jobs.api;

import com.careerpilot.jobs.application.JobPageFetchException;
import com.careerpilot.jobs.application.JobProfileNotReadyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class JobExceptionHandler {
    @ExceptionHandler(JobProfileNotReadyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> profileNotReady(JobProfileNotReadyException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(JobPageFetchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> pageUnavailable(JobPageFetchException ex) {
        return Map.of("error", ex.getMessage());
    }
}
