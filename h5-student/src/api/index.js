import { get, post } from './request'

// ---------- 认证 ----------
export const loginApi = (data) => post('/auth/login', data)
export const getMeApi = () => get('/auth/me')

// ---------- 班级 ----------
export const joinClassApi = (data) => post('/class/join', data)

// ---------- 试卷 ----------
export const studentPaperListApi = () => get('/paper/student/list')
export const paperDetailApi = (id) => get(`/paper/${id}/detail`)
export const getPaperDetailApi = (paperId) => get(`/paper/${paperId}/detail`)

// ---------- 答题 / 判分 ----------
export const submitAnswerApi = (data) => post('/answer/submit', data)
export const myRecordsApi = (params) => get('/answer/mine', params)
export const myRecordDetailApi = (id) => get(`/answer/mine/${id}`)
export const wrongQuestionsApi = () => get('/answer/wrong')

// ---------- 学情 / 推荐 ----------
export const studentReportApi = (studentId) => get(`/statistics/student/${studentId}`)
export const recommendApi = (count) => get('/recommend/questions', { count })
export const knowledgeListApi = () => get('/knowledge/list')
export const listKnowledge = () => get('/knowledge/list')
export const studentTrendApi = (studentId, days = 14) =>
  get(`/statistics/student/${studentId}/trend`, { days })

// ---------- 自主练习 ----------
export const startChapterPracticeApi = (data) => post('/practice/chapter', data) // {knowledgeId,count,difficulty}
export const startDailyPracticeApi = () => post('/practice/daily')
export const startWrongPracticeApi = () => post('/practice/wrong')

// ---------- 题目收藏 ----------
export const toggleFavoriteApi = (questionId) => post(`/favorite/${questionId}/toggle`)
export const favoriteStatusApi = (questionId) => get(`/favorite/status/${questionId}`)
export const favoriteListApi = () => get('/favorite/list')

// ---------- 消息通知 ----------
export const notificationPageApi = (params) => get('/notification/page', params)
export const unreadCountApi = () => get('/notification/unread-count')
export const readNotificationApi = (id) => post(`/notification/${id}/read`)
export const readAllNotificationApi = () => post('/notification/read-all')

// ---------- 学习成长 ----------
export const checkInApi = () => post('/growth/check-in')
export const myPointsApi = () => get('/growth/my')
export const pointsLogApi = (params) => get('/growth/points-log', params)
export const leaderboardApi = (type = 'total') => get('/growth/leaderboard', { type })
export const achievementsApi = () => get('/growth/achievements')

// ---------- 课程学习 ----------
export const myLearningCoursesApi = () => get('/learning/my-courses')
export const courseLearningDetailApi = (courseId) => get(`/learning/course/${courseId}`)
export const lessonDetailApi = (id) => get(`/lesson/${id}`)
export const reportProgressApi = (data) => post('/learning/progress', data)
export const studyDurationApi = (days = 7) => get('/learning/duration', { days })
