---
name: backup-dr-restore-runbook
description: "Write and validate backup and disaster recovery runbooks from an inventory file: RPO/RTO per system, restore steps, test cadence, gaps between backup frequency and RPO. Offline. Use when writing a disaster recovery plan or checking backups against RPO and RTO."
metadata:
  version: "1.0.0"
---

# Backup and disaster recovery runbooks

## When to use

Use for a disaster recovery plan, RPO and RTO questions, a backup restore test, or an audit or
insurance questionnaire. It reads files only; it never runs a backup or a restore.

## When NOT to use

- Running a restore test: the skill writes and validates runbooks offline; drills are run by your team.
- Service SLOs and alerting: use sre-runbooks-slo.
- Finding missing backups in Terraform or Bicep: use well-architected-iac-review.
- Systems not in an inventory file: list them first; the checks compare inventory RPO and backup frequency.
- Database migration rollback: use zero-downtime-migrations or deploy-plan-rollback.

## Agent flow

1. Collect an inventory file in YAML: one entry per system with `name`, `data_domain`,
   `backup_domain`, `rpo_hours`, `rto_hours`, `backup_frequency_hours`, `owner`,
   `escalation_contact`, `last_restore_test` and `restore_steps`.
2. Run `sh scripts/check-inventory.sh inventory.yaml`. It prints `file:line: RULE message` and
   exits 0 (clean), 1 (findings) or 2 (usage error).
3. Review the gaps against `references/checklist.md`.
4. Write one runbook per system from `references/runbook-template.md`.
5. Define the test calendar and report to the auditor in Markdown.

## Rules covered by the script

- SK081-R02: no restore test recorded.
- SK081-R05: no owner or escalation contact.
- SK081-R06: an RTO without restore steps.

The other checks (backup frequency against RPO, test age, shared failure domain) are in the
checklist for manual review.
