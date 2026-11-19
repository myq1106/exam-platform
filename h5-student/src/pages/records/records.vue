<template>
  <view class="records">
    <view v-if="loading && !list.length" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!list.length" class="empty">
      <text class="icon">🗂️</text>
      <text class="text">还没有答题记录</text>
      <text class="text sub">快去完成一份试卷吧</text>
    </view>

    <view v-else>
      <view class="record-card card" v-for="r in list" :key="r.id" @click="goDetail(r)">
        <view class="between">
          <view class="r-name ellipsis">{{ r.paperName }}</view>
          <text :class="['tag', statusInfo(r.status).tag]">{{ statusInfo(r.status).label }}</text>
        </view>
        <view class="r-scores">
          <view class="score-block">
            <text class="score-num">{{ fmtScore(r.totalScore) }}</text>
            <text class="score-label">总分</text>
          </view>
          <view class="score-block">
            <text class="score-num small">{{ fmtScore(r.objectiveScore) }}</text>
            <text class="score-label">客观题</text>
          </view>
          <view class="score-block">
            <text class="score-num small">{{ fmtScore(r.subjectiveScore) }}</text>
            <text class="score-label">主观题</text>
          </view>
        </view>
        <view class="r-time muted">交卷时间：{{ r.submitTime || '--' }}</view>
      </view>

      <view class="load-more muted" v-if="list.length < total">上拉加载更多…</view>
      <view class="load-more muted" v-else-if="list.length">已经到底啦</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onReachBottom, onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { myRecordsApi } from '@/api'
import { fmtScore, statusInfo } from '@/utils'

const list = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(false)

async function load(reset) {
  if (reset) pageNum.value = 1
  loading.value = true
  try {
    const data = await myRecordsApi({ pageNum: pageNum.value, pageSize })
    const records = (data && data.records) || []
    list.value = reset ? records : list.value.concat(records)
    total.value = data ? Number(data.total || 0) : 0
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function goDetail(r) {
  uni.navigateTo({ url: `/pages/record/detail?recordId=${r.id}` })
}

onShow(() => {
  load(true)
})

onReachBottom(() => {
  if (list.value.length >= total.value || loading.value) return
  pageNum.value++
  load(false)
})

onPullDownRefresh(async () => {
  await load(true)
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.records {
  padding-top: 24rpx;
  padding-bottom: 40rpx;
}
.record-card {
  display: flex;
  flex-direction: column;
}
.r-name {
  font-size: 30rpx;
  font-weight: 600;
  max-width: 460rpx;
}
.r-scores {
  display: flex;
  gap: 48rpx;
  margin: 24rpx 0 16rpx;
}
.score-block {
  display: flex;
  flex-direction: column;
}
.score-num {
  font-size: 40rpx;
  font-weight: 700;
  color: #3b5bfe;
  line-height: 1.2;
}
.score-num.small {
  font-size: 30rpx;
  color: #1f2430;
}
.score-label {
  font-size: 22rpx;
  color: #9aa0b5;
}
.r-time {
  font-size: 24rpx;
}
.load-more {
  text-align: center;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
