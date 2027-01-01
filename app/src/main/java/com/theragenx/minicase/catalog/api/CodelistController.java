package com.theragenx.minicase.catalog.api;

import com.theragenx.minicase.access.application.AccessControl;
import com.theragenx.minicase.catalog.domain.CodelistEntry;
import com.theragenx.minicase.catalog.domain.FieldCatalog;
import com.theragenx.minicase.shared.error.NotFoundException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CodelistController {

    private final AccessControl access;
    private final FieldCatalog catalog;

    CodelistController(AccessControl access, FieldCatalog catalog) {
        this.access = access;
        this.catalog = catalog;
    }

    @GetMapping("/codelists/{name}")
    List<CodelistEntry> codelist(@PathVariable String name,
                                 @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        access.currentRole(token);
        return catalog.codelist(name)
                .orElseThrow(() -> new NotFoundException("Codelist " + name + " not found"))
                .entries();
    }
}
