#!/usr/bin/env bash

javac -d ../out *.java ../*.java || exit 1
for arg in "$@"; do
    arg="${arg%%.java}"
    if [[ "$arg" == *.sh ]]; then
        continue
    fi
    java -cp "out:../out" "com.framework.view.${arg}" || exit 1;
done
