#!/bin/sh
set -eu
REPO_TOP=$(git rev-parse --show-toplevel)
git -C "$REPO_TOP" config core.hooksPath git/hook
echo "Configured core.hooksPath=git/hook for $REPO_TOP"
