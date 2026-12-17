<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="题干关键字" clearable style="width: 200px" @keyup.enter="search" />
        <el-select v-model="query.questionType" placeholder="题型" clearable style="width: 140px">
          <el-option v-for="t in QUESTION_TYPES" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
        <el-select v-model="query.difficulty" placeholder="难度" clearable style="width: 120px">
          <el-option v-for="d in DIFFICULTIES" :key="d" :label="d + ' 星'" :value="d" />
        </el-select>
        <el-select v-model="query.reviewStatus" placeholder="审核状态" clearable style="width: 130px">
          <el-option label="待审核" :value="0" />
          <el-option label="已审核" :value="1" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <template v-if="auth.isTeacher || auth.isAdmin">
          <el-button @click="onDownloadTemplate">下载模板</el-button>
          <el-button :loading="importing" @click="triggerImport">导入题目</el-button>
          <el-button :loading="exporting" @click="onExport">导出题目</el-button>
          <el-button type="warning" @click="openAi">AI 生题</el-button>
        </template>
        <el-button v-if="auth.isTeacher" type="success" style="margin-left: auto" @click="openCreate">新增题目</el-button>
      </div>

      <el-upload
        ref="uploadRef"
        class="hidden-upload"
        :show-file-list="false"
        :http-request="onImportRequest"
        accept=".xlsx,.xls"
      />

      <div v-if="(auth.isAdmin || auth.isTeacher) && selectedRows.length" class="batch-bar">
        <span>已选 {{ selectedRows.length }} 题</span>
        <el-button type="success" size="small" @click="onBatchReview(1)">批量通过</el-button>
        <el-button type="danger" size="small" @click="onBatchReview(0)">批量驳回</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe @selection-change="onSelectionChange">
        <el-table-column v-if="auth.isAdmin || auth.isTeacher" type="selection" width="45" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="题干" min-width="220" show-overflow-tooltip />
        <el-table-column label="题型" width="90">
          <template #default="{ row }">{{ QUESTION_TYPE_MAP[row.questionType] }}</template>
        </el-table-column>
        <el-table-column label="难度" width="90">
          <template #default="{ row }">
            <el-rate :model-value="row.difficulty" disabled />
          </template>
        </el-table-column>
        <el-table-column prop="knowledgeName" label="知识点" width="120" />
        <el-table-column prop="score" label="分值" width="80" />
        <el-table-column label="审核状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.reviewStatus === 1 ? 'success' : 'warning'">{{ REVIEW_STATUS_MAP[row.reviewStatus] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <template v-if="auth.isTeacher">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button v-if="row.reviewStatus !== 1" link type="success" @click="onReview(row, 1)">通过</el-button>
              <el-button v-else link type="warning" @click="onReview(row, 0)">驳回</el-button>
              <el-button link type="danger" @click="onDelete(row)">删除</el-button>
            </template>
            <template v-if="auth.isAdmin">
              <el-button v-if="row.reviewStatus !== 1" link type="success" @click="onReview(row, 1)">通过</el-button>
              <el-button v-else link type="warning" @click="onReview(row, 0)">驳回</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="search"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑题目' : '新增题目'" width="640px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="题干" required>
          <el-input v-model="form.title" type="textarea" :rows="2" placeholder="请输入题干" />
        </el-form-item>
        <el-form-item label="题型" required>
          <el-radio-group v-model="form.questionType" :disabled="!!editingId">
            <el-radio-button v-for="t in QUESTION_TYPES" :key="t.value" :value="t.value">{{ t.label }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="难度" required>
          <el-select v-model="form.difficulty" style="width: 160px">
            <el-option v-for="d in DIFFICULTIES" :key="d" :label="d + ' 星'" :value="d" />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点" required>
          <el-select v-model="form.knowledgeId" placeholder="请选择知识点" style="width: 100%">
            <el-option v-for="k in knowledgeList" :key="k.id" :label="k.name" :value="k.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分值" required>
          <el-input-number v-model="form.score" :min="0" :precision="1" />
        </el-form-item>

        <template v-if="form.questionType !== 3">
          <el-form-item label="选项">
            <div class="options">
              <div v-for="(opt, i) in form.options" :key="i" class="option-row">
                <el-input v-model="opt.key" placeholder="字母" style="width: 70px" />
                <el-input v-model="opt.text" placeholder="选项内容" style="width: 320px" />
                <el-button link type="danger" @click="form.options.splice(i, 1)">删除</el-button>
              </div>
              <el-button link type="primary" @click="addOption">+ 添加选项</el-button>
            </div>
          </el-form-item>
          <el-form-item v-if="form.questionType === 1" label="参考答案" required>
            <el-select v-model="form.answerKey" placeholder="选择正确选项">
              <el-option v-for="opt in form.options" :key="opt.key" :label="opt.key" :value="opt.key" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="form.questionType === 2" label="参考答案" required>
            <el-checkbox-group v-model="form.answerKeys">
              <el-checkbox v-for="opt in form.options" :key="opt.key" :value="opt.key">{{ opt.key }}</el-checkbox>
            </el-checkbox-group>
          </el-form-item>
        </template>
        <el-form-item v-else label="参考解析" required>
          <el-input v-model="form.answerText" type="textarea" :rows="3" placeholder="请输入参考解析" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="aiVisible" title="AI 批量生题" width="760px" destroy-on-close>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="生成的题目将进入待审核状态，审核通过后才可用于组卷"
        style="margin-bottom: 16px"
      />
      <div class="ai-rows">
        <div v-for="(item, i) in aiForm.items" :key="i" class="ai-row">
          <el-select v-model="item.questionType" style="width: 120px">
            <el-option v-for="t in QUESTION_TYPES" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
          <el-input-number v-model="item.count" :min="1" :max="20" />
          <el-select v-model="item.knowledgeId" placeholder="知识点（不限）" clearable style="width: 180px">
            <el-option v-for="k in knowledgeList" :key="k.id" :label="k.name" :value="k.id" />
          </el-select>
          <el-select v-model="item.difficulty" placeholder="难度（不限）" clearable style="width: 130px">
            <el-option v-for="d in DIFFICULTIES" :key="d" :label="d + ' 星'" :value="d" />
          </el-select>
          <el-button link type="danger" :disabled="aiForm.items.length === 1" @click="aiForm.items.splice(i, 1)">删除</el-button>
        </div>
      </div>
      <el-button link type="primary" @click="addAiRow">+ 添加生成任务</el-button>
      <template #footer>
        <el-button @click="aiVisible = false">取消</el-button>
        <el-button type="primary" :loading="aiGenerating" @click="onAiGenerate">开始生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import {
  pageQuestions,
  createQuestion,
  updateQuestion,
  deleteQuestion,
  reviewQuestion,
  batchReviewQuestions,
  importQuestions,
  exportQuestions,
  downloadQuestionTemplate,
  aiGenerateQuestions,
  listKnowledge
} from '@/api'
import { QUESTION_TYPES, QUESTION_TYPE_MAP, DIFFICULTIES, REVIEW_STATUS_MAP } from '@/utils/constants'

const auth = useAuthStore()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', questionType: null, difficulty: null, reviewStatus: null })
const knowledgeList = ref([])

const uploadRef = ref()
const importing = ref(false)
const exporting = ref(false)
const selectedRows = ref([])

const aiVisible = ref(false)
const aiGenerating = ref(false)
const aiForm = reactive({ items: [] })

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const form = reactive({ title: '', questionType: 1, difficulty: 3, knowledgeId: null, score: 5, options: [], answerKey: '', answerKeys: [], answerText: '' })

onMounted(() => {
  load()
  loadKnowledge()
  // 教师与管理员共享审核状态，定时静默刷新，任一方审核后另一方无需手动刷新
  refreshTimer = setInterval(() => {
    if (!document.hidden && !dialogVisible.value && !aiVisible.value) load(true)
  }, 15000)
  document.addEventListener('visibilitychange', onVisibilityChange)
})

onBeforeUnmount(() => {
  clearInterval(refreshTimer)
  document.removeEventListener('visibilitychange', onVisibilityChange)
})

let refreshTimer = null

function onVisibilityChange() {
  if (!document.hidden) load(true)
}

async function load(silent = false) {
  if (!silent) loading.value = true
  try {
    const data = await pageQuestions(query)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadKnowledge() {
  knowledgeList.value = await listKnowledge()
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.questionType = null
  query.difficulty = null
  query.reviewStatus = null
  search()
}

function addOption() {
  const next = String.fromCharCode(65 + form.options.length)
  form.options.push({ key: next, text: '' })
}

function resetForm() {
  Object.assign(form, { title: '', questionType: 1, difficulty: 3, knowledgeId: null, score: 5, options: [], answerKey: '', answerKeys: [], answerText: '' })
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  resetForm()
  form.title = row.title
  form.questionType = row.questionType
  form.difficulty = row.difficulty
  form.knowledgeId = row.knowledgeId
  form.score = Number(row.score)
  if (row.options) {
    try {
      form.options = JSON.parse(row.options)
    } catch (e) {
      form.options = []
    }
  }
  if (row.questionType === 1) {
    form.answerKey = row.standardAnswer || ''
  } else if (row.questionType === 2) {
    try {
      form.answerKeys = JSON.parse(row.standardAnswer) || []
    } catch (e) {
      form.answerKeys = []
    }
  } else {
    form.answerText = row.standardAnswer || ''
  }
  dialogVisible.value = true
}

function buildPayload() {
  const payload = {
    title: form.title,
    questionType: form.questionType,
    difficulty: form.difficulty,
    knowledgeId: form.knowledgeId,
    score: form.score,
    options: form.questionType === 3 ? null : form.options.map((o) => ({ key: o.key, text: o.text })),
    standardAnswer: form.questionType === 1 ? form.answerKey : form.questionType === 2 ? form.answerKeys : form.answerText
  }
  return payload
}

async function onSave() {
  const p = buildPayload()
  if (!p.title) return ElMessage.warning('请输入题干')
  if (!p.knowledgeId) return ElMessage.warning('请选择知识点')
  if (p.questionType === 1 && !p.standardAnswer) return ElMessage.warning('请选择参考答案')
  if (p.questionType === 2 && (!Array.isArray(p.standardAnswer) || !p.standardAnswer.length)) {
    return ElMessage.warning('请选择参考答案')
  }
  if (p.questionType === 3 && !String(p.standardAnswer || '').trim()) return ElMessage.warning('请输入参考解析')

  saving.value = true
  try {
    if (editingId.value) {
      await updateQuestion({ ...p, id: editingId.value })
      ElMessage.success('修改成功，已重置为待审核')
    } else {
      await createQuestion(p)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除题目「${row.title}」吗？`, '提示', { type: 'warning' })
  await deleteQuestion(row.id)
  ElMessage.success('删除成功')
  load()
}

async function onReview(row, reviewStatus) {
  await reviewQuestion(row.id, reviewStatus)
  ElMessage.success(reviewStatus === 1 ? '已通过审核' : '已驳回')
  load()
}

function onSelectionChange(rows) {
  selectedRows.value = rows
}

async function onBatchReview(reviewStatus) {
  if (!selectedRows.value.length) return
  await batchReviewQuestions({ ids: selectedRows.value.map((r) => r.id), reviewStatus })
  ElMessage.success(reviewStatus === 1 ? '批量通过成功' : '批量驳回成功')
  selectedRows.value = []
  load()
}

function saveBlob(blob, fileName) {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

async function onDownloadTemplate() {
  const blob = await downloadQuestionTemplate()
  saveBlob(blob, '题库导入模板.xlsx')
}

async function onExport() {
  exporting.value = true
  try {
    const blob = await exportQuestions({
      keyword: query.keyword || undefined,
      questionType: query.questionType ?? undefined,
      difficulty: query.difficulty ?? undefined,
      reviewStatus: query.reviewStatus ?? undefined
    })
    saveBlob(blob, '题库导出.xlsx')
  } finally {
    exporting.value = false
  }
}

function triggerImport() {
  const input = uploadRef.value?.$el?.querySelector('input')
  if (input) input.click()
}

async function onImportRequest(option) {
  importing.value = true
  try {
    const data = await importQuestions(option.file)
    const errors = data.errors || []
    const summary = `成功 ${data.successCount ?? 0} 条，失败 ${data.failCount ?? 0} 条`
    if (errors.length) {
      await ElMessageBox.alert(errors.slice(0, 10).join('\n'), `导入完成：${summary}`, {
        type: 'warning',
        customStyle: { whiteSpace: 'pre-wrap' }
      })
    } else {
      ElMessage.success(`导入完成：${summary}`)
    }
    search()
  } finally {
    importing.value = false
  }
}

function addAiRow() {
  aiForm.items.push({ questionType: 1, count: 5, knowledgeId: null, difficulty: null })
}

function openAi() {
  aiForm.items = []
  addAiRow()
  aiVisible.value = true
}

async function onAiGenerate() {
  if (!aiForm.items.length) return ElMessage.warning('请至少配置一个生成任务')
  aiGenerating.value = true
  try {
    const count = await aiGenerateQuestions({ items: aiForm.items })
    ElMessage.success(`本次生成 ${count ?? 0} 道，已进入待审核`)
    aiVisible.value = false
    search()
  } finally {
    aiGenerating.value = false
  }
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.options { display: flex; flex-direction: column; gap: 8px; }
.option-row { display: flex; gap: 8px; align-items: center; }
.hidden-upload { display: none; }
.batch-bar { display: flex; align-items: center; gap: 10px; margin: 12px 0; color: #606266; font-size: 13px; }
.ai-rows { display: flex; flex-direction: column; gap: 10px; margin-bottom: 10px; }
.ai-row { display: flex; align-items: center; gap: 10px; }
</style>
