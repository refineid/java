#!/bin/sh
# Copyright 2026 Petri Koistinen
# SPDX-License-Identifier: Apache-2.0
set -eu
REPO_TOP=$(git rev-parse --show-toplevel)
cd "$REPO_TOP"

PYTHONDONTWRITEBYTECODE=1 python3 "$REPO_TOP/tools/check-spdx-headers.py" --staged

# Skip compilation if no Java source or pom.xml is staged.
if ! git diff --cached --name-only --diff-filter=ACMR | grep -qE '(^pom\.xml$|\.java$)'; then
    exit 0
fi

mvn -B -q test-compile
