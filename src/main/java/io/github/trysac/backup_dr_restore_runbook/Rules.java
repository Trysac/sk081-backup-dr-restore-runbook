package io.github.trysac.backup_dr_restore_runbook;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** The rules SK081-R01 to SK081-R06, applied in a fixed order. */
final class Rules {
  static final String R01 = "SK081-R01";
  static final String R02 = "SK081-R02";
  static final String R03 = "SK081-R03";
  static final String R04 = "SK081-R04";
  static final String R05 = "SK081-R05";
  static final String R06 = "SK081-R06";

  private Rules() {}

  static List<Finding> checkAll(Inventory inventory, LocalDate asOf) {
    List<Finding> found = new ArrayList<>();
    for (SystemEntry s : inventory.systems()) {
      found.addAll(check(s, asOf));
    }
    return List.copyOf(found);
  }

  static List<Finding> check(SystemEntry s, LocalDate asOf) {
    List<Finding> found = new ArrayList<>();
    String n = s.name();
    Double freq = s.backupFrequencyHours();
    Double rpo = s.rpoHours();
    if (freq != null && rpo != null && freq > rpo) {
      String text = "backup every " + Report.num(freq) + " h exceeds the RPO of ";
      found.add(new Finding(R01, n, text + Report.num(rpo) + " h"));
    }
    LocalDate last = s.lastRestoreTest();
    if (last == null) {
      found.add(new Finding(R02, n, "no restore test recorded"));
    } else if (asOf != null) {
      long age = ChronoUnit.DAYS.between(last, asOf);
      if (age > s.testMaxAgeDays()) {
        String text = "last restore test " + last + " is " + age + " days old, limit ";
        found.add(new Finding(R03, n, text + s.testMaxAgeDays() + " days"));
      }
    }
    String data = s.dataDomain();
    String backup = s.backupDomain();
    if (data != null && backup != null && data.equalsIgnoreCase(backup)) {
      String text = "backup is in the same failure domain as the data: ";
      found.add(new Finding(R04, n, text + Report.clip(data)));
    }
    boolean noOwner = isBlank(s.owner());
    boolean noContact = isBlank(s.escalationContact());
    if (noOwner || noContact) {
      String what = "escalation contact";
      if (noOwner && noContact) {
        what = "owner and escalation contact";
      } else if (noOwner) {
        what = "owner";
      }
      found.add(new Finding(R05, n, "no " + what));
    }
    Double rto = s.rtoHours();
    if (rto != null && s.restoreSteps().isEmpty()) {
      String text = "RTO of " + Report.num(rto) + " h has no restore steps behind it";
      found.add(new Finding(R06, n, text));
    }
    return found;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
