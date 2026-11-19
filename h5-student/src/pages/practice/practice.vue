<template>
  <view class="practice">
    <!-- 顶部说明 -->
    <view class="intro">
      <text class="intro-title">练习中心</text>
      <text class="intro-desc">按章节、难度随机组卷，随时巩固知识点。练习卷不计入考试成绩。</text>
    </view>

    <!-- 章节练习配置 -->
    <view class="card">
      <view class="field">
        <text class="label">知识点</text>
        <picker
          mode="selector"
          :range="knowledgeOptions"
          range-key="name"
          :value="knowledgeIndex"
          @change="onKnowledgeChange"
        >
          <view class="picker">
            <text class="picker-text ellipsis">{{ knowledgeOptions[knowledgeIndex].name }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="field">
        <text class="label">题目数量</text>
        <view class="pills">
          <text
            v-for="c in countOptions"
            :key="c"
            class="pill"
            :class="{ active: count === c }"
            @click="count = c"
          >
            {{ c }} 题
          </text>
        </view>
      </view>

      <view class="field">
        <text class="label">难度</text>
        <view class="pills">
          <text class="pill" :class="{ active: difficulty === 0 }" @click="difficulty = 0">不限</text>
          <text
            v-for="d in [1, 2, 3, 4, 5]"
            :key="d"
            class="pill"
            :class="{ active: difficulty === d }"
            @click="difficulty = d"
          >
            {{ d }} 星
          </text>
        </view>
      </view>

      <button
        class="btn btn-primary"
        :loading="loading === 'chapter'"
        :disabled="!!loading"
        @click="startChapter"
      >
        开始章节练习
      </button>
    </view>

    <!-- 每日一练 -->
    <view class="card daily-card" @click="startDaily">
      <view class="daily-icon">☀️</view>
      <view class="daily-info">
        <text class="daily-title">每日一练</text>
        <text class="daily-sub">每天 10 道随机题，保持手感</text>
      </view>
      <text class="daily-go">{{ loading === 'daily' ? '生成中…' : '去练习 ›' }}</text>
    </view>

    <!-- 底部错题重练 -->
    <view class="footer">
      <button
        class="btn btn-outline"
        :loading="loading === 'wrong'"
        :disabled="!!loading"
        @click="startWrong"
      >
        错题重练
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import {
  listKnowledge,
  startChapterPracticeApi,
  startDailyPracticeApi,
  startWrongPracticeApi
} from '@/api'

const countOptions = [5, 10, 20]
const knowledgeOptions = ref([{ id: null, name: '不限章节' }])
const knowledgeIndex = ref(0)
const count = ref(10)
const difficulty = ref(0)
const loading = ref('')

function onKnowledgeChange(e) {
  knowledgeIndex.value = Number(e.detail.value) || 0
}

async function loadKnowledge() {
  try {
    const list = (await listKnowledge()) || []
    knowledgeOptions.value = [{ id: null, name: '不限章节' }, ...list]
  } catch (e) {
    uni.showToast({ title: e.message || '知识点加载失败', icon: 'none' })
  }
}

function openPaper(paper) {
  if (!paper || !paper.id) {
    uni.showToast({ title: '组卷失败，请稍后重试', icon: 'none' })
    return
  }
  uni.navigateTo({
    url: `/pages/exam/exam?paperId=${paper.id}&paperName=${encodeURIComponent(
      paper.paperName || '练习'
    )}&limit=${paper.limitMinutes || 0}`
  })
}

async function run(type, requestFn) {
  if (loading.value) return
  loading.value = type
  try {
    const paper = await requestFn()
    openPaper(paper)
  } catch (e) {
    uni.showToast({ title: e.message || '生成练习失败', icon: 'none' })
  } finally {
    loading.value = ''
  }
}

function startChapter() {
  const data = { count: count.value }
  const kp = knowledgeOptions.value[knowledgeIndex.value]
  if (kp && kp.id) data.knowledgeId = kp.id
  if (difficulty.value) data.difficulty = difficulty.value
  run('chapter', () => startChapterPracticeApi(data))
}

function startDaily() {
  run('daily', startDailyPracticeApi)
}

function startWrong() {
  run('wrong', startWrongPracticeApi)
}

onLoad(loadKnowledge)
</script>

<style scoped>
.practice {
  padding-top: 24rpx;
  padding-bottom: 200rpx;
}
.intro {
  margin: 0 24rpx 24rpx;
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  border-radius: 24rpx;
  padding: 36rpx 32rpx;
  display: flex;
  flex-direction: column;
  color: #ffffff;
}
.intro-title {
  font-size: 36rpx;
  font-weight: 700;
}
.intro-desc {
  margin-top: 12rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.82);
  line-height: 1.6;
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
.picker {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #f7f8fc;
  border-radius: 14rpx;
  padding: 22rpx 24rpx;
}
.picker-text {
  font-size: 28rpx;
  color: #1f2430;
  max-width: 540rpx;
}
.picker-arrow {
  font-size: 36rpx;
  color: #c7cdd9;
}
.pills {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}
.pill {
  padding: 10rpx 28rpx;
  border-radius: 999rpx;
  background: #f0f2f6;
  color: #6b7280;
  font-size: 24rpx;
}
.pill.active {
  background: #3b5bfe;
  color: #ffffff;
}

.daily-card {
  display: flex;
  align-items: center;
}
.daily-icon {
  width: 80rpx;
  height: 80rpx;
  border-radius: 22rpx;
  background: #fff4e0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
  margin-right: 24rpx;
}
.daily-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.daily-title {
  font-size: 30rpx;
  font-weight: 600;
}
.daily-sub {
  font-size: 22rpx;
  color: #9aa0b5;
  margin-top: 6rpx;
}
.daily-go {
  font-size: 24rpx;
  color: #3b5bfe;
  font-weight: 600;
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 20rpx 40rpx calc(20rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -4rpx 24rpx rgba(31, 41, 55, 0.06);
}
</style>
