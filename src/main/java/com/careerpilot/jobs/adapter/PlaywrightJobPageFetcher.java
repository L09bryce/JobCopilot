package com.careerpilot.jobs.adapter;

import com.careerpilot.jobs.application.JobPageFetchException;
import com.careerpilot.jobs.application.JobPageFetcher;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.options.ServiceWorkerPolicy;
import com.microsoft.playwright.options.WaitUntilState;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(prefix = "careerpilot.jobs", name = "fetcher",
        havingValue = "playwright", matchIfMissing = true)
public class PlaywrightJobPageFetcher implements JobPageFetcher {
    private static final int MAX_TEXT_LENGTH = 100_000;
    private static final int MAX_FOLLOW_UP_PAGES = 10;
    private static final int NAVIGATION_TIMEOUT_MILLIS = 60_000;
    private static final int RENDER_WAIT_MILLIS = 2_000;
    private static final Set<String> SKIPPED_RESOURCE_TYPES = Set.of("font", "image", "media");

    private final JobPageUrlValidator urlValidator;

    public PlaywrightJobPageFetcher(JobPageUrlValidator urlValidator) {
        this.urlValidator = urlValidator;
    }

    @Override
    public String fetch(URI pageUri) {
        URI safeUri = urlValidator.validate(pageUri.toString());
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch();
            try {
                BrowserContext context = browser.newContext(
                        new Browser.NewContextOptions()
                                .setServiceWorkers(ServiceWorkerPolicy.BLOCK));
                try {
                    context.route("**/*", this::routeRequest);
                    Page page = context.newPage();
                    Response response = page.navigate(safeUri.toString(),
                            new Page.NavigateOptions()
                                    .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                                    .setTimeout(NAVIGATION_TIMEOUT_MILLIS));
                    if (response == null) {
                        throw new JobPageFetchException("Job page navigation returned no response");
                    }
                    if (response.status() >= 400) {
                        throw new JobPageFetchException(
                                "Job page returned HTTP " + response.status());
                    }
                    String text = extractPageText(page);
                    if (text.isBlank()) {
                        throw new JobPageFetchException(
                                "Rendered job page contains no extractable text");
                    }
                    StringBuilder combinedText = new StringBuilder(text);
                    for (URI followUpUri : findFollowUpPages(page, safeUri)) {
                        if (combinedText.length() >= MAX_TEXT_LENGTH) {
                            break;
                        }
                        Response followUpResponse = page.navigate(followUpUri.toString(),
                                new Page.NavigateOptions()
                                        .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                                        .setTimeout(NAVIGATION_TIMEOUT_MILLIS));
                        if (followUpResponse == null || followUpResponse.status() >= 400) {
                            throw new JobPageFetchException(
                                    "Unable to load linked page " + followUpUri);
                        }
                        URI finalPageUri = URI.create(page.url());
                        if (finalPageUri.getHost() == null
                                || !finalPageUri.getHost().equalsIgnoreCase(safeUri.getHost())) {
                            throw new JobPageFetchException(
                                    "Linked page redirected to a different host");
                        }
                        String followUpText = extractPageText(page);
                        if (!followUpText.isBlank()) {
                            combinedText.append("\n\n[Linked page: ")
                                    .append(followUpUri)
                                    .append("]\n")
                                    .append(followUpText);
                        }
                    }
                    return combinedText.length() > MAX_TEXT_LENGTH
                            ? combinedText.substring(0, MAX_TEXT_LENGTH)
                            : combinedText.toString();
                } finally {
                    context.close();
                }
            } finally {
                browser.close();
            }
        } catch (PlaywrightException ex) {
            throw new JobPageFetchException("Unable to render job page with Chromium", ex);
        }
    }

    private String extractPageText(Page page) {
        page.waitForTimeout(RENDER_WAIT_MILLIS);
        Object bodyText = page.evaluate(
                "() => document.body ? document.body.innerText : ''");
        return bodyText instanceof String value ? value : "";
    }

    private List<URI> findFollowUpPages(Page page, URI sourceUri) {
        Object hrefs = page.evaluate(
                "() => Array.from(document.querySelectorAll('a[href]'), link => {"
                        + "const url = new URL(link.href); url.hash = ''; return url.href;"
                        + "})");
        if (!(hrefs instanceof List<?> values)) {
            return List.of();
        }

        Set<URI> followUpPages = new LinkedHashSet<>();
        for (Object value : values) {
            if (!(value instanceof String href)) {
                continue;
            }
            try {
                URI candidate = URI.create(href);
                if (candidate.getHost() == null
                        || !candidate.getHost().equalsIgnoreCase(sourceUri.getHost())) {
                    continue;
                }
                candidate = urlValidator.validate(candidate.toString());
                followUpPages.add(candidate);
                if (followUpPages.size() == MAX_FOLLOW_UP_PAGES) {
                    break;
                }
            } catch (JobPageFetchException ignored) {
                // Skip non-HTTP links and links to hosts that are not publicly reachable.
            }
        }
        return List.copyOf(followUpPages);
    }

    private void routeRequest(Route route) {
        if (SKIPPED_RESOURCE_TYPES.contains(route.request().resourceType())) {
            route.abort();
            return;
        }
        try {
            urlValidator.validate(route.request().url());
            route.resume();
        } catch (JobPageFetchException ex) {
            route.abort();
        }
    }
}
