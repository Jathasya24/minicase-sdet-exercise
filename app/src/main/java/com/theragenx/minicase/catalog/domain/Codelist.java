package com.theragenx.minicase.catalog.domain;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** A named list of codes. A case stores the code ID; people see the label. */
public record Codelist(String name, List<CodelistEntry> entries) {

    public Codelist {
        entries = List.copyOf(entries);
    }

    public Set<Integer> ids() {
        Set<Integer> ids = new LinkedHashSet<>();
        entries.forEach(entry -> ids.add(entry.id()));
        return ids;
    }

    public Optional<String> labelFor(int id) {
        return entries.stream().filter(entry -> entry.id() == id).map(CodelistEntry::label).findFirst();
    }

    /** The ID whose label matches, ignoring case. */
    public Optional<Integer> idFor(String label) {
        return entries.stream()
                .filter(entry -> entry.label().equalsIgnoreCase(label))
                .map(CodelistEntry::id)
                .findFirst();
    }
}
