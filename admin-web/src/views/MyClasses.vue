<template>
  <div class="my-classes">
    <el-card shadow="never" class="join-card">
      <div class="join-main">
        <div>
          <div class="join-title">加入班级</div>
          <p class="join-sub">输入教师提供的班级号，即可加入班级并接收该班级的考试、课程与作业。</p>
        </div>
        <div class="join-actions">
          <el-input v-model="inviteCode" placeholder="请输入班级号，如 AB12CD" clearable style="width: 220px" @keyup.enter="onJoin" />
          <el-button type="primary" :loading="joining" @click="onJoin">加入班级</el-button>
        </div>
      </div>
    </el-card>

    <div class="class-head">
      <span class="class-title">我的班级</span>
      <el-tag size="small" type="info">{{ list.length }} 个</el-tag>
      <el-button link type="primary" style="margin-left: auto" @click="load">刷新</el-button>
    </div>

    <el-empty v-if="!loading && !list.length" description="还没有加入任何班级，输入班级号加入吧" />
    <div v-else v-loading="loading" class="class-grid">
      <el-card v-for="item in list" :key="item.id" shadow="hover" class="class-card">
        <div class="card-head">
          <div class="class-name">{{ item.className }}</div>
          <el-tag size="small" type="success">已加入</el-tag>
        </div>
        <p class="desc">{{ item.description || '暂无班级简介' }}</p>
        <div class="meta">
          <span>班主任：{{ item.teacherName || '-' }}</span>
          <span>学生 {{ item.studentCount || 0 }} 人</span>
        </div>
        <div class="card-actions">
          <el-button size="small" type="danger" plain @click="onLeave(item)">退出班级</el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { joinClass, listMyClasses, leaveClass } from '@/api'

const list = ref([])
const loading = ref(false)
const joining = ref(false)
const inviteCode = ref('')

onMounted(load)

async function load() {
  loading.value = true
  try {
    list.value = (await listMyClasses()) || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function onJoin() {
  const code = inviteCode.value.trim()
  if (!code) return ElMessage.warning('请输入班级号')
  joining.value = true
  try {
    await joinClass(code)
    ElMessage.success('加入班级成功')
    inviteCode.value = ''
    load()
  } finally {
    joining.value = false
  }
}

async function onLeave(item) {
  await ElMessageBox.confirm(`确定退出班级「${item.className}」吗？退出后将无法参加该班级的考试。`, '提示', { type: 'warning' })
  await leaveClass(item.id)
  ElMessage.success('已退出班级')
  load()
}
</script>

<style scoped>
.my-classes { display: flex; flex-direction: column; gap: 16px; }
.join-card { border-radius: 12px; background: linear-gradient(120deg, #1d3b63, #409eff); color: #fff; border: none; }
.join-main { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.join-title { font-size: 20px; font-weight: 700; }
.join-sub { margin: 6px 0 0; font-size: 13px; color: rgba(255, 255, 255, 0.85); }
.join-actions { display: flex; gap: 10px; align-items: center; }
.class-head { display: flex; align-items: center; gap: 10px; }
.class-title { font-size: 16px; font-weight: 600; }
.class-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; }
.class-card { border-radius: 10px; }
.card-head { display: flex; align-items: center; justify-content: space-between; }
.class-name { font-size: 16px; font-weight: 600; color: #303133; }
.desc { margin: 10px 0; color: #909399; font-size: 13px; min-height: 20px; }
.meta { display: flex; justify-content: space-between; color: #606266; font-size: 13px; }
.card-actions { margin-top: 14px; text-align: right; }
</style>
