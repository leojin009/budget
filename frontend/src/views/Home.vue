<template>
  <div class="home">
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>预算编制</template>
          <p>年度/月度预算，按部门、科目填报</p>
          <el-button type="primary" @click="$router.push('/budget-plans')">进入</el-button>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>预算执行</template>
          <p>录入实际发生，自动计算执行率</p>
          <el-button type="primary" @click="$router.push('/budget-executions')">进入</el-button>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>报表分析</template>
          <p>汇总表、对比表、排行、费用结构</p>
          <el-button type="primary" @click="$router.push('/reports')">进入</el-button>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>可视化大屏</template>
          <p>预算总览、趋势图、占比图</p>
          <el-button type="primary" @click="$router.push('/dashboard')">进入</el-button>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
</script>

<style scoped>
.home { padding: 10px; }
.el-card { margin-bottom: 20px; }
</style>
