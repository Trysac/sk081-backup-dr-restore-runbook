# Runbook template (one per system)

## <system name>

### Objectives
- RPO: <hours>
- RTO: <hours>

### Ownership
- Owner: <team>
- Escalation contact: <on-call rota>

### Backup
- Data failure domain: <region or account>
- Backup failure domain: <a different region or account>
- Backup frequency: <hours, not above the RPO>

### Restore steps
1. <provision the target>
2. <restore the latest backup>
3. <verify the data>
4. <switch traffic and announce>

### Test schedule
- Last restore test: <date>
- Maximum age: <days>
- Next test due: <date>
- Record each test with date, tester, result and measured restore time.

### Gaps
- <findings still open>
