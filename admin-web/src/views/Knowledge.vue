<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-button type="primary" @click="openCreate">新增知识点</el-button>
        <el-button @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="名称" min-width="200" />
        <el-table-column label="父知识点" width="200">
          <template #default="{ row }">{{ parentName(row.parentId) }}</template>
        </el-table-column>
        <el-table-column label="难度" width="160">
          <template #default="{ row }">
            <el-rate :model-value="row.difficulty" disabled />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑知识点' : '新增知识点'" width="480px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" placeholder="请输入知识点名称" />
        </el-form-item>
        <el-form-item label="父知识点">
          <el-select v-model="form.parentId" placeholder="无（一级知识点）" clearable style="width: 100%">
            <el-option v-for="k in parentOptions" :key="k.id" :label="k.name" :value="k.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-input-number v-model="form.difficulty" :min="1" :max="5" />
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
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listKnowledge, createKnowledge, updateKnowledge, deleteKnowledge } from '@/api'

const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const form = reactive({ name: '', parentId: null, difficulty: 3 })

const parentOptions = computed(() => list.value.filter((k) => k.id !== editingId.value))

onMounted(load)

async function load() {
  loading.value = true
  try {
    const data = await listKnowledge()
    list.value = data || []
  } finally {
    loading.value = false
  }
}

function parentName(parentId) {
  if (!parentId) return '-'
  return list.value.find((k) => k.id === parentId)?.name || `#${parentId}`
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { name: '', parentId: null, difficulty: 3 })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { name: row.name, parentId: row.parentId || null, difficulty: row.difficulty || 3 })
  dialogVisible.value = true
}

async function onSave() {
  if (!form.name) return ElMessage.warning('请输入知识点名称')
  saving.value = true
  try {
    if (editingId.value) {
      await updateKnowledge({ ...form, id: editingId.value })
      ElMessage.success('修改成功')
    } else {
      await createKnowledge({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除知识点「${row.name}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteKnowledge(row.id)
    ElMessage.success('删除成功')
    load()
  } catch (e) {
    // 后端错误信息（存在题目或子知识点）已由响应拦截器提示
  }
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
</style>
