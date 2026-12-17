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
        <el-tag :type="roleTagType" size="small">{{ roleText }}</el-tag>
        <span class="role-name">{{ auth.user?.realName || auth.user?.username }}</span>
      </div>

      <el-menu
        :default-active="$route.path"
        router
        :background-color="isDark ? '#17181c' : '#ffffff'"
        :text-color="isDark ? '#b9bfcc' : '#4a5568'"
        :active-text-color="isDark ? '#9db2ff' : '#4361ee'"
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
          <div class="user-chip" @click="$router.push('/profile')">
            <span class="avatar">{{ userInitial }}</span>
            <div class="user-meta">
              <span class="name">{{ auth.user?.realName || auth.user?.username }}</span>
              <span class="role">{{ roleText }}</span>
            </div>
          </div>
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
const userInitial = computed(() => {
  const name = auth.user?.realName || auth.user?.username || 'U'
  return String(name).slice(0, 1).toUpperCase()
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
.aside {
  background: var(--app-aside-bg);
  border-right: 1px solid var(--app-aside-border);
  overflow-y: auto;
  transition: background-color 0.25s ease;
}
.aside::-webkit-scrollbar { width: 4px; }
.logo { height: 64px; display: flex; align-items: center; gap: 12px; padding: 0 20px; color: var(--app-text); }
.logo-icon { width: 38px; height: 38px; border-radius: 12px; background: var(--app-gradient); font-size: 17px;
  display: flex; align-items: center; justify-content: center; font-weight: 700;
  box-shadow: 0 8px 18px rgba(67, 97, 238, 0.45); }
.logo-title { font-size: 15px; font-weight: 700; line-height: 1.2; letter-spacing: 0.5px; color: var(--app-text); }
.logo-sub { font-size: 11px; color: var(--app-text-muted); margin-top: 2px; }
.role-line { display: flex; align-items: center; gap: 8px; margin: 0 14px 10px; padding: 8px 12px;
  border-radius: 8px; background: var(--app-bg); border: 1px solid var(--app-border); }
.role-name { color: var(--app-text-secondary); font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.menu { border-right: none; padding: 6px 10px 18px; }
.menu :deep(.el-menu-item),
.menu :deep(.el-sub-menu__title) {
  position: relative;
  height: 42px;
  line-height: 42px;
  margin: 2px 0;
  border-radius: 8px;
  transition: all 0.2s ease;
}
.menu :deep(.el-menu-item:hover),
.menu :deep(.el-sub-menu__title:hover) {
  background: var(--menu-hover-bg) !important;
  color: var(--menu-active-color) !important;
}
.menu :deep(.el-menu-item.is-active) {
  background: var(--menu-active-bg) !important;
  color: var(--menu-active-color) !important;
  font-weight: 600;
  box-shadow: none;
}
.menu :deep(.el-menu-item.is-active::before) {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 16px;
  border-radius: 0 3px 3px 0;
  background: var(--menu-active-color);
}
.menu :deep(.el-sub-menu .el-menu-item) { min-width: 0; }
.menu-badge { margin-left: 8px; }
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  border-bottom: 1px solid var(--app-border);
  background: var(--app-header-bg);
  box-shadow: 0 1px 4px rgba(20, 34, 66, 0.04);
}
.header-main { display: flex; align-items: center; gap: 22px; flex: 1; min-width: 0; }
.header .title { font-size: 17px; font-weight: 600; white-space: nowrap; color: var(--app-text); }
.header .search { max-width: 420px; }
.header .search :deep(.el-input__wrapper) {
  border-radius: 999px 0 0 999px;
  background: var(--app-bg);
  box-shadow: none;
  border: 1px solid var(--app-border);
  border-right: none;
}
.header .search :deep(.el-input-group__append) {
  border-radius: 0 999px 999px 0;
  background: var(--app-bg);
  border: 1px solid var(--app-border);
  border-left: none;
  padding: 0;
}
.header .search :deep(.el-input-group__append .el-button) { border-radius: 0 999px 999px 0; border: none; }
.search-panel { max-height: 60vh; overflow-y: auto; min-height: 80px; }
.result-group { margin-bottom: 14px; }
.result-group-title { font-weight: 600; font-size: 13px; color: var(--app-text); margin-bottom: 6px; }
.result-count { margin-left: 6px; color: var(--app-text-muted); font-weight: 400; }
.result-item { padding: 8px 10px; border-radius: 8px; cursor: pointer; transition: background 0.2s; }
.result-item:hover { background: var(--app-hover-bg); }
.result-title { font-size: 13px; color: var(--app-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.result-sub { font-size: 12px; color: var(--app-text-muted); margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.user { display: flex; align-items: center; gap: 14px; }
.user-chip { display: flex; align-items: center; gap: 10px; padding: 5px 12px 5px 6px; border-radius: 999px;
  cursor: pointer; transition: background 0.2s; }
.user-chip:hover { background: var(--app-hover-bg); }
.user-chip .avatar { width: 32px; height: 32px; border-radius: 50%; background: var(--app-gradient); color: #fff;
  display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; }
.user-meta { display: flex; flex-direction: column; line-height: 1.2; }
.user-meta .name { font-size: 13px; color: var(--app-text); }
.user-meta .role { font-size: 11px; color: var(--app-text-muted); margin-top: 2px; }
.theme-toggle { color: var(--app-text-secondary); }
.theme-toggle:hover { color: var(--el-color-primary); }
.main {
  padding: 20px 24px;
  background: var(--app-bg);
}
</style>
