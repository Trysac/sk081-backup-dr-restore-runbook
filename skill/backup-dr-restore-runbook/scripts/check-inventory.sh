#!/bin/sh
# Lite checks SK081-R02, SK081-R05 and SK081-R06 on an inventory file. Offline, read only.
# Output: file:line: RULE system: message. Exit 0 clean, 1 findings, 2 usage error.
if [ "$#" -ne 1 ] || [ ! -r "$1" ]; then
  echo "usage: check-inventory.sh inventory.yaml" >&2
  exit 2
fi
awk -v file="$1" '
function val(line) {
  sub(/^[^:]*:[ ]*/, "", line)
  sub(/[ ]+#.*$/, "", line)
  gsub(/["]/, "", line)
  return line
}
function report(rule, text) {
  print file ":" start ": " rule " " name ": " text
  bad = 1
}
function flush() {
  if (name == "") { return }
  if (test == "") { report("SK081-R02", "no restore test recorded") }
  if (owner == "" || esc == "") { report("SK081-R05", "no owner or escalation contact") }
  if (rto != "" && steps == 0) { report("SK081-R06", "RTO has no restore steps") }
}
/^[ ]*-[ ]+name:/ {
  flush()
  name = val($0); start = NR; test = ""; owner = ""; esc = ""; rto = ""; steps = 0; instep = 0
  next
}
/^[ ]*owner:/ { owner = val($0); instep = 0; next }
/^[ ]*escalation_contact:/ { esc = val($0); instep = 0; next }
/^[ ]*last_restore_test:/ { test = val($0); instep = 0; next }
/^[ ]*rto_hours:/ { rto = val($0); instep = 0; next }
/^[ ]*restore_steps:/ { instep = 1; next }
/^[ ]*-[ ]+[^ ]/ { if (instep) { steps++ }; next }
/^[ ]*[a-z_]+:/ { instep = 0 }
END { flush(); exit bad + 0 }
' "$1"
