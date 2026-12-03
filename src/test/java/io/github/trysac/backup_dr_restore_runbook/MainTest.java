package io.github.trysac.backup_dr_restore_runbook;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End-to-end tests of the drplan command line. */
class MainTest {
  private static final String CLEAN = "src/test/resources/fixtures/clean.yaml";
  private static final String GAPS = "src/test/resources/fixtures/gaps.yaml";
  private static final String FLAG_JSON = "--format json";
  private static final String FLAG_MD = "--format md";

  private record Result(int code, String out, String err) {}

  private static Result run(String... args) {
    ByteArrayOutputStream o = new ByteArrayOutputStream();
    ByteArrayOutputStream e = new ByteArrayOutputStream();
    int code = Main.run(args, new PrintStream(o, true, UTF_8), new PrintStream(e, true, UTF_8));
    return new Result(code, o.toString(UTF_8), e.toString(UTF_8));
  }

  private static String[] args(String command, String file, String flags) {
    List<String> list = new ArrayList<>(List.of(command, file));
    list.addAll(Arrays.asList(flags.split(" ", -1)));
    return list.toArray(new String[0]);
  }

  @Test
  void completeInventoryExitsZeroInBothFormats() {
    Result json = run(args("check", CLEAN, FLAG_JSON));
    assertEquals(0, json.code());
    assertTrue(json.out().contains(Report.quote("findings") + ": [],"));
    Result md = run(args("check", CLEAN, FLAG_MD));
    assertEquals(0, md.code());
    assertTrue(md.out().contains("No findings."));
    assertEquals("", md.err());
  }

  @Test
  void gapsExitOneAndReportEveryRule() {
    Result json = run(args("check", GAPS, FLAG_JSON));
    assertEquals(1, json.code());
    for (String id :
        List.of("SK081-R01", "SK081-R02", "SK081-R03", "SK081-R04", "SK081-R05", "SK081-R06")) {
      assertTrue(json.out().contains(id), id);
    }
    Result md = run("check", GAPS);
    assertEquals(1, md.code());
    assertTrue(md.out().contains("| SK081-R03 | old-cache |"));
  }

  @Test
  void outputIsByteIdenticalAcrossRuns() {
    assertEquals(
        run(args("check", GAPS, FLAG_JSON)).out(), run(args("check", GAPS, FLAG_JSON)).out());
    assertEquals(run("render", GAPS).out(), run("render", GAPS).out());
  }

  @Test
  void renderProducesAllSections() {
    Result result = run("render", GAPS);
    assertEquals(0, result.code());
    for (String part :
        List.of(
            "# Backup and disaster recovery runbook",
            "## Overview",
            "## billing",
            "### Objectives",
            "### Ownership",
            "### Backup",
            "### Restore steps",
            "TODO: no restore steps defined.",
            "1. Flush and rewarm the cache",
            "### Test schedule",
            "- Next test due: now (no restore test recorded)",
            "- Next test due: 2023-06-30",
            "### Gaps",
            "- SK081-R06:")) {
      assertTrue(result.out().contains(part), part);
    }
    assertTrue(run("render", CLEAN, "--format", "md").out().contains("None."));
  }

  @Test
  void asOfFlagOverridesAndMissingDateSkipsR03(@TempDir Path dir) throws IOException {
    Result late = run("check", CLEAN, "--as-of", "2025-01-01");
    assertEquals(1, late.code());
    assertTrue(late.out().contains("SK081-R03"));
    String text = Files.readString(Path.of(CLEAN), UTF_8);
    String old = text.replace("as_of: 2024-06-01", "").replace("2024-05-15", "2020-01-01");
    Path file = dir.resolve("inv.yaml");
    Files.writeString(file, old, UTF_8);
    Result skipped = run("check", file.toString());
    assertEquals(2, skipped.code());
  }

  @Test
  void usageErrorsExitTwo() {
    assertEquals(2, run().code());
    assertEquals(2, run("explode", CLEAN).code());
    assertEquals(2, run("check").code());
    assertEquals(2, run("check", CLEAN, "--format").code());
    assertEquals(2, run("check", CLEAN, "--format", "xml").code());
    assertEquals(2, run("check", CLEAN, "--as-of").code());
    assertEquals(2, run("check", CLEAN, "--as-of", "2024-13-45").code());
    assertEquals(2, run("check", CLEAN, "--verbose").code());
    assertEquals(2, run("check", CLEAN, GAPS).code());
    assertEquals(2, run(args("render", CLEAN, FLAG_JSON)).code());
    Result result = run("check");
    assertTrue(result.err().contains("usage: drplan check|render"));
  }

  @Test
  void inputErrorsExitTwo(@TempDir Path dir) throws IOException {
    Result missing = run("check", dir.resolve("nope.yaml").toString());
    assertEquals(2, missing.code());
    assertTrue(missing.err().contains("cannot read"));
    Path bad = dir.resolve("bad.yaml");
    Files.writeString(bad, "foo: 1", UTF_8);
    Result invalid = run("check", bad.toString());
    assertEquals(2, invalid.code());
    assertTrue(invalid.err().contains("unknown top-level key foo"));
    assertEquals(2, run("check", "bad\u0000name").code());
  }
}
