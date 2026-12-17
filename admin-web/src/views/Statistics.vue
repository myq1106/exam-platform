<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="tip">选择班级：</span>
        <el-select v-model="classId" placeholder="请选择班级" style="width: 260px" @change="load">
          <el-option v-for="c in classes" :key="c.id" :label="c.className" :value="c.id" />
        </el-select>
      </div>

      <template v-if="stats">
        <el-row :gutter="16">
          <el-col :span="6" v-for="c in cards" :key="c.label">
            <el-card shadow="hover" class="stat-card">
              <div class="num">{{ c.value }}</div>
              <div class="label">{{ c.label }}</div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="16" style="margin-top: 16px">
          <el-col :span="12">
            <el-card shadow="never">
              <template #header>分数段分布</template>
              <div ref="chartRef" class="chart"></div>
            </el-card>
          </el-col>
          <el-col :span="12">
            <el-card shadow="never">
              <template #header>
                <span>成绩排名</span>
                <span v-if="currentPaperName" class="sub"> · {{ currentPaperName }}</span>
              </template>
              <el-table
                :data="ranking"
                max-height="320"
                border
                stripe
                size="small"
                empty-text="请在下方「各试卷统计」中点击试卷查看排名"
              >
                <el-table-column prop="rank" label="名次" width="60" />
                <el-table-column prop="studentName" label="学生" width="100" />
                <el-table-column prop="totalScore" label="总分" width="80" />
                <el-table-column prop="objectiveScore" label="客观" width="80" />
                <el-table-column prop="subjectiveScore" label="主观" width="80" />
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag size="small" :type="row.status === 1 ? 'success' : 'warning'">{{ RECORD_STATUS_MAP[row.status] }}</el-tag>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>
        </el-row>

        <el-card shadow="never" style="margin-top: 16px">
          <template #header>各试卷统计</template>
          <el-table
            ref="paperTableRef"
            :data="stats.papers || []"
            border
            stripe
            highlight-current-row
            row-key="paperId"
            @current-change="onPaperChange"
          >
            <el-table-column prop="paperName" label="试卷名称" min-width="180" />
            <el-table-column prop="avgScore" label="平均分" width="90" />
            <el-table-column prop="maxScore" label="最高分" width="90" />
            <el-table-column prop="minScore" label="最低分" width="90" />
            <el-table-column prop="passRate" label="及格率" width="90" />
            <el-table-column prop="submittedCount" label="交卷数" width="90" />
            <el-table-column prop="gradedCount" label="已批阅" width="90" />
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button link type="primary" @click.stop="onPaperChange(row)">查看排名</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </template>
      <el-empty v-else description="请选择班级" />
    </el-card>

    <el-card shadow="never" style="margin-top: 16px">
      <template #header>学生学情趋势</template>
      <div class="toolbar">
        <span class="tip">学生 ID：</span>
        <el-input v-model="studentId" placeholder="请输入学生ID" clearable style="width: 140px" @keyup.enter="loadTrend" />
        <el-select v-model="trendDays" style="width: 120px">
          <el-option :value="7" label="近 7 天" />
          <el-option :value="14" label="近 14 天" />
          <el-option :value="30" label="近 30 天" />
        </el-select>
        <el-button type="primary" :loading="trendLoading" @click="loadTrend">加载</el-button>
      </div>

      <el-descriptions v-if="studentReport" :column="4" border size="small" style="margin-bottom: 12px">
        <el-descriptions-item label="学生">{{ studentReport.studentName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="账号">{{ studentReport.studentUsername || '-' }}</el-descriptions-item>
        <el-descriptions-item label="平均分">{{ studentReport.avgScore ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="及格率">{{ studentReport.passRate ?? 0 }}%</el-descriptions-item>
      </el-descriptions>

      <div v-show="trendHasData" ref="trendChartRef" class="chart"></div>
      <el-empty v-if="!trendHasData" description="请输入学生 ID 后点击加载" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { pageClasses, getClassStatistics, getPaperRanking, getStudentReport, getStudentTrend } from '@/api'
import { RECORD_STATUS_MAP } from '@/utils/constants'

const classes = ref([])
const classId = ref(null)
const stats = ref(null)
const ranking = ref([])
const currentPaperName = ref('')
const paperTableRef = ref()
const chartRef = ref()
let chart = null

const studentId = ref('')
const trendDays = ref(14)
const trendLoading = ref(false)
const trendHasData = ref(false)
const studentReport = ref(null)
const trendPoints = ref([])
const trendChartRef = ref()
let trendChart = null

const cards = computed(() => {
  if (!stats.value) return []
  return [
    { label: '学生数', value: stats.value.studentCount ?? 0 },
    { label: '试卷数', value: stats.value.paperCount ?? 0 },
    { label: '平均分', value: stats.value.avgScore ?? 0 },
    { label: '及格率', value: (stats.value.passRate ?? 0) + '%' }
  ]
})

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  const data = await pageClasses({ pageNum: 1, pageSize: 100 })
  classes.value = data.records || []
  if (classes.value.length) {
    classId.value = classes.value[0].id
    await load()
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (chart) chart.dispose()
  if (trendChart) trendChart.dispose()
})

function handleResize() {
  if (chart) chart.resize()
  if (trendChart) trendChart.resize()
}

async function load() {
  if (!classId.value) return
  stats.value = await getClassStatistics(classId.value)
  ranking.value = []
  currentPaperName.value = ''
  await nextTick()
  renderChart()
  // 默认选中第一份试卷，直接展示成绩排名
  const first = stats.value?.papers?.[0]
  if (first) paperTableRef.value?.setCurrentRow(first)
}

async function onPaperChange(row) {
  if (!row) return
  currentPaperName.value = row.paperName || ''
  ranking.value = await getPaperRanking(row.paperId)
}

function renderChart() {
  const dist = stats.value?.scoreDistribution || {}
  const keys = Object.keys(dist)
  if (!keys.length || !chartRef.value) return
  if (chart) chart.dispose()
  chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: keys },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'bar', data: keys.map((k) => dist[k]), barMaxWidth: 40, itemStyle: { color: '#67c23a' } }]
  })
}

async function loadTrend() {
  const id = Number(studentId.value)
  if (!id) return ElMessage.warning('请输入学生 ID')
  trendLoading.value = true
  try {
    const [report, trend] = await Promise.all([getStudentReport(id), getStudentTrend(id, trendDays.value)])
    studentReport.value = report
    trendPoints.value = trend || []
    trendHasData.value = trendPoints.value.length > 0
    await nextTick()
    renderTrendChart()
  } finally {
    trendLoading.value = false
  }
}

function renderTrendChart() {
  if (!trendHasData.value || !trendChartRef.value) return
  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['平均分', '作答次数'] },
    grid: { left: 50, right: 50, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: trendPoints.value.map((p) => p.date) },
    yAxis: [
      { type: 'value', name: '平均分', minInterval: 1 },
      { type: 'value', name: '作答次数', minInterval: 1 }
    ],
    series: [
      {
        name: '平均分',
        type: 'line',
        smooth: true,
        data: trendPoints.value.map((p) => Number(p.avgScore ?? 0)),
        itemStyle: { color: '#409eff' }
      },
      {
        name: '作答次数',
        type: 'bar',
        yAxisIndex: 1,
        barMaxWidth: 32,
        data: trendPoints.value.map((p) => Number(p.attemptCount ?? 0)),
        itemStyle: { color: '#67c23a' }
      }
    ]
  })
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; }
.toolbar .tip { color: #606266; }
.stat-card { text-align: center; }
.num { font-size: 26px; font-weight: 700; color: #303133; }
.label { margin-top: 6px; color: #909399; }
.chart { height: 320px; }
.sub { color: #909399; font-weight: 400; font-size: 12px; }
</style>
