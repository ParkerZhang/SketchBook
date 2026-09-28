#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd "$(dirname "$0")/.." && pwd)
archive_root=${1:-"$repo_root/data/daily-zips"}
fixture_root="$repo_root/testdata/dynamic-types"
days=(20260920 20260921 20260922 20260923 20260924 20260925 20260926)

mkdir -p "$archive_root"
archive_root=$(cd "$archive_root" && pwd)
for day in "${days[@]}"; do
    if [[ -e "$archive_root/data-$day.zip" ]]; then
        echo "Archive already exists; refusing to overwrite: $archive_root/data-$day.zip" >&2
        exit 1
    fi
done

staging=$(mktemp -d "$archive_root/.dynamic-types.XXXXXX")
trap 'rm -rf "$staging"' EXIT

for day in "${days[@]}"; do
    jar --create \
        --file "$staging/data-$day.zip" \
        --no-manifest \
        -C "$fixture_root/$day" .
done

for day in "${days[@]}"; do
    mv "$staging/data-$day.zip" "$archive_root/data-$day.zip"
done

echo "Created ${#days[@]} sample archives in $archive_root"
