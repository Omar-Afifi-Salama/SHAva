#!/usr/bin/env bash

javac -d ../.bin ../*.java && java -cp ../.bin com.framework.view.Main "$@"
