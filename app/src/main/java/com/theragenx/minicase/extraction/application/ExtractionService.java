package com.theragenx.minicase.extraction.application;

import com.theragenx.minicase.catalog.domain.FieldCatalog;
import com.theragenx.minicase.extraction.domain.Extraction;
import com.theragenx.minicase.extraction.domain.ReportReader;
import com.theragenx.minicase.shared.error.InvalidInputException;
import java.util.Random;
import org.springframework.stereotype.Service;

/** Reads a safety report into a draft of a case. */
@Service
public class ExtractionService {

    private final ReportReader reader;

    ExtractionService(FieldCatalog catalog) {
        this.reader = new ReportReader(catalog.reporterTypes(), new Random());
    }

    public Extraction extract(String text) {
        if (text.strip().isEmpty()) {
            throw new InvalidInputException("text", "text is required");
        }
        return reader.read(text);
    }
}
