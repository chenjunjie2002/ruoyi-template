import config from '@/config'
import {getToken} from './auth'

const version = import.meta.env.VITE_RESOURCE_VERSION
const interval = 60_000
const writes = new Set<Promise<unknown>>()
let baseline = ''
let timer: ReturnType<typeof setInterval>
let checking = false
let visible = false
let locked = false
let prompting = false
let resourcesChanged = false
let refreshConfig: () => void
// #ifdef MP-WEIXIN
let manager: ReturnType<typeof uni.getUpdateManager>
let packageReady = false
let packageFailed = false

// #endif

export async function guardRequest<T>(send: () => Promise<T>) {
    if (locked) throw new Error('强制更新')
    const pending = send()
    writes.add(pending)
    try {
        return await pending
    } finally {
        writes.delete(pending)
    }
}

// 独立探测，不附带令牌，不触发业务请求的错误提示和登录跳转。
async function readVersion(url: string, server = false) {
    try {
        const {statusCode, data} = await uni.request({
            url, timeout: 10000, dataType: 'json',
            ...(server ? {method: 'POST' as const, data: {}} : {})
        })
        if (statusCode === 200) return data as { code?: number; data?: { serverVersion?: string }; version?: string }
    } catch {
        // 部署中断网时留待下一次前台检查。
    }
}

async function checkVersion() {
    if (checking || locked || !visible) return
    checking = true
    const requests = [readVersion(config.baseUrl + '/system/version', true)]
    // #ifdef H5
    requests.push(readVersion(import.meta.env.BASE_URL + 'version.json?t=' + Date.now()))
    // #endif
    const [server, resource] = await Promise.all(requests)
    checking = false
    const current = server?.code === 200 && server.data?.serverVersion
    const valid = typeof current === 'string' && current
    if (valid && !baseline) baseline = current
    if (typeof resource?.version === 'string' && resource.version && resource.version !== version) {
        resourcesChanged = true
    }
    if (resourcesChanged || (valid && baseline !== current)) requireUpdate()
}

function retry() {
    prompting = false
    setTimeout(requireUpdate, 1000)
}

async function requireUpdate() {
    locked = true
    clearInterval(timer)
    if (!visible || prompting) return
    prompting = true
    await Promise.allSettled(writes)
    if (!visible) {
        prompting = false
        return
    }
    let content = resourcesChanged ? '更新资源' : '强制更新'
    // #ifdef MP-WEIXIN
    if (packageFailed) content = '下载失败，请重新进入小程序'
    // #endif
    uni.showModal({
        title: '系统提示',
        content,
        confirmText: '重新加载',
        showCancel: false,
        fail: retry,
        success(result) {
            if (!result.confirm) return retry()
            // #ifdef H5
            const url = new URL(location.href)
            url.searchParams.set('_reload', String(Date.now()))
            location.replace(url.href)
            // #endif
            // #ifdef MP-WEIXIN
            wx.disableAlertBeforeUnload?.()
            if (packageReady) return manager.applyUpdate()
            if (packageFailed) {
                return wx.exitMiniProgram({
                    fail: retry, success: () => {
                        prompting = false
                    }
                })
            }
            refreshConfig()
            baseline = ''
            locked = false
            uni.reLaunch({
                url: getToken() ? '/pages/index' : '/pages/login',
                success() {
                    prompting = false
                    resumeVersionCheck()
                },
                fail() {
                    locked = true
                    retry()
                }
            })
            // #endif
        }
    })
}

export function startVersionCheck(refresh: () => void) {
    if (!version) return
    refreshConfig = refresh
    uni.onNetworkStatusChange(({isConnected}) => {
        if (isConnected && visible) resumeVersionCheck()
    })
    // #ifdef MP-WEIXIN
    manager = uni.getUpdateManager()
    manager.onCheckForUpdate(({hasUpdate}) => {
        if (!hasUpdate) return
        manager.onUpdateReady(() => {
            resourcesChanged = packageReady = true
            requireUpdate()
        })
        manager.onUpdateFailed(() => {
            resourcesChanged = packageFailed = true
            requireUpdate()
        })
    })
    // #endif
    // #ifdef H5
    document.addEventListener('visibilitychange', () => document.hidden ? pauseVersionCheck() : resumeVersionCheck())
    window.addEventListener('pageshow', resumeVersionCheck)
    window.addEventListener('online', resumeVersionCheck)
    // #endif
}

export function resumeVersionCheck() {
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

export function pauseVersionCheck() {
    visible = false
    clearInterval(timer)
}
