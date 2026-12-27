import type {AxiosInstance, AxiosResponse} from 'axios'
import axios from 'axios'
import {ElMessageBox} from 'element-plus'
import {reloadUrl, useVersion, type VersionInfo, type VersionWatch} from '@shared/hooks/useVersion'
import {
    FORCE_UPDATE, RELOAD_LABEL, RESOURCE_UPDATE, RESOURCE_VERSION_FILE,
    SERVER_VERSION_PATH, VERSION_INTERVAL, VERSION_TIMEOUT
} from '@shared/constants/version'

/** 当前端运行的静态资源构建版本。 */
const version: string = import.meta.env.VITE_RESOURCE_VERSION
/** 版本探测专用客户端，独立于业务请求的登录与错误处理。 */
const client: AxiosInstance = axios.create({timeout: VERSION_TIMEOUT})
/**
 * 启动上传队列监听前使用的默认状态检查。
 *
 * @returns 默认没有在途上传
 */
let uploading: () => boolean = (): boolean => false
let timer: number | undefined

/** 当前端的版本检测器，更新时阻止新请求并等待在途任务。 */
const monitor: VersionWatch = useVersion({
    version,
    /**
     * 检查当前端是否在前台，供定时版本检测使用。
     *
     * @returns 当前可检测版本时为 true
     */
    visible: (): boolean => !document.hidden,
    /**
     * 单独请求后端版本信息。
     *
     * @returns 后端版本响应
     */
    server: async (): Promise<VersionInfo> => {
        const response: AxiosResponse<VersionInfo> = await client.post<VersionInfo>(SERVER_VERSION_PATH, {}, {
            baseURL: import.meta.env.VITE_APP_BASE_API
        })
        return response.data
    },
    /**
     * 附加时间戳读取当前部署的静态资源版本。
     *
     * @returns 资源版本响应
     */
    resource: async (): Promise<VersionInfo> => {
        const response: AxiosResponse<VersionInfo> = await client.get<VersionInfo>(import.meta.env.BASE_URL + RESOURCE_VERSION_FILE, {
            params: {t: Date.now()}
        })
        return response.data
    },
    /**
     * 构造更新锁生效期间中止业务请求使用的异常。
     *
     * @returns 客户端更新异常
     */
    lockedError: (): Error => new axios.CanceledError(FORCE_UPDATE),
    update: requireUpdate
})

/** 通过版本锁发起请求，默认将该请求计入版本切换前需要等待的任务。 */
export const guardRequest: VersionWatch['guardRequest'] = monitor.guardRequest

/**
 * 上传队列空闲后锁定新请求，等待在途写入并弹窗确认刷新。
 *
 * @param changed - 前端静态资源是否发生变化
 * @returns 刷新流程已启动，或有上传任务时暂缓更新
 */
async function requireUpdate(changed: boolean): Promise<void> {
    // 等待整个上传队列结束，防止版本锁打断后续签名或业务保存。
    if (uploading()) return
    monitor.lock()
    window.clearInterval(timer)
    await monitor.waitForWrites()
    await ElMessageBox.alert(changed ? RESOURCE_UPDATE : FORCE_UPDATE, '系统提示', {
        customClass: 'version-prompt', confirmButtonText: RELOAD_LABEL, showClose: false, closeOnClickModal: false,
        closeOnPressEscape: false, closeOnHashChange: false
    })
    // 每次重新加载均需要确认，CDN 未同步时也不会自动循环。
    location.replace(reloadUrl(new URL(location.href)))
}

/**
 * 仅在页面可见时轮询服务端和资源版本，并在网络恢复时重新检查。
 *
 * @param hasUploads - 判断上传队列是否仍有任务的回调
 * @returns 停止轮询并注销监听的清理函数
 */
export function watchVersion(hasUploads: () => boolean = (): boolean => false): () => void {
    uploading = hasUploads
    if (!version) return (): void => {}
    const resume: () => void = (): void => {
        window.clearInterval(timer)
        if (document.hidden || monitor.locked) return
        void monitor.check()
        timer = window.setInterval(monitor.check, VERSION_INTERVAL)
    }
    document.addEventListener('visibilitychange', resume)
    window.addEventListener('online', resume)
    window.addEventListener('pageshow', resume)
    resume()
    return (): void => {
        window.clearInterval(timer)
        document.removeEventListener('visibilitychange', resume)
        window.removeEventListener('online', resume)
        window.removeEventListener('pageshow', resume)
    }
}
