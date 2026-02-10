# 索引生命周期管理 API 文档

> 版本: 1.0.0
> 更新日期: 2026-02-11

---

## 概述

索引生命周期管理 API 提供索引的自动化管理功能，包括索引滚动（rollover）、过期清理和策略配置。

---

## API 端点

### 1. 列出所有管理的索引

**请求:**

```
GET /api/v1/index-lifecycle/indices
```

**响应:**

```json
{
  "indices": [
    {
      "name": "search_products_v1",
      "appKey": "products",
      "creationDate": "2024-01-15T10:30:00",
      "size": "1.2gb",
      "docCount": "50000",
      "retentionDays": 90,
      "maxSizeBytes": 53687091200
    }
  ],
  "total": 1
}
```

---

### 2. 检查索引是否需要滚动

**请求:**

```
GET /api/v1/index-lifecycle/rollover/check/{indexName}
```

**路径参数:**

| 参数 | 类型 | 说明 |
|------|------|------|
| indexName | string | 索引名称 |

**响应:**

```json
{
  "index": "search_products_v1",
  "needsRollover": true
}
```

---

### 3. 执行索引滚动

**请求:**

```
POST /api/v1/index-lifecycle/rollover/{indexName}
```

**响应:**

```json
{
  "oldIndex": "search_products_v1",
  "newIndex": "search_products_v2",
  "message": "Index rolled over successfully"
}
```

---

### 4. 清理过期索引

**请求:**

```
POST /api/v1/index-lifecycle/cleanup
```

**响应:**

```json
{
  "deleted": ["search_products_v0", "search_articles_v0"],
  "count": 2,
  "message": "Cleaned up 2 expired indices"
}
```

---

### 5. 获取生命周期策略

**请求:**

```
GET /api/v1/index-lifecycle/policy/{appKey}
```

**响应:**

```json
{
  "maxSizeBytes": 53687091200,
  "maxAgeDays": 30,
  "retentionDays": 90
}
```

**字段说明:**

| 字段 | 类型 | 说明 |
|------|------|------|
| maxSizeBytes | number | 最大索引大小（字节），默认 50GB |
| maxAgeDays | number | 索引最大保存天数，超过则触发滚动 |
| retentionDays | number | 索引保留天数，超过则删除 |

---

### 6. 设置生命周期策略

**请求:**

```
PUT /api/v1/index-lifecycle/policy/{appKey}
Content-Type: application/json
```

**请求体:**

```json
{
  "maxSizeBytes": 107374182400,
  "maxAgeDays": 60,
  "retentionDays": 180
}
```

---

## 定时任务

系统每天凌晨 2 点自动执行过期索引清理：

```
@Scheduled(cron = "0 0 2 * * ?")
public void scheduledCleanup()
```

---

## 使用示例

### cURL

```bash
# 设置策略
curl -X PUT http://localhost:8081/api/v1/index-lifecycle/policy/products \
  -H "Content-Type: application/json" \
  -d '{"maxSizeBytes":53687091200,"maxAgeDays":30,"retentionDays":90}'

# 检查滚动状态
curl http://localhost:8081/api/v1/index-lifecycle/rollover/check/search_products_v1

# 手动触发滚动
curl -X POST http://localhost:8081/api/v1/index-lifecycle/rollover/search_products_v1

# 清理过期索引
curl -X POST http://localhost:8081/api/v1/index-lifecycle/cleanup
```

### Java

```java
@Autowired
private IndexLifecycleManager lifecycleManager;

// 注册策略
LifecyclePolicy policy = new LifecyclePolicy();
policy.setMaxSizeBytes(50L * 1024 * 1024 * 1024); // 50GB
policy.setMaxAgeDays(30);
policy.setRetentionDays(90);
lifecycleManager.registerPolicy("products", policy);

// 检查是否需要滚动
boolean needsRollover = lifecycleManager.needsRollover("search_products_v1");

// 执行滚动
String newIndex = lifecycleManager.rolloverIndex("search_products_v1");

// 清理过期索引
List<String> deleted = lifecycleManager.deleteExpiredIndices();
```

---

## 注意事项

1. 索引滚动后，需要更新数据同步服务写入到新索引
2. 过期索引删除是不可逆操作，请谨慎配置 retentionDays
3. 默认策略：50GB 或 30天触发滚动，90天后删除
4. 定时任务默认每天凌晨 2 点执行清理
