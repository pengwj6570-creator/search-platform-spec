#!/bin/bash
# run-tests.sh

RESULTS_DIR="results/$(date +%Y%m%d_%H%M%S)"
mkdir -p $RESULTS_DIR

BASE_URL=${1:-http://localhost:8082}
SIMULATOR_URL=${2:-http://localhost:8085}

echo "=== Search Load Test ==="
k6 run --env BASE_URL=$BASE_URL \
  --out json=$RESULTS_DIR/search-results.json \
  search-load-test.js

echo "=== Data Sync Test ==="
k6 run --env SIMULATOR_URL=$SIMULATOR_URL \
  --out json=$RESULTS_DIR/sync-results.json \
  data-sync-test.js

echo "Tests completed. Results in: $RESULTS_DIR"
