package com.careerpilot.resume.adapter.extraction;

import com.careerpilot.resume.application.DocumentTextExtractor;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class TikaDocumentTextExtractor implements DocumentTextExtractor {
    private final Tika tika = new Tika();

    @Override
    public String extract(InputStream content, String mediaType) {
        try {
            String text = tika.parseToString(content);
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException("Resume contains no extractable text");
            }
            return text.strip();
        } catch (IOException | TikaException | RuntimeException ex) {
            throw new IllegalArgumentException("Resume document could not be parsed", ex);
        }
    }
}
