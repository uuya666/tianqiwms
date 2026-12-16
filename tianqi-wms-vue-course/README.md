# 天启WMS 前端

> 基于 Vue 3、TypeScript 与 Ant Design Vue 4 构建的天启WMS 管理端，覆盖仓储作业、数据分析、AI 助手、IoT 设备及系统管理等功能。

![Vue](https://img.shields.io/badge/Vue-3.5-42b883)
![TypeScript](https://img.shields.io/badge/TypeScript-4.9-3178C6)
![Vite](https://img.shields.io/badge/Vite-6.x-646CFF)
![pnpm](https://img.shields.io/badge/pnpm-9%2B-F69220)
![License](https://img.shields.io/badge/License-MIT-green)

## 项目简介

天启WMS 前端是面向仓储管理场景的单页应用，采用 JeecgBoot-Vue3 技术体系并进行业务定制，支持动态菜单与路由、按钮级权限、主题布局和国际化。页面覆盖仓储核心业务、首页大屏、数据分析、AI 能力、IoT 设备管理及平台系统管理。

本仓库为**前端项目**，运行前需先启动天启WMS 后端服务。

## 功能特性

### 仓储管理

- 仓库、库区、储位等基础资料管理
- 商品类别、商品信息、品牌与商品图片管理
- 货主、承运商、包材管理
- 入库单、收货任务、上架任务及记录查询
- 库存查询、库存流水、库存预警
- 出库单、波次与波次策略
- 拣货任务、拣货记录、打包与包裹管理
- 发运、运单及物流跟踪
- 仓储任务与拣货路径优化

### 数据与 AI

- 首页大屏、待办任务、入库/出库趋势、货主排行及库存预警
- AI 聊天、AI 助手、AI 知识库、AI 应用管理
- 与后端 Spring AI、pgvector 知识库及 WMS 查询工具联动

### IoT 与平台管理

- IoT 设备、产品、产品模型、告警规则、告警日志及监控配置
- 动态路由菜单、角色与按钮权限、用户与部门管理
- 数据字典、系统参数、消息中心与系统监控
- 积木报表、积木 BI、Online 低代码与打印模板等平台能力

## 技术栈

| 分类 | 技术 |
| --- | --- |
| 核心框架 | Vue 3.5、TypeScript |
| 构建工具 | Vite |
| UI 组件 | Ant Design Vue 4.2、vxe-table 4.6 |
| 状态管理 | Pinia 2.1 |
| 路由 | Vue Router 4.5 |
| HTTP 请求 | Axios |
| 图表可视化 | ECharts 5.6 |
| 样式方案 | UnoCSS、Less |
| 包管理器 | pnpm（锁文件版本 9） |
| 工具链 | ESLint、Prettier、Husky |

## 目录结构

```text
tianqi-wms-vue-course/
├── build/                         # Vite 构建配置与插件
├── mock/                          # 开发环境 Mock 数据
├── public/                        # 静态资源
├── src/
│   ├── api/                       # 接口请求
│   ├── components/                # 公共组件
│   ├── layouts/                   # 页面布局
│   ├── router/                    # 路由与菜单
│   ├── settings/                  # 项目与应用配置
│   ├── store/                     # Pinia 状态管理
│   ├── utils/                     # 工具函数
│   └── views/
│       ├── dashboard/             # 首页与数据大屏
│       ├── warehouse/             # 仓库、库区、储位
│       ├── goods/                 # 商品资料
│       ├── inorder/               # 入库管理
│       ├── inventory/             # 库存管理
│       ├── outorder/              # 出库管理
│       ├── wave/                  # 波次管理
│       ├── shipment/              # 发运与包裹
│       ├── wmstask/               # 仓储任务
│       ├── iot/                   # IoT 设备管理
│       └── system/                # 系统管理
├── .env                           # 全局环境变量
├── .env.development               # 开发环境变量
├── .env.production                # 生产环境变量
├── package.json
└── vite.config.ts
```

## 环境要求

- Node.js `^18 || >=20`（推荐 Node.js 20 LTS）
- pnpm 9+
- 后端服务已启动，默认地址为 `http://localhost:8080/jeecg-boot`

如本机未安装 pnpm，可使用 Corepack 启用：

```bash
corepack enable
corepack prepare pnpm@9 --activate
```

## 快速开始

### 1. 获取代码

```bash
git clone https://github.com/<your-account>/tianqi-wms-vue-course.git
cd tianqi-wms-vue-course
```

### 2. 安装依赖

```bash
pnpm install
```

### 3. 配置本地接口地址

默认开发配置位于 `.env.development`：

```dotenv
VITE_PROXY = [["/jeecgboot","http://localhost:8080/jeecg-boot"],["/upload","http://localhost:3300/upload"]]
VITE_GLOB_DOMAIN_URL=http://localhost:8080/jeecg-boot
VITE_GLOB_API_URL=/jeecgboot
```

应用标题与端口位于 `.env`：

```dotenv
VITE_PORT = 3100
VITE_GLOB_APP_TITLE = 天启WMS
```

如果后端不在本机，请将 `VITE_PROXY` 与 `VITE_GLOB_DOMAIN_URL` 修改为实际地址。提交代码前请使用占位符或公网域名，不要写入真实内网 IP。

### 4. 启动开发服务器

```bash
pnpm dev
```

启动后访问：<http://localhost:3100>

### 5. 登录系统

请先确认后端与 MySQL、Redis 服务已启动。初始化脚本提供的默认管理员账号通常为 `admin / 123456`，首次登录后请立即修改密码。

接口文档地址：<http://localhost:8080/jeecg-boot/doc.html>

## 生产构建与部署

执行生产构建：

```bash
pnpm build
```

构建产物位于 `dist/` 目录。

部署时请注意：

1. 将 `.env.production` 复制为 `.env.production.local`，在本地文件中填写正式后端地址（`VITE_GLOB_DOMAIN_URL`）；该文件已被 `.gitignore` 忽略。也可以在构建环境中直接注入对应的环境变量。
2. 将 `dist/` 部署到 Nginx、对象存储静态网站或其他静态资源服务。
3. 前端使用 History 路由时，Web 服务器需要将未知路径回退到 `index.html`。
4. 确保后端接口地址、文件上传地址与代理规则一致，并正确处理跨域或反向代理。
5. 不要将内部测试 IP、账号密码、Token 或 API Key 提交到 Git 仓库。

## 安全提示

- 本地私有配置请使用 `.env.local`、`.env.development.local` 或 `.env.production.local`，这些文件已被 `.gitignore` 忽略。
- 公开仓库中只保留 `.env` 配置示例；`.env.production` 默认使用占位地址，真实接口地址和密钥应通过本地私有文件或部署环境注入。
- 若曾将密钥提交到 Git 历史，请立即轮换密钥，而不仅仅是删除文件。
- 生产环境请关闭不需要的 Mock、调试入口和演示页面。

## 常见问题

### 页面接口 401 或跨域失败

检查后端是否已启动，确认 `.env.development` 中的 `VITE_PROXY`、`VITE_GLOB_DOMAIN_URL` 与后端实际地址一致，并查看浏览器开发者工具中的 Network 请求。

### 上传文件失败

确认后端文件上传接口可访问，并检查 `/upload` 代理地址及文件大小限制。

### 端口被占用

修改 `.env` 中的 `VITE_PORT`，或关闭占用 `3100` 端口的进程后重新启动。

### 依赖安装或缓存异常

确认 Node.js 版本符合要求，然后清理缓存并重新安装：

```bash
pnpm clean:cache
pnpm install
```

## 开源说明与许可证

本项目基于 [JeecgBoot](https://github.com/jeecgboot/JeecgBoot) 的 Vue3 前端体系进行业务定制，JeecgBoot 及相关第三方组件的版权归各自作者所有。

本仓库遵循根目录 `LICENSE` 中的 MIT License；第三方依赖与组件遵循其各自许可证。