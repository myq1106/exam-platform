<template>
  <view class="wrong">
    <!-- 错题重练 -->
    <view class="replay card">
      <view class="replay-info">
        <text class="replay-title">错题重练</text>
        <text class="replay-sub">根据错题自动组卷，针对性巩固薄弱点</text>
      </view>
      <button
        class="btn btn-primary replay-btn"
        :loading="starting"
        :disabled="starting"
        @click="startReplay"
      >
        开始重练
      </button>
    </view>

    <view v-if="loading && !list.length" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!list.length" class="empty">
      <text class="icon">✅</text>
      <text class="text">暂无错题，继续保持！</text>
    </view>

    <view v-else>
      <view class="w-card card" v-for="w in list" :key="w.questionId">
        <view class="w-head">
          <text :class="['tag', typeInfo(w.questionType).tag]">{{ typeInfo(w.questionType).label }}</text>
          <text class="tag tag-violet" style="margin-left: 12rpx">难度 {{ '★'.repeat(w.difficulty || 1) }}</text>
          <view class="spacer"></view>
          <text class="tag tag-red">错 {{ w.wrongCount }} 次</text>
        </view>

        <view class="w-title">{{ w.title }}</view>

        <view v-if="w.questionType !== 3" class="opts">
          <view
            v-for="opt in optMap[w.questionId]"
            :key="opt.key"
            class="opt"
            :class="optClass(w, opt.key)"
          >
            <text class="opt-key">{{ opt.key }}</text>
            <text class="opt-text">{{ opt.text }}</text>
            <text v-if="isCorrect(w, opt.key)" class="opt-flag correct">✓ 正确</text>
            <text v-else-if="isWrong(w, opt.key)" class="opt-flag wrong">✗ 你选错</text>
          </view>
        </view>

        <view class="w-ans">
          <view class="ans-row">
            <text class="ans-label">我的答案</text>
            <text class="ans-value wrong-text">{{ displayWrong(w) }}</text>
          </view>
          <view class="ans-row">
            <text class="ans-label">正确答案</text>
            <text class="ans-value right-text">{{ w.questionType !== 3 ? displayStandard(w) : w.standardAnswer }}</text>
          </view>
        </view>

        <view class="w-foot">
          <text class="muted" v-if="w.knowledgeName">知识点：{{ w.knowledgeName }}</text>
          <text class="muted">最近答错：{{ (w.lastWrongTime || '').slice(0, 16) }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { wrongQuestionsApi, startWrongPracticeApi } from '@/api'
import { parseOptions, typeInfo } from '@/utils'

const list = ref([])
const loading = ref(false)
const starting = ref(false)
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
function isCorrect(w, key) {
  return answerKeys(w.standardAnswer).includes(key)
}
function isWrong(w, key) {
  return isCorrect(w, key) ? false : answerKeys(w.wrongAnswer).includes(key)
}
function optClass(w, key) {
  if (isCorrect(w, key)) return 'opt-correct'
  if (isWrong(w, key)) return 'opt-wrong'
  return ''
}
function displayWrong(w) {
  return answerKeys(w.wrongAnswer).join('、') || '（未作答）'
}
function displayStandard(w) {
  return answerKeys(w.standardAnswer).join('、')
}

async function load() {
  loading.value = true
  try {
    list.value = (await wrongQuestionsApi()) || []
    list.value.forEach((w) => {
      optMap[w.questionId] = parseOptions(w.options)
    })
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function startReplay() {
  if (starting.value) return
  starting.value = true
  try {
    const paper = await startWrongPracticeApi()
    uni.navigateTo({
      url: `/pages/exam/exam?paperId=${paper.id}&paperName=${encodeURIComponent(
        paper.paperName || '错题重练'
      )}&limit=${paper.limitMinutes || 0}`
    })
  } catch (e) {
    uni.showToast({ title: e.message || '组卷失败', icon: 'none' })
  } finally {
    starting.value = false
  }
}

onShow(load)

onPullDownRefresh(async () => {
  await load()
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.wrong {
  padding-top: 24rpx;
  padding-bottom: 40rpx;
}
.replay {
  display: flex;
  align-items: center;
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  color: #ffffff;
}
.replay-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.replay-title {
  font-size: 32rpx;
  font-weight: 700;
}
.replay-sub {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.8);
  margin-top: 6rpx;
}
.replay-btn {
  width: 200rpx;
  height: 68rpx;
  font-size: 26rpx;
  background: #ffffff;
  color: #3b5bfe;
  margin: 0 0 0 24rpx;
  flex-shrink: 0;
}
.w-head {
  display: flex;
  align-items: center;
  margin-bottom: 20rpx;
}
.spacer {
  flex: 1;
}
.w-title {
  font-size: 30rpx;
  font-weight: 500;
  line-height: 1.6;
  margin-bottom: 20rpx;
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
.w-ans {
  background: #f7f8fc;
  border-radius: 14rpx;
  padding: 20rpx 24rpx;
  margin-bottom: 16rpx;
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
  word-break: break-word;
}
.wrong-text {
  color: #dc2626;
}
.right-text {
  color: #16a34a;
}
.w-foot {
  display: flex;
  justify-content: space-between;
  font-size: 22rpx;
}
</style>
