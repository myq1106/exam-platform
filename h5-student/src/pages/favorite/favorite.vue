<template>
  <view class="favorite">
    <view class="section-head" v-if="list.length">
      <text class="sec-title">我的收藏</text>
      <text class="sec-count">{{ list.length }} 题</text>
    </view>

    <view v-if="loading && !list.length" class="empty"><text class="text">加载中…</text></view>
    <view v-else-if="!list.length" class="empty">
      <text class="icon">⭐</text>
      <text class="text">还没有收藏题目</text>
      <text class="text sub">在答题或推荐中收藏感兴趣的题目吧</text>
    </view>

    <view v-else>
      <view
        class="q-card card"
        v-for="(q, idx) in list"
        :key="q.id"
        @click="toggleExpand(q.id)"
      >
        <view class="q-head">
          <text class="q-no">{{ idx + 1 }}</text>
          <text :class="['tag', typeInfo(q.questionType).tag]">{{ typeInfo(q.questionType).label }}</text>
          <text class="tag tag-violet" style="margin-left: 12rpx">难度 {{ '★'.repeat(q.difficulty || 1) }}</text>
          <view class="spacer"></view>
          <text class="tag tag-gray">{{ fmtScore(q.score) }} 分</text>
        </view>

        <view class="q-title">{{ q.title }}</view>

        <view class="q-meta">
          <text class="muted" v-if="q.knowledgeName">知识点：{{ q.knowledgeName }}</text>
          <text class="expand-tip">{{ expanded[q.id] ? '收起 ∨' : '展开答案 ∨' }}</text>
        </view>

        <template v-if="expanded[q.id]">
          <view v-if="q.questionType !== 3" class="opts">
            <view v-for="opt in optMap[q.id]" :key="opt.key" class="opt" :class="{ correct: isCorrect(q, opt.key) }">
              <text class="opt-key">{{ opt.key }}</text>
              <text class="opt-text">{{ opt.text }}</text>
            </view>
          </view>

          <view class="ans-box">
            <text class="ans-label">参考答案：</text>
            <text class="ans-value">{{ displayAnswer(q) }}</text>
          </view>
        </template>

        <view class="q-foot">
          <text class="unfav-btn" @click.stop="unfavorite(q)">取消收藏</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { favoriteListApi, toggleFavoriteApi } from '@/api'
import { fmtScore, parseOptions, typeInfo } from '@/utils'

const list = ref([])
const loading = ref(false)
const optMap = reactive({})
const expanded = reactive({})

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
function displayAnswer(q) {
  if (q.questionType === 3) return q.standardAnswer || '暂无参考答案'
  const keys = answerKeys(q.standardAnswer)
  return keys.length ? keys.join('、') : '暂无参考答案'
}
function toggleExpand(id) {
  expanded[id] = !expanded[id]
}

async function load() {
  loading.value = true
  try {
    list.value = (await favoriteListApi()) || []
    list.value.forEach((q) => {
      optMap[q.id] = parseOptions(q.options)
    })
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function unfavorite(q) {
  try {
    await toggleFavoriteApi(q.id)
    uni.showToast({ title: '已取消收藏', icon: 'none' })
    load()
  } catch (e) {
    uni.showToast({ title: e.message || '操作失败', icon: 'none' })
  }
}

onShow(load)
</script>

<style scoped>
.favorite {
  padding-top: 8rpx;
  padding-bottom: 40rpx;
}
.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 24rpx 28rpx 20rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
}
.sec-count {
  font-size: 24rpx;
  color: #9aa0b5;
}
.empty .text.sub {
  margin-top: 8rpx;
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
  margin-bottom: 16rpx;
  white-space: pre-wrap;
  word-break: break-word;
}
.q-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 22rpx;
}
.expand-tip {
  color: #3b5bfe;
  font-weight: 600;
}

.opts {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-top: 24rpx;
}
.opt {
  display: flex;
  align-items: center;
  padding: 20rpx 24rpx;
  border-radius: 14rpx;
  background: #f7f8fc;
  border: 2rpx solid transparent;
}
.opt.correct {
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
  word-break: break-word;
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
.q-foot {
  display: flex;
  justify-content: flex-end;
  margin-top: 20rpx;
}
.unfav-btn {
  padding: 8rpx 24rpx;
  border-radius: 999rpx;
  background: #feecec;
  color: #dc2626;
  font-size: 22rpx;
  font-weight: 600;
}
</style>
