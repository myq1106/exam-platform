<template>
  <div class="profile-page">
    <el-card shadow="never" class="profile-card">
      <div class="profile-main">
        <div class="avatar">{{ avatarText }}</div>
        <div class="info">
          <div class="name">
            {{ user.realName || user.username }}
            <el-tag v-for="role in user.roles || []" :key="role" size="small" effect="plain">{{ roleLabel(role) }}</el-tag>
          </div>
          <div class="meta">
            <span>账号：{{ user.username }}</span>
            <span v-if="user.phone">手机：{{ user.phone }}</span>
            <span v-if="user.email">邮箱：{{ user.email }}</span>
          </div>
        </div>
        <el-button class="logout" type="danger" plain @click="onLogout">退出登录</el-button>
      </div>
    </el-card>

    <div class="stat-grid">
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">当前积分</div>
        <div class="stat-value">{{ growth.points ?? 0 }}<span class="unit">分</span></div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">成长等级</div>
        <div class="stat-value">Lv.{{ growth.level || 1 }}</div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">连续签到</div>
        <div class="stat-value">{{ growth.streakDays ?? 0 }}<span class="unit">天</span></div>
      </el-card>
      <el-card v-if="auth.isStudent" shadow="never" class="stat-card">
        <div class="stat-label">累计学习</div>
        <div class="stat-value">{{ Math.round((duration.totalSeconds || 0) / 60) }}<span class="unit">分钟</span></div>
      </el-card>
    </div>

    <el-card shadow="never">
      <template #header><span class="card-title">快捷入口</span></template>
      <div class="quick-grid">
        <div v-for="item in visibleEntries" :key="item.path" class="quick-item" @click="$router.push(item.path)">
          <el-icon class="quick-icon"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </div>
      </div>
    </el-card>

    <el-card v-if="auth.isStudent" shadow="never">
      <template #header><span class="card-title">我的班级</span></template>
      <el-empty v-if="!classes.length" description="暂未加入班级" :image-size="60" />
      <div v-else class="class-tags">
        <el-tag v-for="item in classes" :key="item.id" effect="plain" size="large">{{ item.className }}</el-tag>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  getMyPointsApi, getStudyDuration, listMyClasses
} from '@/api'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const user = computed(() => auth.user || {})
const growth = ref({ points: 0, level: 1, streakDays: 0 })
const duration = ref({ totalSeconds: 0 })
const classes = ref([])

const avatarText = computed(() => {
  const name = user.value.realName || user.value.username || 'U'
  return name.slice(0, 1).toUpperCase()
})

const studentEntries = [
  { label: '课程学习', path: '/study', icon: 'VideoPlay', roles: ['STUDENT'] },
  { label: '知识点学习', path: '/learning', icon: 'Reading', roles: ['STUDENT'] },
  { label: '我的练习', path: '/my-practice', icon: 'EditPen', roles: ['STUDENT'] },
  { label: '智能推荐', path: '/recommend', icon: 'Compass', roles: ['STUDENT'] },
  { label: '我的考试', path: '/my-exams', icon: 'Tickets', roles: ['STUDENT'] },
  { label: '我的成绩', path: '/my-grades', icon: 'TrendCharts', roles: ['STUDENT'] },
  { label: '学情报告', path: '/report', icon: 'DataAnalysis', roles: ['STUDENT'] },
  { label: '我的班级', path: '/my-classes', icon: 'School', roles: ['STUDENT'] },
  { label: '课程中心', path: '/courses', icon: 'Notebook', roles: ['ADMIN', 'TEACHER'] },
  { label: '课程资料', path: '/materials', icon: 'FolderOpened', roles: ['ADMIN', 'TEACHER'] },
  { label: '成长中心', path: '/growth', icon: 'Medal', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
  { label: '消息通知', path: '/notifications', icon: 'Bell', roles: ['ADMIN', 'TEACHER', 'STUDENT'] }
]
const visibleEntries = computed(() => studentEntries.filter((item) => item.roles.some((role) => (user.value.roles || []).includes(role))))

onMounted(async () => {
  // 学习时长与我的班级是学生专属接口，教师/管理员不请求，避免出现 403 提示
  const [points, dur, myClasses] = await Promise.all([
    getMyPointsApi().catch(() => null),
    auth.isStudent ? getStudyDuration(7).catch(() => null) : Promise.resolve(null),
    auth.isStudent ? listMyClasses().catch(() => []) : Promise.resolve([])
  ])
  if (points) growth.value = points
  if (dur) duration.value = dur
  classes.value = myClasses || []
})

function roleLabel(role) {
  const map = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }
  return map[role] || role
}

async function onLogout() {
  await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.profile-page { display: flex; flex-direction: column; gap: 16px; }
.profile-card { border-radius: 12px; background: linear-gradient(120deg, #16283f, #2b5876); color: #fff; border: none; }
.profile-main { display: flex; align-items: center; gap: 18px; flex-wrap: wrap; }
.avatar { width: 64px; height: 64px; border-radius: 50%; background: rgba(255, 255, 255, 0.18); display: flex; align-items: center; justify-content: center; font-size: 26px; font-weight: 700; }
.info { flex: 1; }
.name { font-size: 20px; font-weight: 700; display: flex; align-items: center; gap: 8px; }
.meta { margin-top: 8px; display: flex; gap: 18px; font-size: 13px; color: rgba(255, 255, 255, 0.82); flex-wrap: wrap; }
.logout { margin-left: auto; }
.stat-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 16px; }
.stat-card { border-radius: 10px; }
.stat-label { color: #909399; font-size: 13px; }
.stat-value { font-size: 28px; font-weight: 700; color: #303133; margin-top: 8px; }
.unit { font-size: 13px; color: #909399; margin-left: 4px; font-weight: 400; }
.card-title { font-weight: 600; }
.quick-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 14px; }
.quick-item { display: flex; flex-direction: column; align-items: center; gap: 8px; padding: 18px 8px; border: 1px solid #ebeef5; border-radius: 10px; cursor: pointer; transition: all 0.2s; font-size: 13px; color: #303133; }
.quick-item:hover { border-color: #409eff; color: #409eff; transform: translateY(-2px); box-shadow: 0 6px 16px rgba(64, 158, 255, 0.12); }
.quick-icon { font-size: 22px; }
.class-tags { display: flex; flex-wrap: wrap; gap: 10px; }
</style>
