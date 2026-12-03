package io.github.trysac.backup_dr_restore_runbook;

import java.time.LocalDate;
import java.util.List;

/** One system of the inventory. Optional values are null when absent. */
record SystemEntry(
    String name,
    String dataDomain,
    String backupDomain,
    Double rpoHours,
    Double rtoHours,
    Double backupFrequencyHours,
    String owner,
    String escalationContact,
    LocalDate lastRestoreTest,
    int testMaxAgeDays,
    List<String> restoreSteps) {
  static final int DEFAULT_TEST_MAX_AGE_DAYS = 90;

  SystemEntry {
    restoreSteps = List.copyOf(restoreSteps);
  }
}
