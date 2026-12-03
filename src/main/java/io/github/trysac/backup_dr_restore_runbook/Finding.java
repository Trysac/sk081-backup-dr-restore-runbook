package io.github.trysac.backup_dr_restore_runbook;

/** One rule violation for one system. Every finding has severity error. */
record Finding(String rule, String system, String message) {}
