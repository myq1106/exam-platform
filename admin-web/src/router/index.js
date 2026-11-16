import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/Layout.vue'

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue') },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '学情看板' } },
      { path: 'questions', component: () => import('@/views/Questions.vue'), meta: { title: '题库管理' } },
      { path: 'papers', component: () => import('@/views/Papers.vue'), meta: { title: '试卷管理' } },
      { path: 'classes', component: () => import('@/views/Classes.vue'), meta: { title: '班级管理' } },
      { path: 'grading', component: () => import('@/views/Grading.vue'), meta: { title: '阅卷批改' } },
      { path: 'statistics', component: () => import('@/views/Statistics.vue'), meta: { title: '学情分析' } },
      { path: 'users', component: () => import('@/views/Users.vue'), meta: { title: '用户管理' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) return '/login'
  if (to.path === '/login' && token) return '/dashboard'
  return true
})

export default router
