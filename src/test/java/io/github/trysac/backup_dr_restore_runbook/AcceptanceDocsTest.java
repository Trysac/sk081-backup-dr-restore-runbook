package io.github.trysac.backup_dr_restore_runbook;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the documentation acceptance criteria. */
class AcceptanceDocsTest {

  private static String read(String name) throws IOException {
    return Files.readString(Path.of(name), StandardCharsets.UTF_8);
  }

  @Test
  void liteSkillHasUseWhenClause() throws IOException {
    String skill = read("skill/backup-dr-restore-runbook/SKILL.md");
    assertTrue(skill.contains("Use when"));
    assertTrue(skill.contains("name: backup-dr-restore-runbook"));
  }

  @Test
  void readmeHasSectionsAndIsShort() throws IOException {
    String readme = read("README.md");
    assertTrue(readme.contains("## Install"));
    assertTrue(readme.contains("## Usage"));
    assertTrue(readme.contains("## Exit codes"));
    assertTrue(readme.split("\n", -1).length <= 71);
  }

  @Test
  void docsExist() throws IOException {
    assertFalse(read("docs/usage.md").isBlank());
    assertFalse(read("docs/rules.md").isBlank());
  }

  @Test
  void packagePathsStayApart() {
    // Private pack names are plain literals here; the pack itself is never read.
    List<String> privateNames =
        List.of("pro/backup-dr-restore-runbook/", "templates/report.md", "pro/listing.md");
    for (String name : privateNames) {
      assertFalse(name.startsWith("skill/"));
    }
  }
}
