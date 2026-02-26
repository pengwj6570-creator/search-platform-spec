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
