<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="username" placeholder="按账号搜索" clearable style="width: 200px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button type="success" style="margin-left: auto" @click="openCreate">新增用户</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="账号" width="130" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="角色" min-width="150">
          <template #default="{ row }">
            <el-tag v-for="role in row.roles || []" :key="role" size="small" class="role-tag"
              :type="role === 'ADMIN' ? 'danger' : role === 'TEACHER' ? 'warning' : 'success'">
              {{ roleName(role) }}
            </el-tag>
            <span v-if="!row.roles?.length" class="muted">未分配</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" @change="(val) => onToggleStatus(row, val)" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link @click="openRoles(row)">角色</el-button>
            <el-button link @click="openReset(row)">重置密码</el-button>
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
        @size-change="search"
      />
    </el-card>

    <el-dialog v-model="createVisible" title="新增用户" width="460px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="账号" required><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="密码" required><el-input v-model="form.password" type="password" show-password /></el-form-item>
        <el-form-item label="姓名" required><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.roleIds" multiple placeholder="选择角色" style="width: 100%">
            <el-option v-for="role in roles" :key="role.id" :label="role.roleName" :value="role.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onCreate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="编辑用户" width="440px" destroy-on-close>
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="账号"><el-input :model-value="editForm.username" disabled /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="editForm.realName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="editForm.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="editForm.email" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="editForm.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="onUpdate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rolesVisible" title="分配角色" width="420px" destroy-on-close>
      <el-checkbox-group v-model="selectedRoleIds">
        <el-checkbox v-for="role in roles" :key="role.id" :value="role.id" class="role-check">
          {{ role.roleName }}（{{ role.roleKey }}）
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="rolesVisible = false">取消</el-button>
        <el-button type="primary" @click="onAssignRoles">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" title="重置密码" width="400px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="新密码">
          <el-input v-model="resetPassword" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" @click="onResetPassword">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pageUsers, createUser, deleteUser, updateUser, resetUserPassword, updateUserStatus,
  assignUserRoles, listRoles
} from '@/api'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const username = ref('')
const roles = ref([])

const createVisible = ref(false)
const saving = ref(false)
const form = reactive({ username: '', password: '123456', realName: '', phone: '', email: '', roleIds: [] })

const editVisible = ref(false)
const editForm = reactive({ id: null, username: '', realName: '', phone: '', email: '', status: 1 })

const rolesVisible = ref(false)
const currentUser = ref(null)
const selectedRoleIds = ref([])

const resetVisible = ref(false)
const resetPassword = ref('123456')

onMounted(async () => {
  load()
  roles.value = await listRoles()
})

async function load() {
  loading.value = true
  try {
    const data = await pageUsers({ pageNum: pageNum.value, pageSize: pageSize.value, username: username.value || undefined })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  pageNum.value = 1
  load()
}

function roleName(key) {
  return roles.value.find((role) => role.roleKey === key)?.roleName || key
}

function openCreate() {
  Object.assign(form, { username: '', password: '123456', realName: '', phone: '', email: '', roleIds: [] })
  createVisible.value = true
}

async function onCreate() {
  if (!form.username || !form.password || !form.realName) return ElMessage.warning('请填写完整信息')
  saving.value = true
  try {
    await createUser({ ...form, status: 1 })
    ElMessage.success('新增成功')
    createVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function openEdit(row) {
  Object.assign(editForm, { id: row.id, username: row.username, realName: row.realName, phone: row.phone, email: row.email, status: row.status })
  editVisible.value = true
}

async function onUpdate() {
  await updateUser({ ...editForm })
  ElMessage.success('修改成功')
  editVisible.value = false
  load()
}

function openRoles(row) {
  currentUser.value = row
  selectedRoleIds.value = (row.roles || [])
    .map((key) => roles.value.find((role) => role.roleKey === key)?.id)
    .filter(Boolean)
  rolesVisible.value = true
}

async function onAssignRoles() {
  await assignUserRoles(currentUser.value.id, selectedRoleIds.value)
  ElMessage.success('角色已更新')
  rolesVisible.value = false
  load()
}

function openReset(row) {
  currentUser.value = row
  resetPassword.value = '123456'
  resetVisible.value = true
}

async function onResetPassword() {
  if (!resetPassword.value || resetPassword.value.length < 6) return ElMessage.warning('密码至少 6 位')
  await resetUserPassword(currentUser.value.id, resetPassword.value)
  ElMessage.success('密码已重置')
  resetVisible.value = false
}

async function onToggleStatus(row, enabled) {
  await updateUserStatus(row.id, enabled ? 1 : 0)
  row.status = enabled ? 1 : 0
  ElMessage.success(enabled ? '已启用' : '已禁用')
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '提示', { type: 'warning' })
  await deleteUser(row.id)
  ElMessage.success('删除成功')
  load()
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.role-tag { margin-right: 5px; }
.muted { color: #b1b3b8; font-size: 12px; }
.role-check { display: block; margin-bottom: 8px; }
</style>
