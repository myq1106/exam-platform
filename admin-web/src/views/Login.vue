<template>
  <div class="login-page">
    <div class="brand">
      <div class="logo">智</div>
      <h1>智学评测 · 在线教学平台</h1>
      <p>面向高校教学场景的一体化平台，覆盖课程、题库、考试、作业、答疑与学情分析全流程。</p>
      <ul class="highlights">
        <li>统一身份认证，按角色进入对应工作空间</li>
        <li>AI 辅助命题与智能组卷，减轻教师负担</li>
        <li>全过程学情数据沉淀，支撑精准教学</li>
      </ul>
    </div>

    <el-card class="login-card">
      <div class="card-head">
        <h2>账号登录</h2>
        <p>请使用账号密码或手机/邮箱验证码登录</p>
      </div>

      <div class="mode-tabs">
        <span :class="{ active: loginMode === 'account' }" @click="loginMode = 'account'">账号登录</span>
        <span :class="{ active: loginMode === 'code' }" @click="loginMode = 'code'">验证码登录</span>
      </div>

      <!-- 账号密码登录 -->
      <el-form v-if="loginMode === 'account'" ref="formRef" :model="form" :rules="rules" @submit.prevent="onSubmit">
        <el-form-item prop="account">
          <el-input v-model="form.account" placeholder="请输入账号 / 手机号 / 邮箱" size="large" clearable>
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            size="large"
            show-password
            @keyup.enter="onSubmit"
          >
            <template #prefix>
              <el-icon><Lock /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="captchaCode">
          <div class="captcha-row">
            <el-input
              v-model="form.captchaCode"
              placeholder="请输入图形验证码"
              size="large"
              maxlength="4"
              @keyup.enter="onSubmit"
            />
            <img
              v-if="captchaImage"
              :src="captchaImage"
              class="captcha-img"
              title="点击刷新验证码"
              alt="验证码"
              @click="loadCaptcha"
            />
            <div v-else class="captcha-img captcha-empty" @click="loadCaptcha">点击加载</div>
          </div>
        </el-form-item>

        <div class="links">
          <el-link type="primary" :underline="false" @click="openForgot">忘记密码？</el-link>
        </div>

        <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">
          登 录
        </el-button>
      </el-form>

      <!-- 验证码登录 -->
      <el-form v-else ref="codeFormRef" :model="codeForm" :rules="codeRules" @submit.prevent="onCodeLogin">
        <div class="channel-tabs">
          <span
            :class="{ active: codeForm.channel === 'SMS' }"
            @click="switchChannel(codeForm, 'SMS', 'login')"
          >手机号</span>
          <span
            :class="{ active: codeForm.channel === 'EMAIL' }"
            @click="switchChannel(codeForm, 'EMAIL', 'login')"
          >邮箱</span>
        </div>

        <el-form-item prop="target">
          <el-input
            v-model="codeForm.target"
            :placeholder="codeForm.channel === 'SMS' ? '请输入手机号' : '请输入邮箱'"
            size="large"
            clearable
          >
            <template #prefix>
              <el-icon><Iphone /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item prop="code">
          <div class="code-row">
            <el-input
              v-model="codeForm.code"
              placeholder="请输入验证码"
              size="large"
              maxlength="6"
              @keyup.enter="onCodeLogin"
            />
            <el-button
              size="large"
              :disabled="countdown.login > 0"
              :loading="sending.login"
              @click="sendLoginCode"
            >
              {{ countdown.login > 0 ? `${countdown.login}s 后重发` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>

        <div class="links">
          <el-link type="primary" :underline="false" @click="openForgot">忘记密码？</el-link>
        </div>

        <el-button type="primary" size="large" class="submit" :loading="codeLoading" @click="onCodeLogin">
          登 录
        </el-button>
      </el-form>

      <div class="register-line">
        还没有账号？<el-link type="primary" :underline="false" @click="openRegister">立即注册</el-link>
      </div>
    </el-card>

    <p class="copyright">© {{ year }} 智学评测平台 · 仅供教学使用</p>

    <!-- 忘记密码 -->
    <el-dialog v-model="forgotVisible" title="找回密码" width="460px" destroy-on-close>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="需通过账号绑定的手机号或邮箱验证码校验后，才能设置新密码"
        class="forgot-tip"
      />
      <el-form ref="forgotRef" :model="forgotForm" :rules="forgotRules" label-width="100px">
        <el-form-item label="账号" prop="username">
          <el-input v-model="forgotForm.username" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item label="验证方式">
          <div class="channel-tabs inline">
            <span
              :class="{ active: forgotForm.channel === 'SMS' }"
              @click="switchChannel(forgotForm, 'SMS', 'forgot')"
            >手机号</span>
            <span
              :class="{ active: forgotForm.channel === 'EMAIL' }"
              @click="switchChannel(forgotForm, 'EMAIL', 'forgot')"
            >邮箱</span>
          </div>
        </el-form-item>
        <el-form-item label="手机/邮箱" prop="target">
          <el-input
            v-model="forgotForm.target"
            :placeholder="forgotForm.channel === 'SMS' ? '请输入账号绑定的手机号' : '请输入账号绑定的邮箱'"
          />
        </el-form-item>
        <el-form-item label="验证码" prop="code">
          <div class="code-row">
            <el-input v-model="forgotForm.code" placeholder="请输入验证码" maxlength="6" />
            <el-button
              :disabled="countdown.forgot > 0"
              :loading="sending.forgot"
              @click="sendForgotCode"
            >
              {{ countdown.forgot > 0 ? `${countdown.forgot}s 后重发` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="forgotForm.newPassword" type="password" show-password placeholder="6~20 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="forgotForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="forgotVisible = false">取消</el-button>
        <el-button type="primary" :loading="forgotLoading" @click="onForgotSubmit">重置密码</el-button>
      </template>
    </el-dialog>

    <!-- 注册 -->
    <el-dialog v-model="registerVisible" title="注册账号" width="460px" destroy-on-close>
      <el-form ref="registerRef" :model="registerForm" :rules="registerRules" label-width="100px">
        <el-form-item label="注册身份" prop="roleKey">
          <el-select v-model="registerForm.roleKey" style="width: 100%">
            <el-option label="学生" value="STUDENT" />
            <el-option label="教师" value="TEACHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="账号" prop="username">
          <el-input v-model="registerForm.username" placeholder="4~20 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="registerForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="registerForm.password" type="password" show-password placeholder="6~20 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="registerForm.confirmPassword" type="password" show-password placeholder="请再次输入密码" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="registerForm.phone" placeholder="选填，绑定后可用于验证码登录" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="registerForm.email" placeholder="选填，绑定后可用于验证码登录" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="registerVisible = false">取消</el-button>
        <el-button type="primary" :loading="registerLoading" @click="onRegisterSubmit">注 册</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { getCaptchaApi, sendAuthCodeApi, resetPasswordApi, registerApi } from '@/api'

const router = useRouter()
const auth = useAuthStore()

const year = new Date().getFullYear()
const loginMode = ref('account')

/* ---------------- 账号密码登录 ---------------- */
const formRef = ref()
const form = reactive({ account: '', password: '', captchaCode: '' })
const captchaId = ref('')
const captchaImage = ref('')
const loading = ref(false)

const rules = {
  account: [{ required: true, message: '请输入账号、手机号或邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入图形验证码', trigger: 'blur' }]
}

onMounted(loadCaptcha)

async function loadCaptcha() {
  try {
    const data = await getCaptchaApi()
    captchaId.value = data.captchaId
    captchaImage.value = data.image
  } catch (e) {
    captchaId.value = ''
    captchaImage.value = ''
  }
}

async function onSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (!captchaId.value) {
    ElMessage.warning('验证码已失效，请点击图片刷新')
    await loadCaptcha()
    return
  }

  loading.value = true
  try {
    await auth.login({
      username: form.account.trim(),
      password: form.password,
      captchaId: captchaId.value,
      captchaCode: form.captchaCode.trim()
    })
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } catch (e) {
    form.captchaCode = ''
    await loadCaptcha()
  } finally {
    loading.value = false
  }
}

/* ---------------- 验证码登录 ---------------- */
const codeFormRef = ref()
const codeForm = reactive({ channel: 'SMS', target: '', code: '' })
const codeLoading = ref(false)
const codeRules = {
  target: [{ required: true, message: '请输入手机号或邮箱', trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

const countdown = reactive({ login: 0, forgot: 0 })
const timers = {}
const sending = reactive({ login: false, forgot: false })

function startCountdown(key) {
  countdown[key] = 60
  if (timers[key]) clearInterval(timers[key])
  timers[key] = setInterval(() => {
    countdown[key] -= 1
    if (countdown[key] <= 0) {
      clearInterval(timers[key])
      delete timers[key]
    }
  }, 1000)
}

function resetCountdown(key) {
  if (timers[key]) {
    clearInterval(timers[key])
    delete timers[key]
  }
  countdown[key] = 0
}

onUnmounted(() => {
  Object.keys(timers).forEach((key) => clearInterval(timers[key]))
})

function switchChannel(targetForm, channel, key) {
  targetForm.channel = channel
  targetForm.target = ''
  targetForm.code = ''
  resetCountdown(key)
}

function notifyCodeSent(data) {
  if (data?.debugCode) {
    ElMessage({
      type: 'success',
      message: `验证码已发送（开发模式验证码：${data.debugCode}）`,
      duration: 8000,
      showClose: true
    })
  } else {
    ElMessage.success(data?.message || '验证码已发送')
  }
}

async function sendLoginCode() {
  const ok = await codeFormRef.value.validateField('target').then(() => true).catch(() => false)
  if (!ok) return
  sending.login = true
  try {
    const data = await sendAuthCodeApi({
      scene: 'LOGIN',
      channel: codeForm.channel,
      target: codeForm.target.trim()
    })
    notifyCodeSent(data)
    startCountdown('login')
  } catch (e) {
    // 拦截器已提示
  } finally {
    sending.login = false
  }
}

async function onCodeLogin() {
  const valid = await codeFormRef.value.validate().catch(() => false)
  if (!valid) return
  codeLoading.value = true
  try {
    await auth.loginByCode({
      channel: codeForm.channel,
      target: codeForm.target.trim(),
      code: codeForm.code.trim()
    })
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } catch (e) {
    // 拦截器已提示
  } finally {
    codeLoading.value = false
  }
}

/* ---------------- 忘记密码 ---------------- */
const forgotVisible = ref(false)
const forgotLoading = ref(false)
const forgotRef = ref()
const forgotForm = reactive({
  username: '',
  channel: 'SMS',
  target: '',
  code: '',
  newPassword: '',
  confirmPassword: ''
})

function validateConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== forgotForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const forgotRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  target: [{ required: true, message: '请输入绑定的手机号或邮箱', trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6~20 位', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }]
}

function openForgot() {
  forgotVisible.value = true
  Object.assign(forgotForm, {
    username: loginMode.value === 'account' ? form.account : '',
    channel: 'SMS',
    target: '',
    code: '',
    newPassword: '',
    confirmPassword: ''
  })
  resetCountdown('forgot')
}

async function sendForgotCode() {
  const ok = await forgotRef.value
    .validateField(['username', 'target'])
    .then(() => true)
    .catch(() => false)
  if (!ok) return
  sending.forgot = true
  try {
    const data = await sendAuthCodeApi({
      scene: 'RESET',
      channel: forgotForm.channel,
      target: forgotForm.target.trim(),
      username: forgotForm.username.trim()
    })
    notifyCodeSent(data)
    startCountdown('forgot')
  } catch (e) {
    // 拦截器已提示
  } finally {
    sending.forgot = false
  }
}

async function onForgotSubmit() {
  const valid = await forgotRef.value.validate().catch(() => false)
  if (!valid) return
  forgotLoading.value = true
  try {
    await resetPasswordApi({
      username: forgotForm.username.trim(),
      channel: forgotForm.channel,
      target: forgotForm.target.trim(),
      code: forgotForm.code.trim(),
      newPassword: forgotForm.newPassword
    })
    ElMessage.success('密码重置成功，请返回登录页使用新密码登录')
    forgotVisible.value = false
    loginMode.value = 'account'
    form.account = forgotForm.username.trim()
    form.password = ''
    form.captchaCode = ''
    await loadCaptcha()
  } catch (e) {
    // 拦截器已提示
  } finally {
    forgotLoading.value = false
  }
}

/* ---------------- 注册 ---------------- */
const registerVisible = ref(false)
const registerLoading = ref(false)
const registerRef = ref()
const registerForm = reactive({
  roleKey: 'STUDENT',
  username: '',
  realName: '',
  password: '',
  confirmPassword: '',
  phone: '',
  email: ''
})

function validateRegisterConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

function validateOptionalPhone(rule, value, callback) {
  if (!value) return callback()
  if (!/^1[3-9]\d{9}$/.test(value)) return callback(new Error('手机号格式不正确'))
  callback()
}

function validateOptionalEmail(rule, value, callback) {
  if (!value) return callback()
  if (!/^[\w.%+-]+@[\w.-]+\.[A-Za-z]{2,}$/.test(value)) return callback(new Error('邮箱格式不正确'))
  callback()
}

const registerRules = {
  roleKey: [{ required: true, message: '请选择注册身份', trigger: 'change' }],
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '账号需为 4~20 位字母、数字或下划线', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6~20 位', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateRegisterConfirm, trigger: 'blur' }],
  phone: [{ validator: validateOptionalPhone, trigger: 'blur' }],
  email: [{ validator: validateOptionalEmail, trigger: 'blur' }]
}

function openRegister() {
  registerVisible.value = true
  Object.assign(registerForm, {
    roleKey: 'STUDENT',
    username: '',
    realName: '',
    password: '',
    confirmPassword: '',
    phone: '',
    email: ''
  })
}

async function onRegisterSubmit() {
  const valid = await registerRef.value.validate().catch(() => false)
  if (!valid) return
  registerLoading.value = true
  try {
    await registerApi({
      roleKey: registerForm.roleKey,
      username: registerForm.username.trim(),
      realName: registerForm.realName.trim(),
      password: registerForm.password,
      phone: registerForm.phone.trim(),
      email: registerForm.email.trim()
    })
    ElMessage.success('注册成功，请使用新账号登录')
    registerVisible.value = false
    loginMode.value = 'account'
    form.account = registerForm.username.trim()
  } catch (e) {
    // 拦截器已提示
  } finally {
    registerLoading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 80px;
  padding: 40px;
  background: linear-gradient(135deg, #0f1c2e 0%, #1d3b63 55%, #2b5876 100%);
  box-sizing: border-box;
}
.brand { color: #fff; max-width: 460px; }
.logo {
  width: 56px;
  height: 56px;
  line-height: 56px;
  text-align: center;
  font-size: 26px;
  font-weight: 700;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.22);
  margin-bottom: 20px;
}
.brand h1 { font-size: 30px; margin: 0 0 14px; letter-spacing: 1px; }
.brand p { color: #b9c8da; line-height: 1.9; margin: 0 0 22px; }
.highlights { margin: 0; padding-left: 18px; color: #d6e2f0; line-height: 2.1; font-size: 14px; }
.login-card { width: 420px; padding: 12px 20px 6px; border-radius: 12px; }
.card-head { text-align: center; margin-bottom: 14px; }
.card-head h2 { margin: 6px 0 6px; font-size: 20px; color: #1f2d3d; }
.card-head p { margin: 0; color: #909399; font-size: 13px; }
.mode-tabs {
  display: flex;
  gap: 24px;
  margin: 4px 0 20px;
  border-bottom: 1px solid #ebeef5;
}
.mode-tabs span {
  padding: 8px 2px 10px;
  font-size: 14px;
  color: #606266;
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: all .2s;
}
.mode-tabs span.active { color: #409eff; font-weight: 600; border-bottom-color: #409eff; }
.channel-tabs {
  display: flex;
  gap: 18px;
  margin: 0 0 18px;
}
.channel-tabs.inline { margin: -6px 0 0; }
.channel-tabs span {
  padding: 4px 10px;
  font-size: 13px;
  color: #606266;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  cursor: pointer;
  transition: all .2s;
}
.channel-tabs span.active {
  color: #409eff;
  border-color: #409eff;
  background: #ecf5ff;
}
.captcha-row { display: flex; gap: 10px; width: 100%; }
.captcha-row .el-input { flex: 1; }
.captcha-img {
  width: 120px;
  height: 40px;
  border-radius: 4px;
  cursor: pointer;
  border: 1px solid #dcdfe6;
  object-fit: cover;
  flex-shrink: 0;
}
.captcha-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #909399;
  background: #f5f7fa;
}
.code-row { display: flex; gap: 10px; width: 100%; }
.code-row .el-input { flex: 1; }
.links { display: flex; justify-content: flex-end; margin: -4px 0 14px; }
.submit { width: 100%; margin-top: 2px; }
.register-line { text-align: center; color: #909399; font-size: 13px; margin: 16px 0 6px; }
.copyright {
  position: absolute;
  bottom: 20px;
  left: 0;
  right: 0;
  text-align: center;
  color: rgba(255, 255, 255, 0.45);
  font-size: 12px;
  margin: 0;
}
.forgot-tip { margin-bottom: 18px; }
@media (max-width: 960px) {
  .login-page { flex-direction: column; gap: 28px; padding: 32px 20px 60px; }
  .brand { text-align: center; max-width: 420px; }
  .brand .logo { margin: 0 auto 16px; }
  .highlights { display: none; }
  .login-card { width: 100%; max-width: 420px; }
}
</style>
