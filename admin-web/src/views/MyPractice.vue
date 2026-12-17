<template>
  <div class="practice-page">
    <el-row :gutter="16">
      <el-col :xs="24" :md="8">
        <el-card shadow="hover" class="mode-card daily">
          <el-icon class="mode-icon"><Sunny /></el-icon>
          <div class="mode-title">每日一练</div>
          <p class="mode-desc">系统每天为你随机抽取题目，保持练习手感。</p>
          <el-button type="primary" :loading="loading.daily" @click="startDaily">开始练习</el-button>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card shadow="hover" class="mode-card wrong">
          <el-icon class="mode-icon"><WarningFilled /></el-icon>
          <div class="mode-title">错题重练</div>
          <p class="mode-desc">根据错题本自动生成练习卷，重点突破薄弱环节。</p>
          <el-button type="warning" :loading="loading.wrong" @click="startWrong">开始重练</el-button>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card shadow="hover" class="mode-card chapter">
          <el-icon class="mode-icon"><Collection /></el-icon>
          <div class="mode-title">章节练习</div>
          <p class="mode-desc">按课程章节定向练习，吃透每个知识点。</p>
          <el-button type="success" @click="chapterVisible = true">选择章节</el-button>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="list-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="我的收藏" name="favorite">
          <el-empty v-if="!favorites.length" description="还没有收藏题目" :image-size="70" />
          <div v-for="question in favorites" :key="question.id" class="question-row">
            <div class="q-title">{{ question.title }}</div>
            <div class="q-meta">
              <el-tag size="small" type="info">{{ QUESTION_TYPE_MAP[question.questionType] }}</el-tag>
              <span>难度 {{ question.difficulty }}</span>
              <span v-if="question.knowledgeName">知识点：{{ question.knowledgeName }}</span>
            </div>
            <div class="q-options">
              <span v-for="opt in parseOptions(question.options)" :key="opt.key">{{ opt.key }}. {{ opt.text }}　</span>
            </div>
            <div class="q-answer">参考答案：{{ question.standardAnswer || '-' }}</div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我的错题" name="wrong">
          <el-empty v-if="!wrongQuestions.length" description="暂无错题，继续保持" :image-size="70" />
          <div v-for="question in wrongQuestions" :key="question.questionId" class="question-row">
            <div class="q-title">{{ question.title }}</div>
            <div class="q-meta">
              <el-tag size="small" type="info">{{ QUESTION_TYPE_MAP[question.questionType] }}</el-tag>
              <span>错误 {{ question.wrongCount }} 次</span>
              <span v-if="question.knowledgeName">知识点：{{ question.knowledgeName }}</span>
            </div>
            <div class="q-options">
              <span v-for="opt in parseOptions(question.options)" :key="opt.key">{{ opt.key }}. {{ opt.text }}　</span>
            </div>
            <div class="q-answer">参考答案：{{ question.standardAnswer || '-' }}</div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="chapterVisible" title="章节练习" width="480px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="课程">
          <el-select v-model="selectedCourse" placeholder="选择课程" style="width: 100%" @change="onCourseChange">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="章节">
          <el-select v-model="practiceForm.knowledgeId" placeholder="选择章节" style="width: 100%">
            <el-option v-for="chapter in chapters" :key="chapter.id" :label="chapter.name" :value="chapter.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题目数量">
          <el-input-number v-model="practiceForm.count" :min="1" :max="50" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterVisible = false">取消</el-button>
        <el-button type="primary" :loading="loading.chapter" @click="startChapter">开始练习</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  dailyPractice, wrongPractice, chapterPractice, listFavorites, listWrongQuestions,
  listCourseOptions, getCourseDetail
} from '@/api'
import { QUESTION_TYPE_MAP } from '@/utils/constants'

const router = useRouter()
const route = useRoute()
const loading = reactive({ daily: false, wrong: false, chapter: false })
// 工作台「错题数」指标卡会带 tab=wrong 进入，直接定位到错题列表
const activeTab = ref(route.query.tab === 'wrong' ? 'wrong' : 'favorite')
const favorites = ref([])
const wrongQuestions = ref([])

const chapterVisible = ref(false)
const courses = ref([])
const chapters = ref([])
const selectedCourse = ref(null)
const practiceForm = reactive({ knowledgeId: null, count: 10 })

onMounted(() => {
  loadFavorites()
  loadWrong()
  loadCourses()
})

async function loadFavorites() {
  try {
    favorites.value = await listFavorites()
  } catch (e) {
    favorites.value = []
  }
}

async function loadWrong() {
  try {
    wrongQuestions.value = await listWrongQuestions()
  } catch (e) {
    wrongQuestions.value = []
  }
}

async function loadCourses() {
  try {
    courses.value = await listCourseOptions()
  } catch (e) {
    courses.value = []
  }
}

function parseOptions(options) {
  if (!options) return []
  try {
    return JSON.parse(options) || []
  } catch (e) {
    return []
  }
}

function gotoPaper(detail) {
  ElMessage.success('练习卷已生成')
  router.push(`/exam/${detail.id}?practice=1`)
}

async function startDaily() {
  loading.daily = true
  try {
    gotoPaper(await dailyPractice())
  } finally {
    loading.daily = false
  }
}

async function startWrong() {
  loading.wrong = true
  try {
    gotoPaper(await wrongPractice())
  } finally {
    loading.wrong = false
  }
}

async function onCourseChange(courseId) {
  practiceForm.knowledgeId = null
  const detail = await getCourseDetail(courseId)
  chapters.value = detail.chapters || []
}

async function startChapter() {
  if (!practiceForm.knowledgeId) return ElMessage.warning('请选择章节')
  loading.chapter = true
  try {
    gotoPaper(await chapterPractice({ ...practiceForm }))
  } finally {
    loading.chapter = false
  }
}
</script>

<style scoped>
.practice-page { display: flex; flex-direction: column; gap: 16px; }
.mode-card { text-align: center; border-radius: 12px; padding: 10px 0; }
.mode-icon { font-size: 34px; }
.mode-card.daily .mode-icon { color: #409eff; }
.mode-card.wrong .mode-icon { color: #e6a23c; }
.mode-card.chapter .mode-icon { color: #67c23a; }
.mode-title { font-size: 17px; font-weight: 600; margin: 8px 0 4px; }
.mode-desc { color: #909399; font-size: 12px; min-height: 34px; }
.list-card { border-radius: 10px; }
.question-row { padding: 14px 0; border-bottom: 1px dashed #ebeef5; }
.question-row:last-child { border-bottom: none; }
.q-title { font-weight: 600; margin-bottom: 6px; }
.q-meta { display: flex; gap: 12px; align-items: center; color: #909399; font-size: 12px; }
.q-options { margin-top: 6px; color: #606266; font-size: 13px; }
.q-answer { margin-top: 4px; color: #67c23a; font-size: 12px; }
</style>
