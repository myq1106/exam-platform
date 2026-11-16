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
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button v-if="auth.isTeacher" type="success" style="margin-left: auto" @click="openCreate">新增题目</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { pageQuestions, createQuestion, updateQuestion, deleteQuestion, reviewQuestion, listKnowledge } from '@/api'
import { QUESTION_TYPES, QUESTION_TYPE_MAP, DIFFICULTIES, REVIEW_STATUS_MAP } from '@/utils/constants'

const auth = useAuthStore()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', questionType: null, difficulty: null })
const knowledgeList = ref([])

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const form = reactive({ title: '', questionType: 1, difficulty: 3, knowledgeId: null, score: 5, options: [], answerKey: '', answerKeys: [], answerText: '' })

onMounted(() => {
  load()
  loadKnowledge()
})

async function load() {
  loading.value = true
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
  if (p.questionType === 1 && !p.answerKey) return ElMessage.warning('请选择参考答案')
  if (p.questionType === 2 && (!p.answerKeys || !p.answerKeys.length)) return ElMessage.warning('请选择参考答案')
  if (p.questionType === 3 && !p.answerText) return ElMessage.warning('请输入参考解析')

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
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.options { display: flex; flex-direction: column; gap: 8px; }
.option-row { display: flex; gap: 8px; align-items: center; }
</style>
