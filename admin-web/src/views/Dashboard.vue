<template>
  <div>
    <el-row :gutter="16">
      <el-col :span="6" v-for="c in cards" :key="c.label">
        <el-card shadow="hover" class="stat-card">
          <div class="num">{{ c.value }}</div>
          <div class="label">{{ c.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>分数段分布{{ currentClassName ? '（' + currentClassName + '）' : '' }}</template>
          <div v-if="auth.isTeacher && hasData" ref="chartRef" class="chart"></div>
          <el-empty v-else description="暂无数据，请先创建班级并组织学生作答" />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>快捷入口</template>
          <div class="shortcuts">
            <el-button v-if="auth.isTeacher" type="primary" plain @click="$router.push('/papers')">智能组卷</el-button>
            <el-button v-if="auth.isTeacher" type="success" plain @click="$router.push('/grading')">阅卷批改</el-button>
            <el-button v-if="auth.isTeacher || auth.isAdmin" type="warning" plain @click="$router.push('/questions')">维护题库</el-button>
            <el-button v-if="auth.isAdmin" type="danger" plain @click="$router.push('/users')">用户管理</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { useAuthStore } from '@/stores/auth'
import { pageClasses, getClassStatistics, pageUsers, pageQuestions } from '@/api'

const auth = useAuthStore()
const cards = ref([])
const chartRef = ref()
const currentClassName = ref('')
const hasData = ref(false)
let chart = null

onMounted(async () => {
  await load()
})

onBeforeUnmount(() => {
  if (chart) chart.dispose()
})

async function load() {
  cards.value = []
  if (auth.isTeacher) {
    await loadTeacher()
  } else if (auth.isAdmin) {
    await loadAdmin()
  }
}

async function loadTeacher() {
  const classes = await pageClasses({ pageNum: 1, pageSize: 100 })
  const list = classes?.records || []
  if (!list.length) {
    cards.value = [{ label: '我的班级', value: 0 }]
    return
  }
  let stats = null
  try {
    stats = await getClassStatistics(list[0].id)
  } catch (e) {
    stats = null
  }
  currentClassName.value = list[0].className
  const totalPapers = stats?.paperCount ?? 0
  const avgScore = stats?.avgScore ?? 0
  const passRate = stats?.passRate ?? 0
  cards.value = [
    { label: '我的班级', value: list.length },
    { label: '班级试卷', value: totalPapers },
    { label: '平均分', value: avgScore },
    { label: '及格率', value: passRate + '%' }
  ]
  const dist = stats?.scoreDistribution || {}
  if (Object.keys(dist).length) {
    hasData.value = true
    await nextTick()
    renderChart(dist)
  }
}

async function loadAdmin() {
  const [users, questions] = await Promise.all([
    pageUsers({ pageNum: 1, pageSize: 1 }),
    pageQuestions({ pageNum: 1, pageSize: 1 })
  ])
  cards.value = [
    { label: '用户总数', value: users?.total ?? 0 },
    { label: '题目总数', value: questions?.total ?? 0 },
    { label: '待审核题目', value: '-' },
    { label: '系统状态', value: '正常' }
  ]
}

function renderChart(dist) {
  if (!chartRef.value) return
  if (chart) chart.dispose()
  chart = echarts.init(chartRef.value)
  const keys = Object.keys(dist)
  const values = keys.map((k) => dist[k])
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: keys },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        type: 'bar',
        data: values,
        barMaxWidth: 48,
        itemStyle: { color: '#409eff' }
      }
    ]
  })
}
</script>

<style scoped>
.stat-card { text-align: center; }
.num { font-size: 28px; font-weight: 700; color: #303133; }
.label { margin-top: 6px; color: #909399; }
.chart { height: 360px; }
.shortcuts { display: flex; flex-wrap: wrap; gap: 12px; }
</style>
