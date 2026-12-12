#!/bin/sh
set -eu
REPO_TOP=$(git rev-parse --show-toplevel)
cd "$REPO_TOP"

# Skip compilation if no Java source or pom.xml is staged.
if ! git diff --cached --name-only --diff-filter=ACMR | grep -qE '(^pom\.xml$|\.java$)'; then
    exit 0
fi

mvn -B -q test-compile
