<template>
  <div class="exam-page" v-loading="loading">
    <el-card shadow="never" class="exam-header">
      <div class="head-left">
        <el-button link @click="goBack">返回</el-button>
        <span class="paper-name">{{ paper.paperName }}</span>
        <el-tag v-if="isPractice" type="success" size="small">练习卷</el-tag>
        <el-tag v-else type="danger" size="small">考试</el-tag>
      </div>
      <div class="head-right">
        <el-tag v-if="!isPractice" size="small" :type="switchCount >= 3 ? 'danger' : 'info'">
          违规 {{ switchCount }}/{{ MAX_SWITCH }}
        </el-tag>
        <span class="progress">已答 {{ answeredCount }} / {{ questions.length }}</span>
        <span v-if="remainingText" class="timer" :class="{ urgent: remainingSeconds <= 60 }">{{ remainingText }}</span>
        <el-button type="primary" :loading="submitting" @click="onSubmit">交卷</el-button>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :xs="24" :md="18">
        <el-card v-for="(question, index) in questions" :key="question.questionId" shadow="never" class="question-card">
          <div class="q-head">
            <span class="q-index">{{ index + 1 }}</span>
            <el-tag size="small" type="info">{{ QUESTION_TYPE_MAP[question.questionType] }}</el-tag>
            <span class="q-score">{{ question.score }} 分</span>
          </div>
          <p class="q-title">{{ question.title }}</p>

          <el-radio-group v-if="question.questionType === 1" v-model="answers[question.questionId]" class="options">
            <el-radio v-for="opt in parseOptions(question.options)" :key="opt.key" :value="opt.key" class="option">
              {{ opt.key }}. {{ opt.text }}
            </el-radio>
          </el-radio-group>

          <el-checkbox-group v-else-if="question.questionType === 2" v-model="answers[question.questionId]" class="options">
            <el-checkbox v-for="opt in parseOptions(question.options)" :key="opt.key" :value="opt.key" class="option">
              {{ opt.key }}. {{ opt.text }}
            </el-checkbox>
          </el-checkbox-group>

          <el-input v-else v-model="answers[question.questionId]" type="textarea" :rows="4" placeholder="请输入你的答案" />
        </el-card>
      </el-col>

      <el-col :xs="24" :md="6">
        <el-card shadow="never" class="sheet-card">
          <template #header><span>答题卡</span></template>
          <div class="sheet">
            <div v-for="(question, index) in questions" :key="question.questionId"
              class="sheet-item" :class="{ answered: isAnswered(question) }" @click="scrollTo(index)">
              {{ index + 1 }}
            </div>
          </div>
          <div class="legend">
            <span><i class="dot done"></i>已答</span>
            <span><i class="dot"></i>未答</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="resultVisible" title="交卷结果" width="420px" :close-on-click-modal="false">
      <div class="result">
        <el-icon class="result-icon"><CircleCheck /></el-icon>
        <div class="result-score">{{ result?.totalScore ?? '-' }} 分</div>
        <div class="result-tip">{{ result?.status === 1 ? '已完成批阅' : '主观题待教师批阅' }}</div>
        <div v-if="submitReason === 'violation'" class="result-warn">
          因累计离开考试页面 {{ switchCount }} 次，系统已自动交卷
        </div>
        <div v-else-if="submitReason === 'timeout'" class="result-warn">考试时间结束，系统已自动交卷</div>
      </div>
      <template #footer>
        <el-button @click="finish">返回列表</el-button>
        <el-button type="primary" @click="$router.push('/my-grades')">查看成绩</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPaperDetail, submitAnswer } from '@/api'
import { QUESTION_TYPE_MAP } from '@/utils/constants'

const route = useRoute()
const router = useRouter()
const paperId = Number(route.params.paperId)
const isPractice = route.query.practice === '1'

/** 允许离开考试页面的最大次数，超过后强制交卷 */
const MAX_SWITCH = 5

const paper = ref({})
const questions = ref([])
const answers = reactive({})
const loading = ref(false)
const submitting = ref(false)
const result = ref(null)
const resultVisible = ref(false)

/** 防作弊：切屏/失焦次数与交卷原因 */
const switchCount = ref(0)
const submitReason = ref('')
let lastSwitchAt = 0

const remainingSeconds = ref(0)
let timer = null

const answeredCount = computed(() => questions.value.filter((question) => isAnswered(question)).length)
const remainingText = computed(() => {
  if (!remainingSeconds.value) return ''
  const minutes = Math.floor(remainingSeconds.value / 60)
  const seconds = remainingSeconds.value % 60
  return `剩余 ${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
})

onMounted(async () => {
  await load()
  startAntiCheat()
})
onBeforeUnmount(() => {
  clearInterval(timer)
  stopAntiCheat()
})

async function load() {
  loading.value = true
  try {
    const detail = await getPaperDetail(paperId)
    paper.value = detail
    questions.value = detail.questions || []
    questions.value.forEach((question) => {
      answers[question.questionId] = question.questionType === 2 ? [] : ''
    })
    startTimer(detail)
  } finally {
    loading.value = false
  }
}

function startTimer(detail) {
  let seconds = detail.limitMinutes ? detail.limitMinutes * 60 : 0
  if (detail.endTime) {
    const left = Math.floor((new Date(detail.endTime).getTime() - Date.now()) / 1000)
    seconds = seconds ? Math.min(seconds, left) : left
  }
  if (seconds <= 0) return
  remainingSeconds.value = seconds
  timer = setInterval(() => {
    remainingSeconds.value -= 1
    if (remainingSeconds.value <= 0) {
      clearInterval(timer)
      ElMessage.warning('考试时间已结束，正在自动交卷')
      if (submitReason.value !== 'violation') {
        submitReason.value = 'timeout'
      }
      submit()
    }
  }, 1000)
}

/**
 * 开启防作弊监测：非练习卷时统计切屏 / 离开页面次数，超过阈值强制交卷。
 */
function startAntiCheat() {
  if (isPractice) return
  ElMessageBox.alert(
    `本场考试将记录切屏 / 离开页面的次数。累计离开考试页面 ${MAX_SWITCH} 次，系统将自动交卷且不可恢复，请保持考试页面处于前台。`,
    '考前须知',
    {
      confirmButtonText: '开始答题',
      type: 'warning',
      showClose: false,
      closeOnClickModal: false,
      closeOnPressEscape: false
    }
  ).then(() => {
    // 确认须知后才开始统计，避免弹窗期间的失焦被误判
    document.addEventListener('visibilitychange', onVisibilityChange)
    window.addEventListener('blur', onWindowBlur)
  }).catch(() => {})
}

function stopAntiCheat() {
  document.removeEventListener('visibilitychange', onVisibilityChange)
  window.removeEventListener('blur', onWindowBlur)
}

function onVisibilityChange() {
  if (document.hidden) {
    handleSwitch()
  }
}

function onWindowBlur() {
  // 页面已隐藏时由 visibilitychange 统计，避免重复计数
  if (!document.hidden) {
    handleSwitch()
  }
}

function handleSwitch() {
  if (isPractice || submitting.value || resultVisible.value) return
  const now = Date.now()
  if (now - lastSwitchAt < 1000) return
  lastSwitchAt = now
  switchCount.value += 1
  if (switchCount.value >= MAX_SWITCH) {
    ElMessage.error(`已累计 ${switchCount.value} 次离开考试页面，系统将自动交卷`)
    submitReason.value = 'violation'
    submit()
    return
  }
  ElMessage.warning(`检测到离开考试页面（第 ${switchCount.value}/${MAX_SWITCH} 次），请注意考试纪律`)
}

function parseOptions(options) {
  if (!options) return []
  try {
    return JSON.parse(options) || []
  } catch (e) {
    return []
  }
}

function isAnswered(question) {
  const value = answers[question.questionId]
  if (Array.isArray(value)) return value.length > 0
  return !!(value && String(value).trim())
}

function scrollTo(index) {
  const cards = document.querySelectorAll('.question-card')
  cards[index]?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

async function onSubmit() {
  if (submitting.value) return
  const unanswered = questions.value.length - answeredCount.value
  const message = unanswered > 0 ? `还有 ${unanswered} 题未作答，确定交卷吗？` : '确定提交试卷吗？'
  try {
    await ElMessageBox.confirm(message, '交卷确认', { type: 'warning' })
  } catch (e) {
    return
  }
  await submit()
}

async function submit() {
  if (submitting.value) return
  submitting.value = true
  try {
    const payload = {
      paperId,
      switchCount: switchCount.value,
      autoSubmit: submitReason.value === 'violation' ? 1 : 0,
      answers: questions.value.map((question) => {
        const value = answers[question.questionId]
        const answer = Array.isArray(value) ? value.join(',') : String(value || '').trim()
        return { questionId: question.questionId, answer: answer || '未作答' }
      })
    }
    result.value = await submitAnswer(payload)
    clearInterval(timer)
    remainingSeconds.value = 0
    resultVisible.value = true
  } finally {
    submitting.value = false
  }
}

function finish() {
  resultVisible.value = false
  if (isPractice) {
    router.push('/my-practice')
  } else {
    router.push('/my-exams')
  }
}

function goBack() {
  router.back()
}
</script>

<style scoped>
.exam-page { display: flex; flex-direction: column; gap: 14px; }
.exam-header { position: sticky; top: 0; z-index: 10; border-radius: 10px; }
.exam-header :deep(.el-card__body) { display: flex; align-items: center; justify-content: space-between; }
.head-left { display: flex; align-items: center; gap: 10px; }
.paper-name { font-weight: 600; font-size: 16px; }
.head-right { display: flex; align-items: center; gap: 16px; }
.progress { color: #606266; font-size: 13px; }
.timer { font-family: monospace; color: #409eff; font-weight: 600; }
.timer.urgent { color: #f56c6c; }
.question-card { margin-bottom: 14px; border-radius: 10px; }
.q-head { display: flex; align-items: center; gap: 10px; }
.q-index { width: 26px; height: 26px; border-radius: 50%; background: #ecf5ff; color: #409eff;
  display: flex; align-items: center; justify-content: center; font-weight: 600; font-size: 13px; }
.q-score { color: #909399; font-size: 12px; }
.q-title { font-size: 15px; line-height: 1.8; margin: 12px 0 14px; color: #303133; }
.options { display: flex; flex-direction: column; gap: 10px; align-items: flex-start; }
.option { white-space: normal; height: auto; margin-right: 0; }
.sheet-card { position: sticky; top: 90px; border-radius: 10px; }
.sheet { display: grid; grid-template-columns: repeat(5, 1fr); gap: 8px; }
.sheet-item { height: 32px; border-radius: 6px; border: 1px solid #dcdfe6; color: #606266;
  display: flex; align-items: center; justify-content: center; cursor: pointer; font-size: 13px; }
.sheet-item.answered { background: #409eff; border-color: #409eff; color: #fff; }
.legend { display: flex; gap: 16px; margin-top: 16px; color: #909399; font-size: 12px; }
.dot { display: inline-block; width: 10px; height: 10px; border-radius: 3px; border: 1px solid #dcdfe6; margin-right: 4px; }
.dot.done { background: #409eff; border-color: #409eff; }
.result { text-align: center; padding: 10px 0; }
.result-icon { font-size: 44px; color: #67c23a; }
.result-score { font-size: 30px; font-weight: 700; margin: 8px 0 4px; color: #303133; }
.result-tip { color: #909399; font-size: 13px; }
.result-warn { margin-top: 10px; color: #f56c6c; font-size: 13px; font-weight: 600; }
</style>
