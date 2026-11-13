package com.careerpilot.resume.application;

import java.io.InputStream;

public interface DocumentTextExtractor {
    String extract(InputStream content, String mediaType);
}
