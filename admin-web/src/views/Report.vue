<template>
  <div class="report-page">
    <el-card shadow="never" class="hero">
      <div class="hero-main">
        <div>
          <div class="hero-title">学情报告</div>
          <p class="hero-sub">{{ report.studentName || auth.user?.realName || auth.user?.username }}，这是你近期的学习与答题表现。</p>
        </div>
        <div class="hero-actions">
          <el-radio-group v-model="days" size="small" @change="loadTrend">
            <el-radio-button :value="7">近 7 天</el-radio-button>
            <el-radio-button :value="14">近 14 天</el-radio-button>
            <el-radio-button :value="30">近 30 天</el-radio-button>
          </el-radio-group>
          <el-button type="primary" size="small" @click="startRecommend">智能推荐练习</el-button>
        </div>
      </div>
    </el-card>

    <div class="stat-grid" v-loading="loading">
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">累计交卷</div>
        <div class="stat-value">{{ report.attemptCount || 0 }}<span class="unit">次</span></div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">参与试卷</div>
        <div class="stat-value">{{ report.paperCount || 0 }}<span class="unit">份</span></div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">平均得分</div>
        <div class="stat-value">{{ report.avgScore ?? '-' }}<span class="unit">分</span></div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">及格率</div>
        <div class="stat-value">{{ report.passRate ?? 0 }}<span class="unit">%</span></div>
      </el-card>
    </div>

    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>成绩趋势</span>
          <span class="muted">按日期聚合的平均分与作答次数</span>
        </div>
      </template>
      <div v-show="trend.length" ref="trendRef" class="chart"></div>
      <el-empty v-if="!trend.length" description="暂无作答趋势数据" :image-size="70" />
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>知识点掌握度</span>
          <span class="muted">低于 60% 的知识点会被标记为薄弱项</span>
        </div>
      </template>
      <el-empty v-if="!mastery.length" description="还没有答题记录，去完成一场考试或练习吧" :image-size="70" />
      <div v-else class="mastery-list">
        <div v-for="item in mastery" :key="item.knowledgeId" class="mastery-row" :class="{ weak: item.masteryRate < 60 }">
          <div class="mastery-main">
            <div class="mastery-name">
              {{ item.knowledgeName }}
              <el-tag v-if="item.masteryRate < 60" size="small" type="danger" effect="plain">薄弱</el-tag>
              <el-tag v-else-if="item.masteryRate >= 85" size="small" type="success" effect="plain">熟练</el-tag>
            </div>
            <div class="mastery-meta">答对 {{ item.correctCount || 0 }}/{{ item.totalCount || 0 }} 题</div>
          </div>
          <el-progress
            class="mastery-bar"
            :percentage="Number(item.masteryRate) || 0"
            :stroke-width="10"
            :color="barColor(item.masteryRate)"
          />
          <el-button link type="primary" @click="startChapter(item)">章节练习</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { chapterPractice, getStudentReport, getStudentTrend, recommendPractice } from '@/api'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const loading = ref(false)
const report = ref({})
const trend = ref([])
const mastery = ref([])
const days = ref(14)
const trendRef = ref(null)
let chart = null

onMounted(async () => {
  await load()
  window.addEventListener('resize', resizeChart)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeChart)
  if (chart) chart.dispose()
})

async function load() {
  loading.value = true
  try {
    const studentId = auth.user?.id
    report.value = (await getStudentReport(studentId)) || {}
    mastery.value = [...(report.value.knowledgeMastery || [])].sort(
      (a, b) => Number(a.masteryRate) - Number(b.masteryRate)
    )
    await loadTrend()
  } finally {
    loading.value = false
  }
}

async function loadTrend() {
  const studentId = auth.user?.id
  trend.value = (await getStudentTrend(studentId, days.value).catch(() => [])) || []
  await nextTick()
  renderChart()
}

function renderChart() {
  if (!trendRef.value || !trend.value.length) return
  if (!chart) chart = echarts.init(trendRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['平均分', '作答次数'], right: 10 },
    grid: { left: 40, right: 40, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: trend.value.map((i) => i.date) },
    yAxis: [
      { type: 'value', name: '平均分', max: 100 },
      { type: 'value', name: '次数' }
    ],
    series: [
      {
        name: '平均分',
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.12 },
        data: trend.value.map((i) => i.avgScore ?? 0)
      },
      {
        name: '作答次数',
        type: 'bar',
        yAxisIndex: 1,
        barWidth: 12,
        data: trend.value.map((i) => i.attemptCount ?? 0)
      }
    ]
  })
  chart.resize()
}

function resizeChart() {
  if (chart) chart.resize()
}

function barColor(rate) {
  const value = Number(rate) || 0
  if (value < 60) return '#f56c6c'
  if (value < 85) return '#e6a23c'
  return '#67c23a'
}

async function startChapter(item) {
  const detail = await chapterPractice({ knowledgeId: item.knowledgeId, count: 5 })
  router.push(`/exam/${detail.id}?practice=1`)
}

async function startRecommend() {
  try {
    const detail = await recommendPractice()
    router.push(`/exam/${detail.id}?practice=1`)
  } catch (e) {
    ElMessage.warning('暂无推荐题目，请先完成一些练习')
  }
}
</script>

<style scoped>
.report-page { display: flex; flex-direction: column; gap: 16px; }
.hero { border: none; border-radius: 12px; background: linear-gradient(120deg, #16283f, #2b5876); color: #fff; }
.hero-main { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.hero-title { font-size: 22px; font-weight: 700; }
.hero-sub { margin: 8px 0 0; font-size: 13px; color: rgba(255, 255, 255, 0.82); }
.hero-actions { display: flex; align-items: center; gap: 12px; }
.stat-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 16px; }
.stat-card { border-radius: 10px; }
.stat-label { color: #909399; font-size: 13px; }
.stat-value { font-size: 28px; font-weight: 700; color: #303133; margin-top: 8px; }
.unit { font-size: 13px; color: #909399; margin-left: 4px; font-weight: 400; }
.card-head { display: flex; align-items: center; justify-content: space-between; }
.card-head > span:first-child { font-weight: 600; }
.muted { color: #909399; font-size: 12px; }
.chart { height: 320px; }
.mastery-list { display: flex; flex-direction: column; }
.mastery-row { display: flex; align-items: center; gap: 22px; padding: 12px 4px; border-bottom: 1px solid #f0f2f5; }
.mastery-row:last-child { border-bottom: none; }
.mastery-row.weak { background: #fef6f6; border-radius: 6px; }
.mastery-main { width: 260px; min-width: 200px; }
.mastery-name { font-size: 14px; font-weight: 600; color: #303133; display: flex; align-items: center; gap: 8px; }
.mastery-meta { color: #909399; font-size: 12px; margin-top: 4px; }
.mastery-bar { flex: 1; }
</style>
