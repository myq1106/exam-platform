<template>
  <div class="paper-detail" v-loading="loading">
    <el-page-header class="back" @back="$router.back()">
      <template #content><span class="page-title">试卷详情</span></template>
    </el-page-header>

    <template v-if="paper">
      <el-card shadow="never" class="head-card">
        <div class="head-main">
          <div>
            <div class="name">{{ paper.paperName }}</div>
            <div class="tags">
              <el-tag size="small" :type="paper.paperType === 2 ? 'danger' : 'primary'">
                {{ paper.paperType === 2 ? '考试' : '练习' }}
              </el-tag>
              <el-tag size="small" type="info">总分 {{ paper.totalScore ?? '-' }}</el-tag>
              <el-tag size="small" type="info">限时 {{ paper.limitMinutes || 0 }} 分钟</el-tag>
              <el-tag size="small" :type="paper.allowRetake === 1 ? 'success' : 'info'">
                {{ paper.allowRetake === 1 ? `可重考 ${paper.maxAttempts || 1} 次` : '不可重考' }}
              </el-tag>
            </div>
          </div>
          <div class="start-box">
            <el-button type="primary" size="large" :disabled="paper.status !== 1" @click="start">
              开始答题
            </el-button>
            <span class="muted">交卷后客观题自动判分</span>
          </div>
        </div>
      </el-card>

      <div class="info-grid">
        <el-card shadow="never">
          <template #header><span class="card-title">考试安排</span></template>
          <div class="info-row"><span>开放时间</span><b>{{ paper.startTime || '不限' }}</b></div>
          <div class="info-row"><span>截止时间</span><b>{{ paper.endTime || '不限' }}</b></div>
          <div class="info-row"><span>题目数量</span><b>{{ (paper.questions || []).length }} 题</b></div>
          <div class="info-row"><span>发布状态</span><b>{{ paper.status === 1 ? '已发布' : '未发布' }}</b></div>
        </el-card>
        <el-card shadow="never">
          <template #header><span class="card-title">题型分布</span></template>
          <div v-if="!typeStats.length" class="muted">暂无题目</div>
          <div v-for="item in typeStats" :key="item.type" class="type-row">
            <span>{{ item.label }}</span>
            <b>{{ item.count }} 题 · {{ item.score }} 分</b>
          </div>
        </el-card>
      </div>

      <el-card shadow="never">
        <template #header><span class="card-title">答题须知</span></template>
        <ul class="rules">
          <li>开始答题后计时开始，请在限时内提交，超时将自动交卷。</li>
          <li>单选题、多选题、判断题提交后由系统自动判分。</li>
          <li>简答题需要教师批阅，成绩以最终批阅结果为准。</li>
          <li>请勿在答题过程中刷新或关闭页面，以免作答记录丢失。</li>
        </ul>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getPaperDetail } from '@/api'

const route = useRoute()
const router = useRouter()
const paper = ref(null)
const loading = ref(false)

const TYPE_LABELS = { 1: '单选题', 2: '多选题', 3: '判断题', 4: '简答题' }

const typeStats = computed(() => {
  const map = new Map()
  for (const q of paper.value?.questions || []) {
    const type = q.questionType || 1
    const current = map.get(type) || { type, label: TYPE_LABELS[type] || '其他', count: 0, score: 0 }
    current.count += 1
    current.score += Number(q.score || 0)
    map.set(type, current)
  }
  return [...map.values()].sort((a, b) => a.type - b.type)
})

onMounted(async () => {
  loading.value = true
  try {
    paper.value = await getPaperDetail(route.params.paperId)
  } finally {
    loading.value = false
  }
})

function start() {
  const practice = paper.value?.paperType === 1
  router.push({ path: `/exam/${paper.value.id}`, query: practice ? { practice: 1 } : {} })
}
</script>

<style scoped>
.paper-detail { display: flex; flex-direction: column; gap: 16px; }
.back { background: transparent; }
.page-title { font-size: 16px; font-weight: 600; }
.head-card { border-radius: 12px; background: linear-gradient(120deg, #16283f, #2b5876); color: #fff; border: none; }
.head-main { display: flex; align-items: center; justify-content: space-between; gap: 20px; flex-wrap: wrap; }
.name { font-size: 22px; font-weight: 700; }
.tags { display: flex; gap: 8px; margin-top: 12px; flex-wrap: wrap; }
.start-box { display: flex; flex-direction: column; align-items: flex-end; gap: 8px; }
.muted { color: rgba(255, 255, 255, 0.75); font-size: 12px; }
.info-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.card-title { font-weight: 600; }
.info-row { display: flex; justify-content: space-between; padding: 8px 0; color: #606266; font-size: 13px; border-bottom: 1px dashed #f0f2f5; }
.info-row:last-child { border-bottom: none; }
.type-row { display: flex; justify-content: space-between; padding: 9px 0; color: #606266; font-size: 13px; border-bottom: 1px dashed #f0f2f5; }
.type-row:last-child { border-bottom: none; }
.rules { margin: 0; padding-left: 20px; color: #606266; font-size: 13px; line-height: 2; }
</style>
