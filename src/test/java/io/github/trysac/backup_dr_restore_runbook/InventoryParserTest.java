package io.github.trysac.backup_dr_restore_runbook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Tests of the restricted YAML parser. */
class InventoryParserTest {
  private static final String NL = "\n";

  static String yaml(String... lines) {
    StringBuilder sb = new StringBuilder("systems:").append(NL).append("  - name: a").append(NL);
    for (String l : lines) {
      sb.append("    ").append(l).append(NL);
    }
    return sb.toString();
  }

  private static String codeOf(String text) {
    try {
      InventoryParser.parse(text);
    } catch (InventoryException e) {
      return e.code();
    }
    return "none";
  }

  @Test
  void parsesEveryField() throws IOException {
    String text = Files.readString(Path.of("src/test/resources/fixtures/clean.yaml"));
    Inventory inv = InventoryParser.parse(text);
    assertEquals(LocalDate.of(2024, 6, 1), inv.asOf());
    SystemEntry s = inv.systems().get(0);
    assertEquals("orders-db", s.name());
    assertEquals("eu-west-1", s.dataDomain());
    assertEquals("us-east-1", s.backupDomain());
    assertEquals(4.0, s.rpoHours());
    assertEquals(8.0, s.rtoHours());
    assertEquals(1.0, s.backupFrequencyHours());
    assertEquals("platform-team", s.owner());
    assertEquals("oncall-platform", s.escalationContact());
    assertEquals(LocalDate.of(2024, 5, 15), s.lastRestoreTest());
    assertEquals(90, s.testMaxAgeDays());
    assertEquals(3, s.restoreSteps().size());
  }

  @Test
  void handlesQuotesCommentsAndDefaults() {
    String owner = "owner: \"team # one\" # note";
    String test = "last_restore_test: '2024-05-15'";
    Inventory inv = InventoryParser.parse(yaml(owner, test, "escalation_contact:"));
    SystemEntry s = inv.systems().get(0);
    assertEquals("team # one", s.owner());
    assertEquals(LocalDate.of(2024, 5, 15), s.lastRestoreTest());
    assertNull(s.escalationContact());
    assertNull(inv.asOf());
    assertEquals(90, s.testMaxAgeDays());
    assertTrue(s.restoreSteps().isEmpty());
  }

  @Test
  void acceptsDashOnItsOwnLineAndBlankLines() {
    String text = "# top" + NL + NL + "systems:" + NL + "  -" + NL + "    name: b" + NL;
    assertEquals("b", InventoryParser.parse(text).systems().get(0).name());
  }

  @Test
  void parsesStepsAtKeyIndent() {
    String text = yaml("restore_steps:", "- one", "- \"two\"");
    assertEquals(2, InventoryParser.parse(text).systems().get(0).restoreSteps().size());
  }

  @Test
  void rejectsSyntaxErrors() {
    assertEquals("syntax", codeOf("systems:" + NL + "\t- name: a"));
    assertEquals("syntax", codeOf("foo: 1"));
    assertEquals("syntax", codeOf("  x: 1"));
    assertEquals("syntax", codeOf("systems: x"));
    assertEquals("syntax", codeOf("bogus"));
    assertEquals("syntax", codeOf(yaml("color: red")));
    assertEquals("syntax", codeOf(yaml("owner: x", "owner: y")));
    assertEquals("syntax", codeOf(yaml("restore_steps: nope")));
    assertEquals("syntax", codeOf(yaml("owner: x", "- item")));
    assertEquals("syntax", codeOf(yaml("restore_steps:", "  -")));
    assertEquals("syntax", codeOf(yaml("justtext")));
    assertEquals("syntax", codeOf("systems:" + NL + "  name: a"));
    assertEquals("syntax", codeOf("systems:" + NL + "    - name: a" + NL + "  - name: b"));
  }

  @Test
  void rejectsBadValues() {
    assertEquals("bad_number", codeOf(yaml("rpo_hours: abc")));
    assertEquals("bad_number", codeOf(yaml("rto_hours: -1")));
    assertEquals("bad_number", codeOf(yaml("backup_frequency_hours: NaN")));
    assertEquals("bad_number", codeOf(yaml("test_max_age_days: 0")));
    assertEquals("bad_number", codeOf(yaml("test_max_age_days: abc")));
    assertEquals("bad_date", codeOf(yaml("last_restore_test: 2024-13-45")));
    assertEquals("bad_date", codeOf("as_of: soon" + NL + yaml()));
    assertEquals("missing_name", codeOf("systems:" + NL + "  - owner: x"));
    assertEquals("no_systems", codeOf("as_of: 2024-01-01"));
    assertEquals("no_systems", codeOf("systems:"));
  }

  @Test
  void enforcesLimits() {
    assertEquals("too_large", codeOf("a".repeat(InventoryParser.MAX_CHARS + 1)));
    StringBuilder many = new StringBuilder("systems:").append(NL);
    for (int i = 0; i <= InventoryParser.MAX_SYSTEMS; i++) {
      many.append("  - name: s").append(i).append(NL);
    }
    assertEquals("too_many_systems", codeOf(many.toString()));
    StringBuilder steps = new StringBuilder(yaml("restore_steps:"));
    for (int i = 0; i <= InventoryParser.MAX_STEPS; i++) {
      steps.append("      - step").append(i).append(NL);
    }
    assertEquals("too_many_steps", codeOf(steps.toString()));
  }

  @Test
  void clipsLongInputInMessages() {
    InventoryException error = null;
    try {
      InventoryParser.parse(yaml("k".repeat(500) + ": 1"));
    } catch (InventoryException e) {
      error = e;
    }
    assertTrue(error != null && error.getMessage().length() < 200);
  }
}
