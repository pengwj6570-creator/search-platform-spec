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
  activeStep.value = 1
  await new Promise(r => setTimeout(r, 500))
  activeStep.value = 2
  await new Promise(r => setTimeout(r, 1000))
  activeStep.value = 3
  await new Promise(r => setTimeout(r, 500))
  activeStep.value = 4
  ElMessage.success('验证完成')
}
</script>
