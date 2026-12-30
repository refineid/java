#!/bin/sh
# Copyright 2026 Petri Koistinen
# SPDX-License-Identifier: Apache-2.0
set -eu
REPO_TOP=$(git rev-parse --show-toplevel)
cd "$REPO_TOP"
sh tools/check-numbers.sh --staged

PYTHONDONTWRITEBYTECODE=1 python3 "$REPO_TOP/tools/check-spdx-headers.py" --staged

# Skip stamping and compilation if no Java source or pom.xml is staged.
if ! git diff --cached --name-only --diff-filter=ACMR | grep -qE '(^pom\.xml$|\.java$)'; then
    exit 0
fi

stamped=$("$REPO_TOP/scripts/stamp-version.sh" --if-date-changed)
if [ -n "$stamped" ]; then
    echo "$stamped"
    git add "$REPO_TOP/pom.xml"
fi

mvn -B -q test-compile
