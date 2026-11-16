"""智能组卷与个性化推荐服务（独立 FastAPI 服务骨架）。

说明
----
本服务与 Java 主服务解耦，通过 HTTP 提供两个核心能力：

1. 个性化习题推荐（/recommend）：根据学生薄弱知识点与掌握度，从候选题目中推荐。
2. 智能组卷计划（/generate-paper）：按题型数量从候选题目中随机抽题，返回组卷计划。

为便于独立运行与演示，接口接收候选题目列表作为入参（由 Java 侧或前端从题库查询后传入），
不直接访问数据库。生产环境可将此服务接入真实题库与推荐模型。

启动：pip install -r requirements.txt && uvicorn main:app --reload
"""

from __future__ import annotations

import random
from typing import List, Optional

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

app = FastAPI(title="智能组卷与推荐服务", version="1.0.0")


class Question(BaseModel):
    """候选题目（与 Java 侧 Question 结构对齐的简化视图）。"""

    id: int
    question_type: int = Field(description="1 单选 2 多选 3 简答")
    difficulty: int = Field(ge=1, le=5)
    knowledge_id: Optional[int] = None
    score: float = 0


class RecommendReq(BaseModel):
    questions: List[Question]
    weak_knowledge_ids: List[int] = Field(default_factory=list, description="薄弱知识点 id")
    count: int = Field(default=5, ge=1)


class PaperPlanReq(BaseModel):
    questions: List[Question]
    single_count: int = 0
    multiple_count: int = 0
    subjective_count: int = 0


class PaperPlanItem(BaseModel):
    question_id: int
    question_type: int
    score: float


@app.get("/health")
def health() -> dict:
    return {"status": "ok"}


@app.post("/recommend")
def recommend(req: RecommendReq) -> List[int]:
    """按薄弱知识点优先、难度适中，推荐 count 道客观题。"""
    weak = set(req.weak_knowledge_ids)

    def score(q: Question) -> tuple:
        # 薄弱知识点优先；其次难度接近 3（中等）
        weak_hit = 1 if q.knowledge_id in weak else 0
        return (-weak_hit, abs(q.difficulty - 3))

    pool = [q for q in req.questions if q.question_type in (1, 2)]
    pool.sort(key=score)
    return [q.id for q in pool[: req.count]]


@app.post("/generate-paper")
def generate_paper(req: PaperPlanReq) -> List[PaperPlanItem]:
    """按题型数量随机抽题，返回组卷计划（按题型升序）。"""
    counts = {1: req.single_count, 2: req.multiple_count, 3: req.subjective_count}
    if sum(counts.values()) <= 0:
        raise HTTPException(status_code=400, detail="请至少指定一种题型的抽题数量")

    by_type: dict[int, List[Question]] = {}
    for q in req.questions:
        by_type.setdefault(q.question_type, []).append(q)

    plan: List[PaperPlanItem] = []
    for q_type in sorted(counts):
        need = counts[q_type]
        if need <= 0:
            continue
        candidates = by_type.get(q_type, [])
        if len(candidates) < need:
            raise HTTPException(
                status_code=400,
                detail=f"题型 {q_type} 题目不足：需要 {need}，实际 {len(candidates)}",
            )
        chosen = random.sample(candidates, need)
        plan.extend(
            PaperPlanItem(question_id=q.id, question_type=q.question_type, score=q.score)
            for q in chosen
        )

    plan.sort(key=lambda item: item.question_type)
    return plan
