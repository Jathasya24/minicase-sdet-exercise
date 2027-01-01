package com.theragenx.minicase.extraction.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.theragenx.minicase.access.application.AccessControl;
import com.theragenx.minicase.extraction.application.ExtractionService;
import com.theragenx.minicase.shared.api.BodyReader;
import com.theragenx.minicase.shared.api.JsonBody;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ExtractionController {

    private final AccessControl access;
    private final ExtractionService extraction;

    ExtractionController(AccessControl access, ExtractionService extraction) {
        this.access = access;
        this.extraction = extraction;
    }

    @PostMapping("/extract")
    Map<String, Object> extract(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
                                @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) String type,
                                @RequestBody(required = false) String raw) {
        JsonNode body = JsonBody.parse(raw, type);
        access.requireReviewer(token);
        BodyReader reader = new BodyReader();
        JsonNode object = reader.object(body, null);
        String text = object == null ? null : reader.requiredString(object, "text");
        reader.finish();
        return ExtractionJson.of(extraction.extract(text));
    }
}
