# Jenkins 发布业务计划和实施

<!-- 实施日期 2026-12-28 -->

[根目录 Jenkinsfile](../../Jenkinsfile) 由 Jenkins 多分支任务执行。`test` 对应测试，`master` 对应生产。**每个环境的 MySQL、Redis、令牌和应用参数都在一份受管 YAML 中。Jenkins 将 YAML 和 JAR 一起打入应用镜像。** 前端使用 Jenkins 提供的公开变量构建。PC 和 H5 分别替换同一台服务器上的两个 `dist` 目录。

参考聆风 `master` 的 `301a5868` 及其根目录 `Jenkinsfile`，沿用分支、受管文件、历史归档、生产确认、注释标签和飞书通知。按本项目要求，所有发布、校验和恢复逻辑在 Jenkins 构建节点上运行。目标机只接收逐条系统命令、制品及配置数据，既不预装脚本，也不通过 SSH 标准输入执行脚本。项目未接入 Gitee 的 `.workflow` 或 `scripts/ci`。

## 流程图

```mermaid
flowchart TD
    A[多分支 Jenkins] --> B{可信分支}
    B -->|其他分支、PR、标签| Z[跳过]
    B -->|test 测试或 master 生产| C[检出代码并运行发布工具单测]
    C --> D[读取 Jenkins Managed files 和凭据<br/>校验环境、目录及配置摘要]
    D --> E{发布方式}
    E -->|新版本| F[并行构建]
    F --> G[共用 Maven 仓库加锁<br/>Java 单测、无环境配置的可执行 JAR]
    F --> H[PC 单测、类型检查、构建]
    F --> I[移动端单测、类型检查<br/>构建 H5 和小程序]
    I --> W[小程序仅在 Jenkins 单独归档]
    G --> D1[Jenkins 从配置中心再次读取后端 YAML<br/>将 JAR 和 YAML 构建成 Java 应用镜像]
    D1 --> J[导出镜像并与 Compose、PC、H5 一起私有归档<br/>核对版本和 SHA256]
    H --> J
    I --> J
    E -->|历史回滚| K[核验同环境成功归档和注释标签<br/>复用历史镜像及其中的 YAML]
    J --> L{生产环境}
    K --> L
    L -->|是| M{30 分钟内人工确认}
    M -->|取消或超时| X[不发布]
    M -->|确认| N[重新核对受管文件摘要]
    L -->|否| N
    N --> O[Jenkins SSH Agent 连接目标机<br/>核验目录、旧版本及容器]
    O --> P[传输归档并校验<br/>docker image load 导入应用镜像]
    P --> Q[Compose 启动 Java<br/>检查容器状态和本次 Spring 启动日志]
    Q -->|成功| R[替换 PC 的 webRoot]
    R -->|成功| S[替换 H5 的 h5Root]
    Q -->|失败| T[恢复已更换的目录和上一版容器<br/>首次发布撤销本次变更]
    R -->|失败| T
    S -->|失败| T
    S -->|成功| U[记录当前版本并清理临时文件<br/>新构建标记成功并推送注释标签]
    U --> V[飞书通知]
    T --> V
    X --> V
```

构建、配置校验和部署前检查失败时中止。CI/CD 测试范围只有单元测试。容器启动判断只看进程状态和本次启动日志，无业务接口请求、集成测试、浏览器测试、SQL、定时任务或小程序上传。PC 和 H5 只更新静态文件，不上传腾讯云，不管理 Web 服务。

## 环境变量与配置来源

在 Jenkins 的 Config File Provider 创建 **10 份 Custom file**。测试和生产各 4 份，另有 2 份共用文件。表中列出了所需 ID，流水线设置 `replaceTokens: false`。不要把填有真实凭据的文件提交到 Git。

| 用途 | 测试文件 ID | 生产文件 ID | 格式和示例 |
| --- | --- | --- | --- |
| 后端运行配置 | `ruoyi-test-backend-env` | `ruoyi-prod-backend-env` | [完整 YAML 模板](../../scripts/jenkins/env-examples/runtime.yml.example)，每个环境复制一份 |
| PC 公开配置 | `ruoyi-test-pc-web-env` | `ruoyi-prod-pc-web-env` | [测试](../../scripts/jenkins/env-examples/pc-web.test.env.example) · [生产](../../scripts/jenkins/env-examples/pc-web.prod.env.example) |
| H5 和微信小程序公开配置 | `ruoyi-test-mini-env` | `ruoyi-prod-mini-env` | [测试](../../scripts/jenkins/env-examples/mini.test.env.example) · [生产](../../scripts/jenkins/env-examples/mini.prod.env.example) |
| 目标机和部署路径 | `ruoyi-test-deploy` | `ruoyi-prod-deploy` | [测试 JSON](../../scripts/jenkins/env-examples/deploy.test.json.example) · [生产 JSON](../../scripts/jenkins/env-examples/deploy.prod.json.example) |
| Java 基础镜像、共享 Maven 缓存和归档目录 | `ruoyi-build` | 同一份 | [构建路径 JSON](../../scripts/jenkins/env-examples/build.json.example) |
| SSH 主机公钥 | `ruoyi-known-hosts` | 同一份 | 经核实的 OpenSSH known_hosts 内容，包含部署主机和使用 SSH 的 Git 主机。非标准端口写作 `[主机]:端口` |

Jenkins Credentials 中配置 `ruoyi-test-ssh`、`ruoyi-prod-ssh` 两份 SSH Username with private key，以及 `ruoyi-feishu-webhook` 一份 Secret text。部署步骤通过 Jenkins SSH Agent 插件的 `sshagent` 绑定对应凭据，Node.js 调用系统 `ssh` 并继承 `SSH_AUTH_SOCK`。用户名取自部署 JSON。SSH 严格核对 `ruoyi-known-hosts`，不指定磁盘私钥。Git 使用多分支任务绑定的 SCM 凭据，需有读仓库和推送注释标签权限。

### 后端配置

- 在同一份 YAML 中配置 `spring.datasource.druid.master`、可选从库、`spring.data.redis`、`token.secret`、存储、日志、MyBatis、登录策略等。将 `spring.config.activate.on-profile` 设为 `test` 或 `prod`。替换所有 `REPLACE_` 参数，敏感字符串用引号包围，密钥按环境隔离。
- 数据库地址和缓存地址从 Java 容器视角填写。模板 MySQL 使用 `sslMode=VERIFY_IDENTITY`，需要 JVM 信任服务端证书且主机名匹配。默认使用宿主机本地附件存储，`storage.local-url` 与移动端完整 HTTPS API 相同。示例关闭 XXL-JOB。
- [Maven 打包](../../scripts/jenkins/package.mjs) 从干净 Git 副本排除 Spring 环境文件，[归档工具](../../scripts/jenkins/release.mjs) 拒绝携带 Spring 环境配置的 JAR。测试只用模拟依赖，无需向 Maven 提供数据库和 Redis 连接信息。
- [配置预检](../../scripts/jenkins/config.mjs) 和 [YAML 校验](../../scripts/jenkins/runtime-config.mjs) 在 Jenkins 构建节点执行。Groovy 只接收公开字段和摘要。[构建脚本](../../scripts/jenkins/image.mjs) 在私有临时目录中放入 [Dockerfile](../../scripts/jenkins/Dockerfile)、`ruoyi-admin.jar` 和 Jenkins 提供的 `runtime.yml`。构建镜像 `ruoyi-backend:<发布标签>`，标记环境和提交，导出后清除临时目录和本地镜像标签。
- 容器通过 `SPRING_CONFIG_LOCATION=file:/app/runtime.yml` 读取镜像内的配置。服务器无需预存或单独接收 JAR 和 YAML。更新运行配置后重新构建镜像。
- **镜像及历史归档中包含数据库、Redis 和令牌密钥。** 能读取镜像的人也能取出这些值。仅向可信任务和运维人员开放配置中心、Docker 引擎和构建缓存、归档目录及目标机。版本目录权限为 `0700`，发布包权限为 `0600`。应用镜像不上推公共仓库，Jenkins 可下载的构建产物只包含小程序包。

### PC、H5 和小程序

[前端构建](../../scripts/jenkins/frontend.mjs) 只放行公开变量，在不含仓库 `.env*` 的临时源码副本执行，并隔离节点残留的 Vite、uni-app 和凭据变量。仓库内的本地开发配置继续保留。测试 PC 使用 `staging` 和 `/stage-api`，生产 PC 使用 `production` 和 `/prod-api`。移动端分别使用 `test` 和 `production`，填写同路径的完整 HTTPS 地址。

PC 受管文件含标题、模式、API 和压缩选择。移动端受管文件含标题、模式、API、公开微信 AppID、官网、隐私政策和用户协议地址。替换样例域名和 AppID。小程序仅生成 `mp-weixin.tar.gz` 供 Jenkins 下载。前端配置不能填写数据库口令、存储密钥或微信 AppSecret。

## 构建节点与目标机

1. Jenkins 创建 Git 多分支任务，入口 `Jenkinsfile`，只发现可信 `test`、`master`，关闭 PR 与标签发现。未创建的分支不会出现任务。扫描可能自动触发构建。
2. 插件包括 Pipeline、Multibranch、Git、Git Parameter、Config File Provider、Credentials Binding、SSH Agent、NodeJS、Docker Commons、JUnit、Timestamper、Pipeline Utility Steps、HTTP Request。Linux 构建节点标签为 `ruoyi`。直接使用 Jenkins 全局工具 `jdk25`、`maven`、`node` 和 `docker`，Git 工具名为 `Default`。示例环境使用 JDK 25、Maven 3.9、Node.js 24.11+ 和 npm。节点需可用 Docker 引擎、OpenSSH 和 `flock`。
3. 共用文件 `ruoyi-build` 指定 `javaBaseImage`、`mavenRepository` 和 `archiveRoot`。示例基础镜像为 `eclipse-temurin:25-jre`，可指定可信仓库及摘要。Maven 仓库和私有归档使用工作区外的两个独立绝对路径。测试和生产共用同一个 Maven 仓库，写入时加文件锁。多节点需能访问同一份支持文件锁的持久目录。
4. 目标机需要 Linux、SSH、GNU 文件工具、tar、gzip、Docker 和 Compose V2。使用有 Docker 权限的非 root 发布账号。镜像由 Jenkins 导出并传输，目标机使用 `docker image load`，无需拉取或构建镜像。构建和运行平台的系统与架构应匹配。
5. 发布账号应能写入环境目录 `<root>/<target>`、两个静态目录的父目录、宿主机上传目录和日志目录。上述路径彼此隔离，测试和生产分开。目标机无需预放任何项目配置或脚本，也无需为流水线配置 Web 服务。

### PC 和 H5 目录

| 构建产物 | 同一台服务器上的部署目录 | 测试环境示例 |
| --- | --- | --- |
| `pc-web/dist/` | `webRoot` | `/var/www/ruoyi-pc-test` |
| `mini/dist/build/<target>/h5/` | `h5Root` | `/var/www/ruoyi-h5-test` |

两个路径均指向各自的静态文件根目录，里面直接是 `index.html`。支持首次创建、空目录和已有前端目录。为避免误覆盖，遇到软链接或不含 `index.html` 的非空目录会停止。不要在这两个目录内放业务数据。Jenkins 先把新版文件放在各自父目录下，Java 启动后依次替换两个目录，成功后删除旧文件。两次替换之间可能短暂出现前后版本不一致。

### 宿主机目录

[Compose](../../scripts/jenkins/compose.yaml) 只绑定两个可写宿主机目录，均禁用自动创建路径。容器以发布账号 UID/GID 运行。发布和回滚不清空数据或日志。

| 宿主机路径 | 容器路径 | 内容 |
| --- | --- | --- |
| `uploadRoot` | `/home/ruoyi/uploads` | 公开和私有附件 |
| `logRoot` | `/home/ruoyi/logs` | 应用日志 |

## 发布、回滚与核查

- [SSH 传输](../../scripts/jenkins/ssh.mjs) 校验主机公钥，在同一台服务器复用受控连接。每次发送一个系统命令和独立转义的参数。文件写入用 `install` 建立受限文件后通过 `dd` 写入数据。目标机不需要 Node.js、Python、项目源代码或发布脚本。
- [部署逻辑](../../scripts/jenkins/deploy.mjs) 在 Jenkins 上检查目录、容器归属、镜像 ID、提交、环境、用户、端口和宿主机绑定。首次发布若已有同名 Compose 项目容器会中止。旧版只接受唯一、归属正确的运行中或已停止容器。Java 容器替换可能短暂中断。
- 归档目录为 `<archiveRoot>/<target>/<tag>`。发布包只含应用镜像、Compose 和两份静态文件。生产需在 30 分钟内确认，确认后重新读取受管配置并核对摘要。配置变更后需重新构建。
- **手动回滚**选择同环境成功标签。核对归档摘要、注释标签指向的提交、PC 和移动 API 及 Compose 模板。后端使用历史镜像内的 YAML，前端使用历史静态文件。若旧口令已经失效，需使用有效配置重新构建。小程序不会自动变更。
- **失败恢复**由 Jenkins 还原本次已替换的静态目录，再按上次部署快照启动原镜像。首发失败则停止新容器。保留旧镜像用于恢复。`current` 只记录后端部署版本。成功记录、标签或通知失败时告警，不自动撤销已生效的发布。
- 若连接中断，Jenkins 尝试核实切换结果。构建进程被强杀、SSH 持续失联或恢复失败时，目标机没有自治恢复脚本。检查 Jenkins 日志、`.deploy.lock/owner`、`current`、实际容器和两个静态目录旁的 `.jenkins-<编号>` 临时目录。恢复一致后再清理遗留锁或备份。

## 本地验证记录

<!-- 实施日期 2026-12-28 -->

- 在 `scripts/jenkins` 执行 `npm ci --ignore-scripts --no-audit --no-fund` 和 `npm test`。Windows 和 Linux 上均通过 85 项发布工具单元测试，覆盖受管文件、前端构建、镜像打包、SSH Agent 绑定规则、两份 dist 的替换与失败恢复、归档及回滚。单测使用命令替身。
- 独立源码副本去除 Spring 配置后，Java 55 项单测和可执行 JAR 打包通过。分别完成测试、生产的 PC、H5 和微信小程序离线构建。Groovy 语法和本地测试、生产两份 Compose 渲染检查通过，均仅含上传和日志两个目录绑定。
- 本地 Docker 用实际 JAR 和模拟 YAML 构建、导出、重新加载应用镜像。核对镜像 ID、提交、环境和入口，从未启动的容器取出两个文件，比对内容一致。未启动 Java 服务。
- 使用实际应用镜像、模拟受管配置和最小静态文件，在临时目录完成发布包归档、内容检查、成功标记和历史版本核验。包内没有单独的 JAR 或后端 YAML。通过 `ssh -G` 离线核对主机公钥检查及禁用磁盘私钥的设置。
- 在 Linux 临时目录用实际文件命令替换两份 dist，确认嵌套文件、过期文件清理和权限。模拟第二份替换失败后两份原目录均恢复。此项使用 SSH 和容器操作替身。
- 未在真实 Jenkins 控制器创建配置或启动任务，未连接真实发布主机、数据库、微信或飞书，未发布。
