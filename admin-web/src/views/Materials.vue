<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="courseId" placeholder="选择课程" style="width: 240px" @change="load">
          <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
        </el-select>
        <el-button v-if="canManage" type="success" :disabled="!courseId" style="margin-left: auto" @click="openDialog">
          <el-icon><UploadFilled /></el-icon>上传资料
        </el-button>
      </div>

      <el-empty v-if="!loading && !list.length" description="该课程暂无资料" />
      <el-table v-else v-loading="loading" :data="list" stripe>
        <el-table-column prop="title" label="资料标题" min-width="180" />
        <el-table-column prop="description" label="说明" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.description || '-' }}</template>
        </el-table-column>
        <el-table-column label="文件" min-width="200">
          <template #default="{ row }">
            <a :href="row.fileUrl" target="_blank" rel="noopener" class="file-link">{{ row.fileName }}</a>
          </template>
        </el-table-column>
        <el-table-column prop="uploaderName" label="上传人" width="120">
          <template #default="{ row }">{{ row.uploaderName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="上传时间" width="180">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button link type="primary" @click="download(row)">下载</el-button>
            <el-button v-if="canManage" link type="danger" @click="onDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="visible" title="上传课程资料" width="520px" destroy-on-close>
      <el-form :model="form" label-width="80px">
        <el-form-item label="资料标题" required>
          <el-input v-model="form.title" placeholder="例如：第一章 函数与极限 课件" />
        </el-form-item>
        <el-form-item label="资料说明">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="可选，简单描述资料内容" />
        </el-form-item>
        <el-form-item label="选择文件" required>
          <el-upload
            drag
            :show-file-list="false"
            :http-request="doUpload"
            :disabled="uploading"
            class="uploader"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽文件到此处，或<em>点击上传</em></div>
            <template #tip>
              <div class="el-upload__tip">支持 PDF、Word、PPT、图片等常见文件，单个不超过 20MB</div>
            </template>
          </el-upload>
          <div v-if="form.fileUrl" class="uploaded">
            已上传：<a :href="form.fileUrl" target="_blank" rel="noopener" class="file-link">{{ form.fileName }}</a>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { listCourseOptions, listMaterials, saveMaterial, deleteMaterial, uploadFile } from '@/api'

const auth = useAuthStore()
const canManage = computed(() => auth.isAdmin || auth.isTeacher)

const courses = ref([])
const courseId = ref(null)
const list = ref([])
const loading = ref(false)

const visible = ref(false)
const saving = ref(false)
const uploading = ref(false)
const form = reactive({ title: '', description: '', fileName: '', fileUrl: '' })

onMounted(async () => {
  try {
    courses.value = await listCourseOptions()
  } catch (e) {
    courses.value = []
  }
  if (courses.value.length) {
    courseId.value = courses.value[0].id
    load()
  }
})

async function load() {
  if (!courseId.value) return
  loading.value = true
  try {
    list.value = (await listMaterials(courseId.value)) || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function openDialog() {
  Object.assign(form, { title: '', description: '', fileName: '', fileUrl: '' })
  visible.value = true
}

async function doUpload({ file }) {
  if (file.size > 20 * 1024 * 1024) {
    ElMessage.warning('文件不能超过 20MB')
    return
  }
  uploading.value = true
  try {
    const res = await uploadFile(file)
    form.fileUrl = res.url
    form.fileName = res.name || file.name
    if (!form.title) {
      form.title = file.name.replace(/\.[^.]+$/, '')
    }
    ElMessage.success('文件上传成功')
  } finally {
    uploading.value = false
  }
}

async function onSave() {
  if (!form.title) return ElMessage.warning('请填写资料标题')
  if (!form.fileUrl) return ElMessage.warning('请先上传文件')
  saving.value = true
  try {
    await saveMaterial({ courseId: courseId.value, ...form })
    ElMessage.success('资料已上传')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function download(row) {
  window.open(row.fileUrl, '_blank')
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除资料「${row.title}」吗？`, '提示', { type: 'warning' })
  await deleteMaterial(row.id)
  ElMessage.success('删除成功')
  load()
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; align-items: center; }
.file-link { color: #409eff; text-decoration: none; }
.file-link:hover { text-decoration: underline; }
.uploader { width: 100%; }
.upload-icon { font-size: 40px; color: #c0c4cc; }
.uploaded { margin-top: 8px; font-size: 13px; color: #67c23a; }
</style>
