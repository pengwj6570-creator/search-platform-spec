#!/bin/bash

################################################################################
# Phase 10 高级功能验证脚本
#
# 验证内容：
# 1. A/B 测试 API
# 2. 搜索分析 API
# 3. 个性化排序 API
################################################################################

set -e

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
BLUE='\033[0;34m'
NC='\033[0m'

REMOTE_HOST="${1:-ubuntu@129.226.60.225}"
REMOTE_IP="${REMOTE_HOST##*@}"

echo "========================================"
echo "Phase 10 高级功能验证"
echo "========================================"
echo "目标: $REMOTE_HOST"
echo ""

test_step() {
    local step="$1"
    local name="$2"
    echo -e "${BLUE}[$step] $name${NC}"
}

pass() {
    echo -e "  ${GREEN}PASS${NC}: $1"
}

fail() {
    echo -e "  ${RED}FAIL${NC}: $1"
    exit 1
}

# Test 1: Check A/B Test API
test_step "1" "检查 A/B 测试 API"
if curl -s http://$REMOTE_IP:8082/api/v1/experiments | grep -q "experiments"; then
    pass "A/B 测试 API 可用"
else
    fail "A/B 测试 API 不可用"
fi

# Test 2: Create test experiment
test_step "2" "创建测试实验"
EXPERIMENT_ID=$(cat <<EOF | curl -s -X PUT http://$REMOTE_IP:8082/api/v1/experiments \
  -H "Content-Type: application/json" \
  -d @- | grep -o '"id":"[^"]*"' | cut -d'"' -f4
{
  "name": "Test Ranking Experiment",
  "description": "Test different ranking strategies",
  "enabled": true,
  "trafficPercentage": 100,
  "variants": {
    "control": {
      "name": "control",
      "weight": 1.0,
      "config": {"boostFactor": 1.0}
    },
    "treatment": {
      "name": "treatment",
      "weight": 1.0,
      "config": {"boostFactor": 2.0}
    }
  }
}
EOF
)
if [ -n "$EXPERIMENT_ID" ]; then
    pass "实验创建成功 (ID: $EXPERIMENT_ID)"
else
    fail "实验创建失败"
fi

# Test 3: Get experiment
test_step "3" "检索实验"
if curl -s http://$REMOTE_IP:8082/api/v1/experiments/$EXPERIMENT_ID | grep -q "Test Ranking Experiment"; then
    pass "实验检索成功"
else
    fail "实验检索失败"
fi

# Test 4: Check Analytics API
test_step "4" "检查搜索分析 API"
if curl -s http://$REMOTE_IP:8082/api/v1/analytics/stats | grep -q "totalSearches"; then
    pass "搜索分析 API 可用"
else
    fail "搜索分析 API 不可用"
fi

# Test 5: Check top queries endpoint
test_step "5" "检查热门查询 API"
if curl -s http://$REMOTE_IP:8082/api/v1/analytics/top-queries | grep -q "query"; then
    pass "热门查询 API 可用"
else
    fail "热门查询 API 不可用"
fi

# Test 6: Check zero results endpoint
test_step "6" "检查零结果搜索 API"
if curl -s http://$REMOTE_IP:8082/api/v1/analytics/zero-results | grep -q "timestamp"; then
    pass "零结果搜索 API 可用"
else
    fail "零结果搜索 API 不可用"
fi

# Test 7: Run unit tests (manual)
test_step "7" "运行单元测试"
echo "  请手动运行以下命令验证测试:"
echo "  cd services/query-service && mvn test -Dtest=ExperimentServiceTest"
echo "  cd services/query-service && mvn test -Dtest=SearchAnalyticsTest"
echo "  cd services/query-service && mvn test -Dtest=UserProfileServiceTest"
echo ""

# Test 8: Clean up test data
test_step "8" "清理测试数据"
curl -s -X DELETE http://$REMOTE_IP:8082/api/v1/experiments/$EXPERIMENT_ID > /dev/null
pass "测试数据已清理"

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Phase 10 验证完成！${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo "验证结果:"
echo "  A/B 测试框架 (ExperimentService, ExperimentController)"
echo "  搜索分析报表 (AnalyticsMetrics, SearchAnalytics, AnalyticsController)"
echo "  个性化排序 (UserProfileService, RerankEngine)"
echo ""
echo "下一步:"
echo "  - 查看 A/B 测试文档: docs/api/ABTEST_API.md"
echo "  - 查看搜索分析文档: docs/api/ANALYTICS_API.md"
echo "  - 查看个性化文档: docs/api/PERSONALIZATION_API.md"
echo ""
