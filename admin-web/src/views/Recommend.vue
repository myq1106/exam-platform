<template>
  <div class="recommend-page">
    <el-card shadow="never" class="ctrl-card">
      <div class="ctrl-row">
        <span class="ctrl-label">推荐数量</span>
        <el-radio-group v-model="count" size="small" @change="load">
          <el-radio-button v-for="c in [5, 10, 20]" :key="c" :value="c">{{ c }}</el-radio-button>
        </el-radio-group>
        <span class="ctrl-tip">依据你的薄弱知识点，为你个性化推荐习题</span>
        <div class="spacer"></div>
        <el-button type="primary" plain :loading="loading" @click="load">换一批</el-button>
      </div>
    </el-card>

    <el-card v-if="!loading && !questions.length" shadow="never">
      <el-empty description="暂无推荐题目，完成一些练习后再来看看" :image-size="90" />
    </el-card>

    <el-card v-for="(question, index) in questions" :key="question.id" shadow="hover" class="q-card">
      <div class="q-head">
        <span class="q-no">{{ index + 1 }}</span>
        <el-tag size="small" type="info">{{ QUESTION_TYPE_MAP[question.questionType] || '题目' }}</el-tag>
        <span class="q-difficulty">难度 {{ '★'.repeat(question.difficulty || 1) }}</span>
        <el-tag v-if="question.knowledgeName" size="small" type="primary" effect="plain">{{ question.knowledgeName }}</el-tag>
      </div>

      <div class="q-title">{{ question.title }}</div>

      <div v-if="parseOptions(question.options).length" class="q-options">
        <div
          v-for="opt in parseOptions(question.options)"
          :key="opt.key"
          class="q-option"
          :class="{ correct: revealed[question.id] && isCorrect(question, opt.key) }"
        >
          <span class="opt-key">{{ opt.key }}</span>
          <span>{{ opt.text }}</span>
        </div>
      </div>

      <div v-if="revealed[question.id]" class="q-answer">
        参考答案：{{ displayStandard(question) || question.standardAnswer || '-' }}
      </div>

      <div class="q-foot">
        <el-button link type="primary" @click="toggleReveal(question.id)">
          {{ revealed[question.id] ? '收起答案' : '查看答案' }}
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { recommendQuestions } from '@/api'
import { QUESTION_TYPE_MAP } from '@/utils/constants'

const count = ref(10)
const questions = ref([])
const loading = ref(false)
const revealed = reactive({})

onMounted(load)

async function load() {
  loading.value = true
  try {
    questions.value = (await recommendQuestions(count.value)) || []
    Object.keys(revealed).forEach((key) => delete revealed[key])
  } catch (e) {
    questions.value = []
    ElMessage.warning(e.message || '推荐题目加载失败')
  } finally {
    loading.value = false
  }
}

function parseOptions(options) {
  if (!options) return []
  try {
    const parsed = JSON.parse(options)
    return Array.isArray(parsed) ? parsed : []
  } catch (e) {
    return []
  }
}

function answerKeys(question) {
  if (!question.standardAnswer) return []
  try {
    const arr = JSON.parse(question.standardAnswer)
    if (Array.isArray(arr)) return arr.map((item) => String(item))
  } catch (e) {
    /* 兼容非 JSON 的答案格式 */
  }
  return String(question.standardAnswer)
    .split(/[,，]/)
    .map((item) => item.trim())
    .filter(Boolean)
}

function isCorrect(question, key) {
  return answerKeys(question).includes(String(key))
}

function displayStandard(question) {
  return answerKeys(question).join('、')
}

function toggleReveal(id) {
  revealed[id] = !revealed[id]
}
</script>

<style scoped>
.recommend-page { display: flex; flex-direction: column; gap: 14px; }
.ctrl-row { display: flex; align-items: center; gap: 12px; }
.ctrl-label { font-size: 13px; color: #606266; }
.ctrl-tip { font-size: 12px; color: #909399; }
.spacer { flex: 1; }
.q-head { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.q-no { width: 24px; height: 24px; border-radius: 6px; background: #ecf5ff; color: #409eff;
  font-size: 13px; font-weight: 700; display: flex; align-items: center; justify-content: center; }
.q-difficulty { font-size: 12px; color: #e6a23c; }
.q-title { font-size: 15px; font-weight: 500; line-height: 1.7; color: #303133; white-space: pre-wrap; word-break: break-word; }
.q-options { display: flex; flex-direction: column; gap: 8px; margin-top: 12px; }
.q-option { display: flex; gap: 8px; padding: 8px 12px; border-radius: 6px; background: #f7f8fc; font-size: 13px; color: #303133; }
.q-option.correct { background: #f0f9eb; color: #67c23a; }
.opt-key { font-weight: 700; color: #909399; }
.q-option.correct .opt-key { color: #67c23a; }
.q-answer { margin-top: 12px; padding: 10px 12px; border-radius: 6px; background: #f0f9eb; font-size: 13px; color: #529b2e; }
.q-foot { margin-top: 8px; text-align: right; }
</style>
