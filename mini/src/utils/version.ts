import config from '@/config'
import {getToken} from './auth'
import {reloadUrl, useVersion, type VersionInfo, type VersionWatch} from '@shared/hooks/useVersion'
import {
    FORCE_UPDATE, RELOAD_LABEL, RESOURCE_UPDATE, RESOURCE_VERSION_FILE,
    SERVER_VERSION_PATH, VERSION_INTERVAL, VERSION_RETRY_DELAY, VERSION_TIMEOUT
} from '@shared/constants/version'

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

const monitor: VersionWatch = useVersion({
    version,
    visible: (): boolean => visible,
    server: (): Promise<VersionInfo | undefined> => readVersion(config.baseUrl + SERVER_VERSION_PATH, true),
    // #ifdef H5
    resource: (): Promise<VersionInfo | undefined> => readVersion(import.meta.env.BASE_URL + RESOURCE_VERSION_FILE + '?t=' + Date.now()),
    // #endif
    lockedError: (): Error => new Error(FORCE_UPDATE),
    update: (changed: boolean): Promise<void> => {
        if (changed) resourcesChanged = true
        return requireUpdate()
    }
})

// 移动端所有在途请求均等待完成，PC 可单独排除查询。
export function guardRequest<T>(send: () => Promise<T>): Promise<T> {
    return monitor.guardRequest<T>(send)
}

// 独立探测，不附带令牌，不触发业务请求的错误提示和登录跳转。
async function readVersion(url: string, server: boolean = false): Promise<VersionInfo | undefined> {
    const {statusCode, data}: UniApp.RequestSuccessCallbackResult = await uni.request({
        url, timeout: VERSION_TIMEOUT, dataType: 'json',
        ...(server ? {method: 'POST' as const, data: {}} : {})
    })
    if (statusCode === 200) return data as VersionInfo
}

function retry(): void {
    prompting = false
    setTimeout(requireUpdate, VERSION_RETRY_DELAY)
}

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

export function pauseVersionCheck(): void {
    visible = false
    clearInterval(timer)
}
