<template>
  <view class="course-list">
    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!list.length" class="empty">
      <text class="icon">📚</text>
      <text class="text">暂无课程</text>
      <text class="text sub">请先通过邀请码加入班级</text>
    </view>

    <view v-else>
      <view class="card c-card" v-for="c in list" :key="c.courseId" @click="goDetail(c)">
        <view class="c-cover" :style="coverStyle(c)"><text class="c-cover-name">{{ c.courseName }}</text></view>
        <view class="c-body">
          <view class="c-name">{{ c.courseName }}</view>
          <view class="muted c-desc ellipsis">{{ c.description || '暂无课程简介' }}</view>
          <view class="c-meta">
            <text class="muted">教师：{{ c.teacherName || '-' }}</text>
            <text class="muted">{{ c.completedCount }}/{{ c.lessonCount }} 课时</text>
          </view>
          <view class="c-progress">
            <view class="c-progress-bar" :style="{ width: (c.progressPercent || 0) + '%' }"></view>
          </view>
          <view class="c-go">
            <text>去学习</text>
            <text class="arrow">›</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { myLearningCoursesApi } from '@/api'

const list = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    list.value = (await myLearningCoursesApi()) || []
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function coverStyle(c) {
  const colors = ['#4f6bff,#3b5bfe', '#22c55e,#16a34a', '#f59e0b,#d97706', '#8b5cf6,#7c3aed']
  const idx = (c.courseId || 0) % colors.length
  return { background: `linear-gradient(135deg, ${colors[idx]})` }
}

function goDetail(c) {
  uni.navigateTo({ url: `/pages/course/detail?courseId=${c.courseId}&name=${encodeURIComponent(c.courseName)}` })
}

onShow(() => {
  if (!uni.getStorageSync('token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  load()
})
</script>

<style scoped>
.course-list { padding-top: 24rpx; padding-bottom: 40rpx; }
.c-card { padding: 0; overflow: hidden; }
.c-cover {
  height: 140rpx;
  display: flex;
  align-items: flex-end;
  padding: 24rpx;
}
.c-cover-name { color: rgba(255, 255, 255, 0.9); font-size: 26rpx; letter-spacing: 2rpx; }
.c-body { padding: 24rpx; }
.c-name { font-size: 32rpx; font-weight: 700; }
.c-desc { font-size: 24rpx; margin-top: 8rpx; }
.c-meta { display: flex; justify-content: space-between; font-size: 24rpx; margin-top: 12rpx; }
.c-progress { height: 12rpx; border-radius: 999rpx; background: #eef0f6; margin-top: 16rpx; overflow: hidden; }
.c-progress-bar { height: 100%; background: linear-gradient(90deg, #4f6bff, #3b5bfe); border-radius: 999rpx; }
.c-go {
  display: flex; align-items: center; justify-content: flex-end;
  margin-top: 16rpx; color: #3b5bfe; font-size: 26rpx; font-weight: 600;
}
.arrow { font-size: 34rpx; margin-left: 4rpx; }
</style>
