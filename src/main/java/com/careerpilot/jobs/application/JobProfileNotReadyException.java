package com.careerpilot.jobs.application;

public class JobProfileNotReadyException extends RuntimeException {
    public JobProfileNotReadyException() {
        super("An approved resume profile with a target role is required for job discovery");
    }
}
