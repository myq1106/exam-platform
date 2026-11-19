<template>
  <div>
    <el-row :gutter="16">
      <el-col :xs="24" :md="16">
        <el-card shadow="never">
          <template #header>
            <div class="head">
              <span>待参加 / 可参加考试</span>
              <el-button size="small" @click="load">刷新</el-button>
            </div>
          </template>
          <el-empty v-if="!loading && !papers.length" description="暂无已发布考试" />
          <div v-for="paper in papers" :key="paper.id" class="exam-row" v-loading="loading">
            <div class="exam-main">
              <div class="exam-title">{{ paper.paperName }}</div>
              <div class="exam-meta">
                限时 {{ paper.limitMinutes || '-' }} 分钟 · 总分 {{ paper.totalScore }} 分
                <span v-if="paper.allowRetake === 1"> · 可重考 {{ paper.maxAttempts || 1 }} 次</span>
              </div>
              <div class="exam-time">{{ paper.startTime || '不限' }} ~ {{ paper.endTime || '不限' }}</div>
            </div>
            <div class="exam-action">
              <el-button link type="primary" @click="$router.push(`/paper/${paper.id}`)">试卷详情</el-button>
              <el-tag v-if="finishedIds.has(paper.id)" type="success">已完成</el-tag>
              <el-button v-else type="primary" @click="startExam(paper)">开始考试</el-button>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card shadow="never">
          <template #header><span>考试说明</span></template>
          <ul class="tips">
            <li>考试开始后请保持页面打开，倒计时结束会自动交卷。</li>
            <li>单选题选择一个选项，多选题选择多个选项。</li>
            <li>简答题由教师批阅后计入总分。</li>
            <li>若允许重考，可在限定次数内再次参加。</li>
          </ul>
          <el-button style="margin-top: 10px" @click="$router.push('/my-grades')">查看我的成绩</el-button>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getStudentPapers, pageMyRecords } from '@/api'

const router = useRouter()
const papers = ref([])
const records = ref([])
const loading = ref(false)

const finishedIds = computed(() => new Set(records.value.map((item) => item.paperId)))

onMounted(load)

async function load() {
  loading.value = true
  try {
    const [paperList, recordPage] = await Promise.all([
      getStudentPapers(),
      pageMyRecords({ pageNum: 1, pageSize: 200 })
    ])
    papers.value = paperList || []
    records.value = recordPage?.records || []
  } finally {
    loading.value = false
  }
}

function startExam(paper) {
  if (paper.endTime && new Date(paper.endTime) < new Date()) {
    return ElMessage.warning('该考试已截止')
  }
  router.push(`/exam/${paper.id}`)
}
</script>

<style scoped>
.head { display: flex; align-items: center; justify-content: space-between; }
.exam-row { display: flex; align-items: center; justify-content: space-between; padding: 16px 4px; border-bottom: 1px dashed #ebeef5; }
.exam-row:last-child { border-bottom: none; }
.exam-title { font-weight: 600; font-size: 15px; }
.exam-meta { color: #606266; font-size: 12px; margin-top: 5px; }
.exam-time { color: #909399; font-size: 12px; margin-top: 3px; }
.tips { color: #606266; line-height: 1.9; padding-left: 18px; font-size: 13px; }
</style>
