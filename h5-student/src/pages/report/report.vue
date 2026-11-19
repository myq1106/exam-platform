<template>
  <view class="report">
    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>

    <template v-else-if="report">
      <!-- 概览 -->
      <view class="overview card">
        <view class="ov-name">{{ report.studentName || report.studentUsername }}</view>
        <view class="ov-stats">
          <view class="stat">
            <text class="stat-num">{{ report.attemptCount ?? 0 }}</text>
            <text class="stat-label">答题次数</text>
          </view>
          <view class="stat">
            <text class="stat-num">{{ report.paperCount ?? 0 }}</text>
            <text class="stat-label">参与试卷</text>
          </view>
          <view class="stat">
            <text class="stat-num">{{ fmtScore(report.avgScore) }}</text>
            <text class="stat-label">平均分</text>
          </view>
          <view class="stat">
            <text class="stat-num">{{ fmtScore(report.passRate) }}%</text>
            <text class="stat-label">及格率</text>
          </view>
        </view>
      </view>

      <!-- 知识点掌握度 -->
      <view class="section-head"><text class="sec-title">知识点掌握度</text></view>

      <view class="card">
        <view v-if="!report.knowledgeMastery?.length" class="empty-inner">
          <text class="muted">暂无知识点作答数据</text>
        </view>
        <view v-else>
          <view class="km-item" v-for="k in report.knowledgeMastery" :key="k.knowledgeId">
            <view class="between">
              <text class="km-name">{{ k.knowledgeName }}</text>
              <text class="km-rate" :style="{ color: rateColor(k.masteryRate) }">{{ fmtScore(k.masteryRate) }}%</text>
            </view>
            <view class="km-bar">
              <view class="km-fill" :style="{ width: clampRate(k.masteryRate) + '%', background: rateColor(k.masteryRate) }"></view>
            </view>
            <view class="km-sub muted">作答 {{ k.totalCount }} 题 · 答对 {{ k.correctCount }} 题</view>
          </view>
        </view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { studentReportApi } from '@/api'
import { useAuth } from '@/store/auth'
import { fmtScore } from '@/utils'

const auth = useAuth()
const report = ref(null)
const loading = ref(false)

function clampRate(v) {
  const n = Number(v) || 0
  return Math.max(0, Math.min(100, n))
}
function rateColor(v) {
  const n = Number(v) || 0
  if (n >= 80) return '#22c55e'
  if (n >= 60) return '#f59e0b'
  return '#ef4444'
}

async function load() {
  loading.value = true
  try {
    report.value = await studentReportApi(auth.user.id)
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

onShow(() => {
  if (auth.user?.id) load()
})
</script>

<style scoped>
.report {
  padding-top: 24rpx;
  padding-bottom: 40rpx;
}
.ov-name {
  font-size: 34rpx;
  font-weight: 700;
  margin-bottom: 28rpx;
}
.ov-stats {
  display: flex;
}
.stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.stat-num {
  font-size: 40rpx;
  font-weight: 700;
  color: #3b5bfe;
  line-height: 1.2;
}
.stat-label {
  font-size: 22rpx;
  color: #9aa0b5;
  margin-top: 8rpx;
}
.section-head {
  padding: 16rpx 28rpx 20rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
}
.empty-inner {
  padding: 60rpx 0;
  text-align: center;
  font-size: 26rpx;
}
.km-item {
  padding: 20rpx 0;
  border-bottom: 1rpx solid #f0f2f6;
}
.km-item:last-child {
  border-bottom: none;
}
.km-name {
  font-size: 28rpx;
  font-weight: 600;
}
.km-rate {
  font-size: 28rpx;
  font-weight: 700;
}
.km-bar {
  height: 16rpx;
  border-radius: 999rpx;
  background: #f0f2f6;
  margin: 16rpx 0 10rpx;
  overflow: hidden;
}
.km-fill {
  height: 100%;
  border-radius: 999rpx;
}
.km-sub {
  font-size: 22rpx;
}
</style>
