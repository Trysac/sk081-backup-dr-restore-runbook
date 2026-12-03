package io.github.trysac.backup_dr_restore_runbook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the JSON and Markdown renderers. */
class ReportTest {
  private static final String DQ = String.valueOf((char) 34);
  private static final String BS = String.valueOf((char) 92);

  @Test
  void quoteEscapesSpecialCharacters() {
    assertEquals(DQ + "a" + BS + DQ + "b" + DQ, Report.quote("a" + DQ + "b"));
    assertEquals(DQ + "a" + BS + BS + "b" + DQ, Report.quote("a" + BS + "b"));
    assertEquals(DQ + "a" + BS + "nb" + DQ, Report.quote("a" + (char) 10 + "b"));
    assertEquals(DQ + "a" + BS + "rb" + DQ, Report.quote("a" + (char) 13 + "b"));
    assertEquals(DQ + "a" + BS + "tb" + DQ, Report.quote("a" + (char) 9 + "b"));
    assertEquals(DQ + "a" + BS + "u0001b" + DQ, Report.quote("a" + (char) 1 + "b"));
    assertEquals(DQ + "plain" + DQ, Report.quote("plain"));
  }

  @Test
  void numFormatsIntegersAndFractions() {
    assertEquals("24", Report.num(24.0));
    assertEquals("0.5", Report.num(0.5));
    assertEquals("1.0E20", Report.num(1e20));
  }

  @Test
  void clipShortensLongText() {
    assertEquals("abc", Report.clip("abc"));
    assertEquals(83, Report.clip("x".repeat(300)).length());
  }

  @Test
  void jsonWithoutAsOfAndFindings() {
    String json = Report.checkJson(2, null, List.of());
    assertTrue(json.contains(Report.quote("as_of") + ": null"));
    assertTrue(json.contains(Report.quote("findings") + ": [],"));
    assertTrue(json.endsWith("}\n"));
  }

  @Test
  void jsonListsFindingsWithCommas() {
    List<Finding> found =
        List.of(new Finding("SK081-R02", "a", "m1"), new Finding("SK081-R05", "b", "m2"));
    String json = Report.checkJson(2, LocalDate.of(2024, 6, 1), found);
    assertTrue(json.contains(Report.quote("2024-06-01")));
    assertTrue(json.contains(Report.quote("m1") + "},"));
    assertTrue(json.contains(Report.quote("m2") + "}\n"));
  }

  @Test
  void markdownEscapesPipesInCells() {
    List<Finding> found = List.of(new Finding("SK081-R02", "a|b", "m"));
    String md = Report.checkMarkdown(1, LocalDate.of(2024, 6, 1), found);
    assertTrue(md.contains("| SK081-R02 | a/b | m |"));
    assertTrue(Report.checkMarkdown(1, null, List.of()).contains("No findings."));
    assertTrue(Report.checkMarkdown(1, null, List.of()).contains("SK081-R03 skipped"));
  }
}
