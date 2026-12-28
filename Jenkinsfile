// Multibranch Pipeline。分支决定环境，回滚复用原产物和提交。
def target() {
    if (env.CHANGE_ID || env.TAG_NAME) return null
    return [test: 'test', master: 'prod'][env.BRANCH_NAME]
}

// 每个作用域只绑定当前步骤需要的文件，变量始终保存临时路径。
def managedFile(String id, String variable) {
    return configFile(fileId: "ruoyi-${id}", variable: variable, replaceTokens: false)
}

def projectEnv(String project, String variable) {
    return managedFile("${env.TARGET}-${project}-env", variable)
}

def withManagedFiles(List files, Closure action, int index = 0) {
    if (index == files.size()) {
        action()
        return
    }
    configFileProvider([files[index]]) {
        withManagedFiles(files, action, index + 1)
    }
}

def withReleaseConfig(Closure action) {
    withManagedFiles([
        managedFile('build', 'BUILD_CONFIG'),
        managedFile('known-hosts', 'KNOWN_HOSTS'),
        managedFile("${env.TARGET}-deploy", 'DEPLOY_CONFIG'),
        projectEnv('backend', 'RUNTIME_FILE'),
        projectEnv('pc-web', 'PC_ENV_FILE'),
        projectEnv('mini', 'MINI_ENV_FILE'),
        managedFile("${env.TARGET}-nginx", 'NGINX_FILE')
    ], action)
}

def withRepoAuth(Closure action) {
    if (env.REPO_URL.startsWith('https://')) {
        withCredentials([gitUsernamePassword(credentialsId: env.REPO_KEY, gitToolName: 'Default')]) {
            action()
        }
    } else {
        configFileProvider([managedFile('known-hosts', 'KNOWN_HOSTS')]) {
            sshagent(credentials: [env.REPO_KEY]) {
                withEnv(['GIT_SSH_COMMAND=ssh -F /dev/null -o IdentityFile=none -o BatchMode=yes -o StrictHostKeyChecking=yes -o UserKnownHostsFile="$KNOWN_HOSTS"']) {
                    action()
                }
            }
        }
    }
}

def buildFrontend(String project) {
    dir(project) {
        String install = fileExists('package-lock.json') ? 'npm ci' : 'npm install --no-package-lock'
        sh label: "${project} 安装依赖", script: "${install} --prefer-offline --no-audit --no-fund"
        sh label: "${project} 类型检查", script: project == 'mini' ? 'npm run type-check' : './node_modules/.bin/vue-tsc --noEmit'
        sh label: "${project} 单测", script: 'npm run test:unit'
    }
    String fileVariable = project == 'mini' ? 'MINI_ENV_FILE' : 'PC_ENV_FILE'
    configFileProvider([projectEnv(project, fileVariable)]) {
        sh label: "${project} 使用受管环境文件构建", script: "node scripts/jenkins/frontend.mjs build ${project}"
    }
}

def notifyFeishu() {
    String result = currentBuild.currentResult
    String status = [SUCCESS: '成功', FAILURE: '失败', ABORTED: '已取消', UNSTABLE: '有告警'][result] ?: result
    String color = [SUCCESS: 'green', FAILURE: 'red', UNSTABLE: 'orange'][result] ?: 'grey'
    String title = "若依 · ${env.TARGET == 'prod' ? '生产' : '测试'} · ${params['操作类型']}${status}"
    String details = """**分支** ${env.BRANCH_NAME}　**构建** #${env.BUILD_NUMBER}
**版本** ${env.RELEASE_TAG ?: '未生成'}　**提交** ${env.REVISION?.take(10) ?: '未检出'}
**阶段** ${env.STEP_NAME ?: '检出'}　**发布** ${env.RELEASE_STATUS ?: '未开始'}
**标签** ${env.TAG_STATUS ?: '未推送'}　**耗时** ${currentBuild.durationString.replace(' and counting', '')}
[查看构建日志](${env.BUILD_URL}console)"""
    def card = [header: [template: color, title: [tag: 'plain_text', content: title]],
                elements: [[tag: 'markdown', content: details]]]
    String payload = writeJSON(returnText: true, json: [msg_type: 'interactive', card: card])
    withCredentials([string(credentialsId: 'ruoyi-feishu-webhook', variable: 'FEISHU_WEBHOOK')]) {
        def response = httpRequest(url: env.FEISHU_WEBHOOK, httpMode: 'POST', contentType: 'APPLICATION_JSON',
            requestBody: payload, timeout: 20, quiet: true, consoleLogResponseBody: false, validResponseCodes: '200')
        def body = readJSON(text: response.content, returnPojo: true)
        if ((body.code != null ? body.code : body.StatusCode) != 0) error('飞书机器人未确认收到通知')
    }
}

pipeline {
    agent { label 'ruoyi' }
    tools {
        jdk 'jdk25'
        maven 'maven'
        nodejs 'node'
    }
    options {
        skipDefaultCheckout(true)
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 120, unit: 'MINUTES')
    }
    parameters {
        choice(name: '操作类型', choices: ['构建并发布', '历史版本回滚'], description: '全量更新 Java、PC、H5。小程序仅构建归档')
        gitParameter(name: '回滚版本', type: 'PT_TAG', tagFilter: "${env.BRANCH_NAME == 'master' ? 'prod' : 'test'}-*",
            selectedValue: 'NONE', sortMode: 'DESCENDING_SMART', defaultValue: '', description: '回滚时选择同一环境的成功版本')
    }
    environment {
        CI = 'true'
        TZ = 'Asia/Shanghai'
        GIT_TERMINAL_PROMPT = '0'
    }
    stages {
        stage('分支检查与检出') {
            steps {
                script {
                    if (!target()) {
                        currentBuild.result = 'NOT_BUILT'
                        error('只允许 test 和 master 分支，跳过 PR 和标签')
                    }
                    env.TARGET = target()
                    env.STEP_NAME = env.STAGE_NAME
                    boolean rollback = params['操作类型'] == '历史版本回滚'
                    env.SOURCE_TAG = rollback ? params['回滚版本']?.trim() ?: '' : ''
                    if (rollback && !(env.SOURCE_TAG ==~ /${env.TARGET}-[0-9]{8}-[0-9]{6}-[1-9][0-9]*/)) {
                        error('回滚需要同一环境的有效发布标签')
                    }
                    env.REPO_URL = scm.userRemoteConfigs[0].url
                    env.REPO_KEY = scm.userRemoteConfigs[0].credentialsId
                    if (!env.REPO_KEY) error('请配置可拉取代码并推送标签的 SCM 凭据')
                    deleteDir()
                    def revision = checkout scm
                    env.REVISION = rollback ? '' : revision.GIT_COMMIT
                    env.RELEASE_TAG = env.SOURCE_TAG ?: "${env.TARGET}-" + sh(script: 'date +%Y%m%d-%H%M%S', returnStdout: true).trim() + "-${env.BUILD_NUMBER}"
                    currentBuild.displayName = "#${env.BUILD_NUMBER} ${params['操作类型']} ${env.RELEASE_TAG}"
                }
            }
        }
        stage('校验 Jenkins 受管配置和发布脚本单测') {
            steps {
                script {
                    env.STEP_NAME = env.STAGE_NAME
                    dir('scripts/jenkins') {
                        sh label: '安装发布工具依赖', script: 'npm ci --ignore-scripts --no-audit --no-fund'
                        sh label: '发布工具单元测试', script: 'npm test'
                    }
                    withReleaseConfig {
                        def settings = readJSON(text: sh(script: 'node scripts/jenkins/release.mjs config', returnStdout: true), returnPojo: true)
                        env.MAVEN_REPO = settings.mavenRepository
                        env.ARCHIVE_ROOT = settings.archiveRoot
                        env.PC_API = settings.pcApi
                        env.MOBILE_API = settings.api
                        env.PC_ENV_SHA = settings.pcDigest
                        env.MINI_ENV_SHA = settings.miniDigest
                        env.CONFIG_SHA = settings.digest
                        env.WEB_ROOT = settings.webRoot
                        env.H5_ROOT = settings.h5Root
                        echo "同一台 Nginx 上的 PC 目录 ${env.WEB_ROOT}，H5 目录 ${env.H5_ROOT}"
                        echo "宿主机上传目录 ${settings.uploadRoot}，日志目录 ${settings.logRoot}"
                    }
                }
            }
        }
        stage('单测与构建') {
            when { expression { !env.SOURCE_TAG } }
            steps {
                script {
                    env.STEP_NAME = env.STAGE_NAME
                    parallel(
                        'Java': {
                            sh label: 'Maven 单测与打包', script: 'node scripts/jenkins/package.mjs'
                            junit 'server/*/target/surefire-reports/TEST-*.xml'
                        },
                        'PC': { buildFrontend('pc-web') },
                        '移动端': { buildFrontend('mini') },
                        failFast: true
                    )
                }
            }
        }
        stage('全量归档或核验历史版本') {
            steps {
                script {
                    env.STEP_NAME = env.STAGE_NAME
                    if (env.SOURCE_TAG) {
                        env.REVISION = sh(script: 'node scripts/jenkins/release.mjs verify', returnStdout: true).trim()
                        withRepoAuth {
                            sh label: '核对远端注释标签指向的提交', script: 'node scripts/jenkins/release.mjs verify-tag'
                        }
                        env.TAG_STATUS = '已核验历史标签'
                    } else {
                        sh 'node scripts/jenkins/release.mjs archive'
                        archiveArtifacts artifacts: 'mp-weixin.tar.gz', fingerprint: true
                    }
                }
            }
        }
        stage('生产确认') {
            when { expression { env.TARGET == 'prod' } }
            steps {
                script {
                    env.STEP_NAME = env.STAGE_NAME
                    timeout(time: 30, unit: 'MINUTES') {
                        input message: "生产环境${params['操作类型']}，更新后端、PC ${env.WEB_ROOT} 和 H5 ${env.H5_ROOT}。版本 ${env.RELEASE_TAG}，提交 ${env.REVISION}", ok: '确认执行'
                    }
                }
            }
        }
        stage('SSH 部署 Java 并切换 Nginx 双站点') {
            steps {
                script {
                    env.STEP_NAME = env.STAGE_NAME
                    withReleaseConfig {
                        sshagent(credentials: ["ruoyi-${env.TARGET}-ssh"]) {
                            env.RELEASE_STATUS = '未确认完成，请核查 Jenkins 发布日志'
                            // 同一把构建节点文件锁保护两个分支共享的 Nginx 配置检查与重载。
                            sh label: 'Jenkins 执行发布及故障恢复', script: 'flock -w 1800 "$ARCHIVE_ROOT/.ruoyi-nginx.lock" node scripts/jenkins/release.mjs deploy'
                            env.RELEASE_STATUS = 'Java、PC、H5 已切换'
                        }
                    }
                }
            }
        }
        stage('记录成功版本与发布标签') {
            when { expression { !env.SOURCE_TAG } }
            steps {
                script {
                    env.STEP_NAME = env.STAGE_NAME
                    catchError(buildResult: 'UNSTABLE', stageResult: 'UNSTABLE', catchInterruptions: false) {
                        sh 'node scripts/jenkins/release.mjs record'
                        withRepoAuth {
                            sh label: '推送注释标签', script: 'node scripts/jenkins/release.mjs push-tag'
                            env.TAG_STATUS = '已推送'
                        }
                    }
                }
            }
        }
    }
    post {
        always {
            script {
                if (target()) {
                    catchError(buildResult: 'UNSTABLE', message: '飞书通知失败') { notifyFeishu() }
                }
            }
        }
    }
}
