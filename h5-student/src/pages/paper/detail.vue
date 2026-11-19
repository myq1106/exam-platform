<template>
  <view class="paper-detail">
    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>

    <template v-else-if="paper">
      <view class="head card">
        <view class="title">{{ paper.paperName }}</view>
        <view class="row" style="margin-top: 16rpx">
          <text :class="['tag', paper.paperType === 2 ? 'tag-red' : 'tag-blue']">
            {{ paper.paperType === 2 ? '考试' : '练习' }}
          </text>
          <text class="tag tag-gray" style="margin-left: 12rpx">总分 {{ fmtScore(paper.totalScore) }} 分</text>
          <text class="tag tag-gray" style="margin-left: 12rpx" v-if="paper.limitMinutes">
            限时 {{ paper.limitMinutes }} 分钟
          </text>
        </view>
      </view>

      <view class="info card">
        <view class="info-row">
          <text class="k">开放时间</text>
          <text class="v">{{ paper.startTime ? paper.startTime.slice(0, 16) : '不限' }}</text>
        </view>
        <view class="info-row">
          <text class="k">截止时间</text>
          <text class="v">{{ paper.endTime ? paper.endTime.slice(0, 16) : '不限' }}</text>
        </view>
        <view class="info-row">
          <text class="k">题目数量</text>
          <text class="v">{{ paper.questions?.length || 0 }} 题</text>
        </view>
        <view class="info-row">
          <text class="k">题型分布</text>
          <view class="v type-dists">
            <text v-for="t in typeDist" :key="t.label" class="tag tag-gray" style="margin: 0 8rpx 0 0">
              {{ t.label }} {{ t.count }} 题
            </text>
          </view>
        </view>
        <view class="info-row" v-if="paper.allowRetake === 1">
          <text class="k">重考规则</text>
          <text class="v">允许重考</text>
        </view>
      </view>

      <view class="notice" v-if="paper.limitMinutes">
        考试限时 {{ paper.limitMinutes }} 分钟，进入后开始计时，请合理安排时间。
      </view>

      <view class="footer">
        <button class="btn btn-primary" @click="start">开始答题</button>
      </view>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { paperDetailApi } from '@/api'
import { fmtScore, typeInfo } from '@/utils'

const loading = ref(false)
const paper = ref(null)

const typeDist = computed(() => {
  const qs = paper.value?.questions || []
  const map = {}
  qs.forEach((q) => {
    const key = q.questionType
    if (!map[key]) map[key] = 0
    map[key]++
  })
  return Object.entries(map).map(([k, count]) => ({ ...typeInfo(Number(k)), count }))
})

async function load(id) {
  loading.value = true
  try {
    paper.value = await paperDetailApi(id)
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function start() {
  uni.navigateTo({
    url: `/pages/exam/exam?paperId=${paper.value.id}&paperName=${encodeURIComponent(paper.value.paperName)}&limit=${paper.value.limitMinutes || 0}`
  })
}

onLoad((options) => {
  if (options.paperId) load(options.paperId)
})
</script>

<style scoped>
.paper-detail {
  padding-top: 24rpx;
  padding-bottom: 160rpx;
}
.title {
  font-size: 36rpx;
  font-weight: 700;
  line-height: 1.4;
}
.info-row {
  display: flex;
  align-items: flex-start;
  padding: 16rpx 0;
  border-bottom: 1rpx solid #f0f2f6;
}
.info-row:last-child {
  border-bottom: none;
}
.k {
  width: 160rpx;
  color: #6b7280;
  font-size: 26rpx;
  flex-shrink: 0;
}
.v {
  flex: 1;
  font-size: 26rpx;
  color: #1f2430;
}
.type-dists {
  display: flex;
  flex-wrap: wrap;
}
.notice {
  margin: 8rpx 24rpx 24rpx;
  background: #fff4e0;
  color: #d97706;
  border-radius: 16rpx;
  padding: 20rpx 24rpx;
  font-size: 24rpx;
}
.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 20rpx 40rpx calc(20rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -4rpx 24rpx rgba(31, 41, 55, 0.06);
}
</style>
