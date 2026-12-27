import config from '@/config'
import {getToken} from './auth'

interface VersionInfo {
    code?: number
    data?: {serverVersion?: string}
    version?: string
}

const version: string = import.meta.env.VITE_RESOURCE_VERSION
const interval: number = 60_000
const writes: Set<Promise<unknown>> = new Set<Promise<unknown>>()
let baseline: string = ''
let timer: ReturnType<typeof setInterval>
let checking: boolean = false
let visible: boolean = false
let locked: boolean = false
let prompting: boolean = false
let resourcesChanged: boolean = false
let refreshConfig: () => void
// #ifdef MP-WEIXIN
let manager: ReturnType<typeof uni.getUpdateManager>
let packageReady: boolean = false
let packageFailed: boolean = false
// #endif

export async function guardRequest<T>(send: () => Promise<T>): Promise<T> {
    if (locked) throw new Error('强制更新')
    const pending: Promise<T> = send()
    writes.add(pending)
    try {
        return await pending
    } finally {
        writes.delete(pending)
    }
}

// 独立探测，不附带令牌，不触发业务请求的错误提示和登录跳转。
async function readVersion(url: string, server: boolean = false): Promise<VersionInfo | undefined> {
    try {
        const {statusCode, data}: UniApp.RequestSuccessCallbackResult = await uni.request({
            url, timeout: 10000, dataType: 'json',
            ...(server ? {method: 'POST' as const, data: {}} : {})
        })
        if (statusCode === 200) return data as VersionInfo
    } catch {
        // 部署中断网时留待下一次前台检查。
    }
}

async function checkVersion(): Promise<void> {
    if (checking || locked || !visible) return
    checking = true
    const requests: Promise<VersionInfo | undefined>[] = [readVersion(config.baseUrl + '/system/version', true)]
    // #ifdef H5
    requests.push(readVersion(import.meta.env.BASE_URL + 'version.json?t=' + Date.now()))
    // #endif
    const [server, resource]: (VersionInfo | undefined)[] = await Promise.all(requests)
    checking = false
    const current: string | false | undefined = server?.code === 200 && server.data?.serverVersion
    const valid: string | false = typeof current === 'string' && current
    if (valid && !baseline) baseline = valid
    if (typeof resource?.version === 'string' && resource.version && resource.version !== version) {
        resourcesChanged = true
    }
    if (resourcesChanged || (valid && baseline !== current)) requireUpdate()
}

function retry(): void {
    prompting = false
    setTimeout(requireUpdate, 1000)
}

async function requireUpdate(): Promise<void> {
    locked = true
    clearInterval(timer)
    if (!visible || prompting) return
    prompting = true
    await Promise.allSettled(writes)
    if (!visible) {
        prompting = false
        return
    }
    let content: string = resourcesChanged ? '更新资源' : '强制更新'
    // #ifdef MP-WEIXIN
    if (packageFailed) content = '下载失败，请重新进入小程序'
    // #endif
    uni.showModal({
        title: '系统提示',
        content,
        confirmText: '重新加载',
        showCancel: false,
        fail: retry,
        success(result: UniApp.ShowModalRes): void {
            if (!result.confirm) return retry()
            // #ifdef H5
            const url: URL = new URL(location.href)
            url.searchParams.set('_reload', String(Date.now()))
            location.replace(url.href)
            // #endif
            // #ifdef MP-WEIXIN
            wx.disableAlertBeforeUnload?.()
            if (packageReady) return manager.applyUpdate()
            if (packageFailed) {
                return wx.exitMiniProgram({fail: retry, success: (): void => { prompting = false }})
            }
            refreshConfig()
            baseline = ''
            locked = false
            uni.reLaunch({
                url: getToken() ? '/pages/index' : '/pages/login',
                success(): void {
                    prompting = false
                    resumeVersionCheck()
                },
                fail(): void {
                    locked = true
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
    if (locked) return requireUpdate()
    checkVersion()
    timer = setInterval(checkVersion, interval)
}

export function pauseVersionCheck(): void {
    visible = false
    clearInterval(timer)
}
