<template>
  <view class="rank">
    <view class="tabs card">
      <view
        v-for="t in tabs"
        :key="t.value"
        class="tab"
        :class="{ active: type === t.value }"
        @click="switchType(t.value)"
      >
        {{ t.label }}
      </view>
    </view>

    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!list.length" class="empty">
      <text class="icon">🏆</text>
      <text class="text">暂无排行数据</text>
    </view>

    <view v-else class="card list">
      <view v-for="item in list" :key="item.userId" class="rank-row">
        <text :class="['rank-no', 'no-' + item.rank]">{{ item.rank }}</text>
        <view class="avatar">{{ (item.realName || item.username || '?').slice(0, 1) }}</view>
        <view class="user">
          <text class="name ellipsis">{{ item.realName || item.username || '-' }}</text>
          <text class="muted sub">连续签到 {{ item.streakDays }} 天 · Lv{{ item.level }} {{ item.levelName }}</text>
        </view>
        <text class="pts">{{ item.points }} 分</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { leaderboardApi } from '@/api'

const tabs = [
  { label: '总榜', value: 'total' },
  { label: '周榜', value: 'weekly' },
  { label: '月榜', value: 'monthly' }
]
const type = ref('total')
const list = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    list.value = (await leaderboardApi(type.value)) || []
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function switchType(v) {
  if (type.value === v) return
  type.value = v
  load()
}

onShow(load)
</script>

<style scoped>
.rank { padding-top: 24rpx; padding-bottom: 40rpx; }
.tabs { display: flex; }
.tab {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  font-size: 28rpx;
  color: #6b7280;
  border-radius: 12rpx;
}
.tab.active { background: #eef2ff; color: #3b5bfe; font-weight: 700; }
.list { padding: 8rpx 24rpx; }
.rank-row { display: flex; align-items: center; padding: 22rpx 0; border-bottom: 1rpx solid #f0f2f6; }
.rank-row:last-child { border-bottom: none; }
.rank-no { width: 52rpx; text-align: center; font-size: 30rpx; font-weight: 800; color: #9aa0b5; }
.no-1 { color: #f59e0b; }
.no-2 { color: #9ca3af; }
.no-3 { color: #d97706; }
.avatar {
  width: 72rpx; height: 72rpx; border-radius: 50%;
  background: #eef2ff; color: #3b5bfe;
  display: flex; align-items: center; justify-content: center;
  font-size: 30rpx; font-weight: 700; margin: 0 20rpx 0 12rpx; flex-shrink: 0;
}
.user { flex: 1; display: flex; flex-direction: column; min-width: 0; }
.name { font-size: 28rpx; font-weight: 600; max-width: 320rpx; }
.sub { font-size: 22rpx; margin-top: 4rpx; }
.pts { font-size: 30rpx; font-weight: 700; color: #3b5bfe; }
</style>
