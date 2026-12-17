#!/bin/sh
# Copyright 2026 Petri Koistinen
# SPDX-License-Identifier: Apache-2.0
set -eu
REPO_TOP=$(git rev-parse --show-toplevel)
git -C "$REPO_TOP" config core.hooksPath git/hook
echo "Configured core.hooksPath=git/hook for $REPO_TOP"
