<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="按课程名称搜索" clearable style="width: 220px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button v-if="canManage" type="success" style="margin-left: auto" @click="openCourseDialog()">新增课程</el-button>
      </div>

      <el-empty v-if="!loading && !list.length" description="暂无课程" />
      <div v-else class="course-grid" v-loading="loading">
        <el-card v-for="course in list" :key="course.id" shadow="hover" class="course-card">
          <div class="cover" :style="coverStyle(course)">
            <span class="cover-name">{{ course.name }}</span>
          </div>
          <div class="course-body">
            <div class="course-head">
              <span class="course-name">{{ course.name }}</span>
              <el-tag size="small" :type="course.status === 1 ? 'success' : 'info'">
                {{ course.status === 1 ? '已发布' : '未发布' }}
              </el-tag>
            </div>
            <p class="desc">{{ course.description || '暂无课程简介' }}</p>
            <div class="meta">
              <span>授课教师：{{ course.teacherName || '-' }}</span>
              <span>章节：{{ course.chapterCount || 0 }}</span>
            </div>
            <div class="class-tags">
              <el-tag v-for="name in course.classNames || []" :key="name" size="small" effect="plain">{{ name }}</el-tag>
              <el-tag v-if="!course.classNames || !course.classNames.length" size="small" type="info" effect="plain">
                全校公开
              </el-tag>
            </div>
            <div class="actions">
              <el-button size="small" type="primary" plain @click="openChapters(course)">查看章节</el-button>
              <template v-if="canManage">
                <el-button size="small" type="warning" plain @click="openLessons(course)">课时/任务</el-button>
                <el-button size="small" @click="openCourseDialog(course)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="onDeleteCourse(course)">删除</el-button>
              </template>
            </div>
          </div>
        </el-card>
      </div>

      <el-pagination
        class="pagination"
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[8, 12, 24]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="search"
      />
    </el-card>

    <el-dialog v-model="courseVisible" :title="form.id ? '编辑课程' : '新增课程'" width="520px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="课程名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="课程简介"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="封面地址"><el-input v-model="form.cover" placeholder="可选，图片 URL" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">发布</el-radio>
            <el-radio :value="0">草稿</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="修读班级">
          <el-select v-model="form.classIds" multiple clearable collapse-tags placeholder="不选表示全校公开" style="width: 100%">
            <el-option
              v-for="item in classOptions"
              :key="item.id"
              :label="`${item.className}（${item.studentCount || 0} 人）`"
              :value="item.id"
            />
          </el-select>
          <div class="form-tip">选择后仅这些班级的学生能看到该课程；不选则全校公开</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="courseVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSaveCourse">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="chapterVisible" :title="currentCourse?.name || '课程章节'" size="560px" destroy-on-close>
      <div v-if="canManage" class="chapter-toolbar">
        <el-button type="primary" size="small" @click="openChapterDialog()">新增章节</el-button>
      </div>
      <el-empty v-if="!chapters.length" description="暂无章节" :image-size="70" />
      <div v-for="(chapter, index) in chapters" :key="chapter.id" class="chapter-row">
        <div class="chapter-index">{{ index + 1 }}</div>
        <div class="chapter-main">
          <div class="chapter-name">{{ chapter.name }}</div>
          <div class="chapter-meta">
            难度 {{ chapter.difficulty || '-' }} · 题目 {{ chapter.questionCount || 0 }} 道
            <span v-if="chapter.description"> · {{ chapter.description }}</span>
          </div>
        </div>
        <div v-if="canManage" class="chapter-actions">
          <el-button link type="primary" @click="openChapterDialog(chapter)">编辑</el-button>
          <el-button link type="danger" @click="onDeleteChapter(chapter)">删除</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="chapterDialogVisible" :title="chapterForm.id ? '编辑章节' : '新增章节'" width="460px" destroy-on-close>
      <el-form :model="chapterForm" label-width="80px">
        <el-form-item label="章节名称" required><el-input v-model="chapterForm.name" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="chapterForm.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="难度">
          <el-rate v-model="chapterForm.difficulty" :max="5" />
        </el-form-item>
        <el-form-item label="章节说明"><el-input v-model="chapterForm.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="chapterSaving" @click="onSaveChapter">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="lessonVisible" :title="(currentCourse?.name || '') + ' · 课时与学习任务'" size="560px" destroy-on-close>
      <div class="chapter-toolbar">
        <el-button type="primary" size="small" @click="openLessonDialog()">新增课时</el-button>
      </div>
      <el-empty v-if="!lessons.length" description="暂无课时" :image-size="70" />
      <div v-for="(lesson, index) in lessons" :key="lesson.id" class="chapter-row">
        <div class="chapter-index">{{ index + 1 }}</div>
        <div class="chapter-main">
          <div class="chapter-name">{{ lesson.title }}</div>
          <div class="chapter-meta">
            {{ lesson.type === 1 ? '视频' : '图文' }}
            <span v-if="lesson.type === 1"> · {{ formatDuration(lesson.duration) }}</span>
            <el-tag size="small" :type="lesson.status === 1 ? 'success' : 'info'" style="margin-left: 6px">
              {{ lesson.status === 1 ? '已发布' : '草稿' }}
            </el-tag>
          </div>
          <div v-if="taskOf(lesson)" class="task-line">
            <el-tag size="small" :type="taskOf(lesson).required === 1 ? 'danger' : 'info'">
              {{ taskOf(lesson).required === 1 ? '必修' : '选学' }}
            </el-tag>
            <span>建议 {{ taskOf(lesson).suggestMinutes || 0 }} 分钟</span>
            <span v-if="taskOf(lesson).deadline">截止 {{ formatDeadline(taskOf(lesson).deadline) }}</span>
          </div>
        </div>
        <div class="chapter-actions">
          <el-button link type="success" @click="openTaskDialog(lesson)">设任务</el-button>
          <el-button link type="primary" @click="openLessonDialog(lesson)">编辑</el-button>
          <el-button link type="danger" @click="onDeleteLesson(lesson)">删除</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="lessonDialogVisible" :title="lessonForm.id ? '编辑课时' : '新增课时'" width="560px" destroy-on-close>
      <el-form :model="lessonForm" label-width="90px">
        <el-form-item label="课时标题" required><el-input v-model="lessonForm.title" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="lessonForm.type">
            <el-radio :value="1">视频</el-radio>
            <el-radio :value="2">图文</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="lessonForm.type === 1" label="视频地址"><el-input v-model="lessonForm.videoUrl" placeholder="mp4 地址" /></el-form-item>
        <el-form-item v-if="lessonForm.type === 1" label="时长(秒)"><el-input-number v-model="lessonForm.duration" :min="0" /></el-form-item>
        <el-form-item v-else label="图文内容"><el-input v-model="lessonForm.content" type="textarea" :rows="6" /></el-form-item>
        <el-form-item label="关联章节">
          <el-select v-model="lessonForm.knowledgeId" clearable placeholder="可选" style="width: 100%">
            <el-option v-for="c in chapters" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="lessonForm.status">
            <el-radio :value="1">发布</el-radio>
            <el-radio :value="0">草稿</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lessonDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="lessonSaving" @click="onSaveLesson">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="taskDialogVisible" title="设置学习任务" width="480px" destroy-on-close>
      <el-form :model="taskForm" label-width="90px">
        <el-form-item label="课时">
          <span class="task-lesson">{{ taskForm.lessonTitle }}</span>
        </el-form-item>
        <el-form-item label="任务类型">
          <el-radio-group v-model="taskForm.required">
            <el-radio :value="1">必修</el-radio>
            <el-radio :value="0">选学</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="建议时长">
          <el-input-number v-model="taskForm.suggestMinutes" :min="0" :max="600" />
          <span class="form-tip" style="margin-left: 8px">分钟</span>
        </el-form-item>
        <el-form-item label="截止时间">
          <el-date-picker
            v-model="taskForm.deadline"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="可选，留空表示不设截止"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button v-if="taskForm.id" type="danger" plain @click="onDeleteTask">删除任务</el-button>
        <el-button @click="taskDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="taskSaving" @click="onSaveTask">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import {
  pageCourses, saveCourse, deleteCourse, getCourseDetail,
  createKnowledge, updateKnowledge, deleteKnowledge, pageClasses,
  listLessons, saveLesson, deleteLesson,
  listLessonTasks, saveLessonTask, deleteLessonTask
} from '@/api'

const auth = useAuthStore()
const canManage = computed(() => auth.isAdmin || auth.isTeacher)

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(8)
const keyword = ref('')

const courseVisible = ref(false)
const saving = ref(false)
const form = reactive({ id: null, name: '', description: '', cover: '', status: 1, classIds: [] })
const classOptions = ref([])

const chapterVisible = ref(false)
const currentCourse = ref(null)
const chapters = ref([])
const chapterDialogVisible = ref(false)
const chapterSaving = ref(false)
const chapterForm = reactive({ id: null, name: '', sortOrder: 0, difficulty: 3, description: '' })

const lessonVisible = ref(false)
const lessons = ref([])
const lessonDialogVisible = ref(false)
const lessonSaving = ref(false)
const lessonForm = reactive({ id: null, courseId: null, knowledgeId: null, title: '', type: 1, videoUrl: '', content: '', duration: 0, sortOrder: 0, status: 1 })

const lessonTasks = ref([])
const taskDialogVisible = ref(false)
const taskSaving = ref(false)
const taskForm = reactive({ id: null, courseId: null, lessonId: null, lessonTitle: '', required: 1, suggestMinutes: 15, deadline: null, sortOrder: 0 })

onMounted(() => {
  load()
  loadClassOptions()
})

async function loadClassOptions() {
  if (!canManage.value) return
  try {
    const data = await pageClasses({ pageNum: 1, pageSize: 100 })
    classOptions.value = (data.records || []).filter((item) => item.status === 1)
  } catch (e) {
    classOptions.value = []
  }
}

async function load() {
  loading.value = true
  try {
    const data = await pageCourses({ pageNum: pageNum.value, pageSize: pageSize.value, keyword: keyword.value || undefined })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  pageNum.value = 1
  load()
}

function coverStyle(course) {
  if (course.cover) {
    return { backgroundImage: `url(${course.cover})`, backgroundSize: 'cover', backgroundPosition: 'center' }
  }
  const colors = ['#1d3b63,#2b5876', '#2e5b3f,#4a7c59', '#5b3a29,#8a5a44', '#3a2e5b,#5b4a8a']
  return { background: `linear-gradient(135deg, ${colors[course.id % colors.length]})` }
}

function openCourseDialog(course) {
  Object.assign(form, course
    ? {
        id: course.id,
        name: course.name,
        description: course.description,
        cover: course.cover,
        status: course.status,
        classIds: course.classIds || []
      }
    : { id: null, name: '', description: '', cover: '', status: 1, classIds: [] })
  courseVisible.value = true
}

async function onSaveCourse() {
  if (!form.name) return ElMessage.warning('请填写课程名称')
  saving.value = true
  try {
    await saveCourse({ ...form })
    ElMessage.success('保存成功')
    courseVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function onDeleteCourse(course) {
  await ElMessageBox.confirm(`确定删除课程「${course.name}」吗？`, '提示', { type: 'warning' })
  await deleteCourse(course.id)
  ElMessage.success('删除成功')
  load()
}

async function openChapters(course) {
  currentCourse.value = course
  const detail = await getCourseDetail(course.id)
  chapters.value = detail.chapters || []
  chapterVisible.value = true
}

function openChapterDialog(chapter) {
  Object.assign(chapterForm, chapter
    ? { id: chapter.id, name: chapter.name, sortOrder: chapter.sortOrder ?? 0, difficulty: chapter.difficulty || 3, description: chapter.description }
    : { id: null, name: '', sortOrder: chapters.value.length, difficulty: 3, description: '' })
  chapterDialogVisible.value = true
}

async function onSaveChapter() {
  if (!chapterForm.name) return ElMessage.warning('请填写章节名称')
  chapterSaving.value = true
  try {
    const payload = {
      ...chapterForm,
      courseId: currentCourse.value.id,
      parentId: 0
    }
    if (chapterForm.id) {
      await updateKnowledge(payload)
    } else {
      await createKnowledge(payload)
    }
    ElMessage.success('保存成功')
    chapterDialogVisible.value = false
    const detail = await getCourseDetail(currentCourse.value.id)
    chapters.value = detail.chapters || []
    load()
  } finally {
    chapterSaving.value = false
  }
}

async function onDeleteChapter(chapter) {
  await ElMessageBox.confirm(`确定删除章节「${chapter.name}」吗？`, '提示', { type: 'warning' })
  await deleteKnowledge(chapter.id)
  ElMessage.success('删除成功')
  const detail = await getCourseDetail(currentCourse.value.id)
  chapters.value = detail.chapters || []
  load()
}

async function openLessons(course) {
  currentCourse.value = course
  const detail = await getCourseDetail(course.id)
  chapters.value = detail.chapters || []
  lessonVisible.value = true
  await loadLessons()
  await loadTasks()
}

async function loadLessons() {
  lessons.value = (await listLessons(currentCourse.value.id)) || []
}

async function loadTasks() {
  lessonTasks.value = (await listLessonTasks(currentCourse.value.id).catch(() => [])) || []
}

function taskOf(lesson) {
  return lessonTasks.value.find((task) => task.lessonId === lesson.id) || null
}

function formatDeadline(value) {
  return String(value || '').replace('T', ' ').slice(0, 16)
}

function openTaskDialog(lesson) {
  const task = taskOf(lesson)
  Object.assign(taskForm, {
    id: task?.id || null,
    courseId: currentCourse.value.id,
    lessonId: lesson.id,
    lessonTitle: lesson.title,
    required: task?.required ?? 1,
    suggestMinutes: task?.suggestMinutes ?? 15,
    deadline: task?.deadline || null,
    sortOrder: task?.sortOrder ?? 0
  })
  taskDialogVisible.value = true
}

async function onSaveTask() {
  taskSaving.value = true
  try {
    await saveLessonTask({ ...taskForm })
    ElMessage.success('学习任务已保存')
    taskDialogVisible.value = false
    await loadTasks()
  } finally {
    taskSaving.value = false
  }
}

async function onDeleteTask() {
  await ElMessageBox.confirm(`确定删除「${taskForm.lessonTitle}」的学习任务吗？`, '提示', { type: 'warning' })
  await deleteLessonTask(taskForm.id)
  ElMessage.success('已删除任务')
  taskDialogVisible.value = false
  await loadTasks()
}

function openLessonDialog(lesson) {
  Object.assign(lessonForm, lesson
    ? {
        id: lesson.id,
        courseId: currentCourse.value.id,
        knowledgeId: lesson.knowledgeId || null,
        title: lesson.title,
        type: lesson.type,
        videoUrl: lesson.videoUrl || '',
        content: lesson.content || '',
        duration: lesson.duration || 0,
        sortOrder: lesson.sortOrder || 0,
        status: lesson.status
      }
    : {
        id: null,
        courseId: currentCourse.value.id,
        knowledgeId: null,
        title: '',
        type: 1,
        videoUrl: '',
        content: '',
        duration: 0,
        sortOrder: lessons.value.length,
        status: 1
      })
  lessonDialogVisible.value = true
}

async function onSaveLesson() {
  if (!lessonForm.title) return ElMessage.warning('请填写课时标题')
  lessonSaving.value = true
  try {
    await saveLesson({ ...lessonForm })
    ElMessage.success('保存成功')
    lessonDialogVisible.value = false
    loadLessons()
  } finally {
    lessonSaving.value = false
  }
}

async function onDeleteLesson(lesson) {
  await ElMessageBox.confirm(`确定删除课时「${lesson.title}」吗？`, '提示', { type: 'warning' })
  await deleteLesson(lesson.id)
  ElMessage.success('删除成功')
  loadLessons()
}

function formatDuration(sec) {
  const s = sec || 0
  return `${Math.floor(s / 60)} 分 ${s % 60} 秒`
}
</script>

<style scoped>
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; }
.class-tags { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 8px; }
.form-tip { color: #909399; font-size: 12px; line-height: 1.6; margin-top: 4px; }
.course-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; }
.course-card { border-radius: 10px; overflow: hidden; }
.course-card :deep(.el-card__body) { padding: 0; }
.cover { height: 96px; display: flex; align-items: flex-end; padding: 12px; }
.cover-name { color: rgba(255, 255, 255, 0.92); font-size: 12px; letter-spacing: 1px; }
.course-body { padding: 14px; }
.course-head { display: flex; align-items: center; justify-content: space-between; }
.course-name { font-weight: 600; font-size: 15px; }
.desc { color: #909399; font-size: 12px; height: 36px; overflow: hidden; margin: 8px 0; }
.meta { display: flex; justify-content: space-between; color: #606266; font-size: 12px; }
.actions { margin-top: 12px; display: flex; gap: 6px; }
.pagination { margin-top: 18px; justify-content: flex-end; }
.chapter-toolbar { margin-bottom: 12px; }
.chapter-row { display: flex; align-items: center; gap: 12px; padding: 12px 0; border-bottom: 1px dashed #ebeef5; }
.chapter-index { width: 26px; height: 26px; border-radius: 50%; background: #ecf5ff; color: #409eff;
  display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 600; }
.chapter-main { flex: 1; }
.chapter-name { font-weight: 600; font-size: 13px; }
.chapter-meta { color: #909399; font-size: 12px; margin-top: 3px; }
.task-line { display: flex; align-items: center; gap: 8px; margin-top: 5px; color: #e6a23c; font-size: 12px; }
.task-lesson { color: #303133; font-weight: 600; }
</style>
