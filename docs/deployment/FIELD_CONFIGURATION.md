# 字段配置指南

## 概述

SearchObject 的字段配置决定了数据如何被索引和向量化。

## 配置来源

字段配置通过 Config Admin API 管理，data-sync 服务定期拉取配置。

### 配置更新流程

1. 通过 Config Admin API 更新 SearchObject
2. data-sync 每 5 分钟自动刷新配置
3. 新配置立即应用于新入队的向量化任务

## 字段类型

### TEXT 文本字段

```json
{
  "name": "title",
  "type": "TEXT",
  "searchable": true,
  "filterable": false,
  "analyzer": "ik_max_word",
  "vectorize": true
}
```

- `vectorize: true` - 自动生成向量字段 `{name}_vector`

### DENSE_VECTOR 向量字段

```json
{
  "name": "combined_vector",
  "type": "DENSE_VECTOR",
  "dimension": 768,
  "searchable": true,
  "vectorSourceFields": ["title", "description"],
  "vectorTargetField": "combined_vector"
}
```

- `vectorSourceFields` - 组合多个源字段生成向量
- `vectorTargetField` - 指定向量存储字段

## API 示例

### 创建包含向量字段的 SearchObject

```bash
curl -X POST http://localhost:8080/api/v1/objects \
  -H "Content-Type: application/json" \
  -d '{
    "objectId": "product",
    "sourceId": "mysql-source",
    "primaryKey": "id",
    "fields": [
      {
        "name": "title",
        "type": "TEXT",
        "searchable": true,
        "analyzer": "standard"
      },
      {
        "name": "description",
        "type": "TEXT",
        "searchable": true
      },
      {
        "name": "combined_vector",
        "type": "DENSE_VECTOR",
        "dimension": 768,
        "searchable": true,
        "vectorSourceFields": ["title", "description"]
      }
    ]
  }'
```

### 验证配置

```bash
# 获取对象配置
curl http://localhost:8080/api/v1/objects/product

# 检查 data-sync 是否加载了配置
curl http://localhost:8081/actuator/health
```

## 配置刷新间隔

默认: 5 分钟

可通过配置修改：

```yaml
# FieldConfigService 内部常量
REFRESH_INTERVAL_MS = 5 * 60 * 1000
```

## 故障降级

当 Config Admin 不可用时，使用默认配置：

```java
// 默认配置
productConfigs = List.of(
    new FieldVectorConfig(
        List.of("title", "description"),
        "combined_vector"
    )
);
```
