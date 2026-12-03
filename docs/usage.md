# Usage

## Commands

- `drplan check <inventory.yaml>`: applies rules SK081-R01 to SK081-R06 and prints the findings.
- `drplan render <inventory.yaml>`: prints a Markdown runbook with an overview table and, for each
  system, objectives, ownership, backup, restore steps, test schedule and gaps.

Run with `java -cp target/classes io.github.trysac.backup_dr_restore_runbook.Main`.

## Flags

- `--format json|md`: output format of `check` (default `md`). `render` only supports `md`.
- `--as-of YYYY-MM-DD`: reference date for SK081-R03. It overrides `as_of` in the inventory.
  The tool never reads the clock; without either date SK081-R03 is skipped.

## Inventory format

A restricted YAML subset: a top-level `as_of` date and a `systems` list. Each system accepts
`name` (required), `data_domain`, `backup_domain`, `rpo_hours`, `rto_hours`,
`backup_frequency_hours`, `owner`, `escalation_contact`, `last_restore_test` (date),
`test_max_age_days` (default 90) and `restore_steps` (a list of text, or `[]`). Anchors, flow maps
and multi-line scalars are not supported. Limits: 1048576 characters, 1000 systems, 200 steps per
system.

## JSON output

An object with `tool`, `as_of`, `findings` (each with `rule`, `severity`, `system`, `message`)
and `summary`.

## Exit codes

- `0`: no findings (also `render`, even with gaps).
- `1`: `check` found gaps.
- `2`: usage error, unreadable file or invalid inventory.
