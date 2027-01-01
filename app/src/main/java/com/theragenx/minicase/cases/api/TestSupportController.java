package com.theragenx.minicase.cases.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.theragenx.minicase.access.application.AccessControl;
import com.theragenx.minicase.cases.application.CaseReviewService;
import com.theragenx.minicase.shared.api.JsonBody;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Calls that set up test data. */
@RestController
@RequestMapping("/test-api")
class TestSupportController {

    private final AccessControl access;
    private final CaseReviewService cases;

    TestSupportController(AccessControl access, CaseReviewService cases) {
        this.access = access;
        this.cases = cases;
    }

    @PostMapping("/seed")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> seed(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
                             @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) String type,
                             @RequestBody(required = false) String raw) {
        JsonNode body = JsonBody.parse(raw, type);
        access.requireReviewer(token);
        return CaseJson.of(cases.seed(CaseRequests.newCase(body)));
    }

    @PostMapping("/reset")
    ResponseEntity<Void> reset(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        access.requireReviewer(token);
        cases.reset();
        return ResponseEntity.noContent().build();
    }
}
