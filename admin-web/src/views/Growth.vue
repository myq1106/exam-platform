<template>
  <div>
    <el-card v-if="auth.isStudent" shadow="never" class="growth-hero">
      <div class="hero-main">
        <div class="hero-info">
          <div class="hero-name">
            {{ auth.user?.realName || auth.user?.username }}
            <el-tag size="small" effect="dark">{{ myPoints.levelName || ('Lv' + (myPoints.level || 1)) }}</el-tag>
          </div>
          <p class="hero-sub">坚持学习、完成考试与每日签到都能获得成长积分。</p>
          <div class="hero-values">
            <div class="value-item"><b>{{ myPoints.points || 0 }}</b><span>累计积分</span></div>
            <div class="value-item"><b>{{ myPoints.streakDays || 0 }}</b><span>连续签到</span></div>
            <div class="value-item"><b>{{ myPoints.totalCheckInDays || 0 }}</b><span>累计签到</span></div>
            <div class="value-item"><b>{{ myPoints.maxStreakDays || 0 }}</b><span>最长连续</span></div>
          </div>
          <div class="level-line">
            <el-progress :percentage="myPoints.levelProgress || 0" :stroke-width="8" :show-text="false" class="level-bar" />
            <span class="level-tip">
              {{ myPoints.nextLevelPoints ? `距下一等级还需 ${myPoints.nextLevelPoints} 积分` : '已达最高等级' }}
            </span>
          </div>
        </div>
        <div class="checkin-box">
          <el-button type="primary" size="large" :disabled="myPoints.todayCheckedIn" :loading="checkingIn" @click="onCheckIn">
            {{ myPoints.todayCheckedIn ? '今日已签到' : '立即签到' }}
          </el-button>
          <span class="checkin-tip">每天签到可获得积分奖励</span>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <!-- 积分排行榜 -->
      <el-col :span="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span>积分排行榜</span>
              <el-radio-group v-model="rankType" size="small" @change="loadRank">
                <el-radio-button value="total">总榜</el-radio-button>
                <el-radio-button value="weekly">周榜</el-radio-button>
                <el-radio-button value="monthly">月榜</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <el-table :data="rankList" v-loading="rankLoading" stripe>
            <el-table-column label="名次" width="80">
              <template #default="{ row }">
                <span :class="['rank-badge', 'rank-' + row.rank]">{{ row.rank }}</span>
              </template>
            </el-table-column>
            <el-table-column label="用户" min-width="140">
              <template #default="{ row }">{{ row.realName || row.username || '-' }}</template>
            </el-table-column>
            <el-table-column label="积分" width="100">
              <template #default="{ row }"><b>{{ row.points }}</b></template>
            </el-table-column>
            <el-table-column label="连续签到" width="100">
              <template #default="{ row }">{{ row.streakDays }} 天</template>
            </el-table-column>
            <el-table-column label="等级" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="levelTagType(row.level)">Lv{{ row.level }} {{ row.levelName }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 成就墙 -->
      <el-col :span="10">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span>成就徽章</span>
              <el-button v-if="auth.isAdmin" type="primary" size="small" @click="openAchievementDialog()">新增成就</el-button>
            </div>
          </template>
          <el-empty v-if="!achievements.length" description="暂无成就" :image-size="70" />
          <div v-else class="ach-grid" v-loading="achLoading">
            <div v-for="a in achievements" :key="a.id" class="ach-item" :class="{ locked: auth.isStudent && !a.unlocked }">
              <div class="ach-icon">{{ a.icon || '🏅' }}</div>
              <div class="ach-name">{{ a.name }}</div>
              <div class="ach-desc">{{ a.description }}</div>
              <div class="ach-reward">+{{ a.rewardPoints }} 积分</div>
              <div v-if="auth.isAdmin" class="ach-actions">
                <el-button link type="primary" size="small" @click="openAchievementDialog(a)">编辑</el-button>
                <el-button link type="danger" size="small" @click="onDeleteAchievement(a)">删除</el-button>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card v-if="auth.isStudent" shadow="never" class="points-card">
      <template #header>
        <div class="card-head">
          <span>积分明细</span>
          <el-button link type="primary" @click="loadPointsLog">刷新</el-button>
        </div>
      </template>
      <el-table :data="pointsLog" v-loading="pointsLoading" stripe>
        <el-table-column prop="description" label="说明" min-width="220" />
        <el-table-column label="积分" width="100">
          <template #default="{ row }">
            <span :class="row.points >= 0 ? 'plus' : 'minus'">{{ row.points > 0 ? '+' : '' }}{{ row.points }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="180" />
      </el-table>
      <el-empty v-if="!pointsLoading && !pointsLog.length" description="暂无积分记录" :image-size="60" />
      <el-pagination
        class="log-pagination"
        v-model:current-page="logPage"
        :page-size="10"
        :total="logTotal"
        layout="total, prev, pager, next"
        @current-change="loadPointsLog"
      />
    </el-card>

    <el-dialog v-model="achDialogVisible" :title="achForm.id ? '编辑成就' : '新增成就'" width="520px" destroy-on-close>
      <el-form :model="achForm" label-width="90px">
        <el-form-item label="成就编码" required><el-input v-model="achForm.code" placeholder="如 first_checkin" /></el-form-item>
        <el-form-item label="成就名称" required><el-input v-model="achForm.name" /></el-form-item>
        <el-form-item label="图标 emoji"><el-input v-model="achForm.icon" placeholder="如 🏅" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="achForm.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="条件类型">
          <el-select v-model="achForm.conditionType" style="width: 100%">
            <el-option :value="1" label="累计签到天数" />
            <el-option :value="2" label="连续签到天数" />
            <el-option :value="3" label="完成考试次数" />
            <el-option :value="4" label="单次最高分" />
            <el-option :value="5" label="累计积分" />
            <el-option :value="6" label="完成课时数" />
          </el-select>
        </el-form-item>
        <el-form-item label="达成阈值"><el-input-number v-model="achForm.conditionValue" :min="0" /></el-form-item>
        <el-form-item label="奖励积分"><el-input-number v-model="achForm.rewardPoints" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="achDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="achSaving" @click="onSaveAchievement">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { getLeaderboard, listAchievements, saveAchievement, deleteAchievement, checkInApi, getMyPointsApi, pagePointsLog } from '@/api'

const auth = useAuthStore()

const myPoints = ref({})
const checkingIn = ref(false)
const pointsLog = ref([])
const pointsLoading = ref(false)
const logPage = ref(1)
const logTotal = ref(0)

const rankType = ref('total')
const rankList = ref([])
const rankLoading = ref(false)

const achievements = ref([])
const achLoading = ref(false)

const achDialogVisible = ref(false)
const achSaving = ref(false)
const achForm = reactive({ id: null, code: '', name: '', icon: '', description: '', conditionType: 1, conditionValue: 1, rewardPoints: 10 })

onMounted(() => {
  loadRank()
  loadAchievements()
  if (auth.isStudent) {
    loadMyGrowth()
    loadPointsLog()
  }
})

async function loadMyGrowth() {
  try {
    myPoints.value = (await getMyPointsApi()) || {}
  } catch (e) {
    myPoints.value = {}
  }
}

async function loadPointsLog() {
  pointsLoading.value = true
  try {
    const data = await pagePointsLog({ pageNum: logPage.value, pageSize: 10 })
    pointsLog.value = data.records || []
    logTotal.value = data.total || 0
  } finally {
    pointsLoading.value = false
  }
}

async function onCheckIn() {
  if (myPoints.value.todayCheckedIn || checkingIn.value) return
  checkingIn.value = true
  try {
    await checkInApi()
    ElMessage.success('签到成功，积分已到账')
    await loadMyGrowth()
    await loadPointsLog()
    await loadRank()
    await loadAchievements()
  } finally {
    checkingIn.value = false
  }
}

async function loadRank() {
  rankLoading.value = true
  try {
    rankList.value = (await getLeaderboard(rankType.value)) || []
  } finally {
    rankLoading.value = false
  }
}

async function loadAchievements() {
  achLoading.value = true
  try {
    achievements.value = (await listAchievements()) || []
  } finally {
    achLoading.value = false
  }
}

function levelTagType(level) {
  return ['', 'info', 'info', 'warning', 'warning', 'danger', 'danger'][level] || 'info'
}

function openAchievementDialog(a) {
  Object.assign(achForm, a
    ? { id: a.id, code: a.code, name: a.name, icon: a.icon || '', description: a.description || '', conditionType: a.conditionType, conditionValue: a.conditionValue, rewardPoints: a.rewardPoints }
    : { id: null, code: '', name: '', icon: '', description: '', conditionType: 1, conditionValue: 1, rewardPoints: 10 })
  achDialogVisible.value = true
}

async function onSaveAchievement() {
  if (!achForm.code || !achForm.name) return ElMessage.warning('请填写成就编码与名称')
  achSaving.value = true
  try {
    await saveAchievement({ ...achForm })
    ElMessage.success('保存成功')
    achDialogVisible.value = false
    loadAchievements()
  } finally {
    achSaving.value = false
  }
}

async function onDeleteAchievement(a) {
  await ElMessageBox.confirm(`确定删除成就「${a.name}」吗？`, '提示', { type: 'warning' })
  await deleteAchievement(a.id)
  ElMessage.success('删除成功')
  loadAchievements()
}
</script>

<style scoped>
.card-head { display: flex; align-items: center; justify-content: space-between; }
.growth-hero { border: none; border-radius: 12px; background: linear-gradient(120deg, #16283f, #2b5876); color: #fff; margin-bottom: 16px; }
.hero-main { display: flex; align-items: center; justify-content: space-between; gap: 24px; flex-wrap: wrap; }
.hero-name { font-size: 20px; font-weight: 700; display: flex; align-items: center; gap: 10px; }
.hero-sub { margin: 8px 0 14px; color: rgba(255, 255, 255, 0.78); font-size: 13px; }
.hero-values { display: flex; gap: 36px; }
.value-item { display: flex; flex-direction: column; }
.value-item b { font-size: 24px; }
.value-item span { font-size: 12px; color: rgba(255, 255, 255, 0.72); margin-top: 4px; }
.level-line { margin-top: 14px; max-width: 520px; }
.level-bar :deep(.el-progress-bar__outer) { background: rgba(255, 255, 255, 0.2); }
.level-tip { font-size: 12px; color: rgba(255, 255, 255, 0.75); }
.checkin-box { display: flex; flex-direction: column; align-items: center; gap: 8px; }
.checkin-tip { font-size: 12px; color: rgba(255, 255, 255, 0.72); }
.points-card { margin-top: 16px; }
.plus { color: #67c23a; font-weight: 600; }
.minus { color: #f56c6c; font-weight: 600; }
.log-pagination { margin-top: 14px; justify-content: flex-end; }
.rank-badge {
  display: inline-flex; align-items: center; justify-content: center;
  width: 24px; height: 24px; border-radius: 50%; background: #f0f2f5; color: #606266;
  font-size: 12px; font-weight: 700;
}
.rank-1 { background: #fde8b0; color: #b8860b; }
.rank-2 { background: #e8e8e8; color: #6b6b6b; }
.rank-3 { background: #f5d7b8; color: #a05a2c; }
.ach-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.ach-item { border: 1px solid #ebeef5; border-radius: 10px; padding: 14px; text-align: center; }
.ach-item.locked { opacity: 0.45; filter: grayscale(0.8); }
.ach-icon { font-size: 30px; }
.ach-name { font-weight: 600; font-size: 13px; margin-top: 6px; }
.ach-desc { color: #909399; font-size: 12px; margin-top: 4px; min-height: 32px; }
.ach-reward { color: #e6a23c; font-size: 12px; margin-top: 4px; }
.ach-actions { margin-top: 6px; }
</style>
