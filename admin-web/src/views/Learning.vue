<template>
  <div class="learning-page">
    <el-card shadow="never" class="hero">
      <div class="hero-main">
        <div class="hero-text">
          <div class="hero-title">知识点关联学习</div>
          <p class="hero-sub">按课程章节梳理知识脉络，结合你的答题数据定位薄弱点，一键生成针对性练习。</p>
          <div class="hero-stats">
            <span><b>{{ chapters.length }}</b> 个章节</span>
            <span><b>{{ masteryList.length }}</b> 个知识点有作答记录</span>
            <span><b>{{ weakPoints.length }}</b> 个薄弱知识点</span>
          </div>
        </div>
        <div class="hero-actions">
          <el-select v-model="courseId" placeholder="选择课程" style="width: 200px" @change="onCourseChange">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
          <el-button type="primary" :loading="recommending" :disabled="!courseId" @click="startRecommend">
            <el-icon><MagicStick /></el-icon>智能推荐练习
          </el-button>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :xs="24" :md="8">
        <el-card v-loading="chapterLoading" shadow="never" class="panel">
          <template #header>
            <div class="panel-head">
              <span>章节与知识点</span>
              <el-tag size="small" type="info">{{ chapters.length }} 个</el-tag>
            </div>
          </template>
          <el-empty v-if="!chapters.length" description="该课程暂未配置章节" :image-size="70" />
          <div
            v-for="chapter in chapters"
            :key="chapter.id"
            class="chapter-item"
            :class="{ active: current?.id === chapter.id }"
            @click="selectChapter(chapter)"
          >
            <div class="chapter-head">
              <span class="chapter-name">{{ chapter.name }}</span>
              <span class="chapter-count">{{ chapter.questionCount || 0 }} 题</span>
            </div>
            <div class="chapter-desc">{{ chapter.description || '暂无章节说明' }}</div>
            <div class="mastery-line">
              <el-progress
                :percentage="masteryOf(chapter).rate"
                :status="masteryOf(chapter).status"
                :stroke-width="6"
                :show-text="false"
              />
              <span class="mastery-text">{{ masteryOf(chapter).text }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="16">
        <el-card shadow="never" class="panel detail">
          <template #header>
            <div class="panel-head">
              <span>{{ current?.name || '知识详情' }}</span>
              <div v-if="current" class="detail-actions">
                <el-button size="small" type="success" :loading="practicing" @click="startChapterPractice">
                  <el-icon><Collection /></el-icon>章节练习
                </el-button>
                <el-button size="small" :loading="previewing" @click="previewRecommend">
                  <el-icon><View /></el-icon>预览推荐题目
                </el-button>
              </div>
            </div>
          </template>

          <el-empty v-if="!current" description="选择左侧章节查看详情" :image-size="80" />
          <template v-else>
            <div class="detail-meta">
              <el-tag size="small" type="info">关联题目 {{ current.questionCount || 0 }} 道</el-tag>
              <el-tag v-if="current.difficulty" size="small" type="warning">难度 {{ current.difficulty }}</el-tag>
              <el-tag v-if="currentMastery" size="small" type="success">掌握度 {{ currentMastery.masteryRate }}%</el-tag>
            </div>
            <p class="detail-desc">{{ current.description || '暂无知识点说明' }}</p>

            <div class="weak-box">
              <div class="weak-title">
                <el-icon><WarningFilled /></el-icon>薄弱知识点（掌握度低于 60%）
              </div>
              <div class="weak-tags">
                <el-tag
                  v-for="item in weakPoints"
                  :key="item.knowledgeId"
                  class="weak-tag"
                  type="danger"
                  effect="plain"
                  @click="focusKnowledge(item)"
                >
                  {{ item.knowledgeName }} · {{ item.masteryRate }}%
                </el-tag>
                <span v-if="!weakPoints.length" class="weak-empty">暂无薄弱项，继续保持</span>
              </div>
            </div>

            <div class="tip-box">
              <div class="tip-title">学习建议</div>
              <p>{{ advice }}</p>
            </div>
          </template>
        </el-card>

        <el-card v-if="recommended.length" shadow="never" class="panel recommend">
          <template #header>
            <div class="panel-head">
              <span>智能推荐题目</span>
              <el-button link type="primary" :loading="recommending" @click="startRecommend">用这些题目生成练习卷</el-button>
            </div>
          </template>
          <div v-for="question in recommended" :key="question.id" class="q-row">
            <div class="q-title">{{ question.title }}</div>
            <div class="q-meta">
              <el-tag size="small" type="info">{{ QUESTION_TYPE_MAP[question.questionType] }}</el-tag>
              <span>难度 {{ question.difficulty }}</span>
              <span v-if="question.knowledgeName">知识点：{{ question.knowledgeName }}</span>
            </div>
            <div class="q-options">
              <span v-for="opt in parseOptions(question.options)" :key="opt.key">{{ opt.key }}. {{ opt.text }}　</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import {
  listCourseOptions, getCourseDetail, getStudentReport,
  chapterPractice, recommendPractice, recommendQuestions
} from '@/api'
import { QUESTION_TYPE_MAP } from '@/utils/constants'

const router = useRouter()
const auth = useAuthStore()

const courses = ref([])
const courseId = ref(null)
const chapters = ref([])
const current = ref(null)
const chapterLoading = ref(false)

const masteryList = ref([])
const masteryIndex = ref({ byId: {}, byName: {} })

const recommending = ref(false)
const practicing = ref(false)
const previewing = ref(false)
const recommended = ref([])

const weakPoints = computed(() =>
  masteryList.value
    .filter((item) => Number(item.totalCount || 0) > 0 && Number(item.masteryRate || 0) < 60)
    .sort((a, b) => Number(a.masteryRate) - Number(b.masteryRate))
    .slice(0, 6)
)

const currentMastery = computed(() => {
  if (!current.value) return null
  return masteryIndex.value.byId[current.value.id] || masteryIndex.value.byName[current.value.name] || null
})

const advice = computed(() => {
  if (!current.value) return ''
  const item = currentMastery.value
  if (!item || !Number(item.totalCount)) {
    return `「${current.value.name}」暂时没有作答记录，建议先完成章节练习，系统会依据作答结果生成掌握度分析。`
  }
  const rate = Number(item.masteryRate || 0)
  if (rate >= 85) {
    return `「${current.value.name}」掌握度 ${rate}%，掌握扎实，可尝试提高难度或挑战综合题。`
  }
  if (rate >= 60) {
    return `「${current.value.name}」掌握度 ${rate}%，基本掌握，建议完成一次章节练习巩固易错点。`
  }
  return `「${current.value.name}」掌握度仅 ${rate}%，属于薄弱环节，建议先回顾知识点说明，再通过章节练习与智能推荐题强化训练。`
})

onMounted(async () => {
  await Promise.all([loadReport(), loadCourses()])
})

async function loadReport() {
  if (!auth.user?.id) return
  try {
    const report = await getStudentReport(auth.user.id)
    masteryList.value = report.knowledgeMastery || []
  } catch (e) {
    masteryList.value = []
  }
  const byId = {}
  const byName = {}
  masteryList.value.forEach((item) => {
    byId[item.knowledgeId] = item
    if (item.knowledgeName) byName[item.knowledgeName] = item
  })
  masteryIndex.value = { byId, byName }
}

async function loadCourses() {
  try {
    courses.value = await listCourseOptions()
  } catch (e) {
    courses.value = []
  }
  if (courses.value.length) {
    courseId.value = courses.value[0].id
    await loadChapters()
  }
}

async function loadChapters() {
  if (!courseId.value) return
  chapterLoading.value = true
  try {
    const detail = await getCourseDetail(courseId.value)
    chapters.value = detail.chapters || []
    current.value = chapters.value[0] || null
  } catch (e) {
    chapters.value = []
    current.value = null
  } finally {
    chapterLoading.value = false
  }
}

async function onCourseChange() {
  current.value = null
  recommended.value = []
  await loadChapters()
}

function masteryOf(chapter) {
  const item = masteryIndex.value.byId[chapter.id] || masteryIndex.value.byName[chapter.name]
  if (!item || !Number(item.totalCount)) {
    return { rate: 0, status: '', text: '暂无作答' }
  }
  const rate = Number(item.masteryRate || 0)
  return {
    rate,
    status: rate >= 85 ? 'success' : rate < 60 ? 'exception' : '',
    text: `${rate}%`
  }
}

function selectChapter(chapter) {
  current.value = chapter
}

function focusKnowledge(item) {
  const chapter = chapters.value.find((c) => c.id === item.knowledgeId || c.name === item.knowledgeName)
  if (chapter) {
    current.value = chapter
  } else {
    ElMessage.info(`知识点「${item.knowledgeName}」不在当前课程的章节列表中`)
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

async function startChapterPractice() {
  if (!current.value) return ElMessage.warning('请先选择章节')
  practicing.value = true
  try {
    gotoPaper(await chapterPractice({ knowledgeId: current.value.id, count: 10 }))
  } finally {
    practicing.value = false
  }
}

async function previewRecommend() {
  previewing.value = true
  try {
    const list = await recommendQuestions(8)
    recommended.value = list || []
    if (!recommended.value.length) ElMessage.info('暂无推荐题目，请先完成一些练习')
  } finally {
    previewing.value = false
  }
}

async function startRecommend() {
  recommending.value = true
  try {
    gotoPaper(await recommendPractice())
  } finally {
    recommending.value = false
  }
}
</script>

<style scoped>
.learning-page { display: flex; flex-direction: column; gap: 16px; }
.hero { border-radius: 12px; background: linear-gradient(120deg, #1d3b63, #409eff); color: #fff; border: none; }
.hero-main { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.hero-title { font-size: 20px; font-weight: 700; }
.hero-sub { margin: 6px 0 10px; color: rgba(255, 255, 255, 0.85); font-size: 13px; }
.hero-stats { display: flex; gap: 22px; font-size: 13px; color: rgba(255, 255, 255, 0.85); }
.hero-stats b { font-size: 18px; color: #fff; margin-right: 4px; }
.hero-actions { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }

.panel { border-radius: 10px; margin-bottom: 16px; }
.panel-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.detail-actions { display: flex; gap: 8px; }

.chapter-item { padding: 12px; border-radius: 8px; border: 1px solid #ebeef5; margin-bottom: 10px; cursor: pointer; transition: all 0.2s; }
.chapter-item:hover { border-color: #c6e2ff; background: #f5faff; }
.chapter-item.active { border-color: #409eff; background: #ecf5ff; }
.chapter-head { display: flex; align-items: center; justify-content: space-between; }
.chapter-name { font-weight: 600; color: #303133; }
.chapter-count { font-size: 12px; color: #909399; }
.chapter-desc { margin: 4px 0 8px; font-size: 12px; color: #909399; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.mastery-line { display: flex; align-items: center; gap: 8px; }
.mastery-line :deep(.el-progress) { flex: 1; }
.mastery-text { font-size: 12px; color: #909399; min-width: 56px; text-align: right; }

.detail-meta { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.detail-desc { color: #606266; line-height: 1.8; margin-bottom: 14px; }
.weak-box { background: #fef6f6; border: 1px dashed #fbc4c4; border-radius: 8px; padding: 12px; margin-bottom: 14px; }
.weak-title { display: flex; align-items: center; gap: 6px; font-weight: 600; color: #f56c6c; margin-bottom: 8px; font-size: 13px; }
.weak-tags { display: flex; gap: 8px; flex-wrap: wrap; }
.weak-tag { cursor: pointer; }
.weak-empty { color: #909399; font-size: 12px; }
.tip-box { background: #f4f8ff; border-radius: 8px; padding: 12px; }
.tip-title { font-weight: 600; color: #409eff; font-size: 13px; margin-bottom: 6px; }
.tip-box p { margin: 0; color: #606266; line-height: 1.7; font-size: 13px; }

.recommend .q-row { padding: 12px 0; border-bottom: 1px dashed #ebeef5; }
.recommend .q-row:last-child { border-bottom: none; }
.q-title { font-weight: 600; margin-bottom: 6px; }
.q-meta { display: flex; gap: 12px; align-items: center; color: #909399; font-size: 12px; }
.q-options { margin-top: 6px; color: #606266; font-size: 13px; }
</style>
