# 向量化队列 Kafka 模式配置指南

## 概述

默认情况下，data-sync 使用内存队列存储向量化任务。生产环境建议使用 Kafka 持久化队列。

## 配置步骤

### 1. 确保 Kafka 运行

```bash
# 检查 Kafka 是否运行
docker exec kafka kafka-topics --bootstrap-server localhost:29092 --list

# 应该看到以下主题：
# - data-change-events
# - vector-tasks
```

### 2. 启用 Kafka 模式

编辑 `services/data-sync/src/main/resources/application.yml`:

```yaml
vectorization:
  async:
    enabled: true
  kafka:
    enabled: true  # 改为 true
```

或者通过环境变量：

```bash
export VECTORIZATION_KAFKA_ENABLED=true
```

### 3. 重启 data-sync 服务

```bash
# Docker 环境
docker compose restart data-sync

# 本地环境
cd services/data-sync
mvn spring-boot:run -Dspring-boot.run.arguments="--vectorization.kafka.enabled=true"
```

### 4. 验证运行

查看日志确认 Kafka 消费者已启动：

```bash
docker logs data-sync --tail 50 | grep -i vectorization
```

预期输出：
```
INFO  KafkaVectorizationProducer - Kafka vectorization producer initialized: topic=vector-tasks, servers=kafka:29092
INFO  KafkaVectorizationConsumer - Vectorization consumer started: topic=vector-tasks, group=vectorization-group
```

## 水平扩展

使用 Kafka 模式时，可以运行多个 data-sync 实例：

```yaml
# docker-compose.yml
data-sync-1:
  <<: *data-sync-service
  container_name: data-sync-1

data-sync-2:
  <<: *data-sync-service
  container_name: data-sync-2
```

每个实例将自动成为消费者组的成员，Kafka 会平衡分区分配。

## 监控指标

启用 Kafka 模式后，以下 Prometheus 指标可用：

- `vectorization_tasks_processed_total` - 总处理任务数
- `vectorization_tasks_failed_total` - 失败任务数
- `vectorization_queue_size` - 当前队列大小
- `vectorization_task_duration_seconds` - 处理耗时
