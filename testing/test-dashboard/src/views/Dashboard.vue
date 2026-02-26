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
