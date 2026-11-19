<template>
  <view class="home">
    <!-- 顶部问候 -->
    <view class="hero">
      <view class="hi">
        <text class="hello">{{ greeting }}，{{ auth.user?.realName || auth.user?.username || '同学' }}</text>
        <text class="sub-line">今天也要加油学习呀 💪</text>
      </view>
      <view class="avatar">{{ (auth.user?.realName || '学').slice(0, 1) }}</view>
    </view>

    <!-- 快捷入口 -->
    <view class="quick card">
      <view class="quick-item" @click="startDaily">
        <view class="q-icon" style="background:#eef2ff;color:#3b5bfe">练</view>
        <text>每日一练</text>
      </view>
      <view class="quick-item" @click="go('/pages/practice/practice')">
        <view class="q-icon" style="background:#f1ecff;color:#7c3aed">章</view>
        <text>章节练习</text>
      </view>
      <view class="quick-item" @click="go('/pages/favorite/favorite')">
        <view class="q-icon" style="background:#fff4e0;color:#d97706">藏</view>
        <text>我的收藏</text>
      </view>
      <view class="quick-item" @click="go('/pages/notification/notification')">
        <view class="q-icon" style="background:#feecec;color:#dc2626">
          <text>信</text>
          <text v-if="unread" class="badge">{{ unread > 99 ? '99+' : unread }}</text>
        </view>
        <text>消息通知</text>
      </view>
      <view class="quick-item" @click="go('/pages/recommend/recommend')">
        <view class="q-icon" style="background:#eef2ff;color:#3b5bfe">荐</view>
        <text>智能推荐</text>
      </view>
      <view class="quick-item" @click="go('/pages/report/report')">
        <view class="q-icon" style="background:#e9f9ef;color:#16a34a">报</view>
        <text>学情报告</text>
      </view>
      <view class="quick-item" @click="go('/pages/class/join')">
        <view class="q-icon" style="background:#fff4e0;color:#d97706">班</view>
        <text>加入班级</text>
      </view>
      <view class="quick-item" @click="checkIn">
        <view class="q-icon" style="background:#e9f9ef;color:#16a34a">签</view>
        <text>每日签到</text>
      </view>
      <view class="quick-item" @click="go('/pages/course/course')">
        <view class="q-icon" style="background:#f1ecff;color:#7c3aed">课</view>
        <text>课程学习</text>
      </view>
      <view class="quick-item" @click="go('/pages/growth/growth')">
        <view class="q-icon" style="background:#eef2ff;color:#3b5bfe">长</view>
        <text>成长中心</text>
      </view>
    </view>

    <!-- 我的试卷 -->
    <view class="section-head">
      <text class="sec-title">我的试卷</text>
      <text class="sec-count" v-if="papers.length">{{ papers.length }} 份</text>
    </view>

    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!papers.length" class="empty">
      <text class="icon">📄</text>
      <text class="text">暂无已发布的试卷</text>
      <text class="text sub">请先通过邀请码加入班级</text>
    </view>
    <view v-else>
      <view class="paper-card card" v-for="p in papers" :key="p.id" @click="goPaper(p)">
        <view class="between">
          <view class="paper-name ellipsis">{{ p.paperName }}</view>
          <text :class="['tag', p.paperType === 2 ? 'tag-red' : 'tag-blue']">
            {{ p.paperType === 2 ? '考试' : '练习' }}
          </text>
        </view>
        <view class="meta">
          <text class="muted">总分 {{ fmtScore(p.totalScore) }} 分</text>
          <text class="muted" v-if="p.limitMinutes"> · 限时 {{ p.limitMinutes }} 分钟</text>
        </view>
        <view class="meta sub" v-if="p.startTime">
          {{ (p.startTime || '').slice(0, 10) }} ~ {{ (p.endTime || '').slice(0, 10) }}
        </view>
        <view class="go-btn">
          <text>去答题</text>
          <text class="arrow">›</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { startDailyPracticeApi, studentPaperListApi, unreadCountApi, checkInApi } from '@/api'
import { useAuth } from '@/store/auth'
import { fmtScore } from '@/utils'

const auth = useAuth()
const papers = ref([])
const loading = ref(false)
const unread = ref(0)
const dailyLoading = ref(false)
const checkingIn = ref(false)

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

async function load() {
  loading.value = true
  try {
    papers.value = (await studentPaperListApi()) || []
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function go(url) {
  uni.navigateTo({ url })
}

function goPaper(p) {
  uni.navigateTo({ url: `/pages/paper/detail?paperId=${p.id}` })
}

async function loadUnread() {
  try {
    unread.value = (await unreadCountApi()) || 0
  } catch (e) {
    unread.value = 0
  }
}

async function checkIn() {
  if (checkingIn.value) return
  checkingIn.value = true
  try {
    const acc = await checkInApi()
    uni.showToast({ title: `签到成功，连续 ${acc.streakDays} 天`, icon: 'none' })
  } catch (e) {
    uni.showToast({ title: e.message || '签到失败', icon: 'none' })
  } finally {
    checkingIn.value = false
  }
}

async function startDaily() {
  if (dailyLoading.value) return
  dailyLoading.value = true
  try {
    const paper = await startDailyPracticeApi()
    uni.navigateTo({
      url: `/pages/exam/exam?paperId=${paper.id}&paperName=${encodeURIComponent(
        paper.paperName || '每日一练'
      )}&limit=${paper.limitMinutes || 0}`
    })
  } catch (e) {
    uni.showToast({ title: e.message || '生成练习失败', icon: 'none' })
  } finally {
    dailyLoading.value = false
  }
}

onShow(() => {
  if (!auth.isLogin) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  load()
  loadUnread()
})
</script>

<style scoped>
.home {
  padding-bottom: 40rpx;
}
.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  padding: 40rpx 40rpx 64rpx;
  color: #ffffff;
}
.hi {
  display: flex;
  flex-direction: column;
}
.hello {
  font-size: 40rpx;
  font-weight: 700;
}
.sub-line {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.78);
  margin-top: 10rpx;
}
.avatar {
  width: 96rpx;
  height: 96rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 44rpx;
  font-weight: 700;
}

.quick {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-start;
  margin-top: -40rpx;
  padding: 28rpx 8rpx 8rpx;
}
.quick-item {
  width: 25%;
  display: flex;
  flex-direction: column;
  align-items: center;
  font-size: 24rpx;
  color: #1f2430;
  margin-bottom: 20rpx;
}
.q-icon {
  position: relative;
  width: 88rpx;
  height: 88rpx;
  border-radius: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36rpx;
  font-weight: 700;
  margin-bottom: 14rpx;
}
.badge {
  position: absolute;
  top: -10rpx;
  right: -14rpx;
  min-width: 32rpx;
  height: 32rpx;
  padding: 0 8rpx;
  border-radius: 999rpx;
  background: #ef4444;
  color: #ffffff;
  font-size: 20rpx;
  font-weight: 600;
  line-height: 32rpx;
  text-align: center;
}

.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 24rpx 28rpx 20rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
}
.sec-count {
  font-size: 24rpx;
  color: #9aa0b5;
}

.paper-card {
  position: relative;
}
.paper-name {
  font-size: 32rpx;
  font-weight: 600;
  max-width: 480rpx;
}
.meta {
  margin-top: 12rpx;
  font-size: 24rpx;
}
.go-btn {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  margin-top: 20rpx;
  color: #3b5bfe;
  font-size: 26rpx;
  font-weight: 600;
}
.arrow {
  font-size: 34rpx;
  margin-left: 4rpx;
}
</style>
