<template>
  <view class="detail">
    <view class="head">
      <view class="head-name">{{ name }}</view>
      <view class="head-meta">已完成 {{ detail.completedCount || 0 }}/{{ detail.lessonCount || 0 }} 课时</view>
      <view class="head-progress">
        <view class="head-progress-bar" :style="{ width: (detail.progressPercent || 0) + '%' }"></view>
      </view>
    </view>

    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!lessons.length" class="empty">
      <text class="icon">📖</text>
      <text class="text">该课程暂无课时</text>
    </view>

    <view v-else class="card lessons">
      <view v-for="(l, i) in lessons" :key="l.id" class="lesson" @click="goLesson(l)">
        <view class="lesson-index">{{ l.completed ? '✓' : i + 1 }}</view>
        <view class="lesson-main">
          <view class="lesson-title ellipsis">{{ l.title }}</view>
          <view class="lesson-meta muted">
            {{ l.type === 1 ? '视频' : '图文' }}
            <text v-if="l.type === 1"> · {{ fmtDuration(l.duration) }}</text>
            <text v-if="l.completed" class="done"> · 已完成</text>
          </view>
        </view>
        <text class="lesson-arrow">›</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { courseLearningDetailApi } from '@/api'

const name = ref('')
const courseId = ref(null)
const detail = ref({})
const lessons = ref([])
const loading = ref(false)

onLoad((query) => {
  courseId.value = query.courseId
  name.value = decodeURIComponent(query.name || '')
  uni.setNavigationBarTitle({ title: name.value || '课程学习' })
  load()
})

async function load() {
  loading.value = true
  try {
    detail.value = await courseLearningDetailApi(courseId.value)
    lessons.value = (detail.value && detail.value.lessons) || []
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function fmtDuration(sec) {
  const s = sec || 0
  return `${Math.floor(s / 60)} 分 ${s % 60} 秒`
}

function goLesson(l) {
  uni.navigateTo({
    url: `/pages/lesson/lesson?lessonId=${l.id}&title=${encodeURIComponent(l.title)}`
  })
}
</script>

<style scoped>
.detail { padding-bottom: 40rpx; }
.head {
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  padding: 40rpx 40rpx 56rpx;
  color: #ffffff;
}
.head-name { font-size: 40rpx; font-weight: 700; }
.head-meta { font-size: 24rpx; opacity: 0.85; margin-top: 10rpx; }
.head-progress {
  height: 14rpx; border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.25);
  margin-top: 20rpx; overflow: hidden;
}
.head-progress-bar { height: 100%; background: #ffffff; border-radius: 999rpx; }
.lessons { margin-top: -20rpx; }
.lesson { display: flex; align-items: center; padding: 22rpx 0; border-bottom: 1rpx solid #f0f2f6; }
.lesson:last-child { border-bottom: none; }
.lesson-index {
  width: 52rpx; height: 52rpx; border-radius: 50%;
  background: #eef2ff; color: #3b5bfe;
  display: flex; align-items: center; justify-content: center;
  font-size: 24rpx; font-weight: 700; flex-shrink: 0;
}
.lesson-main { flex: 1; margin-left: 20rpx; min-width: 0; }
.lesson-title { font-size: 28rpx; font-weight: 500; }
.lesson-meta { font-size: 22rpx; margin-top: 4rpx; }
.lesson-meta .done { color: #16a34a; }
.lesson-arrow { font-size: 40rpx; color: #c3c9d4; }
</style>
