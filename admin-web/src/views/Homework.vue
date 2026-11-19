<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="按作业标题搜索" clearable style="width: 220px" @keyup.enter="search" />
        <el-select v-model="status" placeholder="状态" clearable style="width: 130px" @change="search">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已截止" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button v-if="canManage" type="success" style="margin-left: auto" @click="openEdit()">布置作业</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="title" label="作业标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="className" label="班级" width="130" />
        <el-table-column v-if="canManage" prop="teacherName" label="教师" width="100" />
        <el-table-column label="截止时间" width="170">
          <template #default="{ row }">{{ formatTime(row.deadline) }}</template>
        </el-table-column>
        <el-table-column prop="totalScore" label="满分" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row)">{{ statusText(row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="canManage" label="提交情况" width="110">
          <template #default="{ row }">{{ row.submissionCount || 0 }}/{{ row.studentCount || 0 }}</template>
        </el-table-column>
        <el-table-column v-else label="我的状态" width="120">
          <template #default="{ row }">
            <el-tag v-if="!row.mySubmission" type="warning">未提交</el-tag>
            <el-tag v-else-if="row.mySubmission.status === 1" type="success">
              {{ row.mySubmission.score }} 分
            </el-tag>
            <el-tag v-else type="info">待批改</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="canManage">
              <el-button link type="primary" @click="openSubmissions(row)">提交明细</el-button>
              <el-button v-if="row.status === 0" link type="success" @click="onPublish(row)">发布</el-button>
              <el-button link @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="onDelete(row)">删除</el-button>
            </template>
            <template v-else>
              <el-button v-if="row.status === 1" link type="primary" @click="openSubmit(row)">
                {{ row.mySubmission ? '修改提交' : '提交作业' }}
              </el-button>
              <el-button link @click="viewDetail(row)">查看要求</el-button>
            </template>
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
        @size-change="search"
      />
    </el-card>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑作业' : '布置作业'" width="560px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="班级" required>
          <el-select v-model="form.classId" placeholder="选择班级" style="width: 100%">
            <el-option v-for="item in classes" :key="item.id" :label="item.className" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="作业要求" required>
          <el-input v-model="form.content" type="textarea" :rows="5" />
        </el-form-item>
        <el-form-item label="截止时间">
          <el-date-picker v-model="form.deadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择截止时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="满分"><el-input-number v-model="form.totalScore" :min="1" :max="200" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="0">保存草稿</el-radio>
            <el-radio :value="1">立即发布</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="submitVisible" :title="submitTarget?.title" width="520px" destroy-on-close>
      <div class="requirement">{{ submitTarget?.content }}</div>
      <el-input v-model="submitForm.content" type="textarea" :rows="6" placeholder="填写你的作业内容" />
      <div class="upload-line">
        <el-upload :show-file-list="false" :http-request="onUpload" accept=".doc,.docx,.pdf,.png,.jpg,.zip">
          <el-button size="small">上传附件</el-button>
        </el-upload>
        <span v-if="submitForm.attachmentUrl" class="file-name">已上传：{{ submitForm.attachmentName || '附件' }}</span>
      </div>
      <template #footer>
        <el-button @click="submitVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="onSubmit">提交作业</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" :title="detailTarget?.title" width="520px">
      <p class="requirement">{{ detailTarget?.content }}</p>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="满分">{{ detailTarget?.totalScore }}</el-descriptions-item>
        <el-descriptions-item label="截止">{{ formatTime(detailTarget?.deadline) }}</el-descriptions-item>
        <el-descriptions-item label="得分">{{ detailTarget?.mySubmission?.score ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="评语">{{ detailTarget?.mySubmission?.comment || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="submissionsVisible" title="作业提交明细" width="820px" destroy-on-close>
      <el-table :data="submissions" border stripe>
        <el-table-column prop="username" label="账号" width="120" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column prop="content" label="提交内容" min-width="180" show-overflow-tooltip />
        <el-table-column label="附件" width="90">
          <template #default="{ row }">
            <a v-if="row.attachmentUrl" :href="row.attachmentUrl" target="_blank">下载</a>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="得分" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'">{{ row.status === 1 ? '已批改' : '待批改' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status === 1 && false" @click="openGrade(row)">批改</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="gradeVisible" title="批改作业" width="420px" destroy-on-close>
      <el-form :model="gradeForm" label-width="70px">
        <el-form-item label="得分"><el-input-number v-model="gradeForm.score" :min="0" :max="gradeTarget?.totalScore || 100" /></el-form-item>
        <el-form-item label="评语"><el-input v-model="gradeForm.comment" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="gradeVisible = false">取消</el-button>
        <el-button type="primary" @click="onGrade">保存批改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import {
  pageHomeworks, saveHomework, publishHomework, deleteHomework, submitHomework,
  listHomeworkSubmissions, gradeHomeworkSubmission, pageClasses, uploadFile
} from '@/api'

const auth = useAuthStore()
const canManage = computed(() => auth.isAdmin || auth.isTeacher)

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const status = ref(null)
const classes = ref([])

const editVisible = ref(false)
const saving = ref(false)
const form = reactive({ id: null, title: '', classId: null, content: '', deadline: null, totalScore: 100, status: 0 })

const submitVisible = ref(false)
const submitting = ref(false)
const submitTarget = ref(null)
const submitForm = reactive({ content: '', attachmentUrl: '', attachmentName: '' })

const detailVisible = ref(false)
const detailTarget = ref(null)

const submissionsVisible = ref(false)
const submissions = ref([])
const submissionsTarget = ref(null)

const gradeVisible = ref(false)
const gradeTarget = ref(null)
const gradeForm = reactive({ score: 0, comment: '' })

onMounted(() => {
  load()
  if (canManage.value) loadClasses()
})

async function load() {
  loading.value = true
  try {
    const data = await pageHomeworks({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: status.value ?? undefined
    })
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

function search() {
  pageNum.value = 1
  load()
}

function statusText(row) {
  if (row.status === 0) return '草稿'
  if (row.status === 2) return '已截止'
  if (row.deadline && new Date(row.deadline) < new Date()) return '已截止'
  return '已发布'
}

function statusTag(row) {
  if (row.status === 0) return 'info'
  if (row.status === 2) return 'danger'
  if (row.deadline && new Date(row.deadline) < new Date()) return 'danger'
  return 'success'
}

function formatTime(time) {
  if (!time) return '-'
  return String(time).replace('T', ' ').slice(0, 16)
}

function openEdit(row) {
  Object.assign(form, row
    ? {
        id: row.id, title: row.title, classId: row.classId, content: row.content,
        deadline: row.deadline, totalScore: row.totalScore, status: row.status
      }
    : { id: null, title: '', classId: classes.value[0]?.id || null, content: '', deadline: null, totalScore: 100, status: 0 })
  editVisible.value = true
}

async function onSave() {
  if (!form.title || !form.classId || !form.content) return ElMessage.warning('请填写完整作业信息')
  saving.value = true
  try {
    await saveHomework({ ...form })
    ElMessage.success('保存成功')
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onPublish(row) {
  await publishHomework(row.id)
  ElMessage.success('已发布并通知班级学生')
  load()
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除作业「${row.title}」吗？`, '提示', { type: 'warning' })
  await deleteHomework(row.id)
  ElMessage.success('删除成功')
  load()
}

function openSubmit(row) {
  submitTarget.value = row
  Object.assign(submitForm, {
    content: row.mySubmission?.content || '',
    attachmentUrl: row.mySubmission?.attachmentUrl || '',
    attachmentName: row.mySubmission?.attachmentUrl ? '已有附件' : ''
  })
  submitVisible.value = true
}

async function onUpload({ file }) {
  const data = await uploadFile(file)
  submitForm.attachmentUrl = data.url
  submitForm.attachmentName = data.name
  ElMessage.success('上传成功')
}

async function onSubmit() {
  if (!submitForm.content) return ElMessage.warning('请填写作业内容')
  submitting.value = true
  try {
    await submitHomework(submitTarget.value.id, {
      content: submitForm.content,
      attachmentUrl: submitForm.attachmentUrl
    })
    ElMessage.success('提交成功')
    submitVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

function viewDetail(row) {
  detailTarget.value = row
  detailVisible.value = true
}

async function openSubmissions(row) {
  submissionsTarget.value = row
  submissions.value = await listHomeworkSubmissions(row.id)
  submissionsVisible.value = true
}

function openGrade(row) {
  gradeTarget.value = { ...row, totalScore: submissionsTarget.value?.totalScore || 100 }
  gradeForm.score = row.score ?? 0
  gradeForm.comment = row.comment || ''
  gradeVisible.value = true
}

async function onGrade() {
  await gradeHomeworkSubmission(submissionsTarget.value.id, gradeTarget.value.id, { ...gradeForm })
  ElMessage.success('批改完成')
  gradeVisible.value = false
  openSubmissions(submissionsTarget.value)
  load()
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.requirement { background: #f5f7fa; border-radius: 8px; padding: 12px 14px; color: #606266; line-height: 1.7; white-space: pre-wrap; }
.upload-line { display: flex; align-items: center; gap: 12px; margin-top: 12px; }
.file-name { color: #67c23a; font-size: 12px; }
</style>
