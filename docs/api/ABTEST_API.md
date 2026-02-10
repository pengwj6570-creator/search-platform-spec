# A/B 测试 API 文档

> 版本: 1.0.0
> 更新日期: 2026-02-10

---

## 概述

A/B 测试 API 支持创建和管理搜索实验，通过流量分配测试不同的搜索配置策略。

---

## API 端点

### 1. 列出所有活跃实验

**请求:**

```
GET /api/v1/experiments
```

**响应:**

```json
{
  "experiments": [
    {
      "id": "exp-123",
      "name": "Ranking Strategy Test",
      "description": "测试不同排序策略的效果",
      "enabled": true,
      "trafficPercentage": 50,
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
      },
      "startDate": 1707550800000,
      "endDate": 1708155600000
    }
  ],
  "total": 1
}
```

---

### 2. 获取单个实验

**请求:**

```
GET /api/v1/experiments/{id}
```

**路径参数:**

| 参数 | 类型 | 说明 |
|------|------|------|
| id | string | 实验 ID |

**响应:**

```json
{
  "id": "exp-123",
  "name": "Ranking Strategy Test",
  "enabled": true,
  "trafficPercentage": 50,
  "variants": {...}
}
```

---

### 3. 创建或更新实验

**请求:**

```
PUT /api/v1/experiments
Content-Type: application/json
```

**请求体:**

```json
{
  "id": "optional-exp-id",
  "name": "实验名称",
  "description": "实验描述",
  "enabled": true,
  "trafficPercentage": 50,
  "variants": {
    "control": {
      "name": "对照组",
      "weight": 1.0,
      "config": {}
    },
    "treatment": {
      "name": "实验组",
      "weight": 1.0,
      "config": {}
    }
  },
  "startDate": 1707550800000,
  "endDate": 1708155600000
}
```

**字段说明:**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | string | 否 | 实验 ID，不填则自动生成 |
| name | string | 是 | 实验名称 |
| description | string | 否 | 实验描述 |
| enabled | boolean | 是 | 是否启用 |
| trafficPercentage | number | 是 | 流量百分比 (0-100) |
| variants | object | 是 | 变体配置 |
| startDate | number | 否 | 开始时间戳 |
| endDate | number | 否 | 结束时间戳 |

**响应:**

返回创建的实验配置。

---

### 4. 删除实验

**请求:**

```
DELETE /api/v1/experiments/{id}
```

**响应:**

```
204 No Content
```

---

## 在搜索请求中使用 A/B 测试

**搜索请求:**

```json
{
  "query": "laptop",
  "appKey": "products",
  "experimentId": "exp-123",
  "userId": "user-456"
}
```

系统会根据 `userId` 自动分配用户到实验变体。

---

## Java 客户端示例

```java
// 创建实验
ExperimentConfig config = new ExperimentConfig();
config.setName("Ranking Test");
config.setEnabled(true);
config.setTrafficPercentage(50);

Map<String, VariantConfig> variants = new HashMap<>();
VariantConfig control = new VariantConfig();
control.setName("control");
control.setWeight(1.0);
variants.put("control", control);

config.setVariants(variants);
ExperimentConfig saved = experimentService.saveExperiment(config);

// 获取用户变体
String variant = experimentService.assignVariant("user123", config);
```

---

## 注意事项

1. 用户 ID 使用一致性哈希，同一用户总是分配到同一变体
2. 流量百分比表示参与实验的用户比例
3. 变体权重影响用户在各变体间的分配比例
4. 实验可设置时间窗口，只在指定时间范围内生效
