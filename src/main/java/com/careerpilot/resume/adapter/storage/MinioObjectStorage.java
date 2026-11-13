package com.careerpilot.resume.adapter.storage;

import com.careerpilot.resume.application.ObjectStorage;
import io.minio.GetObjectArgs;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class MinioObjectStorage implements ObjectStorage {
    private final MinioClient client;
    private final String bucket;

    public MinioObjectStorage(
            @Value("${careerpilot.storage.endpoint}") String endpoint,
            @Value("${careerpilot.storage.access-key}") String accessKey,
            @Value("${careerpilot.storage.secret-key}") String secretKey,
            @Value("${careerpilot.storage.bucket}") String bucket) {
        this.client = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        this.bucket = bucket;
    }

    @Override
    public void put(String objectKey, InputStream content, long sizeBytes, String mediaType) {
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(content, sizeBytes, -1)
                    .contentType(mediaType)
                    .build());
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to store resume object", ex);
        }
    }

    private void ensureBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

    @Override
    public InputStream get(String objectKey) {
        try {
            return client.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .build());
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to read resume object", ex);
        }
    }
}
