<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <span class="tip">共 {{ total }} 条作答记录</span>
        <el-button style="margin-left: auto" @click="load">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="paperName" label="试卷" min-width="200" show-overflow-tooltip />
        <el-table-column prop="objectiveScore" label="客观题" width="90" />
        <el-table-column prop="subjectiveScore" label="主观题" width="90" />
        <el-table-column prop="totalScore" label="总分" width="90">
          <template #default="{ row }"><b class="score">{{ row.totalScore ?? '-' }}</b></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'">{{ RECORD_STATUS_MAP[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="交卷时间" width="170">
          <template #default="{ row }">{{ formatTime(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="170">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看详情</el-button>
            <el-button link type="success" @click="openTranscript(row)">成绩单</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="search"
      />
    </el-card>

    <el-drawer v-model="detailVisible" :title="detail?.paperName || '作答详情'" size="640px" destroy-on-close>
      <div v-if="detail">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="总分">{{ detail.totalScore }}</el-descriptions-item>
          <el-descriptions-item label="客观题">{{ detail.objectiveScore }}</el-descriptions-item>
          <el-descriptions-item label="主观题">{{ detail.subjectiveScore }}</el-descriptions-item>
        </el-descriptions>

        <div v-for="(question, index) in detail.questions || []" :key="question.id" class="q-row">
          <div class="q-head">
            <span class="q-index">{{ index + 1 }}</span>
            <el-tag size="small" type="info">{{ QUESTION_TYPE_MAP[question.questionType] }}</el-tag>
            <el-tag v-if="question.isCorrect === 1" size="small" type="success">答对</el-tag>
            <el-tag v-else-if="question.isCorrect === 0" size="small" type="danger">答错</el-tag>
            <span class="q-score">{{ question.score }} / {{ question.fullScore }} 分</span>
          </div>
          <div class="q-title">{{ question.title }}</div>
          <div class="q-answer">我的答案：<span class="mine">{{ question.answer || '未作答' }}</span></div>
          <div class="q-answer">参考答案：<span class="standard">{{ question.standardAnswer || '-' }}</span></div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { pageMyRecords, getMyRecordDetail } from '@/api'
import { QUESTION_TYPE_MAP, RECORD_STATUS_MAP } from '@/utils/constants'

const router = useRouter()
const route = useRoute()

const list = ref([])
const total = ref(0)
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(10)

const detailVisible = ref(false)
const detail = ref(null)

onMounted(async () => {
  await load()
  // 从通知 / 工作台带 recordId 进入时自动展开对应作答详情
  if (route.query.recordId) {
    try {
      await openDetailById(route.query.recordId)
    } catch (e) {
      // 记录不存在时保留列表页
    }
  }
})

async function load() {
  loading.value = true
  try {
    const data = await pageMyRecords({ pageNum: pageNum.value, pageSize: pageSize.value })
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

async function openDetail(row) {
  detail.value = await getMyRecordDetail(row.id)
  detailVisible.value = true
}

async function openDetailById(recordId) {
  detail.value = await getMyRecordDetail(recordId)
  detailVisible.value = true
}

function openTranscript(row) {
  router.push(`/transcript/${row.id}`)
}

function formatTime(time) {
  if (!time) return '-'
  return String(time).replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.toolbar { display: flex; align-items: center; margin-bottom: 16px; }
.tip { color: #606266; font-size: 13px; }
.score { color: #f56c6c; font-size: 15px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
.q-row { padding: 16px 0; border-bottom: 1px dashed #ebeef5; }
.q-head { display: flex; align-items: center; gap: 10px; }
.q-index { width: 24px; height: 24px; border-radius: 50%; background: #ecf5ff; color: #409eff;
  display: flex; align-items: center; justify-content: center; font-size: 12px; }
.q-score { color: #909399; font-size: 12px; }
.q-title { margin: 8px 0; line-height: 1.7; }
.q-answer { color: #606266; font-size: 13px; margin-top: 4px; }
.mine { color: #e6a23c; }
.standard { color: #67c23a; }
</style>
