<template>
  <view class="join">
    <view class="card">
      <view class="hint">输入老师提供的班级邀请码，即可加入班级并领取试卷</view>
      <input
        class="input"
        v-model="code"
        placeholder="请输入 6 位邀请码"
        placeholder-class="ph"
        maxlength="16"
      />
      <button class="btn btn-primary" :loading="loading" @click="onJoin">加入班级</button>
    </view>

    <view class="tip muted">示例邀请码：ABC123（软件工程 1 班）</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { joinClassApi } from '@/api'

const code = ref('')
const loading = ref(false)

async function onJoin() {
  const inviteCode = code.value.trim()
  if (!inviteCode) {
    uni.showToast({ title: '请输入邀请码', icon: 'none' })
    return
  }
  loading.value = true
  try {
    await joinClassApi({ inviteCode })
    uni.showToast({ title: '加入成功', icon: 'success' })
    setTimeout(() => uni.navigateBack(), 800)
  } catch (e) {
    uni.showToast({ title: e.message || '加入失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.join {
  padding-top: 24rpx;
}
.hint {
  font-size: 26rpx;
  color: #6b7280;
  line-height: 1.6;
  margin-bottom: 32rpx;
}
.input {
  height: 92rpx;
  background: #f5f6fa;
  border-radius: 18rpx;
  padding: 0 28rpx;
  font-size: 32rpx;
  margin-bottom: 32rpx;
  letter-spacing: 4rpx;
}
.ph {
  color: #b6bccb;
}
.tip {
  text-align: center;
  font-size: 24rpx;
  margin-top: 24rpx;
}
</style>
