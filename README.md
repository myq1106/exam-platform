# 智学评测平台

> 面向 **管理员 / 教师 / 学生** 三角色的一体化在线教学与考试系统，
> 覆盖 **班级管理、题库维护、智能组卷、在线答题、主观题批阅、学情分析、课程学习、成长体系** 等完整教学场景，
> 后端接入 AI 服务（DeepSeek）实现个性化推荐与智能组卷，不可用时自动降级本地算法。

---

## 功能全景

### 🛡️ 管理员

- 用户管理（教师 / 学生账号增删改）
- 题目审核（教师新录题目进入待审核队列，管理员批量通过 / 驳回）
- 角色权限与菜单分配
- 操作日志审计（所有写操作自动落库，含操作人、IP、耗时、结果）
- 系统全局数据统计

### 👩‍🏫 教师

- **课程管理**：课程 CRUD、封面、描述，绑定一个或多个班级
- **知识点管理**：按课程组织树状知识点（支持父子层级）
- **课时管理**：每门课程多个课时，支持「视频播放 / 图文阅读」两种类型
- **课程资料**：PDF / Word / PPT / 图片上传、班级范围可见（学生只读）
- **题库管理**：单选 / 多选 / 判断 / 简答四种题型，按知识点、难度筛选，**Excel 批量导入导出**
- **智能组卷**：指定题型数量自动抽题，题库不足时 AI 自动生成新题补足
- **手动组卷**：手动选题、调分、设置开放时间
- **试卷发布**：支持一次发布到多个班级，发布后自动推送通知给学生
- **在线阅卷**：主观题逐题打分、写评语、一键 AI 批量智能评分
- **学情分析**：
  - 每份试卷：平均分、最高最低分、及格率、分数段分布、成绩排名
  - 每个班级：平均分、及格率、知识点掌握度
  - 每位学生：历史趋势、薄弱知识点、AI 学情诊断报告
- **作业中心**：作业发布、学生提交、教师批阅
- **答疑讨论**：在课程或试卷下发起话题、回复

### 🎓 学生

- **工作台**：学习快捷入口、近 7 天趋势、最新通知、待参加考试
- **课程学习**：课程列表 → 课时播放（自动记录观看时长 / 进度上报）→ 标记完成
- **知识点学习**：按章节展示掌握度，<60% 自动标记为薄弱，支持章节练习
- **我的练习**：每日一练、错题重练、章节练习、智能推荐、收藏、错题本
- **我的考试**：试卷预览、限时在线答题、客观题自动判分、主观题待批阅
- **我的成绩**：历次考试列表、答题明细（客观题对错 + 主观题得分与评语）
- **学情报告**：统计卡、7 / 14 / 30 天趋势图、知识点掌握度列表、薄弱知识点一键练习
- **智能推荐**：按薄弱知识点个性化推荐习题（可切换数量 / 换一批）
- **个人中心**：个人信息、学习统计、积分等级、我的班级
- **成长中心**：等级体系、每日签到、积分明细、排行榜、成就墙
- **答疑讨论**：浏览教师 / 同学话题、回复
- **作业中心**：提交作业、查看批阅结果
- **消息通知**：考试发布、成绩发布、作业提醒自动推送

### 🤖 AI 服务（独立微服务）

| 能力 | 接口 | 依赖大模型 | 降级策略 |
| :--- | :--- | :--- | :--- |
| 个性化习题推荐 | `POST /recommend` | 是 | 本地启发式（优先薄弱知识点、难度接近 3） |
| 智能组卷 | `POST /generate-paper` | 是 | 本地随机抽题（覆盖知识点、难度分布） |
| 题库不足时批量生成新题 | `POST /generate-questions` | 是 | 无（直接返回 503） |
| 主观题智能评分 | `POST /grade-subjective` | 是 | 无（教师手动批阅） |
| AI 学情诊断报告 | `POST /learning-report` | 是 | 无（返回提示文案） |
| 健康检查 | `GET /health` | 否 | - |

---

## 架构设计

```
               ┌───────────────────────────────┐
               │        浏览器（任意端口）      │
               │   admin-web  一体化前端        │
               │   (Vue3 + Element Plus)       │
               └───────────────┬───────────────┘
                               │  axios
                               ▼
               ┌───────────────────────────────┐
               │   Spring Boot 4 后端 :8080   │
               │   ┌───────────────────────┐  │
               │   │  Controller / Service │  │
               │   │  Security + JWT 拦截  │  │
               │   │  全局异常 / 日志拦截  │  │
               │   └───────────┬───────────┘  │
               │               │               │
               │   MyBatis-Plus 3.5            │
               └───────────────┼───────────────┘
                               │
                 ┌─────────────┼─────────────┐
                 ▼             ▼             ▼
          MySQL 8.0      Redis(可选)   ai-service :8003
          exam_platform  学情缓存      (Python FastAPI)
                                       DeepSeek API
```

### 目录结构

```
exam-platform/
├── admin-web/                 # 统一前端（管理员 / 教师 / 学生）
│   ├── src/
│   │   ├── api/index.js       # 前端接口封装（axios + request.js）
│   │   ├── router/index.js    # vue-router（meta.roles 路由守卫）
│   │   ├── stores/auth.js     # Pinia 用户状态
│   │   ├── layout/Layout.vue  # 动态侧边栏（按角色渲染菜单）
│   │   └── views/             # 30 个页面组件
│   ├── package.json
│   └── vite.config.js
│
├── ai-service/                # AI 微服务（FastAPI）
│   ├── main.py                # 6 个核心接口 + 降级逻辑
│   ├── requirements.txt
│   └── .env                   # DEEPSEEK_API_KEY（已 .gitignore）
│
├── h5-student/                # 旧 H5 学生端（已并入 admin-web，仅供历史参考）
│
├── src/main/java/com/exam/
│   ├── ExamPlatformApplication.java
│   ├── config/                # Spring Security / JWT / MP / 拦截器 / Knife4j
│   ├── controller/            # 18 个 REST Controller
│   ├── service/impl/          # 业务实现（含 4 处 Service 级业务编排）
│   ├── mapper/                # MyBatis-Plus Mapper 接口 + XML
│   ├── entity/                # 31 张表的实体类（@TableLogic / FieldFill）
│   ├── vo/                    # 40 个视图对象（面向前端）
│   ├── dto/req/               # 请求对象
│   ├── event/                 # 领域事件（交卷 / 批阅）
│   ├── ai/                    # AI 客户端封装（AiRecommendClient）
│   ├── excel/                 # 题库 Excel 导入导出
│   ├── exception/             # GlobalExceptionHandler
│   ├── util/                  # JWT / 客观题自动判分 / 本地智能抽题
│   └── cache/                 # Redis 缓存 + 默认空实现（NoOpStatisticsCache）
│
├── src/main/resources/
│   ├── application.properties.example
│   ├── logback-spring.xml
│   ├── mapper/QuestionMapper.xml
│   └── static/dashboard.html  # 独立学情看板（ECharts）
│
├── sql/
│   ├── schema.sql             # 完整建表 + 初始化数据（首选）
│   ├── upgrade_platform_v2.sql
│   ├── upgrade_auth_v3.sql
│   ├── upgrade_business_v4.sql
│   ├── upgrade_features.sql
│   ├── upgrade_growth_v6.sql
│   ├── upgrade_course_learning_v6.sql
│   ├── upgrade_class_business.sql
│   └── upgrade_ai_grading_v5.sql
│
├── pom.xml
├── README.md
└── .gitignore
```

### 三角色权限矩阵

| 功能 | 管理员 | 教师 | 学生 |
| :--- | :---: | :---: | :---: |
| 登录（账号密码 / 手机验证码 / 邮箱验证码 / 注册） | ✅ | ✅ | ✅ |
| 工作台（各自角色专属统计卡） | ✅ | ✅ | ✅ |
| 用户管理 | ✅ | — | — |
| 角色权限 | ✅ | — | — |
| 操作日志 | ✅ | — | — |
| 题库管理 / 知识点管理 | ✅ | ✅ | — |
| 题目审核 | ✅ | — | — |
| 试卷管理 / 智能组卷 | ✅ | ✅ | — |
| 班级管理 / 邀请码 | ✅ | ✅ | 只读 + 加入 |
| 课程 / 课时 / 资料管理 | ✅ | ✅ | 只读 |
| 阅卷批改 / 作业批阅 | ✅ | ✅ | — |
| 学情分析（班级 / 试卷维度） | ✅ | ✅ | — |
| 我的考试 / 在线答题 | — | — | ✅ |
| 我的练习 / 错题本 / 收藏 | — | — | ✅ |
| 知识点学习 / 智能推荐 | — | — | ✅ |
| 学情报告 / 成长中心 | — | — | ✅ |
| 答疑讨论 / 消息通知 | ✅ | ✅ | ✅ |
| 个人中心 | ✅ | ✅ | ✅ |

---

## 技术栈

### 后端

| 分类 | 技术 | 版本 |
| :--- | :--- | :--- |
| 基础框架 | Spring Boot + Spring WebMVC | 4.0.8 |
| 安全 | Spring Security + JJWT | 继承父 / 0.12.3 |
| ORM | MyBatis-Plus | 3.5.16 |
| 数据库驱动 | MySQL Connector/J | runtime |
| 缓存 | Spring Data Redis | 可选，默认关闭 |
| 工具库 | Hutool | 5.8.25 |
| Excel | Apache POI | 5.3.0 |
| 接口文档 | Knife4j (springdoc) | 5.7.6 |
| 参数校验 | Jakarta Validation | 内置 |
| 测试 | JUnit5 + Mockito | 内置 |
| JDK | Oracle JDK | 17+ |

### 前端（admin-web 统一入口）

| 技术 | 版本 |
| :--- | :--- |
| Vue | 3.4.38 |
| Element Plus | 2.8.1 |
| Vue Router | 4.4.3 |
| Pinia | 2.2.2 |
| Axios | 1.7.4 |
| ECharts | 5.5.1 |
| Vite | 5.4.2 |

### AI 微服务（ai-service）

| 技术 | 版本 |
| :--- | :--- |
| Python | 3.10+ |
| FastAPI | latest |
| Uvicorn | latest |
| OpenAI SDK | latest |

### 基础设施

- MySQL 8.0+（字符集 utf8mb4）
- Redis 6+（可选，`exam.redis.enabled=true` 开启学情缓存）

---

## 本地启动

### 前置条件

- **JDK 17+**（推荐 21）
- **MySQL 8.0+**，字符集 `utf8mb4`
- **Maven 3.8+**（或直接用项目自带的 `mvnw.cmd`）
- **Node.js 18+**
- （可选）**Python 3.10+**：运行 ai-service
- （可选）**Redis 6+**：开启学情统计缓存

### 1. 数据库初始化

```bash
# Windows PowerShell
mysql -u root -p1234 < sql/schema.sql
```

`schema.sql` 会自动：
- 创建 `exam_platform` 数据库（若不存在）
- 创建全部 **31 张表**（含课程-班级、试卷-班级、课时、学习进度、成长体系、答疑讨论等所有扩展表）
- 写入初始化数据（3 个用户、1 个班级、1 门课程、1 份试卷等）

> ⚠️ 已有旧库需要增量升级时，按时间顺序执行 `sql/upgrade_*.sql`；全新安装直接跑 `schema.sql`，无需再执行升级脚本。

### 2. 配置后端

复制示例配置并按需修改：

```bash
copy src\main\resources\application.properties.example src\main\resources\application.properties
```

关键配置项（完整说明见文件内注释）：

| 配置 | 默认值 | 说明 |
| :--- | :--- | :--- |
| `server.port` | 8080 | 后端端口 |
| `spring.datasource.*` | `pingce` | **必须改为 `exam_platform`** 并填写正确账号密码 |
| `jwt.secret` | 内置默认值 | 生产环境务必覆盖（≥32 字节） |
| `jwt.expiration` | 86400 | token 有效期（秒） |
| `exam.redis.enabled` | `false` | 开启前需保证 Redis 可用 |
| `exam.ai.enabled` | `true` | 关闭后跳过 AI 服务调用，所有接口降级本地算法 |
| `exam.ai.base-url` | `http://127.0.0.1:8003` | ai-service 地址 |

### 3. 启动后端

```bash
# Windows PowerShell（推荐，避免 cmd /c 差异）
.\mvnw.cmd spring-boot:run

# 或
mvn spring-boot:run
```

启动成功后：
- 后端 API：<http://localhost:8080>
- 接口文档（Knife4j）：<http://localhost:8080/doc.html>
- 学情看板（独立 ECharts 页面）：<http://localhost:8080/dashboard.html>

> 💡 **端口 8001 注意事项**：本机若安装 C-Lodop 打印服务会占用 8001 端口，**ai-service 已固定使用 8003**，请保持该端口不要冲突。

### 4. 启动 AI 微服务（可选但推荐）

```bash
cd ai-service
pip install -r requirements.txt
```

两种方式配置 `DEEPSEEK_API_KEY`：

```bash
# 方式一：ai-service/.env 文件（推荐，已加入 .gitignore，无需每次重启手动 set）
# ai-service/.env 内容：
#   DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxx
#   DEEPSEEK_BASE_URL=https://api.deepseek.com
#   DEEPSEEK_MODEL=deepseek-chat

# 方式二：系统环境变量
set DEEPSEEK_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxx
```

启动：

```bash
uvicorn main:app --reload --port 8003
```

启动成功后：
- AI 接口文档：<http://localhost:8003/docs>
- 健康检查：<http://localhost:8003/health>（返回 `llm_enabled: true/false`）

未配置 `DEEPSEEK_API_KEY` 时：
- 个性化推荐 / 智能组卷 **自动降级** 为本地启发式算法，不影响主流程
- 主观题智能评分 / AI 学情报告 直接返回业务提示，教师手动批阅

### 5. 启动前端（统一入口）

```bash
cd admin-web
npm install
npm run dev
```

启动成功后访问 <http://localhost:5173>，**管理员、教师、学生共用这一个入口**，登录后路由守卫根据角色动态渲染侧边栏菜单。

> 旧的 `h5-student/` 目录已停用（功能全部并入 admin-web），仅供历史代码参考，**不要再启动它**。

### 6. 可选：启用 Redis 缓存

在 `application.properties` 中：

```properties
exam.redis.enabled=true
spring.data.redis.host=localhost
spring.data.redis.port=6379
spring.data.redis.password=
```

开启后学情统计结果缓存 5 分钟（最终一致），Redis 不可用时自动回退 `NoOpStatisticsCache`。

### 内置账号（密码统一为 `123456`）

| 账号 | 手机号 | 角色 | 预设场景 |
| :--- | :--- | :--- | :--- |
| `admin` | - | 管理员 | 拥有全部权限，负责题目审核 |
| `teacher1` | `13800000002` | 教师 | 张老师，已带「软件工程 1 班」，已发布 1 份试卷 |
| `student1` | `13800000003` | 学生 | 李同学，已加入「软件工程 1 班」 |
| `student2` | `13800000004` | 学生 | 王同学，已加入「软件工程 1 班」 |
| `student3` | `13800000005` | 学生 | 赵同学，已加入「软件工程 1 班」 |

验证码登录（手机 / 邮箱）在**开发模式**下，验证码会在接口响应的 `debugCode` 字段和后端日志中直接返回，无需真实验证。

---

## API 接口清单

后端统一返回结构：

```json
{ "code": 200, "data": { "...": "..." }, "message": "success", "traceId": "..." }
```

| 模块 | 路径前缀 | 主要角色 | 说明 |
| :--- | :--- | :--- | :--- |
| 认证 | `/auth` | 所有人 | 账号密码登录、手机 / 邮箱验证码登录、注册、找回密码、当前用户 |
| 用户管理 | `/sys/user` | 管理员 | 用户 CRUD、重置密码、角色分配 |
| 角色 / 权限 | `/sys/role` | 管理员 | 角色 CRUD、权限点分配 |
| 班级管理 | `/class` | 教师 / 学生 | 创建、列表、邀请码生成 / 重置、学生邀请 / 退出、我的班级 |
| 题库管理 | `/question` | 教师 / 管理员 | CRUD、分页筛选、批量审核、Excel 导入导出 |
| 知识点 | `/knowledge` | 教师 / 登录者 | 树状结构、按课程查询 |
| 课程 / 课时 | `/course`, `/lesson` | 教师 / 学生 | CRUD、多班级绑定、课时视频 / 图文、进度上报 |
| 课程资料 | `/material` | 教师 / 学生 | 上传、下载（≤20MB，学生只读） |
| 试卷管理 | `/paper` | 教师 / 学生 | 手动组卷、AI 智能组卷、多班级发布、学生可见列表、详情脱敏 |
| 答题 | `/answer` | 学生 / 教师 | 交卷、我的记录、我的错题、批阅（教师）、AI 主观题评分 |
| 学情统计 | `/statistics` | 教师 / 学生 | 试卷统计、成绩排名、班级学情、学生报告 |
| AI 推荐 | `/recommend` | 学生 | 按薄弱知识点推荐习题、生成新题补足题库 |
| 练习入口 | `/practice` | 学生 | 每日一练、章节练习、智能推荐练习 |
| 作业中心 | `/homework` | 教师 / 学生 | 发布、提交、批阅 |
| 答疑讨论 | `/discussion` | 所有人 | 话题创建、回复 |
| 成长体系 | `/growth` | 学生 / 登录者 | 积分账户、签到、积分明细、排行榜、成就解锁 |
| 学习进度 | `/learning` | 学生 | 我的课程、课程详情、学习时长 |
| 消息通知 | `/notification` | 所有人 | 分页、未读数、已读标记 |
| 收藏 | `/favorite` | 学生 | 题库题目收藏 |
| 文件上传 | `/file` | 登录者 | 课件 / 头像等（通用） |
| 操作日志 | `/operation-log` | 管理员 | 所有写操作审计日志分页 |
| 工作台 | `/dashboard` | 所有人 | 各自角色专属统计概览 + 近 7 天趋势 |

完整接口定义见 Knife4j 文档：<http://localhost:8080/doc.html>

---

## 核心业务流程

```
        ┌─────────────────────────────────────────────────────┐
        │                   教师端                            │
        │  建班级 ──创建课程──录课 ──上传资料                  │
        │       └──维护知识点──录题──审核通过                  │
        │                  └─手动组卷 ──AI 智能组卷            │
        │                                 │                    │
        │                                 ▼                    │
        │                         发布到 N 个班级 ────┐        │
        └──────────────────────────────────────────┬─┼────────┘
                                                   │ │ 自动推送通知
                                                   ▼ ▼
        ┌─────────────────────────────────────────────────────┐
        │                   学生端                            │
        │  班级号加入班级 ──> 收到试卷通知                      │
        │            └─课程学习（视频 / 图文 / 自动记录时长）     │
        │            └─每日一练 / 章节练习 / 智能推荐练习        │
        │            └─限时在线答题 ──> 交卷                    │
        │                                   │                 │
        │                                   │ 客观题自动判分   │
        │                                   │ 主观题置「待批阅」 │
        │                                   ▼                 │
        │                      查看成绩 / 答题明细 / 错题本     │
        │                      学情报告 / 成长积分 / 排行榜     │
        └───────────────────────────────────┬─────────────────┘
                                            │ 教师阅卷后解锁
                                            ▼
        ┌─────────────────────────────────────────────────────┐
        │                   教师端                            │
        │  主观题评分 / 写评语 ──一键 AI 智能批量评分           │
        │  重算总分 ──> 发布成绩 ──> 自动通知学生               │
        │                                                    │
        │  查看学情分析：平均分 / 及格率 / 分数段 / 排名        │
        │             知识点掌握度 / AI 学情诊断报告            │
        └─────────────────────────────────────────────────────┘
```

---

## 配置说明（application.properties 关键项）

```properties
# ---------- 数据源（必须修改） ----------
spring.datasource.url=jdbc:mysql://localhost:3306/exam_platform?...
spring.datasource.username=root
spring.datasource.password=1234

# ---------- JWT ----------
jwt.secret=exam-platform-dev-jwt-secret-key-please-change-in-production-0123456789
jwt.expiration=86400

# ---------- Redis 缓存（可选） ----------
exam.redis.enabled=false

# ---------- AI 微服务（可选） ----------
exam.ai.enabled=true
exam.ai.base-url=http://127.0.0.1:8003
```

> ⚠️ 所有端口、账号密码均支持 **环境变量覆盖**（如 `DB_USERNAME` / `JWT_SECRET` / `REDIS_HOST` / `AI_BASE_URL`）。

---

## 常见问题

### 前端报「系统繁忙，请稍后重试」

通常是后端 SQL 报错被 `GlobalExceptionHandler` 统一包装，常见原因：

1. **数据库缺列**：曾出现 `knowledge_point.course_id` / `exam_answer.comment` 等列缺失，执行对应 `sql/upgrade_*.sql` 补齐。
2. **空列表拼 IN()**：`mybatis-plus` 的 `.in()` 在传入空集合时会生成 `IN ( )` 导致语法错误。服务层已统一加上空集合判断，如遇新增场景请参考 `StatisticsServiceImpl.getStudentReport` 的写法。
3. **后端进程挂了**：8080 端口是否还在监听？重新 `mvn spring-boot:run`。

### 后端登录返回「请输入图形验证码」

生产环境开启了图形验证码。开发模式下图形验证码可直接填任意值，真正的验证码登录（手机 / 邮箱）在开发模式会直接返回 `debugCode`。

### AI 服务不可用

- 检查 8003 端口是否被占用（常见：本机 C-Lodop 占用了 8001，ai-service 使用 8003 是特意避开）。
- `DEEPSEEK_API_KEY` 是否配置在 `ai-service/.env` 或系统环境变量里？
- 访问 <http://localhost:8003/health> 看 `llm_enabled` 是否为 `true`。
- 未启用时推荐 / 组卷会自动降级本地算法，**AI 主观题评分**和 **AI 学情报告**不可降级，会返回明确的业务提示。

### 数据库密码不是 1234

`src/main/resources/application.properties.example` 里的默认密码是占位符，务必复制后改为你本机真实密码。

### 重新导入数据库

不要直接重跑 `schema.sql` 覆盖已有库，里面会 drop 表。**推荐**：

```sql
DROP DATABASE IF EXISTS exam_platform;
CREATE DATABASE exam_platform DEFAULT CHARACTER SET utf8mb4;
-- 然后用新库执行 schema.sql
```

---

## 升级脚本说明（sql/）

| 脚本 | 适用场景 |
| :--- | :--- |
| `schema.sql` | **全新安装首选**，包含全部 31 张表 + 初始化数据 |
| `upgrade_platform_v2.sql` | v1 → v2：新增成长体系、成就、签到 |
| `upgrade_auth_v3.sql` | v2 → v3：手机 / 邮箱登录、找回密码、注册 |
| `upgrade_business_v4.sql` | v3 → v4：多班级分发、作业、答疑 |
| `upgrade_features.sql` | 题库 Excel 导入、AI 组卷、CSV 导出 |
| `upgrade_growth_v6.sql` | 成长体系补充积分规则 |
| `upgrade_course_learning_v6.sql` | 课程学习 / 课时 / 学习进度 / 学习时长 |
| `upgrade_class_business.sql` | 班级邀请码、学生加入 / 退出 |
| `upgrade_ai_grading_v5.sql` | AI 主观题评分、评语落库 |

全新安装只跑 `schema.sql`，升级老库按时间顺序执行对应 `upgrade_*.sql`。

---

## 规划中功能

- [ ] **分布式事件流**：将内置 `ExamEventPublisher` 升级为 Kafka，异步处理画像更新、消息推送
- [ ] **Redis 分布式限流**：接口级登录 / 调用频率限制
- [ ] **学生端独立 App**：Kotlin + Jetpack Compose
- [ ] **多租户**：机构 / 学校级隔离
