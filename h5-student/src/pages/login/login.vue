<template>
  <view class="login-page">
    <view class="brand">
      <view class="logo">学</view>
      <view class="app-name">智能学情 · 学生端</view>
      <view class="slogan">在线答题 · 错题本 · 学情报告</view>
    </view>

    <view class="form-card">
      <view class="field">
        <text class="label">账号</text>
        <input
          class="input"
          v-model="form.username"
          placeholder="请输入账号"
          placeholder-class="ph"
        />
      </view>
      <view class="field">
        <text class="label">密码</text>
        <input
          class="input"
          v-model="form.password"
          password
          placeholder="请输入密码"
          placeholder-class="ph"
        />
      </view>

      <button class="btn btn-primary login-btn" :loading="loading" @click="onLogin">
        登 录
      </button>

      <view class="tip">测试账号：student1 / 123456</view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { loginApi } from '@/api'
import { useAuth } from '@/store/auth'

const auth = useAuth()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

function toast(title) {
  uni.showToast({ title, icon: 'none' })
}

async function onLogin() {
  if (!form.username.trim() || !form.password) {
    toast('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const data = await loginApi({ username: form.username.trim(), password: form.password })
    if (!data.user || !(data.user.roles || []).includes('STUDENT')) {
      toast('该账号不是学生账号，请使用学生账号登录')
      return
    }
    auth.setLogin(data.token, data.user)
    uni.switchTab({ url: '/pages/index/index' })
  } catch (e) {
    toast(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background: linear-gradient(180deg, #4f6bff 0%, #3b5bfe 40%, #f5f6fa 40.1%);
  padding: 0 48rpx;
}

.brand {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 140rpx 0 80rpx;
}
.logo {
  width: 140rpx;
  height: 140rpx;
  border-radius: 36rpx;
  background: #ffffff;
  color: #3b5bfe;
  font-size: 68rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 16rpx 40rpx rgba(37, 54, 190, 0.28);
  margin-bottom: 32rpx;
}
.app-name {
  color: #ffffff;
  font-size: 40rpx;
  font-weight: 700;
}
.slogan {
  color: rgba(255, 255, 255, 0.78);
  font-size: 26rpx;
  margin-top: 12rpx;
}

.form-card {
  background: #ffffff;
  border-radius: 28rpx;
  padding: 48rpx 40rpx;
  box-shadow: 0 16rpx 48rpx rgba(31, 41, 55, 0.08);
}
.field {
  margin-bottom: 32rpx;
}
.label {
  display: block;
  font-size: 26rpx;
  color: #6b7280;
  margin-bottom: 16rpx;
}
.input {
  height: 92rpx;
  background: #f5f6fa;
  border-radius: 18rpx;
  padding: 0 28rpx;
  font-size: 30rpx;
}
.ph {
  color: #b6bccb;
}
.login-btn {
  margin-top: 16rpx;
}
.tip {
  text-align: center;
  color: #9aa0b5;
  font-size: 24rpx;
  margin-top: 28rpx;
}
</style>
