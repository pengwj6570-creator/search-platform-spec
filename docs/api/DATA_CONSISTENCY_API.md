# 数据一致性校验 API 文档

> 版本: 1.0.0
> 更新日期: 2026-02-11

---

## 概述

数据一致性校验 API 用于验证源数据库与 OpenSearch 之间的数据一致性，支持记录数对比、内容抽样校验和数据补偿。

---

## API 端点

### 1. 验证应用记录数

**请求:**

```
GET /api/v1/data-consistency/validate/{appKey}
```

**响应:**

```json
{
  "appKey": "products",
  "timestamp": 1707550800000,
  "type": "record_count",
  "status": "consistent",
  "message": "Record counts are consistent",
  "sourceCount": 10000,
  "targetCount": 9985,
  "difference": 15,
  "differencePercent": 0.0015
}
```

**状态说明:**

| 状态 | 说明 |
|------|------|
| consistent | 差异在阈值范围内（默认 5%） |
| inconsistent | 差异超过阈值，需要关注 |
| skipped | 没有源数据 |

---

### 2. 验证内容抽样

**请求:**

```
GET /api/v1/data-consistency/validate/{appKey}/content?sampleSize=10
```

**查询参数:**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| sampleSize | number | 否 | 抽样数量，默认 10 |

**响应:**

```json
{
  "appKey": "products",
  "timestamp": 1707550800000,
  "type": "content",
  "sampleSize": 10,
  "validatedCount": 10,
  "mismatchCount": 0,
  "matchRate": 1.0,
  "status": "consistent"
}
```

---

### 3. 验证所有应用

**请求:**

```
POST /api/v1/data-consistency/validate-all
```

**响应:**

```json
{
  "results": [...],
  "total": 5,
  "inconsistent": 1,
  "consistent": 4
}
```

---

### 4. 获取验证历史

**请求:**

```
GET /api/v1/data-consistency/history/{appKey}?limit=50
```

**查询参数:**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| limit | number | 否 | 返回结果数，默认 50 |

**响应:**

```json
[
  {
    "appKey": "products",
    "timestamp": 1707550800000,
    "status": "consistent",
    "sourceCount": 10000,
    "targetCount": 9985
  }
]
```

---

### 5. 获取不一致的验证

**请求:**

```
GET /api/v1/data-consistency/inconsistent
```

**响应:**

```json
[
  {
    "appKey": "articles",
    "timestamp": 1707550800000,
    "status": "inconsistent",
    "sourceCount": 5000,
    "targetCount": 4750,
    "differencePercent": 0.05
  }
]
```

---

### 6. 补偿缺失记录

**请求:**

```
POST /api/v1/data-consistency/compensate/{appKey}
```

**响应:**

```json
{
  "appKey": "products",
  "compensatedRecords": 150,
  "message": "Successfully compensated missing records"
}
```

---

### 7. 设置源记录数（测试/管理）

**请求:**

```
POST /api/v1/data-consistency/source-count/{appKey}
Content-Type: application/json
```

**请求体:**

```json
{
  "count": 10000
}
```

---

### 8. 设置目标记录数（测试/管理）

**请求:**

```
POST /api/v1/data-consistency/target-count/{appKey}
Content-Type: application/json
```

**请求体:**

```json
{
  "count": 9985
}
```

---

## 定时任务

系统每小时自动执行一次一致性验证：

```
@Scheduled(cron = "0 0 * * * ?")
public void scheduledValidation()
```

---

## 使用示例

### cURL

```bash
# 验证单个应用
curl http://localhost:8081/api/v1/data-consistency/validate/products

# 验证所有应用
curl -X POST http://localhost:8081/api/v1/data-consistency/validate-all

# 补偿缺失记录
curl -X POST http://localhost:8081/api/v1/data-consistency/compensate/products

# 获取不一致的验证
curl http://localhost:8081/api/v1/data-consistency/inconsistent
```

### Java

```java
@Autowired
private DataConsistencyValidator validator;

// 设置记录数（生产环境会自动获取）
validator.setSourceRecordCount("products", 10000L);
validator.setTargetRecordCount("products", 9985L);

// 执行验证
ValidationResult result = validator.validateRecordCount("products");

if ("inconsistent".equals(result.getStatus())) {
    int compensated = validator.compensateMissingRecords("products");
}
```

---

## 配置

**不一致阈值:** 默认 5%

```java
private static final double INCONSISTENCY_THRESHOLD = 0.05;
```

**历史记录:** 每个应用最多保存 100 条验证历史

---

## 注意事项

1. 记录数对比是抽样验证，可能存在微小差异
2. 内容验证需要实际读取数据进行对比
3. 补偿操作会触发数据同步任务
4. 生产环境建议配置报警通知
