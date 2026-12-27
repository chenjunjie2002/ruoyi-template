import type {AxiosInstance} from 'axios'
import axios from 'axios'
import {ElMessageBox} from 'element-plus'

const version: string = import.meta.env.VITE_RESOURCE_VERSION
const interval: number = 60_000
const client: AxiosInstance = axios.create({timeout: 10000})
const writes: Set<Promise<unknown>> = new Set<Promise<unknown>>()
let baseline: string = ''
let locked: boolean = false
let checking: boolean = false
let uploading: () => boolean = (): boolean => false
let timer: number | undefined

export async function guardRequest<T>(send: () => Promise<T>, write: boolean = true): Promise<T> {
    if (locked) throw new axios.CanceledError('强制更新')
    const pending: Promise<T> = send()
    if (!write) return pending
    writes.add(pending)
    try {
        return await pending
    } finally {
        writes.delete(pending)
    }
}

async function checkVersion(): Promise<void> {
    if (checking || locked || document.hidden) return
    checking = true
    const [server, resource]: [string | false | null | undefined, string | null | undefined] = await Promise.all([
        client.post('/system/version', {}, {baseURL: import.meta.env.VITE_APP_BASE_API})
            .then(({data}: {data: {code: number, data?: {serverVersion?: string}}}): string | false | undefined => data?.code === 200 && data.data?.serverVersion).catch((): null => null),
        client.get(import.meta.env.BASE_URL + 'version.json', {params: {t: Date.now()}})
            .then(({data}: {data: {version?: string}}): string | undefined => data?.version).catch((): null => null)
    ])
    checking = false
    const valid: string | false = typeof server === 'string' && server
    if (valid && !baseline) baseline = valid
    const changed: boolean | "" = typeof resource === 'string' && resource && resource !== version
    if (!changed && !(valid && baseline !== server)) return

    // 等待整个上传队列结束，防止版本锁打断后续签名或业务保存。
    if (uploading()) return
    locked = true
    window.clearInterval(timer)
    await Promise.allSettled(writes)
    await ElMessageBox.alert(changed ? '更新资源' : '强制更新', '系统提示', {
        customClass: 'version-prompt', confirmButtonText: '重新加载', showClose: false, closeOnClickModal: false,
        closeOnPressEscape: false, closeOnHashChange: false
    })
    // 每次重新加载均需要确认，CDN 未同步时也不会自动循环。
    const url: URL = new URL(location.href)
    url.searchParams.set('_reload', String(Date.now()))
    location.replace(url.href)
}

export function watchVersion(hasUploads: () => boolean = (): boolean => false): () => void {
    uploading = hasUploads
    if (!version) return (): void => {}
    const resume: () => void = (): void => {
        window.clearInterval(timer)
        if (document.hidden || locked) return
        void checkVersion()
        timer = window.setInterval(checkVersion, interval)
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
