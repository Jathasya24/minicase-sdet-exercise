package com.theragenx.minicase.extraction.domain;

import com.theragenx.minicase.shared.domain.Confidence;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the dates written in safety reports. */
final class ReportDateParser {

    private static final int TEXT = Pattern.UNICODE_CHARACTER_CLASS;
    private static final int TEXT_ANY_CASE = TEXT | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

    private static final String DAY = "(3[01]|[12]\\d|0[1-9]|[1-9])";
    private static final String MONTH = "(1[0-2]|0[1-9]|[1-9])";
    private static final String YEAR = "(\\d{4})";
    private static final List<String> MONTH_NAMES = List.of(
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december");
    private static final String FULL_MONTH =
            "(september|february|november|december|january|october|august|april|march|july|june|may)";
    private static final String SHORT_MONTH = "(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)";

    private static final Pattern ISO = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})", TEXT);
    private static final Pattern ISO_COMPACT = Pattern.compile("(\\d{4})(\\d{2})(\\d{2})", TEXT);

    /** The text formats, in the order they are tried. */
    private static final List<Pattern> TEXT_FORMATS = List.of(
            Pattern.compile(DAY + "\\s+" + FULL_MONTH + "\\s+" + YEAR, TEXT_ANY_CASE),
            Pattern.compile(FULL_MONTH + "\\s+" + DAY + ",\\s+" + YEAR, TEXT_ANY_CASE),
            Pattern.compile(DAY + "\\s+" + SHORT_MONTH + "\\s+" + YEAR, TEXT_ANY_CASE),
            Pattern.compile(SHORT_MONTH + "\\s+" + DAY + ",\\s+" + YEAR, TEXT_ANY_CASE));

    private static final Pattern SLASHED = Pattern.compile("\\d{1,2}/\\d{1,2}/\\d{4}", TEXT);
    private static final Pattern MONTH_FIRST = Pattern.compile(MONTH + "/" + DAY + "/" + YEAR, TEXT);
    private static final Pattern DAY_FIRST = Pattern.compile(DAY + "/" + MONTH + "/" + YEAR, TEXT);

    private ReportDateParser() {
    }

    /** A date read from a report, or none, with the confidence of the reading. */
    record ParsedDate(LocalDate date, Confidence confidence) {

        ExtractedValue<LocalDate> asValue() {
            return new ExtractedValue<>(date, confidence);
        }
    }

    static ParsedDate parse(String raw) {
        raw = raw.strip();
        while (raw.endsWith(".")) {
            raw = raw.substring(0, raw.length() - 1);
        }

        LocalDate iso = iso(raw);
        if (iso != null) {
            return new ParsedDate(iso, Confidence.HIGH);
        }

        for (Pattern format : TEXT_FORMATS) {
            Matcher match = format.matcher(raw);
            if (!match.matches()) {
                continue;
            }
            boolean dayFirst = Character.isDigit(raw.charAt(0));
            String day = dayFirst ? match.group(1) : match.group(2);
            String month = dayFirst ? match.group(2) : match.group(1);
            LocalDate found = date(match.group(3), monthNumber(month), day);
            if (found != null) {
                return new ParsedDate(found, Confidence.HIGH);
            }
        }

        if (SLASHED.matcher(raw).matches()) {
            Matcher monthFirst = MONTH_FIRST.matcher(raw);
            if (monthFirst.matches()) {
                LocalDate found = date(monthFirst.group(3), Integer.parseInt(monthFirst.group(1)), monthFirst.group(2));
                if (found != null) {
                    return new ParsedDate(found, Confidence.HIGH);
                }
            }
            Matcher dayFirst = DAY_FIRST.matcher(raw);
            if (dayFirst.matches()) {
                LocalDate found = date(dayFirst.group(3), Integer.parseInt(dayFirst.group(2)), dayFirst.group(1));
                if (found != null) {
                    return new ParsedDate(found, Confidence.LOW);
                }
            }
        }
        return new ParsedDate(null, Confidence.LOW);
    }

    private static LocalDate iso(String raw) {
        Matcher dashed = ISO.matcher(raw);
        Matcher compact = ISO_COMPACT.matcher(raw);
        Matcher match = dashed.matches() ? dashed : compact.matches() ? compact : null;
        return match == null ? null : date(match.group(1), Integer.parseInt(match.group(2)), match.group(3));
    }

    private static LocalDate date(String year, int month, String day) {
        int y = Integer.parseInt(year);
        if (y < 1) {
            return null;
        }
        try {
            return LocalDate.of(y, month, Integer.parseInt(day));
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static int monthNumber(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (int i = 0; i < MONTH_NAMES.size(); i++) {
            String full = MONTH_NAMES.get(i);
            if (full.equals(lower) || (lower.length() == 3 && full.startsWith(lower))) {
                return i + 1;
            }
        }
        throw new IllegalArgumentException("Unknown month " + name);
    }
}
