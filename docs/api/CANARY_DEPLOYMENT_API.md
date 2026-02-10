# 灰度发布 API 文档

> 版本: 1.0.0
> 更新日期: 2026-02-11

---

## 概述

灰度发布 API 支持新版本索引的渐进式发布，通过流量控制降低上线风险。

---

## 工作流程

```
1. 创建灰度配置 (0% 流量)
      ↓
2. 小流量测试 (5-10%)
      ↓
3. 逐步放量 (25% → 50% → 75%)
      ↓
4. 全量切换 (100%)
      ↓
5. 清理旧索引
```

---

## API 端点

### 1. 获取所有灰度状态

**请求:**

```
GET /api/v1/canary/status
```

**响应:**

```json
{
  "deployments": {
    "products": {
      "appKey": "products",
      "enabled": true,
      "trafficPercentage": 25,
      "sourceIndex": "search_products_v1",
      "targetIndex": "search_products_v2",
      "phase": "gradual"
    }
  },
  "total": 1
}
```

**阶段说明:**

| 阶段 | 流量范围 | 说明 |
|------|---------|------|
| disabled | - | 已禁用 |
| initialized | 0% | 已创建，未启用 |
| beta | 1-9% | 小流量测试 |
| gradual | 10-49% | 逐步放量 |
| majority | 50-99% | 多数流量 |
| full | 100% | 全量切换 |

---

### 2. 获取单个应用状态

**请求:**

```
GET /api/v1/canary/status/{appKey}
```

**响应:**

```json
{
  "appKey": "products",
  "enabled": true,
  "trafficPercentage": 25,
  "sourceIndex": "search_products_v1",
  "targetIndex": "search_products_v2",
  "phase": "gradual"
}
```

---

### 3. 创建灰度发布

**请求:**

```
PUT /api/v1/canary/deployment/{appKey}
Content-Type: application/json
```

**请求体:**

```json
{
  "enabled": true,
  "trafficPercentage": 10,
  "sourceIndex": "search_products_v1",
  "targetIndex": "search_products_v2"
}
```

**字段说明:**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| enabled | boolean | 是 | 是否启用灰度 |
| trafficPercentage | number | 是 | 灰度流量百分比 (0-100) |
| sourceIndex | string | 是 | 当前生产索引 |
| targetIndex | string | 是 | 新版本索引 |

---

### 4. 更新流量百分比

**请求:**

```
PATCH /api/v1/canary/traffic/{appKey}?percentage=50
```

**路径参数:**

| 参数 | 类型 | 说明 |
|------|------|------|
| appKey | string | 应用 key |

**查询参数:**

| 参数 | 类型 | 说明 |
|------|------|------|
| percentage | number | 新流量百分比 (0-100) |

**响应:**

```json
{
  "appKey": "products",
  "enabled": true,
  "trafficPercentage": 50,
  "sourceIndex": "search_products_v1",
  "targetIndex": "search_products_v2",
  "phase": "majority"
}
```

---

### 5. 启用/禁用灰度

**启用:**

```
POST /api/v1/canary/enable/{appKey}
```

**禁用:**

```
POST /api/v1/canary/disable/{appKey}
```

---

### 6. 完成灰度（全量切换）

**请求:**

```
POST /api/v1/canary/complete/{appKey}
```

**响应:**

```json
{
  "appKey": "products",
  "message": "Canary deployment completed successfully",
  "targetIndex": "search_products_v2",
  "trafficPercentage": 100
}
```

---

### 7. 删除灰度配置

**请求:**

```
DELETE /api/v1/canary/deployment/{appKey}
```

---

### 8. 测试路由

**请求:**

```
GET /api/v1/canary/route/{appKey}?userId=user123
```

**响应:**

```json
{
  "appKey": "products",
  "userId": "user123",
  "routeToCanary": true,
  "sourceIndex": "search_products_v1",
  "targetIndex": "search_products_v2",
  "selectedIndex": "search_products_v2"
}
```

---

## 流量分配原理

系统使用一致性哈希算法分配流量：

```
userHash = abs(userId.hashCode())
inCanary = (userHash % 100) < trafficPercentage
```

**特点:**
- 同一用户总是路由到同一索引
- 流量分配比例稳定
- 支持灰度回滚

---

## 使用示例

### 完整灰度发布流程

```bash
# 1. 创建灰度配置（0% 流量）
curl -X PUT http://localhost:8081/api/v1/canary/deployment/products \
  -H "Content-Type: application/json" \
  -d '{
    "enabled": false,
    "trafficPercentage": 0,
    "sourceIndex": "search_products_v1",
    "targetIndex": "search_products_v2"
  }'

# 2. 启动小流量测试（5%）
curl -X PATCH "http://localhost:8081/api/v1/canary/traffic/products?percentage=5"
curl -X POST http://localhost:8081/api/v1/canary/enable/products

# 3. 逐步放量
curl -X PATCH "http://localhost:8081/api/v1/canary/traffic/products?percentage=25"
# 观察指标后继续
curl -X PATCH "http://localhost:8081/api/v1/canary/traffic/products?percentage=50"
curl -X PATCH "http://localhost:8081/api/v1/canary/traffic/products?percentage=75"

# 4. 全量切换
curl -X POST http://localhost:8081/api/v1/canary/complete/products

# 5. 清理灰度配置
curl -X DELETE http://localhost:8081/api/v1/canary/deployment/products
```

### Java 客户端

```java
@Autowired
private CanaryConfig canaryConfig;

// 创建灰度配置
CanaryDeployment deployment = new CanaryDeployment();
deployment.setEnabled(true);
deployment.setTrafficPercentage(10);
deployment.setSourceIndex("search_products_v1");
deployment.setTargetIndex("search_products_v2");

canaryConfig.setDeployment("products", deployment);

// 判断用户路由
boolean useCanary = canaryConfig.shouldRouteToCanary("products", userId);

String selectedIndex = useCanary ?
    deployment.getTargetIndex() :
    deployment.getSourceIndex();
```

---

## 注意事项

1. 确保新索引已创建并有足够数据
2. 灰度期间需要密切监控错误率和性能指标
3. 发现问题可随时降低流量或禁用灰度
4. 全量切换前建议至少 24 小时稳定运行
5. 完成后记得清理旧索引数据
