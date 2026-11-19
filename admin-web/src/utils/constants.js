// 前后端共用的字典常量，与后端枚举 / 数据库注释保持一致

export const QUESTION_TYPES = [
  { value: 1, label: '单选题' },
  { value: 2, label: '多选题' },
  { value: 3, label: '简答题' }
]
export const QUESTION_TYPE_MAP = { 1: '单选题', 2: '多选题', 3: '简答题' }

export const DIFFICULTIES = [1, 2, 3, 4, 5]

export const REVIEW_STATUS_MAP = { 0: '待审核', 1: '已审核' }

export const PAPER_TYPES = [
  { value: 1, label: '练习' },
  { value: 2, label: '考试' }
]
export const PAPER_TYPE_MAP = { 1: '练习', 2: '考试' }
export const PAPER_STATUS_MAP = { 0: '未发布', 1: '已发布' }
export const RECORD_STATUS_MAP = { 0: '待批阅', 1: '已完成' }

export const NOTIFICATION_TYPE_MAP = { 1: '考试发布', 2: '成绩出炉', 3: '系统消息' }
export const NOTIFICATION_TYPE_TAG = { 1: 'primary', 2: 'success', 3: 'info' }

export const ROLES = [
  { id: 1, name: '管理员' },
  { id: 2, name: '教师' },
  { id: 3, name: '学生' }
]
