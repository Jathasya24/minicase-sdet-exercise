package com.theragenx.minicase.extraction.domain;

import com.theragenx.minicase.catalog.domain.Codelist;
import com.theragenx.minicase.shared.domain.Confidence;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The MiniCase "AI" reader.
 *
 * <p>It reads a free-text safety report and returns each field with a confidence. It behaves like a
 * language model: two runs on the same text can differ.
 */
public final class ReportReader {

    private static final int TEXT = Pattern.UNICODE_CHARACTER_CLASS;
    private static final int TEXT_ANY_CASE = TEXT | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

    private static final Pattern RECEIPT_LINE = keyedLine("receipt date|date of receipt|date received|received");
    private static final Pattern REPORTER_LINE = keyedLine("reporter type|reported by|reporter|source");
    private static final Pattern AGE_LINE = keyedLine("patient age|age");

    private static final Map<String, String> REPORTER_SYNONYMS = Map.of(
            "gp", "Physician",
            "doctor", "Physician",
            "nurse", "Other Health Professional",
            "patient", "Consumer");

    private static final Pattern REPORTER_SENTENCE =
            Pattern.compile("\\bI am an? (nurse|pharmacist|physician|doctor|gp|lawyer)\\b", TEXT_ANY_CASE);
    private static final Pattern LEADING_NUMBER = Pattern.compile("^(\\d+)", TEXT);
    private static final Pattern YEAR_OLD = Pattern.compile("\\b(\\d+)-year-old\\b", TEXT);
    private static final Pattern EVENT_HEADER =
            Pattern.compile("^(?:adverse events?|events|reactions)\\s*:?\\s*$", TEXT_ANY_CASE);
    private static final Pattern EVENT_ITEM = Pattern.compile("^(?:[-*]|\\d+\\.)\\s+(.+)$", TEXT);
    private static final Pattern EVENT_PARTS = Pattern.compile("\\s+—\\s+|;|\\|", TEXT);
    private static final Pattern SERIOUS_FLAG = Pattern.compile("^serious\\s*:\\s*(yes|no)$", TEXT_ANY_CASE);
    private static final Pattern ONSET = Pattern.compile("^(?:onset|started|from)\\s*:?\\s*(.+)$", TEXT_ANY_CASE);
    private static final Pattern HOSPITAL = Pattern.compile("hospitali[sz]ed|admitted", TEXT_ANY_CASE);
    private static final Pattern LINE_BREAK =
            Pattern.compile("\\r\\n|[\\n\\r\\u000B\\f\\u001C\\u001D\\u001E\\u0085\\u2028\\u2029]");

    private final Codelist reporterTypes;
    private final Random random;

    public ReportReader(Codelist reporterTypes, Random random) {
        this.reporterTypes = reporterTypes;
        this.random = random;
    }

    public Extraction read(String text) {
        List<String> lines = new ArrayList<>();
        for (String line : LINE_BREAK.split(text, -1)) {
            lines.add(line.strip());
        }
        return new Extraction(receiptDate(lines), reporterType(lines, text), patientAge(lines, text), events(lines));
    }

    private static Pattern keyedLine(String keys) {
        return Pattern.compile("^(?:" + keys + ")\\s*:\\s*(.+)$", TEXT_ANY_CASE);
    }

    private static String keyed(List<String> lines, Pattern pattern) {
        for (String line : lines) {
            Matcher match = pattern.matcher(line);
            if (match.find()) {
                return match.group(1).strip();
            }
        }
        return null;
    }

    private ExtractedValue<LocalDate> receiptDate(List<String> lines) {
        String raw = keyed(lines, RECEIPT_LINE);
        return raw == null ? ExtractedValue.unknown() : ReportDateParser.parse(raw).asValue();
    }

    private ExtractedCode reporterType(List<String> lines, String text) {
        String raw = keyed(lines, REPORTER_LINE);
        if (raw == null) {
            Matcher match = REPORTER_SENTENCE.matcher(text);
            raw = match.find() ? match.group(1) : null;
        }
        if (raw == null) {
            return new ExtractedCode(null, null, Confidence.LOW);
        }

        Integer codeId = reporterTypes.idFor(raw).orElse(null);
        Confidence confidence = Confidence.HIGH;
        if (codeId == null) {
            String synonym = REPORTER_SYNONYMS.get(raw.toLowerCase(Locale.ROOT));
            codeId = synonym == null ? null : reporterTypes.idFor(synonym).orElse(null);
            confidence = Confidence.LOW;
        }
        String label = codeId == null ? null : reporterTypes.labelFor(codeId).orElse(null);
        return new ExtractedCode(codeId, label, confidence);
    }

    private ExtractedValue<Integer> patientAge(List<String> lines, String text) {
        String raw = keyed(lines, AGE_LINE);
        Matcher match = raw != null ? LEADING_NUMBER.matcher(raw) : YEAR_OLD.matcher(text);
        return match.find() ? ExtractedValue.high(Integer.parseInt(match.group(1))) : ExtractedValue.unknown();
    }

    private List<ExtractedEvent> events(List<String> lines) {
        List<ExtractedEvent> events = new ArrayList<>();
        boolean inside = false;
        for (String line : lines) {
            if (EVENT_HEADER.matcher(line).find()) {
                inside = true;
                continue;
            }
            if (!inside) {
                continue;
            }
            Matcher match = EVENT_ITEM.matcher(line);
            if (match.find()) {
                events.add(event(match.group(1)));
            } else if (!line.isEmpty()) {
                inside = false;
            }
        }
        // The language model does not keep the document order.
        Collections.shuffle(events, random);
        return events;
    }

    private ExtractedEvent event(String raw) {
        List<String> parts = new ArrayList<>();
        for (String part : EVENT_PARTS.split(raw, -1)) {
            if (!part.strip().isEmpty()) {
                parts.add(part.strip());
            }
        }
        String term = parts.get(0);

        ExtractedValue<Boolean> serious = ExtractedValue.unknown();
        ExtractedValue<LocalDate> onset = ExtractedValue.unknown();
        for (String part : parts.subList(1, parts.size())) {
            Matcher flag = SERIOUS_FLAG.matcher(part);
            if (flag.find()) {
                serious = ExtractedValue.high(flag.group(1).equalsIgnoreCase("yes"));
                continue;
            }
            Matcher when = ONSET.matcher(part);
            if (when.find()) {
                onset = ReportDateParser.parse(when.group(1)).asValue();
                continue;
            }
            if (serious.value() == null && HOSPITAL.matcher(part).find()) {
                // Seriousness is implicit here, and the model is not stable on it.
                serious = new ExtractedValue<>(random.nextBoolean() ? Boolean.TRUE : null, Confidence.LOW);
            }
        }
        return new ExtractedEvent(ExtractedValue.high(term), serious, onset);
    }
}
