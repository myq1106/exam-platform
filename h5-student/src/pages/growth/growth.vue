<template>
  <view class="growth">
    <!-- 顶部：等级 + 积分 -->
    <view class="hero">
      <view class="level-badge">Lv{{ account.level }}</view>
      <view class="level-name">{{ account.levelName }}</view>
      <view class="points">{{ account.points }} <text class="points-unit">积分</text></view>
      <view class="progress">
        <view class="progress-bar" :style="{ width: (account.levelProgress || 0) + '%' }"></view>
      </view>
      <text class="progress-text">
        {{ account.nextLevelPoints ? `再获得 ${account.nextLevelPoints - account.points} 积分升级` : '已达最高等级' }}
      </text>
    </view>

    <!-- 签到 -->
    <view class="card checkin">
      <view class="checkin-left">
        <text class="checkin-title">每日签到</text>
        <text class="muted checkin-sub">已连续 {{ account.streakDays || 0 }} 天 · 累计 {{ account.totalCheckInDays || 0 }} 天</text>
      </view>
      <button
        class="btn btn-primary checkin-btn"
        :class="{ 'checkin-done': account.todayCheckedIn }"
        :loading="checkingIn"
        :disabled="checkingIn || account.todayCheckedIn"
        @click="onCheckIn"
      >
        {{ account.todayCheckedIn ? '已签到' : '签到' }}
      </button>
    </view>

    <!-- 学习时长 -->
    <view class="card">
      <view class="sec-title">学习时长</view>
      <view class="dur-row">
        <view class="dur-item">
          <text class="dur-num">{{ fmtMin(duration.todaySeconds) }}</text>
          <text class="muted dur-label">今日(分钟)</text>
        </view>
        <view class="dur-item">
          <text class="dur-num">{{ fmtMin(duration.totalSeconds) }}</text>
          <text class="muted dur-label">累计(分钟)</text>
        </view>
        <view class="dur-item">
          <text class="dur-num">{{ account.maxStreakDays || 0 }}</text>
          <text class="muted dur-label">最长连续(天)</text>
        </view>
      </view>
      <view class="trend" v-if="duration.trend && duration.trend.length">
        <view v-for="(d, i) in duration.trend" :key="i" class="trend-col">
          <view class="trend-bar-wrap">
            <view class="trend-bar" :style="{ height: barHeight(d.seconds) }"></view>
          </view>
          <text class="trend-date">{{ (d.date || '').slice(5) }}</text>
        </view>
      </view>
    </view>

    <!-- 排行榜入口 -->
    <view class="card rank-entry" @click="go('/pages/rank/rank')">
      <view>
        <text class="sec-title">积分排行榜</text>
        <text class="muted rank-sub">看看谁是最强学霸</text>
      </view>
      <text class="arrow">›</text>
    </view>

    <!-- 成就墙 -->
    <view class="card">
      <view class="sec-title">我的成就 <text class="muted ach-count">{{ unlockedCount }}/{{ achievements.length }}</text></view>
      <view v-if="!achievements.length" class="empty small"><text class="text">暂无成就</text></view>
      <view v-else class="ach-grid">
        <view v-for="a in achievements" :key="a.id" class="ach-item" :class="{ locked: !a.unlocked }">
          <text class="ach-icon">{{ a.icon || '🏅' }}</text>
          <text class="ach-name">{{ a.name }}</text>
        </view>
      </view>
    </view>

    <!-- 积分明细 -->
    <view class="card">
      <view class="sec-title">积分明细</view>
      <view v-if="!logs.length" class="empty small"><text class="text">暂无积分记录</text></view>
      <view v-for="l in logs" :key="l.id" class="log-row">
        <view class="log-desc">
          <text class="log-title">{{ l.description }}</text>
          <text class="muted log-time">{{ (l.createTime || '').slice(0, 16) }}</text>
        </view>
        <text :class="['log-points', l.points > 0 ? 'plus' : 'minus']">{{ l.points > 0 ? '+' : '' }}{{ l.points }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { myPointsApi, checkInApi, achievementsApi, pointsLogApi, studyDurationApi } from '@/api'

const account = ref({ level: 1, levelName: '青铜', points: 0, streakDays: 0, maxStreakDays: 0, totalCheckInDays: 0, todayCheckedIn: false, levelProgress: 0, nextLevelPoints: null })
const achievements = ref([])
const logs = ref([])
const duration = ref({ totalSeconds: 0, todaySeconds: 0, trend: [] })
const checkingIn = ref(false)

const unlockedCount = computed(() => achievements.value.filter((a) => a.unlocked).length)

async function load() {
  try {
    const [acc, ach, dur, logPage] = await Promise.all([
      myPointsApi(),
      achievementsApi(),
      studyDurationApi(7),
      pointsLogApi({ pageNum: 1, pageSize: 10 })
    ])
    account.value = acc || account.value
    achievements.value = ach || []
    duration.value = dur || duration.value
    logs.value = (logPage && logPage.records) || []
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  }
}

async function onCheckIn() {
  if (checkingIn.value || account.value.todayCheckedIn) return
  checkingIn.value = true
  try {
    const acc = await checkInApi()
    account.value = acc
    uni.showToast({ title: `签到成功，连续 ${acc.streakDays} 天`, icon: 'none' })
    load()
  } catch (e) {
    uni.showToast({ title: e.message || '签到失败', icon: 'none' })
  } finally {
    checkingIn.value = false
  }
}

function fmtMin(seconds) {
  return Math.round((seconds || 0) / 60)
}

function barHeight(seconds) {
  const max = Math.max(...(duration.value.trend || []).map((d) => d.seconds || 0), 60)
  const h = Math.round(((seconds || 0) / max) * 100)
  return (h < 4 ? 4 : h) + 'rpx'
}

function go(url) {
  uni.navigateTo({ url })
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
.growth { padding-bottom: 40rpx; }
.hero {
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  padding: 40rpx 40rpx 48rpx;
  color: #ffffff;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.level-badge {
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: 700;
}
.level-name { font-size: 28rpx; margin-top: 14rpx; }
.points { font-size: 64rpx; font-weight: 800; margin-top: 8rpx; }
.points-unit { font-size: 24rpx; font-weight: 500; opacity: 0.85; }
.progress {
  width: 60%;
  height: 14rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.25);
  margin-top: 20rpx;
  overflow: hidden;
}
.progress-bar { height: 100%; background: #ffffff; border-radius: 999rpx; }
.progress-text { font-size: 22rpx; opacity: 0.85; margin-top: 12rpx; }

.checkin { display: flex; align-items: center; margin-top: -20rpx; }
.checkin-left { flex: 1; display: flex; flex-direction: column; }
.checkin-title { font-size: 30rpx; font-weight: 700; }
.checkin-sub { font-size: 22rpx; margin-top: 6rpx; }
.checkin-btn { width: 180rpx; height: 72rpx; font-size: 26rpx; margin: 0; }
.checkin-done { background: #cbd5e1; color: #ffffff; }

.sec-title { font-size: 30rpx; font-weight: 700; margin-bottom: 20rpx; }
.dur-row { display: flex; justify-content: space-between; }
.dur-item { flex: 1; display: flex; flex-direction: column; align-items: center; }
.dur-num { font-size: 40rpx; font-weight: 700; color: #3b5bfe; }
.dur-label { font-size: 22rpx; margin-top: 4rpx; }
.trend { display: flex; align-items: flex-end; gap: 12rpx; margin-top: 24rpx; height: 120rpx; }
.trend-col { flex: 1; display: flex; flex-direction: column; align-items: center; height: 100%; justify-content: flex-end; }
.trend-bar-wrap { flex: 1; display: flex; align-items: flex-end; width: 100%; justify-content: center; }
.trend-bar { width: 28rpx; background: linear-gradient(180deg, #4f6bff, #3b5bfe); border-radius: 8rpx 8rpx 0 0; min-height: 4rpx; }
.trend-date { font-size: 20rpx; color: #9aa0b5; margin-top: 6rpx; }

.rank-entry { display: flex; align-items: center; justify-content: space-between; }
.rank-sub { font-size: 22rpx; display: block; margin-top: 4rpx; }
.arrow { font-size: 44rpx; color: #9aa0b5; }

.ach-count { font-size: 24rpx; margin-left: 8rpx; }
.ach-grid { display: flex; flex-wrap: wrap; gap: 20rpx; }
.ach-item {
  width: calc(25% - 15rpx);
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20rpx 0;
  border-radius: 16rpx;
  background: #f7f8fc;
}
.ach-item.locked { opacity: 0.4; filter: grayscale(1); }
.ach-icon { font-size: 52rpx; }
.ach-name { font-size: 22rpx; margin-top: 8rpx; color: #1f2430; }

.log-row { display: flex; align-items: center; padding: 16rpx 0; border-bottom: 1rpx solid #f0f2f6; }
.log-row:last-child { border-bottom: none; }
.log-desc { flex: 1; display: flex; flex-direction: column; }
.log-title { font-size: 26rpx; color: #1f2430; }
.log-time { font-size: 22rpx; margin-top: 2rpx; }
.log-points { font-size: 30rpx; font-weight: 700; }
.log-points.plus { color: #16a34a; }
.log-points.minus { color: #dc2626; }

.empty.small { padding: 40rpx 0; }
</style>
