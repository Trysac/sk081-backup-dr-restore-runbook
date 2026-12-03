# backup-dr-restore-runbook

Offline CLI and agent skill that checks a backup and disaster recovery inventory
(RPO/RTO per system, restore steps, test cadence) and renders one runbook per
system. It never runs backups or restores, never touches the network and never
reads the environment.

## Install

Requires Java 21 and Maven.

```sh
mvn -q package
alias drplan='java -cp target/classes io.github.trysac.backup_dr_restore_runbook.Main'
```

The free skill lives in `skill/backup-dr-restore-runbook/` and needs only a POSIX shell.

## Usage

```sh
drplan check inventory.yaml [--format json|md] [--as-of YYYY-MM-DD]
drplan render inventory.yaml [--as-of YYYY-MM-DD]
```

Inventory `inventory.yaml` (inert sample):

```yaml
as_of: 2024-06-01
systems:
  - name: orders-db
    rpo_hours: 1
    backup_frequency_hours: 24
    owner: platform
    escalation_contact: oncall
    last_restore_test: 2024-05-20
    data_domain: eu-west-1
    backup_domain: us-east-1
```

Run `drplan check inventory.yaml`:

```text
# drplan check

As of: 2024-06-01
Systems: 1, findings: 1

| Rule | System | Message |
|---|---|---|
| SK081-R01 | orders-db | backup every 24 h exceeds the RPO of 1 h |
```

Rules SK081-R01 to SK081-R06 are described in `docs/rules.md`; flags and the
inventory format in `docs/usage.md`.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No findings (`render` also exits 0 when it lists gaps) |
| 1 | `check` found at least one gap |
| 2 | Usage error or unreadable or invalid inventory |
