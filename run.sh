#!/usr/bin/env bash
# 2026: the self-service checkout in one command (Linux / macOS / Git Bash on Windows).
#
#   ./run.sh                     start the checkout (interactive menu in this terminal)
#   ./run.sh args 1-2_3-6 333    start it with a predefined purchase (and a bonus card) for menu item 3
#   ./run.sh demo                three recorded sessions, no typing needed
#   ./run.sh test                unit tests and whole checkout sessions (mvnw test)
#   ./run.sh build               only build SelfServiceCheckout/target/self-service-checkout.jar
#
# Needs: JDK 11+. Maven is downloaded by ./mvnw on the first run.
set -euo pipefail
cd "$(dirname "$0")"

PROJECT=SelfServiceCheckout
JAR="$PROJECT/target/self-service-checkout.jar"
JAVA_OPTS=(-Dstdout.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8)

build() {
  echo ">>> build: ./mvnw package"
  (cd "$PROJECT" && ./mvnw -q -B -DskipTests package)
}

# one session of the demo: title, input lines separated by "|", program arguments
session() {
  local title="$1" input="$2"; shift 2
  echo
  echo "==================== $title"
  java "${JAVA_OPTS[@]}" -cp "$PROJECT/target/classes" site/Capture.java "$input" "$@"
}

usage() {
  sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//'
}

mode="${1:-start}"
case "$mode" in
  start)
    build
    java "${JAVA_OPTS[@]}" -jar "$JAR"
    ;;
  args)
    shift
    build
    java "${JAVA_OPTS[@]}" -jar "$JAR" "$@"
    ;;
  demo)
    build
    session "1. The list of products" "1|N"
    session "2. A receipt: 2 x PORK, 6 x SHRIMP (a stock item: -10%), bonus card 222 (-20%)" "2|1-2_3-6|Y|222|N|N"
    session "3. A receipt from the command line: ./run.sh args 1-2_3-6 333, menu item 3" "3|N|N" "1-2_3-6" "333"
    ;;
  test)
    (cd "$PROJECT" && ./mvnw -B test)
    ;;
  build)
    build
    ;;
  help|-h|--help)
    usage
    ;;
  *)
    echo "Unknown mode '$mode'." >&2
    usage >&2
    exit 1
    ;;
esac
