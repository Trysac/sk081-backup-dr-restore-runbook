package io.github.trysac.backup_dr_restore_runbook;

import java.time.LocalDate;
import java.util.List;

/** A parsed inventory: an optional reference date and the systems in input order. */
record Inventory(LocalDate asOf, List<SystemEntry> systems) {
  Inventory {
    systems = List.copyOf(systems);
  }
}
