# 搜索分析 API 文档

> 版本: 1.0.0
> 更新日期: 2026-02-10

---

## 概述

搜索分析 API 提供搜索数据的统计和分析功能，包括热门查询、零结果搜索、性能指标等。

---

## API 端点

### 1. 获取搜索统计

**请求:**

```
GET /api/v1/analytics/stats?appKey=products
```

**查询参数:**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| appKey | string | 否 | 应用 key，不填则统计所有应用 |

**响应:**

```json
{
  "totalSearches": 1250,
  "zeroResultSearches": 125,
  "zeroResultRate": 0.1,
  "avgDurationMs": 85.5
}
```

**字段说明:**

| 字段 | 类型 | 说明 |
|------|------|------|
| totalSearches | number | 总搜索次数 |
| zeroResultSearches | number | 零结果搜索次数 |
| zeroResultRate | number | 零结果率 |
| avgDurationMs | number | 平均搜索耗时(毫秒) |

---

### 2. 获取热门查询

**请求:**

```
GET /api/v1/analytics/top-queries?appKey=products&limit=10
```

**查询参数:**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| appKey | string | 否 | 应用 key |
| limit | number | 否 | 返回数量，默认 10 |

**响应:**

```json
[
  {
    "query": "laptop",
    "count": 125
  },
  {
    "query": "phone",
    "count": 98
  }
]
```

---

### 3. 获取零结果搜索

**请求:**

```
GET /api/v1/analytics/zero-results?appKey=products&limit=20
```

**查询参数:**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| appKey | string | 否 | 应用 key |
| limit | number | 否 | 返回数量，默认 10 |

**响应:**

```json
[
  {
    "timestamp": 1707550800000,
    "appKey": "products",
    "query": "xyzabc",
    "resultCount": 0,
    "took": 45,
    "page": 1,
    "pageSize": 20
  }
]
```

---

### 4. 记录点击事件

**请求:**

```
POST /api/v1/analytics/click
Content-Type: application/json
```

**请求体:**

```json
{
  "appKey": "products",
  "resultId": "item-123",
  "query": "laptop"
}
```

**响应:**

```
204 No Content
```

---

## Prometheus 指标

系统自动导出以下 Prometheus 指标:

| 指标名 | 类型 | 说明 |
|--------|------|------|
| search_requests_total | Counter | 搜索请求总数 |
| search_zero_results_total | Counter | 零结果搜索数 |
| search_errors_total | Counter | 搜索错误数 |
| search_clicks_total | Counter | 点击事件数 |
| search_duration_seconds | Histogram | 搜索耗时分布 |

---

## Grafana 仪表盘

部署 Grafana 后，访问预配置的搜索分析仪表盘:

```
http://your-grafana:3000/d/search-analytics
```

仪表盘包含:
- 搜索请求速率趋势
- 零结果率仪表
- 搜索延迟百分位数
- 有结果/无结果对比

---

## 使用示例

### cURL

```bash
# 获取统计
curl http://localhost:8082/api/v1/analytics/stats

# 获取热门查询
curl http://localhost:8082/api/v1/analytics/top-queries?limit=20

# 记录点击
curl -X POST http://localhost:8082/api/v1/analytics/click \
  -H "Content-Type: application/json" \
  -d '{"appKey":"products","resultId":"item-123","query":"laptop"}'
```

### Java

```java
@Autowired
private SearchAnalytics analytics;

// 自动记录
analytics.recordSearch(appKey, request, response, durationMs, false);

// 获取统计
SearchStats stats = analytics.getSearchStats("products");

// 记录点击
analytics.recordClick("products", "item-123", "laptop");
```
