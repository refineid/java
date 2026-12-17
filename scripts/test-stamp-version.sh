#!/usr/bin/env bash
# Copyright 2026 Petri Koistinen
# SPDX-License-Identifier: Apache-2.0
#
# Regression tests for scripts/stamp-version.sh in an isolated sandbox.

set -euo pipefail

script_src="$(cd "$(dirname "$0")" && pwd)/stamp-version.sh"
sandbox=$(mktemp -d)
trap 'rm -rf "$sandbox"' EXIT

fake_bin="$sandbox/bin"
mkdir -p "$fake_bin"
cat >"$fake_bin/date" <<'EOF'
#!/bin/sh
echo "26 12 18 09 35"
EOF
chmod +x "$fake_bin/date"

setup_case() {
  local dir="$sandbox/$1"
  mkdir -p "$dir/scripts"
  cp "$script_src" "$dir/scripts/stamp-version.sh"
  chmod +x "$dir/scripts/stamp-version.sh"
  printf '%s\n' "$dir"
}

# 1. Stamps first <version> only and leaves dependency <version> untouched.
dir=$(setup_case stamp)
cat >"$dir/pom.xml" <<'EOF'
<project>
  <artifactId>refineid-signer</artifactId>
  <version>26.10.18.133</version>
  <dependencies>
    <dependency>
      <version>1.2.3</version>
    </dependency>
  </dependencies>
</project>
EOF

out=$(PATH="$fake_bin:$PATH" "$dir/scripts/stamp-version.sh")
[[ "$out" == "stamped 26.12.18.93" ]] || { echo "FAIL: unexpected output: $out" >&2; exit 1; }
grep -q "<version>26.12.18.93</version>" "$dir/pom.xml" || { echo "FAIL: project version not stamped" >&2; exit 1; }
grep -q "<version>1.2.3</version>" "$dir/pom.xml" || { echo "FAIL: dependency version altered" >&2; exit 1; }

# 2. --if-date-changed is a silent no-op when pom.xml already carries today's UTC date.
out=$(PATH="$fake_bin:$PATH" "$dir/scripts/stamp-version.sh" --if-date-changed)
[[ -z "$out" ]] || { echo "FAIL: expected silent no-op, got: $out" >&2; exit 1; }

# 3. --if-date-changed stamps when date differs.
cat >"$dir/pom.xml" <<'EOF'
<project>
  <version>26.12.17.220</version>
</project>
EOF
out=$(PATH="$fake_bin:$PATH" "$dir/scripts/stamp-version.sh" --if-date-changed)
[[ "$out" == "stamped 26.12.18.93" ]] || { echo "FAIL: expected stamp on date change, got: $out" >&2; exit 1; }

# 4. Missing <version> fails loudly.
dir=$(setup_case missing)
cat >"$dir/pom.xml" <<'EOF'
<project>
  <artifactId>refineid-signer</artifactId>
</project>
EOF
if PATH="$fake_bin:$PATH" "$dir/scripts/stamp-version.sh" >/dev/null 2>&1; then
  echo "FAIL: expected failure on missing <version>" >&2
  exit 1
fi

echo "java stamp-version.sh tests passed"
