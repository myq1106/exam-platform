<template>
  <div class="course-learn" v-loading="loading">
    <el-page-header class="back" @back="$router.push('/study')">
      <template #content>
        <span class="page-title">{{ course?.courseName || '课程学习' }}</span>
      </template>
    </el-page-header>

    <el-card v-if="course" shadow="never" class="head-card">
      <div class="head-main">
        <div>
          <div class="name">{{ course.courseName }}</div>
          <p class="desc">{{ course.description || '暂无课程简介' }}</p>
          <div class="meta">授课教师：{{ course.teacherName || '-' }}</div>
        </div>
        <div class="progress-box">
          <el-progress type="circle" :percentage="course.progressPercent || 0" :width="96" />
          <span class="progress-text">{{ course.completedCount || 0 }}/{{ course.lessonCount || 0 }} 课时</span>
        </div>
      </div>
    </el-card>

    <el-tabs v-model="tab" class="tabs">
      <el-tab-pane label="课时学习" name="lessons">
        <el-alert v-if="requiredTasks.length" class="task-alert" :closable="false" type="warning" show-icon>
          <template #title>
            学习任务：必修 {{ requiredTasks.length }} 项，已完成 {{ requiredDone }} 项
          </template>
        </el-alert>
        <el-empty v-if="!lessons.length" description="老师还没有上传课时" />
        <div v-else class="lesson-list">
          <div
            v-for="(lesson, index) in lessons"
            :key="lesson.id"
            class="lesson-row"
            @click="openLesson(lesson)"
          >
            <div class="index">{{ index + 1 }}</div>
            <div class="lesson-main">
              <div class="lesson-title">
                {{ lesson.title }}
                <el-tag size="small" :type="lesson.type === 1 ? 'primary' : 'success'">
                  {{ lesson.type === 1 ? '视频' : '图文' }}
                </el-tag>
              </div>
              <div class="lesson-meta">
                <span v-if="lesson.duration">时长 {{ Math.ceil(lesson.duration / 60) }} 分钟</span>
                <span v-if="lesson.lastStudyTime">最近学习 {{ lesson.lastStudyTime }}</span>
              </div>
              <div v-if="taskMap[lesson.id]" class="task-line">
                <el-tag size="small" :type="taskMap[lesson.id].required === 1 ? 'danger' : 'info'">
                  {{ taskMap[lesson.id].required === 1 ? '必修' : '选学' }}
                </el-tag>
                <span v-if="taskMap[lesson.id].suggestMinutes">建议 {{ taskMap[lesson.id].suggestMinutes }} 分钟</span>
                <span v-if="taskMap[lesson.id].deadline" :class="{ overdue: isOverdue(taskMap[lesson.id]) }">
                  截止 {{ formatDeadline(taskMap[lesson.id].deadline) }}{{ isOverdue(taskMap[lesson.id]) ? '（已过期）' : '' }}
                </span>
                <el-tag v-if="taskMap[lesson.id].completed" size="small" type="success">任务完成</el-tag>
              </div>
            </div>
            <div class="lesson-status">
              <el-progress
                v-if="(lesson.progress || 0) > 0 && !lesson.completed"
                :percentage="lesson.progress"
                :stroke-width="6"
                :show-text="false"
                class="mini-bar"
              />
              <el-tag v-if="lesson.completed" type="success" size="small">已完成</el-tag>
              <span v-else class="go">继续学习 ›</span>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="课程资料" name="materials">
        <el-empty v-if="!materials.length" description="暂无课程资料" />
        <el-table v-else :data="materials" stripe>
          <el-table-column prop="title" label="资料名称" min-width="200" />
          <el-table-column prop="fileName" label="文件名" min-width="180" />
          <el-table-column prop="uploaderName" label="上传人" width="120" />
          <el-table-column prop="createTime" label="上传时间" width="180" />
          <el-table-column label="操作" width="100">
            <template #default="{ row }">
              <el-button link type="primary" @click="download(row)">下载</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getLearningCourse, listLessonTasks, listMaterials } from '@/api'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const course = ref(null)
const lessons = ref([])
const materials = ref([])
const tasks = ref([])
const tab = ref('lessons')

const taskMap = computed(() => Object.fromEntries(tasks.value.map((task) => [task.lessonId, task])))
const requiredTasks = computed(() => tasks.value.filter((task) => task.required === 1))
const requiredDone = computed(() => requiredTasks.value.filter((task) => task.completed).length)

onMounted(load)

async function load() {
  loading.value = true
  try {
    const [detail, taskList] = await Promise.all([
      getLearningCourse(route.params.courseId),
      listLessonTasks(route.params.courseId).catch(() => [])
    ])
    course.value = detail
    lessons.value = detail.lessons || []
    tasks.value = taskList || []
    materials.value = (await listMaterials(route.params.courseId).catch(() => [])) || []
  } finally {
    loading.value = false
  }
}

function openLesson(lesson) {
  // 视频地址为中国大学MOOC课程页时直接跳转，不再进入本地课时页
  const url = String(lesson?.videoUrl || '')
  if (/^https?:\/\//i.test(url) && !/\.(mp4|webm|ogg|ogv|m3u8|mov|flv)(\?.*)?$/i.test(url)) {
    openExternal(url)
    return
  }
  router.push(`/lesson/${lesson.id}`)
}

/**
 * 打开外部课程页。
 * 用 a[target=_blank] 触发：既能在用户点击手势下绕过弹窗拦截，
 * 又能脱离 IDE/预览的 iframe（iframe 内直接跳转会被 MOOC 站的 X-Frame-Options 拦截成空白页）。
 */
function openExternal(url) {
  const link = document.createElement('a')
  link.href = url
  link.target = '_blank'
  link.rel = 'noopener noreferrer'
  document.body.appendChild(link)
  link.click()
  link.remove()
}

function isOverdue(task) {
  if (!task?.deadline) return false
  return new Date(String(task.deadline).replace(' ', 'T')).getTime() < Date.now()
}

function formatDeadline(value) {
  return String(value || '').replace('T', ' ').slice(0, 16)
}

function download(row) {
  if (!row.fileUrl) return ElMessage.warning('资料地址无效')
  window.open(row.fileUrl, '_blank')
}
</script>

<style scoped>
.course-learn { display: flex; flex-direction: column; gap: 16px; }
.back { background: transparent; }
.page-title { font-size: 16px; font-weight: 600; }
.head-card { border-radius: 12px; }
.head-main { display: flex; align-items: center; justify-content: space-between; gap: 20px; }
.name { font-size: 22px; font-weight: 700; color: #303133; }
.desc { margin: 8px 0; color: #909399; font-size: 13px; max-width: 720px; }
.meta { color: #606266; font-size: 13px; }
.progress-box { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.progress-text { color: #909399; font-size: 12px; }
.tabs { background: #fff; border-radius: 12px; padding: 8px 16px 16px; }
.lesson-list { display: flex; flex-direction: column; }
.lesson-row { display: flex; align-items: center; gap: 14px; padding: 14px 6px; border-bottom: 1px solid #f0f2f5; cursor: pointer; }
.lesson-row:last-child { border-bottom: none; }
.lesson-row:hover { background: #f8fafc; }
.index { width: 28px; height: 28px; border-radius: 50%; background: #eef2ff; color: #409eff; display: flex; align-items: center; justify-content: center; font-weight: 600; font-size: 13px; }
.lesson-main { flex: 1; min-width: 0; }
.lesson-title { font-size: 14px; font-weight: 600; color: #303133; display: flex; align-items: center; gap: 8px; }
.lesson-meta { color: #909399; font-size: 12px; display: flex; gap: 16px; margin-top: 5px; }
.task-alert { margin-bottom: 8px; }
.task-line { display: flex; align-items: center; gap: 10px; margin-top: 6px; color: #e6a23c; font-size: 12px; }
.task-line .overdue { color: #f56c6c; font-weight: 600; }
.lesson-status { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }
.mini-bar { width: 90px; }
.go { color: #409eff; font-size: 13px; }
</style>
