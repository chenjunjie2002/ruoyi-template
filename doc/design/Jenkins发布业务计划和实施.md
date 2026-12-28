# Jenkins 发布业务计划和实施

<!-- 实施日期 2026-12-28 -->

[根目录 Jenkinsfile](../../Jenkinsfile) 由 Jenkins 多分支任务执行。`test` 对应测试，`master` 对应生产。**每个环境只有一份后端运行文件，MySQL、Redis、令牌和应用参数放在一起。** PC、H5 和小程序的公开构建配置也来自 Jenkins Managed files。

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
    G --> J[归档 JAR、Compose、PC、H5<br/>核验内容和 SHA256]
    H --> J
    I --> J
    E -->|历史回滚| K[核验同环境成功归档<br/>远端注释标签、提交、API 和 SHA256]
    J --> L{生产环境}
    K --> L
    L -->|是| M{30 分钟内人工确认}
    M -->|取消或超时| X[不发布]
    M -->|确认| N[再次读取配置并比对摘要]
    L -->|否| N
    N --> O[Jenkins 加锁，逐条 SSH 检查同一台服务器<br/>宿主机目录、镜像、旧版本、Nginx 入口]
    O --> P[分别传制品、后端 YAML 和 Nginx 配置<br/>核对摘要、权限和四处绑定挂载]
    P --> Q[启动 Java 容器<br/>核对当前进程和 Spring 启动日志]
    Q -->|成功| R[安装双站点配置<br/>nginx -t 通过后 reload]
    R -->|成功| S[原子切换 current<br/>PC 和 H5 目录同时生效]
    Q -->|失败| T[Jenkins 恢复原站点配置及后端<br/>首发撤销本次新增项]
    R -->|失败| T
    S -->|切换失败| T
    S -->|成功| U[清理临时文件<br/>新构建标记成功并推送注释标签]
    U --> V[飞书通知]
    T --> V
    X --> V
```

构建、配置校验和部署前检查失败时中止。CI/CD 测试范围只有单元测试。容器启动判断只看进程状态和本次启动日志，无业务接口请求、集成测试、浏览器测试、SQL、定时任务或小程序上传。PC 和 H5 只发布到同一台 Nginx 的两个目录，不上传腾讯云。

## 环境变量与配置来源

在 Jenkins 的 Config File Provider 创建 **12 份 Custom file**。测试和生产各 5 份，另有 2 份共用文件。ID 必须与表中一致。全部设置 `replaceTokens: false`，保留 YAML 文本及 Nginx 自身的变量。不要把填有真实凭据的文件提交到 Git。

| 用途 | 测试文件 ID | 生产文件 ID | 格式和示例 |
| --- | --- | --- | --- |
| 后端运行配置 | `ruoyi-test-backend-env` | `ruoyi-prod-backend-env` | [完整 YAML 模板](../../scripts/jenkins/env-examples/runtime.yml.example)，每个环境复制一份 |
| PC 公开配置 | `ruoyi-test-pc-web-env` | `ruoyi-prod-pc-web-env` | [测试](../../scripts/jenkins/env-examples/pc-web.test.env.example) · [生产](../../scripts/jenkins/env-examples/pc-web.prod.env.example) |
| H5 和微信小程序公开配置 | `ruoyi-test-mini-env` | `ruoyi-prod-mini-env` | [测试](../../scripts/jenkins/env-examples/mini.test.env.example) · [生产](../../scripts/jenkins/env-examples/mini.prod.env.example) |
| 目标机和部署路径 | `ruoyi-test-deploy` | `ruoyi-prod-deploy` | [测试 JSON](../../scripts/jenkins/env-examples/deploy.test.json.example) · [生产 JSON](../../scripts/jenkins/env-examples/deploy.prod.json.example) |
| 两个站点的 Nginx 配置 | `ruoyi-test-nginx` | `ruoyi-prod-nginx` | [站点模板](../../scripts/jenkins/env-examples/nginx.conf.example)，每个环境一份 |
| 共享 Maven 缓存和归档目录 | `ruoyi-build` | 同一份 | [构建路径 JSON](../../scripts/jenkins/env-examples/build.json.example) |
| SSH 主机公钥 | `ruoyi-known-hosts` | 同一份 | 经核实的 OpenSSH known_hosts 内容，包含部署主机和使用 SSH 的 Git 主机。非标准端口写作 `[主机]:端口` |

Git 认证使用多分支任务绑定的 SCM 凭据。Jenkins Credentials 中配置 `ruoyi-test-ssh`、`ruoyi-prod-ssh` 两份 SSH Username with private key，以及 `ruoyi-feishu-webhook` 一份 Secret text。SSH 用户名与部署 JSON 一致。发布用的 SCM 凭据需要读仓库和推送注释标签权限。

### 后端配置

- 在同一份 YAML 中配置 `spring.datasource.druid.master`、可选从库、`spring.data.redis`、`token.secret`、存储、日志、MyBatis、登录策略等。将 `spring.config.activate.on-profile` 设为 `test` 或 `prod`。替换所有 `REPLACE_` 参数，敏感字符串用引号包围，密钥按环境隔离。
- 数据库地址和缓存地址从 Java 容器视角填写。模板 MySQL 使用 `sslMode=VERIFY_IDENTITY`，需要 JVM 信任服务端证书且主机名匹配。默认使用宿主机本地附件存储，`storage.local-url` 与移动端完整 HTTPS API 相同。示例关闭 XXL-JOB。
- [Maven 打包](../../scripts/jenkins/package.mjs) 从干净 Git 副本排除 Spring 环境文件，[归档工具](../../scripts/jenkins/release.mjs) 拒绝携带 Spring 环境配置的 JAR。测试只用模拟依赖，无需向 Maven 提供数据库和 Redis 连接信息。
- [配置预检](../../scripts/jenkins/config.mjs) 和 [YAML 校验](../../scripts/jenkins/runtime-config.mjs) 在构建节点执行。Groovy 只接收公开字段和摘要。部署时另行传送配置，安装为版本私有目录的 `runtime.yml`，权限 `0600`。容器使用 `SPRING_CONFIG_LOCATION=file:/app/runtime.yml`。运行配置不进入 JAR、静态站点或 Jenkins 发布归档。
- 有权限查看 Managed files 的人员可以读取其中的密码。只对可信任务和运维人员开放受管文件、任务配置、构建节点及脚本修改权限。运行机的配置快照也需按敏感资料管理。

### PC、H5 和小程序

[前端构建](../../scripts/jenkins/frontend.mjs) 只放行公开变量，在不含仓库 `.env*` 的临时源码副本执行，并隔离节点残留的 Vite、uni-app 和凭据变量。仓库内的本地开发配置继续保留。测试 PC 使用 `staging` 和 `/stage-api`，生产 PC 使用 `production` 和 `/prod-api`。移动端分别使用 `test` 和 `production`，填写同路径的完整 HTTPS 地址。

PC 受管文件含标题、模式、API 和压缩选择。移动端受管文件含标题、模式、API、公开微信 AppID、官网、隐私政策和用户协议地址。替换样例域名和 AppID。小程序仅生成 `mp-weixin.tar.gz` 供 Jenkins 下载。前端配置不能填写数据库口令、存储密钥或微信 AppSecret。

## 构建节点与目标机

1. Jenkins 创建 Git 多分支任务，入口 `Jenkinsfile`，只发现可信 `test`、`master`，关闭 PR 与标签发现。未创建的分支不会出现任务。扫描可能自动触发构建。
2. Jenkins 需要 Pipeline、Multibranch、Git、Git Parameter、Config File Provider、Credentials Binding、SSH Agent、NodeJS、JUnit、Timestamper、Pipeline Utility Steps、HTTP Request。全局工具名为 `jdk25`、`maven`、`node`、`Default`。Linux 节点标签为 `ruoyi`，准备 JDK 25、Maven 3.9、Node.js 24.11+、npm、Git、OpenSSH 和 `flock`。
3. `ruoyi-build` 的 `mavenRepository` 和 `archiveRoot` 使用工作区外的两个独立绝对路径。测试和生产共享同一份 Maven 仓库，同一把文件锁串行写入。多节点须能访问同一份支持文件锁的持久目录。归档根的第二把锁保护两个分支的 Nginx 更新。单次构建上限 120 分钟。
4. 目标机只需具备 Linux、SSH、GNU 文件工具、tar、gzip、Docker、Compose V2、Nginx、sudo 及指定摘要的 Java 25 运行镜像。容器以部署账号 UID/GID 运行，禁止镜像声明额外数据卷。镜像不自动拉取。保留上个版本的镜像供恢复使用。
5. 准备可写的空环境根目录 `<root>/<target>`、两个站点的父目录和宿主机上传、日志目录。发布账号使用非 root 用户，需要 Docker 权限，Nginx 工作进程可穿过静态站点父目录。上述路径不得借助额外链接跳转。站点、数据和发布区路径不得重合或互相嵌套。实际站点入口、版本目录、配置和发布锁由 Jenkins 管理。

### 首次接入 Nginx

**服务器无需预先放置本项目的站点配置、后端配置、Compose 文件或任何发布脚本。** 使用现有 Nginx 的基础安装，主配置需加载 `/etc/nginx/conf.d/*.conf`，并由有权读取私有配置的主进程执行重载。无需提前创建本站的 server 块或两个站点软链。

- 在 Jenkins 站点模板中替换 `REPLACE_WEB_DOMAIN`，保留 `@@WEB_ROOT@@`、`@@H5_ROOT@@`、`@@API_PREFIX@@`、`@@HTTP_PORT@@` 和 `@@MOBILE_HOST@@`。Jenkins 读取部署 JSON 和两份前端配置后填入这些值。示例使用 PC 独立域名、H5 与移动 API 同域，两个站点分目录。示例监听 80 端口，假设 HTTPS 由保留 Host 的上游网关终止。由本站终止 TLS 时，请在受管模板中配置相应证书路径及监听方式。
- [Nginx 控制逻辑](../../scripts/jenkins/nginx.mjs) 首次创建 `/etc/nginx/conf.d/ruoyi-<target>.conf`，指向 `<root>/<target>/nginx-active.conf`，再指向当前版本的 `private/nginx.conf`。更新前验证既有链接归属。拒绝覆盖同名文件或不属于本项目的链接。
- 发布账号需能以 `sudo -n` 运行 `nginx -t`、`nginx -s reload`，以及仅对本环境指定入口执行 `ln -sT -- <环境根>/nginx-active.conf /etc/nginx/conf.d/ruoyi-<target>.conf` 和 `rm -- /etc/nginx/conf.d/ruoyi-<target>.conf`。后两条用于首次接入和首次失败撤销。限制授权路径和参数，受管 Nginx 模板只允许高权限运维人员修改。
- PC 的 `webRoot` 指向 `current/web`，H5 的 `h5Root` 指向 `current/h5`。两者位于同一主机，允许不同父目录。Java 启动、站点配置检查和重载均成功后，通过一次替换 `current` 同时切换两站。

### 宿主机目录

[Compose](../../scripts/jenkins/compose.yaml) 使用四处 `type: bind`，均禁止自动创建宿主机路径。环境目录、上传和日志在测试与生产之间隔离。发布与回滚不会删除上传数据或日志。

| 宿主机路径 | 容器路径 | 权限 |
| --- | --- | --- |
| `uploadRoot` | `/home/ruoyi/uploads` | 读写，含 `public` 和 `public-private` |
| `logRoot` | `/home/ruoyi/logs` | 读写 |
| 版本 `private/ruoyi-admin.jar` | `/app/ruoyi-admin.jar` | 只读 |
| 版本 `private/runtime.yml` | `/app/runtime.yml` | 只读 |

## 发布、回滚与核查

- [SSH 传输](../../scripts/jenkins/ssh.mjs) 校验主机公钥，在同一台服务器复用受控连接。每次发送一个系统命令和独立转义的参数。文件写入用 `install` 建立受限文件后通过 `dd` 写入数据。目标机不需要 Node.js、Python、项目源代码或发布脚本。
- [部署逻辑](../../scripts/jenkins/deploy.mjs) 在 Jenkins 上检查目录、容器归属、镜像摘要、用户、回环端口、运行参数和绑定挂载。首次发布若发现同名 Compose 项目已有容器会中止。旧版只接受唯一、归属正确的运行中或已停止容器。Java 容器替换可能短暂中断。
- 归档目录为 `<archiveRoot>/<target>/<tag>`。发布包只含 PC、H5 静态文件、JAR 和受信任的 Compose 模板。生产需在 30 分钟内确认，确认后重新读取全部受管配置并核对摘要。变更后需重新构建。
- **手动回滚**选择同环境成功标签。核对归档摘要、注释标签指向的提交、PC 和移动 API 及 Compose 模板。静态站点沿用历史构建时的公开配置，使用当前受管的后端和 Nginx 配置。小程序不会自动变更。历史 Compose 与当前模板不同时，需先审核兼容性。
- **失败恢复**由 Jenkins 重新应用上个版本的 Nginx 配置、容器参数和后端配置快照。首发失败尝试停掉候选容器并撤销本次入口。成功版本保留 `private` 目录供恢复，运行文件和站点文件权限为 `0600`，不对外提供。成功记录、标签或通知失败时会告警，不自动撤销已生效的发布。
- 若连接中断，Jenkins 尝试重新核对 `current` 的实际指向。构建进程被强杀、SSH 持续失联或恢复失败时，目标机没有自治恢复脚本。先检查 Jenkins 日志、`.deploy.lock/owner`、`current`、`nginx-active.conf`、候选版本私有目录和实际容器。确认没有并发发布并恢复到一致状态后再处理遗留锁、临时目录或旧版快照。不要删除仍被使用的目录和镜像。

## 本地验证记录

<!-- 实施日期 2026-12-28 -->

- Jenkins 工具使用单独的 `package-lock.json`。在 `scripts/jenkins` 执行 `npm ci --ignore-scripts --no-audit --no-fund` 和 `npm test`。Node.js 发布工具共 84 项单测，覆盖受管配置、敏感信息隔离、三端构建规则、单命令传输、双站点、容器恢复、归档和历史回滚。SSH、Git 写入、提权、Nginx 及 Docker 发布操作使用替身。另用本地 Linux 临时目录核验 `install` 和 `dd` 的字节传输及文件权限。
- 独立源码副本去除 Spring 配置后，Java 55 项单测与可执行 JAR 打包通过。分别完成测试、生产的 PC、H5 和微信小程序离线构建。使用实际 JAR 和静态产物、示例提交号及成功标记完成离线归档和回滚核验。Groovy 语法及本地 `docker compose config` 四处绑定检查通过。
- 未在真实 Jenkins 控制器创建配置或启动任务，未连接真实发布主机、数据库、微信或飞书，未发布。以上仅为本地验证结果。
