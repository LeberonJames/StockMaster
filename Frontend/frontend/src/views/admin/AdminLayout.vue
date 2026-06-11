<template>
  <el-container class="admin-shell">
    <el-aside class="admin-aside" width="220px">
      <div class="brand">
        <div class="brand-title">后台管理</div>
        <div class="brand-subtitle">{{ adminName }}</div>
      </div>

      <el-menu
        :default-active="activeMenu"
        router
        class="admin-menu"
        background-color="#102033"
        text-color="#d9e2ec"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataBoard /></el-icon>
          <span>管理员首页</span>
        </el-menu-item>
        <el-menu-item index="/admin/backtests">
          <el-icon><TrendCharts /></el-icon>
          <span>回测统计管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/data">
          <el-icon><FolderOpened /></el-icon>
          <span>数据文件管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/forum">
          <el-icon><ChatDotRound /></el-icon>
          <span>讨论区管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="header-left">
          <el-icon><Management /></el-icon>
          <span>量化交易策略研究平台</span>
        </div>
        <div class="header-actions">
          <el-button :icon="House" @click="goClient">用户端</el-button>
          <el-button :icon="SwitchButton" type="danger" plain @click="logout">退出</el-button>
        </div>
      </el-header>

      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ChatDotRound,
  DataBoard,
  FolderOpened,
  House,
  Management,
  SwitchButton,
  TrendCharts,
  User,
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const adminName = computed(() => sessionStorage.getItem('user_name') || sessionStorage.getItem('user_id') || 'ADMIN')

const activeMenu = computed(() => {
  if (route.path.startsWith('/admin/backtests')) return '/admin/backtests'
  if (route.path.startsWith('/admin/data')) return '/admin/data'
  if (route.path.startsWith('/admin/forum')) return '/admin/forum'
  if (route.path.startsWith('/admin/users')) return '/admin/users'
  return '/admin/dashboard'
})

const goClient = () => {
  router.push('/my_strategy')
}

const logout = () => {
  sessionStorage.clear()
  router.push('/login')
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
  background: #f5f7fb;
}

.admin-aside {
  background: #102033;
  color: #d9e2ec;
}

.brand {
  height: 72px;
  padding: 16px 18px;
  box-sizing: border-box;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-title {
  font-size: 18px;
  font-weight: 600;
  color: #ffffff;
}

.brand-subtitle {
  margin-top: 6px;
  font-size: 12px;
  color: #9fb3c8;
}

.admin-menu {
  border-right: none;
}

.admin-header {
  height: 64px;
  padding: 0 24px;
  background: #ffffff;
  border-bottom: 1px solid #e6eaf0;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-left,
.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-left {
  color: #1f2d3d;
  font-size: 16px;
  font-weight: 600;
}

.admin-main {
  padding: 20px;
}

@media screen and (max-width: 900px) {
  .admin-shell {
    display: block;
  }

  .admin-aside {
    width: 100% !important;
  }

  .admin-header {
    padding: 0 12px;
  }

  .admin-main {
    padding: 12px;
  }
}
</style>
