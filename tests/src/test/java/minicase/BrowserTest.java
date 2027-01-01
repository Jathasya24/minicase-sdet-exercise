package minicase;

import static minicase.Support.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.openqa.selenium.support.ui.ExpectedConditions.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.support.ui.WebDriverWait;

class BrowserTest {
  WebDriver driver;
  WebDriverWait wait;

  @BeforeEach void open() {
    var options = new ChromeOptions();
    options.addArguments("--headless=new", "--window-size=1600,1200");
    driver = new ChromeDriver(options);
    wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    wait.ignoring(StaleElementReferenceException.class);
    driver.get(BASE);
  }
  @AfterEach void close() {
    if (driver != null) driver.quit();
  }

  WebElement find(String css) {
    return wait.until(visibilityOfElementLocated(By.cssSelector(css)));
  }
  void click(String css) {
    wait.until(elementToBeClickable(By.cssSelector(css))).click();
  }
  String value(String css) { return find(css).getDomProperty("value"); }
  void type(String css, String text) {
    WebElement field = find(css);
    field.clear();
    field.sendKeys(text);
  }
  void openCase(String id) {
    click("#case-list tr[data-case-id='" + id + "']");
    wait.until(textToBe(By.id("case-id"), id));
  }
  void reopen(String id) {
    driver.navigate().refresh();
    openCase(id);
  }
  void save() {
    click("#save-btn");
    wait.until(textToBe(By.id("message"), "Saved."));
  }
  String row(int recordId) {
    return "#events tbody tr[data-record-id='" + recordId + "']";
  }
  int rowCount() {
    return driver.findElements(By.cssSelector("#events tbody tr")).size();
  }

  @Test void createFromReportThroughThePage() throws IOException {
    type("#report-text", Files.readString(Path.of("../documents/doc-01.txt")));
    click("#extract-btn");
    click("#create-btn");
    Pattern caseId = Pattern.compile("MC-\\d{4}");
    wait.until(textMatches(By.id("case-id"), caseId));
    String id = driver.findElement(By.id("case-id")).getText();
    reopen(id);
    assertEquals("2026-03-14", value("#receipt_date"));
    assertEquals("1", value("#reporter_type"));
    assertEquals("54", value("#patient_age"));
    assertEquals(2, rowCount());
    // Extractor shuffles event order, so compare as a set.
    assertEquals(Set.of("Severe headache", "Blurred vision"), Set.copyOf(terms(id).values()));
  }

  @Test void scalarEditPersists() {
    var c = seed("A", "B");
    String id = c.getString("case_id");
    var before = terms(id);
    reopen(id);
    type("#patient_age", "61");
    save();
    reopen(id);
    assertEquals("61", value("#patient_age"));
    assertEquals(61, read(id).getInt("patient_age"));
    assertEquals(before, terms(id));
  }

  @Test void deleteEventPersists() {
    var c = seed("A", "B");
    String id = c.getString("case_id");
    List<Integer> r = c.getList("events.record_id");
    reopen(id);
    click(row(r.get(1)) + " button");
    save();
    reopen(id);
    assertEquals(1, rowCount());
    assertEquals("A", value(row(r.get(0)) + " input[aria-label='Reported Term']"));
    assertEquals(Map.of(r.get(0), "A"), terms(id));
  }
}