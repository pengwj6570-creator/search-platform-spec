#!/bin/bash
# run-e2e-test.sh

set -e

GREEN='\033[0;32m'
RED='\033[0;31m'
NC='\033[0m'

REPORT_DIR="reports/e2e-$(date +%Y%m%d_%H%M%S)"
mkdir -p $REPORT_DIR

echo "========================================" | tee $REPORT_DIR/test.log
echo "端到端集成测试" | tee -a $REPORT_DIR/test.log
echo "========================================" | tee -a $REPORT_DIR/test.log
echo ""

# Step 1: Health Check
echo -e "${GREEN}[1/5] 健康检查...${NC}" | tee -a $REPORT_DIR/test.log
for service in "config-admin:8080" "query-service:8082" "vector-service:8083" "data-sync:8081"; do
  name=$(echo $service | cut -d: -f1)
  port=$(echo $service | cut -d: -f2)
  if curl -s http://localhost:$port/actuator/health | grep -q "UP"; then
    echo "  ✅ $name" | tee -a $REPORT_DIR/test.log
  else
    echo "  ❌ $name (DOWN)" | tee -a $REPORT_DIR/test.log
    exit 1
  fi
done

# Step 2: Insert Test Data
echo -e "${GREEN}[2/5] 插入测试数据...${NC}" | tee -a $REPORT_DIR/test.log
RESULT=$(curl -s -X POST http://localhost:8085/api/v1/simulator/batch/insert \
  -H "Content-Type: application/json" \
  -d '{"indexName":"product","count":100,"idPrefix":"e2e_test"}')
echo "  $RESULT" | tee -a $REPORT_DIR/test.log
sleep 5  # Wait for processing

# Step 3: Verify Data in OpenSearch
echo -e "${GREEN}[3/5] 验证OpenSearch数据...${NC}" | tee -a $REPORT_DIR/test.log
COUNT=$(curl -s "http://localhost:9200/search_product/_count" | grep -o '"count":[0-9]*' | cut -d: -f2)
echo "  OpenSearch文档数: $COUNT" | tee -a $REPORT_DIR/test.log

# Step 4: Test Search API
echo -e "${GREEN}[4/5] 测试搜索API...${NC}" | tee -a $REPORT_DIR/test.log
SEARCH_RESULT=$(curl -s -X POST http://localhost:8082/api/v1/search \
  -H "Content-Type: application/json" \
  -d '{"query":"laptop","appKey":"product","page":1,"pageSize":10}')
echo "  搜索结果: $(echo $SEARCH_RESULT | grep -o '"total":[0-9]*')" | tee -a $REPORT_DIR/test.log

# Step 5: Run Performance Test
echo -e "${GREEN}[5/5] 性能测试...${NC}" | tee -a $REPORT_DIR/test.log
cd ../k6 && k6 run --duration=30s --vus=10 search-load-test.js 2>&1 | tee -a ../../e2e/$REPORT_DIR/perf.log

# Generate Report
echo "" | tee -a $REPORT_DIR/test.log
echo "========================================" | tee -a $REPORT_DIR/test.log
echo -e "${GREEN}测试完成！${NC}" | tee -a $REPORT_DIR/test.log
echo "报告目录: $REPORT_DIR" | tee -a $REPORT_DIR/test.log
echo "========================================" | tee -a $REPORT_DIR/test.log
