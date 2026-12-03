package io.github.trysac.backup_dr_restore_runbook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Positive and negative cases for every rule. */
class RulesTest {
  private static final LocalDate AS_OF = LocalDate.of(2024, 6, 1);

  private static List<String> clean() {
    return new ArrayList<>(
        List.of(
            "data_domain: eu-west-1",
            "backup_domain: us-east-1",
            "rpo_hours: 4",
            "rto_hours: 8",
            "backup_frequency_hours: 1",
            "owner: team",
            "escalation_contact: oncall",
            "last_restore_test: 2024-05-15",
            "test_max_age_days: 90",
            "restore_steps:",
            "  - restore snapshot"));
  }

  private static List<String> with(List<String> lines, String prefix, String replacement) {
    List<String> out = new ArrayList<>();
    for (String l : lines) {
      if (!l.startsWith(prefix)) {
        out.add(l);
      }
    }
    if (replacement != null) {
      out.add(0, replacement);
    }
    return out;
  }

  private static List<String> noSteps(List<String> lines) {
    List<String> out = new ArrayList<>();
    for (String l : lines) {
      if (!l.startsWith("restore_steps:") && !l.startsWith("  - ")) {
        out.add(l);
      }
    }
    return out;
  }

  private static List<Finding> run(List<String> lines, LocalDate asOf) {
    String[] array = lines.toArray(new String[0]);
    Inventory inv = InventoryParser.parse(InventoryParserTest.yaml(array));
    return Rules.check(inv.systems().get(0), asOf);
  }

  private static List<String> ids(List<Finding> findings) {
    List<String> ids = new ArrayList<>();
    for (Finding f : findings) {
      ids.add(f.rule());
    }
    return ids;
  }

  @Test
  void completeInventoryHasNoFindings() {
    assertTrue(run(clean(), AS_OF).isEmpty());
  }

  @Test
  void r01DailyBackupWithRpoOfOneHour() {
    List<String> lines = with(clean(), "backup_frequency_hours:", "backup_frequency_hours: 24");
    lines = with(lines, "rpo_hours:", "rpo_hours: 1");
    List<Finding> found = run(lines, AS_OF);
    assertEquals(List.of(Rules.R01), ids(found));
    assertEquals("backup every 24 h exceeds the RPO of 1 h", found.get(0).message());
  }

  @Test
  void r01NegativeWhenFrequencyEqualsRpoAndFractionalValues() {
    List<String> equal = with(clean(), "backup_frequency_hours:", "backup_frequency_hours: 4");
    assertTrue(run(equal, AS_OF).isEmpty());
    List<String> lines = with(clean(), "rpo_hours:", "rpo_hours: 0.5");
    lines = with(lines, "backup_frequency_hours:", "backup_frequency_hours: 1");
    assertTrue(run(lines, AS_OF).get(0).message().endsWith("RPO of 0.5 h"));
  }

  @Test
  void r02NoRestoreTest() {
    List<String> lines = with(clean(), "last_restore_test:", null);
    assertEquals(List.of(Rules.R02), ids(run(lines, AS_OF)));
  }

  @Test
  void r03ExpiredTest() {
    List<String> lines = with(clean(), "last_restore_test:", "last_restore_test: 2024-01-01");
    List<Finding> found = run(lines, AS_OF);
    assertEquals(List.of(Rules.R03), ids(found));
    assertTrue(found.get(0).message().contains("152 days old, limit 90 days"));
  }

  @Test
  void r03BoundaryAndMissingReferenceDate() {
    List<String> edge = with(clean(), "last_restore_test:", "last_restore_test: 2024-03-03");
    assertTrue(run(edge, AS_OF).isEmpty());
    List<String> over = with(clean(), "last_restore_test:", "last_restore_test: 2024-03-02");
    assertEquals(List.of(Rules.R03), ids(run(over, AS_OF)));
    assertTrue(run(over, null).isEmpty());
  }

  @Test
  void r04SameFailureDomain() {
    List<String> lines = with(clean(), "backup_domain:", "backup_domain: EU-WEST-1");
    assertEquals(List.of(Rules.R04), ids(run(lines, AS_OF)));
  }

  @Test
  void r04NegativeWhenDomainUnknown() {
    assertTrue(run(with(clean(), "backup_domain:", null), AS_OF).isEmpty());
  }

  @Test
  void r05MissingOwnerOrContact() {
    List<String> noOwner = with(clean(), "owner:", null);
    assertEquals("no owner", run(noOwner, AS_OF).get(0).message());
    List<String> noContact = with(clean(), "escalation_contact:", null);
    assertEquals("no escalation contact", run(noContact, AS_OF).get(0).message());
    List<String> neither = with(noOwner, "escalation_contact:", null);
    assertEquals("no owner and escalation contact", run(neither, AS_OF).get(0).message());
    assertEquals(List.of(Rules.R05), ids(run(neither, AS_OF)));
  }

  @Test
  void r06RtoWithoutSteps() {
    List<Finding> found = run(noSteps(clean()), AS_OF);
    assertEquals(List.of(Rules.R06), ids(found));
    assertEquals("RTO of 8 h has no restore steps behind it", found.get(0).message());
  }

  @Test
  void r06NegativeWithoutRto() {
    List<String> lines = with(noSteps(clean()), "rto_hours:", null);
    assertTrue(run(lines, AS_OF).isEmpty());
  }

  @Test
  void checkAllKeepsInputOrder() {
    String text = InventoryParserTest.yaml("owner: x") + "  - name: b\n";
    Inventory inv = InventoryParser.parse(text);
    List<Finding> found = Rules.checkAll(inv, AS_OF);
    assertEquals("a", found.get(0).system());
    assertEquals("b", found.get(found.size() - 1).system());
  }
}
