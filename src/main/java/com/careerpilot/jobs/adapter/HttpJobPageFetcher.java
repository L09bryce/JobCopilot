package com.careerpilot.jobs.adapter;

import com.careerpilot.jobs.application.JobPageFetchException;
import com.careerpilot.jobs.application.JobPageFetcher;
import com.careerpilot.resume.application.DocumentTextExtractor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

@Component
@ConditionalOnProperty(prefix = "careerpilot.jobs", name = "fetcher", havingValue = "http")
public class HttpJobPageFetcher implements JobPageFetcher {
    private static final int MAX_RESPONSE_BYTES = 2 * 1024 * 1024;
    private static final int MAX_TEXT_LENGTH = 100_000;
    private final JobPageUrlValidator urlValidator;
    private final DocumentTextExtractor textExtractor;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public HttpJobPageFetcher(JobPageUrlValidator urlValidator,
                              DocumentTextExtractor textExtractor) {
        this.urlValidator = urlValidator;
        this.textExtractor = textExtractor;
    }

    @Override
    public String fetch(URI pageUri) {
        URI safeUri = urlValidator.validate(pageUri.toString());
        HttpRequest request = HttpRequest.newBuilder(safeUri)
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "JobAgent/0.1 (public job listing discovery)")
                .header("Accept", "text/html,application/xhtml+xml")
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() >= 300 && response.statusCode() < 400) {
                response.body().close();
                throw new JobPageFetchException("Job page redirects are not followed");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                response.body().close();
                throw new JobPageFetchException("Job page returned HTTP " + response.statusCode());
            }
            String mediaType = response.headers().firstValue("Content-Type").orElse("")
                    .split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
            if (!mediaType.equals("text/html") && !mediaType.equals("application/xhtml+xml")) {
                response.body().close();
                throw new JobPageFetchException("The submitted URL must return an HTML page");
            }
            byte[] body;
            try (InputStream input = response.body()) {
                body = input.readNBytes(MAX_RESPONSE_BYTES + 1);
            }
            if (body.length > MAX_RESPONSE_BYTES) {
                throw new JobPageFetchException("Job page exceeds the 2 MB download limit");
            }
            String text;
            try {
                text = textExtractor.extract(new ByteArrayInputStream(body), mediaType);
            } catch (IllegalArgumentException ex) {
                throw new JobPageFetchException("Job page text could not be extracted", ex);
            }
            if (text.isBlank()) {
                throw new JobPageFetchException("Job page contains no extractable text");
            }
            if (text.length() > MAX_TEXT_LENGTH) {
                return text.substring(0, MAX_TEXT_LENGTH);
            }
            return text;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new JobPageFetchException("Interrupted while fetching job page", ex);
        } catch (IOException ex) {
            throw new JobPageFetchException("Unable to fetch job page", ex);
        }
    }
}
