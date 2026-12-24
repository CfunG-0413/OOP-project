#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
case "${1:-gui}" in
  gui) exec ./mvnw javafx:run ;;
  test) exec ./mvnw test ;;
  setup-admin)
    mkdir -p target/setup
    javac -encoding UTF-8 -sourcepath src/main/java -d target/setup src/main/java/edu/sit/tutoring/AdminSetup.java
    exec java -cp target/setup edu.sit.tutoring.AdminSetup ;;
  demo)
    mkdir -p target/demo
    javac -encoding UTF-8 -sourcepath src/main/java -d target/demo src/main/java/oopproject/Main.java
    cd target/demo
    exec java -cp . oopproject.Main ;;
  *) echo 'Usage: build_and_run.sh [gui|test|setup-admin|demo]' >&2; exit 2 ;;
esac
