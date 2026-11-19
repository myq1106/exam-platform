<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-button type="primary" @click="openCreate">创建班级</el-button>
        <el-button @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="className" label="班级名称" min-width="160" />
        <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
        <el-table-column label="班级号" width="200">
          <template #default="{ row }">
            <span class="invite-code">{{ row.inviteCode }}</span>
            <el-button link type="primary" @click="copyCode(row)">复制</el-button>
            <el-button link type="warning" @click="onResetCode(row)">重置</el-button>
          </template>
        </el-table-column>
        <el-table-column prop="teacherName" label="班主任" width="110" />
        <el-table-column prop="studentCount" label="学生数" width="90" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '正常' : '已归档' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openStudents(row)">学生名单</el-button>
            <el-button link @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="onToggleStatus(row)">
              {{ row.status === 1 ? '归档' : '恢复' }}
            </el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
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

    <el-dialog v-model="editVisible" :title="form.id ? '编辑班级' : '创建班级'" width="460px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="班级名称" required><el-input v-model="form.className" /></el-form-item>
        <el-form-item label="班级描述"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item v-if="form.id" label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">归档</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="studentsVisible" :title="`学生名单（${currentClass?.className || ''}）`" width="620px">
      <div class="add-line">
        <el-input v-model="newStudentUsername" placeholder="输入学生账号，如 student1" style="width: 260px" />
        <el-button type="primary" @click="onAddStudent">添加学生</el-button>
        <span class="hint">也可让学生使用邀请码 {{ currentClass?.inviteCode }} 自主加入</span>
      </div>
      <el-table :data="students" border stripe>
        <el-table-column prop="username" label="账号" width="140" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号" />
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <el-button link type="danger" @click="onRemoveStudent(row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pageClasses, createClass, updateClass, listClassStudents, addClassStudent, removeClassStudent,
  resetInviteCode, deleteClass
} from '@/api'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const editVisible = ref(false)
const studentsVisible = ref(false)
const saving = ref(false)
const students = ref([])
const currentClass = ref(null)
const newStudentUsername = ref('')
const form = reactive({ id: null, className: '', description: '', status: 1 })

onMounted(load)

async function load() {
  loading.value = true
  try {
    const data = await pageClasses({ pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { id: null, className: '', description: '', status: 1 })
  editVisible.value = true
}

function openEdit(row) {
  Object.assign(form, { id: row.id, className: row.className, description: row.description, status: row.status })
  editVisible.value = true
}

async function onSave() {
  if (!form.className) return ElMessage.warning('请输入班级名称')
  saving.value = true
  try {
    if (form.id) {
      await updateClass({ ...form })
    } else {
      await createClass({ className: form.className, description: form.description })
    }
    ElMessage.success('保存成功')
    editVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onToggleStatus(row) {
  await updateClass({ id: row.id, className: row.className, status: row.status === 1 ? 0 : 1 })
  ElMessage.success('状态已更新')
  load()
}

async function openStudents(row) {
  currentClass.value = row
  newStudentUsername.value = ''
  students.value = await listClassStudents(row.id)
  studentsVisible.value = true
}

async function onAddStudent() {
  if (!newStudentUsername.value) return ElMessage.warning('请输入学生账号')
  await addClassStudent(currentClass.value.id, newStudentUsername.value.trim())
  ElMessage.success('已添加')
  newStudentUsername.value = ''
  students.value = await listClassStudents(currentClass.value.id)
  load()
}

async function onRemoveStudent(row) {
  await ElMessageBox.confirm(`确定将「${row.realName || row.username}」移出班级吗？`, '提示', { type: 'warning' })
  await removeClassStudent(currentClass.value.id, row.id)
  ElMessage.success('已移除')
  students.value = await listClassStudents(currentClass.value.id)
  load()
}

async function copyCode(row) {
  try {
    await navigator.clipboard.writeText(row.inviteCode)
    ElMessage.success('班级号已复制，发给学生即可加入')
  } catch (e) {
    ElMessage.info(`班级号：${row.inviteCode}`)
  }
}

async function onResetCode(row) {
  await ElMessageBox.confirm('重置后旧班级号立即失效，确定重置吗？', '提示', { type: 'warning' })
  const data = await resetInviteCode(row.id)
  row.inviteCode = data.inviteCode
  ElMessage.success('班级号已重置')
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除班级「${row.className}」吗？需先清空学生、课程和试卷关联。`, '提示', { type: 'warning' })
  await deleteClass(row.id)
  ElMessage.success('班级已删除')
  load()
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.add-line { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.hint { color: #909399; font-size: 12px; }
.invite-code { font-family: Consolas, monospace; font-weight: 600; color: #409eff; margin-right: 4px; }
</style>
