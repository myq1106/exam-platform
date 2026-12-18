import request from './request'

// ---------- 认证 ----------
export const loginApi = (data) => request.post('/auth/login', data)
export const loginByCodeApi = (data) => request.post('/auth/login/code', data)
export const sendAuthCodeApi = (data) => request.post('/auth/code/send', data)
export const registerApi = (data) => request.post('/auth/register', data)
export const getCaptchaApi = () => request.get('/auth/captcha')
export const resetPasswordApi = (data) => request.post('/auth/reset-password', data)
export const getMeApi = () => request.get('/auth/me')
export const changePasswordApi = (data) => request.post('/auth/password/change', data)
export const bindContactApi = (data) => request.post('/auth/contact/bind', data)

// ---------- 用户管理（管理员） ----------
export const pageUsers = (params) => request.get('/sys/user/page', { params })
export const createUser = (data) => request.post('/sys/user', data)
export const updateUser = (data) => request.put('/sys/user/update', data)
export const resetUserPassword = (id, password) => request.post(`/sys/user/${id}/reset-password`, { password })
export const updateUserStatus = (id, status) => request.post(`/sys/user/${id}/status`, null, { params: { status } })
export const assignUserRoles = (id, roleIds) => request.post(`/sys/user/${id}/roles`, { roleIds })
export const deleteUser = (id) => request.delete(`/sys/user/${id}`)

// ---------- 角色权限（管理员） ----------
export const listRoles = () => request.get('/sys/role/list')
export const saveRole = (data) => request.post('/sys/role/save', data)
export const getRolePermissions = (id) => request.get(`/sys/role/${id}/permissions`)
export const saveRolePermissions = (id, permissionIds) => request.post(`/sys/role/${id}/permissions`, { permissionIds })
export const listPermissions = () => request.get('/sys/permission/list')

// ---------- 知识点 ----------
export const listKnowledge = (params) => request.get('/knowledge/list', { params })
export const createKnowledge = (data) => request.post('/knowledge/create', data)
export const updateKnowledge = (data) => request.put('/knowledge/update', data)
export const deleteKnowledge = (id) => request.delete(`/knowledge/${id}`)

// ---------- 班级 ----------
export const pageClasses = (params) => request.get('/class/page', { params })
export const createClass = (data) => request.post('/class/create', data)
export const updateClass = (data) => request.put('/class/update', data)
export const listClassStudents = (classId) => request.get(`/class/${classId}/students`)
export const addClassStudent = (classId, username) => request.post(`/class/${classId}/student`, { username })
export const removeClassStudent = (classId, studentId) => request.delete(`/class/${classId}/student/${studentId}`)
export const joinClass = (inviteCode) => request.post('/class/join', { inviteCode })
export const listMyClasses = () => request.get('/class/my')
export const leaveClass = (classId) => request.delete(`/class/${classId}/leave`)
export const resetInviteCode = (classId) => request.post(`/class/${classId}/invite-code`)
export const deleteClass = (classId) => request.delete(`/class/${classId}`)

// ---------- 课程 ----------
export const pageCourses = (params) => request.get('/course/page', { params })
export const listCourseOptions = () => request.get('/course/options')
export const getCourseDetail = (id) => request.get(`/course/${id}`)
export const saveCourse = (data) => request.post('/course/save', data)
export const deleteCourse = (id) => request.delete(`/course/${id}`)

// ---------- 课程资料 ----------
export const listMaterials = (courseId) => request.get('/material/list', { params: { courseId } })
export const saveMaterial = (data) => request.post('/material/save', data)
export const deleteMaterial = (id) => request.delete(`/material/${id}`)

// ---------- 课程课时 ----------
export const listLessons = (courseId) => request.get('/lesson/list', { params: { courseId } })
export const getLessonDetail = (id) => request.get(`/lesson/${id}`)
export const saveLesson = (data) => request.post('/lesson/save', data)
export const deleteLesson = (id) => request.delete(`/lesson/${id}`)

// ---------- 课程学习（学生） ----------
export const myLearningCourses = () => request.get('/learning/my-courses')
export const getLearningCourse = (courseId) => request.get(`/learning/course/${courseId}`)
export const reportLearningProgress = (data) => request.post('/learning/progress', data)
export const getStudyDuration = (days = 7) => request.get('/learning/duration', { params: { days } })

// ---------- 学习任务 / 学习计划 ----------
export const listLessonTasks = (courseId) => request.get('/lesson-task/list', { params: { courseId } })
export const saveLessonTask = (data) => request.post('/lesson-task/save', data)
export const deleteLessonTask = (id) => request.delete(`/lesson-task/${id}`)
export const getTodayStudyPlan = () => request.get('/study-plan/today')
export const getRecentStudyPlans = (days = 7) => request.get('/study-plan/recent', { params: { days } })
export const saveStudyPlan = (data) => request.post('/study-plan/save', data)

// ---------- 学习成长 ----------
export const checkInApi = () => request.post('/growth/check-in')
export const getMyPointsApi = () => request.get('/growth/my')
export const pagePointsLog = (params) => request.get('/growth/points-log', { params })
export const getLeaderboard = (type = 'total') => request.get('/growth/leaderboard', { params: { type } })
export const listAchievements = () => request.get('/growth/achievements')
export const saveAchievement = (data) => request.post('/growth/achievement/save', data)
export const deleteAchievement = (id) => request.delete(`/growth/achievement/${id}`)

// ---------- 作业 ----------
export const pageHomeworks = (params) => request.get('/homework/page', { params })
export const saveHomework = (data) => request.post('/homework/save', data)
export const publishHomework = (id) => request.post(`/homework/${id}/publish`)
export const deleteHomework = (id) => request.delete(`/homework/${id}`)
export const submitHomework = (id, data) => request.post(`/homework/${id}/submit`, data)
export const listHomeworkSubmissions = (id) => request.get(`/homework/${id}/submissions`)
export const gradeHomeworkSubmission = (id, submissionId, data) =>
  request.post(`/homework/${id}/submission/${submissionId}/grade`, data)

// ---------- 答疑讨论 ----------
export const pageDiscussions = (params) => request.get('/discussion/page', { params })
export const getDiscussionDetail = (id) => request.get(`/discussion/${id}`)
export const createDiscussion = (data) => request.post('/discussion/create', data)
export const replyDiscussion = (id, data) => request.post(`/discussion/${id}/reply`, data)
export const resolveDiscussion = (id) => request.post(`/discussion/${id}/resolve`)
export const deleteDiscussion = (id) => request.delete(`/discussion/${id}`)

// ---------- 数据看板 ----------
export const getDashboardOverview = () => request.get('/dashboard/overview')

// ---------- 文件上传 ----------
export const uploadFile = (file) => {
  const fd = new FormData()
  fd.append('file', file)
  return request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
}

// ---------- 题库 ----------
export const pageQuestions = (params) => request.get('/question/page', { params })
export const createQuestion = (data) => request.post('/question/create', data)
export const updateQuestion = (data) => request.put('/question/update', data)
export const deleteQuestion = (id) => request.delete(`/question/${id}`)
export const reviewQuestion = (id, reviewStatus) => request.put(`/question/${id}/review`, { reviewStatus })
export const batchReviewQuestions = (data) => request.put('/question/batch-review', data)
export const importQuestions = (file) => {
  const fd = new FormData()
  fd.append('file', file)
  return request.post('/question/import', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
}
export const exportQuestions = (params) => request.get('/question/export', { params, responseType: 'blob' })
export const downloadQuestionTemplate = () => request.get('/question/template', { responseType: 'blob' })
export const aiGenerateQuestions = (data) => request.post('/question/ai-generate', data)

// ---------- 试卷 ----------
export const pagePapers = (params) => request.get('/paper/page', { params })
export const createPaper = (data) => request.post('/paper/create', data)
export const autoGeneratePaper = (data) => request.post('/paper/auto-generate', data)
export const publishPaper = (id) => request.post(`/paper/${id}/publish`)
export const deletePaper = (id) => request.delete(`/paper/${id}`)
export const copyPaper = (id) => request.post(`/paper/${id}/copy`)
export const updatePaper = (data) => request.put('/paper/update', data)
export const getPaperDetail = (id) => request.get(`/paper/${id}/detail`)

// ---------- 答题 / 阅卷 ----------
export const getStudentPapers = () => request.get('/paper/student/list')
export const submitAnswer = (data) => request.post('/answer/submit', data)
export const pageMyRecords = (params) => request.get('/answer/mine', { params })
export const getMyRecordDetail = (recordId) => request.get(`/answer/mine/${recordId}`)
export const listWrongQuestions = () => request.get('/answer/wrong')
export const chapterPractice = (data) => request.post('/practice/chapter', data)
export const dailyPractice = () => request.post('/practice/daily')
export const wrongPractice = () => request.post('/practice/wrong')
export const recommendPractice = () => request.post('/practice/recommend')
export const recommendQuestions = (count = 10) => request.get('/recommend/questions', { params: { count } })
export const toggleFavorite = (questionId) => request.post(`/favorite/${questionId}/toggle`)
export const favoriteStatus = (questionId) => request.get(`/favorite/status/${questionId}`)
export const listFavorites = () => request.get('/favorite/list')
export const listPaperRecords = (paperId) => request.get(`/answer/paper/${paperId}/records`)
export const getRecordDetail = (recordId) => request.get(`/answer/record/${recordId}`)
export const gradeRecord = (recordId, data) => request.post(`/answer/record/${recordId}/grade`, data)
export const autoGradeRecord = (recordId) => request.post(`/answer/record/${recordId}/auto-grade`)
export const autoGradePaper = (paperId) => request.post(`/answer/paper/${paperId}/auto-grade`)

// ---------- 学情统计 ----------
export const getPaperStatistics = (paperId) => request.get(`/statistics/paper/${paperId}`)
export const getPaperRanking = (paperId) => request.get(`/statistics/paper/${paperId}/ranking`)
export const getClassStatistics = (classId) => request.get(`/statistics/class/${classId}`)
export const getStudentReport = (studentId) => request.get(`/statistics/student/${studentId}`)
export const getStudentTrend = (studentId, days = 14) => request.get(`/statistics/student/${studentId}/trend`, { params: { days } })
export const exportPaperScores = (paperId) => request.get(`/statistics/paper/${paperId}/export`)
export const exportPaperScoresExcel = (paperId) =>
  request.get(`/statistics/paper/${paperId}/export-xlsx`, { responseType: 'blob' })

// ---------- 消息通知 ----------
export const pageNotifications = (params) => request.get('/notification/page', { params })
export const unreadCountApi = () => request.get('/notification/unread-count')
export const readNotification = (id) => request.post(`/notification/${id}/read`)
export const readAllNotifications = () => request.post('/notification/read-all')
export const broadcastNotification = (data) => request.post('/notification/broadcast', data)

// ---------- 全站搜索 ----------
export const globalSearch = (keyword) => request.get('/search', { params: { keyword } })

// ---------- 操作日志（管理员） ----------
export const pageOperationLogs = (params) => request.get('/operation-log/page', { params })

// ---------- AI 助手 ----------
export const aiChatApi = (messages) => request.post('/ai/chat', { messages }, { timeout: 65000 })
