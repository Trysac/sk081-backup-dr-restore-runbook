# Rules

Every finding has severity error. Heuristics read only the inventory; they cannot verify that a
backup really exists.

## SK081-R01

- What: the backup frequency is longer than the RPO.
- Why: data written between two backups is lost on failure, so the RPO cannot be met.
- Fix: back up at least as often as the RPO, or relax the RPO with the business owner.
- Caveat: continuous replication is not modelled; set the frequency to its lag in hours.

## SK081-R02

- What: no restore test is recorded (`last_restore_test` is missing).
- Why: an untested backup is not evidence of recoverability.
- Fix: run a restore test and record its date.
- Caveat: the date is taken at face value.

## SK081-R03

- What: the last restore test is older than `test_max_age_days` (default 90) at the reference date.
- Why: audits expect periodic tests.
- Fix: repeat the test and update the date.
- Caveat: needs `as_of` or `--as-of`; skipped otherwise.

## SK081-R04

- What: `backup_domain` equals `data_domain`, compared case-insensitively.
- Why: one regional or account failure destroys both data and backup.
- Fix: move the backups to another region, account or provider.
- Caveat: only equal names are compared; the tool does not know which names overlap.

## SK081-R05

- What: the owner or the escalation contact is missing.
- Why: nobody can be called during a recovery.
- Fix: add `owner` and `escalation_contact`.
- Caveat: the values are not validated.

## SK081-R06

- What: `rto_hours` is set but `restore_steps` is empty.
- Why: an RTO without steps is a promise without a plan.
- Fix: list the restore steps and time them in a test.
- Caveat: the quality of the steps is not judged.
