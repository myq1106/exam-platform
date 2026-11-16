<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2>智能学情与在线教学习题评测平台</h2>
      <p class="sub">管理后台</p>
      <el-form :model="form" @submit.prevent="onSubmit">
        <el-form-item>
          <el-input v-model="form.username" placeholder="账号" size="large">
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            size="large"
            show-password
            @keyup.enter="onSubmit"
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">
          登 录
        </el-button>
      </el-form>
      <div class="quick">
        <span>快速登录（密码 123456）：</span>
        <el-button link @click="fill('admin')">管理员</el-button>
        <el-button link @click="fill('teacher1')">教师</el-button>
        <el-button link @click="fill('student1')">学生</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const form = ref({ username: 'teacher1', password: '123456' })
const loading = ref(false)

function fill(username) {
  form.value.username = username
  form.value.password = '123456'
}

async function onSubmit() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    await auth.login({ username: form.value.username, password: form.value.password })
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } catch (e) {
    // 错误提示已在拦截器中处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f3a5f 0%, #2b5876 100%);
}
.login-card { width: 400px; padding: 12px 20px; }
.login-card h2 { text-align: center; margin: 8px 0 4px; font-size: 17px; }
.sub { text-align: center; color: #999; margin-bottom: 20px; }
.submit { width: 100%; }
.quick { margin-top: 12px; text-align: center; color: #999; font-size: 13px; }
</style>
