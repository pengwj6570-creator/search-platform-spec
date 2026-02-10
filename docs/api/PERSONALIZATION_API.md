# 个性化排序 API 文档

> 版本: 1.0.0
> 更新日期: 2026-02-10

---

## 概述

个性化排序基于用户历史行为（点击、购买等）调整搜索结果排序，提升用户体验和转化率。

---

## 工作原理

1. **行为收集**: 记录用户点击、浏览、购买等行为
2. **用户画像**: 构建用户偏好向量
3. **个性化评分**: 计算每个结果对用户的个性化分数
4. **结果重排**: 结合相关性分数和个性化分数重新排序

---

## 行为记录

### 记录点击事件

**Java API:**

```java
@Autowired
private UserProfileService userProfileService;

// 记录用户点击
userProfileService.recordClick(userId, itemId, appKey);
```

**通过搜索请求集成:**

```java
SearchRequest request = new SearchRequest();
request.setQuery("laptop");
request.setAppKey("products");
request.setUserId("user-123");  // 设置用户ID

SearchResponse response = searchService.search(request);
// 个性化会自动应用
```

---

## 个性化评分

### 获取个性化分数

```java
double score = userProfileService.getPersonalizationScore(
    userId,      // 用户ID
    itemId,      // 商品ID
    categories   // 商品分类列表
);
```

**分数范围:** 0.0 - 1.0

| 分数 | 说明 |
|------|------|
| 0.0 | 无个性化数据或新用户 |
| 1.0 | 用户之前与该商品有过交互 |
| 0.3-0.5 | 基于用户活动水平的基础分数 |

---

## 获取用户历史

### 最近点击

```java
List<String> recentClicks = userProfileService.getRecentClicks(
    userId,  // 用户ID
    20       // 返回数量
);
```

### 用户画像

```java
UserProfile profile = userProfileService.getUserProfile(userId);

if (profile != null) {
    List<ClickEvent> history = profile.getClickHistory();
    Map<String, Double> preferences = profile.getCategoryPreferences();
}
```

---

## RerankEngine 集成

**带个性化的重排:**

```java
@Autowired
private RerankEngine rerankEngine;

List<RecallResult> results = rerankEngine.rerankWithPersonalization(
    appKey,      // 应用key
    candidates,  // 召回结果
    userId       // 用户ID (可为null)
);
```

如果 `userId` 为 null 或为空，则不应用个性化。

---

## 配置

个性化权重在 `RerankEngine` 中配置:

```java
private static final double PERSONALIZATION_WEIGHT = 0.2;
```

最终分数计算:

```
finalScore = baseScore + (personalizationScore * PERSONALIZATION_WEIGHT * baseScore)
```

---

## 数据管理

### 清除用户画像

```java
userProfileService.clearProfile(userId);
```

### 存储限制

- 每个用户最多保存 100 条点击历史
- 超出限制时，最旧的记录会被删除
- 使用内存存储（生产环境建议使用数据库）

---

## 使用场景

1. **电商搜索**: 根据用户浏览/购买历史提升相关商品排名
2. **内容推荐**: 基于阅读历史推荐相关文章
3. **广告投放**: 根据用户兴趣优化广告排序

---

## 注意事项

1. **隐私合规**: 用户行为数据收集需符合隐私法规
2. **冷启动**: 新用户无历史数据时个性化分数为 0
3. **实时性**: 当前实现为内存存储，重启后数据丢失
4. **扩展性**: 生产环境建议使用 Redis/数据库存储用户画像
