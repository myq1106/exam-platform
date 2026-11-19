<template>
  <view class="notification">
    <view class="head card">
      <view class="head-left">
        <text class="head-title">消息通知</text>
        <text class="head-sub">未读 {{ unreadCount }} 条</text>
      </view>
      <text class="read-all" :class="{ disabled: !unreadCount }" @click="readAll">全部已读</text>
    </view>

    <view v-if="loading && !list.length" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!list.length" class="empty">
      <text class="icon">🔔</text>
      <text class="text">暂无消息通知</text>
    </view>

    <view v-else>
      <view
        class="n-card card"
        v-for="n in list"
        :key="n.id"
        @click="openNotification(n)"
      >
        <view class="n-head">
          <text v-if="n.isRead === 0" class="dot"></text>
          <text :class="['tag', typeInfo(n.type).tag]">{{ typeInfo(n.type).label }}</text>
          <text class="n-time">{{ (n.createTime || '').slice(0, 16) }}</text>
        </view>
        <view class="n-title" :class="{ unread: n.isRead === 0 }">{{ n.title }}</view>
        <view class="n-content">{{ n.content }}</view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { notificationPageApi, readAllNotificationApi, readNotificationApi } from '@/api'

const TYPE_INFO = {
  1: { label: '考试发布', tag: 'tag-blue' },
  2: { label: '成绩出炉', tag: 'tag-green' },
  3: { label: '系统消息', tag: 'tag-gray' }
}

const list = ref([])
const loading = ref(false)

const unreadCount = computed(() => list.value.filter((n) => n.isRead === 0).length)

function typeInfo(t) {
  return TYPE_INFO[t] || { label: '通知', tag: 'tag-gray' }
}

async function load() {
  loading.value = true
  try {
    const page = await notificationPageApi({ pageNum: 1, pageSize: 50 })
    list.value = (page && page.records) || []
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function openNotification(n) {
  if (n.isRead === 0) {
    try {
      await readNotificationApi(n.id)
      n.isRead = 1
    } catch (e) {
      uni.showToast({ title: e.message || '操作失败', icon: 'none' })
    }
  }
  if (n.type === 2) {
    uni.switchTab({ url: '/pages/records/records' })
  } else if (n.type === 1) {
    uni.switchTab({ url: '/pages/index/index' })
  }
}

async function readAll() {
  if (!unreadCount.value) return
  try {
    await readAllNotificationApi()
    list.value.forEach((n) => {
      n.isRead = 1
    })
    uni.showToast({ title: '已全部标记为已读', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: e.message || '操作失败', icon: 'none' })
  }
}

onShow(load)
</script>

<style scoped>
.notification {
  padding-top: 24rpx;
  padding-bottom: 40rpx;
}
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.head-left {
  display: flex;
  flex-direction: column;
}
.head-title {
  font-size: 32rpx;
  font-weight: 700;
}
.head-sub {
  font-size: 22rpx;
  color: #9aa0b5;
  margin-top: 6rpx;
}
.read-all {
  padding: 10rpx 26rpx;
  border-radius: 999rpx;
  background: #eef2ff;
  color: #3b5bfe;
  font-size: 24rpx;
  font-weight: 600;
}
.read-all.disabled {
  background: #f0f2f6;
  color: #b6bccb;
}

.n-card {
  position: relative;
}
.n-head {
  display: flex;
  align-items: center;
  margin-bottom: 14rpx;
}
.dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  background: #ef4444;
  margin-right: 12rpx;
}
.n-time {
  flex: 1;
  text-align: right;
  font-size: 22rpx;
  color: #9aa0b5;
}
.n-title {
  font-size: 30rpx;
  font-weight: 500;
  line-height: 1.6;
  margin-bottom: 8rpx;
  word-break: break-word;
}
.n-title.unread {
  font-weight: 700;
}
.n-content {
  font-size: 26rpx;
  color: #6b7280;
  line-height: 1.6;
  word-break: break-word;
}
</style>
