<template>
  <div>
    <el-row :gutter="16">
      <el-col :xs="24" :md="9">
        <el-card shadow="never">
          <template #header>
            <div class="head">
              <span>角色列表</span>
              <el-button size="small" type="primary" @click="openRoleDialog()">新增角色</el-button>
            </div>
          </template>
          <div v-for="role in roles" :key="role.id" class="role-row" :class="{ active: currentRole?.id === role.id }"
            @click="selectRole(role)">
            <div>
              <div class="role-name">{{ role.roleName }}</div>
              <div class="role-key">{{ role.roleKey }}</div>
            </div>
            <div class="role-actions">
              <el-tag size="small" :type="role.status === 1 ? 'success' : 'info'">
                {{ role.status === 1 ? '启用' : '禁用' }}
              </el-tag>
              <el-button link type="primary" @click.stop="openRoleDialog(role)">编辑</el-button>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="15">
        <el-card shadow="never">
          <template #header>
            <div class="head">
              <span>权限分配{{ currentRole ? ` · ${currentRole.roleName}` : '' }}</span>
              <div>
                <el-button size="small" @click="checkAll">全选</el-button>
                <el-button size="small" :disabled="!currentRole" type="primary" :loading="saving" @click="onSave">
                  保存权限
                </el-button>
              </div>
            </div>
          </template>
          <el-empty v-if="!currentRole" description="请选择左侧角色" :image-size="80" />
          <el-tree v-else ref="treeRef" :data="permissions" node-key="id" show-checkbox
            :props="{ label: 'permName', children: 'children' }" :default-checked-keys="checkedIds" />
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="roleVisible" :title="roleForm.id ? '编辑角色' : '新增角色'" width="440px" destroy-on-close>
      <el-form :model="roleForm" label-width="80px">
        <el-form-item label="角色名称" required><el-input v-model="roleForm.roleName" /></el-form-item>
        <el-form-item label="角色标识">
          <el-input v-model="roleForm.roleKey" :disabled="!!roleForm.id" placeholder="如 AUDITOR" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="roleForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleVisible = false">取消</el-button>
        <el-button type="primary" @click="onSaveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listRoles, saveRole, listPermissions, getRolePermissions, saveRolePermissions } from '@/api'

const roles = ref([])
const permissions = ref([])
const currentRole = ref(null)
const checkedIds = ref([])
const treeRef = ref(null)
const saving = ref(false)

const roleVisible = ref(false)
const roleForm = reactive({ id: null, roleName: '', roleKey: '', status: 1 })

onMounted(async () => {
  await load()
})

async function load() {
  roles.value = await listRoles()
  permissions.value = await listPermissions()
  if (!currentRole.value && roles.value.length) {
    await selectRole(roles.value[0])
  }
}

async function selectRole(role) {
  currentRole.value = role
  checkedIds.value = await getRolePermissions(role.id)
  await nextTick()
  treeRef.value?.setCheckedKeys(checkedIds.value)
}

function checkAll() {
  treeRef.value?.setCheckedKeys(permissions.value.map((item) => item.id))
}

function openRoleDialog(role) {
  Object.assign(roleForm, role
    ? { id: role.id, roleName: role.roleName, roleKey: role.roleKey, status: role.status }
    : { id: null, roleName: '', roleKey: '', status: 1 })
  roleVisible.value = true
}

async function onSaveRole() {
  if (!roleForm.roleName) return ElMessage.warning('请填写角色名称')
  await saveRole({ ...roleForm })
  ElMessage.success('保存成功')
  roleVisible.value = false
  await load()
}

async function onSave() {
  saving.value = true
  try {
    const ids = [...(treeRef.value?.getCheckedKeys() || []), ...(treeRef.value?.getHalfCheckedKeys() || [])]
    await saveRolePermissions(currentRole.value.id, ids)
    ElMessage.success('权限已保存')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.head { display: flex; align-items: center; justify-content: space-between; }
.role-row { display: flex; align-items: center; justify-content: space-between; padding: 12px 14px;
  border: 1px solid #ebeef5; border-radius: 8px; margin-bottom: 10px; cursor: pointer; transition: all 0.2s; }
.role-row:hover { border-color: #c6e2ff; }
.role-row.active { border-color: #409eff; background: #ecf5ff; }
.role-name { font-weight: 600; font-size: 14px; }
.role-key { color: #909399; font-size: 12px; margin-top: 2px; }
.role-actions { display: flex; align-items: center; gap: 8px; }
</style>
