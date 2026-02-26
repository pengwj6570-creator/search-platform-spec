#!/bin/bash
# run-tests.sh

RESULTS_DIR="results/$(date +%Y%m%d_%H%M%S)"
mkdir -p $RESULTS_DIR

echo "Running Search API Load Test..."
jmeter -n -t search-api-load-test.jmx \
  -JBASE_URL=${1:-localhost} \
  -JPORT=${2:-8082} \
  -l $RESULTS_DIR/search-results.jtl \
  -e -o $RESULTS_DIR/search-report

echo "Test completed. Results in: $RESULTS_DIR"
echo "Open $RESULTS_DIR/search-report/index.html for report"
