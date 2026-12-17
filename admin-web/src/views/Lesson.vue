<template>
  <div class="lesson-page" v-loading="loading">
    <el-page-header class="back" @back="goBack">
      <template #content>
        <span class="page-title">{{ lesson?.title || '课时学习' }}</span>
        <el-tag v-if="lesson" size="small" :type="lesson.type === 1 ? 'primary' : 'success'" style="margin-left: 10px">
          {{ lesson.type === 1 ? '视频' : '图文' }}
        </el-tag>
      </template>
    </el-page-header>

    <template v-if="lesson">
      <el-card v-if="externalJumped" shadow="never" class="external-card">
        <el-empty description="该课时的视频在中国大学MOOC平台，已在新标签页打开">
          <el-button type="primary" @click="openExternal(externalUrl)">打开中国大学MOOC课程</el-button>
        </el-empty>
      </el-card>

      <el-card v-else-if="lesson.type === 1" shadow="never" class="video-card">
        <video
          v-if="lesson.videoUrl"
          ref="videoRef"
          :src="lesson.videoUrl"
          class="video"
          controls
          @loadedmetadata="onLoadedMetadata"
          @timeupdate="onTimeUpdate"
          @ended="onEnded"
        ></video>
        <el-empty v-else description="该课时暂未上传视频" />
        <div class="video-tip">
          <span v-if="resumedAt">已从上次位置 {{ resumeText }} 继续播放 · </span>
          已观看 {{ watchedText }}，看完后点击下方「标记完成」即可记录学习进度。
        </div>
      </el-card>

      <el-card v-else shadow="never" class="article-card">
        <div v-if="lesson.content" class="article" v-html="lesson.content"></div>
        <el-empty v-else description="暂无图文内容" />
      </el-card>

      <el-card shadow="never" class="foot-card">
        <div class="foot-status">
          <el-tag v-if="lesson.completed" type="success">已完成本课时</el-tag>
          <span v-else class="muted">学习完成后点击右侧按钮，系统会记录你的学习进度与时长。</span>
        </div>
        <div class="foot-actions">
          <el-button @click="goBack">返回课程</el-button>
          <el-button type="primary" :loading="submitting" :disabled="lesson.completed" @click="complete">
            {{ lesson.completed ? '已完成' : '标记完成' }}
          </el-button>
        </div>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getLessonDetail, reportLearningProgress } from '@/api'

const route = useRoute()
const router = useRouter()

const lesson = ref(null)
const loading = ref(false)
const submitting = ref(false)
const watchedSeconds = ref(0)
const reportedSeconds = ref(0)
const videoRef = ref(null)
const resumedAt = ref(0)
const externalJumped = ref(false)
const externalUrl = ref('')
let timer = null

/** 视频地址为外部课程页（非视频文件）时，判定为需要跳转的中国大学MOOC课时 */
function isExternalCourseUrl(url) {
  const value = String(url || '')
  if (!/^https?:\/\//i.test(value)) return false
  return !/\.(mp4|webm|ogg|ogv|m3u8|mov|flv)(\?.*)?$/i.test(value)
}

const watchedText = computed(() => formatSeconds(watchedSeconds.value))
const resumeText = computed(() => formatSeconds(resumedAt.value))

function formatSeconds(value) {
  const seconds = Math.max(0, Math.round(value || 0))
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${m} 分 ${s} 秒`
}

onMounted(async () => {
  await load()
  // 已跳转外部 MOOC 课程的课时不再统计学习时长
  if (externalJumped.value) return
  timer = setInterval(reportWatch, 30000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  if (!externalJumped.value) reportWatch()
})

async function load() {
  loading.value = true
  try {
    lesson.value = await getLessonDetail(route.params.lessonId)
    const url = lesson.value?.videoUrl || ''
    if (lesson.value?.type === 1 && isExternalCourseUrl(url)) {
      externalUrl.value = url
      externalJumped.value = true
      ElMessage.info('正在新标签页打开中国大学MOOC课程…')
      openExternal(url)
    }
  } finally {
    loading.value = false
  }
}

/** 用 a[target=_blank] 打开外部课程页，避免 iframe 内跳转被 X-Frame-Options 拦截成空白 */
function openExternal(url) {
  if (!url) return
  const link = document.createElement('a')
  link.href = url
  link.target = '_blank'
  link.rel = 'noopener noreferrer'
  document.body.appendChild(link)
  link.click()
  link.remove()
}

/**
 * 视频元数据加载完成后，跳转到上次观看位置，实现断点续播。
 */
function onLoadedMetadata(e) {
  const video = e.target
  const saved = Number(lesson.value?.positionSeconds || 0)
  if (!video || lesson.value?.completed || saved < 5) return
  if (video.duration && saved >= video.duration - 5) return
  video.currentTime = saved
  resumedAt.value = saved
  watchedSeconds.value = saved
  reportedSeconds.value = saved
  ElMessage.info(`已从上次观看位置 ${formatSeconds(saved)} 继续播放`)
}

function onTimeUpdate(e) {
  const t = e.target && e.target.currentTime
  if (t != null) watchedSeconds.value = t
}

function onEnded() {
  if (lesson.value && !lesson.value.completed) complete()
}

/**
 * 每 30 秒上报一次观看时长，避免用户中途离开丢失学习记录。
 */
async function reportWatch() {
  if (!lesson.value || lesson.value.type !== 1 || lesson.value.completed) return
  const seconds = Math.round(watchedSeconds.value)
  const delta = seconds - reportedSeconds.value
  if (delta <= 5) return
  const progress = lesson.value.duration
    ? Math.min(99, Math.round((seconds / lesson.value.duration) * 100))
    : Math.min(99, Math.round((seconds / 300) * 100))
  try {
    await reportLearningProgress({ lessonId: lesson.value.id, progress, watchedSeconds: delta, positionSeconds: seconds })
    reportedSeconds.value = seconds
    lesson.value.progress = progress
    lesson.value.positionSeconds = seconds
  } catch (e) {
    // 上报失败不打断学习，下次定时重试
  }
}

async function complete() {
  if (!lesson.value || submitting.value || lesson.value.completed) return
  submitting.value = true
  try {
    const seconds = Math.round(watchedSeconds.value)
    const watched = seconds > 0 ? seconds : (lesson.value.duration || 0)
    await reportLearningProgress({ lessonId: lesson.value.id, progress: 100, watchedSeconds: watched, positionSeconds: 0 })
    lesson.value.completed = true
    lesson.value.progress = 100
    lesson.value.positionSeconds = 0
    ElMessage.success('已完成本课时')
  } finally {
    submitting.value = false
  }
}

function goBack() {
  if (lesson.value?.courseId) {
    router.push(`/study/${lesson.value.courseId}`)
  } else {
    router.push('/study')
  }
}
</script>

<style scoped>
.lesson-page { display: flex; flex-direction: column; gap: 16px; }
.back { background: transparent; }
.page-title { font-size: 16px; font-weight: 600; }
.video-card { border-radius: 12px; }
.video { width: 100%; max-height: 540px; background: #000; border-radius: 8px; }
.video-tip { color: #909399; font-size: 12px; margin-top: 10px; }
.article-card { border-radius: 12px; }
.article { line-height: 1.9; color: #303133; font-size: 14px; }
.article :deep(img) { max-width: 100%; }
.article :deep(pre) { background: #f6f8fa; padding: 12px; border-radius: 6px; overflow-x: auto; }
.foot-card { border-radius: 12px; }
.foot-card :deep(.el-card__body) { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.muted { color: #909399; font-size: 13px; }
.foot-actions { display: flex; gap: 10px; }
.external-card { border-radius: 12px; }
.external-card :deep(.el-empty) { padding: 40px 0; }
</style>
