#!/bin/bash

################################################################################
# Phase 11 运维增强验证脚本
#
# 验证内容：
# 1. 索引生命周期管理 API
# 2. 数据一致性校验 API
# 3. 灰度发布 API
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
echo "Phase 11 运维增强验证"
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

# Test 1: Check Index Lifecycle API
test_step "1" "检查索引生命周期 API"
if curl -s http://$REMOTE_IP:8081/api/v1/index-lifecycle/indices | grep -q "indices"; then
    pass "索引生命周期 API 可用"
else
    fail "索引生命周期 API 不可用"
fi

# Test 2: Create lifecycle policy
test_step "2" "创建生命周期策略"
RESPONSE=$(curl -s -X PUT http://$REMOTE_IP:8081/api/v1/index-lifecycle/policy/products \
  -H "Content-Type: application/json" \
  -d '{"maxSizeBytes":53687091200,"maxAgeDays":30,"retentionDays":90}')
if echo "$RESPONSE" | grep -q "retentionDays"; then
    pass "生命周期策略创建成功"
else
    fail "生命周期策略创建失败"
fi

# Test 3: Check rollover status
test_step "3" "检查索引 rollover 状态"
# First set up an index for testing
curl -s http://$REMOTE_IP:8081/api/v1/data-consistency/source-count/products \
  -X POST -H "Content-Type: application/json" -d '{"count":1000}' > /dev/null
if curl -s http://$REMOTE_IP:8081/api/v1/index-lifecycle/rollover/check/search_products_v1 | grep -q "needsRollover"; then
    pass "Rollover 状态检查可用"
else
    fail "Rollover 状态检查失败"
fi

# Test 4: Check Data Consistency API
test_step "4" "检查数据一致性 API"
if curl -s http://$REMOTE_IP:8081/api/v1/data-consistency/validate/products | grep -q "status"; then
    pass "数据一致性 API 可用"
else
    fail "数据一致性 API 不可用"
fi

# Test 5: Validate all apps
test_step "5" "验证所有应用数据一致性"
RESPONSE=$(curl -s -X POST http://$REMOTE_IP:8081/api/v1/data-consistency/validate-all)
if echo "$RESPONSE" | grep -q "total"; then
    pass "数据一致性验证完成"
else
    fail "数据一致性验证失败"
fi

# Test 6: Check Canary API
test_step "6" "检查灰度发布 API"
if curl -s http://$REMOTE_IP:8081/api/v1/canary/status | grep -q "deployments"; then
    pass "灰度发布 API 可用"
else
    fail "灰度发布 API 不可用"
fi

# Test 7: Create canary deployment
test_step "7" "创建灰度发布"
RESPONSE=$(curl -s -X PUT http://$REMOTE_IP:8081/api/v1/canary/deployment/products \
  -H "Content-Type: application/json" \
  -d '{"enabled":true,"trafficPercentage":10,"sourceIndex":"search_products_v1","targetIndex":"search_products_v2"}')
if echo "$RESPONSE" | grep -q "products"; then
    pass "灰度发布创建成功"
else
    fail "灰度发布创建失败"
fi

# Test 8: Test canary routing
test_step "8" "测试灰度路由"
RESPONSE=$(curl -s "http://$REMOTE_IP:8081/api/v1/canary/route/products?userId=testuser123")
if echo "$RESPONSE" | grep -q "routeToCanary"; then
    pass "灰度路由测试成功"
else
    fail "灰度路由测试失败"
fi

# Test 9: Run unit tests (manual)
test_step "9" "运行单元测试"
echo "  请手动运行以下命令验证测试:"
echo "  cd services/data-sync && mvn test -Dtest=IndexLifecycleManagerTest"
echo "  cd services/data-sync && mvn test -Dtest=DataConsistencyValidatorTest"
echo "  cd services/data-sync && mvn test -Dtest=CanaryConfigTest"
echo ""

# Test 10: Clean up test data
test_step "10" "清理测试数据"
curl -s -X DELETE http://$REMOTE_IP:8081/api/v1/canary/deployment/products > /dev/null
pass "测试数据已清理"

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Phase 11 验证完成！${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo "验证结果:"
echo "  索引生命周期管理 (IndexLifecycleManager, IndexLifecycleController)"
echo "  数据一致性校验 (DataConsistencyValidator, DataConsistencyController)"
echo "  灰度发布支持 (CanaryConfig, CanaryController)"
echo ""
echo "下一步:"
echo "  - 查看索引生命周期文档: docs/api/INDEX_LIFECYCLE_API.md"
echo "  - 查看数据一致性文档: docs/api/DATA_CONSISTENCY_API.md"
echo "  - 查看灰度发布文档: docs/api/CANARY_DEPLOYMENT_API.md"
echo ""
