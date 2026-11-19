<template>
  <button class="ai-fab" type="button" aria-label="打开 AI 助手" @click="visible = true">
    <el-icon><MagicStick /></el-icon>
    <span>AI 助手</span>
  </button>

  <el-drawer
    v-model="visible"
    class="ai-drawer"
    direction="rtl"
    size="420px"
    append-to-body
    :with-header="false"
  >
    <div class="assistant-panel">
      <header class="assistant-header">
        <div class="assistant-title">
          <span class="assistant-logo"><el-icon><MagicStick /></el-icon></span>
          <div>
            <h3>智学 AI 助手</h3>
            <p>{{ roleText }}专属问答 · DeepSeek</p>
          </div>
        </div>
        <div class="assistant-actions">
          <el-button link title="清空对话" :disabled="sending" @click="resetChat">
            <el-icon><Delete /></el-icon>
          </el-button>
          <el-button link title="关闭" @click="visible = false">
            <el-icon><Close /></el-icon>
          </el-button>
        </div>
      </header>

      <div ref="messageListRef" class="message-list">
        <section v-if="!messages.length" class="welcome-card">
          <div class="welcome-title">你好，{{ displayName }}</div>
          <p>{{ welcomeText }}</p>
          <div class="quick-list">
            <button v-for="question in quickQuestions" :key="question" type="button" @click="askQuick(question)">
              {{ question }}
            </button>
          </div>
        </section>

        <div
          v-for="(message, index) in messages"
          :key="index"
          class="message-row"
          :class="message.role"
        >
          <span class="avatar">{{ message.role === 'user' ? '我' : 'AI' }}</span>
          <div class="bubble" :class="{ error: message.error }">{{ message.content }}</div>
        </div>

        <div v-if="sending" class="message-row assistant">
          <span class="avatar">AI</span>
          <div class="bubble thinking">
            <span></span><span></span><span></span>
            <em>正在思考</em>
          </div>
        </div>
      </div>

      <footer class="composer">
        <el-input
          v-model="draft"
          type="textarea"
          :rows="3"
          resize="none"
          maxlength="2000"
          placeholder="输入问题，Enter 发送，Shift+Enter 换行"
          @keydown="onKeydown"
        />
        <div class="composer-footer">
          <span>内容由 AI 生成，仅供参考</span>
          <el-button type="primary" :loading="sending" :disabled="!draft.trim()" @click="send()">
            发送
          </el-button>
        </div>
      </footer>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { aiChatApi } from '@/api'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const visible = ref(false)
const draft = ref('')
const messages = ref([])
const sending = ref(false)
const messageListRef = ref(null)

const roleText = computed(() => {
  if (auth.isAdmin) return '管理员'
  if (auth.isTeacher) return '教师'
  return '学生'
})
const displayName = computed(() => auth.user?.realName || auth.user?.username || '同学')
const welcomeText = computed(() => {
  if (auth.isAdmin) return '我可以帮你了解用户、权限、题目审核和日志功能，也可以解答平台使用问题。'
  if (auth.isTeacher) return '我可以帮你梳理课程、题库、组卷、发布、阅卷和学情分析，也可以一起讨论教学设计。'
  return '我可以解答平台使用问题，也能陪你梳理知识点、分析错题和制定学习计划。'
})
const quickQuestions = computed(() => {
  if (auth.isAdmin) {
    return ['如何审核教师提交的题目？', '怎样查看操作日志？', '如何为用户分配角色？']
  }
  if (auth.isTeacher) {
    return ['怎样使用 AI 智能组卷？', '如何把试卷发布给多个班级？', '如何查看学生的薄弱知识点？']
  }
  return ['怎样针对薄弱知识点练习？', '每日一练和错题重练在哪里？', '如何看懂我的学情报告？']
})

watch(() => auth.user?.id, resetChat)
watch(visible, async (opened) => {
  if (opened) await scrollToBottom()
})

function askQuick(question) {
  if (sending.value) return
  draft.value = question
  send()
}

async function send(content = draft.value) {
  const text = String(content).trim()
  if (!text || sending.value) return

  messages.value.push({ role: 'user', content: text })
  const requestMessages = messages.value
    .filter((item) => !item.error)
    .slice(-12)
    .map(({ role, content: messageContent }) => ({ role, content: messageContent }))
  draft.value = ''
  sending.value = true
  await scrollToBottom()

  try {
    const data = await aiChatApi(requestMessages)
    messages.value.push({ role: 'assistant', content: data?.reply || '暂时没有生成回答，请换个问法重试。' })
  } catch (error) {
    const fallback = error?.message === 'Network Error' ? '网络连接异常，请稍后重试。' : 'AI 助手暂时不可用，请稍后重试。'
    messages.value.push({
      role: 'assistant',
      content: error?.response?.data?.message || error?.message || fallback,
      error: true
    })
  } finally {
    sending.value = false
    await scrollToBottom()
  }
}

function onKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    send()
  }
}

function resetChat() {
  if (sending.value) return
  messages.value = []
  draft.value = ''
}

async function scrollToBottom() {
  await nextTick()
  const list = messageListRef.value
  if (list) list.scrollTop = list.scrollHeight
}
</script>

<style scoped>
.ai-fab {
  position: fixed;
  right: 28px;
  bottom: 28px;
  z-index: 2000;
  width: 66px;
  height: 66px;
  border: 0;
  border-radius: 22px;
  background: linear-gradient(135deg, #409eff, #7c4dff);
  color: #fff;
  box-shadow: 0 10px 28px rgba(80, 96, 220, 0.35);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}
.ai-fab:hover { transform: translateY(-3px); box-shadow: 0 14px 32px rgba(80, 96, 220, 0.45); }
.ai-fab .el-icon { font-size: 24px; }
.ai-fab span { font-size: 11px; font-weight: 600; }
.assistant-panel { height: 100%; display: flex; flex-direction: column; background: #f5f7fb; }
.assistant-header {
  padding: 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #fff;
  background: linear-gradient(125deg, #1d3b63, #4056a1 60%, #7050b8);
}
.assistant-title { display: flex; align-items: center; gap: 11px; }
.assistant-logo {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.16);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 21px;
}
.assistant-title h3 { margin: 0 0 4px; font-size: 16px; }
.assistant-title p { margin: 0; font-size: 11px; color: #d9e4ff; }
.assistant-actions { display: flex; gap: 4px; }
.assistant-actions .el-button { color: #fff; font-size: 18px; }
.message-list { flex: 1; overflow-y: auto; padding: 18px 16px; }
.welcome-card { padding: 16px; border: 1px solid #e7ecf5; border-radius: 14px; background: #fff; }
.welcome-title { margin-bottom: 8px; font-size: 16px; font-weight: 600; color: #303133; }
.welcome-card p { margin: 0 0 14px; color: #606266; font-size: 13px; line-height: 1.7; }
.quick-list { display: flex; flex-direction: column; gap: 8px; }
.quick-list button {
  padding: 9px 11px;
  border: 1px solid #dce6f7;
  border-radius: 9px;
  background: #f6f9ff;
  color: #42639a;
  text-align: left;
  font-size: 12px;
  cursor: pointer;
}
.quick-list button:hover { border-color: #409eff; color: #409eff; background: #ecf5ff; }
.message-row { display: flex; align-items: flex-start; gap: 8px; margin-bottom: 14px; }
.message-row.user { flex-direction: row-reverse; }
.avatar {
  flex: 0 0 28px;
  width: 28px;
  height: 28px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #7c4dff;
  color: #fff;
  font-size: 11px;
  font-weight: 600;
}
.message-row.user .avatar { background: #409eff; }
.bubble {
  max-width: calc(100% - 42px);
  padding: 10px 12px;
  border-radius: 4px 13px 13px 13px;
  background: #fff;
  color: #303133;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.05);
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.message-row.user .bubble { border-radius: 13px 4px 13px 13px; background: #409eff; color: #fff; }
.bubble.error { background: #fef0f0; color: #f56c6c; }
.thinking { display: flex; align-items: center; gap: 4px; }
.thinking span { width: 5px; height: 5px; border-radius: 50%; background: #a0a8b8; animation: blink 1.2s infinite; }
.thinking span:nth-child(2) { animation-delay: 0.2s; }
.thinking span:nth-child(3) { animation-delay: 0.4s; }
.thinking em { margin-left: 5px; color: #909399; font-size: 12px; font-style: normal; }
@keyframes blink { 0%, 60%, 100% { opacity: 0.35; } 30% { opacity: 1; } }
.composer { padding: 12px 16px 14px; border-top: 1px solid #e8ebf0; background: #fff; }
.composer-footer { margin-top: 10px; display: flex; align-items: center; justify-content: space-between; }
.composer-footer > span { color: #a0a5ad; font-size: 11px; }
:global(.ai-drawer) { max-width: 92vw; }
:global(.ai-drawer .el-drawer__body) { padding: 0; }
@media (max-width: 640px) {
  .ai-fab { right: 18px; bottom: 18px; width: 58px; height: 58px; border-radius: 18px; }
}
</style>
