# 测试系统文档

## 概述

本测试系统提供完整的集成测试能力，包括：

- **数据模拟器** - 模拟 CDC 事件进行数据同步测试
- **测试控制台** - Vue.js 前端界面，可视化测试流程
- **并发测试** - JMeter 脚本模拟高并发场景
- **性能测试** - k6 负载测试生成详细报告

## 快速开始

### 1. 启动基础设施

```bash
cd deployments/docker
docker-compose up -d
```

### 2. 启动测试服务

```bash
cd testing
docker-compose -f docker-compose.test.yml up -d
```

### 3. 访问测试控制台

打开 http://localhost:3001

## 测试组件

| 组件 | 端口 | 说明 |
|------|------|------|
| 数据模拟器 | 8085 | CDC 事件模拟 |
| 测试控制台 | 3001 | Web UI |
| k6 | - | 性能测试 |
| JMeter | - | 并发测试 |

## 运行测试

### 数据同步测试

```bash
curl -X POST http://localhost:8085/api/v1/simulator/batch/insert \
  -H "Content-Type: application/json" \
  -d '{"indexName":"product","count":100,"idPrefix":"test"}'
```

### 性能测试

```bash
cd testing/k6
./run-tests.sh
```

### 端到端测试

```bash
cd testing/e2e
./run-e2e-test.sh
```

## 生成报告

```bash
cd testing/report-generator
pip install -r requirements.txt
python generate-report.py ../k6/results/20260224_120000
```

## 目录结构

```
testing/
├── data-sync-simulator/    # CDC 模拟器 (Java/Spring Boot)
├── test-dashboard/         # 测试控制台 (Vue.js)
├── jmeter/                 # JMeter 测试脚本
├── k6/                     # k6 性能测试脚本
├── e2e/                    # 端到端测试脚本
├── report-generator/       # 测试报告生成器 (Python)
├── docker-compose.test.yml # 测试环境配置
└── README.md               # 本文档
```
