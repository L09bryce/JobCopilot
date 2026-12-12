package com.careerpilot.jobs.application;

public class JobPageFetchException extends RuntimeException {
    public JobPageFetchException(String message) {
        super(message);
    }

    public JobPageFetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
