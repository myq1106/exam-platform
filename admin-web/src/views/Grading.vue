<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="tip">选择试卷：</span>
        <el-select v-model="paperId" placeholder="请选择试卷" style="width: 280px" @change="loadRecords">
          <el-option v-for="p in papers" :key="p.id" :label="p.paperName" :value="p.id" />
        </el-select>
        <el-button type="warning" :disabled="!paperId" :loading="gradingAll" @click="onAutoGradePaper">整卷一键批阅</el-button>
        <el-button :disabled="!paperId" :loading="exporting" @click="onExportScores">导出 CSV</el-button>
        <el-button type="success" :disabled="!paperId" :loading="exportingExcel" @click="onExportExcel">导出 Excel</el-button>
        <el-button @click="loadRecords">刷新</el-button>
      </div>

      <el-alert
        v-if="!papers.length"
        type="info"
        :closable="false"
        show-icon
        title="暂无可批阅的试卷，请先在试卷管理中创建并发布试卷"
        style="margin-bottom: 12px"
      />

      <el-table :data="records" v-loading="loading" border stripe>
        <el-table-column prop="id" label="记录ID" width="90" />
        <el-table-column prop="studentName" label="学生" width="120" />
        <el-table-column prop="studentUsername" label="账号" width="120" />
        <el-table-column prop="objectiveScore" label="客观分" width="90" />
        <el-table-column prop="subjectiveScore" label="主观分" width="90" />
        <el-table-column prop="totalScore" label="总分" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'">{{ RECORD_STATUS_MAP[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="违规" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.autoSubmit === 1" type="danger" size="small">强制交卷</el-tag>
            <el-tag v-else-if="(row.switchCount || 0) > 0" :type="row.switchCount >= 3 ? 'danger' : 'warning'" size="small">
              切屏 {{ row.switchCount }} 次
            </el-tag>
            <span v-else class="muted">无</span>
          </template>
        </el-table-column>
        <el-table-column prop="submitTime" label="交卷时间" width="170" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openGrade(row)">{{ row.status === 1 ? '查看' : '批阅' }}</el-button>
            <el-button
              v-if="row.status !== 1"
              link
              type="warning"
              :loading="autoGradingId === row.id"
              @click="onAutoGradeRecord(row)"
            >一键批阅</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="gradeVisible" :title="`批阅（${detail.studentName || ''} · ${detail.paperName || ''}）`" width="760px" destroy-on-close>
      <el-descriptions :column="3" border size="small" style="margin-bottom: 16px">
        <el-descriptions-item label="客观分">{{ detail.objectiveScore }}</el-descriptions-item>
        <el-descriptions-item label="主观分">{{ detail.subjectiveScore }}</el-descriptions-item>
        <el-descriptions-item label="总分">{{ detail.totalScore }}</el-descriptions-item>
        <el-descriptions-item label="违规次数">
          <el-tag v-if="detail.autoSubmit === 1" type="danger" size="small">强制交卷（{{ detail.switchCount || 0 }} 次）</el-tag>
          <span v-else>{{ detail.switchCount || 0 }} 次</span>
        </el-descriptions-item>
      </el-descriptions>

      <div v-for="q in detail.questions || []" :key="q.id" class="question-item">
        <div class="q-title">
          <el-tag size="small" :type="q.isCorrect === 1 ? 'success' : q.isCorrect === 0 ? 'danger' : 'info'">
            {{ QUESTION_TYPE_MAP[q.questionType] }}
          </el-tag>
          <span class="score">满分 {{ q.fullScore }} / 得分 {{ q.score ?? '-' }}</span>
        </div>
        <div class="q-body">{{ q.title }}</div>
        <div v-if="q.questionType !== 3" class="q-answer">
          学生作答：<b>{{ q.answer }}</b>　参考答案：<span class="muted">{{ q.standardAnswer }}</span>
        </div>
        <div v-else class="q-subjective">
          <div class="q-answer">学生作答：</div>
          <div class="essay">{{ q.answer || '（未作答）' }}</div>
          <div class="q-answer">参考答案：<span class="muted">{{ q.standardAnswer }}</span></div>
          <div class="grade-row">
            <span>评分：</span>
            <el-input-number v-model="q.gradeScore" :min="0" :max="Number(q.fullScore)" :precision="1" />
            <span class="muted">/ {{ q.fullScore }}</span>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="gradeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="detail.status === 1" @click="submitGrade">提交批阅</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pagePapers,
  listPaperRecords,
  getRecordDetail,
  gradeRecord,
  autoGradeRecord,
  autoGradePaper,
  exportPaperScores,
  exportPaperScoresExcel
} from '@/api'
import { QUESTION_TYPE_MAP, RECORD_STATUS_MAP } from '@/utils/constants'

const papers = ref([])
const paperId = ref(null)
const route = useRoute()
const records = ref([])
const loading = ref(false)
const gradeVisible = ref(false)
const saving = ref(false)
const gradingAll = ref(false)
const exporting = ref(false)
const exportingExcel = ref(false)
const autoGradingId = ref(null)
const detail = reactive({})

const currentPaperName = computed(() => papers.value.find((p) => p.id === paperId.value)?.paperName || '')

onMounted(async () => {
  const data = await pagePapers({ pageNum: 1, pageSize: 100 })
  papers.value = data.records || []
  // 优先使用通知带来的 paperId，否则默认选中第一份试卷，进入页面即可看到待批阅记录
  const wanted = Number(route.query.paperId)
  const matched = papers.value.find((paper) => paper.id === wanted)
  paperId.value = matched?.id || papers.value[0]?.id || null
  if (paperId.value) await loadRecords()
})

async function loadRecords() {
  if (!paperId.value) return
  loading.value = true
  try {
    records.value = await listPaperRecords(paperId.value)
  } finally {
    loading.value = false
  }
}

async function openGrade(row) {
  const data = await getRecordDetail(row.id)
  Object.keys(detail).forEach((k) => delete detail[k])
  Object.assign(detail, data)
  detail.questions = (data.questions || []).map((q) => ({ ...q, gradeScore: q.score == null ? 0 : Number(q.score) }))
  gradeVisible.value = true
}

async function submitGrade() {
  const items = (detail.questions || [])
    .filter((q) => q.questionType === 3)
    .map((q) => ({ answerId: q.id, score: q.gradeScore }))
  if (!items.length) {
    gradeVisible.value = false
    return
  }
  saving.value = true
  try {
    await gradeRecord(detail.id, { items })
    ElMessage.success('批阅完成')
    gradeVisible.value = false
    loadRecords()
  } finally {
    saving.value = false
  }
}

async function onAutoGradePaper() {
  if (!paperId.value) return ElMessage.warning('请先选择试卷')
  await ElMessageBox.confirm('将把该试卷所有待批阅主观题按满分批阅，确定继续吗？', '提示', { type: 'warning' })
  gradingAll.value = true
  try {
    const count = await autoGradePaper(paperId.value)
    ElMessage.success(`整卷批阅完成，共处理 ${count ?? 0} 道题`)
    loadRecords()
  } finally {
    gradingAll.value = false
  }
}

async function onAutoGradeRecord(row) {
  autoGradingId.value = row.id
  try {
    const count = await autoGradeRecord(row.id)
    ElMessage.success(`一键批阅完成，共处理 ${count ?? 0} 道题`)
    loadRecords()
  } finally {
    autoGradingId.value = null
  }
}

async function onExportScores() {
  if (!paperId.value) return ElMessage.warning('请先选择试卷')
  exporting.value = true
  try {
    const csv = await exportPaperScores(paperId.value)
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `成绩_${currentPaperName.value || paperId.value}.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
  } finally {
    exporting.value = false
  }
}

async function onExportExcel() {
  if (!paperId.value) return ElMessage.warning('请先选择试卷')
  exportingExcel.value = true
  try {
    const blob = await exportPaperScoresExcel(paperId.value)
    downloadBlob(blob, `成绩_${currentPaperName.value || paperId.value}.xlsx`)
  } finally {
    exportingExcel.value = false
  }
}

function downloadBlob(blob, fileName) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; }
.toolbar .tip { color: #606266; }
.question-item { border: 1px solid #ebeef5; border-radius: 6px; padding: 12px; margin-bottom: 12px; }
.q-title { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.q-title .score { color: #909399; font-size: 13px; }
.q-body { margin-bottom: 8px; line-height: 1.6; }
.q-answer { color: #606266; font-size: 13px; }
.muted { color: #909399; }
.essay { background: #f5f7fa; padding: 8px; border-radius: 4px; margin: 6px 0; white-space: pre-wrap; }
.grade-row { display: flex; align-items: center; gap: 8px; margin-top: 8px; }
</style>
