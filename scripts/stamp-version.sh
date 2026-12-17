#!/usr/bin/env bash
# Copyright 2026 Petri Koistinen
# SPDX-License-Identifier: Apache-2.0
#
# Stamp the project version, in the one place that defines it.
#
#   YY.M.D.BUCKET
#
#     YY.M.D   the release date, no zero padding. What a person reads.
#     BUCKET   H * 10 + M / 10, the ten-minute bucket of the UTC time
#              the build was cut in, so two builds on one day always
#              increase. UTC, and stated rather than inherited from the
#              machine: a build cut in Helsinki, in a CI runner, or on
#              a laptop somewhere else must number the same, and a
#              version that means different instants in different
#              places is not a version.
#
# Usage:
#   scripts/stamp-version.sh                  # always update pom.xml to current UTC stamp
#   scripts/stamp-version.sh --if-date-changed # no-op if pom.xml already carries today's UTC YY.M.D
#   scripts/stamp-version.sh --dry-run        # print what would be stamped

set -euo pipefail
cd "$(dirname "$0")/.."

read -r yy mm dd hh mn <<<"$(TZ=UTC date '+%y %m %d %H %M')"
today="${yy}.$((10#$mm)).$((10#$dd))"
version="${today}.$((10#$hh * 10 + 10#$mn / 10))"

if_date_changed=0
case "${1:-}" in
  --dry-run)
    echo "would stamp ${version}"
    exit 0
    ;;
  --if-date-changed)
    if_date_changed=1
    ;;
  "") ;;
  *)
    echo "unknown argument: ${1}" >&2
    exit 2
    ;;
esac

current=$(awk '
  match($0, /<version>[^<]*<\/version>/) {
    s = substr($0, RSTART + 9, RLENGTH - 19)
    print s
    exit
  }
' pom.xml)

if [[ -z "$current" ]]; then
  echo "stamping failed: no <version> element found in pom.xml" >&2
  exit 1
fi

if [[ "$if_date_changed" -eq 1 ]]; then
  current_day="${current%.*}"
  if [[ "$current_day" == "$today" ]]; then
    exit 0
  fi
fi

tmp="$(mktemp pom.xml.tmp.XXXXXX)"
trap 'rm -f "$tmp"' EXIT
chmod 0644 "$tmp"

awk -v version="$version" '
  !done && match($0, /<version>[^<]*<\/version>/) {
    $0 = substr($0, 1, RSTART - 1) "<version>" version "</version>" substr($0, RSTART + RLENGTH)
    done = 1
  }
  { print }
  END { if (!done) exit 1 }
' pom.xml >"$tmp"

mv "$tmp" pom.xml
trap - EXIT

grep -q "<version>${version}</version>" pom.xml || {
  echo "stamping changed nothing; pom.xml is not shaped as expected" >&2
  exit 1
}

echo "stamped ${version}"
