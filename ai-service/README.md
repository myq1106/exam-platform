# AI 智能组卷与推荐服务（FastAPI 骨架）

独立于 Java 主服务的 Python 服务，提供个性化习题推荐与智能组卷能力，作为「AI 智能组卷 + 个性化习题推荐」规划项的落地骨架。

## 运行

```bash
pip install -r requirements.txt
uvicorn main:app --reload --port 8001
```

接口文档：http://localhost:8001/docs

## 接口

- `GET /health` — 健康检查
- `POST /recommend` — 根据薄弱知识点推荐客观题
- `POST /generate-paper` — 按题型数量随机抽题，返回组卷计划

## 说明

- 服务为无状态设计，接口直接接收候选题目列表（由 Java 侧或前端从题库查询后传入），便于独立演示。
- 生产环境可将此服务接入真实题库与推荐模型，并由 Java 主服务通过 HTTP 调用（或通过消息队列解耦）。
