<template>
  <view class="exam-page">
    <!-- 自定义顶部导航 -->
    <view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="back" @click="onBack">
          <text class="back-arrow">‹</text>
        </view>
        <view class="nav-mid">
          <text class="nav-title ellipsis">{{ paperName }}</text>
          <text v-if="limitSeconds > 0" class="nav-sub">已答 {{ answeredCount }}/{{ questions.length }} 题</text>
        </view>
        <view v-if="limitSeconds > 0" class="timer" :class="{ danger: limitSeconds <= 60 }">
          {{ timerText }}
        </view>
      </view>
    </view>

    <!-- 题目列表 -->
    <view class="body">
      <view v-if="loading" class="empty"><text class="text">试卷加载中…</text></view>

      <view
        v-else
        v-for="(q, idx) in questions"
        :key="q.questionId"
        :id="'q-' + q.questionId"
        class="q-card"
        :class="{ highlighted: highlightId === q.questionId }"
      >
        <view class="q-head">
          <view class="q-no">{{ idx + 1 }}</view>
          <text :class="['tag', typeInfo(q.questionType).tag]">{{ typeInfo(q.questionType).label }}</text>
          <text class="tag tag-gray">{{ fmtScore(q.score) }} 分</text>
        </view>
        <view class="q-title">{{ q.title }}</view>

        <!-- 单选 / 多选 -->
        <view v-if="q.questionType !== 3" class="opts">
          <view
            v-for="opt in optMap[q.questionId]"
            :key="opt.key"
            class="opt"
            :class="{ active: isSelected(q.questionId, opt.key) }"
            @click="toggle(q, opt.key)"
          >
            <view class="opt-indicator" :class="{ checked: isSelected(q.questionId, opt.key) }">
              <text v-if="isSelected(q.questionId, opt.key)">{{ q.questionType === 2 ? '✓' : '' }}</text>
            </view>
            <text class="opt-key">{{ opt.key }}</text>
            <text class="opt-text">{{ opt.text }}</text>
          </view>
        </view>

        <!-- 简答 -->
        <view v-else class="subjective">
          <textarea
            class="textarea"
            :value="answers[q.questionId] || ''"
            placeholder="请输入你的答案…"
            placeholder-class="ph"
            maxlength="-1"
            @input="onInput(q.questionId, $event)"
          />
        </view>
      </view>
    </view>

    <!-- 底部操作 -->
    <view class="footer">
      <view class="sheet-btn" @click="sheetOpen = true">
        <text class="sheet-icon">▦</text>
        <text>答题卡</text>
      </view>
      <button class="btn btn-primary submit-btn" :loading="submitting" @click="onSubmit">交 卷</button>
    </view>

    <!-- 答题卡弹层 -->
    <view v-if="sheetOpen" class="mask" @click="sheetOpen = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">答题卡</text>
          <text class="sheet-progress">{{ answeredCount }} / {{ questions.length }} 已答</text>
        </view>
        <view class="sheet-grid">
          <view
            v-for="(q, idx) in questions"
            :key="q.questionId"
            class="sheet-cell"
            :class="{ done: isAnswered(q.questionId) }"
            @click="jumpTo(q.questionId)"
          >
            {{ idx + 1 }}
          </view>
        </view>
        <view class="legend">
          <text class="legend-item"><text class="dot done"></text>已答</text>
          <text class="legend-item"><text class="dot"></text>未答</text>
        </view>
        <button class="btn btn-primary" @click="sheetOpen = false">返回题目</button>
      </view>
    </view>

    <!-- 交卷结果 -->
    <view v-if="result" class="mask result-mask">
      <view class="result-card">
        <view class="result-icon">{{ result.status === 1 ? '🎉' : '📝' }}</view>
        <text class="result-title">交卷成功</text>
        <view class="result-scores">
          <view class="rs-item">
            <text class="rs-num">{{ fmtScore(result.objectiveScore) }}</text>
            <text class="rs-label">客观题得分</text>
          </view>
          <view class="rs-item">
            <text class="rs-num">{{ fmtScore(result.subjectiveScore) }}</text>
            <text class="rs-label">主观题得分</text>
          </view>
          <view class="rs-item">
            <text class="rs-num">{{ fmtScore(result.totalScore) }}</text>
            <text class="rs-label">当前总分</text>
          </view>
        </view>
        <text class="result-tip">
          {{ result.status === 1 ? '所有题目已判分完成' : '主观题待教师批阅，批阅完成后可查看最终成绩' }}
        </text>
        <view class="result-btns">
          <button class="btn btn-outline" @click="goRecords">查看记录</button>
          <button class="btn btn-primary" @click="goHome">返回首页</button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { paperDetailApi, submitAnswerApi } from '@/api'
import { fmtScore, isEmptyAnswer, parseOptions, typeInfo } from '@/utils'

const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

const loading = ref(false)
const submitting = ref(false)
const paperId = ref(null)
const paperName = ref('')
const questions = ref([])
const answers = reactive({})
const optMap = reactive({})
const limitSeconds = ref(0)
const remaining = ref(0)
const sheetOpen = ref(false)
const highlightId = ref(null)
const result = ref(null)
let timer = null

const answeredCount = computed(() => questions.value.filter((q) => isAnswered(q.questionId)).length)
const timerText = computed(() => {
  const m = Math.floor(remaining.value / 60)
  const s = remaining.value % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

function isAnswered(qid) {
  return !isEmptyAnswer(answers[qid])
}
function isSelected(qid, key) {
  const v = answers[qid]
  return Array.isArray(v) ? v.includes(key) : v === key
}
function toggle(q, key) {
  const qid = q.questionId
  if (q.questionType === 2) {
    const arr = Array.isArray(answers[qid]) ? answers[qid].slice() : []
    const i = arr.indexOf(key)
    if (i >= 0) arr.splice(i, 1)
    else arr.push(key)
    answers[qid] = arr
  } else {
    answers[qid] = answers[qid] === key ? '' : key
  }
}
function onInput(qid, e) {
  answers[qid] = e.detail.value
}

function answerToString(q) {
  const v = answers[q.questionId]
  if (q.questionType === 2) {
    return (Array.isArray(v) ? v : []).slice().sort().join(',')
  }
  return (v || '').trim()
}

function buildPayload() {
  return questions.value
    .map((q) => ({ questionId: q.questionId, answer: answerToString(q) }))
    .filter((item) => item.answer !== '')
}

async function load() {
  loading.value = true
  try {
    const paper = await paperDetailApi(paperId.value)
    paperName.value = paper.paperName || paperName.value
    questions.value = paper.questions || []
    questions.value.forEach((q) => {
      optMap[q.questionId] = parseOptions(q.options)
      answers[q.questionId] = answers[q.questionId] || (q.questionType === 2 ? [] : '')
    })
    if (paper.limitMinutes && paper.limitMinutes > 0) {
      limitSeconds.value = paper.limitMinutes * 60
      remaining.value = limitSeconds.value
      startTimer()
    }
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function startTimer() {
  clearTimer()
  timer = setInterval(() => {
    if (remaining.value <= 0) {
      clearTimer()
      autoSubmit()
      return
    }
    remaining.value--
  }, 1000)
}
function clearTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

function doSubmit() {
  const payload = buildPayload()
  if (payload.length === 0) {
    uni.showToast({ title: '请至少作答一题', icon: 'none' })
    return
  }
  submitting.value = true
  submitAnswerApi({ paperId: paperId.value, answers: payload })
    .then((data) => {
      clearTimer()
      result.value = data
    })
    .catch((e) => uni.showToast({ title: e.message || '交卷失败', icon: 'none' }))
    .finally(() => {
      submitting.value = false
    })
}

function onSubmit() {
  const pending = questions.value.length - answeredCount.value
  if (pending > 0) {
    uni.showModal({
      title: '提示',
      content: `还有 ${pending} 题未作答，未作答题目将按 0 分处理，确定交卷吗？`,
      confirmText: '确定交卷',
      cancelText: '再检查一下',
      success: (r) => {
        if (r.confirm) doSubmit()
      }
    })
    return
  }
  doSubmit()
}

function autoSubmit() {
  const payload = buildPayload()
  if (payload.length === 0) return
  submitAnswerApi({ paperId: paperId.value, answers: payload })
    .then((data) => {
      result.value = data
    })
    .catch(() => {})
}

function jumpTo(qid) {
  sheetOpen.value = false
  highlightId.value = qid
  uni.pageScrollTo({ selector: `#q-${qid}`, duration: 200 })
  setTimeout(() => {
    highlightId.value = null
  }, 1600)
}

function onBack() {
  uni.showModal({
    title: '提示',
    content: '退出后本次作答将不会保存，确定退出吗？',
    confirmText: '退出',
    cancelText: '继续答题',
    success: (r) => {
      if (r.confirm) uni.navigateBack()
    }
  })
}

function goRecords() {
  uni.switchTab({ url: '/pages/records/records' })
}
function goHome() {
  uni.switchTab({ url: '/pages/index/index' })
}

onLoad((options) => {
  paperId.value = options.paperId
  if (options.paperName) paperName.value = decodeURIComponent(options.paperName)
  load()
})

onUnload(clearTimer)
</script>

<style scoped>
.exam-page {
  min-height: 100vh;
  background: #f5f6fa;
  display: flex;
  flex-direction: column;
}
.nav {
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  color: #ffffff;
}
.nav-inner {
  height: 88rpx;
  display: flex;
  align-items: center;
  padding: 0 24rpx;
}
.back {
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.back-arrow {
  font-size: 52rpx;
  line-height: 1;
}
.nav-mid {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 0 16rpx;
  overflow: hidden;
}
.nav-title {
  font-size: 30rpx;
  font-weight: 600;
  max-width: 380rpx;
}
.nav-sub {
  font-size: 20rpx;
  color: rgba(255, 255, 255, 0.8);
}
.timer {
  background: rgba(255, 255, 255, 0.18);
  border-radius: 999rpx;
  padding: 10rpx 20rpx;
  font-size: 26rpx;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.timer.danger {
  background: #ef4444;
}

.body {
  flex: 1;
  padding: 24rpx 24rpx 140rpx;
}
.q-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 24rpx rgba(31, 41, 55, 0.04);
  transition: box-shadow 0.3s;
}
.q-card.highlighted {
  box-shadow: 0 0 0 3rpx #3b5bfe;
}
.q-head {
  display: flex;
  align-items: center;
  margin-bottom: 20rpx;
}
.q-no {
  width: 48rpx;
  height: 48rpx;
  border-radius: 12rpx;
  background: #eef2ff;
  color: #3b5bfe;
  font-size: 26rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16rpx;
}
.q-head .tag {
  margin-right: 12rpx;
}
.q-title {
  font-size: 30rpx;
  font-weight: 500;
  line-height: 1.6;
  margin-bottom: 24rpx;
  white-space: pre-wrap;
  word-break: break-word;
}

.opts {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}
.opt {
  display: flex;
  align-items: center;
  padding: 24rpx;
  border-radius: 16rpx;
  background: #f7f8fc;
  border: 2rpx solid transparent;
}
.opt.active {
  background: #eef2ff;
  border-color: #3b5bfe;
}
.opt-indicator {
  width: 40rpx;
  height: 40rpx;
  border-radius: 50%;
  border: 3rpx solid #c7cdd9;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24rpx;
  color: #ffffff;
  margin-right: 20rpx;
  flex-shrink: 0;
}
.opt-indicator.checked {
  background: #3b5bfe;
  border-color: #3b5bfe;
}
.opt-key {
  font-weight: 700;
  margin-right: 16rpx;
  color: #6b7280;
}
.opt.active .opt-key {
  color: #3b5bfe;
}
.opt-text {
  font-size: 28rpx;
  color: #1f2430;
  word-break: break-word;
}

.subjective .textarea {
  width: 100%;
  min-height: 200rpx;
  background: #f7f8fc;
  border-radius: 16rpx;
  padding: 24rpx;
  font-size: 28rpx;
  line-height: 1.6;
}
.ph {
  color: #b6bccb;
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -4rpx 24rpx rgba(31, 41, 55, 0.06);
}
.sheet-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #6b7280;
  font-size: 22rpx;
  margin-right: 24rpx;
}
.sheet-icon {
  font-size: 36rpx;
  line-height: 1;
  margin-bottom: 4rpx;
}
.submit-btn {
  flex: 1;
}

.mask {
  position: fixed;
  inset: 0;
  background: rgba(17, 24, 39, 0.5);
  z-index: 100;
}
.sheet {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  background: #ffffff;
  border-radius: 28rpx 28rpx 0 0;
  padding: 40rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
}
.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 32rpx;
}
.sheet-title {
  font-size: 32rpx;
  font-weight: 700;
}
.sheet-progress {
  font-size: 24rpx;
  color: #9aa0b5;
}
.sheet-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
}
.sheet-cell {
  width: 84rpx;
  height: 84rpx;
  border-radius: 16rpx;
  background: #f0f2f6;
  color: #6b7280;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
}
.sheet-cell.done {
  background: #eef2ff;
  color: #3b5bfe;
  font-weight: 700;
}
.legend {
  display: flex;
  gap: 32rpx;
  margin: 32rpx 0;
  font-size: 24rpx;
  color: #6b7280;
}
.legend-item {
  display: flex;
  align-items: center;
}
.dot {
  display: inline-block;
  width: 24rpx;
  height: 24rpx;
  border-radius: 6rpx;
  background: #f0f2f6;
  margin-right: 10rpx;
}
.dot.done {
  background: #3b5bfe;
}

.result-mask {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48rpx;
}
.result-card {
  width: 100%;
  background: #ffffff;
  border-radius: 28rpx;
  padding: 48rpx 40rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.result-icon {
  font-size: 80rpx;
  margin-bottom: 16rpx;
}
.result-title {
  font-size: 38rpx;
  font-weight: 700;
}
.result-scores {
  display: flex;
  width: 100%;
  margin: 40rpx 0;
}
.rs-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.rs-num {
  font-size: 44rpx;
  font-weight: 700;
  color: #3b5bfe;
}
.rs-label {
  font-size: 22rpx;
  color: #9aa0b5;
  margin-top: 8rpx;
}
.result-tip {
  font-size: 24rpx;
  color: #6b7280;
  text-align: center;
  margin-bottom: 40rpx;
}
.result-btns {
  display: flex;
  width: 100%;
  gap: 24rpx;
}
.result-btns .btn {
  flex: 1;
}
</style>
