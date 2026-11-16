<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="tip">选择试卷：</span>
        <el-select v-model="paperId" placeholder="请选择试卷" style="width: 280px" @change="loadRecords">
          <el-option v-for="p in papers" :key="p.id" :label="p.paperName" :value="p.id" />
        </el-select>
        <el-button @click="loadRecords">刷新</el-button>
      </div>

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
        <el-table-column prop="submitTime" label="交卷时间" width="170" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openGrade(row)">{{ row.status === 1 ? '查看' : '批阅' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="gradeVisible" :title="`批阅（${detail.studentName || ''} · ${detail.paperName || ''}）`" width="760px" destroy-on-close>
      <el-descriptions :column="3" border size="small" style="margin-bottom: 16px">
        <el-descriptions-item label="客观分">{{ detail.objectiveScore }}</el-descriptions-item>
        <el-descriptions-item label="主观分">{{ detail.subjectiveScore }}</el-descriptions-item>
        <el-descriptions-item label="总分">{{ detail.totalScore }}</el-descriptions-item>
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { pagePapers, listPaperRecords, getRecordDetail, gradeRecord } from '@/api'
import { QUESTION_TYPE_MAP, RECORD_STATUS_MAP } from '@/utils/constants'

const papers = ref([])
const paperId = ref(null)
const records = ref([])
const loading = ref(false)
const gradeVisible = ref(false)
const saving = ref(false)
const detail = reactive({})

onMounted(async () => {
  const data = await pagePapers({ pageNum: 1, pageSize: 100 })
  papers.value = data.records || []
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
