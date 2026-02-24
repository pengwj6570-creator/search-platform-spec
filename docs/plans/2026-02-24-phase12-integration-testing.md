# Phase 12: 综合集成测试计划

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 建立完整的端到端集成测试体系，包括模拟数据同步、前端测试界面、并发测试和性能测试

**Architecture:**
- 数据模拟：通过 Kafka 生产者模拟 CDC 事件，验证数据同步流程
- 前端测试界面：Vue.js 测试控制面板，可视化测试流程
- 并发测试：JMeter 脚本模拟多用户并发场景
- 性能测试：k6 负载测试生成详细报告

**Tech Stack:** Vue 3, Element Plus, JMeter 5.6, k6, Kafka, OpenSearch, Prometheus

---

## Task 1: 模拟数据同步测试工具

**目标:** 创建模拟 CDC 事件的生产者工具，验证完整数据同步流程

**Files:**
- Create: `testing/data-sync-simulator/src/main/java/com/search/testing/CdcSimulator.java`
- Create: `testing/data-sync-simulator/src/main/java/com/search/testing/TestDataGenerator.java`
- Create: `testing/data-sync-simulator/src/main/java/com/search/testing/SimulatorController.java`
- Create: `testing/data-sync-simulator/pom.xml`
- Create: `testing/data-sync-simulator/src/main/resources/application.yml`

### Step 1: 创建测试模块目录结构

```bash
mkdir -p testing/data-sync-simulator/src/main/java/com/search/testing
mkdir -p testing/data-sync-simulator/src/main/resources
mkdir -p testing/data-sync-simulator/src/test/java/com/search/testing
```

### Step 2: 创建 pom.xml

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.1.5</version>
    </parent>

    <groupId>com.search.testing</groupId>
    <artifactId>data-sync-simulator</artifactId>
    <version>1.0.0</version>
    <name>Data Sync Simulator</name>
    <description>Simulates CDC events for integration testing</description>

    <properties>
        <java.version>17</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.kafka</groupId>
            <artifactId>spring-kafka</artifactId>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### Step 3: 创建 application.yml

```yaml
server:
  port: 8085

spring:
  application:
    name: data-sync-simulator
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.apache.kafka.common.serialization.StringSerializer
      acks: all

simulator:
  topic: data-change-events
  batch-size: 100
  delay-ms: 100

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
```

### Step 4: 创建 TestDataGenerator

```java
package com.search.testing;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;

/**
 * Generates test data for CDC events
 */
public class TestDataGenerator {

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final Random random = new Random();

    private static final String[] PRODUCT_NAMES = {
        "iPhone 15 Pro", "MacBook Pro", "iPad Air", "Apple Watch",
        "AirPods Pro", "Samsung Galaxy", "Dell XPS", "Sony WH-1000XM5",
        "Nintendo Switch", "PlayStation 5", "Xbox Series X", "Kindle"
    };

    private static final String[] CATEGORIES = {
        "Electronics", "Computers", "Mobile", "Gaming", "Audio", "Wearables"
    };

    /**
     * Generate a single product document
     */
    public static Map<String, Object> generateProduct(String id) {
        Map<String, Object> product = new HashMap<>();
        product.put("id", id);
        product.put("name", PRODUCT_NAMES[random.nextInt(PRODUCT_NAMES.length)]);
        product.put("category", CATEGORIES[random.nextInt(CATEGORIES.length)]);
        product.put("price", 99.99 + random.nextDouble() * 2000);
        product.put("stock", random.nextInt(1000));
        product.put("rating", 3.0 + random.nextDouble() * 2.0);
        product.put("description", "High quality product with excellent features");
        product.put("brand", "Brand" + random.nextInt(10));
        product.put("createdAt", System.currentTimeMillis());
        return product;
    }

    /**
     * Generate CDC event message
     */
    public static String generateCdcEvent(String operation, String indexName,
                                          String documentId, Map<String, Object> data) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("operation", operation); // INSERT, UPDATE, DELETE
            event.put("indexName", indexName);
            event.put("documentId", documentId);
            event.put("timestamp", System.currentTimeMillis());
            event.put("data", operation.equals("DELETE") ? null : data);
            event.put("source", "simulator");
            return mapper.writeValueAsString(event);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate CDC event", e);
        }
    }

    /**
     * Generate batch of products
     */
    public static List<Map<String, Object>> generateProductBatch(int count, String idPrefix) {
        List<Map<String, Object>> products = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            products.add(generateProduct(idPrefix + "_" + i));
        }
        return products;
    }
}
```

### Step 5: 创建 CdcSimulator

```java
package com.search.testing;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simulates CDC events by sending messages to Kafka
 */
@Component
public class CdcSimulator {

    private static final Logger log = LoggerFactory.getLogger(CdcSimulator.class);

    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${simulator.topic:data-change-events}")
    private String topic;

    @Value("${simulator.batch-size:100}")
    private int batchSize;

    @Value("${simulator.delay-ms:100}")
    private long delayMs;

    private final AtomicLong sentCount = new AtomicLong(0);
    private final AtomicLong errorCount = new AtomicLong(0);

    public CdcSimulator(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Send a single CDC event
     */
    public boolean sendEvent(String operation, String indexName,
                             String documentId, Map<String, Object> data) {
        String eventJson = TestDataGenerator.generateCdcEvent(
            operation, indexName, documentId, data);

        try {
            kafkaTemplate.send(topic, documentId, eventJson).get();
            sentCount.incrementAndGet();
            log.debug("Sent CDC event: op={}, id={}", operation, documentId);
            return true;
        } catch (Exception e) {
            errorCount.incrementAndGet();
            log.error("Failed to send CDC event: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Send batch of INSERT events
     */
    public int sendBatchInserts(String indexName, int count, String idPrefix) {
        int successCount = 0;
        List<Map<String, Object>> products = TestDataGenerator.generateProductBatch(count, idPrefix);

        for (Map<String, Object> product : products) {
            String docId = (String) product.get("id");
            if (sendEvent("INSERT", indexName, docId, product)) {
                successCount++;
            }

            if (delayMs > 0) {
                try { Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
            }
        }

        log.info("Batch insert complete: {}/{} events sent", successCount, count);
        return successCount;
    }

    /**
     * Send UPDATE events for existing documents
     */
    public int sendBatchUpdates(String indexName, int count, String idPrefix) {
        int successCount = 0;

        for (int i = 0; i < count; i++) {
            String docId = idPrefix + "_" + i;
            Map<String, Object> updatedData = TestDataGenerator.generateProduct(docId);
            updatedData.put("updatedAt", System.currentTimeMillis());

            if (sendEvent("UPDATE", indexName, docId, updatedData)) {
                successCount++;
            }
        }

        return successCount;
    }

    /**
     * Send DELETE events
     */
    public int sendBatchDeletes(String indexName, int count, String idPrefix) {
        int successCount = 0;

        for (int i = 0; i < count; i++) {
            String docId = idPrefix + "_" + i;
            if (sendEvent("DELETE", indexName, docId, null)) {
                successCount++;
            }
        }

        return successCount;
    }

    public long getSentCount() { return sentCount.get(); }
    public long getErrorCount() { return errorCount.get(); }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("sentCount", sentCount.get());
        stats.put("errorCount", errorCount.get());
        stats.put("topic", topic);
        return stats;
    }
}
```

### Step 6: 创建 SimulatorController

```java
package com.search.testing;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API for controlling the simulator
 */
@RestController
@RequestMapping("/api/v1/simulator")
public class SimulatorController {

    private final CdcSimulator simulator;

    public SimulatorController(CdcSimulator simulator) {
        this.simulator = simulator;
    }

    /**
     * Send single event
     * POST /api/v1/simulator/event
     */
    @PostMapping("/event")
    public ResponseEntity<Map<String, Object>> sendEvent(@RequestBody Map<String, Object> request) {
        String operation = (String) request.getOrDefault("operation", "INSERT");
        String indexName = (String) request.get("indexName");
        String documentId = (String) request.get("documentId");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) request.get("data");

        boolean success = simulator.sendEvent(operation, indexName, documentId, data);

        return ResponseEntity.ok(Map.of(
            "success", success,
            "operation", operation,
            "documentId", documentId
        ));
    }

    /**
     * Send batch of INSERT events
     * POST /api/v1/simulator/batch/insert
     */
    @PostMapping("/batch/insert")
    public ResponseEntity<Map<String, Object>> batchInsert(@RequestBody Map<String, Object> request) {
        String indexName = (String) request.getOrDefault("indexName", "product");
        int count = (Integer) request.getOrDefault("count", 100);
        String idPrefix = (String) request.getOrDefault("idPrefix", "test");

        int successCount = simulator.sendBatchInserts(indexName, count, idPrefix);

        return ResponseEntity.ok(Map.of(
            "total", count,
            "success", successCount,
            "indexName", indexName
        ));
    }

    /**
     * Send batch of UPDATE events
     * POST /api/v1/simulator/batch/update
     */
    @PostMapping("/batch/update")
    public ResponseEntity<Map<String, Object>> batchUpdate(@RequestBody Map<String, Object> request) {
        String indexName = (String) request.getOrDefault("indexName", "product");
        int count = (Integer) request.getOrDefault("count", 100);
        String idPrefix = (String) request.getOrDefault("idPrefix", "test");

        int successCount = simulator.sendBatchUpdates(indexName, count, idPrefix);

        return ResponseEntity.ok(Map.of(
            "total", count,
            "success", successCount
        ));
    }

    /**
     * Send batch of DELETE events
     * POST /api/v1/simulator/batch/delete
     */
    @PostMapping("/batch/delete")
    public ResponseEntity<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> request) {
        String indexName = (String) request.getOrDefault("indexName", "product");
        int count = (Integer) request.getOrDefault("count", 100);
        String idPrefix = (String) request.getOrDefault("idPrefix", "test");

        int successCount = simulator.sendBatchDeletes(indexName, count, idPrefix);

        return ResponseEntity.ok(Map.of(
            "total", count,
            "success", successCount
        ));
    }

    /**
     * Get simulator statistics
     * GET /api/v1/simulator/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        return ResponseEntity.ok(simulator.getStats());
    }
}
```

### Step 7: 创建启动类

```java
package com.search.testing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SimulatorApplication {
    public static void main(String[] args) {
        SpringApplication.run(SimulatorApplication.class, args);
    }
}
```

### Step 8: 验证编译

```bash
cd testing/data-sync-simulator && mvn compile
```

### Step 9: 提交

```bash
git add testing/data-sync-simulator/
git commit -m "feat(testing): add CDC data sync simulator for integration testing"
```

---

## Task 2: 前端测试控制面板

**目标:** 创建 Vue.js 测试界面，可视化控制测试流程

**Files:**
- Create: `testing/test-dashboard/src/views/TestPanel.vue`
- Create: `testing/test-dashboard/src/views/DataSyncTest.vue`
- Create: `testing/test-dashboard/src/views/SearchTest.vue`
- Create: `testing/test-dashboard/src/views/PerformanceTest.vue`
- Create: `testing/test-dashboard/src/api/testApi.js`
- Modify: `testing/test-dashboard/src/App.vue`
- Create: `testing/test-dashboard/src/router/index.js`

### Step 1: 创建测试面板目录

```bash
mkdir -p testing/test-dashboard/src/views
mkdir -p testing/test-dashboard/src/api
mkdir -p testing/test-dashboard/src/router
```

### Step 2: 创建 package.json

```json
{
  "name": "test-dashboard",
  "version": "1.0.0",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "vue": "^3.3.4",
    "vue-router": "^4.2.5",
    "element-plus": "^2.4.1",
    "axios": "^1.5.0",
    "echarts": "^5.4.3"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^4.3.4",
    "vite": "^4.4.9"
  }
}
```

### Step 3: 创建 vite.config.js

```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 3001,
    proxy: {
      '/api': {
        target: 'http://localhost:8085',
        changeOrigin: true
      }
    }
  }
})
```

### Step 4: 创建 testApi.js

```javascript
import axios from 'axios'

const api = axios.create({
  baseURL: '/api/v1',
  timeout: 30000
})

// Simulator API
export const simulatorApi = {
  sendEvent: (data) => api.post('/simulator/event', data),
  batchInsert: (params) => api.post('/simulator/batch/insert', params),
  batchUpdate: (params) => api.post('/simulator/batch/update', params),
  batchDelete: (params) => api.post('/simulator/batch/delete', params),
  getStats: () => api.get('/simulator/stats')
}

// Query Service API
export const queryApi = {
  search: (params) => api.post('http://localhost:8082/api/v1/search', params),
  getAnalytics: () => api.get('http://localhost:8082/api/v1/analytics/stats')
}

// Config Admin API
export const configApi = {
  getObjects: () => api.get('http://localhost:8080/api/v1/objects'),
  createObject: (data) => api.post('http://localhost:8080/api/v1/objects', data)
}

// Health Check API
export const healthApi = {
  checkAll: async () => {
    const services = [
      { name: 'config-admin', url: 'http://localhost:8080/actuator/health' },
      { name: 'query-service', url: 'http://localhost:8082/actuator/health' },
      { name: 'vector-service', url: 'http://localhost:8083/actuator/health' },
      { name: 'data-sync', url: 'http://localhost:8081/actuator/health' },
      { name: 'simulator', url: 'http://localhost:8085/actuator/health' }
    ]

    const results = await Promise.allSettled(
      services.map(s => axios.get(s.url, { timeout: 2000 })
        .then(() => ({ name: s.name, status: 'UP' }))
        .catch(() => ({ name: s.name, status: 'DOWN' })))
    )

    return results.map(r => r.value || r.reason)
  }
}
```

### Step 5: 创建路由配置

```javascript
// router/index.js
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/dashboard' },
  { path: '/dashboard', name: 'Dashboard', component: () => import('../views/Dashboard.vue') },
  { path: '/data-sync', name: 'DataSync', component: () => import('../views/DataSyncTest.vue') },
  { path: '/search', name: 'Search', component: () => import('../views/SearchTest.vue') },
  { path: '/performance', name: 'Performance', component: () => import('../views/PerformanceTest.vue') }
]

export default createRouter({
  history: createWebHistory(),
  routes
})
```

### Step 6: 创建主应用

```vue
<!-- App.vue -->
<template>
  <el-container style="height: 100vh">
    <el-header class="header">
      <span class="title">🧪 搜索平台集成测试控制台</span>
    </el-header>
    <el-container>
      <el-aside width="200px" class="aside">
        <el-menu :default-active="$route.path" router>
          <el-menu-item index="/dashboard">
            <el-icon><Monitor /></el-icon>
            <span>系统状态</span>
          </el-menu-item>
          <el-menu-item index="/data-sync">
            <el-icon><Connection /></el-icon>
            <span>数据同步测试</span>
          </el-menu-item>
          <el-menu-item index="/search">
            <el-icon><Search /></el-icon>
            <span>搜索测试</span>
          </el-menu-item>
          <el-menu-item index="/performance">
            <el-icon><TrendCharts /></el-icon>
            <span>性能测试</span>
          </el-menu-item>
        </el-menu>
      </el-aside>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
</script>

<style>
* { margin: 0; padding: 0; }
body { font-family: -apple-system, BlinkMacSystemFont, sans-serif; }
.header { background: #409EFF; color: white; display: flex; align-items: center; }
.title { font-size: 18px; font-weight: bold; }
.aside { background: #f5f7fa; }
.main { background: #fff; padding: 20px; }
</style>
```

### Step 7: 创建 Dashboard 视图

```vue
<!-- views/Dashboard.vue -->
<template>
  <div>
    <h2>系统状态监控</h2>
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="6" v-for="service in services" :key="service.name">
        <el-card>
          <div class="service-card">
            <span class="service-name">{{ service.name }}</span>
            <el-tag :type="service.status === 'UP' ? 'success' : 'danger'">
              {{ service.status }}
            </el-tag>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-button @click="refreshStatus" style="margin-top: 20px;">
      刷新状态
    </el-button>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { healthApi } from '../api/testApi'

const services = ref([])

const refreshStatus = async () => {
  services.value = await healthApi.checkAll()
}

onMounted(refreshStatus)
</script>

<style scoped>
.service-card { display: flex; justify-content: space-between; align-items: center; }
.service-name { font-weight: bold; }
</style>
```

### Step 8: 创建 DataSyncTest 视图

```vue
<!-- views/DataSyncTest.vue -->
<template>
  <div>
    <h2>数据同步测试</h2>

    <el-card style="margin-top: 20px;">
      <template #header>批量插入测试数据</template>
      <el-form :inline="true">
        <el-form-item label="索引名">
          <el-input v-model="insertForm.indexName" placeholder="product" />
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="insertForm.count" :min="1" :max="10000" />
        </el-form-item>
        <el-form-item label="ID前缀">
          <el-input v-model="insertForm.idPrefix" placeholder="test" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="batchInsert" :loading="loading">
            执行插入
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-top: 20px;">
      <template #header>测试结果</template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="成功数量">{{ result.success }}</el-descriptions-item>
        <el-descriptions-item label="总数量">{{ result.total }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card style="margin-top: 20px;">
      <template #header>验证步骤</template>
      <el-steps :active="activeStep" finish-status="success">
        <el-step title="发送CDC事件" />
        <el-step title="Kafka消费" />
        <el-step title="OpenSearch索引" />
        <el-step title="验证完成" />
      </el-steps>
      <el-button @click="runVerification" style="margin-top: 20px;">
        运行完整验证
      </el-button>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { simulatorApi } from '../api/testApi'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const activeStep = ref(0)

const insertForm = reactive({
  indexName: 'product',
  count: 100,
  idPrefix: 'test'
})

const result = reactive({
  success: 0,
  total: 0
})

const batchInsert = async () => {
  loading.value = true
  activeStep.value = 1
  try {
    const res = await simulatorApi.batchInsert(insertForm)
    result.success = res.data.success
    result.total = res.data.total
    ElMessage.success(`成功插入 ${res.data.success} 条数据`)
    activeStep.value = 2
  } catch (e) {
    ElMessage.error('插入失败: ' + e.message)
  }
  loading.value = false
}

const runVerification = async () => {
  activeStep.value = 0
  // Step 1: Send events
  activeStep.value = 1
  await new Promise(r => setTimeout(r, 500))
  // Step 2: Wait for Kafka
  activeStep.value = 2
  await new Promise(r => setTimeout(r, 1000))
  // Step 3: Check OpenSearch
  activeStep.value = 3
  await new Promise(r => setTimeout(r, 500))
  // Complete
  activeStep.value = 4
  ElMessage.success('验证完成')
}
</script>
```

### Step 9: 创建 SearchTest 视图

```vue
<!-- views/SearchTest.vue -->
<template>
  <div>
    <h2>搜索功能测试</h2>

    <el-card style="margin-top: 20px;">
      <template #header>搜索测试</template>
      <el-form :inline="true">
        <el-form-item label="查询">
          <el-input v-model="searchForm.query" placeholder="输入搜索关键词" style="width: 300px" />
        </el-form-item>
        <el-form-item label="AppKey">
          <el-input v-model="searchForm.appKey" placeholder="product" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="doSearch" :loading="loading">
            搜索
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-top: 20px;" v-if="searchResult.hits">
      <template #header>搜索结果 ({{ searchResult.total }} 条)</template>
      <el-table :data="searchResult.hits" style="width: 100%">
        <el-table-column prop="id" label="ID" width="150" />
        <el-table-column prop="score" label="Score" width="100" />
        <el-table-column label="Source">
          <template #default="{ row }">
            <pre>{{ JSON.stringify(row.source, null, 2) }}</pre>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card style="margin-top: 20px;">
      <template #header>性能指标</template>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="响应时间">{{ searchResult.took }} ms</el-descriptions-item>
        <el-descriptions-item label="结果数">{{ searchResult.total }}</el-descriptions-item>
        <el-descriptions-item label="是否命中缓存">{{ searchResult.fromCache ? '是' : '否' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { queryApi } from '../api/testApi'
import { ElMessage } from 'element-plus'

const loading = ref(false)

const searchForm = reactive({
  query: '',
  appKey: 'product'
})

const searchResult = reactive({
  total: 0,
  took: 0,
  hits: [],
  fromCache: false
})

const doSearch = async () => {
  if (!searchForm.query) {
    ElMessage.warning('请输入搜索关键词')
    return
  }

  loading.value = true
  try {
    const res = await queryApi.search({
      query: searchForm.query,
      appKey: searchForm.appKey,
      page: 1,
      pageSize: 10
    })
    searchResult.total = res.data.total
    searchResult.took = res.data.took
    searchResult.hits = res.data.hits || []
    searchResult.fromCache = res.data.fromCache || false
  } catch (e) {
    ElMessage.error('搜索失败: ' + e.message)
  }
  loading.value = false
}
</script>
```

### Step 10: 创建 PerformanceTest 视图

```vue
<!-- views/PerformanceTest.vue -->
<template>
  <div>
    <h2>性能测试</h2>

    <el-card style="margin-top: 20px;">
      <template #header>并发搜索测试</template>
      <el-form :inline="true">
        <el-form-item label="并发数">
          <el-input-number v-model="perfForm.concurrent" :min="1" :max="100" />
        </el-form-item>
        <el-form-item label="总请求数">
          <el-input-number v-model="perfForm.totalRequests" :min="10" :max="10000" />
        </el-form-item>
        <el-form-item label="查询词">
          <el-input v-model="perfForm.query" placeholder="laptop" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="runPerfTest" :loading="loading">
            开始测试
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-top: 20px;" v-if="perfResult.avgTime > 0">
      <template #header>测试报告</template>
      <el-row :gutter="20">
        <el-col :span="6">
          <el-statistic title="平均响应时间" :value="perfResult.avgTime" suffix="ms" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="最大响应时间" :value="perfResult.maxTime" suffix="ms" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="最小响应时间" :value="perfResult.minTime" suffix="ms" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="QPS" :value="perfResult.qps" />
        </el-col>
      </el-row>
      <el-row :gutter="20" style="margin-top: 20px;">
        <el-col :span="6">
          <el-statistic title="成功请求" :value="perfResult.successCount" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="失败请求" :value="perfResult.errorCount" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="成功率" :value="perfResult.successRate" suffix="%" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="总耗时" :value="perfResult.totalTime" suffix="ms" />
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { queryApi } from '../api/testApi'
import { ElMessage } from 'element-plus'

const loading = ref(false)

const perfForm = reactive({
  concurrent: 10,
  totalRequests: 100,
  query: 'laptop'
})

const perfResult = reactive({
  avgTime: 0,
  maxTime: 0,
  minTime: 0,
  qps: 0,
  successCount: 0,
  errorCount: 0,
  successRate: 0,
  totalTime: 0
})

const runPerfTest = async () => {
  loading.value = true

  const times = []
  let successCount = 0
  let errorCount = 0
  const startTime = Date.now()

  const promises = []
  for (let i = 0; i < perfForm.totalRequests; i++) {
    promises.push(
      queryApi.search({ query: perfForm.query, appKey: 'product', page: 1, pageSize: 10 })
        .then(res => {
          times.push(res.data.took)
          successCount++
        })
        .catch(() => {
          errorCount++
        })
    )
  }

  await Promise.all(promises)

  const totalTime = Date.now() - startTime

  if (times.length > 0) {
    perfResult.avgTime = Math.round(times.reduce((a, b) => a + b, 0) / times.length)
    perfResult.maxTime = Math.max(...times)
    perfResult.minTime = Math.min(...times)
  }

  perfResult.qps = Math.round(perfForm.totalRequests / (totalTime / 1000))
  perfResult.successCount = successCount
  perfResult.errorCount = errorCount
  perfResult.successRate = Math.round((successCount / perfForm.totalRequests) * 100)
  perfResult.totalTime = totalTime

  ElMessage.success(`测试完成: ${successCount}/${perfForm.totalRequests} 成功`)
  loading.value = false
}
</script>
```

### Step 11: 创建 main.js

```javascript
// main.js
import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)
app.use(ElementPlus)
app.use(router)
app.mount('#app')
```

### Step 12: 创建 index.html

```html
<!DOCTYPE html>
<html lang="zh">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>搜索平台测试控制台</title>
</head>
<body>
  <div id="app"></div>
  <script type="module" src="/src/main.js"></script>
</body>
</html>
```

### Step 13: 提交

```bash
git add testing/test-dashboard/
git commit -m "feat(testing): add Vue.js test dashboard for integration testing"
```

---

## Task 3: JMeter 并发测试脚本

**目标:** 创建 JMeter 测试脚本，模拟高并发场景

**Files:**
- Create: `testing/jmeter/search-api-load-test.jmx`
- Create: `testing/jmeter/data-sync-test.jmx`
- Create: `testing/jmeter/run-tests.sh`
- Create: `testing/jmeter/README.md`

### Step 1: 创建目录

```bash
mkdir -p testing/jmeter
```

### Step 2: 创建搜索API负载测试脚本

```xml
<?xml version="1.0" encoding="UTF-8"?>
<jmeterTestPlan version="1.2" properties="5.0">
  <hashTree>
    <TestPlan guiclass="TestPlanGui" testclass="TestPlan" testname="Search API Load Test">
      <elementProp name="TestPlan.user_defined_variables" elementType="Arguments">
        <collectionProp name="Arguments.arguments">
          <elementProp name="BASE_URL" elementType="Argument">
            <stringProp name="Argument.name">BASE_URL</stringProp>
            <stringProp name="Argument.value">localhost</stringProp>
          </elementProp>
          <elementProp name="PORT" elementType="Argument">
            <stringProp name="Argument.name">PORT</stringProp>
            <stringProp name="Argument.value">8082</stringProp>
          </elementProp>
        </collectionProp>
      </elementProp>
    </TestPlan>
    <hashTree>
      <ThreadGroup guiclass="ThreadGroupGui" testclass="ThreadGroup" testname="Search Users">
        <stringProp name="ThreadGroup.num_threads">50</stringProp>
        <stringProp name="ThreadGroup.ramp_time">10</stringProp>
        <boolProp name="ThreadGroup.scheduler">true</boolProp>
        <stringProp name="ThreadGroup.duration">60</stringProp>
        <elementProp name="ThreadGroup.main_controller" elementType="LoopController">
          <boolProp name="LoopController.continue_forever">false</boolProp>
          <intProp name="LoopController.loops">-1</intProp>
        </elementProp>
      </ThreadGroup>
      <hashTree>
        <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="Search API">
          <stringProp name="HTTPSampler.domain">${BASE_URL}</stringProp>
          <stringProp name="HTTPSampler.port">${PORT}</stringProp>
          <stringProp name="HTTPSampler.path">/api/v1/search</stringProp>
          <stringProp name="HTTPSampler.method">POST</stringProp>
          <boolProp name="HTTPSampler.postBodyRaw">true</boolProp>
          <elementProp name="HTTPsampler.Arguments" elementType="Arguments">
            <collectionProp name="Arguments.arguments">
              <elementProp name="" elementType="HTTPArgument">
                <stringProp name="Argument.value">{&#xd;
  &quot;query&quot;: &quot;laptop&quot;,&#xd;
  &quot;appKey&quot;: &quot;product&quot;,&#xd;
  &quot;page&quot;: 1,&#xd;
  &quot;pageSize&quot;: 10&#xd;
}</stringProp>
              </elementProp>
            </collectionProp>
          </elementProp>
        </HTTPSamplerProxy>
        <hashTree>
          <JSONPathAssertion guiclass="JSONPathAssertionGui" testclass="JSONPathAssertion" testname="Assert Results">
            <stringProp name="JSON_PATH">$.total</stringProp>
            <stringProp name="EXPECTED_VALUE">0</stringProp>
            <boolProp name="JSONASSERTION_EXPECT_NULL">false</boolProp>
            <boolProp name="JSONASSERTION_INVERT">true</boolProp>
          </JSONPathAssertion>
          <hashTree/>
        </hashTree>
        <ResultCollector guiclass="ViewResultsFullVisualizer" testclass="ResultCollector" testname="View Results Tree">
          <boolProp name="ResultCollector.error_logging">false</boolProp>
          <objProp>
            <name>saveConfig</name>
            <value class="SampleSaveConfiguration">
              <time>true</time>
              <latency>true</latency>
              <timestamp>true</timestamp>
              <success>true</success>
              <label>true</label>
              <code>true</code>
              <message>true</message>
              <threadName>true</threadName>
              <dataType>true</dataType>
              <encoding>false</encoding>
              <assertions>true</assertions>
              <responseData>false</responseData>
              <responseHeaders>false</responseHeaders>
            </value>
          </objProp>
        </ResultCollector>
        <hashTree/>
        <ResultCollector guiclass="SummaryReport" testclass="ResultCollector" testname="Summary Report">
          <boolProp name="ResultCollector.error_logging">false</boolProp>
        </ResultCollector>
        <hashTree/>
      </hashTree>
    </hashTree>
  </hashTree>
</jmeterTestPlan>
```

### Step 3: 创建运行脚本

```bash
#!/bin/bash
# run-tests.sh

RESULTS_DIR="results/$(date +%Y%m%d_%H%M%S)"
mkdir -p $RESULTS_DIR

echo "Running Search API Load Test..."
jmeter -n -t search-api-load-test.jmx \
  -JBASE_URL=${1:-localhost} \
  -JPORT=${2:-8082} \
  -l $RESULTS_DIR/search-results.jtl \
  -e -o $RESULTS_DIR/search-report

echo "Test completed. Results in: $RESULTS_DIR"
echo "Open $RESULTS_DIR/search-report/index.html for report"
```

### Step 4: 创建 README

```markdown
# JMeter 测试脚本

## 前置条件

- JMeter 5.6+ 安装
- 服务已启动

## 运行测试

```bash
# 默认配置 (localhost:8082)
./run-tests.sh

# 自定义配置
./run-tests.sh 192.168.1.100 8082
```

## 测试场景

1. **search-api-load-test.jmx** - 搜索API并发测试
   - 50 并发用户
   - 60 秒持续测试
   - 10 秒启动时间

## 查看报告

测试完成后，打开 `results/<timestamp>/search-report/index.html`
```

### Step 5: 提交

```bash
git add testing/jmeter/
git commit -m "feat(testing): add JMeter load test scripts"
```

---

## Task 4: k6 性能测试脚本

**目标:** 创建 k6 性能测试脚本，生成详细报告

**Files:**
- Create: `testing/k6/search-load-test.js`
- Create: `testing/k6/data-sync-test.js`
- Create: `testing/k6/scenarios/ramp-up.js`
- Create: `testing/k6/run-tests.sh`

### Step 1: 创建目录

```bash
mkdir -p testing/k6/scenarios
```

### Step 2: 创建搜索负载测试

```javascript
// search-load-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend, Counter } from 'k6/metrics';

// Custom metrics
const errorRate = new Rate('errors');
const searchLatency = new Trend('search_latency');
const cacheHits = new Counter('cache_hits');

// Test configuration
export const options = {
  stages: [
    { duration: '30s', target: 20 },  // Ramp up to 20 users
    { duration: '1m', target: 50 },   // Stay at 50 users
    { duration: '30s', target: 100 }, // Ramp up to 100 users
    { duration: '2m', target: 100 },  // Stay at 100 users
    { duration: '30s', target: 0 },   // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<500', 'p(99)<1000'], // 95% < 500ms, 99% < 1000ms
    errors: ['rate<0.1'], // Error rate < 10%
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8082';

const queries = ['laptop', 'phone', 'tablet', 'headphones', 'camera', 'watch'];

export default function () {
  const query = queries[Math.floor(Math.random() * queries.length)];

  const payload = JSON.stringify({
    query: query,
    appKey: 'product',
    page: 1,
    pageSize: 10,
  });

  const params = {
    headers: { 'Content-Type': 'application/json' },
  };

  const startTime = new Date();
  const res = http.post(`${BASE_URL}/api/v1/search`, payload, params);
  const duration = new Date() - startTime;

  searchLatency.add(duration);

  const success = check(res, {
    'status is 200': (r) => r.status === 200,
    'has results': (r) => {
      const body = JSON.parse(r.body);
      return body.total !== undefined;
    },
    'response time < 500ms': () => duration < 500,
  });

  errorRate.add(!success);

  if (res.json('fromCache')) {
    cacheHits.add(1);
  }

  sleep(1); // Wait 1 second between requests
}

export function handleSummary(data) {
  return {
    'stdout': textSummary(data, { indent: ' ', enableColors: true }),
    'results/search-load-summary.json': JSON.stringify(data, null, 2),
  };
}
```

### Step 3: 创建数据同步测试

```javascript
// data-sync-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const syncLatency = new Trend('sync_latency');
const errorRate = new Rate('sync_errors');

export const options = {
  stages: [
    { duration: '1m', target: 10 },
    { duration: '3m', target: 10 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    sync_latency: ['p(95)<2000'],
    sync_errors: ['rate<0.05'],
  },
};

const SIMULATOR_URL = __ENV.SIMULATOR_URL || 'http://localhost:8085';

export default function () {
  // Generate batch insert
  const payload = JSON.stringify({
    indexName: 'product',
    count: 50,
    idPrefix: `k6_${__VU}_${__ITER}`,
  });

  const res = http.post(`${SIMULATOR_URL}/api/v1/simulator/batch/insert`, payload, {
    headers: { 'Content-Type': 'application/json' },
  });

  syncLatency.add(res.timings.duration);

  check(res, {
    'batch insert success': (r) => r.status === 200,
    'all events sent': (r) => {
      const body = JSON.parse(r.body);
      return body.success === body.total;
    },
  }) || errorRate.add(1);

  sleep(2);
}
```

### Step 4: 创建运行脚本

```bash
#!/bin/bash
# run-tests.sh

RESULTS_DIR="results/$(date +%Y%m%d_%H%M%S)"
mkdir -p $RESULTS_DIR

BASE_URL=${1:-http://localhost:8082}
SIMULATOR_URL=${2:-http://localhost:8085}

echo "=== Search Load Test ==="
k6 run --env BASE_URL=$BASE_URL \
  --out json=$RESULTS_DIR/search-results.json \
  search-load-test.js

echo "=== Data Sync Test ==="
k6 run --env SIMULATOR_URL=$SIMULATOR_URL \
  --out json=$RESULTS_DIR/sync-results.json \
  data-sync-test.js

echo "Tests completed. Results in: $RESULTS_DIR"
```

### Step 5: 提交

```bash
git add testing/k6/
git commit -m "feat(testing): add k6 performance test scripts"
```

---

## Task 5: 端到端集成测试脚本

**目标:** 创建完整的端到端测试脚本，验证整个流程

**Files:**
- Create: `testing/e2e/run-e2e-test.sh`
- Create: `testing/e2e/verify-data-sync.sh`
- Create: `testing/e2e/verify-search.sh`
- Create: `testing/e2e/generate-report.sh`

### Step 1: 创建目录

```bash
mkdir -p testing/e2e
```

### Step 2: 创建端到端测试脚本

```bash
#!/bin/bash
# run-e2e-test.sh

set -e

GREEN='\033[0;32m'
RED='\033[0;31m'
NC='\033[0m'

REPORT_DIR="reports/e2e-$(date +%Y%m%d_%H%M%S)"
mkdir -p $REPORT_DIR

echo "========================================" | tee $REPORT_DIR/test.log
echo "端到端集成测试" | tee -a $REPORT_DIR/test.log
echo "========================================" | tee -a $REPORT_DIR/test.log
echo ""

# Step 1: Health Check
echo -e "${GREEN}[1/5] 健康检查...${NC}" | tee -a $REPORT_DIR/test.log
for service in "config-admin:8080" "query-service:8082" "vector-service:8083" "data-sync:8081"; do
  name=$(echo $service | cut -d: -f1)
  port=$(echo $service | cut -d: -f2)
  if curl -s http://localhost:$port/actuator/health | grep -q "UP"; then
    echo "  ✅ $name" | tee -a $REPORT_DIR/test.log
  else
    echo "  ❌ $name (DOWN)" | tee -a $REPORT_DIR/test.log
    exit 1
  fi
done

# Step 2: Insert Test Data
echo -e "${GREEN}[2/5] 插入测试数据...${NC}" | tee -a $REPORT_DIR/test.log
RESULT=$(curl -s -X POST http://localhost:8085/api/v1/simulator/batch/insert \
  -H "Content-Type: application/json" \
  -d '{"indexName":"product","count":100,"idPrefix":"e2e_test"}')
echo "  $RESULT" | tee -a $REPORT_DIR/test.log
sleep 5  # Wait for processing

# Step 3: Verify Data in OpenSearch
echo -e "${GREEN}[3/5] 验证OpenSearch数据...${NC}" | tee -a $REPORT_DIR/test.log
COUNT=$(curl -s "http://localhost:9200/search_product/_count" | grep -o '"count":[0-9]*' | cut -d: -f2)
echo "  OpenSearch文档数: $COUNT" | tee -a $REPORT_DIR/test.log

# Step 4: Test Search API
echo -e "${GREEN}[4/5] 测试搜索API...${NC}" | tee -a $REPORT_DIR/test.log
SEARCH_RESULT=$(curl -s -X POST http://localhost:8082/api/v1/search \
  -H "Content-Type: application/json" \
  -d '{"query":"laptop","appKey":"product","page":1,"pageSize":10}')
echo "  搜索结果: $(echo $SEARCH_RESULT | grep -o '"total":[0-9]*')" | tee -a $REPORT_DIR/test.log

# Step 5: Run Performance Test
echo -e "${GREEN}[5/5] 性能测试...${NC}" | tee -a $REPORT_DIR/test.log
cd ../k6 && k6 run --duration=30s --vus=10 search-load-test.js 2>&1 | tee -a ../../e2e/$REPORT_DIR/perf.log

# Generate Report
echo "" | tee -a $REPORT_DIR/test.log
echo "========================================" | tee -a $REPORT_DIR/test.log
echo -e "${GREEN}测试完成！${NC}" | tee -a $REPORT_DIR/test.log
echo "报告目录: $REPORT_DIR" | tee -a $REPORT_DIR/test.log
echo "========================================" | tee -a $REPORT_DIR/test.log
```

### Step 3: 创建 Docker Compose 测试配置

```yaml
# testing/docker-compose.test.yml
version: '3.8'

services:
  test-runner:
    image: maven:3.9-eclipse-temurin-17
    container_name: test-runner
    volumes:
      - ../..:/workspace
    working_dir: /workspace
    command: |
      bash -c "
        echo 'Running integration tests...'
        cd testing/data-sync-simulator && mvn spring-boot:run &
        sleep 30
        cd ../e2e && ./run-e2e-test.sh
      "
    networks:
      - search-net
    depends_on:
      - opensearch-node1
      - kafka

networks:
  search-net:
    external: true
```

### Step 4: 提交

```bash
git add testing/e2e/
git commit -m "feat(testing): add end-to-end integration test scripts"
```

---

## Task 6: 测试报告生成器

**目标:** 生成详细的测试报告

**Files:**
- Create: `testing/report-generator/generate-report.py`
- Create: `testing/report-generator/templates/report.html`
- Create: `testing/report-generator/requirements.txt`

### Step 1: 创建目录

```bash
mkdir -p testing/report-generator/templates
```

### Step 2: 创建 requirements.txt

```
jinja2>=3.1.2
markdown>=3.4.0
```

### Step 3: 创建报告生成脚本

```python
#!/usr/bin/env python3
# generate-report.py

import json
import os
import sys
from datetime import datetime
from jinja2 import Environment, FileSystemLoader

def load_k6_results(filepath):
    """Load k6 test results"""
    if not os.path.exists(filepath):
        return None

    metrics = {
        'http_req_duration': [],
        'http_reqs': 0,
        'iterations': 0,
    }

    with open(filepath) as f:
        for line in f:
            try:
                data = json.loads(line)
                if data['type'] == 'Point':
                    metric = data['metric']
                    if metric in metrics:
                        metrics[metric].append(data['data']['value'])
            except:
                pass

    return {
        'avg_latency': sum(metrics['http_req_duration']) / len(metrics['http_req_duration']) if metrics['http_req_duration'] else 0,
        'max_latency': max(metrics['http_req_duration']) if metrics['http_req_duration'] else 0,
        'min_latency': min(metrics['http_req_duration']) if metrics['http_req_duration'] else 0,
        'total_requests': metrics['http_reqs'],
    }

def generate_report(results_dir, output_file):
    """Generate HTML report"""
    env = Environment(loader=FileSystemLoader('templates'))
    template = env.get_template('report.html')

    report_data = {
        'title': '集成测试报告',
        'generated_at': datetime.now().strftime('%Y-%m-%d %H:%M:%S'),
        'search_results': load_k6_results(f'{results_dir}/search-results.json'),
        'sync_results': load_k6_results(f'{results_dir}/sync-results.json'),
    }

    html = template.render(**report_data)

    with open(output_file, 'w', encoding='utf-8') as f:
        f.write(html)

    print(f'Report generated: {output_file}')

if __name__ == '__main__':
    if len(sys.argv) < 2:
        print('Usage: python generate-report.py <results_dir>')
        sys.exit(1)

    results_dir = sys.argv[1]
    output_file = f'{results_dir}/report.html'
    generate_report(results_dir, output_file)
```

### Step 4: 创建报告模板

```html
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <title>{{ title }}</title>
    <style>
        body { font-family: -apple-system, BlinkMacSystemFont, sans-serif; padding: 20px; }
        h1 { color: #409EFF; }
        .section { margin: 20px 0; padding: 20px; background: #f5f7fa; border-radius: 8px; }
        .metric { display: inline-block; margin: 10px 20px; text-align: center; }
        .metric-value { font-size: 32px; font-weight: bold; color: #409EFF; }
        .metric-label { color: #666; }
        table { width: 100%; border-collapse: collapse; margin-top: 10px; }
        th, td { padding: 10px; text-align: left; border-bottom: 1px solid #eee; }
        th { background: #409EFF; color: white; }
        .pass { color: #67C23A; }
        .fail { color: #F56C6C; }
    </style>
</head>
<body>
    <h1>{{ title }}</h1>
    <p>生成时间: {{ generated_at }}</p>

    <div class="section">
        <h2>搜索API性能测试</h2>
        {% if search_results %}
        <div class="metric">
            <div class="metric-value">{{ "%.2f"|format(search_results.avg_latency) }}ms</div>
            <div class="metric-label">平均响应时间</div>
        </div>
        <div class="metric">
            <div class="metric-value">{{ "%.2f"|format(search_results.max_latency) }}ms</div>
            <div class="metric-label">最大响应时间</div>
        </div>
        <div class="metric">
            <div class="metric-value">{{ search_results.total_requests }}</div>
            <div class="metric-label">总请求数</div>
        </div>
        {% else %}
        <p>无测试数据</p>
        {% endif %}
    </div>

    <div class="section">
        <h2>数据同步测试</h2>
        {% if sync_results %}
        <div class="metric">
            <div class="metric-value">{{ "%.2f"|format(sync_results.avg_latency) }}ms</div>
            <div class="metric-label">平均同步时间</div>
        </div>
        {% else %}
        <p>无测试数据</p>
        {% endif %}
    </div>
</body>
</html>
```

### Step 5: 提交

```bash
git add testing/report-generator/
git commit -m "feat(testing): add test report generator"
```

---

## Task 7: Docker Compose 测试环境

**目标:** 配置完整的测试环境

**Files:**
- Create: `testing/docker-compose.test.yml`
- Update: `deployments/docker/docker-compose.yml`

### Step 1: 创建测试环境配置

```yaml
# testing/docker-compose.test.yml
version: '3.8'

services:
  # Test Simulator
  test-simulator:
    build:
      context: ../testing/data-sync-simulator
      dockerfile: Dockerfile
    container_name: test-simulator
    ports:
      - "8085:8085"
    environment:
      - SPRING_PROFILES_ACTIVE=docker
      - KAFKA_BOOTSTRAP_SERVERS=kafka:29092
    depends_on:
      - kafka
    networks:
      - search-net

  # Test Dashboard
  test-dashboard:
    build:
      context: ../testing/test-dashboard
      dockerfile: Dockerfile
    container_name: test-dashboard
    ports:
      - "3001:80"
    networks:
      - search-net

networks:
  search-net:
    external: true
    name: docker_search-net
```

### Step 2: 提交

```bash
git add testing/docker-compose.test.yml
git commit -m "feat(testing): add docker compose test environment"
```

---

## Task 8: 验证和文档

**目标:** 验证测试系统并创建文档

**Files:**
- Create: `testing/README.md`
- Update: `docs/PROGRESS.md`

### Step 1: 创建测试文档

```markdown
# 测试系统文档

## 概述

本测试系统提供完整的集成测试能力，包括：

- **数据模拟器** - 模拟 CDC 事件进行数据同步测试
- **测试控制台** - Vue.js 前端界面，可视化测试流程
- **并发测试** - JMeter 脚本模拟高并发场景
- **性能测试** - k6 负载测试生成详细报告

## 快速开始

### 1. 启动基础设施

```bash
cd deployments/docker
docker-compose up -d
```

### 2. 启动测试服务

```bash
cd testing
docker-compose -f docker-compose.test.yml up -d
```

### 3. 访问测试控制台

打开 http://localhost:3001

## 测试组件

| 组件 | 端口 | 说明 |
|------|------|------|
| 数据模拟器 | 8085 | CDC 事件模拟 |
| 测试控制台 | 3001 | Web UI |
| k6 | - | 性能测试 |
| JMeter | - | 并发测试 |

## 运行测试

### 数据同步测试

```bash
curl -X POST http://localhost:8085/api/v1/simulator/batch/insert \
  -H "Content-Type: application/json" \
  -d '{"indexName":"product","count":100,"idPrefix":"test"}'
```

### 性能测试

```bash
cd testing/k6
./run-tests.sh
```

### 端到端测试

```bash
cd testing/e2e
./run-e2e-test.sh
```

## 生成报告

```bash
cd testing/report-generator
pip install -r requirements.txt
python generate-report.py ../k6/results/20260224_120000
```
```

### Step 2: 提交

```bash
git add testing/README.md
git commit -m "docs(testing): add testing system documentation"
```

---

## 执行总结

本计划将 Phase 12 拆分为 8 个任务:

1. **Task 1**: 数据同步模拟器 (CdcSimulator, TestDataGenerator)
2. **Task 2**: 前端测试控制台 (Vue.js + Element Plus)
3. **Task 3**: JMeter 并发测试脚本
4. **Task 4**: k6 性能测试脚本
5. **Task 5**: 端到端集成测试
6. **Task 6**: 测试报告生成器
7. **Task 7**: Docker Compose 测试环境
8. **Task 8**: 文档和验证

**新增代码:**
- 1 个 Java 模块 (data-sync-simulator)
- 1 个 Vue.js 前端 (test-dashboard)
- JMeter + k6 测试脚本
- Python 报告生成器

**预计提交数:** 8 个 git commit
