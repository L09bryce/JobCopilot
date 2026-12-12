package com.careerpilot.jobs.adapter;

import com.careerpilot.jobs.application.JobPageFetchException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class JobPageUrlValidatorTest {
    private final JobPageUrlValidator validator = new JobPageUrlValidator();

    @Test
    void rejectsNonHttpSchemesAndCredentials() {
        assertThrows(JobPageFetchException.class,
                () -> validator.validate("file:///C:/Windows/win.ini"));
        assertThrows(JobPageFetchException.class,
                () -> validator.validate("https://user:pass@example.com/jobs"));
    }

    @Test
    void rejectsLocalAndPrivateNetworkAddresses() {
        assertThrows(JobPageFetchException.class,
                () -> validator.validate("http://localhost/jobs"));
        assertThrows(JobPageFetchException.class,
                () -> validator.validate("http://127.0.0.1/jobs"));
        assertThrows(JobPageFetchException.class,
                () -> validator.validate("http://192.168.1.10/jobs"));
    }

    @Test
    void rejectsNonStandardPortsAndFragments() {
        assertThrows(JobPageFetchException.class,
                () -> validator.validate("https://example.com:8443/jobs"));
        assertThrows(JobPageFetchException.class,
                () -> validator.validate("https://example.com/jobs#details"));
    }
}
