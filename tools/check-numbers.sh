#!/bin/sh
# Copyright 2026 Petri Koistinen
# SPDX-License-Identifier: Apache-2.0
set -eu

if [ -n "${JAVA_HOME:-}" ]; then
    java="$JAVA_HOME/bin/java"
elif command -v brew >/dev/null && [ -x "$(brew --prefix openjdk)/bin/java" ]; then
    java="$(brew --prefix openjdk)/bin/java"
else
    java=java
fi

case "$1" in
    --staged) set -- "$(git write-tree)" ;;
    --push)
        set --
        input=empty
        while [ ! -t 0 ] && read -r local_ref oid remote_ref old; do
            if [ -z "$local_ref" ]; then continue; fi
            if [ -z "$oid" ] || [ -z "$remote_ref" ] || [ -z "$old" ]; then
                echo "Missing push reference or object ID" >&2
                exit 1
            fi
            input=received
            case "$oid" in *[!0]*) set -- "$@" "$oid" ;; esac
        done
        if [ "$input" = empty ]; then set -- HEAD; elif [ "$#" = 0 ]; then exit 0; fi ;;
    *) exit 2 ;;
esac
exec "$java" --source 21 tools/CheckNumbers.java "$@"
