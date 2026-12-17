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
        <div class="header-main">
          <div class="title">{{ $route.meta.title || '' }}</div>
          <el-input
            v-model="keyword"
            class="search"
            placeholder="全站搜索：课程 / 试卷 / 题目 / 通知"
            clearable
            @keyup.enter="doSearch"
            @clear="searchGroups = []"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
            <template #append><el-button @click="doSearch">搜索</el-button></template>
          </el-input>
        </div>
        <div class="user">
          <el-tooltip :content="isDark ? '切换到浅色模式' : '切换到深色模式'" placement="bottom">
            <el-button link class="theme-toggle" @click="toggleTheme">
              <el-icon :size="18"><Sunny v-if="isDark" /><Moon v-else /></el-icon>
            </el-button>
          </el-tooltip>
          <span class="name clickable" @click="$router.push('/profile')">{{ auth.user?.realName || auth.user?.username }}（{{ roleText }}）</span>
          <el-button link type="primary" @click="onLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>

  <el-dialog v-model="searchVisible" title="全站搜索结果" width="640px" destroy-on-close>
    <div v-loading="searching" class="search-panel">
      <el-empty v-if="!searching && !searchGroups.length" description="没有找到相关内容" :image-size="70" />
      <div v-for="group in searchGroups" :key="group.key" class="result-group">
        <div class="result-group-title">
          {{ group.label }}<span class="result-count">{{ group.items.length }}</span>
        </div>
        <div
          v-for="item in group.items"
          :key="group.key + '-' + item.id"
          class="result-item"
          @click="goResult(item)"
        >
          <div class="result-title">{{ item.title }}</div>
          <div v-if="item.subtitle" class="result-sub">{{ item.subtitle }}</div>
        </div>
      </div>
    </div>
  </el-dialog>

  <AiAssistant v-if="auth.isLogin" />
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElNotification } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { unreadCountApi, globalSearch, readNotification } from '@/api'
import AiAssistant from '@/components/AiAssistant.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const unread = ref(0)

// ---------- 黑白主题切换 ----------
const isDark = ref(document.documentElement.classList.contains('dark'))

function toggleTheme() {
  isDark.value = !isDark.value
  document.documentElement.classList.toggle('dark', isDark.value)
  localStorage.setItem('theme', isDark.value ? 'dark' : 'light')
}

// ---------- 全站搜索 ----------
const keyword = ref('')
const searchVisible = ref(false)
const searching = ref(false)
const searchGroups = ref([])

async function doSearch() {
  const kw = keyword.value.trim()
  if (!kw) return ElMessage.warning('请输入搜索关键词')
  searchVisible.value = true
  searching.value = true
  try {
    searchGroups.value = (await globalSearch(kw)) || []
  } catch (e) {
    searchGroups.value = []
  } finally {
    searching.value = false
  }
}

function goResult(item) {
  searchVisible.value = false
  if (item?.path) router.push(item.path)
}

// ---------- 消息实时推送（SSE） ----------
let eventSource = null
let reconnectTimer = null

function connectRealtime() {
  const token = localStorage.getItem('token')
  if (!token || !auth.isLogin) return
  disconnectRealtime()
  try {
    eventSource = new EventSource(`/api/notification/stream?token=${encodeURIComponent(token)}`)
  } catch (e) {
    scheduleReconnect()
    return
  }
  eventSource.addEventListener('notification', (event) => {
    let data = null
    try {
      data = JSON.parse(event.data)
    } catch (e) {
      return
    }
    showRealtimeNotification(data)
  })
  eventSource.onerror = () => {
    disconnectRealtime()
    scheduleReconnect()
  }
}

function scheduleReconnect() {
  if (reconnectTimer || !auth.isLogin) return
  reconnectTimer = setTimeout(() => {
    reconnectTimer = null
    connectRealtime()
  }, 10000)
}

function disconnectRealtime() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
}

function showRealtimeNotification(data) {
  loadUnread()
  ElNotification({
    title: data.title || '新消息',
    message: data.content || '',
    type: data.type === 2 ? 'success' : data.type === 1 ? 'warning' : 'info',
    duration: 8000,
    position: 'bottom-right',
    onClick: () => onRealtimeClick(data)
  })
}

/** 点击实时弹窗：标记已读并按通知类型跳转 */
async function onRealtimeClick(data) {
  try {
    if (data.id) await readNotification(data.id)
  } catch (e) {
    // 已读失败不阻断跳转
  }
  window.dispatchEvent(new Event('unread-changed'))
  if (String(data.title || '').includes('待批阅')) {
    router.push({ path: '/grading', query: data.bizId ? { paperId: data.bizId } : {} })
  } else if (data.type === 1) {
    router.push(auth.isStudent ? '/my-exams' : '/papers')
  } else if (data.type === 2) {
    router.push(auth.isStudent
      ? { path: '/my-grades', query: data.bizId ? { recordId: data.bizId } : {} }
      : '/papers')
  } else {
    router.push('/notifications')
  }
}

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
  connectRealtime()
})
onBeforeUnmount(() => {
  window.removeEventListener('unread-changed', loadUnread)
  disconnectRealtime()
})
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
.header { display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid var(--app-border); background: var(--app-header-bg); }
.header-main { display: flex; align-items: center; gap: 24px; flex: 1; min-width: 0; }
.header .title { font-size: 16px; font-weight: 600; white-space: nowrap; color: var(--app-text); }
.header .search { max-width: 420px; }
.search-panel { max-height: 60vh; overflow-y: auto; min-height: 80px; }
.result-group { margin-bottom: 14px; }
.result-group-title { font-weight: 600; font-size: 13px; color: var(--app-text); margin-bottom: 6px; }
.result-count { margin-left: 6px; color: var(--app-text-muted); font-weight: 400; }
.result-item { padding: 8px 10px; border-radius: 8px; cursor: pointer; transition: background 0.2s; }
.result-item:hover { background: var(--app-hover-bg); }
.result-title { font-size: 13px; color: var(--app-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.result-sub { font-size: 12px; color: var(--app-text-muted); margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.user { display: flex; align-items: center; gap: 14px; }
.user .name { color: var(--app-text-secondary); }
.user .name.clickable { cursor: pointer; }
.user .name.clickable:hover { color: #409eff; }
.theme-toggle { color: var(--app-text-secondary); }
.theme-toggle:hover { color: #409eff; }
.main { background: var(--app-bg); }
</style>
