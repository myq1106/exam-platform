<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <span class="logo-icon">智</span>
        <div>
          <div class="logo-title">智学评测平台</div>
          <div class="logo-sub">统一工作台</div>
        </div>
      </div>

      <div class="role-line">
        <el-tag :type="roleTagType" effect="dark" size="small">{{ roleText }}</el-tag>
        <span class="role-name">{{ auth.user?.realName || auth.user?.username }}</span>
      </div>

      <el-menu
        :default-active="$route.path"
        router
        background-color="#0f1c2e"
        text-color="#a6adb4"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataBoard /></el-icon><span>工作台</span>
        </el-menu-item>

        <el-menu-item index="/courses">
          <el-icon><Notebook /></el-icon><span>课程中心</span>
        </el-menu-item>

        <el-menu-item index="/materials">
          <el-icon><FolderOpened /></el-icon><span>课程资料</span>
        </el-menu-item>

        <el-sub-menu v-if="auth.isTeacher || auth.isAdmin" index="teach">
          <template #title><el-icon><Reading /></el-icon><span>教学管理</span></template>
          <el-menu-item index="/questions"><el-icon><Files /></el-icon><span>题库管理</span></el-menu-item>
          <el-menu-item index="/knowledge"><el-icon><Collection /></el-icon><span>知识点管理</span></el-menu-item>
          <el-menu-item index="/papers"><el-icon><Document /></el-icon><span>试卷管理</span></el-menu-item>
          <el-menu-item index="/classes"><el-icon><School /></el-icon><span>班级管理</span></el-menu-item>
          <el-menu-item index="/grading"><el-icon><EditPen /></el-icon><span>阅卷批改</span></el-menu-item>
          <el-menu-item index="/statistics"><el-icon><TrendCharts /></el-icon><span>学情分析</span></el-menu-item>
        </el-sub-menu>

        <el-sub-menu v-if="auth.isStudent" index="study">
          <template #title><el-icon><Trophy /></el-icon><span>学习中心</span></template>
          <el-menu-item index="/my-tasks"><el-icon><List /></el-icon><span>学习任务</span></el-menu-item>
          <el-menu-item index="/study"><el-icon><VideoPlay /></el-icon><span>课程学习</span></el-menu-item>
          <el-menu-item index="/learning"><el-icon><Reading /></el-icon><span>知识点学习</span></el-menu-item>
          <el-menu-item index="/my-practice"><el-icon><MagicStick /></el-icon><span>我的练习</span></el-menu-item>
          <el-menu-item index="/recommend"><el-icon><Compass /></el-icon><span>智能推荐</span></el-menu-item>
          <el-menu-item index="/my-exams"><el-icon><Tickets /></el-icon><span>我的考试</span></el-menu-item>
          <el-menu-item index="/my-grades"><el-icon><Medal /></el-icon><span>我的成绩</span></el-menu-item>
          <el-menu-item index="/report"><el-icon><DataAnalysis /></el-icon><span>学情报告</span></el-menu-item>
          <el-menu-item index="/my-classes"><el-icon><School /></el-icon><span>我的班级</span></el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/homework">
          <el-icon><Edit /></el-icon><span>作业中心</span>
        </el-menu-item>

        <el-menu-item index="/growth">
          <el-icon><Star /></el-icon><span>成长中心</span>
        </el-menu-item>

        <el-menu-item index="/profile">
          <el-icon><UserFilled /></el-icon><span>个人中心</span>
        </el-menu-item>

        <el-menu-item index="/discussions">
          <el-icon><ChatDotRound /></el-icon><span>答疑讨论</span>
        </el-menu-item>

        <el-menu-item index="/notifications">
          <el-icon><Bell /></el-icon><span>消息通知</span>
          <el-badge v-if="unread > 0" :value="unread" :max="99" class="menu-badge" />
        </el-menu-item>

        <el-sub-menu v-if="auth.isAdmin" index="system">
          <template #title><el-icon><Setting /></el-icon><span>系统管理</span></template>
          <el-menu-item index="/users"><el-icon><User /></el-icon><span>用户管理</span></el-menu-item>
          <el-menu-item index="/roles"><el-icon><Lock /></el-icon><span>角色权限</span></el-menu-item>
          <el-menu-item index="/operation-logs"><el-icon><Tickets /></el-icon><span>操作日志</span></el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="title">{{ $route.meta.title || '' }}</div>
        <div class="user">
          <span class="name clickable" @click="$router.push('/profile')">{{ auth.user?.realName || auth.user?.username }}（{{ roleText }}）</span>
          <el-button link type="primary" @click="onLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
  <AiAssistant v-if="auth.isLogin" />
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { unreadCountApi } from '@/api'
import AiAssistant from '@/components/AiAssistant.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const unread = ref(0)

const roleText = computed(() => {
  if (auth.isAdmin) return '管理员'
  if (auth.isTeacher) return '教师'
  if (auth.isStudent) return '学生'
  return '用户'
})
const roleTagType = computed(() => {
  if (auth.isAdmin) return 'danger'
  if (auth.isTeacher) return 'warning'
  return 'success'
})

onMounted(() => {
  loadUnread()
  // 消息页标记已读后立即刷新侧边栏红点，无需切换路由
  window.addEventListener('unread-changed', loadUnread)
})
onBeforeUnmount(() => window.removeEventListener('unread-changed', loadUnread))
watch(() => route.path, loadUnread)

async function loadUnread() {
  if (!auth.isLogin) return
  try {
    unread.value = (await unreadCountApi()) || 0
  } catch (e) {
    unread.value = 0
  }
}

function onLogout() {
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #0f1c2e; overflow-y: auto; }
.logo { height: 64px; display: flex; align-items: center; gap: 10px; padding: 0 18px; color: #fff; }
.logo-icon { width: 34px; height: 34px; border-radius: 8px; background: linear-gradient(135deg, #409eff, #7c4dff);
  display: flex; align-items: center; justify-content: center; font-weight: 700; }
.logo-title { font-size: 15px; font-weight: 600; line-height: 1.2; }
.logo-sub { font-size: 11px; color: #7f8fa4; }
.role-line { display: flex; align-items: center; gap: 8px; padding: 0 18px 12px; }
.role-name { color: #cdd6e0; font-size: 12px; }
.menu { border-right: none; }
.menu-badge { margin-left: 8px; }
.header { display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #eee; background: #fff; }
.header .title { font-size: 16px; font-weight: 600; }
.user { display: flex; align-items: center; gap: 14px; }
.user .name { color: #555; }
.user .name.clickable { cursor: pointer; }
.user .name.clickable:hover { color: #409eff; }
.main { background: #f5f7fa; }
</style>
