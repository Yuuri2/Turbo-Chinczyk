#!/usr/bin/env bash
# terraform apply z automatycznym ponawianiem.
#
# Azure (subskrypcja Students) potrafi chwilowo zwracać 404 dla świeżo utworzonych
# zasobów. Terraform gubi je wtedy ze state, a kolejny apply kończy się błędem
# "already exists". Skrypt importuje takie zasoby do state i ponawia apply.
#
# Użycie: ./apply.sh            (dodatkowe argumenty idą do terraform apply)
#         MAX_TRIES=8 ./apply.sh

set -uo pipefail
cd "$(dirname "$0")"

MAX_TRIES=${MAX_TRIES:-5}
LOG=$(mktemp)
trap 'rm -f "$LOG"' EXIT

terraform init -input=false >/dev/null || exit 1

# Najpierw plan do akceptacji, dalej już bez pytania
terraform plan -input=false -parallelism=1 || exit 1
read -r -p "Wykonać apply? [y/N] " answer
[[ "$answer" =~ ^[yYtT]$ ]] || { echo "Przerwano."; exit 1; }

for i in $(seq 1 "$MAX_TRIES"); do
  echo "=== apply: próba $i/$MAX_TRIES"
  if terraform apply -auto-approve -input=false -parallelism=1 -no-color "$@" 2>&1 | tee "$LOG"; then
    echo "=== Gotowe"
    exit 0
  fi

  # Zasoby, które istnieją w Azure, ale nie ma ich w state: "<id>\t<adres>"
  awk '
    match($0, /a resource with the ID "[^"]+" already exists/) {
      id = substr($0, RSTART + 24, RLENGTH - 24 - 16)
      next
    }
    id != "" && match($0, /with [^ ,]+,/) {
      printf "%s\t%s\n", id, substr($0, RSTART + 5, RLENGTH - 6)
      id = ""
    }
  ' "$LOG" | sort -u | while IFS=$'\t' read -r id addr; do
    echo "=== import: $addr"
    terraform import -input=false "$addr" "$id" </dev/null
  done

  if [ "$i" -lt "$MAX_TRIES" ]; then
    echo "=== Czekam 30 s na Azure..."
    sleep 30
  fi
done

echo "=== Nie udało się po $MAX_TRIES próbach - sprawdź błędy powyżej."
exit 1
