package com.careerpilot.resume.application;

import java.io.InputStream;

public interface ObjectStorage {
    void put(String objectKey, InputStream content, long sizeBytes, String mediaType);

    InputStream get(String objectKey);
}
