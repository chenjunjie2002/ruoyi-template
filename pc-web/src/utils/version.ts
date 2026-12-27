import type {AxiosInstance, AxiosResponse} from 'axios'
import axios from 'axios'
import {ElMessageBox} from 'element-plus'
import {reloadUrl, useVersion, type VersionInfo, type VersionWatch} from '@shared/hooks/useVersion'
import {
    FORCE_UPDATE, RELOAD_LABEL, RESOURCE_UPDATE, RESOURCE_VERSION_FILE,
    SERVER_VERSION_PATH, VERSION_INTERVAL, VERSION_TIMEOUT
} from '@shared/constants/version'

const version: string = import.meta.env.VITE_RESOURCE_VERSION
const client: AxiosInstance = axios.create({timeout: VERSION_TIMEOUT})
let uploading: () => boolean = (): boolean => false
let timer: number | undefined

const monitor: VersionWatch = useVersion({
    version,
    visible: (): boolean => !document.hidden,
    server: async (): Promise<VersionInfo> => {
        const response: AxiosResponse<VersionInfo> = await client.post<VersionInfo>(SERVER_VERSION_PATH, {}, {
            baseURL: import.meta.env.VITE_APP_BASE_API
        })
        return response.data
    },
    resource: async (): Promise<VersionInfo> => {
        const response: AxiosResponse<VersionInfo> = await client.get<VersionInfo>(import.meta.env.BASE_URL + RESOURCE_VERSION_FILE, {
            params: {t: Date.now()}
        })
        return response.data
    },
    lockedError: (): Error => new axios.CanceledError(FORCE_UPDATE),
    update: requireUpdate
})

export const guardRequest: VersionWatch['guardRequest'] = monitor.guardRequest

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
