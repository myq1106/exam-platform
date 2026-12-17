<template>
  <div class="study-page">
    <el-card shadow="never" class="hero">
      <div class="hero-main">
        <div>
          <div class="hero-title">课程学习</div>
          <p class="hero-sub">按章节观看视频或阅读图文，进度会自动保存，学完即可标记完成。</p>
        </div>
        <div class="hero-stats">
          <div class="hero-stat">
            <span class="num">{{ list.length }}</span>
            <span class="label">在学课程</span>
          </div>
          <div class="hero-stat">
            <span class="num">{{ totalCompleted }}</span>
            <span class="label">已完成课时</span>
          </div>
          <div class="hero-stat">
            <span class="num">{{ fmtMin(duration.todaySeconds) }}</span>
            <span class="label">今日学习(分)</span>
          </div>
          <div class="hero-stat">
            <span class="num">{{ fmtMin(duration.totalSeconds) }}</span>
            <span class="label">累计学习(分)</span>
          </div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="plan-card">
      <div class="plan-main">
        <div class="plan-info">
          <div class="plan-title">
            今日学习计划
            <el-tag v-if="plan.achieved" size="small" type="success">已达标</el-tag>
          </div>
          <div class="plan-sub">
            已学 <b>{{ plan.studiedMinutes || 0 }}</b> 分钟 / 目标
            <b>{{ plan.targetMinutes || 0 }}</b> 分钟
            <span v-if="plan.remark" class="plan-remark">· {{ plan.remark }}</span>
          </div>
          <el-progress
            class="plan-bar"
            :percentage="plan.progressPercent || 0"
            :status="plan.achieved ? 'success' : undefined"
            :stroke-width="10"
          />
        </div>
        <div class="plan-editor">
          <el-input-number v-model="targetMinutes" :min="0" :max="1440" :step="10" />
          <span class="plan-unit">分钟</span>
          <el-input v-model="planRemark" placeholder="备注（可选）" clearable style="width: 150px" />
          <el-button type="primary" :loading="planSaving" @click="onSavePlan">保存目标</el-button>
        </div>
      </div>
    </el-card>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索课程名称" clearable style="width: 240px" />
      <el-button type="primary" @click="load">刷新</el-button>
    </div>

    <el-empty v-if="!loading && !filteredList.length" description="暂无课程，请先加入班级或联系教师分配课程" />
    <div v-else v-loading="loading" class="course-grid">
      <el-card v-for="course in filteredList" :key="course.courseId" shadow="hover" class="course-card">
        <div class="cover" :style="coverStyle(course)">
          <span class="cover-name">{{ course.courseName }}</span>
          <span class="cover-progress">{{ course.progressPercent || 0 }}%</span>
        </div>
        <div class="course-body">
          <div class="course-head">
            <span class="course-name">{{ course.courseName }}</span>
            <el-tag v-if="course.progressPercent >= 100" size="small" type="success">已完成</el-tag>
            <el-tag v-else size="small" type="info">学习中</el-tag>
          </div>
          <p class="desc">{{ course.description || '暂无课程简介' }}</p>
          <div class="meta">
            <span>教师：{{ course.teacherName || '-' }}</span>
            <span>课时 {{ course.completedCount || 0 }}/{{ course.lessonCount || 0 }}</span>
          </div>
          <el-progress :percentage="course.progressPercent || 0" :stroke-width="8" :show-text="false" class="bar" />
          <div class="foot">
            <span class="muted">已学 {{ fmtMin(course.totalStudySeconds) }} 分钟</span>
            <el-button type="primary" size="small" @click="$router.push(`/study/${course.courseId}`)">
              {{ course.progressPercent > 0 ? '继续学习' : '开始学习' }}
            </el-button>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getStudyDuration, getTodayStudyPlan, myLearningCourses, saveStudyPlan } from '@/api'

const list = ref([])
const duration = ref({ totalSeconds: 0, todaySeconds: 0, trend: [] })
const loading = ref(false)
const keyword = ref('')

const plan = ref({ targetMinutes: 0, studiedMinutes: 0, progressPercent: 0, achieved: false, remark: '' })
const targetMinutes = ref(30)
const planRemark = ref('')
const planSaving = ref(false)

const filteredList = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return list.value
  return list.value.filter((item) => (item.courseName || '').includes(kw))
})
const totalCompleted = computed(() => list.value.reduce((sum, item) => sum + (item.completedCount || 0), 0))

onMounted(load)

async function load() {
  loading.value = true
  try {
    const [courses, dur, todayPlan] = await Promise.all([
      myLearningCourses(),
      getStudyDuration(7).catch(() => null),
      getTodayStudyPlan().catch(() => null)
    ])
    list.value = courses || []
    if (dur) duration.value = dur
    if (todayPlan) applyPlan(todayPlan)
  } finally {
    loading.value = false
  }
}

function applyPlan(data) {
  plan.value = data
  targetMinutes.value = data.targetMinutes || 30
  planRemark.value = data.remark || ''
}

async function onSavePlan() {
  planSaving.value = true
  try {
    const data = await saveStudyPlan({ targetMinutes: targetMinutes.value || 0, remark: planRemark.value })
    applyPlan(data)
    ElMessage.success('学习目标已保存')
  } finally {
    planSaving.value = false
  }
}

function fmtMin(seconds) {
  return Math.round((seconds || 0) / 60)
}

function coverStyle(course) {
  if (course.cover) {
    return { backgroundImage: `url(${course.cover})`, backgroundSize: 'cover', backgroundPosition: 'center' }
  }
  const colors = ['#1d3b63,#2b5876', '#2e5b3f,#4a7c59', '#5b3a29,#8a5a44', '#3a2e5b,#5b4a8a']
  return { background: `linear-gradient(135deg, ${colors[course.courseId % colors.length]})` }
}
</script>

<style scoped>
.study-page { display: flex; flex-direction: column; gap: 16px; }
.hero { border: none; border-radius: 12px; background: linear-gradient(120deg, #16283f, #2b5876); color: #fff; }
.hero-main { display: flex; align-items: center; justify-content: space-between; gap: 20px; flex-wrap: wrap; }
.hero-title { font-size: 22px; font-weight: 700; }
.hero-sub { margin: 8px 0 0; font-size: 13px; color: rgba(255, 255, 255, 0.8); }
.hero-stats { display: flex; gap: 34px; }
.hero-stat { display: flex; flex-direction: column; align-items: center; }
.hero-stat .num { font-size: 26px; font-weight: 700; }
.hero-stat .label { font-size: 12px; color: rgba(255, 255, 255, 0.75); margin-top: 4px; }
.toolbar { display: flex; gap: 10px; }
.plan-card { border-radius: 12px; border-left: 4px solid #409eff; }
.plan-main { display: flex; align-items: center; justify-content: space-between; gap: 24px; flex-wrap: wrap; }
.plan-info { flex: 1; min-width: 280px; }
.plan-title { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600; color: #303133; }
.plan-sub { color: #606266; font-size: 13px; margin: 8px 0; }
.plan-sub b { color: #409eff; }
.plan-remark { color: #909399; }
.plan-bar { max-width: 560px; }
.plan-editor { display: flex; align-items: center; gap: 8px; }
.plan-unit { color: #909399; font-size: 13px; }
.course-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 16px; }
.course-card { border-radius: 10px; overflow: hidden; }
.cover { height: 96px; padding: 14px; display: flex; flex-direction: column; justify-content: space-between; color: #fff; }
.cover-name { font-size: 16px; font-weight: 600; }
.cover-progress { align-self: flex-end; font-size: 20px; font-weight: 700; }
.course-body { padding-top: 6px; }
.course-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.course-name { font-size: 16px; font-weight: 600; color: #303133; }
.desc { margin: 8px 0; color: #909399; font-size: 13px; height: 38px; overflow: hidden; }
.meta { display: flex; justify-content: space-between; color: #606266; font-size: 13px; }
.bar { margin: 10px 0 6px; }
.foot { display: flex; align-items: center; justify-content: space-between; }
.muted { color: #909399; font-size: 12px; }
</style>
