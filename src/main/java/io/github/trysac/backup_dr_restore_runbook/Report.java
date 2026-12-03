package io.github.trysac.backup_dr_restore_runbook;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Renders findings and runbooks as JSON or Markdown. Output is deterministic. */
final class Report {
  static final String NL = "\n";
  private static final char DQ = 34;
  private static final char BS = 92;
  private static final int CLIP = 80;
  private static final String NOT_SET = "not set";

  private Report() {}

  static String clip(String text) {
    return text.length() <= CLIP ? text : text.substring(0, CLIP) + "...";
  }

  static String num(double value) {
    if (Math.abs(value) < 1e15 && value == Math.rint(value)) {
      return String.valueOf((long) value);
    }
    return String.valueOf(value);
  }

  static String quote(String text) {
    StringBuilder sb = new StringBuilder().append(DQ);
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == DQ || c == BS) {
        sb.append(BS).append(c);
      } else if (c == 10) {
        sb.append(BS).append('n');
      } else if (c == 13) {
        sb.append(BS).append('r');
      } else if (c == 9) {
        sb.append(BS).append('t');
      } else if (c < 32) {
        sb.append(BS).append('u').append(String.format("%04x", (int) c));
      } else {
        sb.append(c);
      }
    }
    return sb.append(DQ).toString();
  }

  private static void line(StringBuilder sb, String text) {
    sb.append(text).append(NL);
  }

  private static String pair(String key, String value) {
    return quote(key) + ": " + quote(value);
  }

  private static String cell(String text) {
    return text.replace("|", "/");
  }

  private static String orNotSet(String value) {
    return value == null ? NOT_SET : value;
  }

  private static String hours(Double value) {
    return value == null ? NOT_SET : num(value) + " h";
  }

  private static String finding(Finding f) {
    String row = "{" + pair("rule", f.rule());
    row += ", " + pair("severity", "error");
    row += ", " + pair("system", f.system());
    row += ", " + pair("message", f.message());
    return row + "}";
  }

  static String checkJson(int systems, LocalDate asOf, List<Finding> findings) {
    StringBuilder sb = new StringBuilder();
    line(sb, "{");
    line(sb, "  " + pair("tool", "drplan") + ",");
    String asOfText = asOf == null ? "null" : quote(asOf.toString());
    line(sb, "  " + quote("as_of") + ": " + asOfText + ",");
    if (findings.isEmpty()) {
      line(sb, "  " + quote("findings") + ": [],");
    } else {
      line(sb, "  " + quote("findings") + ": [");
      for (int i = 0; i < findings.size(); i++) {
        String comma = i < findings.size() - 1 ? "," : "";
        line(sb, "    " + finding(findings.get(i)) + comma);
      }
      line(sb, "  ],");
    }
    String summary = "{" + quote("systems") + ": " + systems;
    summary += ", " + quote("findings") + ": " + findings.size() + "}";
    line(sb, "  " + quote("summary") + ": " + summary);
    line(sb, "}");
    return sb.toString();
  }

  static String checkMarkdown(int systems, LocalDate asOf, List<Finding> findings) {
    StringBuilder sb = new StringBuilder();
    line(sb, "# drplan check");
    line(sb, "");
    String asOfText = NOT_SET + " (SK081-R03 skipped)";
    if (asOf != null) {
      asOfText = asOf.toString();
    }
    line(sb, "As of: " + asOfText);
    line(sb, "Systems: " + systems + ", findings: " + findings.size());
    line(sb, "");
    if (findings.isEmpty()) {
      line(sb, "No findings.");
      return sb.toString();
    }
    line(sb, "| Rule | System | Message |");
    line(sb, "|---|---|---|");
    for (Finding f : findings) {
      line(sb, "| " + f.rule() + " | " + cell(f.system()) + " | " + cell(f.message()) + " |");
    }
    return sb.toString();
  }

  static String runbook(Inventory inventory, LocalDate asOf) {
    StringBuilder sb = new StringBuilder();
    line(sb, "# Backup and disaster recovery runbook");
    line(sb, "");
    line(sb, "As of: " + (asOf == null ? NOT_SET : asOf.toString()));
    line(sb, "");
    line(sb, "## Overview");
    line(sb, "");
    line(sb, "| System | RPO | RTO | Backup every | Last restore test | Findings |");
    line(sb, "|---|---|---|---|---|---|");
    for (SystemEntry s : inventory.systems()) {
      List<String> cols = new ArrayList<>();
      cols.add(cell(s.name()));
      cols.add(hours(s.rpoHours()));
      cols.add(hours(s.rtoHours()));
      cols.add(hours(s.backupFrequencyHours()));
      cols.add(s.lastRestoreTest() == null ? "never" : s.lastRestoreTest().toString());
      cols.add(String.valueOf(Rules.check(s, asOf).size()));
      line(sb, "| " + String.join(" | ", cols) + " |");
    }
    for (SystemEntry s : inventory.systems()) {
      system(sb, s, asOf);
    }
    return sb.toString();
  }

  private static void system(StringBuilder sb, SystemEntry s, LocalDate asOf) {
    line(sb, "");
    line(sb, "## " + s.name());
    line(sb, "");
    line(sb, "### Objectives");
    line(sb, "");
    line(sb, "- RPO: " + hours(s.rpoHours()));
    line(sb, "- RTO: " + hours(s.rtoHours()));
    line(sb, "");
    line(sb, "### Ownership");
    line(sb, "");
    line(sb, "- Owner: " + orNotSet(s.owner()));
    line(sb, "- Escalation contact: " + orNotSet(s.escalationContact()));
    line(sb, "");
    line(sb, "### Backup");
    line(sb, "");
    line(sb, "- Data failure domain: " + orNotSet(s.dataDomain()));
    line(sb, "- Backup failure domain: " + orNotSet(s.backupDomain()));
    line(sb, "- Backup frequency: " + hours(s.backupFrequencyHours()));
    line(sb, "");
    line(sb, "### Restore steps");
    line(sb, "");
    List<String> steps = s.restoreSteps();
    if (steps.isEmpty()) {
      line(sb, "TODO: no restore steps defined.");
    }
    for (int i = 0; i < steps.size(); i++) {
      line(sb, (i + 1) + ". " + steps.get(i));
    }
    line(sb, "");
    line(sb, "### Test schedule");
    line(sb, "");
    LocalDate last = s.lastRestoreTest();
    String due = "now (no restore test recorded)";
    if (last != null) {
      due = last.plusDays(s.testMaxAgeDays()).toString();
    }
    line(sb, "- Last restore test: " + (last == null ? "never" : last.toString()));
    line(sb, "- Maximum age: " + s.testMaxAgeDays() + " days");
    line(sb, "- Next test due: " + due);
    line(sb, "- Record each test with date, tester, result and measured restore time.");
    line(sb, "");
    line(sb, "### Gaps");
    line(sb, "");
    List<Finding> gaps = Rules.check(s, asOf);
    if (gaps.isEmpty()) {
      line(sb, "None.");
    }
    for (Finding f : gaps) {
      line(sb, "- " + f.rule() + ": " + f.message());
    }
  }
}
