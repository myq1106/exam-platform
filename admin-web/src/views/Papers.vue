<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-button type="primary" @click="openManual">手动组卷</el-button>
        <el-button type="success" @click="openAuto">智能组卷</el-button>
        <el-button @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="paperName" label="试卷名称" min-width="180" show-overflow-tooltip />
        <el-table-column label="发布班级" min-width="200">
          <template #default="{ row }">
            <el-tag v-for="name in row.classNames || []" :key="name" size="small" effect="plain" class="class-tag">
              {{ name }}
            </el-tag>
            <span v-if="!row.classNames || !row.classNames.length" class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80">
          <template #default="{ row }">{{ PAPER_TYPE_MAP[row.paperType] }}</template>
        </el-table-column>
        <el-table-column prop="totalScore" label="总分" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ PAPER_STATUS_MAP[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="limitMinutes" label="限时(分)" width="90" />
        <el-table-column prop="maxAttempts" label="重考次数" width="90" />
        <el-table-column prop="startTime" label="开放时间" width="170" />
        <el-table-column prop="endTime" label="截止时间" width="170" />
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openPreview(row)">预览</el-button>
            <el-button link type="primary" @click="openSchedule(row)">编辑安排</el-button>
            <el-button link type="primary" @click="onCopy(row)">复制</el-button>
            <el-button v-if="row.status === 0" link type="success" @click="onPublish(row)">发布</el-button>
            <el-button v-if="row.status === 0" link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="load"
      />
    </el-card>

    <!-- 手动组卷 -->
    <el-dialog v-model="manualVisible" title="手动组卷" width="760px" destroy-on-close>
      <el-form :model="manualForm" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="试卷名称" required><el-input v-model="manualForm.paperName" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布班级" required>
              <el-select v-model="manualForm.classIds" multiple collapse-tags placeholder="可多选班级" style="width: 100%">
                <el-option v-for="c in classes" :key="c.id" :label="c.className" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试卷类型">
              <el-select v-model="manualForm.paperType" style="width: 100%">
                <el-option v-for="t in PAPER_TYPES" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="限时(分)">
              <el-input-number v-model="manualForm.limitMinutes" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开放时间">
              <el-date-picker v-model="manualForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="截止时间">
              <el-date-picker v-model="manualForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="允许重考">
              <el-switch v-model="manualForm.allowRetake" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="选题">
          <div class="question-picker">
            <el-table :data="questionPool" max-height="300" border @selection-change="onSelectQuestions">
              <el-table-column type="selection" width="45" />
              <el-table-column prop="title" label="题干" min-width="220" show-overflow-tooltip />
              <el-table-column label="题型" width="80">
                <template #default="{ row }">{{ QUESTION_TYPE_MAP[row.questionType] }}</template>
              </el-table-column>
              <el-table-column prop="knowledgeName" label="知识点" width="110" />
              <el-table-column prop="score" label="分值" width="70" />
            </el-table>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="manualVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitManual">保存（已选 {{ selectedQuestions.length }} 题）</el-button>
      </template>
    </el-dialog>

    <!-- 智能组卷 -->
    <el-dialog v-model="autoVisible" title="智能组卷" width="560px" destroy-on-close>
      <el-form :model="autoForm" label-width="100px">
        <el-form-item label="试卷名称" required><el-input v-model="autoForm.paperName" /></el-form-item>
        <el-form-item label="发布班级" required>
          <el-select v-model="autoForm.classIds" multiple collapse-tags placeholder="可多选班级" style="width: 100%">
            <el-option v-for="c in classes" :key="c.id" :label="c.className" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="试卷类型">
          <el-select v-model="autoForm.paperType" style="width: 100%">
            <el-option v-for="t in PAPER_TYPES" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="知识点">
          <el-select v-model="autoForm.knowledgeIds" multiple placeholder="不限" style="width: 100%">
            <el-option v-for="k in knowledgeList" :key="k.id" :label="k.name" :value="k.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="autoForm.difficulty" clearable placeholder="不限" style="width: 100%">
            <el-option v-for="d in DIFFICULTIES" :key="d" :label="d + ' 星'" :value="d" />
          </el-select>
        </el-form-item>
        <el-form-item label="题型数量">
          <div class="counts">
            <span>单选 <el-input-number v-model="autoForm.singleCount" :min="0" /></span>
            <span>多选 <el-input-number v-model="autoForm.multipleCount" :min="0" /></span>
            <span>简答 <el-input-number v-model="autoForm.subjectiveCount" :min="0" /></span>
          </div>
        </el-form-item>
        <el-form-item label="限时(分)">
          <el-input-number v-model="autoForm.limitMinutes" :min="1" />
        </el-form-item>
        <el-form-item label="开放时间">
          <el-date-picker v-model="autoForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="截止时间">
          <el-date-picker v-model="autoForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="允许重考">
          <el-switch v-model="autoForm.allowRetake" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="autoVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAuto">生成试卷</el-button>
      </template>
    </el-dialog>

    <!-- 试卷预览 -->
    <el-dialog v-model="previewVisible" :title="`试卷预览（${paperDetail.paperName || ''}）`" width="800px">
      <el-descriptions :column="3" border size="small" style="margin-bottom: 16px">
        <el-descriptions-item label="类型">{{ PAPER_TYPE_MAP[paperDetail.paperType] }}</el-descriptions-item>
        <el-descriptions-item label="总分">{{ paperDetail.totalScore }}</el-descriptions-item>
        <el-descriptions-item label="限时">{{ paperDetail.limitMinutes }} 分钟</el-descriptions-item>
        <el-descriptions-item label="开放时间">{{ paperDetail.startTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="截止时间">{{ paperDetail.endTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="题目数">{{ (paperDetail.questions || []).length }}</el-descriptions-item>
      </el-descriptions>

      <div v-for="(q, i) in paperDetail.questions || []" :key="q.questionId" class="question-item">
        <div class="q-title">
          <span><el-tag size="small">{{ QUESTION_TYPE_MAP[q.questionType] }}</el-tag> {{ i + 1 }}. {{ q.title }}</span>
          <span class="score">{{ q.score }} 分</span>
        </div>
        <div v-if="parseOptions(q.options).length" class="q-options">
          <div v-for="opt in parseOptions(q.options)" :key="opt.key">{{ opt.key }}. {{ opt.text }}</div>
        </div>
        <div class="q-answer">参考答案：<span class="muted">{{ q.standardAnswer || '（无）' }}</span></div>
      </div>
      <el-empty v-if="!(paperDetail.questions || []).length" description="该试卷暂无题目" />
    </el-dialog>

    <!-- 编辑考试安排 -->
    <el-dialog v-model="scheduleVisible" title="编辑考试安排" width="620px" destroy-on-close>
      <el-form :model="scheduleForm" label-width="110px">
        <el-form-item label="试卷名称" required><el-input v-model="scheduleForm.paperName" /></el-form-item>
        <el-form-item label="发布班级" required>
          <el-select v-model="scheduleForm.classIds" multiple collapse-tags placeholder="可多选班级" style="width: 100%">
            <el-option v-for="c in classes" :key="c.id" :label="c.className" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="试卷类型">
          <el-select v-model="scheduleForm.paperType" style="width: 100%">
            <el-option v-for="t in PAPER_TYPES" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="开放时间">
          <el-date-picker v-model="scheduleForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="截止时间">
          <el-date-picker v-model="scheduleForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="限时(分)">
          <el-input-number v-model="scheduleForm.limitMinutes" :min="1" />
        </el-form-item>
        <el-form-item label="允许重考">
          <el-switch v-model="scheduleForm.allowRetake" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="重考次数">
          <el-input-number v-model="scheduleForm.maxAttempts" :min="1" :max="99" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scheduleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSchedule">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pagePapers,
  createPaper,
  autoGeneratePaper,
  publishPaper,
  deletePaper,
  copyPaper,
  updatePaper,
  getPaperDetail,
  pageClasses,
  pageQuestions,
  listKnowledge
} from '@/api'
import { PAPER_TYPES, PAPER_TYPE_MAP, PAPER_STATUS_MAP, QUESTION_TYPE_MAP, DIFFICULTIES } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const classes = ref([])
const knowledgeList = ref([])
const questionPool = ref([])
const selectedQuestions = ref([])
const saving = ref(false)

const manualVisible = ref(false)
const autoVisible = ref(false)
const previewVisible = ref(false)
const scheduleVisible = ref(false)
const paperDetail = reactive({})
const scheduleForm = reactive({ id: null, paperName: '', classIds: [], paperType: 1, startTime: null, endTime: null, limitMinutes: 60, allowRetake: 0, maxAttempts: 1 })

const manualForm = reactive({ paperName: '', classIds: [], paperType: 1, startTime: null, endTime: null, limitMinutes: 60, allowRetake: 0 })
const autoForm = reactive({ paperName: '', classIds: [], paperType: 1, knowledgeIds: [], difficulty: null, singleCount: 5, multipleCount: 2, subjectiveCount: 1, startTime: null, endTime: null, limitMinutes: 60, allowRetake: 0 })

onMounted(async () => {
  await Promise.all([load(), loadClasses(), loadKnowledge()])
})

async function load() {
  loading.value = true
  try {
    const data = await pagePapers({ pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadClasses() {
  const data = await pageClasses({ pageNum: 1, pageSize: 100 })
  classes.value = (data.records || []).filter((item) => item.status === 1)
}

async function loadKnowledge() {
  knowledgeList.value = await listKnowledge()
}

async function openManual() {
  selectedQuestions.value = []
  manualForm.paperName = ''
  manualForm.classIds = []
  const data = await pageQuestions({ pageNum: 1, pageSize: 100 })
  questionPool.value = (data.records || []).filter((q) => q.reviewStatus === 1)
  manualVisible.value = true
}

function openAuto() {
  autoForm.paperName = ''
  autoForm.classIds = []
  autoForm.knowledgeIds = []
  autoForm.difficulty = null
  autoVisible.value = true
}

function onSelectQuestions(rows) {
  selectedQuestions.value = rows
}

async function submitManual() {
  if (!manualForm.paperName) return ElMessage.warning('请输入试卷名称')
  if (!manualForm.classIds.length) return ElMessage.warning('请选择发布班级')
  if (!selectedQuestions.value.length) return ElMessage.warning('请至少选择一道题目')
  saving.value = true
  try {
    await createPaper({
      ...manualForm,
      questions: selectedQuestions.value.map((q) => ({ questionId: q.id, score: Number(q.score) }))
    })
    ElMessage.success('组卷成功')
    manualVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function submitAuto() {
  if (!autoForm.paperName) return ElMessage.warning('请输入试卷名称')
  if (!autoForm.classIds.length) return ElMessage.warning('请选择发布班级')
  saving.value = true
  try {
    await autoGeneratePaper(autoForm)
    ElMessage.success('智能组卷成功')
    autoVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onPublish(row) {
  await publishPaper(row.id)
  ElMessage.success('发布成功')
  load()
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除试卷「${row.paperName}」吗？`, '提示', { type: 'warning' })
  await deletePaper(row.id)
  ElMessage.success('删除成功')
  load()
}

function parseOptions(options) {
  if (!options) return []
  try {
    const parsed = JSON.parse(options)
    return Array.isArray(parsed) ? parsed : []
  } catch (e) {
    return []
  }
}

async function openPreview(row) {
  const data = await getPaperDetail(row.id)
  Object.keys(paperDetail).forEach((k) => delete paperDetail[k])
  Object.assign(paperDetail, data)
  previewVisible.value = true
}

function openSchedule(row) {
  Object.assign(scheduleForm, {
    id: row.id,
    paperName: row.paperName,
    classIds: row.classIds || [],
    paperType: row.paperType,
    startTime: row.startTime,
    endTime: row.endTime,
    limitMinutes: row.limitMinutes,
    allowRetake: row.allowRetake,
    maxAttempts: row.maxAttempts || 1
  })
  scheduleVisible.value = true
}

async function submitSchedule() {
  if (!scheduleForm.paperName) return ElMessage.warning('请输入试卷名称')
  if (!scheduleForm.classIds.length) return ElMessage.warning('请选择发布班级')
  saving.value = true
  try {
    await updatePaper({ ...scheduleForm })
    ElMessage.success('考试安排已更新')
    scheduleVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onCopy(row) {
  await copyPaper(row.id)
  ElMessage.success('已生成副本')
  load()
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.question-picker { width: 100%; }
.counts { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; width: 100%; }
.counts span { display: flex; align-items: center; gap: 6px; white-space: nowrap; }
.counts :deep(.el-input-number) { width: 100%; min-width: 0; }
.question-item { border: 1px solid #ebeef5; border-radius: 6px; padding: 12px; margin-bottom: 12px; }
.q-title { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin-bottom: 8px; }
.q-title .score { color: #909399; font-size: 13px; white-space: nowrap; }
.q-options { color: #606266; font-size: 13px; line-height: 1.8; }
.q-answer { color: #606266; font-size: 13px; margin-top: 6px; }
.muted { color: #909399; }
.class-tag { margin-right: 4px; }
</style>
