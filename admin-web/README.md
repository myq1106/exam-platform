# 管理后台（Vue3 + Element Plus + ECharts）

智能学情与在线教学习题评测平台的管理后台前端，面向 **管理员 / 教师**。

## 技术栈

- Vue 3（`<script setup>`）
- Vue Router 4 + Pinia
- Element Plus
- ECharts
- Vite + Axios

## 目录结构

```
admin-web/
├── index.html
├── package.json
├── vite.config.js          # 开发代理：/api -> http://localhost:8080
└── src/
    ├── main.js             # 应用入口，注册 Element Plus + 图标
    ├── App.vue
    ├── api/
    │   ├── request.js      # Axios 实例（token 注入 + Result 解包）
    │   └── index.js        # 各模块接口封装
    ├── router/index.js     # 路由 + 登录守卫
    ├── stores/auth.js      # 登录态（token / 用户信息）
    ├── layout/Layout.vue   # 侧边栏 + 顶栏布局
    └── views/
        ├── Login.vue        # 登录
        ├── Dashboard.vue    # 学情看板
        ├── Questions.vue    # 题库管理（教师 CRUD / 管理员审核）
        ├── Papers.vue       # 试卷管理（手动/智能组卷、发布、删除）
        ├── Classes.vue      # 班级管理
        ├── Grading.vue      # 阅卷批改（主观题打分）
        ├── Statistics.vue   # 学情分析（分布图 + 排名）
        └── Users.vue        # 用户管理（管理员）
```

## 运行

```bash
# 1. 启动后端（默认 8080 端口）
# 2. 安装依赖并启动
npm install
npm run dev
```

访问 http://localhost:5173 ，使用内置账号登录（密码均为 `123456`）：

| 账号 | 角色 |
| :--- | :--- |
| `admin` | 管理员（用户管理、题目审核） |
| `teacher1` | 教师（题库/试卷/班级/阅卷/学情） |

## 生产构建

```bash
npm run build   # 产物输出到 dist/
```

`dist/` 为纯静态资源，可部署到任意静态服务器；生产环境需将 `/api` 反向代理到后端服务。
