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
        <el-table-column prop="classId" label="班级ID" width="90" />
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
        <el-table-column prop="startTime" label="开放时间" width="170" />
        <el-table-column prop="endTime" label="截止时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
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
            <el-form-item label="班级" required>
              <el-select v-model="manualForm.classId" placeholder="选择班级" style="width: 100%">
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
        <el-form-item label="班级" required>
          <el-select v-model="autoForm.classId" placeholder="选择班级" style="width: 100%">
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pagePapers, createPaper, autoGeneratePaper, publishPaper, deletePaper, pageClasses, pageQuestions, listKnowledge } from '@/api'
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

const manualForm = reactive({ paperName: '', classId: null, paperType: 1, startTime: null, endTime: null, limitMinutes: 60, allowRetake: 0 })
const autoForm = reactive({ paperName: '', classId: null, paperType: 1, knowledgeIds: [], difficulty: null, singleCount: 5, multipleCount: 2, subjectiveCount: 1, startTime: null, endTime: null, limitMinutes: 60, allowRetake: 0 })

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
  classes.value = data.records || []
}

async function loadKnowledge() {
  knowledgeList.value = await listKnowledge()
}

async function openManual() {
  selectedQuestions.value = []
  manualForm.paperName = ''
  manualForm.classId = null
  const data = await pageQuestions({ pageNum: 1, pageSize: 100 })
  questionPool.value = (data.records || []).filter((q) => q.reviewStatus === 1)
  manualVisible.value = true
}

function openAuto() {
  autoForm.paperName = ''
  autoForm.classId = null
  autoForm.knowledgeIds = []
  autoForm.difficulty = null
  autoVisible.value = true
}

function onSelectQuestions(rows) {
  selectedQuestions.value = rows
}

async function submitManual() {
  if (!manualForm.paperName) return ElMessage.warning('请输入试卷名称')
  if (!manualForm.classId) return ElMessage.warning('请选择班级')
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
  if (!autoForm.classId) return ElMessage.warning('请选择班级')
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
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.question-picker { width: 100%; }
.counts { display: flex; gap: 16px; align-items: center; }
.counts span { display: flex; align-items: center; gap: 6px; }
</style>
