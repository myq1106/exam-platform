<template>
  <div class="profile-page">
    <el-card shadow="never" class="profile-card">
      <div class="profile-main">
        <div class="avatar">{{ avatarText }}</div>
        <div class="info">
          <div class="name">
            {{ user.realName || user.username }}
            <el-tag v-for="role in user.roles || []" :key="role" size="small" effect="plain">{{ roleLabel(role) }}</el-tag>
          </div>
          <div class="meta">
            <span>账号：{{ user.username }}</span>
            <span v-if="user.phone">手机：{{ user.phone }}</span>
            <span v-if="user.email">邮箱：{{ user.email }}</span>
          </div>
        </div>
        <el-button class="logout" type="danger" plain @click="onLogout">退出登录</el-button>
      </div>
    </el-card>

    <div class="stat-grid">
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">当前积分</div>
        <div class="stat-value">{{ growth.points ?? 0 }}<span class="unit">分</span></div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">成长等级</div>
        <div class="stat-value">Lv.{{ growth.level || 1 }}</div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-label">连续签到</div>
        <div class="stat-value">{{ growth.streakDays ?? 0 }}<span class="unit">天</span></div>
      </el-card>
      <el-card v-if="auth.isStudent" shadow="never" class="stat-card">
        <div class="stat-label">累计学习</div>
        <div class="stat-value">{{ Math.round((duration.totalSeconds || 0) / 60) }}<span class="unit">分钟</span></div>
      </el-card>
    </div>

    <el-card shadow="never">
      <template #header><span class="card-title">账号安全</span></template>
      <div class="security-list">
        <div class="security-item">
          <div>
            <div class="security-name">登录密码</div>
            <div class="security-desc">建议定期更换，长度为 6~20 位</div>
          </div>
          <el-button @click="pwdVisible = true">修改密码</el-button>
        </div>
        <div class="security-item">
          <div>
            <div class="security-name">手机号</div>
            <div class="security-desc">{{ user.phone || '未绑定手机号' }}</div>
          </div>
          <el-button @click="openBind('SMS')">{{ user.phone ? '更换手机号' : '绑定手机号' }}</el-button>
        </div>
        <div class="security-item">
          <div>
            <div class="security-name">邮箱</div>
            <div class="security-desc">{{ user.email || '未绑定邮箱' }}</div>
          </div>
          <el-button @click="openBind('EMAIL')">{{ user.email ? '更换邮箱' : '绑定邮箱' }}</el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header><span class="card-title">快捷入口</span></template>
      <div class="quick-grid">
        <div v-for="item in visibleEntries" :key="item.path" class="quick-item" @click="$router.push(item.path)">
          <el-icon class="quick-icon"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </div>
      </div>
    </el-card>

    <el-card v-if="auth.isStudent" shadow="never">
      <template #header><span class="card-title">我的班级</span></template>
      <el-empty v-if="!classes.length" description="暂未加入班级" :image-size="60" />
      <div v-else class="class-tags">
        <el-tag v-for="item in classes" :key="item.id" effect="plain" size="large">{{ item.className }}</el-tag>
      </div>
    </el-card>

    <el-dialog v-model="pwdVisible" title="修改密码" width="440px" destroy-on-close>
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6~20 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdSaving" @click="onChangePassword">确认修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bindVisible" :title="bindForm.channel === 'EMAIL' ? '绑定邮箱' : '绑定手机号'" width="460px" destroy-on-close>
      <el-form ref="bindFormRef" :model="bindForm" :rules="bindRules" label-width="90px">
        <el-form-item label="绑定方式">
          <el-radio-group v-model="bindForm.channel" @change="onBindChannelChange">
            <el-radio-button value="EMAIL">邮箱</el-radio-button>
            <el-radio-button value="SMS">手机号</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="bindForm.channel === 'EMAIL' ? '邮箱' : '手机号'" prop="target">
          <el-input
            v-model="bindForm.target"
            :placeholder="bindForm.channel === 'EMAIL' ? '请输入要绑定的邮箱' : '请输入要绑定的手机号'"
          />
        </el-form-item>
        <el-form-item label="验证码" prop="code">
          <div class="code-row">
            <el-input v-model="bindForm.code" maxlength="6" placeholder="6 位验证码" />
            <el-button :disabled="countdown > 0 || sendingCode" :loading="sendingCode" @click="sendBindCode">
              {{ countdown > 0 ? `${countdown} 秒` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bindVisible = false">取消</el-button>
        <el-button type="primary" :loading="bindSaving" @click="onBindContact">确认绑定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getMyPointsApi, getStudyDuration, listMyClasses,
  changePasswordApi, bindContactApi, sendAuthCodeApi
} from '@/api'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const user = computed(() => auth.user || {})
const growth = ref({ points: 0, level: 1, streakDays: 0 })
const duration = ref({ totalSeconds: 0 })
const classes = ref([])

/* ---------------- 修改密码 ---------------- */
const pwdVisible = ref(false)
const pwdSaving = ref(false)
const pwdFormRef = ref()
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6~20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== pwdForm.newPassword) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function onChangePassword() {
  const ok = await pwdFormRef.value.validate().then(() => true).catch(() => false)
  if (!ok) return
  pwdSaving.value = true
  try {
    await changePasswordApi({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请牢记新密码')
    pwdVisible.value = false
  } finally {
    pwdSaving.value = false
  }
}

/* ---------------- 绑定手机号/邮箱 ---------------- */
const bindVisible = ref(false)
const bindSaving = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
let countdownTimer = null
const bindFormRef = ref()
const bindForm = reactive({ channel: 'EMAIL', target: '', code: '' })
const bindRules = {
  target: [{ required: true, message: '请输入手机号或邮箱', trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

function openBind(channel) {
  bindForm.channel = channel
  bindForm.target = ''
  bindForm.code = ''
  bindVisible.value = true
}

function onBindChannelChange() {
  bindForm.target = ''
  bindForm.code = ''
  resetCountdown()
}

function resetCountdown() {
  countdown.value = 0
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
}

function startCountdown() {
  countdown.value = 60
  countdownTimer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) resetCountdown()
  }, 1000)
}

async function sendBindCode() {
  const ok = await bindFormRef.value.validateField('target').then(() => true).catch(() => false)
  if (!ok) return
  sendingCode.value = true
  try {
    const data = await sendAuthCodeApi({
      scene: 'BIND',
      channel: bindForm.channel,
      target: bindForm.target.trim()
    })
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
    startCountdown()
  } finally {
    sendingCode.value = false
  }
}

async function onBindContact() {
  const ok = await bindFormRef.value.validate().then(() => true).catch(() => false)
  if (!ok) return
  bindSaving.value = true
  try {
    const data = await bindContactApi({
      channel: bindForm.channel,
      target: bindForm.target.trim(),
      code: bindForm.code.trim()
    })
    auth.setUser(data)
    ElMessage.success(bindForm.channel === 'EMAIL' ? '邮箱绑定成功' : '手机号绑定成功')
    bindVisible.value = false
  } finally {
    bindSaving.value = false
  }
}

onBeforeUnmount(resetCountdown)

const avatarText = computed(() => {
  const name = user.value.realName || user.value.username || 'U'
  return name.slice(0, 1).toUpperCase()
})

const studentEntries = [
  { label: '课程学习', path: '/study', icon: 'VideoPlay', roles: ['STUDENT'] },
  { label: '知识点学习', path: '/learning', icon: 'Reading', roles: ['STUDENT'] },
  { label: '我的练习', path: '/my-practice', icon: 'EditPen', roles: ['STUDENT'] },
  { label: '智能推荐', path: '/recommend', icon: 'Compass', roles: ['STUDENT'] },
  { label: '我的考试', path: '/my-exams', icon: 'Tickets', roles: ['STUDENT'] },
  { label: '我的成绩', path: '/my-grades', icon: 'TrendCharts', roles: ['STUDENT'] },
  { label: '学情报告', path: '/report', icon: 'DataAnalysis', roles: ['STUDENT'] },
  { label: '我的班级', path: '/my-classes', icon: 'School', roles: ['STUDENT'] },
  { label: '课程中心', path: '/courses', icon: 'Notebook', roles: ['ADMIN', 'TEACHER'] },
  { label: '课程资料', path: '/materials', icon: 'FolderOpened', roles: ['ADMIN', 'TEACHER'] },
  { label: '成长中心', path: '/growth', icon: 'Medal', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
  { label: '消息通知', path: '/notifications', icon: 'Bell', roles: ['ADMIN', 'TEACHER', 'STUDENT'] }
]
const visibleEntries = computed(() => studentEntries.filter((item) => item.roles.some((role) => (user.value.roles || []).includes(role))))

onMounted(async () => {
  // 学习时长与我的班级是学生专属接口，教师/管理员不请求，避免出现 403 提示
  const [points, dur, myClasses] = await Promise.all([
    getMyPointsApi().catch(() => null),
    auth.isStudent ? getStudyDuration(7).catch(() => null) : Promise.resolve(null),
    auth.isStudent ? listMyClasses().catch(() => []) : Promise.resolve([])
  ])
  if (points) growth.value = points
  if (dur) duration.value = dur
  classes.value = myClasses || []
})

function roleLabel(role) {
  const map = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }
  return map[role] || role
}

async function onLogout() {
  await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.profile-page { display: flex; flex-direction: column; gap: 16px; }
.profile-card { border-radius: 12px; background: linear-gradient(120deg, #16283f, #2b5876); color: #fff; border: none; }
.profile-main { display: flex; align-items: center; gap: 18px; flex-wrap: wrap; }
.avatar { width: 64px; height: 64px; border-radius: 50%; background: rgba(255, 255, 255, 0.18); display: flex; align-items: center; justify-content: center; font-size: 26px; font-weight: 700; }
.info { flex: 1; }
.name { font-size: 20px; font-weight: 700; display: flex; align-items: center; gap: 8px; }
.meta { margin-top: 8px; display: flex; gap: 18px; font-size: 13px; color: rgba(255, 255, 255, 0.82); flex-wrap: wrap; }
.logout { margin-left: auto; }
.stat-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 16px; }
.stat-card { border-radius: 10px; }
.stat-label { color: #909399; font-size: 13px; }
.stat-value { font-size: 28px; font-weight: 700; color: #303133; margin-top: 8px; }
.unit { font-size: 13px; color: #909399; margin-left: 4px; font-weight: 400; }
.card-title { font-weight: 600; }
.quick-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 14px; }
.quick-item { display: flex; flex-direction: column; align-items: center; gap: 8px; padding: 18px 8px; border: 1px solid #ebeef5; border-radius: 10px; cursor: pointer; transition: all 0.2s; font-size: 13px; color: #303133; }
.quick-item:hover { border-color: #409eff; color: #409eff; transform: translateY(-2px); box-shadow: 0 6px 16px rgba(64, 158, 255, 0.12); }
.quick-icon { font-size: 22px; }
.class-tags { display: flex; flex-wrap: wrap; gap: 10px; }
.security-list { display: flex; flex-direction: column; }
.security-item { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 14px 2px; border-bottom: 1px solid var(--app-border, #ebeef5); }
.security-item:last-child { border-bottom: none; }
.security-name { font-size: 14px; font-weight: 600; color: var(--app-text, #303133); }
.security-desc { margin-top: 4px; font-size: 12px; color: var(--app-text-secondary, #909399); }
.code-row { display: flex; gap: 10px; width: 100%; }
.code-row .el-button { flex-shrink: 0; }
</style>
