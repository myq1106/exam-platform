"""智能组卷与个性化推荐服务（FastAPI）。

说明
----
本服务与 Java 主服务解耦，通过 HTTP 提供三个核心能力：

1. 个性化习题推荐（POST /recommend）：针对学生薄弱知识点，从候选题中智能选题，
   薄弱点覆盖不足时由大模型生成新题补足。
2. 智能组卷（POST /generate-paper）：按题型数量从候选题目中智能选题（尽量覆盖知识点、
   难度分布合理），某题型题库不足时由大模型生成新题补足。
3. 生成新题（POST /generate-questions）：题库不足时按题型/知识点/难度批量生成新题，
   供 Java 侧落库后补足组卷缺口。

默认接入 DeepSeek（OpenAI 兼容协议），可通过环境变量切换为任意 OpenAI 兼容服务：

    DEEPSEEK_API_KEY   必填，缺失时自动降级为本地启发式算法
    DEEPSEEK_BASE_URL  默认 https://api.deepseek.com
    DEEPSEEK_MODEL     默认 deepseek-chat

启动：
    pip install -r requirements.txt
    # 在 ai-service/.env 中填写 DEEPSEEK_API_KEY 后启动，无需每次设置环境变量
    uvicorn main:app --reload --port 8003
"""

from __future__ import annotations

import json
import logging
import os
import random
from pathlib import Path
from typing import List, Optional

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s %(message)s")
logger = logging.getLogger("ai-service")


def _load_env_file() -> None:
    """加载 ai-service/.env，避免每次启动都手动设置环境变量。

    已存在的系统环境变量优先，不会被 .env 覆盖。
    """
    env_path = Path(__file__).with_name(".env")
    if not env_path.exists():
        return
    for raw in env_path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        key = key.strip()
        value = value.strip().strip('"').strip("'")
        if key and key not in os.environ:
            os.environ[key] = value


_load_env_file()

# ============ 大模型配置（OpenAI 兼容） ============
DEEPSEEK_API_KEY = os.getenv("DEEPSEEK_API_KEY", "")
DEEPSEEK_BASE_URL = os.getenv("DEEPSEEK_BASE_URL", "https://api.deepseek.com")
DEEPSEEK_MODEL = os.getenv("DEEPSEEK_MODEL", "deepseek-chat")

app = FastAPI(title="智能组卷与推荐服务", version="2.0.0")


# ============ 数据模型 ============

class Question(BaseModel):
    """候选题目（与 Java 侧 Question 结构对齐的简化视图）。"""

    id: int
    question_type: int = Field(description="1 单选 2 多选 3 简答")
    difficulty: int = Field(ge=1, le=5)
    knowledge_id: Optional[int] = None
    knowledge_name: Optional[str] = None
    title: Optional[str] = None
    score: float = 0


class GeneratedQuestion(BaseModel):
    """大模型生成的新题目（由 Java 侧落库后进入题库）。"""

    question_type: int = Field(description="1 单选 2 多选 3 简答")
    difficulty: int = Field(ge=1, le=5)
    knowledge_id: Optional[int] = None
    knowledge_name: Optional[str] = None
    title: str
    options: Optional[str] = Field(
        default=None,
        description='选项 JSON，客观题使用：[{"key":"A","text":"..."}]',
    )
    standard_answer: str = Field(
        description='参考答案：单选"A"，多选[\"A\",\"C\"]（JSON 数组字符串），简答为参考解析',
    )
    analysis: Optional[str] = None
    score: float = 0


class RecommendReq(BaseModel):
    questions: List[Question]
    weak_knowledge_ids: List[int] = Field(default_factory=list, description="薄弱知识点 id")
    count: int = Field(default=5, ge=1, le=50)


class RecommendResp(BaseModel):
    selected_ids: List[int] = Field(default_factory=list)
    generated: List[GeneratedQuestion] = Field(default_factory=list)


class PaperPlanReq(BaseModel):
    questions: List[Question]
    single_count: int = 0
    multiple_count: int = 0
    subjective_count: int = 0


class PaperPlanItem(BaseModel):
    question_id: Optional[int] = None
    question_type: int
    score: float


class GeneratePaperResp(BaseModel):
    plan: List[PaperPlanItem] = Field(default_factory=list)
    generated: List[GeneratedQuestion] = Field(default_factory=list)


class GenerateQuestionsReq(BaseModel):
    """题库不足时，按题型/知识点/难度批量生成新题。"""

    question_type: int = Field(ge=1, le=3, description="1 单选 2 多选 3 简答")
    count: int = Field(ge=1, le=20, description="需要生成的题目数量")
    knowledge_id: Optional[int] = None
    knowledge_name: Optional[str] = None
    difficulty: Optional[int] = Field(default=None, ge=1, le=5)


class GenerateQuestionsResp(BaseModel):
    generated: List[GeneratedQuestion] = Field(default_factory=list)


class SubjectiveGradeItem(BaseModel):
    """待评分的主观题作答。"""

    title: str
    standard_answer: str = ""
    student_answer: str = ""
    full_score: float = 0


class SubjectiveGradeReq(BaseModel):
    items: List[SubjectiveGradeItem]


class SubjectiveGradeResult(BaseModel):
    score: float = 0
    comment: str = ""


class SubjectiveGradeResp(BaseModel):
    results: List[SubjectiveGradeResult] = Field(default_factory=list)


class KnowledgeMasteryItem(BaseModel):
    name: str
    mastery_rate: float = 0


class LearningReportReq(BaseModel):
    student_name: str = ""
    avg_score: float = 0
    pass_rate: float = 0
    attempt_count: int = 0
    knowledge_mastery: List[KnowledgeMasteryItem] = Field(default_factory=list)


class LearningReportResp(BaseModel):
    report: str = ""


# ============ 大模型调用 ============

def llm_enabled() -> bool:
    return bool(DEEPSEEK_API_KEY)


def complete_json(system: str, user: str) -> dict:
    """调用 DeepSeek（OpenAI 兼容）并解析为 JSON dict，失败抛出异常。"""
    from openai import OpenAI  # 延迟导入，未安装时走启发式降级

    client = OpenAI(api_key=DEEPSEEK_API_KEY, base_url=DEEPSEEK_BASE_URL, timeout=60)
    resp = client.chat.completions.create(
        model=DEEPSEEK_MODEL,
        messages=[
            {"role": "system", "content": system},
            {"role": "user", "content": user},
        ],
        response_format={"type": "json_object"},
        temperature=0.3,
        max_tokens=4096,
    )
    content = (resp.choices[0].message.content or "").strip()
    # 兼容模型偶尔包裹的 markdown 代码块
    if content.startswith("```"):
        content = content.strip("`")
        if content.startswith("json"):
            content = content[4:]
    return json.loads(content)


def _candidates_brief(questions: List[Question]) -> str:
    items = [
        {
            "id": q.id,
            "type": q.question_type,
            "difficulty": q.difficulty,
            "knowledge_id": q.knowledge_id,
            "knowledge_name": q.knowledge_name,
            "title": q.title,
            "score": q.score,
        }
        for q in questions
    ]
    return json.dumps(items, ensure_ascii=False)


# ============ 个性化推荐 ============

RECOMMEND_SYSTEM = (
    "你是一名在线教育命题专家。请根据学生的薄弱知识点，从候选题目中挑选最合适的练习题。\n"
    "要求：\n"
    "1. 优先覆盖薄弱知识点，并兼顾难度适中（难度接近 3）。\n"
    "2. 只挑选客观题（type=1 单选、type=2 多选），数量为要求值。\n"
    "3. 若薄弱知识点对应的候选题目不足，可为这些薄弱知识点生成新题补足缺口。\n"
    "4. 生成新题格式规范：单选的 standard_answer 为选项字母（如 \"A\"）；多选的 standard_answer "
    "为 JSON 数组字符串（如 \"[\\\"A\\\",\\\"C\\\"]\"）；options 为 [{\"key\":\"A\",\"text\":\"...\"}] 的 JSON 字符串。\n"
    "5. 只输出 JSON，不要输出任何多余文字。"
)


def _recommend_heuristic(req: RecommendReq) -> RecommendResp:
    weak = set(req.weak_knowledge_ids)

    def key(q: Question) -> tuple:
        return (-(1 if q.knowledge_id in weak else 0), abs(q.difficulty - 3))

    pool = [q for q in req.questions if q.question_type in (1, 2)]
    pool.sort(key=key)
    return RecommendResp(selected_ids=[q.id for q in pool[: req.count]], generated=[])


def _recommend_llm(req: RecommendReq) -> RecommendResp:
    user = (
        f"候选题目列表：{_candidates_brief(req.questions)}\n\n"
        f"学生薄弱知识点 id：{req.weak_knowledge_ids}\n"
        f"需要推荐的题目数量：{req.count}\n\n"
        '请输出 JSON，格式：{"selected_ids": [题目id,...], "generated": ['
        '{"question_type":1,"difficulty":3,"knowledge_id":1,"title":"题干",'
        '"options":"[{\\"key\\":\\"A\\",\\"text\\":\\"选项A\\"}]","standard_answer":"A",'
        '"analysis":"解析","score":5}, ...]}'
    )
    data = complete_json(RECOMMEND_SYSTEM, user)

    id_set = {q.id for q in req.questions}
    selected: List[int] = []
    for sid in data.get("selected_ids", []):
        sid = int(sid) if str(sid).lstrip("-").isdigit() else None
        if sid in id_set and sid not in selected:
            selected.append(sid)
    selected = selected[: req.count]

    generated = [_parse_generated(g) for g in data.get("generated", []) if _parse_generated(g)]
    return RecommendResp(selected_ids=selected, generated=generated)


def _parse_generated(g: dict) -> Optional[GeneratedQuestion]:
    try:
        q_type = int(g.get("question_type", 1))
        title = str(g.get("title", "")).strip()
        answer = g.get("standard_answer", "")
        if not title or not answer or q_type not in (1, 2, 3):
            return None
        options = g.get("options")
        # 客观题必须有选项；简答题 options 置空
        if q_type in (1, 2) and (not options or options == "null"):
            return None
        if q_type == 3:
            options = None
        return GeneratedQuestion(
            question_type=q_type,
            difficulty=max(1, min(5, int(g.get("difficulty", 3)))),
            knowledge_id=g.get("knowledge_id"),
            knowledge_name=g.get("knowledge_name"),
            title=title,
            options=options,
            standard_answer=str(answer),
            analysis=g.get("analysis"),
            score=float(g.get("score", 0) or 0),
        )
    except (TypeError, ValueError, AttributeError):
        return None


# ============ 智能组卷 ============

PAPER_SYSTEM = (
    "你是一名在线教育命题专家。请根据给定的候选题目与抽题要求，生成一份试卷的组卷方案。\n"
    "要求：\n"
    "1. 从候选题目中选取指定数量题目，尽量覆盖不同知识点、难度分布合理（避免都选同一知识点或同一难度）。\n"
    "2. 若某题型的候选题目数量不足，必须为该题型生成新题补足缺口。\n"
    "3. 生成的新题格式规范：单选的 standard_answer 为选项字母（如 \"A\"）；多选的 standard_answer "
    "为 JSON 数组字符串（如 \"[\\\"A\\\",\\\"C\\\"]\"）；options 为 [{\"key\":\"A\",\"text\":\"...\"}] 的 JSON 字符串；"
    "简答的 standard_answer 为参考解析文本、options 为 null。\n"
    "4. 只输出 JSON，不要输出任何多余文字。"
)


def _group_by_type(questions: List[Question]) -> dict:
    grouped: dict = {}
    for q in questions:
        grouped.setdefault(q.question_type, []).append(q)
    return grouped


def _generate_paper_heuristic(req: PaperPlanReq) -> GeneratePaperResp:
    counts = {1: req.single_count, 2: req.multiple_count, 3: req.subjective_count}
    by_type = _group_by_type(req.questions)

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
    return GeneratePaperResp(plan=plan, generated=[])


def _generate_paper_llm(req: PaperPlanReq) -> GeneratePaperResp:
    counts = {1: req.single_count, 2: req.multiple_count, 3: req.subjective_count}
    by_type = _group_by_type(req.questions)

    user = (
        f"候选题目列表：{_candidates_brief(req.questions)}\n\n"
        f"抽题要求：单选题 {req.single_count} 道、多选题 {req.multiple_count} 道、简答题 {req.subjective_count} 道。\n\n"
        '请输出 JSON，格式：{"plan": [{"question_id": 题目id, "question_type": 1, "score": 5}, ...], '
        '"generated": [{"question_type":3,"difficulty":3,"knowledge_id":1,"title":"题干",'
        '"options":null,"standard_answer":"参考解析","analysis":"解析","score":15}, ...]}\n'
        "说明：plan 中只能引用候选题目里存在的 id；generated 仅在候选不足时输出，且数量必须等于缺口。"
    )
    data = complete_json(PAPER_SYSTEM, user)

    id_to_q = {q.id: q for q in req.questions}
    plan: List[PaperPlanItem] = []
    seen: set = set()
    for item in data.get("plan", []):
        qid = item.get("question_id")
        if qid is None or qid not in id_to_q or qid in seen:
            continue
        seen.add(qid)
        q = id_to_q[qid]
        plan.append(PaperPlanItem(question_id=qid, question_type=q.question_type, score=float(q.score)))

    generated = [_parse_generated(g) for g in data.get("generated", []) if _parse_generated(g)]

    # 校验数量：选中 + 生成必须精确满足各题型要求，否则回退启发式（保证正确性）
    def _count_by_type(items, type_getter):
        result = {1: 0, 2: 0, 3: 0}
        for it in items:
            t = type_getter(it)
            if t in result:
                result[t] += 1
        return result

    selected_by_type = _count_by_type(plan, lambda it: it.question_type)
    generated_by_type = _count_by_type(generated, lambda it: it.question_type)
    for t in (1, 2, 3):
        if selected_by_type[t] + generated_by_type[t] != counts[t]:
            raise ValueError(f"题型 {t} 数量不满足要求（期望 {counts[t]}）")

    plan.sort(key=lambda item: item.question_type)
    return GeneratePaperResp(plan=plan, generated=generated)


# ============ 生成新题（题库不足时补足缺口） ============

GENERATE_SYSTEM = (
    "你是一名在线教育命题专家，请按指定要求生成原创题目。\n"
    "要求：\n"
    "1. 严格按指定题型与数量生成：type=1 单选、type=2 多选、type=3 简答。\n"
    "2. 题目必须紧扣给定知识点，题干完整、答案唯一且正确，难度与要求一致。\n"
    "3. options 为 [{\"key\":\"A\",\"text\":\"...\"}] 的 JSON 字符串；简答题 options 为 null。\n"
    "4. 单选 standard_answer 为选项字母（如 \"A\"）；多选为 JSON 数组字符串（如 \"[\\\"A\\\",\\\"C\\\"]\"）；"
    "简答为参考答案文本。\n"
    "5. 每道题给出 score：单选 5、多选 10、简答 15。\n"
    "6. 只输出 JSON：{\"generated\":[{...}]}，不要输出任何多余文字。"
)


@app.post("/generate-questions", response_model=GenerateQuestionsResp)
def generate_questions(req: GenerateQuestionsReq) -> GenerateQuestionsResp:
    """按题型/知识点/难度生成新题，用于题库题目不足时补足组卷缺口。"""
    if not llm_enabled():
        raise HTTPException(
            status_code=503,
            detail="AI 大模型未启用：请在启动 ai-service 前设置环境变量 DEEPSEEK_API_KEY",
        )

    type_names = {1: "单选题", 2: "多选题", 3: "简答题"}
    knowledge = req.knowledge_name or (
        f"知识点 id {req.knowledge_id}" if req.knowledge_id is not None else "通用知识点"
    )
    difficulty = req.difficulty or 3
    user = (
        f"请生成 {req.count} 道{type_names[req.question_type]}，知识点：{knowledge}，难度：{difficulty}（1~5）。\n"
        "输出 JSON，格式：{\"generated\": [{\"question_type\": %d, \"difficulty\": %d, "
        "\"knowledge_id\": %s, \"knowledge_name\": \"%s\", \"title\": \"题干\", "
        "\"options\": \"[{\\\"key\\\":\\\"A\\\",\\\"text\\\":\\\"选项A\\\"}]\", "
        "\"standard_answer\": \"A\", \"analysis\": \"解析\", \"score\": 5}]}"
        % (
            req.question_type,
            difficulty,
            req.knowledge_id if req.knowledge_id is not None else "null",
            knowledge,
        )
    )

    try:
        data = complete_json(GENERATE_SYSTEM, user)
    except Exception as e:  # noqa: BLE001
        logger.warning("LLM 生成题目失败：%s", e)
        raise HTTPException(status_code=502, detail=f"AI 生成题目失败：{e}") from e

    generated: List[GeneratedQuestion] = []
    for item in data.get("generated", []):
        parsed = _parse_generated(item)
        if parsed is None:
            continue
        # 以请求条件为准，避免模型返回的题型/知识点/难度漂移
        parsed.question_type = req.question_type
        parsed.difficulty = req.difficulty or parsed.difficulty or 3
        if req.knowledge_id is not None:
            parsed.knowledge_id = req.knowledge_id
        if req.knowledge_name:
            parsed.knowledge_name = req.knowledge_name
        generated.append(parsed)
        if len(generated) >= req.count:
            break
    return GenerateQuestionsResp(generated=generated)


# ============ 接口 ============

@app.get("/health")
def health() -> dict:
    return {"status": "ok", "llm_enabled": llm_enabled(), "model": DEEPSEEK_MODEL}


@app.post("/recommend", response_model=RecommendResp)
def recommend(req: RecommendReq) -> RecommendResp:
    if llm_enabled():
        try:
            return _recommend_llm(req)
        except Exception as e:  # noqa: BLE001
            logger.warning("LLM 推荐失败，降级为本地算法：%s", e)
    return _recommend_heuristic(req)


@app.post("/generate-paper", response_model=GeneratePaperResp)
def generate_paper(req: PaperPlanReq) -> GeneratePaperResp:
    if sum((req.single_count, req.multiple_count, req.subjective_count)) <= 0:
        raise HTTPException(status_code=400, detail="请至少指定一种题型的抽题数量")
    if llm_enabled():
        try:
            return _generate_paper_llm(req)
        except Exception as e:  # noqa: BLE001
            logger.warning("LLM 组卷失败，降级为本地算法：%s", e)
    return _generate_paper_heuristic(req)


# ============ 主观题智能评分 ============

GRADE_SYSTEM = (
    "你是一名严谨的阅卷教师。请根据参考答案，对学生的主观题作答逐题评分。\n"
    "要求：\n"
    "1. 每题得分必须是 0 到该题满分之间的整数或一位小数（如 0、3、7.5）。\n"
    "2. 评分要客观：完全正确得满分，答出要点但表述不完整酌情扣分，答非所问或空白得 0 分。\n"
    "3. 每题给出一句简短中文评语（20 字以内），指出优点或不足。\n"
    "4. 结果顺序必须与输入题目顺序一一对应。\n"
    '5. 只输出 JSON：{"results":[{"score":得分,"comment":"评语"}, ...]}，不要输出任何多余文字。'
)


@app.post("/grade-subjective", response_model=SubjectiveGradeResp)
def grade_subjective(req: SubjectiveGradeReq) -> SubjectiveGradeResp:
    """对主观题作答批量智能评分，返回建议得分与评语。"""
    if not req.items:
        raise HTTPException(status_code=400, detail="待评分列表不能为空")
    if not llm_enabled():
        raise HTTPException(
            status_code=503,
            detail="AI 大模型未启用：请在启动 ai-service 前设置环境变量 DEEPSEEK_API_KEY",
        )

    brief = [
        {
            "index": i,
            "title": it.title,
            "standard_answer": it.standard_answer,
            "student_answer": it.student_answer,
            "full_score": it.full_score,
        }
        for i, it in enumerate(req.items)
    ]
    user = (
        "待评分主观题列表（按 index 排序）：\n"
        + json.dumps(brief, ensure_ascii=False)
        + '\n\n请逐题评分，输出 JSON：{"results":[{"score":得分,"comment":"评语"}, ...]}，'
        "results 数量必须与题目数量一致且顺序一致。"
    )

    try:
        data = complete_json(GRADE_SYSTEM, user)
    except Exception as e:  # noqa: BLE001
        logger.warning("LLM 主观题评分失败：%s", e)
        raise HTTPException(status_code=502, detail=f"AI 评分失败：{e}") from e

    raw_results = data.get("results", []) if isinstance(data.get("results"), list) else []
    results: List[SubjectiveGradeResult] = []
    for i, item in enumerate(req.items):
        raw = raw_results[i] if i < len(raw_results) and isinstance(raw_results[i], dict) else {}
        try:
            score = float(raw.get("score", 0))
        except (TypeError, ValueError):
            score = 0.0
        score = max(0.0, min(score, max(item.full_score, 0.0)))
        comment = str(raw.get("comment", "")).strip()
        results.append(SubjectiveGradeResult(score=score, comment=comment))
    return SubjectiveGradeResp(results=results)


# ============ 学情诊断报告 ============

REPORT_SYSTEM = (
    "你是一名在线教育学习分析师。请根据学生的学情数据，生成一份个性化学习诊断报告。\n"
    "要求：\n"
    "1. 语言亲切、鼓励为主，用中文，篇幅 150~300 字。\n"
    "2. 先总体评价，再指出 1~3 个最薄弱的知识点并给出针对性学习建议。\n"
    "3. 只输出 JSON：{\"report\": \"报告正文\"}，报告正文中不要出现 JSON 或 markdown。"
)


@app.post("/learning-report", response_model=LearningReportResp)
def learning_report(req: LearningReportReq) -> LearningReportResp:
    """根据学情数据生成自然语言学习诊断报告。"""
    if not llm_enabled():
        raise HTTPException(
            status_code=503,
            detail="AI 大模型未启用：请在启动 ai-service 前设置环境变量 DEEPSEEK_API_KEY",
        )
    mastery = [{"name": m.name, "mastery_rate": round(m.mastery_rate, 1)} for m in req.knowledge_mastery]
    user = (
        f"学生：{req.student_name or '匿名学生'}\n"
        f"平均分：{req.avg_score}\n"
        f"及格率：{req.pass_rate}%\n"
        f"已作答次数：{req.attempt_count}\n"
        f"知识点掌握度（%）：{json.dumps(mastery, ensure_ascii=False)}\n"
        '请输出 JSON：{"report":"报告正文"}'
    )
    try:
        data = complete_json(REPORT_SYSTEM, user)
    except Exception as e:  # noqa: BLE001
        logger.warning("LLM 学情报告生成失败：%s", e)
        raise HTTPException(status_code=502, detail=f"AI 生成报告失败：{e}") from e
    report = str(data.get("report", "")).strip()
    if not report:
        raise HTTPException(status_code=502, detail="AI 未能生成报告")
    return LearningReportResp(report=report)


# ============ 全局 AI 助手 ============

class ChatMessage(BaseModel):
    role: str
    content: str = Field(min_length=1, max_length=2000)


class ChatReq(BaseModel):
    messages: List[ChatMessage]
    role: str = "STUDENT"
    user_name: str = Field(default="", max_length=50)


class ChatResp(BaseModel):
    reply: str


CHAT_ROLE_PROMPTS = {
    "ADMIN": "你主要服务管理员，熟悉用户管理、角色权限、题目审核、操作日志和平台运行数据。",
    "TEACHER": "你主要服务教师，熟悉课程与课时、知识点、题库、手动/智能组卷、多班级发布、阅卷和学情分析。",
    "STUDENT": "你主要服务学生，熟悉课程学习、每日一练、章节练习、智能推荐、在线考试、错题本、学情报告和成长中心。",
}


def complete_chat(system: str, messages: List[dict]) -> str:
    """调用大模型进行普通多轮对话，返回文本而非强制 JSON。"""
    from openai import OpenAI

    client = OpenAI(api_key=DEEPSEEK_API_KEY, base_url=DEEPSEEK_BASE_URL, timeout=45)
    resp = client.chat.completions.create(
        model=DEEPSEEK_MODEL,
        messages=[{"role": "system", "content": system}, *messages],
        temperature=0.5,
        max_tokens=1200,
    )
    return (resp.choices[0].message.content or "").strip()


@app.post("/chat", response_model=ChatResp)
def chat(req: ChatReq) -> ChatResp:
    """面向平台三角色的多轮 AI 助手，不读取或修改业务数据。"""
    if not llm_enabled():
        raise HTTPException(status_code=503, detail="AI 助手未启用，请配置 DEEPSEEK_API_KEY")
    if not req.messages:
        raise HTTPException(status_code=400, detail="消息不能为空")

    messages: List[dict] = []
    for item in req.messages[-12:]:
        content = item.content.strip()
        if item.role not in ("user", "assistant") or not content:
            raise HTTPException(status_code=400, detail="消息角色或内容不合法")
        messages.append({"role": item.role, "content": content})
    if messages[-1]["role"] != "user":
        raise HTTPException(status_code=400, detail="最后一条消息必须是用户提问")

    role = req.role if req.role in CHAT_ROLE_PROMPTS else "STUDENT"
    system = (
        "你是智学评测平台内置的 AI 助手。"
        + CHAT_ROLE_PROMPTS[role]
        + "请用简洁、友好的中文回答。平台操作问题优先给出清晰步骤；学习与教学问题给出可执行建议。"
        "你不能访问实时业务数据，不得编造用户成绩、题目或班级信息，也不要声称已经执行了业务操作。"
        + (f"当前用户称呼：{req.user_name.strip()}。" if req.user_name.strip() else "")
    )
    try:
        reply = complete_chat(system, messages)
    except Exception as e:  # noqa: BLE001
        logger.warning("AI 助手对话失败：%s", e)
        raise HTTPException(status_code=502, detail="AI 助手暂时不可用，请稍后重试") from e
    if not reply:
        raise HTTPException(status_code=502, detail="AI 助手暂时没有生成回答，请换个问法重试")
    return ChatResp(reply=reply)
