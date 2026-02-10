#!/bin/bash

################################################################################
# Phase 8 生产就绪验证脚本
#
# 验证内容：
# 1. Kafka 向量化队列
# 2. 配置中心集成
# 3. Prometheus 监控指标
# 4. Grafana 仪表盘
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
echo "Phase 8 生产就绪验证"
echo "========================================"
echo "目标: $REMOTE_HOST"
echo ""

# Test 1: Kafka topic exists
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

test_step "1" "检查 Kafka topic vector-tasks"
if ssh -i deployments/pwj.pem $REMOTE_HOST \
    "docker exec kafka kafka-topics --bootstrap-server localhost:29092 --list | grep -q vector-tasks"; then
    pass "Kafka topic vector-tasks 存在"
else
    fail "Kafka topic vector-tasks 不存在"
fi

# Test 2: Check data-sync metrics endpoint
test_step "2" "检查 data-sync metrics"
if curl -s http://$REMOTE_IP:8081/actuator/prometheus | grep -q "vectorization"; then
    pass "data-sync 向量化指标可用"
else
    fail "data-sync 向量化指标不可用"
fi

# Test 3: Check specific metrics
test_step "3" "验证关键指标"
METRICS=$(curl -s http://$REMOTE_IP:8081/actuator/prometheus)

if echo "$METRICS" | grep -q "vectorization_tasks_processed_total"; then
    pass "vectorization_tasks_processed_total 指标存在"
else
    fail "vectorization_tasks_processed_total 指标缺失"
fi

if echo "$METRICS" | grep -q "vectorization_queue_size"; then
    pass "vectorization_queue_size 指标存在"
else
    fail "vectorization_queue_size 指标缺失"
fi

# Test 4: Check Config Admin API
test_step "4" "检查 Config Admin API"
if curl -s http://$REMOTE_IP:8080/api/v1/objects | grep -q "objectId"; then
    pass "Config Admin API 可用"
else
    fail "Config Admin API 不可用"
fi

# Test 5: Check Prometheus targets
test_step "5" "检查 Prometheus targets"
if curl -s http://$REMOTE_IP:9090/api/v1/targets | grep -q "data-sync"; then
    pass "Prometheus data-sync target 正常"
else
    fail "Prometheus data-sync target 异常"
fi

# Test 6: Check Grafana
test_step "6" "检查 Grafana"
if curl -s http://$REMOTE_IP:3000/api/health | grep -q "commit"; then
    pass "Grafana 服务运行中"
else
    fail "Grafana 服务异常"
fi

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Phase 8 验证完成！${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo "验证结果:"
echo "  Kafka topic vector-tasks"
echo "  向量化指标"
echo "  Config Admin API"
echo "  Prometheus 监控"
echo "  Grafana 仪表盘"
echo ""
echo "下一步:"
echo "  - 启用 Kafka 模式: vectorization.kafka.enabled=true"
echo "  - 访问 Grafana: http://$REMOTE_IP:3000 (admin/admin)"
echo "  - 查看 Prometheus: http://$REMOTE_IP:9090"
echo ""
