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
