#!/bin/sh
# Copyright 2026 Petri Koistinen
# SPDX-License-Identifier: Apache-2.0
set -eu
REPO_TOP=$(git rev-parse --show-toplevel)
cd "$REPO_TOP"
sh tools/check-numbers.sh --push

# Determine changed files against upstream if available, otherwise run full tests.
UPSTREAM=$(git rev-parse --abbrev-ref --symbolic-full-name '@{u}' 2>/dev/null || true)
if [ -n "$UPSTREAM" ]; then
    CHANGED=$(git diff --name-only "$UPSTREAM..HEAD")
    if [ -z "$CHANGED" ] || ! printf '%s\n' "$CHANGED" | grep -qE '(^pom\.xml$|^src/|^scripts/)'; then
        echo "verify-push: no Java source, pom.xml, or script changes — skipping Maven tests."
        exit 0
    fi
fi

mvn -B test
