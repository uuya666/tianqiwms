# 天启WMS

> 天启WMS 是一套基于 JeecgBoot 构建的前后端分离仓储管理系统，涵盖仓储作业、库存管理、波次拣货、运单发运、数据分析、AI 知识库与 IoT 设备管理等能力。

## 项目结构

```text
tianqi-wms-github/
├── README.md                         # 项目总览
├── tianqi-wms-java-course/           # 后端服务（Java / Spring Boot / Maven）
└── tianqi-wms-vue-course/            # 前端管理端（Vue 3 / TypeScript / Vite）
```

本项目为整理后的干净代码目录，不包含旧仓库的 `.git` 提交历史、依赖目录、构建产物及本地密钥文件，可直接作为新的 GitHub 仓库根目录使用。

## 功能概览

- **仓储管理**：仓库、库区、储位、商品、货主、承运商、包材
- **入库管理**：入库单、收货任务、上架任务及作业记录
- **库存管理**：库存查询、库存流水、库存预警
- **出库管理**：出库单、波次、拣货、打包、包裹与发运
- **运单管理**：运单跟踪及承运商接口集成
- **拣货路径**：A* 寻路与多商品拣货路径优化
- **数据分析**：首页大屏、趋势分析、货主排行与库存预警
- **AI 能力**：AI 聊天、AI 助手、AI 知识库、RAG 与 WMS 查询工具
- **IoT 与平台能力**：设备管理、告警规则、系统权限、低代码与积木报表

## 技术栈

- **后端**：Java 17、Spring Boot 3.4.5、JeecgBoot 3.8.1、MyBatis-Plus、Shiro、JWT、MySQL、Redis、Spring AI、PostgreSQL + pgvector
- **前端**：Vue 3、TypeScript、Vite、Ant Design Vue 4、Pinia、ECharts、vxe-table、pnpm

## 快速开始

### 1. 初始化数据库

数据库脚本位于 `tianqi-wms-java-course/db/`，推荐使用 `tianqiwms-20251114.sql`。具体命令见[后端 README](./tianqi-wms-java-course/README.md)。

### 2. 启动后端

```bash
cd tianqi-wms-java-course

# 首次运行：创建本地私有配置 application-local.yml，并填入数据库、Redis、AI、OSS 等真实配置
# 不要将 application-local.yml 提交到 Git

mvn -DskipTests -pl jeecg-module-system/jeecg-system-start -am install
mvn -pl jeecg-module-system/jeecg-system-start spring-boot:run -DskipTests
```

后端默认地址：<http://localhost:8080/jeecg-boot>  
接口文档：<http://localhost:8080/jeecg-boot/doc.html>

### 3. 启动前端

```bash
cd tianqi-wms-vue-course
pnpm install
pnpm dev
```

前端默认地址：<http://localhost:3100>

## 项目文档

- [后端 README](./tianqi-wms-java-course/README.md)
- [前端 README](./tianqi-wms-vue-course/README.md)

## 安全说明

- 仓库中的配置文件仅保留占位符，禁止提交真实密码、API Key、OSS 密钥或内网地址。
- 后端本机配置请放在被忽略的 `application-local.yml`。
- 前端生产环境地址请放在被忽略的 `.env.production.local`，或通过构建环境变量注入。
- 默认管理员账号 `admin / 123456` 仅用于初始化环境，首次登录后请立即修改。
- 新版 GitHub 仓库会重新开始提交历史，因此不应再包含旧仓库提交历史中的任何历史密钥。

## 开源说明与许可证

后端基于 JeecgBoot 二次开发，遵循根目录 `LICENSE` 中的 Apache License 2.0；前端遵循根目录 `LICENSE` 中的 MIT License。JeecgBoot 及相关第三方组件的版权归各自作者所有，具体以各子项目许可证和依赖声明为准。