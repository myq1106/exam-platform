<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="tip">未读消息：<b>{{ unread }}</b> 条</span>
        <el-button type="primary" plain :disabled="!unread" @click="onReadAll">一键已读</el-button>
        <el-button @click="load">刷新</el-button>
        <el-button v-if="auth.isAdmin" type="success" style="margin-left: auto" @click="broadcastVisible = true">
          发布公告
        </el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe class="clickable-table" @row-click="onRowClick">
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="300" show-overflow-tooltip />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="NOTIFICATION_TYPE_TAG[row.type] || 'info'">{{ NOTIFICATION_TYPE_MAP[row.type] || '系统消息' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.isRead === 1 ? 'info' : 'warning'">{{ row.isRead === 1 ? '已读' : '未读' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button v-if="noticeTarget(row)" link type="primary" @click.stop="goTarget(row)">
              {{ isGradingNotice(row) ? '去批阅' : '查看' }}
            </el-button>
            <span v-else class="muted">-</span>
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

    <el-dialog v-model="broadcastVisible" title="发布系统公告" width="500px" destroy-on-close>
      <el-form :model="broadcastForm" label-width="80px">
        <el-form-item label="标题" required><el-input v-model="broadcastForm.title" /></el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="broadcastForm.content" type="textarea" :rows="5" />
        </el-form-item>
        <el-form-item label="接收对象">
          <el-select v-model="broadcastForm.roleKey" placeholder="全体用户" clearable style="width: 100%">
            <el-option label="全体用户" value="" />
            <el-option label="教师" value="TEACHER" />
            <el-option label="学生" value="STUDENT" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="broadcastVisible = false">取消</el-button>
        <el-button type="primary" :loading="broadcasting" @click="onBroadcast">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { pageNotifications, unreadCountApi, readNotification, readAllNotifications, broadcastNotification } from '@/api'
import { NOTIFICATION_TYPE_MAP, NOTIFICATION_TYPE_TAG } from '@/utils/constants'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const broadcastVisible = ref(false)
const broadcasting = ref(false)
const broadcastForm = reactive({ title: '', content: '', roleKey: '' })

const list = ref([])
const total = ref(0)
const loading = ref(false)
const unread = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)

onMounted(() => {
  load()
  loadUnread()
})

async function load() {
  loading.value = true
  try {
    const data = await pageNotifications({ pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadUnread() {
  unread.value = (await unreadCountApi()) || 0
}

function search() {
  pageNum.value = 1
  load()
}

function formatTime(time) {
  if (!time) return ''
  return String(time).replace('T', ' ').slice(0, 19)
}

function isGradingNotice(row) {
  return String(row?.title || '').includes('待批阅')
}

/**
 * 按通知类型解析跳转目标：
 * 1 考试发布 → 学生「我的考试」/ 教师「试卷管理」；2 成绩出炉 → 学生「我的成绩」；3 系统消息不跳转。
 * 标题含「待批阅」统一进入阅卷页并带上试卷 id。
 */
function noticeTarget(row) {
  if (!row) return null
  if (isGradingNotice(row)) {
    return { path: '/grading', query: row.bizId ? { paperId: row.bizId } : {} }
  }
  if (row.type === 1) {
    return auth.isStudent ? { path: '/my-exams' } : { path: '/papers' }
  }
  if (row.type === 2) {
    return auth.isStudent
      ? { path: '/my-grades', query: row.bizId ? { recordId: row.bizId } : {} }
      : { path: '/papers' }
  }
  return null
}

function notifyUnreadChanged() {
  window.dispatchEvent(new Event('unread-changed'))
}

async function markRead(row) {
  if (row.isRead === 1) return
  await readNotification(row.id)
  row.isRead = 1
  unread.value = Math.max(0, unread.value - 1)
  notifyUnreadChanged()
}

async function onRowClick(row) {
  await markRead(row)
  goTarget(row)
}

async function goTarget(row) {
  await markRead(row)
  const target = noticeTarget(row)
  if (target) router.push(target)
}

async function onReadAll() {
  await readAllNotifications()
  ElMessage.success('已全部标记为已读')
  notifyUnreadChanged()
  load()
  loadUnread()
}

async function onBroadcast() {
  if (!broadcastForm.title || !broadcastForm.content) return ElMessage.warning('请填写标题和内容')
  broadcasting.value = true
  try {
    const count = await broadcastNotification({ ...broadcastForm })
    ElMessage.success(`公告已发送给 ${count} 位用户`)
    broadcastVisible.value = false
    broadcastForm.title = ''
    broadcastForm.content = ''
    load()
  } finally {
    broadcasting.value = false
  }
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; }
.toolbar .tip { color: #606266; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.clickable-table :deep(.el-table__row) { cursor: pointer; }
.muted { color: #c0c4cc; }
</style>
