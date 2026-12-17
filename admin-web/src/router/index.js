import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/Layout.vue'

const TEACHER = ['TEACHER', 'ADMIN']
const ADMIN = ['ADMIN']
const STUDENT = ['STUDENT']
const ALL = ['ADMIN', 'TEACHER', 'STUDENT']

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue') },
  { path: '/transcript/:recordId', component: () => import('@/views/Transcript.vue'), meta: { title: '成绩单', roles: STUDENT } },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '工作台', roles: ALL } },

      // 教学中心
      { path: 'courses', component: () => import('@/views/Courses.vue'), meta: { title: '课程中心', roles: ALL } },
      { path: 'materials', component: () => import('@/views/Materials.vue'), meta: { title: '课程资料', roles: ALL } },
      { path: 'questions', component: () => import('@/views/Questions.vue'), meta: { title: '题库管理', roles: TEACHER } },
      { path: 'knowledge', component: () => import('@/views/Knowledge.vue'), meta: { title: '知识点管理', roles: TEACHER } },
      { path: 'papers', component: () => import('@/views/Papers.vue'), meta: { title: '试卷管理', roles: TEACHER } },
      { path: 'classes', component: () => import('@/views/Classes.vue'), meta: { title: '班级管理', roles: TEACHER } },
      { path: 'grading', component: () => import('@/views/Grading.vue'), meta: { title: '阅卷批改', roles: TEACHER } },
      { path: 'statistics', component: () => import('@/views/Statistics.vue'), meta: { title: '学情分析', roles: TEACHER } },

      // 学习中心 + 公共协作
      { path: 'my-exams', component: () => import('@/views/MyExams.vue'), meta: { title: '我的考试', roles: STUDENT } },
      { path: 'my-classes', component: () => import('@/views/MyClasses.vue'), meta: { title: '我的班级', roles: STUDENT } },
      { path: 'my-tasks', component: () => import('@/views/MyTasks.vue'), meta: { title: '学习任务', roles: STUDENT } },
      { path: 'study', component: () => import('@/views/Study.vue'), meta: { title: '课程学习', roles: STUDENT } },
      { path: 'study/:courseId', component: () => import('@/views/StudyCourse.vue'), meta: { title: '课程详情', roles: STUDENT, hidden: true } },
      { path: 'lesson/:lessonId', component: () => import('@/views/Lesson.vue'), meta: { title: '课时学习', roles: STUDENT, hidden: true } },
      { path: 'learning', component: () => import('@/views/Learning.vue'), meta: { title: '知识点学习', roles: STUDENT } },
      { path: 'my-practice', component: () => import('@/views/MyPractice.vue'), meta: { title: '我的练习', roles: STUDENT } },
      { path: 'recommend', component: () => import('@/views/Recommend.vue'), meta: { title: '智能推荐', roles: STUDENT } },
      { path: 'my-grades', component: () => import('@/views/MyGrades.vue'), meta: { title: '我的成绩', roles: STUDENT } },
      { path: 'report', component: () => import('@/views/Report.vue'), meta: { title: '学情报告', roles: STUDENT } },
      { path: 'paper/:paperId', component: () => import('@/views/PaperDetail.vue'), meta: { title: '试卷详情', roles: STUDENT, hidden: true } },
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', roles: ALL } },
      { path: 'homework', component: () => import('@/views/Homework.vue'), meta: { title: '作业中心', roles: ALL } },
      { path: 'growth', component: () => import('@/views/Growth.vue'), meta: { title: '成长中心', roles: ALL } },
      { path: 'discussions', component: () => import('@/views/Discussions.vue'), meta: { title: '答疑讨论', roles: ALL } },
      { path: 'exam/:paperId', component: () => import('@/views/ExamTake.vue'), meta: { title: '在线答题', roles: ALL, hidden: true } },

      // 系统管理
      { path: 'users', component: () => import('@/views/Users.vue'), meta: { title: '用户管理', roles: ADMIN } },
      { path: 'roles', component: () => import('@/views/Roles.vue'), meta: { title: '角色权限', roles: ADMIN } },
      { path: 'operation-logs', component: () => import('@/views/OperationLogs.vue'), meta: { title: '操作日志', roles: ADMIN } },

      { path: 'notifications', component: () => import('@/views/Notifications.vue'), meta: { title: '消息通知', roles: ALL } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  let user = null
  try {
    user = JSON.parse(localStorage.getItem('user') || 'null')
  } catch {
    user = null
  }
  const token = localStorage.getItem('token')
  const userRoles = user?.roles || []

  // 未登录或本地登录信息不完整（如旧版本残留 token）：清理后进入登录页
  if (!token || !userRoles.length) {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    return to.path === '/login' ? true : '/login'
  }
  if (to.path === '/login') return '/dashboard'

  const roles = to.meta?.roles
  if (roles && roles.length && !roles.some((role) => userRoles.includes(role))) {
    // 返回目标仍无权限时避免无限重定向，直接退出到登录页
    if (to.path === '/dashboard') {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      return '/login'
    }
    return '/dashboard'
  }
  return true
})

export default router
