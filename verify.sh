#!/bin/bash
# verify.sh — cumulative binary-truth gate.
set -u
cd "$(dirname "$0")" || exit 1

QUICK=0
[ "${1:-}" = "--quick" ] && QUICK=1

echo "========================================"
echo " clojurescript-v0-ipod verify.sh — cumulative"
echo "========================================"
echo

PASS=1

# 1. Format Check (skip on quick)
if [ "$QUICK" -eq 0 ]; then
  echo "=== Running Prettier Check ==="
  npx prettier --check "**/*.{json,css,html,js}"
  if [ $? -eq 0 ]; then
    echo "  ok    prettier formatting"
  else
    echo "  FAIL  prettier formatting"
    PASS=0
  fi
  echo
  
  echo "=== Running ESLint Check ==="
  npx eslint .
  if [ $? -eq 0 ]; then
    echo "  ok    eslint"
  else
    echo "  FAIL  eslint"
    PASS=0
  fi
  echo
else
  echo "  info  skipping prettier/eslint check (--quick mode)"
  echo
fi

# 2. ClojureScript Compilation Gate
echo "=== Running shadow-cljs Compilation ==="
npx shadow-cljs compile app
if [ $? -eq 0 ]; then
  echo "  ok    shadow-cljs build"
else
  echo "  FAIL  shadow-cljs build"
  PASS=0
fi
echo

echo "========================================"
echo "NOT PROVEN by this run: E2E Playwright tests (no test suite set up yet)."
if [ "$PASS" -eq 1 ]; then
  [ "$QUICK" -eq 1 ] && echo "ALL GATES PASSED (quick — formatting and lint checks skipped)" || echo "ALL GATES PASSED"
else
  echo "SOME GATES FAILED"
  exit 1
fi
