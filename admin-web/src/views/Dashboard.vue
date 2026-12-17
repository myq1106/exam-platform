<template>
  <div class="dashboard" v-loading="loading">
    <div class="welcome">
      <div>
        <h2>{{ greeting }}，{{ auth.user?.realName || auth.user?.username }}</h2>
        <p>{{ subtitle }}</p>
      </div>
      <div class="welcome-right">
        <el-tag :type="roleTagType" effect="dark" size="large">{{ roleText }}工作台</el-tag>
        <div class="update-row">
          <span>{{ lastUpdated ? `更新于 ${lastUpdated}` : '数据加载中' }} · 每 30 秒自动刷新</span>
          <el-button link class="refresh-btn" :loading="refreshing" @click="load(true)">立即刷新</el-button>
        </div>
      </div>
    </div>

    <el-card v-if="isStudent" shadow="never" class="panel quick-panel">
      <template #header><span class="panel-title">学习快捷入口</span></template>
      <div class="quick-grid">
        <div v-for="item in quickEntries" :key="item.label" class="quick-item" @click="onQuick(item)">
          <el-icon class="quick-icon"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </div>
      </div>
    </el-card>

    <div class="cards">
      <el-card
        v-for="card in overview.cards || []"
        :key="card.label"
        shadow="hover"
        class="metric-card"
        :class="{ clickable: !!cardRoutes[card.label] }"
        @click="onCard(card)"
      >
        <div class="metric-label">{{ card.label }}</div>
        <div class="metric-value">{{ card.value }}</div>
      </el-card>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="16">
        <el-card shadow="never" class="panel">
          <template #header><span class="panel-title">近 7 天趋势</span></template>
          <div ref="chartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card shadow="never" class="panel">
          <template #header><span class="panel-title">最新通知</span></template>
          <el-empty v-if="!overview.notices?.length" description="暂无通知" :image-size="70" />
          <div v-for="notice in overview.notices || []" :key="notice.id" class="notice" @click="onNotice(notice)">
            <div class="notice-title">{{ notice.title }}</div>
            <div class="notice-content">{{ notice.content }}</div>
            <div class="notice-time">{{ formatTime(notice.createTime) }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card v-if="isStudent" shadow="never" class="panel">
      <template #header><span class="panel-title">待参加考试</span></template>
      <el-table :data="overview.upcoming || []" stripe class="clickable-table" @row-click="onUpcomingClick">
        <el-table-column prop="paperName" label="试卷" min-width="200" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">{{ PAPER_TYPE_MAP[row.paperType] || '-' }}</template>
        </el-table-column>
        <el-table-column label="考试时间" min-width="200">
          <template #default="{ row }">{{ formatTime(row.startTime) }} ~ {{ formatTime(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="limitMinutes" label="时长(分钟)" width="110" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.finished ? 'info' : 'success'">{{ row.finished ? '已完成' : '待考试' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button v-if="!row.finished" link type="primary" @click.stop="$router.push(`/exam/${row.id}`)">去考试</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-row v-if="!isStudent" :gutter="16">
      <el-col :xs="24" :md="14">
        <el-card shadow="never" class="panel">
          <template #header><span class="panel-title">最近考试记录</span></template>
          <el-empty v-if="!overview.recentRecords?.length" description="暂无考试记录" :image-size="70" />
          <el-table v-else :data="overview.recentRecords" stripe class="clickable-table" @row-click="onRecordClick">
            <el-table-column prop="paperName" label="试卷" min-width="180" show-overflow-tooltip />
            <el-table-column prop="studentName" label="学生" width="110" />
            <el-table-column prop="totalScore" label="得分" width="80" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'warning'">{{ RECORD_STATUS_MAP[row.status] }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="提交时间" width="170">
              <template #default="{ row }">{{ formatTime(row.submitTime) }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="10">
        <el-card shadow="never" class="panel">
          <template #header><span class="panel-title">班级概览</span></template>
          <el-empty v-if="!overview.classOverview?.length" description="暂无班级" :image-size="70" />
          <div
            v-for="item in overview.classOverview || []"
            :key="item.id"
            class="class-row clickable-row"
            @click="onClassClick(item)"
          >
            <div>
              <div class="class-name">{{ item.className }}</div>
              <div class="class-meta">邀请码：{{ item.inviteCode }}<span v-if="item.teacherName"> · {{ item.teacherName }}</span></div>
            </div>
            <el-tag type="info">{{ item.studentCount }} 人</el-tag>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { useAuthStore } from '@/stores/auth'
import { getDashboardOverview, dailyPractice, readNotification } from '@/api'
import { PAPER_TYPE_MAP, RECORD_STATUS_MAP } from '@/utils/constants'

const auth = useAuthStore()
const router = useRouter()
const loading = ref(false)
const refreshing = ref(false)
const overview = ref({})
const chartRef = ref(null)
const lastUpdated = ref('')
let chart = null
let autoTimer = null

const REFRESH_INTERVAL = 30000

const quickEntries = [
  { label: '学习任务', icon: 'List', path: '/my-tasks' },
  { label: '每日一练', icon: 'Calendar', action: 'daily' },
  { label: '智能推荐', icon: 'MagicStick', path: '/recommend' },
  { label: '课程学习', icon: 'VideoPlay', path: '/study' },
  { label: '知识点学习', icon: 'Reading', path: '/learning' },
  { label: '我的练习', icon: 'EditPen', path: '/my-practice' },
  { label: '学情报告', icon: 'DataAnalysis', path: '/report' },
  { label: '我的班级', icon: 'School', path: '/my-classes' },
  { label: '成长中心', icon: 'Medal', path: '/growth' },
  { label: '消息通知', icon: 'Bell', path: '/notifications' }
]

const isStudent = computed(() => overview.value.role === 'STUDENT' || (!auth.isAdmin && !auth.isTeacher && auth.isStudent))
const roleText = computed(() => overview.value.role === 'ADMIN' ? '管理员' : overview.value.role === 'TEACHER' ? '教师' : '学生')
const roleTagType = computed(() => overview.value.role === 'ADMIN' ? 'danger' : overview.value.role === 'TEACHER' ? 'warning' : 'success')
const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})
const subtitle = computed(() => {
  if (overview.value.role === 'ADMIN') return '掌握平台用户、课程与考试运行情况'
  if (overview.value.role === 'TEACHER') return '课程、试卷、作业与学情一屏掌握'
  return '继续完成考试与作业，保持学习节奏'
})

onMounted(() => {
  load()
  startAutoRefresh()
  window.addEventListener('resize', resizeChart)
  document.addEventListener('visibilitychange', onVisibilityChange)
})

onBeforeUnmount(() => {
  stopAutoRefresh()
  window.removeEventListener('resize', resizeChart)
  document.removeEventListener('visibilitychange', onVisibilityChange)
  chart?.dispose()
  chart = null
})

function resizeChart() {
  chart?.resize()
}

function startAutoRefresh() {
  stopAutoRefresh()
  autoTimer = setInterval(() => {
    // 页面隐藏时暂停刷新，回到页面时立即补一次
    if (!document.hidden) load(true)
  }, REFRESH_INTERVAL)
}

function stopAutoRefresh() {
  if (autoTimer) {
    clearInterval(autoTimer)
    autoTimer = null
  }
}

function onVisibilityChange() {
  if (!document.hidden) load(true)
}

async function load(silent = false) {
  if (silent) refreshing.value = true
  else loading.value = true
  try {
    overview.value = await getDashboardOverview()
    lastUpdated.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
    await nextTick()
    setTimeout(() => {
      renderChart()
      chart?.resize()
    }, 60)
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function renderChart() {
  if (!chartRef.value) return
  chart = chart || echarts.init(chartRef.value)
  const trend = overview.value.trend || []
  const dates = trend.map((item) => item.date?.slice(5))
  const attempts = trend.map((item) => item.attemptCount || 0)
  const scores = trend.map((item) => Number(item.avgScore || 0))
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['考试次数', '平均分'], right: 10 },
    grid: { left: 40, right: 40, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: dates },
    yAxis: [
      { type: 'value', name: '次数', minInterval: 1 },
      { type: 'value', name: '分数', max: 100 }
    ],
    series: [
      { name: '考试次数', type: 'bar', barWidth: 18, itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] }, data: attempts },
      { name: '平均分', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 7,
        itemStyle: { color: '#67c23a' }, areaStyle: { opacity: 0.12 }, data: scores }
    ]
  })
}

function formatTime(time) {
  if (!time) return '-'
  return String(time).replace('T', ' ').slice(0, 16)
}

async function onQuick(item) {
  if (item.path) return router.push(item.path)
  try {
    const detail = await dailyPractice()
    router.push(`/exam/${detail.id}?practice=1`)
  } catch (e) {
    ElMessage.warning('今日暂无可用练习题')
  }
}

// 指标卡跳转：教师/管理员点击「我的课程」「待批阅」等可直接进入对应页面
const cardRoutes = {
  '我的班级': '/classes',
  '我的学生': '/classes',
  '我的课程': '/courses',
  '我的题目': '/questions',
  '我的试卷': '/papers',
  '我的作业': '/homework',
  '待批阅': '/grading',
  '课时任务': '/courses',
  '用户总数': '/users',
  '教师人数': '/users',
  '学生人数': '/users',
  '班级总数': '/classes',
  '课程总数': '/courses',
  '题库题目': '/questions',
  '待审核题目': '/questions',
  '考试记录': '/papers',
  // 学生端
  '待完成考试': '/my-exams',
  '已完成考试': '/my-grades',
  '待交作业': '/homework',
  '错题数': '/my-practice?tab=wrong',
  '未读消息': '/notifications'
}

function onCard(card) {
  const path = cardRoutes[card.label]
  if (path) router.push(path)
}

// 底部「最近考试记录」行：学生看成绩详情，教师/管理员直接进入对应试卷的阅卷页
function onRecordClick(row) {
  if (!row) return
  if (isStudent.value) {
    router.push({ path: '/my-grades', query: row.id ? { recordId: row.id } : {} })
  } else if (row.paperId) {
    router.push({ path: '/grading', query: { paperId: row.paperId } })
  } else {
    router.push('/grading')
  }
}

// 底部「班级概览」行：学生进入我的班级，教师/管理员进入班级管理
function onClassClick() {
  router.push(isStudent.value ? '/my-classes' : '/classes')
}

// 学生「待参加考试」行
function onUpcomingClick() {
  router.push('/my-exams')
}

async function onNotice(notice) {
  if (notice.isRead !== 1) {
    try {
      await readNotification(notice.id)
      window.dispatchEvent(new Event('unread-changed'))
      notice.isRead = 1
    } catch (e) {
      // 已读失败不影响跳转
    }
  }
  router.push(noticeTarget(notice))
}

// 按通知类型决定跳转目标，与消息页保持一致
function noticeTarget(notice) {
  if (String(notice?.title || '').includes('待批阅')) {
    return { path: '/grading', query: notice.bizId ? { paperId: notice.bizId } : {} }
  }
  if (notice?.type === 1) {
    return auth.isStudent ? { path: '/my-exams' } : { path: '/papers' }
  }
  if (notice?.type === 2) {
    return auth.isStudent
      ? { path: '/my-grades', query: notice.bizId ? { recordId: notice.bizId } : {} }
      : { path: '/papers' }
  }
  return { path: '/notifications' }
}
</script>

<style scoped>
.dashboard { display: flex; flex-direction: column; gap: 16px; }
.welcome { display: flex; align-items: center; justify-content: space-between;
  background: linear-gradient(120deg, #1d3b63, #2b5876); color: #fff; border-radius: 10px; padding: 20px 24px; }
.welcome h2 { margin: 0 0 6px; font-size: 20px; }
.welcome p { margin: 0; color: #c9d8ea; font-size: 13px; }
.welcome-right { display: flex; flex-direction: column; align-items: flex-end; gap: 8px; }
.update-row { display: flex; align-items: center; gap: 10px; color: #c9d8ea; font-size: 12px; }
.refresh-btn { color: #d6e4f5; font-size: 12px; }
.cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 14px; }
.metric-card { border-radius: 10px; }
.metric-card.clickable { cursor: pointer; transition: transform 0.2s, box-shadow 0.2s; }
.metric-card.clickable:hover { transform: translateY(-2px); box-shadow: 0 8px 18px rgba(29, 59, 99, 0.12); }
.metric-label { color: #909399; font-size: 13px; }
.metric-value { font-size: 26px; font-weight: 700; margin-top: 6px; color: #1d3b63; }
.panel { border-radius: 10px; }
.quick-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(110px, 1fr)); gap: 12px; }
.quick-item { display: flex; flex-direction: column; align-items: center; gap: 8px; padding: 16px 8px; border: 1px solid #ebeef5; border-radius: 10px; cursor: pointer; transition: all 0.2s; font-size: 13px; color: #303133; }
.quick-item:hover { border-color: #409eff; color: #409eff; transform: translateY(-2px); box-shadow: 0 6px 16px rgba(64, 158, 255, 0.12); }
.quick-icon { font-size: 22px; color: var(--el-color-primary); }
.panel-title { font-weight: 600; }
.chart { height: 300px; }
.notice { padding: 10px 0; border-bottom: 1px dashed #ebeef5; cursor: pointer; }
.notice:last-child { border-bottom: none; }
.notice-title { font-weight: 600; font-size: 13px; margin-bottom: 3px; }
.notice-content { color: #606266; font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.notice-time { color: #b1b3b8; font-size: 11px; margin-top: 3px; }
.class-row { display: flex; align-items: center; justify-content: space-between; padding: 10px 0; border-bottom: 1px dashed #ebeef5; }
.class-row:last-child { border-bottom: none; }
.clickable-row { cursor: pointer; transition: background 0.2s; }
.clickable-row:hover { background: #f5f9ff; }
.clickable-table :deep(.el-table__row) { cursor: pointer; }
.class-name { font-weight: 600; font-size: 13px; }
.class-meta { color: #909399; font-size: 12px; margin-top: 2px; }
/* ---- 视觉优化（覆盖上方基础样式） ---- */
.dashboard { gap: 18px; }
.welcome { position: relative; overflow: hidden; border-radius: 16px; padding: 22px 26px;
  background: linear-gradient(120deg, #1b2c50 0%, #274d84 55%, #3a63c0 100%);
  box-shadow: 0 16px 34px rgba(23, 43, 99, 0.2); }
.welcome::before { content: ''; position: absolute; width: 280px; height: 280px; left: -100px; bottom: -180px;
  border-radius: 50%; background: radial-gradient(circle, rgba(67, 97, 238, 0.55), transparent 70%); }
.welcome::after { content: ''; position: absolute; width: 340px; height: 340px; right: -100px; top: -200px;
  border-radius: 50%; background: radial-gradient(circle, rgba(112, 72, 232, 0.55), transparent 70%); }
.welcome > * { position: relative; z-index: 1; }
.welcome h2 { font-size: 22px; letter-spacing: 0.5px; }
.welcome-right { gap: 10px; }
.metric-card { position: relative; overflow: hidden; border-radius: 14px; }
.metric-card::before { content: ''; position: absolute; left: 0; top: 0; bottom: 0; width: 4px;
  background: var(--app-gradient); opacity: 0.85; }
.metric-card.clickable:hover { transform: translateY(-3px); box-shadow: var(--app-shadow-hover); }
.metric-label { color: var(--app-text-muted); }
.metric-value { font-size: 27px; letter-spacing: 0.5px;
  background: linear-gradient(135deg, #2c4bd8, #7048e8);
  -webkit-background-clip: text; background-clip: text; color: transparent; }
:global(html.dark) .metric-value { background: none; color: var(--app-text); }
.panel { border-radius: 14px; }
.panel-title { display: flex; align-items: center; gap: 8px; }
.panel-title::before { content: ''; width: 4px; height: 15px; border-radius: 2px; background: var(--app-gradient); }
.quick-item { border-color: var(--app-border); color: var(--app-text); border-radius: 12px; }
.quick-item:hover { border-color: var(--el-color-primary); color: var(--el-color-primary);
  box-shadow: 0 10px 22px rgba(67, 97, 238, 0.16); }
.class-row:hover { background: var(--app-hover-bg); }
.notice:hover .notice-title { color: var(--el-color-primary); }
/* 贴近头歌风格的浅色欢迎横幅 */
.welcome { background: linear-gradient(120deg, #e8f0ff 0%, #f4f8ff 55%, #ecf3ff 100%);
  border: 1px solid #dbe6fb; color: var(--app-text); box-shadow: none; }
.welcome::before,
.welcome::after { display: none; }
.welcome p { color: var(--app-text-secondary); }
.update-row { color: var(--app-text-muted); }
.refresh-btn { color: var(--el-color-primary); }
:global(html.dark) .welcome { background: linear-gradient(120deg, #1b2536 0%, #1e2a3e 55%, #1c2739 100%);
  border-color: var(--app-border); color: var(--app-text); }
:global(html.dark) .welcome p,
:global(html.dark) .update-row { color: var(--app-text-secondary); }
</style>
