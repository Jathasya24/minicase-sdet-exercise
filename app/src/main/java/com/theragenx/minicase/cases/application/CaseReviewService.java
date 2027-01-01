package com.theragenx.minicase.cases.application;

import static com.theragenx.minicase.cases.application.ExtractedFields.confidence;
import static com.theragenx.minicase.cases.application.ExtractedFields.field;
import static com.theragenx.minicase.cases.application.ExtractedFields.isEmpty;
import static com.theragenx.minicase.cases.application.ExtractedFields.plain;
import static com.theragenx.minicase.cases.application.ExtractedFields.stored;
import static com.theragenx.minicase.cases.application.ExtractedFields.storedFlag;

import com.theragenx.minicase.cases.domain.AdverseEvent;
import com.theragenx.minicase.cases.domain.CaseRepository;
import com.theragenx.minicase.cases.domain.CaseRules;
import com.theragenx.minicase.cases.domain.CaseSummary;
import com.theragenx.minicase.cases.domain.SafetyCase;
import com.theragenx.minicase.catalog.domain.FieldCatalog;
import com.theragenx.minicase.shared.domain.Confidence;
import com.theragenx.minicase.shared.error.FieldError;
import com.theragenx.minicase.shared.error.InvalidInputException;
import com.theragenx.minicase.shared.error.NotFoundException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Creating, reading and saving cases. */
@Service
public class CaseReviewService {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx");
    private static final List<String> CASE_FIELDS = List.of("receipt_date", "reporter_type", "patient_age");
    private static final List<String> EVENT_FIELDS = List.of("term", "serious", "onset_date");

    private final CaseRepository cases;
    private final UnitOfWork unitOfWork;
    private final CaseRules rules;

    CaseReviewService(CaseRepository cases, UnitOfWork unitOfWork, FieldCatalog catalog) {
        this.cases = cases;
        this.unitOfWork = unitOfWork;
        this.rules = new CaseRules(catalog);
    }

    public List<CaseSummary> list() {
        return unitOfWork.run(cases::findAll);
    }

    public SafetyCase get(String caseId) {
        return unitOfWork.run(() -> load(caseId));
    }

    /** Creates a draft case from an extraction, as the page sends it. */
    public SafetyCase createFromExtraction(Map<String, Object> extraction) {
        return unitOfWork.run(() -> {
            Object fields = extraction.get("fields");
            if (!(fields instanceof Map<?, ?> values)) {
                throw new InvalidInputException("extraction.fields", "extraction.fields is required");
            }
            Map<String, Object> caseConfidence = new LinkedHashMap<>();
            for (String name : CASE_FIELDS) {
                caseConfidence.put(name, confidence(values.get(name)));
            }
            String caseId = cases.nextCaseId();
            cases.addCase(caseId,
                    stored(plain(values.get("receipt_date"))),
                    stored(plain(values.get("reporter_type"))),
                    stored(plain(values.get("patient_age"))),
                    caseConfidence, now());

            Object events = values.get("events");
            if (!isEmpty(events)) {
                if (!(events instanceof List<?> rows)) {
                    throw new IllegalArgumentException("extraction.fields.events must be a list");
                }
                for (Object row : rows) {
                    Map<?, ?> event = field(row);
                    Map<String, Object> eventConfidence = new LinkedHashMap<>();
                    for (String name : EVENT_FIELDS) {
                        eventConfidence.put(name, confidence(event.get(name)));
                    }
                    cases.addEvent(caseId,
                            stored(plain(event.get("term"))),
                            storedFlag(plain(event.get("serious"))),
                            stored(plain(event.get("onset_date"))),
                            eventConfidence);
                }
            }
            return load(caseId);
        });
    }

    /** Sets up a complete, valid case for a test. */
    public SafetyCase seed(NewCase newCase) {
        return unitOfWork.run(() -> {
            List<FieldError> errors = rules.checkCase(newCase.receiptDate(), newCase.reporterType(),
                    newCase.patientAge());
            for (int i = 0; i < newCase.events().size(); i++) {
                EventInput event = newCase.events().get(i);
                errors.addAll(rules.checkEvent(i, event.term(), event.serious(), event.onsetDate(),
                        newCase.receiptDate()));
            }
            if (!errors.isEmpty()) {
                throw new InvalidInputException(errors);
            }
            String caseId = cases.nextCaseId();
            cases.addCase(caseId, iso(newCase.receiptDate()), String.valueOf(newCase.reporterType()),
                    newCase.patientAge(), Map.of(), now());
            for (EventInput event : newCase.events()) {
                cases.addEvent(caseId, event.term(), flag(event.serious()), iso(event.onsetDate()), Map.of());
            }
            return load(caseId);
        });
    }

    /** Saves the changes of one review. */
    public SafetyCase save(String caseId, CaseChanges changes) {
        return unitOfWork.run(() -> {
            SafetyCase current = load(caseId);

            LocalDate receipt = changes.has("receipt_date") ? changes.receiptDate() : toDate(current.receiptDate());
            Integer reporter = changes.has("reporter_type") ? changes.reporterType() : current.reporterType();
            Integer age = changes.has("patient_age") ? changes.patientAge() : toInteger(current.patientAge());

            List<EventInput> events = changes.events() == null ? List.of() : changes.events();
            List<FieldError> errors = rules.checkCase(receipt, reporter, age);
            for (int i = 0; i < events.size(); i++) {
                EventInput event = events.get(i);
                errors.addAll(rules.checkEvent(i, event.term(), event.serious(), event.onsetDate(), receipt));
            }
            if (!errors.isEmpty()) {
                throw new InvalidInputException(errors);
            }

            Map<String, Object> confidence = new LinkedHashMap<>(current.confidence());
            for (String name : CASE_FIELDS) {
                if (changes.has(name)) {
                    confidence.put(name, Confidence.REVIEWED.label());
                }
            }

            if (changes.events() != null || !changes.deletedRecordIds().isEmpty()) {
                saveEvents(caseId, current.events(), events, changes.deletedRecordIds());
                cases.updateCase(caseId, iso(receipt), String.valueOf(reporter), confidence, now());
            } else {
                cases.updateCase(caseId, iso(receipt), String.valueOf(reporter), age, confidence, now());
            }
            return load(caseId);
        });
    }

    /** Removes every case. */
    public void reset() {
        unitOfWork.run(() -> {
            cases.deleteAll();
            return null;
        });
    }

    private void saveEvents(String caseId, List<AdverseEvent> existing, List<EventInput> events,
                            List<Integer> deleted) {
        Set<Integer> known = new HashSet<>();
        existing.forEach(event -> known.add(event.recordId()));
        List<Integer> referenced = new ArrayList<>(deleted);
        for (EventInput event : events) {
            if (event.recordId() != null && event.recordId() != 0) {
                referenced.add(event.recordId());
            }
        }
        List<FieldError> unknown = new ArrayList<>();
        for (Integer recordId : referenced) {
            if (!known.contains(recordId)) {
                unknown.add(new FieldError("events", "unknown record_id " + recordId));
            }
        }
        if (!unknown.isEmpty()) {
            throw new InvalidInputException(unknown);
        }

        List<EventInput> updates = events.stream().filter(event -> event.recordId() != null).toList();
        if (!deleted.isEmpty()) {
            // Keep the stored rows in step with the list the client sent.
            for (int i = 0; i < Math.min(existing.size(), updates.size()); i++) {
                updateEvent(existing.get(i).recordId(), updates.get(i));
            }
            deleted.forEach(cases::deleteEvent);
        } else {
            updates.forEach(event -> updateEvent(event.recordId(), event));
        }

        for (EventInput event : events) {
            if (event.recordId() == null) {
                cases.addEvent(caseId, event.term(), flag(event.serious()), iso(event.onsetDate()), reviewed());
            }
        }
    }

    private void updateEvent(int recordId, EventInput event) {
        cases.updateEvent(recordId, event.term(), flag(event.serious()), iso(event.onsetDate()), reviewed());
    }

    private SafetyCase load(String caseId) {
        return cases.find(caseId).orElseThrow(() -> new NotFoundException("Case " + caseId + " not found"));
    }

    private static Map<String, Object> reviewed() {
        Map<String, Object> confidence = new LinkedHashMap<>();
        EVENT_FIELDS.forEach(name -> confidence.put(name, Confidence.REVIEWED.label()));
        return confidence;
    }

    private static int flag(Boolean serious) {
        return serious ? 1 : 0;
    }

    private static String iso(LocalDate day) {
        return day == null ? null : day.toString();
    }

    private static String now() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS).format(TIMESTAMP);
    }

    private static LocalDate toDate(String stored) {
        return stored == null || stored.isEmpty() ? null : LocalDate.parse(stored);
    }

    private static Integer toInteger(Object stored) {
        if (stored == null) {
            return null;
        }
        if (stored instanceof Number number) {
            return number.intValue();
        }
        throw new IllegalStateException("Stored patient_age is not a number: " + stored);
    }
}
