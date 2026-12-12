package com.careerpilot.jobs.application;

import java.net.URI;
import java.util.List;

public interface JobPageAnalyzer {
    List<AnalyzedJobListing> analyze(String pageText, URI sourceUrl, CandidateProfile profile);
}
