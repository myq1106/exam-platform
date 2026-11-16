import request from './request'

// ---------- 认证 ----------
export const loginApi = (data) => request.post('/auth/login', data)
export const getMeApi = () => request.get('/auth/me')

// ---------- 用户管理（管理员） ----------
export const pageUsers = (params) => request.get('/sys/user/page', { params })
export const createUser = (data) => request.post('/sys/user', data)
export const deleteUser = (id) => request.delete(`/sys/user/${id}`)

// ---------- 知识点 ----------
export const listKnowledge = () => request.get('/knowledge/list')

// ---------- 班级 ----------
export const pageClasses = (params) => request.get('/class/page', { params })
export const createClass = (data) => request.post('/class/create', data)
export const listClassStudents = (classId) => request.get(`/class/${classId}/students`)

// ---------- 题库 ----------
export const pageQuestions = (params) => request.get('/question/page', { params })
export const createQuestion = (data) => request.post('/question/create', data)
export const updateQuestion = (data) => request.put('/question/update', data)
export const deleteQuestion = (id) => request.delete(`/question/${id}`)
export const reviewQuestion = (id, reviewStatus) => request.put(`/question/${id}/review`, { reviewStatus })

// ---------- 试卷 ----------
export const pagePapers = (params) => request.get('/paper/page', { params })
export const createPaper = (data) => request.post('/paper/create', data)
export const autoGeneratePaper = (data) => request.post('/paper/auto-generate', data)
export const publishPaper = (id) => request.post(`/paper/${id}/publish`)
export const deletePaper = (id) => request.delete(`/paper/${id}`)

// ---------- 答题 / 阅卷 ----------
export const listPaperRecords = (paperId) => request.get(`/answer/paper/${paperId}/records`)
export const getRecordDetail = (recordId) => request.get(`/answer/record/${recordId}`)
export const gradeRecord = (recordId, data) => request.post(`/answer/record/${recordId}/grade`, data)

// ---------- 学情统计 ----------
export const getPaperStatistics = (paperId) => request.get(`/statistics/paper/${paperId}`)
export const getPaperRanking = (paperId) => request.get(`/statistics/paper/${paperId}/ranking`)
export const getClassStatistics = (classId) => request.get(`/statistics/class/${classId}`)
export const getStudentReport = (studentId) => request.get(`/statistics/student/${studentId}`)
