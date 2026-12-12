package com.careerpilot.jobs.application;

import java.net.URI;

public interface JobPageFetcher {
    String fetch(URI pageUri);
}
