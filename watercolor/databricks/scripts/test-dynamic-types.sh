#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd "$(dirname "$0")/.." && pwd)
runtime_root=$(mktemp -d)
trap 'rm -rf "$runtime_root"' EXIT

cd "$repo_root"
mvn -q package

run_job() {
    local main_class=$1
    shift
    local log="$runtime_root/job.log"
    if ! mvn -q exec:java \
        -Dexec.mainClass="$main_class" \
        -Dexec.args="$*" >"$log" 2>&1; then
        cat "$log" >&2
        return 1
    fi
    grep -E '^(Normalized|Published|Processed|Simulated)' "$log" | tail -n 1
}

run_spark_job() {
    local expected=$1
    shift
    local result
    result=$(run_job "$@")
    printf '%s\n' "$result"
    [[ "$result" == *"$expected"* ]]
}

fixture_root="$repo_root/testdata/dynamic-types"
archive_root="$runtime_root/archives"
run_root="$runtime_root/simulation"
incoming_root="$run_root/incoming"
serving_root="$run_root/serving"
outgoing_root="$run_root/outgoing"
mkdir -p "$archive_root"

for day in 20260920 20260921 20260922 20260923 20260924 20260925 20260926; do
    archive="$archive_root/data-$day.zip"
    jar --create --file "$archive" --no-manifest -C "$fixture_root/$day" .
done

run_spark_job "Simulated 7 daily archive(s)" \
    local.example.pipeline.DailyRolloverSimulatorJob \
    "$archive_root" \
    "$run_root" \
    "$repo_root/data/pipeline.properties" \
    --non-interactive

customer_result=$(run_job \
    local.example.pipeline.NetNewEventsJob \
    "$serving_root/customers" \
    SnapshotDate \
    "$outgoing_root/customers/net-new-events" \
    CustomerID)
printf '%s\n' "$customer_result"
[[ "$customer_result" == *"Published 1 net-new rows"* ]]
[[ "$customer_result" == *"T=2026-09-25, T-1=2026-09-24"* ]]

consolidated="$outgoing_root/net-new-events.csv"
[[ -f "$consolidated" ]]
[[ "$(wc -l < "$consolidated")" -eq 3 ]]
grep -q '^eventtype,datatype,field,oldvalue,newvalue$' "$consolidated"
grep -Fq 'netnew,trades,TradeID|Amount|TradeDate,"",TR-20260926|15.0|2026-09-26' "$consolidated"
grep -Fq 'netnew,positions,AccountID|Symbol|Quantity|AsOfDate,"",A001|ABC|5|2026-09-26' "$consolidated"
if grep -q '^netnew,customers,' "$consolidated"; then
    echo "Consolidated daily events unexpectedly include discontinued customers." >&2
    exit 1
fi

if [[ -e "$incoming_root/customers/customers-20260926.csv" ]]; then
    echo "Customer input unexpectedly exists after its discontinuation." >&2
    exit 1
fi

echo "Scenario passed. Customer slices remain at their last available dates:"
echo "  T=2026-09-25, T-1=2026-09-24"
