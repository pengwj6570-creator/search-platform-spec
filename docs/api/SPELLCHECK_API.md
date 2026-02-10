# 拼写纠错 API 文档

## 概述

拼写纠错功能使用 OpenSearch fuzzy matching，在搜索结果较少时自动提供拼写建议。

## 配置

### 应用配置

```yaml
search:
  spellcheck:
    enabled: true        # 启用拼写纠错
    suggester: term_suggester  # suggester 名称
```

## 搜索响应格式

搜索结果包含两个拼写纠错相关字段:

### suggestions 字段

包含所有拼写建议（按相关性排序）:

```json
{
  "hits": [...],
  "total": 0,
  "suggestions": [
    {
      "text": "laptop",
      "score": 0.9,
      "freq": 1523
    },
    {
      "text": "laptops",
      "score": 0.8,
      "freq": 892
    }
  ]
}
```

### didYouMean 字段

当结果数 < 5 时，提供最佳纠错建议:

```json
{
  "hits": [],
  "total": 0,
  "didYouMean": "laptop"
}
```

## 工作原理

1. **Fuzzy Matching**: SearchService 使用 `fuzziness="AUTO"` 进行模糊匹配
2. **触发条件**: 搜索结果 < 5 条时提供 didYouMean
3. **质量过滤**: 只返回 score > 0.5 的建议
4. **避免重复**: 建议文本与原查询相同时不返回

## 前端集成示例

```javascript
const response = await fetch('/api/v1/search', {
  method: 'POST',
  body: JSON.stringify({ query: 'laptp', appKey: 'products' })
});
const data = await response.json();

// 显示 "Did you mean?" 建议
if (data.total < 5 && data.didYouMean) {
  showSuggestion(`Did you mean: ${data.didYouMean}?`);
}

// 或显示所有建议
if (data.suggestions && data.suggestions.length > 0) {
  showAllSuggestions(data.suggestions);
}
```

## 当前实现状态

- [x] SpellCheckService 基础结构
- [x] 与 SearchService 集成
- [ ] OpenSearch Term Suggester 完整实现（TODO）
- [ ] 拼写建议生成算法（TODO）

当前版本主要依靠 SearchService 中的 fuzzy matching 进行拼写容错。
