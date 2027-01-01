package com.theragenx.minicase.catalog.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.theragenx.minicase.catalog.domain.Codelist;
import com.theragenx.minicase.catalog.domain.CodelistEntry;
import com.theragenx.minicase.catalog.domain.FieldCatalog;
import com.theragenx.minicase.shared.config.ExerciseFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Reads {@code catalog.json} once, when the service starts. */
@Configuration
class JsonCatalogLoader {

    @Bean
    FieldCatalog fieldCatalog() {
        JsonNode root;
        try {
            root = new ObjectMapper().readTree(Files.readString(ExerciseFiles.catalogFile()));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the catalog", e);
        }
        JsonNode fields = root.path("fields");
        JsonNode eventItems = fields.path("events").path("items");

        Map<String, Codelist> codelists = new LinkedHashMap<>();
        root.path("codelists").fields().forEachRemaining(entry -> {
            List<CodelistEntry> codes = new ArrayList<>();
            entry.getValue().forEach(code -> codes.add(new CodelistEntry(code.path("id").asInt(),
                    code.path("label").asText())));
            codelists.put(entry.getKey(), new Codelist(entry.getKey(), codes));
        });

        return new FieldCatalog(
                fields.path("receipt_date").path("rules").path("not_in_future").asBoolean(false),
                fields.path("patient_age").path("rules").path("min").asInt(),
                fields.path("patient_age").path("rules").path("max").asInt(),
                eventItems.path("term").path("rules").path("max_length").asInt(),
                eventItems.path("onset_date").path("rules").path("not_before_receipt_date_minus_years").asInt(0),
                codelists);
    }
}
