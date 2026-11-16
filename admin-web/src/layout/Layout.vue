<template>
  <el-container class="layout">
    <el-aside width="210px" class="aside">
      <div class="logo">📚 习题评测平台</div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#001529"
        text-color="#a6adb4"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataBoard /></el-icon><span>学情看板</span>
        </el-menu-item>
        <el-menu-item v-if="auth.isTeacher || auth.isAdmin" index="/questions">
          <el-icon><Files /></el-icon><span>题库管理</span>
        </el-menu-item>
        <el-menu-item v-if="auth.isTeacher" index="/papers">
          <el-icon><Document /></el-icon><span>试卷管理</span>
        </el-menu-item>
        <el-menu-item v-if="auth.isTeacher" index="/classes">
          <el-icon><School /></el-icon><span>班级管理</span>
        </el-menu-item>
        <el-menu-item v-if="auth.isTeacher" index="/grading">
          <el-icon><EditPen /></el-icon><span>阅卷批改</span>
        </el-menu-item>
        <el-menu-item v-if="auth.isTeacher" index="/statistics">
          <el-icon><TrendCharts /></el-icon><span>学情分析</span>
        </el-menu-item>
        <el-menu-item v-if="auth.isAdmin" index="/users">
          <el-icon><User /></el-icon><span>用户管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="title">{{ $route.meta.title || '' }}</div>
        <div class="user">
          <span class="name">{{ auth.user?.realName || auth.user?.username }}（{{ roleText }}）</span>
          <el-button link type="primary" @click="onLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const roleText = computed(() => {
  if (auth.isAdmin) return '管理员'
  if (auth.isTeacher) return '教师'
  if (auth.isStudent) return '学生'
  return '用户'
})

function onLogout() {
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #001529; }
.logo { height: 60px; line-height: 60px; text-align: center; color: #fff; font-weight: 600; font-size: 16px; }
.menu { border-right: none; }
.header { display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #eee; }
.header .title { font-size: 16px; font-weight: 600; }
.user { display: flex; align-items: center; gap: 12px; }
.user .name { color: #555; }
.main { background: #f5f7fa; }
</style>
