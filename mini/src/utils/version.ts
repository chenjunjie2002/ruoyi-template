import config from '@/config'
import {getToken} from './auth'
import {reloadUrl, useVersion, type VersionInfo, type VersionWatch} from '@shared/hooks/useVersion'
import {
    FORCE_UPDATE, RELOAD_LABEL, RESOURCE_UPDATE, RESOURCE_VERSION_FILE,
    SERVER_VERSION_PATH, VERSION_INTERVAL, VERSION_RETRY_DELAY, VERSION_TIMEOUT
} from '@shared/constants/version'

/** 当前端运行的静态资源构建版本。 */
const version: string = import.meta.env.VITE_RESOURCE_VERSION
let timer: ReturnType<typeof setInterval>
let visible: boolean = false
let prompting: boolean = false
let resourcesChanged: boolean = false
let refreshConfig: () => void
// #ifdef MP-WEIXIN
let manager: ReturnType<typeof uni.getUpdateManager>
let packageReady: boolean = false
let packageFailed: boolean = false
// #endif

/** 当前端的版本检测器，更新时阻止新请求并等待在途任务。 */
const monitor: VersionWatch = useVersion({
    version,
    /**
     * 检查当前端是否在前台，供定时版本检测使用。
     *
     * @returns 当前可检测版本时为 true
     */
    visible: (): boolean => visible,
    /**
     * 单独请求后端版本信息。
     *
     * @returns 后端版本响应，读取失败时为 undefined
     */
    server: (): Promise<VersionInfo | undefined> => readVersion(config.baseUrl + SERVER_VERSION_PATH, true),
    // #ifdef H5
    /**
     * 附加时间戳读取当前部署的静态资源版本。
     *
     * @returns 资源版本响应，读取失败时为 undefined
     */
    resource: (): Promise<VersionInfo | undefined> => readVersion(import.meta.env.BASE_URL + RESOURCE_VERSION_FILE + '?t=' + Date.now()),
    // #endif
    /**
     * 构造更新锁生效期间中止业务请求使用的异常。
     *
     * @returns 客户端更新异常
     */
    lockedError: (): Error => new Error(FORCE_UPDATE),
    /**
     * 记录资源变动并进入强制更新流程。
     *
     * @param changed - 静态资源是否已更新
     * @returns 等待更新提醒及处理完成的任务
     */
    update: (changed: boolean): Promise<void> => {
        if (changed) resourcesChanged = true
        return requireUpdate()
    }
})

/**
 * 通过版本锁后启动移动端请求，版本切换前等待在途任务完成。
 *
 * @param send - 待执行的异步请求
 * @returns 请求结果，更新锁生效时拒绝发起请求
 */
export function guardRequest<T>(send: () => Promise<T>): Promise<T> {
    return monitor.guardRequest<T>(send)
}

// 独立探测，不附带令牌，不触发业务请求的错误提示和登录跳转。
/**
 * 匿名读取版本信息，服务端使用 POST /system/version，H5 资源清单使用 GET。
 *
 * @param url - 服务接口或资源清单的完整地址
 * @param server - 为 true 时发送空 JSON 对象查询后端
 * @returns HTTP 200 时的版本响应，其他状态返回 undefined
 */
async function readVersion(url: string, server: boolean = false): Promise<VersionInfo | undefined> {
    const {statusCode, data}: UniApp.RequestSuccessCallbackResult = await uni.request({
        url, timeout: VERSION_TIMEOUT, dataType: 'json',
        ...(server ? {method: 'POST' as const, data: {}} : {})
    })
    if (statusCode === 200) return data as VersionInfo
}

/**
 * 重置弹窗状态并延迟重试强制更新。
 */
function retry(): void {
    prompting = false
    setTimeout(requireUpdate, VERSION_RETRY_DELAY)
}

/**
 * 锁定请求，等待在途任务，按平台提示刷新页面、应用新包或重新进入小程序。
 *
 * @returns 更新提示流程已安排，页面不可见时留待下次恢复
 */
async function requireUpdate(): Promise<void> {
    monitor.lock()
    clearInterval(timer)
    if (!visible || prompting) return
    prompting = true
    await monitor.waitForWrites()
    if (!visible) {
        prompting = false
        return
    }
    let content: string = resourcesChanged ? RESOURCE_UPDATE : FORCE_UPDATE
    // #ifdef MP-WEIXIN
    if (packageFailed) content = '下载失败，请重新进入小程序'
    // #endif
    uni.showModal({
        title: '系统提示',
        content,
        confirmText: RELOAD_LABEL,
        showCancel: false,
        fail: retry,
        success(result: UniApp.ShowModalRes): void {
            if (!result.confirm) return retry()
            // #ifdef H5
            location.replace(reloadUrl(new URL(location.href)))
            // #endif
            // #ifdef MP-WEIXIN
            wx.disableAlertBeforeUnload?.()
            if (packageReady) return manager.applyUpdate()
            if (packageFailed) {
                return wx.exitMiniProgram({fail: retry, success: (): void => { prompting = false }})
            }
            refreshConfig()
            monitor.reset()
            uni.reLaunch({
                url: getToken() ? '/pages/index' : '/pages/login',
                success(): void {
                    prompting = false
                    resumeVersionCheck()
                },
                fail(): void {
                    monitor.lock()
                    retry()
                }
            })
            // #endif
        }
    })
}

/**
 * 注册网络恢复、页面可见性或微信更新管理器的版本监听。
 *
 * @param refresh - 小程序重新进入时刷新应用配置的回调
 */
export function startVersionCheck(refresh: () => void): void {
    if (!version) return
    refreshConfig = refresh
    uni.onNetworkStatusChange(({isConnected}: UniApp.OnNetworkStatusChangeSuccess): void => {
        if (isConnected && visible) resumeVersionCheck()
    })
    // #ifdef MP-WEIXIN
    manager = uni.getUpdateManager()
    manager.onCheckForUpdate(({hasUpdate}: UniApp.OnCheckForUpdateResult): void => {
        if (!hasUpdate) return
        manager.onUpdateReady((): void => {
            resourcesChanged = packageReady = true
            requireUpdate()
        })
        manager.onUpdateFailed((): void => {
            resourcesChanged = packageFailed = true
            requireUpdate()
        })
    })
    // #endif
    // #ifdef H5
    document.addEventListener('visibilitychange', (): void | Promise<void> => document.hidden ? pauseVersionCheck() : resumeVersionCheck())
    window.addEventListener('pageshow', resumeVersionCheck)
    window.addEventListener('online', resumeVersionCheck)
    // #endif
}

/**
 * 返回前台时重启版本轮询，锁定时继续更新流程。
 *
 * @returns 需要继续强制更新时返回对应任务，其余情况返回 undefined
 */
export function resumeVersionCheck(): Promise<void> | undefined {
    if (!version) return
    // #ifdef H5
    if (document.hidden) return
    // #endif
    visible = true
    clearInterval(timer)
    if (monitor.locked) return requireUpdate()
    void monitor.check()
    timer = setInterval(monitor.check, VERSION_INTERVAL)
}

/**
 * 应用进入后台时暂停版本轮询。
 */
export function pauseVersionCheck(): void {
    visible = false
    clearInterval(timer)
}
