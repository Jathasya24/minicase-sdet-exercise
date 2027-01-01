package com.theragenx.minicase.cases.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.theragenx.minicase.access.application.AccessControl;
import com.theragenx.minicase.cases.application.CaseChanges;
import com.theragenx.minicase.cases.application.CaseReviewService;
import com.theragenx.minicase.shared.api.JsonBody;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cases")
class CaseController {

    private final AccessControl access;
    private final CaseReviewService cases;

    CaseController(AccessControl access, CaseReviewService cases) {
        this.access = access;
        this.cases = cases;
    }

    @GetMapping
    List<Map<String, Object>> list(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        access.currentRole(token);
        return CaseJson.of(cases.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> create(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
                               @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) String type,
                               @RequestBody(required = false) String raw) {
        JsonNode body = JsonBody.parse(raw, type);
        access.requireReviewer(token);
        return CaseJson.of(cases.createFromExtraction(CaseRequests.extraction(body)));
    }

    @GetMapping("/{caseId}")
    Map<String, Object> get(@PathVariable String caseId,
                            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        access.currentRole(token);
        return CaseJson.of(cases.get(caseId));
    }

    @PatchMapping("/{caseId}")
    Map<String, Object> save(@PathVariable String caseId,
                             @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
                             @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) String type,
                             @RequestBody(required = false) String raw) {
        JsonNode body = JsonBody.parse(raw, type);
        access.currentRole(token);
        CaseChanges changes = CaseRequests.changes(body);
        return CaseJson.of(cases.save(caseId, changes));
    }
}
