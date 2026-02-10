# 搜索结果缓存 API 文档

## 概述

搜索结果缓存使用 Caffeine 内存缓存，提升热门查询的响应速度。

## 配置

### 应用配置

```yaml
search:
  cache:
    enabled: true        # 启用缓存
    ttl:
      minutes: 5         # 缓存过期时间（分钟）
    max:
      size: 1000         # 最大缓存条目数
```

## 缓存策略

### 缓存条件

同时满足以下条件才会缓存:
- 缓存已启用 (`search.cache.enabled=true`)
- 结果数 > 0（不缓存空结果）
- 结果数 <= 100（不缓存大结果集）

### 缓存 Key 生成

缓存 Key 由以下要素组成:
```
{appKey}:{query}:page:{page}:size:{pageSize}[:sort:{field}:{order}][:filters:{hash}]
```

示例:
```
products:laptop:page:1:size:10
products:phone:page:1:size:10:sort:price:asc
```

### 过期策略

- 写入后 5 分钟自动过期（可配置）
- LRU 淘汰策略（达到最大条目数时）

## 缓存管理端点

### 获取缓存统计

```http
GET /actuator/metrics/search.cache
```

响应示例:
```json
{
  "enabled": true,
  "hitCount": 1523,
  "missCount": 342,
  "hitRate": 0.816,
  "size": 856
}
```

### 清除应用缓存

```http
POST /api/v1/cache/clear
```

### 清除特定应用缓存

```http
POST /api/v1/cache/invalidate
Content-Type: application/json

{
  "appKey": "products"
}
```

## 监控指标

Prometheus 指标:

```
search_cache_hit_total          - 缓存命中次数
search_cache_miss_total         - 缓存未命中次数
search_cache_size               - 当前缓存条目数
search_cache_hit_rate           - 缓存命中率
```

## 使用建议

1. **高 QPS 场景**: 缓存可显著降低 OpenSearch 负载
2. **长尾查询**: 低频查询不会占用缓存空间
3. **实时性要求**: 可通过降低 TTL 保证数据新鲜度
4. **内存限制**: max.size 控制内存使用量
