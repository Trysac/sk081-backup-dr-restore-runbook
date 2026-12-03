package io.github.trysac.backup_dr_restore_runbook;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Parses the restricted YAML subset used by drplan inventories. */
final class InventoryParser {
  static final int MAX_CHARS = 1_048_576;
  static final int MAX_SYSTEMS = 1000;
  static final int MAX_STEPS = 200;
  private static final String STEPS = "restore_steps";
  private static final Set<String> KEYS =
      Set.of(
          "name",
          "data_domain",
          "backup_domain",
          "rpo_hours",
          "rto_hours",
          "backup_frequency_hours",
          "owner",
          "escalation_contact",
          "last_restore_test",
          "test_max_age_days",
          STEPS);

  private InventoryParser() {}

  static Inventory parse(String text) {
    if (text.length() > MAX_CHARS) {
      throw new InventoryException("too_large", "inventory exceeds " + MAX_CHARS + " characters");
    }
    String asOfText = null;
    boolean inSystems = false;
    int systemIndent = -1;
    String listKey = null;
    List<Map<String, String>> scalars = new ArrayList<>();
    List<Map<String, List<String>>> lists = new ArrayList<>();
    int lineNo = 0;
    for (String raw : text.lines().toList()) {
      lineNo++;
      String line = stripComment(raw);
      if (line.isBlank()) {
        continue;
      }
      if (line.indexOf('\t') >= 0) {
        throw syntax(lineNo, "tabs are not allowed");
      }
      int indent = indentOf(line);
      String body = line.strip();
      if (indent == 0) {
        String[] pair = keyValue(body, lineNo);
        inSystems = false;
        listKey = null;
        if (pair[0].equals("systems")) {
          if (!pair[1].isEmpty()) {
            throw syntax(lineNo, "systems must be a list");
          }
          inSystems = true;
        } else if (pair[0].equals("as_of")) {
          asOfText = pair[1];
        } else {
          throw syntax(lineNo, "unknown top-level key " + Report.clip(pair[0]));
        }
      } else if (!inSystems) {
        throw syntax(lineNo, "unexpected indentation");
      } else if (body.equals("-") || body.startsWith("- ")) {
        String rest = body.substring(1).strip();
        if (systemIndent < 0) {
          systemIndent = indent;
        }
        if (indent < systemIndent) {
          throw syntax(lineNo, "inconsistent indentation");
        }
        if (indent == systemIndent) {
          if (scalars.size() >= MAX_SYSTEMS) {
            throw new InventoryException(
                "too_many_systems", "more than " + MAX_SYSTEMS + " systems");
          }
          scalars.add(new LinkedHashMap<>());
          lists.add(new LinkedHashMap<>());
          listKey = null;
          if (!rest.isEmpty()) {
            listKey = addPair(rest, lineNo, last(scalars), last(lists));
          }
        } else {
          if (listKey == null) {
            throw syntax(lineNo, "list item outside restore_steps");
          }
          if (rest.isEmpty()) {
            throw syntax(lineNo, "empty list item");
          }
          List<String> steps = last(lists).get(listKey);
          if (steps.size() >= MAX_STEPS) {
            throw new InventoryException("too_many_steps", "more than " + MAX_STEPS + " steps");
          }
          steps.add(unquote(rest));
        }
      } else {
        if (scalars.isEmpty()) {
          throw syntax(lineNo, "a system entry must start with '- '");
        }
        listKey = addPair(body, lineNo, last(scalars), last(lists));
      }
    }
    if (scalars.isEmpty()) {
      throw new InventoryException("no_systems", "inventory lists no systems");
    }
    List<SystemEntry> systems = new ArrayList<>();
    for (int i = 0; i < scalars.size(); i++) {
      systems.add(build(scalars.get(i), lists.get(i)));
    }
    return new Inventory(date(asOfText, "as_of"), systems);
  }

  private static <T> T last(List<T> list) {
    return list.get(list.size() - 1);
  }

  private static InventoryException syntax(int lineNo, String message) {
    return new InventoryException("syntax", "line " + lineNo + ": " + message);
  }

  private static String stripComment(String raw) {
    char quote = 0;
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      boolean afterSpace = i == 0 || Character.isWhitespace(raw.charAt(i - 1));
      if (quote != 0) {
        if (c == quote) {
          quote = 0;
        }
      } else if ((c == '"' || c == '\'') && afterSpace) {
        quote = c;
      } else if (c == '#' && afterSpace) {
        return raw.substring(0, i);
      }
    }
    return raw;
  }

  private static int indentOf(String line) {
    int n = 0;
    while (n < line.length() && line.charAt(n) == ' ') {
      n++;
    }
    return n;
  }

  private static String unquote(String value) {
    if (value.length() >= 2) {
      char first = value.charAt(0);
      boolean quoted = first == '"' || first == '\'';
      if (quoted && value.charAt(value.length() - 1) == first) {
        return value.substring(1, value.length() - 1);
      }
    }
    return value;
  }

  private static String[] keyValue(String body, int lineNo) {
    int idx = body.indexOf(':');
    if (idx <= 0) {
      throw syntax(lineNo, "expected 'key: value'");
    }
    String key = body.substring(0, idx).strip();
    String value = unquote(body.substring(idx + 1).strip());
    return new String[] {key, value};
  }

  private static String addPair(
      String body, int lineNo, Map<String, String> scalars, Map<String, List<String>> lists) {
    String[] pair = keyValue(body, lineNo);
    String key = pair[0];
    String value = pair[1];
    if (!KEYS.contains(key)) {
      throw syntax(lineNo, "unknown key " + Report.clip(key));
    }
    if (scalars.containsKey(key) || lists.containsKey(key)) {
      throw syntax(lineNo, "duplicate key " + key);
    }
    if (key.equals(STEPS)) {
      lists.put(key, new ArrayList<>());
      if (value.isEmpty()) {
        return key;
      }
      if (value.equals("[]")) {
        return null;
      }
      throw syntax(lineNo, STEPS + " must be a list");
    }
    if (!value.isEmpty()) {
      scalars.put(key, value);
    }
    return null;
  }

  private static SystemEntry build(Map<String, String> s, Map<String, List<String>> l) {
    String name = s.get("name");
    if (name == null) {
      throw new InventoryException("missing_name", "a system has no name");
    }
    return new SystemEntry(
        name,
        s.get("data_domain"),
        s.get("backup_domain"),
        number(s, "rpo_hours", name),
        number(s, "rto_hours", name),
        number(s, "backup_frequency_hours", name),
        s.get("owner"),
        s.get("escalation_contact"),
        date(s.get("last_restore_test"), "last_restore_test"),
        maxAge(s, name),
        l.getOrDefault(STEPS, List.of()));
  }

  private static Double number(Map<String, String> s, String key, String name) {
    String value = s.get(key);
    if (value == null) {
      return null;
    }
    double d = -1;
    try {
      d = Double.parseDouble(value);
    } catch (NumberFormatException e) {
      d = -1;
    }
    if (!Double.isFinite(d) || d < 0) {
      throw new InventoryException(
          "bad_number", key + " of " + Report.clip(name) + " must be a non-negative number");
    }
    return d;
  }

  private static int maxAge(Map<String, String> s, String name) {
    String value = s.get("test_max_age_days");
    if (value == null) {
      return SystemEntry.DEFAULT_TEST_MAX_AGE_DAYS;
    }
    int days = -1;
    try {
      days = Integer.parseInt(value);
    } catch (NumberFormatException e) {
      days = -1;
    }
    if (days < 1) {
      throw new InventoryException(
          "bad_number",
          "test_max_age_days of " + Report.clip(name) + " must be a positive integer");
    }
    return days;
  }

  private static LocalDate date(String value, String key) {
    if (value == null || value.isEmpty()) {
      return null;
    }
    try {
      return LocalDate.parse(value);
    } catch (DateTimeParseException e) {
      throw new InventoryException("bad_date", key + " must be a date as YYYY-MM-DD");
    }
  }
}
