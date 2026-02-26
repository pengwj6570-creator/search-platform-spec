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
