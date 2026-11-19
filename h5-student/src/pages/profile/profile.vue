<template>
  <view class="profile">
    <!-- 用户信息 -->
    <view class="user-card">
      <view class="avatar">{{ (auth.user?.realName || '学').slice(0, 1) }}</view>
      <view class="u-info">
        <text class="u-name">{{ auth.user?.realName || auth.user?.username }}</text>
        <text class="u-acc">{{ auth.user?.username }}</text>
      </view>
      <text class="tag tag-blue">{{ auth.isStudent ? '学生' : '其他' }}</text>
    </view>

    <!-- 功能入口 -->
    <view class="menu card">
      <view class="menu-item" @click="go('/pages/report/report')">
        <text class="m-icon" style="background:#e9f9ef;color:#16a34a">报</text>
        <text class="m-label">学情报告</text>
        <text class="m-arrow">›</text>
      </view>
      <view class="menu-item" @click="go('/pages/recommend/recommend')">
        <text class="m-icon" style="background:#eef2ff;color:#3b5bfe">荐</text>
        <text class="m-label">智能推荐</text>
        <text class="m-arrow">›</text>
      </view>
      <view class="menu-item" @click="go('/pages/class/join')">
        <text class="m-icon" style="background:#fff4e0;color:#d97706">班</text>
        <text class="m-label">加入班级</text>
        <text class="m-arrow">›</text>
      </view>
      <view class="menu-item" @click="go('/pages/favorite/favorite')">
        <text class="m-icon" style="background:#fff4e0;color:#d97706">藏</text>
        <text class="m-label">我的收藏</text>
        <text class="m-arrow">›</text>
      </view>
      <view class="menu-item" @click="go('/pages/practice/practice')">
        <text class="m-icon" style="background:#f1ecff;color:#7c3aed">练</text>
        <text class="m-label">练习中心</text>
        <text class="m-arrow">›</text>
      </view>
      <view class="menu-item" @click="go('/pages/notification/notification')">
        <text class="m-icon" style="background:#feecec;color:#dc2626">信</text>
        <text class="m-label">消息通知</text>
        <text v-if="unread" class="m-badge">{{ unread > 99 ? '99+' : unread }}</text>
        <text class="m-arrow">›</text>
      </view>
    </view>

    <view class="logout-wrap">
      <button class="btn btn-ghost" @click="onLogout">退出登录</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { unreadCountApi } from '@/api'
import { useAuth } from '@/store/auth'

const auth = useAuth()
const unread = ref(0)

async function loadUnread() {
  try {
    unread.value = (await unreadCountApi()) || 0
  } catch (e) {
    unread.value = 0
  }
}

onShow(() => {
  if (auth.isLogin) loadUnread()
})

function go(url) {
  uni.navigateTo({ url })
}

function onLogout() {
  uni.showModal({
    title: '提示',
    content: '确定退出登录吗？',
    success: (r) => {
      if (r.confirm) {
        auth.logout()
        uni.reLaunch({ url: '/pages/login/login' })
      }
    }
  })
}
</script>

<style scoped>
.profile {
  padding-top: 24rpx;
  padding-bottom: 40rpx;
}
.user-card {
  display: flex;
  align-items: center;
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  border-radius: 24rpx;
  margin: 0 24rpx 24rpx;
  padding: 40rpx 32rpx;
  color: #ffffff;
}
.avatar {
  width: 100rpx;
  height: 100rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 46rpx;
  font-weight: 700;
  margin-right: 24rpx;
}
.u-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.u-name {
  font-size: 34rpx;
  font-weight: 700;
}
.u-acc {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.78);
  margin-top: 6rpx;
}
.user-card .tag {
  background: rgba(255, 255, 255, 0.2);
  color: #ffffff;
}

.menu-item {
  display: flex;
  align-items: center;
  padding: 28rpx 0;
  border-bottom: 1rpx solid #f0f2f6;
}
.menu-item:last-child {
  border-bottom: none;
}
.m-icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: 700;
  margin-right: 24rpx;
}
.m-label {
  flex: 1;
  font-size: 28rpx;
  color: #1f2430;
}
.m-arrow {
  font-size: 40rpx;
  color: #c7cdd9;
}
.m-badge {
  min-width: 36rpx;
  height: 36rpx;
  padding: 0 10rpx;
  border-radius: 999rpx;
  background: #ef4444;
  color: #ffffff;
  font-size: 20rpx;
  font-weight: 600;
  line-height: 36rpx;
  text-align: center;
  margin-right: 8rpx;
}
.logout-wrap {
  padding: 24rpx 24rpx 0;
}
</style>
