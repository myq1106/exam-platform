/**
 * 通知跳转目标解析。
 *
 * 通知类型：1 考试发布、2 成绩出炉、3 系统消息（含待批阅、答疑回复、作业、公告等）。
 * 优先按标题关键字定位到具体业务页面，其次按类型回退，最后停留在消息中心。
 *
 * @param {object} notice 通知对象（含 title、type、bizId）
 * @param {boolean} isStudent 当前用户是否为学生
 * @returns {{path: string, query?: object}} 路由目标
 */
export function notificationTarget(notice, isStudent) {
  if (!notice) return { path: '/notifications' }
  const title = String(notice.title || '')
  const bizId = notice.bizId

  // 待批阅 → 阅卷页（带试卷 id）
  if (title.includes('待批阅')) {
    return { path: '/grading', query: bizId ? { paperId: bizId } : {} }
  }
  // 答疑有新回复 → 答疑讨论页并自动打开对应主题
  if (title.includes('答疑')) {
    return { path: '/discussions', query: bizId ? { discussionId: bizId } : {} }
  }
  // 作业发布 / 作业已批改 → 作业中心
  if (title.includes('作业')) {
    return { path: '/homework' }
  }
  // 考试发布
  if (notice.type === 1) {
    return isStudent ? { path: '/my-exams' } : { path: '/papers' }
  }
  // 成绩出炉
  if (notice.type === 2) {
    return isStudent
      ? { path: '/my-grades', query: bizId ? { recordId: bizId } : {} }
      : { path: '/grading' }
  }
  // 系统公告等无具体业务页面，停留在消息中心
  return { path: '/notifications' }
}
