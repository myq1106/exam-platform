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
              <template #header>成绩排名（点击左侧试卷查看）</template>
              <el-table :data="ranking" max-height="320" border stripe size="small">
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
          <el-table :data="stats.papers || []" border stripe highlight-current-row @current-change="onPaperChange">
            <el-table-column prop="paperName" label="试卷名称" min-width="180" />
            <el-table-column prop="avgScore" label="平均分" width="90" />
            <el-table-column prop="maxScore" label="最高分" width="90" />
            <el-table-column prop="minScore" label="最低分" width="90" />
            <el-table-column prop="passRate" label="及格率" width="90" />
            <el-table-column prop="submittedCount" label="交卷数" width="90" />
            <el-table-column prop="gradedCount" label="已批阅" width="90" />
          </el-table>
        </el-card>
      </template>
      <el-empty v-else description="请选择班级" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { pageClasses, getClassStatistics, getPaperRanking } from '@/api'
import { RECORD_STATUS_MAP } from '@/utils/constants'

const classes = ref([])
const classId = ref(null)
const stats = ref(null)
const ranking = ref([])
const chartRef = ref()
let chart = null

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
  const data = await pageClasses({ pageNum: 1, pageSize: 100 })
  classes.value = data.records || []
  if (classes.value.length) {
    classId.value = classes.value[0].id
    await load()
  }
})

onBeforeUnmount(() => {
  if (chart) chart.dispose()
})

async function load() {
  if (!classId.value) return
  stats.value = await getClassStatistics(classId.value)
  ranking.value = []
  await nextTick()
  renderChart()
}

async function onPaperChange(row) {
  if (!row) return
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
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; }
.toolbar .tip { color: #606266; }
.stat-card { text-align: center; }
.num { font-size: 26px; font-weight: 700; color: #303133; }
.label { margin-top: 6px; color: #909399; }
.chart { height: 320px; }
</style>
