<template>
  <view class="recommend">
    <!-- 顶部控制 -->
    <view class="ctrl card">
      <view class="ctrl-row">
        <text class="ctrl-label">推荐数量</text>
        <view class="count-pills">
          <text
            v-for="c in [5, 10, 20]"
            :key="c"
            class="pill"
            :class="{ active: count === c }"
            @click="setCount(c)"
          >
            {{ c }}
          </text>
        </view>
        <view class="spacer"></view>
        <button class="btn btn-outline refresh-btn" :loading="loading" @click="load">换一批</button>
      </view>
      <view class="ctrl-tip muted">依据你的薄弱知识点，为你个性化推荐习题</view>
    </view>

    <view v-if="loading && !list.length" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!list.length" class="empty">
      <text class="icon">🧭</text>
      <text class="text">暂无推荐题目</text>
    </view>

    <view v-else>
      <view class="q-card card" v-for="(q, idx) in list" :key="q.id">
        <view class="q-head">
          <text class="q-no">{{ idx + 1 }}</text>
          <text :class="['tag', typeInfo(q.questionType).tag]">{{ typeInfo(q.questionType).label }}</text>
          <text class="tag tag-violet" style="margin-left: 12rpx">难度 {{ '★'.repeat(q.difficulty || 1) }}</text>
          <view class="spacer"></view>
          <text class="tag tag-blue" v-if="q.knowledgeName">{{ q.knowledgeName }}</text>
        </view>

        <view class="q-title">{{ q.title }}</view>

        <view v-if="q.questionType !== 3" class="opts">
          <view
            v-for="opt in optMap[q.id]"
            :key="opt.key"
            class="opt"
            :class="{ 'opt-correct': revealed[q.id] && isCorrect(q, opt.key) }"
          >
            <text class="opt-key">{{ opt.key }}</text>
            <text class="opt-text">{{ opt.text }}</text>
          </view>
        </view>

        <view v-if="revealed[q.id]" class="ans-box">
          <text class="ans-label">参考答案：</text>
          <text class="ans-value">{{ q.questionType !== 3 ? displayStandard(q) : q.standardAnswer }}</text>
        </view>

        <view class="reveal-btn" @click="toggleReveal(q)">
          <text>{{ revealed[q.id] ? '收起答案' : '查看答案' }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { recommendApi } from '@/api'
import { parseOptions, typeInfo } from '@/utils'

const count = ref(5)
const list = ref([])
const loading = ref(false)
const optMap = reactive({})
const revealed = reactive({})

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
function isCorrect(q, key) {
  return answerKeys(q.standardAnswer).includes(key)
}
function displayStandard(q) {
  return answerKeys(q.standardAnswer).join('、')
}
function toggleReveal(q) {
  revealed[q.id] = !revealed[q.id]
}
function setCount(c) {
  count.value = c
  load()
}

async function load() {
  loading.value = true
  try {
    list.value = (await recommendApi(count.value)) || []
    list.value.forEach((q) => {
      optMap[q.id] = parseOptions(q.options)
    })
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

onShow(load)
</script>

<style scoped>
.recommend {
  padding-top: 24rpx;
  padding-bottom: 40rpx;
}
.ctrl-row {
  display: flex;
  align-items: center;
}
.ctrl-label {
  font-size: 26rpx;
  color: #6b7280;
  margin-right: 16rpx;
}
.count-pills {
  display: flex;
  gap: 12rpx;
}
.pill {
  padding: 8rpx 24rpx;
  border-radius: 999rpx;
  background: #f0f2f6;
  color: #6b7280;
  font-size: 24rpx;
}
.pill.active {
  background: #3b5bfe;
  color: #ffffff;
}
.spacer {
  flex: 1;
}
.refresh-btn {
  height: 64rpx;
  padding: 0 28rpx;
  font-size: 24rpx;
  border-radius: 32rpx;
  display: flex;
  align-items: center;
}
.ctrl-tip {
  margin-top: 16rpx;
  font-size: 22rpx;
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
  margin-bottom: 20rpx;
  white-space: pre-wrap;
  word-break: break-word;
}
.opts {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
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
.ans-box {
  margin-top: 20rpx;
  background: #e9f9ef;
  border-radius: 14rpx;
  padding: 20rpx 24rpx;
  font-size: 26rpx;
}
.ans-label {
  color: #16a34a;
  font-weight: 600;
}
.ans-value {
  color: #1f2430;
  word-break: break-word;
}
.reveal-btn {
  margin-top: 20rpx;
  text-align: right;
  color: #3b5bfe;
  font-size: 24rpx;
  font-weight: 600;
}
</style>
