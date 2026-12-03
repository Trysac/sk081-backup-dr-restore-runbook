# Restricted YAML subset parser and explicit reference date

Status: accepted (generated, pending human review)

## Context

The inventory is YAML, but the factory allows no runtime dependencies, and the tool must be deterministic, offline and free of environment reads. Rule SK081-R03 compares the last restore test with today.

## Decision

Implement a small parser for a documented YAML subset (top-level as_of and systems, flat keys per system, one list restore_steps) with explicit size, system and step limits and a typed InventoryException with stable codes. The reference date for R03 comes from as_of in the inventory or the --as-of flag and never from the clock; without it R03 is skipped.

## Consequences

No dependencies and byte-identical output. Inventories using other YAML features are rejected with a syntax error. Users must supply a reference date to get the test-age check.
