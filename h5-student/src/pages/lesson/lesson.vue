<template>
  <view class="lesson-page">
    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>

    <template v-else-if="lesson">
      <view class="title-bar">
        <text class="title">{{ lesson.title }}</text>
        <text :class="['tag', lesson.type === 1 ? 'tag-blue' : 'tag-green']">{{ lesson.type === 1 ? '视频' : '图文' }}</text>
      </view>

      <!-- 视频课时 -->
      <view v-if="lesson.type === 1" class="video-wrap">
        <video
          :src="lesson.videoUrl"
          class="video"
          controls
          @timeupdate="onTimeUpdate"
          @ended="onEnded"
        />
      </view>

      <!-- 图文课时 -->
      <view v-else class="card article">
        <rich-text :nodes="lesson.content || '<p>暂无内容</p>'" />
      </view>

      <view class="card foot">
        <view class="foot-status muted">
          {{ lesson.completed ? '已完成本课时' : '学完点击下方按钮完成本课时' }}
        </view>
        <button
          class="btn btn-primary complete-btn"
          :class="{ 'btn-ghost': lesson.completed }"
          :loading="submitting"
          :disabled="submitting || lesson.completed"
          @click="complete"
        >
          {{ lesson.completed ? '已完成' : '标记完成' }}
        </button>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { lessonDetailApi, reportProgressApi } from '@/api'

const lesson = ref(null)
const loading = ref(false)
const submitting = ref(false)
const watchedSeconds = ref(0)

onLoad((query) => {
  uni.setNavigationBarTitle({ title: decodeURIComponent(query.title || '课时学习') })
  load(query.lessonId)
})

async function load(lessonId) {
  loading.value = true
  try {
    lesson.value = await lessonDetailApi(lessonId)
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function onTimeUpdate(e) {
  const t = e.detail && e.detail.currentTime
  if (t != null) watchedSeconds.value = Math.round(t)
}

function onEnded() {
  if (lesson.value && !lesson.value.completed) complete()
}

async function complete() {
  if (!lesson.value || submitting.value || lesson.value.completed) return
  submitting.value = true
  try {
    const watched = watchedSeconds.value > 0 ? watchedSeconds.value : (lesson.value.duration || 0)
    await reportProgressApi({ lessonId: lesson.value.id, progress: 100, watchedSeconds: watched })
    lesson.value.progress = 100
    lesson.value.completed = true
    uni.showToast({ title: '已完成本课时', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: e.message || '操作失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.lesson-page { padding-bottom: 40rpx; }
.title-bar { padding: 24rpx 28rpx; display: flex; align-items: center; gap: 16rpx; }
.title { font-size: 34rpx; font-weight: 700; flex: 1; }
.video-wrap { width: 100%; background: #000; }
.video { width: 100%; height: 420rpx; }
.article { min-height: 400rpx; }
.foot { display: flex; flex-direction: column; }
.foot-status { font-size: 24rpx; text-align: center; margin-bottom: 20rpx; }
.complete-btn { width: 100%; }
</style>
