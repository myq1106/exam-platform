<script>
export default {
  onLaunch() {
    // 启动即恢复登录态（token 已持久化于本地），无需额外处理
  }
}
</script>

<style>
/* ============ 设计变量 ============ */
page {
  --primary: #3b5bfe;
  --primary-2: #4f6bff;
  --green: #22c55e;
  --amber: #f59e0b;
  --red: #ef4444;
  --violet: #8b5cf6;
  --ink: #1f2430;
  --ink-2: #6b7280;
  --ink-3: #9aa0b5;
  --bg: #f5f6fa;
  --card: #ffffff;
  --line: #edeff5;
  background: #f5f6fa;
  color: #1f2430;
  font-size: 28rpx;
  line-height: 1.6;
}

view,
text,
input,
textarea,
button {
  box-sizing: border-box;
}

/* ============ 通用卡片 ============ */
.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx;
  margin: 0 24rpx 24rpx;
  box-shadow: 0 4rpx 24rpx rgba(31, 41, 55, 0.04);
}

/* ============ 按钮 ============ */
.btn {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 88rpx;
  border-radius: 44rpx;
  font-size: 30rpx;
  font-weight: 600;
  border: none;
  line-height: 1;
}
.btn::after {
  border: none;
}
.btn-primary {
  background: linear-gradient(135deg, #4f6bff, #3b5bfe);
  color: #ffffff;
}
.btn-primary[disabled] {
  opacity: 0.6;
  color: #ffffff;
}
.btn-outline {
  background: #ffffff;
  color: #3b5bfe;
  border: 2rpx solid #dbe2ff;
}
.btn-ghost {
  background: #f0f3ff;
  color: #3b5bfe;
}

/* ============ 标签 ============ */
.tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  line-height: 1.5;
  font-weight: 500;
}
.tag-blue { background: #eef2ff; color: #3b5bfe; }
.tag-green { background: #e9f9ef; color: #16a34a; }
.tag-amber { background: #fff4e0; color: #d97706; }
.tag-red { background: #feecec; color: #dc2626; }
.tag-violet { background: #f1ecff; color: #7c3aed; }
.tag-gray { background: #f0f2f6; color: #6b7280; }

/* ============ 文本工具 ============ */
.muted { color: #9aa0b5; }
.sub { color: #6b7280; }
.ellipsis {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.row {
  display: flex;
  align-items: center;
}
.between {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

/* ============ 空状态 ============ */
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 120rpx 0;
  color: #9aa0b5;
}
.empty .icon {
  font-size: 88rpx;
  margin-bottom: 24rpx;
}
.empty .text {
  font-size: 26rpx;
}
</style>
