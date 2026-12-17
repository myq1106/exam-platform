<template>
  <div class="tasks-page" v-loading="loading">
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
          <span class="unit">分钟</span>
          <el-input v-model="planRemark" placeholder="备注（可选）" clearable style="width: 150px" />
          <el-button type="primary" :loading="planSaving" @click="onSavePlan">保存目标</el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span class="panel-title">课程学习任务</span>
          <el-radio-group v-model="filter" size="small">
            <el-radio-button value="all">全部</el-radio-button>
            <el-radio-button value="todo">未完成</el-radio-button>
            <el-radio-button value="required">必修</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-empty v-if="!filteredTasks.length" description="暂无学习任务，教师设置后会显示在这里" />
      <div v-else class="task-list">
        <div v-for="task in filteredTasks" :key="task.id" class="task-item" @click="openLesson(task)">
          <div class="task-top">
            <div class="task-title">
              <el-tag :type="task.required === 1 ? 'danger' : 'info'" size="small">
                {{ task.required === 1 ? '必修' : '选学' }}
              </el-tag>
              <span class="lesson-name">{{ task.lessonTitle }}</span>
              <el-tag v-if="task.completed" type="success" size="small">已完成</el-tag>
              <el-tag v-else-if="isOverdue(task)" type="warning" size="small">已过期</el-tag>
            </div>
            <span class="course-name">{{ task.courseName }}</span>
          </div>
          <div class="task-bottom">
            <span v-if="task.suggestMinutes">建议 {{ task.suggestMinutes }} 分钟</span>
            <span v-if="task.deadline" :class="{ overdue: isOverdue(task) }">截止 {{ task.deadline }}</span>
            <span v-if="task.progress">进度 {{ task.progress }}%</span>
            <el-button link type="primary">去学习</el-button>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getTodayStudyPlan, listLessonTasks, myLearningCourses, saveStudyPlan } from '@/api'

const router = useRouter()
const loading = ref(false)
const filter = ref('all')
const tasks = ref([])
const plan = ref({ targetMinutes: 0, studiedMinutes: 0, progressPercent: 0, achieved: false, remark: '' })
const targetMinutes = ref(30)
const planRemark = ref('')
const planSaving = ref(false)

const filteredTasks = computed(() => {
  if (filter.value === 'todo') return tasks.value.filter((task) => !task.completed)
  if (filter.value === 'required') return tasks.value.filter((task) => task.required === 1)
  return tasks.value
})

onMounted(load)

async function load() {
  loading.value = true
  try {
    const [courses, todayPlan] = await Promise.all([
      myLearningCourses(),
      getTodayStudyPlan().catch(() => null)
    ])
    if (todayPlan) applyPlan(todayPlan)

    const groups = await Promise.all((courses || []).map(async (course) => {
      const list = await listLessonTasks(course.courseId).catch(() => [])
      return (list || []).map((task) => ({ ...task, courseName: course.courseName }))
    }))
    tasks.value = groups.flat().sort((a, b) => {
      if (!!a.completed !== !!b.completed) return a.completed ? 1 : -1
      return (a.deadline || '9999').localeCompare(b.deadline || '9999')
    })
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

function isOverdue(task) {
  if (!task?.deadline || task.completed) return false
  return new Date(String(task.deadline).replace(' ', 'T')).getTime() < Date.now()
}

function openLesson(task) {
  router.push(`/lesson/${task.lessonId}`)
}
</script>

<style scoped>
.tasks-page { display: flex; flex-direction: column; gap: 16px; }
.plan-card { border-radius: 12px; border-left: 4px solid #409eff; }
.plan-main { display: flex; align-items: center; justify-content: space-between; gap: 24px; flex-wrap: wrap; }
.plan-info { flex: 1; min-width: 280px; }
.plan-title { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600; color: #303133; }
.plan-sub { color: #606266; font-size: 13px; margin: 8px 0; }
.plan-sub b { color: #409eff; }
.plan-remark { color: #909399; }
.plan-bar { max-width: 560px; }
.plan-editor { display: flex; align-items: center; gap: 8px; }
.unit { color: #909399; font-size: 13px; }
.head { display: flex; align-items: center; justify-content: space-between; }
.panel-title { font-weight: 600; }
.task-list { display: flex; flex-direction: column; }
.task-item { padding: 14px 4px; border-bottom: 1px dashed #ebeef5; cursor: pointer; transition: background 0.2s; }
.task-item:last-child { border-bottom: none; }
.task-item:hover { background: #f7faff; }
.task-top { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.task-title { display: flex; align-items: center; gap: 8px; min-width: 0; }
.lesson-name { font-size: 14px; font-weight: 600; color: #303133; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.course-name { color: #909399; font-size: 12px; flex-shrink: 0; }
.task-bottom { display: flex; align-items: center; gap: 16px; margin-top: 6px; color: #909399; font-size: 12px; }
.task-bottom .overdue { color: #f56c6c; }
</style>
