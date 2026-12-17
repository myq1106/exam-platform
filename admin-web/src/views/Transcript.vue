<template>
  <div class="transcript-page">
    <div class="toolbar no-print">
      <el-button @click="$router.back()">返回</el-button>
      <el-button type="primary" @click="print">打印 / 保存为 PDF</el-button>
    </div>

    <el-card v-loading="loading" shadow="never" class="sheet">
      <div class="sheet-head">
        <div class="brand">智学评测平台</div>
        <h1 class="title">考试成绩单</h1>
        <div class="sub">Examination Transcript</div>
      </div>

      <div class="meta-grid">
        <div class="meta-item"><span class="label">学生姓名</span><span class="value">{{ detail.studentName || '-' }}</span></div>
        <div class="meta-item"><span class="label">学生账号</span><span class="value">{{ detail.studentUsername || '-' }}</span></div>
        <div class="meta-item"><span class="label">试卷名称</span><span class="value">{{ detail.paperName || '-' }}</span></div>
        <div class="meta-item"><span class="label">交卷时间</span><span class="value">{{ detail.submitTime || '-' }}</span></div>
        <div class="meta-item"><span class="label">批阅状态</span><span class="value">{{ RECORD_STATUS_MAP[detail.status] || '-' }}</span></div>
        <div class="meta-item"><span class="label">诚信记录</span>
          <span class="value">
            <template v-if="detail.autoSubmit === 1">因违规强制交卷（离开页面 {{ detail.switchCount || 0 }} 次）</template>
            <template v-else-if="(detail.switchCount || 0) > 0">离开考试页面 {{ detail.switchCount }} 次</template>
            <template v-else>正常</template>
          </span>
        </div>
      </div>

      <div class="score-board">
        <div class="score-main">
          <span class="score-num">{{ detail.totalScore ?? '-' }}</span>
          <span class="score-label">总分</span>
        </div>
        <div class="score-side">
          <div class="score-cell"><span>客观题</span><b>{{ detail.objectiveScore ?? 0 }}</b></div>
          <div class="score-cell"><span>主观题</span><b>{{ detail.subjectiveScore ?? 0 }}</b></div>
        </div>
      </div>

      <table class="q-table">
        <thead>
          <tr>
            <th style="width: 48px">序号</th>
            <th style="width: 80px">题型</th>
            <th style="width: 90px">得分 / 满分</th>
            <th style="width: 70px">判定</th>
            <th>我的答案</th>
            <th>参考答案</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(question, index) in detail.questions || []" :key="question.id">
            <td class="center">{{ index + 1 }}</td>
            <td class="center">{{ QUESTION_TYPE_MAP[question.questionType] }}</td>
            <td class="center">{{ question.score ?? '-' }} / {{ question.fullScore }}</td>
            <td class="center">
              <span v-if="question.isCorrect === 1" class="ok">正确</span>
              <span v-else-if="question.isCorrect === 0" class="bad">错误</span>
              <span v-else class="muted">-</span>
            </td>
            <td class="answer">{{ question.answer || '未作答' }}</td>
            <td class="answer muted">{{ question.standardAnswer || '待批阅后展示' }}</td>
          </tr>
          <tr v-if="!(detail.questions || []).length">
            <td colspan="6" class="center muted">暂无答题明细</td>
          </tr>
        </tbody>
      </table>

      <div class="sheet-foot">
        <span>打印时间：{{ printedAt }}</span>
        <span>本成绩单由智学评测平台自动生成，仅作学习参考</span>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getMyRecordDetail } from '@/api'
import { QUESTION_TYPE_MAP, RECORD_STATUS_MAP } from '@/utils/constants'

const route = useRoute()
const loading = ref(false)
const detail = reactive({})
const printedAt = ref('')

onMounted(load)

async function load() {
  loading.value = true
  try {
    const data = await getMyRecordDetail(route.params.recordId)
    Object.assign(detail, data)
    printedAt.value = formatNow()
  } finally {
    loading.value = false
  }
}

function formatNow() {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}`
}

function print() {
  printedAt.value = formatNow()
  window.print()
}
</script>

<style scoped>
.transcript-page { max-width: 900px; margin: 24px auto; padding: 0 16px; }
.toolbar { display: flex; gap: 10px; margin-bottom: 14px; }
.sheet { border-radius: 10px; padding: 8px 12px; }
.sheet-head { text-align: center; border-bottom: 2px solid #303133; padding-bottom: 14px; }
.brand { color: #409eff; font-size: 13px; letter-spacing: 2px; }
.title { margin: 8px 0 4px; font-size: 26px; letter-spacing: 6px; color: #303133; }
.sub { color: #909399; font-size: 12px; letter-spacing: 2px; }
.meta-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px 24px; padding: 18px 4px; font-size: 13px; }
.meta-item { display: flex; gap: 8px; }
.meta-item .label { color: #909399; min-width: 60px; }
.meta-item .value { color: #303133; font-weight: 600; }
.score-board { display: flex; align-items: center; gap: 40px; border: 1px solid #ebeef5; border-radius: 8px; padding: 16px 24px; background: #f8fafc; }
.score-main { display: flex; align-items: baseline; gap: 8px; }
.score-num { font-size: 44px; font-weight: 700; color: #f56c6c; line-height: 1; }
.score-label { color: #909399; font-size: 13px; }
.score-side { display: flex; gap: 32px; }
.score-cell { display: flex; flex-direction: column; align-items: center; color: #909399; font-size: 12px; }
.score-cell b { font-size: 20px; color: #303133; margin-top: 4px; }
.q-table { width: 100%; border-collapse: collapse; margin-top: 18px; font-size: 13px; }
.q-table th, .q-table td { border: 1px solid #dcdfe6; padding: 8px 10px; }
.q-table th { background: #f5f7fa; color: #303133; font-weight: 600; }
.q-table .center { text-align: center; }
.q-table .answer { word-break: break-word; }
.ok { color: #67c23a; font-weight: 600; }
.bad { color: #f56c6c; font-weight: 600; }
.muted { color: #909399; }
.sheet-foot { display: flex; justify-content: space-between; color: #909399; font-size: 12px; margin-top: 18px; padding-top: 12px; border-top: 1px dashed #dcdfe6; }

@media print {
  .no-print { display: none !important; }
  .transcript-page { max-width: none; }
  .sheet { border: none; box-shadow: none; padding: 0; }
  .score-board { background: #fff; }
}
</style>
