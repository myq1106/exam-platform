# AI 智能组卷与推荐服务（FastAPI + DeepSeek）

独立于 Java 主服务的 Python 服务，为「教师端智能组卷」与「学生端智能推荐」提供能力：从题库中**智能选题**，题库不足时由大模型**生成新题补足**。默认接入 DeepSeek（OpenAI 兼容协议）。

## 运行

```bash
pip install -r requirements.txt
uvicorn main:app --reload --port 8003
```

> 端口固定为 8003：本机 8001 被 C-Lodop 打印服务占用，使用 8001 会导致 Java 后端拿到 HTML 而非 JSON。

接口文档：http://localhost:8003/docs

### 配置 DeepSeek 密钥

密钥只在本机环境变量中配置，不写入代码或数据库：

```powershell
# PowerShell（当前窗口有效）
$env:DEEPSEEK_API_KEY="sk-你的密钥"
$env:DEEPSEEK_BASE_URL="https://api.deepseek.com"
$env:DEEPSEEK_MODEL="deepseek-chat"
cd d:\idea-code\exam-platform\ai-service
python -m uvicorn main:app --host 127.0.0.1 --port 8003
```

配置成功后调用 `GET http://127.0.0.1:8003/health`，返回 `llm_enabled: true` 即表示已接入大模型。

## 环境变量

| 变量 | 必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `DEEPSEEK_API_KEY` | 否 | 空 | DeepSeek 密钥；缺失时自动降级为本地启发式算法 |
| `DEEPSEEK_BASE_URL` | 否 | `https://api.deepseek.com` | OpenAI 兼容服务地址 |
| `DEEPSEEK_MODEL` | 否 | `deepseek-chat` | 模型名 |

> 任意 OpenAI 兼容服务（通义千问 DashScope、Kimi、本地 Ollama 等）只需替换 `DEEPSEEK_BASE_URL` / `DEEPSEEK_MODEL` 即可。

## 接口

- `GET /health` — 健康检查（含 `llm_enabled` 状态）
- `POST /recommend` — 针对薄弱知识点推荐客观题，返回 `{ selected_ids, generated }`
- `POST /generate-paper` — 按题型数量组卷，返回 `{ plan, generated }`
- `POST /generate-questions` — 题库不足时按题型/知识点/难度生成新题，返回 `{ generated }`（需配置 `DEEPSEEK_API_KEY`，否则返回 503）

### 请求 / 响应示例

`POST /recommend`：

```json
{
  "questions": [
    { "id": 1, "question_type": 1, "difficulty": 2, "knowledge_id": 1, "knowledge_name": "Java 基础", "title": "Java 中声明常量的关键字是？", "score": 5 }
  ],
  "weak_knowledge_ids": [1],
  "count": 5
}
```

```json
{
  "selected_ids": [1],
  "generated": [
    {
      "question_type": 1,
      "difficulty": 3,
      "knowledge_id": 1,
      "knowledge_name": "Java 基础",
      "title": "……",
      "options": "[{\"key\":\"A\",\"text\":\"……\"}]",
      "standard_answer": "A",
      "analysis": "……",
      "score": 5
    }
  ]
}
```

`POST /generate-paper`：

```json
{
  "questions": [ "……候选题目……" ],
  "single_count": 3,
  "multiple_count": 2,
  "subjective_count": 1
}
```

```json
{
  "plan": [
    { "question_id": 1, "question_type": 1, "score": 5 }
  ],
  "generated": [
    {
      "question_type": 3,
      "difficulty": 2,
      "knowledge_id": 1,
      "knowledge_name": "Java 基础",
      "title": "……",
      "options": null,
      "standard_answer": "参考解析……",
      "analysis": "……",
      "score": 15
    }
  ]
}
```

## 说明

- 服务保持无状态设计：接口接收候选题目列表（由 Java 主服务从题库查询后传入），生成的题目由 Java 侧落库（`review_status=0` 待审核）。
- 大模型不可用（无 Key / 调用失败 / 返回格式非法）时自动降级为本地启发式算法，不影响主流程。
- 生成的客观题格式与题库一致：`options` 为 `[{"key":"A","text":"..."}]` JSON 字符串；单选 `standard_answer` 为 `"A"`、多选为 `["A","C"]` JSON 数组字符串、简答为参考解析文本。
