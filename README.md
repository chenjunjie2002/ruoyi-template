# 若依管理系统 · RuoYi Template

这是一套前后端分离的管理系统基座。一个 Spring Boot 服务为 **PC 管理后台、H5 和微信小程序** 提供接口。PC 使用 Vue 3 和 Element Plus，H5 与微信小程序由同一套 uni-app 源码构建。三端通过 [shared](shared/) 复用接口、类型、校验和部分状态逻辑。

首次开发建议先跑通 **MySQL → Redis → 后端 → PC 登录**，再按需接入移动端、对象存储、调度中心和消息队列。

[快速启动](#quick-start) · [功能与目录](#structure) · [环境与构建](#build) · [服务配置](#services) · [接口与开发约定](#development) · [测试与验收](#testing) · [部署与回滚](#deployment) · [常见问题](#troubleshooting) · [文档索引](#references)

<a id="quick-start"></a>

## 快速启动

以下命令使用 **PowerShell 7.2+**，每个新终端都从仓库根目录开始。示例把 MySQL 和 Redis 分别放在本机的 `3307`、`6380` 端口，便于和已有实例区分。请按实际映射修改。

### 1. 准备环境

| 工具或服务 | 建议版本 | 用途 |
| --- | --- | --- |
| JDK | 25 | [父 POM](server/pom.xml) 的编译目标为 Java 25。IDE 的项目 SDK 和 Maven 运行 JDK 也要一致 |
| Maven | 3.9.x | 从父 POM 构建全部模块。仓库没有 Maven Wrapper |
| MySQL | 8.0.36 或 8.4 系列 | 业务表、权限、字典和初始化数据，字符集为 `utf8mb4` |
| Redis | 7.x | 会话、验证码、字典和参数缓存、本地文件票据 |
| Node.js / npm | Node.js 24.11+，配套 npm | 前端构建、直接运行 TypeScript 测试和 Jenkins 辅助脚本 |
| 微信开发者工具 | 按需安装 | 导入编译产物、预览和上传微信小程序 |

```powershell
java -version
mvn -version
node --version
npm --version
```

以 `mvn -version` 输出的 Java 版本为准。若仅安装了 IntelliJ IDEA 自带的 Maven，可在 IDEA 打开 [server/pom.xml](server/pom.xml)，选择 JDK 25，在父项目上执行 Maven 生命周期。

### 2. 初始化独立数据库

> **先确认目标实例。** [init.sql](doc/sql/init.sql) 会创建并切换到 `ruoyi_template`，随后执行 `DROP TABLE IF EXISTS`。即使连接时指定了其他库名，脚本仍会切库。只在全新的独立实例导入，已有库请看[数据库升级](#database-upgrade)。
>
> 这份导出包含示例用户、密码摘要和历史操作日志，日志中有请求头和 Cookie。请限制快照的访问范围，分享前先脱敏。正式环境应使用经审核的初始数据，并单独设置账号与密钥。

用具备建库权限的本地账号进入 MySQL 客户端。以下示例中的 `root` 仅用于初始化。

```powershell
mysql --host=127.0.0.1 --port=3307 --user=root --password --default-character-set=utf8mb4
```

先在 MySQL 客户端确认实例身份和库名。若第二条查询有结果，停止导入，先核对该库的用途。

```sql
SELECT @@hostname, @@port, VERSION();
SELECT SCHEMA_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = 'ruoyi_template';
```

如果没有初始口令，可在**导入前**用项目的 [SecurityUtils.encryptPassword](server/ruoyi-common/src/main/java/com/ruoyi/common/utils/SecurityUtils.java) 为本地管理员生成 BCrypt 摘要，在快照的私有副本中仅替换 `sys_user` 的 `admin` 行对应的 `password` 值，再导入该副本。不要把明文或修改过的快照提交到仓库。

确认无同名库后，在同一客户端会话中导入。如已准备私有副本，将下一行的路径换成副本路径。`source` 读取客户端当前目录下的文件，所以应从仓库根目录启动客户端。

```sql
source doc/sql/init.sql
SELECT DATABASE();
SELECT COUNT(*) AS table_count FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'ruoyi_template' AND TABLE_TYPE = 'BASE TABLE';
SELECT config_key, config_value FROM sys_config
WHERE config_key IN ('sys.account.captchaEnabled', 'sys.account.registerUser');
```

当前快照包含 **27 张表**，验证码和自主注册初始值均为 `false`。导入后无需再跑 `doc/sql/change/` 下的历史脚本。另为应用准备可读写该库的开发账号，并启动独立 Redis。基础功能不需要导入 [XXL-JOB.sql](doc/sql/XXL-JOB.sql)。

### 3. 启动后端

本地默认配置来自 [application.yml](server/ruoyi-admin/src/main/resources/application.yml) 和 [application-dev.yml](server/ruoyi-admin/src/main/resources/application-dev.yml)。**启动前先覆盖数据库、Redis、存储和调度配置**，避免连接仓库配置指向的服务。示例使用本地文件、进程内异步日志和仅本机可访问的 HTTP 端口。

在终端 A 运行。数据库账号和密码由终端提示输入。若独立 Redis 没有密码，在最后一条 `java -jar` 命令末尾追加 `--spring.data.redis.password=`，显式覆盖开发配置中的密码。示例为当前终端生成临时令牌密钥，换用新密钥后需要重新登录。

```powershell
mvn -f server/pom.xml clean package
if ($LASTEXITCODE -ne 0) { throw '后端构建失败' }

$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:SERVER_PORT = '8080'
$env:SPRING_DATASOURCE_DRUID_MASTER_URL = 'jdbc:mysql://127.0.0.1:3307/ruoyi_template?characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:SPRING_DATASOURCE_DRUID_MASTER_USERNAME = Read-Host 'MySQL 应用账号'
$env:SPRING_DATASOURCE_DRUID_MASTER_PASSWORD = Read-Host 'MySQL 密码' -MaskInput
$env:SPRING_DATA_REDIS_HOST = '127.0.0.1'
$env:SPRING_DATA_REDIS_PORT = '6380'
$env:SPRING_DATA_REDIS_DATABASE = '0'
$env:SPRING_DATA_REDIS_PASSWORD = Read-Host 'Redis 密码' -MaskInput
$env:TOKEN_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(64))
$env:XXL_JOB_ENABLED = 'false'
$env:OPER_LOG_MODE = 'async'
$env:FILE_STORAGE_TYPE = 'local'
$env:FILE_LOCAL_URL = 'http://127.0.0.1:8080'
$env:RUOYI_PROFILE = Join-Path $HOME 'ruoyi-data/uploads/public'

java -jar server/ruoyi-admin/target/ruoyi-admin.jar --spring.datasource.druid.statViewServlet.enabled=false
```

使用 IDE 调试时，把相同的环境变量和启动参数填入 [RuoYiApplication](server/ruoyi-admin/src/main/java/com/ruoyi/RuoYiApplication.java) 的运行配置。确认运行账号对上传目录和 [Logback](server/ruoyi-admin/src/main/resources/logback.xml) 指定的 `/home/ruoyi/logs` 有写权限。

### 4. 检查服务并登录 PC

在终端 B 先调用两个匿名接口。PC 登录页由下一步的 Vite 开发服务器提供。

```powershell
$api = 'http://127.0.0.1:8080'
Invoke-RestMethod -Uri "$api/system/version" -Method Post -ContentType 'application/json' -Body '{}'
Invoke-RestMethod -Uri "$api/captchaImage" -Method Post -ContentType 'application/json' -Body '{}'
```

预期两次响应的 `code` 均为数字 `200`，第一个响应包含 `data.serverVersion`，第二个包含 `data.captchaEnabled`。接着启动 PC 开发服务器。

```powershell
npm --prefix pc-web install
$env:VITE_APP_BASE_URL = 'http://127.0.0.1:8080'
npm --prefix pc-web run dev -- --host 127.0.0.1 --port 5173
```

打开 [PC 登录页](http://127.0.0.1:5173/login)。[Vite 配置](pc-web/vite.config.ts) 默认使用端口 `80`，上面的命令显式选用 `5173`。请求 `/dev-api/system/version` 会转发到 `http://127.0.0.1:8080/system/version`。

- 初始化快照含管理员 `admin` 和测试用户 `ry`。登录口令使用该隔离环境初始化时约定的值。`sys.user.initPassword` 用于新建用户，不能据此判断已有管理员的密码。
- 登录后打开用户管理，检查列表、分页、角色和菜单。退出后再次访问受保护页面，应回到登录页。版本接口成功只能说明应用能响应，登录和列表查询才能覆盖会话及数据访问。

### 5. 按需启动 H5 和微信小程序

在终端 C 安装移动端依赖并运行 H5。H5 直连后端，开发时无需配置 PC 的 `/dev-api` 代理。

```powershell
npm --prefix mini install
$env:VITE_APP_BASE_API = 'http://127.0.0.1:8080'
npm --prefix mini run dev:h5 -- --host 127.0.0.1
```

打开 [H5 首页](http://127.0.0.1:9090/)。如需同时调试微信，在另一个终端从仓库根目录执行下面的命令。

```powershell
npm --prefix mini run dev:mp-weixin
```

在微信开发者工具中导入 `mini/dist/dev/dev/mp-weixin/`，核对 [manifest.json](mini/src/manifest.json) 的 `mp-weixin.appid`。**真机上的 localhost 指向手机自身**。真机联调时使用设备可达的 HTTPS 接口，核对微信合法域名、服务监听地址及 `FILE_LOCAL_URL`。上面的回环地址示例仅用于本机。

前端依赖分别安装在 `pc-web` 和 `mini`，两端各自维护 Vue、Pinia 和 Vite 的版本。仓库根目录及 `shared` 无需执行 `npm install`。

<a id="structure"></a>

## 功能与目录

### 能力范围

| 业务 | 主要功能 | 代码入口 |
| --- | --- | --- |
| 账号与权限 | 登录、注册开关、验证码、锁屏、个人资料、角色授权、菜单按钮权限、部门数据范围 | [登录接口](shared/api/login.ts) · [后端鉴权](server/ruoyi-framework/src/main/java/com/ruoyi/framework/config/SecurityConfig.java) |
| 组织与基础数据 | 用户导入导出、部门树、岗位、字典、参数、六位行政区划代码 | [PC 系统管理](pc-web/src/views/system/) · [共享业务接口](shared/api/system/) |
| 通知与日历 | 公告编辑、已读跟踪、年度节假日、调休、日期区间统计 | [公告](shared/api/system/notice.ts) · [日历](shared/holiday.ts) |
| 文件管理 | 上传队列、预览、下载、文件引用、回收、恢复和彻底删除 | [文件接口](shared/api/system/file.ts) · [移动端文件页](mini/src/pages/work/files.vue) |
| 运行监控 | 在线用户、登录日志、操作日志、调用链、字段变更审计、服务和缓存监控 | [PC 监控](pc-web/src/views/monitor/) · [监控接口](shared/api/monitor/) |
| 开发工具 | PC 表单设计、接口文档、Druid 监控入口。实际可用性取决于权限和服务配置 | [PC 工具](pc-web/src/views/tool/) · [移动端入口登记](mini/src/utils/constant.ts) |

三端都支持浅色、深色和跟随系统。PC 主要使用虚拟表格、列设置与筛选，移动端使用工作台、卡片列表和独立编辑页。移动端按已登记的组件名与用户权限展示入口，新增 PC 菜单后还要核对移动端入口。

### 调用关系

```mermaid
flowchart LR
    Shared["shared 共享源码"] -.-> PC["PC 管理后台"]
    Shared -.-> Mini["uni-app"]
    Mini --> H5["H5"]
    Mini --> WX["微信小程序"]
    PC --> API["ruoyi-admin.jar"]
    H5 --> API
    WX --> API
    API --> DB[("MySQL")]
    API --> Cache[("Redis")]
    API --> Storage["本地文件或对象存储"]
    Job["XXL-JOB 调度中心"] -->|可选| API
    API -->|可选| MQ["RocketMQ 操作日志"]
```

图中虚线表示构建时引用。启用对象存储后，客户端先向后端申请签名，再把文件直接上传到存储服务。

### 工程结构

```text
.
├─ server/                   Maven 聚合工程
│  ├─ ruoyi-admin/           启动类、Controller、应用配置和测试
│  ├─ ruoyi-framework/       安全、会话、数据源、切面、存储实现和任务执行器
│  ├─ ruoyi-system/          业务服务、Mapper、映射 XML、Feign 接口
│  └─ ruoyi-common/          领域对象、响应结构、转换器、注解、常量和工具
├─ pc-web/                   Vue 3 管理后台
├─ mini/                     uni-app 的 H5 与微信小程序
├─ shared/                   跨端 TypeScript、SCSS、静态资源与测试数据
├─ doc/                      设计与实施记录、初始化快照、增量 SQL
├─ Jenkinsfile               Jenkins 多分支流水线入口
├─ scripts/jenkins/          配置校验、打包、镜像、部署、归档与回滚
├─ tests/jenkins/            发布脚本单元测试
└─ .agents/skills/           分层开发与验收规范
```

后端模块依赖方向为 `ruoyi-admin → ruoyi-framework → ruoyi-system → ruoyi-common`。本地启动和部署只运行 `ruoyi-admin.jar`。共享前端代码由两个应用在构建时直接引用，无独立发布步骤。

| 部分 | 主要技术 | 版本来源 |
| --- | --- | --- |
| 后端 | Spring Boot 3.5、Spring Cloud 2025.0、Spring Security、MyBatis-Plus、Druid、OpenFeign、EasyExcel | [server/pom.xml](server/pom.xml) |
| PC | Vue 3.5、Pinia 3、TypeScript、Element Plus、Axios、Vite 6 | [pc-web/package.json](pc-web/package.json) |
| 移动端 | uni-app、Vue 3.4、Pinia 2、TypeScript、uni-ui、Vite 5 | [mini/package.json](mini/package.json) |
| 发布脚本 | Node.js、YAML、tar、Docker Compose | [scripts/jenkins/package.json](scripts/jenkins/package.json) · [Compose](scripts/jenkins/compose.yaml) |

<a id="build"></a>

## 环境与构建

### 配置对照

| 场景 | 后端 | PC 模式与 API | 移动端模式与 API |
| --- | --- | --- | --- |
| 本地 | 默认 `dev`，端口 `8080` | [development](pc-web/.env.development)，`/dev-api` 走 Vite 代理 | [development](mini/.env.development)，直接请求 `http://localhost:8080` |
| 测试 | Jenkins 受管配置激活 `test` | [staging](pc-web/.env.staging)，`/stage-api` | [test](mini/.env.test)，完整 HTTPS 地址以 `/stage-api` 结尾 |
| 生产 | 受管配置激活 `prod`，源码另有 [application-prod.yml](server/ruoyi-admin/src/main/resources/application-prod.yml) | [production](pc-web/.env.production)，`/prod-api` | [production](mini/.env.production)，完整 HTTPS 地址以 `/prod-api` 结尾 |

- **后端**没有随仓库分发的 `application-test.yml`。单独指定 `test` 不能提供完整的数据源配置。Jenkins 使用[完整运行配置模板](scripts/jenkins/env-examples/runtime.yml.example)。
- **PC** 的 `VITE_APP_BASE_API` 是请求前缀，`VITE_APP_BASE_URL` 是开发代理的目标。测试、生产由站点网关转发 API，静态预览也要准备相应代理。
- **移动端**的测试、生产地址使用 `.invalid` 占位域名，必须换成可访问的地址。按环境创建 `mini/.env.test.local` 或 `mini/.env.production.local`。本机配置文件 `*.local` 已被 Git 忽略，所有 `VITE_*` 值都应视为公开信息。
- **切换环境**时另开终端，避免快速启动中设置的 `VITE_APP_BASE_API` 覆盖文件。修改环境变量后重启开发服务或重新打包。移动端通过控制台 `[mini]` 行确认平台和环境，IDE 还应检查 `MINI_ENV`。

### 常用命令和产物

下表命令在对应工程的目录执行。PC 与移动端的 `package-lock.json` 未纳入版本控制，首次安装用 `npm install`。发布脚本有独立锁文件，使用 `npm ci`。

| 目录 | 命令 | 结果 |
| --- | --- | --- |
| `server` | `mvn clean package` | 编译、测试、打包至 `ruoyi-admin/target/ruoyi-admin.jar` |
| `pc-web` | `npm run dev` | 开发服务，端口默认 `80` |
| `pc-web` | `npm run build:stage` / `npm run build:prod` | 均写入 `dist/`，不同环境构建会覆盖同一目录 |
| `pc-web` | `npm run preview` | 本地预览当前 `dist/` |
| `mini` | `npm run dev:h5` / `npm run dev:h5:test` | 开发或测试环境 H5 服务，端口默认 `9090` |
| `mini` | `npm run dev:mp-weixin` / `npm run dev:mp-weixin:test` | 持续编译至 `dist/dev/<环境>/mp-weixin/` |
| `mini` | `npm run build:h5:dev` / `npm run build:h5:test` / `npm run build:h5:prod` | `dist/build/<环境>/h5/` |
| `mini` | `npm run build:mp-weixin:dev` / `npm run build:mp-weixin:test` / `npm run build:mp-weixin:prod` | `dist/build/<环境>/mp-weixin/` |

移动端的目录后缀为 `dev`、`test`、`prod`。**不写后缀时，`dev:*` 使用开发环境，`build:*` 和 `upload:mp-weixin` 使用生产环境。** HBuilderX 和 IDEA 导入 `mini/`，源码清单在 `mini/src/`，输出位置以编译控制台为准。

### 微信上传

构建命令只生成本地文件。下面的预演在 `mini/` 目录执行，会重新构建测试包并输出目标目录、AppID、版本和描述，随后退出。

```powershell
npm run upload:mp-weixin:test -- --dry-run --version 1.2.1 --desc "测试构建"
```

实际上传前，核对可访问的 HTTPS API、微信 AppID、合法域名及当前登录账号。微信开发者工具需开启服务端口，可在 `mini/.env.local` 设置 `WECHAT_CLI_PATH`。移除 `--dry-run` 才会调用 CLI 上传开发版本，审核与正式发布仍在微信平台完成。详见[移动端多环境构建](doc/design/移动端多环境构建业务计划和实施.md)。

<a id="services"></a>

## 服务配置

<a id="database-upgrade"></a>

### 数据库升级

| 场景 | 操作 |
| --- | --- |
| 新建独立应用库 | 使用 [init.sql](doc/sql/init.sql) 一次。当前快照已包含工程改造增量 |
| 已有应用库 | 对比现有列、索引、关联关系与[变更脚本](doc/sql/change/)，先备份并执行对应的前置检查，只应用缺失的增量 |
| 旧结构升级 | 阅读[工程改造的建库与核验](doc/design/工程改造业务计划和实施.md#建库与核验)，特别检查字典关联、有效记录唯一键和字符排序规则 |
| 独立调度中心 | 如需自建，另行核对 XXL-JOB 版本和 [XXL-JOB.sql](doc/sql/XXL-JOB.sql)。该快照也会切库并删除同名表 |

`doc/sql/change/` 按业务保留变更历史，不能按文件名排序全量重放。应用启动和发布流水线均不会自动代执行这些增量。切换数据库时也要核对 Redis 实例与库号，避免沿用其他环境的会话和缓存。

### 文件存储

每个部署选择一种 `FILE_STORAGE_TYPE`，修改后重启。服务端根据权限分配对象键并签发临时凭据，入口为 `POST /common/uploadToken`。

| 类型 | 需要设置的变量 | 关键检查 |
| --- | --- | --- |
| `local` | `RUOYI_PROFILE`、`FILE_LOCAL_URL` | 公开目录与同级的 `<目录名>-private` 都要持久化。对外 URL 包含反向代理前缀 |
| `oss`，源码默认 | `OSS_REGION`、`OSS_BUCKET`、`OSS_DOMAIN`、`OSS_UPLOAD_DOMAIN`、`OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET` | 访问和上传域名按配置要求填写，不带协议与路径 |
| `minio` | `MINIO_ENDPOINT`、`MINIO_BUCKET`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`MINIO_REGION` | 使用客户端与服务端都能访问的 S3 API 地址，区域默认 `us-east-1` |
| `cos` | `COS_REGION`、`COS_BUCKET`、`COS_SECRET_ID`、`COS_SECRET_KEY` | 桶名包含 APPID 后缀 |

本地存储在 [`/common/storage/`](server/ruoyi-admin/src/main/java/com/ruoyi/web/controller/business/LocalFileController.java) 下提供 `upload`、`probe`、`read` 三个票据接口，公开附件使用 `/profile/`。对象存储需配好浏览器跨域及微信域名。切换存储不会搬迁旧文件或重写历史链接。迁移前先核对对象、业务引用和原地址，详见[文件资源中心与前端上传](doc/design/文件资源中心与前端上传业务计划和实施.md#切换文件存储)。

### 调度、日志与版本检测

| 功能 | 配置及行为 |
| --- | --- |
| 节假日 | `POST /system/holiday/detail` 读取年度日历，`POST /system/holiday/sync` 需要 `tool:calendar:sync` 权限并访问外部数据源。`HOLIDAY_URL` 可指定镜像 |
| XXL-JOB | 源码默认启用。无需调度时设 `XXL_JOB_ENABLED=false`。启用时配置 `xxl.job` 下的调度地址、执行器名称、回调地址、端口、令牌及日志目录。执行器默认端口 `9999`，[holidaySyncJob](server/ruoyi-framework/src/main/java/com/ruoyi/framework/config/XxlJobConfig.java) 同步当年和下一年 |
| 操作日志 | `OPER_LOG_MODE=async` 在本机异步投递。切换为 `rocketmq` 时配置 `OPER_LOG_NAME_SERVER` 和 `OPER_LOG_TOPIC`，按环境隔离主题。排查请求时可从响应头 `X-Trace-Id` 关联操作日志 |
| 变更审计 | 按业务记录字段变化和操作人。操作日志用于追踪调用，变更日志用于查看数据前后差异，查询受权限及数据范围约束 |
| 版本更新 | `POST /system/version` 优先使用服务构建时间，缺失时回退到 `ruoyi.version`。PC 和 H5 独立读取站点的 `version.json`，微信使用平台更新管理器。开发模式默认不轮询 |

<a id="development"></a>

## 接口与开发约定

### 会话和响应

业务查询和写入通常使用 `POST` 加 `application/json`。无参数的接口也按声明发送 `{}`。PC 和移动端分别通过 [Axios 封装](pc-web/src/utils/request.ts) 和 [uni.request 封装](mini/src/utils/request.ts) 处理令牌、会话失效和错误提示。

| 顺序 | 接口 | 请求与结果 |
| --- | --- | --- |
| 1 | `POST /captchaImage` | 发送 `{}`，读取 `data.captchaEnabled`。启用后使用同一次返回的 `img` 和 `uuid` |
| 2 | `POST /login` | 发送 `username`、`password`，按开关附上 `code` 和 `uuid`。成功后从 `data.token` 取令牌 |
| 3 | `POST /getInfo` | 携带 `Authorization: Bearer <token>` 和 `{}`，读取资料、角色、权限和密码提醒 |
| 4 | `POST /getRouters` | 获取当前账号的菜单路由。PC 生成动态路由，移动端匹配工作台入口 |
| 5 | `POST /logout` | 携带当前令牌并发送 `{}`，撤销会话 |

[普通响应 `R<T>`](server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/R.java) 包含 `code`、`msg`、`data`。[分页响应 `PageRes<T>`](server/ruoyi-common/src/main/java/com/ruoyi/common/core/page/PageRes.java) 的统计信息、提示和列表均在顶层。普通 JSON 业务成功码为数字 `200`，HTTP 状态码不能替代业务码判断。下载文件、对象存储直传等按各自协议处理。

例如，具备 `system:user:list` 权限的账号调用 `POST /system/user/list`，查询第一页的请求体可以写成下面这样。

```json
{
  "pageNum": 1,
  "pageSize": 10,
  "userName": "admin",
  "status": "0"
}
```

若当前数据范围内没有匹配记录，分页响应示例如下。

```json
{
  "code": 200,
  "message": "查询成功",
  "pageNum": 1,
  "pageSize": 10,
  "total": 0,
  "pages": 0,
  "data": []
}
```

- 分页从 `1` 开始，默认每页 `10` 条。普通分页上限为 `1000`，文件和变更日志另有限制。参考 [BasePageDto](server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/dto/BasePageDto.java) 和 [TypeScript 响应类型](shared/types/common.ts)。
- 字符串 ID 及行政区划代码从请求、路由到表单原样传递。避免数值转换造成精度损失或前导零丢失。
- 更新带乐观锁的数据时提交详情返回的 `version`。收到版本冲突后先刷新并核对更改。通用冲突码为 `100002`，地区冲突码为 `120009`，见[共享错误处理](shared/error-code.ts)。
- 服务启动后可在本机查看 [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) 和 [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs)。Apifox 的枚举取值和注释读取规则在 [.apifox-helper.properties](.apifox-helper.properties)。

### 跟踪一次用户列表查询

1. **页面与请求。** [PC 用户管理](pc-web/src/views/system/user/index.vue) 和[移动端工作台](mini/src/api/system/work.ts) 通过各自的客户端调用 [createUserApi](shared/api/system/user.ts) 中的 `listUser`。共享的 `http.query` 仍发送 POST。
2. **入口和权限。** [SysUserController](server/ruoyi-admin/src/main/java/com/ruoyi/web/controller/business/SysUserController.java) 校验 `system:user:list` 和 [SysUserListDto](server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/dto/SysUserListDto.java)，生成查询条件和分页对象。
3. **数据范围与查询。** [SysUserServiceImpl](server/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/SysUserServiceImpl.java) 通过 `@DataScope` 限定可见范围，调用 [SysUserMapper](server/ruoyi-system/src/main/java/com/ruoyi/system/mapper/SysUserMapper.java) 与 [SysUserMapper.xml](server/ruoyi-system/src/main/resources/mapper/SysUserMapper.xml)。
4. **响应和回显。** [SysUserConverter](server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/converter/SysUserConverter.java) 转换每条记录，`PageRes.from` 保留分页统计。前端按[用户类型](shared/types/system/user.ts) 读取结果。

### 新增业务时的检查顺序

1. 阅读 [AGENTS.md](AGENTS.md) 并选择对应的[开发规范](#references)。复用 `doc/design/` 下同一业务的计划和实施文档，按业务维护 `doc/sql/change/` 的增量 SQL。
2. 新表单列主键统一命名为 `id`，通常为 `VARCHAR(32)`，Java 用 `String`。引用列采用 `目标表名_id`，使用逻辑关联。既有复合键和六位地区代码保持原语义。已有表使用 `ALTER TABLE` 增量修改。
3. 按仓库规范使用 MyBatisCodeHelperPro MCP 生成实体、Mapper、XML 和业务骨架，区分生成代码与手写扩展。业务校验、数据范围、事务和持久化放在 Service，Controller 负责绑定、鉴权和响应。
4. 跨端契约先维护 [shared/types](shared/types/) 和 [shared/api](shared/api/)。共享模块用纯 TypeScript 接收请求客户端和状态，平台请求、文件读写和生命周期留在各端。共用表单、字典和列表逻辑优先查 [utils](shared/utils/)、[stores](shared/stores/) 与 [hooks](shared/hooks/)。
5. 核对菜单组件、权限标识、按钮与数据范围。PC 检查[权限路由](pc-web/src/store/modules/permission.ts)，移动端检查 [pages.json](mini/src/pages.json) 和[工作台登记表](mini/src/utils/constant.ts)。服务端必须独立校验权限。
6. 后端新增依赖时先检查 Spring Boot 和 Spring Cloud BOM。其他版本统一放到 [server/pom.xml](server/pom.xml) 的 `properties` 和 `dependencyManagement`。子模块只声明所需依赖、作用域、排除项等。插件版本也由父 POM 管理。

<a id="testing"></a>

## 测试与验收

### 日常检查

从仓库根目录运行。以下命令使用本地依赖，可分别执行。后端命令显式排除集成测试，前端命令不启动线上服务。

```powershell
mvn -f server/pom.xml "-Dtest=*Test,!*IntegrationTest,!*IT" "-Dsurefire.failIfNoSpecifiedTests=false" test

Push-Location pc-web
npx --no-install vue-tsc --noEmit
npm run test:unit
Pop-Location

npm --prefix mini run type-check
npm --prefix mini run test:unit

npm --prefix scripts/jenkins ci
npm --prefix scripts/jenkins test
```

后端测试报告位于 `server/ruoyi-admin/target/surefire-reports/`。PC 单测包含 [shared.ts](pc-web/tests/shared.ts) 和 [pages.ts](pc-web/tests/pages.ts)，移动端匹配 `tests/*.unit.mts`。Jenkins 脚本测试使用模拟的 SSH、Docker 和目标机，不能用其结果判断线上是否已部署。

### 三端产物检查

先确认本终端没有遗留开发用的 `VITE_APP_BASE_API` 或 `MINI_ENV`，并检查本地生产环境配置。下面的命令会更新各端 `dist` 下的产物，不会上传小程序。

```powershell
npm --prefix pc-web run build:prod
npm --prefix mini run build:h5:prod
npm --prefix mini run build:mp-weixin:prod

Push-Location pc-web
node --experimental-strip-types tests/assets.ts
Pop-Location

Push-Location mini
node tests/mp-weixin.mts
Pop-Location
```

[资源检查](pc-web/tests/assets.ts) 核对三端图片、字体、授权文件与版本清单。[微信宿主模拟](mini/tests/mp-weixin.mts) 默认离线加载生产包。页面布局、授权弹窗、文件选择和平台更新仍需在微信开发者工具与真机上验收。

### 隔离集成与浏览器回归

> **这些用例可能新增、修改或删除数据。** 使用可重建的本机 MySQL、独立 Redis、临时上传目录和专用测试账号。不要指向共享开发库、测试服或生产服务。测试完成后关闭专用终端，避免环境变量影响后续构建。

| 范围 | 入口和必要条件 |
| --- | --- |
| Java 集成测试 | [测试类目录](server/ruoyi-admin/src/test/java/com/ruoyi/)。JDBC 使用 `127.0.0.1` 和独立的非 `3306` 端口，Redis 主机也为 `127.0.0.1`，关闭 XXL-JOB，使用本地文件存储 |
| PC 浏览器 | [system/support.ts](pc-web/tests/system/support.ts)。准备 Chrome、`playwright-core`、`RUOYI_WEB`、`RUOYI_USER`、`RUOYI_PASS` 和 `RUOYI_ALLOW_WRITES=isolated`。在 `pc-web` 执行 `node --experimental-strip-types tests/system/catalog.ts` 等场景 |
| H5 浏览器 | [h5.mts](mini/tests/h5.mts)。单独构建 `/qa-api` 的临时产物，设置 `H5_TEST_DIST`、`H5_TEST_API`、`H5_TEST_USER`、`H5_TEST_PASSWORD`，在 `mini` 执行 `node tests/h5.mts` |
| PC 与 H5 联合 | [joint.ts](pc-web/tests/joint.ts)。两端连接同一套隔离服务，在 `pc-web` 执行 `node --experimental-strip-types tests/joint.ts` |
| 小程序请求模拟 | 使用上述回环服务和测试账号，在 `mini` 执行 `node tests/mp-weixin.mts --isolated` 才会实际转发请求 |

Java 集成测试按类读取以下开关。只将目标组的变量设为 `isolated`，再执行 `mvn -f server/pom.xml test`，核对报告中的实际执行数与跳过数。

| 变量 | 测试类 |
| --- | --- |
| `RUOYI_ENGINEERING_IT` | `EngineeringIntegrationTest`、`SystemCrudIntegrationTest` |
| `RUOYI_FILE_IT` | `FileMapperIntegrationTest` |
| `RUOYI_HOLIDAY_IT` | `HolidayPersistenceIntegrationTest` |
| `RUOYI_OPER_LOG_IT` | `OperLogIntegrationTest` |
| `RUOYI_REGION_IT` | `RegionMapperIntegrationTest` |

<a id="deployment"></a>

## 部署与回滚

### 发布前检查

- **接口网关。** PC 使用 HTML5 History 路由。站点要把前端页面路径回退到 `index.html`，API 和静态文件优先匹配各自的规则。H5 使用 Hash 路由。两个站点分别部署到独立静态根目录。
- **代理前缀。** 例如生产网关收到 `POST /prod-api/system/version`，应向后端发送 `POST /system/version`，保留请求体和鉴权头。移动端的完整 API 地址与本地存储的 `FILE_LOCAL_URL` 应从客户端视角核对。
- **资源和上传。** 确保 `index.html` 与 `version.json` 能及时更新，避免旧入口长期引用已替换的资源。用户 Excel 导入等 JSON 请求含 Base64，10 MiB 的原文件编码后约为 13.34 MiB，网关限额还要留出 JSON 开销。
- **环境隔离。** 核对数据库、Redis、令牌密钥、存储空间和任务地址。限制 Swagger、Druid、日志和配置文件的访问范围。保留独立、可写、可备份的附件与日志目录。

### Jenkins 多分支流水线

[Jenkinsfile](Jenkinsfile) 根据分支选择环境，拒绝 PR、标签和其他分支。

| Git 分支 | 目标环境 | PC 构建 | 移动端构建 | 发布确认 |
| --- | --- | --- | --- | --- |
| `test` | `test` | `build:stage` | `build:h5:test`、`build:mp-weixin:test` | 通过检查后部署 |
| `master` | `prod` | `build:prod` | `build:h5:prod`、`build:mp-weixin:prod` | 生产发布与回滚均需在 30 分钟内确认 |

1. 按 [Jenkins 发布手册](doc/design/Jenkins发布业务计划和实施.md) 准备 Linux 构建节点、工具、插件、SSH 凭据、主机公钥和飞书通知。Config File Provider 管理每个环境各 4 份配置及 2 份共用文件，[示例目录](scripts/jenkins/env-examples/) 提供模板。
2. 预检配置并运行发布工具测试。Java、PC、移动端并行执行各自的单测与构建。后端用 [package.mjs](scripts/jenkins/package.mjs) 选择单测，排除集成用例和指定的调度测试。前端由 [frontend.mjs](scripts/jenkins/frontend.mjs) 使用受管配置构建。
3. Jenkins 的后端 JAR 排除源码中的 Spring 环境文件。[Dockerfile](scripts/jenkins/Dockerfile) 把 JAR 和该环境的 `runtime.yml` 一起打进应用镜像。**镜像和历史归档含敏感配置**，必须限制读取权限。修改运行配置后需重新构建镜像。
4. [部署脚本](scripts/jenkins/deploy.mjs) 经 SSH 加载镜像，使用 [Compose](scripts/jenkins/compose.yaml) 运行后端，再分别替换 PC 与 H5 的静态目录。容器端口 `8080` 映射到宿主机回环地址，`uploadRoot`、`logRoot` 分别挂载到 `/home/ruoyi/uploads` 和 `/home/ruoyi/logs`。
5. 新发布记录版本并推送同环境的注释标签。微信包以 `mp-weixin.tar.gz` 归档供下载，**不会自动上传或发布到微信平台**。数据库变更单独处理。

### 发布后核验与恢复

分别从后端、PC 网关和移动端 API 调用 `POST /system/version`，核对三处的 `serverVersion`。检查 PC 和 H5 各自的 `version.json`，再验证登录、菜单、列表、附件读取和退出。两个前端独立构建，资源版本可以不同。

需要手动回滚时，在同一分支选择“历史版本回滚”和该环境的成功标签。流水线核对历史提交及归档，恢复原镜像与对应静态文件。**历史镜像会带回当时的 YAML**，应先确认凭据仍可用、数据库结构仍兼容。应用回滚不恢复数据库、上传文件或微信线上包。

<a id="troubleshooting"></a>

## 常见问题

| 现象 | 优先排查 |
| --- | --- |
| `mvn` 找不到或报 `release version 25 not supported` | 检查 `PATH`、`JAVA_HOME` 和 `mvn -version`。在 Windows 可直接使用 IDEA 自带 Maven 的 `bin/mvn.cmd` |
| Windows 打包提示 JAR 正被占用 | 确认当前 Java 进程是否在运行该 JAR。保留运行服务时，可在另一份独立工作目录构建 |
| 启动时加载字典或参数失败 | 核对实际生效的 Profile、主库连接、`ruoyi_template` 表结构、Redis 密码和库号。启动时就会加载缓存 |
| 本地启动后出现调度中心连接错误 | 不调试任务时确认 `XXL_JOB_ENABLED=false`，并检查 IDE 运行配置是否继承了终端变量 |
| 后端可访问，PC 返回 404 或 HTML | 直接调用版本接口，再检查 `/dev-api` 是否被剥离，测试和生产网关是否将 API 误转给前端页面 |
| H5 或微信仍在访问错误环境 | 检查终端的 `VITE_APP_BASE_API`、`MINI_ENV`、对应 `.env.*.local`、构建控制台与导入目录。排除 `.invalid` 和真机回环地址 |
| 登录成功却看不到菜单 | 依次核对 `/getInfo` 权限、`/getRouters` 返回树、组件路径和移动端登记。按钮权限和数据范围分别检查 |
| 上传成功但无法读取文件 | 核对当前存储空间、签名有效期、客户端可达的 URL、网关前缀及私有目录挂载，云端再查跨域与域名 |
| 页面反复提示更新 | 核对页面脚本和同一站点的 `version.json` 是否同批发布，多后端实例的构建版本是否一致 |
| 集成测试全部跳过 | 检查对应的 `RUOYI_*_IT`、回环 JDBC 地址、Redis 主机及隔离端口。查看 Surefire 报告区分跳过与通过 |

<a id="references"></a>

## 文档索引

| 主题 | 进一步阅读 |
| --- | --- |
| 工程与数据库 | [工程改造与验收](doc/design/工程改造业务计划和实施.md) · [系统表代码生成](doc/design/系统表代码生成业务计划和实施.md) · [SQL 目录](doc/sql/) |
| 后端接口 | [接口与后端规范](doc/design/若依接口与后端规范业务计划和实施.md) · [错误码](doc/design/错误码业务计划和实施.md) |
| 前端交互 | [通用前端基础设施](doc/design/通用前端基础设施业务计划和实施.md) · [表格筛选](doc/design/表格筛选业务计划和实施.md) · [视觉与交互](doc/design/企业后台视觉改造业务计划和实施.md) |
| 移动端 | [H5 工作台](doc/design/H5工作台业务计划和实施.md) · [多环境构建](doc/design/移动端多环境构建业务计划和实施.md) |
| 文件与日历 | [文件资源中心](doc/design/文件资源中心与前端上传业务计划和实施.md) · [阿里云 OSS](doc/design/阿里云OSS业务计划和实施.md) · [节假日日历](doc/design/节假日日历业务计划和实施.md) |
| 日志与审计 | [系统标识与调用日志](doc/design/系统标识与调用日志业务计划和实施.md) · [变更日志审计](doc/design/变更日志审计业务计划和实施.md) |
| 版本与运维 | [系统版本更新](doc/design/系统版本更新业务计划和实施.md) · [Jenkins 发布](doc/design/Jenkins发布业务计划和实施.md) |
| 仓库协作 | [项目开发规范](doc/design/项目开发规范技能业务计划和实施.md) · [后端](.agents/skills/ruoyi-backend/SKILL.md) · [数据库](.agents/skills/ruoyi-db-design/SKILL.md) · [MyBatis](.agents/skills/mybatis-code-helper/SKILL.md) · [前端](.agents/skills/ruoyi-frontend/SKILL.md) · [UI](.agents/skills/ruoyi-ui/SKILL.md) |

各业务文档保留历史决策和分阶段验证记录，排查当前行为时请以对应分支的代码、配置和实际部署版本为准。共享字体和图标的授权原文保存在 [shared/assets/licenses](shared/assets/licenses/) 中。
