# MiniCase SDET submission

## Run everything

Prerequisites: Java 21, Maven 3.9+, Google Chrome, and bash (Git Bash on Windows).

```sh
bash scripts/verify.sh
```

The script builds the app, starts it on port 18080 with its own temporary database, and runs all 16 tests. Stop any running copy of the app first. GitHub Actions runs the same script on every push and pull request, and uploads `test-results/` and the Surefire reports even on failure.

The build fails on: a required assertion or contract check, a scorer test, a wrong scored-decision count, an extraction error outside the baseline, a known defect that starts passing, or a service that does not start.

| Where | What |
| --- | --- |
| [Risk map](#risk-map) | Four risks and the remaining gap |
| [Defect and fix](#defect-and-fix-d1) | `evidence/before.txt`, `evidence/after.txt` |
| [Extractor evaluation](#extractor-evaluation) | `evidence/eval/run-1..3-summary.json` and `-detail.json` |

Tests are in `tests/src/test/java/minicase/`: API and SQLite (`ApiTest`), browser with Selenium (`BrowserTest`), open defects (`KnownDefectsTest`), evaluation (`ExtractionEvalTest`, `ScorerTest`).

## Defect and fix (D1)

- **Steps:** create a case with three events, edit the second, delete the third, save and reload.
- **Expected:** only the edited event changes. `openapi.yaml` says rows not listed stay as they are.
- **Observed:** the first event took the edited event's values and the edit was lost, while the page showed "Saved".
- **Impact:** silent corruption of a safety record.
- **Cause:** when anything was deleted, edits were matched to stored rows by list position instead of `record_id`.
- **Regression test:** `ApiTest.editingOneEventWhileDeletingAnotherKeepsSiblings`. Nearby behaviour: `deletingAloneKeepsSiblings`.

| Commit | ID | Result of `ApiTest` |
| --- | --- | --- |
| Baseline starter | `3f7d8c4` | no tests |
| Tests added | `2275d02` | 6 run, 1 failure (`evidence/before.txt`) |
| Fix | `b0d7d06` | 6 run, 0 failures (`evidence/after.txt`) |

## Other findings (not fixed)

| ID | Finding | Impact | Status |
| --- | --- | --- | --- |
| D2 | Changing age and events in one save drops the age change | "Saved" but not saved | Open, confirmed by known-defect test |
| D3 | Age 120 is rejected although the catalog says inclusive | Valid data refused | Open, confirmed by known-defect test |
| D4 | The Reader token can `PATCH` a case | Unauthorized writes | Open, confirmed by known-defect test |
| D5 | `POST /cases` accepts invalid values such as age 999 | Invalid records | Open, confirmed by known-defect test |
| D6 | A new case stores the reporter label, not its ID, in SQLite | Storage differs from catalog | Open, confirmed by known-defect test |
| D7 | Unvalidated `receipt_date` reaches `innerHTML` in the case list | Possible stored script injection | Open, from code reading only |
| D8 | Changing `receipt_date` does not recheck existing onset dates | 10-year rule can be broken | Open, from code reading only |
| D9 | Case ID is row count + 1 | Parallel creates may collide; tests run one at a time | Open, from code reading only |
| D10 | The page allows 500-character terms; the limit is 255 | Late rejection | Open, from code reading only |

A known-defect test passes while its defect exists and fails the build once the behaviour is corrected, so its marker must then be removed.

## Extractor evaluation

All ten reports were scored through `POST /extract`, three times.

| Run | Correct | Wrong | Missing | Extra | Both absent | Pooled score |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 82 | 3 | 1 | 0 | 1 | 95.35% |
| 2 | 82 | 3 | 1 | 0 | 1 | 95.35% |
| 3 | 82 | 3 | 1 | 0 | 1 | 95.35% |

Per field (same counts in all runs): receipt date 10/10, reporter type 10/10, patient age 8/9, term 19/19, serious 18/19, onset date 17/19.

High-confidence wrong values (same in all runs; no extra values):

| Report | Field | Expected | Actual |
| --- | --- | --- | --- |
| doc-05 | onset date, Hepatic enzyme increased | 2026-02-03 | 2026-03-02 |
| doc-08 | onset date, Muscle pain | 2026-06-05 | 2026-05-06 |
| doc-09 | patient age ("8 months") | 0 | 8 |

**Observed range:** 95.35% to 95.35%. Identical totals do not mean the extractor is deterministic: the code shows that `serious` for the two hospital events (doc-03, doc-07) is random, so the score can range from 81/86 (94.2%) to 83/86 (96.5%).

**CI gate:** no error outside a fixed list of five (the three above and those two `serious` values as missing), and exactly 86 scored decisions. This is stable despite the randomness.

**Release threshold:** pooled score at least 94% and no High-confidence wrong values. The starter fails the second condition. Trade-off: a pooled score alone could hide a new error in a lucky run, and the strict High rule blocks release until the date and age readings are fixed.

**Matching:** events are paired by term (case and spacing ignored, punctuation kept). Among duplicates the closest values win. Unmatched label values count as missing and unmatched output values as extra. False, zero and missing are distinct.

## Risk map

| Risk | Requirement | Test and level | Observed |
| --- | --- | --- | --- |
| R1: saving corrupts or loses events | Untouched siblings survive | `editingOneEventWhileDeletingAnotherKeepsSiblings`, API + SQLite | Passes after fix; related D2 still open |
| R2: a read-only user writes data | Reader is read only | `d4ReaderCannotSave`, API | Product fails (known defect) |
| R3: invalid data becomes a case | Invalid value returns 422 | `d5InvalidExtractionIsRejected`, API | Product fails (known defect) |
| R4: extractor is confidently wrong | Labels in `expected/` | `threeRunsStayWithinBaseline`, evaluation | Gate passes; 3 High-confidence errors remain |

All four risks have an automated assertion. The product meets the requirement for one (R1, with D2 open).

**Most consequential gap:** D8. A reviewer moves `receipt_date` later and an untouched onset date becomes more than 10 years older, yet the suite still passes. Proposed check: seed onset 2016-03-15 with receipt 2026-03-14, patch the receipt date to 2026-03-20, and assert 422 with stored values unchanged.

## Assumptions and unfinished work

- Responses are validated against `openapi.yaml`; request validation is off because rejection tests send invalid bodies on purpose.
- The term-length rule is the boundary test, because the age boundary is itself defective (D3).
- Unfinished: D2 to D10 are not fixed, D7 to D10 are not reproduced, and code coverage was not measured.
- Next check: the D8 assertion described under the risk map.
- Active time: about 6-7 hours.

## Use of AI tools

I used Claude. It analysed the starter code, proposed the findings and drafted the tests, the verify script, the CI workflow and this README; it also gave me the code change for D1. I reproduced D1 by hand in the browser, applied the fix, and ran the tests locally and in GitHub Actions, checking that the D1 test failed before the fix and passed after it. D2 to D6 were confirmed by running the automated tests, not by hand.

---

# Original starter README

# MiniCase

Read **MiniCase-SDET-Exercise.pdf** in this directory for the assignment and scoring. MiniCase is a local web app for reviewing fictional drug-safety reports. It is a Java 21 Spring Boot service with a SQLite database and a plain HTML page. Its extractor runs locally with no model account or API key.

## Run the starter

Run commands from the directory containing this README. Use either setup below. The review page is at http://127.0.0.1:8000/ and the health check is at http://127.0.0.1:8000/health. Both methods use `data/minicase.db` in this directory by default.

**Docker Compose**

```sh
docker compose up --build
```

Stop with Ctrl+C. To remove the exercise container and network after stopping, run `docker compose down`. The SQLite file lives in the host-side `data/` directory.

**Local Java** (Java 21 and Maven 3.9 or later are the verified versions)

```sh
mvn -f app/pom.xml package
java -jar app/target/minicase.jar
```

`mvn -f app/pom.xml spring-boot:run` also starts the service from this directory. To select a separate SQLite file, set `MINICASE_DB` to its absolute path before starting the service. To use another port, set `PORT`.

## Explore the workflow

1. Open the review page as Reviewer. Paste the contents of `documents/doc-01.txt`, select **Extract**, then **Create case**.
2. Read the case ID. Edit a field, select **Save**, reload and reopen the case. Events can be added and removed in the editor.
3. Compare the result with a fresh API read. To inspect storage, open the host file read-only from the starter directory, for example `sqlite3 "file:data/minicase.db?mode=ro"`.

The API uses `Authorization: Bearer <token>` for the operations in `openapi.yaml` except `GET /health`. The public web page includes the two fictional demo tokens in its role selector.

| Role | Sandbox token | Intended access |
| --- | --- | --- |
| Reviewer | `reviewer-token-7f3a` | Read and write |
| Reader | `reader-token-2c9d` | Read only |

| Resource | Purpose |
| --- | --- |
| `openapi.yaml` | Versioned HTTP contract. |
| `catalog.json` | Field meanings, limits, required values and code IDs. |
| `documents/`, `expected/` | Ten synthetic input reports and independently supplied reference values. |
| `app/` | The Spring Boot service. Each area (`access`, `catalog`, `extraction`, `cases`) has its own `domain`, `application`, `infrastructure` and `api` packages under `app/src/main/java/com/theragenx/minicase/`. |
| `web/` | The review page. |
| `POST /test-api/seed` | Set up an independently identifiable valid case; returns the generated case and IDs. |
| `POST /test-api/reset` | Clears the **whole** instance. Use only on a disposable instance you own, outside concurrent tests. |

The starter intentionally contains no candidate tests, test project or workflow. Add your tests in the structure you choose, for example a separate Maven or Gradle project in this repository. Add the exact setup and verification commands for your submission here.