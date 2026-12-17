package com.careerpilot.jobs.adapter;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaywrightJobPageFetcherTest {
    private HttpServer server;
    private PlaywrightJobPageFetcher fetcher;
    private AtomicInteger followUpRequests;

    @BeforeEach
    void setUp() throws IOException {
        followUpRequests = new AtomicInteger();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String html;
            if (path.equals("/jobs")) {
                html = """
                        <!doctype html><html><body>
                        <p>Server-rendered placeholder</p>
                        <script>
                          document.body.innerHTML = '<h1>Rendered JavaScript job listing</h1>';
                        </script>
                        </body></html>
                        """;
            } else if (path.equals("/many-links")) {
                html = """
                        <!doctype html><html><body><script>
                          document.body.innerHTML = '<p>Source page</p>'
                            + Array.from({length: 12}, (_, i) =>
                                '<a href="/detail/' + (i + 1) + '">Open</a>').join('')
                            + '<a href="https://example.com/outside">Open external</a>';
                        </script></body></html>
                        """;
            } else if (path.startsWith("/detail/")) {
                followUpRequests.incrementAndGet();
                html = "<!doctype html><html><body><script>"
                        + "document.body.innerText = 'FOLLOW_UP_" + path.substring(8) + "';"
                        + "</script></body></html>";
            } else {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }
            byte[] body = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (var response = exchange.getResponseBody()) {
                response.write(body);
            }
        });
        server.start();

        JobPageUrlValidator validator = new JobPageUrlValidator() {
            @Override
            public URI validate(String value) {
                return URI.create(value);
            }
        };
        fetcher = new PlaywrightJobPageFetcher(validator);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void returnsTextRenderedByJavaScript() {
        String text = fetcher.fetch(URI.create(
                "http://localhost:" + server.getAddress().getPort() + "/jobs"));

        assertTrue(text.contains("Rendered JavaScript job listing"));
        assertFalse(text.contains("Server-rendered placeholder"));
    }

    @Test
    void followsAtMostTenDirectSameHostLinks() {
        String text = fetcher.fetch(URI.create(
                "http://localhost:" + server.getAddress().getPort() + "/many-links"));

        assertTrue(text.contains("FOLLOW_UP_1"));
        assertTrue(text.contains("FOLLOW_UP_10"));
        assertFalse(text.contains("FOLLOW_UP_11"));
        assertFalse(text.contains("outside"));
        assertEquals(10, followUpRequests.get());
    }
}
