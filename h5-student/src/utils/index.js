// 通用工具函数

export const QUESTION_TYPE = {
  1: { label: '单选题', tag: 'tag-blue' },
  2: { label: '多选题', tag: 'tag-amber' },
  3: { label: '简答题', tag: 'tag-green' }
}

export const RECORD_STATUS = {
  0: { label: '待批阅', tag: 'tag-amber' },
  1: { label: '已完成', tag: 'tag-green' }
}

export const PAPER_TYPE = {
  1: '练习',
  2: '考试'
}

// 解析题目选项 JSON：[{key,text},...] -> 数组
export function parseOptions(str) {
  if (!str) return []
  try {
    const arr = JSON.parse(str)
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return []
  }
}

// 题型元信息
export function typeInfo(t) {
  return QUESTION_TYPE[t] || { label: '未知', tag: 'tag-gray' }
}

// 记录状态元信息
export function statusInfo(s) {
  return RECORD_STATUS[s] || { label: '未知', tag: 'tag-gray' }
}

// 千分位 / 空值兜底展示
export function fmtScore(v) {
  if (v === null || v === undefined) return '--'
  return Number(v)
}

// 是否为空作答
export function isEmptyAnswer(v) {
  if (v === null || v === undefined) return true
  if (Array.isArray(v)) return v.length === 0
  return String(v).trim() === ''
}
