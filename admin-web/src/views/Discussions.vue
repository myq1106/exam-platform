<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索答疑标题" clearable style="width: 220px" @keyup.enter="search" />
        <el-select v-model="courseId" placeholder="课程" clearable style="width: 160px" @change="search">
          <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
        </el-select>
        <el-select v-model="status" placeholder="状态" clearable style="width: 120px" @change="search">
          <el-option label="讨论中" :value="0" />
          <el-option label="已解决" :value="1" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button type="success" style="margin-left: auto" @click="openCreate">发起答疑</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="openDetail(row)">{{ row.title }}</el-link>
          </template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" width="140" />
        <el-table-column label="发起人" width="150">
          <template #default="{ row }">{{ row.realName }}（{{ row.roleName }}）</template>
        </el-table-column>
        <el-table-column prop="replyCount" label="回复" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'">{{ row.status === 1 ? '已解决' : '讨论中' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button link type="primary" @click="openDetail(row)">查看</el-button>
              <el-button v-if="row.status === 0 && canResolve(row)" link type="success" @click.stop="onResolveRow(row)">
                标记解决
              </el-button>
              <el-button v-if="canDelete(row)" link type="danger" @click="onDelete(row)">删除</el-button>
            </div>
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

    <el-dialog v-model="createVisible" title="发起答疑" width="560px" destroy-on-close>
      <el-form :model="form" label-width="70px">
        <el-form-item label="课程">
          <el-select v-model="form.courseId" placeholder="可选，关联课程" clearable style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="问题描述" required>
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="描述你遇到的问题" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onCreate">发布</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" :title="detail?.title" size="600px" destroy-on-close>
      <template v-if="detail">
        <div class="question-head">
          <el-tag size="small" :type="detail.status === 1 ? 'success' : 'warning'">
            {{ detail.status === 1 ? '已解决' : '讨论中' }}
          </el-tag>
          <span class="meta">{{ detail.realName }}（{{ detail.roleName }}） · {{ formatTime(detail.createTime) }}</span>
          <span v-if="detail.courseName" class="meta">课程：{{ detail.courseName }}</span>
        </div>
        <p class="content">{{ detail.content }}</p>

        <el-divider>全部回复（{{ detail.replies?.length || 0 }}）</el-divider>
        <el-empty v-if="!detail.replies?.length" description="还没有回复" :image-size="60" />
        <div
          v-for="reply in replyList"
          :key="reply.id"
          class="reply"
          :class="{ 'reply-child': reply.depth > 0 }"
          :style="{ marginLeft: Math.min(reply.depth, 3) * 20 + 'px' }"
        >
          <div class="reply-head">
            <span class="reply-user">{{ reply.realName }}</span>
            <el-tag size="small" type="info">{{ reply.roleName }}</el-tag>
            <span v-if="reply.replyToName" class="reply-to">回复 @{{ reply.replyToName }}</span>
            <span class="meta">{{ formatTime(reply.createTime) }}</span>
          </div>
          <p class="reply-content">{{ reply.content }}</p>
          <div class="reply-foot">
            <el-button link type="primary" size="small" @click="startReply(reply)">回复</el-button>
          </div>
        </div>

        <div class="reply-box">
          <div v-if="replyTarget" class="reply-target">
            <span>回复 @{{ replyTarget.realName }}</span>
            <el-button link size="small" @click="cancelReply">取消</el-button>
          </div>
          <el-input
            v-model="replyContent"
            type="textarea"
            :rows="3"
            :placeholder="replyTarget ? `回复 @${replyTarget.realName}` : '写下你的回复'"
          />
          <div class="reply-actions">
            <el-button v-if="detail.status === 0 && canResolve(detail)" size="small" @click="onResolve">标记已解决</el-button>
            <el-button type="primary" size="small" :loading="replying" @click="onReply">回复</el-button>
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pageDiscussions, getDiscussionDetail, createDiscussion, replyDiscussion,
  resolveDiscussion, deleteDiscussion, listCourseOptions
} from '@/api'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()

// 标记已解决：仅发布者本人（教师/管理员无此权限）
function canResolve(row) {
  return !!row && row.userId != null && row.userId === auth.user?.id
}

// 删除：发布者本人或管理员（教师只能查看）
function canDelete(row) {
  return !!row && (auth.isAdmin || (row.userId != null && row.userId === auth.user?.id))
}

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const status = ref(null)
const courseId = ref(null)
const courses = ref([])

const createVisible = ref(false)
const saving = ref(false)
const form = reactive({ title: '', content: '', courseId: null })

const detailVisible = ref(false)
const detail = ref(null)
const replyContent = ref('')
const replying = ref(false)
const replyTarget = ref(null)

// 将平铺回复按 parentId 组装成楼中楼，并按层级展开用于渲染缩进
const replyList = computed(() => {
  const replies = detail.value?.replies || []
  const map = new Map(replies.map((item) => [item.id, { ...item, children: [] }]))
  const roots = []
  replies.forEach((item) => {
    const node = map.get(item.id)
    const parent = item.parentId != null ? map.get(item.parentId) : null
    if (parent) parent.children.push(node)
    else roots.push(node)
  })
  const result = []
  const walk = (nodes, depth) => {
    nodes.forEach((node) => {
      result.push({ ...node, depth })
      walk(node.children, depth + 1)
    })
  }
  walk(roots, 0)
  return result
})

onMounted(async () => {
  load()
  loadCourses()
  // 从「答疑有新回复」通知跳转过来时，直接打开对应答疑详情
  const discussionId = route.query.discussionId
  if (discussionId) {
    try {
      await openDetail({ id: Number(discussionId) })
    } catch (e) {
      ElMessage.warning('该答疑可能已被删除')
    }
  }
})

async function load() {
  loading.value = true
  try {
    const data = await pageDiscussions({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: status.value ?? undefined,
      courseId: courseId.value ?? undefined
    })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadCourses() {
  try {
    courses.value = await listCourseOptions()
  } catch (e) {
    courses.value = []
  }
}

function search() {
  pageNum.value = 1
  load()
}

function openCreate() {
  Object.assign(form, { title: '', content: '', courseId: null })
  createVisible.value = true
}

async function onCreate() {
  if (!form.title || !form.content) return ElMessage.warning('请填写标题和问题描述')
  saving.value = true
  try {
    await createDiscussion({ ...form })
    ElMessage.success('发布成功')
    createVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openDetail(row) {
  detail.value = await getDiscussionDetail(row.id)
  replyContent.value = ''
  replyTarget.value = null
  detailVisible.value = true
}

function startReply(reply) {
  replyTarget.value = reply
  replyContent.value = ''
}

function cancelReply() {
  replyTarget.value = null
}

async function onReply() {
  if (!replyContent.value) return ElMessage.warning('请输入回复内容')
  replying.value = true
  try {
    await replyDiscussion(detail.value.id, {
      content: replyContent.value,
      parentId: replyTarget.value?.id || null
    })
    ElMessage.success('回复成功')
    detail.value = await getDiscussionDetail(detail.value.id)
    replyContent.value = ''
    replyTarget.value = null
    load()
  } finally {
    replying.value = false
  }
}

async function onResolve() {
  await resolveDiscussion(detail.value.id)
  ElMessage.success('已标记为解决')
  detail.value = await getDiscussionDetail(detail.value.id)
  load()
}

async function onResolveRow(row) {
  await ElMessageBox.confirm(`确定将「${row.title}」标记为已解决吗？`, '提示', { type: 'info' })
  await resolveDiscussion(row.id)
  ElMessage.success('已标记为解决')
  load()
}

async function onDelete(row) {
  await ElMessageBox.confirm(`确定删除答疑「${row.title}」吗？`, '提示', { type: 'warning' })
  await deleteDiscussion(row.id)
  ElMessage.success('删除成功')
  if (detail.value?.id === row.id) detailVisible.value = false
  load()
}

function formatTime(time) {
  if (!time) return '-'
  return String(time).replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.question-head { display: flex; align-items: center; gap: 12px; }
.meta { color: #909399; font-size: 12px; }
.content { margin: 16px 0; padding: 14px; background: #f5f7fa; border-radius: 8px; line-height: 1.8; white-space: pre-wrap; }
.reply { padding: 14px 0; border-bottom: 1px dashed #ebeef5; }
.reply-child { background: var(--app-hover-bg, #f7f9fc); border-radius: 8px; border-bottom: none; padding: 10px 12px; margin-top: 8px; }
.reply-to { font-size: 12px; color: var(--el-color-primary); }
.reply-foot { display: flex; justify-content: flex-end; margin-top: 2px; }
.reply-target { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; font-size: 12px; color: var(--el-color-primary); }
.reply-head { display: flex; align-items: center; gap: 8px; }
.reply-user { font-weight: 600; font-size: 13px; }
.reply-content { margin: 8px 0 0; color: #606266; line-height: 1.7; white-space: pre-wrap; }
.reply-box { margin-top: 18px; }
.reply-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 10px; }
/* 操作列：按钮保持单行排列，避免「删除」被挤到第二行 */
.row-actions { display: flex; align-items: center; gap: 2px; white-space: nowrap; }
.row-actions :deep(.el-button) { margin-left: 0; padding: 0 3px; }
.row-actions :deep(.el-button + .el-button) { margin-left: 0; }
</style>
