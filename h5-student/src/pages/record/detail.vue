<template>
  <view class="record-detail">
    <view v-if="loading" class="empty"><text class="text">加载中…</text></view>

    <template v-else-if="detail">
      <!-- 成绩概览 -->
      <view class="summary card">
        <view class="between">
          <text class="s-name ellipsis">{{ detail.paperName }}</text>
          <text :class="['tag', statusInfo(detail.status).tag]">{{ statusInfo(detail.status).label }}</text>
        </view>
        <view class="s-scores">
          <view class="s-item">
            <text class="s-num">{{ fmtScore(detail.totalScore) }}</text>
            <text class="s-label">总分</text>
          </view>
          <view class="s-item">
            <text class="s-num">{{ fmtScore(detail.objectiveScore) }}</text>
            <text class="s-label">客观题</text>
          </view>
          <view class="s-item">
            <text class="s-num">{{ fmtScore(detail.subjectiveScore) }}</text>
            <text class="s-label">主观题</text>
          </view>
        </view>
        <view class="s-meta">
          <text>交卷：{{ detail.submitTime || '--' }}</text>
          <text v-if="detail.gradedTime">批阅：{{ detail.gradedTime }}</text>
        </view>
      </view>

      <!-- 逐题明细 -->
      <view class="q-card card" v-for="(q, idx) in detail.questions" :key="q.id || q.questionId">
        <view class="q-head">
          <text class="q-no">{{ idx + 1 }}</text>
          <text :class="['tag', typeInfo(q.questionType).tag]">{{ typeInfo(q.questionType).label }}</text>
          <view class="spacer"></view>
          <text v-if="q.questionType !== 3 && q.isCorrect !== null" :class="['tag', q.isCorrect === 1 ? 'tag-green' : 'tag-red']">
            {{ q.isCorrect === 1 ? '答对' : '答错' }}
          </text>
          <text v-else-if="q.questionType === 3 && q.status === 1" class="tag tag-green">已批阅</text>
          <text v-else-if="q.questionType === 3" class="tag tag-amber">待批阅</text>
        </view>

        <view class="q-title">{{ q.title }}</view>

        <!-- 选项（客观题） -->
        <view v-if="q.questionType !== 3" class="opts">
          <view
            v-for="opt in optMap[q.questionId]"
            :key="opt.key"
            class="opt"
            :class="optClass(q, opt.key)"
          >
            <text class="opt-key">{{ opt.key }}</text>
            <text class="opt-text">{{ opt.text }}</text>
            <text v-if="isCorrectKey(q, opt.key)" class="opt-flag correct">✓ 正确</text>
            <text v-else-if="isWrongKey(q, opt.key)" class="opt-flag wrong">✗ 你的答案</text>
          </view>
        </view>

        <!-- 作答与解析 -->
        <view class="ans-box">
          <view class="ans-row">
            <text class="ans-label">你的作答</text>
            <text class="ans-value">{{ displayAnswer(q) || '（未作答）' }}</text>
          </view>
          <view class="ans-row" v-if="q.standardAnswer">
            <text class="ans-label">参考答案</text>
            <text class="ans-value">{{ q.questionType !== 3 ? displayStandard(q) : q.standardAnswer }}</text>
          </view>
          <view class="ans-row">
            <text class="ans-label">得分</text>
            <text class="ans-value score">{{ fmtScore(q.score) }} / {{ fmtScore(q.fullScore) }} 分</text>
          </view>
        </view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { myRecordDetailApi } from '@/api'
import { fmtScore, parseOptions, statusInfo, typeInfo } from '@/utils'

const loading = ref(false)
const detail = ref(null)
const optMap = reactive({})

function answerKeys(str) {
  if (!str) return []
  try {
    const arr = JSON.parse(str)
    if (Array.isArray(arr)) return arr.map((s) => String(s))
  } catch (e) {
    /* ignore */
  }
  return String(str)
    .split(/[,，]/)
    .map((s) => s.trim())
    .filter(Boolean)
}

function isCorrectKey(q, key) {
  return answerKeys(q.standardAnswer).includes(key)
}
function isWrongKey(q, key) {
  return isCorrectKey(q, key) ? false : answerKeys(q.answer).includes(key)
}
function optClass(q, key) {
  if (isCorrectKey(q, key)) return 'opt-correct'
  if (isWrongKey(q, key)) return 'opt-wrong'
  return ''
}
function displayAnswer(q) {
  if (q.questionType === 3) return q.answer || ''
  return answerKeys(q.answer).join('、')
}
function displayStandard(q) {
  return answerKeys(q.standardAnswer).join('、')
}

async function load(id) {
  loading.value = true
  try {
    const data = await myRecordDetailApi(id)
    detail.value = data
    ;(data.questions || []).forEach((q) => {
      optMap[q.questionId] = parseOptions(q.options)
    })
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

onLoad((options) => {
  if (options.recordId) load(options.recordId)
})
</script>

<style scoped>
.record-detail {
  padding-top: 24rpx;
  padding-bottom: 40rpx;
}
.summary {
  display: flex;
  flex-direction: column;
}
.s-name {
  font-size: 32rpx;
  font-weight: 700;
  max-width: 440rpx;
}
.s-scores {
  display: flex;
  margin: 28rpx 0;
}
.s-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.s-num {
  font-size: 44rpx;
  font-weight: 700;
  color: #3b5bfe;
  line-height: 1.2;
}
.s-label {
  font-size: 22rpx;
  color: #9aa0b5;
  margin-top: 8rpx;
}
.s-meta {
  display: flex;
  justify-content: space-between;
  font-size: 22rpx;
  color: #9aa0b5;
}

.q-head {
  display: flex;
  align-items: center;
  margin-bottom: 20rpx;
}
.q-no {
  width: 44rpx;
  height: 44rpx;
  border-radius: 12rpx;
  background: #eef2ff;
  color: #3b5bfe;
  font-size: 24rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16rpx;
}
.q-head .tag {
  margin-right: 12rpx;
}
.spacer {
  flex: 1;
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
  gap: 16rpx;
  margin-bottom: 24rpx;
}
.opt {
  display: flex;
  align-items: center;
  padding: 20rpx 24rpx;
  border-radius: 14rpx;
  background: #f7f8fc;
  border: 2rpx solid transparent;
}
.opt-correct {
  background: #e9f9ef;
  border-color: #22c55e;
}
.opt-wrong {
  background: #feecec;
  border-color: #ef4444;
}
.opt-key {
  font-weight: 700;
  margin-right: 16rpx;
  color: #6b7280;
}
.opt-text {
  flex: 1;
  font-size: 26rpx;
  color: #1f2430;
}
.opt-flag {
  font-size: 22rpx;
  font-weight: 600;
  margin-left: 12rpx;
}
.opt-flag.correct {
  color: #16a34a;
}
.opt-flag.wrong {
  color: #dc2626;
}

.ans-box {
  background: #f7f8fc;
  border-radius: 14rpx;
  padding: 20rpx 24rpx;
}
.ans-row {
  display: flex;
  padding: 8rpx 0;
}
.ans-label {
  width: 140rpx;
  color: #6b7280;
  font-size: 24rpx;
  flex-shrink: 0;
}
.ans-value {
  flex: 1;
  font-size: 26rpx;
  color: #1f2430;
  word-break: break-word;
}
.ans-value.score {
  color: #3b5bfe;
  font-weight: 700;
}
</style>
