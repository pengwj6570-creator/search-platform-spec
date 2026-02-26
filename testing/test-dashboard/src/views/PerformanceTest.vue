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
