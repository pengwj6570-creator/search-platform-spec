# 同义词词典 API 文档

## 概述

同义词词典功能允许用户配置和管理同义词集合，提升搜索召回率。

## 基础路径

```
http://{host}:8080/api/v1/synonyms
```

## API 端点

### 1. 列出所有同义词集

**请求:**
```http
GET /api/v1/synonyms
```

**响应:**
```json
{
  "total": 2,
  "items": [
    {
      "name": "products",
      "file": "products.txt",
      "size": 128,
      "lastModified": 1704067200000,
      "entryCount": 10
    }
  ]
}
```

### 2. 获取特定同义词集

**请求:**
```http
GET /api/v1/synonyms/{name}
```

**响应:**
```json
{
  "name": "products",
  "entries": [
    "手机,移动电话",
    "笔记本,笔记本电脑"
  ],
  "count": 2
}
```

### 3. 创建/更新同义词集

**请求:**
```http
PUT /api/v1/synonyms/{name}
Content-Type: application/json

{
  "entries": [
    "手机,移动电话",
    "笔记本,笔记本电脑",
    "电脑,计算机"
  ]
}
```

**响应:**
```json
{
  "name": "products",
  "count": 3,
  "message": "Synonym set saved successfully"
}
```

### 4. 删除同义词集

**请求:**
```http
DELETE /api/v1/synonyms/{name}
```

**响应:**
```json
{
  "name": "products",
  "message": "Synonym set deleted successfully"
}
```

### 5. 获取统计信息

**请求:**
```http
GET /api/v1/synonyms/_stats
```

**响应:**
```json
{
  "totalSets": 5,
  "totalEntries": 42,
  "directory": "/root/search-platform/synonyms"
}
```

## 同义词文件格式

同义词文件使用 OpenSearch synonym 格式:

```
# 简单同义词（逗号分隔，等价）
手机,移动电话,手提电话
笔记本,笔记本电脑

# 展开同义词（=> 表示从左到右展开）
便携电脑 => 笔记本电脑,轻薄本
```

## 索引配置使用

在 SearchObject 字段配置中指定同义词集:

```json
{
  "name": "title",
  "type": "text",
  "synonymSet": "products"
}
```

生成索引 mapping 时会自动应用 `my_synonym_analyzer`。
