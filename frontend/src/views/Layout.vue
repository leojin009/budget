<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">财务预算管理</div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#1e3a5f"
        text-color="#b0c4de"
        active-text-color="#fff"
      >
        <el-menu-item index="/home">首页</el-menu-item>
        <el-sub-menu index="base">
          <template #title>基础数据</template>
          <el-menu-item index="/departments">部门管理</el-menu-item>
          <el-menu-item index="/subjects">科目管理</el-menu-item>
          <el-menu-item index="/projects">项目管理</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/budget-plans">预算编制</el-menu-item>
        <el-menu-item index="/budget-executions">预算执行</el-menu-item>
        <el-menu-item index="/reports">报表分析</el-menu-item>
        <el-menu-item index="/dashboard">可视化大屏</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span class="title">{{ $route.meta.title || '财务预算管理系统' }}</span>
        <div class="user">
          <span>{{ userStore.user?.realName || userStore.user?.username }}</span>
          <el-button link type="primary" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view v-slot="{ Component }">
          <keep-alive>
            <component :is="Component" />
          </keep-alive>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #1e3a5f; }
.logo {
  height: 56px;
  line-height: 56px;
  text-align: center;
  color: #fff;
  font-weight: bold;
  font-size: 15px;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #eee;
  padding: 0 20px;
}
.title { font-size: 18px; color: #333; }
.user { display: flex; align-items: center; gap: 12px; }
.main { background: #f5f7fa; padding: 20px; overflow: auto; }
</style>
