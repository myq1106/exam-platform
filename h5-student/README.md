# 智能学情学生端（H5 · uni-app）

在线教学评测平台的**学生端 H5**，基于 **uni-app（Vue3 + Vite）** 构建，可一套代码编译到 H5 / 微信小程序 / App。

## 功能

- 🔐 学生登录（JWT），自动恢复登录态、登录失效自动跳转
- 🏫 通过邀请码加入班级
- 📄 查看本班已发布试卷列表与详情
- ✍️ 在线答题：单选 / 多选 / 简答，限时倒计时、答题卡、交卷
- 🗂️ 答题记录与逐题详情（客观题对错 + 主观题批阅结果）
- ❌ 错题本（按题目聚合，展示错误次数与最近答错时间）
- 📊 个人学情报告（答题次数 / 平均分 / 及格率 / 知识点掌握度）
- 🧭 AI 个性化习题推荐（按薄弱知识点）

## 技术栈

| 分类 | 技术 |
| :--- | :--- |
| 框架 | uni-app（Vue 3） |
| 构建 | Vite 5（`@dcloudio/vite-plugin-uni`） |
| 状态 | 轻量 `reactive` 登录态 + `uni` 本地存储（免 pinia） |
| 请求 | `uni.request` Promise 封装 + `/api` 前缀 |

## 目录结构

```
h5-student/
├── index.html
├── package.json
├── vite.config.js
└── src/
    ├── main.js
    ├── App.vue            # 全局样式 / 设计变量
    ├── manifest.json      # H5 代理、路由、跨端配置
    ├── pages.json         # 页面与 tabBar 配置
    ├── api/               # request 封装 + 接口
    ├── store/auth.js      # 登录态
    ├── utils/index.js     # 题型/状态/选项解析工具
    └── pages/
        ├── login/         # 登录
        ├── index/         # 首页（我的试卷 + 快捷入口）
        ├── paper/detail   # 试卷详情
        ├── exam/          # 在线答题
        ├── records/       # 答题记录
        ├── record/detail  # 答题详情
        ├── wrong/         # 错题本
        ├── report/        # 学情报告
        ├── recommend/     # 智能推荐
        ├── class/join     # 加入班级
        └── profile/       # 我的
```

## 运行

> 需先启动后端（Spring Boot，`localhost:8080`）。

```bash
cd h5-student
npm install
npm run dev:h5       # 开发，默认 http://localhost:5174
```

开发环境通过 `/api` 前缀代理到后端（配置见 `src/manifest.json` 的 `h5.devServer.proxy`），前端统一请求 `/api/xxx`。

## 构建

```bash
npm run build:h5       # 产物输出到 dist/build/h5
npm run build:mp-weixin # 微信小程序（需在 manifest.json 填写小程序 appid）
```

> 生产环境部署 H5 时，需将 `/api` 反向代理到后端服务地址（与 `admin-web` 的部署方式一致）。

## 测试账号

| 账号 | 密码 | 角色 |
| :--- | :--- | :--- |
| student1 | 123456 | 学生 |
| student2 | 123456 | 学生 |
| student3 | 123456 | 学生 |

邀请码示例：`ABC123`（软件工程 1 班）。

## 说明

- 版本号 `3.0.0-alpha-5030620261112001` 为 `@dcloudio/*` 全家桶在 npm 上的 `vue3` 发行标签，保持一致可避免版本不匹配。
- 本工程当前仅启用 H5（微信小程序需额外安装 `@dcloudio/uni-mp-weixin` 等对应平台包）。
