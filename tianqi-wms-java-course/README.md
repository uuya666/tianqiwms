# 天启WMS 后端

> 基于 JeecgBoot 3.8.1 与 Spring Boot 3.4.5 构建的仓储管理系统后端，提供 WMS 核心业务、AI 知识库、数据分析、IoT 接入及系统管理能力。

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-brightgreen)
![JeecgBoot](https://img.shields.io/badge/JeecgBoot-3.8.1-blue)
![MySQL](https://img.shields.io/badge/MySQL-5.7%2B-4479A1)
![License](https://img.shields.io/badge/License-Apache%202.0-lightgrey)

## 项目简介

天启WMS 是一套面向仓储业务的前后端分离管理系统。后端采用 Maven 多模块架构，在 JeecgBoot 平台能力之上实现了仓库与商品主档、入库、库存、出库、波次、拣货、打包、发运、拣货路径优化、AI 助手与知识库等业务模块。

本仓库为**后端服务**，需与天启WMS 前端项目配合使用。

## 功能特性

### 仓储管理（WMS）

- **基础数据**：仓库、库区、储位、货主、承运商、包材、商品类别、商品信息、品牌及商品图片
- **入库管理**：入库单、收货任务、收货记录、上架任务、上架记录
- **库存管理**：库存查询、库存流水、库存变动、库存预警
- **出库管理**：出库单、波次管理、波次策略、拣货任务、拣货记录、包裹管理、打包及发运
- **运单管理**：运单跟踪、顺丰等承运商接口集成
- **拣货路径**：基于 A* 算法的拣货路径规划与多商品路径优化
- **仓储任务**：任务生成、执行与执行记录

### 数据分析与大屏

- 首页数据大屏、待办任务
- 入库与出库趋势分析
- 货主出库排行
- 库存预警统计

### AI 能力

- AI 聊天、AI 助手、AI 应用管理
- AI 知识库与 RAG 检索
- 基于 Spring AI 接入 OpenAI 兼容模型
- PostgreSQL + pgvector 向量存储
- WMS 库存查询 Tool

### IoT 与平台能力

- IoT 设备、产品、产品模型、告警规则、告警日志与监控配置
- 用户、角色、菜单、部门、字典、租户、日志与系统监控
- Online 低代码、代码生成、消息中心
- 积木报表（JimuReport）与积木 BI 数据可视化

## 技术栈

| 分类 | 技术 |
| --- | --- |
| 开发语言 | Java 17 |
| 基础框架 | Spring Boot 3.4.5、JeecgBoot 3.8.1 |
| 安全认证 | Apache Shiro、JWT |
| 持久层 | MyBatis-Plus 3.5.12、Druid 1.2.24 |
| 数据库 | MySQL（默认库名 `tianqiwms`） |
| 缓存 | Redis |
| 定时任务 | Quartz |
| Web 容器 | Undertow |
| 接口文档 | Knife4j / Swagger |
| AI | Spring AI、OpenAI 兼容模型、PostgreSQL、pgvector |
| 报表与可视化 | JimuReport 2.0.0、JimuBI 1.9.5 |
| 构建工具 | Maven |

## 项目结构

```text
tianqi-wms-java-course/
├── db/                               # 数据库初始化、演示数据及升级补丁
├── jeecg-boot-base-core/             # 通用核心能力与基础配置
├── jeecg-module-system/
│   ├── jeecg-system-start/           # 单体应用启动入口
│   ├── jeecg-system-biz/             # 系统管理业务实现
│   └── jeecg-system-api/             # 系统管理接口与模型
├── jeecg-boot-module/
│   ├── jeecg-boot-module-airag/      # AI / RAG 模块
│   └── jeecg-module-demo/            # 最小示例兼容模块
└── jeecg-module-wms/                 # 天启WMS 核心业务模块
    ├── ai/                           # WMS AI 工具集成
    ├── analysis/                     # 数据统计与分析
    ├── goods/                        # 商品主档
    ├── inorder/                      # 入库业务
    ├── inventory/                    # 库存业务
    ├── outorder/                     # 出库业务
    ├── pickroute/                    # 拣货路径规划
    ├── shipment/                     # 发运与包裹
    ├── warehouse/                    # 仓库、库区、储位
    ├── wave/                         # 波次管理
    ├── waybill/                      # 运单管理
    └── wmstask/                      # 仓储任务
```

## 环境要求

- JDK 17
- Maven 3.9+
- MySQL 5.7+（推荐 MySQL 8.0）
- Redis 6.0+
- 使用 AI 知识库时，需要 PostgreSQL 及 `pgvector` 扩展
- IDE 需安装 Lombok 插件（推荐 IntelliJ IDEA）

## 快速开始

### 1. 获取代码

```bash
git clone https://github.com/<your-account>/tianqi-wms-java-course.git
cd tianqi-wms-java-course
```

### 2. 初始化数据库

推荐使用 `db/tianqiwms-20251114.sql` 初始化数据库。在项目根目录执行：

```bash
mysql -uroot -p --default-character-set=utf8mb4
```

进入 MySQL 客户端后执行：

```sql
CREATE DATABASE IF NOT EXISTS tianqiwms
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE tianqiwms;
SOURCE db/tianqiwms-20251114.sql;
```

如需演示数据，可按顺序执行：

```sql
SOURCE db/demo-data-01-base.sql;
SOURCE db/demo-data-02-biz.sql;
SOURCE db/demo-data-03-out-iot.sql;
```

> 从旧版本数据库升级时，请先备份数据库，再按需执行 `db/patch_*.sql`。旧版初始化脚本为 `db/tianqiwms-20250912.sql`，新环境不建议使用。

### 3. 配置本地密钥

开发环境配置文件位于：

```text
jeecg-module-system/jeecg-system-start/src/main/resources/application-dev.yml
```

仓库中的开发配置已改为环境变量占位符。项目默认激活 `dev,local` 两个 Profile，本机真实密钥请放在同目录的 `application-local.yml` 中；该文件已被 `.gitignore` 忽略，不会提交到 Git，并会覆盖 `application-dev.yml` 中的同名配置。

当前需要关注的变量包括：

- `MYSQL_PASSWORD`、`POSTGRES_PASSWORD`、`REDIS_PASSWORD`
- `SPRING_AI_OPENAI_API_KEY`、`DEEPSEEK_API_KEY`
- `ALIYUN_OSS_ACCESS_KEY`、`ALIYUN_OSS_SECRET_KEY`
- `MAIL_PASSWORD`、`DRUID_MONITOR_PASSWORD`、`KNIFE4J_PASSWORD`
- 第三方登录及百度开放平台密钥

新环境可复制一份 `application-dev.yml` 中需要覆盖的配置到 `application-local.yml`，再填入自己的值。**禁止将真实密钥写入已跟踪的配置文件。**

### 4. 编译并启动后端

首次启动前先安装全部依赖模块：

```bash
mvn -DskipTests -pl jeecg-module-system/jeecg-system-start -am install
```

启动单体服务：

```bash
mvn -pl jeecg-module-system/jeecg-system-start spring-boot:run -DskipTests
```

如需仅执行编译：

```bash
mvn -DskipTests -pl jeecg-module-system/jeecg-system-start -am compile
```

### 5. 访问服务

- 后端地址：<http://localhost:8080/jeecg-boot>
- 接口文档：<http://localhost:8080/jeecg-boot/doc.html>
- 初始化脚本默认管理员：`admin / 123456`

> 首次登录后请立即修改默认密码，并删除或停用不需要的演示账号。

## 配置与安全说明

- 请勿提交数据库密码、Redis 密码、OSS AccessKey/SecretKey、AI API Key、邮件密码、快递平台密钥等敏感信息。
- 本机配置请放在 `application-local.yml`，或通过系统环境变量注入；仓库中的配置文件只保留占位符。
- 数据库脚本中的 AI 模型密钥已替换为 `YOUR_API_KEY`，导入数据库后请在 AI 模型管理页面中重新配置自己的密钥。
- 如果密钥曾被提交到 Git 历史，请立即轮换密钥，不能只删除当前文件。
- 部署到生产环境前，请确认已修改默认账号密码、Swagger 访问策略、跨域配置及文件上传配置。

## 常见问题

### 数据库连接失败

确认 MySQL 已启动、数据库 `tianqiwms` 已导入，并检查 `application-dev.yml` 中的地址、端口、用户名和密码。

### 服务启动失败或 Redis 报错

确认本地 Redis 已启动并可从配置地址访问；如设置了密码，请同步修改配置。

### AI 知识库不可用

确认 PostgreSQL 已启动、`pgvector` 扩展已安装，并正确配置向量数据库与模型接口。

### 接口文档无法访问

确认服务已成功启动，并访问 <http://localhost:8080/jeecg-boot/doc.html>。如果经过 Nginx 或其他反向代理，请确保保留了 `/jeecg-boot` 路径前缀。

## 开源说明与许可证

本项目基于 [JeecgBoot](https://github.com/jeecgboot/JeecgBoot) 二次开发，JeecgBoot 及相关第三方组件的版权归各自作者所有。

本仓库遵循根目录 `LICENSE` 中的 Apache License 2.0；具体授权范围及第三方依赖许可请以仓库许可证和对应依赖声明为准。